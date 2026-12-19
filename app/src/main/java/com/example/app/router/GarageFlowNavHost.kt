package com.example.app.router

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.models.UserRole
import com.example.features.foundation.FoundationShellScreen
import com.example.features.foundation.FoundationUiState
import com.example.features.foundation.RolePlaceholderScreen
import com.example.features.splash.SplashScreen

@Composable
fun GarageFlowNavHost(
    uiState: FoundationUiState,
    activeRoleLabel: String = "Foundation",
    onOpenAccount: (() -> Unit)? = null,
    onSelectTab: (FoundationTab) -> Unit,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onPostMessage: (String) -> Unit,
    onConsumeMessage: () -> Unit,
    startDestination: String = GarageFlowRoutes.ROUTE_FOUNDATION
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable(GarageFlowRoutes.ROUTE_SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(GarageFlowRoutes.ROUTE_FOUNDATION) {
                        popUpTo(GarageFlowRoutes.ROUTE_SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(GarageFlowRoutes.ROUTE_FOUNDATION) {
            FoundationShellScreen(
                uiState = uiState,
                activeRoleLabel = activeRoleLabel,
                onOpenAccount = onOpenAccount,
                onSelectTab = onSelectTab,
                onToggleGlassEffects = onToggleGlassEffects,
                onDemoEmailChange = onDemoEmailChange,
                onDemoWorkshopCodeChange = onDemoWorkshopCodeChange,
                onTestFirebaseContract = onTestFirebaseContract,
                onRoleSelected = { role ->
                    navController.navigate(GarageFlowRoutes.rolePreview(role))
                },
                onReplaySplash = {
                    navController.navigate(GarageFlowRoutes.ROUTE_SPLASH) {
                        popUpTo(GarageFlowRoutes.ROUTE_FOUNDATION) { inclusive = true }
                    }
                },
                onPostMessage = onPostMessage,
                onConsumeMessage = onConsumeMessage
            )
        }

        composable(
            route = GarageFlowRoutes.ROUTE_ROLE_PREVIEW,
            arguments = listOf(
                navArgument(GarageFlowRoutes.ARG_ROLE) { type = NavType.StringType }
            )
        ) { entry ->
            val role = UserRole.fromRouteSegment(entry.arguments?.getString(GarageFlowRoutes.ARG_ROLE))
            RolePlaceholderScreen(
                role = role,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
