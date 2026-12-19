package com.example.features.owner

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.errors.toUserFriendlyMessage
import com.example.data.models.CommunicationChannel
import com.example.data.models.CsvCustomerCandidate
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCommunicationLog
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreCustomerFollowUp
import com.example.data.models.FirestoreCustomerNote
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageExpense
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreOwnerNotification
import com.example.data.models.FirestoreOwnerPreferences
import com.example.data.models.FirestoreSparePart
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.DamageMarker
import com.example.data.models.FirestoreOdometerEntry
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FirestoreVehicleCheckIn
import com.example.data.models.FirestoreVehicleInspection
import com.example.data.models.FirestoreVehicleReminder
import com.example.data.models.FollowUpCategory
import com.example.data.models.JobCardStatus
import com.example.data.models.OwnerDateRange
import com.example.data.models.ReminderType
import com.example.data.models.VehicleCheckInStatus
import com.example.data.models.ApprovalMethod
import com.example.data.models.EstimateApprovalStatus
import com.example.data.models.EstimateLabourItem
import com.example.data.models.EstimateOtherCharge
import com.example.data.models.EstimatePartItem
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreInspectionTemplate
import com.example.data.models.FirestoreJobApproval
import com.example.data.models.FirestoreJobEstimate
import com.example.data.models.FirestoreJobInspection
import com.example.data.models.FirestoreJobStatusEntry
import com.example.data.models.FirestorePartRequest
import com.example.data.models.FirestoreQualityCheck
import com.example.data.models.FirestoreRepairTask
import com.example.data.models.JobChecklistEntry
import com.example.data.models.JobComplaint
import com.example.data.models.JobPriority
import com.example.data.models.PartRequestStatus
import com.example.data.models.VehiclePhotoReference
import com.example.data.models.FirestoreServiceCategory
import com.example.data.models.FirestoreServiceItem
import com.example.data.models.FirestoreServicePackage
import com.example.data.models.FirestoreServicePriceHistory
import com.example.data.models.JobCardServiceSnapshot
import com.example.data.models.PackageIncludedServiceSnapshot
import com.example.data.models.ServiceDiscountType
import com.example.data.models.ServiceRequiredPart
import com.example.data.repositories.OwnerFirebaseRepository
import com.example.data.repositories.bulkUpdateServicePrices
import com.example.data.repositories.deleteUnusedServiceCategory
import com.example.data.repositories.observeServiceCategories
import com.example.data.repositories.observeServicePackages
import com.example.data.repositories.observeServicePriceHistory
import com.example.data.repositories.observeServices
import com.example.data.repositories.saveServiceCategory
import com.example.data.repositories.saveServiceItem
import com.example.data.repositories.saveServicePackage
import com.example.data.repositories.seedPredefinedServiceCategories
import com.example.data.repositories.setServiceArchived
import com.example.data.repositories.setServiceCategoryArchived
import com.example.data.repositories.setServicePackageArchived
import com.example.data.repositories.updateJobCardServices
import com.example.data.repositories.updateServicePrice
import com.example.data.repositories.addJobCardPhotoReference
import com.example.data.repositories.correctJobCardCustomer
import com.example.data.repositories.createJobCardFull
import com.example.data.repositories.observeInspectionTemplate
import com.example.data.repositories.observeJobApprovals
import com.example.data.repositories.observeJobEstimates
import com.example.data.repositories.observeJobInspections
import com.example.data.repositories.observeJobPartRequests
import com.example.data.repositories.observeJobQualityChecks
import com.example.data.repositories.observeJobStatusHistory
import com.example.data.repositories.observeRepairTasks
import com.example.data.repositories.processPartRequestTransaction
import com.example.data.repositories.recordJobApproval
import com.example.data.repositories.recordPartUsage
import com.example.data.repositories.requestAdditionalWork
import com.example.data.repositories.requestSparePart
import com.example.data.repositories.saveInspectionTemplate
import com.example.data.repositories.saveJobEstimateRevision
import com.example.data.repositories.saveJobInspection
import com.example.data.repositories.saveQualityCheck
import com.example.data.repositories.saveRepairTask
import com.example.data.repositories.setRepairTaskCompleted
import com.example.data.repositories.transitionJobCardStatus
import com.example.data.repositories.updateJobCardAssignments
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OwnerUiActionState(
    val isBusy: Boolean = false,
    val isRefreshing: Boolean = false,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class OwnerViewModel(
    private val repository: OwnerFirebaseRepository
) : ViewModel() {

    private val _branches = MutableStateFlow<List<FirestoreBranch>>(emptyList())
    val branches: StateFlow<List<FirestoreBranch>> = _branches.asStateFlow()

    private val _customers = MutableStateFlow<List<FirestoreCustomer>>(emptyList())
    val customers: StateFlow<List<FirestoreCustomer>> = _customers.asStateFlow()

    private val _vehicles = MutableStateFlow<List<FirestoreVehicle>>(emptyList())
    val vehicles: StateFlow<List<FirestoreVehicle>> = _vehicles.asStateFlow()

    private val _jobCards = MutableStateFlow<List<FirestoreJobCard>>(emptyList())
    val jobCards: StateFlow<List<FirestoreJobCard>> = _jobCards.asStateFlow()

    private val _parts = MutableStateFlow<List<FirestoreSparePart>>(emptyList())
    val parts: StateFlow<List<FirestoreSparePart>> = _parts.asStateFlow()

    private val _invoices = MutableStateFlow<List<FirestoreGarageInvoice>>(emptyList())
    val invoices: StateFlow<List<FirestoreGarageInvoice>> = _invoices.asStateFlow()

    private val _expenses = MutableStateFlow<List<FirestoreGarageExpense>>(emptyList())
    val expenses: StateFlow<List<FirestoreGarageExpense>> = _expenses.asStateFlow()

    private val _notifications = MutableStateFlow<List<FirestoreOwnerNotification>>(emptyList())
    val notifications: StateFlow<List<FirestoreOwnerNotification>> = _notifications.asStateFlow()

    private val _preferences = MutableStateFlow(FirestoreOwnerPreferences())
    val preferences: StateFlow<FirestoreOwnerPreferences> = _preferences.asStateFlow()

    private val _subscription = MutableStateFlow<FirestoreSubscription?>(null)
    val subscription: StateFlow<FirestoreSubscription?> = _subscription.asStateFlow()

    private val _plans = MutableStateFlow<List<FirestoreSubscriptionPlan>>(emptyList())
    val plans: StateFlow<List<FirestoreSubscriptionPlan>> = _plans.asStateFlow()

    private val _customerNotes = MutableStateFlow<List<FirestoreCustomerNote>>(emptyList())
    val customerNotes: StateFlow<List<FirestoreCustomerNote>> = _customerNotes.asStateFlow()

    private val _customerFollowUps = MutableStateFlow<List<FirestoreCustomerFollowUp>>(emptyList())
    val customerFollowUps: StateFlow<List<FirestoreCustomerFollowUp>> = _customerFollowUps.asStateFlow()

    private val _communicationLogs = MutableStateFlow<List<FirestoreCommunicationLog>>(emptyList())
    val communicationLogs: StateFlow<List<FirestoreCommunicationLog>> = _communicationLogs.asStateFlow()

    private val _vehicleCheckIns = MutableStateFlow<List<FirestoreVehicleCheckIn>>(emptyList())
    val vehicleCheckIns: StateFlow<List<FirestoreVehicleCheckIn>> = _vehicleCheckIns.asStateFlow()

    private val _vehicleInspections = MutableStateFlow<List<FirestoreVehicleInspection>>(emptyList())
    val vehicleInspections: StateFlow<List<FirestoreVehicleInspection>> = _vehicleInspections.asStateFlow()

    private val _vehicleOdometerHistory = MutableStateFlow<List<FirestoreOdometerEntry>>(emptyList())
    val vehicleOdometerHistory: StateFlow<List<FirestoreOdometerEntry>> = _vehicleOdometerHistory.asStateFlow()

    private val _vehicleReminders = MutableStateFlow<List<FirestoreVehicleReminder>>(emptyList())
    val vehicleReminders: StateFlow<List<FirestoreVehicleReminder>> = _vehicleReminders.asStateFlow()

    // Prompt 08 Job Card Detail Flows
    private val _inspectionTemplate = MutableStateFlow(FirestoreInspectionTemplate())
    val inspectionTemplate: StateFlow<FirestoreInspectionTemplate> = _inspectionTemplate.asStateFlow()

    private val _jobInspections = MutableStateFlow<List<FirestoreJobInspection>>(emptyList())
    val jobInspections: StateFlow<List<FirestoreJobInspection>> = _jobInspections.asStateFlow()

    private val _jobEstimates = MutableStateFlow<List<FirestoreJobEstimate>>(emptyList())
    val jobEstimates: StateFlow<List<FirestoreJobEstimate>> = _jobEstimates.asStateFlow()

    private val _jobApprovals = MutableStateFlow<List<FirestoreJobApproval>>(emptyList())
    val jobApprovals: StateFlow<List<FirestoreJobApproval>> = _jobApprovals.asStateFlow()

    private val _jobTasks = MutableStateFlow<List<FirestoreRepairTask>>(emptyList())
    val jobTasks: StateFlow<List<FirestoreRepairTask>> = _jobTasks.asStateFlow()

    private val _jobStatusHistory = MutableStateFlow<List<FirestoreJobStatusEntry>>(emptyList())
    val jobStatusHistory: StateFlow<List<FirestoreJobStatusEntry>> = _jobStatusHistory.asStateFlow()

    private val _jobPartRequests = MutableStateFlow<List<FirestorePartRequest>>(emptyList())
    val jobPartRequests: StateFlow<List<FirestorePartRequest>> = _jobPartRequests.asStateFlow()

    private val _jobQualityChecks = MutableStateFlow<List<FirestoreQualityCheck>>(emptyList())
    val jobQualityChecks: StateFlow<List<FirestoreQualityCheck>> = _jobQualityChecks.asStateFlow()

    // Prompt 09 Service Management Flows
    private val _serviceCategories = MutableStateFlow<List<FirestoreServiceCategory>>(emptyList())
    val serviceCategories: StateFlow<List<FirestoreServiceCategory>> = _serviceCategories.asStateFlow()

    private val _services = MutableStateFlow<List<FirestoreServiceItem>>(emptyList())
    val services: StateFlow<List<FirestoreServiceItem>> = _services.asStateFlow()

    private val _servicePackages = MutableStateFlow<List<FirestoreServicePackage>>(emptyList())
    val servicePackages: StateFlow<List<FirestoreServicePackage>> = _servicePackages.asStateFlow()

    private val _servicePriceHistory = MutableStateFlow<List<FirestoreServicePriceHistory>>(emptyList())
    val servicePriceHistory: StateFlow<List<FirestoreServicePriceHistory>> = _servicePriceHistory.asStateFlow()

    private val _actionState = MutableStateFlow(OwnerUiActionState())
    val actionState: StateFlow<OwnerUiActionState> = _actionState.asStateFlow()

    private val activeJobs = mutableListOf<Job>()
    private val customerDetailJobs = mutableListOf<Job>()
    private val vehicleDetailJobs = mutableListOf<Job>()
    private val jobCardDetailJobs = mutableListOf<Job>()
    private var startedGarageId: String? = null

    fun ensureStarted(garageId: String, ownerUid: String, forceRestart: Boolean = false) {
        if (!forceRestart && startedGarageId == garageId && activeJobs.isNotEmpty()) return
        stopStreams()
        startedGarageId = garageId

        activeJobs += viewModelScope.launch {
            repository.observeBranches(garageId).catch { Log.w("OwnerVM", "branches err", it) }.collect { _branches.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeCustomers(garageId).catch { Log.w("OwnerVM", "customers err", it) }.collect { _customers.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeVehicles(garageId).catch { Log.w("OwnerVM", "vehicles err", it) }.collect { _vehicles.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeJobCards(garageId).catch { Log.w("OwnerVM", "jobCards err", it) }.collect { _jobCards.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeParts(garageId).catch { Log.w("OwnerVM", "parts err", it) }.collect { _parts.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeInvoices(garageId).catch { Log.w("OwnerVM", "invoices err", it) }.collect { _invoices.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeExpenses(garageId).catch { Log.w("OwnerVM", "expenses err", it) }.collect { _expenses.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeNotifications(garageId).catch { Log.w("OwnerVM", "notifs err", it) }.collect { _notifications.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observePreferences(garageId).catch { Log.w("OwnerVM", "prefs err", it) }.collect { _preferences.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeMySubscription(ownerUid).catch { Log.w("OwnerVM", "sub err", it) }.collect { _subscription.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeAvailablePlans().catch { Log.w("OwnerVM", "plans err", it) }.collect { _plans.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeVehicleCheckIns(garageId).catch { Log.w("OwnerVM", "checkIns err", it) }.collect { _vehicleCheckIns.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeInspectionTemplate(garageId).catch { Log.w("OwnerVM", "tmpl err", it) }.collect { _inspectionTemplate.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeServiceCategories(garageId).catch { Log.w("OwnerVM", "srvCat err", it) }.collect { _serviceCategories.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeServices(garageId).catch { Log.w("OwnerVM", "services err", it) }.collect { _services.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeServicePackages(garageId).catch { Log.w("OwnerVM", "srvPkg err", it) }.collect { _servicePackages.value = it }
        }
        activeJobs += viewModelScope.launch {
            repository.observeServicePriceHistory(garageId).catch { Log.w("OwnerVM", "srvHist err", it) }.collect { _servicePriceHistory.value = it }
        }
    }

    fun refresh(garageId: String, ownerUid: String) {
        _actionState.update { it.copy(isRefreshing = true) }
        ensureStarted(garageId, ownerUid, forceRestart = true)
        _actionState.update { it.copy(isRefreshing = false, feedbackMessage = "Dashboard synced with Firestore.") }
    }

    fun stopStreams() {
        activeJobs.forEach { it.cancel() }
        activeJobs.clear()
        stopCustomerDetailStreams()
        stopVehicleDetailStreams()
        stopJobCardDetailStreams()
        startedGarageId = null
    }

    fun observeCustomerDetails(garageId: String, customerId: String) {
        stopCustomerDetailStreams()
        if (garageId.isBlank() || customerId.isBlank()) return
        customerDetailJobs += viewModelScope.launch {
            repository.observeCustomerNotes(garageId, customerId).catch { Log.w("OwnerVM", "notes err", it) }.collect { _customerNotes.value = it }
        }
        customerDetailJobs += viewModelScope.launch {
            repository.observeCustomerFollowUps(garageId, customerId).catch { Log.w("OwnerVM", "followUps err", it) }.collect { _customerFollowUps.value = it }
        }
        customerDetailJobs += viewModelScope.launch {
            repository.observeCommunicationLogs(garageId, customerId).catch { Log.w("OwnerVM", "commLogs err", it) }.collect { _communicationLogs.value = it }
        }
    }

    fun stopCustomerDetailStreams() {
        customerDetailJobs.forEach { it.cancel() }
        customerDetailJobs.clear()
        _customerNotes.value = emptyList()
        _customerFollowUps.value = emptyList()
        _communicationLogs.value = emptyList()
    }

    fun observeVehicleDetails(garageId: String, vehicleId: String) {
        stopVehicleDetailStreams()
        if (garageId.isBlank() || vehicleId.isBlank()) return
        vehicleDetailJobs += viewModelScope.launch {
            repository.observeVehicleInspections(garageId, vehicleId).catch { Log.w("OwnerVM", "insp err", it) }.collect { _vehicleInspections.value = it }
        }
        vehicleDetailJobs += viewModelScope.launch {
            repository.observeVehicleOdometerHistory(garageId, vehicleId).catch { Log.w("OwnerVM", "odo err", it) }.collect { _vehicleOdometerHistory.value = it }
        }
        vehicleDetailJobs += viewModelScope.launch {
            repository.observeVehicleReminders(garageId, vehicleId).catch { Log.w("OwnerVM", "rem err", it) }.collect { _vehicleReminders.value = it }
        }
    }

    fun stopVehicleDetailStreams() {
        vehicleDetailJobs.forEach { it.cancel() }
        vehicleDetailJobs.clear()
        _vehicleInspections.value = emptyList()
        _vehicleOdometerHistory.value = emptyList()
        _vehicleReminders.value = emptyList()
    }

    fun observeJobCardDetails(garageId: String, jobId: String) {
        stopJobCardDetailStreams()
        if (garageId.isBlank() || jobId.isBlank()) return
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeJobInspections(garageId, jobId).catch { Log.w("OwnerVM", "jInsp err", it) }.collect { _jobInspections.value = it }
        }
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeJobEstimates(garageId, jobId).catch { Log.w("OwnerVM", "jEst err", it) }.collect { _jobEstimates.value = it }
        }
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeJobApprovals(garageId, jobId).catch { Log.w("OwnerVM", "jApp err", it) }.collect { _jobApprovals.value = it }
        }
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeRepairTasks(garageId, jobId).catch { Log.w("OwnerVM", "jTask err", it) }.collect { _jobTasks.value = it }
        }
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeJobStatusHistory(garageId, jobId).catch { Log.w("OwnerVM", "jHist err", it) }.collect { _jobStatusHistory.value = it }
        }
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeJobPartRequests(garageId, jobId).catch { Log.w("OwnerVM", "jPart err", it) }.collect { _jobPartRequests.value = it }
        }
        jobCardDetailJobs += viewModelScope.launch {
            repository.observeJobQualityChecks(garageId, jobId).catch { Log.w("OwnerVM", "jQc err", it) }.collect { _jobQualityChecks.value = it }
        }
    }

    fun stopJobCardDetailStreams() {
        jobCardDetailJobs.forEach { it.cancel() }
        jobCardDetailJobs.clear()
        _jobInspections.value = emptyList()
        _jobEstimates.value = emptyList()
        _jobApprovals.value = emptyList()
        _jobTasks.value = emptyList()
        _jobStatusHistory.value = emptyList()
        _jobPartRequests.value = emptyList()
        _jobQualityChecks.value = emptyList()
    }

    private fun runOwnerTask(successMsg: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = block()
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = successMsg)
                else it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
            }
        }
    }

    fun updateGarageProfile(garage: FirestoreGarage) =
        runOwnerTask("Garage profile updated & logged.") { repository.updateGarageProfile(garage) }

    fun saveBranch(
        garageId: String,
        existingId: String?,
        name: String,
        code: String,
        address: String,
        city: String,
        contactNumber: String,
        active: Boolean,
        staffIds: List<String>,
        mechanicIds: List<String>
    ) = runOwnerTask("Branch '$name' saved & logged.") {
        repository.saveBranch(garageId, existingId, name, code, address, city, contactNumber, active, staffIds, mechanicIds)
    }

    fun addCustomer(garageId: String, branchId: String, name: String, phone: String, email: String, address: String, notes: String) =
        runOwnerTask("Customer '$name' added.") { repository.addCustomer(garageId, branchId, name, phone, email, address, notes) }

    fun addVehicle(
        garageId: String, branchId: String, customerId: String, customerName: String,
        regNumber: String, makeModel: String, vehicleType: String, fuelType: String, year: String, odometer: Long
    ) = runOwnerTask("Vehicle '${regNumber.uppercase()}' registered.") {
        repository.addVehicle(garageId, branchId, customerId, customerName, regNumber, makeModel, vehicleType, fuelType, year, odometer)
    }

    fun createJobCard(
        garageId: String, branchId: String, vehicleId: String, vehicleReg: String,
        customerId: String, customerName: String, mechanicId: String, mechanicName: String,
        complaint: String, labourAmount: Double, partsAmount: Double, dueDateMs: Long
    ) = runOwnerTask("Job card opened for ${vehicleReg.uppercase()}.") {
        repository.createJobCard(garageId, branchId, vehicleId, vehicleReg, customerId, customerName, mechanicId, mechanicName, complaint, labourAmount, partsAmount, dueDateMs)
    }

    fun updateJobCardStatus(garageId: String, jobId: String, vehicleReg: String, status: JobCardStatus, approveAdditional: Boolean? = null) =
        runOwnerTask("Job card $vehicleReg set to ${status.label}.") {
            repository.updateJobCardStatus(garageId, jobId, vehicleReg, status, approveAdditional)
        }

    fun savePart(
        garageId: String, branchId: String, existingId: String?, partName: String, sku: String,
        category: String, quantity: Long, minStock: Long, unitCost: Double, sellingPrice: Double
    ) = runOwnerTask("Spare part '$partName' saved.") {
        repository.saveSparePart(garageId, branchId, existingId, partName, sku, category, quantity, minStock, unitCost, sellingPrice)
    }

    fun createInvoice(
        garageId: String, branchId: String, jobCardId: String, customerId: String, customerName: String,
        vehicleReg: String, labour: Double, parts: Double, discount: Double, tax: Double, collected: Double
    ) = runOwnerTask("Invoice created for $vehicleReg.") {
        repository.createInvoice(garageId, branchId, jobCardId, customerId, customerName, vehicleReg, labour, parts, discount, tax, collected)
    }

    fun recordPayment(garageId: String, invoice: FirestoreGarageInvoice, amount: Double) =
        runOwnerTask("Payment recorded on ${invoice.vehicleReg}.") {
            repository.recordInvoicePayment(garageId, invoice, amount)
        }

    fun recordExpense(garageId: String, branchId: String, category: String, description: String, amount: Double) =
        runOwnerTask("Expense recorded.") { repository.recordExpense(garageId, branchId, category, description, amount) }

    fun markNotificationRead(garageId: String, id: String) {
        viewModelScope.launch { repository.markNotificationRead(garageId, id) }
    }

    fun markAllNotificationsRead(garageId: String) {
        val unread = _notifications.value.filter { !it.read }.map { it.id }
        if (unread.isEmpty()) return
        viewModelScope.launch { repository.markAllNotificationsRead(garageId, unread) }
    }

    fun savePreferences(garageId: String, prefs: FirestoreOwnerPreferences) {
        _preferences.value = prefs
        viewModelScope.launch { repository.savePreferences(garageId, prefs) }
    }

    fun selectBranch(garageId: String, branchId: String) {
        savePreferences(garageId, _preferences.value.copy(selectedBranchId = branchId))
    }

    fun selectDateRange(garageId: String, range: OwnerDateRange) {
        savePreferences(garageId, _preferences.value.copy(dateRange = range.name))
    }

    fun clearFeedback() {
        _actionState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun saveCustomerFull(
        garageId: String,
        existing: FirestoreCustomer?,
        branchId: String,
        fullName: String,
        phone: String,
        alternateMobile: String,
        email: String,
        address: String,
        city: String,
        state: String,
        pinCode: String,
        preferredContactMethod: String,
        whatsappConsent: Boolean,
        smsConsent: Boolean,
        marketingConsent: Boolean,
        notes: String,
        customLabels: List<String>,
        nextServiceDueMs: Long,
        createdByName: String,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.saveCustomerFull(
                garageId, existing, branchId, fullName, phone, alternateMobile, email, address, city, state,
                pinCode, preferredContactMethod, whatsappConsent, smsConsent, marketingConsent, notes,
                customLabels, nextServiceDueMs, createdByName
            )
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = if (existing == null) "Customer registered." else "Customer profile updated.")
                else it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
            }
            result.getOrNull()?.let(onSaved)
        }
    }

    fun setCustomerArchived(garageId: String, customer: FirestoreCustomer, archived: Boolean) =
        runOwnerTask(if (archived) "Customer archived." else "Customer restored.") {
            repository.setCustomerArchived(garageId, customer, archived)
        }

    fun updateVehicleDetails(
        garageId: String, vehicleId: String, regNumber: String, makeModel: String,
        vehicleType: String, fuelType: String, year: String, odometer: Long
    ) = runOwnerTask("Vehicle '${regNumber.uppercase()}' updated.") {
        repository.updateVehicleDetails(garageId, vehicleId, regNumber, makeModel, vehicleType, fuelType, year, odometer)
    }

    fun importCustomersFromCsv(
        garageId: String,
        branchId: String,
        candidates: List<CsvCustomerCandidate>,
        createdByName: String,
        onDone: (Int) -> Unit
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.batchImportCustomers(garageId, branchId, candidates, createdByName)
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = "Imported ${result.getOrNull() ?: 0} customer(s).")
                else it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
            }
            result.getOrNull()?.let(onDone)
        }
    }

    fun saveCustomerNote(garageId: String, customerId: String, existingId: String?, content: String, sensitive: Boolean, actorName: String) =
        runOwnerTask("Customer note saved.") {
            repository.saveCustomerNote(garageId, customerId, existingId, content, sensitive, actorName)
        }

    fun saveCustomerFollowUp(garageId: String, customerId: String, title: String, category: FollowUpCategory, dueDateMs: Long, notes: String, actorName: String) =
        runOwnerTask("Follow-up scheduled.") {
            repository.saveCustomerFollowUp(garageId, customerId, title, category, dueDateMs, notes, actorName)
        }

    fun setFollowUpCompleted(garageId: String, customerId: String, followUp: FirestoreCustomerFollowUp, completed: Boolean) =
        runOwnerTask(if (completed) "Follow-up marked completed." else "Follow-up reopened.") {
            repository.setFollowUpCompleted(garageId, customerId, followUp, completed)
        }

    fun logCommunicationAttempt(
        garageId: String, customerId: String, channel: CommunicationChannel,
        templateType: String, preview: String, deliveryState: String, actorName: String
    ) {
        viewModelScope.launch {
            repository.logCommunicationAttempt(garageId, customerId, channel, templateType, preview, deliveryState, actorName)
        }
    }

    // --- Prompt 07 Vehicle Actions ---

    fun saveVehicleFull(
        garageId: String,
        existing: FirestoreVehicle?,
        branchId: String,
        customerId: String,
        customerName: String,
        regNumber: String,
        manufacturer: String,
        model: String,
        variant: String,
        vehicleType: String,
        fuelType: String,
        transmission: String,
        colour: String,
        year: String,
        engineNumber: String,
        chassisNumber: String,
        odometer: Long,
        photoReferences: List<VehiclePhotoReference>,
        nextServiceDateMs: Long,
        nextServiceOdometer: Long,
        insuranceExpiryMs: Long,
        pucExpiryMs: Long,
        actorName: String,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.saveVehicleFull(
                garageId, existing, branchId, customerId, customerName, regNumber,
                manufacturer, model, variant, vehicleType, fuelType, transmission,
                colour, year, engineNumber, chassisNumber, odometer, photoReferences,
                nextServiceDateMs, nextServiceOdometer, insuranceExpiryMs, pucExpiryMs, actorName
            )
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = if (existing == null) "Vehicle registered." else "Vehicle updated.")
                else it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
            }
            result.getOrNull()?.let(onSaved)
        }
    }

    fun setVehicleArchived(garageId: String, vehicle: FirestoreVehicle, archived: Boolean) =
        runOwnerTask(if (archived) "Vehicle archived." else "Vehicle restored.") {
            repository.setVehicleArchived(garageId, vehicle, archived)
        }

    fun addVehiclePhotoReference(garageId: String, vehicle: FirestoreVehicle, photo: VehiclePhotoReference) =
        runOwnerTask("Photo metadata saved locally for ${vehicle.regNumber}.") {
            repository.addVehiclePhotoReference(garageId, vehicle, photo)
        }

    fun createVehicleCheckIn(
        garageId: String,
        branchId: String,
        vehicle: FirestoreVehicle,
        customerId: String,
        customerName: String,
        assignedStaffId: String,
        assignedStaffName: String,
        odometerReading: Long,
        lowerReadingConfirmed: Boolean,
        complaint: String,
        conditionSummary: String,
        customerConfirmed: Boolean,
        createJobCard: Boolean,
        inspectionExterior: String,
        inspectionScratches: String,
        inspectionDents: String,
        inspectionBrokenParts: String,
        inspectionTyres: String,
        inspectionWarningLights: String,
        inspectionFuelLevel: String,
        inspectionDamageNotes: String,
        inspectionChecklist: List<String>,
        inspectionMarkers: List<DamageMarker>,
        photos: List<VehiclePhotoReference>,
        actorName: String,
        onDone: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.createVehicleCheckIn(
                garageId, branchId, vehicle, customerId, customerName,
                assignedStaffId, assignedStaffName, odometerReading, lowerReadingConfirmed,
                complaint, conditionSummary, customerConfirmed, createJobCard,
                inspectionExterior, inspectionScratches, inspectionDents, inspectionBrokenParts,
                inspectionTyres, inspectionWarningLights, inspectionFuelLevel,
                inspectionDamageNotes, inspectionChecklist, inspectionMarkers, photos, actorName
            )
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = "Check-in ${result.getOrNull()} created.")
                else it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
            }
            result.getOrNull()?.let(onDone)
        }
    }

    fun updateCheckInStatus(garageId: String, checkIn: FirestoreVehicleCheckIn, status: VehicleCheckInStatus) =
        runOwnerTask("Check-in ${checkIn.checkInRef} set to ${status.label}.") {
            repository.updateCheckInStatus(garageId, checkIn, status)
        }

    fun saveVehicleInspection(
        garageId: String,
        vehicle: FirestoreVehicle,
        checkInId: String,
        checkInRef: String,
        exterior: String,
        scratches: String,
        dents: String,
        brokenParts: String,
        tyres: String,
        warningLights: String,
        fuelLevel: String,
        odometerReading: Long,
        damageNotes: String,
        checklistPassed: List<String>,
        markers: List<DamageMarker>,
        photos: List<VehiclePhotoReference>,
        actorName: String
    ) = runOwnerTask("Condition inspection saved.") {
        repository.saveVehicleInspection(
            garageId, vehicle, checkInId, checkInRef, exterior, scratches, dents,
            brokenParts, tyres, warningLights, fuelLevel, odometerReading,
            damageNotes, checklistPassed, markers, photos, actorName
        )
    }

    fun recordOdometerReading(
        garageId: String,
        vehicle: FirestoreVehicle,
        newReadingKm: Long,
        isCorrection: Boolean,
        lowerWarningAccepted: Boolean,
        note: String,
        actorName: String
    ) = runOwnerTask(if (isCorrection) "Odometer correction recorded." else "Odometer reading logged.") {
        repository.recordOdometerReading(garageId, vehicle, newReadingKm, isCorrection, lowerWarningAccepted, note, actorName)
    }

    fun saveVehicleReminder(
        garageId: String,
        vehicle: FirestoreVehicle,
        type: ReminderType,
        title: String,
        dueDateMs: Long,
        dueOdometerKm: Long,
        notes: String,
        actorName: String
    ) = runOwnerTask("Reminder scheduled for ${vehicle.regNumber}.") {
        repository.saveVehicleReminder(garageId, vehicle, type, title, dueDateMs, dueOdometerKm, notes, actorName)
    }

    fun setVehicleReminderCompleted(garageId: String, vehicleId: String, reminder: FirestoreVehicleReminder, completed: Boolean) =
        runOwnerTask(if (completed) "Reminder marked completed." else "Reminder reopened.") {
            repository.setVehicleReminderCompleted(garageId, vehicleId, reminder, completed)
        }

    // --- Prompt 08 Job Card Actions ---

    fun saveInspectionTemplate(garageId: String, categories: List<String>, qualityItems: List<String>, terms: String) =
        runOwnerTask("Inspection template saved.") {
            repository.saveInspectionTemplate(garageId, categories, qualityItems, terms)
        }

    fun createJobCardFull(
        garageId: String,
        branchId: String,
        vehicle: FirestoreVehicle,
        customerId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        checkInId: String,
        odometerReading: Long,
        fuelLevel: String,
        vehicleCondition: String,
        arrivalNotes: String,
        arrivalPhotos: List<VehiclePhotoReference>,
        complaints: List<JobComplaint>,
        priority: JobPriority,
        dueDateMs: Long,
        idempotencyKey: String,
        actorName: String,
        onCreated: (String, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            val result = repository.createJobCardFull(
                garageId, branchId, vehicle, customerId, customerName, customerPhone, customerEmail,
                checkInId, odometerReading, fuelLevel, vehicleCondition, arrivalNotes, arrivalPhotos,
                complaints, priority, dueDateMs, idempotencyKey, actorName
            )
            _actionState.update {
                if (result.isSuccess) {
                    val (_, num) = result.getOrThrow()
                    it.copy(isBusy = false, feedbackMessage = "Job Card $num created.")
                } else {
                    it.copy(isBusy = false, errorMessage = toUserFriendlyMessage(result.exceptionOrNull() ?: Exception()))
                }
            }
            result.getOrNull()?.let { (id, num) -> onCreated(id, num) }
        }
    }

    fun correctJobCardCustomer(
        garageId: String, jobId: String, jobNumber: String,
        customerId: String, customerName: String, customerPhone: String, customerEmail: String, reason: String
    ) = runOwnerTask("Customer linked to $jobNumber updated.") {
        repository.correctJobCardCustomer(garageId, jobId, jobNumber, customerId, customerName, customerPhone, customerEmail, reason)
    }

    fun updateJobCardAssignments(
        garageId: String, job: FirestoreJobCard, leadMechanic: FirestoreGarageMember?,
        mechanics: List<FirestoreGarageMember>, helpers: List<FirestoreGarageMember>,
        priority: JobPriority, dueDateMs: Long, instructions: String, reason: String, actorName: String
    ) = runOwnerTask("Assigned team updated on ${job.effectiveJobCardNumber}.") {
        repository.updateJobCardAssignments(garageId, job, leadMechanic, mechanics, helpers, priority, dueDateMs, instructions, reason, actorName)
    }

    fun transitionJobCardStatus(
        garageId: String, job: FirestoreJobCard, target: JobCardStatus, reason: String, actorName: String
    ) = runOwnerTask("${job.effectiveJobCardNumber} moved to ${target.label}.") {
        repository.transitionJobCardStatus(garageId, job, target, reason, actorName, enforcePolicy = true)
    }

    fun saveJobInspection(
        garageId: String, job: FirestoreJobCard, complaintSummary: String, findings: String,
        diagnosis: String, recommendedRepairs: String, vehicleCondition: String,
        requiredParts: String, labourRequirements: String, observations: String,
        checklist: List<JobChecklistEntry>, markCompleted: Boolean, actorName: String
    ) = runOwnerTask("Inspection saved for ${job.effectiveJobCardNumber}.") {
        repository.saveJobInspection(
            garageId, job, complaintSummary, findings, diagnosis, recommendedRepairs,
            vehicleCondition, requiredParts, labourRequirements, observations, checklist, markCompleted, actorName
        )
    }

    fun saveJobEstimateRevision(
        garageId: String, job: FirestoreJobCard, nextRevisionNumber: Long,
        labourItems: List<EstimateLabourItem>, partItems: List<EstimatePartItem>,
        otherCharges: List<EstimateOtherCharge>, overallDiscount: Double,
        gstEnabled: Boolean, gstRatePercent: Double, notes: String, submitForApproval: Boolean, actorName: String
    ) = runOwnerTask(if (submitForApproval) "Estimate Rev #$nextRevisionNumber submitted for approval." else "Estimate draft Rev #$nextRevisionNumber saved.") {
        repository.saveJobEstimateRevision(
            garageId, job, nextRevisionNumber, labourItems, partItems, otherCharges,
            overallDiscount, gstEnabled, gstRatePercent, notes, submitForApproval, actorName
        )
    }

    fun recordJobApproval(
        garageId: String, job: FirestoreJobCard, estimateId: String, recordType: String,
        decision: EstimateApprovalStatus, amount: Double, approverName: String,
        method: ApprovalMethod, reason: String, evidenceNote: String, actorName: String
    ) = runOwnerTask("Recorded ${decision.label} on ${job.effectiveJobCardNumber}.") {
        repository.recordJobApproval(
            garageId, job, estimateId, recordType, decision, amount, approverName, method, reason, evidenceNote, actorName
        )
    }

    fun requestAdditionalWork(garageId: String, job: FirestoreJobCard, description: String, estimatedCost: Double, actorName: String) =
        runOwnerTask("Additional work request logged.") {
            repository.requestAdditionalWork(garageId, job, description, estimatedCost, actorName)
        }

    fun saveRepairTask(
        garageId: String, jobId: String, title: String, description: String,
        assignedMemberId: String, assignedMemberName: String, priority: JobPriority
    ) = runOwnerTask("Repair task added.") {
        repository.saveRepairTask(garageId, jobId, title, description, assignedMemberId, assignedMemberName, priority)
    }

    fun setRepairTaskCompleted(garageId: String, jobId: String, task: FirestoreRepairTask, completed: Boolean, actorName: String) =
        runOwnerTask(if (completed) "Task completed." else "Task reopened.") {
            repository.setRepairTaskCompleted(garageId, jobId, task, completed, actorName)
        }

    fun requestSparePart(
        garageId: String, jobId: String, partId: String, partName: String, sku: String,
        requestedQty: Long, unitPriceSnapshot: Double, notes: String, actorName: String
    ) = runOwnerTask("Part request submitted (stock not deducted until issued).") {
        repository.requestSparePart(garageId, jobId, partId, partName, sku, requestedQty, unitPriceSnapshot, notes, actorName)
    }

    fun processPartRequest(
        garageId: String, jobId: String, request: FirestorePartRequest,
        newStatus: PartRequestStatus, qtyToMove: Long, actorName: String
    ) = runOwnerTask("Part request marked ${newStatus.label}.") {
        repository.processPartRequestTransaction(garageId, jobId, request, newStatus, qtyToMove, actorName)
    }

    fun recordPartUsage(garageId: String, jobId: String, request: FirestorePartRequest, usedQty: Long, notes: String) =
        runOwnerTask("Used quantity updated.") {
            repository.recordPartUsage(garageId, jobId, request, usedQty, notes)
        }

    fun addJobCardPhotoReference(garageId: String, job: FirestoreJobCard, photo: VehiclePhotoReference) =
        runOwnerTask("Job card photo saved locally.") {
            repository.addJobCardPhotoReference(garageId, job, photo)
        }

    fun saveQualityCheck(
        garageId: String, job: FirestoreJobCard, passed: Boolean,
        checklist: List<JobChecklistEntry>, notes: String, actorName: String
    ) = runOwnerTask(if (passed) "Quality Check PASSED — Ready for Delivery." else "Quality Check FAILED — Returned to In Progress.") {
        repository.saveQualityCheck(garageId, job, passed, checklist, notes, actorName)
    }

    // --- Prompt 09: Service Management Actions ---

    fun seedPredefinedServiceCategories(garageId: String) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = repository.seedPredefinedServiceCategories(garageId, _serviceCategories.value)
            _actionState.update {
                if (result.isSuccess) {
                    val count = result.getOrNull() ?: 0
                    it.copy(
                        isBusy = false,
                        feedbackMessage = if (count > 0) "Added $count standard categories." else "All standard categories already exist."
                    )
                } else {
                    it.copy(isBusy = false, errorMessage = result.exceptionOrNull()?.message ?: "Failed to initialize categories.")
                }
            }
        }
    }

    fun saveServiceCategory(
        garageId: String,
        existing: FirestoreServiceCategory?,
        name: String,
        description: String,
        iconKey: String,
        codePrefix: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = repository.saveServiceCategory(garageId, existing, name, description, iconKey, codePrefix, active)
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = if (existing == null) "Category added." else "Category updated.")
                else it.copy(isBusy = false, errorMessage = result.exceptionOrNull()?.message ?: "Failed to save category.")
            }
        }
    }

    fun setServiceCategoryArchived(garageId: String, category: FirestoreServiceCategory, archived: Boolean) =
        runOwnerTask(if (archived) "Category archived." else "Category restored.") {
            repository.setServiceCategoryArchived(garageId, category, archived)
        }

    fun deleteUnusedServiceCategory(garageId: String, category: FirestoreServiceCategory) =
        runOwnerTask("Unused category deleted.") {
            repository.deleteUnusedServiceCategory(garageId, category)
        }

    fun saveServiceItem(
        garageId: String,
        existing: FirestoreServiceItem?,
        name: String,
        code: String,
        categoryId: String,
        categoryName: String,
        description: String,
        vehicleTypes: List<String>,
        applicableMakeModel: String,
        labourCharge: Double,
        estimatedDurationMinutes: Long,
        taxApplicable: Boolean,
        useGarageTaxDefault: Boolean,
        customTaxRatePercent: Double,
        checklist: List<String>,
        requiredParts: List<ServiceRequiredPart>,
        iconKey: String,
        imageLocalPath: String,
        active: Boolean,
        draft: Boolean,
        actorName: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = repository.saveServiceItem(
                garageId, existing, name, code, categoryId, categoryName, description,
                vehicleTypes, applicableMakeModel, labourCharge, estimatedDurationMinutes,
                taxApplicable, useGarageTaxDefault, customTaxRatePercent, checklist, requiredParts,
                iconKey, imageLocalPath, active, draft, actorName
            )
            _actionState.update {
                if (result.isSuccess) {
                    onDone()
                    it.copy(
                        isBusy = false,
                        feedbackMessage = when {
                            draft -> "Service saved as draft."
                            existing == null -> "Service '$name' added."
                            else -> "Service '$name' updated."
                        }
                    )
                } else {
                    it.copy(isBusy = false, errorMessage = result.exceptionOrNull()?.message ?: "Failed to save service.")
                }
            }
        }
    }

    fun setServiceArchived(garageId: String, service: FirestoreServiceItem, archived: Boolean, actorName: String) =
        runOwnerTask(if (archived) "Service archived (preserved in past job cards)." else "Service restored.") {
            repository.setServiceArchived(garageId, service, archived, actorName)
        }

    fun updateServicePrice(
        garageId: String,
        service: FirestoreServiceItem,
        newPrice: Double,
        effectiveDateMs: Long,
        reason: String,
        actorName: String
    ) = runOwnerTask("Price updated for ${service.name}. Past job cards retain original prices.") {
        repository.updateServicePrice(garageId, service, newPrice, effectiveDateMs, reason, actorName)
    }

    fun bulkUpdateServicePrices(
        garageId: String,
        targets: List<FirestoreServiceItem>,
        mode: String,
        amount: Double,
        effectiveDateMs: Long,
        reason: String,
        actorName: String
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = repository.bulkUpdateServicePrices(garageId, targets, mode, amount, effectiveDateMs, reason, actorName)
            _actionState.update {
                if (result.isSuccess) it.copy(isBusy = false, feedbackMessage = "Updated ${result.getOrNull() ?: 0} service price(s).")
                else it.copy(isBusy = false, errorMessage = result.exceptionOrNull()?.message ?: "Bulk price update failed.")
            }
        }
    }

    fun saveServicePackage(
        garageId: String,
        existing: FirestoreServicePackage?,
        name: String,
        code: String,
        description: String,
        includedServices: List<PackageIncludedServiceSnapshot>,
        discountType: ServiceDiscountType,
        discountValue: Double,
        vehicleTypes: List<String>,
        validFromMs: Long,
        validUntilMs: Long,
        active: Boolean,
        actorName: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionState.update { it.copy(isBusy = true, errorMessage = null) }
            val result = repository.saveServicePackage(
                garageId, existing, name, code, description, includedServices,
                discountType, discountValue, vehicleTypes, validFromMs, validUntilMs, active, actorName
            )
            _actionState.update {
                if (result.isSuccess) {
                    onDone()
                    it.copy(isBusy = false, feedbackMessage = if (existing == null) "Service package created." else "Service package updated.")
                } else {
                    it.copy(isBusy = false, errorMessage = result.exceptionOrNull()?.message ?: "Failed to save package.")
                }
            }
        }
    }

    fun setServicePackageArchived(garageId: String, pkg: FirestoreServicePackage, archived: Boolean, actorName: String) =
        runOwnerTask(if (archived) "Package archived." else "Package restored.") {
            repository.setServicePackageArchived(garageId, pkg, archived, actorName)
        }

    fun updateJobCardServices(
        garageId: String,
        job: FirestoreJobCard,
        snapshots: List<JobCardServiceSnapshot>,
        newlyAddedServiceIds: List<String>,
        newlyAddedPackageIds: List<String>,
        actorName: String
    ) = runOwnerTask("Services saved on ${job.effectiveJobCardNumber} (price snapshot locked).") {
        repository.updateJobCardServices(garageId, job, snapshots, newlyAddedServiceIds, newlyAddedPackageIds, actorName)
    }

    override fun onCleared() {
        super.onCleared()
        stopStreams()
    }
}
