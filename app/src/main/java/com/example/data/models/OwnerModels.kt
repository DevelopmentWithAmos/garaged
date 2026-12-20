package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Single consistent Job Card status vocabulary used across every GarageFlow module.
 */
enum class JobCardStatus(val label: String) {
    DRAFT("Draft"),
    CHECKED_IN("Checked In"),
    INSPECTION_PENDING("Inspection Pending"),
    INSPECTION_COMPLETED("Inspection Completed"),
    ESTIMATE_PENDING("Estimate Pending"),
    AWAITING_APPROVAL("Awaiting Approval"),
    APPROVED("Approved"),
    IN_PROGRESS("In Progress"),
    PAUSED("Paused"),
    WAITING_FOR_PARTS("Waiting for Parts"),
    ADDITIONAL_APPROVAL_REQUIRED("Additional Approval Required"),
    REPAIR_COMPLETED("Repair Completed"),
    QUALITY_CHECK("Quality Check"),
    READY_FOR_DELIVERY("Ready for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    val isActive: Boolean
        get() = this !in setOf(DELIVERED, CANCELLED)

    companion object {
        fun safeParse(raw: String?): JobCardStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class InvoicePaymentStatus(val label: String) {
    PAID("Paid"),
    PARTIAL("Partial"),
    UNPAID("Unpaid");

    companion object {
        fun safeParse(raw: String?): InvoicePaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class OwnerDateRange(val label: String, val days: Int?) {
    TODAY("Today", 1),
    THIS_WEEK("This Week", 7),
    THIS_MONTH("This Month", 30),
    THIS_YEAR("This Year", 365),
    ALL("All Time", null)
}

@Keep
@IgnoreExtraProperties
data class FirestoreBranch(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val address: String = "",
    val city: String = "",
    val contactNumber: String = "",
    val active: Boolean = true,
    val assignedStaffIds: List<String> = emptyList(),
    val assignedMechanicIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCustomer(
    @DocumentId val id: String = "",
    val customerCode: String = "",
    val garageId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val normalizedMobile: String = "",
    val alternateMobile: String = "",
    val email: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val preferredContactMethod: String = "PHONE",
    val whatsappConsent: Boolean = false,
    val smsConsent: Boolean = false,
    val marketingConsent: Boolean = false,
    val notes: String = "",
    val customerStatus: String = "ACTIVE",
    val customLabels: List<String> = emptyList(),
    val createdBy: String = "",
    val createdByName: String = "",
    val nextServiceDueMs: Long = 0L,
    val branchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val archived: Boolean get() = customerStatus.equals("ARCHIVED", ignoreCase = true)
    val effectiveCustomerId: String get() = customerCode.ifBlank { id.take(8).uppercase() }
    val effectiveNormalizedMobile: String
        get() = normalizedMobile.ifBlank { PhoneNormalizer.normalize(phone) }
}

@Keep
@IgnoreExtraProperties
data class FirestoreVehicle(
    @DocumentId val id: String = "",
    val vehicleCode: String = "",
    val garageId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val regNumber: String = "",
    val normalizedRegistrationNumber: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val variant: String = "",
    val makeModel: String = "",
    val vehicleType: String = "CAR",
    val fuelType: String = "Petrol",
    val transmission: String = "Manual",
    val colour: String = "",
    val year: String = "",
    val engineNumber: String = "",
    val chassisNumber: String = "",
    val odometer: Long = 0L,
    val vehicleStatus: String = "ACTIVE", // ACTIVE, ARCHIVED
    val photoReferences: List<Map<String, Any>> = emptyList(),
    val lastServiceDateMs: Long = 0L,
    val nextServiceDateMs: Long = 0L,
    val nextServiceOdometer: Long = 0L,
    val insuranceExpiryMs: Long = 0L,
    val pucExpiryMs: Long = 0L,
    val branchId: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val archived: Boolean get() = vehicleStatus.equals("ARCHIVED", ignoreCase = true)
    val effectiveNormalizedReg: String
        get() = normalizedRegistrationNumber.ifBlank { VehiclePlateNormalizer.normalize(regNumber) }
    val effectiveVehicleCode: String
        get() = vehicleCode.ifBlank { id.take(8).uppercase() }
    val effectiveDisplayModel: String
        get() = buildString {
            if (manufacturer.isNotBlank()) append(manufacturer)
            if (model.isNotBlank()) {
                if (isNotEmpty()) append(' ')
                append(model)
            }
            if (isEmpty()) append(makeModel.ifBlank { "Vehicle" })
        }
    val parsedPhotoReferences: List<VehiclePhotoReference>
        get() = photoReferences.map { map ->
            VehiclePhotoReference(
                id = map["id"] as? String ?: "",
                category = map["category"] as? String ?: "VEHICLE",
                localPath = map["localPath"] as? String ?: "",
                storageStatus = map["storageStatus"] as? String ?: "LOCAL_ONLY",
                mimeType = map["mimeType"] as? String ?: "image/jpeg",
                sizeBytes = (map["sizeBytes"] as? Number)?.toLong() ?: 0L,
                caption = map["caption"] as? String ?: "",
                uploadedAtMs = (map["uploadedAtMs"] as? Number)?.toLong() ?: 0L,
                uploadedByName = map["uploadedByName"] as? String ?: ""
            )
        }
}

@Keep
@IgnoreExtraProperties
data class FirestoreJobCard(
    @DocumentId val id: String = "",
    val jobCardNumber: String = "",
    val garageId: String = "",
    val vehicleId: String = "",
    val vehicleReg: String = "",
    val vehicleType: String = "",
    val vehicleMakeModel: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val checkInId: String = "",
    val branchId: String = "",
    val priority: String = "NORMAL",
    val assignedStaffIds: List<String> = emptyList(),
    val assignedStaffNames: List<String> = emptyList(),
    val assignedMechanicId: String = "",
    val assignedMechanicName: String = "",
    val assignedMechanicIds: List<String> = emptyList(),
    val assignedMechanicNames: List<String> = emptyList(),
    val leadMechanicId: String = "",
    val leadMechanicName: String = "",
    val assignedHelperIds: List<String> = emptyList(),
    val assignedHelperNames: List<String> = emptyList(),
    val assignmentInstructions: String = "",
    val status: String = JobCardStatus.CHECKED_IN.name,
    val complaint: String = "",
    val complaints: List<Map<String, Any>> = emptyList(),
    val odometerReading: Long = 0L,
    val fuelLevel: String = "",
    val vehicleCondition: String = "",
    val arrivalNotes: String = "",
    val arrivalPhotos: List<Map<String, Any>> = emptyList(),
    val selectedServices: List<Map<String, Any>> = emptyList(),
    val labourAmount: Double = 0.0,
    val partsAmount: Double = 0.0,
    val estimatedTotal: Double = 0.0,
    val approvedAmount: Double = 0.0,
    val latestEstimateId: String = "",
    val latestEstimateRevision: Long = 0L,
    val estimateApprovalStatus: String = "DRAFT",
    val additionalWorkNote: String = "",
    val additionalWorkCost: Double = 0.0,
    val additionalWorkApproved: Boolean = false,
    val invoiceId: String = "",
    val invoicePaymentStatus: String = "",
    val qualityCheckPassed: Boolean = false,
    val pauseReason: String = "",
    val activeWorkStartedAtMs: Long = 0L,
    val accumulatedWorkDurationMs: Long = 0L,
    val cancelReason: String = "",
    val dueDateMs: Long = 0L,
    val deliveredAtMs: Long = 0L,
    val idempotencyKey: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: JobCardStatus
        get() = JobCardStatus.safeParse(status)

    val effectiveJobCardNumber: String
        get() = jobCardNumber.ifBlank { "JC-${id.take(6).uppercase()}" }

    val effectiveMechanicIds: List<String>
        get() = (assignedMechanicIds + listOfNotNull(assignedMechanicId.takeIf { it.isNotBlank() }, leadMechanicId.takeIf { it.isNotBlank() })).distinct()

    val effectiveMechanicDisplay: String
        get() = when {
            leadMechanicName.isNotBlank() && assignedMechanicNames.size > 1 -> "$leadMechanicName (+${assignedMechanicNames.size - 1})"
            assignedMechanicNames.isNotEmpty() -> assignedMechanicNames.joinToString(", ")
            leadMechanicName.isNotBlank() -> leadMechanicName
            assignedMechanicName.isNotBlank() -> assignedMechanicName
            else -> "Unassigned"
        }

    val parsedComplaints: List<JobComplaint>
        get() = if (complaints.isNotEmpty()) {
            complaints.map { m ->
                JobComplaint(
                    id = m["id"] as? String ?: "",
                    category = m["category"] as? String ?: "Other",
                    description = m["description"] as? String ?: "",
                    priority = m["priority"] as? String ?: "NORMAL",
                    voiceCaptured = m["voiceCaptured"] as? Boolean ?: false,
                    voiceReviewed = m["voiceReviewed"] as? Boolean ?: false,
                    photoRefId = m["photoRefId"] as? String ?: ""
                )
            }
        } else if (complaint.isNotBlank()) {
            listOf(JobComplaint(id = "legacy", category = "General", description = complaint, priority = priority))
        } else emptyList()

    val parsedArrivalPhotos: List<VehiclePhotoReference>
        get() = arrivalPhotos.map { map ->
            VehiclePhotoReference(
                id = map["id"] as? String ?: "",
                category = map["category"] as? String ?: "BEFORE_SERVICE",
                localPath = map["localPath"] as? String ?: "",
                storageStatus = map["storageStatus"] as? String ?: "LOCAL_ONLY",
                mimeType = map["mimeType"] as? String ?: "image/jpeg",
                sizeBytes = (map["sizeBytes"] as? Number)?.toLong() ?: 0L,
                caption = map["caption"] as? String ?: "",
                uploadedAtMs = (map["uploadedAtMs"] as? Number)?.toLong() ?: 0L,
                uploadedByName = map["uploadedByName"] as? String ?: ""
            )
        }

    val parsedSelectedServices: List<JobCardServiceSnapshot>
        get() = selectedServices.map { map -> JobCardServiceSnapshot.fromMap(map) }
}

@Keep
@IgnoreExtraProperties
data class FirestoreSparePart(
    @DocumentId val id: String = "",
    val partName: String = "",
    val sku: String = "",
    val category: String = "General",
    val quantity: Long = 0L,
    val minStockThreshold: Long = 5L,
    val unitCost: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val branchId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isOutOfStock: Boolean get() = quantity <= 0L
    val isLowStock: Boolean get() = quantity in 1L..minStockThreshold
}

@Keep
@IgnoreExtraProperties
data class FirestoreGarageInvoice(
    @DocumentId val id: String = "",
    val jobCardId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val vehicleReg: String = "",
    val branchId: String = "",
    val labourTotal: Double = 0.0,
    val partsTotal: Double = 0.0,
    val discount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val collectedAmount: Double = 0.0,
    val paymentStatus: String = InvoicePaymentStatus.UNPAID.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPaymentStatus: InvoicePaymentStatus
        get() = InvoicePaymentStatus.safeParse(paymentStatus)

    val pendingBalance: Double
        get() = (grandTotal - collectedAmount).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class FirestoreGarageExpense(
    @DocumentId val id: String = "",
    val branchId: String = "",
    val category: String = "General",
    val description: String = "",
    val amount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreOwnerNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "JOB_UPDATE",
    val read: Boolean = false,
    val targetType: String = "",
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreOwnerPreferences(
    @DocumentId val id: String = "",
    val selectedBranchId: String = "",
    val dateRange: String = OwnerDateRange.THIS_MONTH.name,
    val hiddenWidgets: List<String> = emptyList(),
    val widgetOrder: List<String> = DEFAULT_OWNER_WIDGET_ORDER,
    val notificationsEnabled: Boolean = true,
    val gstEnabled: Boolean = true,
    val gstRatePercent: Double = 18.0,
    val invoicePrefix: String = "INV",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val DEFAULT_OWNER_WIDGET_ORDER = listOf(
    "quick_actions",
    "overview",
    "daily_ops",
    "financials",
    "alerts",
    "inventory"
)

data class OwnerAlertItem(
    val title: String,
    val detail: String,
    val severity: String // HIGH, MEDIUM, INFO
)

data class OwnerDashboardMetrics(
    val todayCollectedRevenue: Double,
    val monthlyCollectedRevenue: Double,
    val periodCollectedRevenue: Double,
    val pendingPayments: Double,
    val outstandingBalances: Double,
    val totalExpenses: Double,
    val estimatedOperatingProfit: Double,
    val labourIncome: Double,
    val partsIncome: Double,
    val totalDiscounts: Double,
    val totalVehicles: Int,
    val vehiclesInGarage: Int,
    val activeJobCards: Int,
    val completedJobs: Int,
    val totalCustomers: Int,
    val availableStaff: Int,
    val availableMechanics: Int,
    val availableHelpers: Int,
    val newArrivals: Int,
    val inspectionPending: Int,
    val jobsInProgress: Int,
    val waitingForParts: Int,
    val waitingForApproval: Int,
    val readyForDelivery: Int,
    val overdueJobs: Int,
    val totalParts: Int,
    val availableStockQty: Long,
    val lowStockCount: Int,
    val outOfStockCount: Int,
    val inventoryValuation: Double,
    val unpaidInvoicesCount: Int,
    val alerts: List<OwnerAlertItem>
)

object OwnerFinancialCalculator {

    fun calculate(
        branchId: String,
        dateRange: OwnerDateRange,
        customers: List<FirestoreCustomer>,
        vehicles: List<FirestoreVehicle>,
        jobCards: List<FirestoreJobCard>,
        parts: List<FirestoreSparePart>,
        invoices: List<FirestoreGarageInvoice>,
        expenses: List<FirestoreGarageExpense>,
        members: List<FirestoreGarageMember>,
        pendingInvitesCount: Int,
        subscription: FirestoreSubscription?,
        nowMs: Long = System.currentTimeMillis()
    ): OwnerDashboardMetrics {
        fun inBranch(target: String): Boolean =
            branchId.isBlank() || target.isBlank() || target == branchId

        val startOfTodayMs = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val monthStartMs = nowMs - TimeUnit.DAYS.toMillis(30)
        val periodStartMs = dateRange.days?.let { nowMs - TimeUnit.DAYS.toMillis(it.toLong()) } ?: 0L

        val bCustomers = customers.filter { inBranch(it.branchId) }
        val bVehicles = vehicles.filter { inBranch(it.branchId) }
        val bJobs = jobCards.filter { inBranch(it.branchId) }
        val bParts = parts.filter { inBranch(it.branchId) }
        val bInvoices = invoices.filter { inBranch(it.branchId) }
        val bExpenses = expenses.filter { inBranch(it.branchId) }

        val periodInvoices = bInvoices.filter { (it.createdAt?.toDate()?.time ?: nowMs) >= periodStartMs }
        val periodExpenses = bExpenses.filter { (it.createdAt?.toDate()?.time ?: nowMs) >= periodStartMs }

        // Double-count-safe: strictly sum invoice.collectedAmount (never mix grandTotal + partial)
        val todayCollected = bInvoices
            .filter { (it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L) >= startOfTodayMs }
            .sumOf { it.collectedAmount }
        val monthlyCollected = bInvoices
            .filter { (it.createdAt?.toDate()?.time ?: nowMs) >= monthStartMs }
            .sumOf { it.collectedAmount }
        val periodCollected = periodInvoices.sumOf { it.collectedAmount }

        val pendingPayments = bInvoices.sumOf { it.pendingBalance }
        val totalExpenses = periodExpenses.sumOf { it.amount }
        val estimatedProfit = periodCollected - totalExpenses

        val labourIncome = periodInvoices.sumOf { it.labourTotal }
        val partsIncome = periodInvoices.sumOf { it.partsTotal }
        val totalDiscounts = periodInvoices.sumOf { it.discount }
        val unpaidInvoicesCount = bInvoices.count { it.pendingBalance > 0.01 }

        val activeJobs = bJobs.filter { it.parsedStatus.isActive }
        val vehiclesInGarage = activeJobs.map { it.vehicleId.ifBlank { it.vehicleReg } }.filter { it.isNotBlank() }.toSet().size
        val completedJobs = bJobs.count { it.parsedStatus == JobCardStatus.DELIVERED }
        val overdueJobs = activeJobs.count { it.dueDateMs in 1L until nowMs }

        val lowStockItems = bParts.filter { it.isLowStock }
        val outOfStockItems = bParts.filter { it.isOutOfStock }
        val inventoryValuation = bParts.sumOf { it.quantity.coerceAtLeast(0L) * it.unitCost.coerceAtLeast(0.0) }

        val alerts = buildList {
            if (outOfStockItems.isNotEmpty()) {
                add(OwnerAlertItem("${outOfStockItems.size} Out-of-Stock Part(s)", outOfStockItems.take(2).joinToString(", ") { it.partName }, "HIGH"))
            }
            if (lowStockItems.isNotEmpty()) {
                add(OwnerAlertItem("${lowStockItems.size} Low-Stock Alert(s)", lowStockItems.take(2).joinToString(", ") { "${it.partName} (${it.quantity})" }, "MEDIUM"))
            }
            if (overdueJobs > 0) {
                add(OwnerAlertItem("$overdueJobs Overdue Job Card(s)", "Review delayed vehicles immediately.", "HIGH"))
            }
            if (unpaidInvoicesCount > 0) {
                add(OwnerAlertItem("$unpaidInvoicesCount Unpaid/Partial Invoice(s)", "Outstanding balance awaiting collection.", "MEDIUM"))
            }
            if (pendingInvitesCount > 0) {
                add(OwnerAlertItem("$pendingInvitesCount Pending Team Invite(s)", "Staff/mechanic invites awaiting acceptance.", "INFO"))
            }
            subscription?.expiryDate?.toDate()?.time?.let { exp ->
                val daysLeft = TimeUnit.MILLISECONDS.toDays(exp - nowMs)
                if (daysLeft in 0L..7L) {
                    add(OwnerAlertItem("Subscription Expiring Soon", "${subscription.planName} expires in $daysLeft day(s).", "HIGH"))
                } else if (daysLeft < 0L) {
                    add(OwnerAlertItem("Subscription Expired", "${subscription.planName} requires renewal.", "HIGH"))
                }
            }
        }

        return OwnerDashboardMetrics(
            todayCollectedRevenue = todayCollected,
            monthlyCollectedRevenue = monthlyCollected,
            periodCollectedRevenue = periodCollected,
            pendingPayments = pendingPayments,
            outstandingBalances = pendingPayments,
            totalExpenses = totalExpenses,
            estimatedOperatingProfit = estimatedProfit,
            labourIncome = labourIncome,
            partsIncome = partsIncome,
            totalDiscounts = totalDiscounts,
            totalVehicles = bVehicles.size,
            vehiclesInGarage = vehiclesInGarage,
            activeJobCards = activeJobs.size,
            completedJobs = completedJobs,
            totalCustomers = bCustomers.size,
            availableStaff = members.count { it.active && it.parsedRole == UserRole.STAFF },
            availableMechanics = members.count { it.active && it.parsedRole == UserRole.MECHANIC },
            availableHelpers = members.count { it.active && it.parsedRole == UserRole.HELPER },
            newArrivals = bJobs.count { it.parsedStatus == JobCardStatus.CHECKED_IN },
            inspectionPending = bJobs.count { it.parsedStatus == JobCardStatus.INSPECTION_PENDING },
            jobsInProgress = bJobs.count { it.parsedStatus == JobCardStatus.IN_PROGRESS },
            waitingForParts = bJobs.count { it.parsedStatus == JobCardStatus.WAITING_FOR_PARTS },
            waitingForApproval = bJobs.count { it.parsedStatus == JobCardStatus.AWAITING_APPROVAL },
            readyForDelivery = bJobs.count { it.parsedStatus == JobCardStatus.READY_FOR_DELIVERY },
            overdueJobs = overdueJobs,
            totalParts = bParts.size,
            availableStockQty = bParts.sumOf { it.quantity.coerceAtLeast(0L) },
            lowStockCount = lowStockItems.size,
            outOfStockCount = outOfStockItems.size,
            inventoryValuation = inventoryValuation,
            unpaidInvoicesCount = unpaidInvoicesCount,
            alerts = alerts
        )
    }
}
