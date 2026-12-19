package com.example.features.jobcards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreVehicle
import com.example.data.models.JobCardAnalyticsCalculator
import com.example.data.models.JobCardStatus
import com.example.data.models.JobDateFilter
import com.example.data.models.JobPriority
import com.example.data.models.UserRole
import com.example.features.owner.formatMoney
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun JobCardDashboardScreen(
    jobCards: List<FirestoreJobCard>,
    customers: List<FirestoreCustomer>,
    vehicles: List<FirestoreVehicle>,
    members: List<FirestoreGarageMember>,
    selectedBranchId: String,
    canCreate: Boolean,
    canViewFinancials: Boolean,
    canManageTemplates: Boolean,
    bottomPadding: Dp,
    onRefresh: () -> Unit,
    onOpenCreateJobCard: () -> Unit,
    onOpenScanPlate: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenJobDetails: (FirestoreJobCard) -> Unit,
    modifier: Modifier = Modifier
) {
    val customersById = remember(customers) { customers.associateBy { it.id } }
    val vehiclesById = remember(vehicles) { vehicles.associateBy { it.id } }
    val branchJobs = remember(jobCards, selectedBranchId) {
        jobCards.filter { selectedBranchId.isBlank() || it.branchId.isBlank() || it.branchId == selectedBranchId }
    }
    val summary = remember(branchJobs) { JobCardAnalyticsCalculator.calculateSummary(branchJobs) }

    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<JobCardStatus?>(null) }
    var dateFilter by remember { mutableStateOf(JobDateFilter.ALL) }
    var mechFilter by remember { mutableStateOf("") }
    var staffFilter by remember { mutableStateOf("") }
    var vehicleTypeFilter by remember { mutableStateOf("") }
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var visibleCount by remember { mutableIntStateOf(20) }

    val filtered = remember(branchJobs, query, statusFilter, dateFilter, mechFilter, staffFilter, vehicleTypeFilter, selectedBranchId, customersById, vehiclesById) {
        JobCardAnalyticsCalculator.filterAndSearch(
            jobs = branchJobs,
            query = query,
            statusFilter = statusFilter,
            dateFilter = dateFilter,
            customStartMs = null,
            customEndMs = null,
            mechanicId = mechFilter,
            staffId = staffFilter,
            vehicleType = vehicleTypeFilter,
            branchId = selectedBranchId,
            customersById = customersById,
            vehiclesById = vehiclesById
        )
    }

    val displayed = remember(filtered, visibleCount) { filtered.take(visibleCount) }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("jobcard_dashboard_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = 6.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
    ) {
        item(key = "jc_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canCreate) {
                        PrimaryButton(
                            text = "New Job Card",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = onOpenCreateJobCard,
                            modifier = Modifier.weight(1.2f).testTag("jc_new_button")
                        )
                    }
                    SecondaryButton(
                        text = "Scan Plate",
                        leadingIcon = Icons.Outlined.DocumentScanner,
                        onClick = onOpenScanPlate,
                        modifier = Modifier.weight(1f).testTag("jc_scan_button")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = "Filters",
                        leadingIcon = Icons.Outlined.Tune,
                        onClick = { showAdvancedFilters = !showAdvancedFilters },
                        modifier = Modifier.weight(1f)
                    )
                    if (canManageTemplates) {
                        SecondaryButton(
                            text = "Templates",
                            onClick = onOpenTemplates,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SecondaryButton(
                        text = "Sync",
                        leadingIcon = Icons.Outlined.Refresh,
                        onClick = onRefresh,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }

        // 12 Summary Cards in scrollable horizontal rows
        item(key = "jc_kpis") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JobKpiCard("Total Jobs", "${summary.total}", PrimaryNavy) { statusFilter = null }
                    JobKpiCard("New Today", "${summary.newToday}", ElectricBlue) { dateFilter = JobDateFilter.TODAY; statusFilter = null }
                    JobKpiCard("Inspection", "${summary.inspectionPending}", StatusWarning) { statusFilter = JobCardStatus.INSPECTION_PENDING }
                    JobKpiCard("Estimate", "${summary.estimatePending}", StatusWarning) { statusFilter = JobCardStatus.ESTIMATE_PENDING }
                    JobKpiCard("Approval", "${summary.awaitingApproval}", StatusWarning) { statusFilter = JobCardStatus.AWAITING_APPROVAL }
                    JobKpiCard("Approved", "${summary.approved}", ElectricBlue) { statusFilter = JobCardStatus.APPROVED }
                }
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JobKpiCard("In Progress", "${summary.inProgress}", ElectricBlue) { statusFilter = JobCardStatus.IN_PROGRESS }
                    JobKpiCard("Wait Parts", "${summary.waitingForParts}", StatusWarning) { statusFilter = JobCardStatus.WAITING_FOR_PARTS }
                    JobKpiCard("Quality Check", "${summary.qualityCheckPending}", ElectricBlue) { statusFilter = JobCardStatus.QUALITY_CHECK }
                    JobKpiCard("Ready", "${summary.readyForDelivery}", StatusSuccess) { statusFilter = JobCardStatus.READY_FOR_DELIVERY }
                    JobKpiCard("Overdue", "${summary.overdue}", StatusError) { statusFilter = null }
                    JobKpiCard("Completed", "${summary.completed}", StatusSuccess) { statusFilter = JobCardStatus.DELIVERED }
                }
            }
        }

        item(key = "jc_search_and_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernTextField(
                    value = query,
                    onValueChange = { query = it; visibleCount = 20 },
                    label = "Search Job Cards",
                    placeholder = "GF-2026-000001, reg no, customer, mobile",
                    leadingIcon = Icons.Outlined.Search,
                    modifier = Modifier.testTag("jc_search_input")
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectablePillChip("All", statusFilter == null, { statusFilter = null; visibleCount = 20 })
                    JobCardStatus.entries.forEach { st ->
                        SelectablePillChip(st.label, statusFilter == st, { statusFilter = st; visibleCount = 20 })
                    }
                }
                if (showAdvancedFilters) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Date Range", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(JobDateFilter.ALL, JobDateFilter.TODAY, JobDateFilter.THIS_WEEK, JobDateFilter.THIS_MONTH).forEach { df ->
                                    SelectablePillChip(df.label, dateFilter == df, { dateFilter = df })
                                }
                            }
                            Text("Vehicle Type", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SelectablePillChip("All", vehicleTypeFilter.isBlank(), { vehicleTypeFilter = "" })
                                listOf("CAR", "BIKE", "SUV", "EV", "COMMERCIAL").forEach { vt ->
                                    SelectablePillChip(vt, vehicleTypeFilter == vt, { vehicleTypeFilter = vt })
                                }
                            }
                            val mechanics = members.filter { it.parsedRole == UserRole.MECHANIC }
                            if (mechanics.isNotEmpty()) {
                                Text("Assigned Mechanic", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SelectablePillChip("Anyone", mechFilter.isBlank(), { mechFilter = "" })
                                    mechanics.forEach { m ->
                                        SelectablePillChip(m.fullName, mechFilter == m.uid, { mechFilter = m.uid })
                                    }
                                }
                            }
                            val staffList = members.filter { it.parsedRole == UserRole.STAFF || it.parsedRole == UserRole.OWNER }
                            if (staffList.isNotEmpty()) {
                                Text("Staff / Advisor", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SelectablePillChip("Anyone", staffFilter.isBlank(), { staffFilter = "" })
                                    staffList.forEach { s ->
                                        SelectablePillChip(s.fullName, staffFilter == s.uid, { staffFilter = s.uid })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (displayed.isEmpty()) {
            item(key = "jc_empty") {
                EmptyState(
                    title = "No Job Cards Match",
                    message = if (branchJobs.isEmpty()) "Create your first job card to manage check-in, inspection, estimate, approval, parts, QC, and delivery." else "Adjust your search query or filters.",
                    icon = Icons.AutoMirrored.Outlined.Assignment
                )
            }
        } else {
            items(displayed, key = { it.id }) { job ->
                val status = job.parsedStatus
                val overdue = status.isActive && job.dueDateMs in 1L until System.currentTimeMillis()
                val prio = JobPriority.safeParse(job.priority)
                val tone = when (status) {
                    JobCardStatus.DELIVERED, JobCardStatus.READY_FOR_DELIVERY -> BadgeTone.SUCCESS
                    JobCardStatus.CANCELLED -> BadgeTone.ERROR
                    JobCardStatus.WAITING_FOR_PARTS, JobCardStatus.AWAITING_APPROVAL,
                    JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED, JobCardStatus.INSPECTION_PENDING,
                    JobCardStatus.ESTIMATE_PENDING, JobCardStatus.PAUSED -> BadgeTone.WARNING
                    else -> BadgeTone.INFO
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenJobDetails(job) }.testTag("jc_card_${job.id}"),
                    contentPadding = 14.dp
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(job.effectiveJobCardNumber, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                            Text(job.vehicleReg, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Text(job.customerName.ifBlank { "Unlinked Customer" }, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusBadge(status.label, tone)
                            if (prio in setOf(JobPriority.HIGH, JobPriority.URGENT)) {
                                StatusBadge(prio.label, BadgeTone.ERROR, showDot = false)
                            }
                        }
                    }
                    if (job.complaint.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(job.complaint, style = MaterialTheme.typography.bodySmall, color = PrimaryNavy, maxLines = 2)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Team: ${job.effectiveMechanicDisplay}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        if (canViewFinancials) {
                            Text("Est: ${formatMoney(job.estimatedTotal)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                        }
                    }
                    if (overdue) {
                        Spacer(Modifier.height(4.dp))
                        Text("Overdue — expected delivery date passed.", style = MaterialTheme.typography.labelSmall, color = StatusError)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Updated: ${formatTimestamp(job.updatedAt ?: job.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }
            }

            if (filtered.size > visibleCount) {
                item(key = "jc_load_more") {
                    SecondaryButton(
                        text = "Load More (${filtered.size - visibleCount} remaining)",
                        onClick = { visibleCount += 20 },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun JobKpiCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.width(104.dp).clickable(onClick = onClick),
        contentPadding = 10.dp
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText, maxLines = 1)
    }
}
