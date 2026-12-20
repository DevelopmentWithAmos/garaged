package com.example.features.authentication

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.auth.AuthorizationContext
import com.example.core.auth.Permission
import com.example.core.auth.RolePermissionPolicy
import com.example.core.errors.toUserFriendlyMessage
import com.example.data.models.AuthSessionState
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvitation
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePermissionLog
import com.example.data.models.OwnerOnboardingDraft
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
import com.example.data.repositories.GarageFlowFirebaseRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private val PLATFORM_ADMIN_EMAILS = setOf(
    "builtbiamos@gmail.com",
    "amosanand871@gmail.com"
)

data class AuthUiActionState(
    val rememberSession: Boolean = true,
    val isSubmittingOnboarding: Boolean = false,
    val isRefreshingStatus: Boolean = false,
    val isSendingVerification: Boolean = false,
    val isUpdatingGarage: Boolean = false,
    val isCreatingInvite: Boolean = false,
    val isSavingPermissions: Boolean = false,
    val isAddingMember: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class AuthViewModel(
    private val repository: GarageFlowFirebaseRepository,
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Initializing)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    private val _actionState = MutableStateFlow(AuthUiActionState())
    val actionState: StateFlow<AuthUiActionState> = _actionState.asStateFlow()

    private val _adminGarages = MutableStateFlow<List<FirestoreGarage>>(emptyList())
    val adminGarages: StateFlow<List<FirestoreGarage>> = _adminGarages.asStateFlow()

    private val _garageMembers = MutableStateFlow<List<FirestoreGarageMember>>(emptyList())
    val garageMembers: StateFlow<List<FirestoreGarageMember>> = _garageMembers.asStateFlow()

    private val _permissionLogs = MutableStateFlow<List<FirestorePermissionLog>>(emptyList())
    val permissionLogs: StateFlow<List<FirestorePermissionLog>> = _permissionLogs.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<FirestoreAuditLog>>(emptyList())
    val auditLogs: StateFlow<List<FirestoreAuditLog>> = _auditLogs.asStateFlow()

    private val _invitations = MutableStateFlow<List<FirestoreGarageInvitation>>(emptyList())
    val invitations: StateFlow<List<FirestoreGarageInvitation>> = _invitations.asStateFlow()

    private val activeJobs = mutableListOf<Job>()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        resolveSession(firebaseAuth.currentUser)
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    private fun cancelStreams() {
        activeJobs.forEach { it.cancel() }
        activeJobs.clear()
    }

    private fun isPlatformAdmin(user: FirebaseUser): Boolean {
        val email = user.email?.lowercase() ?: return false
        return user.isEmailVerified && email in PLATFORM_ADMIN_EMAILS
    }

    fun resolveSession(user: FirebaseUser? = auth.currentUser) {
        cancelStreams()
        if (user == null) {
            _adminGarages.value = emptyList()
            _garageMembers.value = emptyList()
            _permissionLogs.value = emptyList()
            _auditLogs.value = emptyList()
            _invitations.value = emptyList()
            _sessionState.value = AuthSessionState.Unauthenticated
            return
        }

        val uid = user.uid
        val adminFlag = isPlatformAdmin(user)

        viewModelScope.launch {
            _sessionState.value = AuthSessionState.Initializing
            val profileResult = repository.fetchUserProfileOnce(uid)
            val profile = profileResult.getOrNull()

            if (profileResult.isFailure && !adminFlag) {
                _sessionState.value = AuthSessionState.Error(
                    toUserFriendlyMessage(profileResult.exceptionOrNull() ?: Exception())
                )
                return@launch
            }

            if (profile == null) {
                if (adminFlag) {
                    val authCtx = AuthorizationContext(
                        uid = uid,
                        role = UserRole.ADMIN,
                        garageId = null,
                        active = true,
                        permissions = RolePermissionPolicy.defaultsFor(UserRole.ADMIN),
                        isPlatformAdmin = true
                    )
                    startAdminStreams(uid)
                    _sessionState.value = AuthSessionState.ActiveSession(
                        uid = uid,
                        email = user.email.orEmpty(),
                        emailVerified = user.isEmailVerified,
                        displayName = user.displayName ?: "Platform Admin",
                        role = UserRole.ADMIN,
                        profile = null,
                        garage = null,
                        member = null,
                        authContext = authCtx,
                        isPlatformAdmin = true
                    )
                } else {
                    _sessionState.value = AuthSessionState.NeedsOnboarding(
                        uid = uid,
                        displayName = user.displayName.orEmpty(),
                        email = user.email.orEmpty(),
                        emailVerified = user.isEmailVerified
                    )
                }
                return@launch
            }

            if (!profile.active) {
                _sessionState.value = AuthSessionState.DisabledAccount(profile)
                return@launch
            }

            val garage = repository.fetchGarageOnce(profile.garageId).getOrNull()
            val member = if (profile.garageId.isNotBlank()) {
                repository.fetchMemberOnce(profile.garageId, uid).getOrNull()
            } else null

            if (member != null && !member.active && !adminFlag) {
                _sessionState.value = AuthSessionState.DisabledAccount(profile)
                return@launch
            }

            if (adminFlag || profile.parsedRole == UserRole.ADMIN) {
                val authCtx = AuthorizationContext(
                    uid = uid,
                    role = UserRole.ADMIN,
                    garageId = garage?.id,
                    active = true,
                    permissions = RolePermissionPolicy.defaultsFor(UserRole.ADMIN),
                    isPlatformAdmin = adminFlag
                )
                startAdminStreams(uid)
                if (garage != null) {
                    startOwnerGarageStreams(garage.id, uid, isPlatformAdmin = adminFlag)
                }
                _sessionState.value = AuthSessionState.ActiveSession(
                    uid = uid,
                    email = profile.email.ifBlank { user.email.orEmpty() },
                    emailVerified = user.isEmailVerified,
                    displayName = profile.fullName.ifBlank { user.displayName ?: "Platform Admin" },
                    role = UserRole.ADMIN,
                    profile = profile,
                    garage = garage,
                    member = member,
                    authContext = authCtx,
                    isPlatformAdmin = adminFlag
                )
                return@launch
            }

            if (garage == null) {
                _sessionState.value = AuthSessionState.NeedsOnboarding(
                    uid = uid,
                    displayName = profile.fullName.ifBlank { user.displayName.orEmpty() },
                    email = profile.email.ifBlank { user.email.orEmpty() },
                    emailVerified = user.isEmailVerified
                )
                return@launch
            }

            when (garage.parsedStatus) {
                RegistrationStatus.PENDING -> _sessionState.value = AuthSessionState.PendingApproval(profile, garage)
                RegistrationStatus.REJECTED,
                RegistrationStatus.SUSPENDED -> _sessionState.value = AuthSessionState.Rejected(profile, garage)
                RegistrationStatus.ACTIVE -> {
                    val effectiveRole = member?.parsedRole ?: profile.parsedRole
                    val effectivePermissions = RolePermissionPolicy.sanitizeEffectivePermissions(
                        role = effectiveRole,
                        storedKeys = member?.permissions
                    )
                    val authCtx = AuthorizationContext(
                        uid = uid,
                        role = effectiveRole,
                        garageId = garage.id,
                        active = profile.active && (member?.active ?: true),
                        permissions = effectivePermissions,
                        isPlatformAdmin = false
                    )
                    if (effectiveRole == UserRole.OWNER) {
                        startOwnerGarageStreams(garage.id, uid, isPlatformAdmin = false)
                    }
                    _sessionState.value = AuthSessionState.ActiveSession(
                        uid = uid,
                        email = profile.email.ifBlank { user.email.orEmpty() },
                        emailVerified = user.isEmailVerified,
                        displayName = profile.fullName.ifBlank { user.displayName ?: effectiveRole.displayName },
                        role = effectiveRole,
                        profile = profile,
                        garage = garage,
                        member = member,
                        authContext = authCtx,
                        isPlatformAdmin = false
                    )
                }
            }
        }
    }

    private fun startAdminStreams(uid: String) {
        activeJobs += viewModelScope.launch {
            repository.observeAllGaragesForAdmin()
                .catch { Log.w("AuthVM", "Admin garages stream error", it) }
                .collect { _adminGarages.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeAuditLogs(uid, isPlatformAdmin = true)
                .catch { Log.w("AuthVM", "Audit logs stream error", it) }
                .collect { _auditLogs.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeMyInvitations(uid)
                .catch { Log.w("AuthVM", "Invitations stream error", it) }
                .collect { _invitations.value = it }
        }
    }

    private fun startOwnerGarageStreams(garageId: String, uid: String, isPlatformAdmin: Boolean) {
        activeJobs += viewModelScope.launch {
            repository.observeGarageMembers(garageId)
                .catch { Log.w("AuthVM", "Members stream error", it) }
                .collect { _garageMembers.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observePermissionLogs(garageId)
                .catch { Log.w("AuthVM", "Permission logs stream error", it) }
                .collect { _permissionLogs.value = it }
        }
        if (!isPlatformAdmin) {
            activeJobs += viewModelScope.launch {
                repository.observeMyInvitations(uid)
                    .catch { Log.w("AuthVM", "Invitations stream error", it) }
                    .collect { _invitations.value = it }
            }
            activeJobs += viewModelScope.launch {
                repository.observeAuditLogs(uid, isPlatformAdmin = false)
                    .catch { Log.w("AuthVM", "Owner audit logs stream error", it) }
                    .collect { _auditLogs.value = it }
            }
        }
    }

    fun setRememberSession(enabled: Boolean) {
        _actionState.update { it.copy(rememberSession = enabled) }
    }

    fun submitOwnerOnboarding(draft: OwnerOnboardingDraft) {
        viewModelScope.launch {
            _actionState.update { it.copy(isSubmittingOnboarding = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.submitOwnerOnboarding(draft)
            if (result.isSuccess) {
                _actionState.update { it.copy(isSubmittingOnboarding = false, feedbackMessage = "Garage registration submitted for review.") }
                resolveSession(auth.currentUser)
            } else {
                _actionState.update { it.copy(isSubmittingOnboarding = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception())) }
            }
        }
    }

    fun refreshSessionAndVerification() {
        viewModelScope.launch {
            val user = auth.currentUser ?: run {
                _sessionState.value = AuthSessionState.Unauthenticated
                return@launch
            }
            _actionState.update { it.copy(isRefreshingStatus = true, errorMessage = null) }
            try {
                user.reload().await()
                val existingProfile = (_sessionState.value as? AuthSessionState.PendingApproval)?.profile
                if (existingProfile != null && existingProfile.emailVerified != user.isEmailVerified) {
                    repository.syncEmailVerifiedFlag(user.uid, user.isEmailVerified)
                }
                resolveSession(auth.currentUser)
                _actionState.update { it.copy(isRefreshingStatus = false, feedbackMessage = "Account status refreshed.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _actionState.update { it.copy(isRefreshingStatus = false, errorMessage = toUserFriendlyMessage(e)) }
            }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            val user = auth.currentUser ?: return@launch
            if (user.isEmailVerified) {
                _actionState.update { it.copy(feedbackMessage = "Your email is already verified by Google.") }
                return@launch
            }
            _actionState.update { it.copy(isSendingVerification = true, errorMessage = null) }
            try {
                user.sendEmailVerification().await()
                _actionState.update { it.copy(isSendingVerification = false, feedbackMessage = "Verification email sent.") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _actionState.update { it.copy(isSendingVerification = false, errorMessage = toUserFriendlyMessage(e)) }
            }
        }
    }

    fun setGarageApprovalStatus(garageId: String, status: RegistrationStatus, garageName: String = garageId) {
        viewModelScope.launch {
            _actionState.update { it.copy(isUpdatingGarage = true, errorMessage = null) }
            val result = repository.updateGarageStatusAsAdmin(garageId, status, garageName)
            _actionState.update {
                if (result.isSuccess) {
                    it.copy(isUpdatingGarage = false, feedbackMessage = "Garage marked as ${status.label}.")
                } else {
                    it.copy(isUpdatingGarage = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
                }
            }
        }
    }

    fun addMember(
        garageId: String,
        fullName: String,
        email: String,
        role: UserRole,
        designation: String,
        specialization: String
    ) {
        if (fullName.trim().length < 2 || !email.contains("@")) {
            _actionState.update { it.copy(errorMessage = "Enter a valid name and email address.") }
            return
        }
        viewModelScope.launch {
            _actionState.update { it.copy(isAddingMember = true, errorMessage = null) }
            val result = repository.addGarageMemberRecord(garageId, fullName, email, role, designation, specialization)
            _actionState.update {
                if (result.isSuccess) {
                    it.copy(isAddingMember = false, feedbackMessage = "Added ${role.displayName} ${fullName.trim()}.")
                } else {
                    it.copy(isAddingMember = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
                }
            }
        }
    }

    fun saveMemberPermissions(
        garageId: String,
        member: FirestoreGarageMember,
        designation: String,
        specialization: String,
        active: Boolean,
        permissions: Set<Permission>,
        reason: String
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isSavingPermissions = true, errorMessage = null) }
            val result = repository.updateMemberPermissions(
                garageId = garageId,
                targetMember = member,
                newDesignation = designation,
                newSpecialization = specialization,
                newActive = active,
                newPermissions = permissions,
                reason = reason
            )
            _actionState.update {
                if (result.isSuccess) {
                    it.copy(isSavingPermissions = false, feedbackMessage = "Permissions saved & logged for ${member.fullName}.")
                } else {
                    it.copy(isSavingPermissions = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
                }
            }
        }
    }

    fun createStaffInvite(garageId: String, contact: String, role: UserRole) {
        if (contact.trim().length < 5) {
            _actionState.update { it.copy(errorMessage = "Enter a valid email or mobile number.") }
            return
        }
        viewModelScope.launch {
            _actionState.update { it.copy(isCreatingInvite = true, errorMessage = null) }
            val result = repository.createInvitation(garageId, contact, role)
            _actionState.update {
                if (result.isSuccess) {
                    it.copy(isCreatingInvite = false, feedbackMessage = "Invitation sent for ${role.displayName}.")
                } else {
                    it.copy(isCreatingInvite = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
                }
            }
        }
    }

    fun revokeInvite(invitationId: String) {
        viewModelScope.launch {
            val result = repository.revokeInvitation(invitationId)
            _actionState.update {
                if (result.isSuccess) it.copy(feedbackMessage = "Invitation revoked.")
                else it.copy(errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
            }
        }
    }

    fun clearFeedback() {
        _actionState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        cancelStreams()
        auth.removeAuthStateListener(authStateListener)
    }
}
