package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToLong

enum class StockMovementType(val label: String) {
    OPENING("Opening Stock"),
    PURCHASE("Stock Purchase"),
    RECEIVED("Stock Received (GRN)"),
    ISSUED("Stock Issued"),
    CONSUMED("Stock Consumed"),
    RETURNED("Stock Returned"),
    ADJUSTMENT("Stock Adjustment"),
    DAMAGED("Damaged Stock"),
    LOST("Lost Stock"),
    TRANSFER("Branch Transfer");

    companion object {
        fun safeParse(raw: String?): StockMovementType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: ADJUSTMENT
    }
}

enum class PurchaseOrderStatus(val label: String) {
    DRAFT("Draft"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    ORDERED("Ordered"),
    PARTIALLY_RECEIVED("Partially Received"),
    RECEIVED("Received"),
    CANCELLED("Cancelled");

    companion object {
        fun safeParse(raw: String?): PurchaseOrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: DRAFT
    }
}

val PREDEFINED_INVENTORY_CATEGORIES = listOf(
    "Engine Parts",
    "Brake Parts",
    "Electrical Parts",
    "Filters",
    "Lubricants",
    "Batteries",
    "Tyres",
    "Suspension Parts",
    "Clutch Parts",
    "AC Parts",
    "Body Parts",
    "Tools",
    "Accessories",
    "Other"
)

@Keep
@IgnoreExtraProperties
data class FirestoreInventoryCategory(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "build",
    val active: Boolean = true,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreSupplier(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val supplierName: String = "",
    val contactPerson: String = "",
    val mobile: String = "",
    val email: String = "",
    val address: String = "",
    val gstin: String = "",
    val state: String = "",
    val suppliedCategories: List<String> = emptyList(),
    val paymentTerms: String = "Net 30",
    val notes: String = "",
    val active: Boolean = true,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseOrderItem(
    val partId: String = "",
    val partName: String = "",
    val sku: String = "",
    val quantityOrdered: Long = 1L,
    val quantityReceived: Long = 0L,
    val unitCost: Double = 0.0,
    val taxRatePercent: Double = 18.0,
    val lineTotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "partId" to partId,
        "partName" to partName.trim(),
        "sku" to sku.trim(),
        "quantityOrdered" to quantityOrdered.coerceAtLeast(1L),
        "quantityReceived" to quantityReceived.coerceAtLeast(0L),
        "unitCost" to unitCost.coerceAtLeast(0.0),
        "taxRatePercent" to taxRatePercent.coerceIn(0.0, 100.0),
        "lineTotal" to lineTotal.coerceAtLeast(0.0)
    )

    companion object {
        fun fromMap(map: Map<String, Any>): PurchaseOrderItem = PurchaseOrderItem(
            partId = map["partId"] as? String ?: "",
            partName = map["partName"] as? String ?: "",
            sku = map["sku"] as? String ?: "",
            quantityOrdered = (map["quantityOrdered"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 1L,
            quantityReceived = (map["quantityReceived"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            unitCost = (map["unitCost"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
            taxRatePercent = (map["taxRatePercent"] as? Number)?.toDouble()?.coerceIn(0.0, 100.0) ?: 18.0,
            lineTotal = (map["lineTotal"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestorePurchaseOrder(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val poNumber: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val branchId: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val status: String = PurchaseOrderStatus.DRAFT.name,
    val expectedDeliveryMs: Long = 0L,
    val notes: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: PurchaseOrderStatus
        get() = PurchaseOrderStatus.safeParse(status)

    val parsedItems: List<PurchaseOrderItem>
        get() = items.map { PurchaseOrderItem.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class FirestoreStockMovement(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val branchId: String = "",
    val partId: String = "",
    val partName: String = "",
    val partSku: String = "",
    val quantityChange: Long = 0L,
    val previousStock: Long = 0L,
    val newStock: Long = 0L,
    val movementType: String = StockMovementType.ADJUSTMENT.name,
    val referenceId: String = "",
    val reason: String = "",
    val performedByUid: String = "",
    val performedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedType: StockMovementType
        get() = StockMovementType.safeParse(movementType)
}

@Keep
@IgnoreExtraProperties
data class FirestoreInventoryAlert(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val branchId: String = "",
    val partId: String = "",
    val partName: String = "",
    val sku: String = "",
    val currentStock: Long = 0L,
    val minThreshold: Long = 0L,
    val reorderRecommendedQty: Long = 10L,
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val resolvedAt: Timestamp? = null
)
