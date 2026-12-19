package com.example

import com.example.core.auth.Permission
import com.example.core.auth.RolePermissionPolicy
import com.example.data.models.CommunicationTemplateType
import com.example.data.models.CsvCustomerCodec
import com.example.data.models.CustomerAnalyticsCalculator
import com.example.data.models.CustomerCommunicationTemplates
import com.example.data.models.CustomerSegment
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreCustomerFollowUp
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FollowUpCategory
import com.example.data.models.InvoicePaymentStatus
import com.example.data.models.JobCardStatus
import com.example.data.models.PhoneNormalizer
import com.example.data.models.UserRole
import com.example.data.models.VoiceCustomerParser
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

class CustomerManagementTest {

    private val nowMs = 1_760_000_000_000L

    @Test
    fun phoneNormalizationAndValidationSupportIndianAndInternationalNumbers() {
        assertEquals("+919876543210", PhoneNormalizer.normalize("9876543210"))
        assertEquals("+919876543210", PhoneNormalizer.normalize("09876543210"))
        assertEquals("+919876543210", PhoneNormalizer.normalize("+91 98765-43210"))
        assertEquals("+14155550199", PhoneNormalizer.normalize("+1 (415) 555-0199", allowInternational = true))

        assertTrue(PhoneNormalizer.isValid("9876543210", allowInternational = false))
        assertFalse(PhoneNormalizer.isValid("1234567890", allowInternational = false))
        assertTrue(PhoneNormalizer.isValid("+14155550199", allowInternational = true))
        assertFalse(PhoneNormalizer.isValid("+14155550199", allowInternational = false))

        assertTrue(PhoneNormalizer.isValidEmail("rahul@example.com"))
        assertTrue(PhoneNormalizer.isValidEmail(""))
        assertFalse(PhoneNormalizer.isValidEmail("invalid-email"))
    }

    @Test
    fun duplicateDetectionFindsMatchesWithoutAutoMerging() {
        val c1 = FirestoreCustomer(id = "c1", fullName = "Rahul Kumar", phone = "9876543210")
        val c2 = FirestoreCustomer(id = "c2", fullName = "Rahul Family", phone = "+91 98765 43210")
        val c3 = FirestoreCustomer(id = "c3", fullName = "Other", phone = "9123456789")

        val matches = CustomerAnalyticsCalculator.findDuplicateMatches(listOf(c1, c2, c3), "09876543210")
        assertEquals(2, matches.size)

        val selfExcluded = CustomerAnalyticsCalculator.findDuplicateMatches(listOf(c1, c2, c3), "9876543210", excludeCustomerId = "c1")
        assertEquals(1, selfExcluded.size)
        assertEquals("c2", selfExcluded.first().id)
    }

    @Test
    fun voiceParserExtractsFieldsWithoutInventingMissingData() {
        val draft = VoiceCustomerParser.parse(
            "My customer name is Rahul Kumar and mobile number is 98765 43210 vehicle MH12AB1234"
        )
        assertEquals("Rahul Kumar", draft.fullName)
        assertEquals("9876543210", draft.mobile)
        assertEquals("MH12AB1234", draft.vehicleReg)
        assertEquals("", draft.email)
    }

    @Test
    fun csvImportValidatesDetectsDuplicatesAndExportsSafely() {
        val rawCsv = """
            Full Name,Mobile,Email,City
            Priya Sharma,9876543210,priya@example.com,Pune
            Dup User,+919876543210,dup@example.com,Mumbai
            Existing,9123456789,exist@example.com,Delhi
            A,123,bad-mail,Goa
            =HYPERLINK("bad"),9988776655,safe@example.com,Chennai
        """.trimIndent()

        val (headers, rows) = CsvCustomerCodec.parseCsv(rawCsv)
        val mapping = CsvCustomerCodec.autoDetectMapping(headers)
        assertEquals(0, mapping.fullNameIndex)
        assertEquals(1, mapping.phoneIndex)

        val validated = CsvCustomerCodec.validateRows(rows, mapping, setOf("+919123456789"))
        assertNull(validated[0].error)
        assertFalse(validated[0].isDuplicate)
        assertTrue(validated[1].isDuplicate) // duplicate in file
        assertTrue(validated[2].isDuplicate) // duplicate existing
        assertNotNull(validated[3].error) // invalid name/phone/email
        assertNull(validated[4].error)

        // Formula injection neutralized on export
        val exported = CsvCustomerCodec.exportCustomers(
            listOf(FirestoreCustomer(id = "c1", fullName = "=CMD()", phone = "+919876543210", notes = "SECRET"))
        )
        assertTrue(exported.contains("'=CMD()"))
        assertFalse(exported.contains("SECRET"))
    }

    @Test
    fun segmentationFinancialHistoryAndTimelineStayRealAndDoubleCountSafe() {
        val customer = FirestoreCustomer(
            id = "c1",
            fullName = "Anita Rao",
            phone = "9876543210",
            nextServiceDueMs = nowMs + TimeUnit.DAYS.toMillis(5),
            createdAt = Timestamp(Date(nowMs - TimeUnit.DAYS.toMillis(2)))
        )
        val v1 = FirestoreVehicle(id = "v1", customerId = "c1", regNumber = "KA01AB9999", makeModel = "Honda City", createdAt = Timestamp(Date(nowMs - TimeUnit.DAYS.toMillis(10))))
        val j1 = FirestoreJobCard(id = "j1", customerId = "c1", vehicleId = "v1", vehicleReg = "KA01AB9999", status = JobCardStatus.DELIVERED.name, updatedAt = Timestamp(Date(nowMs - TimeUnit.DAYS.toMillis(8))))
        val j2 = FirestoreJobCard(id = "j2", customerId = "c1", vehicleId = "v1", vehicleReg = "KA01AB9999", status = JobCardStatus.IN_PROGRESS.name, updatedAt = Timestamp(Date(nowMs - TimeUnit.HOURS.toMillis(3))))
        val inv1 = FirestoreGarageInvoice(
            id = "i1", customerId = "c1", vehicleReg = "KA01AB9999",
            grandTotal = 5000.0, collectedAmount = 2000.0, paymentStatus = InvoicePaymentStatus.PARTIAL.name,
            updatedAt = Timestamp(Date(nowMs - TimeUnit.HOURS.toMillis(1)))
        )
        val fu = FirestoreCustomerFollowUp(id = "f1", title = "Confirm delivery time", category = FollowUpCategory.DELIVERY.name, dueDateMs = nowMs)

        val profile = CustomerAnalyticsCalculator.computeProfiles(listOf(customer), listOf(v1), listOf(j1, j2), listOf(inv1), nowMs).first()
        assertEquals(2, profile.totalVisits)
        assertEquals(1, profile.completedJobs)
        assertEquals(1, profile.pendingJobs)
        assertEquals(5000.0, profile.totalBilled, 0.001)
        assertEquals(2000.0, profile.totalPaid, 0.001)
        assertEquals(3000.0, profile.outstandingBalance, 0.001)
        assertTrue(CustomerSegment.RETURNING in profile.segments)
        assertTrue(CustomerSegment.PENDING_PAYMENT in profile.segments)
        assertTrue(CustomerSegment.SERVICE_DUE in profile.segments)

        val timeline = CustomerAnalyticsCalculator.buildTimeline(listOf(v1), listOf(j1, j2), listOf(inv1), listOf(fu))
        assertEquals(5, timeline.size)
        assertTrue(timeline.first().timestampMs >= timeline.last().timestampMs)

        val dash = CustomerAnalyticsCalculator.dashboardSummary(listOf(profile), nowMs)
        assertEquals(1, dash.totalCustomers)
        assertEquals(1, dash.returningCustomers)
        assertEquals(1, dash.pendingPaymentCustomers)
        assertEquals(1, dash.upcomingServiceReminders)
        assertEquals(1, dash.activeVehicleCustomers)
    }

    @Test
    fun rbacIncludesCustomerExportImportNotesAndCommunicationWithinStaffBoundary() {
        val staffBoundary = RolePermissionPolicy.assignableBoundaryFor(UserRole.STAFF)
        assertTrue(Permission.CUSTOMER_EXPORT in staffBoundary)
        assertTrue(Permission.CUSTOMER_IMPORT in staffBoundary)
        assertTrue(Permission.CUSTOMER_NOTES_MANAGE in staffBoundary)
        assertTrue(Permission.CUSTOMER_COMMUNICATION in staffBoundary)

        val mechanicBoundary = RolePermissionPolicy.assignableBoundaryFor(UserRole.MECHANIC)
        assertFalse(Permission.CUSTOMER_EXPORT in mechanicBoundary)
        assertFalse(Permission.CUSTOMER_IMPORT in mechanicBoundary)

        val msg = CustomerCommunicationTemplates.render(
            CommunicationTemplateType.PAYMENT_REMINDER, "Anita", "Apex Auto", "KA01AB9999", "₹3,000"
        )
        assertTrue(msg.contains("Anita") && msg.contains("Apex Auto") && msg.contains("₹3,000"))
    }
}
