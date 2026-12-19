package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class AutomationExecutionStatus(val label: String) {
    PENDING("Pending"),
    RUNNING("Running"),
    SUCCESSFUL("Successful"),
    FAILED("Failed"),
    AWAITING_APPROVAL("Awaiting Approval"),
    CANCELLED("Cancelled");

    companion object {
        fun safeParse(raw: String?): AutomationExecutionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: PENDING
    }
}

enum class WhatsAppTemplateType(val label: String) {
    VEHICLE_RECEIVED("Vehicle Received"),
    JOBCARD_CREATED("Job Card Created"),
    ESTIMATE_READY("Estimate Ready"),
    REPAIR_IN_PROGRESS("Repair In Progress"),
    REPAIR_COMPLETED("Repair Completed"),
    INVOICE_GENERATED("Invoice Generated"),
    PAYMENT_REMINDER("Payment Reminder"),
    SERVICE_DUE("Service Due Reminder"),
    FEEDBACK_REQUEST("Customer Feedback Request");

    companion object {
        fun safeParse(raw: String?): WhatsAppTemplateType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true) }
                ?: VEHICLE_RECEIVED
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreAutomationWorkflow(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val workflowName: String = "",
    val description: String = "",
    val triggerEvent: String = "JOB_COMPLETED",
    val conditionRule: String = "",
    val actionType: String = "SEND_WHATSAPP",
    val active: Boolean = true,
    val requireApproval: Boolean = false,
    val executionCount: Long = 0L,
    val successCount: Long = 0L,
    val failCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAutomationExecution(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val workflowId: String = "",
    val workflowName: String = "",
    val triggerEvent: String = "",
    val status: String = AutomationExecutionStatus.SUCCESSFUL.name,
    val actionPerformed: String = "",
    val referenceId: String = "",
    val failureReason: String = "",
    @ServerTimestamp val startTime: Timestamp? = null,
    @ServerTimestamp val completionTime: Timestamp? = null
) {
    val parsedStatus: AutomationExecutionStatus
        get() = AutomationExecutionStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class FirestoreWhatsAppTemplate(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val templateType: String = WhatsAppTemplateType.VEHICLE_RECEIVED.name,
    val templateName: String = "",
    val content: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: WhatsAppTemplateType
        get() = WhatsAppTemplateType.safeParse(templateType)
}

@Keep
@IgnoreExtraProperties
data class FirestoreAiActionDraft(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val draftType: String = "JOB_CARD", // JOB_CARD, INVOICE, PURCHASE_ORDER, WHATSAPP, FOLLOW_UP
    val title: String = "",
    val summary: String = "",
    val payloadJson: String = "{}",
    val status: String = "PENDING_REVIEW", // PENDING_REVIEW, CONFIRMED, REJECTED, EXECUTED
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
