package com.example

import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarageExpense
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreSparePart
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreVehicle
import com.example.data.models.InvoicePaymentStatus
import com.example.data.models.JobCardStatus
import com.example.data.models.OwnerDateRange
import com.example.data.models.OwnerFinancialCalculator
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

class OwnerFinancialCalculatorTest {

    private val nowMs = 1_760_000_000_000L

    @Test
    fun emptyWorkspaceProducesZeroMetricsAndNoAlerts() {
        val m = OwnerFinancialCalculator.calculate(
            branchId = "",
            dateRange = OwnerDateRange.THIS_MONTH,
            customers = emptyList(),
            vehicles = emptyList(),
            jobCards = emptyList(),
            parts = emptyList(),
            invoices = emptyList(),
            expenses = emptyList(),
            members = emptyList(),
            pendingInvitesCount = 0,
            subscription = null,
            nowMs = nowMs
        )

        assertEquals(0.0, m.periodCollectedRevenue, 0.001)
        assertEquals(0.0, m.pendingPayments, 0.001)
        assertEquals(0.0, m.estimatedOperatingProfit, 0.001)
        assertEquals(0, m.activeJobCards)
        assertEquals(0, m.lowStockCount)
        assertEquals(0, m.outOfStockCount)
        assertTrue(m.alerts.isEmpty())
    }

    @Test
    fun collectedRevenueIsDoubleCountSafeWithPartialPayments() {
        val inv1 = FirestoreGarageInvoice(
            id = "i1",
            branchId = "b1",
            labourTotal = 600.0,
            partsTotal = 400.0,
            grandTotal = 1000.0,
            collectedAmount = 400.0, // partial
            paymentStatus = InvoicePaymentStatus.PARTIAL.name,
            createdAt = Timestamp(Date(nowMs - TimeUnit.HOURS.toMillis(2)))
        )
        val inv2 = FirestoreGarageInvoice(
            id = "i2",
            branchId = "b1",
            labourTotal = 500.0,
            partsTotal = 0.0,
            grandTotal = 500.0,
            collectedAmount = 500.0, // paid
            paymentStatus = InvoicePaymentStatus.PAID.name,
            createdAt = Timestamp(Date(nowMs - TimeUnit.DAYS.toMillis(3)))
        )
        val inv3 = FirestoreGarageInvoice(
            id = "i3",
            branchId = "b1",
            labourTotal = 200.0,
            partsTotal = 100.0,
            grandTotal = 300.0,
            collectedAmount = 0.0, // unpaid
            paymentStatus = InvoicePaymentStatus.UNPAID.name,
            createdAt = Timestamp(Date(nowMs - TimeUnit.DAYS.toMillis(1)))
        )
        val exp = FirestoreGarageExpense(
            id = "e1",
            branchId = "b1",
            category = "Rent",
            amount = 250.0,
            createdAt = Timestamp(Date(nowMs - TimeUnit.DAYS.toMillis(1)))
        )

        val m = OwnerFinancialCalculator.calculate(
            branchId = "b1",
            dateRange = OwnerDateRange.THIS_MONTH,
            customers = emptyList(),
            vehicles = emptyList(),
            jobCards = emptyList(),
            parts = emptyList(),
            invoices = listOf(inv1, inv2, inv3),
            expenses = listOf(exp),
            members = emptyList(),
            pendingInvitesCount = 0,
            subscription = null,
            nowMs = nowMs
        )

        // Strictly collected cash: 400 + 500 + 0 = 900 (NOT grandTotal 1800)
        assertEquals(900.0, m.periodCollectedRevenue, 0.001)
        // Strictly uncollected balances: 600 + 0 + 300 = 900
        assertEquals(900.0, m.pendingPayments, 0.001)
        // Estimated operating profit: 900 - 250 = 650
        assertEquals(650.0, m.estimatedOperatingProfit, 0.001)
        assertEquals(2, m.unpaidInvoicesCount)
    }

    @Test
    fun branchFilteringJobStatusesAndOverdueAlertsWork() {
        val jobs = listOf(
            FirestoreJobCard(id = "j1", branchId = "b1", vehicleId = "v1", status = JobCardStatus.CHECKED_IN.name),
            FirestoreJobCard(id = "j2", branchId = "b1", vehicleId = "v2", status = JobCardStatus.IN_PROGRESS.name, dueDateMs = nowMs - 10_000L),
            FirestoreJobCard(id = "j3", branchId = "b1", vehicleId = "v3", status = JobCardStatus.DELIVERED.name),
            FirestoreJobCard(id = "j4", branchId = "b2", vehicleId = "v4", status = JobCardStatus.WAITING_FOR_PARTS.name)
        )
        val parts = listOf(
            FirestoreSparePart(id = "p1", branchId = "b1", partName = "Brake Pad", quantity = 0L, minStockThreshold = 5L, unitCost = 200.0),
            FirestoreSparePart(id = "p2", branchId = "b1", partName = "Oil Filter", quantity = 2L, minStockThreshold = 5L, unitCost = 100.0),
            FirestoreSparePart(id = "p3", branchId = "b2", partName = "Coolant", quantity = 10L, minStockThreshold = 3L, unitCost = 50.0)
        )
        val members = listOf(
            FirestoreGarageMember(id = "m1", role = "STAFF", active = true),
            FirestoreGarageMember(id = "m2", role = "MECHANIC", active = true),
            FirestoreGarageMember(id = "m3", role = "HELPER", active = true),
            FirestoreGarageMember(id = "m4", role = "MECHANIC", active = false)
        )
        val expiringSub = FirestoreSubscription(
            id = "s1",
            planName = "Pro",
            expiryDate = Timestamp(Date(nowMs + TimeUnit.DAYS.toMillis(3)))
        )

        val m = OwnerFinancialCalculator.calculate(
            branchId = "b1",
            dateRange = OwnerDateRange.THIS_MONTH,
            customers = listOf(FirestoreCustomer(id = "c1", branchId = "b1"), FirestoreCustomer(id = "c2", branchId = "b2")),
            vehicles = listOf(FirestoreVehicle(id = "v1", branchId = "b1"), FirestoreVehicle(id = "v2", branchId = "b1"), FirestoreVehicle(id = "v4", branchId = "b2")),
            jobCards = jobs,
            parts = parts,
            invoices = emptyList(),
            expenses = emptyList(),
            members = members,
            pendingInvitesCount = 1,
            subscription = expiringSub,
            nowMs = nowMs
        )

        assertEquals(1, m.totalCustomers)
        assertEquals(2, m.totalVehicles)
        assertEquals(2, m.activeJobCards)
        assertEquals(1, m.completedJobs)
        assertEquals(1, m.newArrivals)
        assertEquals(1, m.jobsInProgress)
        assertEquals(0, m.waitingForParts) // belongs to b2
        assertEquals(1, m.overdueJobs)
        assertEquals(1, m.outOfStockCount)
        assertEquals(1, m.lowStockCount)
        assertEquals(200.0, m.inventoryValuation, 0.001)
        assertEquals(1, m.availableStaff)
        assertEquals(1, m.availableMechanics)
        assertEquals(1, m.availableHelpers)
        assertTrue(m.alerts.any { it.title.contains("Out-of-Stock") })
        assertTrue(m.alerts.any { it.title.contains("Low-Stock") })
        assertTrue(m.alerts.any { it.title.contains("Overdue") })
        assertTrue(m.alerts.any { it.title.contains("Subscription Expiring") })
    }

    @Test
    fun allSixteenJobStatusesParseCleanly() {
        assertEquals(16, JobCardStatus.entries.size)
        JobCardStatus.entries.forEach { st ->
            assertEquals(st, JobCardStatus.safeParse(st.name))
        }
        assertEquals(JobCardStatus.DRAFT, JobCardStatus.safeParse("UNKNOWN_VALUE"))
    }
}
