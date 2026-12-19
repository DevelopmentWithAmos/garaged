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
import kotlin.math.abs
import kotlin.math.roundToLong

enum class ServiceVehicleType(val label: String) {
    CAR("Car"),
    BIKE("Bike"),
    SCOOTER("Scooter"),
    COMMERCIAL("Commercial"),
    CUSTOM("Custom");

    companion object {
        fun safeParse(raw: String?): ServiceVehicleType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: CAR
    }
}

enum class ServiceDiscountType(val label: String) {
    FIXED("Fixed (₹)"),
    PERCENTAGE("Percentage (%)");

    companion object {
        fun safeParse(raw: String?): ServiceDiscountType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FIXED
    }
}

enum class ServiceSortOption(val label: String) {
    NAME("Name"),
    PRICE_LOW("Price ↑"),
    PRICE_HIGH("Price ↓"),
    POPULARITY("Popularity"),
    RECENT("Recently Updated")
}

enum class ServicePriceChangeType(val label: String) {
    INITIAL("Initial Price"),
    SINGLE("Manual Update"),
    BULK("Bulk Update"),
    OVERRIDE("Job Card Override");

    companion object {
        fun safeParse(raw: String?): ServicePriceChangeType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SINGLE
    }
}

data class PredefinedCategoryTemplate(
    val id: String,
    val name: String,
    val prefix: String,
    val iconKey: String,
    val description: String
)

val PREDEFINED_SERVICE_CATEGORIES: List<PredefinedCategoryTemplate> = listOf(
    PredefinedCategoryTemplate("cat_general", "General Service", "GEN", "build", "Periodic scheduled maintenance and health check."),
    PredefinedCategoryTemplate("cat_engine", "Engine Repair", "ENG", "engineering", "Diagnostics, tuning, timing, and overhaul work."),
    PredefinedCategoryTemplate("cat_oil", "Oil Change", "OIL", "oil", "Engine oil drain, filter replacement, and fluid top-up."),
    PredefinedCategoryTemplate("cat_brake", "Brake Service", "BRK", "brake", "Pads, rotors, drums, calipers, and brake bleeding."),
    PredefinedCategoryTemplate("cat_clutch", "Clutch Repair", "CLT", "settings", "Clutch plate, pressure plate, cable, and flywheel service."),
    PredefinedCategoryTemplate("cat_ac", "AC Repair", "ACR", "ac", "Gas refill, compressor, condenser, and cabin cooling checks."),
    PredefinedCategoryTemplate("cat_battery", "Battery Service", "BAT", "battery", "Load testing, jump-start, charging, and replacement."),
    PredefinedCategoryTemplate("cat_electrical", "Electrical Work", "ELC", "electrical", "Wiring, lights, alternator, starter, and sensors."),
    PredefinedCategoryTemplate("cat_alignment", "Wheel Alignment", "WHL", "wheel", "Wheel balancing, alignment, and camber adjustment."),
    PredefinedCategoryTemplate("cat_suspension", "Suspension Work", "SUS", "suspension", "Shock absorbers, struts, bushings, and steering linkage."),
    PredefinedCategoryTemplate("cat_wash", "Washing and Detailing", "WSH", "wash", "Exterior foam wash, interior vacuuming, and polishing."),
    PredefinedCategoryTemplate("cat_dent", "Denting and Painting", "DNT", "paint", "Body panel repair, primer, paint matching, and clear coat."),
    PredefinedCategoryTemplate("cat_tyre", "Tyre Services", "TYR", "tyre", "Puncture repair, tyre rotation, and mounting."),
    PredefinedCategoryTemplate("cat_bike", "Bike Services", "BIK", "bike", "Chain lubrication, tappet setting, and two-wheeler tune-up."),
    PredefinedCategoryTemplate("cat_car", "Car Services", "CAR", "car", "Comprehensive four-wheeler servicing and diagnostics."),
    PredefinedCategoryTemplate("cat_other", "Other Services", "OTH", "misc", "Custom labour jobs and miscellaneous workshop tasks.")
)

val SERVICE_ICON_KEYS = listOf(
    "build" to "Wrench",
    "engineering" to "Engine",
    "oil" to "Oil",
    "brake" to "Brakes",
    "settings" to "Mechanical",
    "ac" to "AC / Cooling",
    "battery" to "Battery",
    "electrical" to "Electrical",
    "wheel" to "Alignment",
    "suspension" to "Suspension",
    "wash" to "Wash / Detail",
    "paint" to "Paint / Body",
    "tyre" to "Tyres",
    "bike" to "Bike",
    "car" to "Car",
    "misc" to "Other"
)

@Keep
@IgnoreExtraProperties
data class FirestoreServiceCategory(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "build",
    val codePrefix: String = "SRV",
    val active: Boolean = true,
    val archived: Boolean = false,
    val predefined: Boolean = false,
    val sortOrder: Long = 0L,
    val createdBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ServiceRequiredPart(
    val partId: String = "",
    val partName: String = "",
    val sku: String = "",
    val quantity: Long = 1L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "partId" to partId,
        "partName" to partName.trim().take(100),
        "sku" to sku.trim().take(40),
        "quantity" to quantity.coerceAtLeast(1L)
    )

    companion object {
        fun fromMap(map: Map<String, Any>): ServiceRequiredPart = ServiceRequiredPart(
            partId = map["partId"] as? String ?: "",
            partName = map["partName"] as? String ?: "",
            sku = map["sku"] as? String ?: "",
            quantity = (map["quantity"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 1L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreServiceItem(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val name: String = "",
    val code: String = "",
    val normalizedCode: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val description: String = "",
    val vehicleTypes: List<String> = listOf(ServiceVehicleType.CAR.name),
    val applicableMakeModel: String = "",
    val labourCharge: Double = 0.0,
    val estimatedDurationMinutes: Long = 60L,
    val taxApplicable: Boolean = true,
    val useGarageTaxDefault: Boolean = true,
    val customTaxRatePercent: Double = 0.0,
    val checklist: List<String> = emptyList(),
    val requiredParts: List<Map<String, Any>> = emptyList(),
    val iconKey: String = "build",
    val imageLocalPath: String = "",
    val storageStatus: String = "LOCAL_ONLY",
    val active: Boolean = true,
    val archived: Boolean = false,
    val draft: Boolean = false,
    val usageCount: Long = 0L,
    val lastPriceUpdatedAtMs: Long = 0L,
    val createdBy: String = "",
    val createdByName: String = "",
    val updatedBy: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectiveNormalizedCode: String
        get() = normalizedCode.ifBlank { ServiceCodeNormalizer.normalize(code) }

    val parsedRequiredParts: List<ServiceRequiredPart>
        get() = requiredParts.map { ServiceRequiredPart.fromMap(it) }

    val isAvailableForNewJobs: Boolean
        get() = active && !archived && !draft

    fun effectiveTaxRate(garageGstEnabled: Boolean, garageGstRatePercent: Double): Double {
        if (!taxApplicable) return 0.0
        return if (useGarageTaxDefault) {
            if (garageGstEnabled) garageGstRatePercent.coerceIn(0.0, 100.0) else 0.0
        } else {
            customTaxRatePercent.coerceIn(0.0, 100.0)
        }
    }

    fun matchesVehicleType(rawType: String): Boolean {
        if (vehicleTypes.isEmpty()) return true
        val norm = rawType.trim().uppercase(Locale.US)
        if (norm.isBlank()) return true
        return vehicleTypes.any { vt ->
            val u = vt.uppercase(Locale.US)
            u == norm || u == ServiceVehicleType.CUSTOM.name
        }
    }
}

data class PackageIncludedServiceSnapshot(
    val serviceId: String = "",
    val code: String = "",
    val name: String = "",
    val categoryName: String = "",
    val labourCharge: Double = 0.0,
    val estimatedDurationMinutes: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "serviceId" to serviceId,
        "code" to code.trim().take(32),
        "name" to name.trim().take(100),
        "categoryName" to categoryName.trim().take(60),
        "labourCharge" to labourCharge.coerceAtLeast(0.0),
        "estimatedDurationMinutes" to estimatedDurationMinutes.coerceAtLeast(0L)
    )

    companion object {
        fun fromMap(map: Map<String, Any>): PackageIncludedServiceSnapshot = PackageIncludedServiceSnapshot(
            serviceId = map["serviceId"] as? String ?: "",
            code = map["code"] as? String ?: "",
            name = map["name"] as? String ?: "",
            categoryName = map["categoryName"] as? String ?: "",
            labourCharge = (map["labourCharge"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
            estimatedDurationMinutes = (map["estimatedDurationMinutes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreServicePackage(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val name: String = "",
    val code: String = "",
    val description: String = "",
    val includedServices: List<Map<String, Any>> = emptyList(),
    val individualServicesTotal: Double = 0.0,
    val discountType: String = ServiceDiscountType.FIXED.name,
    val discountValue: Double = 0.0,
    val discountAmount: Double = 0.0,
    val packagePrice: Double = 0.0,
    val estimatedDurationMinutes: Long = 0L,
    val vehicleTypes: List<String> = listOf(ServiceVehicleType.CAR.name),
    val validFromMs: Long = 0L,
    val validUntilMs: Long = 0L,
    val active: Boolean = true,
    val archived: Boolean = false,
    val usageCount: Long = 0L,
    val createdBy: String = "",
    val createdByName: String = "",
    val updatedBy: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedIncludedServices: List<PackageIncludedServiceSnapshot>
        get() = includedServices.map { PackageIncludedServiceSnapshot.fromMap(it) }

    val parsedDiscountType: ServiceDiscountType
        get() = ServiceDiscountType.safeParse(discountType)

    fun isValidNow(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!active || archived) return false
        if (validFromMs > 0L && nowMs < validFromMs) return false
        if (validUntilMs > 0L && nowMs > validUntilMs) return false
        return true
    }

    fun matchesVehicleType(rawType: String): Boolean {
        if (vehicleTypes.isEmpty()) return true
        val norm = rawType.trim().uppercase(Locale.US)
        if (norm.isBlank()) return true
        return vehicleTypes.any { it.uppercase(Locale.US) == norm || it.uppercase(Locale.US) == ServiceVehicleType.CUSTOM.name }
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreServicePriceHistory(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val serviceCode: String = "",
    val oldPrice: Double = 0.0,
    val newPrice: Double = 0.0,
    val priceDelta: Double = 0.0,
    val changePercent: Double = 0.0,
    val changeType: String = ServicePriceChangeType.SINGLE.name,
    val effectiveDateMs: Long = 0L,
    val reason: String = "",
    val changedByUid: String = "",
    val changedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * Immutable snapshot saved directly inside a Job Card document (`selectedServices`)
 * so later catalog price changes or service archival NEVER alter historical job cards.
 */
data class JobCardServiceSnapshot(
    val id: String = "jcs_${UUID.randomUUID().toString().replace("-", "").take(8)}",
    val sourceType: String = "SERVICE", // SERVICE, PACKAGE, CUSTOM
    val serviceId: String = "",
    val packageId: String = "",
    val code: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val unitPrice: Double = 0.0,
    val originalCatalogPrice: Double = 0.0,
    val quantity: Double = 1.0,
    val priceOverridden: Boolean = false,
    val overrideReason: String = "",
    val estimatedDurationMinutes: Long = 0L,
    val taxApplicable: Boolean = true,
    val taxRatePercent: Double = 0.0,
    val checklistSnapshot: List<String> = emptyList(),
    val addedByUid: String = "",
    val addedByName: String = "",
    val addedAtMs: Long = System.currentTimeMillis()
) {
    val lineTotal: Double
        get() = roundServiceMoney(unitPrice.coerceAtLeast(0.0) * quantity.coerceAtLeast(0.0))

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "sourceType" to sourceType,
        "serviceId" to serviceId,
        "packageId" to packageId,
        "code" to code.trim().take(32),
        "name" to name.trim().take(120),
        "description" to description.trim().take(300),
        "categoryId" to categoryId,
        "categoryName" to categoryName.trim().take(60),
        "unitPrice" to unitPrice.coerceAtLeast(0.0),
        "originalCatalogPrice" to originalCatalogPrice.coerceAtLeast(0.0),
        "quantity" to quantity.coerceAtLeast(0.0),
        "priceOverridden" to priceOverridden,
        "overrideReason" to overrideReason.trim().take(200),
        "estimatedDurationMinutes" to estimatedDurationMinutes.coerceAtLeast(0L),
        "taxApplicable" to taxApplicable,
        "taxRatePercent" to taxRatePercent.coerceIn(0.0, 100.0),
        "checklistSnapshot" to checklistSnapshot.take(20),
        "addedByUid" to addedByUid,
        "addedByName" to addedByName.trim().take(80),
        "addedAtMs" to addedAtMs
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any>): JobCardServiceSnapshot = JobCardServiceSnapshot(
            id = map["id"] as? String ?: "",
            sourceType = map["sourceType"] as? String ?: "SERVICE",
            serviceId = map["serviceId"] as? String ?: "",
            packageId = map["packageId"] as? String ?: "",
            code = map["code"] as? String ?: "",
            name = map["name"] as? String ?: "",
            description = map["description"] as? String ?: "",
            categoryId = map["categoryId"] as? String ?: "",
            categoryName = map["categoryName"] as? String ?: "",
            unitPrice = (map["unitPrice"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
            originalCatalogPrice = (map["originalCatalogPrice"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
            quantity = (map["quantity"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 1.0,
            priceOverridden = map["priceOverridden"] as? Boolean ?: false,
            overrideReason = map["overrideReason"] as? String ?: "",
            estimatedDurationMinutes = (map["estimatedDurationMinutes"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            taxApplicable = map["taxApplicable"] as? Boolean ?: true,
            taxRatePercent = (map["taxRatePercent"] as? Number)?.toDouble()?.coerceIn(0.0, 100.0) ?: 0.0,
            checklistSnapshot = (map["checklistSnapshot"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            addedByUid = map["addedByUid"] as? String ?: "",
            addedByName = map["addedByName"] as? String ?: "",
            addedAtMs = (map["addedAtMs"] as? Number)?.toLong() ?: 0L
        )
    }
}

private fun roundServiceMoney(value: Double): Double = (value * 100.0).roundToLong() / 100.0

object ServiceCodeNormalizer {
    fun normalize(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9_-]"), "").take(30)

    fun docIdKey(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "_").trim('_').ifBlank { "SRV" }.take(64)

    fun suggestCode(
        categoryPrefix: String,
        serviceName: String,
        existingCodes: Collection<String>
    ): String {
        val base = categoryPrefix.ifBlank {
            serviceName.uppercase(Locale.US).replace(Regex("[^A-Z]"), "").take(3)
        }.uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "").take(4).ifBlank { "SRV" }
        val normalizedSet = existingCodes.map { normalize(it) }.toSet()
        for (i in 1..999) {
            val candidate = String.format(Locale.US, "%s-%03d", base, i)
            if (normalize(candidate) !in normalizedSet) return candidate
        }
        return "$base-${UUID.randomUUID().toString().take(4).uppercase(Locale.US)}"
    }
}

object ServiceDuplicateDetector {
    private fun normalizeName(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")

    fun findDuplicateByCode(
        code: String,
        existing: List<FirestoreServiceItem>,
        excludeId: String = ""
    ): FirestoreServiceItem? {
        val norm = ServiceCodeNormalizer.normalize(code)
        if (norm.isBlank()) return null
        return existing.firstOrNull { it.id != excludeId && it.effectiveNormalizedCode == norm }
    }

    fun findDuplicateByName(
        name: String,
        categoryId: String,
        existing: List<FirestoreServiceItem>,
        excludeId: String = ""
    ): FirestoreServiceItem? {
        val norm = normalizeName(name)
        if (norm.isBlank()) return null
        return existing.firstOrNull {
            it.id != excludeId && !it.archived &&
                normalizeName(it.name) == norm &&
                (categoryId.isBlank() || it.categoryId == categoryId)
        }
    }
}

data class PackagePriceBreakdown(
    val individualTotal: Double,
    val discountAmount: Double,
    val finalPrice: Double,
    val totalDurationMinutes: Long,
    val savingsPercent: Double,
    val validationError: String? = null
)

object ServicePackageCalculator {
    fun calculate(
        selectedServices: List<PackageIncludedServiceSnapshot>,
        discountType: ServiceDiscountType,
        discountValue: Double
    ): PackagePriceBreakdown {
        val individualTotal = roundServiceMoney(selectedServices.sumOf { it.labourCharge.coerceAtLeast(0.0) })
        val totalDuration = selectedServices.sumOf { it.estimatedDurationMinutes.coerceAtLeast(0L) }

        if (selectedServices.isEmpty()) {
            return PackagePriceBreakdown(0.0, 0.0, 0.0, 0L, 0.0, "Select at least one service.")
        }
        if (discountValue < 0.0) {
            return PackagePriceBreakdown(individualTotal, 0.0, individualTotal, totalDuration, 0.0, "Discount cannot be negative.")
        }
        if (discountType == ServiceDiscountType.PERCENTAGE && discountValue > 100.0) {
            return PackagePriceBreakdown(individualTotal, 0.0, individualTotal, totalDuration, 0.0, "Percentage discount must be between 0 and 100.")
        }
        if (discountType == ServiceDiscountType.FIXED && discountValue > individualTotal) {
            return PackagePriceBreakdown(individualTotal, individualTotal, 0.0, totalDuration, 100.0, "Discount cannot exceed individual services total.")
        }

        val computedDiscount = when (discountType) {
            ServiceDiscountType.FIXED -> roundServiceMoney(discountValue)
            ServiceDiscountType.PERCENTAGE -> roundServiceMoney(individualTotal * (discountValue / 100.0))
        }.coerceIn(0.0, individualTotal)

        val finalPrice = roundServiceMoney((individualTotal - computedDiscount).coerceAtLeast(0.0))
        val savingsPct = if (individualTotal > 0.0) roundServiceMoney((computedDiscount / individualTotal) * 100.0) else 0.0
        return PackagePriceBreakdown(
            individualTotal = individualTotal,
            discountAmount = computedDiscount,
            finalPrice = finalPrice,
            totalDurationMinutes = totalDuration,
            savingsPercent = savingsPct,
            validationError = null
        )
    }

    fun calculateBulkNewPrice(currentPrice: Double, mode: String, amount: Double): Double {
        val safeBase = currentPrice.coerceAtLeast(0.0)
        val raw = when (mode) {
            "PERCENT_INCREASE" -> safeBase * (1.0 + amount / 100.0)
            "PERCENT_DECREASE" -> safeBase * (1.0 - amount / 100.0)
            "FIXED_INCREASE" -> safeBase + amount
            "FIXED_DECREASE" -> safeBase - amount
            "SET_FIXED" -> amount
            else -> safeBase
        }
        return roundServiceMoney(raw.coerceAtLeast(0.0))
    }
}

data class ServiceUsageStat(
    val id: String,
    val name: String,
    val code: String,
    val categoryName: String,
    val selectionCount: Int,
    val revenue: Double
)

data class CategoryRevenueStat(
    val categoryName: String,
    val serviceCount: Int,
    val selectionCount: Int,
    val revenue: Double
)

data class MonthlyServiceTrend(
    val monthLabel: String,
    val serviceSelections: Int,
    val labourRevenue: Double
)

data class ServiceDashboardMetrics(
    val totalActiveServices: Int,
    val totalInactiveServices: Int,
    val totalArchivedServices: Int,
    val totalDraftServices: Int,
    val averageLabourCharge: Double,
    val activeCategoryCount: Int,
    val activePackageCount: Int,
    val recentlyAddedCount: Int,
    val recentlyUpdatedPriceCount: Int,
    val mostPopularServices: List<ServiceUsageStat>,
    val categoryCounts: List<Pair<String, Int>>,
    val revenueByService: List<ServiceUsageStat>,
    val revenueByCategory: List<CategoryRevenueStat>,
    val popularPackages: List<ServiceUsageStat>,
    val monthlyTrends: List<MonthlyServiceTrend>,
    val averageCompletionMinutes: Long,
    val hasServiceHistory: Boolean
)

object ServiceAnalyticsCalculator {

    fun formatDurationMinutes(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        val h = safe / 60L
        val m = safe % 60L
        return when {
            h > 0L && m > 0L -> "${h}h ${m}m"
            h > 0L -> "${h}h"
            else -> "${m}m"
        }
    }

    fun isCategoryReferenced(
        categoryId: String,
        categoryName: String,
        services: List<FirestoreServiceItem>,
        jobCards: List<FirestoreJobCard>
    ): Boolean {
        if (services.any { it.categoryId == categoryId }) return true
        return jobCards.any { jc ->
            jc.parsedSelectedServices.any {
                (categoryId.isNotBlank() && it.categoryId == categoryId) ||
                    (categoryName.isNotBlank() && it.categoryName.equals(categoryName, ignoreCase = true))
            }
        }
    }

    fun isServiceReferenced(serviceId: String, jobCards: List<FirestoreJobCard>): Boolean =
        jobCards.any { jc -> jc.parsedSelectedServices.any { it.serviceId == serviceId } }

    fun compute(
        services: List<FirestoreServiceItem>,
        categories: List<FirestoreServiceCategory>,
        packages: List<FirestoreServicePackage>,
        jobCards: List<FirestoreJobCard>,
        nowMs: Long = System.currentTimeMillis()
    ): ServiceDashboardMetrics {
        val thirtyDaysAgo = nowMs - TimeUnit.DAYS.toMillis(30)
        val activeServices = services.filter { it.active && !it.archived && !it.draft }
        val inactiveServices = services.filter { !it.active && !it.archived && !it.draft }
        val archivedServices = services.filter { it.archived }
        val draftServices = services.filter { it.draft && !it.archived }

        val avgLabour = if (activeServices.isNotEmpty()) {
            roundServiceMoney(activeServices.map { it.labourCharge }.average())
        } else 0.0

        val recentlyAdded = services.count {
            val ts = it.createdAt?.toDate()?.time ?: 0L
            ts >= thirtyDaysAgo
        }
        val recentlyUpdatedPrices = services.count { it.lastPriceUpdatedAtMs >= thirtyDaysAgo }

        val catNameById = categories.associateBy({ it.id }, { it.name })
        val categoryCounts = activeServices
            .groupingBy { it.categoryName.ifBlank { catNameById[it.categoryId] ?: "Other Services" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        // Real analytics strictly from actual Job Card snapshots (zero fake data)
        val serviceStatsMap = linkedMapOf<String, ServiceUsageStat>()
        val categoryStatsMap = linkedMapOf<String, CategoryRevenueStat>()
        val packageStatsMap = linkedMapOf<String, ServiceUsageStat>()
        val monthMap = linkedMapOf<String, Pair<Int, Double>>()
        val monthFmt = java.text.SimpleDateFormat("MMM yyyy", Locale.US)

        var totalSnapshots = 0
        var completionDurationSumMs = 0L
        var completionCount = 0

        jobCards.forEach { jc ->
            val jobDateMs = jc.createdAt?.toDate()?.time ?: 0L
            if (jc.parsedStatus == JobCardStatus.DELIVERED && jc.accumulatedWorkDurationMs > 0L) {
                completionDurationSumMs += jc.accumulatedWorkDurationMs
                completionCount += 1
            }

            jc.parsedSelectedServices.forEach { snap ->
                totalSnapshots += 1
                val rev = snap.lineTotal
                val catName = snap.categoryName.ifBlank { "Other Services" }
                if (snap.sourceType == "PACKAGE") {
                    val key = snap.packageId.ifBlank { snap.code.ifBlank { snap.name } }
                    val prev = packageStatsMap[key]
                    packageStatsMap[key] = ServiceUsageStat(
                        id = key,
                        name = snap.name,
                        code = snap.code,
                        categoryName = "Package",
                        selectionCount = (prev?.selectionCount ?: 0) + 1,
                        revenue = roundServiceMoney((prev?.revenue ?: 0.0) + rev)
                    )
                } else {
                    val key = snap.serviceId.ifBlank { snap.code.ifBlank { snap.name } }
                    val prev = serviceStatsMap[key]
                    serviceStatsMap[key] = ServiceUsageStat(
                        id = key,
                        name = snap.name,
                        code = snap.code,
                        categoryName = catName,
                        selectionCount = (prev?.selectionCount ?: 0) + 1,
                        revenue = roundServiceMoney((prev?.revenue ?: 0.0) + rev)
                    )
                }

                val cPrev = categoryStatsMap[catName]
                categoryStatsMap[catName] = CategoryRevenueStat(
                    categoryName = catName,
                    serviceCount = services.count { it.categoryName.equals(catName, ignoreCase = true) && !it.archived },
                    selectionCount = (cPrev?.selectionCount ?: 0) + 1,
                    revenue = roundServiceMoney((cPrev?.revenue ?: 0.0) + rev)
                )

                val mKey = if (jobDateMs > 0L) monthFmt.format(java.util.Date(jobDateMs)) else monthFmt.format(java.util.Date(nowMs))
                val mPrev = monthMap[mKey] ?: (0 to 0.0)
                monthMap[mKey] = (mPrev.first + 1) to roundServiceMoney(mPrev.second + rev)
            }
        }

        val popularFromSnapshots = serviceStatsMap.values.sortedWith(compareByDescending<ServiceUsageStat> { it.selectionCount }.thenByDescending { it.revenue })
        val revenueByService = serviceStatsMap.values.sortedByDescending { it.revenue }
        val popularPackages = packageStatsMap.values.sortedWith(compareByDescending<ServiceUsageStat> { it.selectionCount }.thenByDescending { it.revenue })
        val revenueByCategory = categoryStatsMap.values.sortedByDescending { it.revenue }
        val monthlyTrends = monthMap.entries.map { (k, v) -> MonthlyServiceTrend(k, v.first, v.second) }.takeLast(6)

        val avgCompletionMinutes = if (completionCount > 0) {
            (completionDurationSumMs / completionCount) / 60_000L
        } else 0L

        return ServiceDashboardMetrics(
            totalActiveServices = activeServices.size,
            totalInactiveServices = inactiveServices.size,
            totalArchivedServices = archivedServices.size,
            totalDraftServices = draftServices.size,
            averageLabourCharge = avgLabour,
            activeCategoryCount = categories.count { it.active && !it.archived },
            activePackageCount = packages.count { it.active && !it.archived },
            recentlyAddedCount = recentlyAdded,
            recentlyUpdatedPriceCount = recentlyUpdatedPrices,
            mostPopularServices = popularFromSnapshots,
            categoryCounts = categoryCounts,
            revenueByService = revenueByService,
            revenueByCategory = revenueByCategory,
            popularPackages = popularPackages,
            monthlyTrends = monthlyTrends,
            averageCompletionMinutes = avgCompletionMinutes,
            hasServiceHistory = totalSnapshots > 0
        )
    }

    fun filterAndSortServices(
        services: List<FirestoreServiceItem>,
        query: String,
        categoryId: String,
        statusFilter: String, // ALL, ACTIVE, INACTIVE, DRAFT, ARCHIVED
        sortOption: ServiceSortOption
    ): List<FirestoreServiceItem> {
        val q = query.trim().lowercase(Locale.US)
        val filtered = services.filter { srv ->
            val matchesStatus = when (statusFilter) {
                "ACTIVE" -> srv.active && !srv.archived && !srv.draft
                "INACTIVE" -> !srv.active && !srv.archived && !srv.draft
                "DRAFT" -> srv.draft && !srv.archived
                "ARCHIVED" -> srv.archived
                else -> !srv.archived
            }
            val matchesCategory = categoryId.isBlank() || srv.categoryId == categoryId
            val matchesQuery = q.isBlank() ||
                srv.name.lowercase(Locale.US).contains(q) ||
                srv.code.lowercase(Locale.US).contains(q) ||
                srv.description.lowercase(Locale.US).contains(q) ||
                srv.categoryName.lowercase(Locale.US).contains(q) ||
                srv.applicableMakeModel.lowercase(Locale.US).contains(q)
            matchesStatus && matchesCategory && matchesQuery
        }
        return when (sortOption) {
            ServiceSortOption.NAME -> filtered.sortedBy { it.name.lowercase(Locale.US) }
            ServiceSortOption.PRICE_LOW -> filtered.sortedBy { it.labourCharge }
            ServiceSortOption.PRICE_HIGH -> filtered.sortedByDescending { it.labourCharge }
            ServiceSortOption.POPULARITY -> filtered.sortedWith(compareByDescending<FirestoreServiceItem> { it.usageCount }.thenBy { it.name })
            ServiceSortOption.RECENT -> filtered.sortedByDescending { maxOf(it.lastPriceUpdatedAtMs, it.updatedAt?.toDate()?.time ?: 0L) }
        }
    }
}
