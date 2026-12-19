package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.FirestoreInventoryAlert
import com.example.data.models.FirestorePurchaseOrder
import com.example.data.models.FirestoreSparePart
import com.example.data.models.FirestoreStockMovement
import com.example.data.models.FirestoreSupplier
import com.example.data.models.PurchaseOrderItem
import com.example.data.models.PurchaseOrderStatus
import com.example.data.models.StockMovementType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.Locale

fun OwnerFirebaseRepository.observeSuppliers(garageId: String): Flow<List<FirestoreSupplier>> =
    observeList(
        "garages/$garageId/suppliers",
        gRef(garageId).collection("suppliers")
    ) { snap ->
        snap.toObjects(FirestoreSupplier::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<FirestoreSupplier> { it.archived }.thenBy { it.supplierName.lowercase(Locale.US) })
    }

fun OwnerFirebaseRepository.observePurchaseOrders(garageId: String): Flow<List<FirestorePurchaseOrder>> =
    observeList(
        "garages/$garageId/purchaseOrders",
        gRef(garageId).collection("purchaseOrders")
    ) { snap ->
        snap.toObjects(FirestorePurchaseOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeStockMovements(garageId: String): Flow<List<FirestoreStockMovement>> =
    observeList(
        "garages/$garageId/stockMovements",
        gRef(garageId).collection("stockMovements")
    ) { snap ->
        snap.toObjects(FirestoreStockMovement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeInventoryAlerts(garageId: String): Flow<List<FirestoreInventoryAlert>> =
    observeList(
        "garages/$garageId/inventoryAlerts",
        gRef(garageId).collection("inventoryAlerts")
    ) { snap ->
        snap.toObjects(FirestoreInventoryAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { !it.resolved }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

suspend fun OwnerFirebaseRepository.saveSupplier(
    garageId: String,
    existingId: String?,
    supplierName: String,
    contactPerson: String,
    mobile: String,
    email: String,
    address: String,
    gstin: String,
    state: String,
    suppliedCategories: List<String>,
    paymentTerms: String,
    notes: String,
    active: Boolean
): Result<String> {
    val cleanName = supplierName.trim().take(100)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Supplier name must be at least 2 characters."))

    return try {
        val uid = requireUserId()
        val ref = if (existingId.isNullOrBlank()) gRef(garageId).collection("suppliers").document()
        else gRef(garageId).collection("suppliers").document(existingId)

        val payload = mutableMapOf<String, Any>(
            "garageId" to garageId,
            "supplierName" to cleanName,
            "contactPerson" to contactPerson.trim().take(80),
            "mobile" to mobile.trim().take(20),
            "email" to email.trim().take(100),
            "address" to address.trim().take(200),
            "gstin" to gstin.trim().uppercase(Locale.US).take(20),
            "state" to state.trim().take(50),
            "suppliedCategories" to suppliedCategories.map { it.trim() }.filter { it.isNotBlank() },
            "paymentTerms" to paymentTerms.trim().take(30),
            "notes" to notes.trim().take(300),
            "active" to active,
            "archived" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingId.isNullOrBlank()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            ref.update(payload).await()
        }
        Result.success(ref.id)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.saveSparePartAdvanced(
    garageId: String,
    existingId: String?,
    partName: String,
    sku: String,
    category: String,
    quantity: Long,
    minStockThreshold: Long,
    unitCost: Double,
    sellingPrice: Double,
    branchId: String,
    actorName: String
): Result<String> {
    val cleanName = partName.trim().take(100)
    val cleanSku = sku.trim().uppercase(Locale.US)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Part name must be at least 2 characters."))
    if (unitCost < 0.0 || sellingPrice < 0.0) return Result.failure(IllegalArgumentException("Prices cannot be negative."))
    if (quantity < 0L) return Result.failure(IllegalArgumentException("Stock quantity cannot be negative."))

    return try {
        val uid = requireUserId()
        val garageRef = gRef(garageId)
        val partRef = if (existingId.isNullOrBlank()) garageRef.collection("spareParts").document()
        else garageRef.collection("spareParts").document(existingId)

        val skuKey = cleanSku.replace(Regex("[^A-Z0-9]"), "_")
        val skuIndexRef = if (cleanSku.isNotBlank()) garageRef.collection("partSkuIndex").document(skuKey) else null

        db.runTransaction { tx ->
            if (skuIndexRef != null && cleanSku.isNotBlank()) {
                val idxSnap = tx.get(skuIndexRef)
                if (idxSnap.exists()) {
                    val ownerPartId = idxSnap.getString("partId").orEmpty()
                    if (ownerPartId.isNotBlank() && ownerPartId != partRef.id) {
                        throw IllegalStateException("SKU '$cleanSku' is already in use by another spare part.")
                    }
                }
                tx.set(
                    skuIndexRef,
                    mapOf("partId" to partRef.id, "sku" to cleanSku, "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            val payload = mutableMapOf<String, Any>(
                "garageId" to garageId,
                "partName" to cleanName,
                "sku" to cleanSku,
                "category" to category,
                "quantity" to quantity.coerceAtLeast(0L),
                "minStockThreshold" to minStockThreshold.coerceAtLeast(0L),
                "unitCost" to unitCost.coerceAtLeast(0.0),
                "sellingPrice" to sellingPrice.coerceAtLeast(0.0),
                "branchId" to branchId,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            var oldQty = 0L
            if (existingId.isNullOrBlank()) {
                tx.set(partRef, payload)
                if (quantity > 0L) {
                    val movRef = garageRef.collection("stockMovements").document()
                    tx.set(
                        movRef,
                        mapOf(
                            "garageId" to garageId,
                            "branchId" to branchId,
                            "partId" to partRef.id,
                            "partName" to cleanName,
                            "partSku" to cleanSku,
                            "quantityChange" to quantity,
                            "previousStock" to 0L,
                            "newStock" to quantity,
                            "movementType" to StockMovementType.OPENING.name,
                            "referenceId" to "INITIAL",
                            "reason" to "Opening stock setup",
                            "performedByUid" to uid,
                            "performedByName" to actorName,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                val existingSnap = tx.get(partRef)
                oldQty = existingSnap.getLong("quantity") ?: 0L
                tx.update(partRef, payload)
            }

            // Check low stock alert
            val alertRef = garageRef.collection("inventoryAlerts").document("alert_${partRef.id}")
            if (quantity <= minStockThreshold) {
                tx.set(
                    alertRef,
                    mapOf(
                        "garageId" to garageId,
                        "branchId" to branchId,
                        "partId" to partRef.id,
                        "partName" to cleanName,
                        "sku" to cleanSku,
                        "currentStock" to quantity,
                        "minThreshold" to minStockThreshold,
                        "reorderRecommendedQty" to maxOf(10L, (minStockThreshold * 2) - quantity),
                        "resolved" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.set(
                    alertRef,
                    mapOf(
                        "resolved" to true,
                        "resolvedAt" to FieldValue.serverTimestamp()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
            }

            partRef.id
        }.await().let { Result.success(it) }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.adjustStockTransaction(
    garageId: String,
    partId: String,
    delta: Long,
    movementType: StockMovementType,
    referenceId: String,
    reason: String,
    actorName: String
): Result<Unit> {
    if (delta == 0L) return Result.success(Unit)
    return try {
        val uid = requireUserId()
        val garageRef = gRef(garageId)
        val partRef = garageRef.collection("spareParts").document(partId)

        db.runTransaction { tx ->
            val partSnap = tx.get(partRef)
            if (!partSnap.exists()) throw IllegalStateException("Spare part not found.")
            val currentQty = partSnap.getLong("quantity") ?: 0L
            val partName = partSnap.getString("partName").orEmpty()
            val sku = partSnap.getString("sku").orEmpty()
            val branchId = partSnap.getString("branchId").orEmpty()
            val minThresh = partSnap.getLong("minStockThreshold") ?: 5L

            val newQty = currentQty + delta
            if (newQty < 0L) {
                throw IllegalStateException("Insufficient stock. Current stock: $currentQty, requested change: $delta")
            }

            tx.update(partRef, mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp()))

            val movRef = garageRef.collection("stockMovements").document()
            tx.set(
                movRef,
                mapOf(
                    "garageId" to garageId,
                    "branchId" to branchId,
                    "partId" to partId,
                    "partName" to partName,
                    "partSku" to sku,
                    "quantityChange" to delta,
                    "previousStock" to currentQty,
                    "newStock" to newQty,
                    "movementType" to movementType.name,
                    "referenceId" to referenceId,
                    "reason" to reason.trim().take(200),
                    "performedByUid" to uid,
                    "performedByName" to actorName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            val alertRef = garageRef.collection("inventoryAlerts").document("alert_$partId")
            if (newQty <= minThresh) {
                tx.set(
                    alertRef,
                    mapOf(
                        "garageId" to garageId,
                        "branchId" to branchId,
                        "partId" to partId,
                        "partName" to partName,
                        "sku" to sku,
                        "currentStock" to newQty,
                        "minThreshold" to minThresh,
                        "reorderRecommendedQty" to maxOf(10L, (minThresh * 2) - newQty),
                        "resolved" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.set(
                    alertRef,
                    mapOf("resolved" to true, "resolvedAt" to FieldValue.serverTimestamp()),
                    com.google.firebase.firestore.SetOptions.merge()
                )
            }
        }.await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
