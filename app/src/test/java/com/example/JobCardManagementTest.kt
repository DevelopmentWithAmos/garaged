package com.example

import com.example.core.auth.AuthorizationContext
import com.example.core.auth.AuthorizationService
import com.example.core.auth.Permission
import com.example.core.auth.RolePermissionPolicy
import com.example.data.models.EstimateCalculator
import com.example.data.models.EstimateLabourItem
import com.example.data.models.EstimateOtherCharge
import com.example.data.models.EstimatePartItem
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.JobCardAnalyticsCalculator
import com.example.data.models.JobCardStatus
import com.example.data.models.JobCardTransitionPolicy
import com.example.data.models.JobComplaint
import com.example.data.models.JobDateFilter
import com.example.data.models.JobPriority
import com.example.data.models.UserRole
import com.example.data.models.formatJobCardNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobCardManagementTest {

    @Test
    fun jobCardNumberFormattingProducesPaddedYearSequence() {
        assertEquals("GF-2026-000001", formatJobCardNumber(2026, 1L))
        assertEquals("GF-2026-001042", formatJobCardNumber(2026, 1042L))
        assertEquals("GF-2027-000001", formatJobCardNumber(2027, 0L))
    }

    @Test
    fun estimateCalculatorComputesSubtotalDiscountGstAndGrandTotal() {
        val labour = listOf(EstimateLabourItem(description = "Brake service", hours = 2.0, unitPrice = 500.0)) // 1000
        val parts = listOf(
            EstimatePartItem(partName = "Brake Pads", quantity = 1.0, unitPrice = 2000.0, discountAmount = 200.0, taxRatePercent = 18.0) // taxable 1800, tax 324
        )
        val other = listOf(EstimateOtherCharge(label = "Consumables", amount = 100.0))
        val totals = EstimateCalculator.calculate(
            labourItems = labour,
            partItems = parts,
            otherCharges = other,
            overallDiscount = 100.0,
            gstEnabled = true,
            defaultGstRatePercent = 18.0
        )
        assertEquals(1000.0, totals.labourSubtotal, 0.01)
        assertEquals(2000.0, totals.partsGross, 0.01)
        assertEquals(3100.0, totals.subtotal, 0.01)
        assertEquals(300.0, totals.totalDiscount, 0.01)
        assertEquals(2800.0, totals.taxableAmount, 0.01)
        // parts tax = 1800 * 0.18 = 324; service taxable = (1000 + 100 - 100) = 1000 -> 180
        assertEquals(504.0, totals.gstAmount, 0.01)
        assertEquals(3304.0, totals.grandTotal, 0.01)
    }

    @Test
    fun estimateCalculatorSupportsGstDisabled() {
        val totals = EstimateCalculator.calculate(
            labourItems = listOf(EstimateLabourItem(description = "Oil change", hours = 1.0, unitPrice = 800.0)),
            partItems = emptyList(),
            otherCharges = emptyList(),
            gstEnabled = false
        )
        assertEquals(0.0, totals.gstAmount, 0.01)
        assertEquals(800.0, totals.grandTotal, 0.01)
    }

    @Test
    fun transitionPolicyBlocksSkippingQcOrMissingReasons() {
        val checkedIn = FirestoreJobCard(id = "j1", status = JobCardStatus.CHECKED_IN.name, customerId = "c1", vehicleId = "v1")
        assertNotNull(JobCardTransitionPolicy.validateTransition(checkedIn, JobCardStatus.DELIVERED))
        assertNull(JobCardTransitionPolicy.validateTransition(checkedIn, JobCardStatus.INSPECTION_PENDING))

        val qcNoPass = FirestoreJobCard(id = "j2", status = JobCardStatus.QUALITY_CHECK.name, customerId = "c1", vehicleId = "v1", qualityCheckPassed = false)
        assertNotNull(JobCardTransitionPolicy.validateTransition(qcNoPass, JobCardStatus.READY_FOR_DELIVERY))

        val readyPass = FirestoreJobCard(id = "j3", status = JobCardStatus.READY_FOR_DELIVERY.name, customerId = "c1", vehicleId = "v1", qualityCheckPassed = true)
        assertNull(JobCardTransitionPolicy.validateTransition(readyPass, JobCardStatus.DELIVERED))

        val inProg = FirestoreJobCard(id = "j4", status = JobCardStatus.IN_PROGRESS.name)
        assertNotNull(JobCardTransitionPolicy.validateTransition(inProg, JobCardStatus.PAUSED, hasReason = false))
        assertNull(JobCardTransitionPolicy.validateTransition(inProg, JobCardStatus.PAUSED, hasReason = true))
        assertNotNull(JobCardTransitionPolicy.validateTransition(inProg, JobCardStatus.CANCELLED, hasReason = false))
        assertNull(JobCardTransitionPolicy.validateTransition(inProg, JobCardStatus.CANCELLED, hasReason = true))
    }

    @Test
    fun mechanicWorkloadExcludesInactiveMembersAndSortsByAvailability() {
        val members = listOf(
            FirestoreGarageMember(uid = "m1", fullName = "Busy Mech", role = "MECHANIC", active = true),
            FirestoreGarageMember(uid = "m2", fullName = "Free Mech", role = "MECHANIC", active = true),
            FirestoreGarageMember(uid = "m3", fullName = "Inactive Mech", role = "MECHANIC", active = false)
        )
        val jobs = listOf(
            FirestoreJobCard(id = "j1", status = JobCardStatus.IN_PROGRESS.name, assignedMechanicIds = listOf("m1"), priority = JobPriority.URGENT.name),
            FirestoreJobCard(id = "j2", status = JobCardStatus.APPROVED.name, assignedMechanicIds = listOf("m1"), priority = JobPriority.NORMAL.name)
        )
        val workloads = JobCardAnalyticsCalculator.calculateMechanicWorkloads(members, jobs)
        assertEquals(2, workloads.size)
        assertEquals("m2", workloads.first().member.uid)
        assertEquals(0, workloads.first().activeJobCount)
        assertEquals("m1", workloads.last().member.uid)
        assertEquals(2, workloads.last().activeJobCount)
    }

    @Test
    fun dashboardSummaryAndSearchFilterWorkProperly() {
        val now = 1_750_000_000_000L
        val jobs = listOf(
            FirestoreJobCard(id = "j1", jobCardNumber = "GF-2026-000001", vehicleReg = "KA01AB1234", customerName = "Arjun", status = JobCardStatus.IN_PROGRESS.name, dueDateMs = now - 60_000L),
            FirestoreJobCard(id = "j2", jobCardNumber = "GF-2026-000002", vehicleReg = "MH02CD5678", customerName = "Meera", status = JobCardStatus.READY_FOR_DELIVERY.name),
            FirestoreJobCard(id = "j3", jobCardNumber = "GF-2026-000003", vehicleReg = "DL03EF9012", customerName = "Vikram", status = JobCardStatus.DELIVERED.name)
        )
        val sum = JobCardAnalyticsCalculator.calculateSummary(jobs, nowMs = now)
        assertEquals(3, sum.total)
        assertEquals(1, sum.inProgress)
        assertEquals(1, sum.readyForDelivery)
        assertEquals(1, sum.overdue)
        assertEquals(1, sum.completed)

        val searchRes = JobCardAnalyticsCalculator.filterAndSearch(
            jobs, "GF-2026-000002", null, JobDateFilter.ALL, null, null, "", "", "", "", emptyMap(), emptyMap(), now
        )
        assertEquals(1, searchRes.size)
        assertEquals("j2", searchRes.first().id)
    }

    @Test
    fun rbacEnforcesSensitiveJobCardPermissions() {
        val mechanicCtx = AuthorizationContext(
            uid = "m1", role = UserRole.MECHANIC, garageId = "g1", active = true,
            permissions = RolePermissionPolicy.defaultsFor(UserRole.MECHANIC)
        )
        assertTrue(AuthorizationService.hasPermission(mechanicCtx, Permission.JOBCARD_INSPECT))
        assertTrue(AuthorizationService.hasPermission(mechanicCtx, Permission.JOBCARD_STATUS_UPDATE))
        assertFalse(AuthorizationService.hasPermission(mechanicCtx, Permission.JOBCARD_ESTIMATE_APPROVE))
        assertFalse(AuthorizationService.hasPermission(mechanicCtx, Permission.JOBCARD_QUALITY_CHECK))
        assertFalse(AuthorizationService.hasPermission(mechanicCtx, Permission.JOBCARD_CANCEL))
        assertFalse(AuthorizationService.hasPermission(mechanicCtx, Permission.INVOICE_VIEW))
    }

    @Test
    fun checklistSuggestionsAndMissingInfoWorkDeterministically() {
        val cats = JobCardAnalyticsCalculator.suggestInspectionCategories(
            listOf(JobComplaint(category = "Brake issue", description = "squeaking brake pad"))
        )
        assertTrue("Brakes" in cats)
        val missing = JobCardAnalyticsCalculator.detectMissingInfo(FirestoreJobCard(id = "j_empty"))
        assertTrue(missing.size >= 4)
    }
}
