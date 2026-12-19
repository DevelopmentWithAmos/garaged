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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PauseCircleOutline
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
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
import com.example.core.widgets.GlassCard
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.AdminDateFilter
import com.example.data.models.AdminOverviewMetrics
import com.example.features.rbac.RbacMetricCard
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.util.Locale

private fun formatMoney(currency: String, amount: Double): String {
    val symbol = when (currency.uppercase()) {
        "INR" -> "₹"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "$currency "
    }
    return String.format(Locale.getDefault(), "%s%,.0f", symbol, amount)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOverviewScreen(
    metrics: AdminOverviewMetrics,
    dateFilter: AdminDateFilter,
    maintenanceMode: Boolean,
    openTicketsCount: Int,
    onSelectDateFilter: (AdminDateFilter, Long?, Long?) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var showCustomPicker by remember { mutableStateOf(false) }

    if (showCustomPicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showCustomPicker = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedStartDateMillis != null && pickerState.selectedEndDateMillis != null,
                    onClick = {
                        onSelectDateFilter(
                            AdminDateFilter.CUSTOM,
                            pickerState.selectedStartDateMillis,
                            pickerState.selectedEndDateMillis
                        )
                        showCustomPicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.weight(1f))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_overview_list"),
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
                            text = "PLATFORM COMMAND CENTER",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "GarageFlow Admin",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Text(
                            text = "Live Firestore analytics — zero fabricated figures.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(
                        label = if (maintenanceMode) "Maintenance ON" else "Platform Live",
                        tone = if (maintenanceMode) BadgeTone.WARNING else BadgeTone.SUCCESS
                    )
                }
                if (openTicketsCount > 0 || metrics.pendingGarages > 0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = buildString {
                            if (metrics.pendingGarages > 0) append("${metrics.pendingGarages} garage approval(s) waiting")
                            if (metrics.pendingGarages > 0 && openTicketsCount > 0) append(" • ")
                            if (openTicketsCount > 0) append("$openTicketsCount open support ticket(s)")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MainText
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdminDateFilter.entries.forEach { filter ->
                    SelectablePillChip(
                        label = filter.label,
                        selected = dateFilter == filter,
                        onClick = {
                            if (filter == AdminDateFilter.CUSTOM) {
                                showCustomPicker = true
                            } else {
                                onSelectDateFilter(filter, null, null)
                            }
                        },
                        modifier = Modifier.testTag("admin_date_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Platform Overview",
                title = "Garages, Teams & Subscriptions",
                subtitle = "Aggregated live from registered Firestore collections."
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard("Total Garages", "${metrics.totalGarages}", Icons.Outlined.Business, Modifier.weight(1f), PrimaryNavy, highlight = true)
                RbacMetricCard("Active Garages", "${metrics.activeGarages}", Icons.Outlined.CheckCircle, Modifier.weight(1f), StatusSuccess)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard("Inactive / Susp.", "${metrics.inactiveGarages}", Icons.Outlined.PauseCircleOutline, Modifier.weight(1f), StatusError)
                RbacMetricCard("Pending Approval", "${metrics.pendingGarages}", Icons.Outlined.HourglassTop, Modifier.weight(1f), StatusWarning)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard("Rejected Reg.", "${metrics.rejectedGarages}", Icons.Outlined.Cancel, Modifier.weight(1f), StatusError)
                RbacMetricCard("Total Owners", "${metrics.totalOwners}", Icons.Outlined.VerifiedUser, Modifier.weight(1f), ElectricBlue)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard("Total Staff", "${metrics.totalStaff}", Icons.Outlined.Group, Modifier.weight(1f), PrimaryNavy)
                RbacMetricCard("Total Mechanics", "${metrics.totalMechanics}", Icons.Outlined.Engineering, Modifier.weight(1f), StatusSuccess)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard("Total Helpers", "${metrics.totalHelpers}", Icons.Outlined.Handyman, Modifier.weight(1f), StatusWarning)
                RbacMetricCard("Active Subs", "${metrics.activeSubscriptions}", Icons.AutoMirrored.Outlined.TrendingUp, Modifier.weight(1f), ElectricBlue)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard("Trial Subs", "${metrics.trialSubscriptions}", Icons.Outlined.DateRange, Modifier.weight(1f), StatusWarning)
                RbacMetricCard("Expired Subs", "${metrics.expiredSubscriptions}", Icons.Outlined.WarningAmber, Modifier.weight(1f), StatusError)
            }
        }

        item {
            SectionHeader(
                eyebrow = "Financial Overview",
                title = "Revenue Breakdown (${metrics.currency})",
                subtitle = "Actual collected revenue is strictly separated from pending payments and projected MRR/YRR."
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard(
                    label = "Collected Revenue",
                    value = formatMoney(metrics.currency, metrics.totalCollectedRevenue),
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accent = StatusSuccess,
                    footnote = "Actual",
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Today Collected",
                    value = formatMoney(metrics.currency, metrics.todayRevenue),
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    accent = StatusSuccess,
                    footnote = "Actual",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard(
                    label = "Monthly Rec. (MRR)",
                    value = formatMoney(metrics.currency, metrics.monthlyRecurringRevenue),
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    accent = ElectricBlue,
                    footnote = "Projected",
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Yearly Rec. (YRR)",
                    value = formatMoney(metrics.currency, metrics.yearlyRecurringRevenue),
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    accent = PrimaryNavy,
                    footnote = "Projected",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard(
                    label = "Pending Payments",
                    value = formatMoney(metrics.currency, metrics.pendingPaymentsAmount),
                    icon = Icons.Outlined.PendingActions,
                    accent = StatusWarning,
                    footnote = "Uncollected",
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Failed Payments",
                    value = "${metrics.failedPaymentsCount}",
                    icon = Icons.Outlined.ErrorOutline,
                    accent = StatusError,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RbacMetricCard(
                    label = "Refunds Issued",
                    value = formatMoney(metrics.currency, metrics.refundsAmount),
                    icon = Icons.Outlined.Refresh,
                    accent = StatusError,
                    modifier = Modifier.weight(1f)
                )
                RbacMetricCard(
                    label = "Cancellations",
                    value = "${metrics.cancelledSubscriptions}",
                    icon = Icons.Outlined.Cancel,
                    accent = SecondaryText,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(
                eyebrow = "Analytics (${dateFilter.label})",
                title = "Growth & Distribution Charts"
            )
        }

        item {
            AdminGrowthBarChart(
                title = "Garage Registration Growth",
                subtitle = "New garages created across selected window.",
                points = metrics.garageGrowthPoints,
                barColor = ElectricBlue
            )
        }

        item {
            AdminDonutBreakdownCard(
                title = "Active vs Inactive Garages",
                subtitle = "Current garage registration lifecycle breakdown.",
                segments = listOf(
                    DonutSegment("Active", metrics.activeGarages, StatusSuccess),
                    DonutSegment("Pending", metrics.pendingGarages, StatusWarning),
                    DonutSegment("Suspended", metrics.suspendedGarages, ElectricBlue),
                    DonutSegment("Rejected", metrics.rejectedGarages, StatusError)
                )
            )
        }

        item {
            AdminGrowthBarChart(
                title = "Monthly Subscription Revenue",
                subtitle = "Verified succeeded payments over the past 6 months.",
                points = metrics.monthlyRevenuePoints,
                barColor = StatusSuccess,
                emptyMessage = "No verified payments recorded yet.",
                valueFormatter = { if (it >= 1000f) "${(it / 1000f).toInt()}k" else it.toInt().toString() }
            )
        }

        item {
            AdminHorizontalDistributionCard(
                title = "Subscription Plan Distribution",
                subtitle = "Active & trial garages grouped by assigned plan.",
                items = metrics.planDistribution,
                barColor = PrimaryNavy
            )
        }

        item {
            AdminGrowthBarChart(
                title = "New User Registrations",
                subtitle = "New accounts created across selected window.",
                points = metrics.userGrowthPoints,
                barColor = PrimaryNavy
            )
        }
    }
}
