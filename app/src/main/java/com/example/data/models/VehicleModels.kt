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

enum class VehicleType(val label: String) {
    CAR("Car"),
    BIKE("Bike"),
    SCOOTER("Scooter"),
    COMMERCIAL("Commercial"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): VehicleType =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: CAR
    }
}

enum class FuelType(val label: String) {
    PETROL("Petrol"),
    DIESEL("Diesel"),
    CNG("CNG"),
    ELECTRIC("Electric"),
    HYBRID("Hybrid"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): FuelType =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: PETROL
    }
}

enum class TransmissionType(val label: String) {
    MANUAL("Manual"),
    AUTOMATIC("Automatic"),
    AMT("AMT"),
    CVT("CVT"),
    DCT("DCT"),
    SINGLE_SPEED("Single Speed"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): TransmissionType =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: MANUAL
    }
}

/**
 * Consistent check-in lifecycle vocabulary across Vehicle Entry, Check-in Management, and Job Cards.
 */
enum class VehicleCheckInStatus(val label: String) {
    ARRIVED("Arrived"),
    REGISTRATION_PENDING("Registration Pending"),
    INSPECTION_PENDING("Inspection Pending"),
    JOB_CARD_PENDING("Job Card Pending"),
    CHECKED_IN("Checked In"),
    SERVICE_IN_PROGRESS("Service In Progress"),
    READY_FOR_DELIVERY("Ready for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    val isActive: Boolean
        get() = this !in setOf(DELIVERED, CANCELLED)

    companion object {
        fun safeParse(raw: String?): VehicleCheckInStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ARRIVED
    }
}

enum class FuelLevel(val label: String, val fraction: Float) {
    EMPTY("Empty", 0.05f),
    QUARTER("1/4", 0.25f),
    HALF("1/2", 0.50f),
    THREE_QUARTER("3/4", 0.75f),
    FULL("Full", 1.0f);

    companion object {
        fun safeParse(raw: String?): FuelLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HALF
    }
}

enum class DamageMarkerType(val label: String) {
    SCRATCH("Scratch"),
    DENT("Dent"),
    BROKEN("Broken Part"),
    PAINT("Paint Chip"),
    GLASS("Glass/Mirror");

    companion object {
        fun safeParse(raw: String?): DamageMarkerType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SCRATCH
    }
}

enum class ReminderType(val label: String) {
    PERIODIC_SERVICE("Periodic Service"),
    ODOMETER_SERVICE("Odometer Service"),
    INSURANCE_EXPIRY("Insurance Expiry"),
    PUC_EXPIRY("PUC Expiry"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): ReminderType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERIODIC_SERVICE
    }
}

enum class VehicleFilter(val label: String) {
    ALL("All"),
    IN_GARAGE("In Garage"),
    UNDER_SERVICE("Under Service"),
    READY("Ready"),
    SERVICE_DUE("Service Due"),
    OVERDUE("Overdue"),
    ARCHIVED("Archived")
}

enum class VehicleSortOption(val label: String) {
    RECENT("Recently Added"),
    REG_ASC("Reg No. A–Z"),
    LAST_SERVICE("Last Service"),
    HIGHEST_ODOMETER("Highest Odometer"),
    BRAND_ASC("Brand A–Z")
}

data class VehiclePhotoReference(
    val id: String = "",
    val category: String = "VEHICLE", // VEHICLE, ARRIVAL, BEFORE_SERVICE, AFTER_SERVICE, DAMAGE, DOCUMENT
    val localPath: String = "",
    val storageStatus: String = "LOCAL_ONLY", // LOCAL_ONLY (Firebase Storage requires manual console setup)
    val mimeType: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val caption: String = "",
    val uploadedAtMs: Long = 0L,
    val uploadedByName: String = ""
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "category" to category,
        "localPath" to localPath,
        "storageStatus" to storageStatus,
        "mimeType" to mimeType,
        "sizeBytes" to sizeBytes,
        "caption" to caption.take(120),
        "uploadedAtMs" to uploadedAtMs,
        "uploadedByName" to uploadedByName.take(80)
    )
}

data class DamageMarker(
    val id: String = UUID.randomUUID().toString().take(8),
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val type: String = DamageMarkerType.SCRATCH.name,
    val zoneLabel: String = "",
    val note: String = ""
) {
    val parsedType: DamageMarkerType get() = DamageMarkerType.safeParse(type)

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "xFraction" to xFraction.toDouble(),
        "yFraction" to yFraction.toDouble(),
        "type" to type,
        "zoneLabel" to zoneLabel.take(60),
        "note" to note.take(160)
    )

    companion object {
        fun fromMap(map: Map<*, *>): DamageMarker = DamageMarker(
            id = map["id"] as? String ?: UUID.randomUUID().toString().take(8),
            xFraction = (map["xFraction"] as? Number)?.toFloat() ?: 0.5f,
            yFraction = (map["yFraction"] as? Number)?.toFloat() ?: 0.5f,
            type = map["type"] as? String ?: DamageMarkerType.SCRATCH.name,
            zoneLabel = map["zoneLabel"] as? String ?: "",
            note = map["note"] as? String ?: ""
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreVehicleCheckIn(
    @DocumentId val id: String = "",
    val checkInRef: String = "",
    val vehicleId: String = "",
    val normalizedReg: String = "",
    val vehicleReg: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val branchId: String = "",
    val assignedStaffId: String = "",
    val assignedStaffName: String = "",
    val jobCardId: String = "",
    val odometerReading: Long = 0L,
    val complaint: String = "",
    val conditionSummary: String = "",
    val status: String = VehicleCheckInStatus.ARRIVED.name,
    val customerConfirmed: Boolean = false,
    val photoReferences: List<Map<String, Any>> = emptyList(),
    val arrivalAtMs: Long = 0L,
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: VehicleCheckInStatus get() = VehicleCheckInStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class FirestoreVehicleInspection(
    @DocumentId val id: String = "",
    val checkInId: String = "",
    val checkInRef: String = "",
    val vehicleId: String = "",
    val vehicleReg: String = "",
    val exteriorCondition: String = "Good",
    val scratches: String = "",
    val dents: String = "",
    val brokenParts: String = "",
    val tyreCondition: String = "Good",
    val warningLights: String = "",
    val fuelLevel: String = FuelLevel.HALF.name,
    val odometerReading: Long = 0L,
    val damageNotes: String = "",
    val checklistPassed: List<String> = emptyList(),
    val damageMarkers: List<Map<String, Any>> = emptyList(),
    val photoReferences: List<Map<String, Any>> = emptyList(),
    val inspectedByUid: String = "",
    val inspectedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedFuelLevel: FuelLevel get() = FuelLevel.safeParse(fuelLevel)
    val parsedDamageMarkers: List<DamageMarker> get() = damageMarkers.map { DamageMarker.fromMap(it) }
    val parsedPhotos: List<VehiclePhotoReference>
        get() = photoReferences.map { map ->
            VehiclePhotoReference(
                id = map["id"] as? String ?: "",
                category = map["category"] as? String ?: "DAMAGE",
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
data class FirestoreOdometerEntry(
    @DocumentId val id: String = "",
    val vehicleId: String = "",
    val readingKm: Long = 0L,
    val previousReadingKm: Long = 0L,
    val deltaKm: Long = 0L,
    val source: String = "CHECK_IN", // REGISTRATION, CHECK_IN, INSPECTION, MANUAL_CORRECTION
    val isCorrection: Boolean = false,
    val lowerReadingWarningAccepted: Boolean = false,
    val note: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreVehicleReminder(
    @DocumentId val id: String = "",
    val vehicleId: String = "",
    val vehicleReg: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val type: String = ReminderType.PERIODIC_SERVICE.name,
    val title: String = "",
    val dueDateMs: Long = 0L,
    val dueOdometerKm: Long = 0L,
    val notes: String = "",
    val completed: Boolean = false,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ReminderType get() = ReminderType.safeParse(type)
}

data class VehicleTimelineEvent(
    val id: String,
    val category: String, // REGISTRATION, CHECK_IN, INSPECTION, JOB_CARD, INVOICE, ODOMETER, REMINDER
    val title: String,
    val detail: String,
    val targetType: String,
    val targetId: String,
    val timestampMs: Long,
    val actorName: String
)

data class VehicleDashboardSummary(
    val totalRegistered: Int,
    val currentlyInGarage: Int,
    val underService: Int,
    val readyForDelivery: Int,
    val deliveredToday: Int,
    val newThisMonth: Int,
    val upcomingService: Int,
    val overdueReminders: Int,
    val archivedCount: Int
)

data class VehicleComputedRow(
    val vehicle: FirestoreVehicle,
    val customer: FirestoreCustomer?,
    val lastServiceDateMs: Long,
    val activeCheckIn: FirestoreVehicleCheckIn?,
    val activeJobCard: FirestoreJobCard?,
    val currentStatusLabel: String,
    val isUnderService: Boolean,
    val isReadyForDelivery: Boolean,
    val isInGarage: Boolean,
    val isServiceDueSoon: Boolean,
    val isOverdueReminder: Boolean,
    val jobCount: Int
)

data class OcrPlateCandidate(
    val rawText: String,
    val normalizedPlate: String,
    val isIndianFormat: Boolean,
    val confidenceHint: String // HIGH, MEDIUM, LOW
)

data class VehicleVoiceDraft(
    val regNumber: String = "",
    val manufacturer: String = "",
    val model: String = "",
    val odometerKm: Long? = null,
    val fuelType: String? = null,
    val complaint: String = "",
    val rawTranscript: String = ""
)

fun generateVehicleCode(): String =
    "VEH-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase(Locale.US)}"

fun generateCheckInRef(): String =
    "CHK-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase(Locale.US)}"

object VehiclePlateNormalizer {
    // Standard Indian: KA01AB1234, MH12A1234, DL8CAF5031, TN09AB123
    private val INDIAN_STANDARD = Regex("^[A-Z]{2}\\d{1,2}[A-Z]{1,3}\\d{3,4}$")
    // Bharat series: 22BH1234AA
    private val INDIAN_BH = Regex("^\\d{2}BH\\d{4}[A-Z]{1,2}$")
    // Configurable international fallback: 4-15 alphanumeric chars containing at least one digit and letter
    private val INTERNATIONAL = Regex("^(?=.*[A-Z])(?=.*\\d)[A-Z0-9]{4,15}$")

    fun normalize(raw: String): String =
        raw.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")

    fun formatDisplay(raw: String): String {
        val norm = normalize(raw)
        if (INDIAN_STANDARD.matches(norm)) {
            val state = norm.substring(0, 2)
            val rest = norm.substring(2)
            val rtoMatch = Regex("^(\\d{1,2})([A-Z]{1,3})(\\d{3,4})$").find(rest)
            if (rtoMatch != null) {
                return "$state ${rtoMatch.groupValues[1]} ${rtoMatch.groupValues[2]} ${rtoMatch.groupValues[3]}"
            }
        }
        return norm
    }

    fun isValidIndian(raw: String): Boolean {
        val norm = normalize(raw)
        return INDIAN_STANDARD.matches(norm) || INDIAN_BH.matches(norm)
    }

    fun isValid(raw: String, allowInternational: Boolean = true): Boolean {
        val norm = normalize(raw)
        if (norm.isBlank()) return false
        if (isValidIndian(norm)) return true
        return allowInternational && INTERNATIONAL.matches(norm)
    }

    /**
     * Corrects common OCR letter/digit swaps strictly in Indian plate positional slots.
     * Always returned as a suggestion requiring human confirmation.
     */
    fun repairCommonOcrNoise(raw: String): String {
        val stripped = raw.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        if (stripped.length !in 8..11) return stripped
        val chars = stripped.toCharArray()
        fun toLetter(c: Char) = when (c) {
            '0' -> 'O'; '1' -> 'I'; '2' -> 'Z'; '5' -> 'S'; '6' -> 'G'; '8' -> 'B'; else -> c
        }
        fun toDigit(c: Char) = when (c) {
            'O', 'Q', 'D' -> '0'; 'I', 'L' -> '1'; 'Z' -> '2'; 'S' -> '5'; 'G' -> '6'; 'B' -> '8'; else -> c
        }
        // State code (first 2 chars are letters)
        chars[0] = toLetter(chars[0])
        chars[1] = toLetter(chars[1])
        // RTO digits (pos 2-3)
        if (chars.size > 2 && chars[2] in "OQLIZSGB") chars[2] = toDigit(chars[2])
        if (chars.size > 3 && chars[3] in "OQLIZSGB" && chars.size >= 9) chars[3] = toDigit(chars[3])
        // Trailing 4 digits
        for (i in (chars.size - 4).coerceAtLeast(4) until chars.size) {
            chars[i] = toDigit(chars[i])
        }
        return String(chars)
    }
}

object VehicleOcrMatcher {
    private val PLATE_CANDIDATE_REGEX = Regex("[A-Z0-9][A-Z0-9\\s-]{5,14}[A-Z0-9]", RegexOption.IGNORE_CASE)

    /**
     * Extracts real candidate registration strings from raw OCR output lines.
     * Never fabricates a plate if no alphanumeric candidate was recognized.
     */
    fun extractCandidates(rawOcrText: String): List<OcrPlateCandidate> {
        if (rawOcrText.isBlank()) return emptyList()
        val lines = rawOcrText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val pool = mutableSetOf<String>()
        val results = mutableListOf<OcrPlateCandidate>()

        fun consider(text: String) {
            val clean = VehiclePlateNormalizer.normalize(text)
            if (clean.length !in 6..12) return
            val repaired = VehiclePlateNormalizer.repairCommonOcrNoise(clean)
            listOf(clean, repaired).distinct().forEach { candidate ->
                if (pool.add(candidate)) {
                    val indian = VehiclePlateNormalizer.isValidIndian(candidate)
                    val international = !indian && VehiclePlateNormalizer.isValid(candidate, true)
                    if (indian || international) {
                        val hint = when {
                            indian && candidate == clean -> "HIGH"
                            indian -> "MEDIUM"
                            else -> "LOW"
                        }
                        results += OcrPlateCandidate(
                            rawText = text.trim(),
                            normalizedPlate = candidate,
                            isIndianFormat = indian,
                            confidenceHint = hint
                        )
                    }
                }
            }
        }

        // First try individual lines, then joined adjacent lines (two-line bike/scooter plates)
        lines.forEach { line ->
            consider(line)
            PLATE_CANDIDATE_REGEX.findAll(line).forEach { consider(it.value) }
        }
        for (i in 0 until lines.size - 1) {
            consider(lines[i] + lines[i + 1])
        }
        return results.sortedByDescending {
            when (it.confidenceHint) {
                "HIGH" -> 3
                "MEDIUM" -> 2
                else -> 1
            }
        }
    }
}

object VehicleVoiceParser {
    private val REG_REGEX = Regex("\\b([A-Z]{2}\\s?\\d{1,2}\\s?[A-Z]{1,3}\\s?\\d{3,4})\\b", RegexOption.IGNORE_CASE)
    private val ODO_REGEX = Regex("(\\d[\\d,]{1,6})\\s*(?:km|kms|kilometer|kilometers|kilometre)", RegexOption.IGNORE_CASE)
    private val FUEL_WORDS = mapOf(
        "petrol" to FuelType.PETROL.label,
        "diesel" to FuelType.DIESEL.label,
        "cng" to FuelType.CNG.label,
        "electric" to FuelType.ELECTRIC.label,
        "ev" to FuelType.ELECTRIC.label,
        "hybrid" to FuelType.HYBRID.label
    )

    fun parse(transcript: String): VehicleVoiceDraft {
        val cleaned = transcript.trim()
        if (cleaned.isBlank()) return VehicleVoiceDraft()
        val reg = REG_REGEX.find(cleaned)?.groupValues?.getOrNull(1)
            ?.let { VehiclePlateNormalizer.normalize(it) }
            .orEmpty()
        val odo = ODO_REGEX.find(cleaned)?.groupValues?.getOrNull(1)
            ?.replace(",", "")
            ?.toLongOrNull()
        val lower = cleaned.lowercase(Locale.US)
        val fuel = FUEL_WORDS.entries.firstOrNull { lower.contains(it.key) }?.value
        return VehicleVoiceDraft(
            regNumber = reg,
            odometerKm = odo,
            fuelType = fuel,
            complaint = if (lower.contains("noise") || lower.contains("brake") || lower.contains("service") || lower.contains("oil") || lower.contains("ac")) cleaned else "",
            rawTranscript = cleaned
        )
    }
}

object VehicleAnalyticsCalculator {

    val DEFAULT_INSPECTION_CHECKLIST = listOf(
        "Exterior Panels & Paint",
        "Headlights & Indicators",
        "Windshield & Mirrors",
        "Tyres & Tread Depth",
        "Spare Wheel & Tools",
        "Dashboard Warning Lights",
        "Brakes & Handbrake",
        "Cabin & Valuables Checked"
    )

    fun findByRegistration(
        vehicles: List<FirestoreVehicle>,
        rawRegistration: String,
        excludeVehicleId: String? = null
    ): List<FirestoreVehicle> {
        val target = VehiclePlateNormalizer.normalize(rawRegistration)
        if (target.length < 4) return emptyList()
        return vehicles.filter {
            it.id != excludeVehicleId && it.effectiveNormalizedReg == target
        }
    }

    /**
     * Never assumes ownership solely from registration — returns matching linked customer IDs
     * and flags ambiguity if multiple customers appear across linked records.
     */
    fun resolveCustomerMatches(
        vehicle: FirestoreVehicle,
        customers: List<FirestoreCustomer>,
        jobCards: List<FirestoreJobCard>
    ): List<FirestoreCustomer> {
        val linkedIds = buildSet {
            if (vehicle.customerId.isNotBlank()) add(vehicle.customerId)
            jobCards.filter { it.vehicleId == vehicle.id || it.vehicleReg.equals(vehicle.regNumber, ignoreCase = true) }
                .mapNotNull { it.customerId.takeIf { id -> id.isNotBlank() } }
                .forEach(::add)
        }
        return customers.filter { it.id in linkedIds }
    }

    fun computeRows(
        vehicles: List<FirestoreVehicle>,
        customers: List<FirestoreCustomer>,
        jobCards: List<FirestoreJobCard>,
        checkIns: List<FirestoreVehicleCheckIn>,
        reminders: List<FirestoreVehicleReminder>,
        nowMs: Long = System.currentTimeMillis()
    ): List<VehicleComputedRow> {
        val customersById = customers.associateBy { it.id }
        val fourteenDaysAheadMs = nowMs + TimeUnit.DAYS.toMillis(14)

        return vehicles.map { v ->
            val vJobs = jobCards.filter {
                it.vehicleId == v.id || it.vehicleReg.equals(v.regNumber, ignoreCase = true)
            }
            val vCheckIns = checkIns.filter {
                it.vehicleId == v.id || it.normalizedReg == v.effectiveNormalizedReg
            }
            val vReminders = reminders.filter { it.vehicleId == v.id && !it.completed }

            val activeCheckIn = vCheckIns
                .filter { it.parsedStatus.isActive }
                .maxByOrNull { it.updatedAt?.toDate()?.time ?: it.arrivalAtMs }
            val activeJob = vJobs
                .filter { it.parsedStatus.isActive }
                .maxByOrNull { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }

            val lastServiceMs = maxOf(
                v.lastServiceDateMs,
                vJobs.maxOfOrNull { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L } ?: 0L
            )

            val statusLabel = when {
                v.archived -> "Archived"
                activeCheckIn != null -> activeCheckIn.parsedStatus.label
                activeJob != null -> activeJob.parsedStatus.label
                else -> "Idle"
            }

            val underService = activeJob?.parsedStatus in setOf(
                JobCardStatus.IN_PROGRESS, JobCardStatus.WAITING_FOR_PARTS, JobCardStatus.QUALITY_CHECK
            ) || activeCheckIn?.parsedStatus == VehicleCheckInStatus.SERVICE_IN_PROGRESS

            val readyForDelivery = activeJob?.parsedStatus == JobCardStatus.READY_FOR_DELIVERY ||
                activeCheckIn?.parsedStatus == VehicleCheckInStatus.READY_FOR_DELIVERY

            val inGarage = !v.archived && (activeCheckIn != null || activeJob != null)

            val dueSoon = !v.archived && (
                (v.nextServiceDateMs in nowMs..fourteenDaysAheadMs) ||
                    (v.insuranceExpiryMs in nowMs..fourteenDaysAheadMs) ||
                    (v.pucExpiryMs in nowMs..fourteenDaysAheadMs) ||
                    vReminders.any { it.dueDateMs in nowMs..fourteenDaysAheadMs } ||
                    (v.nextServiceOdometer > 0L && v.odometer > 0L && (v.nextServiceOdometer - v.odometer) in 0L..1000L)
                )

            val overdue = !v.archived && (
                (v.nextServiceDateMs in 1L until nowMs) ||
                    (v.insuranceExpiryMs in 1L until nowMs) ||
                    (v.pucExpiryMs in 1L until nowMs) ||
                    vReminders.any { it.dueDateMs in 1L until nowMs } ||
                    (v.nextServiceOdometer > 0L && v.odometer >= v.nextServiceOdometer)
                )

            VehicleComputedRow(
                vehicle = v,
                customer = customersById[v.customerId],
                lastServiceDateMs = lastServiceMs,
                activeCheckIn = activeCheckIn,
                activeJobCard = activeJob,
                currentStatusLabel = statusLabel,
                isUnderService = underService,
                isReadyForDelivery = readyForDelivery,
                isInGarage = inGarage,
                isServiceDueSoon = dueSoon,
                isOverdueReminder = overdue,
                jobCount = vJobs.size
            )
        }
    }

    fun dashboardSummary(
        rows: List<VehicleComputedRow>,
        jobCards: List<FirestoreJobCard>,
        checkIns: List<FirestoreVehicleCheckIn>,
        nowMs: Long = System.currentTimeMillis()
    ): VehicleDashboardSummary {
        val monthAgoMs = nowMs - TimeUnit.DAYS.toMillis(30)
        val startOfTodayMs = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val activeRows = rows.filter { !it.vehicle.archived }
        val deliveredVehicleIdsToday = buildSet {
            jobCards.filter {
                it.parsedStatus == JobCardStatus.DELIVERED &&
                    (it.updatedAt?.toDate()?.time ?: 0L) >= startOfTodayMs
            }.forEach { add(it.vehicleId.ifBlank { it.vehicleReg }) }
            checkIns.filter {
                it.parsedStatus == VehicleCheckInStatus.DELIVERED &&
                    (it.updatedAt?.toDate()?.time ?: 0L) >= startOfTodayMs
            }.forEach { add(it.vehicleId.ifBlank { it.vehicleReg }) }
        }

        return VehicleDashboardSummary(
            totalRegistered = activeRows.size,
            currentlyInGarage = activeRows.count { it.isInGarage },
            underService = activeRows.count { it.isUnderService },
            readyForDelivery = activeRows.count { it.isReadyForDelivery },
            deliveredToday = deliveredVehicleIdsToday.size,
            newThisMonth = activeRows.count { (it.vehicle.createdAt?.toDate()?.time ?: nowMs) >= monthAgoMs },
            upcomingService = activeRows.count { it.isServiceDueSoon },
            overdueReminders = activeRows.count { it.isOverdueReminder },
            archivedCount = rows.count { it.vehicle.archived }
        )
    }

    fun buildTimeline(
        vehicle: FirestoreVehicle,
        checkIns: List<FirestoreVehicleCheckIn>,
        inspections: List<FirestoreVehicleInspection>,
        jobCards: List<FirestoreJobCard>,
        invoices: List<FirestoreGarageInvoice>,
        odometerHistory: List<FirestoreOdometerEntry>,
        reminders: List<FirestoreVehicleReminder>
    ): List<VehicleTimelineEvent> {
        val events = mutableListOf<VehicleTimelineEvent>()
        events += VehicleTimelineEvent(
            id = "reg_${vehicle.id}",
            category = "REGISTRATION",
            title = "Vehicle Registered",
            detail = "${vehicle.effectiveDisplayModel} • ${vehicle.fuelType} • ${vehicle.odometer} km",
            targetType = "VEHICLE",
            targetId = vehicle.id,
            timestampMs = vehicle.createdAt?.toDate()?.time ?: 0L,
            actorName = vehicle.createdByName
        )
        checkIns.forEach { ci ->
            events += VehicleTimelineEvent(
                id = "ci_${ci.id}",
                category = "CHECK_IN",
                title = "Check-In ${ci.checkInRef} • ${ci.parsedStatus.label}",
                detail = ci.complaint.ifBlank { ci.conditionSummary.ifBlank { "${ci.odometerReading} km" } },
                targetType = "CHECK_IN",
                targetId = ci.id,
                timestampMs = ci.arrivalAtMs.takeIf { it > 0L } ?: (ci.createdAt?.toDate()?.time ?: 0L),
                actorName = ci.assignedStaffName.ifBlank { ci.createdByName }
            )
        }
        inspections.forEach { ins ->
            events += VehicleTimelineEvent(
                id = "ins_${ins.id}",
                category = "INSPECTION",
                title = "Condition Inspection • ${ins.exteriorCondition}",
                detail = "Fuel: ${ins.parsedFuelLevel.label} • ${ins.odometerReading} km • ${ins.parsedDamageMarkers.size} marker(s)",
                targetType = "INSPECTION",
                targetId = ins.id,
                timestampMs = ins.createdAt?.toDate()?.time ?: 0L,
                actorName = ins.inspectedByName
            )
        }
        jobCards.forEach { j ->
            events += VehicleTimelineEvent(
                id = "job_${j.id}",
                category = "JOB_CARD",
                title = "Job Card • ${j.parsedStatus.label}",
                detail = j.complaint,
                targetType = "JOBCARD",
                targetId = j.id,
                timestampMs = j.updatedAt?.toDate()?.time ?: j.createdAt?.toDate()?.time ?: 0L,
                actorName = j.assignedMechanicName
            )
        }
        invoices.forEach { inv ->
            events += VehicleTimelineEvent(
                id = "inv_${inv.id}",
                category = "INVOICE",
                title = "Invoice • ${inv.parsedPaymentStatus.label}",
                detail = "Billed: ${String.format(Locale.US, "%.2f", inv.grandTotal)} • Paid: ${String.format(Locale.US, "%.2f", inv.collectedAmount)}",
                targetType = "INVOICE",
                targetId = inv.id,
                timestampMs = inv.updatedAt?.toDate()?.time ?: inv.createdAt?.toDate()?.time ?: 0L,
                actorName = ""
            )
        }
        odometerHistory.forEach { entry ->
            events += VehicleTimelineEvent(
                id = "odo_${entry.id}",
                category = "ODOMETER",
                title = if (entry.isCorrection) "Odometer Correction: ${entry.readingKm} km" else "Odometer Logged: ${entry.readingKm} km",
                detail = "Prev: ${entry.previousReadingKm} km • Delta: ${if (entry.deltaKm >= 0) "+" else ""}${entry.deltaKm} km${if (entry.note.isNotBlank()) " • ${entry.note}" else ""}",
                targetType = "ODOMETER",
                targetId = entry.id,
                timestampMs = entry.createdAt?.toDate()?.time ?: 0L,
                actorName = entry.recordedByName
            )
        }
        reminders.forEach { rem ->
            events += VehicleTimelineEvent(
                id = "rem_${rem.id}",
                category = "REMINDER",
                title = "${rem.parsedType.label}${if (rem.completed) " (Done)" else ""}",
                detail = rem.title,
                targetType = "REMINDER",
                targetId = rem.id,
                timestampMs = rem.updatedAt?.toDate()?.time ?: rem.createdAt?.toDate()?.time ?: rem.dueDateMs,
                actorName = rem.createdByName
            )
        }
        return events.sortedByDescending { it.timestampMs }
    }

    /**
     * Generates a factual, non-hallucinating summary purely from recorded Firestore data.
     */
    fun factualHistorySummary(
        vehicle: FirestoreVehicle,
        jobCards: List<FirestoreJobCard>,
        checkIns: List<FirestoreVehicleCheckIn>,
        inspections: List<FirestoreVehicleInspection>,
        reminders: List<FirestoreVehicleReminder>
    ): String {
        val openRem = reminders.count { !it.completed }
        val completedJobs = jobCards.count { it.parsedStatus == JobCardStatus.DELIVERED }
        val latestComplaint = jobCards.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }?.complaint
        return buildString {
            append("${vehicle.regNumber} (${vehicle.effectiveDisplayModel}): ")
            append("${jobCards.size} job card(s) ($completedJobs delivered), ")
            append("${checkIns.size} check-in(s), ${inspections.size} inspection(s), ")
            append("latest odometer ${vehicle.odometer} km.")
            if (!latestComplaint.isNullOrBlank()) append(" Latest complaint: \"$latestComplaint\".")
            if (openRem > 0) append(" $openRem active reminder(s) scheduled.")
        }
    }
}
