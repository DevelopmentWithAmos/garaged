package com.example.features.vehicles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.data.models.DamageMarker
import com.example.data.models.DamageMarkerType
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FuelLevel
import com.example.data.models.VehicleAnalyticsCalculator
import com.example.data.models.VehiclePhotoReference
import com.example.data.models.VehiclePlateNormalizer
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.SurfaceMuted

data class CheckInSubmission(
    val branchId: String,
    val vehicle: FirestoreVehicle,
    val customerId: String,
    val customerName: String,
    val assignedStaffId: String,
    val assignedStaffName: String,
    val odometerReading: Long,
    val lowerReadingConfirmed: Boolean,
    val complaint: String,
    val conditionSummary: String,
    val customerConfirmed: Boolean,
    val createJobCard: Boolean,
    val exterior: String,
    val scratches: String,
    val dents: String,
    val brokenParts: String,
    val tyres: String,
    val warningLights: String,
    val fuelLevel: String,
    val damageNotes: String,
    val checklistPassed: List<String>,
    val markers: List<DamageMarker>,
    val photos: List<VehiclePhotoReference>
)

@Composable
fun VehicleDamageMapCanvas(
    markers: List<DamageMarker>,
    interactive: Boolean,
    onAddMarker: (xFrac: Float, yFrac: Float, zoneLabel: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
            .clip(RoundedCornerShape(GarageFlowRadius.md))
            .background(SurfaceMuted)
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.md))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .then(
                    if (interactive) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val x = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                                val y = (offset.y / size.height.toFloat()).coerceIn(0.05f, 0.95f)
                                val vert = when {
                                    x < 0.30f -> "Front"
                                    x > 0.70f -> "Rear"
                                    else -> "Mid"
                                }
                                val side = when {
                                    y < 0.33f -> "Left"
                                    y > 0.67f -> "Right"
                                    else -> "Center"
                                }
                                onAddMarker(x, y, "$vert $side")
                            }
                        }
                    } else Modifier
                )
        ) {
            val w = size.width
            val h = size.height
            val bodyLeft = w * 0.14f
            val bodyTop = h * 0.22f
            val bodyW = w * 0.72f
            val bodyH = h * 0.56f

            // Four tyres
            val wheelColor = Color(0xFF334155)
            drawRoundRect(wheelColor, Offset(bodyLeft + bodyW * 0.10f, bodyTop - 10f), Size(bodyW * 0.16f, 14f), CornerRadius(6f, 6f))
            drawRoundRect(wheelColor, Offset(bodyLeft + bodyW * 0.74f, bodyTop - 10f), Size(bodyW * 0.16f, 14f), CornerRadius(6f, 6f))
            drawRoundRect(wheelColor, Offset(bodyLeft + bodyW * 0.10f, bodyTop + bodyH - 4f), Size(bodyW * 0.16f, 14f), CornerRadius(6f, 6f))
            drawRoundRect(wheelColor, Offset(bodyLeft + bodyW * 0.74f, bodyTop + bodyH - 4f), Size(bodyW * 0.16f, 14f), CornerRadius(6f, 6f))

            // Vehicle top-down chassis outline
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(32f, 32f)
            )
            drawRoundRect(
                color = PrimaryNavy,
                topLeft = Offset(bodyLeft, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(32f, 32f),
                style = Stroke(width = 3.5f)
            )
            // Windshield & rear glass
            drawRoundRect(
                color = ElectricBlueSoft,
                topLeft = Offset(bodyLeft + bodyW * 0.22f, bodyTop + bodyH * 0.14f),
                size = Size(bodyW * 0.16f, bodyH * 0.72f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = ElectricBlueSoft,
                topLeft = Offset(bodyLeft + bodyW * 0.66f, bodyTop + bodyH * 0.18f),
                size = Size(bodyW * 0.12f, bodyH * 0.64f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Roof panel
            drawRoundRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(bodyLeft + bodyW * 0.40f, bodyTop + bodyH * 0.16f),
                size = Size(bodyW * 0.24f, bodyH * 0.68f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                color = HairlineBorder,
                topLeft = Offset(bodyLeft + bodyW * 0.40f, bodyTop + bodyH * 0.16f),
                size = Size(bodyW * 0.24f, bodyH * 0.68f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 2f)
            )

            // Damage markers
            markers.forEach { marker ->
                val cx = marker.xFraction * w
                val cy = marker.yFraction * h
                val dotColor = when (marker.parsedType) {
                    DamageMarkerType.SCRATCH -> Color(0xFFF59E0B)
                    DamageMarkerType.DENT -> Color(0xFFEF4444)
                    DamageMarkerType.BROKEN -> Color(0xFF991B1B)
                    DamageMarkerType.PAINT -> Color(0xFF2563EB)
                    DamageMarkerType.GLASS -> Color(0xFF7C3AED)
                }
                drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 18f, center = Offset(cx, cy))
                drawCircle(color = dotColor, radius = 9f, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = 3.5f, center = Offset(cx, cy))
            }
        }
        Text(
            text = "FRONT",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = SecondaryText,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)
        )
        Text(
            text = "REAR",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = SecondaryText,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp)
        )
        if (interactive) {
            Text(
                text = "Tap vehicle body to mark damage",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartVehicleEntryDialog(
    garageId: String,
    initialVehicle: FirestoreVehicle? = null,
    initialPlate: String = "",
    vehicles: List<FirestoreVehicle>,
    customers: List<FirestoreCustomer>,
    jobCards: List<FirestoreJobCard>,
    branches: List<FirestoreBranch>,
    members: List<FirestoreGarageMember>,
    defaultBranchId: String,
    canCreateVehicle: Boolean,
    canViewCustomerContact: Boolean,
    canUploadPhotos: Boolean,
    canCreateJobCard: Boolean,
    actorName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenPlateScanner: () -> Unit,
    onRequestAddVehicle: (normalizedPlate: String) -> Unit,
    onSubmit: (CheckInSubmission) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(if (initialVehicle != null) 2 else 1) }
    var plateInput by remember(initialPlate, initialVehicle) {
        mutableStateOf(initialVehicle?.regNumber ?: initialPlate)
    }
    var selectedVehicle by remember(initialVehicle) { mutableStateOf(initialVehicle) }

    val matchingVehicles = remember(plateInput, vehicles) {
        VehicleAnalyticsCalculator.findByRegistration(vehicles, plateInput)
    }
    val candidateCustomers = remember(selectedVehicle, customers, jobCards) {
        selectedVehicle?.let { VehicleAnalyticsCalculator.resolveCustomerMatches(it, customers, jobCards) }.orEmpty()
    }
    var selectedCustomerId by remember(selectedVehicle, candidateCustomers) {
        mutableStateOf(selectedVehicle?.customerId?.ifBlank { candidateCustomers.firstOrNull()?.id.orEmpty() }.orEmpty())
    }
    var customerConfirmed by remember(selectedVehicle) { mutableStateOf(false) }

    val activeBranchId = remember(defaultBranchId, selectedVehicle) {
        selectedVehicle?.branchId?.ifBlank { defaultBranchId } ?: defaultBranchId
    }
    var branchId by remember { mutableStateOf(activeBranchId) }
    var assignedStaffId by remember { mutableStateOf("") }
    var odometerText by remember(selectedVehicle) {
        mutableStateOf(selectedVehicle?.odometer?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var lowerOdoConfirmed by remember { mutableStateOf(false) }
    var complaint by remember { mutableStateOf("") }
    var createJobCard by remember { mutableStateOf(canCreateJobCard) }

    // Inspection state
    var exterior by remember { mutableStateOf("Good") }
    var scratches by remember { mutableStateOf("") }
    var dents by remember { mutableStateOf("") }
    var brokenParts by remember { mutableStateOf("") }
    var tyres by remember { mutableStateOf("Good") }
    var warningLights by remember { mutableStateOf("") }
    var fuelLevel by remember { mutableStateOf(FuelLevel.HALF) }
    var damageNotes by remember { mutableStateOf("") }
    var checklistPassed by remember { mutableStateOf(setOf<String>()) }
    var activeMarkerType by remember { mutableStateOf(DamageMarkerType.SCRATCH) }
    var markerNoteInput by remember { mutableStateOf("") }
    var damageMarkers by remember { mutableStateOf<List<DamageMarker>>(emptyList()) }
    var photos by remember { mutableStateOf<List<VehiclePhotoReference>>(emptyList()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            VehiclePhotoStorageHelper.saveCompressedFromUri(
                context = context,
                garageId = garageId,
                vehicleId = selectedVehicle?.id ?: "checkin_draft",
                uri = uri,
                category = "ARRIVAL",
                caption = "Arrival condition photo",
                uploadedByName = actorName
            ).onSuccess { ref ->
                photos = photos + ref
            }.onFailure { err ->
                validationError = err.localizedMessage ?: "Failed to attach photo."
            }
        }
    }

    val prevOdo = selectedVehicle?.odometer ?: 0L
    val enteredOdo = odometerText.toLongOrNull() ?: 0L
    val isLowerOdo = enteredOdo in 1L until prevOdo

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text("Smart Vehicle Entry", style = MaterialTheme.typography.titleLarge, color = PrimaryNavy)
                Text(
                    "Step $step of 3 • ${
                        when (step) {
                            1 -> "Identify Vehicle & Customer"
                            2 -> "Odometer, Complaint & Staff"
                            else -> "Condition Report & Damage Map"
                        }
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    1 -> {
                        SecondaryButton(
                            text = "Scan Number Plate (Camera OCR)",
                            leadingIcon = Icons.Outlined.CameraAlt,
                            onClick = onOpenPlateScanner,
                            modifier = Modifier.fillMaxWidth().testTag("checkin_scan_plate_button")
                        )
                        ModernTextField(
                            value = plateInput,
                            onValueChange = { plateInput = it.uppercase(); selectedVehicle = null; validationError = null },
                            label = "Registration Number *",
                            placeholder = "e.g. KA 01 AB 1234",
                            modifier = Modifier.testTag("checkin_plate_input")
                        )

                        if (matchingVehicles.isNotEmpty()) {
                            Text("Matching garage vehicle(s):", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                            matchingVehicles.forEach { v ->
                                val chosen = selectedVehicle?.id == v.id
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                        .background(if (chosen) StatusSuccessBg else SurfaceMuted)
                                        .border(1.dp, if (chosen) Color(0xFF16A34A) else HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${v.regNumber} • ${v.effectiveDisplayModel}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        StatusBadge(if (chosen) "Selected" else "Match", if (chosen) BadgeTone.SUCCESS else BadgeTone.INFO, showDot = false)
                                    }
                                    val pastVisits = jobCards.count { it.vehicleId == v.id || it.vehicleReg.equals(v.regNumber, ignoreCase = true) }
                                    Text("Last odometer: ${v.odometer} km • Past visits: $pastVisits", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    SecondaryButton(
                                        text = if (chosen) "Selected" else "Select This Vehicle",
                                        onClick = { selectedVehicle = v; customerConfirmed = false },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else if (plateInput.length >= 4 && canCreateVehicle) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                    .background(ElectricBlueSoft)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Vehicle not registered in this garage yet.", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                                PrimaryButton(
                                    text = "Add New Vehicle",
                                    leadingIcon = Icons.Outlined.Add,
                                    onClick = { onRequestAddVehicle(VehiclePlateNormalizer.normalize(plateInput)) },
                                    modifier = Modifier.fillMaxWidth().testTag("checkin_add_new_vehicle_button")
                                )
                            }
                        }

                        selectedVehicle?.let { veh ->
                            HorizontalDivider(color = HairlineBorder)
                            Text("Confirm Customer Association", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            if (candidateCustomers.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                        .background(StatusWarningBg)
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusWarning)
                                    Text("Multiple customers appear in linked history. Confirm manually.", style = MaterialTheme.typography.labelSmall, color = MainText)
                                }
                            }
                            if (candidateCustomers.isEmpty()) {
                                Text("No customer linked yet. You can continue check-in and confirm ownership later.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            } else {
                                candidateCustomers.forEach { c ->
                                    SelectablePillChip(
                                        label = "${c.fullName}${if (canViewCustomerContact) " (${c.phone})" else ""}",
                                        selected = selectedCustomerId == c.id,
                                        onClick = { selectedCustomerId = c.id }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = customerConfirmed,
                                    onCheckedChange = { customerConfirmed = it },
                                    colors = CheckboxDefaults.colors(checkedColor = ElectricBlue)
                                )
                                Text("Staff confirms customer association", style = MaterialTheme.typography.bodySmall, color = MainText)
                            }
                        }
                    }

                    2 -> {
                        val v = selectedVehicle
                        if (v != null) {
                            Text("${v.regNumber} • ${v.effectiveDisplayModel}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Text("Previous odometer: ${v.odometer} km", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        ModernTextField(
                            value = odometerText,
                            onValueChange = { odometerText = it.filter(Char::isDigit).take(8); lowerOdoConfirmed = false; validationError = null },
                            label = "Current Odometer Reading (km) *",
                            placeholder = prevOdo.toString(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.testTag("checkin_odo_input")
                        )
                        if (isLowerOdo) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                    .background(StatusWarningBg)
                                    .border(0.75.dp, StatusWarning, RoundedCornerShape(GarageFlowRadius.sm))
                                    .padding(8.dp)
                            ) {
                                Text("New reading ($enteredOdo km) is lower than previous ($prevOdo km). Will be logged as a correction.", style = MaterialTheme.typography.labelSmall, color = MainText)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = lowerOdoConfirmed,
                                        onCheckedChange = { lowerOdoConfirmed = it },
                                        colors = CheckboxDefaults.colors(checkedColor = StatusWarning)
                                    )
                                    Text("I confirm this lower reading is accurate", style = MaterialTheme.typography.labelSmall, color = PrimaryNavy)
                                }
                            }
                        }
                        ModernTextField(
                            value = complaint,
                            onValueChange = { complaint = it },
                            label = "Customer Complaint / Service Request",
                            placeholder = "e.g. Periodic service, brake squeak, AC check",
                            singleLine = false,
                            modifier = Modifier.testTag("checkin_complaint_input")
                        )
                        if (members.isNotEmpty()) {
                            Text("Assign Staff / Mechanic", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SelectablePillChip("Unassigned", assignedStaffId.isBlank(), { assignedStaffId = "" })
                                members.filter { it.active }.take(8).forEach { m ->
                                    SelectablePillChip(m.fullName, assignedStaffId == m.uid, { assignedStaffId = m.uid })
                                }
                            }
                        }
                        if (branches.isNotEmpty()) {
                            Text("Branch", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SelectablePillChip("Main", branchId.isBlank(), { branchId = "" })
                                branches.forEach { b ->
                                    SelectablePillChip(b.name, branchId == b.id, { branchId = b.id })
                                }
                            }
                        }
                        if (canCreateJobCard) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Create Job Card immediately", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                    Text("Links directly to this check-in reference", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                                Switch(
                                    checked = createJobCard,
                                    onCheckedChange = { createJobCard = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = CardSurface, checkedTrackColor = ElectricBlue)
                                )
                            }
                        }
                    }

                    else -> {
                        Text("Exterior Condition", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Good", "Minor Wear", "Damaged", "Needs Wash").forEach { opt ->
                                SelectablePillChip(opt, exterior == opt, { exterior = opt })
                            }
                        }
                        Text("Fuel Level", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FuelLevel.entries.forEach { fl ->
                                SelectablePillChip(fl.label, fuelLevel == fl, { fuelLevel = fl })
                            }
                        }
                        Text("Visual Damage Map (select type, then tap diagram)", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            DamageMarkerType.entries.forEach { t ->
                                SelectablePillChip(t.label, activeMarkerType == t, { activeMarkerType = t })
                            }
                        }
                        ModernTextField(
                            value = markerNoteInput,
                            onValueChange = { markerNoteInput = it },
                            label = "Optional marker note",
                            placeholder = "e.g. 5cm scratch on door"
                        )
                        VehicleDamageMapCanvas(
                            markers = damageMarkers,
                            interactive = true,
                            onAddMarker = { x, y, zone ->
                                damageMarkers = damageMarkers + DamageMarker(
                                    xFraction = x,
                                    yFraction = y,
                                    type = activeMarkerType.name,
                                    zoneLabel = zone,
                                    note = markerNoteInput.trim()
                                )
                                markerNoteInput = ""
                            }
                        )
                        if (damageMarkers.isNotEmpty()) {
                            damageMarkers.forEach { mk ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().background(SurfaceMuted, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${mk.parsedType.label} • ${mk.zoneLabel}${if (mk.note.isNotBlank()) " (${mk.note})" else ""}", style = MaterialTheme.typography.labelSmall, color = MainText, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { damageMarkers = damageMarkers.filterNot { it.id == mk.id } }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove marker", tint = StatusError)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModernTextField(value = scratches, onValueChange = { scratches = it }, label = "Scratches", placeholder = "None / zone", modifier = Modifier.weight(1f))
                            ModernTextField(value = dents, onValueChange = { dents = it }, label = "Dents", placeholder = "None / zone", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ModernTextField(value = brokenParts, onValueChange = { brokenParts = it }, label = "Broken Parts", placeholder = "None", modifier = Modifier.weight(1f))
                            ModernTextField(value = tyres, onValueChange = { tyres = it }, label = "Tyres", placeholder = "Good", modifier = Modifier.weight(1f))
                        }
                        ModernTextField(value = warningLights, onValueChange = { warningLights = it }, label = "Dashboard Warning Lights", placeholder = "e.g. Check Engine, ABS, or None")
                        ModernTextField(value = damageNotes, onValueChange = { damageNotes = it }, label = "Existing Damage Notes", placeholder = "Optional inspection notes", singleLine = false)

                        Text("Inspection Checklist", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                        VehicleAnalyticsCalculator.DEFAULT_INSPECTION_CHECKLIST.forEach { item ->
                            val checked = item in checklistPassed
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { on -> checklistPassed = if (on) checklistPassed + item else checklistPassed - item },
                                    colors = CheckboxDefaults.colors(checkedColor = ElectricBlue)
                                )
                                Text(item, style = MaterialTheme.typography.bodySmall, color = MainText)
                            }
                        }

                        if (canUploadPhotos) {
                            SecondaryButton(
                                text = "Add Arrival Photo (${photos.size})",
                                leadingIcon = Icons.Outlined.PhotoLibrary,
                                onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                validationError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        },
        confirmButton = {
            if (step < 3) {
                PrimaryButton(
                    text = "Next",
                    onClick = {
                        when (step) {
                            1 -> {
                                if (selectedVehicle == null) {
                                    validationError = "Select a registered vehicle or tap 'Add New Vehicle'."
                                } else {
                                    validationError = null
                                    step = 2
                                }
                            }
                            2 -> {
                                when {
                                    odometerText.toLongOrNull() == null -> validationError = "Enter a valid odometer reading."
                                    isLowerOdo && !lowerOdoConfirmed -> validationError = "Confirm the lower odometer warning to continue."
                                    else -> {
                                        validationError = null
                                        step = 3
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("checkin_next_button")
                )
            } else {
                PrimaryButton(
                    text = if (isBusy) "Saving..." else "Create Check-In",
                    leadingIcon = Icons.Outlined.CheckCircle,
                    enabled = !isBusy && selectedVehicle != null,
                    onClick = {
                        val veh = selectedVehicle ?: return@PrimaryButton
                        val cust = customers.firstOrNull { it.id == selectedCustomerId }
                        val staff = members.firstOrNull { it.uid == assignedStaffId }
                        onSubmit(
                            CheckInSubmission(
                                branchId = branchId,
                                vehicle = veh,
                                customerId = cust?.id ?: veh.customerId,
                                customerName = cust?.fullName ?: veh.customerName,
                                assignedStaffId = staff?.uid.orEmpty(),
                                assignedStaffName = staff?.fullName.orEmpty(),
                                odometerReading = enteredOdo,
                                lowerReadingConfirmed = lowerOdoConfirmed,
                                complaint = complaint.trim(),
                                conditionSummary = "$exterior • Fuel ${fuelLevel.label} • ${damageMarkers.size} marker(s)",
                                customerConfirmed = customerConfirmed,
                                createJobCard = createJobCard && canCreateJobCard,
                                exterior = exterior,
                                scratches = scratches.trim(),
                                dents = dents.trim(),
                                brokenParts = brokenParts.trim(),
                                tyres = tyres.trim(),
                                warningLights = warningLights.trim(),
                                fuelLevel = fuelLevel.name,
                                damageNotes = damageNotes.trim(),
                                checklistPassed = checklistPassed.toList(),
                                markers = damageMarkers,
                                photos = photos
                            )
                        )
                    },
                    modifier = Modifier.testTag("checkin_submit_button")
                )
            }
        },
        dismissButton = {
            Row {
                if (step > 1) {
                    TextButton(onClick = { step -= 1; validationError = null }) {
                        Text("Back", color = ElectricBlue)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = SecondaryText)
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddVehicleInspectionDialog(
    garageId: String,
    vehicle: FirestoreVehicle,
    checkInId: String = "",
    checkInRef: String = "",
    canUploadPhotos: Boolean,
    actorName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        exterior: String,
        scratches: String,
        dents: String,
        brokenParts: String,
        tyres: String,
        warningLights: String,
        fuelLevel: String,
        odometer: Long,
        damageNotes: String,
        checklist: List<String>,
        markers: List<DamageMarker>,
        photos: List<VehiclePhotoReference>
    ) -> Unit
) {
    val context = LocalContext.current
    var exterior by remember { mutableStateOf("Good") }
    var scratches by remember { mutableStateOf("") }
    var dents by remember { mutableStateOf("") }
    var brokenParts by remember { mutableStateOf("") }
    var tyres by remember { mutableStateOf("Good") }
    var warningLights by remember { mutableStateOf("") }
    var fuelLevel by remember { mutableStateOf(FuelLevel.HALF) }
    var odoText by remember { mutableStateOf(vehicle.odometer.takeIf { it > 0L }?.toString().orEmpty()) }
    var damageNotes by remember { mutableStateOf("") }
    var checklist by remember { mutableStateOf(setOf<String>()) }
    var activeMarkerType by remember { mutableStateOf(DamageMarkerType.SCRATCH) }
    var markerNote by remember { mutableStateOf("") }
    var markers by remember { mutableStateOf<List<DamageMarker>>(emptyList()) }
    var photos by remember { mutableStateOf<List<VehiclePhotoReference>>(emptyList()) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            VehiclePhotoStorageHelper.saveCompressedFromUri(
                context = context,
                garageId = garageId,
                vehicleId = vehicle.id,
                uri = uri,
                category = "DAMAGE",
                caption = "Inspection photo",
                uploadedByName = actorName
            ).onSuccess { photos = photos + it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text("Add Inspection", style = MaterialTheme.typography.titleLarge, color = PrimaryNavy)
                Text("${vehicle.regNumber} • Saved as immutable snapshot", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Exterior Condition", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Good", "Minor Wear", "Damaged").forEach { opt ->
                        SelectablePillChip(opt, exterior == opt, { exterior = opt })
                    }
                }
                Text("Fuel Level", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FuelLevel.entries.forEach { fl -> SelectablePillChip(fl.label, fuelLevel == fl, { fuelLevel = fl }) }
                }
                ModernTextField(
                    value = odoText,
                    onValueChange = { odoText = it.filter(Char::isDigit).take(8) },
                    label = "Odometer (km)",
                    placeholder = vehicle.odometer.toString(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DamageMarkerType.entries.forEach { t -> SelectablePillChip(t.label, activeMarkerType == t, { activeMarkerType = t }) }
                }
                ModernTextField(value = markerNote, onValueChange = { markerNote = it }, label = "Marker Note (optional)", placeholder = "Tap diagram below")
                VehicleDamageMapCanvas(
                    markers = markers,
                    interactive = true,
                    onAddMarker = { x, y, zone ->
                        markers = markers + DamageMarker(xFraction = x, yFraction = y, type = activeMarkerType.name, zoneLabel = zone, note = markerNote.trim())
                        markerNote = ""
                    }
                )
                ModernTextField(value = scratches, onValueChange = { scratches = it }, label = "Scratches", placeholder = "None / zone")
                ModernTextField(value = dents, onValueChange = { dents = it }, label = "Dents", placeholder = "None / zone")
                ModernTextField(value = brokenParts, onValueChange = { brokenParts = it }, label = "Broken Parts", placeholder = "None")
                ModernTextField(value = tyres, onValueChange = { tyres = it }, label = "Tyre Condition", placeholder = "Good")
                ModernTextField(value = warningLights, onValueChange = { warningLights = it }, label = "Dashboard Warning Lights", placeholder = "None / light names")
                ModernTextField(value = damageNotes, onValueChange = { damageNotes = it }, label = "Damage Notes", placeholder = "Optional inspection notes", singleLine = false)
                VehicleAnalyticsCalculator.DEFAULT_INSPECTION_CHECKLIST.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item in checklist, onCheckedChange = { on -> checklist = if (on) checklist + item else checklist - item })
                        Text(item, style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }
                if (canUploadPhotos) {
                    SecondaryButton(
                        text = "Add Damage Photo (${photos.size})",
                        leadingIcon = Icons.Outlined.PhotoLibrary,
                        onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            PrimaryButton(
                text = if (isBusy) "Saving..." else "Save Inspection",
                enabled = !isBusy,
                onClick = {
                    onSave(
                        exterior, scratches.trim(), dents.trim(), brokenParts.trim(), tyres.trim(),
                        warningLights.trim(), fuelLevel.name, odoText.toLongOrNull() ?: vehicle.odometer,
                        damageNotes.trim(), checklist.toList(), markers, photos
                    )
                },
                modifier = Modifier.testTag("inspection_save_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SecondaryText) }
        }
    )
}
