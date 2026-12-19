package com.example.features.rbac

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.auth.AuthorizationService
import com.example.core.auth.Permission
import com.example.core.auth.RbacRoutes
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.AuthSessionState
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvitation
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePermissionLog
import com.example.data.models.InvitationStatus
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun AdminDashboardScreen(
    session: AuthSessionState.ActiveSession,
    garages: List<FirestoreGarage>,
    auditLogs: List<FirestoreAuditLog>,
    isUpdatingGarage: Boolean,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onUpdateGarageStatus: (garageId: String, status: RegistrationStatus, garageName: String) -> Unit,
    onOpenRoute: (String) -> Unit,
    onOpenAccountSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCount = garages.count { it.parsedStatus == RegistrationStatus.ACTIVE }
    val pendingCount = garages.count { it.parsedStatus == RegistrationStatus.PENDING }
    val rejectedCount = garages.count { it.parsedStatus == RegistrationStatus.REJECTED }
    val distinctOwners = garages.map { it.ownerId }.filter { it.isNotBlank() }.toSet().size

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_dashboard_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), highlightBlueGlow = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PLATFORM AUTHORITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "GarageFlow Command",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(label = "Admin", tone = BadgeTone.INFO)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "All garage approvals, status toggles, and permission changes are tracked in immutable audit logs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MainText
                )
            }
        }

        item {
            SectionHeader(
                eyebrow = "Live Platform Counts",
                title = "Tenant Overview",
                subtitle = "Synced in real time from Firestore."
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RbacMetricCard(
                    label = "Total Garages",
                    value = garages.size.toString(),
                    icon = Icons.Outlined.Business,
                    accent = PrimaryNavy,
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Active Garages",
                    value = activeCount.toString(),
                    icon = Icons.Outlined.CheckCircle,
                    accent = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RbacMetricCard(
                    label = "Pending Approvals",
                    value = pendingCount.toString(),
                    icon = Icons.Outlined.HourglassTop,
                    accent = StatusWarning,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Inactive / Rejected",
                    value = rejectedCount.toString(),
                    icon = Icons.Outlined.WarningAmber,
                    accent = StatusError,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RbacMetricCard(
                    label = "Registered Owners",
                    value = distinctOwners.toString(),
                    icon = Icons.Outlined.VerifiedUser,
                    accent = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Audit Events",
                    value = auditLogs.size.toString(),
                    icon = Icons.Outlined.History,
                    accent = PrimaryNavy,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                eyebrow = "Garage Governance",
                title = "Registrations & Approvals (${garages.size})",
                subtitle = "Approve, reject, activate, or deactivate tenant garages."
            )
        }

        if (garages.isEmpty()) {
            item {
                EmptyState(
                    title = "No Garage Registrations Yet",
                    message = "New owner onboarding requests appear here in real time for platform review.",
                    icon = Icons.Outlined.AdminPanelSettings
                )
            }
        } else {
            items(garages, key = { it.id }) { garage ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_garage_card_${garage.id}"),
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = garage.garageName,
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryNavy
                            )
                            Text(
                                text = "${garage.city}, ${garage.state} • ${garage.parsedType.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        StatusBadge(
                            label = garage.parsedStatus.label,
                            tone = when (garage.parsedStatus) {
                                RegistrationStatus.ACTIVE -> BadgeTone.SUCCESS
                                RegistrationStatus.PENDING -> BadgeTone.WARNING
                                RegistrationStatus.REJECTED -> BadgeTone.ERROR
                                RegistrationStatus.SUSPENDED -> BadgeTone.INFO
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (garage.parsedStatus) {
                            RegistrationStatus.PENDING -> {
                                PrimaryButton(
                                    text = "Approve",
                                    enabled = !isUpdatingGarage,
                                    onClick = { onUpdateGarageStatus(garage.id, RegistrationStatus.ACTIVE, garage.garageName) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_garage_${garage.id}")
                                )
                                SecondaryButton(
                                    text = "Reject",
                                    enabled = !isUpdatingGarage,
                                    onClick = { onUpdateGarageStatus(garage.id, RegistrationStatus.REJECTED, garage.garageName) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reject_garage_${garage.id}")
                                )
                            }
                            RegistrationStatus.ACTIVE -> {
                                SecondaryButton(
                                    text = "Deactivate",
                                    enabled = !isUpdatingGarage,
                                    onClick = { onUpdateGarageStatus(garage.id, RegistrationStatus.REJECTED, garage.garageName) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            RegistrationStatus.REJECTED, RegistrationStatus.SUSPENDED -> {
                                PrimaryButton(
                                    text = "Reactivate Garage",
                                    enabled = !isUpdatingGarage,
                                    onClick = { onUpdateGarageStatus(garage.id, RegistrationStatus.ACTIVE, garage.garageName) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Upcoming Modules",
                title = "Platform Services",
                subtitle = "No fabricated metrics — shown as planned until connected."
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OperationalModuleCard(
                    title = "Subscriptions & SaaS Revenue",
                    subtitle = "Billing plan provisioning and platform MRR reporting.",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    statusLabel = "Planned",
                    accent = ElectricBlue
                )
                OperationalModuleCard(
                    title = "Audit & Security Logs",
                    subtitle = "${auditLogs.size} recorded governance event(s).",
                    icon = Icons.Outlined.Security,
                    statusLabel = "Live",
                    badgeTone = BadgeTone.SUCCESS,
                    accent = PrimaryNavy,
                    onClick = { onOpenRoute(RbacRoutes.ROUTE_AUDIT_LOGS) },
                    testTag = "admin_open_audit_card"
                )
                OperationalModuleCard(
                    title = "Account & Governance Sheet",
                    subtitle = "Manage session, refresh verification, or invite garage team.",
                    icon = Icons.Outlined.Tune,
                    statusLabel = "Open",
                    badgeTone = BadgeTone.INFO,
                    accent = ElectricBlue,
                    onClick = onOpenAccountSheet
                )
            }
        }

        if (auditLogs.isNotEmpty()) {
            item {
                SectionHeader(
                    eyebrow = "Recent Activity",
                    title = "Latest Audit Events",
                    actionLabel = "View All",
                    onActionClick = { onOpenRoute(RbacRoutes.ROUTE_AUDIT_LOGS) }
                )
            }
            items(auditLogs.take(4), key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = log.action.replace("_", " "),
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryNavy
                        )
                        Text(
                            text = formatTimestamp(log.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = log.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MainText
                    )
                }
            }
        }
    }
}

@Composable
fun OwnerDashboardScreen(
    session: AuthSessionState.ActiveSession,
    members: List<FirestoreGarageMember>,
    invitations: List<FirestoreGarageInvitation>,
    permissionLogs: List<FirestorePermissionLog>,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenRoute: (String) -> Unit,
    onOpenAccountSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeMembers = members.count { it.active }
    val pendingInvites = invitations.count { it.parsedStatus == InvitationStatus.PENDING }
    val staffCount = members.count { it.parsedRole == UserRole.STAFF }
    val mechanicCount = members.count { it.parsedRole == UserRole.MECHANIC }
    val helperCount = members.count { it.parsedRole == UserRole.HELPER }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("owner_dashboard_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), highlightBlueGlow = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GARAGE OWNER WORKSPACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = session.garage?.garageName ?: "My Garage",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        val loc = session.garage?.let { "${it.city}, ${it.state} • ${it.parsedType.label}" } ?: "Active Garage"
                        Text(
                            text = loc,
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(
                        label = session.garage?.parsedStatus?.label ?: "Active",
                        tone = BadgeTone.SUCCESS
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (AuthorizationService.canAccessRoute(session.authContext, RbacRoutes.ROUTE_OWNER_PERMISSIONS)) {
                        PrimaryButton(
                            text = "Permissions",
                            leadingIcon = Icons.Outlined.LockReset,
                            onClick = { onOpenRoute(RbacRoutes.ROUTE_OWNER_PERMISSIONS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("owner_open_permissions_button")
                        )
                    }
                    SecondaryButton(
                        text = "Invite Team",
                        leadingIcon = Icons.Outlined.PersonAdd,
                        onClick = onOpenAccountSheet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("owner_invite_team_button")
                    )
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Team & Access",
                title = "Live Garage Pulse",
                subtitle = "Real counts from your Firestore garage tenant."
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RbacMetricCard(
                    label = "Active Members",
                    value = activeMembers.toString(),
                    icon = Icons.Outlined.Group,
                    accent = ElectricBlue,
                    footnote = "${members.size} total",
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Pending Invites",
                    value = pendingInvites.toString(),
                    icon = Icons.Outlined.PersonAdd,
                    accent = StatusWarning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RbacMetricCard(
                    label = "Staff / Mech / Help",
                    value = "$staffCount / $mechanicCount / $helperCount",
                    icon = Icons.Outlined.VerifiedUser,
                    accent = PrimaryNavy,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Permission Edits",
                    value = permissionLogs.size.toString(),
                    icon = Icons.Outlined.History,
                    accent = StatusSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                eyebrow = "Garage Modules",
                title = "Operations Overview",
                subtitle = "Live RBAC modules active now; workshop KPIs populate once Job Cards & Billing are built."
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OperationalModuleCard(
                    title = "Role & Permission Editor",
                    subtitle = "Configure Staff, Mechanic, and Helper access with audit history.",
                    icon = Icons.Outlined.LockReset,
                    statusLabel = "Live",
                    badgeTone = BadgeTone.SUCCESS,
                    accent = ElectricBlue,
                    onClick = { onOpenRoute(RbacRoutes.ROUTE_OWNER_PERMISSIONS) },
                    testTag = "owner_permission_editor_card"
                )
                OperationalModuleCard(
                    title = "Audit & Activity Logs",
                    subtitle = "Review immutable permission changes and team events.",
                    icon = Icons.Outlined.History,
                    statusLabel = "Live",
                    badgeTone = BadgeTone.SUCCESS,
                    accent = PrimaryNavy,
                    onClick = { onOpenRoute(RbacRoutes.ROUTE_AUDIT_LOGS) }
                )
                OperationalModuleCard(
                    title = "Vehicles & Active Job Cards",
                    subtitle = "No job cards recorded yet. Module ready for next phase.",
                    icon = Icons.Outlined.DirectionsCar,
                    statusLabel = "Planned",
                    accent = ElectricBlue
                )
                OperationalModuleCard(
                    title = "Inventory & Low-Stock Alerts",
                    subtitle = "No spare parts SKUs tracked yet.",
                    icon = Icons.Outlined.Inventory2,
                    statusLabel = "Planned",
                    accent = StatusWarning
                )
                OperationalModuleCard(
                    title = "Invoices, Payments & Revenue",
                    subtitle = "Revenue figures remain blank until invoices are recorded.",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    statusLabel = "Planned",
                    accent = StatusSuccess
                )
            }
        }
    }
}
