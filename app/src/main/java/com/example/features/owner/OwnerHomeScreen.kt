package com.example.features.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GarageFlowLogo
import com.example.core.widgets.GarageFlowLogoVariant
import com.example.core.widgets.GlassCard
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.DEFAULT_OWNER_WIDGET_ORDER
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreOwnerPreferences
import com.example.data.models.OwnerDashboardMetrics
import com.example.data.models.OwnerDateRange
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
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.SurfaceMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OwnerHomeScreen(
    garage: FirestoreGarage,
    ownerName: String,
    branches: List<FirestoreBranch>,
    selectedBranchId: String,
    selectedDateRange: OwnerDateRange,
    metrics: OwnerDashboardMetrics,
    preferences: FirestoreOwnerPreferences,
    unreadNotificationsCount: Int,
    isRefreshing: Boolean,
    bottomPadding: Dp,
    onRefresh: () -> Unit,
    onSelectBranch: (String) -> Unit,
    onSelectDateRange: (OwnerDateRange) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onSavePreferences: (FirestoreOwnerPreferences) -> Unit,
    onNavigateToOpsTab: (Int) -> Unit,       // 0=Jobs, 1=Customers, 2=Vehicles
    onNavigateToFinanceTab: (Int) -> Unit,   // 0=Inventory, 1=Invoices, 2=Expenses, 3=Reports
    onNavigateToAccessTab: () -> Unit,
    onQuickAddCustomer: () -> Unit,
    onQuickAddVehicle: () -> Unit,
    onQuickNewJobCard: () -> Unit,
    onQuickCreateInvoice: () -> Unit,
    onQuickRecordExpense: () -> Unit,
    onQuickAddPart: () -> Unit,
    modifier: Modifier = Modifier
) {
    var branchMenuExpanded by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val selectedBranchLabel = remember(branches, selectedBranchId) {
        if (selectedBranchId.isBlank()) "All Branches"
        else branches.firstOrNull { it.id == selectedBranchId }?.name ?: "All Branches"
    }

    val widgetOrder = remember(preferences.widgetOrder) {
        val base = preferences.widgetOrder.ifEmpty { DEFAULT_OWNER_WIDGET_ORDER }
        (base + DEFAULT_OWNER_WIDGET_ORDER.filterNot { it in base }).distinct()
    }
    val hidden = remember(preferences.hiddenWidgets) { preferences.hiddenWidgets.toSet() }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("owner_home_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = GarageFlowSpacing.sm,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
        ) {
            // Premium Owner Hero Header
            item(key = "owner_hero") {
                GlassCard(modifier = Modifier.fillMaxWidth(), highlightBlueGlow = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            GarageFlowLogo(variant = GarageFlowLogoVariant.MARK_ONLY, markSize = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = garage.garageName.ifBlank { "My Garage" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrimaryNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Owner • $ownerName",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                IconButton(
                                    onClick = onOpenNotifications,
                                    modifier = Modifier.testTag("owner_notifications_button")
                                ) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "Open notifications", tint = PrimaryNavy)
                                }
                                if (unreadNotificationsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 6.dp, end = 6.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(StatusError),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadNotificationsCount > 9) "9+" else unreadNotificationsCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("owner_settings_shortcut")
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Open garage settings", tint = PrimaryNavy)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (branches.size > 1) {
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    onClick = { branchMenuExpanded = true },
                                    shape = RoundedCornerShape(GarageFlowRadius.sm),
                                    color = ElectricBlueSoft,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("owner_branch_switcher")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Outlined.Store, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                        Text(selectedBranchLabel, style = MaterialTheme.typography.labelLarge, color = PrimaryNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                DropdownMenu(expanded = branchMenuExpanded, onDismissRequest = { branchMenuExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text("All Branches") },
                                        onClick = { branchMenuExpanded = false; onSelectBranch("") }
                                    )
                                    branches.forEach { b ->
                                        DropdownMenuItem(
                                            text = { Text(b.name) },
                                            onClick = { branchMenuExpanded = false; onSelectBranch(b.id) }
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(modifier = Modifier.weight(1f)) {
                                StatusBadge(
                                    label = if (branches.isEmpty()) "Main Branch" else branches.first().name,
                                    tone = BadgeTone.INFO,
                                    showDot = false
                                )
                            }
                        }
                        Surface(
                            onClick = { showCustomizeDialog = true },
                            shape = RoundedCornerShape(GarageFlowRadius.sm),
                            color = SurfaceMuted,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("owner_customize_widgets_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Tune, contentDescription = "Personalize widgets", tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                                Text("Widgets", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OwnerDateRange.entries.forEach { range ->
                            SelectablePillChip(
                                label = range.label,
                                selected = selectedDateRange == range,
                                onClick = { onSelectDateRange(range) },
                                modifier = Modifier.testTag("owner_range_${range.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Dynamic user-ordered & toggleable dashboard sections
            widgetOrder.filterNot { it in hidden }.forEach { widgetKey ->
                when (widgetKey) {
                    "quick_actions" -> item(key = "w_quick_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(eyebrow = "Actions", title = "Quick Actions", subtitle = "Instant access to daily garage tasks")
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickActionTile("Add Customer", Icons.Outlined.PersonAdd, onQuickAddCustomer, "qa_add_customer")
                                QuickActionTile("Add Vehicle", Icons.Outlined.DirectionsCar, onQuickAddVehicle, "qa_add_vehicle")
                                QuickActionTile("Vehicle Entry", Icons.AutoMirrored.Outlined.Assignment, onQuickNewJobCard, "qa_new_job")
                                QuickActionTile("Create Invoice", Icons.AutoMirrored.Outlined.ReceiptLong, onQuickCreateInvoice, "qa_create_invoice")
                                QuickActionTile("Add Expense", Icons.Outlined.AccountBalanceWallet, onQuickRecordExpense, "qa_add_expense")
                                QuickActionTile("Add Part", Icons.Outlined.Inventory2, onQuickAddPart, "qa_add_part")
                                QuickActionTile("Add Staff", Icons.Outlined.Groups, onNavigateToAccessTab, "qa_add_staff")
                                QuickActionTile("Reports", Icons.Outlined.Assessment, { onNavigateToFinanceTab(3) }, "qa_reports")
                            }
                        }
                    }

                    "overview" -> item(key = "w_overview") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(eyebrow = "Live Data", title = "Business Overview", subtitle = "Tap any metric card to inspect details")
                            val overviewCards = listOf(
                                Triple("Today's Revenue", formatMoney(metrics.todayCollectedRevenue), "Actual collected") to { onNavigateToFinanceTab(1) },
                                Triple("Monthly Revenue", formatMoney(metrics.monthlyCollectedRevenue), "Last 30d collected") to { onNavigateToFinanceTab(1) },
                                Triple("Total Vehicles", "${metrics.totalVehicles}", "Registered") to { onNavigateToOpsTab(2) },
                                Triple("In Garage", "${metrics.vehiclesInGarage}", "Active vehicles") to { onNavigateToOpsTab(0) },
                                Triple("Active Jobs", "${metrics.activeJobCards}", "Open job cards") to { onNavigateToOpsTab(0) },
                                Triple("Completed Jobs", "${metrics.completedJobs}", "Delivered") to { onNavigateToOpsTab(0) },
                                Triple("Pending Pay", formatMoney(metrics.pendingPayments), "${metrics.unpaidInvoicesCount} unpaid") to { onNavigateToFinanceTab(1) },
                                Triple("Customers", "${metrics.totalCustomers}", "Total profiles") to { onNavigateToOpsTab(1) },
                                Triple("Staff", "${metrics.availableStaff}", "Active") to onNavigateToAccessTab,
                                Triple("Mechanics", "${metrics.availableMechanics}", "Active") to onNavigateToAccessTab,
                                Triple("Helpers", "${metrics.availableHelpers}", "Active") to onNavigateToAccessTab
                            )
                            overviewCards.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { (triple, onClick) ->
                                        OwnerKpiCard(
                                            label = triple.first,
                                            value = triple.second,
                                            caption = triple.third,
                                            onClick = onClick,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    "daily_ops" -> item(key = "w_daily_ops") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            SectionHeader(eyebrow = "Today", title = "Daily Operations", subtitle = "Live status counts from active job cards")
                            Spacer(Modifier.height(8.dp))
                            val rows = listOf(
                                Triple("New Vehicle Arrivals", metrics.newArrivals, StatusInfo),
                                Triple("Inspection Pending", metrics.inspectionPending, StatusWarning),
                                Triple("Jobs In Progress", metrics.jobsInProgress, ElectricBlue),
                                Triple("Waiting for Parts", metrics.waitingForParts, StatusWarning),
                                Triple("Waiting for Approval", metrics.waitingForApproval, StatusWarning),
                                Triple("Ready for Delivery", metrics.readyForDelivery, StatusSuccess),
                                Triple("Overdue Jobs", metrics.overdueJobs, if (metrics.overdueJobs > 0) StatusError else SecondaryText)
                            )
                            rows.forEachIndexed { idx, (label, count, color) ->
                                if (idx > 0) HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToOpsTab(0) }
                                        .heightIn(min = 36.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MainText)
                                    Text(count.toString(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
                                }
                            }
                        }
                    }

                    "financials" -> item(key = "w_financials") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            SectionHeader(eyebrow = "Period: ${selectedDateRange.label}", title = "Financial Overview", subtitle = "Collected cash is strictly separated from uncollected balances")
                            Spacer(Modifier.height(10.dp))
                            val rows = listOf(
                                Triple("Collected Revenue", formatMoney(metrics.periodCollectedRevenue), "Actual cash received • ${BadgeTone.SUCCESS.name}"),
                                Triple("Total Expenses", formatMoney(metrics.totalExpenses), "Logged operating costs"),
                                Triple("Estimated Profit", formatMoney(metrics.estimatedOperatingProfit), "Estimated (Collected − Expenses)"),
                                Triple("Pending / Outstanding", formatMoney(metrics.outstandingBalances), "Uncollected invoice balances"),
                                Triple("Labour Income (Billed)", formatMoney(metrics.labourIncome), "Gross labour across period invoices"),
                                Triple("Parts Income (Billed)", formatMoney(metrics.partsIncome), "Gross parts across period invoices")
                            )
                            rows.forEachIndexed { idx, (label, value, caption) ->
                                if (idx > 0) HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToFinanceTab(3) },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                        Text(
                                            caption.replace(" • SUCCESS", ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SecondaryText
                                        )
                                    }
                                    Text(
                                        value,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (label.startsWith("Estimated Profit") && metrics.estimatedOperatingProfit < 0) StatusError else PrimaryNavy
                                    )
                                }
                            }
                        }
                    }

                    "alerts" -> item(key = "w_alerts") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            SectionHeader(eyebrow = "Attention", title = "Live Alerts (${metrics.alerts.size})", subtitle = "Computed from stock, jobs, invoices & subscription")
                            Spacer(Modifier.height(8.dp))
                            if (metrics.alerts.isEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusBadge("Healthy", BadgeTone.SUCCESS)
                                    Text("No urgent operational alerts right now.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                }
                            } else {
                                metrics.alerts.forEachIndexed { idx, alert ->
                                    if (idx > 0) HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 8.dp))
                                    val tone = when (alert.severity) {
                                        "HIGH" -> BadgeTone.ERROR
                                        "MEDIUM" -> BadgeTone.WARNING
                                        else -> BadgeTone.INFO
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = when (tone) {
                                                BadgeTone.ERROR -> StatusError
                                                BadgeTone.WARNING -> StatusWarning
                                                else -> StatusInfo
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(alert.title, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                            Text(alert.detail, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                        }
                                        StatusBadge(alert.severity, tone, showDot = false)
                                    }
                                }
                            }
                        }
                    }

                    "inventory" -> item(key = "w_inventory") {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth().clickable { onNavigateToFinanceTab(0) },
                            contentPadding = 16.dp
                        ) {
                            SectionHeader(eyebrow = "Stock", title = "Inventory Snapshot", subtitle = "Tap to manage spare parts & thresholds")
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OwnerKpiCard("Parts", "${metrics.totalParts}", "${metrics.availableStockQty} units", { onNavigateToFinanceTab(0) }, Modifier.weight(1f))
                                OwnerKpiCard("Low / Out", "${metrics.lowStockCount} / ${metrics.outOfStockCount}", "Alerts", { onNavigateToFinanceTab(0) }, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Inventory Valuation (at unit cost)", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                Text(formatMoney(metrics.inventoryValuation), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        CustomizeWidgetsDialog(
            order = widgetOrder,
            hidden = hidden,
            onDismiss = { showCustomizeDialog = false },
            onSave = { newOrder, newHidden ->
                onSavePreferences(preferences.copy(widgetOrder = newOrder, hiddenWidgets = newHidden.toList()))
                showCustomizeDialog = false
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(GarageFlowRadius.sm),
        color = CardSurface,
        modifier = Modifier
            .border(0.75.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = ElectricBlue, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
        }
    }
}

@Composable
private fun OwnerKpiCard(
    label: String,
    value: String,
    caption: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.clickable(onClick = onClick),
        contentPadding = 14.dp
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(caption, style = MaterialTheme.typography.labelSmall, color = SecondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CustomizeWidgetsDialog(
    order: List<String>,
    hidden: Set<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>, Set<String>) -> Unit
) {
    var localOrder by remember { mutableStateOf(order) }
    var localHidden by remember { mutableStateOf(hidden) }

    val labelMap = mapOf(
        "quick_actions" to "Quick Actions",
        "overview" to "Business Overview (11 KPIs)",
        "daily_ops" to "Daily Operations",
        "financials" to "Financial Overview",
        "alerts" to "Live Alerts",
        "inventory" to "Inventory Snapshot"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Personalize Dashboard", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Show, hide, or reorder your Owner Dashboard sections. Preferences sync to Firestore.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                localOrder.forEachIndexed { idx, key ->
                    val visible = key !in localHidden
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(SurfaceMuted)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(labelMap[key] ?: key, style = MaterialTheme.typography.titleSmall, color = MainText)
                        }
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val copy = localOrder.toMutableList()
                                    val prev = copy[idx - 1]
                                    copy[idx - 1] = copy[idx]
                                    copy[idx] = prev
                                    localOrder = copy
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            onClick = {
                                if (idx < localOrder.lastIndex) {
                                    val copy = localOrder.toMutableList()
                                    val next = copy[idx + 1]
                                    copy[idx + 1] = copy[idx]
                                    copy[idx] = next
                                    localOrder = copy
                                }
                            },
                            enabled = idx < localOrder.lastIndex
                        ) {
                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                        }
                        Switch(
                            checked = visible,
                            onCheckedChange = { show ->
                                localHidden = if (show) localHidden - key else localHidden + key
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue)
                        )
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            TextButton(
                onClick = { onSave(localOrder, localHidden) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("save_widget_preferences")
            ) {
                Text("Save Layout", color = ElectricBlue, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
