package com.example.features.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePlatformPayment
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreUserProfile
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

private data class PendingGarageAction(
    val garage: FirestoreGarage,
    val targetStatus: RegistrationStatus,
    val title: String,
    val confirmLabel: String,
    val isDestructive: Boolean,
    val requireReason: Boolean,
    val notes: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminGaragesScreen(
    garages: List<FirestoreGarage>,
    users: List<FirestoreUserProfile>,
    allMembers: List<FirestoreGarageMember>,
    subscriptions: List<FirestoreSubscription>,
    payments: List<FirestorePlatformPayment>,
    auditLogs: List<FirestoreAuditLog>,
    isBusy: Boolean,
    onUpdateGarageStatus: (garageId: String, garageName: String, status: RegistrationStatus, reason: String, notes: String) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<RegistrationStatus?>(null) }
    var cityFilter by remember { mutableStateOf("All") }
    var subFilter by remember { mutableStateOf("All") }
    var sortNewestFirst by remember { mutableStateOf(true) }
    var selectedGarage by remember { mutableStateOf<FirestoreGarage?>(null) }
    var pendingAction by remember { mutableStateOf<PendingGarageAction?>(null) }

    val usersById = remember(users) { users.associateBy { it.uid } }
    val subsByGarage = remember(subscriptions) { subscriptions.associateBy { it.garageId } }
    val cities = remember(garages) {
        listOf("All") + garages.map { it.city }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val planOptions = remember(subscriptions) {
        listOf("All") + subscriptions.map { it.planName }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredGarages = remember(garages, query, statusFilter, cityFilter, subFilter, sortNewestFirst, usersById, subsByGarage) {
        val q = query.trim().lowercase()
        garages.filter { g ->
            val ownerName = usersById[g.ownerId]?.fullName.orEmpty()
            val subPlan = subsByGarage[g.id]?.planName.orEmpty()
            val matchesQuery = q.isBlank() ||
                g.garageName.lowercase().contains(q) ||
                g.city.lowercase().contains(q) ||
                g.contactNumber.lowercase().contains(q) ||
                ownerName.lowercase().contains(q)
            val matchesStatus = statusFilter == null || g.parsedStatus == statusFilter
            val matchesCity = cityFilter == "All" || g.city.equals(cityFilter, ignoreCase = true)
            val matchesSub = subFilter == "All" || subPlan.equals(subFilter, ignoreCase = true)
            matchesQuery && matchesStatus && matchesCity && matchesSub
        }.let { list ->
            if (sortNewestFirst) list.sortedByDescending { it.createdAt?.seconds ?: 0L }
            else list.sortedBy { it.createdAt?.seconds ?: 0L }
        }
    }

    pendingAction?.let { action ->
        AdminConfirmActionDialog(
            title = action.title,
            message = "Confirm updating '${action.garage.garageName}' to ${action.targetStatus.label}. Business records are preserved.",
            confirmLabel = action.confirmLabel,
            isDestructive = action.isDestructive,
            requireReason = action.requireReason,
            onDismiss = { pendingAction = null },
            onConfirm = { reason ->
                onUpdateGarageStatus(
                    action.garage.id,
                    action.garage.garageName,
                    action.targetStatus,
                    reason,
                    action.notes
                )
                pendingAction = null
                selectedGarage = null
            }
        )
    }

    selectedGarage?.let { garage ->
        val owner = usersById[garage.ownerId]
        val sub = subsByGarage[garage.id]
        val garagePayments = payments.filter { it.garageId == garage.id }
        val garageLogs = auditLogs.filter { it.garageId == garage.id }
        // Note: collectionGroup members do not carry garageId field directly, so filter via owner/user match when available
        val garageUserIds = users.filter { it.garageId == garage.id }.map { it.uid }.toSet()
        val teamMembers = allMembers.filter { it.uid in garageUserIds }
        val staffCount = maxOf(teamMembers.count { it.parsedRole == UserRole.STAFF }, users.count { it.garageId == garage.id && it.parsedRole == UserRole.STAFF })
        val mechCount = maxOf(teamMembers.count { it.parsedRole == UserRole.MECHANIC }, users.count { it.garageId == garage.id && it.parsedRole == UserRole.MECHANIC })
        val helpCount = maxOf(teamMembers.count { it.parsedRole == UserRole.HELPER }, users.count { it.garageId == garage.id && it.parsedRole == UserRole.HELPER })

        var adminNotes by remember(garage.id) { mutableStateOf(garage.adminNotes) }

        ModalBottomSheet(
            onDismissRequest = { selectedGarage = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(garage.garageName, style = MaterialTheme.typography.headlineSmall, color = PrimaryNavy)
                        Text("${garage.city}, ${garage.state} • ${garage.parsedType.label}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    }
                    StatusBadge(
                        label = garage.parsedStatus.label,
                        tone = garageStatusTone(garage.parsedStatus)
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Text("Garage & Owner Details", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                    Spacer(modifier = Modifier.height(6.dp))
                    AdminDetailRow("Owner", owner?.fullName ?: garage.ownerId.take(16))
                    AdminDetailRow("Owner Email", owner?.email.orEmpty())
                    AdminDetailRow("Contact", garage.contactNumber)
                    AdminDetailRow("Address", "${garage.address}, ${garage.city}, ${garage.state} ${garage.pinCode}")
                    AdminDetailRow("Registered", formatTimestamp(garage.createdAt))
                    AdminDetailRow("Team", "$staffCount Staff • $mechCount Mech • $helpCount Helper")
                    AdminDetailRow("Plan", sub?.let { "${it.planName} (${it.parsedStatus.label})" } ?: "No subscription assigned")
                    if (garage.rejectionReason.isNotBlank()) {
                        AdminDetailRow("Last Reason", garage.rejectionReason)
                    }
                }

                ModernTextField(
                    value = adminNotes,
                    onValueChange = { adminNotes = it },
                    label = "Internal Admin Notes",
                    placeholder = "Notes visible only to platform admins...",
                    singleLine = false
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (garage.parsedStatus == RegistrationStatus.PENDING) {
                        PrimaryButton(
                            text = "Approve",
                            enabled = !isBusy,
                            onClick = {
                                pendingAction = PendingGarageAction(
                                    garage, RegistrationStatus.ACTIVE, "Approve Garage?",
                                    "Approve", false, false, adminNotes
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = "Reject",
                            enabled = !isBusy,
                            onClick = {
                                pendingAction = PendingGarageAction(
                                    garage, RegistrationStatus.REJECTED, "Reject Registration?",
                                    "Reject", true, true, adminNotes
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else if (garage.parsedStatus == RegistrationStatus.ACTIVE) {
                        SecondaryButton(
                            text = "Suspend Garage",
                            enabled = !isBusy,
                            onClick = {
                                pendingAction = PendingGarageAction(
                                    garage, RegistrationStatus.SUSPENDED, "Suspend Garage?",
                                    "Suspend", true, true, adminNotes
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = "Save Notes",
                            enabled = !isBusy,
                            onClick = {
                                onUpdateGarageStatus(garage.id, garage.garageName, garage.parsedStatus, garage.rejectionReason, adminNotes)
                                selectedGarage = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        PrimaryButton(
                            text = "Reactivate Garage",
                            enabled = !isBusy,
                            onClick = {
                                pendingAction = PendingGarageAction(
                                    garage, RegistrationStatus.ACTIVE, "Reactivate Garage?",
                                    "Reactivate", false, false, adminNotes
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Payment History (${garagePayments.size})", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                if (garagePayments.isEmpty()) {
                    Text("No verified payment records for this garage.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                } else {
                    garagePayments.take(5).forEach { p ->
                        AdminDetailRow("${p.currency} ${p.amount.toInt()} • ${p.planName}", "${p.parsedStatus.label} (${formatTimestamp(p.createdAt)})")
                    }
                }

                Text("Account Activity (${garageLogs.size})", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                if (garageLogs.isEmpty()) {
                    Text("No audit events linked to this garage yet.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                } else {
                    garageLogs.take(5).forEach { log ->
                        Text("• ${log.summary} (${formatTimestamp(log.createdAt)})", style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_garages_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
    ) {
        item {
            SectionHeader(
                eyebrow = "Tenant Directory",
                title = "Garage Management (${filteredGarages.size})",
                subtitle = "Suspending preserves all records. Permanent deletion is blocked.",
                actionLabel = if (sortNewestFirst) "Newest" else "Oldest",
                onActionClick = { sortNewestFirst = !sortNewestFirst }
            )
        }

        item {
            ModernTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search Garages",
                placeholder = "Name, owner, city, or phone...",
                leadingIcon = Icons.Outlined.Search,
                modifier = Modifier.testTag("admin_garage_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePillChip("All", statusFilter == null, { statusFilter = null })
                RegistrationStatus.entries.forEach { st ->
                    SelectablePillChip(st.label, statusFilter == st, { statusFilter = st })
                }
            }
        }

        if (cities.size > 2 || planOptions.size > 2) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cities.forEach { city ->
                        SelectablePillChip("City: $city", cityFilter == city, { cityFilter = city })
                    }
                    planOptions.filter { it != "All" }.forEach { plan ->
                        SelectablePillChip("Plan: $plan", subFilter == plan, {
                            subFilter = if (subFilter == plan) "All" else plan
                        })
                    }
                }
            }
        }

        if (filteredGarages.isEmpty()) {
            item {
                EmptyState(
                    title = "No Matching Garages",
                    message = "Adjust your search or status filters, or wait for new garage registrations.",
                    icon = Icons.Outlined.Business
                )
            }
        } else {
            items(filteredGarages, key = { it.id }) { garage ->
                val owner = usersById[garage.ownerId]
                val sub = subsByGarage[garage.id]
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_garage_row_${garage.id}"),
                    contentPadding = 14.dp,
                    onClick = { selectedGarage = garage }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(garage.garageName, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                            Text(
                                text = "${owner?.fullName ?: "Owner"} • ${garage.city} • ${garage.contactNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        StatusBadge(label = garage.parsedStatus.label, tone = garageStatusTone(garage.parsedStatus))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Plan: ${sub?.planName ?: "None"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Text(
                            text = "Joined ${formatTimestamp(garage.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                }
            }
        }
    }
}

private fun garageStatusTone(status: RegistrationStatus): BadgeTone = when (status) {
    RegistrationStatus.ACTIVE -> BadgeTone.SUCCESS
    RegistrationStatus.PENDING -> BadgeTone.WARNING
    RegistrationStatus.REJECTED -> BadgeTone.ERROR
    RegistrationStatus.SUSPENDED -> BadgeTone.INFO
}
