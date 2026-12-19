package com.example.features.owner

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
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.models.JobCardStatus
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerOperationsScreen(
    initialTab: Int,
    onTabChange: (Int) -> Unit,
    selectedBranchId: String,
    jobCards: List<FirestoreJobCard>,
    customers: List<FirestoreCustomer>,
    vehicles: List<FirestoreVehicle>,
    bottomPadding: Dp,
    onOpenNewJobCard: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenAddVehicle: () -> Unit,
    onUpdateJobStatus: (jobId: String, vehicleReg: String, status: JobCardStatus, approveAdditional: Boolean?) -> Unit,
    modifier: Modifier = Modifier,
    jobCardContent: (@Composable () -> Unit)? = null,
    customerContent: (@Composable () -> Unit)? = null,
    vehicleContent: (@Composable () -> Unit)? = null,
    serviceContent: (@Composable () -> Unit)? = null
) {
    fun inBranch(id: String) = selectedBranchId.isBlank() || id.isBlank() || id == selectedBranchId

    val filteredJobs = remember(jobCards, selectedBranchId) { jobCards.filter { inBranch(it.branchId) } }
    val filteredCustomers = remember(customers, selectedBranchId) { customers.filter { inBranch(it.branchId) } }
    val filteredVehicles = remember(vehicles, selectedBranchId) { vehicles.filter { inBranch(it.branchId) } }

    var jobStatusFilter by remember { mutableStateOf<JobCardStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectablePillChip("Jobs (${filteredJobs.size})", initialTab == 0, { onTabChange(0); searchQuery = "" })
            SelectablePillChip("Customers (${filteredCustomers.size})", initialTab == 1, { onTabChange(1); searchQuery = "" })
            SelectablePillChip("Vehicles (${filteredVehicles.size})", initialTab == 2, { onTabChange(2); searchQuery = "" })
            if (serviceContent != null) {
                SelectablePillChip("Services", initialTab == 3, { onTabChange(3); searchQuery = "" })
            }
        }

        if (initialTab == 0 && jobCardContent != null) {
            jobCardContent()
            return@Column
        }
        if (initialTab == 1 && customerContent != null) {
            customerContent()
            return@Column
        }
        if (initialTab == 2 && vehicleContent != null) {
            vehicleContent()
            return@Column
        }
        if (initialTab == 3 && serviceContent != null) {
            serviceContent()
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("owner_ops_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            when (initialTab) {
                0 -> {
                    item(key = "jobs_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "New Job Card",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = onOpenNewJobCard,
                                modifier = Modifier.fillMaxWidth().testTag("ops_new_job_button")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SelectablePillChip("All", jobStatusFilter == null, { jobStatusFilter = null })
                                JobCardStatus.entries.forEach { st ->
                                    SelectablePillChip(
                                        label = st.label,
                                        selected = jobStatusFilter == st,
                                        onClick = { jobStatusFilter = st }
                                    )
                                }
                            }
                        }
                    }

                    val displayJobs = filteredJobs.filter { jobStatusFilter == null || it.parsedStatus == jobStatusFilter }
                    if (displayJobs.isEmpty()) {
                        item(key = "jobs_empty") {
                            EmptyState(
                                title = "No Job Cards Found",
                                message = if (jobStatusFilter == null) "Open your first job card to track inspection, approval, parts, and delivery." else "No job cards currently in '${jobStatusFilter?.label}'.",
                                icon = Icons.AutoMirrored.Outlined.Assignment
                            )
                        }
                    } else {
                        items(displayJobs, key = { it.id }) { job ->
                            JobCardItem(job = job, onUpdateStatus = { st, approve -> onUpdateJobStatus(job.id, job.vehicleReg, st, approve) })
                        }
                    }
                }

                1 -> {
                    item(key = "customers_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Add Customer",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = onOpenAddCustomer,
                                modifier = Modifier.fillMaxWidth().testTag("ops_add_customer_button")
                            )
                            ModernTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = "Search Customers",
                                placeholder = "Name, phone, or email",
                                leadingIcon = Icons.Outlined.Search
                            )
                        }
                    }
                    val q = searchQuery.trim().lowercase()
                    val displayCustomers = filteredCustomers.filter {
                        q.isBlank() || it.fullName.lowercase().contains(q) || it.phone.lowercase().contains(q) || it.email.lowercase().contains(q)
                    }
                    if (displayCustomers.isEmpty()) {
                        item(key = "customers_empty") {
                            EmptyState(
                                title = "No Customers Yet",
                                message = "Add customers to link vehicles, job cards, and GST invoices.",
                                icon = Icons.Outlined.Person
                            )
                        }
                    } else {
                        items(displayCustomers, key = { it.id }) { c ->
                            val vCount = filteredVehicles.count { it.customerId == c.id }
                            val jCount = filteredJobs.count { it.customerId == c.id }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(c.fullName, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                        Text(c.phone, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                        if (c.email.isNotBlank()) Text(c.email, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusBadge("$vCount Vehicle(s)", BadgeTone.INFO, showDot = false)
                                        Spacer(Modifier.height(4.dp))
                                        Text("$jCount job(s)", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    item(key = "vehicles_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Add Vehicle",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = onOpenAddVehicle,
                                modifier = Modifier.fillMaxWidth().testTag("ops_add_vehicle_button")
                            )
                            ModernTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = "Search Vehicles",
                                placeholder = "Reg number, make, model, or owner",
                                leadingIcon = Icons.Outlined.Search
                            )
                        }
                    }
                    val q = searchQuery.trim().lowercase()
                    val displayVehicles = filteredVehicles.filter {
                        q.isBlank() || it.regNumber.lowercase().contains(q) || it.makeModel.lowercase().contains(q) || it.customerName.lowercase().contains(q)
                    }
                    if (displayVehicles.isEmpty()) {
                        item(key = "vehicles_empty") {
                            EmptyState(
                                title = "No Vehicles Registered",
                                message = "Register customer vehicles to track service history and odometer readings.",
                                icon = Icons.Outlined.DirectionsCar
                            )
                        }
                    } else {
                        items(displayVehicles, key = { it.id }) { v ->
                            val visits = filteredJobs.count { it.vehicleId == v.id || it.vehicleReg.equals(v.regNumber, ignoreCase = true) }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(v.regNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text("${v.makeModel} • ${v.fuelType}${if (v.year.isNotBlank()) " • ${v.year}" else ""}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                        if (v.customerName.isNotBlank()) Text("Owner: ${v.customerName}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusBadge(v.vehicleType, BadgeTone.NEUTRAL, showDot = false)
                                        Spacer(Modifier.height(4.dp))
                                        Text("$visits service(s) • ${v.odometer} km", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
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
private fun JobCardItem(
    job: FirestoreJobCard,
    onUpdateStatus: (JobCardStatus, Boolean?) -> Unit
) {
    var statusMenuExpanded by remember { mutableStateOf(false) }
    val status = job.parsedStatus
    val overdue = status.isActive && job.dueDateMs in 1L until System.currentTimeMillis()
    val tone = when (status) {
        JobCardStatus.DELIVERED, JobCardStatus.READY_FOR_DELIVERY -> BadgeTone.SUCCESS
        JobCardStatus.CANCELLED -> BadgeTone.ERROR
        JobCardStatus.WAITING_FOR_PARTS, JobCardStatus.AWAITING_APPROVAL, JobCardStatus.INSPECTION_PENDING, JobCardStatus.ESTIMATE_PENDING -> BadgeTone.WARNING
        else -> BadgeTone.INFO
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(job.vehicleReg, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                Text(job.customerName.ifBlank { "Walk-in" }, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            }
            StatusBadge(status.label, tone)
        }
        Spacer(Modifier.height(6.dp))
        Text(job.complaint, style = MaterialTheme.typography.bodyMedium, color = PrimaryNavy)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "Mechanic: ${job.assignedMechanicName.ifBlank { "Unassigned" }}",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
            Text(
                "Est: ${formatMoney(job.estimatedTotal)}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = PrimaryNavy
            )
        }
        if (overdue) {
            Spacer(Modifier.height(4.dp))
            Text("Overdue — target delivery date has passed.", style = MaterialTheme.typography.labelSmall, color = StatusError)
        }
        if (job.additionalWorkNote.isNotBlank() && !job.additionalWorkApproved) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = HairlineBorder)
            Spacer(Modifier.height(6.dp))
            Text("Additional work requested: ${job.additionalWorkNote}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    text = "Approve",
                    leadingIcon = Icons.Outlined.Check,
                    onClick = { onUpdateStatus(JobCardStatus.APPROVED, true) },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    text = "Reject",
                    leadingIcon = Icons.Outlined.Close,
                    onClick = { onUpdateStatus(JobCardStatus.IN_PROGRESS, false) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(formatTimestamp(job.updatedAt ?: job.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
            Box {
                SecondaryButton(
                    text = "Update Status",
                    onClick = { statusMenuExpanded = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                DropdownMenu(expanded = statusMenuExpanded, onDismissRequest = { statusMenuExpanded = false }) {
                    JobCardStatus.entries.forEach { st ->
                        DropdownMenuItem(
                            text = { Text(st.label) },
                            onClick = {
                                statusMenuExpanded = false
                                onUpdateStatus(st, null)
                            }
                        )
                    }
                }
            }
        }
    }
}
