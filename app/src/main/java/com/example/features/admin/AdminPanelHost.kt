package com.example.features.admin

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Dashboard
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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
import com.example.data.models.AdminAnalyticsCalculator
import com.example.data.models.AuthSessionState
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.TicketStatus
import com.example.data.models.UserRole
import com.example.features.foundation.DesignSystemTab
import com.example.features.foundation.FirebaseTab
import com.example.features.foundation.FoundationUiState
import com.example.features.foundation.RolePlaceholderScreen
import com.example.features.foundation.RolesTab
import com.example.features.rbac.AccessRestrictedScreen
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

private enum class AdminSection(
    val label: String,
    val title: String,
    val subtitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW("Overview", "Admin Dashboard", "Platform Overview & Analytics", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    GARAGES("Garages", "Garage Management", "Approvals, Status & Records", Icons.Rounded.Business, Icons.Outlined.Business),
    PEOPLE("People", "Owners & Users", "Accounts & Platform Access", Icons.Rounded.Group, Icons.Outlined.Group),
    BILLING("Billing", "Plans & Payments", "Subscriptions & Verified Ledger", Icons.Rounded.CreditCard, Icons.Outlined.CreditCard),
    COMMS("Support", "Comms & Support", "Announcements & Ticket Desk", Icons.Rounded.Campaign, Icons.Outlined.Campaign),
    LOGS("Logs", "Logs & Settings", "Immutable Audit Trail & Config", Icons.Rounded.History, Icons.Outlined.History),
    SYSTEM("System", "Foundation Hub", "Design Tokens, Roles & Firebase", Icons.Rounded.Shield, Icons.Outlined.Shield)
}

@Composable
fun AdminPanelHost(
    session: AuthSessionState.ActiveSession,
    adminViewModel: AdminViewModel,
    garages: List<FirestoreGarage>,
    auditLogs: List<FirestoreAuditLog>,
    foundationState: FoundationUiState,
    onOpenAccountSheet: () -> Unit,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onPostMessage: (String) -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Hard RBAC guard: only verified Platform Admin accounts may enter Admin Panel
    if (!session.isPlatformAdmin || !AuthorizationService.hasPermission(session.authContext, Permission.PLATFORM_MANAGE)) {
        AmbientGlowBackground(modifier = modifier) {
            AccessRestrictedScreen(
                routeName = "admin/panel",
                roleLabel = session.role.displayName,
                onBackToDashboard = onOpenAccountSheet
            )
        }
        return
    }

    LaunchedEffect(session.uid) {
        adminViewModel.ensureStarted(session.uid)
    }

    val allUsers by adminViewModel.allUsers.collectAsStateWithLifecycle()
    val allMembers by adminViewModel.allMembers.collectAsStateWithLifecycle()
    val plans by adminViewModel.plans.collectAsStateWithLifecycle()
    val subscriptions by adminViewModel.subscriptions.collectAsStateWithLifecycle()
    val payments by adminViewModel.payments.collectAsStateWithLifecycle()
    val tickets by adminViewModel.tickets.collectAsStateWithLifecycle()
    val ticketReplies by adminViewModel.ticketReplies.collectAsStateWithLifecycle()
    val announcements by adminViewModel.announcements.collectAsStateWithLifecycle()
    val settings by adminViewModel.settings.collectAsStateWithLifecycle()
    val dateFilter by adminViewModel.dateFilter.collectAsStateWithLifecycle()
    val customStartMs by adminViewModel.customStartMs.collectAsStateWithLifecycle()
    val customEndMs by adminViewModel.customEndMs.collectAsStateWithLifecycle()
    val actionState by adminViewModel.actionState.collectAsStateWithLifecycle()

    val metrics = remember(garages, allUsers, allMembers, plans, subscriptions, payments, dateFilter, customStartMs, customEndMs) {
        val (start, end) = AdminAnalyticsCalculator.filterWindowMillis(dateFilter, customStartMs, customEndMs)
        AdminAnalyticsCalculator.calculate(garages, allUsers, allMembers, plans, subscriptions, payments, start, end)
    }
    val openTicketsCount = remember(tickets) {
        tickets.count { it.parsedStatus in setOf(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, TicketStatus.WAITING_FOR_RESPONSE) }
    }

    var section by remember(session.uid) { mutableStateOf(AdminSection.OVERVIEW) }
    var previewRole by remember(session.uid) { mutableStateOf<UserRole?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backPressedOnce by remember { mutableStateOf(false) }

    BackHandler(enabled = section != AdminSection.OVERVIEW && previewRole == null) {
        section = AdminSection.OVERVIEW
    }

    BackHandler(enabled = section == AdminSection.OVERVIEW && previewRole == null) {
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
        adminViewModel.clearFeedback()
    }
    LaunchedEffect(foundationState.snackbarMessage) {
        val msg = foundationState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onConsumeMessage()
    }

    if (previewRole != null) {
        RolePlaceholderScreen(role = previewRole!!, onBack = { previewRole = null })
        return
    }

    AmbientGlowBackground(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthClass = calculateWindowWidthClass(maxWidth)
            val useRail = widthClass == WindowWidthClass.Expanded
            val maxContentWidth = contentMaxWidth(widthClass)
            val bottomPadding = if (useRail) 28.dp else 92.dp

            val contentArea: @Composable () -> Unit = {
                Crossfade(
                    targetState = section,
                    label = "adminSectionCrossfade",
                    modifier = Modifier.widthIn(max = maxContentWidth).fillMaxSize()
                ) { active ->
                    when (active) {
                        AdminSection.OVERVIEW -> AdminOverviewScreen(
                            metrics = metrics,
                            dateFilter = dateFilter,
                            maintenanceMode = settings.maintenanceMode,
                            openTicketsCount = openTicketsCount,
                            onSelectDateFilter = adminViewModel::setDateFilter,
                            bottomPadding = bottomPadding
                        )
                        AdminSection.GARAGES -> AdminGaragesScreen(
                            garages = garages,
                            users = allUsers,
                            allMembers = allMembers,
                            subscriptions = subscriptions,
                            payments = payments,
                            auditLogs = auditLogs,
                            isBusy = actionState.isBusy,
                            onUpdateGarageStatus = adminViewModel::updateGarageStatus,
                            bottomPadding = bottomPadding
                        )
                        AdminSection.PEOPLE -> AdminPeopleScreen(
                            users = allUsers,
                            garages = garages,
                            subscriptions = subscriptions,
                            auditLogs = auditLogs,
                            isBusy = actionState.isBusy,
                            onUpdateUserActive = adminViewModel::updateUserActive,
                            bottomPadding = bottomPadding
                        )
                        AdminSection.BILLING -> AdminBillingScreen(
                            plans = plans,
                            subscriptions = subscriptions,
                            payments = payments,
                            garages = garages,
                            isBusy = actionState.isBusy,
                            onSavePlan = adminViewModel::savePlan,
                            onAssignSubscription = adminViewModel::assignSubscription,
                            bottomPadding = bottomPadding
                        )
                        AdminSection.COMMS -> AdminCommsAndSupportScreen(
                            adminDisplayName = session.displayName,
                            plans = plans,
                            announcements = announcements,
                            tickets = tickets,
                            ticketReplies = ticketReplies,
                            isBusy = actionState.isBusy,
                            onCreateAnnouncement = adminViewModel::createAnnouncement,
                            onSelectTicketForReplies = adminViewModel::selectTicketForReplies,
                            onUpdateTicket = adminViewModel::updateTicket,
                            onSendReply = adminViewModel::sendTicketReply,
                            bottomPadding = bottomPadding
                        )
                        AdminSection.LOGS -> AdminLogsAndSettingsScreen(
                            auditLogs = auditLogs,
                            settings = settings,
                            isBusy = actionState.isBusy,
                            onSaveSettings = adminViewModel::saveSettings,
                            bottomPadding = bottomPadding
                        )
                        AdminSection.SYSTEM -> {
                            var subTab by remember { mutableIntStateOf(0) }
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SelectablePillChip("Design", subTab == 0, { subTab = 0 }, Modifier.weight(1f))
                                    SelectablePillChip("Roles", subTab == 1, { subTab = 1 }, Modifier.weight(1f))
                                    SelectablePillChip("Firebase", subTab == 2, { subTab = 2 }, Modifier.weight(1f))
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    when (subTab) {
                                        0 -> DesignSystemTab(foundationState, onToggleGlassEffects, onDemoEmailChange, onDemoWorkshopCodeChange, onPostMessage)
                                        1 -> RolesTab(onRoleSelected = { previewRole = it })
                                        else -> FirebaseTab(foundationState, onTestFirebaseContract, onPostMessage)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (useRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = Color(0xECFFFFFF),
                        contentColor = PrimaryNavy,
                        header = {
                            Spacer(Modifier.height(10.dp))
                            GarageFlowLogo(variant = GarageFlowLogoVariant.MARK_ONLY, markSize = 36.dp)
                            Spacer(Modifier.height(8.dp))
                        }
                    ) {
                        AdminSection.entries.forEach { s ->
                            val selected = s == section
                            NavigationRailItem(
                                selected = selected,
                                onClick = { section = s },
                                icon = { Icon(if (selected) s.selectedIcon else s.unselectedIcon, contentDescription = s.label) },
                                label = { Text(s.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = PrimaryNavy,
                                    indicatorColor = ElectricBlueSoft,
                                    unselectedIconColor = SecondaryText,
                                    unselectedTextColor = SecondaryText
                                ),
                                modifier = Modifier.testTag("admin_rail_${s.name.lowercase()}")
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AppHeader(
                            title = if (section == AdminSection.OVERVIEW) null else section.title,
                            subtitle = if (section == AdminSection.OVERVIEW) null else section.subtitle,
                            trailingContent = {
                                Surface(onClick = onOpenAccountSheet, color = Color.Transparent, modifier = Modifier.testTag("header_account_badge")) {
                                    StatusBadge("Admin", BadgeTone.INFO)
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
                            title = if (section == AdminSection.OVERVIEW) null else section.title,
                            subtitle = if (section == AdminSection.OVERVIEW) null else section.subtitle,
                            trailingContent = {
                                Surface(onClick = onOpenAccountSheet, color = Color.Transparent, modifier = Modifier.testTag("header_account_badge")) {
                                    StatusBadge("Admin", BadgeTone.INFO)
                                }
                            }
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) { contentArea() }
                    }

                    // Compact scrollable glass bottom bar for all 7 Admin sections
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color(0xEBFFFFFF))
                            .border(width = 0.5.dp, color = HairlineBorder)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AdminSection.entries.forEach { s ->
                                SelectablePillChip(
                                    label = s.label,
                                    selected = section == s,
                                    onClick = { section = s },
                                    modifier = Modifier.testTag("admin_nav_${s.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (useRail) 16.dp else 74.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}
