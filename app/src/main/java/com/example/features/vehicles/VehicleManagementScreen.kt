package com.example.features.vehicles

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FirestoreVehicleCheckIn
import com.example.data.models.FuelType
import com.example.data.models.VehicleAnalyticsCalculator
import com.example.data.models.VehicleCheckInStatus
import com.example.data.models.VehicleFilter
import com.example.data.models.VehicleSortOption
import com.example.data.models.VehicleType
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val VEHICLE_PAGE_SIZE = 20

private fun shortVehicleDate(ms: Long): String =
    if (ms <= 0L) "No service" else SimpleDateFormat("dd MMM yy", Locale.getDefault()).format(Date(ms))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VehicleManagementScreen(
    vehicles: List<FirestoreVehicle>,
    customers: List<FirestoreCustomer>,
    jobCards: List<FirestoreJobCard>,
    checkIns: List<FirestoreVehicleCheckIn>,
    canCreate: Boolean,
    canCheckIn: Boolean,
    isRefreshing: Boolean,
    bottomPadding: Dp,
    onRefresh: () -> Unit,
    onOpenAddVehicle: () -> Unit,
    onOpenScanPlate: () -> Unit,
    onOpenSmartEntry: () -> Unit,
    onOpenVehicleProfile: (FirestoreVehicle) -> Unit,
    onUpdateCheckInStatus: (FirestoreVehicleCheckIn, VehicleCheckInStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = remember(vehicles, jobCards, checkIns) { System.currentTimeMillis() }
    val rows = remember(vehicles, customers, jobCards, checkIns, nowMs) {
        VehicleAnalyticsCalculator.computeRows(vehicles, customers, jobCards, checkIns, emptyList(), nowMs)
    }
    val summary = remember(rows, jobCards, checkIns, nowMs) {
        VehicleAnalyticsCalculator.dashboardSummary(rows, jobCards, checkIns, nowMs)
    }

    var modeTab by remember { mutableIntStateOf(0) } // 0 = Vehicles, 1 = Check-ins
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(VehicleFilter.ALL) }
    var typeFilter by remember { mutableStateOf<VehicleType?>(null) }
    var fuelFilter by remember { mutableStateOf<FuelType?>(null) }
    var sortOption by remember { mutableStateOf(VehicleSortOption.RECENT) }
    var checkInStatusFilter by remember { mutableStateOf<VehicleCheckInStatus?>(null) }
    var visibleCount by remember { mutableIntStateOf(VEHICLE_PAGE_SIZE) }

    val filteredRows = remember(rows, searchQuery, filter, typeFilter, fuelFilter, sortOption) {
        val q = searchQuery.trim().lowercase()
        rows.filter { r ->
            val v = r.vehicle
            val matchesFilter = when (filter) {
                VehicleFilter.ALL -> !v.archived
                VehicleFilter.IN_GARAGE -> r.isInGarage
                VehicleFilter.UNDER_SERVICE -> r.isUnderService
                VehicleFilter.READY -> r.isReadyForDelivery
                VehicleFilter.SERVICE_DUE -> r.isServiceDueSoon
                VehicleFilter.OVERDUE -> r.isOverdueReminder
                VehicleFilter.ARCHIVED -> v.archived
            }
            val matchesType = typeFilter == null || VehicleType.safeParse(v.vehicleType) == typeFilter
            val matchesFuel = fuelFilter == null || FuelType.safeParse(v.fuelType) == fuelFilter
            val matchesSearch = q.isBlank() ||
                v.regNumber.lowercase().contains(q) ||
                v.effectiveNormalizedReg.lowercase().contains(q) ||
                v.effectiveDisplayModel.lowercase().contains(q) ||
                v.manufacturer.lowercase().contains(q) ||
                v.model.lowercase().contains(q) ||
                v.effectiveVehicleCode.lowercase().contains(q) ||
                v.customerName.lowercase().contains(q) ||
                (r.customer?.phone?.lowercase()?.contains(q) == true)
            matchesFilter && matchesType && matchesFuel && matchesSearch
        }.let { list ->
            when (sortOption) {
                VehicleSortOption.RECENT -> list.sortedByDescending { it.vehicle.createdAt?.toDate()?.time ?: 0L }
                VehicleSortOption.REG_ASC -> list.sortedBy { it.vehicle.regNumber }
                VehicleSortOption.LAST_SERVICE -> list.sortedByDescending { it.lastServiceDateMs }
                VehicleSortOption.HIGHEST_ODOMETER -> list.sortedByDescending { it.vehicle.odometer }
                VehicleSortOption.BRAND_ASC -> list.sortedBy { it.vehicle.effectiveDisplayModel }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("vehicle_management_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            item(key = "veh_kpis") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        VehicleKpiCard("Total", summary.totalRegistered.toString(), PrimaryNavy, Modifier.weight(1f))
                        VehicleKpiCard("In Garage", summary.currentlyInGarage.toString(), ElectricBlue, Modifier.weight(1f))
                        VehicleKpiCard("In Service", summary.underService.toString(), StatusWarning, Modifier.weight(1f))
                        VehicleKpiCard("Ready", summary.readyForDelivery.toString(), StatusSuccess, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        VehicleKpiCard("Deliv. Today", summary.deliveredToday.toString(), StatusSuccess, Modifier.weight(1f))
                        VehicleKpiCard("New (30d)", summary.newThisMonth.toString(), ElectricBlue, Modifier.weight(1f))
                        VehicleKpiCard("Due Soon", summary.upcomingService.toString(), StatusWarning, Modifier.weight(1f))
                        VehicleKpiCard("Overdue", summary.overdueReminders.toString(), StatusError, Modifier.weight(1f))
                    }
                }
            }

            item(key = "veh_actions") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canCheckIn) {
                        PrimaryButton(
                            text = "Smart Entry",
                            leadingIcon = Icons.Outlined.Login,
                            onClick = onOpenSmartEntry,
                            modifier = Modifier.testTag("veh_smart_entry_button")
                        )
                    }
                    SecondaryButton(
                        text = "Scan Plate",
                        leadingIcon = Icons.Outlined.CameraAlt,
                        onClick = onOpenScanPlate,
                        modifier = Modifier.testTag("veh_scan_plate_button")
                    )
                    if (canCreate) {
                        SecondaryButton(
                            text = "Add Vehicle",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = onOpenAddVehicle,
                            modifier = Modifier.testTag("veh_add_button")
                        )
                    }
                }
            }

            item(key = "veh_mode_tabs") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SelectablePillChip("Vehicles (${vehicles.count { !it.archived }})", modeTab == 0, { modeTab = 0 }, Modifier.weight(1f))
                    SelectablePillChip("Check-Ins (${checkIns.count { it.parsedStatus.isActive }} active)", modeTab == 1, { modeTab = 1 }, Modifier.weight(1f))
                }
            }

            if (modeTab == 0) {
                item(key = "veh_search_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModernTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it; visibleCount = VEHICLE_PAGE_SIZE },
                            label = "Search Vehicles",
                            placeholder = "Plate, brand, model, ID, customer name or mobile",
                            leadingIcon = Icons.Outlined.Search,
                            modifier = Modifier.testTag("veh_search_input")
                        )
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VehicleFilter.entries.forEach { f ->
                                SelectablePillChip(f.label, filter == f, { filter = f; visibleCount = VEHICLE_PAGE_SIZE })
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SelectablePillChip("All Types", typeFilter == null, { typeFilter = null })
                            VehicleType.entries.forEach { t ->
                                SelectablePillChip(t.label, typeFilter == t, { typeFilter = t })
                            }
                            SelectablePillChip("All Fuels", fuelFilter == null, { fuelFilter = null })
                            FuelType.entries.forEach { f ->
                                SelectablePillChip(f.label, fuelFilter == f, { fuelFilter = f })
                            }
                        }
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VehicleSortOption.entries.forEach { s ->
                                SelectablePillChip("Sort: ${s.label}", sortOption == s, { sortOption = s })
                            }
                        }
                    }
                }

                if (filteredRows.isEmpty()) {
                    item(key = "veh_empty") {
                        EmptyState(
                            title = "No Vehicles Found",
                            message = "Scan a number plate or register a vehicle to start tracking check-ins, inspections, and service history.",
                            icon = Icons.Outlined.DirectionsCar
                        )
                    }
                } else {
                    items(filteredRows.take(visibleCount), key = { it.vehicle.id }) { r ->
                        val v = r.vehicle
                        val tone = when {
                            v.archived -> BadgeTone.WARNING
                            r.isReadyForDelivery -> BadgeTone.SUCCESS
                            r.isOverdueReminder -> BadgeTone.ERROR
                            r.isUnderService || r.isServiceDueSoon -> BadgeTone.WARNING
                            r.isInGarage -> BadgeTone.INFO
                            else -> BadgeTone.NEUTRAL
                        }
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenVehicleProfile(v) }
                                .testTag("veh_card_${v.id}"),
                            contentPadding = 14.dp
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(v.regNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    Text("${v.effectiveDisplayModel} • ${v.vehicleType} • ${v.fuelType}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                }
                                StatusBadge(r.currentStatusLabel, tone, showDot = false)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${r.customer?.fullName ?: v.customerName.ifBlank { "No customer linked" }}${r.customer?.phone?.let { " • $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${v.odometer} km • ${shortVehicleDate(r.lastServiceDateMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                    if (filteredRows.size > visibleCount) {
                        item(key = "veh_load_more") {
                            SecondaryButton(
                                text = "Load More (${filteredRows.size - visibleCount} remaining)",
                                onClick = { visibleCount += VEHICLE_PAGE_SIZE },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                item(key = "checkin_filters") {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectablePillChip("All", checkInStatusFilter == null, { checkInStatusFilter = null })
                        VehicleCheckInStatus.entries.forEach { st ->
                            SelectablePillChip(st.label, checkInStatusFilter == st, { checkInStatusFilter = st })
                        }
                    }
                }
                val displayCheckIns = checkIns.filter { checkInStatusFilter == null || it.parsedStatus == checkInStatusFilter }
                if (displayCheckIns.isEmpty()) {
                    item(key = "checkin_empty") {
                        EmptyState(
                            title = "No Check-Ins Recorded",
                            message = "Use Smart Entry to check in arriving vehicles with odometer, damage map, and optional job card.",
                            icon = Icons.Outlined.Login
                        )
                    }
                } else {
                    items(displayCheckIns, key = { it.id }) { ci ->
                        var menuOpen by remember { mutableStateOf(false) }
                        val tone = when (ci.parsedStatus) {
                            VehicleCheckInStatus.DELIVERED, VehicleCheckInStatus.READY_FOR_DELIVERY -> BadgeTone.SUCCESS
                            VehicleCheckInStatus.CANCELLED -> BadgeTone.ERROR
                            VehicleCheckInStatus.INSPECTION_PENDING, VehicleCheckInStatus.JOB_CARD_PENDING, VehicleCheckInStatus.REGISTRATION_PENDING -> BadgeTone.WARNING
                            else -> BadgeTone.INFO
                        }
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${ci.vehicleReg} • ${ci.checkInRef}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    Text("Customer: ${ci.customerName.ifBlank { "Unconfirmed" }} • ${ci.odometerReading} km", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                }
                                StatusBadge(ci.parsedStatus.label, tone, showDot = false)
                            }
                            if (ci.complaint.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(ci.complaint, style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${shortVehicleDate(ci.arrivalAtMs)} • ${ci.assignedStaffName.ifBlank { "Unassigned" }}${if (ci.jobCardId.isNotBlank()) " • JC #${ci.jobCardId.take(6).uppercase()}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                if (canCheckIn) {
                                    Box {
                                        SecondaryButton(
                                            text = "Status",
                                            onClick = { menuOpen = true },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                            VehicleCheckInStatus.entries.forEach { st ->
                                                DropdownMenuItem(
                                                    text = { Text(st.label) },
                                                    onClick = {
                                                        menuOpen = false
                                                        onUpdateCheckInStatus(ci, st)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = 10.dp) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText, maxLines = 1)
    }
}
