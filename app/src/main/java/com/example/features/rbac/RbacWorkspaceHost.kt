package com.example.features.rbac

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.auth.AuthorizationService
import com.example.core.auth.Permission
import com.example.core.auth.RbacRoutes
import com.example.core.utils.WindowWidthClass
import com.example.core.utils.calculateWindowWidthClass
import com.example.core.utils.contentMaxWidth
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.AppHeader
import com.example.core.widgets.GarageFlowLogo
import com.example.core.widgets.GarageFlowLogoVariant
import com.example.core.widgets.StatusBadge
import com.example.data.models.AuthSessionState
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvitation
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePermissionLog
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
import com.example.features.authentication.AuthUiActionState
import com.example.features.foundation.DesignSystemTab
import com.example.features.foundation.FirebaseTab
import com.example.features.foundation.FoundationUiState
import com.example.features.foundation.RolePlaceholderScreen
import com.example.features.foundation.RolesTab
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.GlassFallbackSurface
import com.example.ui.theme.GlassNavSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LocalGarageFlowVisualSettings
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

private data class RbacNavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private const val ROUTE_SYSTEM_HUB = "system_hub"

@Composable
fun RbacWorkspaceHost(
    session: AuthSessionState.ActiveSession,
    actionState: AuthUiActionState,
    foundationState: FoundationUiState,
    adminGarages: List<FirestoreGarage>,
    garageMembers: List<FirestoreGarageMember>,
    permissionLogs: List<FirestorePermissionLog>,
    auditLogs: List<FirestoreAuditLog>,
    invitations: List<FirestoreGarageInvitation>,
    onOpenAccountSheet: () -> Unit,
    onUpdateGarageStatus: (String, RegistrationStatus, String) -> Unit,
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
    val snackbarHostState = remember { SnackbarHostState() }
    var currentRoute by remember(session.uid) { mutableStateOf(RbacRoutes.ROUTE_DASHBOARD) }
    var previewRole by remember(session.uid) { mutableStateOf<UserRole?>(null) }

    LaunchedEffect(foundationState.snackbarMessage) {
        val message = foundationState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeMessage()
    }

    // Dynamic navigation destinations filtered strictly via AuthorizationService
    val navDestinations = remember(session.authContext) {
        buildList {
            add(
                RbacNavDestination(
                    route = RbacRoutes.ROUTE_DASHBOARD,
                    label = "Home",
                    selectedIcon = Icons.Rounded.Dashboard,
                    unselectedIcon = Icons.Outlined.Dashboard
                )
            )
            if (AuthorizationService.canAccessRoute(session.authContext, RbacRoutes.ROUTE_OWNER_PERMISSIONS)) {
                add(
                    RbacNavDestination(
                        route = RbacRoutes.ROUTE_OWNER_PERMISSIONS,
                        label = "Access",
                        selectedIcon = Icons.Rounded.LockReset,
                        unselectedIcon = Icons.Outlined.LockReset
                    )
                )
            }
            if (AuthorizationService.canAccessRoute(session.authContext, RbacRoutes.ROUTE_AUDIT_LOGS)) {
                add(
                    RbacNavDestination(
                        route = RbacRoutes.ROUTE_AUDIT_LOGS,
                        label = "Logs",
                        selectedIcon = Icons.Rounded.History,
                        unselectedIcon = Icons.Outlined.History
                    )
                )
            }
            if (AuthorizationService.canAccessRoute(session.authContext, RbacRoutes.ROUTE_DESIGN)) {
                add(
                    RbacNavDestination(
                        route = ROUTE_SYSTEM_HUB,
                        label = "System",
                        selectedIcon = Icons.Rounded.Shield,
                        unselectedIcon = Icons.Outlined.Shield
                    )
                )
            }
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        previewRole = null
        currentRoute = route
    }

    if (previewRole != null) {
        RolePlaceholderScreen(
            role = previewRole!!,
            onBack = { previewRole = null }
        )
        return
    }

    if (currentRoute != RbacRoutes.ROUTE_DASHBOARD) {
        BackHandler { currentRoute = RbacRoutes.ROUTE_DASHBOARD }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backPressedOnce by remember { mutableStateOf(false) }
    BackHandler(enabled = currentRoute == RbacRoutes.ROUTE_DASHBOARD && previewRole == null) {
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

    AmbientGlowBackground(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthClass = calculateWindowWidthClass(maxWidth)
            val useNavigationRail = widthClass == WindowWidthClass.Expanded
            val maxContentWidth = contentMaxWidth(widthClass)
            val bottomPadding = if (useNavigationRail || navDestinations.size <= 1) 28.dp else 104.dp

            val headerTitle = when (currentRoute) {
                RbacRoutes.ROUTE_DASHBOARD -> null
                RbacRoutes.ROUTE_OWNER_PERMISSIONS -> "Permission Editor"
                RbacRoutes.ROUTE_AUDIT_LOGS -> "Audit Trail"
                ROUTE_SYSTEM_HUB -> "Foundation & System"
                else -> "GarageFlow"
            }
            val headerSubtitle = when (currentRoute) {
                RbacRoutes.ROUTE_DASHBOARD -> null
                RbacRoutes.ROUTE_OWNER_PERMISSIONS -> "Role Boundaries & Member Access"
                RbacRoutes.ROUTE_AUDIT_LOGS -> "Immutable Governance Logs"
                ROUTE_SYSTEM_HUB -> "Design Tokens, Role Matrix & Firebase"
                else -> null
            }

            val contentArea: @Composable () -> Unit = {
                Crossfade(
                    targetState = currentRoute,
                    label = "rbacRouteCrossfade",
                    modifier = Modifier
                        .widthIn(max = maxContentWidth)
                        .fillMaxSize()
                ) { route ->
                    val effectiveGuardRoute = if (route == ROUTE_SYSTEM_HUB) RbacRoutes.ROUTE_DESIGN else route
                    val isAllowed = AuthorizationService.canAccessRoute(session.authContext, effectiveGuardRoute)
                    if (!isAllowed) {
                        AccessRestrictedScreen(
                            routeName = route,
                            roleLabel = session.role.displayName,
                            onBackToDashboard = { currentRoute = RbacRoutes.ROUTE_DASHBOARD }
                        )
                    } else {
                        when (route) {
                            RbacRoutes.ROUTE_DASHBOARD -> when (session.role) {
                                UserRole.ADMIN -> AdminDashboardScreen(
                                    session = session,
                                    garages = adminGarages,
                                    auditLogs = auditLogs,
                                    isUpdatingGarage = actionState.isUpdatingGarage,
                                    bottomPadding = bottomPadding,
                                    onUpdateGarageStatus = onUpdateGarageStatus,
                                    onOpenRoute = navigateTo,
                                    onOpenAccountSheet = onOpenAccountSheet
                                )
                                UserRole.OWNER -> OwnerDashboardScreen(
                                    session = session,
                                    members = garageMembers,
                                    invitations = invitations,
                                    permissionLogs = permissionLogs,
                                    bottomPadding = bottomPadding,
                                    onOpenRoute = navigateTo,
                                    onOpenAccountSheet = onOpenAccountSheet
                                )
                                UserRole.STAFF -> StaffDashboardScreen(
                                    session = session,
                                    bottomPadding = bottomPadding
                                )
                                UserRole.MECHANIC -> MechanicDashboardScreen(
                                    session = session,
                                    bottomPadding = bottomPadding
                                )
                                UserRole.HELPER -> HelperDashboardScreen(
                                    session = session,
                                    bottomPadding = bottomPadding
                                )
                            }

                            RbacRoutes.ROUTE_OWNER_PERMISSIONS -> OwnerPermissionEditorScreen(
                                session = session,
                                actionState = actionState,
                                members = garageMembers,
                                permissionLogs = permissionLogs,
                                bottomPadding = bottomPadding,
                                onAddMember = onAddMember,
                                onSaveMemberPermissions = onSaveMemberPermissions
                            )

                            RbacRoutes.ROUTE_AUDIT_LOGS -> AuditLogsScreen(
                                auditLogs = auditLogs,
                                permissionLogs = permissionLogs,
                                bottomPadding = bottomPadding
                            )

                            ROUTE_SYSTEM_HUB -> SystemFoundationHub(
                                foundationState = foundationState,
                                bottomPadding = bottomPadding,
                                onToggleGlassEffects = onToggleGlassEffects,
                                onDemoEmailChange = onDemoEmailChange,
                                onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                                onTestFirebaseContract = onTestFirebaseContract,
                                onPostMessage = onPostMessage,
                                onInspectRole = { previewRole = it }
                            )

                            else -> AccessRestrictedScreen(
                                routeName = route,
                                roleLabel = session.role.displayName,
                                onBackToDashboard = { currentRoute = RbacRoutes.ROUTE_DASHBOARD }
                            )
                        }
                    }
                }
            }

            if (useNavigationRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (navDestinations.size > 1) {
                        RbacNavRail(
                            destinations = navDestinations,
                            selectedRoute = currentRoute,
                            onSelectRoute = navigateTo
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        AppHeader(
                            title = headerTitle,
                            subtitle = headerSubtitle,
                            showBackButton = currentRoute != RbacRoutes.ROUTE_DASHBOARD,
                            onBackClick = { currentRoute = RbacRoutes.ROUTE_DASHBOARD },
                            trailingContent = {
                                Surface(
                                    onClick = onOpenAccountSheet,
                                    color = Color.Transparent,
                                    modifier = Modifier.testTag("header_account_badge")
                                ) {
                                    StatusBadge(
                                        label = session.role.displayName,
                                        tone = roleBadgeTone(session.role)
                                    )
                                }
                            }
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            contentArea()
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        AppHeader(
                            title = headerTitle,
                            subtitle = headerSubtitle,
                            showBackButton = currentRoute != RbacRoutes.ROUTE_DASHBOARD,
                            onBackClick = { currentRoute = RbacRoutes.ROUTE_DASHBOARD },
                            trailingContent = {
                                Surface(
                                    onClick = onOpenAccountSheet,
                                    color = Color.Transparent,
                                    modifier = Modifier.testTag("header_account_badge")
                                ) {
                                    StatusBadge(
                                        label = session.role.displayName,
                                        tone = roleBadgeTone(session.role)
                                    )
                                }
                            }
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            contentArea()
                        }
                    }

                    if (navDestinations.size > 1) {
                        RbacGlassBottomBar(
                            destinations = navDestinations,
                            selectedRoute = currentRoute,
                            onSelectRoute = navigateTo,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (useNavigationRail) 16.dp else 92.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

/**
 * Preserves all Prompt 01 Foundation modules (Design System, Role Matrix, Firebase Setup)
 * inside a clean guarded hub accessible to Admin & Owner accounts.
 */
@Composable
private fun SystemFoundationHub(
    foundationState: FoundationUiState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onPostMessage: (String) -> Unit,
    onInspectRole: (UserRole) -> Unit
) {
    var subTab by remember { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SelectablePillChip(
                label = "Design",
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier.weight(1f)
            )
            SelectablePillChip(
                label = "Roles",
                selected = subTab == 1,
                onClick = { subTab = 1 },
                modifier = Modifier.weight(1f)
            )
            SelectablePillChip(
                label = "Firebase",
                selected = subTab == 2,
                onClick = { subTab = 2 },
                modifier = Modifier.weight(1f)
            )
        }

        Box(modifier = Modifier.weight(1f).padding(bottom = if (bottomPadding > 60.dp) 0.dp else 0.dp)) {
            when (subTab) {
                0 -> DesignSystemTab(
                    uiState = foundationState,
                    onToggleGlassEffects = onToggleGlassEffects,
                    onDemoEmailChange = onDemoEmailChange,
                    onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                    onShowFeedback = onPostMessage
                )
                1 -> RolesTab(onRoleSelected = onInspectRole)
                2 -> FirebaseTab(
                    uiState = foundationState,
                    onTestConnection = onTestFirebaseContract,
                    onCopied = onPostMessage
                )
            }
        }
    }
}

@Composable
private fun RbacGlassBottomBar(
    destinations: List<RbacNavDestination>,
    selectedRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassEnabled = LocalGarageFlowVisualSettings.current.glassEffectsEnabled
    val pillShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (glassEnabled) 20.dp else 6.dp,
                    shape = pillShape,
                    ambientColor = PrimaryNavy.copy(alpha = 0.14f),
                    spotColor = ElectricBlue.copy(alpha = 0.18f)
                )
                .clip(pillShape)
                .background(
                    if (glassEnabled) {
                        Brush.verticalGradient(listOf(GlassNavSurface, Color(0xDDF4F8FF)))
                    } else {
                        Brush.verticalGradient(listOf(GlassFallbackSurface, CardSurface))
                    }
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.96f), HairlineBorder)),
                    shape = pillShape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val isSelected = dest.route == selectedRoute
                val activeBg by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlueSoft else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "rbacNavPillBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlue else SecondaryText,
                    label = "rbacNavIconTint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) PrimaryNavy else SecondaryText,
                    label = "rbacNavLabelColor"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(GarageFlowRadius.pill))
                        .background(activeBg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectRoute(dest.route) }
                        )
                        .testTag("rbac_nav_${dest.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = dest.label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RbacNavRail(
    destinations: List<RbacNavDestination>,
    selectedRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = Color(0xECFFFFFF),
        contentColor = PrimaryNavy,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            GarageFlowLogo(variant = GarageFlowLogoVariant.MARK_ONLY, markSize = 40.dp)
            Spacer(modifier = Modifier.height(12.dp))
        }
    ) {
        destinations.forEach { dest ->
            val selected = dest.route == selectedRoute
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectRoute(dest.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label
                    )
                },
                label = { Text(dest.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ElectricBlue,
                    selectedTextColor = PrimaryNavy,
                    indicatorColor = ElectricBlueSoft,
                    unselectedIconColor = SecondaryText,
                    unselectedTextColor = SecondaryText
                ),
                modifier = Modifier.testTag("rbac_rail_${dest.route}")
            )
        }
    }
}
