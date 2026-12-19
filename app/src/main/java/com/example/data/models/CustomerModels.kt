package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class PreferredContactMethod(val label: String) {
    PHONE("Phone Call"),
    WHATSAPP("WhatsApp"),
    SMS("SMS"),
    EMAIL("Email");

    companion object {
        fun safeParse(raw: String?): PreferredContactMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PHONE
    }
}

enum class CustomerSegment(val label: String) {
    NEW("New"),
    RETURNING("Returning"),
    REGULAR("Regular"),
    INACTIVE("Inactive"),
    PENDING_PAYMENT("Pending Payment"),
    SERVICE_DUE("Service Due")
}

enum class CustomerFilter(val label: String) {
    ALL("All"),
    NEW("New"),
    RETURNING("Returning"),
    REGULAR("Regular"),
    PENDING_PAYMENT("Pending Pay"),
    SERVICE_DUE("Service Due"),
    INACTIVE("Inactive"),
    RECENTLY_ADDED("Recent"),
    INCOMPLETE("Incomplete"),
    ARCHIVED("Archived")
}

enum class CustomerSortOption(val label: String) {
    RECENT("Recently Added"),
    NAME_ASC("Name A–Z"),
    MOST_VISITS("Most Visits"),
    HIGHEST_PENDING("Highest Balance"),
    LAST_VISIT("Last Visit")
}

enum class FinancialFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    PARTIAL("Partially Paid"),
    PENDING("Pending")
}

enum class FollowUpCategory(val label: String) {
    CALLBACK("Callback"),
    ESTIMATE_APPROVAL("Estimate Approval"),
    DELIVERY("Vehicle Delivery"),
    SERVICE_REMINDER("Service Reminder");

    companion object {
        fun safeParse(raw: String?): FollowUpCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CALLBACK
    }
}

enum class CommunicationChannel(val label: String) {
    CALL("Call"),
    WHATSAPP("WhatsApp"),
    SMS("SMS"),
    EMAIL("Email");

    companion object {
        fun safeParse(raw: String?): CommunicationChannel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CALL
    }
}

enum class CommunicationTemplateType(val label: String) {
    VEHICLE_RECEIVED("Vehicle Received"),
    ESTIMATE_READY("Estimate Ready"),
    ESTIMATE_APPROVAL("Estimate Approval Request"),
    SERVICE_COMPLETED("Service Completed"),
    READY_FOR_DELIVERY("Ready for Delivery"),
    INVOICE_GENERATED("Invoice Generated"),
    PAYMENT_REMINDER("Payment Reminder"),
    SERVICE_REMINDER("Upcoming Service Reminder"),
    FEEDBACK_REQUEST("Feedback Request")
}

@Keep
@IgnoreExtraProperties
data class FirestoreCustomerNote(
    @DocumentId val id: String = "",
    val content: String = "",
    val sensitive: Boolean = false,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCustomerFollowUp(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = FollowUpCategory.CALLBACK.name,
    val dueDateMs: Long = 0L,
    val completed: Boolean = false,
    val notes: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: FollowUpCategory get() = FollowUpCategory.safeParse(category)
}

@Keep
@IgnoreExtraProperties
data class FirestoreCommunicationLog(
    @DocumentId val id: String = "",
    val channel: String = CommunicationChannel.CALL.name,
    val templateType: String = "",
    val preview: String = "",
    val deliveryState: String = "OPENED_IN_APP", // OPENED_IN_APP or QUEUED_FOR_BACKEND
    val actorUid: String = "",
    val actorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedChannel: CommunicationChannel get() = CommunicationChannel.safeParse(channel)
}

data class CustomerActivityEvent(
    val id: String,
    val eventType: String,
    val title: String,
    val detail: String,
    val vehicleReg: String,
    val targetType: String, // JOBCARD, INVOICE, VEHICLE, FOLLOW_UP
    val targetId: String,
    val timestampMs: Long,
    val staffName: String
)

data class CustomerComputedSummary(
    val customer: FirestoreCustomer,
    val vehicles: List<FirestoreVehicle>,
    val jobCards: List<FirestoreJobCard>,
    val invoices: List<FirestoreGarageInvoice>,
    val totalVisits: Int,
    val completedJobs: Int,
    val pendingJobs: Int,
    val totalBilled: Double,
    val totalPaid: Double,
    val outstandingBalance: Double,
    val lastVisitMs: Long,
    val nextServiceDueMs: Long,
    val segments: Set<CustomerSegment>,
    val incompleteFields: List<String>,
    val hasActiveVehicle: Boolean
)

data class CustomerDashboardSummary(
    val totalCustomers: Int,
    val newThisMonth: Int,
    val returningCustomers: Int,
    val activeVehicleCustomers: Int,
    val pendingPaymentCustomers: Int,
    val upcomingServiceReminders: Int,
    val archivedCustomers: Int
)

fun generateCustomerCode(): String =
    "CUST-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"

object PhoneNormalizer {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /**
     * Normalizes Indian 10-digit numbers to +91XXXXXXXXXX and preserves international E.164 digits.
     */
    fun normalize(raw: String, allowInternational: Boolean = true): String {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return ""
        val hasPlus = cleaned.startsWith("+")
        val digits = cleaned.filter { it.isDigit() }
        if (digits.isBlank()) return ""

        return when {
            digits.length == 10 && digits[0] in '6'..'9' -> "+91$digits"
            digits.length == 11 && digits.startsWith("0") && digits[1] in '6'..'9' -> "+91${digits.substring(1)}"
            digits.length == 12 && digits.startsWith("91") && digits[2] in '6'..'9' -> "+$digits"
            allowInternational && (hasPlus || digits.length in 7..15) -> "+$digits"
            else -> "+$digits"
        }
    }

    fun isValid(raw: String, allowInternational: Boolean = true): Boolean {
        val cleaned = raw.trim()
        val digits = cleaned.filter { it.isDigit() }
        if (digits.isBlank()) return false
        val isIndianMobile = (digits.length == 10 && digits[0] in '6'..'9') ||
            (digits.length == 11 && digits.startsWith("0") && digits[1] in '6'..'9') ||
            (digits.length == 12 && digits.startsWith("91") && digits[2] in '6'..'9')
        if (isIndianMobile) return true
        return allowInternational && digits.length in 7..15
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isBlank() || EMAIL_REGEX.matches(trimmed)
    }

    /** Formats digits for WhatsApp wa.me deep link (no leading +). */
    fun whatsappDigits(raw: String): String = normalize(raw).filter { it.isDigit() }
}

data class VoiceCustomerDraft(
    val fullName: String = "",
    val mobile: String = "",
    val email: String = "",
    val vehicleReg: String = "",
    val rawTranscript: String = ""
)

object VoiceCustomerParser {
    private val NAME_REGEX = Regex("(?:customer name is|name is|customer is|for)\\s+([A-Za-z][A-Za-z\\s]{1,50}?)(?=\\s+(?:and|mobile|phone|number|email|vehicle|car|bike|$)|[,.;]|$)", RegexOption.IGNORE_CASE)
    private val PHONE_REGEX = Regex("(\\+?\\d[\\d\\s-]{6,16}\\d)")
    private val EMAIL_REGEX = Regex("([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})")
    private val REG_REGEX = Regex("\\b([A-Z]{2}\\s?\\d{1,2}\\s?[A-Z]{1,3}\\s?\\d{3,4})\\b", RegexOption.IGNORE_CASE)

    /**
     * Extracts candidate fields from speech transcript strictly without inventing missing data.
     */
    fun parse(transcript: String): VoiceCustomerDraft {
        val cleaned = transcript.trim()
        if (cleaned.isBlank()) return VoiceCustomerDraft()

        val name = NAME_REGEX.find(cleaned)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .replace(Regex("\\s+"), " ")
        val email = EMAIL_REGEX.find(cleaned)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val phoneRaw = PHONE_REGEX.find(cleaned)?.groupValues?.getOrNull(1)
            ?.replace(Regex("[\\s-]"), "")
            .orEmpty()
        val reg = REG_REGEX.find(cleaned)?.groupValues?.getOrNull(1)
            ?.replace("\\s+".toRegex(), "")
            ?.uppercase()
            .orEmpty()

        return VoiceCustomerDraft(
            fullName = name,
            mobile = phoneRaw,
            email = email,
            vehicleReg = reg,
            rawTranscript = cleaned
        )
    }
}

data class CsvColumnMapping(
    val fullNameIndex: Int = -1,
    val phoneIndex: Int = -1,
    val alternatePhoneIndex: Int = -1,
    val emailIndex: Int = -1,
    val addressIndex: Int = -1,
    val cityIndex: Int = -1,
    val stateIndex: Int = -1,
    val pinCodeIndex: Int = -1,
    val notesIndex: Int = -1
)

data class CsvCustomerCandidate(
    val rowNumber: Int,
    val fullName: String,
    val phone: String,
    val normalizedMobile: String,
    val alternateMobile: String,
    val email: String,
    val address: String,
    val city: String,
    val state: String,
    val pinCode: String,
    val notes: String,
    val error: String? = null,
    val isDuplicate: Boolean = false
)

object CsvCustomerCodec {

    fun parseCsv(rawCsv: String): Pair<List<String>, List<List<String>>> {
        val lines = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < rawCsv.length) {
            val ch = rawCsv[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < rawCsv.length && rawCsv[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.clear()
                }
                (ch == '\n' || ch == '\r') && !inQuotes -> {
                    if (ch == '\r' && i + 1 < rawCsv.length && rawCsv[i + 1] == '\n') i++
                    currentRow.add(currentField.toString().trim())
                    currentField.clear()
                    if (currentRow.any { it.isNotBlank() }) lines.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            if (currentRow.any { it.isNotBlank() }) lines.add(currentRow.toList())
        }
        if (lines.isEmpty()) return emptyList<String>() to emptyList()
        return lines.first() to lines.drop(1)
    }

    fun autoDetectMapping(headers: List<String>): CsvColumnMapping {
        fun find(vararg aliases: String): Int =
            headers.indexOfFirst { h ->
                val norm = h.lowercase().replace(Regex("[^a-z0-9]"), "")
                aliases.any { norm.contains(it) }
            }
        return CsvColumnMapping(
            fullNameIndex = find("fullname", "customername", "name"),
            phoneIndex = find("mobile", "phone", "contact", "number"),
            alternatePhoneIndex = find("alternate", "altphone", "secondary"),
            emailIndex = find("email", "mail"),
            addressIndex = find("address", "street"),
            cityIndex = find("city", "town"),
            stateIndex = find("state", "province"),
            pinCodeIndex = find("pin", "zip", "postal"),
            notesIndex = find("note", "remark", "comment")
        )
    }

    fun validateRows(
        rows: List<List<String>>,
        mapping: CsvColumnMapping,
        existingNormalizedPhones: Set<String>
    ): List<CsvCustomerCandidate> {
        val seenInFile = mutableSetOf<String>()
        return rows.mapIndexed { idx, row ->
            fun col(i: Int) = if (i in row.indices) row[i].trim() else ""
            val name = col(mapping.fullNameIndex)
            val phone = col(mapping.phoneIndex)
            val email = col(mapping.emailIndex)
            val normalized = PhoneNormalizer.normalize(phone)

            val err = when {
                name.length < 2 -> "Name is missing or too short."
                !PhoneNormalizer.isValid(phone) -> "Invalid phone number."
                !PhoneNormalizer.isValidEmail(email) -> "Invalid email format."
                else -> null
            }
            val dup = err == null && normalized.isNotBlank() &&
                (normalized in existingNormalizedPhones || !seenInFile.add(normalized))

            CsvCustomerCandidate(
                rowNumber = idx + 2,
                fullName = name,
                phone = phone,
                normalizedMobile = normalized,
                alternateMobile = col(mapping.alternatePhoneIndex),
                email = email,
                address = col(mapping.addressIndex),
                city = col(mapping.cityIndex),
                state = col(mapping.stateIndex),
                pinCode = col(mapping.pinCodeIndex),
                notes = col(mapping.notesIndex),
                error = err,
                isDuplicate = dup
            )
        }
    }

    private fun escape(value: String): String {
        val safe = if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) {
            "'$value" // Neutralize spreadsheet formula injection
        } else value
        return if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            "\"${safe.replace("\"", "\"\"")}\""
        } else safe
    }

    /** Exports non-sensitive directory fields cleanly for backup/analytics. */
    fun exportCustomers(customers: List<FirestoreCustomer>): String {
        val header = listOf("CustomerID", "FullName", "Mobile", "Email", "City", "State", "PinCode", "PreferredContact", "Status")
            .joinToString(",")
        val body = customers.joinToString("\n") { c ->
            listOf(
                c.effectiveCustomerId,
                c.fullName,
                c.phone,
                c.email,
                c.city,
                c.state,
                c.pinCode,
                c.preferredContactMethod,
                c.customerStatus
            ).joinToString(",") { escape(it) }
        }
        return if (body.isBlank()) header else "$header\n$body"
    }
}

object CustomerCommunicationTemplates {
    fun render(
        type: CommunicationTemplateType,
        customerName: String,
        garageName: String,
        vehicleReg: String = "",
        amountText: String = ""
    ): String {
        val name = customerName.ifBlank { "Customer" }
        val garage = garageName.ifBlank { "our garage" }
        val veh = if (vehicleReg.isNotBlank()) " ($vehicleReg)" else ""
        return when (type) {
            CommunicationTemplateType.VEHICLE_RECEIVED ->
                "Hello $name, your vehicle$veh has been checked in at $garage. We will keep you updated."
            CommunicationTemplateType.ESTIMATE_READY ->
                "Hello $name, the inspection estimate for your vehicle$veh at $garage is ready${if (amountText.isNotBlank()) " ($amountText)" else ""}."
            CommunicationTemplateType.ESTIMATE_APPROVAL ->
                "Hello $name, please review and approve the repair estimate for$veh at $garage so we can proceed."
            CommunicationTemplateType.SERVICE_COMPLETED ->
                "Hello $name, work on your vehicle$veh at $garage is now complete and undergoing final checks."
            CommunicationTemplateType.READY_FOR_DELIVERY ->
                "Hello $name, your vehicle$veh is ready for delivery at $garage. Please visit at your convenience."
            CommunicationTemplateType.INVOICE_GENERATED ->
                "Hello $name, your invoice from $garage for$veh has been generated${if (amountText.isNotBlank()) " for $amountText" else ""}."
            CommunicationTemplateType.PAYMENT_REMINDER ->
                "Hello $name, this is a friendly reminder regarding the pending balance${if (amountText.isNotBlank()) " of $amountText" else ""} at $garage."
            CommunicationTemplateType.SERVICE_REMINDER ->
                "Hello $name, your vehicle$veh is due for scheduled maintenance at $garage. Let us know a convenient slot."
            CommunicationTemplateType.FEEDBACK_REQUEST ->
                "Hello $name, thank you for visiting $garage! We would appreciate your feedback on our service for$veh."
        }
    }
}

object CustomerAnalyticsCalculator {

    fun computeProfiles(
        customers: List<FirestoreCustomer>,
        vehicles: List<FirestoreVehicle>,
        jobCards: List<FirestoreJobCard>,
        invoices: List<FirestoreGarageInvoice>,
        nowMs: Long = System.currentTimeMillis()
    ): List<CustomerComputedSummary> {
        val monthAgoMs = nowMs - TimeUnit.DAYS.toMillis(30)
        val ninetyDaysAgoMs = nowMs - TimeUnit.DAYS.toMillis(90)
        val fourteenDaysAheadMs = nowMs + TimeUnit.DAYS.toMillis(14)

        val vehiclesByCustomer = vehicles.groupBy { it.customerId }
        val jobsByCustomer = jobCards.groupBy { it.customerId }
        val invoicesByCustomer = invoices.groupBy { it.customerId }

        return customers.map { c ->
            val cVehicles = vehiclesByCustomer[c.id].orEmpty()
            val cJobs = jobsByCustomer[c.id].orEmpty()
            val cInvoices = invoicesByCustomer[c.id].orEmpty()

            val totalVisits = cJobs.size
            val completedJobs = cJobs.count { it.parsedStatus == JobCardStatus.DELIVERED }
            val pendingJobs = cJobs.count { it.parsedStatus.isActive }

            // Strictly separate billed vs actually collected cash (double-count-safe)
            val totalBilled = cInvoices.sumOf { it.grandTotal }
            val totalPaid = cInvoices.sumOf { it.collectedAmount }
            val outstanding = cInvoices.sumOf { it.pendingBalance }

            val lastVisitMs = cJobs.maxOfOrNull { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L } ?: 0L
            val createdMs = c.createdAt?.toDate()?.time ?: nowMs
            val hasActiveVehicle = cJobs.any { it.parsedStatus.isActive }

            val segments = buildSet {
                if (createdMs >= monthAgoMs && totalVisits <= 1) add(CustomerSegment.NEW)
                if (totalVisits >= 2) add(CustomerSegment.RETURNING)
                if (totalVisits >= 4) add(CustomerSegment.REGULAR)
                if (outstanding > 0.01) add(CustomerSegment.PENDING_PAYMENT)
                if (c.nextServiceDueMs in 1L..fourteenDaysAheadMs) add(CustomerSegment.SERVICE_DUE)
                if (lastVisitMs in 1L until ninetyDaysAgoMs && pendingJobs == 0) add(CustomerSegment.INACTIVE)
            }

            val incomplete = buildList {
                if (c.email.isBlank()) add("Email")
                if (c.address.isBlank()) add("Address")
                if (c.city.isBlank()) add("City")
                if (c.pinCode.isBlank()) add("PIN Code")
            }

            CustomerComputedSummary(
                customer = c,
                vehicles = cVehicles,
                jobCards = cJobs,
                invoices = cInvoices,
                totalVisits = totalVisits,
                completedJobs = completedJobs,
                pendingJobs = pendingJobs,
                totalBilled = totalBilled,
                totalPaid = totalPaid,
                outstandingBalance = outstanding,
                lastVisitMs = lastVisitMs,
                nextServiceDueMs = c.nextServiceDueMs,
                segments = segments,
                incompleteFields = incomplete,
                hasActiveVehicle = hasActiveVehicle
            )
        }
    }

    fun dashboardSummary(
        profiles: List<CustomerComputedSummary>,
        nowMs: Long = System.currentTimeMillis()
    ): CustomerDashboardSummary {
        val monthAgoMs = nowMs - TimeUnit.DAYS.toMillis(30)
        val fourteenDaysAheadMs = nowMs + TimeUnit.DAYS.toMillis(14)
        val active = profiles.filter { !it.customer.archived }
        return CustomerDashboardSummary(
            totalCustomers = active.size,
            newThisMonth = active.count { (it.customer.createdAt?.toDate()?.time ?: nowMs) >= monthAgoMs },
            returningCustomers = active.count { it.totalVisits >= 2 },
            activeVehicleCustomers = active.count { it.hasActiveVehicle },
            pendingPaymentCustomers = active.count { it.outstandingBalance > 0.01 },
            upcomingServiceReminders = active.count { it.nextServiceDueMs in 1L..fourteenDaysAheadMs },
            archivedCustomers = profiles.count { it.customer.archived }
        )
    }

    fun findDuplicateMatches(
        customers: List<FirestoreCustomer>,
        rawMobile: String,
        excludeCustomerId: String? = null
    ): List<FirestoreCustomer> {
        val target = PhoneNormalizer.normalize(rawMobile)
        if (target.length < 8) return emptyList()
        return customers.filter {
            it.id != excludeCustomerId &&
                it.effectiveNormalizedMobile.isNotBlank() &&
                it.effectiveNormalizedMobile == target
        }
    }

    fun buildTimeline(
        vehicles: List<FirestoreVehicle>,
        jobCards: List<FirestoreJobCard>,
        invoices: List<FirestoreGarageInvoice>,
        followUps: List<FirestoreCustomerFollowUp>
    ): List<CustomerActivityEvent> {
        val events = mutableListOf<CustomerActivityEvent>()

        vehicles.forEach { v ->
            val ts = v.createdAt?.toDate()?.time ?: 0L
            events += CustomerActivityEvent(
                id = "veh_${v.id}",
                eventType = "VEHICLE_REGISTERED",
                title = "Vehicle Registered: ${v.regNumber}",
                detail = "${v.makeModel} (${v.fuelType}) • ${v.odometer} km",
                vehicleReg = v.regNumber,
                targetType = "VEHICLE",
                targetId = v.id,
                timestampMs = ts,
                staffName = ""
            )
        }
        jobCards.forEach { j ->
            val ts = j.updatedAt?.toDate()?.time ?: j.createdAt?.toDate()?.time ?: 0L
            events += CustomerActivityEvent(
                id = "job_${j.id}",
                eventType = j.parsedStatus.name,
                title = "Job Card • ${j.parsedStatus.label}",
                detail = j.complaint,
                vehicleReg = j.vehicleReg,
                targetType = "JOBCARD",
                targetId = j.id,
                timestampMs = ts,
                staffName = j.assignedMechanicName
            )
        }
        invoices.forEach { inv ->
            val ts = inv.updatedAt?.toDate()?.time ?: inv.createdAt?.toDate()?.time ?: 0L
            events += CustomerActivityEvent(
                id = "inv_${inv.id}",
                eventType = "INVOICE_${inv.parsedPaymentStatus.name}",
                title = "Invoice • ${inv.parsedPaymentStatus.label}",
                detail = "Billed: ${String.format(java.util.Locale.US, "%.2f", inv.grandTotal)} • Paid: ${String.format(java.util.Locale.US, "%.2f", inv.collectedAmount)}",
                vehicleReg = inv.vehicleReg,
                targetType = "INVOICE",
                targetId = inv.id,
                timestampMs = ts,
                staffName = ""
            )
        }
        followUps.forEach { f ->
            val ts = f.updatedAt?.toDate()?.time ?: f.createdAt?.toDate()?.time ?: f.dueDateMs
            events += CustomerActivityEvent(
                id = "fu_${f.id}",
                eventType = if (f.completed) "FOLLOWUP_DONE" else "FOLLOWUP_OPEN",
                title = "${f.parsedCategory.label}${if (f.completed) " (Done)" else ""}",
                detail = f.title,
                vehicleReg = "",
                targetType = "FOLLOW_UP",
                targetId = f.id,
                timestampMs = ts,
                staffName = f.createdByName
            )
        }

        return events.sortedByDescending { it.timestampMs }
    }
}
