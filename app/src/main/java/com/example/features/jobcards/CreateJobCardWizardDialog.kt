package com.example.features.jobcards

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.models.DEFAULT_COMPLAINT_CATEGORIES
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FirestoreVehicleCheckIn
import com.example.data.models.JobComplaint
import com.example.data.models.JobPriority
import com.example.data.models.VehiclePhotoReference
import com.example.features.owner.BranchSelectorChips
import com.example.features.rbac.SelectablePillChip
import com.example.features.vehicles.VehiclePhotoStorageHelper
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import java.util.UUID
import java.util.concurrent.TimeUnit

data class NewJobCardSubmission(
    val branchId: String,
    val vehicle: FirestoreVehicle,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String,
    val checkInId: String,
    val odometerReading: Long,
    val fuelLevel: String,
    val vehicleCondition: String,
    val arrivalNotes: String,
    val arrivalPhotos: List<VehiclePhotoReference>,
    val complaints: List<JobComplaint>,
    val priority: JobPriority,
    val dueDateMs: Long,
    val idempotencyKey: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateJobCardWizardDialog(
    garageId: String,
    vehicles: List<FirestoreVehicle>,
    customers: List<FirestoreCustomer>,
    checkIns: List<FirestoreVehicleCheckIn>,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    initialVehicle: FirestoreVehicle? = null,
    canCreateVehicle: Boolean,
    canUploadPhotos: Boolean,
    actorName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenPlateScanner: () -> Unit,
    onRequestAddVehicle: () -> Unit,
    onSubmit: (NewJobCardSubmission) -> Unit
) {
    val context = LocalContext.current
    val idempotencyKey = remember { "jc_${UUID.randomUUID().toString().replace("-", "").take(18)}" }
    var submittedOnce by remember { mutableStateOf(false) }

    var step by remember { mutableIntStateOf(if (initialVehicle != null) 1 else 0) }
    var vehicleQuery by remember { mutableStateOf("") }
    var selectedVehicle by remember { mutableStateOf(initialVehicle) }

    val initialCust = remember(selectedVehicle, customers) {
        customers.firstOrNull { it.id == selectedVehicle?.customerId }
    }
    var selectedCustomerId by remember(selectedVehicle?.id) { mutableStateOf(selectedVehicle?.customerId.orEmpty()) }
    var customerSearch by remember { mutableStateOf("") }
    var showCustomerPicker by remember { mutableStateOf(false) }
    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId } ?: initialCust

    val matchingCheckIn = remember(selectedVehicle?.id, checkIns) {
        checkIns.firstOrNull { it.vehicleId == selectedVehicle?.id && it.status !in setOf("DELIVERED", "CANCELLED") }
    }
    var branchId by remember { mutableStateOf(defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var odometerInput by remember(selectedVehicle?.id) {
        mutableStateOf((matchingCheckIn?.odometerReading?.takeIf { it > 0 } ?: selectedVehicle?.odometer ?: 0L).let { if (it > 0) it.toString() else "" })
    }
    var fuelLevel by remember { mutableStateOf("Half") }
    var vehicleCondition by remember { mutableStateOf(matchingCheckIn?.conditionSummary.orEmpty().ifBlank { "Good — no major damage" }) }
    var arrivalNotes by remember { mutableStateOf("") }
    val arrivalPhotos = remember { mutableStateListOf<VehiclePhotoReference>() }

    // Complaints
    val complaints = remember { mutableStateListOf<JobComplaint>() }
    var cmpCategory by remember { mutableStateOf(DEFAULT_COMPLAINT_CATEGORIES.first()) }
    var cmpText by remember { mutableStateOf("") }
    var cmpPriority by remember { mutableStateOf(JobPriority.NORMAL) }
    var cmpFromVoice by remember { mutableStateOf(false) }
    var jobPriority by remember { mutableStateOf(JobPriority.NORMAL) }
    var dueDaysText by remember { mutableStateOf("1") }
    var stepError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            VehiclePhotoStorageHelper.saveCompressedFromUri(
                context, garageId, selectedVehicle?.id ?: "draft", uri,
                "BEFORE_SERVICE", "Arrival condition", actorName
            ).onSuccess { arrivalPhotos.add(it) }
                .onFailure { stepError = it.message ?: "Could not save photo." }
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                cmpText = if (cmpText.isBlank()) spoken else "$cmpText $spoken"
                cmpFromVoice = true
            }
        }
    }

    val stepTitles = listOf("Vehicle", "Customer", "Check-In", "Complaints", "Review")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("New Job Card (${step + 1}/5)", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    stepTitles.forEachIndexed { idx, label ->
                        SelectablePillChip("${idx + 1}. $label", idx == step, { if (idx <= step || selectedVehicle != null) step = idx })
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    0 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryButton(
                                text = "Scan Plate",
                                leadingIcon = Icons.Outlined.DocumentScanner,
                                onClick = onOpenPlateScanner,
                                modifier = Modifier.weight(1f).testTag("jc_wizard_scan_plate")
                            )
                            if (canCreateVehicle) {
                                SecondaryButton(
                                    text = "New Vehicle",
                                    leadingIcon = Icons.Outlined.Add,
                                    onClick = onRequestAddVehicle,
                                    modifier = Modifier.weight(1f).testTag("jc_wizard_new_vehicle")
                                )
                            }
                        }
                        ModernTextField(
                            value = vehicleQuery,
                            onValueChange = { vehicleQuery = it },
                            label = "Search Vehicle",
                            placeholder = "Registration, model, or owner",
                            leadingIcon = Icons.Outlined.Search
                        )
                        val q = vehicleQuery.trim().lowercase()
                        val filtered = vehicles.filter { !it.archived }.filter {
                            q.isBlank() || it.regNumber.lowercase().contains(q) ||
                                it.effectiveDisplayModel.lowercase().contains(q) ||
                                it.customerName.lowercase().contains(q)
                        }.take(12)
                        if (filtered.isEmpty()) {
                            Text("No matching active vehicles found.", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                        } else {
                            filtered.forEach { v ->
                                val isSel = selectedVehicle?.id == v.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) ElectricBlueSoft else CardSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, if (isSel) ElectricBlue else HairlineBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedVehicle = v
                                            selectedCustomerId = v.customerId
                                            stepError = null
                                        }
                                        .padding(12.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(v.regNumber, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                            Text("${v.effectiveDisplayModel} • ${v.vehicleType}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                            if (v.customerName.isNotBlank()) Text("Owner: ${v.customerName}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                        }
                                        if (isSel) StatusBadge("Selected", BadgeTone.INFO, showDot = false)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val v = selectedVehicle
                        if (v != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElectricBlueSoft.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            ) {
                                Column {
                                    Text("${v.regNumber} • ${v.effectiveDisplayModel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    Text("Linked Owner: ${selectedCustomer?.fullName ?: v.customerName.ifBlank { "Unlinked" }}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                                    Text("Mobile: ${selectedCustomer?.phone ?: "Not recorded"}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    if (!selectedCustomer?.email.isNullOrBlank()) {
                                        Text("Email: ${selectedCustomer?.email}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    }
                                }
                            }
                        }
                        TextButton(onClick = { showCustomerPicker = !showCustomerPicker }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(if (showCustomerPicker) "Hide Customer Switcher" else "Correct / Change Linked Customer")
                        }
                        if (showCustomerPicker) {
                            ModernTextField(customerSearch, { customerSearch = it }, "Find Customer", "Name or phone", leadingIcon = Icons.Outlined.Search)
                            val cq = customerSearch.trim().lowercase()
                            customers.filter { !it.archived }.filter {
                                cq.isBlank() || it.fullName.lowercase().contains(cq) || it.phone.lowercase().contains(cq)
                            }.take(8).forEach { c ->
                                val isSel = selectedCustomerId == c.id
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSel) ElectricBlueSoft else CardSurface,
                                    modifier = Modifier.fillMaxWidth().border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                                        .clickable { selectedCustomerId = c.id; showCustomerPicker = false }
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Text(c.fullName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                        Text(c.phone, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (matchingCheckIn != null) {
                            StatusBadge("Linked Check-In: ${matchingCheckIn.checkInRef}", BadgeTone.SUCCESS, showDot = false)
                        }
                        if (branches.size > 1) {
                            BranchSelectorChips(branches, branchId) { branchId = it }
                        }
                        ModernTextField(
                            value = odometerInput,
                            onValueChange = { odometerInput = it.filter { ch -> ch.isDigit() } },
                            label = "Odometer Reading (km) *",
                            placeholder = "e.g., 24500",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Text("Fuel Level", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Empty", "Quarter", "Half", "Three-Quarter", "Full").forEach { lvl ->
                                SelectablePillChip(lvl, fuelLevel == lvl, { fuelLevel = lvl })
                            }
                        }
                        ModernTextField(vehicleCondition, { vehicleCondition = it }, "Vehicle Condition & Visible Marks", "Scratches, dents, missing accessories", singleLine = false)
                        ModernTextField(arrivalNotes, { arrivalNotes = it }, "Additional Arrival Notes", "Valuables removed, customer deadline, etc.", singleLine = false)
                        if (canUploadPhotos) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Arrival Photos (${arrivalPhotos.size})", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                                SecondaryButton(
                                    text = "Add Photo",
                                    leadingIcon = Icons.Outlined.AddAPhoto,
                                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                )
                            }
                            if (arrivalPhotos.isNotEmpty()) {
                                Text("Stored privately on device (LOCAL_ONLY until Firebase Storage is configured).", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                    }

                    3 -> {
                        Text("Complaint Category", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DEFAULT_COMPLAINT_CATEGORIES.forEach { cat ->
                                SelectablePillChip(cat, cmpCategory == cat, { cmpCategory = cat })
                            }
                        }
                        ModernTextField(
                            value = cmpText,
                            onValueChange = { cmpText = it },
                            label = "Complaint Description *",
                            placeholder = "Describe issue (review voice text before adding)",
                            singleLine = false,
                            trailingIcon = {
                                IconButton(onClick = {
                                    runCatching {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak customer complaint")
                                        }
                                        voiceLauncher.launch(intent)
                                    }.onFailure { stepError = "Voice recognition unavailable on this device." }
                                }) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "Voice input", tint = ElectricBlue)
                                }
                            }
                        )
                        if (cmpFromVoice) {
                            Text("Voice text captured — please review carefully before clicking Add Complaint.", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            JobPriority.entries.forEach { pr ->
                                SelectablePillChip(pr.label, cmpPriority == pr, { cmpPriority = pr })
                            }
                        }
                        SecondaryButton(
                            text = "Add Complaint",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = {
                                if (cmpText.isBlank()) {
                                    stepError = "Enter a description for the complaint."
                                } else {
                                    complaints.add(
                                        JobComplaint(
                                            category = cmpCategory,
                                            description = cmpText.trim(),
                                            priority = cmpPriority.name,
                                            voiceCaptured = cmpFromVoice,
                                            voiceReviewed = cmpFromVoice
                                        )
                                    )
                                    cmpText = ""
                                    cmpFromVoice = false
                                    stepError = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("jc_add_complaint_btn")
                        )
                        if (complaints.isNotEmpty()) {
                            HorizontalDivider(color = HairlineBorder)
                            complaints.forEach { c ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(ElectricBlueSoft.copy(alpha = 0.35f)).padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${c.category} [${c.priority}]", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text(c.description, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    }
                                    IconButton(onClick = { complaints.remove(c) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove complaint", tint = StatusError)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = HairlineBorder)
                        Text("Overall Job Priority", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            JobPriority.entries.forEach { pr ->
                                SelectablePillChip(pr.label, jobPriority == pr, { jobPriority = pr })
                            }
                        }
                        ModernTextField(
                            dueDaysText,
                            { dueDaysText = it.filter { ch -> ch.isDigit() } },
                            "Expected Delivery (Days from today)",
                            "e.g., 1",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }

                    4 -> {
                        val v = selectedVehicle
                        Text("Review Job Card", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text("Vehicle: ${v?.regNumber.orEmpty()} (${v?.effectiveDisplayModel.orEmpty()})", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Text("Customer: ${selectedCustomer?.fullName ?: v?.customerName.orEmpty()} • ${selectedCustomer?.phone.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Text("Odometer: ${odometerInput.ifBlank { "0" }} km • Fuel: $fuelLevel", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Text("Complaints: ${complaints.size} item(s) • Priority: ${jobPriority.label}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Text("Photos attached: ${arrivalPhotos.size} (local)", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Text("Job card number (GF-${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}-XXXXXX) will be generated atomically via Firestore transaction.", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    }
                }
                stepError?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                if (step > 0) {
                    TextButton(onClick = { step -= 1; stepError = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
                }
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (step < 4) "Next" else "Create Job Card",
                isLoading = isBusy,
                onClick = {
                    when (step) {
                        0 -> if (selectedVehicle == null) stepError = "Select or register a vehicle first." else { step = 1; stepError = null }
                        1 -> if (selectedCustomerId.isBlank() && selectedCustomer == null) stepError = "Please link a customer record." else { step = 2; stepError = null }
                        2 -> if ((odometerInput.toLongOrNull() ?: 0L) <= 0L) stepError = "Enter a valid odometer reading." else { step = 3; stepError = null }
                        3 -> {
                            if (cmpText.isNotBlank()) {
                                complaints.add(JobComplaint(category = cmpCategory, description = cmpText.trim(), priority = cmpPriority.name, voiceCaptured = cmpFromVoice, voiceReviewed = cmpFromVoice))
                                cmpText = ""
                                cmpFromVoice = false
                            }
                            if (complaints.isEmpty()) stepError = "Register at least one customer complaint." else { step = 4; stepError = null }
                        }
                        4 -> {
                            val v = selectedVehicle ?: return@PrimaryButton
                            if (submittedOnce || isBusy) return@PrimaryButton
                            submittedOnce = true
                            val days = (dueDaysText.toLongOrNull() ?: 1L).coerceIn(0L, 90L)
                            val custName = selectedCustomer?.fullName ?: v.customerName
                            onSubmit(
                                NewJobCardSubmission(
                                    branchId = branchId,
                                    vehicle = v,
                                    customerId = selectedCustomer?.id ?: selectedCustomerId,
                                    customerName = custName,
                                    customerPhone = selectedCustomer?.phone.orEmpty(),
                                    customerEmail = selectedCustomer?.email.orEmpty(),
                                    checkInId = matchingCheckIn?.id.orEmpty(),
                                    odometerReading = odometerInput.toLongOrNull() ?: 0L,
                                    fuelLevel = fuelLevel,
                                    vehicleCondition = vehicleCondition.trim(),
                                    arrivalNotes = arrivalNotes.trim(),
                                    arrivalPhotos = arrivalPhotos.toList(),
                                    complaints = complaints.toList(),
                                    priority = jobPriority,
                                    dueDateMs = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.coerceAtLeast(1L)),
                                    idempotencyKey = idempotencyKey
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("jc_wizard_confirm_btn")
            )
        }
    )
}
