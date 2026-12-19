package com.example.features.services

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.JobCardServiceSnapshot
import com.example.data.models.PackageIncludedServiceSnapshot
import com.example.data.models.ServiceAnalyticsCalculator
import com.example.data.models.ServiceDiscountType
import com.example.data.models.ServicePackageCalculator
import com.example.data.models.ServiceVehicleType
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditServicePackageDialog(
    existing: FirestoreServicePackage?,
    availableServices: List<FirestoreServiceItem>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        code: String,
        description: String,
        included: List<PackageIncludedServiceSnapshot>,
        discountType: ServiceDiscountType,
        discountValue: Double,
        vehicleTypes: List<String>,
        validFromMs: Long,
        validUntilMs: Long,
        active: Boolean
    ) -> Unit
) {
    val activeCatalog = remember(availableServices) { availableServices.filter { it.isAvailableForNewJobs } }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember { mutableStateOf(existing?.code ?: "PKG-001") }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var discountType by remember { mutableStateOf(existing?.parsedDiscountType ?: ServiceDiscountType.PERCENTAGE) }
    var discountText by remember { mutableStateOf(existing?.discountValue?.toString() ?: "10") }
    var validDaysText by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    val selectedVehicleTypes = remember {
        mutableStateListOf<String>().apply {
            addAll(existing?.vehicleTypes?.ifEmpty { listOf(ServiceVehicleType.CAR.name) } ?: listOf(ServiceVehicleType.CAR.name))
        }
    }
    val included = remember {
        mutableStateListOf<PackageIncludedServiceSnapshot>().apply {
            existing?.parsedIncludedServices?.let { addAll(it) }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }

    val discValue = discountText.toDoubleOrNull() ?: 0.0
    val breakdown = ServicePackageCalculator.calculate(included, discountType, discValue)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                if (existing == null) "Create Service Package" else "Edit Package • ${existing.name}",
                color = PrimaryNavy,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernTextField(name, { name = it; error = null }, "Package Name *", "e.g., Basic Service Package", modifier = Modifier.testTag("srv_pkg_name_input"))
                ModernTextField(code, { code = it.uppercase() }, "Package Code", "e.g., PKG-BASIC")
                ModernTextField(description, { description = it }, "Description", "Overview of what is included", singleLine = false)

                Text("Applicable Vehicle Types", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ServiceVehicleType.entries.forEach { vt ->
                        val isSel = vt.name in selectedVehicleTypes
                        SelectablePillChip(vt.label, isSel, {
                            if (isSel && selectedVehicleTypes.size > 1) selectedVehicleTypes.remove(vt.name)
                            else if (!isSel) selectedVehicleTypes.add(vt.name)
                        })
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Included Services (${included.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                if (activeCatalog.isEmpty()) {
                    Text("No active services in catalog yet. Add active services first.", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                } else {
                    activeCatalog.forEach { srv ->
                        val checked = included.any { it.serviceId == srv.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (checked) ElectricBlueSoft.copy(alpha = 0.45f) else CardSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    if (checked) included.removeAll { it.serviceId == srv.id }
                                    else included.add(
                                        PackageIncludedServiceSnapshot(
                                            serviceId = srv.id,
                                            code = srv.code,
                                            name = srv.name,
                                            categoryName = srv.categoryName,
                                            labourCharge = srv.labourCharge,
                                            estimatedDurationMinutes = srv.estimatedDurationMinutes
                                        )
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { want ->
                                    if (!want) included.removeAll { it.serviceId == srv.id }
                                    else if (included.none { it.serviceId == srv.id }) included.add(
                                        PackageIncludedServiceSnapshot(
                                            serviceId = srv.id,
                                            code = srv.code,
                                            name = srv.name,
                                            categoryName = srv.categoryName,
                                            labourCharge = srv.labourCharge,
                                            estimatedDurationMinutes = srv.estimatedDurationMinutes
                                        )
                                    )
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(srv.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                Text("${srv.code} • ${ServiceAnalyticsCalculator.formatDurationMinutes(srv.estimatedDurationMinutes)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            Text(formatServiceMoney(srv.labourCharge), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Discount Configuration", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ServiceDiscountType.entries.forEach { dt ->
                        SelectablePillChip(dt.label, discountType == dt, { discountType = dt })
                    }
                }
                ModernTextField(
                    value = discountText,
                    onValueChange = { discountText = it; error = null },
                    label = if (discountType == ServiceDiscountType.PERCENTAGE) "Discount (%)" else "Discount Amount (₹)",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("srv_pkg_discount_input")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricBlueSoft.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Price Breakdown", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text("Individual Services Total: ${formatServiceMoney(breakdown.individualTotal)}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Text("Package Discount: -${formatServiceMoney(breakdown.discountAmount)} (${breakdown.savingsPercent}%)", style = MaterialTheme.typography.bodySmall, color = StatusSuccess)
                        Text("Est. Completion Time: ${ServiceAnalyticsCalculator.formatDurationMinutes(breakdown.totalDurationMinutes)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        Spacer(Modifier.height(2.dp))
                        Text("Final Package Price: ${formatServiceMoney(breakdown.finalPrice)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                        breakdown.validationError?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = StatusError)
                        }
                    }
                }

                ModernTextField(
                    value = validDaysText,
                    onValueChange = { validDaysText = it.filter { ch -> ch.isDigit() } },
                    label = "Optional Validity (Days from today)",
                    placeholder = "Leave blank for no expiry",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = if (existing == null) "Save Package" else "Update Package",
                isLoading = isBusy,
                onClick = {
                    val vErr = breakdown.validationError
                    when {
                        name.trim().length < 2 -> error = "Enter a valid package name."
                        vErr != null -> error = vErr
                        else -> {
                            val days = validDaysText.toLongOrNull() ?: 0L
                            val now = System.currentTimeMillis()
                            val validFrom = if (days > 0L) now else (existing?.validFromMs ?: 0L)
                            val validUntil = if (days > 0L) now + TimeUnit.DAYS.toMillis(days) else (existing?.validUntilMs ?: 0L)
                            onSave(
                                name.trim(), code.trim(), description.trim(), included.toList(),
                                discountType, discValue, selectedVehicleTypes.toList(),
                                validFrom, validUntil, active
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("srv_pkg_save_btn")
            )
        }
    )
}

@Composable
fun UpdateSingleServicePriceDialog(
    service: FirestoreServiceItem,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (newPrice: Double, effectiveDateMs: Long, reason: String) -> Unit
) {
    var newPriceText by remember { mutableStateOf(service.labourCharge.toString()) }
    var daysAheadText by remember { mutableStateOf("0") }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedNew = newPriceText.toDoubleOrNull() ?: service.labourCharge
    val delta = parsedNew - service.labourCharge

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Update Price • ${service.code}", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(service.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                Text("Current Labour Charge: ${formatServiceMoney(service.labourCharge)}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                ModernTextField(newPriceText, { newPriceText = it; error = null }, "New Labour Charge (₹) *", "e.g., 750", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Surface(shape = RoundedCornerShape(8.dp), color = ElectricBlueSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${formatServiceMoney(service.labourCharge)} → ${formatServiceMoney(parsedNew)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text(
                            if (delta >= 0) "+${formatServiceMoney(delta)}" else formatServiceMoney(delta),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = if (delta >= 0) StatusSuccess else StatusWarning
                        )
                    }
                }
                ModernTextField(daysAheadText, { daysAheadText = it.filter { ch -> ch.isDigit() } }, "Effective In (Days, 0 = Today)", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                ModernTextField(reason, { reason = it }, "Reason for Price Change", "e.g., Annual rate revision")
                Text("Existing job cards and invoices retain their original locked price snapshots.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Price",
                isLoading = isBusy,
                onClick = {
                    val np = newPriceText.toDoubleOrNull()
                    if (np == null || np < 0.0) error = "Enter a valid non-negative price."
                    else {
                        val eff = System.currentTimeMillis() + TimeUnit.DAYS.toMillis((daysAheadText.toLongOrNull() ?: 0L).coerceAtLeast(0L))
                        onSave(np, eff, reason.trim())
                    }
                }
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BulkPriceUpdateDialog(
    services: List<FirestoreServiceItem>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onApply: (targets: List<FirestoreServiceItem>, mode: String, amount: Double, effectiveDateMs: Long, reason: String) -> Unit
) {
    val active = remember(services) { services.filter { !it.archived } }
    val selectedIds = remember { mutableStateListOf<String>().apply { addAll(active.map { it.id }) } }
    var mode by remember { mutableStateOf("PERCENT_INCREASE") }
    var amountText by remember { mutableStateOf("10") }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val modes = listOf(
        "PERCENT_INCREASE" to "+ %",
        "PERCENT_DECREASE" to "- %",
        "FIXED_INCREASE" to "+ ₹",
        "FIXED_DECREASE" to "- ₹",
        "SET_FIXED" to "Set ₹"
    )
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val targets = active.filter { it.id in selectedIds }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Bulk Price Update", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    modes.forEach { (k, label) -> SelectablePillChip(label, mode == k, { mode = k }) }
                }
                ModernTextField(amountText, { amountText = it; error = null }, "Adjustment Value", "e.g., 10", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                ModernTextField(reason, { reason = it }, "Reason", "e.g., Festival / annual revision")

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Selected: ${targets.size} / ${active.size}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    TextButton(onClick = {
                        if (selectedIds.size == active.size) selectedIds.clear()
                        else { selectedIds.clear(); selectedIds.addAll(active.map { it.id }) }
                    }) { Text(if (selectedIds.size == active.size) "Clear All" else "Select All") }
                }

                active.take(25).forEach { srv ->
                    val checked = srv.id in selectedIds
                    val previewNew = ServicePackageCalculator.calculateBulkNewPrice(srv.labourCharge, mode, amount)
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            if (checked) selectedIds.remove(srv.id) else selectedIds.add(srv.id)
                        }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { want ->
                            if (!want) selectedIds.remove(srv.id) else if (srv.id !in selectedIds) selectedIds.add(srv.id)
                        })
                        Column(Modifier.weight(1f)) {
                            Text(srv.name, style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                            Text("${formatServiceMoney(srv.labourCharge)} → ${formatServiceMoney(previewNew)}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                    }
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Update ${targets.size}",
                isLoading = isBusy,
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    when {
                        targets.isEmpty() -> error = "Select at least one service."
                        amt == null || amt < 0.0 -> error = "Enter a valid non-negative value."
                        else -> onApply(targets, mode, amt, System.currentTimeMillis(), reason.trim())
                    }
                }
            )
        }
    )
}

/**
 * Multi-select Service & Package picker for Job Cards.
 * Saves immutable price snapshots onto the job card so future catalog updates never affect it.
 */
@Composable
fun JobCardServicePickerDialog(
    vehicleType: String,
    services: List<FirestoreServiceItem>,
    packages: List<FirestoreServicePackage>,
    existingSnapshots: List<JobCardServiceSnapshot>,
    garageGstEnabled: Boolean,
    garageGstRatePercent: Double,
    canOverridePrice: Boolean,
    actorUid: String,
    actorName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (snapshots: List<JobCardServiceSnapshot>, addedServiceIds: List<String>, addedPackageIds: List<String>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterByVehicle by remember { mutableStateOf(vehicleType.isNotBlank()) }
    var pickerTab by remember { mutableStateOf(0) } // 0=Services, 1=Packages, 2=Custom

    val selectedSnapshots = remember { mutableStateListOf<JobCardServiceSnapshot>().apply { addAll(existingSnapshots) } }
    val addedServiceIds = remember { mutableStateListOf<String>() }
    val addedPackageIds = remember { mutableStateListOf<String>() }

    var customName by remember { mutableStateOf("") }
    var customPrice by remember { mutableStateOf("") }
    var customDesc by remember { mutableStateOf("") }
    var customOverrideReason by remember { mutableStateOf("") }

    val q = search.trim().lowercase()
    val availServices = remember(services, search, filterByVehicle, vehicleType) {
        services.filter { it.isAvailableForNewJobs }
            .filter { !filterByVehicle || it.matchesVehicleType(vehicleType) }
            .filter { q.isBlank() || it.name.lowercase().contains(q) || it.code.lowercase().contains(q) || it.categoryName.lowercase().contains(q) }
    }
    val availPackages = remember(packages, search, filterByVehicle, vehicleType) {
        packages.filter { it.isValidNow() }
            .filter { !filterByVehicle || it.matchesVehicleType(vehicleType) }
            .filter { q.isBlank() || it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }
    }

    val totalLabour = selectedSnapshots.sumOf { it.lineTotal }
    val totalMins = selectedSnapshots.sumOf { it.estimatedDurationMinutes }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Select Services & Packages", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernTextField(search, { search = it }, "Search Services", "Name, code, or category", leadingIcon = Icons.Outlined.Search)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectablePillChip("Services (${availServices.size})", pickerTab == 0, { pickerTab = 0 })
                    SelectablePillChip("Packages (${availPackages.size})", pickerTab == 1, { pickerTab = 1 })
                    SelectablePillChip("Custom Labour", pickerTab == 2, { pickerTab = 2 })
                    if (vehicleType.isNotBlank()) {
                        SelectablePillChip("Only $vehicleType", filterByVehicle, { filterByVehicle = !filterByVehicle })
                    }
                }

                when (pickerTab) {
                    0 -> {
                        if (availServices.isEmpty()) {
                            Text("No active matching services found.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        } else availServices.forEach { srv ->
                            val isSel = selectedSnapshots.any { it.sourceType == "SERVICE" && it.serviceId == srv.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) ElectricBlueSoft.copy(alpha = 0.45f) else CardSurface)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isSel) {
                                            selectedSnapshots.removeAll { it.sourceType == "SERVICE" && it.serviceId == srv.id }
                                            addedServiceIds.remove(srv.id)
                                        } else {
                                            selectedSnapshots.add(
                                                JobCardServiceSnapshot(
                                                    sourceType = "SERVICE",
                                                    serviceId = srv.id,
                                                    code = srv.code,
                                                    name = srv.name,
                                                    description = srv.description,
                                                    categoryId = srv.categoryId,
                                                    categoryName = srv.categoryName,
                                                    unitPrice = srv.labourCharge,
                                                    originalCatalogPrice = srv.labourCharge,
                                                    quantity = 1.0,
                                                    estimatedDurationMinutes = srv.estimatedDurationMinutes,
                                                    taxApplicable = srv.taxApplicable,
                                                    taxRatePercent = srv.effectiveTaxRate(garageGstEnabled, garageGstRatePercent),
                                                    checklistSnapshot = srv.checklist,
                                                    addedByUid = actorUid,
                                                    addedByName = actorName
                                                )
                                            )
                                            addedServiceIds.add(srv.id)
                                        }
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = isSel, onCheckedChange = null)
                                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                                    Text(srv.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                    Text("${srv.code} • ${srv.categoryName} • ${ServiceAnalyticsCalculator.formatDurationMinutes(srv.estimatedDurationMinutes)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                                Text(formatServiceMoney(srv.labourCharge), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                            }
                        }
                    }

                    1 -> {
                        if (availPackages.isEmpty()) {
                            Text("No active valid packages found.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        } else availPackages.forEach { pkg ->
                            val isSel = selectedSnapshots.any { it.sourceType == "PACKAGE" && it.packageId == pkg.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) ElectricBlueSoft.copy(alpha = 0.45f) else CardSurface)
                                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (isSel) {
                                            selectedSnapshots.removeAll { it.sourceType == "PACKAGE" && it.packageId == pkg.id }
                                            addedPackageIds.remove(pkg.id)
                                        } else {
                                            selectedSnapshots.add(
                                                JobCardServiceSnapshot(
                                                    sourceType = "PACKAGE",
                                                    packageId = pkg.id,
                                                    code = pkg.code,
                                                    name = pkg.name,
                                                    description = pkg.description,
                                                    categoryName = "Package",
                                                    unitPrice = pkg.packagePrice,
                                                    originalCatalogPrice = pkg.individualServicesTotal,
                                                    quantity = 1.0,
                                                    estimatedDurationMinutes = pkg.estimatedDurationMinutes,
                                                    taxApplicable = garageGstEnabled,
                                                    taxRatePercent = if (garageGstEnabled) garageGstRatePercent else 0.0,
                                                    addedByUid = actorUid,
                                                    addedByName = actorName
                                                )
                                            )
                                            addedPackageIds.add(pkg.id)
                                        }
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = isSel, onCheckedChange = null)
                                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                                    Text(pkg.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    Text("${pkg.parsedIncludedServices.size} services • Saves ${formatServiceMoney(pkg.discountAmount)}", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                                }
                                Text(formatServiceMoney(pkg.packagePrice), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                            }
                        }
                    }

                    2 -> {
                        if (!canOverridePrice) {
                            StatusBadge("Manual price overrides require 'Manage Service Pricing' permission.", BadgeTone.WARNING, showDot = false)
                        }
                        ModernTextField(customName, { customName = it }, "Custom Labour Item", "e.g., Special Fabrication")
                        ModernTextField(customDesc, { customDesc = it }, "Notes", "Description of custom work")
                        ModernTextField(customPrice, { customPrice = it }, "Charge (₹)", "500", enabled = canOverridePrice, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        if (canOverridePrice) {
                            ModernTextField(customOverrideReason, { customOverrideReason = it }, "Approval / Override Note", "Optional reason")
                            SecondaryButton(
                                text = "Add Custom Labour",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = {
                                    val p = customPrice.toDoubleOrNull() ?: -1.0
                                    if (customName.isNotBlank() && p >= 0.0) {
                                        selectedSnapshots.add(
                                            JobCardServiceSnapshot(
                                                sourceType = "CUSTOM",
                                                code = "CUSTOM",
                                                name = customName.trim(),
                                                description = customDesc.trim(),
                                                categoryName = "Other Services",
                                                unitPrice = p,
                                                originalCatalogPrice = p,
                                                priceOverridden = true,
                                                overrideReason = customOverrideReason.trim(),
                                                taxApplicable = garageGstEnabled,
                                                taxRatePercent = if (garageGstEnabled) garageGstRatePercent else 0.0,
                                                addedByUid = actorUid,
                                                addedByName = actorName
                                            )
                                        )
                                        customName = ""; customDesc = ""; customPrice = ""; customOverrideReason = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Surface(shape = RoundedCornerShape(10.dp), color = ElectricBlueSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Selected: ${selectedSnapshots.size} item(s) • Est. ${ServiceAnalyticsCalculator.formatDurationMinutes(totalMins)}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Text("Total Labour Snapshot: ${formatServiceMoney(totalLabour)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                        Text("Prices lock as a snapshot on this job card.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Selection",
                isLoading = isBusy,
                onClick = { onConfirm(selectedSnapshots.toList(), addedServiceIds.toList(), addedPackageIds.toList()) },
                modifier = Modifier.testTag("jc_srv_picker_save_btn")
            )
        }
    )
}
