package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.FirestoreGarageExpense
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreFinancialTransaction
import com.example.data.models.InvoicePaymentStatus
import com.example.data.models.PaymentMethod
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.Locale

fun OwnerFirebaseRepository.observeCreditNotes(garageId: String): Flow<List<com.example.data.models.FirestoreCreditNote>> =
    observeList(
        "garages/$garageId/creditNotes",
        gRef(garageId).collection("creditNotes")
    ) { snap ->
        snap.toObjects(com.example.data.models.FirestoreCreditNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeFinancialTransactions(garageId: String): Flow<List<FirestoreFinancialTransaction>> =
    observeList(
        "garages/$garageId/financialTransactions",
        gRef(garageId).collection("financialTransactions")
    ) { snap ->
        snap.toObjects(FirestoreFinancialTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

suspend fun OwnerFirebaseRepository.recordGarageExpense(
    garageId: String,
    branchId: String,
    title: String,
    category: String,
    amount: Double,
    paymentMethod: PaymentMethod,
    supplierOrRecipient: String,
    invoiceRefNumber: String,
    description: String,
    actorName: String
): Result<String> {
    if (amount <= 0.0) return Result.failure(IllegalArgumentException("Expense amount must be greater than zero."))
    if (title.trim().length < 2) return Result.failure(IllegalArgumentException("Enter a valid expense title."))

    return try {
        val uid = requireUserId()
        val ref = gRef(garageId).collection("expenses").document()
        val transRef = gRef(garageId).collection("financialTransactions").document()

        db.runTransaction { tx ->
            val expenseMap = mapOf(
                "garageId" to garageId,
                "branchId" to branchId,
                "title" to title.trim().take(100),
                "category" to category,
                "amount" to amount,
                "paymentMethod" to paymentMethod.name,
                "supplierOrRecipient" to supplierOrRecipient.trim().take(80),
                "invoiceRefNumber" to invoiceRefNumber.trim().take(40),
                "description" to description.trim().take(300),
                "createdByUid" to uid,
                "createdBy" to actorName,
                "createdAt" to FieldValue.serverTimestamp()
            )
            tx.set(ref, expenseMap)

            tx.set(
                transRef,
                mapOf(
                    "garageId" to garageId,
                    "branchId" to branchId,
                    "transactionType" to "EXPENSE",
                    "amount" to amount,
                    "paymentMethod" to paymentMethod.name,
                    "referenceId" to ref.id,
                    "description" to "Expense: $title ($category)",
                    "performedByUid" to uid,
                    "performedByName" to actorName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            ref.id
        }.await().let { Result.success(it) }
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun OwnerFirebaseRepository.generateNextInvoiceNumber(garageId: String, prefix: String = "INV"): Result<String> {
    return try {
        val seqRef = gRef(garageId).collection("invoiceSequences").document("primary")
        val number = db.runTransaction { tx ->
            val snap = tx.get(seqRef)
            val nextSeq = if (snap.exists()) (snap.getLong("nextSequence") ?: 1001L) else 1001L
            tx.set(
                seqRef,
                mapOf("nextSequence" to nextSeq + 1L, "updatedAt" to FieldValue.serverTimestamp()),
                com.google.firebase.firestore.SetOptions.merge()
            )
            String.format(Locale.US, "%s-%05d", prefix.uppercase(Locale.US).ifBlank { "INV" }, nextSeq)
        }.await()
        Result.success(number)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
