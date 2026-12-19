package com.example.features.services

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PriceChange
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.FirestoreServicePriceHistory
import com.example.data.models.ServiceAnalyticsCalculator
import com.example.data.models.ServiceDashboardMetrics
import com.example.data.models.ServicePriceChangeType
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.servicePackagesTab(
    packages: List<FirestoreServicePackage>,
    canCreate: Boolean,
    canEdit: Boolean,
    canArchive: Boolean,
    onCreatePackage: () -> Unit,
    onEditPackage: (FirestoreServicePackage) -> Unit,
    onToggleArchivePackage: (FirestoreServicePackage, Boolean) -> Unit
) {
    if (canCreate) {
        item(key = "pkg_add_btn") {
            PrimaryButton(
                text = "Create Service Package",
                leadingIcon = Icons.Outlined.Add,
                onClick = onCreatePackage,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    if (packages.isEmpty()) {
        item(key = "pkg_empty") {
            EmptyState(
                title = "No Service Packages Yet",
                message = "Bundle frequently paired services (e.g., Basic Service, AC Service) with clear discount breakdowns."
            )
        }
    } else {
        items(packages, key = { it.id }) { pkg ->
            val validNow = pkg.isValidNow()
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(pkg.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text("${pkg.code} • ${pkg.parsedIncludedServices.size} services • ${ServiceAnalyticsCalculator.formatDurationMinutes(pkg.estimatedDurationMinutes)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                    StatusBadge(
                        label = when {
                            pkg.archived -> "Archived"
                            validNow -> "Active"
                            !pkg.active -> "Inactive"
                            else -> "Expired"
                        },
                        tone = when {
                            pkg.archived -> BadgeTone.NEUTRAL
                            validNow -> BadgeTone.SUCCESS
                            else -> BadgeTone.WARNING
                        },
                        showDot = false
                    )
                }
                if (pkg.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Value: ${formatServiceMoney(pkg.individualServicesTotal)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    Text("Discount: -${formatServiceMoney(pkg.discountAmount)}", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                    Text("Package: ${formatServiceMoney(pkg.packagePrice)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                }
                if (pkg.validUntilMs > 0L) {
                    Text("Valid until: ${formatServiceDate(pkg.validUntilMs)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }
                if (canEdit || canArchive) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canEdit && !pkg.archived) {
                            SecondaryButton(text = "Edit", leadingIcon = Icons.Outlined.Edit, onClick = { onEditPackage(pkg) }, modifier = Modifier.weight(1f))
                        }
                        if (canArchive) {
                            SecondaryButton(
                                text = if (pkg.archived) "Restore" else "Archive",
                                leadingIcon = if (pkg.archived) Icons.Outlined.RestoreFromTrash else Icons.Outlined.Archive,
                                onClick = { onToggleArchivePackage(pkg, !pkg.archived) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.servicePricingTab(
    services: List<FirestoreServiceItem>,
    history: List<FirestoreServicePriceHistory>,
    canManagePricing: Boolean,
    onEditSinglePrice: (FirestoreServiceItem) -> Unit,
    onOpenBulkUpdate: () -> Unit
) {
    if (!canManagePricing) {
        item(key = "price_locked") {
            GlassCard(Modifier.fillMaxWidth(), 14.dp) {
                StatusBadge("Read-Only View", BadgeTone.WARNING, showDot = false)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Updating labour charges or running bulk price changes requires the 'Manage Service Pricing' permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        }
    } else {
        item(key = "bulk_btn") {
            PrimaryButton(
                text = "Bulk Price Update",
                leadingIcon = Icons.Outlined.PriceChange,
                onClick = onOpenBulkUpdate,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    val activeServices = services.filter { !it.archived }
    item(key = "price_list_hdr") {
        Text("Current Service Rates (${activeServices.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
    }
    if (activeServices.isEmpty()) {
        item(key = "price_empty") {
            EmptyState(title = "No Active Services", message = "Add services in the Catalog tab to manage rates and track price history.")
        }
    } else {
        items(activeServices.take(30), key = { "pr_${it.id}" }) { srv ->
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(srv.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                        Text("${srv.code} • ${srv.categoryName}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(formatServiceMoney(srv.labourCharge), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                        if (canManagePricing) {
                            SecondaryButton(text = "Edit", onClick = { onEditSinglePrice(srv) })
                        }
                    }
                }
            }
        }
    }

    item(key = "hist_hdr") {
        Spacer(Modifier.height(6.dp))
        Text("Price Change History (${history.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
    }
    if (history.isEmpty()) {
        item(key = "hist_empty") {
            GlassCard(Modifier.fillMaxWidth(), 12.dp) {
                Text("No price changes recorded yet.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            }
        }
    } else {
        items(history.take(40), key = { it.id }) { h ->
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${h.serviceName} (${h.serviceCode})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy, modifier = Modifier.weight(1f))
                    StatusBadge(ServicePriceChangeType.safeParse(h.changeType).label, BadgeTone.INFO, showDot = false)
                }
                Text(
                    "${formatServiceMoney(h.oldPrice)} → ${formatServiceMoney(h.newPrice)} (${if (h.priceDelta >= 0) "+" else ""}${formatServiceMoney(h.priceDelta)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (h.priceDelta > 0) StatusSuccess else if (h.priceDelta < 0) StatusWarning else PrimaryNavy
                )
                Text(
                    "Effective: ${formatServiceDate(h.effectiveDateMs)} • By ${h.changedByName.ifBlank { "Member" }} • ${formatTimestamp(h.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
                if (h.reason.isNotBlank()) {
                    Text("Note: ${h.reason}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }
            }
        }
    }
}

fun LazyListScope.serviceAnalyticsTab(
    metrics: ServiceDashboardMetrics
) {
    if (!metrics.hasServiceHistory) {
        item(key = "ana_empty") {
            EmptyState(
                title = "No Service Usage History Yet",
                message = "Analytics populate automatically once services or packages are added to real Job Cards. No dummy figures are shown."
            )
        }
        return
    }

    item(key = "ana_kpis") {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Text("Performance Overview", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Avg Labour Rate", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    Text(formatServiceMoney(metrics.averageLabourCharge), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Avg Completion", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    Text(
                        if (metrics.averageCompletionMinutes > 0L) ServiceAnalyticsCalculator.formatDurationMinutes(metrics.averageCompletionMinutes) else "N/A",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PrimaryNavy
                    )
                }
            }
        }
    }

    item(key = "ana_pop_hdr") { Text("Most Selected Services & Revenue", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
    items(metrics.mostPopularServices.take(10), key = { "pop_${it.id}" }) { stat ->
        GlassCard(Modifier.fillMaxWidth(), 12.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stat.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                    Text("${stat.categoryName} • ${stat.selectionCount} job(s)", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                }
                Text(formatServiceMoney(stat.revenue), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StatusSuccess)
            }
        }
    }

    if (metrics.revenueByCategory.isNotEmpty()) {
        item(key = "ana_cat_hdr") { Text("Labour Revenue by Category", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
        items(metrics.revenueByCategory, key = { "rc_${it.categoryName}" }) { c ->
            GlassCard(Modifier.fillMaxWidth(), 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${c.categoryName} (${c.selectionCount} selections)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                    Text(formatServiceMoney(c.revenue), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                }
            }
        }
    }

    if (metrics.popularPackages.isNotEmpty()) {
        item(key = "ana_pkg_hdr") { Text("Most Popular Packages", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
        items(metrics.popularPackages, key = { "pp_${it.id}" }) { p ->
            GlassCard(Modifier.fillMaxWidth(), 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${p.name} (${p.selectionCount}x)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                    Text(formatServiceMoney(p.revenue), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = StatusSuccess)
                }
            }
        }
    }

    if (metrics.monthlyTrends.isNotEmpty()) {
        item(key = "ana_mo_hdr") { Text("Monthly Service Performance", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
        items(metrics.monthlyTrends, key = { "mo_${it.monthLabel}" }) { m ->
            GlassCard(Modifier.fillMaxWidth(), 12.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = ElectricBlue)
                        Text("${m.monthLabel} • ${m.serviceSelections} service(s)", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                    }
                    Text(formatServiceMoney(m.labourRevenue), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                }
            }
        }
    }
}

fun LazyListScope.serviceAiAssistantUnavailableTab() {
    item(key = "ai_unavailable") {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 18.dp, highlightBlueGlow = true) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ElectricBlue)
                Text("AI Service Assistant", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
            }
            Spacer(Modifier.height(8.dp))
            StatusBadge("Cloud AI Backend Not Configured", BadgeTone.WARNING, showDot = false)
            Spacer(Modifier.height(8.dp))
            Text(
                "No real cloud AI backend (Firebase AI Logic + App Check) is provisioned in this workspace. " +
                    "To protect accuracy and workshop safety, GarageFlow does not generate simulated diagnoses or fake AI recommendations.",
                style = MaterialTheme.typography.bodySmall,
                color = PrimaryNavy
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "When Firebase AI Logic is provisioned in the backend, this assistant will suggest relevant catalog services, " +
                    "inspection checklist items, and draft staff-reviewed recommendations using only this garage's authorized data—never auto-approving repairs.",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
    }
}
