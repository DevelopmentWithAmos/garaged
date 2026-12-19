package com.example

import com.example.data.models.AdminAnalyticsCalculator
import com.example.data.models.AdminDateFilter
import com.example.data.models.BillingCycle
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestorePlatformPayment
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.FirestoreUserProfile
import com.example.data.models.PaymentRecordStatus
import com.example.data.models.RegistrationStatus
import com.example.data.models.SubscriptionStatus
import com.example.data.models.UserRole
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class AdminAnalyticsTest {

    @Test
    fun calculator_separatesCollectedRevenueFromPendingAndProjected() {
        val nowMs = System.currentTimeMillis()
        val nowTs = Timestamp(Date(nowMs - 1000))

        val garages = listOf(
            FirestoreGarage(id = "g1", ownerId = "u1", garageName = "Alpha", registrationStatus = RegistrationStatus.ACTIVE.name, createdAt = nowTs),
            FirestoreGarage(id = "g2", ownerId = "u2", garageName = "Beta", registrationStatus = RegistrationStatus.PENDING.name, createdAt = nowTs),
            FirestoreGarage(id = "g3", ownerId = "u3", garageName = "Gamma", registrationStatus = RegistrationStatus.SUSPENDED.name, createdAt = nowTs),
            FirestoreGarage(id = "g4", ownerId = "u4", garageName = "Delta", registrationStatus = RegistrationStatus.REJECTED.name, createdAt = nowTs)
        )
        val users = listOf(
            FirestoreUserProfile(uid = "u1", role = UserRole.OWNER.name, garageId = "g1", createdAt = nowTs),
            FirestoreUserProfile(uid = "s1", role = UserRole.STAFF.name, garageId = "g1", createdAt = nowTs),
            FirestoreUserProfile(uid = "m1", role = UserRole.MECHANIC.name, garageId = "g1", createdAt = nowTs),
            FirestoreUserProfile(uid = "h1", role = UserRole.HELPER.name, garageId = "g1", createdAt = nowTs)
        )
        val plans = listOf(
            FirestoreSubscriptionPlan(id = "p_pro", planName = "Professional", monthlyPrice = 2000.0, yearlyPrice = 24000.0, currency = "INR"),
            FirestoreSubscriptionPlan(id = "p_ent", planName = "Enterprise", monthlyPrice = 5000.0, yearlyPrice = 60000.0, currency = "INR")
        )
        val subs = listOf(
            FirestoreSubscription(id = "g1", garageId = "g1", planId = "p_pro", planName = "Professional", billingCycle = BillingCycle.MONTHLY.name, status = SubscriptionStatus.ACTIVE.name),
            FirestoreSubscription(id = "g2", garageId = "g2", planId = "p_ent", planName = "Enterprise", billingCycle = BillingCycle.YEARLY.name, status = SubscriptionStatus.ACTIVE.name),
            FirestoreSubscription(id = "g3", garageId = "g3", planId = "p_pro", planName = "Professional", billingCycle = BillingCycle.MONTHLY.name, status = SubscriptionStatus.TRIAL.name),
            FirestoreSubscription(id = "g4", garageId = "g4", planId = "p_pro", planName = "Professional", billingCycle = BillingCycle.MONTHLY.name, status = SubscriptionStatus.CANCELLED.name)
        )
        val payments = listOf(
            FirestorePlatformPayment(id = "pay1", garageId = "g1", amount = 2000.0, currency = "INR", paymentStatus = PaymentRecordStatus.SUCCEEDED.name, createdAt = nowTs),
            FirestorePlatformPayment(id = "pay2", garageId = "g2", amount = 60000.0, currency = "INR", paymentStatus = PaymentRecordStatus.PENDING.name, createdAt = nowTs),
            FirestorePlatformPayment(id = "pay3", garageId = "g3", amount = 2000.0, currency = "INR", paymentStatus = PaymentRecordStatus.FAILED.name, createdAt = nowTs),
            FirestorePlatformPayment(id = "pay4", garageId = "g4", amount = 500.0, currency = "INR", paymentStatus = PaymentRecordStatus.REFUNDED.name, createdAt = nowTs)
        )

        val (start, end) = AdminAnalyticsCalculator.filterWindowMillis(AdminDateFilter.LAST_30, null, null, nowMs)
        val metrics = AdminAnalyticsCalculator.calculate(garages, users, emptyList(), plans, subs, payments, start, end, nowMs)

        assertEquals(4, metrics.totalGarages)
        assertEquals(1, metrics.activeGarages)
        assertEquals(1, metrics.pendingGarages)
        assertEquals(1, metrics.suspendedGarages)
        assertEquals(1, metrics.rejectedGarages)
        assertEquals(2, metrics.inactiveGarages)
        assertEquals(4, metrics.totalOwners)
        assertEquals(1, metrics.totalStaff)
        assertEquals(1, metrics.totalMechanics)
        assertEquals(1, metrics.totalHelpers)

        // Actual collected MUST exclude pending, failed, and refunded
        assertEquals(2000.0, metrics.totalCollectedRevenue, 0.01)
        assertEquals(2000.0, metrics.todayRevenue, 0.01)
        assertEquals(60000.0, metrics.pendingPaymentsAmount, 0.01)
        assertEquals(1, metrics.failedPaymentsCount)
        assertEquals(500.0, metrics.refundsAmount, 0.01)
        assertEquals(1, metrics.cancelledSubscriptions)

        // Projected MRR: 2000 (monthly) + 60000/12 (yearly) = 7000
        assertEquals(7000.0, metrics.monthlyRecurringRevenue, 0.01)
        assertEquals(84000.0, metrics.yearlyRecurringRevenue, 0.01)
        assertEquals("Professional", metrics.planDistribution.first().first)
    }

    @Test
    fun calculator_handlesEmptyCollectionsGracefully() {
        val nowMs = System.currentTimeMillis()
        val (start, end) = AdminAnalyticsCalculator.filterWindowMillis(AdminDateFilter.LAST_7, null, null, nowMs)
        val metrics = AdminAnalyticsCalculator.calculate(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), start, end, nowMs)

        assertEquals(0, metrics.totalGarages)
        assertEquals(0.0, metrics.totalCollectedRevenue, 0.01)
        assertEquals(0.0, metrics.monthlyRecurringRevenue, 0.01)
        assertTrue(metrics.planDistribution.isEmpty())
    }
}
