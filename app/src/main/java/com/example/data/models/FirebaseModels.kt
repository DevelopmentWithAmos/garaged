package com.example.data.models

import androidx.annotation.Keep
import com.example.core.auth.AuthorizationContext
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GarageType(val label: String) {
    CAR("Car"),
    BIKE("Bike"),
    BOTH("Both"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): GarageType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class RegistrationStatus(val label: String) {
    PENDING("Pending Review"),
    ACTIVE("Active"),
    REJECTED("Rejected"),
    SUSPENDED("Suspended");

    companion object {
        fun safeParse(raw: String?): RegistrationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class InvitationStatus(val label: String) {
    PENDING("Pending"),
    ACCEPTED("Accepted"),
    REVOKED("Revoked"),
    EXPIRED("Expired");

    companion object {
        fun safeParse(raw: String?): InvitationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val mobile: String = "",
    val role: String = "OWNER",
    val garageId: String = "",
    val active: Boolean = true,
    val emailVerified: Boolean = false,
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole
        get() = UserRole.entries.firstOrNull { it.name.equals(role, ignoreCase = true) } ?: UserRole.OWNER
}

@Keep
@IgnoreExtraProperties
data class FirestoreGarage(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val garageName: String = "",
    val garageType: String = "BOTH",
    val contactNumber: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val registrationStatus: String = "PENDING",
    val rejectionReason: String = "",
    val adminNotes: String = "",
    val email: String = "",
    val gstin: String = "",
    val businessReg: String = "",
    val workingDays: String = "Mon–Sat",
    val openingTime: String = "09:00",
    val closingTime: String = "19:00",
    val holidayNote: String = "Sunday closed",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: GarageType
        get() = GarageType.safeParse(garageType)

    val parsedStatus: RegistrationStatus
        get() = RegistrationStatus.safeParse(registrationStatus)
}

@Keep
@IgnoreExtraProperties
data class FirestoreGarageMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = "STAFF",
    val designation: String = "",
    val specialization: String = "",
    val active: Boolean = true,
    val permissions: List<String> = emptyList(),
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole
        get() = UserRole.entries.firstOrNull { it.name.equals(role, ignoreCase = true) } ?: UserRole.STAFF
}

@Keep
@IgnoreExtraProperties
data class FirestorePermissionLog(
    @DocumentId val id: String = "",
    val changedBy: String = "",
    val targetUserId: String = "",
    val targetName: String = "",
    val previousPermissions: List<String> = emptyList(),
    val updatedPermissions: List<String> = emptyList(),
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val garageId: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreGarageInvitation(
    @DocumentId val id: String = "",
    val garageId: String = "",
    val invitedBy: String = "",
    val invitedContact: String = "",
    val assignedRole: String = "MECHANIC",
    val invitationStatus: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null
) {
    val parsedRole: UserRole
        get() = UserRole.entries.firstOrNull { it.name.equals(assignedRole, ignoreCase = true) } ?: UserRole.MECHANIC

    val parsedStatus: InvitationStatus
        get() = InvitationStatus.safeParse(invitationStatus)
}

data class OwnerOnboardingDraft(
    val fullName: String = "",
    val countryCode: String = "+91",
    val mobileNumber: String = "",
    val email: String = "",
    val acceptedTerms: Boolean = false,
    val garageName: String = "",
    val garageType: GarageType = GarageType.BOTH,
    val contactNumber: String = "",
    val address: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = ""
) {
    val fullMobileWithCode: String
        get() = "${countryCode.trim()}${mobileNumber.filter { it.isDigit() }}"
}

sealed interface AuthSessionState {
    data object Initializing : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class NeedsOnboarding(
        val uid: String,
        val displayName: String,
        val email: String,
        val emailVerified: Boolean
    ) : AuthSessionState

    data class PendingApproval(
        val profile: FirestoreUserProfile,
        val garage: FirestoreGarage
    ) : AuthSessionState

    data class Rejected(
        val profile: FirestoreUserProfile,
        val garage: FirestoreGarage
    ) : AuthSessionState

    data class DisabledAccount(
        val profile: FirestoreUserProfile
    ) : AuthSessionState

    data class ActiveSession(
        val uid: String,
        val email: String,
        val emailVerified: Boolean,
        val displayName: String,
        val role: UserRole,
        val profile: FirestoreUserProfile?,
        val garage: FirestoreGarage?,
        val member: FirestoreGarageMember?,
        val authContext: AuthorizationContext,
        val isPlatformAdmin: Boolean
    ) : AuthSessionState

    data class Error(val message: String) : AuthSessionState
}
