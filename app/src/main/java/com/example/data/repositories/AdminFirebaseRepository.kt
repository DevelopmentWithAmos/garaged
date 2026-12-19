package com.example.data.repositories

import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.AnnouncementAudience
import com.example.data.models.AnnouncementDeliveryMode
import com.example.data.models.AnnouncementType
import com.example.data.models.BillingCycle
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePlatformAnnouncement
import com.example.data.models.FirestorePlatformPayment
import com.example.data.models.FirestorePlatformSettings
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.FirestoreSupportTicket
import com.example.data.models.FirestoreTicketReply
import com.example.data.models.FirestoreUserProfile
import com.example.data.models.PaymentRecordStatus
import com.example.data.models.RegistrationStatus
import com.example.data.models.SubscriptionStatus
import com.example.data.models.TicketPriority
import com.example.data.models.TicketStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class AdminFirebaseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before performing admin actions.")
    }

    private fun <T> observeCollection(
        path: String,
        query: com.google.firebase.firestore.Query,
        mapper: (com.google.firebase.firestore.QuerySnapshot) -> List<T>
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map(mapper)
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<FirestoreUserProfile>> =
        observeCollection("users", db.collection("users")) { snap ->
            snap.toObjects(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllMembersAcrossGarages(): Flow<List<FirestoreGarageMember>> =
        observeCollection("collectionGroup(members)", db.collectionGroup("members")) { snap ->
            snap.toObjects(FirestoreGarageMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.joinedAt ?: Timestamp(0, 0) }
        }

    fun observeSubscriptionPlans(): Flow<List<FirestoreSubscriptionPlan>> =
        observeCollection("subscriptionPlans", db.collection("subscriptionPlans")) { snap ->
            snap.toObjects(FirestoreSubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.monthlyPrice }
        }

    fun observeSubscriptions(): Flow<List<FirestoreSubscription>> =
        observeCollection("subscriptions", db.collection("subscriptions")) { snap ->
            snap.toObjects(FirestoreSubscription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
        }

    fun observePayments(): Flow<List<FirestorePlatformPayment>> =
        observeCollection("platformPayments", db.collection("platformPayments")) { snap ->
            snap.toObjects(FirestorePlatformPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeSupportTickets(): Flow<List<FirestoreSupportTicket>> =
        observeCollection("supportTickets", db.collection("supportTickets")) { snap ->
            snap.toObjects(FirestoreSupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
        }

    fun observeTicketReplies(ticketId: String): Flow<List<FirestoreTicketReply>> =
        observeCollection(
            "supportTickets/$ticketId/replies",
            db.collection("supportTickets").document(ticketId).collection("replies")
        ) { snap ->
            snap.toObjects(FirestoreTicketReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAnnouncements(): Flow<List<FirestorePlatformAnnouncement>> =
        observeCollection("platformAnnouncements", db.collection("platformAnnouncements")) { snap ->
            snap.toObjects(FirestorePlatformAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observePlatformSettings(): Flow<FirestorePlatformSettings> = flow {
        val path = "platformSettings/global"
        emitAll(
            db.collection("platformSettings").document("global")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            FirestorePlatformSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: FirestorePlatformSettings()
                    } else {
                        FirestorePlatformSettings()
                    }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun updateGarageStatusWithNotes(
        garageId: String,
        garageName: String,
        newStatus: RegistrationStatus,
        rejectionReason: String,
        adminNotes: String
    ): Result<Unit> {
        val garageRef = db.collection("garages").document(garageId)
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                garageRef,
                mapOf(
                    "registrationStatus" to newStatus.name,
                    "rejectionReason" to rejectionReason.trim().take(300),
                    "adminNotes" to adminNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val reasonPart = if (rejectionReason.isNotBlank()) " (${rejectionReason.trim().take(80)})" else ""
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to "GARAGE_${newStatus.name}",
                    "targetType" to "GARAGE",
                    "targetId" to garageId,
                    "summary" to "Set $garageName to ${newStatus.label}$reasonPart".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, garageRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserActiveStatus(
        userId: String,
        userName: String,
        garageId: String,
        newActive: Boolean,
        adminNotes: String
    ): Result<Unit> {
        val userRef = db.collection("users").document(userId)
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "active" to newActive,
                    "adminNotes" to adminNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to if (newActive) "USER_ACTIVATED" else "USER_SUSPENDED",
                    "targetType" to "USER",
                    "targetId" to userId,
                    "summary" to "${if (newActive) "Activated" else "Suspended"} account for $userName".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSubscriptionPlan(
        existingPlanId: String?,
        planName: String,
        monthlyPrice: Double,
        yearlyPrice: Double,
        currency: String,
        trialDays: Long,
        maxBranches: Long,
        maxStaff: Long,
        maxMechanics: Long,
        maxHelpers: Long,
        storageLimitMb: Long,
        features: List<String>,
        active: Boolean
    ): Result<String> {
        val planRef = if (existingPlanId.isNullOrBlank()) {
            db.collection("subscriptionPlans").document()
        } else {
            db.collection("subscriptionPlans").document(existingPlanId)
        }
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            val payload = mutableMapOf<String, Any>(
                "planName" to planName.trim().take(60),
                "monthlyPrice" to maxOf(0.0, monthlyPrice),
                "yearlyPrice" to maxOf(0.0, yearlyPrice),
                "currency" to currency.trim().uppercase().take(6).ifBlank { "INR" },
                "trialDays" to trialDays.coerceIn(0L, 365L),
                "maxBranches" to maxOf(1L, maxBranches),
                "maxStaff" to maxOf(0L, maxStaff),
                "maxMechanics" to maxOf(0L, maxMechanics),
                "maxHelpers" to maxOf(0L, maxHelpers),
                "storageLimitMb" to maxOf(0L, storageLimitMb),
                "features" to features.map { it.trim() }.filter { it.isNotBlank() }.take(30),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingPlanId.isNullOrBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(planRef, payload)
            } else {
                batch.update(planRef, payload)
            }
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to "",
                    "action" to if (existingPlanId.isNullOrBlank()) "PLAN_CREATED" else "PLAN_UPDATED",
                    "targetType" to "PLAN",
                    "targetId" to planRef.id,
                    "summary" to "${if (existingPlanId.isNullOrBlank()) "Created" else "Updated"} plan ${planName.trim()} (${if (active) "Active" else "Inactive"})".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(planRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, planRef.path)
            Result.failure(e)
        }
    }

    suspend fun assignOrUpdateSubscription(
        existingSubId: String?,
        garageId: String,
        garageName: String,
        ownerId: String,
        planId: String,
        planName: String,
        billingCycle: BillingCycle,
        status: SubscriptionStatus,
        paymentStatus: PaymentRecordStatus,
        durationDays: Long
    ): Result<String> {
        val subRef = if (existingSubId.isNullOrBlank()) {
            db.collection("subscriptions").document(garageId)
        } else {
            db.collection("subscriptions").document(existingSubId)
        }
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val nowMs = System.currentTimeMillis()
            val expiryTs = Timestamp(Date(nowMs + durationDays.coerceIn(1L, 3650L) * 86_400_000L))
            val batch = db.batch()
            if (existingSubId.isNullOrBlank()) {
                batch.set(
                    subRef,
                    mapOf(
                        "garageId" to garageId,
                        "garageName" to garageName.take(100),
                        "ownerId" to ownerId,
                        "planId" to planId,
                        "planName" to planName.take(60),
                        "billingCycle" to billingCycle.name,
                        "status" to status.name,
                        "paymentStatus" to paymentStatus.name,
                        "startDate" to FieldValue.serverTimestamp(),
                        "expiryDate" to expiryTs,
                        "renewalDate" to expiryTs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    subRef,
                    mapOf(
                        "garageName" to garageName.take(100),
                        "planId" to planId,
                        "planName" to planName.take(60),
                        "billingCycle" to billingCycle.name,
                        "status" to status.name,
                        "paymentStatus" to paymentStatus.name,
                        "expiryDate" to expiryTs,
                        "renewalDate" to expiryTs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to "SUBSCRIPTION_UPDATED",
                    "targetType" to "SUBSCRIPTION",
                    "targetId" to subRef.id,
                    "summary" to "Set $garageName subscription to $planName (${status.label}, ${billingCycle.label})".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(subRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun createAnnouncement(
        title: String,
        message: String,
        type: AnnouncementType,
        audience: AnnouncementAudience,
        targetPlanName: String,
        mode: AnnouncementDeliveryMode,
        scheduledFor: Timestamp?
    ): Result<String> {
        val ref = db.collection("platformAnnouncements").document()
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "message" to message.trim().take(1500),
                "type" to type.name,
                "targetAudience" to audience.name,
                "targetPlanName" to if (audience == AnnouncementAudience.SELECTED_PLAN) targetPlanName.trim().take(60) else "",
                "deliveryMode" to mode.name,
                "deliveryStatus" to "QUEUED_FOR_BACKEND",
                "createdBy" to actorUid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (scheduledFor != null) payload["scheduledFor"] = scheduledFor
            val batch = db.batch()
            batch.set(ref, payload)
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to "",
                    "action" to "ANNOUNCEMENT_QUEUED",
                    "targetType" to "ANNOUNCEMENT",
                    "targetId" to ref.id,
                    "summary" to "Queued ${type.label}: ${title.trim()} for ${audience.label}".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        garageId: String,
        garageName: String,
        submittedByName: String,
        submittedByRole: String,
        subject: String,
        message: String,
        priority: TicketPriority
    ): Result<String> {
        val ref = db.collection("supportTickets").document()
        return try {
            val uid = requireUserId()
            ref.set(
                mapOf(
                    "garageId" to garageId,
                    "garageName" to garageName.take(100),
                    "submittedByUid" to uid,
                    "submittedByName" to submittedByName.trim().take(80).ifBlank { "GarageFlow User" },
                    "submittedByRole" to submittedByRole.uppercase(),
                    "subject" to subject.trim().take(120),
                    "message" to message.trim().take(1500),
                    "priority" to priority.name,
                    "status" to TicketStatus.OPEN.name,
                    "assignedTo" to "",
                    "internalNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportTicketAsAdmin(
        ticketId: String,
        garageId: String,
        subject: String,
        priority: TicketPriority,
        status: TicketStatus,
        assignedTo: String,
        internalNotes: String
    ): Result<Unit> {
        val ticketRef = db.collection("supportTickets").document(ticketId)
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                ticketRef,
                mapOf(
                    "priority" to priority.name,
                    "status" to status.name,
                    "assignedTo" to assignedTo.trim().take(80),
                    "internalNotes" to internalNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to "TICKET_UPDATED",
                    "targetType" to "TICKET",
                    "targetId" to ticketId,
                    "summary" to "Updated ticket '$subject' to ${status.label} (${priority.label})".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ticketRef.path)
            Result.failure(e)
        }
    }

    suspend fun addTicketReply(
        ticketId: String,
        authorName: String,
        authorRole: String,
        body: String
    ): Result<Unit> {
        val ref = db.collection("supportTickets").document(ticketId).collection("replies").document()
        return try {
            val uid = requireUserId()
            ref.set(
                mapOf(
                    "authorUid" to uid,
                    "authorName" to authorName.trim().take(80).ifBlank { authorRole },
                    "authorRole" to authorRole.uppercase(),
                    "body" to body.trim().take(1500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun savePlatformSettings(settings: FirestorePlatformSettings): Result<Unit> {
        val ref = db.collection("platformSettings").document("global")
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.set(
                ref,
                mapOf(
                    "platformName" to settings.platformName.trim().take(60).ifBlank { "GarageFlow" },
                    "supportEmail" to settings.supportEmail.trim().take(120),
                    "supportPhone" to settings.supportPhone.trim().take(30),
                    "defaultPlanName" to settings.defaultPlanName.trim().take(60).ifBlank { "Free Trial" },
                    "defaultTrialDays" to settings.defaultTrialDays.coerceIn(0L, 365L),
                    "notificationsEnabled" to settings.notificationsEnabled,
                    "maintenanceMode" to settings.maintenanceMode,
                    "termsUrl" to settings.termsUrl.trim().take(240),
                    "privacyUrl" to settings.privacyUrl.trim().take(240),
                    "policyNote" to settings.policyNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to "",
                    "action" to "SETTINGS_UPDATED",
                    "targetType" to "SETTINGS",
                    "targetId" to "global",
                    "summary" to "Updated platform settings (maintenanceMode=${settings.maintenanceMode}, trialDays=${settings.defaultTrialDays})".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }
}
