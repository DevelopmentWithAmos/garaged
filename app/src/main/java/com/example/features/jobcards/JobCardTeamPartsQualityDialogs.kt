package com.example.features.jobcards

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.ChecklistItemResult
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreInspectionTemplate
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestorePartRequest
import com.example.data.models.FirestoreSparePart
import com.example.data.models.JobCardAnalyticsCalculator
import com.example.data.models.JobChecklistEntry
import com.example.data.models.JobPriority
import com.example.data.models.PartRequestStatus
import com.example.data.models.UserRole
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssignTeamDialog(
    job: FirestoreJobCard,
    members: List<FirestoreGarageMember>,
    allJobs: List<FirestoreJobCard>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        leadMechanic: FirestoreGarageMember?,
        mechanics: List<FirestoreGarageMember>,
        helpers: List<FirestoreGarageMember>,
        priority: JobPriority,
        dueDateMs: Long,
        instructions: String,
        reason: String
    ) -> Unit
) {
    val workloads = remember(members, allJobs) { JobCardAnalyticsCalculator.calculateMechanicWorkloads(members, allJobs) }
    val activeHelpers = remember(members) { members.filter { it.active && it.parsedRole == UserRole.HELPER } }
    var leadId by remember { mutableStateOf(job.leadMechanicId.ifBlank { job.assignedMechanicId }) }
    val selectedMechIds = remember { mutableStateListOf<String>().apply { addAll(job.effectiveMechanicIds) } }
    val selectedHelperIds = remember { mutableStateListOf<String>().apply { addAll(job.assignedHelperIds) } }
    var priority by remember { mutableStateOf(JobPriority.safeParse(job.priority)) }
    var dueDays by remember { mutableStateOf("1") }
    var instructions by remember { mutableStateOf(job.assignmentInstructions) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Assign Team • ${job.effectiveJobCardNumber}", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Active Mechanics (sorted by lowest workload)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                if (workloads.isEmpty()) {
                    Text("No active mechanics available. Invite/activate a mechanic in Team & RBAC.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                } else {
                    workloads.forEach { w ->
                        val m = w.member
                        val checked = m.uid in selectedMechIds
                        val isLead = leadId == m.uid
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (checked) ElectricBlueSoft.copy(alpha = 0.6f) else CardSurface,
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (checked) ElectricBlue else HairlineBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    if (checked) {
                                        selectedMechIds.remove(m.uid)
                                        if (leadId == m.uid) leadId = selectedMechIds.firstOrNull().orEmpty()
                                    } else {
                                        selectedMechIds.add(m.uid)
                                        if (leadId.isBlank()) leadId = m.uid
                                    }
                                }
                                .padding(10.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(m.fullName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                    Text("${m.specialization.ifBlank { "General Mechanic" }} • ${w.activeJobCount} active (${w.urgentJobCount} urgent)", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                                if (checked) {
                                    TextButton(onClick = { leadId = m.uid }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(if (isLead) "LEAD ★" else "Set Lead")
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeHelpers.isNotEmpty()) {
                    HorizontalDivider(color = HairlineBorder)
                    Text("Helpers", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeHelpers.forEach { h ->
                            val sel = h.uid in selectedHelperIds
                            SelectablePillChip(h.fullName, sel, {
                                if (sel) selectedHelperIds.remove(h.uid) else selectedHelperIds.add(h.uid)
                            })
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Text("Priority", style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    JobPriority.entries.forEach { pr -> SelectablePillChip(pr.label, priority == pr, { priority = pr }) }
                }
                ModernTextField(dueDays, { dueDays = it.filter { ch -> ch.isDigit() } }, "Expected Completion (Days)", "1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                ModernTextField(instructions, { instructions = it }, "Work Instructions", "Special precautions or torque notes", singleLine = false)
                ModernTextField(reason, { reason = it }, "Reassignment Reason (if changing)", "e.g., Specialist needed for AC diagnosis")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Team",
                isLoading = isBusy,
                onClick = {
                    val activeMechs = members.filter { it.active && it.uid in selectedMechIds }
                    val lead = activeMechs.firstOrNull { it.uid == leadId } ?: activeMechs.firstOrNull()
                    val helpers = activeHelpers.filter { it.uid in selectedHelperIds }
                    val days = (dueDays.toLongOrNull() ?: 1L).coerceIn(1L, 90L)
                    onSave(lead, activeMechs, helpers, priority, System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days), instructions, reason)
                },
                modifier = Modifier.testTag("jc_save_team_btn")
            )
        }
    )
}

@Composable
fun RequestSparePartDialog(
    inventoryParts: List<FirestoreSparePart>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (partId: String, partName: String, sku: String, qty: Long, unitPrice: Double, notes: String) -> Unit
) {
    var selectedPart by remember { mutableStateOf<FirestoreSparePart?>(null) }
    var customName by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Request Spare Part", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Stock is NOT deducted until an authorized user issues this request.", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                if (inventoryParts.isNotEmpty()) {
                    inventoryParts.take(12).forEach { sp ->
                        val isSel = selectedPart?.id == sp.id
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) ElectricBlueSoft else CardSurface,
                            modifier = Modifier.fillMaxWidth().border(1.dp, if (isSel) ElectricBlue else HairlineBorder, RoundedCornerShape(8.dp))
                                .clickable { selectedPart = sp; customName = sp.partName; error = null }
                                .padding(10.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(sp.partName, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                    Text("SKU: ${sp.sku.ifBlank { "N/A" }}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                                StatusBadge("${sp.quantity} in stock", if (sp.isOutOfStock) BadgeTone.ERROR else BadgeTone.INFO, showDot = false)
                            }
                        }
                    }
                }
                ModernTextField(customName, { customName = it; selectedPart = null; error = null }, "Part Name *", "Select above or type part name")
                ModernTextField(qtyText, { qtyText = it.filter { ch -> ch.isDigit() } }, "Requested Quantity *", "1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                ModernTextField(notes, { notes = it }, "Notes", "Reason or vehicle position")
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Submit Request",
                isLoading = isBusy,
                onClick = {
                    val qty = qtyText.toLongOrNull() ?: 0L
                    val name = selectedPart?.partName ?: customName.trim()
                    if (name.isBlank() || qty <= 0L) error = "Select/enter a part name and quantity >= 1."
                    else onSubmit(selectedPart?.id.orEmpty(), name, selectedPart?.sku.orEmpty(), qty, selectedPart?.sellingPrice ?: 0.0, notes)
                },
                modifier = Modifier.testTag("jc_request_part_btn")
            )
        }
    )
}

@Composable
fun ProcessPartRequestDialog(
    request: FirestorePartRequest,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onProcess: (newStatus: PartRequestStatus, qty: Long) -> Unit
) {
    var actionStatus by remember { mutableStateOf(if (request.parsedStatus == PartRequestStatus.ISSUED) PartRequestStatus.RETURNED else PartRequestStatus.ISSUED) }
    val maxDefault = if (actionStatus == PartRequestStatus.RETURNED) (request.issuedQty - request.usedQty - request.returnedQty).coerceAtLeast(1L) else request.requestedQty
    var qtyText by remember(actionStatus) { mutableStateOf(maxDefault.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Manage Part • ${request.partName}", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Req: ${request.requestedQty} • Issued: ${request.issuedQty} • Used: ${request.usedQty} • Returned: ${request.returnedQty}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PartRequestStatus.APPROVED, PartRequestStatus.ISSUED, PartRequestStatus.RETURNED, PartRequestStatus.REJECTED).forEach { st ->
                        SelectablePillChip(st.label, actionStatus == st, { actionStatus = st })
                    }
                }
                if (actionStatus in setOf(PartRequestStatus.ISSUED, PartRequestStatus.RETURNED)) {
                    ModernTextField(qtyText, { qtyText = it.filter { ch -> ch.isDigit() } }, "Quantity to ${actionStatus.label}", "1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Text("Stock updates atomically via Firestore transaction.", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Confirm ${actionStatus.label}",
                isLoading = isBusy,
                onClick = { onProcess(actionStatus, qtyText.toLongOrNull() ?: 1L) }
            )
        }
    )
}

@Composable
fun QualityCheckDialog(
    job: FirestoreJobCard,
    template: FirestoreInspectionTemplate,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (passed: Boolean, checklist: List<JobChecklistEntry>, notes: String) -> Unit
) {
    val items = remember(template.qualityItems) {
        mutableStateListOf<JobChecklistEntry>().apply {
            template.qualityItems.forEach { q -> add(JobChecklistEntry(category = "Quality", label = q, result = ChecklistItemResult.OK.name)) }
        }
    }
    var notes by remember { mutableStateOf("") }
    val allPassed = items.all { it.result == ChecklistItemResult.OK.name || it.result == ChecklistItemResult.N_A.name }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Quality Check • ${job.effectiveJobCardNumber}", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Passing unlocks Ready for Delivery. Any failure returns the job to In Progress.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                items.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().border(1.dp, HairlineBorder, RoundedCornerShape(8.dp)).padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(entry.label, style = MaterialTheme.typography.bodySmall, color = PrimaryNavy, modifier = Modifier.weight(1f))
                        Checkbox(
                            checked = entry.result == ChecklistItemResult.OK.name,
                            onCheckedChange = { checked ->
                                items[idx] = entry.copy(result = if (checked) ChecklistItemResult.OK.name else ChecklistItemResult.NEEDS_ATTENTION.name)
                            }
                        )
                    }
                }
                ModernTextField(notes, { notes = it }, "QC Sign-Off Notes", "Road test feedback or follow-up items", singleLine = false)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onSubmit(false, items.toList(), notes) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Fail -> Repair", color = StatusError)
                }
                PrimaryButton(
                    text = if (allPassed) "Pass QC" else "Pass Anyway",
                    isLoading = isBusy,
                    onClick = { onSubmit(true, items.toList(), notes) },
                    modifier = Modifier.testTag("jc_pass_qc_btn")
                )
            }
        }
    )
}

@Composable
fun InspectionTemplateDialog(
    template: FirestoreInspectionTemplate,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (categories: List<String>, qualityItems: List<String>, terms: String) -> Unit
) {
    var catText by remember { mutableStateOf(template.categories.joinToString("\n")) }
    var qcText by remember { mutableStateOf(template.qualityItems.joinToString("\n")) }
    var termsText by remember { mutableStateOf(template.termsAndConditions) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Inspection & PDF Templates", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModernTextField(catText, { catText = it }, "Inspection Categories (one per line)", "Engine\nBrakes", singleLine = false)
                ModernTextField(qcText, { qcText = it }, "Quality Check Items (one per line)", "Repair completed", singleLine = false)
                ModernTextField(termsText, { termsText = it }, "Job Card PDF Terms & Conditions", "Terms printed on PDF footer", singleLine = false)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Template",
                isLoading = isBusy,
                onClick = {
                    onSave(
                        catText.lines().map { it.trim() }.filter { it.isNotBlank() },
                        qcText.lines().map { it.trim() }.filter { it.isNotBlank() },
                        termsText.trim()
                    )
                }
            )
        }
    )
}
