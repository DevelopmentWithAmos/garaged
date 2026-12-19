package com.example.features.owner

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreGarageExpense
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreSparePart
import com.example.data.models.InvoicePaymentStatus
import com.example.data.models.JobCardStatus
import com.example.data.models.OwnerDashboardMetrics
import com.example.data.models.OwnerDateRange
import com.example.data.models.UserRole
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun OwnerFinanceInventoryScreen(
    initialTab: Int,
    onTabChange: (Int) -> Unit,
    selectedBranchId: String,
    selectedDateRange: OwnerDateRange,
    metrics: OwnerDashboardMetrics,
    parts: List<FirestoreSparePart>,
    invoices: List<FirestoreGarageInvoice>,
    expenses: List<FirestoreGarageExpense>,
    jobCards: List<FirestoreJobCard>,
    members: List<FirestoreGarageMember>,
    bottomPadding: Dp,
    onAddPart: () -> Unit,
    onEditPart: (FirestoreSparePart) -> Unit,
    onCreateInvoice: () -> Unit,
    onRecordPayment: (FirestoreGarageInvoice) -> Unit,
    onRecordExpense: () -> Unit,
    modifier: Modifier = Modifier
) {
    fun inBranch(id: String) = selectedBranchId.isBlank() || id.isBlank() || id == selectedBranchId
    val bParts = remember(parts, selectedBranchId) { parts.filter { inBranch(it.branchId) } }
    val bInvoices = remember(invoices, selectedBranchId) { invoices.filter { inBranch(it.branchId) } }
    val bExpenses = remember(expenses, selectedBranchId) { expenses.filter { inBranch(it.branchId) } }
    val bJobs = remember(jobCards, selectedBranchId) { jobCards.filter { inBranch(it.branchId) } }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SelectablePillChip("Parts", initialTab == 0, { onTabChange(0) }, Modifier.weight(1f))
            SelectablePillChip("Invoices", initialTab == 1, { onTabChange(1) }, Modifier.weight(1f))
            SelectablePillChip("Expenses", initialTab == 2, { onTabChange(2) }, Modifier.weight(1f))
            SelectablePillChip("Reports", initialTab == 3, { onTabChange(3) }, Modifier.weight(1f))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("owner_finance_list"),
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
                    item(key = "inv_summary") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatPair("Parts", "${metrics.totalParts}")
                                    StatPair("Total Qty", "${metrics.availableStockQty}")
                                    StatPair("Low / Out", "${metrics.lowStockCount}/${metrics.outOfStockCount}")
                                }
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = HairlineBorder)
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Stock Valuation (Cost)", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    Text(formatMoney(metrics.inventoryValuation), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                }
                            }
                            PrimaryButton(
                                text = "Add Spare Part",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = onAddPart,
                                modifier = Modifier.fillMaxWidth().testTag("finance_add_part_button")
                            )
                        }
                    }

                    if (bParts.isEmpty()) {
                        item(key = "parts_empty") {
                            EmptyState(
                                title = "No Spare Parts Added",
                                message = "Add filters, oils, brake pads, and other parts to track stock levels and low-stock alerts.",
                                icon = Icons.Outlined.Inventory2
                            )
                        }
                    } else {
                        items(bParts, key = { it.id }) { part ->
                            val tone = when {
                                part.isOutOfStock -> BadgeTone.ERROR
                                part.isLowStock -> BadgeTone.WARNING
                                else -> BadgeTone.SUCCESS
                            }
                            val badgeLabel = when {
                                part.isOutOfStock -> "Out of Stock"
                                part.isLowStock -> "Low Stock"
                                else -> "In Stock"
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(part.partName, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                        Text("${part.category}${if (part.sku.isNotBlank()) " • SKU: ${part.sku}" else ""}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    StatusBadge(badgeLabel, tone)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("Qty: ${part.quantity} (alert ≤ ${part.minStockThreshold})", style = MaterialTheme.typography.bodySmall, color = MainText)
                                        Text("Cost ${formatMoney(part.unitCost)} • Sell ${formatMoney(part.sellingPrice)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    SecondaryButton(
                                        text = "Edit",
                                        leadingIcon = Icons.Outlined.Edit,
                                        onClick = { onEditPart(part) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item(key = "invoices_summary") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatPair("Collected", formatMoney(metrics.periodCollectedRevenue))
                                    StatPair("Pending", formatMoney(metrics.pendingPayments))
                                    StatPair("Unpaid", "${metrics.unpaidInvoicesCount}")
                                }
                            }
                            PrimaryButton(
                                text = "Create Invoice",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = onCreateInvoice,
                                modifier = Modifier.fillMaxWidth().testTag("finance_create_invoice_button")
                            )
                        }
                    }

                    if (bInvoices.isEmpty()) {
                        item(key = "invoices_empty") {
                            EmptyState(
                                title = "No Invoices Created",
                                message = "Generate itemized invoices from job cards or manual billing to track actual collected cash vs pending dues.",
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong
                            )
                        }
                    } else {
                        items(bInvoices, key = { it.id }) { inv ->
                            val status = inv.parsedPaymentStatus
                            val tone = when (status) {
                                InvoicePaymentStatus.PAID -> BadgeTone.SUCCESS
                                InvoicePaymentStatus.PARTIAL -> BadgeTone.WARNING
                                InvoicePaymentStatus.UNPAID -> BadgeTone.ERROR
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(inv.vehicleReg.ifBlank { "Manual Invoice" }, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text(inv.customerName.ifBlank { "Customer" }, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    }
                                    StatusBadge(status.label, tone)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Grand Total: ${formatMoney(inv.grandTotal)}", style = MaterialTheme.typography.bodySmall, color = MainText)
                                    Text("Collected: ${formatMoney(inv.collectedAmount)}", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                                }
                                if (inv.pendingBalance > 0.01) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Pending: ${formatMoney(inv.pendingBalance)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = StatusError)
                                        SecondaryButton(
                                            text = "Record Payment",
                                            leadingIcon = Icons.Outlined.Payments,
                                            onClick = { onRecordPayment(inv) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.height(4.dp))
                                    Text(formatTimestamp(inv.updatedAt ?: inv.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item(key = "expenses_summary") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("Period Expenses (${selectedDateRange.label})", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                                        Text(formatMoney(metrics.totalExpenses), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    }
                                    StatusBadge("${bExpenses.size} Entry(s)", BadgeTone.INFO, showDot = false)
                                }
                            }
                            PrimaryButton(
                                text = "Record Expense",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = onRecordExpense,
                                modifier = Modifier.fillMaxWidth().testTag("finance_record_expense_button")
                            )
                        }
                    }

                    if (bExpenses.isNotEmpty()) {
                        item(key = "expense_breakdown") {
                            val byCategory = bExpenses.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Text("Category Breakdown", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                Spacer(Modifier.height(8.dp))
                                byCategory.entries.sortedByDescending { it.value }.forEachIndexed { idx, (cat, total) ->
                                    if (idx > 0) HorizontalDivider(color = HairlineBorder, modifier = Modifier.padding(vertical = 6.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(cat, style = MaterialTheme.typography.bodySmall, color = MainText)
                                        Text(formatMoney(total), style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                    }
                                }
                            }
                        }
                        items(bExpenses, key = { it.id }) { exp ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(exp.description, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                        Text("${exp.category} • ${formatTimestamp(exp.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    Text(formatMoney(exp.amount), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = StatusError)
                                }
                            }
                        }
                    } else {
                        item(key = "expenses_empty") {
                            EmptyState(
                                title = "No Expenses Logged",
                                message = "Record rent, salaries, spare part purchases, and utilities to compute accurate estimated profit.",
                                icon = Icons.Outlined.AccountBalanceWallet
                            )
                        }
                    }
                }

                else -> {
                    item(key = "reports_header") {
                        SectionHeader(
                            eyebrow = selectedDateRange.label,
                            title = "Business Reports",
                            subtitle = "All 8 reports are computed live from Firestore records"
                        )
                    }

                    val completedByMech = bJobs
                        .filter { it.parsedStatus == JobCardStatus.DELIVERED && it.assignedMechanicName.isNotBlank() }
                        .groupingBy { it.assignedMechanicName }
                        .eachCount()
                    val topMechanicSummary = if (completedByMech.isEmpty()) "No data yet"
                    else completedByMech.entries.sortedByDescending { it.value }.take(2).joinToString(" • ") { "${it.key}: ${it.value}" }

                    val reportCards = listOf(
                        Triple("Revenue Report", formatMoney(metrics.periodCollectedRevenue), "Actual cash collected • Labour billed: ${formatMoney(metrics.labourIncome)} • Parts billed: ${formatMoney(metrics.partsIncome)}"),
                        Triple("Expense Report", formatMoney(metrics.totalExpenses), "${bExpenses.size} logged expense record(s) in period • Discounts given: ${formatMoney(metrics.totalDiscounts)}"),
                        Triple("Profit & Loss (Est.)", formatMoney(metrics.estimatedOperatingProfit), "Estimated = Collected Revenue − Operating Expenses"),
                        Triple("Vehicle Service Report", "${bJobs.size} Job(s)", "${metrics.completedJobs} delivered • ${metrics.activeJobCards} active • ${metrics.overdueJobs} overdue"),
                        Triple("Mechanic Performance", "${completedByMech.values.sum()} Completed", topMechanicSummary),
                        Triple("Staff & Team Report", "${members.count { it.active }} Active", "${members.count { it.active && it.parsedRole == UserRole.STAFF }} Staff • ${members.count { it.active && it.parsedRole == UserRole.MECHANIC }} Mechanics • ${members.count { it.active && it.parsedRole == UserRole.HELPER }} Helpers"),
                        Triple("Inventory Report", formatMoney(metrics.inventoryValuation), "${metrics.totalParts} SKU(s) • ${metrics.lowStockCount} low stock • ${metrics.outOfStockCount} out of stock"),
                        Triple("Pending Payments", formatMoney(metrics.pendingPayments), "${metrics.unpaidInvoicesCount} unpaid/partial invoice(s) awaiting collection")
                    )

                    items(reportCards, key = { it.first }) { (title, metric, detail) ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                StatusBadge("Live", BadgeTone.INFO, showDot = false)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(metric, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Spacer(Modifier.height(4.dp))
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                    }

                    if (bInvoices.isEmpty() && bExpenses.isEmpty() && bJobs.isEmpty()) {
                        item(key = "reports_hint") {
                            EmptyState(
                                title = "No Operational History Yet",
                                message = "Create job cards, invoices, and expenses to populate deeper revenue and performance insights.",
                                icon = Icons.Outlined.Assessment
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPair(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
    }
}
