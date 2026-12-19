package com.example.features.jobcards

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.ApprovalMethod
import com.example.data.models.EstimateApprovalStatus
import com.example.data.models.EstimateLabourItem
import com.example.data.models.EstimateOtherCharge
import com.example.data.models.EstimatePartItem
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreInspectionTemplate
import com.example.data.models.FirestoreJobApproval
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreJobEstimate
import com.example.data.models.FirestoreJobInspection
import com.example.data.models.FirestoreJobStatusEntry
import com.example.data.models.FirestorePartRequest
import com.example.data.models.FirestoreQualityCheck
import com.example.data.models.FirestoreRepairTask
import com.example.data.models.FirestoreSparePart
import com.example.data.models.FirestoreVehicle
import com.example.data.models.JobCardAnalyticsCalculator
import com.example.data.models.JobCardStatus
import com.example.data.models.JobCardTransitionPolicy
import com.example.data.models.JobChecklistEntry
import com.example.data.models.JobPriority
import com.example.data.models.PartRequestStatus
import com.example.data.models.RepairPhotoCategory
import com.example.data.models.VehiclePhotoReference
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.JobCardServiceSnapshot
import com.example.data.models.ServiceAnalyticsCalculator
import com.example.features.services.JobCardServicePickerDialog
import com.example.features.owner.formatMoney
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.features.vehicles.VehiclePhotoStorageHelper
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.io.File

@Composable
fun JobCardDetailsScreen(
    garage: FirestoreGarage,
    job: FirestoreJobCard,
    customer: FirestoreCustomer?,
    vehicle: FirestoreVehicle?,
    members: List<FirestoreGarageMember>,
    allJobs: List<FirestoreJobCard>,
    inventoryParts: List<FirestoreSparePart>,
    template: FirestoreInspectionTemplate,
    inspections: List<FirestoreJobInspection>,
    estimates: List<FirestoreJobEstimate>,
    approvals: List<FirestoreJobApproval>,
    tasks: List<FirestoreRepairTask>,
    statusHistory: List<FirestoreJobStatusEntry>,
    partRequests: List<FirestorePartRequest>,
    qualityChecks: List<FirestoreQualityCheck>,
    defaultGstEnabled: Boolean,
    defaultGstPercent: Double,
    canUpdate: Boolean,
    canAssign: Boolean,
    canInspect: Boolean,
    canCreateEstimate: Boolean,
    canApproveEstimate: Boolean,
    canUpdateStatus: Boolean,
    canQualityCheck: Boolean,
    canCancel: Boolean,
    canExportDocs: Boolean,
    canViewFinancials: Boolean,
    canManageInventory: Boolean,
    canUploadPhotos: Boolean,
    actorName: String,
    isBusy: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onOpenCustomerProfile: (FirestoreCustomer) -> Unit,
    onOpenVehicleProfile: (FirestoreVehicle) -> Unit,
    onCreateInvoice: () -> Unit,
    onTransitionStatus: (JobCardStatus, String) -> Unit,
    onSaveAssignments: (FirestoreGarageMember?, List<FirestoreGarageMember>, List<FirestoreGarageMember>, JobPriority, Long, String, String) -> Unit,
    onSaveInspection: (String, String, String, String, String, String, String, String, List<JobChecklistEntry>, Boolean) -> Unit,
    onSaveEstimate: (Long, List<EstimateLabourItem>, List<EstimatePartItem>, List<EstimateOtherCharge>, Double, Boolean, Double, String, Boolean) -> Unit,
    onRecordApproval: (String, String, EstimateApprovalStatus, Double, String, ApprovalMethod, String, String) -> Unit,
    onRequestAdditionalWork: (String, Double) -> Unit,
    onAddTask: (String, String, String, String, JobPriority) -> Unit,
    onToggleTask: (FirestoreRepairTask, Boolean) -> Unit,
    onRequestPart: (String, String, String, Long, Double, String) -> Unit,
    onProcessPart: (FirestorePartRequest, PartRequestStatus, Long) -> Unit,
    onRecordPartUsage: (FirestorePartRequest, Long, String) -> Unit,
    onAttachPhoto: (VehiclePhotoReference) -> Unit,
    onSaveQualityCheck: (Boolean, List<JobChecklistEntry>, String) -> Unit,
    onPostNotice: (String) -> Unit,
    catalogServices: List<FirestoreServiceItem> = emptyList(),
    catalogPackages: List<FirestoreServicePackage> = emptyList(),
    canOverrideServicePrice: Boolean = false,
    actorUid: String = "",
    onUpdateJobServices: (List<JobCardServiceSnapshot>, List<String>, List<String>) -> Unit = { _, _, _ -> }
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var subTab by remember { mutableIntStateOf(0) }
    var showInspectionDialog by remember { mutableStateOf(false) }
    var showEstimateDialog by remember { mutableStateOf(false) }
    var approvalTargetType by remember { mutableStateOf<String?>(null) }
    var showAssignDialog by remember { mutableStateOf(false) }
    var showRequestPartDialog by remember { mutableStateOf(false) }
    var managePartTarget by remember { mutableStateOf<FirestorePartRequest?>(null) }
    var showQcDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAdditionalWorkDialog by remember { mutableStateOf(false) }
    var showServicePicker by remember { mutableStateOf(false) }
    var pendingStatusTarget by remember { mutableStateOf<JobCardStatus?>(null) }
    var selectedPhotoCategory by remember { mutableStateOf(RepairPhotoCategory.REPAIR_PROGRESS) }

    val latestEstimate = remember(estimates) { estimates.maxByOrNull { it.revisionNumber } }
    val missingInfo = remember(job) { JobCardAnalyticsCalculator.detectMissingInfo(job) }
    val factualSummary = remember(job, inspections, estimates, partRequests, qualityChecks) {
        JobCardAnalyticsCalculator.buildFactualSummary(job, inspections, estimates, partRequests, qualityChecks)
    }
    val timeline = remember(job, statusHistory, inspections, estimates, approvals, partRequests, qualityChecks) {
        JobCardAnalyticsCalculator.buildTimeline(job, statusHistory, inspections, estimates, approvals, partRequests, qualityChecks)
    }
    val allowedNext = remember(job.status) {
        JobCardTransitionPolicy.allowedNextStatuses(job.parsedStatus)
            .filter { it != JobCardStatus.CANCELLED || canCancel }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            VehiclePhotoStorageHelper.saveCompressedFromUri(
                context, garage.id, job.vehicleId.ifBlank { job.id }, uri,
                selectedPhotoCategory.name, selectedPhotoCategory.label, actorName
            ).onSuccess { onAttachPhoto(it) }
                .onFailure { onPostNotice(it.message ?: "Could not attach photo.") }
        }
    }

    fun generateOrRunPdf(action: (File) -> Unit) {
        JobCardPdfGenerator.generatePdf(
            context = context,
            garage = garage,
            job = job,
            vehicle = vehicle,
            latestInspection = inspections.firstOrNull(),
            latestEstimate = latestEstimate,
            template = template,
            includeFinancials = canViewFinancials
        ).onSuccess(action)
            .onFailure { onPostNotice("PDF error: ${it.message}") }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("jobcard_details_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = 6.dp,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
    ) {
        item(key = "jc_detail_header") {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("jc_detail_back")) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = PrimaryNavy)
                        }
                        Column {
                            Text(job.effectiveJobCardNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                            Text("${job.vehicleReg} • ${job.priority}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        }
                    }
                    StatusBadge(job.parsedStatus.label, BadgeTone.INFO)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Created: ${formatTimestamp(job.createdAt)} • Work logged: ${JobCardAnalyticsCalculator.formatDuration(job.accumulatedWorkDurationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
                if (job.pauseReason.isNotBlank() && job.parsedStatus == JobCardStatus.PAUSED) {
                    Text("Paused reason: ${job.pauseReason}", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                }
                if (job.cancelReason.isNotBlank() && job.parsedStatus == JobCardStatus.CANCELLED) {
                    Text("Cancelled reason: ${job.cancelReason}", style = MaterialTheme.typography.labelSmall, color = StatusError)
                }
                Spacer(Modifier.height(8.dp))
                Text(factualSummary, style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                if (missingInfo.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Missing info: ${missingInfo.joinToString(" • ")}", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                }
                if (canExportDocs) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton(
                            text = "Preview PDF",
                            leadingIcon = Icons.Outlined.PictureAsPdf,
                            onClick = { generateOrRunPdf { JobCardPdfGenerator.previewPdf(context, it) } },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = "Share",
                            leadingIcon = Icons.Outlined.Share,
                            onClick = { generateOrRunPdf { JobCardPdfGenerator.sharePdf(context, it, job.effectiveJobCardNumber) } },
                            modifier = Modifier.weight(0.9f)
                        )
                        SecondaryButton(
                            text = "Print",
                            leadingIcon = Icons.Outlined.Print,
                            onClick = { generateOrRunPdf { JobCardPdfGenerator.printPdf(context, it, job.effectiveJobCardNumber) } },
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }
            }
        }

        if (canUpdateStatus && allowedNext.isNotEmpty()) {
            item(key = "jc_transitions") {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                    Text("Advance Workflow Status", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        allowedNext.forEach { target ->
                            SelectablePillChip(target.label, false, {
                                if (target in setOf(JobCardStatus.PAUSED, JobCardStatus.CANCELLED)) {
                                    pendingStatusTarget = target
                                } else {
                                    onTransitionStatus(target, "")
                                }
                            })
                        }
                    }
                }
            }
        }

        item(key = "jc_tabs") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Overview", "Inspection", "Estimate", "Team & Tasks", "Parts & Photos", "QC & Timeline").forEachIndexed { idx, label ->
                    SelectablePillChip(label, subTab == idx, { subTab = idx })
                }
            }
        }

        when (subTab) {
            0 -> {
                item(key = "ov_links") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassCard(
                            modifier = Modifier.weight(1f).clickable(enabled = customer != null) { customer?.let(onOpenCustomerProfile) },
                            contentPadding = 12.dp
                        ) {
                            Text("Customer", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Text(job.customerName.ifBlank { "Unlinked" }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Text(job.customerPhone.ifBlank { customer?.phone.orEmpty() }, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                        GlassCard(
                            modifier = Modifier.weight(1f).clickable(enabled = vehicle != null) { vehicle?.let(onOpenVehicleProfile) },
                            contentPadding = 12.dp
                        ) {
                            Text("Vehicle", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Text(job.vehicleReg, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Text("${job.odometerReading} km • ${job.fuelLevel}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                    }
                }
                item(key = "ov_complaints") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Text("Complaints (${job.parsedComplaints.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        Spacer(Modifier.height(6.dp))
                        if (job.parsedComplaints.isEmpty()) Text("No complaints recorded.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        else job.parsedComplaints.forEach { cmp ->
                            Text("• [${cmp.priority}] ${cmp.category}: ${cmp.description}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                        }
                        if (job.vehicleCondition.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text("Condition: ${job.vehicleCondition}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                }
                item(key = "ov_services") {
                    val snaps = job.parsedSelectedServices
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Services & Packages (${snaps.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Text(
                                    if (snaps.isEmpty()) "No catalog services attached yet"
                                    else "Locked snapshot: ${formatMoney(snaps.sumOf { it.lineTotal })} • ${ServiceAnalyticsCalculator.formatDurationMinutes(snaps.sumOf { it.estimatedDurationMinutes })}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue
                                )
                            }
                            if (canUpdate) {
                                SecondaryButton(text = if (snaps.isEmpty()) "Add" else "Edit", onClick = { showServicePicker = true })
                            }
                        }
                        if (snaps.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            snaps.forEach { s ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("• ${s.name}${if (s.priceOverridden) " (Override)" else ""}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy, modifier = Modifier.weight(1f))
                                    Text(formatMoney(s.lineTotal), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = ElectricBlue)
                                }
                            }
                        }
                    }
                }
                if (canViewFinancials) {
                    item(key = "ov_financials") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Text("Financial Summary", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Spacer(Modifier.height(6.dp))
                            Text("Estimate Total: ${formatMoney(job.estimatedTotal)} (${job.estimateApprovalStatus})", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                            Text("Approved Amount: ${formatMoney(job.approvedAmount)}", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                            if (job.additionalWorkCost > 0.0) {
                                Text("Additional Work: ${formatMoney(job.additionalWorkCost)} (${if (job.additionalWorkApproved) "Approved" else "Pending"})", style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                            }
                            if (job.parsedStatus in setOf(JobCardStatus.READY_FOR_DELIVERY, JobCardStatus.DELIVERED)) {
                                Spacer(Modifier.height(8.dp))
                                PrimaryButton("Create / Open Invoice", onClick = onCreateInvoice, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            1 -> {
                if (canInspect) {
                    item(key = "insp_btn") {
                        PrimaryButton(
                            text = "Record Inspection & Diagnosis",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = { showInspectionDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (inspections.isEmpty()) {
                    item(key = "insp_empty") { GlassCard(Modifier.fillMaxWidth(), 14.dp) { Text("No inspection records yet.", color = SecondaryText, style = MaterialTheme.typography.bodySmall) } }
                } else {
                    items(inspections, key = { it.id }) { ins ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Text("Inspected by ${ins.inspectedByName} • ${formatTimestamp(ins.createdAt)}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            Spacer(Modifier.height(4.dp))
                            Text("Findings: ${ins.findings}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                            if (ins.diagnosis.isNotBlank()) Text("Diagnosis: ${ins.diagnosis}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                            if (ins.recommendedRepairs.isNotBlank()) Text("Recommended: ${ins.recommendedRepairs}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            if (ins.requiredParts.isNotBlank()) Text("Parts needed: ${ins.requiredParts}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                }
            }

            2 -> {
                if (!canViewFinancials && !canCreateEstimate) {
                    item(key = "est_locked") {
                        GlassCard(Modifier.fillMaxWidth(), 14.dp) {
                            Text("Estimate and financial details are restricted to authorized roles.", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                } else {
                    item(key = "est_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (canCreateEstimate) {
                                PrimaryButton(
                                    text = if (latestEstimate == null) "Build Service Estimate" else "Create Estimate Revision #${latestEstimate.revisionNumber + 1}",
                                    leadingIcon = Icons.Outlined.Add,
                                    onClick = { showEstimateDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (canApproveEstimate && latestEstimate != null) {
                                    SecondaryButton(
                                        text = "Record Approval",
                                        leadingIcon = Icons.Outlined.CheckCircle,
                                        onClick = { approvalTargetType = "ESTIMATE" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (canUpdate) {
                                    SecondaryButton("Add'l Work Req", onClick = { showAdditionalWorkDialog = true }, modifier = Modifier.weight(1f))
                                }
                            }
                            if (canApproveEstimate && job.additionalWorkNote.isNotBlank() && !job.additionalWorkApproved) {
                                SecondaryButton("Approve/Reject Additional Work", onClick = { approvalTargetType = "ADDITIONAL_WORK" }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    items(estimates, key = { it.id }) { est ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Revision #${est.revisionNumber}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                StatusBadge(est.parsedStatus.label, if (est.parsedStatus == EstimateApprovalStatus.APPROVED) BadgeTone.SUCCESS else BadgeTone.WARNING, showDot = false)
                            }
                            Text("Subtotal: ${formatMoney(est.subtotal)} • Disc: -${formatMoney(est.totalDiscount)} • GST: ${formatMoney(est.gstAmount)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Text("Grand Total: ${formatMoney(est.grandTotal)}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ElectricBlue)
                            Text("Saved by ${est.createdByName} • ${formatTimestamp(est.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                    if (approvals.isNotEmpty()) {
                        item(key = "app_hdr") { Text("Approval Audit History", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
                        items(approvals, key = { it.id }) { app ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Text("${app.recordType} • ${app.decision} (${formatMoney(app.amount)})", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Text("Approver: ${app.approverName} via ${ApprovalMethod.safeParse(app.method).label}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                if (app.reason.isNotBlank()) Text("Note: ${app.reason}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                    }
                }
            }

            3 -> {
                item(key = "team_card") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Assigned Team", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Text("Lead / Mechanics: ${job.effectiveMechanicDisplay}", style = MaterialTheme.typography.bodySmall, color = PrimaryNavy)
                                if (job.assignedHelperNames.isNotEmpty()) Text("Helpers: ${job.assignedHelperNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                if (job.assignmentInstructions.isNotBlank()) Text("Instructions: ${job.assignmentInstructions}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            if (canAssign) SecondaryButton("Assign", onClick = { showAssignDialog = true })
                        }
                    }
                }
                if (canUpdate) {
                    item(key = "task_btn") {
                        SecondaryButton(
                            text = "Add Repair Task",
                            leadingIcon = Icons.Outlined.Add,
                            onClick = { showAddTaskDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(tasks, key = { it.id }) { task ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = task.completed, onCheckedChange = { if (canUpdate) onToggleTask(task, it) })
                            Column(Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                                if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                if (task.requiresApproval && !task.approved) StatusBadge("Needs Approval", BadgeTone.WARNING, showDot = false)
                            }
                        }
                    }
                }
            }

            4 -> {
                item(key = "parts_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canUpdate) {
                            SecondaryButton(
                                text = "Request Part",
                                leadingIcon = Icons.Outlined.Add,
                                onClick = { showRequestPartDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (canUploadPhotos) {
                            SecondaryButton(
                                text = "Add Photo",
                                leadingIcon = Icons.Outlined.AddAPhoto,
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                items(partRequests, key = { it.id }) { pr ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(pr.partName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                Text("Req: ${pr.requestedQty} • Issued: ${pr.issuedQty} • Used: ${pr.usedQty} • Returned: ${pr.returnedQty}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                            StatusBadge(pr.parsedStatus.label, if (pr.parsedStatus == PartRequestStatus.ISSUED) BadgeTone.SUCCESS else BadgeTone.INFO, showDot = false)
                        }
                        if (canManageInventory) {
                            Spacer(Modifier.height(6.dp))
                            SecondaryButton("Approve / Issue / Return", onClick = { managePartTarget = pr }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                if (canUploadPhotos) {
                    item(key = "photo_cat_row") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Photo Category", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RepairPhotoCategory.entries.forEach { cat ->
                                    SelectablePillChip(cat.label, selectedPhotoCategory == cat, { selectedPhotoCategory = cat })
                                }
                            }
                        }
                    }
                }
                val photos = job.parsedArrivalPhotos
                if (photos.isNotEmpty()) {
                    items(photos, key = { it.id }) { ph ->
                        val bmp: Bitmap? = remember(ph.localPath) { VehiclePhotoStorageHelper.loadLocalBitmap(ph.localPath) }
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (bmp != null) {
                                    Image(bmp.asImageBitmap(), contentDescription = ph.caption, contentScale = ContentScale.Crop, modifier = Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)))
                                }
                                Column {
                                    Text(ph.category.replace('_', ' '), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                    Text("${ph.storageStatus} • ${ph.uploadedByName}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                            }
                        }
                    }
                }
            }

            5 -> {
                if (canQualityCheck) {
                    item(key = "qc_btn") {
                        PrimaryButton(
                            text = "Run Quality Check",
                            leadingIcon = Icons.Outlined.CheckCircle,
                            onClick = { showQcDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(qualityChecks, key = { it.id }) { qc ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("QC by ${qc.checkedByName}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            StatusBadge(if (qc.passed) "PASSED" else "FAILED", if (qc.passed) BadgeTone.SUCCESS else BadgeTone.ERROR, showDot = false)
                        }
                        if (qc.notes.isNotBlank()) Text(qc.notes, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
                item(key = "tl_hdr") { Text("Job Card Timeline (${timeline.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
                items(timeline, key = { it.id }) { ev ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Text(ev.title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                        if (ev.detail.isNotBlank()) Text(ev.detail, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        if (ev.actorName.isNotBlank()) Text("By ${ev.actorName}", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                    }
                }
            }
        }
    }

    if (showInspectionDialog) {
        JobInspectionDialog(job, template, isBusy, { showInspectionDialog = false }) { cs, f, d, r, c, rp, rl, obs, cl, mc ->
            onSaveInspection(cs, f, d, r, c, rp, rl, obs, cl, mc)
            showInspectionDialog = false
        }
    }
    if (showEstimateDialog) {
        JobEstimateBuilderDialog(
            job = job,
            nextRevisionNumber = (latestEstimate?.revisionNumber ?: 0L) + 1L,
            previousEstimate = latestEstimate,
            inventoryParts = inventoryParts,
            defaultGstEnabled = defaultGstEnabled,
            defaultGstPercent = defaultGstPercent,
            isBusy = isBusy,
            onDismiss = { showEstimateDialog = false },
            onSave = { lab, prt, oth, disc, gstEn, gstPct, nts, sub ->
                onSaveEstimate((latestEstimate?.revisionNumber ?: 0L) + 1L, lab, prt, oth, disc, gstEn, gstPct, nts, sub)
                showEstimateDialog = false
            }
        )
    }
    approvalTargetType?.let { recType ->
        RecordJobApprovalDialog(
            title = if (recType == "ADDITIONAL_WORK") "Additional Work Approval" else "Customer Estimate Approval",
            defaultAmount = if (recType == "ADDITIONAL_WORK") job.additionalWorkCost else (latestEstimate?.grandTotal ?: job.estimatedTotal),
            defaultApproverName = job.customerName,
            isBusy = isBusy,
            onDismiss = { approvalTargetType = null },
            onConfirm = { dec, amt, app, mth, rsn, ev ->
                onRecordApproval(latestEstimate?.id.orEmpty(), recType, dec, amt, app, mth, rsn, ev)
                approvalTargetType = null
            }
        )
    }
    if (showAssignDialog) {
        AssignTeamDialog(job, members, allJobs, isBusy, { showAssignDialog = false }) { lead, mechs, helpers, prio, due, ins, rsn ->
            onSaveAssignments(lead, mechs, helpers, prio, due, ins, rsn)
            showAssignDialog = false
        }
    }
    if (showRequestPartDialog) {
        RequestSparePartDialog(inventoryParts, isBusy, { showRequestPartDialog = false }) { pId, name, sku, qty, price, nts ->
            onRequestPart(pId, name, sku, qty, price, nts)
            showRequestPartDialog = false
        }
    }
    managePartTarget?.let { pr ->
        ProcessPartRequestDialog(pr, isBusy, { managePartTarget = null }) { st, qty ->
            onProcessPart(pr, st, qty)
            managePartTarget = null
        }
    }
    if (showQcDialog) {
        QualityCheckDialog(job, template, isBusy, { showQcDialog = false }) { pass, cl, nts ->
            onSaveQualityCheck(pass, cl, nts)
            showQcDialog = false
        }
    }
    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            containerColor = CardSurface,
            title = { Text("Add Repair Task", color = PrimaryNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(title, { title = it }, "Task Title *", "e.g., Bleed front brake lines")
                    ModernTextField(desc, { desc = it }, "Details", "Instructions for technician")
                }
            },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") } },
            confirmButton = {
                PrimaryButton("Add Task", onClick = {
                    if (title.isNotBlank()) { onAddTask(title.trim(), desc.trim(), "", "", JobPriority.NORMAL); showAddTaskDialog = false }
                })
            }
        )
    }
    if (showAdditionalWorkDialog) {
        var desc by remember { mutableStateOf("") }
        var cost by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdditionalWorkDialog = false },
            containerColor = CardSurface,
            title = { Text("Request Additional Work", color = PrimaryNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chargeable extra work requires customer approval before repair.", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                    ModernTextField(desc, { desc = it }, "Description *", "e.g., Worn wheel bearing discovered")
                    ModernTextField(cost, { cost = it }, "Estimated Cost (₹)", "1500", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            },
            dismissButton = { TextButton(onClick = { showAdditionalWorkDialog = false }) { Text("Cancel") } },
            confirmButton = {
                PrimaryButton("Request Approval", onClick = {
                    if (desc.isNotBlank()) { onRequestAdditionalWork(desc.trim(), cost.toDoubleOrNull() ?: 0.0); showAdditionalWorkDialog = false }
                })
            }
        )
    }
    pendingStatusTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingStatusTarget = null },
            containerColor = CardSurface,
            title = { Text("${target.label} Reason", color = PrimaryNavy) },
            text = {
                ModernTextField(reason, { reason = it }, "Reason *", "Explain why job is ${target.label.lowercase()}")
            },
            dismissButton = { TextButton(onClick = { pendingStatusTarget = null }) { Text("Cancel") } },
            confirmButton = {
                PrimaryButton("Confirm", onClick = {
                    if (reason.isNotBlank()) { onTransitionStatus(target, reason.trim()); pendingStatusTarget = null }
                })
            }
        )
    }
    if (showServicePicker) {
        JobCardServicePickerDialog(
            vehicleType = job.vehicleType.ifBlank { vehicle?.vehicleType.orEmpty() },
            services = catalogServices,
            packages = catalogPackages,
            existingSnapshots = job.parsedSelectedServices,
            garageGstEnabled = defaultGstEnabled,
            garageGstRatePercent = defaultGstPercent,
            canOverridePrice = canOverrideServicePrice,
            actorUid = actorUid,
            actorName = actorName,
            isBusy = isBusy,
            onDismiss = { showServicePicker = false },
            onConfirm = { snaps, addedSrvIds, addedPkgIds ->
                onUpdateJobServices(snaps, addedSrvIds, addedPkgIds)
                showServicePicker = false
            }
        )
    }
}
