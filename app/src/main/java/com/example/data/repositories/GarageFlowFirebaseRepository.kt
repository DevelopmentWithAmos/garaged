package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.auth.Permission
import com.example.core.auth.RolePermissionPolicy
import com.example.core.errors.OperationType
import com.example.core.errors.handleFirestoreError
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvitation
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePermissionLog
import com.example.data.models.FirestoreUserProfile
import com.example.data.models.OwnerOnboardingDraft
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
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

class GarageFlowFirebaseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing GarageFlow.")
    }

    fun observeAllGaragesForAdmin(): Flow<List<FirestoreGarage>> = flow {
        val path = "garages"
        emitAll(
            db.collection("garages")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreGarage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeGarageMembers(garageId: String): Flow<List<FirestoreGarageMember>> = flow {
        val path = "garages/$garageId/members"
        emitAll(
            db.collection("garages").document(garageId).collection("members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreGarageMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePermissionLogs(garageId: String): Flow<List<FirestorePermissionLog>> = flow {
        val path = "garages/$garageId/permissionLogs"
        emitAll(
            db.collection("garages").document(garageId).collection("permissionLogs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestorePermissionLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAuditLogs(uid: String, isPlatformAdmin: Boolean): Flow<List<FirestoreAuditLog>> = flow {
        val path = "auditLogs"
        val query = if (isPlatformAdmin) {
            db.collection("auditLogs")
        } else {
            db.collection("auditLogs").whereEqualTo("actorUid", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreAuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyInvitations(uid: String): Flow<List<FirestoreGarageInvitation>> = flow {
        val path = "garageInvitations"
        emitAll(
            db.collection("garageInvitations")
                .whereEqualTo("invitedBy", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreGarageInvitation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun fetchUserProfileOnce(uid: String): Result<FirestoreUserProfile?> {
        val path = "users/$uid"
        return try {
            val snapshot = db.collection("users").document(uid).get().await()
            val profile = if (snapshot.exists()) {
                snapshot.toObject(FirestoreUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchGarageOnce(garageId: String): Result<FirestoreGarage?> {
        val path = "garages/$garageId"
        return try {
            val snapshot = db.collection("garages").document(garageId).get().await()
            val garage = if (snapshot.exists()) {
                snapshot.toObject(FirestoreGarage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(garage)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchMemberOnce(garageId: String, uid: String): Result<FirestoreGarageMember?> {
        val path = "garages/$garageId/members/$uid"
        return try {
            val snapshot = db.collection("garages").document(garageId).collection("members").document(uid).get().await()
            val member = if (snapshot.exists()) {
                snapshot.toObject(FirestoreGarageMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(member)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates a PENDING garage, OWNER profile, OWNER membership, and audit log entry.
     */
    suspend fun submitOwnerOnboarding(draft: OwnerOnboardingDraft): Result<Pair<String, String>> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in with Google first."))
        val uid = currentUser.uid
        val garageRef = db.collection("garages").document()
        val garageId = garageRef.id
        val userRef = db.collection("users").document(uid)
        val memberRef = garageRef.collection("members").document(uid)
        val auditRef = db.collection("auditLogs").document()

        val garagePayload = mapOf(
            "ownerId" to uid,
            "garageName" to draft.garageName.trim(),
            "garageType" to draft.garageType.name,
            "contactNumber" to draft.contactNumber.trim(),
            "address" to draft.address.trim(),
            "city" to draft.city.trim(),
            "state" to draft.state.trim(),
            "pinCode" to draft.pinCode.trim(),
            "registrationStatus" to RegistrationStatus.PENDING.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val userPayload = mapOf(
            "uid" to uid,
            "fullName" to draft.fullName.trim(),
            "email" to (currentUser.email ?: draft.email.trim()),
            "mobile" to draft.fullMobileWithCode,
            "role" to UserRole.OWNER.name,
            "garageId" to garageId,
            "active" to true,
            "emailVerified" to currentUser.isEmailVerified,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val ownerPermKeys = RolePermissionPolicy.defaultsFor(UserRole.OWNER).map { it.key }
        val memberPayload = mapOf(
            "uid" to uid,
            "fullName" to draft.fullName.trim(),
            "email" to (currentUser.email ?: draft.email.trim()),
            "role" to UserRole.OWNER.name,
            "designation" to "Garage Owner",
            "specialization" to "",
            "active" to true,
            "permissions" to ownerPermKeys,
            "joinedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val auditPayload = mapOf(
            "actorUid" to uid,
            "garageId" to garageId,
            "action" to "GARAGE_REGISTERED",
            "targetType" to "GARAGE",
            "targetId" to garageId,
            "summary" to "Submitted garage registration for ${draft.garageName.trim()}",
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = db.batch()
            batch.set(garageRef, garagePayload)
            batch.set(userRef, userPayload)
            batch.set(memberRef, memberPayload)
            batch.set(auditRef, auditPayload)
            batch.commit().await()
            Result.success(uid to garageId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "garages/$garageId onboarding batch")
            Result.failure(e)
        }
    }

    suspend fun syncEmailVerifiedFlag(uid: String, emailVerified: Boolean): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid) { "Session mismatch" }
            db.collection("users").document(uid)
                .update(mapOf("emailVerified" to emailVerified, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Platform Admin action to approve/reject/deactivate a garage, writing an audit log atomically.
     */
    suspend fun updateGarageStatusAsAdmin(
        garageId: String,
        newStatus: RegistrationStatus,
        garageName: String = garageId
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
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to "GARAGE_${newStatus.name}",
                    "targetType" to "GARAGE",
                    "targetId" to garageId,
                    "summary" to "Marked garage $garageName as ${newStatus.label}",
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

    /**
     * Adds a Staff, Mechanic, or Helper membership record to an ACTIVE garage with default permissions.
     */
    suspend fun addGarageMemberRecord(
        garageId: String,
        fullName: String,
        email: String,
        role: UserRole,
        designation: String,
        specialization: String
    ): Result<String> {
        val memberRef = db.collection("garages").document(garageId).collection("members").document()
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            require(role in setOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER)) {
                "Only Staff, Mechanic, or Helper roles can be added here."
            }
            val safePermissions = RolePermissionPolicy.defaultsFor(role)
                .filterNot { it in Permission.PLATFORM_ONLY }
                .map { it.key }
            val batch = db.batch()
            batch.set(
                memberRef,
                mapOf(
                    "uid" to memberRef.id,
                    "fullName" to fullName.trim(),
                    "email" to email.trim(),
                    "role" to role.name,
                    "designation" to designation.trim(),
                    "specialization" to specialization.trim(),
                    "active" to true,
                    "permissions" to safePermissions,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to "MEMBER_ADDED",
                    "targetType" to "MEMBER",
                    "targetId" to memberRef.id,
                    "summary" to "Added ${role.displayName} ${fullName.trim()}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(memberRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, memberRef.path)
            Result.failure(e)
        }
    }

    /**
     * Atomically updates a member's designation/permissions/active flag, writes a permissionLog,
     * and appends a global auditLog.
     */
    suspend fun updateMemberPermissions(
        garageId: String,
        targetMember: FirestoreGarageMember,
        newDesignation: String,
        newSpecialization: String,
        newActive: Boolean,
        newPermissions: Set<Permission>,
        reason: String
    ): Result<Unit> {
        val memberRef = db.collection("garages").document(garageId).collection("members").document(targetMember.id)
        val permLogRef = db.collection("garages").document(garageId).collection("permissionLogs").document()
        val auditRef = db.collection("auditLogs").document()
        return try {
            val actorUid = requireUserId()
            require(targetMember.id != actorUid) { "Cannot modify your own permissions." }
            val safeKeys = newPermissions
                .filterNot { it in Permission.PLATFORM_ONLY }
                .map { it.key }
                .sorted()
            val batch = db.batch()
            batch.update(
                memberRef,
                mapOf(
                    "designation" to newDesignation.trim(),
                    "specialization" to newSpecialization.trim(),
                    "active" to newActive,
                    "permissions" to safeKeys,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                permLogRef,
                mapOf(
                    "changedBy" to actorUid,
                    "targetUserId" to targetMember.id,
                    "targetName" to targetMember.fullName,
                    "previousPermissions" to targetMember.permissions.sorted(),
                    "updatedPermissions" to safeKeys,
                    "reason" to reason.trim().ifBlank { "Updated by owner" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to actorUid,
                    "garageId" to garageId,
                    "action" to "PERMISSIONS_UPDATED",
                    "targetType" to "MEMBER",
                    "targetId" to targetMember.id,
                    "summary" to "Updated permissions for ${targetMember.fullName} (${safeKeys.size} granted)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun createInvitation(
        garageId: String,
        invitedContact: String,
        assignedRole: UserRole
    ): Result<String> {
        val invRef = db.collection("garageInvitations").document()
        return try {
            val uid = requireUserId()
            require(assignedRole in setOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER)) {
                "Only Staff, Mechanic, or Helper roles can be invited."
            }
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L))
            invRef.set(
                mapOf(
                    "garageId" to garageId,
                    "invitedBy" to uid,
                    "invitedContact" to invitedContact.trim(),
                    "assignedRole" to assignedRole.name,
                    "invitationStatus" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiresAt
                )
            ).await()
            Result.success(invRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, invRef.path)
            Result.failure(e)
        }
    }

    suspend fun revokeInvitation(invitationId: String): Result<Unit> {
        val path = "garageInvitations/$invitationId"
        return try {
            requireUserId()
            db.collection("garageInvitations").document(invitationId)
                .update(mapOf("invitationStatus" to "REVOKED"))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
