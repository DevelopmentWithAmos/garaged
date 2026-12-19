package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.ApprovalMethod
import com.example.data.models.EstimateApprovalStatus
import com.example.data.models.EstimateCalculator
import com.example.data.models.EstimateLabourItem
import com.example.data.models.EstimateOtherCharge
import com.example.data.models.EstimatePartItem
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
import com.example.data.models.FirestoreVehicle
import com.example.data.models.JobCardStatus
import com.example.data.models.JobCardTransitionPolicy
import com.example.data.models.JobChecklistEntry
import com.example.data.models.JobComplaint
import com.example.data.models.JobPriority
import com.example.data.models.PartRequestStatus
import com.example.data.models.VehiclePhotoReference
import com.example.data.models.formatJobCardNumber
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar

fun OwnerFirebaseRepository.observeJobInspections(garageId: String, jobId: String): Flow<List<FirestoreJobInspection>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/inspections",
        gRef(garageId).collection("jobCards").document(jobId).collection("inspections")
    ) { snap ->
        snap.toObjects(FirestoreJobInspection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeJobEstimates(garageId: String, jobId: String): Flow<List<FirestoreJobEstimate>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/estimates",
        gRef(garageId).collection("jobCards").document(jobId).collection("estimates")
    ) { snap ->
        snap.toObjects(FirestoreJobEstimate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.revisionNumber }
    }

fun OwnerFirebaseRepository.observeJobApprovals(garageId: String, jobId: String): Flow<List<FirestoreJobApproval>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/approvalRecords",
        gRef(garageId).collection("jobCards").document(jobId).collection("approvalRecords")
    ) { snap ->
        snap.toObjects(FirestoreJobApproval::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeRepairTasks(garageId: String, jobId: String): Flow<List<FirestoreRepairTask>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/repairTasks",
        gRef(garageId).collection("jobCards").document(jobId).collection("repairTasks")
    ) { snap ->
        snap.toObjects(FirestoreRepairTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.completed }
    }

fun OwnerFirebaseRepository.observeJobStatusHistory(garageId: String, jobId: String): Flow<List<FirestoreJobStatusEntry>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/jobStatusHistory",
        gRef(garageId).collection("jobCards").document(jobId).collection("jobStatusHistory")
    ) { snap ->
        snap.toObjects(FirestoreJobStatusEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeJobPartRequests(garageId: String, jobId: String): Flow<List<FirestorePartRequest>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/partRequests",
        gRef(garageId).collection("jobCards").document(jobId).collection("partRequests")
    ) { snap ->
        snap.toObjects(FirestorePartRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeJobQualityChecks(garageId: String, jobId: String): Flow<List<FirestoreQualityCheck>> =
    observeList(
        "garages/$garageId/jobCards/$jobId/qualityChecks",
        gRef(garageId).collection("jobCards").document(jobId).collection("qualityChecks")
    ) { snap ->
        snap.toObjects(FirestoreQualityCheck::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeInspectionTemplate(garageId: String): Flow<FirestoreInspectionTemplate> = flow {
    val ref = gRef(garageId).collection("preferences").document("inspectionTemplates")
    emitAll(
        ref.snapshots().map { snap ->
            if (snap.exists()) snap.toObject(FirestoreInspectionTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FirestoreInspectionTemplate()
            else FirestoreInspectionTemplate()
        }.catch {
            emit(FirestoreInspectionTemplate())
        }
    )
}

suspend fun OwnerFirebaseRepository.saveInspectionTemplate(
    garageId: String,
    categories: List<String>,
    qualityItems: List<String>,
    terms: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "INSPECTION_TEMPLATE_UPDATED",
    targetType = "PREFERENCE",
    targetId = "inspectionTemplates",
    summary = "Updated inspection checklist template (${categories.size} categories)"
) { batch, _ ->
    batch.set(
        gRef(garageId).collection("preferences").document("inspectionTemplates"),
        mapOf(
            "categories" to categories.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct(),
            "qualityItems" to qualityItems.map { it.trim().take(100) }.filter { it.isNotBlank() }.distinct(),
            "termsAndConditions" to terms.trim().take(1500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

/**
 * Creates a new Job Card using an atomic Firestore transaction against
 * `garages/{garageId}/counters/jobCards_{year}` so job card numbers (GF-2026-000001)
 * never collide under concurrent requests.
 * Uses the caller-supplied `idempotencyKey` as the document ID to prevent duplicates
 * from repeated taps or network retries.
 */
suspend fun OwnerFirebaseRepository.createJobCardFull(
    garageId: String,
    branchId: String,
    vehicle: FirestoreVehicle,
    customerId: String,
    customerName: String,
    customerPhone: String,
    customerEmail: String,
    checkInId: String,
    odometerReading: Long,
    fuelLevel: String,
    vehicleCondition: String,
    arrivalNotes: String,
    arrivalPhotos: List<VehiclePhotoReference>,
    complaints: List<JobComplaint>,
    priority: JobPriority,
    dueDateMs: Long,
    idempotencyKey: String,
    actorName: String
): Result<Pair<String, String>> {
    return try {
        val uid = requireUserId()
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val counterRef = gRef(garageId).collection("counters").document("jobCards_$year")
        val safeDocId = idempotencyKey.replace(Regex("[^a-zA-Z0-9_-]"), "").take(64).ifBlank {
            gRef(garageId).collection("jobCards").document().id
        }
        val jobRef = gRef(garageId).collection("jobCards").document(safeDocId)
        val historyRef = jobRef.collection("jobStatusHistory").document()
        val notifRef = gRef(garageId).collection("notifications").document()
        val auditRef = db.collection("auditLogs").document()

        val resultNumber = db.runTransaction { tx ->
            val existingJob = tx.get(jobRef)
            if (existingJob.exists()) {
                return@runTransaction existingJob.getString("jobCardNumber").orEmpty()
            }
            val counterSnap = tx.get(counterRef)
            val nextSeq = if (counterSnap.exists()) {
                (counterSnap.getLong("sequence") ?: 0L) + 1L
            } else {
                1L
            }
            val jobNumber = formatJobCardNumber(year, nextSeq)
            tx.set(
                counterRef,
                mapOf(
                    "sequence" to nextSeq,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val primaryComplaint = complaints.joinToString("; ") { "${it.category}: ${it.description}".trim().trimEnd(':') }.take(400)
            tx.set(
                jobRef,
                mapOf(
                    "jobCardNumber" to jobNumber,
                    "garageId" to garageId,
                    "branchId" to branchId,
                    "vehicleId" to vehicle.id,
                    "vehicleReg" to vehicle.regNumber.uppercase(),
                    "vehicleType" to vehicle.vehicleType,
                    "vehicleMakeModel" to vehicle.effectiveDisplayModel,
                    "customerId" to customerId,
                    "customerName" to customerName,
                    "customerPhone" to customerPhone,
                    "customerEmail" to customerEmail,
                    "checkInId" to checkInId,
                    "priority" to priority.name,
                    "assignedStaffIds" to listOf(uid),
                    "assignedStaffNames" to listOf(actorName),
                    "assignedMechanicId" to "",
                    "assignedMechanicName" to "",
                    "assignedMechanicIds" to emptyList<String>(),
                    "assignedMechanicNames" to emptyList<String>(),
                    "leadMechanicId" to "",
                    "leadMechanicName" to "",
                    "assignedHelperIds" to emptyList<String>(),
                    "assignedHelperNames" to emptyList<String>(),
                    "assignmentInstructions" to "",
                    "status" to JobCardStatus.CHECKED_IN.name,
                    "complaint" to primaryComplaint,
                    "complaints" to complaints.map { it.toMap() },
                    "odometerReading" to maxOf(0L, odometerReading),
                    "fuelLevel" to fuelLevel,
                    "vehicleCondition" to vehicleCondition.take(200),
                    "arrivalNotes" to arrivalNotes.trim().take(500),
                    "arrivalPhotos" to arrivalPhotos.map { it.toFirestoreMap() },
                    "labourAmount" to 0.0,
                    "partsAmount" to 0.0,
                    "estimatedTotal" to 0.0,
                    "approvedAmount" to 0.0,
                    "latestEstimateId" to "",
                    "latestEstimateRevision" to 0L,
                    "estimateApprovalStatus" to EstimateApprovalStatus.DRAFT.name,
                    "additionalWorkNote" to "",
                    "additionalWorkCost" to 0.0,
                    "additionalWorkApproved" to false,
                    "invoiceId" to "",
                    "invoicePaymentStatus" to "",
                    "qualityCheckPassed" to false,
                    "pauseReason" to "",
                    "activeWorkStartedAtMs" to 0L,
                    "accumulatedWorkDurationMs" to 0L,
                    "cancelReason" to "",
                    "dueDateMs" to dueDateMs,
                    "deliveredAtMs" to 0L,
                    "idempotencyKey" to safeDocId,
                    "createdBy" to uid,
                    "createdByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                historyRef,
                mapOf(
                    "jobCardId" to safeDocId,
                    "fromStatus" to "",
                    "toStatus" to JobCardStatus.CHECKED_IN.name,
                    "reason" to "Initial vehicle check-in & complaint registration",
                    "pauseReason" to "",
                    "workDurationMs" to 0L,
                    "changedByUid" to uid,
                    "changedByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                notifRef,
                mapOf(
                    "title" to "Job Card $jobNumber",
                    "message" to "${vehicle.regNumber} checked in (${complaints.size} complaint(s)).",
                    "category" to "JOB_UPDATE",
                    "read" to false,
                    "targetType" to "JOBCARD",
                    "targetId" to safeDocId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to "JOBCARD_CREATED",
                    "targetType" to "JOBCARD",
                    "targetId" to safeDocId,
                    "summary" to "Created $jobNumber for ${vehicle.regNumber}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            jobNumber
        }.await()

        Result.success(safeDocId to resultNumber)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/jobCards")
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.correctJobCardCustomer(
    garageId: String,
    jobId: String,
    jobNumber: String,
    customerId: String,
    customerName: String,
    customerPhone: String,
    customerEmail: String,
    reason: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_CUSTOMER_UPDATED",
    targetType = "JOBCARD",
    targetId = jobId,
    summary = "Updated customer on $jobNumber to $customerName ($reason)"
) { batch, _ ->
    batch.update(
        gRef(garageId).collection("jobCards").document(jobId),
        mapOf(
            "customerId" to customerId,
            "customerName" to customerName.trim().take(80),
            "customerPhone" to customerPhone.trim().take(24),
            "customerEmail" to customerEmail.trim().take(120),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

suspend fun OwnerFirebaseRepository.updateJobCardAssignments(
    garageId: String,
    job: FirestoreJobCard,
    leadMechanic: FirestoreGarageMember?,
    mechanics: List<FirestoreGarageMember>,
    helpers: List<FirestoreGarageMember>,
    priority: JobPriority,
    dueDateMs: Long,
    instructions: String,
    reason: String,
    actorName: String
): Result<Unit> {
    val activeMechs = mechanics.filter { it.active }
    val activeHelpers = helpers.filter { it.active }
    if (leadMechanic != null && !leadMechanic.active) {
        return Result.failure(IllegalArgumentException("Cannot assign an inactive lead mechanic."))
    }
    val finalMechs = (activeMechs + listOfNotNull(leadMechanic)).distinctBy { it.uid }
    val mechIds = finalMechs.map { it.uid }
    val mechNames = finalMechs.map { it.fullName }
    val helperIds = activeHelpers.map { it.uid }
    val helperNames = activeHelpers.map { it.fullName }

    return writeAuditAndCommit(
        garageId = garageId,
        action = "JOBCARD_ASSIGNED",
        targetType = "JOBCARD",
        targetId = job.id,
        summary = "Assigned ${job.effectiveJobCardNumber}: ${leadMechanic?.fullName ?: mechNames.joinToString(", ").ifBlank { "Unassigned" }}"
    ) { batch, uid ->
        val jRef = gRef(garageId).collection("jobCards").document(job.id)
        batch.update(
            jRef,
            mapOf(
                "assignedMechanicId" to (leadMechanic?.uid ?: mechIds.firstOrNull().orEmpty()),
                "assignedMechanicName" to (leadMechanic?.fullName ?: mechNames.firstOrNull().orEmpty()),
                "assignedMechanicIds" to mechIds,
                "assignedMechanicNames" to mechNames,
                "leadMechanicId" to leadMechanic?.uid.orEmpty(),
                "leadMechanicName" to leadMechanic?.fullName.orEmpty(),
                "assignedHelperIds" to helperIds,
                "assignedHelperNames" to helperNames,
                "priority" to priority.name,
                "dueDateMs" to dueDateMs,
                "assignmentInstructions" to instructions.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            jRef.collection("jobStatusHistory").document(),
            mapOf(
                "jobCardId" to job.id,
                "fromStatus" to job.status,
                "toStatus" to job.status,
                "reason" to "Team updated${if (reason.isNotBlank()) ": $reason" else ""} (${mechNames.joinToString(", ").ifBlank { "Unassigned" }})",
                "pauseReason" to "",
                "workDurationMs" to 0L,
                "changedByUid" to uid,
                "changedByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            gRef(garageId).collection("notifications").document(),
            mapOf(
                "title" to "Team Assigned • ${job.effectiveJobCardNumber}",
                "message" to "${job.vehicleReg} assigned to ${mechNames.joinToString(", ").ifBlank { "Unassigned" }}.",
                "category" to "JOB_UPDATE",
                "read" to false,
                "targetType" to "JOBCARD",
                "targetId" to job.id,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }
}

suspend fun OwnerFirebaseRepository.transitionJobCardStatus(
    garageId: String,
    job: FirestoreJobCard,
    target: JobCardStatus,
    reason: String,
    actorName: String,
    enforcePolicy: Boolean = true
): Result<Unit> {
    if (enforcePolicy) {
        val error = JobCardTransitionPolicy.validateTransition(job, target, hasReason = reason.isNotBlank())
        if (error != null) return Result.failure(IllegalArgumentException(error))
    }
    val nowMs = System.currentTimeMillis()
    var loggedDuration = 0L
    var newStartedAt = job.activeWorkStartedAtMs
    var newAccumulated = job.accumulatedWorkDurationMs

    if (job.parsedStatus == JobCardStatus.IN_PROGRESS && target != JobCardStatus.IN_PROGRESS && job.activeWorkStartedAtMs > 0L) {
        loggedDuration = (nowMs - job.activeWorkStartedAtMs).coerceAtLeast(0L)
        newAccumulated += loggedDuration
        newStartedAt = 0L
    }
    if (target == JobCardStatus.IN_PROGRESS && job.parsedStatus != JobCardStatus.IN_PROGRESS) {
        newStartedAt = nowMs
    }

    return writeAuditAndCommit(
        garageId = garageId,
        action = "JOBCARD_STATUS",
        targetType = "JOBCARD",
        targetId = job.id,
        summary = "${job.effectiveJobCardNumber}: ${job.parsedStatus.label} -> ${target.label}"
    ) { batch, uid ->
        val jRef = gRef(garageId).collection("jobCards").document(job.id)
        val patch = mutableMapOf<String, Any>(
            "status" to target.name,
            "activeWorkStartedAtMs" to newStartedAt,
            "accumulatedWorkDurationMs" to newAccumulated,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (target == JobCardStatus.PAUSED) patch["pauseReason"] = reason.trim().take(240)
        else if (target == JobCardStatus.IN_PROGRESS) patch["pauseReason"] = ""
        if (target == JobCardStatus.CANCELLED) patch["cancelReason"] = reason.trim().take(240)
        if (target == JobCardStatus.DELIVERED) patch["deliveredAtMs"] = nowMs
        batch.update(jRef, patch)

        batch.set(
            jRef.collection("jobStatusHistory").document(),
            mapOf(
                "jobCardId" to job.id,
                "fromStatus" to job.status,
                "toStatus" to target.name,
                "reason" to if (target == JobCardStatus.PAUSED) "" else reason.trim().take(240),
                "pauseReason" to if (target == JobCardStatus.PAUSED) reason.trim().take(240) else "",
                "workDurationMs" to loggedDuration,
                "changedByUid" to uid,
                "changedByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }
}

suspend fun OwnerFirebaseRepository.saveJobInspection(
    garageId: String,
    job: FirestoreJobCard,
    complaintSummary: String,
    findings: String,
    diagnosis: String,
    recommendedRepairs: String,
    vehicleCondition: String,
    requiredParts: String,
    labourRequirements: String,
    observations: String,
    checklist: List<JobChecklistEntry>,
    markCompleted: Boolean,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_INSPECTION_SAVED",
    targetType = "JOBCARD",
    targetId = job.id,
    summary = "Inspection recorded for ${job.effectiveJobCardNumber}"
) { batch, uid ->
    val jRef = gRef(garageId).collection("jobCards").document(job.id)
    batch.set(
        jRef.collection("inspections").document(),
        mapOf(
            "jobCardId" to job.id,
            "vehicleId" to job.vehicleId,
            "customerComplaintSummary" to complaintSummary.trim().take(400),
            "findings" to findings.trim().take(600),
            "diagnosis" to diagnosis.trim().take(600),
            "recommendedRepairs" to recommendedRepairs.trim().take(600),
            "vehicleCondition" to vehicleCondition.trim().take(120),
            "requiredParts" to requiredParts.trim().take(400),
            "labourRequirements" to labourRequirements.trim().take(400),
            "observations" to observations.trim().take(400),
            "checklist" to checklist.map { it.toMap() },
            "inspectedByUid" to uid,
            "inspectedByName" to actorName.trim().take(80),
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
    if (markCompleted && job.parsedStatus in setOf(JobCardStatus.CHECKED_IN, JobCardStatus.INSPECTION_PENDING, JobCardStatus.DRAFT)) {
        batch.update(
            jRef,
            mapOf("status" to JobCardStatus.INSPECTION_COMPLETED.name, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.set(
            jRef.collection("jobStatusHistory").document(),
            mapOf(
                "jobCardId" to job.id,
                "fromStatus" to job.status,
                "toStatus" to JobCardStatus.INSPECTION_COMPLETED.name,
                "reason" to "Inspection checklist & diagnosis completed",
                "pauseReason" to "",
                "workDurationMs" to 0L,
                "changedByUid" to uid,
                "changedByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }
}

suspend fun OwnerFirebaseRepository.saveJobEstimateRevision(
    garageId: String,
    job: FirestoreJobCard,
    nextRevisionNumber: Long,
    labourItems: List<EstimateLabourItem>,
    partItems: List<EstimatePartItem>,
    otherCharges: List<EstimateOtherCharge>,
    overallDiscount: Double,
    gstEnabled: Boolean,
    gstRatePercent: Double,
    notes: String,
    submitForApproval: Boolean,
    actorName: String
): Result<Unit> {
    val totals = EstimateCalculator.calculate(labourItems, partItems, otherCharges, overallDiscount, gstEnabled, gstRatePercent)
    val estStatus = if (submitForApproval) EstimateApprovalStatus.PENDING_APPROVAL else EstimateApprovalStatus.DRAFT
    val estRef = gRef(garageId).collection("jobCards").document(job.id).collection("estimates").document()
    return writeAuditAndCommit(
        garageId = garageId,
        action = "JOBCARD_ESTIMATE_CREATED",
        targetType = "JOBCARD",
        targetId = job.id,
        summary = "Saved estimate Rev #$nextRevisionNumber (₹${totals.grandTotal}) for ${job.effectiveJobCardNumber}"
    ) { batch, uid ->
        val jRef = gRef(garageId).collection("jobCards").document(job.id)
        batch.set(
            estRef,
            mapOf(
                "jobCardId" to job.id,
                "revisionNumber" to maxOf(1L, nextRevisionNumber),
                "status" to estStatus.name,
                "isShared" to submitForApproval,
                "gstEnabled" to gstEnabled,
                "gstRatePercent" to gstRatePercent,
                "labourItems" to labourItems.map { it.toMap() },
                "partItems" to partItems.map { it.toMap() },
                "otherCharges" to otherCharges.map { it.toMap() },
                "overallDiscount" to totals.overallDiscount,
                "subtotal" to totals.subtotal,
                "totalDiscount" to totals.totalDiscount,
                "taxableAmount" to totals.taxableAmount,
                "gstAmount" to totals.gstAmount,
                "grandTotal" to totals.grandTotal,
                "notes" to notes.trim().take(500),
                "createdByUid" to uid,
                "createdByName" to actorName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        val patch = mutableMapOf<String, Any>(
            "labourAmount" to totals.labourSubtotal,
            "partsAmount" to totals.partsGross,
            "estimatedTotal" to totals.grandTotal,
            "latestEstimateId" to estRef.id,
            "latestEstimateRevision" to maxOf(1L, nextRevisionNumber),
            "estimateApprovalStatus" to estStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (submitForApproval && job.parsedStatus in setOf(
                JobCardStatus.CHECKED_IN, JobCardStatus.INSPECTION_COMPLETED, JobCardStatus.ESTIMATE_PENDING
            )
        ) {
            patch["status"] = JobCardStatus.AWAITING_APPROVAL.name
            batch.set(
                jRef.collection("jobStatusHistory").document(),
                mapOf(
                    "jobCardId" to job.id,
                    "fromStatus" to job.status,
                    "toStatus" to JobCardStatus.AWAITING_APPROVAL.name,
                    "reason" to "Estimate Rev #$nextRevisionNumber submitted for customer approval",
                    "pauseReason" to "",
                    "workDurationMs" to 0L,
                    "changedByUid" to uid,
                    "changedByName" to actorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.update(jRef, patch)
    }
}

suspend fun OwnerFirebaseRepository.recordJobApproval(
    garageId: String,
    job: FirestoreJobCard,
    estimateId: String,
    recordType: String, // ESTIMATE or ADDITIONAL_WORK
    decision: EstimateApprovalStatus, // APPROVED, REJECTED, REVISION_REQUESTED
    amount: Double,
    approverName: String,
    method: ApprovalMethod,
    reason: String,
    evidenceNote: String,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_APPROVAL_RECORDED",
    targetType = "JOBCARD",
    targetId = job.id,
    summary = "$recordType ${decision.label} on ${job.effectiveJobCardNumber} by $approverName"
) { batch, uid ->
    val jRef = gRef(garageId).collection("jobCards").document(job.id)
    batch.set(
        jRef.collection("approvalRecords").document(),
        mapOf(
            "jobCardId" to job.id,
            "estimateId" to estimateId,
            "recordType" to recordType,
            "decision" to decision.name,
            "amount" to maxOf(0.0, amount),
            "reason" to reason.trim().take(300),
            "approverName" to approverName.trim().take(80),
            "method" to method.name,
            "evidenceNote" to evidenceNote.trim().take(300),
            "recordedByUid" to uid,
            "recordedByName" to actorName.trim().take(80),
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
    val patch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
    if (recordType == "ADDITIONAL_WORK") {
        patch["additionalWorkApproved"] = decision == EstimateApprovalStatus.APPROVED
        patch["additionalWorkNote"] = reason.trim().take(240)
        patch["additionalWorkCost"] = maxOf(0.0, amount)
        if (decision == EstimateApprovalStatus.APPROVED && job.parsedStatus == JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED) {
            patch["status"] = JobCardStatus.IN_PROGRESS.name
        }
    } else {
        patch["estimateApprovalStatus"] = decision.name
        if (decision == EstimateApprovalStatus.APPROVED) {
            patch["approvedAmount"] = maxOf(0.0, amount)
            if (job.parsedStatus in setOf(JobCardStatus.AWAITING_APPROVAL, JobCardStatus.ESTIMATE_PENDING, JobCardStatus.INSPECTION_COMPLETED)) {
                patch["status"] = JobCardStatus.APPROVED.name
            }
        } else {
            patch["status"] = JobCardStatus.ESTIMATE_PENDING.name
        }
    }
    batch.update(jRef, patch)
}

suspend fun OwnerFirebaseRepository.requestAdditionalWork(
    garageId: String,
    job: FirestoreJobCard,
    description: String,
    estimatedCost: Double,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_ADDITIONAL_WORK_REQUESTED",
    targetType = "JOBCARD",
    targetId = job.id,
    summary = "Additional work requested on ${job.effectiveJobCardNumber} (₹$estimatedCost)"
) { batch, uid ->
    val jRef = gRef(garageId).collection("jobCards").document(job.id)
    batch.update(
        jRef,
        mapOf(
            "additionalWorkNote" to description.trim().take(240),
            "additionalWorkCost" to maxOf(0.0, estimatedCost),
            "additionalWorkApproved" to false,
            "status" to JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
    batch.set(
        jRef.collection("repairTasks").document(),
        mapOf(
            "jobCardId" to job.id,
            "title" to "Additional Work (Awaiting Approval)",
            "description" to description.trim().take(300),
            "assignedMemberId" to "",
            "assignedMemberName" to "",
            "priority" to JobPriority.HIGH.name,
            "completed" to false,
            "completedByName" to "",
            "requiresApproval" to true,
            "approved" to false,
            "estimatedCost" to maxOf(0.0, estimatedCost),
            "createdByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
    batch.set(
        jRef.collection("jobStatusHistory").document(),
        mapOf(
            "jobCardId" to job.id,
            "fromStatus" to job.status,
            "toStatus" to JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED.name,
            "reason" to "Additional work requested: ${description.trim().take(180)}",
            "pauseReason" to "",
            "workDurationMs" to 0L,
            "changedByUid" to uid,
            "changedByName" to actorName.trim().take(80),
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
}

suspend fun OwnerFirebaseRepository.saveRepairTask(
    garageId: String,
    jobId: String,
    title: String,
    description: String,
    assignedMemberId: String,
    assignedMemberName: String,
    priority: JobPriority
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "REPAIR_TASK_ADDED",
    targetType = "JOBCARD",
    targetId = jobId,
    summary = "Added repair task '$title'"
) { batch, uid ->
    batch.set(
        gRef(garageId).collection("jobCards").document(jobId).collection("repairTasks").document(),
        mapOf(
            "jobCardId" to jobId,
            "title" to title.trim().take(120),
            "description" to description.trim().take(300),
            "assignedMemberId" to assignedMemberId,
            "assignedMemberName" to assignedMemberName,
            "priority" to priority.name,
            "completed" to false,
            "completedByName" to "",
            "requiresApproval" to false,
            "approved" to true,
            "estimatedCost" to 0.0,
            "createdByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

suspend fun OwnerFirebaseRepository.setRepairTaskCompleted(
    garageId: String,
    jobId: String,
    task: FirestoreRepairTask,
    completed: Boolean,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "REPAIR_TASK_UPDATED",
    targetType = "JOBCARD",
    targetId = jobId,
    summary = "Task '${task.title}' marked ${if (completed) "done" else "open"}"
) { batch, _ ->
    batch.update(
        gRef(garageId).collection("jobCards").document(jobId).collection("repairTasks").document(task.id),
        mapOf(
            "completed" to completed,
            "completedByName" to if (completed) actorName.trim().take(80) else "",
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

/**
 * Requests a spare part against a job card (status = PENDING).
 * IMPORTANT: Never deducts warehouse stock on request.
 */
suspend fun OwnerFirebaseRepository.requestSparePart(
    garageId: String,
    jobId: String,
    partId: String,
    partName: String,
    sku: String,
    requestedQty: Long,
    unitPriceSnapshot: Double,
    notes: String,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "PART_REQUEST_CREATED",
    targetType = "JOBCARD",
    targetId = jobId,
    summary = "Requested $requestedQty x $partName"
) { batch, uid ->
    batch.set(
        gRef(garageId).collection("jobCards").document(jobId).collection("partRequests").document(),
        mapOf(
            "jobCardId" to jobId,
            "partId" to partId,
            "partName" to partName.trim().take(120),
            "sku" to sku.trim().take(40),
            "requestedQty" to maxOf(1L, requestedQty),
            "issuedQty" to 0L,
            "usedQty" to 0L,
            "returnedQty" to 0L,
            "unitPriceSnapshot" to maxOf(0.0, unitPriceSnapshot),
            "status" to PartRequestStatus.PENDING.name,
            "notes" to notes.trim().take(240),
            "requestedByUid" to uid,
            "requestedByName" to actorName.trim().take(80),
            "processedByUid" to "",
            "processedByName" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

/**
 * Atomic inventory transaction to ISSUE stock or RETURN unused parts back to warehouse.
 * Prevents negative stock and ensures stock changes happen strictly via confirmed transactions.
 */
suspend fun OwnerFirebaseRepository.processPartRequestTransaction(
    garageId: String,
    jobId: String,
    request: FirestorePartRequest,
    newStatus: PartRequestStatus,
    qtyToMove: Long,
    actorName: String
): Result<Unit> {
    return try {
        val uid = requireUserId()
        val reqRef = gRef(garageId).collection("jobCards").document(jobId).collection("partRequests").document(request.id)
        val partRef = if (request.partId.isNotBlank()) gRef(garageId).collection("parts").document(request.partId) else null
        val auditRef = db.collection("auditLogs").document()

        db.runTransaction { tx ->
            val currentSnap = tx.get(reqRef)
            val currentIssued = currentSnap.getLong("issuedQty") ?: 0L
            val currentReturned = currentSnap.getLong("returnedQty") ?: 0L
            val currentUsed = currentSnap.getLong("usedQty") ?: 0L

            when (newStatus) {
                PartRequestStatus.ISSUED -> {
                    require(qtyToMove > 0L) { "Issue quantity must be at least 1." }
                    if (partRef != null) {
                        val pSnap = tx.get(partRef)
                        require(pSnap.exists()) { "Inventory part no longer exists." }
                        val avail = pSnap.getLong("quantity") ?: 0L
                        require(avail >= qtyToMove) { "Insufficient stock ($avail available)." }
                        tx.update(partRef, mapOf("quantity" to (avail - qtyToMove), "updatedAt" to FieldValue.serverTimestamp()))
                    }
                    tx.update(
                        reqRef,
                        mapOf(
                            "status" to PartRequestStatus.ISSUED.name,
                            "issuedQty" to (currentIssued + qtyToMove),
                            "processedByUid" to uid,
                            "processedByName" to actorName.trim().take(80),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                PartRequestStatus.RETURNED -> {
                    val maxReturnable = (currentIssued - currentUsed - currentReturned).coerceAtLeast(0L)
                    require(qtyToMove in 1L..maxReturnable) { "Can return at most $maxReturnable unused unit(s)." }
                    if (partRef != null) {
                        val pSnap = tx.get(partRef)
                        if (pSnap.exists()) {
                            val avail = pSnap.getLong("quantity") ?: 0L
                            tx.update(partRef, mapOf("quantity" to (avail + qtyToMove), "updatedAt" to FieldValue.serverTimestamp()))
                        }
                    }
                    tx.update(
                        reqRef,
                        mapOf(
                            "status" to PartRequestStatus.RETURNED.name,
                            "returnedQty" to (currentReturned + qtyToMove),
                            "processedByUid" to uid,
                            "processedByName" to actorName.trim().take(80),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                else -> {
                    tx.update(
                        reqRef,
                        mapOf(
                            "status" to newStatus.name,
                            "processedByUid" to uid,
                            "processedByName" to actorName.trim().take(80),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            tx.set(
                auditRef,
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to "PART_REQUEST_${newStatus.name}",
                    "targetType" to "JOBCARD",
                    "targetId" to jobId,
                    "summary" to "${newStatus.label} $qtyToMove x ${request.partName}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/jobCards/$jobId/partRequests/${request.id}")
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.recordPartUsage(
    garageId: String,
    jobId: String,
    request: FirestorePartRequest,
    usedQty: Long,
    notes: String
): Result<Unit> {
    val maxUsable = (request.issuedQty - request.returnedQty).coerceAtLeast(0L)
    if (usedQty !in 0L..maxUsable) {
        return Result.failure(IllegalArgumentException("Used quantity must be between 0 and $maxUsable issued unit(s)."))
    }
    return writeAuditAndCommit(
        garageId = garageId,
        action = "PART_USAGE_RECORDED",
        targetType = "JOBCARD",
        targetId = jobId,
        summary = "Recorded $usedQty used of ${request.partName}"
    ) { batch, _ ->
        batch.update(
            gRef(garageId).collection("jobCards").document(jobId).collection("partRequests").document(request.id),
            mapOf("usedQty" to usedQty, "notes" to notes.trim().take(240), "updatedAt" to FieldValue.serverTimestamp())
        )
    }
}

suspend fun OwnerFirebaseRepository.addJobCardPhotoReference(
    garageId: String,
    job: FirestoreJobCard,
    photo: VehiclePhotoReference
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_PHOTO_ATTACHED",
    targetType = "JOBCARD",
    targetId = job.id,
    summary = "Attached ${photo.category} photo to ${job.effectiveJobCardNumber}"
) { batch, _ ->
    val updated = (job.parsedArrivalPhotos + photo).map { it.toFirestoreMap() }
    batch.update(
        gRef(garageId).collection("jobCards").document(job.id),
        mapOf("arrivalPhotos" to updated, "updatedAt" to FieldValue.serverTimestamp())
    )
}

suspend fun OwnerFirebaseRepository.saveQualityCheck(
    garageId: String,
    job: FirestoreJobCard,
    passed: Boolean,
    checklist: List<JobChecklistEntry>,
    notes: String,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_QUALITY_CHECK",
    targetType = "JOBCARD",
    targetId = job.id,
    summary = "Quality check ${if (passed) "PASSED" else "FAILED"} for ${job.effectiveJobCardNumber}"
) { batch, uid ->
    val jRef = gRef(garageId).collection("jobCards").document(job.id)
    batch.set(
        jRef.collection("qualityChecks").document(),
        mapOf(
            "jobCardId" to job.id,
            "passed" to passed,
            "checklist" to checklist.map { it.toMap() },
            "notes" to notes.trim().take(500),
            "checkedByUid" to uid,
            "checkedByName" to actorName.trim().take(80),
            "photoRefId" to "",
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
    val nextStatus = if (passed) JobCardStatus.READY_FOR_DELIVERY else JobCardStatus.IN_PROGRESS
    batch.update(
        jRef,
        mapOf(
            "qualityCheckPassed" to passed,
            "status" to nextStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
    batch.set(
        jRef.collection("jobStatusHistory").document(),
        mapOf(
            "jobCardId" to job.id,
            "fromStatus" to job.status,
            "toStatus" to nextStatus.name,
            "reason" to if (passed) "Quality check passed — ready for delivery" else "Quality check failed — returned to repair: ${notes.trim().take(160)}",
            "pauseReason" to "",
            "workDurationMs" to 0L,
            "changedByUid" to uid,
            "changedByName" to actorName.trim().take(80),
            "createdAt" to FieldValue.serverTimestamp()
        )
    )
}
