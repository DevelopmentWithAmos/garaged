package com.example.features.rbac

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.auth.AuthorizationService
import com.example.core.auth.MechanicSpecialization
import com.example.core.auth.Permission
import com.example.core.auth.StaffDesignation
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.AuthSessionState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.RoleHelperAccent
import com.example.ui.theme.RoleMechanicAccent
import com.example.ui.theme.RoleStaffAccent
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusSuccess

private data class StaffModuleItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val requiredAny: List<Permission>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffDashboardScreen(
    session: AuthSessionState.ActiveSession,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val ctx = session.authContext
    val designation = StaffDesignation.safeParse(session.member?.designation)

    val allModules = listOf(
        StaffModuleItem(
            title = "Customers",
            subtitle = "View, register, or update customer records.",
            icon = Icons.Outlined.PeopleOutline,
            requiredAny = listOf(Permission.CUSTOMER_VIEW)
        ),
        StaffModuleItem(
            title = "Vehicles",
            subtitle = "Check in vehicles and inspect service history.",
            icon = Icons.Outlined.DirectionsCar,
            requiredAny = listOf(Permission.VEHICLE_VIEW)
        ),
        StaffModuleItem(
            title = "Job Cards",
            subtitle = "Open and coordinate active repair orders.",
            icon = Icons.AutoMirrored.Outlined.Assignment,
            requiredAny = listOf(Permission.JOBCARD_VIEW)
        ),
        StaffModuleItem(
            title = "Services & Packages",
            subtitle = "Browse catalog services, checklists, and packages.",
            icon = Icons.Outlined.Build,
            requiredAny = listOf(Permission.SERVICE_VIEW)
        ),
        StaffModuleItem(
            title = "Inventory",
            subtitle = "Review spare parts stock and requests.",
            icon = Icons.Outlined.Inventory2,
            requiredAny = listOf(Permission.INVENTORY_VIEW)
        ),
        StaffModuleItem(
            title = "Billing & Payments",
            subtitle = "Prepare invoices and track payments.",
            icon = Icons.AutoMirrored.Outlined.ReceiptLong,
            requiredAny = listOf(Permission.INVOICE_VIEW, Permission.PAYMENT_RECORD)
        ),
        StaffModuleItem(
            title = "Operational Reports",
            subtitle = "View daily service and bay throughput.",
            icon = Icons.Outlined.Summarize,
            requiredAny = listOf(Permission.REPORTS_VIEW)
        )
    )

    val allowedModules = allModules.filter { AuthorizationService.hasAnyPermission(ctx, it.requiredAny) }
    val restrictedModules = allModules.filter { !AuthorizationService.hasAnyPermission(ctx, it.requiredAny) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("staff_dashboard_list"),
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
                            text = "FRONT DESK & OPERATIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoleStaffAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Text(
                            text = session.garage?.garageName ?: "Garage Team",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(label = designation.label, tone = BadgeTone.INFO)
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        label = "${ctx.permissions.size} permissions granted",
                        tone = BadgeTone.SUCCESS,
                        showDot = false
                    )
                    StatusBadge(
                        label = "${allowedModules.size} modules accessible",
                        tone = BadgeTone.NEUTRAL,
                        showDot = false
                    )
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Authorized Modules",
                title = "Your Workspace",
                subtitle = "Rendered dynamically from your Owner-assigned permissions."
            )
        }

        if (allowedModules.isEmpty()) {
            item {
                EmptyState(
                    title = "No Modules Assigned Yet",
                    message = "Ask your garage Owner to grant operational permissions in the Permission Editor."
                )
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    allowedModules.forEach { module ->
                        OperationalModuleCard(
                            title = module.title,
                            subtitle = module.subtitle,
                            icon = module.icon,
                            statusLabel = "Ready",
                            badgeTone = BadgeTone.INFO,
                            accent = RoleStaffAccent
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Access Control",
                title = "Restricted Areas",
                subtitle = "These modules stay hidden/locked unless permitted."
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                restrictedModules.forEach { module ->
                    RestrictedNoticeRow(
                        title = module.title,
                        reason = "Not enabled for your account permissions."
                    )
                }
                RestrictedNoticeRow(
                    title = "Role & Permission Management",
                    reason = "Reserved for Garage Owner and Platform Admin."
                )
                RestrictedNoticeRow(
                    title = "Financial Reports & Salaries",
                    reason = "Restricted to authorized Owner accounts."
                )
            }
        }
    }
}

@Composable
fun MechanicDashboardScreen(
    session: AuthSessionState.ActiveSession,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val specialization = MechanicSpecialization.safeParse(session.member?.specialization)
    val ctx = session.authContext

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("mechanic_dashboard_list"),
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
                            text = "BAY TECHNICIAN WORKSPACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoleMechanicAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Text(
                            text = session.garage?.garageName ?: "Assigned Workshop",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(label = specialization.label, tone = BadgeTone.SUCCESS)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Focused view for assigned repair orders, diagnosis checklists, inspection photos, and spare-part requests.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MainText
                )
            }
        }

        item {
            SectionHeader(
                eyebrow = "Assigned Queue",
                title = "Your Repair Bays",
                subtitle = "No fabricated jobs — live queue connects when Job Cards launch."
            )
        }

        item {
            EmptyState(
                title = "No Assigned Job Cards",
                message = "Assigned vehicle diagnostics, checklists, and completion actions will appear here once dispatched by your Owner or Service Advisor.",
                icon = Icons.Outlined.Engineering
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (AuthorizationService.hasPermission(ctx, Permission.JOBCARD_VIEW)) {
                    OperationalModuleCard(
                        title = "Assigned Job Cards",
                        subtitle = "View complaints, tasks, and assigned vehicle details.",
                        icon = Icons.AutoMirrored.Outlined.Assignment,
                        statusLabel = "0 Assigned",
                        badgeTone = BadgeTone.NEUTRAL,
                        accent = RoleMechanicAccent
                    )
                }
                if (AuthorizationService.hasPermission(ctx, Permission.JOBCARD_UPDATE)) {
                    OperationalModuleCard(
                        title = "Diagnosis & Checklists",
                        subtitle = "Log repair notes, findings, and service progress.",
                        icon = Icons.Outlined.Build,
                        statusLabel = "Enabled",
                        badgeTone = BadgeTone.SUCCESS,
                        accent = ElectricBlue
                    )
                }
                if (AuthorizationService.hasPermission(ctx, Permission.INVENTORY_VIEW)) {
                    OperationalModuleCard(
                        title = "Spare Parts Requests",
                        subtitle = "Check availability and request needed parts for assigned jobs.",
                        icon = Icons.Outlined.Inventory2,
                        statusLabel = "Enabled",
                        badgeTone = BadgeTone.INFO,
                        accent = StatusSuccess
                    )
                }
            }
        }

        item {
            SectionHeader(eyebrow = "Access Control", title = "Restricted Modules")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RestrictedNoticeRow("Invoices & Payment Collection", "Billing is restricted from technician accounts.")
                RestrictedNoticeRow("Staff, Salaries & Garage Settings", "Only Garage Owner can manage team governance.")
            }
        }
    }
}

@Composable
fun HelperDashboardScreen(
    session: AuthSessionState.ActiveSession,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("helper_dashboard_list"),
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
                            text = "SUPPORT & PREP QUEUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoleHelperAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Text(
                            text = session.garage?.garageName ?: "Garage Floor",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(label = "Helper", tone = BadgeTone.WARNING)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Quick task checklist for bay preparation, parts collection, vehicle movement, and tool checkout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MainText
                )
            }
        }

        item {
            EmptyState(
                title = "Task Queue Is Clear",
                message = "Assigned prep, wash, pickup, and bay support tasks will appear here as soon as they are dispatched.",
                icon = Icons.Outlined.TaskAlt
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OperationalModuleCard(
                    title = "Assigned Support Tasks",
                    subtitle = "Confirm vehicle prep, wash, and bay readiness tasks.",
                    icon = Icons.Outlined.CheckCircle,
                    statusLabel = "0 Open",
                    accent = RoleHelperAccent
                )
                OperationalModuleCard(
                    title = "Parts Pickup & Tool Checkout",
                    subtitle = "Assist mechanics with authorized bay tools and parts movement.",
                    icon = Icons.Outlined.Handyman,
                    statusLabel = "Ready",
                    accent = ElectricBlue
                )
                OperationalModuleCard(
                    title = "Vehicle Movement Queue",
                    subtitle = "Move vehicles between intake, service bay, and delivery zone.",
                    icon = Icons.Outlined.LocalShipping,
                    statusLabel = "Ready",
                    accent = StatusSuccess
                )
            }
        }

        item {
            SectionHeader(eyebrow = "Access Control", title = "Restricted Modules")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RestrictedNoticeRow("Repair Diagnosis & Pricing", "Only Mechanics and Advisors modify repair diagnosis.")
                RestrictedNoticeRow("Billing, Reports & Admin Tools", "Restricted from Helper accounts.")
            }
        }
    }
}
