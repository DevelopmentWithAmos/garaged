package com.example.features.vehicles

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FuelType
import com.example.data.models.TransmissionType
import com.example.data.models.VehicleAnalyticsCalculator
import com.example.data.models.VehiclePhotoReference
import com.example.data.models.VehiclePlateNormalizer
import com.example.data.models.VehicleType
import com.example.data.models.VehicleVoiceParser
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.SurfaceMuted
import java.util.concurrent.TimeUnit

data class VehicleSaveRequest(
    val branchId: String,
    val customerId: String,
    val customerName: String,
    val regNumber: String,
    val manufacturer: String,
    val model: String,
    val variant: String,
    val vehicleType: String,
    val fuelType: String,
    val transmission: String,
    val colour: String,
    val year: String,
    val engineNumber: String,
    val chassisNumber: String,
    val odometer: Long,
    val photoReferences: List<VehiclePhotoReference>,
    val nextServiceDateMs: Long,
    val nextServiceOdometer: Long,
    val insuranceExpiryMs: Long,
    val pucExpiryMs: Long
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleRegistrationDialog(
    garageId: String,
    existing: FirestoreVehicle?,
    allVehicles: List<FirestoreVehicle>,
    customers: List<FirestoreCustomer>,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    initialRegNumber: String = "",
    initialCustomerId: String = "",
    canCreateCustomer: Boolean,
    canUploadPhotos: Boolean,
    actorName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenExistingVehicle: (FirestoreVehicle) -> Unit,
    onRequestAddCustomer: () -> Unit,
    onOpenPlateScanner: (() -> Unit)? = null,
    onSave: (VehicleSaveRequest) -> Unit
) {
    val context = LocalContext.current
    val isEdit = existing != null
    var allowInternational by remember { mutableStateOf(true) }

    var regNumber by remember(initialRegNumber) { mutableStateOf(existing?.regNumber ?: initialRegNumber) }
    var manufacturer by remember { mutableStateOf(existing?.manufacturer.orEmpty().ifBlank { existing?.makeModel?.substringBefore(" ").orEmpty() }) }
    var model by remember { mutableStateOf(existing?.model.orEmpty().ifBlank { existing?.makeModel?.substringAfter(" ", "").orEmpty() }) }
    var variant by remember { mutableStateOf(existing?.variant.orEmpty()) }
    var year by remember { mutableStateOf(existing?.year.orEmpty()) }
    var colour by remember { mutableStateOf(existing?.colour.orEmpty()) }
    var engineNumber by remember { mutableStateOf(existing?.engineNumber.orEmpty()) }
    var chassisNumber by remember { mutableStateOf(existing?.chassisNumber.orEmpty()) }
    var odometerText by remember { mutableStateOf(existing?.odometer?.takeIf { it > 0L }?.toString().orEmpty()) }
    var vehicleType by remember { mutableStateOf(VehicleType.safeParse(existing?.vehicleType)) }
    var fuelType by remember { mutableStateOf(FuelType.safeParse(existing?.fuelType)) }
    var transmission by remember { mutableStateOf(TransmissionType.safeParse(existing?.transmission)) }
    var selectedBranchId by remember { mutableStateOf(existing?.branchId?.ifBlank { defaultBranchId } ?: defaultBranchId) }

    var customerQuery by remember { mutableStateOf("") }
    var selectedCustomerId by remember(initialCustomerId) { mutableStateOf(existing?.customerId ?: initialCustomerId) }
    val selectedCustomer = remember(customers, selectedCustomerId) {
        customers.firstOrNull { it.id == selectedCustomerId }
    }

    var photos by remember { mutableStateOf(existing?.parsedPhotoReferences.orEmpty()) }
    var photoStatusMsg by remember { mutableStateOf<String?>(null) }

    var serviceDaysAhead by remember { mutableStateOf("") }
    var nextServiceOdoText by remember { mutableStateOf(existing?.nextServiceOdometer?.takeIf { it > 0L }?.toString().orEmpty()) }
    var insuranceDaysAhead by remember { mutableStateOf("") }
    var pucDaysAhead by remember { mutableStateOf("") }

    var voiceTranscript by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val duplicates = remember(regNumber, allVehicles, existing) {
        VehicleAnalyticsCalculator.findByRegistration(allVehicles, regNumber, excludeVehicleId = existing?.id)
    }
    val regValid = remember(regNumber, allowInternational) {
        VehiclePlateNormalizer.isValid(regNumber, allowInternational)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                val parsed = VehicleVoiceParser.parse(spoken)
                voiceTranscript = spoken
                if (parsed.regNumber.isNotBlank() && regNumber.isBlank()) regNumber = parsed.regNumber
                if (parsed.odometerKm != null && odometerText.isBlank()) odometerText = parsed.odometerKm.toString()
                parsed.fuelType?.let { fuelType = FuelType.safeParse(it) }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = VehiclePhotoStorageHelper.saveCompressedFromUri(
                context = context,
                garageId = garageId,
                vehicleId = existing?.id ?: "draft",
                uri = uri,
                category = "VEHICLE",
                caption = "Vehicle photo",
                uploadedByName = actorName
            )
            saved.onSuccess { ref ->
                photos = photos + ref
                photoStatusMsg = "Compressed & saved locally (${ref.sizeBytes / 1024} KB). Cloud upload requires Firebase Storage."
            }.onFailure { err ->
                photoStatusMsg = err.localizedMessage ?: "Failed to attach photo."
            }
        }
    }

    val filteredCustomers = remember(customers, customerQuery) {
        val q = customerQuery.trim().lowercase()
        customers.filter { !it.archived }
            .filter { q.isBlank() || it.fullName.lowercase().contains(q) || it.phone.lowercase().contains(q) }
            .take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text(if (isEdit) "Edit Vehicle" else "Register Vehicle", style = MaterialTheme.typography.titleLarge, color = PrimaryNavy)
                Text("Validated & normalized per garage", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (onOpenPlateScanner != null && !isEdit) {
                        SecondaryButton(
                            text = "Scan Plate",
                            leadingIcon = Icons.Outlined.CameraAlt,
                            onClick = onOpenPlateScanner,
                            modifier = Modifier.weight(1f).testTag("veh_form_scan_button")
                        )
                    }
                    SecondaryButton(
                        text = "Voice Fill",
                        leadingIcon = Icons.Outlined.Mic,
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak plate number, odometer km, fuel type")
                            }
                            runCatching { voiceLauncher.launch(intent) }
                                .onFailure { validationError = "Voice recognition unavailable on this device." }
                        },
                        modifier = Modifier.weight(1f).testTag("veh_form_voice_button")
                    )
                }

                voiceTranscript?.let { spoken ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(StatusWarningBg)
                            .padding(10.dp)
                    ) {
                        Text("Voice Input — Review before saving:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text("\"$spoken\"", style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }

                ModernTextField(
                    value = regNumber,
                    onValueChange = { regNumber = it.uppercase(); validationError = null },
                    label = "Registration Number *",
                    placeholder = "e.g. KA 01 AB 1234 or 22BH1234AA",
                    errorText = if (regNumber.isNotBlank() && !regValid) "Invalid plate format." else null,
                    helperText = if (regNumber.isNotBlank() && regValid) "Normalized: ${VehiclePlateNormalizer.normalize(regNumber)}" else null,
                    modifier = Modifier.testTag("veh_reg_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow international plate formats", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    Switch(
                        checked = allowInternational,
                        onCheckedChange = { allowInternational = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = CardSurface, checkedTrackColor = ElectricBlue)
                    )
                }

                // Duplicate Registration Guard — never auto-creates duplicate
                if (duplicates.isNotEmpty()) {
                    val dup = duplicates.first()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(StatusWarningBg)
                            .border(0.75.dp, StatusWarning, RoundedCornerShape(GarageFlowRadius.sm))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusWarning)
                            Text("Duplicate Registration Detected", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        }
                        Text(
                            "${dup.regNumber} • ${dup.effectiveDisplayModel} is already registered${if (dup.customerName.isNotBlank()) " (Customer: ${dup.customerName})" else ""}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MainText
                        )
                        SecondaryButton(
                            text = "Open Existing Vehicle",
                            onClick = { onOpenExistingVehicle(dup) },
                            modifier = Modifier.fillMaxWidth().testTag("veh_open_duplicate_button")
                        )
                    }
                }

                Text("Vehicle Type", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    VehicleType.entries.forEach { t ->
                        SelectablePillChip(t.label, vehicleType == t, { vehicleType = t })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModernTextField(
                        value = manufacturer,
                        onValueChange = { manufacturer = it; validationError = null },
                        label = "Brand *",
                        placeholder = "Hyundai",
                        modifier = Modifier.weight(1f).testTag("veh_brand_input")
                    )
                    ModernTextField(
                        value = model,
                        onValueChange = { model = it; validationError = null },
                        label = "Model *",
                        placeholder = "i20",
                        modifier = Modifier.weight(1f).testTag("veh_model_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModernTextField(value = variant, onValueChange = { variant = it }, label = "Variant", placeholder = "Sportz", modifier = Modifier.weight(1f))
                    ModernTextField(
                        value = year,
                        onValueChange = { year = it.filter(Char::isDigit).take(4) },
                        label = "Year",
                        placeholder = "2023",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Fuel Type", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FuelType.entries.forEach { f ->
                        SelectablePillChip(f.label, fuelType == f, { fuelType = f })
                    }
                }

                Text("Transmission", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TransmissionType.entries.forEach { tr ->
                        SelectablePillChip(tr.label, transmission == tr, { transmission = tr })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModernTextField(value = colour, onValueChange = { colour = it }, label = "Colour", placeholder = "White", modifier = Modifier.weight(1f))
                    ModernTextField(
                        value = odometerText,
                        onValueChange = { odometerText = it.filter(Char::isDigit).take(8) },
                        label = "Odometer (km)",
                        placeholder = "15200",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("veh_odo_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModernTextField(value = engineNumber, onValueChange = { engineNumber = it.uppercase() }, label = "Engine No.", placeholder = "Optional", modifier = Modifier.weight(1f))
                    ModernTextField(value = chassisNumber, onValueChange = { chassisNumber = it.uppercase() }, label = "Chassis / VIN", placeholder = "Optional", modifier = Modifier.weight(1f))
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Customer Association (Confirm Manually)", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)

                if (selectedCustomer != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(SurfaceMuted)
                            .border(0.75.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedCustomer.fullName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                            Text(selectedCustomer.phone, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        TextButton(onClick = { selectedCustomerId = "" }) {
                            Text("Change", color = ElectricBlue)
                        }
                    }
                } else {
                    ModernTextField(
                        value = customerQuery,
                        onValueChange = { customerQuery = it },
                        label = "Search Existing Customer",
                        placeholder = "Name or mobile number"
                    )
                    filteredCustomers.forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                .background(SurfaceMuted)
                                .clickable { selectedCustomerId = c.id }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(c.fullName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                Text(c.phone, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            StatusBadge("Select", BadgeTone.INFO, showDot = false)
                        }
                    }
                    if (canCreateCustomer) {
                        SecondaryButton(
                            text = "Register New Customer",
                            leadingIcon = Icons.Outlined.PersonAdd,
                            onClick = onRequestAddCustomer,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (branches.isNotEmpty()) {
                    Text("Branch", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectablePillChip("All / Main", selectedBranchId.isBlank(), { selectedBranchId = "" })
                        branches.forEach { b ->
                            SelectablePillChip(b.name, selectedBranchId == b.id, { selectedBranchId = b.id })
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Optional Reminder Schedule", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModernTextField(
                        value = serviceDaysAhead,
                        onValueChange = { serviceDaysAhead = it.filter(Char::isDigit).take(4) },
                        label = "Service In (days)",
                        placeholder = "180",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ModernTextField(
                        value = nextServiceOdoText,
                        onValueChange = { nextServiceOdoText = it.filter(Char::isDigit).take(8) },
                        label = "Next Service (km)",
                        placeholder = "25000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ModernTextField(
                        value = insuranceDaysAhead,
                        onValueChange = { insuranceDaysAhead = it.filter(Char::isDigit).take(4) },
                        label = "Insurance (days)",
                        placeholder = "Optional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ModernTextField(
                        value = pucDaysAhead,
                        onValueChange = { pucDaysAhead = it.filter(Char::isDigit).take(4) },
                        label = "PUC (days)",
                        placeholder = "Optional",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (canUploadPhotos) {
                    HorizontalDivider(color = HairlineBorder)
                    SecondaryButton(
                        text = "Attach Vehicle Photo (${photos.size})",
                        leadingIcon = Icons.Outlined.PhotoLibrary,
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("veh_attach_photo_button")
                    )
                    photoStatusMsg?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }

                validationError?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (isBusy) "Saving..." else if (isEdit) "Save Changes" else "Register Vehicle",
                enabled = !isBusy && duplicates.isEmpty(),
                onClick = {
                    val now = System.currentTimeMillis()
                    when {
                        !regValid -> validationError = "Enter a valid registration number."
                        manufacturer.trim().isEmpty() && model.trim().isEmpty() -> validationError = "Enter brand and model."
                        duplicates.isNotEmpty() -> validationError = "A vehicle with this registration already exists in this garage."
                        else -> {
                            onSave(
                                VehicleSaveRequest(
                                    branchId = selectedBranchId,
                                    customerId = selectedCustomer?.id.orEmpty(),
                                    customerName = selectedCustomer?.fullName.orEmpty(),
                                    regNumber = regNumber,
                                    manufacturer = manufacturer.trim(),
                                    model = model.trim(),
                                    variant = variant.trim(),
                                    vehicleType = vehicleType.name,
                                    fuelType = fuelType.label,
                                    transmission = transmission.label,
                                    colour = colour.trim(),
                                    year = year.trim(),
                                    engineNumber = engineNumber.trim(),
                                    chassisNumber = chassisNumber.trim(),
                                    odometer = odometerText.toLongOrNull() ?: 0L,
                                    photoReferences = photos,
                                    nextServiceDateMs = serviceDaysAhead.toLongOrNull()?.let { now + TimeUnit.DAYS.toMillis(it) } ?: (existing?.nextServiceDateMs ?: 0L),
                                    nextServiceOdometer = nextServiceOdoText.toLongOrNull() ?: (existing?.nextServiceOdometer ?: 0L),
                                    insuranceExpiryMs = insuranceDaysAhead.toLongOrNull()?.let { now + TimeUnit.DAYS.toMillis(it) } ?: (existing?.insuranceExpiryMs ?: 0L),
                                    pucExpiryMs = pucDaysAhead.toLongOrNull()?.let { now + TimeUnit.DAYS.toMillis(it) } ?: (existing?.pucExpiryMs ?: 0L)
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("veh_save_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SecondaryText)
            }
        }
    )
}
