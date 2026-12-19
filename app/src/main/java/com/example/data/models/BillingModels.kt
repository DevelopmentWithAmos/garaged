package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CARD("Card"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: CASH
    }
}

enum class ExpenseCategory(val label: String) {
    RENT("Rent"),
    ELECTRICITY("Electricity"),
    WATER("Water"),
    INTERNET("Internet"),
    STAFF_SALARY("Staff Salary"),
    SPARE_PARTS("Spare Parts Purchase"),
    TOOLS("Tools and Equipment"),
    MAINTENANCE("Maintenance"),
    TRANSPORT("Transport"),
    MARKETING("Marketing"),
    OFFICE("Office Expenses"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreTaxConfiguration(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val gstRegistered: Boolean = false,
    val gstin: String = "",
    val stateCode: String = "29", // e.g. Karnataka default
    val cgstRatePercent: Double = 9.0,
    val sgstRatePercent: Double = 9.0,
    val igstRatePercent: Double = 18.0,
    val taxInclusivePricing: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCreditNote(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val invoiceId: String = "",
    val invoiceNumber: String = "",
    val creditNoteNumber: String = "",
    val refundAmount: Double = 0.0,
    val reason: String = "",
    val issuedByUid: String = "",
    val issuedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreFinancialTransaction(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val branchId: String = "",
    val transactionType: String = "COLLECTION", // COLLECTION, EXPENSE, REFUND, ADJUSTMENT
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val referenceId: String = "",
    val description: String = "",
    val performedByUid: String = "",
    val performedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
