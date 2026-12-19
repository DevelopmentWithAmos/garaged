package com.example.features.owner

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.auth.AuthorizationService
import com.example.core.auth.Permission
import com.example.core.utils.WindowWidthClass
import com.example.core.utils.calculateWindowWidthClass
import com.example.core.utils.contentMaxWidth
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.AppHeader
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GarageFlowLogo
import com.example.core.widgets.GarageFlowLogoVariant
import com.example.core.widgets.StatusBadge
import com.example.data.models.AuthSessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.data.models.CustomerAnalyticsCalculator
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvitation
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePermissionLog
import com.example.data.models.FirestoreSparePart
import com.example.data.models.InvitationStatus
import com.example.data.models.OwnerDateRange
import com.example.data.models.OwnerFinancialCalculator
import com.example.data.models.UserRole
import com.example.features.authentication.AuthUiActionState
import com.example.data.models.FirestoreVehicle
import com.example.features.customers.CustomerCsvDialog
import com.example.features.customers.CustomerManagementScreen
import com.example.features.customers.CustomerProfileScreen
import com.example.features.customers.CustomerRegistrationDialog
import com.example.features.foundation.FoundationUiState
import com.example.features.jobcards.CreateJobCardWizardDialog
import com.example.features.jobcards.InspectionTemplateDialog
import com.example.features.jobcards.JobCardDashboardScreen
import com.example.features.jobcards.JobCardDetailsScreen
import com.example.features.rbac.OwnerPermissionEditorScreen
import com.example.features.vehicles.AddVehicleInspectionDialog
import com.example.features.vehicles.NumberPlateScannerDialog
import com.example.features.vehicles.SmartVehicleEntryDialog
import com.example.features.vehicles.VehicleManagementScreen
import com.example.features.vehicles.VehicleProfileScreen
import com.example.features.vehicles.VehicleRegistrationDialog
import com.example.features.services.ServiceManagementScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GlassNavSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

private enum class OwnerNavTab(
    val route: String,
    val label: String,
    val title: String,
    val subtitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("owner_home", "Home", "Owner Dashboard", "Live Garage Performance", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    OPS("owner_ops", "Ops", "Operations", "Jobs, Customers, Vehicles & Services", Icons.Rounded.Build, Icons.Outlined.Build),
    FINANCE("owner_finance", "Finance", "Finance & Stock", "Inventory, Invoices & Reports", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    ACCESS("owner_access", "Access", "Team & RBAC", "Members & Permissions", Icons.Rounded.Shield, Icons.Outlined.Shield),
    SETTINGS("owner_settings", "Settings", "Garage Settings", "Profile, Branches & Config", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun OwnerWorkspaceHost(
    session: AuthSessionState.ActiveSession,
    ownerViewModel: OwnerViewModel,
    authActionState: AuthUiActionState,
    foundationState: FoundationUiState,
    garageMembers: List<FirestoreGarageMember>,
    permissionLogs: List<FirestorePermissionLog>,
    auditLogs: List<FirestoreAuditLog>,
    invitations: List<FirestoreGarageInvitation>,
    onOpenAccountSheet: () -> Unit,
    onAddMember: (String, String, String, UserRole, String, String) -> Unit,
    onSaveMemberPermissions: (String, FirestoreGarageMember, String, String, Boolean, Set<Permission>, String) -> Unit,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onPostMessage: (String) -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val garage = session.garage ?: FirestoreGarage(id = session.profile?.garageId.orEmpty(), ownerId = session.uid, garageName = "My Garage")
    val garageId = garage.id

    LaunchedEffect(garageId, session.uid) {
        if (garageId.isNotBlank()) ownerViewModel.ensureStarted(garageId, session.uid)
    }

    val branches by ownerViewModel.branches.collectAsStateWithLifecycle()
    val customers by ownerViewModel.customers.collectAsStateWithLifecycle()
    val vehicles by ownerViewModel.vehicles.collectAsStateWithLifecycle()
    val jobCards by ownerViewModel.jobCards.collectAsStateWithLifecycle()
    val parts by ownerViewModel.parts.collectAsStateWithLifecycle()
    val invoices by ownerViewModel.invoices.collectAsStateWithLifecycle()
    val expenses by ownerViewModel.expenses.collectAsStateWithLifecycle()
    val notifications by ownerViewModel.notifications.collectAsStateWithLifecycle()
    val preferences by ownerViewModel.preferences.collectAsStateWithLifecycle()
    val subscription by ownerViewModel.subscription.collectAsStateWithLifecycle()
    val plans by ownerViewModel.plans.collectAsStateWithLifecycle()
    val actionState by ownerViewModel.actionState.collectAsStateWithLifecycle()

    val selectedDateRange = remember(preferences.dateRange) {
        OwnerDateRange.entries.firstOrNull { it.name.equals(preferences.dateRange, ignoreCase = true) } ?: OwnerDateRange.THIS_MONTH
    }
    val selectedBranchId = preferences.selectedBranchId
    val pendingInvitesCount = remember(invitations) { invitations.count { it.parsedStatus == InvitationStatus.PENDING } }
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.read } }

    val metrics = remember(
        selectedBranchId, selectedDateRange, customers, vehicles, jobCards, parts, invoices, expenses, garageMembers, pendingInvitesCount, subscription
    ) {
        OwnerFinancialCalculator.calculate(
            branchId = selectedBranchId,
            dateRange = selectedDateRange,
            customers = customers,
            vehicles = vehicles,
            jobCards = jobCards,
            parts = parts,
            invoices = invoices,
            expenses = expenses,
            members = garageMembers,
            pendingInvitesCount = pendingInvitesCount,
            subscription = subscription
        )
    }

    val customerNotes by ownerViewModel.customerNotes.collectAsStateWithLifecycle()
    val customerFollowUps by ownerViewModel.customerFollowUps.collectAsStateWithLifecycle()
    val commLogs by ownerViewModel.communicationLogs.collectAsStateWithLifecycle()
    val vehicleCheckIns by ownerViewModel.vehicleCheckIns.collectAsStateWithLifecycle()
    val vehicleInspections by ownerViewModel.vehicleInspections.collectAsStateWithLifecycle()
    val vehicleOdometerHistory by ownerViewModel.vehicleOdometerHistory.collectAsStateWithLifecycle()
    val vehicleReminders by ownerViewModel.vehicleReminders.collectAsStateWithLifecycle()
    val inspectionTemplate by ownerViewModel.inspectionTemplate.collectAsStateWithLifecycle()
    val jobInspections by ownerViewModel.jobInspections.collectAsStateWithLifecycle()
    val jobEstimates by ownerViewModel.jobEstimates.collectAsStateWithLifecycle()
    val jobApprovals by ownerViewModel.jobApprovals.collectAsStateWithLifecycle()
    val jobTasks by ownerViewModel.jobTasks.collectAsStateWithLifecycle()
    val jobStatusHistory by ownerViewModel.jobStatusHistory.collectAsStateWithLifecycle()
    val jobPartRequests by ownerViewModel.jobPartRequests.collectAsStateWithLifecycle()
    val jobQualityChecks by ownerViewModel.jobQualityChecks.collectAsStateWithLifecycle()
    val serviceCategories by ownerViewModel.serviceCategories.collectAsStateWithLifecycle()
    val services by ownerViewModel.services.collectAsStateWithLifecycle()
    val servicePackages by ownerViewModel.servicePackages.collectAsStateWithLifecycle()
    val servicePriceHistory by ownerViewModel.servicePriceHistory.collectAsStateWithLifecycle()

    val canCreateCustomer = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_CREATE) }
    val canUpdateCustomer = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_UPDATE) }
    val canArchiveCustomer = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_DELETE) }
    val canImportCustomers = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_IMPORT) }
    val canExportCustomers = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_EXPORT) }
    val canManageCustomerNotes = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_NOTES_MANAGE) }
    val canCommunicate = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_COMMUNICATION) }

    val canCreateVehicle = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_CREATE) }
    val canUpdateVehicle = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_UPDATE) }
    val canArchiveVehicle = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_ARCHIVE) }
    val canCheckInVehicle = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_CHECKIN) }
    val canInspectVehicle = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_INSPECTION) }
    val canUploadVehiclePhotos = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_PHOTOS_UPLOAD) }
    val canViewVehicleHistory = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_HISTORY_VIEW) }
    val canManageVehicleReminders = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.VEHICLE_REMINDERS_MANAGE) }
    val canCreateJobCard = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_CREATE) }
    val canUpdateJobCard = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_UPDATE) }
    val canAssignJobCard = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_ASSIGN) }
    val canInspectJobCard = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_INSPECT) }
    val canCreateEstimate = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_ESTIMATE_CREATE) }
    val canApproveEstimate = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_ESTIMATE_APPROVE) }
    val canUpdateJobStatus = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_STATUS_UPDATE) }
    val canQualityCheckJob = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_QUALITY_CHECK) }
    val canCancelJobCard = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_CANCEL) }
    val canExportJobDocs = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.JOBCARD_DOCUMENTS_EXPORT) }
    val canViewFinancials = remember(session.authContext) { AuthorizationService.hasAnyPermission(session.authContext, listOf(Permission.INVOICE_VIEW, Permission.REPORTS_FINANCIAL)) }
    val canManageInventory = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.INVENTORY_MANAGE) }
    val canViewCustomer = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.CUSTOMER_VIEW) }
    val canCreateService = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.SERVICE_CREATE) }
    val canEditService = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.SERVICE_EDIT) }
    val canManageServicePrice = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.SERVICE_PRICE_MANAGE) }
    val canArchiveService = remember(session.authContext) { AuthorizationService.hasPermission(session.authContext, Permission.SERVICE_ARCHIVE) }

    val isOwnerOrAdmin = session.role == UserRole.OWNER || session.isPlatformAdmin

    var activeTab by remember(session.uid) { mutableStateOf(OwnerNavTab.HOME) }
    var opsSubTab by remember { mutableIntStateOf(0) }
    var financeSubTab by remember { mutableIntStateOf(0) }
    var selectedCustomerId by remember(session.uid) { mutableStateOf<String?>(null) }
    var selectedVehicleId by remember(session.uid) { mutableStateOf<String?>(null) }
    var selectedJobCardId by remember(session.uid) { mutableStateOf<String?>(null) }
    var wizardInitialVehicle by remember { mutableStateOf<FirestoreVehicle?>(null) }
    var showTemplatesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(garageId, selectedCustomerId) {
        val cid = selectedCustomerId
        if (garageId.isNotBlank() && !cid.isNullOrBlank()) {
            ownerViewModel.observeCustomerDetails(garageId, cid)
        } else {
            ownerViewModel.stopCustomerDetailStreams()
        }
    }

    LaunchedEffect(garageId, selectedVehicleId) {
        val vid = selectedVehicleId
        if (garageId.isNotBlank() && !vid.isNullOrBlank()) {
            ownerViewModel.observeVehicleDetails(garageId, vid)
        } else {
            ownerViewModel.stopVehicleDetailStreams()
        }
    }

    LaunchedEffect(garageId, selectedJobCardId) {
        val jid = selectedJobCardId
        if (garageId.isNotBlank() && !jid.isNullOrBlank()) {
            ownerViewModel.observeJobCardDetails(garageId, jid)
        } else {
            ownerViewModel.stopJobCardDetailStreams()
        }
    }

    // Shared quick-action modals
    var showAddCustomer by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<FirestoreCustomer?>(null) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var showAddVehicle by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<FirestoreVehicle?>(null) }
    var pendingVehicleReg by remember { mutableStateOf("") }
    var pendingVehicleCustomerId by remember { mutableStateOf("") }
    var showPlateScanner by remember { mutableStateOf(false) }
    var scannerReturnTarget by remember { mutableStateOf("CHECKIN") } // CHECKIN, REGISTER, or JOBCARD
    var showSmartEntry by remember { mutableStateOf(false) }
    var smartEntryVehicle by remember { mutableStateOf<FirestoreVehicle?>(null) }
    var smartEntryPlate by remember { mutableStateOf("") }
    var inspectionTargetVehicle by remember { mutableStateOf<FirestoreVehicle?>(null) }
    var showNewJobCard by remember { mutableStateOf(false) }
    var showCreateInvoice by remember { mutableStateOf(false) }
    var showRecordExpense by remember { mutableStateOf(false) }
    var showPartDialog by remember { mutableStateOf(false) }
    var editingPart by remember { mutableStateOf<FirestoreSparePart?>(null) }
    var paymentTargetInvoice by remember { mutableStateOf<FirestoreGarageInvoice?>(null) }
    var showNotifications by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backPressedOnce by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != OwnerNavTab.HOME && selectedCustomerId == null && selectedVehicleId == null && selectedJobCardId == null) {
        activeTab = OwnerNavTab.HOME
    }

    BackHandler(enabled = activeTab == OwnerNavTab.HOME && selectedCustomerId == null && selectedVehicleId == null && selectedJobCardId == null) {
        if (backPressedOnce) {
            (context as? Activity)?.finish()
        } else {
            backPressedOnce = true
            scope.launch {
                snackbarHostState.showSnackbar("Press back again to exit")
                delay(2000)
                backPressedOnce = false
            }
        }
    }
    LaunchedEffect(actionState.feedbackMessage, actionState.errorMessage) {
        val msg = actionState.feedbackMessage ?: actionState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        ownerViewModel.clearFeedback()
    }
    LaunchedEffect(foundationState.snackbarMessage) {
        val msg = foundationState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onConsumeMessage()
    }

    AmbientGlowBackground(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthClass = calculateWindowWidthClass(maxWidth)
            val useRail = widthClass == WindowWidthClass.Expanded
            val maxContentWidth = contentMaxWidth(widthClass)
            val bottomPadding = if (useRail) 28.dp else 104.dp

            val contentArea: @Composable () -> Unit = {
                Crossfade(
                    targetState = activeTab,
                    label = "ownerTabCrossfade",
                    modifier = Modifier.widthIn(max = maxContentWidth).fillMaxSize()
                ) { tab ->
                    when (tab) {
                        OwnerNavTab.HOME -> OwnerHomeScreen(
                            garage = garage,
                            ownerName = session.displayName,
                            branches = branches,
                            selectedBranchId = selectedBranchId,
                            selectedDateRange = selectedDateRange,
                            metrics = metrics,
                            preferences = preferences,
                            unreadNotificationsCount = unreadNotificationsCount,
                            isRefreshing = actionState.isRefreshing,
                            bottomPadding = bottomPadding,
                            onRefresh = { if (garageId.isNotBlank()) ownerViewModel.refresh(garageId, session.uid) },
                            onSelectBranch = { if (garageId.isNotBlank()) ownerViewModel.selectBranch(garageId, it) },
                            onSelectDateRange = { if (garageId.isNotBlank()) ownerViewModel.selectDateRange(garageId, it) },
                            onOpenNotifications = { showNotifications = true },
                            onOpenSettings = { activeTab = OwnerNavTab.SETTINGS },
                            onSavePreferences = { if (garageId.isNotBlank()) ownerViewModel.savePreferences(garageId, it) },
                            onNavigateToOpsTab = { sub -> opsSubTab = sub; activeTab = OwnerNavTab.OPS },
                            onNavigateToFinanceTab = { sub -> financeSubTab = sub; activeTab = OwnerNavTab.FINANCE },
                            onNavigateToAccessTab = { activeTab = OwnerNavTab.ACCESS },
                            onQuickAddCustomer = { showAddCustomer = true },
                            onQuickAddVehicle = { showAddVehicle = true },
                            onQuickNewJobCard = { showNewJobCard = true },
                            onQuickCreateInvoice = { showCreateInvoice = true },
                            onQuickRecordExpense = { showRecordExpense = true },
                            onQuickAddPart = { editingPart = null; showPartDialog = true }
                        )

                        OwnerNavTab.OPS -> OwnerOperationsScreen(
                            initialTab = opsSubTab,
                            onTabChange = {
                                opsSubTab = it
                                if (it != 0) selectedJobCardId = null
                                if (it != 1) selectedCustomerId = null
                                if (it != 2) selectedVehicleId = null
                            },
                            selectedBranchId = selectedBranchId,
                            jobCards = jobCards,
                            customers = customers,
                            vehicles = vehicles,
                            bottomPadding = bottomPadding,
                            onOpenNewJobCard = { wizardInitialVehicle = null; showNewJobCard = true },
                            onOpenAddCustomer = { editingCustomer = null; showAddCustomer = true },
                            onOpenAddVehicle = {
                                editingVehicle = null
                                pendingVehicleReg = ""
                                pendingVehicleCustomerId = ""
                                showAddVehicle = true
                            },
                            onUpdateJobStatus = { jobId, reg, st, approve ->
                                ownerViewModel.updateJobCardStatus(garageId, jobId, reg, st, approve)
                            },
                            jobCardContent = {
                                val selectedJob = jobCards.firstOrNull { it.id == selectedJobCardId }
                                if (selectedJob != null) {
                                    JobCardDetailsScreen(
                                        garage = garage,
                                        job = selectedJob,
                                        customer = customers.firstOrNull { it.id == selectedJob.customerId },
                                        vehicle = vehicles.firstOrNull { it.id == selectedJob.vehicleId },
                                        members = garageMembers,
                                        allJobs = jobCards,
                                        inventoryParts = parts,
                                        template = inspectionTemplate,
                                        inspections = jobInspections,
                                        estimates = jobEstimates,
                                        approvals = jobApprovals,
                                        tasks = jobTasks,
                                        statusHistory = jobStatusHistory,
                                        partRequests = jobPartRequests,
                                        qualityChecks = jobQualityChecks,
                                        defaultGstEnabled = preferences.gstEnabled,
                                        defaultGstPercent = preferences.gstRatePercent,
                                        canUpdate = canUpdateJobCard,
                                        canAssign = canAssignJobCard,
                                        canInspect = canInspectJobCard,
                                        canCreateEstimate = canCreateEstimate,
                                        canApproveEstimate = canApproveEstimate,
                                        canUpdateStatus = canUpdateJobStatus,
                                        canQualityCheck = canQualityCheckJob,
                                        canCancel = canCancelJobCard,
                                        canExportDocs = canExportJobDocs,
                                        canViewFinancials = canViewFinancials,
                                        canManageInventory = canManageInventory,
                                        canUploadPhotos = canUploadVehiclePhotos,
                                        actorName = session.displayName,
                                        isBusy = actionState.isBusy,
                                        bottomPadding = bottomPadding,
                                        onBack = { selectedJobCardId = null },
                                        onOpenCustomerProfile = { c ->
                                            selectedJobCardId = null; opsSubTab = 1; selectedCustomerId = c.id
                                        },
                                        onOpenVehicleProfile = { v ->
                                            selectedJobCardId = null; opsSubTab = 2; selectedVehicleId = v.id
                                        },
                                        onCreateInvoice = { showCreateInvoice = true },
                                        onTransitionStatus = { st, rsn ->
                                            ownerViewModel.transitionJobCardStatus(garageId, selectedJob, st, rsn, session.displayName)
                                        },
                                        onSaveAssignments = { lead, mechs, helpers, prio, due, ins, rsn ->
                                            ownerViewModel.updateJobCardAssignments(garageId, selectedJob, lead, mechs, helpers, prio, due, ins, rsn, session.displayName)
                                        },
                                        onSaveInspection = { cs, f, d, r, c, rp, rl, obs, cl, mc ->
                                            ownerViewModel.saveJobInspection(garageId, selectedJob, cs, f, d, r, c, rp, rl, obs, cl, mc, session.displayName)
                                        },
                                        onSaveEstimate = { rev, lab, prt, oth, disc, gstEn, gstPct, nts, sub ->
                                            ownerViewModel.saveJobEstimateRevision(garageId, selectedJob, rev, lab, prt, oth, disc, gstEn, gstPct, nts, sub, session.displayName)
                                        },
                                        onRecordApproval = { estId, recType, dec, amt, app, mth, rsn, ev ->
                                            ownerViewModel.recordJobApproval(garageId, selectedJob, estId, recType, dec, amt, app, mth, rsn, ev, session.displayName)
                                        },
                                        onRequestAdditionalWork = { desc, cost ->
                                            ownerViewModel.requestAdditionalWork(garageId, selectedJob, desc, cost, session.displayName)
                                        },
                                        onAddTask = { title, desc, mid, mname, prio ->
                                            ownerViewModel.saveRepairTask(garageId, selectedJob.id, title, desc, mid, mname, prio)
                                        },
                                        onToggleTask = { t, done ->
                                            ownerViewModel.setRepairTaskCompleted(garageId, selectedJob.id, t, done, session.displayName)
                                        },
                                        onRequestPart = { pId, name, sku, qty, price, nts ->
                                            ownerViewModel.requestSparePart(garageId, selectedJob.id, pId, name, sku, qty, price, nts, session.displayName)
                                        },
                                        onProcessPart = { pr, st, qty ->
                                            ownerViewModel.processPartRequest(garageId, selectedJob.id, pr, st, qty, session.displayName)
                                        },
                                        onRecordPartUsage = { pr, used, nts ->
                                            ownerViewModel.recordPartUsage(garageId, selectedJob.id, pr, used, nts)
                                        },
                                        onAttachPhoto = { ph ->
                                            ownerViewModel.addJobCardPhotoReference(garageId, selectedJob, ph)
                                        },
                                        onSaveQualityCheck = { pass, cl, nts ->
                                            ownerViewModel.saveQualityCheck(garageId, selectedJob, pass, cl, nts, session.displayName)
                                        },
                                        onPostNotice = onPostMessage,
                                        catalogServices = services,
                                        catalogPackages = servicePackages,
                                        canOverrideServicePrice = canManageServicePrice,
                                        actorUid = session.uid,
                                        onUpdateJobServices = { snaps, addedSrv, addedPkg ->
                                            ownerViewModel.updateJobCardServices(garageId, selectedJob, snaps, addedSrv, addedPkg, session.displayName)
                                        }
                                    )
                                } else {
                                    JobCardDashboardScreen(
                                        jobCards = jobCards,
                                        customers = customers,
                                        vehicles = vehicles,
                                        members = garageMembers,
                                        selectedBranchId = selectedBranchId,
                                        canCreate = canCreateJobCard,
                                        canViewFinancials = canViewFinancials,
                                        canManageTemplates = isOwnerOrAdmin,
                                        bottomPadding = bottomPadding,
                                        onRefresh = { if (garageId.isNotBlank()) ownerViewModel.refresh(garageId, session.uid) },
                                        onOpenCreateJobCard = { wizardInitialVehicle = null; showNewJobCard = true },
                                        onOpenScanPlate = {
                                            scannerReturnTarget = "JOBCARD"
                                            showPlateScanner = true
                                        },
                                        onOpenTemplates = { showTemplatesDialog = true },
                                        onOpenJobDetails = { jc -> selectedJobCardId = jc.id }
                                    )
                                }
                            },
                            customerContent = {
                                val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
                                if (selectedCustomer != null) {
                                    val profileSummary = remember(selectedCustomer, vehicles, jobCards, invoices) {
                                        CustomerAnalyticsCalculator.computeProfiles(
                                            listOf(selectedCustomer), vehicles, jobCards, invoices
                                        ).first()
                                    }
                                    CustomerProfileScreen(
                                        summary = profileSummary,
                                        garageName = garage.garageName,
                                        notes = customerNotes,
                                        followUps = customerFollowUps,
                                        commLogs = commLogs,
                                        canUpdateCustomer = canUpdateCustomer,
                                        canArchiveCustomer = canArchiveCustomer,
                                        canManageNotes = canManageCustomerNotes,
                                        canSeeSensitiveNotes = isOwnerOrAdmin,
                                        canCommunicate = canCommunicate,
                                        isBusy = actionState.isBusy,
                                        bottomPadding = bottomPadding,
                                        onBack = { selectedCustomerId = null },
                                        onEditCustomer = { editingCustomer = selectedCustomer; showAddCustomer = true },
                                        onToggleArchive = { arch -> ownerViewModel.setCustomerArchived(garageId, selectedCustomer, arch) },
                                        onAddVehicle = { showAddVehicle = true },
                                        onEditVehicle = { veh, reg, model, type, fuel, year, odo ->
                                            ownerViewModel.updateVehicleDetails(garageId, veh.id, reg, model, type, fuel, year, odo)
                                        },
                                        onCreateJobCard = { showNewJobCard = true },
                                        onViewInvoices = { financeSubTab = 1; activeTab = OwnerNavTab.FINANCE },
                                        onSaveNote = { existingId, content, sensitive ->
                                            ownerViewModel.saveCustomerNote(garageId, selectedCustomer.id, existingId, content, sensitive, session.displayName)
                                        },
                                        onSaveFollowUp = { title, cat, dueMs, note ->
                                            ownerViewModel.saveCustomerFollowUp(garageId, selectedCustomer.id, title, cat, dueMs, note, session.displayName)
                                        },
                                        onToggleFollowUpDone = { fu, done ->
                                            ownerViewModel.setFollowUpCompleted(garageId, selectedCustomer.id, fu, done)
                                        },
                                        onLogCommunication = { ch, tpl, preview ->
                                            ownerViewModel.logCommunicationAttempt(garageId, selectedCustomer.id, ch, tpl, preview, "OPENED_IN_APP", session.displayName)
                                        },
                                        onPostNotice = onPostMessage
                                    )
                                } else {
                                    CustomerManagementScreen(
                                        customers = customers.filter { selectedBranchId.isBlank() || it.branchId.isBlank() || it.branchId == selectedBranchId },
                                        vehicles = vehicles,
                                        jobCards = jobCards,
                                        invoices = invoices,
                                        canCreate = canCreateCustomer,
                                        canImport = canImportCustomers,
                                        canExport = canExportCustomers,
                                        isRefreshing = actionState.isRefreshing,
                                        bottomPadding = bottomPadding,
                                        onRefresh = { if (garageId.isNotBlank()) ownerViewModel.refresh(garageId, session.uid) },
                                        onOpenAddCustomer = { editingCustomer = null; showAddCustomer = true },
                                        onOpenCsvTools = { showCsvDialog = true },
                                        onOpenCustomerProfile = { cust -> selectedCustomerId = cust.id }
                                    )
                                }
                            },
                            vehicleContent = {
                                val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
                                if (selectedVehicle != null) {
                                    VehicleProfileScreen(
                                        garageId = garageId,
                                        vehicle = selectedVehicle,
                                        customer = customers.firstOrNull { it.id == selectedVehicle.customerId },
                                        checkIns = vehicleCheckIns,
                                        inspections = vehicleInspections,
                                        jobCards = jobCards,
                                        invoices = invoices,
                                        odometerHistory = vehicleOdometerHistory,
                                        reminders = vehicleReminders,
                                        canUpdate = canUpdateVehicle,
                                        canArchive = canArchiveVehicle,
                                        canCheckIn = canCheckInVehicle,
                                        canInspect = canInspectVehicle,
                                        canUploadPhotos = canUploadVehiclePhotos,
                                        canViewHistory = canViewVehicleHistory,
                                        canManageReminders = canManageVehicleReminders,
                                        canCreateJobCard = canCreateJobCard,
                                        actorName = session.displayName,
                                        isBusy = actionState.isBusy,
                                        bottomPadding = bottomPadding,
                                        onBack = { selectedVehicleId = null },
                                        onEditVehicle = {
                                            editingVehicle = selectedVehicle
                                            pendingVehicleReg = ""
                                            pendingVehicleCustomerId = selectedVehicle.customerId
                                            showAddVehicle = true
                                        },
                                        onToggleArchive = { arch -> ownerViewModel.setVehicleArchived(garageId, selectedVehicle, arch) },
                                        onNewCheckIn = {
                                            smartEntryVehicle = selectedVehicle
                                            smartEntryPlate = selectedVehicle.regNumber
                                            showSmartEntry = true
                                        },
                                        onCreateJobCard = { showNewJobCard = true },
                                        onAddInspection = { inspectionTargetVehicle = selectedVehicle },
                                        onOpenCustomerProfile = { cust ->
                                            selectedVehicleId = null
                                            opsSubTab = 1
                                            selectedCustomerId = cust.id
                                        },
                                        onRecordOdometer = { newKm, isCorr, lowerAck, note ->
                                            ownerViewModel.recordOdometerReading(garageId, selectedVehicle, newKm, isCorr, lowerAck, note, session.displayName)
                                        },
                                        onAddPhotoReference = { ph ->
                                            ownerViewModel.addVehiclePhotoReference(garageId, selectedVehicle, ph)
                                        },
                                        onSaveReminder = { type, title, dueMs, dueOdo, note ->
                                            ownerViewModel.saveVehicleReminder(garageId, selectedVehicle, type, title, dueMs, dueOdo, note, session.displayName)
                                        },
                                        onToggleReminderDone = { rem, done ->
                                            ownerViewModel.setVehicleReminderCompleted(garageId, selectedVehicle.id, rem, done)
                                        }
                                    )
                                } else {
                                    VehicleManagementScreen(
                                        vehicles = vehicles.filter { selectedBranchId.isBlank() || it.branchId.isBlank() || it.branchId == selectedBranchId },
                                        customers = customers,
                                        jobCards = jobCards,
                                        checkIns = vehicleCheckIns.filter { selectedBranchId.isBlank() || it.branchId.isBlank() || it.branchId == selectedBranchId },
                                        canCreate = canCreateVehicle,
                                        canCheckIn = canCheckInVehicle,
                                        isRefreshing = actionState.isRefreshing,
                                        bottomPadding = bottomPadding,
                                        onRefresh = { if (garageId.isNotBlank()) ownerViewModel.refresh(garageId, session.uid) },
                                        onOpenAddVehicle = {
                                            editingVehicle = null
                                            pendingVehicleReg = ""
                                            pendingVehicleCustomerId = ""
                                            showAddVehicle = true
                                        },
                                        onOpenScanPlate = {
                                            scannerReturnTarget = "CHECKIN"
                                            showPlateScanner = true
                                        },
                                        onOpenSmartEntry = {
                                            smartEntryVehicle = null
                                            smartEntryPlate = ""
                                            showSmartEntry = true
                                        },
                                        onOpenVehicleProfile = { veh -> selectedVehicleId = veh.id },
                                        onUpdateCheckInStatus = { ci, st ->
                                            ownerViewModel.updateCheckInStatus(garageId, ci, st)
                                        }
                                    )
                                }
                            },
                            serviceContent = {
                                ServiceManagementScreen(
                                    garageId = garageId,
                                    categories = serviceCategories,
                                    services = services,
                                    packages = servicePackages,
                                    priceHistory = servicePriceHistory,
                                    jobCards = jobCards,
                                    inventoryParts = parts,
                                    garageGstEnabled = preferences.gstEnabled,
                                    garageGstRatePercent = preferences.gstRatePercent,
                                    canCreate = canCreateService,
                                    canEdit = canEditService,
                                    canManagePricing = canManageServicePrice,
                                    canArchive = canArchiveService,
                                    isBusy = actionState.isBusy,
                                    bottomPadding = bottomPadding,
                                    onSeedCategories = { ownerViewModel.seedPredefinedServiceCategories(garageId) },
                                    onSaveCategory = { existing, name, desc, icon, prefix, act ->
                                        ownerViewModel.saveServiceCategory(garageId, existing, name, desc, icon, prefix, act)
                                    },
                                    onToggleArchiveCategory = { cat, arch ->
                                        ownerViewModel.setServiceCategoryArchived(garageId, cat, arch)
                                    },
                                    onDeleteUnusedCategory = { cat ->
                                        ownerViewModel.deleteUnusedServiceCategory(garageId, cat)
                                    },
                                    onSaveService = { existing, name, code, catId, catName, desc, vTypes, mm, labour, dur, taxApp, useDef, customTax, cl, reqParts, icon, img, act, draft ->
                                        ownerViewModel.saveServiceItem(
                                            garageId, existing, name, code, catId, catName, desc,
                                            vTypes, mm, labour, dur, taxApp, useDef, customTax, cl, reqParts,
                                            icon, img, act, draft, session.displayName
                                        )
                                    },
                                    onToggleArchiveService = { srv, arch ->
                                        ownerViewModel.setServiceArchived(garageId, srv, arch, session.displayName)
                                    },
                                    onUpdateSinglePrice = { srv, np, eff, rsn ->
                                        ownerViewModel.updateServicePrice(garageId, srv, np, eff, rsn, session.displayName)
                                    },
                                    onBulkUpdatePrices = { targets, mode, amt, eff, rsn ->
                                        ownerViewModel.bulkUpdateServicePrices(garageId, targets, mode, amt, eff, rsn, session.displayName)
                                    },
                                    onSavePackage = { existing, name, code, desc, included, dType, dVal, vTypes, vf, vu, act ->
                                        ownerViewModel.saveServicePackage(
                                            garageId, existing, name, code, desc, included,
                                            dType, dVal, vTypes, vf, vu, act, session.displayName
                                        )
                                    },
                                    onToggleArchivePackage = { pkg, arch ->
                                        ownerViewModel.setServicePackageArchived(garageId, pkg, arch, session.displayName)
                                    }
                                )
                            }
                        )

                        OwnerNavTab.FINANCE -> OwnerFinanceInventoryScreen(
                            initialTab = financeSubTab,
                            onTabChange = { financeSubTab = it },
                            selectedBranchId = selectedBranchId,
                            selectedDateRange = selectedDateRange,
                            metrics = metrics,
                            parts = parts,
                            invoices = invoices,
                            expenses = expenses,
                            jobCards = jobCards,
                            members = garageMembers,
                            bottomPadding = bottomPadding,
                            onAddPart = { editingPart = null; showPartDialog = true },
                            onEditPart = { editingPart = it; showPartDialog = true },
                            onCreateInvoice = { showCreateInvoice = true },
                            onRecordPayment = { paymentTargetInvoice = it },
                            onRecordExpense = { showRecordExpense = true }
                        )

                        OwnerNavTab.ACCESS -> OwnerPermissionEditorScreen(
                            session = session,
                            actionState = authActionState,
                            members = garageMembers,
                            permissionLogs = permissionLogs,
                            bottomPadding = bottomPadding,
                            onAddMember = onAddMember,
                            onSaveMemberPermissions = onSaveMemberPermissions
                        )

                        OwnerNavTab.SETTINGS -> OwnerSettingsAndBranchesScreen(
                            garage = garage,
                            branches = branches,
                            members = garageMembers,
                            jobCards = jobCards,
                            invoices = invoices,
                            preferences = preferences,
                            subscription = subscription,
                            plans = plans,
                            auditLogs = auditLogs,
                            foundationState = foundationState,
                            isBusy = actionState.isBusy,
                            bottomPadding = bottomPadding,
                            onUpdateGarageProfile = ownerViewModel::updateGarageProfile,
                            onSaveBranch = { existingId, name, code, addr, city, contact, active, staffIds, mechIds ->
                                ownerViewModel.saveBranch(garageId, existingId, name, code, addr, city, contact, active, staffIds, mechIds)
                            },
                            onSavePreferences = { ownerViewModel.savePreferences(garageId, it) },
                            onToggleGlassEffects = onToggleGlassEffects,
                            onDemoEmailChange = onDemoEmailChange,
                            onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                            onTestFirebaseContract = onTestFirebaseContract,
                            onPostMessage = onPostMessage
                        )
                    }
                }
            }

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = Color(0xECFFFFFF),
                        contentColor = PrimaryNavy,
                        header = {
                            Spacer(Modifier.height(10.dp))
                            GarageFlowLogo(variant = GarageFlowLogoVariant.MARK_ONLY, markSize = 36.dp)
                            Spacer(Modifier.height(8.dp))
                        }
                    ) {
                        OwnerNavTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = PrimaryNavy,
                                    indicatorColor = ElectricBlueSoft,
                                    unselectedIconColor = SecondaryText,
                                    unselectedTextColor = SecondaryText
                                ),
                                modifier = Modifier.testTag("owner_rail_${tab.route}")
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AppHeader(
                            title = if (activeTab == OwnerNavTab.HOME) null else activeTab.title,
                            subtitle = if (activeTab == OwnerNavTab.HOME) null else activeTab.subtitle,
                            trailingContent = {
                                Surface(onClick = onOpenAccountSheet, color = Color.Transparent, modifier = Modifier.testTag("owner_account_badge")) {
                                    StatusBadge("Owner", BadgeTone.INFO)
                                }
                            }
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { contentArea() }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AppHeader(
                            title = if (activeTab == OwnerNavTab.HOME) null else activeTab.title,
                            subtitle = if (activeTab == OwnerNavTab.HOME) null else activeTab.subtitle,
                            trailingContent = {
                                Surface(onClick = onOpenAccountSheet, color = Color.Transparent, modifier = Modifier.testTag("owner_account_badge")) {
                                    StatusBadge("Owner", BadgeTone.INFO)
                                }
                            }
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { contentArea() }
                    }

                    // Floating glass pill navigation bar
                    val navShape = RoundedCornerShape(GarageFlowRadius.xl)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .shadow(14.dp, navShape, ambientColor = ElectricBlue.copy(alpha = 0.14f), spotColor = PrimaryNavy.copy(alpha = 0.12f))
                            .clip(navShape)
                            .background(GlassNavSurface)
                            .border(0.75.dp, HairlineBorder, navShape)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OwnerNavTab.entries.forEach { tab ->
                                val selected = tab == activeTab
                                val interactionSource = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(GarageFlowRadius.md))
                                        .background(if (selected) ElectricBlueSoft else Color.Transparent)
                                        .clickable(interactionSource = interactionSource, indication = null) { activeTab = tab }
                                        .heightIn(min = 50.dp)
                                        .padding(vertical = 6.dp)
                                        .testTag("owner_nav_${tab.route}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) ElectricBlue else SecondaryText,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                                        color = if (selected) PrimaryNavy else SecondaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (useRail) 16.dp else 94.dp, start = 16.dp, end = 16.dp)
            )
        }
    }

    if (showAddCustomer) {
        CustomerRegistrationDialog(
            existing = editingCustomer,
            allCustomers = customers,
            branches = branches,
            defaultBranchId = selectedBranchId,
            canManageCustomLabels = isOwnerOrAdmin,
            isBusy = actionState.isBusy,
            onDismiss = { showAddCustomer = false; editingCustomer = null },
            onOpenExisting = { match ->
                showAddCustomer = false
                editingCustomer = null
                opsSubTab = 1
                activeTab = OwnerNavTab.OPS
                selectedCustomerId = match.id
            },
            onLinkVehicleToExisting = { match ->
                showAddCustomer = false
                editingCustomer = null
                opsSubTab = 1
                activeTab = OwnerNavTab.OPS
                selectedCustomerId = match.id
                showAddVehicle = true
            },
            onSave = { req ->
                val wasNew = editingCustomer == null
                ownerViewModel.saveCustomerFull(
                    garageId = garageId,
                    existing = editingCustomer,
                    branchId = req.branchId,
                    fullName = req.fullName,
                    phone = req.phone,
                    alternateMobile = req.alternateMobile,
                    email = req.email,
                    address = req.address,
                    city = req.city,
                    state = req.state,
                    pinCode = req.pinCode,
                    preferredContactMethod = req.preferredContactMethod,
                    whatsappConsent = req.whatsappConsent,
                    smsConsent = req.smsConsent,
                    marketingConsent = req.marketingConsent,
                    notes = req.notes,
                    customLabels = req.customLabels,
                    nextServiceDueMs = req.nextServiceDueMs,
                    createdByName = session.displayName,
                    onSaved = { savedId ->
                        if (wasNew && req.optionalVehicleReg.isNotBlank()) {
                            ownerViewModel.addVehicle(
                                garageId, req.branchId, savedId, req.fullName,
                                req.optionalVehicleReg, req.optionalVehicleModel.ifBlank { "Vehicle" },
                                "CAR", "Petrol", "", 0L
                            )
                        }
                        if (wasNew) {
                            opsSubTab = 1
                            activeTab = OwnerNavTab.OPS
                            selectedCustomerId = savedId
                        }
                    }
                )
                showAddCustomer = false
                editingCustomer = null
            }
        )
    }

    if (showCsvDialog) {
        CustomerCsvDialog(
            existingCustomers = customers,
            canImport = canImportCustomers,
            canExport = canExportCustomers,
            isBusy = actionState.isBusy,
            onDismiss = { showCsvDialog = false },
            onConfirmImport = { candidates, onResult ->
                ownerViewModel.importCustomersFromCsv(
                    garageId = garageId,
                    branchId = selectedBranchId,
                    candidates = candidates,
                    createdByName = session.displayName,
                    onDone = onResult
                )
            }
        )
    }

    if (showPlateScanner) {
        NumberPlateScannerDialog(
            existingVehicles = vehicles,
            onDismiss = { showPlateScanner = false },
            onConfirmPlate = { normPlate, matched ->
                showPlateScanner = false
                when (scannerReturnTarget) {
                    "REGISTER" -> {
                        if (matched != null) {
                            showAddVehicle = false
                            editingVehicle = null
                            opsSubTab = 2
                            activeTab = OwnerNavTab.OPS
                            selectedVehicleId = matched.id
                        } else {
                            pendingVehicleReg = normPlate
                            showAddVehicle = true
                        }
                    }
                    "JOBCARD" -> {
                        if (matched != null) {
                            wizardInitialVehicle = matched
                            showNewJobCard = true
                        } else {
                            pendingVehicleReg = normPlate
                            showAddVehicle = true
                        }
                    }
                    else -> {
                        smartEntryVehicle = matched
                        smartEntryPlate = normPlate
                        showSmartEntry = true
                    }
                }
            }
        )
    }

    if (showSmartEntry) {
        SmartVehicleEntryDialog(
            garageId = garageId,
            initialVehicle = smartEntryVehicle,
            initialPlate = smartEntryPlate,
            vehicles = vehicles,
            customers = customers,
            jobCards = jobCards,
            branches = branches,
            members = garageMembers,
            defaultBranchId = selectedBranchId,
            canCreateVehicle = canCreateVehicle,
            canViewCustomerContact = canViewCustomer,
            canUploadPhotos = canUploadVehiclePhotos,
            canCreateJobCard = canCreateJobCard,
            actorName = session.displayName,
            isBusy = actionState.isBusy,
            onDismiss = { showSmartEntry = false; smartEntryVehicle = null; smartEntryPlate = "" },
            onOpenPlateScanner = {
                scannerReturnTarget = "CHECKIN"
                showSmartEntry = false
                showPlateScanner = true
            },
            onRequestAddVehicle = { normPlate ->
                showSmartEntry = false
                editingVehicle = null
                pendingVehicleReg = normPlate
                pendingVehicleCustomerId = ""
                showAddVehicle = true
            },
            onSubmit = { sub ->
                ownerViewModel.createVehicleCheckIn(
                    garageId = garageId,
                    branchId = sub.branchId,
                    vehicle = sub.vehicle,
                    customerId = sub.customerId,
                    customerName = sub.customerName,
                    assignedStaffId = sub.assignedStaffId,
                    assignedStaffName = sub.assignedStaffName,
                    odometerReading = sub.odometerReading,
                    lowerReadingConfirmed = sub.lowerReadingConfirmed,
                    complaint = sub.complaint,
                    conditionSummary = sub.conditionSummary,
                    customerConfirmed = sub.customerConfirmed,
                    createJobCard = sub.createJobCard,
                    inspectionExterior = sub.exterior,
                    inspectionScratches = sub.scratches,
                    inspectionDents = sub.dents,
                    inspectionBrokenParts = sub.brokenParts,
                    inspectionTyres = sub.tyres,
                    inspectionWarningLights = sub.warningLights,
                    inspectionFuelLevel = sub.fuelLevel,
                    inspectionDamageNotes = sub.damageNotes,
                    inspectionChecklist = sub.checklistPassed,
                    inspectionMarkers = sub.markers,
                    photos = sub.photos,
                    actorName = session.displayName,
                    onDone = {
                        showSmartEntry = false
                        smartEntryVehicle = null
                        opsSubTab = 2
                        activeTab = OwnerNavTab.OPS
                        selectedVehicleId = sub.vehicle.id
                    }
                )
            }
        )
    }

    inspectionTargetVehicle?.let { veh ->
        AddVehicleInspectionDialog(
            garageId = garageId,
            vehicle = veh,
            canUploadPhotos = canUploadVehiclePhotos,
            actorName = session.displayName,
            isBusy = actionState.isBusy,
            onDismiss = { inspectionTargetVehicle = null },
            onSave = { ext, scr, den, brk, tyr, warn, fuel, odo, notes, checklist, markers, photos ->
                ownerViewModel.saveVehicleInspection(
                    garageId, veh, "", "", ext, scr, den, brk, tyr, warn, fuel, odo, notes, checklist, markers, photos, session.displayName
                )
                inspectionTargetVehicle = null
            }
        )
    }

    if (showAddVehicle) {
        VehicleRegistrationDialog(
            garageId = garageId,
            existing = editingVehicle,
            allVehicles = vehicles,
            customers = customers,
            branches = branches,
            defaultBranchId = selectedBranchId,
            initialRegNumber = pendingVehicleReg,
            initialCustomerId = pendingVehicleCustomerId,
            canCreateCustomer = canCreateCustomer,
            canUploadPhotos = canUploadVehiclePhotos,
            actorName = session.displayName,
            isBusy = actionState.isBusy,
            onDismiss = { showAddVehicle = false; editingVehicle = null; pendingVehicleReg = ""; pendingVehicleCustomerId = "" },
            onOpenExistingVehicle = { dup ->
                showAddVehicle = false
                editingVehicle = null
                opsSubTab = 2
                activeTab = OwnerNavTab.OPS
                selectedVehicleId = dup.id
            },
            onRequestAddCustomer = {
                showAddVehicle = false
                editingCustomer = null
                showAddCustomer = true
            },
            onOpenPlateScanner = {
                scannerReturnTarget = "REGISTER"
                showPlateScanner = true
            },
            onSave = { req ->
                val wasNew = editingVehicle == null
                ownerViewModel.saveVehicleFull(
                    garageId = garageId,
                    existing = editingVehicle,
                    branchId = req.branchId,
                    customerId = req.customerId,
                    customerName = req.customerName,
                    regNumber = req.regNumber,
                    manufacturer = req.manufacturer,
                    model = req.model,
                    variant = req.variant,
                    vehicleType = req.vehicleType,
                    fuelType = req.fuelType,
                    transmission = req.transmission,
                    colour = req.colour,
                    year = req.year,
                    engineNumber = req.engineNumber,
                    chassisNumber = req.chassisNumber,
                    odometer = req.odometer,
                    photoReferences = req.photoReferences,
                    nextServiceDateMs = req.nextServiceDateMs,
                    nextServiceOdometer = req.nextServiceOdometer,
                    insuranceExpiryMs = req.insuranceExpiryMs,
                    pucExpiryMs = req.pucExpiryMs,
                    actorName = session.displayName,
                    onSaved = { savedId ->
                        if (wasNew) {
                            opsSubTab = 2
                            activeTab = OwnerNavTab.OPS
                            selectedVehicleId = savedId
                        }
                    }
                )
                showAddVehicle = false
                editingVehicle = null
                pendingVehicleReg = ""
                pendingVehicleCustomerId = ""
            }
        )
    }

    if (showNewJobCard) {
        CreateJobCardWizardDialog(
            garageId = garageId,
            vehicles = vehicles,
            customers = customers,
            checkIns = vehicleCheckIns,
            branches = branches,
            defaultBranchId = selectedBranchId,
            initialVehicle = wizardInitialVehicle,
            canCreateVehicle = canCreateVehicle,
            canUploadPhotos = canUploadVehiclePhotos,
            actorName = session.displayName,
            isBusy = actionState.isBusy,
            onDismiss = { showNewJobCard = false; wizardInitialVehicle = null },
            onOpenPlateScanner = {
                scannerReturnTarget = "JOBCARD"
                showNewJobCard = false
                showPlateScanner = true
            },
            onRequestAddVehicle = {
                showNewJobCard = false
                editingVehicle = null
                pendingVehicleReg = ""
                showAddVehicle = true
            },
            onSubmit = { sub ->
                ownerViewModel.createJobCardFull(
                    garageId = garageId,
                    branchId = sub.branchId,
                    vehicle = sub.vehicle,
                    customerId = sub.customerId,
                    customerName = sub.customerName,
                    customerPhone = sub.customerPhone,
                    customerEmail = sub.customerEmail,
                    checkInId = sub.checkInId,
                    odometerReading = sub.odometerReading,
                    fuelLevel = sub.fuelLevel,
                    vehicleCondition = sub.vehicleCondition,
                    arrivalNotes = sub.arrivalNotes,
                    arrivalPhotos = sub.arrivalPhotos,
                    complaints = sub.complaints,
                    priority = sub.priority,
                    dueDateMs = sub.dueDateMs,
                    idempotencyKey = sub.idempotencyKey,
                    actorName = session.displayName,
                    onCreated = { jobId, _ ->
                        opsSubTab = 0
                        activeTab = OwnerNavTab.OPS
                        selectedJobCardId = jobId
                    }
                )
                showNewJobCard = false
                wizardInitialVehicle = null
            }
        )
    }

    if (showTemplatesDialog) {
        InspectionTemplateDialog(
            template = inspectionTemplate,
            isBusy = actionState.isBusy,
            onDismiss = { showTemplatesDialog = false },
            onSave = { cats, qcItems, terms ->
                ownerViewModel.saveInspectionTemplate(garageId, cats, qcItems, terms)
                showTemplatesDialog = false
            }
        )
    }

    if (showCreateInvoice) {
        CreateInvoiceDialog(
            jobCards = jobCards,
            branches = branches,
            defaultBranchId = selectedBranchId,
            gstEnabled = preferences.gstEnabled,
            gstRatePercent = preferences.gstRatePercent,
            isBusy = actionState.isBusy,
            onDismiss = { showCreateInvoice = false },
            onSave = { bId, jId, cId, cName, reg, labour, partsAmt, disc, tax, collected ->
                ownerViewModel.createInvoice(garageId, bId, jId, cId, cName, reg, labour, partsAmt, disc, tax, collected)
                showCreateInvoice = false
            }
        )
    }

    paymentTargetInvoice?.let { inv ->
        RecordPaymentDialog(
            invoice = inv,
            isBusy = actionState.isBusy,
            onDismiss = { paymentTargetInvoice = null },
            onSave = { amt ->
                ownerViewModel.recordPayment(garageId, inv, amt)
                paymentTargetInvoice = null
            }
        )
    }

    if (showRecordExpense) {
        RecordExpenseDialog(
            branches = branches,
            defaultBranchId = selectedBranchId,
            isBusy = actionState.isBusy,
            onDismiss = { showRecordExpense = false },
            onSave = { bId, cat, desc, amt ->
                ownerViewModel.recordExpense(garageId, bId, cat, desc, amt)
                showRecordExpense = false
            }
        )
    }

    if (showPartDialog) {
        AddEditPartDialog(
            existing = editingPart,
            branches = branches,
            defaultBranchId = selectedBranchId,
            isBusy = actionState.isBusy,
            onDismiss = { showPartDialog = false },
            onSave = { bId, existingId, name, sku, cat, qty, minStock, cost, sell ->
                ownerViewModel.savePart(garageId, bId, existingId, name, sku, cat, qty, minStock, cost, sell)
                showPartDialog = false
            }
        )
    }

    if (showNotifications) {
        OwnerNotificationsDialog(
            notifications = notifications,
            onMarkRead = { ownerViewModel.markNotificationRead(garageId, it) },
            onMarkAllRead = { ownerViewModel.markAllNotificationsRead(garageId) },
            onDismiss = { showNotifications = false }
        )
    }
}
