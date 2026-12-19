package com.example.features.customers

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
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
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.CustomerAnalyticsCalculator
import com.example.data.models.CustomerFilter
import com.example.data.models.CustomerSegment
import com.example.data.models.CustomerSortOption
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreVehicle
import com.example.features.owner.formatMoney
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val PAGE_SIZE = 20

private fun shortDate(ms: Long): String =
    if (ms <= 0L) "No visits" else SimpleDateFormat("dd MMM yy", Locale.getDefault()).format(Date(ms))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomerManagementScreen(
    customers: List<FirestoreCustomer>,
    vehicles: List<FirestoreVehicle>,
    jobCards: List<FirestoreJobCard>,
    invoices: List<FirestoreGarageInvoice>,
    canCreate: Boolean,
    canImport: Boolean,
    canExport: Boolean,
    isRefreshing: Boolean,
    bottomPadding: Dp,
    onRefresh: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenCsvTools: () -> Unit,
    onOpenCustomerProfile: (FirestoreCustomer) -> Unit,
    modifier: Modifier = Modifier
) {
    val nowMs = remember(customers, jobCards, invoices) { System.currentTimeMillis() }
    val profiles = remember(customers, vehicles, jobCards, invoices, nowMs) {
        CustomerAnalyticsCalculator.computeProfiles(customers, vehicles, jobCards, invoices, nowMs)
    }
    val summary = remember(profiles, nowMs) {
        CustomerAnalyticsCalculator.dashboardSummary(profiles, nowMs)
    }

    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CustomerFilter.ALL) }
    var sortOption by remember { mutableStateOf(CustomerSortOption.RECENT) }
    var visibleCount by remember { mutableIntStateOf(PAGE_SIZE) }

    val filtered = remember(profiles, searchQuery, filter, sortOption, nowMs) {
        val q = searchQuery.trim().lowercase()
        val monthAgoMs = nowMs - TimeUnit.DAYS.toMillis(30)

        profiles.filter { p ->
            val c = p.customer
            val matchesFilter = when (filter) {
                CustomerFilter.ALL -> !c.archived
                CustomerFilter.NEW -> !c.archived && CustomerSegment.NEW in p.segments
                CustomerFilter.RETURNING -> !c.archived && CustomerSegment.RETURNING in p.segments
                CustomerFilter.REGULAR -> !c.archived && CustomerSegment.REGULAR in p.segments
                CustomerFilter.PENDING_PAYMENT -> !c.archived && CustomerSegment.PENDING_PAYMENT in p.segments
                CustomerFilter.SERVICE_DUE -> !c.archived && CustomerSegment.SERVICE_DUE in p.segments
                CustomerFilter.INACTIVE -> !c.archived && CustomerSegment.INACTIVE in p.segments
                CustomerFilter.RECENTLY_ADDED -> !c.archived && (c.createdAt?.toDate()?.time ?: nowMs) >= monthAgoMs
                CustomerFilter.INCOMPLETE -> !c.archived && p.incompleteFields.isNotEmpty()
                CustomerFilter.ARCHIVED -> c.archived
            }
            if (!matchesFilter) return@filter false
            if (q.isBlank()) return@filter true
            c.fullName.lowercase().contains(q) ||
                c.phone.lowercase().contains(q) ||
                c.effectiveNormalizedMobile.lowercase().contains(q) ||
                c.email.lowercase().contains(q) ||
                c.effectiveCustomerId.lowercase().contains(q) ||
                p.vehicles.any { it.regNumber.lowercase().contains(q) }
        }.let { list ->
            when (sortOption) {
                CustomerSortOption.RECENT -> list.sortedByDescending { it.customer.createdAt?.toDate()?.time ?: 0L }
                CustomerSortOption.NAME_ASC -> list.sortedBy { it.customer.fullName.lowercase() }
                CustomerSortOption.MOST_VISITS -> list.sortedByDescending { it.totalVisits }
                CustomerSortOption.HIGHEST_PENDING -> list.sortedByDescending { it.outstandingBalance }
                CustomerSortOption.LAST_VISIT -> list.sortedByDescending { it.lastVisitMs }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("customer_mgmt_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            item(key = "cust_summary_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CustomerMetricCard("Total", "${summary.totalCustomers}", Modifier.weight(1f)) { filter = CustomerFilter.ALL }
                        CustomerMetricCard("New (30d)", "${summary.newThisMonth}", Modifier.weight(1f)) { filter = CustomerFilter.NEW }
                        CustomerMetricCard("Returning", "${summary.returningCustomers}", Modifier.weight(1f)) { filter = CustomerFilter.RETURNING }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CustomerMetricCard("Active Veh", "${summary.activeVehicleCustomers}", Modifier.weight(1f)) { filter = CustomerFilter.ALL }
                        CustomerMetricCard("Pending Pay", "${summary.pendingPaymentCustomers}", Modifier.weight(1f)) { filter = CustomerFilter.PENDING_PAYMENT }
                        CustomerMetricCard("Service Due", "${summary.upcomingServiceReminders}", Modifier.weight(1f)) { filter = CustomerFilter.SERVICE_DUE }
                    }
                }
            }

            item(key = "cust_actions") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canCreate) {
                        PrimaryButton(
                            text = "Add Customer",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = onOpenAddCustomer,
                            modifier = Modifier.weight(1f).testTag("cust_mgmt_add_button")
                        )
                    }
                    if (canImport || canExport) {
                        SecondaryButton(
                            text = "CSV Import/Export",
                            leadingIcon = Icons.Outlined.UploadFile,
                            onClick = onOpenCsvTools,
                            modifier = Modifier.weight(1f).testTag("cust_mgmt_csv_button")
                        )
                    }
                }
            }

            item(key = "cust_search_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it; visibleCount = PAGE_SIZE },
                        label = "Search Customers",
                        placeholder = "Name, mobile, email, ID, or vehicle reg",
                        leadingIcon = Icons.Outlined.Search,
                        modifier = Modifier.testTag("cust_mgmt_search")
                    )
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomerFilter.entries.forEach { f ->
                            val lbl = if (f == CustomerFilter.ARCHIVED && summary.archivedCustomers > 0) "${f.label} (${summary.archivedCustomers})" else f.label
                            SelectablePillChip(lbl, filter == f, { filter = f; visibleCount = PAGE_SIZE })
                        }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CustomerSortOption.entries.forEach { opt ->
                            SelectablePillChip(opt.label, sortOption == opt, { sortOption = opt })
                        }
                    }
                }
            }

            item(key = "cust_count_hdr") {
                SectionHeader(
                    eyebrow = "Directory",
                    title = "Customers (${filtered.size})",
                    subtitle = "Tap any customer to view vehicles, history, finances & notes"
                )
            }

            if (filtered.isEmpty()) {
                item(key = "cust_empty") {
                    EmptyState(
                        title = "No Customers Match",
                        message = if (customers.isEmpty()) "Register your first customer or import from CSV to begin tracking vehicles and service history." else "Adjust your search query or active segment filter.",
                        icon = Icons.Outlined.Person
                    )
                }
            } else {
                val page = filtered.take(visibleCount)
                items(page, key = { it.customer.id }) { p ->
                    val c = p.customer
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCustomerProfile(c) }
                            .testTag("customer_row_${c.id}"),
                        contentPadding = 14.dp
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(c.fullName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                Text("${c.effectiveCustomerId} • ${c.phone}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                            StatusBadge(
                                label = if (c.archived) "Archived" else "Active",
                                tone = if (c.archived) BadgeTone.NEUTRAL else BadgeTone.SUCCESS,
                                showDot = false
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${p.vehicles.size} veh • ${p.totalVisits} visit(s)", style = MaterialTheme.typography.labelMedium, color = MainText)
                            Text("Last: ${shortDate(p.lastVisitMs)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (p.outstandingBalance > 0.01) "Pending: ${formatMoney(p.outstandingBalance)}" else "Settled",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (p.outstandingBalance > 0.01) StatusError else StatusSuccess
                            )
                            Text("View Profile →", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                        if (p.segments.isNotEmpty() || c.customLabels.isNotEmpty() || p.incompleteFields.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                p.segments.take(2).forEach { seg ->
                                    StatusBadge(seg.label, if (seg == CustomerSegment.PENDING_PAYMENT || seg == CustomerSegment.SERVICE_DUE) BadgeTone.WARNING else BadgeTone.INFO, showDot = false)
                                }
                                c.customLabels.take(2).forEach { lbl ->
                                    StatusBadge(lbl, BadgeTone.NEUTRAL, showDot = false)
                                }
                                if (p.incompleteFields.isNotEmpty()) {
                                    StatusBadge("Incomplete", BadgeTone.NEUTRAL, showDot = false)
                                }
                            }
                        }
                    }
                }
                if (filtered.size > visibleCount) {
                    item(key = "cust_load_more") {
                        SecondaryButton(
                            text = "Load More (${filtered.size - visibleCount} remaining)",
                            onClick = { visibleCount += PAGE_SIZE },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.clickable(onClick = onClick),
        contentPadding = 10.dp
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy, maxLines = 1)
    }
}
