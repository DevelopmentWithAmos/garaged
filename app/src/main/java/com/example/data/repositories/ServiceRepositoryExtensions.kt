package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreServiceCategory
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.FirestoreServicePriceHistory
import com.example.data.models.JobCardServiceSnapshot
import com.example.data.models.PREDEFINED_SERVICE_CATEGORIES
import com.example.data.models.PackageIncludedServiceSnapshot
import com.example.data.models.ServiceCodeNormalizer
import com.example.data.models.ServiceDiscountType
import com.example.data.models.ServicePackageCalculator
import com.example.data.models.ServicePriceChangeType
import com.example.data.models.ServiceRequiredPart
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

private fun roundMoney2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

fun OwnerFirebaseRepository.observeServiceCategories(garageId: String): Flow<List<FirestoreServiceCategory>> =
    observeList(
        "garages/$garageId/serviceCategories",
        gRef(garageId).collection("serviceCategories")
    ) { snap ->
        snap.toObjects(FirestoreServiceCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<FirestoreServiceCategory> { it.archived }.thenBy { it.sortOrder }.thenBy { it.name.lowercase() })
    }

fun OwnerFirebaseRepository.observeServices(garageId: String): Flow<List<FirestoreServiceItem>> =
    observeList(
        "garages/$garageId/services",
        gRef(garageId).collection("services")
    ) { snap ->
        snap.toObjects(FirestoreServiceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<FirestoreServiceItem> { it.archived }.thenBy { it.name.lowercase() })
    }

fun OwnerFirebaseRepository.observeServicePackages(garageId: String): Flow<List<FirestoreServicePackage>> =
    observeList(
        "garages/$garageId/servicePackages",
        gRef(garageId).collection("servicePackages")
    ) { snap ->
        snap.toObjects(FirestoreServicePackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<FirestoreServicePackage> { it.archived }.thenBy { it.name.lowercase() })
    }

fun OwnerFirebaseRepository.observeServicePriceHistory(garageId: String): Flow<List<FirestoreServicePriceHistory>> =
    observeList(
        "garages/$garageId/servicePriceHistory",
        gRef(garageId).collection("servicePriceHistory")
    ) { snap ->
        snap.toObjects(FirestoreServicePriceHistory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

suspend fun OwnerFirebaseRepository.seedPredefinedServiceCategories(
    garageId: String,
    existingCategories: List<FirestoreServiceCategory>
): Result<Int> {
    val existingIds = existingCategories.map { it.id }.toSet()
    val toCreate = PREDEFINED_SERVICE_CATEGORIES.filterNot { it.id in existingIds }
    if (toCreate.isEmpty()) return Result.success(0)

    val res = writeAuditAndCommit(
        garageId = garageId,
        action = "SERVICE_CATEGORIES_SEEDED",
        targetType = "SERVICE_CATEGORY",
        targetId = garageId,
        summary = "Initialized ${toCreate.size} standard service categories"
    ) { batch, uid ->
        toCreate.forEachIndexed { idx, tpl ->
            val ref = gRef(garageId).collection("serviceCategories").document(tpl.id)
            batch.set(
                ref,
                mapOf(
                    "garageId" to garageId,
                    "name" to tpl.name,
                    "description" to tpl.description,
                    "iconKey" to tpl.iconKey,
                    "codePrefix" to tpl.prefix,
                    "active" to true,
                    "archived" to false,
                    "predefined" to true,
                    "sortOrder" to (existingCategories.size + idx).toLong(),
                    "createdBy" to uid,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }
    return res.map { toCreate.size }
}

suspend fun OwnerFirebaseRepository.saveServiceCategory(
    garageId: String,
    existing: FirestoreServiceCategory?,
    name: String,
    description: String,
    iconKey: String,
    codePrefix: String,
    active: Boolean
): Result<String> {
    val cleanName = name.trim().take(60)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Category name must be at least 2 characters."))
    val ref = if (existing == null) gRef(garageId).collection("serviceCategories").document()
    else gRef(garageId).collection("serviceCategories").document(existing.id)

    val res = writeAuditAndCommit(
        garageId = garageId,
        action = if (existing == null) "SERVICE_CATEGORY_CREATED" else "SERVICE_CATEGORY_UPDATED",
        targetType = "SERVICE_CATEGORY",
        targetId = ref.id,
        summary = "${if (existing == null) "Created" else "Updated"} category '$cleanName'"
    ) { batch, uid ->
        val payload = mutableMapOf<String, Any>(
            "garageId" to garageId,
            "name" to cleanName,
            "description" to description.trim().take(240),
            "iconKey" to iconKey.ifBlank { "build" },
            "codePrefix" to codePrefix.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(4).ifBlank { "SRV" },
            "active" to active,
            "archived" to (existing?.archived ?: false),
            "predefined" to (existing?.predefined ?: false),
            "sortOrder" to (existing?.sortOrder ?: 100L),
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existing == null) {
            payload["createdBy"] = uid
            payload["createdAt"] = FieldValue.serverTimestamp()
            batch.set(ref, payload)
        } else {
            batch.update(ref, payload)
        }
    }
    return res.map { ref.id }
}

suspend fun OwnerFirebaseRepository.setServiceCategoryArchived(
    garageId: String,
    category: FirestoreServiceCategory,
    archived: Boolean
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = if (archived) "SERVICE_CATEGORY_ARCHIVED" else "SERVICE_CATEGORY_RESTORED",
    targetType = "SERVICE_CATEGORY",
    targetId = category.id,
    summary = "${if (archived) "Archived" else "Restored"} category '${category.name}'"
) { batch, uid ->
    batch.update(
        gRef(garageId).collection("serviceCategories").document(category.id),
        mapOf(
            "archived" to archived,
            "active" to !archived,
            "updatedBy" to uid,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

suspend fun OwnerFirebaseRepository.deleteUnusedServiceCategory(
    garageId: String,
    category: FirestoreServiceCategory
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "SERVICE_CATEGORY_DELETED",
    targetType = "SERVICE_CATEGORY",
    targetId = category.id,
    summary = "Deleted unused category '${category.name}'"
) { batch, _ ->
    batch.delete(gRef(garageId).collection("serviceCategories").document(category.id))
}

/**
 * Atomically saves a Service item while reserving its unique garage-scoped service code
 * in `garages/{garageId}/serviceCodeIndex/{codeKey}` inside a Firestore transaction.
 */
suspend fun OwnerFirebaseRepository.saveServiceItem(
    garageId: String,
    existing: FirestoreServiceItem?,
    name: String,
    code: String,
    categoryId: String,
    categoryName: String,
    description: String,
    vehicleTypes: List<String>,
    applicableMakeModel: String,
    labourCharge: Double,
    estimatedDurationMinutes: Long,
    taxApplicable: Boolean,
    useGarageTaxDefault: Boolean,
    customTaxRatePercent: Double,
    checklist: List<String>,
    requiredParts: List<ServiceRequiredPart>,
    iconKey: String,
    imageLocalPath: String,
    active: Boolean,
    draft: Boolean,
    actorName: String
): Result<String> {
    val cleanName = name.trim().take(100)
    val cleanCode = ServiceCodeNormalizer.normalize(code)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Service name must be at least 2 characters."))
    if (cleanCode.length < 2) return Result.failure(IllegalArgumentException("Service code must be at least 2 characters."))
    if (labourCharge < 0.0) return Result.failure(IllegalArgumentException("Labour charge cannot be negative."))
    if (estimatedDurationMinutes < 0L) return Result.failure(IllegalArgumentException("Duration cannot be negative."))

    return try {
        val uid = requireUserId()
        val garageRef = gRef(garageId)
        val serviceRef = if (existing == null) garageRef.collection("services").document()
        else garageRef.collection("services").document(existing.id)
        val newCodeKey = ServiceCodeNormalizer.docIdKey(cleanCode)
        val oldCodeKey = existing?.let { ServiceCodeNormalizer.docIdKey(it.code) }
        val newIndexRef = garageRef.collection("serviceCodeIndex").document(newCodeKey)
        val oldIndexRef = if (!oldCodeKey.isNullOrBlank() && oldCodeKey != newCodeKey) {
            garageRef.collection("serviceCodeIndex").document(oldCodeKey)
        } else null

        val nowMs = System.currentTimeMillis()
        val safeLabour = roundMoney2(labourCharge)
        val priceChanged = existing != null && kotlin.math.abs(existing.labourCharge - safeLabour) >= 0.009

        db.runTransaction { tx ->
            val idxSnap = tx.get(newIndexRef)
            if (idxSnap.exists()) {
                val ownerServiceId = idxSnap.getString("serviceId").orEmpty()
                if (ownerServiceId.isNotBlank() && ownerServiceId != serviceRef.id) {
                    throw IllegalStateException("Service code '$cleanCode' is already in use in this garage.")
                }
            }

            if (!idxSnap.exists()) {
                tx.set(
                    newIndexRef,
                    mapOf(
                        "serviceId" to serviceRef.id,
                        "code" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            oldIndexRef?.let { tx.delete(it) }

            val data = mutableMapOf<String, Any>(
                "garageId" to garageId,
                "name" to cleanName,
                "code" to cleanCode,
                "normalizedCode" to cleanCode,
                "categoryId" to categoryId,
                "categoryName" to categoryName.trim().take(60),
                "description" to description.trim().take(600),
                "vehicleTypes" to vehicleTypes.ifEmpty { listOf("CAR") },
                "applicableMakeModel" to applicableMakeModel.trim().take(120),
                "labourCharge" to safeLabour,
                "estimatedDurationMinutes" to estimatedDurationMinutes.coerceAtLeast(0L),
                "taxApplicable" to taxApplicable,
                "useGarageTaxDefault" to useGarageTaxDefault,
                "customTaxRatePercent" to customTaxRatePercent.coerceIn(0.0, 100.0),
                "checklist" to checklist.map { it.trim().take(140) }.filter { it.isNotBlank() }.distinct(),
                "requiredParts" to requiredParts.map { it.toMap() },
                "iconKey" to iconKey.ifBlank { "build" },
                "imageLocalPath" to imageLocalPath,
                "storageStatus" to if (imageLocalPath.isNotBlank()) "LOCAL_ONLY" else "",
                "active" to (active && !draft),
                "archived" to (existing?.archived ?: false),
                "draft" to draft,
                "updatedBy" to uid,
                "updatedByName" to actorName.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing == null) {
                data["usageCount"] = 0L
                data["lastPriceUpdatedAtMs"] = nowMs
                data["createdBy"] = uid
                data["createdByName"] = actorName.trim().take(80)
                data["createdAt"] = FieldValue.serverTimestamp()
                tx.set(serviceRef, data)
                tx.set(
                    garageRef.collection("servicePriceHistory").document(),
                    priceHistoryMap(
                        garageId, serviceRef.id, cleanName, cleanCode,
                        0.0, safeLabour, ServicePriceChangeType.INITIAL, nowMs,
                        if (draft) "Initial draft price" else "Initial catalog price", uid, actorName
                    )
                )
            } else {
                if (priceChanged) data["lastPriceUpdatedAtMs"] = nowMs
                tx.update(serviceRef, data)
                if (priceChanged) {
                    tx.set(
                        garageRef.collection("servicePriceHistory").document(),
                        priceHistoryMap(
                            garageId, serviceRef.id, cleanName, cleanCode,
                            existing.labourCharge, safeLabour, ServicePriceChangeType.SINGLE, nowMs,
                            "Updated during service edit", uid, actorName
                        )
                    )
                }
            }

            tx.set(
                db.collection("auditLogs").document(),
                mapOf(
                    "actorUid" to uid,
                    "garageId" to garageId,
                    "action" to if (existing == null) "SERVICE_CREATED" else "SERVICE_UPDATED",
                    "targetType" to "SERVICE",
                    "targetId" to serviceRef.id,
                    "summary" to "${if (existing == null) "Created" else "Updated"} service '$cleanName' ($cleanCode) ₹$safeLabour",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            serviceRef.id
        }.await().let { Result.success(it) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e !is IllegalStateException) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId/services")
        }
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.setServiceArchived(
    garageId: String,
    service: FirestoreServiceItem,
    archived: Boolean,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = if (archived) "SERVICE_ARCHIVED" else "SERVICE_RESTORED",
    targetType = "SERVICE",
    targetId = service.id,
    summary = "${if (archived) "Archived" else "Restored"} service '${service.name}' (${service.code})"
) { batch, uid ->
    batch.update(
        gRef(garageId).collection("services").document(service.id),
        mapOf(
            "archived" to archived,
            "active" to !archived,
            "updatedBy" to uid,
            "updatedByName" to actorName.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

suspend fun OwnerFirebaseRepository.updateServicePrice(
    garageId: String,
    service: FirestoreServiceItem,
    newPrice: Double,
    effectiveDateMs: Long,
    reason: String,
    actorName: String
): Result<Unit> {
    if (newPrice < 0.0) return Result.failure(IllegalArgumentException("Price cannot be negative."))
    val safeNew = roundMoney2(newPrice)
    return writeAuditAndCommit(
        garageId = garageId,
        action = "SERVICE_PRICE_UPDATED",
        targetType = "SERVICE",
        targetId = service.id,
        summary = "Updated '${service.name}' (${service.code}) price: ₹${service.labourCharge} -> ₹$safeNew"
    ) { batch, uid ->
        val effMs = if (effectiveDateMs > 0L) effectiveDateMs else System.currentTimeMillis()
        batch.update(
            gRef(garageId).collection("services").document(service.id),
            mapOf(
                "labourCharge" to safeNew,
                "lastPriceUpdatedAtMs" to effMs,
                "updatedBy" to uid,
                "updatedByName" to actorName.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            gRef(garageId).collection("servicePriceHistory").document(),
            priceHistoryMap(
                garageId, service.id, service.name, service.code,
                service.labourCharge, safeNew, ServicePriceChangeType.SINGLE, effMs,
                reason.ifBlank { "Manual price update" }, uid, actorName
            )
        )
    }
}

suspend fun OwnerFirebaseRepository.bulkUpdateServicePrices(
    garageId: String,
    targets: List<FirestoreServiceItem>,
    mode: String,
    amount: Double,
    effectiveDateMs: Long,
    reason: String,
    actorName: String
): Result<Int> {
    if (targets.isEmpty()) return Result.failure(IllegalArgumentException("Select at least one service."))
    if (amount < 0.0) return Result.failure(IllegalArgumentException("Adjustment value cannot be negative."))
    val effMs = if (effectiveDateMs > 0L) effectiveDateMs else System.currentTimeMillis()
    val res = writeAuditAndCommit(
        garageId = garageId,
        action = "SERVICE_PRICE_BULK_UPDATED",
        targetType = "SERVICE",
        targetId = garageId,
        summary = "Bulk updated prices for ${targets.size} service(s) ($mode $amount)"
    ) { batch, uid ->
        targets.forEach { srv ->
            val newPrice = ServicePackageCalculator.calculateBulkNewPrice(srv.labourCharge, mode, amount)
            batch.update(
                gRef(garageId).collection("services").document(srv.id),
                mapOf(
                    "labourCharge" to newPrice,
                    "lastPriceUpdatedAtMs" to effMs,
                    "updatedBy" to uid,
                    "updatedByName" to actorName.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                gRef(garageId).collection("servicePriceHistory").document(),
                priceHistoryMap(
                    garageId, srv.id, srv.name, srv.code,
                    srv.labourCharge, newPrice, ServicePriceChangeType.BULK, effMs,
                    reason.ifBlank { "Bulk update ($mode $amount)" }, uid, actorName
                )
            )
        }
    }
    return res.map { targets.size }
}

suspend fun OwnerFirebaseRepository.saveServicePackage(
    garageId: String,
    existing: FirestoreServicePackage?,
    name: String,
    code: String,
    description: String,
    includedServices: List<PackageIncludedServiceSnapshot>,
    discountType: ServiceDiscountType,
    discountValue: Double,
    vehicleTypes: List<String>,
    validFromMs: Long,
    validUntilMs: Long,
    active: Boolean,
    actorName: String
): Result<String> {
    val cleanName = name.trim().take(100)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Package name must be at least 2 characters."))
    val breakdown = ServicePackageCalculator.calculate(includedServices, discountType, discountValue)
    if (breakdown.validationError != null) return Result.failure(IllegalArgumentException(breakdown.validationError))

    val ref = if (existing == null) gRef(garageId).collection("servicePackages").document()
    else gRef(garageId).collection("servicePackages").document(existing.id)
    val cleanCode = ServiceCodeNormalizer.normalize(code.ifBlank { "PKG-${cleanName.take(3)}" })

    val res = writeAuditAndCommit(
        garageId = garageId,
        action = if (existing == null) "SERVICE_PACKAGE_CREATED" else "SERVICE_PACKAGE_UPDATED",
        targetType = "SERVICE_PACKAGE",
        targetId = ref.id,
        summary = "${if (existing == null) "Created" else "Updated"} package '$cleanName' ₹${breakdown.finalPrice}"
    ) { batch, uid ->
        val payload = mutableMapOf<String, Any>(
            "garageId" to garageId,
            "name" to cleanName,
            "code" to cleanCode,
            "description" to description.trim().take(500),
            "includedServices" to includedServices.map { it.toMap() },
            "individualServicesTotal" to breakdown.individualTotal,
            "discountType" to discountType.name,
            "discountValue" to discountValue.coerceAtLeast(0.0),
            "discountAmount" to breakdown.discountAmount,
            "packagePrice" to breakdown.finalPrice,
            "estimatedDurationMinutes" to breakdown.totalDurationMinutes,
            "vehicleTypes" to vehicleTypes.ifEmpty { listOf("CAR") },
            "validFromMs" to validFromMs.coerceAtLeast(0L),
            "validUntilMs" to validUntilMs.coerceAtLeast(0L),
            "active" to active,
            "archived" to (existing?.archived ?: false),
            "updatedBy" to uid,
            "updatedByName" to actorName.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existing == null) {
            payload["usageCount"] = 0L
            payload["createdBy"] = uid
            payload["createdByName"] = actorName.trim().take(80)
            payload["createdAt"] = FieldValue.serverTimestamp()
            batch.set(ref, payload)
        } else {
            batch.update(ref, payload)
        }
    }
    return res.map { ref.id }
}

suspend fun OwnerFirebaseRepository.setServicePackageArchived(
    garageId: String,
    pkg: FirestoreServicePackage,
    archived: Boolean,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = if (archived) "SERVICE_PACKAGE_ARCHIVED" else "SERVICE_PACKAGE_RESTORED",
    targetType = "SERVICE_PACKAGE",
    targetId = pkg.id,
    summary = "${if (archived) "Archived" else "Restored"} package '${pkg.name}'"
) { batch, uid ->
    batch.update(
        gRef(garageId).collection("servicePackages").document(pkg.id),
        mapOf(
            "archived" to archived,
            "active" to !archived,
            "updatedBy" to uid,
            "updatedByName" to actorName.trim().take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}

/**
 * Persists immutable service/package snapshots directly on the Job Card document
 * and atomically increments `usageCount` on newly added catalog entries.
 * Never mutates older job cards or invoices when catalog prices change later.
 */
suspend fun OwnerFirebaseRepository.updateJobCardServices(
    garageId: String,
    job: FirestoreJobCard,
    newSnapshots: List<JobCardServiceSnapshot>,
    newlyAddedServiceIds: List<String>,
    newlyAddedPackageIds: List<String>,
    actorName: String
): Result<Unit> = writeAuditAndCommit(
    garageId = garageId,
    action = "JOBCARD_SERVICES_UPDATED",
    targetType = "JOBCARD",
    targetId = job.id,
    summary = "Updated ${newSnapshots.size} service snapshot(s) on ${job.effectiveJobCardNumber}"
) { batch, _ ->
    val labourTotal = roundMoney2(newSnapshots.sumOf { it.lineTotal })
    val estTotal = roundMoney2(maxOf(job.estimatedTotal, labourTotal + job.partsAmount))
    batch.update(
        gRef(garageId).collection("jobCards").document(job.id),
        mapOf(
            "selectedServices" to newSnapshots.map { it.toMap() },
            "labourAmount" to labourTotal,
            "estimatedTotal" to estTotal,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
    newlyAddedServiceIds.distinct().filter { it.isNotBlank() }.forEach { sid ->
        batch.update(
            gRef(garageId).collection("services").document(sid),
            mapOf("usageCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
        )
    }
    newlyAddedPackageIds.distinct().filter { it.isNotBlank() }.forEach { pid ->
        batch.update(
            gRef(garageId).collection("servicePackages").document(pid),
            mapOf("usageCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
        )
    }
}

private fun priceHistoryMap(
    garageId: String,
    serviceId: String,
    serviceName: String,
    serviceCode: String,
    oldPrice: Double,
    newPrice: Double,
    changeType: ServicePriceChangeType,
    effectiveDateMs: Long,
    reason: String,
    uid: String,
    actorName: String
): Map<String, Any> {
    val delta = roundMoney2(newPrice - oldPrice)
    val pct = if (oldPrice > 0.0) roundMoney2((delta / oldPrice) * 100.0) else 0.0
    return mapOf(
        "garageId" to garageId,
        "serviceId" to serviceId,
        "serviceName" to serviceName.trim().take(100),
        "serviceCode" to serviceCode.trim().take(32),
        "oldPrice" to roundMoney2(oldPrice),
        "newPrice" to roundMoney2(newPrice),
        "priceDelta" to delta,
        "changePercent" to pct,
        "changeType" to changeType.name,
        "effectiveDateMs" to effectiveDateMs,
        "reason" to reason.trim().take(200),
        "changedByUid" to uid,
        "changedByName" to actorName.trim().take(80),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
