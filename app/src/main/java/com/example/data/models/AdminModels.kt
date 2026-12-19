package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    TRIAL("Trial"),
    EXPIRED("Expired"),
    CANCELLED("Cancelled"),
    PAYMENT_PENDING("Payment Pending"),
    SUSPENDED("Suspended");

    companion object {
        fun safeParse(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TRIAL
    }
}

enum class PaymentRecordStatus(val label: String) {
    SUCCEEDED("Succeeded"),
    PENDING("Pending"),
    FAILED("Failed"),
    REFUNDED("Refunded");

    companion object {
        fun safeParse(raw: String?): PaymentRecordStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class BillingCycle(val label: String) {
    MONTHLY("Monthly"),
    YEARLY("Yearly");

    companion object {
        fun safeParse(raw: String?): BillingCycle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

enum class AnnouncementType(val label: String) {
    GENERAL("General Announcement"),
    MAINTENANCE("Maintenance Alert"),
    NEW_FEATURE("New Feature"),
    SUBSCRIPTION_REMINDER("Subscription Reminder"),
    SYSTEM_NOTICE("System Notice");

    companion object {
        fun safeParse(raw: String?): AnnouncementType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

enum class AnnouncementAudience(val label: String) {
    ALL_GARAGES("All Garages"),
    ACTIVE_GARAGES("Active Garages"),
    TRIAL_USERS("Trial Users"),
    EXPIRING_SUBSCRIPTIONS("Expiring Subscriptions"),
    SELECTED_PLAN("Selected Plan");

    companion object {
        fun safeParse(raw: String?): AnnouncementAudience =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALL_GARAGES
    }
}

enum class AnnouncementDeliveryMode(val label: String) {
    IMMEDIATE("Immediate"),
    SCHEDULED("Scheduled");

    companion object {
        fun safeParse(raw: String?): AnnouncementDeliveryMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: IMMEDIATE
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    WAITING_FOR_RESPONSE("Waiting"),
    RESOLVED("Resolved"),
    CLOSED("Closed");

    companion object {
        fun safeParse(raw: String?): TicketStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class TicketPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent");

    companion object {
        fun safeParse(raw: String?): TicketPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class AdminDateFilter(val label: String, val days: Int?) {
    TODAY("Today", 1),
    LAST_7("7 Days", 7),
    LAST_30("30 Days", 30),
    LAST_90("90 Days", 90),
    CUSTOM("Custom", null)
}

@Keep
@IgnoreExtraProperties
data class FirestorePlatformSettings(
    @DocumentId val id: String = "",
    val platformName: String = "GarageFlow",
    val supportEmail: String = "",
    val supportPhone: String = "",
    val defaultPlanName: String = "Free Trial",
    val defaultTrialDays: Long = 14L,
    val notificationsEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val termsUrl: String = "",
    val privacyUrl: String = "",
    val policyNote: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSubscriptionPlan(
    @DocumentId val id: String = "",
    val planName: String = "",
    val monthlyPrice: Double = 0.0,
    val yearlyPrice: Double = 0.0,
    val currency: String = "INR",
    val trialDays: Long = 14L,
    val maxBranches: Long = 1L,
    val maxStaff: Long = 5L,
    val maxMechanics: Long = 5L,
    val maxHelpers: Long = 5L,
    val storageLimitMb: Long = 1024L,
    val features: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSubscription(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val garageName: String = "",
    val ownerId: String = "",
    val planId: String = "",
    val planName: String = "",
    val billingCycle: String = "MONTHLY",
    val status: String = "TRIAL",
    val paymentStatus: String = "PENDING",
    val startDate: Timestamp? = null,
    val expiryDate: Timestamp? = null,
    val renewalDate: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: SubscriptionStatus
        get() = SubscriptionStatus.safeParse(status)

    val parsedPaymentStatus: PaymentRecordStatus
        get() = PaymentRecordStatus.safeParse(paymentStatus)

    val parsedCycle: BillingCycle
        get() = BillingCycle.safeParse(billingCycle)
}

@Keep
@IgnoreExtraProperties
data class FirestorePlatformPayment(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val garageName: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val planName: String = "",
    val amount: Double = 0.0,
    val currency: String = "INR",
    val paymentMethod: String = "",
    val transactionRef: String = "",
    val paymentStatus: String = "PENDING",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedStatus: PaymentRecordStatus
        get() = PaymentRecordStatus.safeParse(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class FirestoreSupportTicket(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val garageName: String = "",
    val submittedByUid: String = "",
    val submittedByName: String = "",
    val submittedByRole: String = "OWNER",
    val subject: String = "",
    val message: String = "",
    val priority: String = "MEDIUM",
    val status: String = "OPEN",
    val assignedTo: String = "",
    val internalNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: TicketStatus
        get() = TicketStatus.safeParse(status)

    val parsedPriority: TicketPriority
        get() = TicketPriority.safeParse(priority)
}

@Keep
@IgnoreExtraProperties
data class FirestoreTicketReply(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "ADMIN",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePlatformAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "GENERAL",
    val targetAudience: String = "ALL_GARAGES",
    val targetPlanName: String = "",
    val deliveryMode: String = "IMMEDIATE",
    val scheduledFor: Timestamp? = null,
    val deliveryStatus: String = "QUEUED_FOR_BACKEND",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedType: AnnouncementType
        get() = AnnouncementType.safeParse(type)

    val parsedAudience: AnnouncementAudience
        get() = AnnouncementAudience.safeParse(targetAudience)

    val parsedMode: AnnouncementDeliveryMode
        get() = AnnouncementDeliveryMode.safeParse(deliveryMode)
}

@Keep
@IgnoreExtraProperties
data class FirestorePlatformAnalytics(
    @DocumentId val id: String = "",
    val totalCollectedRevenue: Double = 0.0,
    val monthlyRecurringRevenue: Double = 0.0,
    val yearlyRecurringRevenue: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminOverviewMetrics(
    val totalGarages: Int,
    val activeGarages: Int,
    val inactiveGarages: Int,
    val pendingGarages: Int,
    val rejectedGarages: Int,
    val suspendedGarages: Int,
    val totalOwners: Int,
    val totalStaff: Int,
    val totalMechanics: Int,
    val totalHelpers: Int,
    val activeSubscriptions: Int,
    val expiredSubscriptions: Int,
    val trialSubscriptions: Int,
    val cancelledSubscriptions: Int,
    val totalCollectedRevenue: Double,
    val monthlyRecurringRevenue: Double,
    val yearlyRecurringRevenue: Double,
    val todayRevenue: Double,
    val pendingPaymentsAmount: Double,
    val failedPaymentsCount: Int,
    val refundsAmount: Double,
    val currency: String,
    val garageGrowthPoints: List<Pair<String, Float>>,
    val userGrowthPoints: List<Pair<String, Float>>,
    val monthlyRevenuePoints: List<Pair<String, Float>>,
    val planDistribution: List<Pair<String, Int>>
)

object AdminAnalyticsCalculator {

    fun filterWindowMillis(
        filter: AdminDateFilter,
        customStartMs: Long?,
        customEndMs: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        return when (filter) {
            AdminDateFilter.CUSTOM -> {
                val end = customEndMs ?: nowMs
                val start = customStartMs ?: (end - TimeUnit.DAYS.toMillis(30))
                minOf(start, end) to maxOf(start, end)
            }
            AdminDateFilter.TODAY -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMs
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis to nowMs
            }
            else -> {
                val days = filter.days ?: 30
                (nowMs - TimeUnit.DAYS.toMillis(days.toLong())) to nowMs
            }
        }
    }

    fun calculate(
        garages: List<FirestoreGarage>,
        users: List<FirestoreUserProfile>,
        allMembers: List<FirestoreGarageMember>,
        plans: List<FirestoreSubscriptionPlan>,
        subscriptions: List<FirestoreSubscription>,
        payments: List<FirestorePlatformPayment>,
        windowStartMs: Long,
        windowEndMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): AdminOverviewMetrics {
        val activeGarages = garages.count { it.parsedStatus == RegistrationStatus.ACTIVE }
        val pendingGarages = garages.count { it.parsedStatus == RegistrationStatus.PENDING }
        val rejectedGarages = garages.count { it.parsedStatus == RegistrationStatus.REJECTED }
        val suspendedGarages = garages.count { it.parsedStatus == RegistrationStatus.SUSPENDED }
        val inactiveGarages = rejectedGarages + suspendedGarages

        val ownersFromUsers = users.count { it.parsedRole == UserRole.OWNER }
        val totalOwners = maxOf(ownersFromUsers, garages.map { it.ownerId }.filter { it.isNotBlank() }.toSet().size)
        val totalStaff = maxOf(
            allMembers.count { it.parsedRole == UserRole.STAFF },
            users.count { it.parsedRole == UserRole.STAFF }
        )
        val totalMechanics = maxOf(
            allMembers.count { it.parsedRole == UserRole.MECHANIC },
            users.count { it.parsedRole == UserRole.MECHANIC }
        )
        val totalHelpers = maxOf(
            allMembers.count { it.parsedRole == UserRole.HELPER },
            users.count { it.parsedRole == UserRole.HELPER }
        )

        val activeSubs = subscriptions.filter { it.parsedStatus == SubscriptionStatus.ACTIVE }
        val expiredSubs = subscriptions.count { it.parsedStatus == SubscriptionStatus.EXPIRED }
        val trialSubs = subscriptions.count { it.parsedStatus == SubscriptionStatus.TRIAL }
        val cancelledSubs = subscriptions.count { it.parsedStatus == SubscriptionStatus.CANCELLED }

        val planById = plans.associateBy { it.id }
        val planByName = plans.associateBy { it.planName.lowercase() }

        var mrr = 0.0
        var yrr = 0.0
        activeSubs.forEach { sub ->
            val plan = planById[sub.planId] ?: planByName[sub.planName.lowercase()]
            if (plan != null) {
                if (sub.parsedCycle == BillingCycle.YEARLY) {
                    yrr += plan.yearlyPrice
                    mrr += plan.yearlyPrice / 12.0
                } else {
                    mrr += plan.monthlyPrice
                    yrr += plan.monthlyPrice * 12.0
                }
            }
        }

        val currency = plans.firstOrNull()?.currency
            ?: payments.firstOrNull()?.currency
            ?: "INR"

        val startOfTodayMs = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val succeededPayments = payments.filter { it.parsedStatus == PaymentRecordStatus.SUCCEEDED }
        val pendingPayments = payments.filter { it.parsedStatus == PaymentRecordStatus.PENDING }
        val failedPayments = payments.filter { it.parsedStatus == PaymentRecordStatus.FAILED }
        val refundedPayments = payments.filter { it.parsedStatus == PaymentRecordStatus.REFUNDED }

        val totalCollected = succeededPayments.sumOf { it.amount }
        val todayRevenue = succeededPayments
            .filter { (it.createdAt?.toDate()?.time ?: 0L) >= startOfTodayMs }
            .sumOf { it.amount }
        val pendingAmount = pendingPayments.sumOf { it.amount }
        val refundsAmount = refundedPayments.sumOf { it.amount }

        val garageTimes = garages
            .mapNotNull { it.createdAt?.toDate()?.time }
            .filter { it in windowStartMs..windowEndMs }
        val userTimes = users
            .mapNotNull { it.createdAt?.toDate()?.time }
            .filter { it in windowStartMs..windowEndMs }

        val garageGrowth = bucketIntoPeriods(garageTimes, windowStartMs, windowEndMs, 6)
        val userGrowth = bucketIntoPeriods(userTimes, windowStartMs, windowEndMs, 6)

        val revenueBuckets = bucketRevenueByMonth(succeededPayments, nowMs, 6)

        val planDist = subscriptions
            .groupBy { it.planName.ifBlank { "Unassigned" } }
            .map { (name, list) -> name to list.size }
            .sortedByDescending { it.second }

        return AdminOverviewMetrics(
            totalGarages = garages.size,
            activeGarages = activeGarages,
            inactiveGarages = inactiveGarages,
            pendingGarages = pendingGarages,
            rejectedGarages = rejectedGarages,
            suspendedGarages = suspendedGarages,
            totalOwners = totalOwners,
            totalStaff = totalStaff,
            totalMechanics = totalMechanics,
            totalHelpers = totalHelpers,
            activeSubscriptions = activeSubs.size,
            expiredSubscriptions = expiredSubs,
            trialSubscriptions = trialSubs,
            cancelledSubscriptions = cancelledSubs,
            totalCollectedRevenue = totalCollected,
            monthlyRecurringRevenue = mrr,
            yearlyRecurringRevenue = yrr,
            todayRevenue = todayRevenue,
            pendingPaymentsAmount = pendingAmount,
            failedPaymentsCount = failedPayments.size,
            refundsAmount = refundsAmount,
            currency = currency,
            garageGrowthPoints = garageGrowth,
            userGrowthPoints = userGrowth,
            monthlyRevenuePoints = revenueBuckets,
            planDistribution = planDist
        )
    }

    private fun bucketIntoPeriods(
        timestamps: List<Long>,
        startMs: Long,
        endMs: Long,
        buckets: Int
    ): List<Pair<String, Float>> {
        val span = maxOf(endMs - startMs, TimeUnit.DAYS.toMillis(1))
        val step = span / buckets
        val cal = Calendar.getInstance()
        return (0 until buckets).map { index ->
            val bStart = startMs + step * index
            val bEnd = if (index == buckets - 1) endMs + 1 else startMs + step * (index + 1)
            val count = timestamps.count { it in bStart until bEnd }
            cal.timeInMillis = bEnd - 1
            val label = "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1}"
            label to count.toFloat()
        }
    }

    private fun bucketRevenueByMonth(
        payments: List<FirestorePlatformPayment>,
        nowMs: Long,
        months: Int
    ): List<Pair<String, Float>> {
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val result = mutableListOf<Pair<String, Float>>()
        for (i in (months - 1) downTo 0) {
            val target = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
            val year = target.get(Calendar.YEAR)
            val month = target.get(Calendar.MONTH)
            val total = payments.filter { p ->
                val t = p.createdAt?.toDate() ?: return@filter false
                val pc = Calendar.getInstance().apply { time = t }
                pc.get(Calendar.YEAR) == year && pc.get(Calendar.MONTH) == month
            }.sumOf { it.amount }
            result.add(monthNames[month] to total.toFloat())
        }
        return result
    }
}
