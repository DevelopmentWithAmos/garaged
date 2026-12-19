package com.example.features.foundation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.app.router.FoundationTab
import com.example.core.utils.WindowWidthClass
import com.example.core.utils.calculateWindowWidthClass
import com.example.core.utils.contentMaxWidth
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.AppHeader
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GarageFlowNavigationRail
import com.example.core.widgets.GlassBottomNavigation
import com.example.core.widgets.StatusBadge
import com.example.data.models.UserRole

@Composable
fun FoundationShellScreen(
    uiState: FoundationUiState,
    activeRoleLabel: String = "Foundation",
    onOpenAccount: (() -> Unit)? = null,
    onSelectTab: (FoundationTab) -> Unit,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onRoleSelected: (UserRole) -> Unit,
    onReplaySplash: () -> Unit,
    onPostMessage: (String) -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeMessage()
    }

    AmbientGlowBackground(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthClass = calculateWindowWidthClass(maxWidth)
            val useNavigationRail = widthClass == WindowWidthClass.Expanded
            val maxContentWidth = contentMaxWidth(widthClass)

            if (useNavigationRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    GarageFlowNavigationRail(
                        selectedTab = uiState.selectedTab,
                        onTabSelected = onSelectTab
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        FoundationHeader(
                            selectedTab = uiState.selectedTab,
                            activeRoleLabel = activeRoleLabel,
                            onOpenAccount = onOpenAccount
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            FoundationTabContent(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onToggleGlassEffects = onToggleGlassEffects,
                                onDemoEmailChange = onDemoEmailChange,
                                onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                                onTestFirebaseContract = onTestFirebaseContract,
                                onRoleSelected = onRoleSelected,
                                onReplaySplash = onReplaySplash,
                                onPostMessage = onPostMessage,
                                modifier = Modifier.widthIn(max = maxContentWidth)
                            )
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        FoundationHeader(
                            selectedTab = uiState.selectedTab,
                            activeRoleLabel = activeRoleLabel,
                            onOpenAccount = onOpenAccount
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            FoundationTabContent(
                                uiState = uiState,
                                onSelectTab = onSelectTab,
                                onToggleGlassEffects = onToggleGlassEffects,
                                onDemoEmailChange = onDemoEmailChange,
                                onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                                onTestFirebaseContract = onTestFirebaseContract,
                                onRoleSelected = onRoleSelected,
                                onReplaySplash = onReplaySplash,
                                onPostMessage = onPostMessage,
                                modifier = Modifier.widthIn(max = maxContentWidth)
                            )
                        }
                    }

                    GlassBottomNavigation(
                        selectedTab = uiState.selectedTab,
                        onTabSelected = onSelectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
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

@Composable
private fun FoundationHeader(
    selectedTab: FoundationTab,
    activeRoleLabel: String,
    onOpenAccount: (() -> Unit)?
) {
    val headerTitle = when (selectedTab) {
        FoundationTab.OVERVIEW -> null
        FoundationTab.DESIGN -> "Design System"
        FoundationTab.ROLES -> "Role Navigation"
        FoundationTab.FIREBASE -> "Firebase Setup"
    }
    val headerSubtitle = when (selectedTab) {
        FoundationTab.OVERVIEW -> null
        FoundationTab.DESIGN -> "White SaaS & Glassmorphism Tokens"
        FoundationTab.ROLES -> "RBAC Guards & Feature Modules"
        FoundationTab.FIREBASE -> "Service Contracts & CLI Guide"
    }
    AppHeader(
        title = headerTitle,
        subtitle = headerSubtitle,
        trailingContent = {
            androidx.compose.material3.Surface(
                onClick = { onOpenAccount?.invoke() },
                color = Color.Transparent,
                modifier = Modifier.testTag("header_account_badge")
            ) {
                StatusBadge(
                    label = activeRoleLabel,
                    tone = BadgeTone.INFO
                )
            }
        }
    )
}

@Composable
private fun FoundationTabContent(
    uiState: FoundationUiState,
    onSelectTab: (FoundationTab) -> Unit,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onRoleSelected: (UserRole) -> Unit,
    onReplaySplash: () -> Unit,
    onPostMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Crossfade(
        targetState = uiState.selectedTab,
        label = "foundationTabCrossfade",
        modifier = modifier.fillMaxSize()
    ) { tab ->
        when (tab) {
            FoundationTab.OVERVIEW -> OverviewTab(
                onExploreDesignSystem = { onSelectTab(FoundationTab.DESIGN) },
                onOpenFirebaseTab = { onSelectTab(FoundationTab.FIREBASE) },
                onOpenRolesTab = { onSelectTab(FoundationTab.ROLES) },
                onRoleClick = onRoleSelected,
                onReplaySplash = onReplaySplash
            )

            FoundationTab.DESIGN -> DesignSystemTab(
                uiState = uiState,
                onToggleGlassEffects = onToggleGlassEffects,
                onDemoEmailChange = onDemoEmailChange,
                onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                onShowFeedback = onPostMessage
            )

            FoundationTab.ROLES -> RolesTab(
                onRoleSelected = onRoleSelected
            )

            FoundationTab.FIREBASE -> FirebaseTab(
                uiState = uiState,
                onTestConnection = onTestFirebaseContract,
                onCopied = onPostMessage
            )
        }
    }
}
