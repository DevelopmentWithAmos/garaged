package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.FirestoreAiActionDraft
import com.example.data.models.FirestoreAutomationExecution
import com.example.data.models.FirestoreAutomationWorkflow
import com.example.data.models.FirestoreWhatsAppTemplate
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import java.util.Locale

fun OwnerFirebaseRepository.observeAutomationWorkflows(garageId: String): Flow<List<FirestoreAutomationWorkflow>> =
    observeList(
        "garages/$garageId/automationWorkflows",
        gRef(garageId).collection("automationWorkflows")
    ) { snap ->
        snap.toObjects(FirestoreAutomationWorkflow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.workflowName.lowercase(Locale.US) }
    }

fun OwnerFirebaseRepository.observeAutomationExecutions(garageId: String): Flow<List<FirestoreAutomationExecution>> =
    observeList(
        "garages/$garageId/automationExecutions",
        gRef(garageId).collection("automationExecutions")
    ) { snap ->
        snap.toObjects(FirestoreAutomationExecution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.startTime ?: Timestamp(0, 0) }
    }

fun OwnerFirebaseRepository.observeWhatsAppTemplates(garageId: String): Flow<List<FirestoreWhatsAppTemplate>> =
    observeList(
        "garages/$garageId/messageTemplates",
        gRef(garageId).collection("messageTemplates")
    ) { snap ->
        snap.toObjects(FirestoreWhatsAppTemplate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.templateName.lowercase(Locale.US) }
    }

fun OwnerFirebaseRepository.observeAiActionDrafts(garageId: String): Flow<List<FirestoreAiActionDraft>> =
    observeList(
        "garages/$garageId/aiActionDrafts",
        gRef(garageId).collection("aiActionDrafts")
    ) { snap ->
        snap.toObjects(FirestoreAiActionDraft::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { it.status == "PENDING_REVIEW" }
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

suspend fun OwnerFirebaseRepository.saveAutomationWorkflow(
    garageId: String,
    workflowId: String?,
    workflowName: String,
    description: String,
    triggerEvent: String,
    conditionRule: String,
    actionType: String,
    active: Boolean,
    requireApproval: Boolean
): Result<String> {
    val cleanName = workflowName.trim().take(100)
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Workflow name must be at least 2 characters."))

    return try {
        val ref = if (workflowId.isNullOrBlank()) gRef(garageId).collection("automationWorkflows").document()
        else gRef(garageId).collection("automationWorkflows").document(workflowId)

        val payload = mutableMapOf<String, Any>(
            "garageId" to garageId,
            "workflowName" to cleanName,
            "description" to description.trim().take(250),
            "triggerEvent" to triggerEvent,
            "conditionRule" to conditionRule.trim().take(200),
            "actionType" to actionType,
            "active" to active,
            "requireApproval" to requireApproval,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (workflowId.isNullOrBlank()) {
            payload["executionCount"] = 0L
            payload["successCount"] = 0L
            payload["failCount"] = 0L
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

suspend fun OwnerFirebaseRepository.confirmAiActionDraft(
    garageId: String,
    draftId: String,
    actorName: String
): Result<Unit> {
    return try {
        val ref = gRef(garageId).collection("aiActionDrafts").document(draftId)
        ref.update(
            mapOf(
                "status" to "CONFIRMED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
    
suspend fun OwnerFirebaseRepository.rejectAiActionDraft(
    garageId: String,
    draftId: String
): Result<Unit> {
    return try {
        val ref = gRef(garageId).collection("aiActionDrafts").document(draftId)
        ref.update(mapOf("status" to "REJECTED")).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
