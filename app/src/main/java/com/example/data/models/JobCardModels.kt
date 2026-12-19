package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

enum class JobPriority(val label: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High"),
    URGENT("Urgent");

    companion object {
        fun safeParse(raw: String?): JobPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class EstimateApprovalStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    REVISION_REQUESTED("Revision Requested");

    companion object {
        fun safeParse(raw: String?): EstimateApprovalStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class PartRequestStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    ISSUED("Issued"),
    RETURNED("Returned");

    companion object {
        fun safeParse(raw: String?): PartRequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ApprovalMethod(val label: String) {
    IN_PERSON("In-Person Sign-Off"),
    PHONE_CALL("Phone Call Confirmed"),
    WHATSAPP_CONFIRMED("WhatsApp Message Confirmed"),
    EMAIL_CONFIRMED("Email Confirmed");

    companion object {
        fun safeParse(raw: String?): ApprovalMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IN_PERSON
    }
}

enum class JobDateFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom Range")
}

enum class RepairPhotoCategory(val label: String) {
    BEFORE_SERVICE("Before Service"),
    INSPECTION("Inspection"),
    REPAIR_PROGRESS("Repair Progress"),
    PARTS_REPLACEMENT("Parts Replacement"),
    AFTER_SERVICE("After Service"),
    QUALITY_CHECK("Quality Check"),
    DOCUMENT("Document")
}

enum class ChecklistItemResult(val label: String) {
    OK("OK"),
    NEEDS_ATTENTION("Needs Attention"),
    REPLACE("Replace"),
    N_A("N/A");

    companion object {
        fun safeParse(raw: String?): ChecklistItemResult =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OK
    }
}

enum class CommunicationTriggerEvent(val label: String, val templateKey: String) {
    VEHICLE_RECEIVED("Vehicle Received", "VEHICLE_RECEIVED"),
    INSPECTION_COMPLETED("Inspection Completed", "INSPECTION_COMPLETED"),
    ESTIMATE_READY("Estimate Ready", "ESTIMATE_READY"),
    APPROVAL_REQUIRED("Approval Required", "APPROVAL_REQUIRED"),
    REPAIR_STARTED("Repair Started", "REPAIR_STARTED"),
    ADDITIONAL_WORK_REQUIRED("Additional Work Required", "ADDITIONAL_WORK_REQUIRED"),
    REPAIR_COMPLETED("Repair Completed", "REPAIR_COMPLETED"),
    READY_FOR_DELIVERY("Ready for Delivery", "READY_FOR_DELIVERY")
}

val DEFAULT_COMPLAINT_CATEGORIES = listOf(
    "Engine noise",
    "Brake issue",
    "Clutch problem",
    "Battery issue",
    "AC not working",
    "General servicing",
    "Electrical problem",
    "Accident damage",
    "Suspension / Steering",
    "Tyres / Wheel Alignment",
    "Other"
)

val DEFAULT_JOB_INSPECTION_CATEGORIES = listOf(
    "Engine",
    "Brakes",
    "Clutch",
    "Suspension",
    "Tyres",
    "Battery",
    "Electrical system",
    "AC system",
    "Lights",
    "Fluids",
    "General inspection"
)

val DEFAULT_QUALITY_CHECK_ITEMS = listOf(
    "Repair completed",
    "Brakes checked",
    "Lights checked",
    "Engine checked",
    "Test drive completed (if applicable)",
    "Tools removed from bay & cabin",
    "Vehicle cleaned (if included)",
    "Customer complaints addressed"
)

data class JobComplaint(
    val id: String = "cmp_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val category: String = "General servicing",
    val description: String = "",
    val priority: String = JobPriority.NORMAL.name,
    val voiceCaptured: Boolean = false,
    val voiceReviewed: Boolean = false,
    val photoRefId: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "category" to category.take(60),
        "description" to description.trim().take(300),
        "priority" to priority,
        "voiceCaptured" to voiceCaptured,
        "voiceReviewed" to voiceReviewed,
        "photoRefId" to photoRefId
    )
}

data class JobChecklistEntry(
    val category: String = "General inspection",
    val label: String = "",
    val result: String = ChecklistItemResult.OK.name,
    val note: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "category" to category.take(60),
        "label" to label.take(120),
        "result" to result,
        "note" to note.trim().take(200)
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreJobInspection(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val vehicleId: String = "",
    val customerComplaintSummary: String = "",
    val findings: String = "",
    val diagnosis: String = "",
    val recommendedRepairs: String = "",
    val vehicleCondition: String = "Good",
    val requiredParts: String = "",
    val labourRequirements: String = "",
    val observations: String = "",
    val checklist: List<Map<String, Any>> = emptyList(),
    val inspectedByUid: String = "",
    val inspectedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedChecklist: List<JobChecklistEntry>
        get() = checklist.map { m ->
            JobChecklistEntry(
                category = m["category"] as? String ?: "General",
                label = m["label"] as? String ?: "",
                result = m["result"] as? String ?: ChecklistItemResult.OK.name,
                note = m["note"] as? String ?: ""
            )
        }
}

@Keep
@IgnoreExtraProperties
data class FirestoreInspectionTemplate(
    @DocumentId val id: String = "default",
    val categories: List<String> = DEFAULT_JOB_INSPECTION_CATEGORIES,
    val qualityItems: List<String> = DEFAULT_QUALITY_CHECK_ITEMS,
    val termsAndConditions: String = "1. Estimates are subject to customer approval before chargeable repairs.\n2. Additional work discovered during teardown requires separate approval.\n3. Vehicle is handed over subject to payment and delivery verification.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class EstimateLabourItem(
    val id: String = "lab_${UUID.randomUUID().toString().replace("-", "").take(6)}",
    val description: String = "",
    val hours: Double = 1.0,
    val unitPrice: Double = 0.0
) {
    val lineTotal: Double get() = roundMoney(hours.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0))
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "description" to description.trim().take(120),
        "hours" to hours.coerceAtLeast(0.0),
        "unitPrice" to unitPrice.coerceAtLeast(0.0),
        "total" to lineTotal
    )
}

data class EstimatePartItem(
    val id: String = "prt_${UUID.randomUUID().toString().replace("-", "").take(6)}",
    val partId: String = "",
    val partName: String = "",
    val partNumber: String = "",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxRatePercent: Double = 18.0
) {
    val grossAmount: Double get() = roundMoney(quantity.coerceAtLeast(0.0) * unitPrice.coerceAtLeast(0.0))
    val taxableAmount: Double get() = roundMoney((grossAmount - discountAmount.coerceAtLeast(0.0)).coerceAtLeast(0.0))
    val taxAmount: Double get() = roundMoney(taxableAmount * (taxRatePercent.coerceIn(0.0, 100.0) / 100.0))
    val lineTotal: Double get() = roundMoney(taxableAmount + taxAmount)
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "partId" to partId,
        "partName" to partName.trim().take(120),
        "partNumber" to partNumber.trim().take(50),
        "quantity" to quantity.coerceAtLeast(0.0),
        "unitPrice" to unitPrice.coerceAtLeast(0.0),
        "discountAmount" to discountAmount.coerceAtLeast(0.0),
        "taxRatePercent" to taxRatePercent.coerceIn(0.0, 100.0),
        "total" to lineTotal
    )
}

data class EstimateOtherCharge(
    val id: String = "chg_${UUID.randomUUID().toString().replace("-", "").take(6)}",
    val label: String = "",
    val amount: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "label" to label.trim().take(100),
        "amount" to amount.coerceAtLeast(0.0)
    )
}

data class EstimateTotals(
    val labourSubtotal: Double,
    val partsGross: Double,
    val partsDiscount: Double,
    val otherSubtotal: Double,
    val subtotal: Double,
    val overallDiscount: Double,
    val totalDiscount: Double,
    val taxableAmount: Double,
    val gstAmount: Double,
    val grandTotal: Double
)

object EstimateCalculator {
    fun calculate(
        labourItems: List<EstimateLabourItem>,
        partItems: List<EstimatePartItem>,
        otherCharges: List<EstimateOtherCharge>,
        overallDiscount: Double = 0.0,
        gstEnabled: Boolean = true,
        defaultGstRatePercent: Double = 18.0
    ): EstimateTotals {
        val labourSub = roundMoney(labourItems.sumOf { it.lineTotal })
        val partsGross = roundMoney(partItems.sumOf { it.grossAmount })
        val partsDisc = roundMoney(partItems.sumOf { it.discountAmount.coerceAtLeast(0.0).coerceAtMost(it.grossAmount) })
        val partsTaxableRaw = roundMoney((partsGross - partsDisc).coerceAtLeast(0.0))
        val otherSub = roundMoney(otherCharges.sumOf { it.amount.coerceAtLeast(0.0) })
        val subtotal = roundMoney(labourSub + partsGross + otherSub)
        val clampedOverallDisc = roundMoney(overallDiscount.coerceAtLeast(0.0).coerceAtMost(labourSub + partsTaxableRaw + otherSub))
        val totalDiscount = roundMoney(partsDisc + clampedOverallDisc)
        val taxableAmount = roundMoney((subtotal - totalDiscount).coerceAtLeast(0.0))

        val gstAmount = if (!gstEnabled) {
            0.0
        } else {
            val partsTax = partItems.sumOf { item ->
                val base = (item.grossAmount - item.discountAmount.coerceAtLeast(0.0).coerceAtMost(item.grossAmount)).coerceAtLeast(0.0)
                base * (item.taxRatePercent.coerceIn(0.0, 100.0) / 100.0)
            }
            val serviceTaxable = (labourSub + otherSub - clampedOverallDisc).coerceAtLeast(0.0)
            val serviceTax = serviceTaxable * (defaultGstRatePercent.coerceIn(0.0, 100.0) / 100.0)
            val extraDiscFactor = if (clampedOverallDisc > (labourSub + otherSub) && partsTaxableRaw > 0.0) {
                val spill = clampedOverallDisc - (labourSub + otherSub)
                ((partsTaxableRaw - spill) / partsTaxableRaw).coerceIn(0.0, 1.0)
            } else 1.0
            roundMoney(partsTax * extraDiscFactor + serviceTax)
        }
        val grandTotal = roundMoney(taxableAmount + gstAmount)
        return EstimateTotals(
            labourSubtotal = labourSub,
            partsGross = partsGross,
            partsDiscount = partsDisc,
            otherSubtotal = otherSub,
            subtotal = subtotal,
            overallDiscount = clampedOverallDisc,
            totalDiscount = totalDiscount,
            taxableAmount = taxableAmount,
            gstAmount = gstAmount,
            grandTotal = grandTotal
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreJobEstimate(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val revisionNumber: Long = 1L,
    val status: String = EstimateApprovalStatus.DRAFT.name,
    val isShared: Boolean = false,
    val gstEnabled: Boolean = true,
    val gstRatePercent: Double = 18.0,
    val labourItems: List<Map<String, Any>> = emptyList(),
    val partItems: List<Map<String, Any>> = emptyList(),
    val otherCharges: List<Map<String, Any>> = emptyList(),
    val overallDiscount: Double = 0.0,
    val subtotal: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val taxableAmount: Double = 0.0,
    val gstAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val notes: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedStatus: EstimateApprovalStatus get() = EstimateApprovalStatus.safeParse(status)

    val parsedLabour: List<EstimateLabourItem>
        get() = labourItems.map { m ->
            EstimateLabourItem(
                id = m["id"] as? String ?: "",
                description = m["description"] as? String ?: "",
                hours = (m["hours"] as? Number)?.toDouble() ?: 0.0,
                unitPrice = (m["unitPrice"] as? Number)?.toDouble() ?: 0.0
            )
        }

    val parsedParts: List<EstimatePartItem>
        get() = partItems.map { m ->
            EstimatePartItem(
                id = m["id"] as? String ?: "",
                partId = m["partId"] as? String ?: "",
                partName = m["partName"] as? String ?: "",
                partNumber = m["partNumber"] as? String ?: "",
                quantity = (m["quantity"] as? Number)?.toDouble() ?: 0.0,
                unitPrice = (m["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                discountAmount = (m["discountAmount"] as? Number)?.toDouble() ?: 0.0,
                taxRatePercent = (m["taxRatePercent"] as? Number)?.toDouble() ?: 18.0
            )
        }

    val parsedOther: List<EstimateOtherCharge>
        get() = otherCharges.map { m ->
            EstimateOtherCharge(
                id = m["id"] as? String ?: "",
                label = m["label"] as? String ?: "",
                amount = (m["amount"] as? Number)?.toDouble() ?: 0.0
            )
        }
}

@Keep
@IgnoreExtraProperties
data class FirestoreJobApproval(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val estimateId: String = "",
    val recordType: String = "ESTIMATE", // ESTIMATE or ADDITIONAL_WORK
    val decision: String = EstimateApprovalStatus.APPROVED.name, // APPROVED, REJECTED, REVISION_REQUESTED
    val amount: Double = 0.0,
    val reason: String = "",
    val approverName: String = "",
    val method: String = ApprovalMethod.IN_PERSON.name,
    val evidenceNote: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreRepairTask(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val title: String = "",
    val description: String = "",
    val assignedMemberId: String = "",
    val assignedMemberName: String = "",
    val priority: String = JobPriority.NORMAL.name,
    val completed: Boolean = false,
    val completedByName: String = "",
    val requiresApproval: Boolean = false,
    val approved: Boolean = true,
    val estimatedCost: Double = 0.0,
    val createdByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreJobStatusEntry(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val fromStatus: String = "",
    val toStatus: String = "",
    val reason: String = "",
    val pauseReason: String = "",
    val workDurationMs: Long = 0L,
    val changedByUid: String = "",
    val changedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePartRequest(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val partId: String = "",
    val partName: String = "",
    val sku: String = "",
    val requestedQty: Long = 1L,
    val issuedQty: Long = 0L,
    val usedQty: Long = 0L,
    val returnedQty: Long = 0L,
    val unitPriceSnapshot: Double = 0.0,
    val status: String = PartRequestStatus.PENDING.name,
    val notes: String = "",
    val requestedByUid: String = "",
    val requestedByName: String = "",
    val processedByUid: String = "",
    val processedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: PartRequestStatus get() = PartRequestStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class FirestoreQualityCheck(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val passed: Boolean = false,
    val checklist: List<Map<String, Any>> = emptyList(),
    val notes: String = "",
    val checkedByUid: String = "",
    val checkedByName: String = "",
    val photoRefId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class JobTimelineItem(
    val id: String,
    val timestampMs: Long,
    val category: String,
    val title: String,
    val detail: String,
    val actorName: String
)

data class MechanicWorkloadSummary(
    val member: FirestoreGarageMember,
    val activeJobCount: Int,
    val urgentJobCount: Int,
    val suggestedScore: Int // lower = more available
)

data class JobCardDashboardSummary(
    val total: Int,
    val newToday: Int,
    val inspectionPending: Int,
    val estimatePending: Int,
    val awaitingApproval: Int,
    val approved: Int,
    val inProgress: Int,
    val waitingForParts: Int,
    val qualityCheckPending: Int,
    val readyForDelivery: Int,
    val overdue: Int,
    val completed: Int
)

fun roundMoney(value: Double): Double = (value * 100.0).roundToLong() / 100.0

fun formatJobCardNumber(year: Int, sequence: Long): String =
    String.format(Locale.US, "GF-%04d-%06d", year, sequence.coerceAtLeast(1L))

/**
 * Enforces valid lifecycle transitions so jobs cannot skip mandatory stages
 * (e.g., Delivered requires Ready for Delivery + Quality Check passed).
 */
object JobCardTransitionPolicy {

    private val allowedMap: Map<JobCardStatus, Set<JobCardStatus>> = mapOf(
        JobCardStatus.DRAFT to setOf(
            JobCardStatus.CHECKED_IN, JobCardStatus.INSPECTION_PENDING, JobCardStatus.CANCELLED
        ),
        JobCardStatus.CHECKED_IN to setOf(
            JobCardStatus.INSPECTION_PENDING, JobCardStatus.INSPECTION_COMPLETED,
            JobCardStatus.ESTIMATE_PENDING, JobCardStatus.CANCELLED
        ),
        JobCardStatus.INSPECTION_PENDING to setOf(
            JobCardStatus.INSPECTION_COMPLETED, JobCardStatus.ESTIMATE_PENDING,
            JobCardStatus.PAUSED, JobCardStatus.CANCELLED
        ),
        JobCardStatus.INSPECTION_COMPLETED to setOf(
            JobCardStatus.ESTIMATE_PENDING, JobCardStatus.AWAITING_APPROVAL,
            JobCardStatus.APPROVED, JobCardStatus.CANCELLED
        ),
        JobCardStatus.ESTIMATE_PENDING to setOf(
            JobCardStatus.AWAITING_APPROVAL, JobCardStatus.APPROVED,
            JobCardStatus.IN_PROGRESS, JobCardStatus.CANCELLED
        ),
        JobCardStatus.AWAITING_APPROVAL to setOf(
            JobCardStatus.APPROVED, JobCardStatus.ESTIMATE_PENDING,
            JobCardStatus.CANCELLED
        ),
        JobCardStatus.APPROVED to setOf(
            JobCardStatus.IN_PROGRESS, JobCardStatus.WAITING_FOR_PARTS,
            JobCardStatus.PAUSED, JobCardStatus.CANCELLED
        ),
        JobCardStatus.IN_PROGRESS to setOf(
            JobCardStatus.PAUSED, JobCardStatus.WAITING_FOR_PARTS,
            JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED, JobCardStatus.REPAIR_COMPLETED,
            JobCardStatus.QUALITY_CHECK, JobCardStatus.CANCELLED
        ),
        JobCardStatus.PAUSED to setOf(
            JobCardStatus.IN_PROGRESS, JobCardStatus.WAITING_FOR_PARTS,
            JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED, JobCardStatus.CANCELLED
        ),
        JobCardStatus.WAITING_FOR_PARTS to setOf(
            JobCardStatus.IN_PROGRESS, JobCardStatus.PAUSED,
            JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED, JobCardStatus.CANCELLED
        ),
        JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED to setOf(
            JobCardStatus.APPROVED, JobCardStatus.IN_PROGRESS,
            JobCardStatus.WAITING_FOR_PARTS, JobCardStatus.PAUSED, JobCardStatus.CANCELLED
        ),
        JobCardStatus.REPAIR_COMPLETED to setOf(
            JobCardStatus.QUALITY_CHECK, JobCardStatus.IN_PROGRESS
        ),
        JobCardStatus.QUALITY_CHECK to setOf(
            JobCardStatus.READY_FOR_DELIVERY, JobCardStatus.IN_PROGRESS
        ),
        JobCardStatus.READY_FOR_DELIVERY to setOf(
            JobCardStatus.DELIVERED, JobCardStatus.IN_PROGRESS, JobCardStatus.QUALITY_CHECK
        ),
        JobCardStatus.DELIVERED to emptySet(),
        JobCardStatus.CANCELLED to emptySet()
    )

    fun allowedNextStatuses(current: JobCardStatus): Set<JobCardStatus> =
        allowedMap[current].orEmpty()

    fun validateTransition(
        job: FirestoreJobCard,
        target: JobCardStatus,
        hasReason: Boolean = false
    ): String? {
        val current = job.parsedStatus
        if (current == target) return null
        if (target !in allowedNextStatuses(current)) {
            return "Cannot move directly from '${current.label}' to '${target.label}'."
        }
        if (target == JobCardStatus.READY_FOR_DELIVERY && !job.qualityCheckPassed) {
            return "Complete a passing Quality Check before marking Ready for Delivery."
        }
        if (target == JobCardStatus.DELIVERED) {
            if (!job.qualityCheckPassed) return "Passing Quality Check is required before delivery."
            if (job.customerId.isBlank() || job.vehicleId.isBlank()) {
                return "Linked customer and vehicle records are required before delivery."
            }
        }
        if (target == JobCardStatus.PAUSED && !hasReason) {
            return "Please enter a pause reason."
        }
        if (target == JobCardStatus.CANCELLED && !hasReason) {
            return "Please enter a cancellation reason."
        }
        return null
    }
}

object JobCardAnalyticsCalculator {

    fun calculateSummary(jobs: List<FirestoreJobCard>, nowMs: Long = System.currentTimeMillis()): JobCardDashboardSummary {
        val startOfTodayMs = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return JobCardDashboardSummary(
            total = jobs.size,
            newToday = jobs.count { (it.createdAt?.toDate()?.time ?: 0L) >= startOfTodayMs },
            inspectionPending = jobs.count { it.parsedStatus == JobCardStatus.INSPECTION_PENDING || it.parsedStatus == JobCardStatus.CHECKED_IN },
            estimatePending = jobs.count { it.parsedStatus == JobCardStatus.ESTIMATE_PENDING },
            awaitingApproval = jobs.count {
                it.parsedStatus == JobCardStatus.AWAITING_APPROVAL || it.parsedStatus == JobCardStatus.ADDITIONAL_APPROVAL_REQUIRED
            },
            approved = jobs.count { it.parsedStatus == JobCardStatus.APPROVED },
            inProgress = jobs.count { it.parsedStatus == JobCardStatus.IN_PROGRESS || it.parsedStatus == JobCardStatus.PAUSED },
            waitingForParts = jobs.count { it.parsedStatus == JobCardStatus.WAITING_FOR_PARTS },
            qualityCheckPending = jobs.count {
                it.parsedStatus == JobCardStatus.QUALITY_CHECK || it.parsedStatus == JobCardStatus.REPAIR_COMPLETED
            },
            readyForDelivery = jobs.count { it.parsedStatus == JobCardStatus.READY_FOR_DELIVERY },
            overdue = jobs.count { it.parsedStatus.isActive && it.dueDateMs in 1L until nowMs },
            completed = jobs.count { it.parsedStatus == JobCardStatus.DELIVERED }
        )
    }

    fun filterAndSearch(
        jobs: List<FirestoreJobCard>,
        query: String,
        statusFilter: JobCardStatus?,
        dateFilter: JobDateFilter,
        customStartMs: Long?,
        customEndMs: Long?,
        mechanicId: String,
        staffId: String,
        vehicleType: String,
        branchId: String,
        customersById: Map<String, FirestoreCustomer>,
        vehiclesById: Map<String, FirestoreVehicle>,
        nowMs: Long = System.currentTimeMillis()
    ): List<FirestoreJobCard> {
        val startOfTodayMs = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val q = query.trim().lowercase(Locale.ROOT)
        return jobs.filter { job ->
            if (branchId.isNotBlank() && job.branchId.isNotBlank() && job.branchId != branchId) return@filter false
            if (statusFilter != null && job.parsedStatus != statusFilter) return@filter false
            if (mechanicId.isNotBlank() && mechanicId !in job.effectiveMechanicIds) return@filter false
            if (staffId.isNotBlank() && staffId !in job.assignedStaffIds && job.createdBy != staffId) return@filter false

            val vehType = job.vehicleType.ifBlank { vehiclesById[job.vehicleId]?.vehicleType.orEmpty() }
            if (vehicleType.isNotBlank() && !vehType.equals(vehicleType, ignoreCase = true)) return@filter false

            val createdMs = job.createdAt?.toDate()?.time ?: nowMs
            val passesDate = when (dateFilter) {
                JobDateFilter.ALL -> true
                JobDateFilter.TODAY -> createdMs >= startOfTodayMs
                JobDateFilter.THIS_WEEK -> createdMs >= nowMs - TimeUnit.DAYS.toMillis(7)
                JobDateFilter.THIS_MONTH -> createdMs >= nowMs - TimeUnit.DAYS.toMillis(30)
                JobDateFilter.CUSTOM -> {
                    val s = customStartMs ?: 0L
                    val e = customEndMs ?: Long.MAX_VALUE
                    createdMs in s..e
                }
            }
            if (!passesDate) return@filter false

            if (q.isNotBlank()) {
                val phone = job.customerPhone.ifBlank { customersById[job.customerId]?.phone.orEmpty() }
                val matches = job.effectiveJobCardNumber.lowercase(Locale.ROOT).contains(q) ||
                    job.vehicleReg.lowercase(Locale.ROOT).contains(q) ||
                    job.customerName.lowercase(Locale.ROOT).contains(q) ||
                    phone.lowercase(Locale.ROOT).contains(q) ||
                    job.complaint.lowercase(Locale.ROOT).contains(q)
                if (!matches) return@filter false
            }
            true
        }
    }

    fun calculateMechanicWorkloads(
        members: List<FirestoreGarageMember>,
        jobs: List<FirestoreJobCard>
    ): List<MechanicWorkloadSummary> {
        val activeJobs = jobs.filter { it.parsedStatus.isActive }
        return members
            .filter { it.active && it.parsedRole == UserRole.MECHANIC }
            .map { mech ->
                val assigned = activeJobs.filter { mech.uid in it.effectiveMechanicIds }
                val urgent = assigned.count {
                    JobPriority.safeParse(it.priority) in setOf(JobPriority.HIGH, JobPriority.URGENT)
                }
                MechanicWorkloadSummary(
                    member = mech,
                    activeJobCount = assigned.size,
                    urgentJobCount = urgent,
                    suggestedScore = assigned.size * 2 + urgent
                )
            }
            .sortedBy { it.suggestedScore }
    }

    /** Deterministic, human-reviewed helper for suggesting checklist items from complaints. */
    fun suggestInspectionCategories(complaints: List<JobComplaint>): List<String> {
        val text = complaints.joinToString(" ") { "${it.category} ${it.description}" }.lowercase(Locale.ROOT)
        return buildSet {
            add("General inspection")
            if (text.contains("engine") || text.contains("noise") || text.contains("oil") || text.contains("smoke")) {
                add("Engine"); add("Fluids")
            }
            if (text.contains("brake") || text.contains("pad") || text.contains("disc")) add("Brakes")
            if (text.contains("clutch") || text.contains("gear")) add("Clutch")
            if (text.contains("battery") || text.contains("start") || text.contains("electric") || text.contains("light")) {
                add("Battery"); add("Electrical system"); add("Lights")
            }
            if (text.contains("ac") || text.contains("cool")) add("AC system")
            if (text.contains("tyre") || text.contains("tire") || text.contains("wheel") || text.contains("suspension")) {
                add("Tyres"); add("Suspension")
            }
        }.toList()
    }

    /** Deterministic missing-info checks so staff never miss critical job card fields. */
    fun detectMissingInfo(job: FirestoreJobCard): List<String> = buildList {
        if (job.customerId.isBlank()) add("Customer record is not linked.")
        if (job.vehicleId.isBlank()) add("Vehicle record is not linked.")
        if (job.odometerReading <= 0L) add("Arrival odometer reading is missing.")
        if (job.parsedComplaints.isEmpty()) add("No customer complaints registered.")
        if (job.effectiveMechanicIds.isEmpty()) add("No mechanic assigned yet.")
        if (job.dueDateMs <= 0L) add("Expected delivery date not set.")
        if (job.parsedStatus in setOf(JobCardStatus.APPROVED, JobCardStatus.IN_PROGRESS) && job.latestEstimateId.isBlank()) {
            add("No formal estimate revision attached.")
        }
    }

    /** Factual, non-hallucinating summary for authorized human review. */
    fun buildFactualSummary(
        job: FirestoreJobCard,
        inspections: List<FirestoreJobInspection>,
        estimates: List<FirestoreJobEstimate>,
        partRequests: List<FirestorePartRequest>,
        qualityChecks: List<FirestoreQualityCheck>
    ): String {
        val parts = mutableListOf<String>()
        parts += "${job.effectiveJobCardNumber} (${job.vehicleReg}) is currently ${job.parsedStatus.label}."
        if (job.parsedComplaints.isNotEmpty()) {
            parts += "${job.parsedComplaints.size} complaint(s) logged: ${job.parsedComplaints.take(3).joinToString("; ") { it.category }}."
        }
        if (inspections.isNotEmpty()) {
            parts += "${inspections.size} inspection record(s) saved; latest diagnosis: ${inspections.first().diagnosis.ifBlank { "not recorded" }}."
        }
        val latestEst = estimates.maxByOrNull { it.revisionNumber }
        if (latestEst != null) {
            parts += "Estimate Rev #${latestEst.revisionNumber} is ${latestEst.parsedStatus.label}."
        }
        if (partRequests.isNotEmpty()) {
            parts += "${partRequests.size} spare part request(s) (${partRequests.count { it.parsedStatus == PartRequestStatus.ISSUED }} issued)."
        }
        val latestQc = qualityChecks.firstOrNull()
        if (latestQc != null) {
            parts += "Latest quality check: ${if (latestQc.passed) "PASSED" else "FAILED"}."
        }
        return parts.joinToString(" ")
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0m"
        val totalMinutes = ms / 60_000L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }

    fun buildTimeline(
        job: FirestoreJobCard,
        statusHistory: List<FirestoreJobStatusEntry>,
        inspections: List<FirestoreJobInspection>,
        estimates: List<FirestoreJobEstimate>,
        approvals: List<FirestoreJobApproval>,
        partRequests: List<FirestorePartRequest>,
        qualityChecks: List<FirestoreQualityCheck>
    ): List<JobTimelineItem> = buildList {
        add(
            JobTimelineItem(
                id = "created_${job.id}",
                timestampMs = job.createdAt?.toDate()?.time ?: 0L,
                category = "CREATED",
                title = "Job Card Created (${job.effectiveJobCardNumber})",
                detail = "${job.vehicleReg} • ${job.parsedComplaints.size} complaint(s) logged",
                actorName = job.createdByName
            )
        )
        statusHistory.forEach { st ->
            add(
                JobTimelineItem(
                    id = "st_${st.id}",
                    timestampMs = st.createdAt?.toDate()?.time ?: 0L,
                    category = "STATUS",
                    title = "${JobCardStatus.safeParse(st.toStatus).label}",
                    detail = buildString {
                        if (st.fromStatus.isNotBlank()) append("From ${JobCardStatus.safeParse(st.fromStatus).label}")
                        if (st.pauseReason.isNotBlank()) append(" • Pause: ${st.pauseReason}")
                        if (st.reason.isNotBlank()) append(" • ${st.reason}")
                        if (st.workDurationMs > 0L) append(" • Logged: ${formatDuration(st.workDurationMs)}")
                    }.trim().trimStart('•').trim(),
                    actorName = st.changedByName
                )
            )
        }
        inspections.forEach { ins ->
            add(
                JobTimelineItem(
                    id = "ins_${ins.id}",
                    timestampMs = ins.createdAt?.toDate()?.time ?: 0L,
                    category = "INSPECTION",
                    title = "Inspection Recorded",
                    detail = ins.diagnosis.ifBlank { ins.findings.ifBlank { "${ins.parsedChecklist.size} checklist items" } },
                    actorName = ins.inspectedByName
                )
            )
        }
        estimates.forEach { est ->
            add(
                JobTimelineItem(
                    id = "est_${est.id}",
                    timestampMs = est.createdAt?.toDate()?.time ?: 0L,
                    category = "ESTIMATE",
                    title = "Estimate Rev #${est.revisionNumber} (${est.parsedStatus.label})",
                    detail = "Grand total: ₹${String.format(Locale.US, "%.2f", est.grandTotal)}",
                    actorName = est.createdByName
                )
            )
        }
        approvals.forEach { app ->
            add(
                JobTimelineItem(
                    id = "app_${app.id}",
                    timestampMs = app.createdAt?.toDate()?.time ?: 0L,
                    category = "APPROVAL",
                    title = "${if (app.recordType == "ADDITIONAL_WORK") "Additional Work" else "Estimate"} ${app.decision}",
                    detail = "${app.approverName} via ${ApprovalMethod.safeParse(app.method).label}" +
                        if (app.reason.isNotBlank()) " • ${app.reason}" else "",
                    actorName = app.recordedByName
                )
            )
        }
        partRequests.forEach { pr ->
            add(
                JobTimelineItem(
                    id = "pr_${pr.id}",
                    timestampMs = (pr.updatedAt ?: pr.createdAt)?.toDate()?.time ?: 0L,
                    category = "PARTS",
                    title = "Part ${pr.parsedStatus.label}: ${pr.partName}",
                    detail = "Req: ${pr.requestedQty} • Issued: ${pr.issuedQty} • Used: ${pr.usedQty} • Returned: ${pr.returnedQty}",
                    actorName = pr.processedByName.ifBlank { pr.requestedByName }
                )
            )
        }
        qualityChecks.forEach { qc ->
            add(
                JobTimelineItem(
                    id = "qc_${qc.id}",
                    timestampMs = qc.createdAt?.toDate()?.time ?: 0L,
                    category = "QUALITY",
                    title = "Quality Check ${if (qc.passed) "PASSED" else "FAILED"}",
                    detail = qc.notes.ifBlank { "${qc.checklist.size} items reviewed" },
                    actorName = qc.checkedByName
                )
            )
        }
    }.sortedByDescending { it.timestampMs }
}
