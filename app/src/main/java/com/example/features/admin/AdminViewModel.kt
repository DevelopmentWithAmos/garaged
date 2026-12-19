package com.example.features.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.errors.toUserFriendlyMessage
import com.example.data.models.AdminDateFilter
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
import com.example.data.repositories.AdminFirebaseRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiActionState(
    val isBusy: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class AdminViewModel(
    private val repository: AdminFirebaseRepository
) : ViewModel() {

    private val _allUsers = MutableStateFlow<List<FirestoreUserProfile>>(emptyList())
    val allUsers: StateFlow<List<FirestoreUserProfile>> = _allUsers.asStateFlow()

    private val _allMembers = MutableStateFlow<List<FirestoreGarageMember>>(emptyList())
    val allMembers: StateFlow<List<FirestoreGarageMember>> = _allMembers.asStateFlow()

    private val _plans = MutableStateFlow<List<FirestoreSubscriptionPlan>>(emptyList())
    val plans: StateFlow<List<FirestoreSubscriptionPlan>> = _plans.asStateFlow()

    private val _subscriptions = MutableStateFlow<List<FirestoreSubscription>>(emptyList())
    val subscriptions: StateFlow<List<FirestoreSubscription>> = _subscriptions.asStateFlow()

    private val _payments = MutableStateFlow<List<FirestorePlatformPayment>>(emptyList())
    val payments: StateFlow<List<FirestorePlatformPayment>> = _payments.asStateFlow()

    private val _tickets = MutableStateFlow<List<FirestoreSupportTicket>>(emptyList())
    val tickets: StateFlow<List<FirestoreSupportTicket>> = _tickets.asStateFlow()

    private val _ticketReplies = MutableStateFlow<List<FirestoreTicketReply>>(emptyList())
    val ticketReplies: StateFlow<List<FirestoreTicketReply>> = _ticketReplies.asStateFlow()

    private val _announcements = MutableStateFlow<List<FirestorePlatformAnnouncement>>(emptyList())
    val announcements: StateFlow<List<FirestorePlatformAnnouncement>> = _announcements.asStateFlow()

    private val _settings = MutableStateFlow(FirestorePlatformSettings())
    val settings: StateFlow<FirestorePlatformSettings> = _settings.asStateFlow()

    private val _dateFilter = MutableStateFlow(AdminDateFilter.LAST_30)
    val dateFilter: StateFlow<AdminDateFilter> = _dateFilter.asStateFlow()

    private val _customStartMs = MutableStateFlow<Long?>(null)
    val customStartMs: StateFlow<Long?> = _customStartMs.asStateFlow()

    private val _customEndMs = MutableStateFlow<Long?>(null)
    val customEndMs: StateFlow<Long?> = _customEndMs.asStateFlow()

    private val _actionState = MutableStateFlow(AdminUiActionState())
    val actionState: StateFlow<AdminUiActionState> = _actionState.asStateFlow()

    private val activeJobs = mutableListOf<Job>()
    private var repliesJob: Job? = null
    private var startedForUid: String? = null

    fun ensureStarted(adminUid: String) {
        if (startedForUid == adminUid && activeJobs.isNotEmpty()) return
        stopStreams()
        startedForUid = adminUid

        activeJobs += viewModelScope.launch {
            repository.observeAllUsers()
                .catch { Log.w("AdminVM", "users stream error", it) }
                .collect { _allUsers.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeAllMembersAcrossGarages()
                .catch { Log.w("AdminVM", "members collectionGroup error", it) }
                .collect { _allMembers.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeSubscriptionPlans()
                .catch { Log.w("AdminVM", "plans stream error", it) }
                .collect { _plans.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeSubscriptions()
                .catch { Log.w("AdminVM", "subscriptions stream error", it) }
                .collect { _subscriptions.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observePayments()
                .catch { Log.w("AdminVM", "payments stream error", it) }
                .collect { _payments.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeSupportTickets()
                .catch { Log.w("AdminVM", "tickets stream error", it) }
                .collect { _tickets.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeAnnouncements()
                .catch { Log.w("AdminVM", "announcements stream error", it) }
                .collect { _announcements.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observePlatformSettings()
                .catch { Log.w("AdminVM", "settings stream error", it) }
                .collect { _settings.value = it }
        }
    }

    fun stopStreams() {
        activeJobs.forEach { it.cancel() }
        activeJobs.clear()
        repliesJob?.cancel()
        repliesJob = null
        startedForUid = null
    }

    fun selectTicketForReplies(ticketId: String?) {
        repliesJob?.cancel()
        if (ticketId.isNullOrBlank()) {
            _ticketReplies.value = emptyList()
            return
        }
        repliesJob = viewModelScope.launch {
            repository.observeTicketReplies(ticketId)
                .catch { Log.w("AdminVM", "replies stream error", it) }
                .collect { _ticketReplies.value = it }
        }
    }

    fun setDateFilter(filter: AdminDateFilter, customStart: Long? = null, customEnd: Long? = null) {
        _dateFilter.value = filter
        if (filter == AdminDateFilter.CUSTOM && customStart != null && customEnd != null) {
            _customStartMs.value = customStart
            _customEndMs.value = customEnd
        }
    }

    private fun runAdminTask(successMsg: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = block()
            _actionState.update {
                if (result.isSuccess) {
                    it.copy(isBusy = false, feedbackMessage = successMsg)
                } else {
                    it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
                }
            }
        }
    }

    fun updateGarageStatus(
        garageId: String,
        garageName: String,
        newStatus: RegistrationStatus,
        reason: String,
        notes: String
    ) = runAdminTask("Garage '$garageName' updated to ${newStatus.label} & logged.") {
        repository.updateGarageStatusWithNotes(garageId, garageName, newStatus, reason, notes)
    }

    fun updateUserActive(
        userId: String,
        userName: String,
        garageId: String,
        newActive: Boolean,
        adminNotes: String
    ) = runAdminTask("Account for $userName ${if (newActive) "activated" else "suspended"} & logged.") {
        repository.updateUserActiveStatus(userId, userName, garageId, newActive, adminNotes)
    }

    fun savePlan(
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
    ) {
        if (planName.trim().length < 2) {
            _actionState.update { it.copy(errorMessage = "Enter a valid plan name (at least 2 characters).") }
            return
        }
        runAdminTask("Subscription plan '${planName.trim()}' saved & logged.") {
            repository.saveSubscriptionPlan(
                existingPlanId, planName, monthlyPrice, yearlyPrice, currency,
                trialDays, maxBranches, maxStaff, maxMechanics, maxHelpers,
                storageLimitMb, features, active
            )
        }
    }

    fun assignSubscription(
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
    ) = runAdminTask("Subscription updated for '$garageName' & logged.") {
        repository.assignOrUpdateSubscription(
            existingSubId, garageId, garageName, ownerId, planId,
            planName, billingCycle, status, paymentStatus, durationDays
        )
    }

    fun createAnnouncement(
        title: String,
        message: String,
        type: AnnouncementType,
        audience: AnnouncementAudience,
        targetPlanName: String,
        mode: AnnouncementDeliveryMode,
        scheduledFor: Timestamp?
    ) {
        if (title.trim().length < 3 || message.trim().length < 5) {
            _actionState.update { it.copy(errorMessage = "Title (3+ chars) and message (5+ chars) are required.") }
            return
        }
        runAdminTask("Announcement queued for backend FCM delivery & logged.") {
            repository.createAnnouncement(title, message, type, audience, targetPlanName, mode, scheduledFor)
        }
    }

    fun updateTicket(
        ticketId: String,
        garageId: String,
        subject: String,
        priority: TicketPriority,
        status: TicketStatus,
        assignedTo: String,
        internalNotes: String
    ) = runAdminTask("Support ticket updated & logged.") {
        repository.updateSupportTicketAsAdmin(ticketId, garageId, subject, priority, status, assignedTo, internalNotes)
    }

    fun sendTicketReply(
        ticketId: String,
        authorName: String,
        authorRole: String,
        body: String
    ) {
        if (body.trim().isBlank()) return
        runAdminTask("Reply posted to ticket thread.") {
            repository.addTicketReply(ticketId, authorName, authorRole, body)
        }
    }

    fun submitSupportTicketFromUser(
        garageId: String,
        garageName: String,
        submittedByName: String,
        submittedByRole: String,
        subject: String,
        message: String,
        priority: TicketPriority
    ) {
        if (subject.trim().length < 3 || message.trim().length < 5) {
            _actionState.update { it.copy(errorMessage = "Provide a subject (3+ chars) and message (5+ chars).") }
            return
        }
        runAdminTask("Support request submitted to platform team.") {
            repository.submitSupportTicket(garageId, garageName, submittedByName, submittedByRole, subject, message, priority)
        }
    }

    fun saveSettings(settings: FirestorePlatformSettings) =
        runAdminTask("Platform settings saved & audit logged.") {
            repository.savePlatformSettings(settings)
        }

    fun clearFeedback() {
        _actionState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopStreams()
    }
}
