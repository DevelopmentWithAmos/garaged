package com.example

import com.example.core.auth.Permission
import com.example.core.auth.RolePermissionPolicy
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreOdometerEntry
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FirestoreVehicleCheckIn
import com.example.data.models.FirestoreVehicleInspection
import com.example.data.models.FirestoreVehicleReminder
import com.example.data.models.JobCardStatus
import com.example.data.models.UserRole
import com.example.data.models.VehicleAnalyticsCalculator
import com.example.data.models.VehicleCheckInStatus
import com.example.data.models.VehicleOcrMatcher
import com.example.data.models.VehiclePlateNormalizer
import com.example.data.models.VehicleVoiceParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class VehicleManagementTest {

    @Test
    fun `plate normalization and Indian BH and international validation`() {
        assertEquals("KA01AB1234", VehiclePlateNormalizer.normalize("ka-01 ab 1234"))
        assertEquals("KA 01 AB 1234", VehiclePlateNormalizer.formatDisplay("ka01ab1234"))
        assertTrue(VehiclePlateNormalizer.isValidIndian("KA 01 AB 1234"))
        assertTrue(VehiclePlateNormalizer.isValidIndian("MH12A1234"))
        assertTrue(VehiclePlateNormalizer.isValidIndian("22BH1234AA"))
        assertFalse(VehiclePlateNormalizer.isValidIndian("ABC12345"))
        assertTrue(VehiclePlateNormalizer.isValid("ABC12345", allowInternational = true))
        assertFalse(VehiclePlateNormalizer.isValid("ABC12345", allowInternational = false))
    }

    @Test
    fun `OCR noise repair and candidate extraction handles messy and two-line plates`() {
        assertEquals("KA01AB1234", VehiclePlateNormalizer.repairCommonOcrNoise("KA01AB1234"))
        val candidates = VehicleOcrMatcher.extractCandidates("IND\nKA 01\nAB 1234")
        assertTrue(candidates.any { it.normalizedPlate == "KA01AB1234" && it.isIndianFormat })

        val emptyCandidates = VehicleOcrMatcher.extractCandidates("NO PLATE VISIBLE HERE")
        assertTrue(emptyCandidates.isEmpty())
    }

    @Test
    fun `voice parser extracts registration odometer and fuel strictly`() {
        val draft = VehicleVoiceParser.parse("Vehicle MH 12 DE 4567 petrol 42,500 km brake noise")
        assertEquals("MH12DE4567", draft.regNumber)
        assertEquals(42500L, draft.odometerKm)
        assertEquals("Petrol", draft.fuelType)
        assertTrue(draft.complaint.contains("brake"))
    }

    @Test
    fun `duplicate registration detection and multi-customer ambiguity`() {
        val v1 = FirestoreVehicle(id = "v1", regNumber = "KA 01 AB 1234", customerId = "c1", customerName = "Amit")
        val v2 = FirestoreVehicle(id = "v2", regNumber = "MH 14 CD 9999", customerId = "c2", customerName = "Priya")
        val matches = VehicleAnalyticsCalculator.findByRegistration(listOf(v1, v2), "ka01ab1234")
        assertEquals(listOf("v1"), matches.map { it.id })
        assertTrue(VehicleAnalyticsCalculator.findByRegistration(listOf(v1, v2), "KA01AB1234", excludeVehicleId = "v1").isEmpty())

        val c1 = FirestoreCustomer(id = "c1", fullName = "Amit", phone = "9876543210")
        val c2 = FirestoreCustomer(id = "c2", fullName = "Priya", phone = "9123456789")
        val jobWithOtherCustomer = FirestoreJobCard(id = "j1", vehicleId = "v1", vehicleReg = "KA 01 AB 1234", customerId = "c2")
        val resolved = VehicleAnalyticsCalculator.resolveCustomerMatches(v1, listOf(c1, c2), listOf(jobWithOtherCustomer))
        assertEquals(2, resolved.size)
    }

    @Test
    fun `dashboard KPIs timeline and factual summary derive accurately`() {
        val now = 1_800_000_000_000L
        val v1 = FirestoreVehicle(
            id = "v1", regNumber = "KA 01 AB 1234", manufacturer = "Hyundai", model = "i20",
            customerId = "c1", customerName = "Amit", odometer = 20000L,
            nextServiceDateMs = now + TimeUnit.DAYS.toMillis(5)
        )
        val v2 = FirestoreVehicle(
            id = "v2", regNumber = "KA 05 XY 7777", manufacturer = "Honda", model = "Activa",
            customerId = "c2", customerName = "Priya", odometer = 15000L,
            pucExpiryMs = now - TimeUnit.DAYS.toMillis(2)
        )
        val job = FirestoreJobCard(id = "j1", vehicleId = "v1", vehicleReg = "KA 01 AB 1234", status = JobCardStatus.IN_PROGRESS.name, complaint = "Oil change")
        val ci = FirestoreVehicleCheckIn(id = "ci1", checkInRef = "CHK-111111", vehicleId = "v1", vehicleReg = "KA 01 AB 1234", status = VehicleCheckInStatus.CHECKED_IN.name)
        val ins = FirestoreVehicleInspection(id = "ins1", vehicleId = "v1", vehicleReg = "KA 01 AB 1234", exteriorCondition = "Good", odometerReading = 20000L)
        val odo = FirestoreOdometerEntry(id = "o1", vehicleId = "v1", readingKm = 20000L, previousReadingKm = 18000L, deltaKm = 2000L)
        val inv = FirestoreGarageInvoice(id = "inv1", jobCardId = "j1", vehicleReg = "KA 01 AB 1234", grandTotal = 2500.0, collectedAmount = 1500.0)
        val rem = FirestoreVehicleReminder(id = "r1", vehicleId = "v1", title = "Periodic Service", dueDateMs = now + TimeUnit.DAYS.toMillis(5))

        val rows = VehicleAnalyticsCalculator.computeRows(listOf(v1, v2), emptyList(), listOf(job), listOf(ci), listOf(rem), now)
        val summary = VehicleAnalyticsCalculator.dashboardSummary(rows, listOf(job), listOf(ci), now)
        assertEquals(2, summary.totalRegistered)
        assertEquals(1, summary.currentlyInGarage)
        assertEquals(1, summary.underService)
        assertEquals(1, summary.upcomingService)
        assertEquals(1, summary.overdueReminders)

        val timeline = VehicleAnalyticsCalculator.buildTimeline(v1, listOf(ci), listOf(ins), listOf(job), listOf(inv), listOf(odo), listOf(rem))
        assertEquals(7, timeline.size)

        val text = VehicleAnalyticsCalculator.factualHistorySummary(v1, listOf(job), listOf(ci), listOf(ins), listOf(rem))
        assertTrue(text.contains("KA 01 AB 1234"))
        assertTrue(text.contains("1 job card(s)"))
        assertTrue(text.contains("20000 km"))
    }

    @Test
    fun `RBAC vehicle archive permission is never assignable to Staff or Mechanic`() {
        assertFalse(Permission.VEHICLE_ARCHIVE in RolePermissionPolicy.assignableBoundaryFor(UserRole.STAFF))
        assertFalse(Permission.VEHICLE_ARCHIVE in RolePermissionPolicy.assignableBoundaryFor(UserRole.MECHANIC))
        assertTrue(Permission.VEHICLE_ARCHIVE in RolePermissionPolicy.defaultsFor(UserRole.OWNER))
        assertTrue(Permission.VEHICLE_INSPECTION in RolePermissionPolicy.defaultsFor(UserRole.MECHANIC))
        assertTrue(Permission.VEHICLE_CHECKIN in RolePermissionPolicy.defaultsFor(UserRole.STAFF))
    }
}
