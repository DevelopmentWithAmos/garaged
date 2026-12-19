package com.example.features.vehicles

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreOdometerEntry
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FirestoreVehicleCheckIn
import com.example.data.models.FirestoreVehicleInspection
import com.example.data.models.FirestoreVehicleReminder
import com.example.data.models.ReminderType
import com.example.data.models.VehicleAnalyticsCalculator
import com.example.data.models.VehiclePhotoReference
import com.example.features.owner.formatMoney
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.SurfaceMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private fun fmtDate(ms: Long): String =
    if (ms <= 0L) "Not recorded" else SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleProfileScreen(
    garageId: String,
    vehicle: FirestoreVehicle,
    customer: FirestoreCustomer?,
    checkIns: List<FirestoreVehicleCheckIn>,
    inspections: List<FirestoreVehicleInspection>,
    jobCards: List<FirestoreJobCard>,
    invoices: List<FirestoreGarageInvoice>,
    odometerHistory: List<FirestoreOdometerEntry>,
    reminders: List<FirestoreVehicleReminder>,
    canUpdate: Boolean,
    canArchive: Boolean,
    canCheckIn: Boolean,
    canInspect: Boolean,
    canUploadPhotos: Boolean,
    canViewHistory: Boolean,
    canManageReminders: Boolean,
    canCreateJobCard: Boolean,
    actorName: String,
    isBusy: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onEditVehicle: () -> Unit,
    onToggleArchive: (Boolean) -> Unit,
    onNewCheckIn: () -> Unit,
    onCreateJobCard: () -> Unit,
    onAddInspection: () -> Unit,
    onOpenCustomerProfile: (FirestoreCustomer) -> Unit,
    onRecordOdometer: (newReading: Long, isCorrection: Boolean, lowerAccepted: Boolean, note: String) -> Unit,
    onAddPhotoReference: (VehiclePhotoReference) -> Unit,
    onSaveReminder: (ReminderType, String, Long, Long, String) -> Unit,
    onToggleReminderDone: (FirestoreVehicleReminder, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var subTab by remember { mutableIntStateOf(0) }
    var historyQuery by remember { mutableStateOf("") }
    var historyDaysFilter by remember { mutableStateOf<Int?>(null) }
    var showOdoDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }

    val vJobs = remember(jobCards, vehicle) {
        jobCards.filter { it.vehicleId == vehicle.id || it.vehicleReg.equals(vehicle.regNumber, ignoreCase = true) }
    }
    val vInvoices = remember(invoices, vehicle, vJobs) {
        val jobIds = vJobs.map { it.id }.toSet()
        invoices.filter { it.jobCardId in jobIds || it.vehicleReg.equals(vehicle.regNumber, ignoreCase = true) }
    }
    val vCheckIns = remember(checkIns, vehicle) {
        checkIns.filter { it.vehicleId == vehicle.id || it.normalizedReg == vehicle.effectiveNormalizedReg }
    }
    val timeline = remember(vehicle, vCheckIns, inspections, vJobs, vInvoices, odometerHistory, reminders) {
        VehicleAnalyticsCalculator.buildTimeline(vehicle, vCheckIns, inspections, vJobs, vInvoices, odometerHistory, reminders)
    }
    val summaryText = remember(vehicle, vJobs, vCheckIns, inspections, reminders) {
        VehicleAnalyticsCalculator.factualHistorySummary(vehicle, vJobs, vCheckIns, inspections, reminders)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            VehiclePhotoStorageHelper.saveCompressedFromUri(
                context = context,
                garageId = garageId,
                vehicleId = vehicle.id,
                uri = uri,
                category = "VEHICLE",
                caption = "Profile photo",
                uploadedByName = actorName
            ).onSuccess(onAddPhotoReference)
        }
    }

    val tabs = listOf("Overview", "History", "Timeline", "Inspections", "Odometer", "Reminders")

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("vehicle_profile_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = 8.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
    ) {
        item(key = "veh_profile_header") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("veh_profile_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = PrimaryNavy)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(vehicle.regNumber, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text(
                            "${vehicle.effectiveDisplayModel}${if (vehicle.variant.isNotBlank()) " ${vehicle.variant}" else ""} • ${vehicle.fuelType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(
                        if (vehicle.archived) "Archived" else vehicle.vehicleType,
                        if (vehicle.archived) BadgeTone.WARNING else BadgeTone.INFO,
                        showDot = false
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MainText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(GarageFlowRadius.sm))
                        .background(ElectricBlueSoft)
                        .padding(10.dp)
                )

                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (canCheckIn && !vehicle.archived) {
                        PrimaryButton(text = "New Check-In", leadingIcon = Icons.Outlined.DirectionsCar, onClick = onNewCheckIn, modifier = Modifier.testTag("veh_profile_checkin_button"))
                    }
                    if (canCreateJobCard && !vehicle.archived) {
                        SecondaryButton(text = "Job Card", leadingIcon = Icons.Outlined.Build, onClick = onCreateJobCard)
                    }
                    if (canInspect && !vehicle.archived) {
                        SecondaryButton(text = "Inspect", leadingIcon = Icons.Outlined.AssignmentTurnedIn, onClick = onAddInspection)
                    }
                    if (canUpdate) {
                        SecondaryButton(text = "Edit", leadingIcon = Icons.Outlined.Edit, onClick = onEditVehicle)
                    }
                    if (canArchive) {
                        SecondaryButton(
                            text = if (vehicle.archived) "Restore" else "Archive",
                            leadingIcon = if (vehicle.archived) Icons.Outlined.Restore else Icons.Outlined.Archive,
                            onClick = { onToggleArchive(!vehicle.archived) }
                        )
                    }
                }
            }
        }

        item(key = "veh_profile_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    SelectablePillChip(label, subTab == idx, { subTab = idx })
                }
            }
        }

        when (subTab) {
            0 -> {
                item(key = "veh_overview") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Text("Vehicle Specifications", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                        Spacer(Modifier.height(8.dp))
                        SpecRow("Vehicle Code", vehicle.effectiveVehicleCode)
                        SpecRow("Brand / Model", vehicle.effectiveDisplayModel)
                        SpecRow("Variant", vehicle.variant.ifBlank { "—" })
                        SpecRow("Type", vehicle.vehicleType)
                        SpecRow("Fuel / Transmission", "${vehicle.fuelType} • ${vehicle.transmission.ifBlank { "—" }}")
                        SpecRow("Year / Colour", "${vehicle.year.ifBlank { "—" }} • ${vehicle.colour.ifBlank { "—" }}")
                        SpecRow("Latest Odometer", "${vehicle.odometer} km")
                        SpecRow("Engine No.", vehicle.engineNumber.ifBlank { "Not recorded" })
                        SpecRow("Chassis / VIN", vehicle.chassisNumber.ifBlank { "Not recorded" })
                        SpecRow("Registered On", fmtDate(vehicle.createdAt?.toDate()?.time ?: 0L))
                        SpecRow("Next Service Due", fmtDate(vehicle.nextServiceDateMs))
                        SpecRow("Next Service Odo", if (vehicle.nextServiceOdometer > 0L) "${vehicle.nextServiceOdometer} km" else "Not set")
                        SpecRow("Insurance Expiry", fmtDate(vehicle.insuranceExpiryMs))
                        SpecRow("PUC Expiry", fmtDate(vehicle.pucExpiryMs))
                    }
                }

                item(key = "veh_customer_link") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Person, contentDescription = null, tint = ElectricBlue)
                                Column {
                                    Text("Associated Customer", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    Text(
                                        customer?.fullName ?: vehicle.customerName.ifBlank { "Not linked" },
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PrimaryNavy
                                    )
                                    customer?.let { Text(it.phone, style = MaterialTheme.typography.bodySmall, color = SecondaryText) }
                                }
                            }
                            if (customer != null) {
                                SecondaryButton(text = "Open Profile", onClick = { onOpenCustomerProfile(customer) })
                            }
                        }
                    }
                }
            }

            1 -> {
                if (!canViewHistory) {
                    item(key = "no_history_perm") {
                        EmptyState(title = "Access Restricted", message = "Your role does not include vehicle.history.view permission.", icon = Icons.Outlined.History)
                    }
                } else {
                    item(key = "history_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ModernTextField(
                                value = historyQuery,
                                onValueChange = { historyQuery = it },
                                label = "Search Service History",
                                placeholder = "Complaint, mechanic, job ID",
                                leadingIcon = Icons.Outlined.Search
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                SelectablePillChip("All Time", historyDaysFilter == null, { historyDaysFilter = null })
                                SelectablePillChip("30 Days", historyDaysFilter == 30, { historyDaysFilter = 30 })
                                SelectablePillChip("90 Days", historyDaysFilter == 90, { historyDaysFilter = 90 })
                                SelectablePillChip("1 Year", historyDaysFilter == 365, { historyDaysFilter = 365 })
                            }
                        }
                    }
                    val nowMs = System.currentTimeMillis()
                    val q = historyQuery.trim().lowercase()
                    val filteredJobs = vJobs.filter { j ->
                        val ts = j.updatedAt?.toDate()?.time ?: j.createdAt?.toDate()?.time ?: nowMs
                        val inRange = historyDaysFilter == null || ts >= nowMs - TimeUnit.DAYS.toMillis(historyDaysFilter!!.toLong())
                        val matchesQ = q.isBlank() || j.complaint.lowercase().contains(q) || j.assignedMechanicName.lowercase().contains(q) || j.id.lowercase().contains(q)
                        inRange && matchesQ
                    }
                    if (filteredJobs.isEmpty()) {
                        item(key = "hist_empty") {
                            EmptyState(title = "No Service Records", message = "Job cards and invoices linked to this vehicle will appear here.", icon = Icons.Outlined.History)
                        }
                    } else {
                        items(filteredJobs, key = { it.id }) { j ->
                            val inv = vInvoices.firstOrNull { it.jobCardId == j.id }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Job #${j.id.take(8).uppercase()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    StatusBadge(j.parsedStatus.label, BadgeTone.INFO, showDot = false)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(j.complaint, style = MaterialTheme.typography.bodySmall, color = MainText)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Date: ${fmtDate(j.createdAt?.toDate()?.time ?: 0L)} • Mechanic: ${j.assignedMechanicName.ifBlank { "Unassigned" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                                Text(
                                    "Labour: ${formatMoney(j.labourAmount)} • Parts: ${formatMoney(j.partsAmount)} • Est: ${formatMoney(j.estimatedTotal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryNavy
                                )
                                if (inv != null) {
                                    Text(
                                        "Invoice #${inv.id.take(8).uppercase()} • ${inv.parsedPaymentStatus.label} (${formatMoney(inv.collectedAmount)} / ${formatMoney(inv.grandTotal)})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (inv.pendingBalance > 0.01) StatusWarning else StatusSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (timeline.isEmpty()) {
                    item(key = "tl_empty") {
                        EmptyState(title = "No Timeline Events", message = "Events from check-ins, inspections, jobs, and invoices will appear chronologically.", icon = Icons.Outlined.History)
                    }
                } else {
                    items(timeline, key = { it.id }) { ev ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ev.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy, modifier = Modifier.weight(1f))
                                StatusBadge(ev.category, BadgeTone.NEUTRAL, showDot = false)
                            }
                            if (ev.detail.isNotBlank()) Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = MainText)
                            Text(
                                "${fmtDate(ev.timestampMs)}${if (ev.actorName.isNotBlank()) " • ${ev.actorName}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }

            3 -> {
                if (canInspect && !vehicle.archived) {
                    item(key = "add_ins_btn") {
                        PrimaryButton(text = "Record New Inspection", leadingIcon = Icons.Outlined.Add, onClick = onAddInspection, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (inspections.isEmpty()) {
                    item(key = "ins_empty") {
                        EmptyState(title = "No Inspections Yet", message = "Inspections are stored as immutable snapshots and never overwritten.", icon = Icons.Outlined.AssignmentTurnedIn)
                    }
                } else {
                    items(inspections, key = { it.id }) { ins ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ins.exteriorCondition} • Fuel ${ins.parsedFuelLevel.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Text(fmtDate(ins.createdAt?.toDate()?.time ?: 0L), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            Text("Odometer: ${ins.odometerReading} km • Tyres: ${ins.tyreCondition} • ${ins.inspectedByName.ifBlank { "Staff" }}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            if (ins.parsedDamageMarkers.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                VehicleDamageMapCanvas(markers = ins.parsedDamageMarkers, interactive = false)
                                ins.parsedDamageMarkers.forEach { mk ->
                                    Text("• ${mk.parsedType.label} — ${mk.zoneLabel}${if (mk.note.isNotBlank()) ": ${mk.note}" else ""}", style = MaterialTheme.typography.labelSmall, color = MainText)
                                }
                            }
                            if (ins.scratches.isNotBlank() || ins.dents.isNotBlank() || ins.brokenParts.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Notes: Scratches=${ins.scratches.ifBlank { "None" }}, Dents=${ins.dents.ifBlank { "None" }}, Broken=${ins.brokenParts.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall, color = MainText)
                            }
                            if (ins.warningLights.isNotBlank()) {
                                Text("Warning Lights: ${ins.warningLights}", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                            }
                            if (ins.damageNotes.isNotBlank()) {
                                Text(ins.damageNotes, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                        }
                    }
                }
            }

            4 -> {
                item(key = "odo_header") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Latest Odometer", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                Text("${vehicle.odometer} km", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            }
                            if (canUpdate || canCheckIn) {
                                PrimaryButton(text = "Log Reading", leadingIcon = Icons.Outlined.Speed, onClick = { showOdoDialog = true })
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Every reading & correction is append-only. Earlier readings are never overwritten.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
                if (odometerHistory.isEmpty()) {
                    item(key = "odo_empty") {
                        EmptyState(title = "No Odometer History", message = "Log a reading or check in this vehicle to start tracking mileage deltas.", icon = Icons.Outlined.Speed)
                    }
                } else {
                    items(odometerHistory, key = { it.id }) { entry ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${entry.readingKm} km", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                StatusBadge(
                                    if (entry.isCorrection) "Correction" else entry.source,
                                    if (entry.isCorrection) BadgeTone.WARNING else BadgeTone.INFO,
                                    showDot = false
                                )
                            }
                            Text(
                                "Prev: ${entry.previousReadingKm} km • Delta: ${if (entry.deltaKm >= 0) "+" else ""}${entry.deltaKm} km",
                                style = MaterialTheme.typography.bodySmall,
                                color = MainText
                            )
                            if (entry.note.isNotBlank()) Text(entry.note, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Text("${fmtDate(entry.createdAt?.toDate()?.time ?: 0L)} • ${entry.recordedByName}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                }
            }

            else -> {
                if (canManageReminders) {
                    item(key = "add_rem_btn") {
                        PrimaryButton(text = "Add Service / Expiry Reminder", leadingIcon = Icons.Outlined.NotificationsActive, onClick = { showReminderDialog = true }, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (reminders.isEmpty()) {
                    item(key = "rem_empty") {
                        EmptyState(title = "No Reminders Scheduled", message = "Track periodic service, odometer targets, insurance, and PUC expiries.", icon = Icons.Outlined.NotificationsActive)
                    }
                } else {
                    items(reminders, key = { it.id }) { rem ->
                        val overdue = !rem.completed && rem.dueDateMs in 1L until System.currentTimeMillis()
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(rem.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                        if (overdue) StatusBadge("Overdue", BadgeTone.ERROR, showDot = false)
                                    }
                                    Text("${rem.parsedType.label}${if (rem.dueDateMs > 0L) " • Due ${fmtDate(rem.dueDateMs)}" else ""}${if (rem.dueOdometerKm > 0L) " • ${rem.dueOdometerKm} km" else ""}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    if (rem.notes.isNotBlank()) Text(rem.notes, style = MaterialTheme.typography.bodySmall, color = MainText)
                                }
                                if (canManageReminders) {
                                    Switch(
                                        checked = rem.completed,
                                        onCheckedChange = { onToggleReminderDone(rem, it) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = CardSurface, checkedTrackColor = StatusSuccess)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "photos_section") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Vehicle Photos (${vehicle.parsedPhotoReferences.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Text("Stored locally on device — cloud sync requires Firebase Storage setup.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            if (canUploadPhotos) {
                                SecondaryButton(
                                    text = "Add",
                                    leadingIcon = Icons.Outlined.PhotoLibrary,
                                    onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                )
                            }
                        }
                        if (vehicle.parsedPhotoReferences.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                vehicle.parsedPhotoReferences.forEach { ph ->
                                    val bmp = remember(ph.localPath) { VehiclePhotoStorageHelper.loadLocalBitmap(ph.localPath) }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = ph.caption.ifBlank { ph.category },
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(84.dp)
                                                    .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                                    .border(0.75.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
                                            )
                                        }
                                        Text("${ph.category} (${ph.sizeBytes / 1024}KB)", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOdoDialog) {
        var readingText by remember { mutableStateOf(vehicle.odometer.toString()) }
        var noteText by remember { mutableStateOf("") }
        var isCorrection by remember { mutableStateOf(false) }
        var lowerConfirmed by remember { mutableStateOf(false) }
        val parsed = readingText.toLongOrNull() ?: 0L
        val lower = parsed in 1L until vehicle.odometer

        AlertDialog(
            onDismissRequest = { showOdoDialog = false },
            containerColor = CardSurface,
            title = { Text("Log Odometer Reading", color = PrimaryNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current recorded reading: ${vehicle.odometer} km", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    ModernTextField(
                        value = readingText,
                        onValueChange = { readingText = it.filter(Char::isDigit).take(8); lowerConfirmed = false },
                        label = "New Reading (km) *",
                        placeholder = vehicle.odometer.toString(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    if (lower) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(StatusWarningBg).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusWarning)
                            Spacer(Modifier.size(6.dp))
                            Text("Lower than previous reading (${vehicle.odometer} km).", style = MaterialTheme.typography.labelSmall, color = MainText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = lowerConfirmed, onCheckedChange = { lowerConfirmed = it; if (it) isCorrection = true })
                            Text("Confirm this lower reading as correction", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        }
                    }
                    ModernTextField(value = noteText, onValueChange = { noteText = it }, label = "Note / Reason", placeholder = "e.g. Verified on cluster")
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = "Save Reading",
                    enabled = !isBusy && parsed >= 0L && (!lower || lowerConfirmed),
                    onClick = {
                        onRecordOdometer(parsed, isCorrection || lower, lowerConfirmed, noteText.trim())
                        showOdoDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showOdoDialog = false }) { Text("Cancel", color = SecondaryText) } }
        )
    }

    if (showReminderDialog) {
        var type by remember { mutableStateOf(ReminderType.PERIODIC_SERVICE) }
        var title by remember { mutableStateOf("") }
        var daysText by remember { mutableStateOf("90") }
        var odoText by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            containerColor = CardSurface,
            title = { Text("Add Vehicle Reminder", color = PrimaryNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReminderType.entries.forEach { t -> SelectablePillChip(t.label, type == t, { type = t }) }
                    }
                    ModernTextField(value = title, onValueChange = { title = it }, label = "Title *", placeholder = "e.g. 6-month periodic service")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModernTextField(value = daysText, onValueChange = { daysText = it.filter(Char::isDigit).take(4) }, label = "Due In (days)", placeholder = "90", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        ModernTextField(value = odoText, onValueChange = { odoText = it.filter(Char::isDigit).take(8) }, label = "Due Odo (km)", placeholder = "Optional", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    ModernTextField(value = notes, onValueChange = { notes = it }, label = "Notes", placeholder = "Optional details")
                }
            },
            confirmButton = {
                PrimaryButton(
                    text = "Save Reminder",
                    enabled = !isBusy && title.trim().length >= 2,
                    onClick = {
                        val dueMs = daysText.toLongOrNull()?.let { System.currentTimeMillis() + TimeUnit.DAYS.toMillis(it) } ?: 0L
                        onSaveReminder(type, title.trim(), dueMs, odoText.toLongOrNull() ?: 0L, notes.trim())
                        showReminderDialog = false
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showReminderDialog = false }) { Text("Cancel", color = SecondaryText) } }
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
    }
    HorizontalDivider(color = SurfaceMuted)
}
