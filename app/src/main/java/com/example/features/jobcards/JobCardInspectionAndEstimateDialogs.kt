package com.example.features.jobcards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.data.models.ApprovalMethod
import com.example.data.models.ChecklistItemResult
import com.example.data.models.EstimateApprovalStatus
import com.example.data.models.EstimateCalculator
import com.example.data.models.EstimateLabourItem
import com.example.data.models.EstimateOtherCharge
import com.example.data.models.EstimatePartItem
import com.example.data.models.FirestoreInspectionTemplate
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreJobEstimate
import com.example.data.models.FirestoreSparePart
import com.example.data.models.JobCardAnalyticsCalculator
import com.example.data.models.JobChecklistEntry
import com.example.features.owner.formatMoney
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@Composable
fun JobInspectionDialog(
    job: FirestoreJobCard,
    template: FirestoreInspectionTemplate,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        complaintSummary: String,
        findings: String,
        diagnosis: String,
        recommendedRepairs: String,
        vehicleCondition: String,
        requiredParts: String,
        labourRequirements: String,
        observations: String,
        checklist: List<JobChecklistEntry>,
        markCompleted: Boolean
    ) -> Unit
) {
    val suggested = remember(job.id) { JobCardAnalyticsCalculator.suggestInspectionCategories(job.parsedComplaints) }
    val checklistState = remember(template.categories) {
        mutableStateListOf<JobChecklistEntry>().apply {
            template.categories.forEach { cat ->
                add(
                    JobChecklistEntry(
                        category = cat,
                        label = cat,
                        result = if (cat in suggested) ChecklistItemResult.NEEDS_ATTENTION.name else ChecklistItemResult.OK.name
                    )
                )
            }
        }
    }
    var findings by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf("") }
    var recommended by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf(job.vehicleCondition.ifBlank { "Fair" }) }
    var reqParts by remember { mutableStateOf("") }
    var reqLabour by remember { mutableStateOf("") }
    var observations by remember { mutableStateOf("") }
    var markComplete by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Vehicle Inspection • ${job.effectiveJobCardNumber}", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Suggested focus from complaints (human review required): ${suggested.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue
                )
                ModernTextField(findings, { findings = it; error = null }, "Inspection Findings *", "Visible wear, leaks, fault observations", singleLine = false)
                ModernTextField(diagnosis, { diagnosis = it }, "Diagnosis (Confirmed by Technician)", "Root cause after physical inspection", singleLine = false)
                ModernTextField(recommended, { recommended = it }, "Recommended Repairs", "Proposed repair steps for customer approval", singleLine = false)
                ModernTextField(reqParts, { reqParts = it }, "Required Spare Parts", "Parts needed (names/qty)", singleLine = false)
                ModernTextField(reqLabour, { reqLabour = it }, "Labour Requirements", "Estimated hours or tasks", singleLine = false)
                ModernTextField(condition, { condition = it }, "Overall Condition", "Good / Fair / Poor")
                ModernTextField(observations, { observations = it }, "Additional Observations", "Safety notes or warnings", singleLine = false)

                HorizontalDivider(color = HairlineBorder)
                Text("Configurable Checklist", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                checklistState.forEachIndexed { idx, entry ->
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(entry.category, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChecklistItemResult.entries.forEach { res ->
                                SelectablePillChip(
                                    label = res.label,
                                    selected = entry.result == res.name,
                                    onClick = { checklistState[idx] = entry.copy(result = res.name) }
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = markComplete, onCheckedChange = { markComplete = it })
                    Text("Mark Inspection Completed", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Inspection",
                isLoading = isBusy,
                onClick = {
                    if (findings.isBlank() && diagnosis.isBlank()) {
                        error = "Record findings or diagnosis before saving."
                    } else {
                        onSave(
                            job.complaint, findings, diagnosis, recommended, condition,
                            reqParts, reqLabour, observations, checklistState.toList(), markComplete
                        )
                    }
                },
                modifier = Modifier.testTag("jc_save_inspection_btn")
            )
        }
    )
}

@Composable
fun JobEstimateBuilderDialog(
    job: FirestoreJobCard,
    nextRevisionNumber: Long,
    previousEstimate: FirestoreJobEstimate?,
    inventoryParts: List<FirestoreSparePart>,
    defaultGstEnabled: Boolean,
    defaultGstPercent: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        labour: List<EstimateLabourItem>,
        parts: List<EstimatePartItem>,
        other: List<EstimateOtherCharge>,
        overallDiscount: Double,
        gstEnabled: Boolean,
        gstRatePercent: Double,
        notes: String,
        submitForApproval: Boolean
    ) -> Unit
) {
    val labourItems = remember {
        mutableStateListOf<EstimateLabourItem>().apply {
            val prev = previousEstimate?.parsedLabour
            if (!prev.isNullOrEmpty()) {
                addAll(prev)
            } else {
                job.parsedSelectedServices.forEach { snap ->
                    add(
                        EstimateLabourItem(
                            description = "${snap.name}${if (snap.code.isNotBlank()) " (${snap.code})" else ""}",
                            hours = snap.quantity,
                            unitPrice = snap.unitPrice
                        )
                    )
                }
            }
        }
    }
    val partItems = remember {
        mutableStateListOf<EstimatePartItem>().apply {
            previousEstimate?.parsedParts?.let { addAll(it) }
        }
    }
    val otherItems = remember {
        mutableStateListOf<EstimateOtherCharge>().apply {
            previousEstimate?.parsedOther?.let { addAll(it) }
        }
    }

    var labDesc by remember { mutableStateOf("") }
    var labHrs by remember { mutableStateOf("1") }
    var labRate by remember { mutableStateOf("") }

    var partName by remember { mutableStateOf("") }
    var partNum by remember { mutableStateOf("") }
    var partId by remember { mutableStateOf("") }
    var partQty by remember { mutableStateOf("1") }
    var partRate by remember { mutableStateOf("") }
    var partDisc by remember { mutableStateOf("0") }
    var partTax by remember { mutableStateOf(defaultGstPercent.toString()) }

    var otherLabel by remember { mutableStateOf("") }
    var otherAmt by remember { mutableStateOf("") }

    var overallDiscText by remember { mutableStateOf(previousEstimate?.overallDiscount?.toString() ?: "0") }
    var gstEnabled by remember { mutableStateOf(previousEstimate?.gstEnabled ?: defaultGstEnabled) }
    var gstRateText by remember { mutableStateOf((previousEstimate?.gstRatePercent ?: defaultGstPercent).toString()) }
    var notes by remember { mutableStateOf(previousEstimate?.notes.orEmpty()) }
    var submitForApproval by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    val totals = EstimateCalculator.calculate(
        labourItems = labourItems,
        partItems = partItems,
        otherCharges = otherItems,
        overallDiscount = overallDiscText.toDoubleOrNull() ?: 0.0,
        gstEnabled = gstEnabled,
        defaultGstRatePercent = gstRateText.toDoubleOrNull() ?: defaultGstPercent
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Estimate Rev #$nextRevisionNumber • ${job.effectiveJobCardNumber}", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (previousEstimate != null) {
                    Text("Creating a new revision preserves Rev #${previousEstimate.revisionNumber} untouched.", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }

                // Labour section
                Text("1. Labour Charges", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                ModernTextField(labDesc, { labDesc = it }, "Labour Description", "e.g., Brake pad replacement")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(labHrs, { labHrs = it }, "Qty / Hrs", "1", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    ModernTextField(labRate, { labRate = it }, "Unit Price (₹)", "600", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                SecondaryButton(
                    text = "Add Labour",
                    leadingIcon = Icons.Outlined.Add,
                    onClick = {
                        val rate = labRate.toDoubleOrNull() ?: 0.0
                        val hrs = labHrs.toDoubleOrNull() ?: 1.0
                        if (labDesc.isNotBlank() && rate > 0.0) {
                            labourItems.add(EstimateLabourItem(description = labDesc.trim(), hours = hrs, unitPrice = rate))
                            labDesc = ""; labRate = ""; labHrs = "1"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                labourItems.forEach { item ->
                    Row(Modifier.fillMaxWidth().background(ElectricBlueSoft.copy(alpha = 0.35f), RoundedCornerShape(8.dp)).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.description, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                            Text("${item.hours} x ${formatMoney(item.unitPrice)} = ${formatMoney(item.lineTotal)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        IconButton(onClick = { labourItems.remove(item) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove labour", tint = StatusError) }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                // Spare Parts section
                Text("2. Spare Parts", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                if (inventoryParts.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        inventoryParts.take(10).forEach { sp ->
                            SelectablePillChip(
                                label = "${sp.partName} (₹${sp.sellingPrice.toInt()})",
                                selected = partId == sp.id,
                                onClick = {
                                    partId = sp.id; partName = sp.partName; partNum = sp.sku
                                    partRate = sp.sellingPrice.takeIf { it > 0 }?.toString() ?: sp.unitCost.toString()
                                }
                            )
                        }
                    }
                }
                ModernTextField(partName, { partName = it }, "Part Name", "e.g., Front Brake Pad Set")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(partNum, { partNum = it }, "Part No.", "SKU", Modifier.weight(1f))
                    ModernTextField(partQty, { partQty = it }, "Qty", "1", Modifier.weight(0.6f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(partRate, { partRate = it }, "Unit Price", "1200", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    ModernTextField(partDisc, { partDisc = it }, "Disc (₹)", "0", Modifier.weight(0.8f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    ModernTextField(partTax, { partTax = it }, "GST %", "18", Modifier.weight(0.7f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                SecondaryButton(
                    text = "Add Part",
                    leadingIcon = Icons.Outlined.Add,
                    onClick = {
                        val rate = partRate.toDoubleOrNull() ?: 0.0
                        val qty = partQty.toDoubleOrNull() ?: 1.0
                        if (partName.isNotBlank() && rate > 0.0) {
                            partItems.add(
                                EstimatePartItem(
                                    partId = partId, partName = partName.trim(), partNumber = partNum.trim(),
                                    quantity = qty, unitPrice = rate,
                                    discountAmount = partDisc.toDoubleOrNull() ?: 0.0,
                                    taxRatePercent = partTax.toDoubleOrNull() ?: defaultGstPercent
                                )
                            )
                            partId = ""; partName = ""; partNum = ""; partRate = ""; partQty = "1"; partDisc = "0"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                partItems.forEach { item ->
                    Row(Modifier.fillMaxWidth().background(ElectricBlueSoft.copy(alpha = 0.35f), RoundedCornerShape(8.dp)).padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.partName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                            Text("${item.quantity} x ${formatMoney(item.unitPrice)} • GST ${item.taxRatePercent}% = ${formatMoney(item.lineTotal)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        IconButton(onClick = { partItems.remove(item) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove part", tint = StatusError) }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("3. Other Charges", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(otherLabel, { otherLabel = it }, "Label", "Inspection / Consumables", Modifier.weight(1.4f))
                    ModernTextField(otherAmt, { otherAmt = it }, "Amount (₹)", "250", Modifier.weight(0.9f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                SecondaryButton(
                    text = "Add Charge",
                    onClick = {
                        val amt = otherAmt.toDoubleOrNull() ?: 0.0
                        if (otherLabel.isNotBlank() && amt > 0.0) {
                            otherItems.add(EstimateOtherCharge(label = otherLabel.trim(), amount = amt))
                            otherLabel = ""; otherAmt = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                otherItems.forEach { ch ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${ch.label}: ${formatMoney(ch.amount)}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        IconButton(onClick = { otherItems.remove(ch) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove charge", tint = StatusError) }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Apply GST", style = MaterialTheme.typography.bodyMedium, color = PrimaryNavy)
                    Switch(checked = gstEnabled, onCheckedChange = { gstEnabled = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(overallDiscText, { overallDiscText = it }, "Overall Discount (₹)", "0", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    if (gstEnabled) {
                        ModernTextField(gstRateText, { gstRateText = it }, "Labour GST %", "18", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                }
                Surface(shape = RoundedCornerShape(10.dp), color = ElectricBlueSoft.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Subtotal: ${formatMoney(totals.subtotal)}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Text("Total Discount: -${formatMoney(totals.totalDiscount)}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Text("Taxable Amount: ${formatMoney(totals.taxableAmount)}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Text("GST: ${formatMoney(totals.gstAmount)}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        Spacer(Modifier.height(2.dp))
                        Text("Grand Total: ${formatMoney(totals.grandTotal)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                    }
                }
                ModernTextField(notes, { notes = it }, "Notes / Validity", "Estimate valid for 7 days", singleLine = false)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = submitForApproval, onCheckedChange = { submitForApproval = it })
                    Text("Submit as Pending Customer Approval", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Rev #$nextRevisionNumber",
                isLoading = isBusy,
                onClick = {
                    if (labourItems.isEmpty() && partItems.isEmpty() && otherItems.isEmpty()) {
                        error = "Add at least one labour, part, or charge item."
                    } else {
                        onSave(
                            labourItems.toList(), partItems.toList(), otherItems.toList(),
                            overallDiscText.toDoubleOrNull() ?: 0.0,
                            gstEnabled, gstRateText.toDoubleOrNull() ?: defaultGstPercent,
                            notes, submitForApproval
                        )
                    }
                },
                modifier = Modifier.testTag("jc_save_estimate_btn")
            )
        }
    )
}

@Composable
fun RecordJobApprovalDialog(
    title: String,
    defaultAmount: Double,
    defaultApproverName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (decision: EstimateApprovalStatus, amount: Double, approverName: String, method: ApprovalMethod, reason: String, evidenceNote: String) -> Unit
) {
    var decision by remember { mutableStateOf(EstimateApprovalStatus.APPROVED) }
    var amountText by remember { mutableStateOf(defaultAmount.toString()) }
    var approver by remember { mutableStateOf(defaultApproverName) }
    var method by remember { mutableStateOf(ApprovalMethod.IN_PERSON) }
    var reason by remember { mutableStateOf("") }
    var evidence by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(title, color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(EstimateApprovalStatus.APPROVED, EstimateApprovalStatus.REJECTED, EstimateApprovalStatus.REVISION_REQUESTED).forEach { dec ->
                        SelectablePillChip(dec.label, decision == dec, { decision = dec })
                    }
                }
                ModernTextField(amountText, { amountText = it }, "Amount (₹)", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                ModernTextField(approver, { approver = it; error = null }, "Customer / Approver Name *", "Who confirmed this decision?")
                Text("Approval Method", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ApprovalMethod.entries.forEach { m ->
                        SelectablePillChip(m.label, method == m, { method = m })
                    }
                }
                ModernTextField(reason, { reason = it }, "Reason / Decision Notes", "Optional comment or rejection reason", singleLine = false)
                ModernTextField(evidence, { evidence = it }, "Evidence / Ref Note", "Call time, message ref, or receipt note")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                    Text("I confirm actual customer response was received.", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Record Decision",
                isLoading = isBusy,
                onClick = {
                    when {
                        approver.isBlank() -> error = "Enter the approver name."
                        !confirmed -> error = "Confirm that an actual customer response was received."
                        else -> onConfirm(decision, amountText.toDoubleOrNull() ?: defaultAmount, approver.trim(), method, reason.trim(), evidence.trim())
                    }
                },
                modifier = Modifier.testTag("jc_record_approval_btn")
            )
        }
    )
}
