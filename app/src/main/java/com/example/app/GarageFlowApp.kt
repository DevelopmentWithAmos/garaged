package com.example.app

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.auth.signOutWithCleanup
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.ErrorState
import com.example.core.widgets.LoadingIndicator
import com.example.data.models.AuthSessionState
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
import com.example.data.repositories.AdminFirebaseRepository
import com.example.data.repositories.GarageFlowFirebaseRepository
import com.example.data.repositories.OwnerFirebaseRepository
import com.example.features.admin.AdminPanelHost
import com.example.features.admin.AdminViewModel
import com.example.features.admin.SupportTicketSubmitDialog
import com.example.features.authentication.AccountAndGovernanceSheet
import com.example.features.authentication.ApprovalStatusScreen
import com.example.features.authentication.AuthScreen
import com.example.features.authentication.AuthViewModel
import com.example.features.authentication.OwnerOnboardingScreen
import com.example.features.foundation.GarageFlowViewModel
import com.example.features.owner.OwnerViewModel
import com.example.features.owner.OwnerWorkspaceHost
import com.example.features.rbac.RbacWorkspaceHost
import com.example.features.splash.SplashScreen
import com.example.ui.theme.GarageFlowTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class FirebaseStartupState(
    val db: FirebaseFirestore? = null,
    val auth: FirebaseAuth? = null,
    val errorMessage: String? = null
)

@Composable
fun GarageFlowApp(
    foundationViewModel: GarageFlowViewModel = viewModel()
) {
    val foundationState by foundationViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }
            .onFailure { Log.w("GarageFlowApp", "CredentialManager unavailable", it) }
            .getOrNull()
    }

    var splashFinished by rememberSaveable { mutableStateOf(false) }
    var firebaseRetryKey by rememberSaveable { mutableIntStateOf(0) }

    val firebaseStartup = remember(context.applicationContext, firebaseRetryKey) {
        val appContext = context.applicationContext
        runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
                    ?: throw IllegalStateException("Firebase configuration is missing on this device.")
            }
            val databaseId = appContext.getString(R.string.firestore_database_id).trim()
            require(databaseId.isNotEmpty()) { "Firestore database ID is missing." }
            FirebaseStartupState(
                db = FirebaseFirestore.getInstance(databaseId),
                auth = Firebase.auth
            )
        }.getOrElse { error ->
            Log.e("GarageFlowApp", "Firebase startup failed", error)
            FirebaseStartupState(
                errorMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to initialize Firebase services. Please try again."
            )
        }
    }

    val db = firebaseStartup.db
    val auth = firebaseStartup.auth
    if (db == null || auth == null) {
        GarageFlowTheme(glassEffectsEnabled = foundationState.glassEffectsEnabled) {
            if (!splashFinished) {
                SplashScreen(onFinished = { splashFinished = true })
                return@GarageFlowTheme
            }
            AmbientGlowBackground {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = "Startup Initialization Failed",
                        message = firebaseStartup.errorMessage ?: "Unable to connect to cloud services.",
                        retryLabel = "Retry",
                        onRetry = { firebaseRetryKey += 1 }
                    )
                }
            }
        }
        return
    }

    key(firebaseRetryKey) {
        val authViewModel: AuthViewModel = viewModel(
            key = "auth_$firebaseRetryKey",
            factory = viewModelFactory {
                initializer {
                    AuthViewModel(GarageFlowFirebaseRepository(db, auth), auth)
                }
            }
        )

        val adminViewModel: AdminViewModel = viewModel(
            key = "admin_$firebaseRetryKey",
            factory = viewModelFactory {
                initializer {
                    AdminViewModel(AdminFirebaseRepository(db, auth))
                }
            }
        )

        val ownerViewModel: OwnerViewModel = viewModel(
            key = "owner_$firebaseRetryKey",
            factory = viewModelFactory {
                initializer {
                    OwnerViewModel(OwnerFirebaseRepository(db, auth))
                }
            }
        )

        val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
        val actionState by authViewModel.actionState.collectAsStateWithLifecycle()
        val adminGarages by authViewModel.adminGarages.collectAsStateWithLifecycle()
        val garageMembers by authViewModel.garageMembers.collectAsStateWithLifecycle()
        val permissionLogs by authViewModel.permissionLogs.collectAsStateWithLifecycle()
        val auditLogs by authViewModel.auditLogs.collectAsStateWithLifecycle()
        val invitations by authViewModel.invitations.collectAsStateWithLifecycle()

        var showAccountSheet by rememberSaveable { mutableStateOf(false) }
        var showSupportDialog by rememberSaveable { mutableStateOf(false) }

        val performSignOut: () -> Unit = {
            showAccountSheet = false
            showSupportDialog = false
            adminViewModel.stopStreams()
            ownerViewModel.stopStreams()
            signOutWithCleanup(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = { authViewModel.resolveSession(null) }
            )
        }

        GarageFlowTheme(
            glassEffectsEnabled = foundationState.glassEffectsEnabled
        ) {
            if (!splashFinished) {
                SplashScreen(onFinished = { splashFinished = true })
                return@GarageFlowTheme
            }

            when (val session = sessionState) {
                AuthSessionState.Initializing -> {
                    AmbientGlowBackground {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingIndicator(label = "Checking GarageFlow session...")
                    }
                }
            }

            AuthSessionState.Unauthenticated -> {
                AuthScreen(
                    rememberSession = actionState.rememberSession,
                    onRememberSessionChange = authViewModel::setRememberSession,
                    onAuthSuccess = { authViewModel.resolveSession() }
                )
            }

            is AuthSessionState.NeedsOnboarding -> {
                OwnerOnboardingScreen(
                    initialName = session.displayName,
                    email = session.email,
                    emailVerified = session.emailVerified,
                    isSubmitting = actionState.isSubmittingOnboarding,
                    serverError = actionState.errorMessage,
                    onSubmit = authViewModel::submitOwnerOnboarding,
                    onSignOut = performSignOut
                )
            }

            is AuthSessionState.PendingApproval -> {
                ApprovalStatusScreen(
                    profile = session.profile,
                    garage = session.garage,
                    isRejected = false,
                    emailVerified = session.profile.emailVerified,
                    actionState = actionState,
                    onRefreshStatus = authViewModel::refreshSessionAndVerification,
                    onSendVerificationEmail = authViewModel::sendVerificationEmail,
                    onSignOut = performSignOut
                )
            }

            is AuthSessionState.Rejected -> {
                ApprovalStatusScreen(
                    profile = session.profile,
                    garage = session.garage,
                    isRejected = true,
                    emailVerified = session.profile.emailVerified,
                    actionState = actionState,
                    onRefreshStatus = authViewModel::refreshSessionAndVerification,
                    onSendVerificationEmail = authViewModel::sendVerificationEmail,
                    onSignOut = performSignOut
                )
            }

            is AuthSessionState.DisabledAccount -> {
                AmbientGlowBackground {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(
                            title = "Account Disabled",
                            message = "Your GarageFlow account (${session.profile.email}) is currently inactive. Contact your garage owner or admin.",
                            retryLabel = "Sign Out",
                            onRetry = performSignOut
                        )
                    }
                }
            }

            is AuthSessionState.Error -> {
                AmbientGlowBackground {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(
                            title = "Session Verification Failed",
                            message = session.message,
                            retryLabel = "Retry",
                            onRetry = { authViewModel.resolveSession() }
                        )
                    }
                }
            }

            is AuthSessionState.ActiveSession -> {
                key(session.uid) {
                    if (session.isPlatformAdmin) {
                        AdminPanelHost(
                            session = session,
                            adminViewModel = adminViewModel,
                            garages = adminGarages,
                            auditLogs = auditLogs,
                            foundationState = foundationState,
                            onOpenAccountSheet = { showAccountSheet = true },
                            onToggleGlassEffects = foundationViewModel::setGlassEffectsEnabled,
                            onDemoEmailChange = foundationViewModel::onDemoEmailChange,
                            onDemoWorkshopCodeChange = foundationViewModel::onDemoWorkshopCodeChange,
                            onTestFirebaseContract = foundationViewModel::testFirebaseServiceContract,
                            onPostMessage = foundationViewModel::postMessage,
                            onConsumeMessage = foundationViewModel::consumeMessage
                        )
                    } else if (session.role == UserRole.OWNER) {
                        OwnerWorkspaceHost(
                            session = session,
                            ownerViewModel = ownerViewModel,
                            authActionState = actionState,
                            foundationState = foundationState,
                            garageMembers = garageMembers,
                            permissionLogs = permissionLogs,
                            auditLogs = auditLogs,
                            invitations = invitations,
                            onOpenAccountSheet = { showAccountSheet = true },
                            onAddMember = authViewModel::addMember,
                            onSaveMemberPermissions = authViewModel::saveMemberPermissions,
                            onToggleGlassEffects = foundationViewModel::setGlassEffectsEnabled,
                            onDemoEmailChange = foundationViewModel::onDemoEmailChange,
                            onDemoWorkshopCodeChange = foundationViewModel::onDemoWorkshopCodeChange,
                            onTestFirebaseContract = foundationViewModel::testFirebaseServiceContract,
                            onPostMessage = foundationViewModel::postMessage,
                            onConsumeMessage = foundationViewModel::consumeMessage
                        )
                    } else {
                        RbacWorkspaceHost(
                            session = session,
                            actionState = actionState,
                            foundationState = foundationState,
                            adminGarages = adminGarages,
                            garageMembers = garageMembers,
                            permissionLogs = permissionLogs,
                            auditLogs = auditLogs,
                            invitations = invitations,
                            onOpenAccountSheet = { showAccountSheet = true },
                            onUpdateGarageStatus = authViewModel::setGarageApprovalStatus,
                            onAddMember = authViewModel::addMember,
                            onSaveMemberPermissions = authViewModel::saveMemberPermissions,
                            onToggleGlassEffects = foundationViewModel::setGlassEffectsEnabled,
                            onDemoEmailChange = foundationViewModel::onDemoEmailChange,
                            onDemoWorkshopCodeChange = foundationViewModel::onDemoWorkshopCodeChange,
                            onTestFirebaseContract = foundationViewModel::testFirebaseServiceContract,
                            onPostMessage = foundationViewModel::postMessage,
                            onConsumeMessage = foundationViewModel::consumeMessage
                        )
                    }

                    if (showSupportDialog) {
                        SupportTicketSubmitDialog(
                            onDismiss = { showSupportDialog = false },
                            onSubmit = { subject, message, priority ->
                                adminViewModel.submitSupportTicketFromUser(
                                    garageId = session.garage?.id.orEmpty(),
                                    garageName = session.garage?.garageName.orEmpty(),
                                    submittedByName = session.displayName,
                                    submittedByRole = session.role.name,
                                    subject = subject,
                                    message = message,
                                    priority = priority
                                )
                                foundationViewModel.postMessage("Support ticket submitted.")
                                showSupportDialog = false
                            }
                        )
                    }

                    if (showAccountSheet) {
                        AccountAndGovernanceSheet(
                            session = session,
                            actionState = actionState,
                            adminGarages = adminGarages,
                            invitations = invitations,
                            onDismiss = {
                                showAccountSheet = false
                                authViewModel.clearFeedback()
                            },
                            onRefreshStatus = authViewModel::refreshSessionAndVerification,
                            onApproveGarage = { id ->
                                val name = adminGarages.firstOrNull { it.id == id }?.garageName ?: id
                                authViewModel.setGarageApprovalStatus(id, RegistrationStatus.ACTIVE, name)
                            },
                            onRejectGarage = { id ->
                                val name = adminGarages.firstOrNull { it.id == id }?.garageName ?: id
                                authViewModel.setGarageApprovalStatus(id, RegistrationStatus.REJECTED, name)
                            },
                            onCreateInvite = authViewModel::createStaffInvite,
                            onRevokeInvite = authViewModel::revokeInvite,
                            onOpenSupport = {
                                showAccountSheet = false
                                showSupportDialog = true
                            },
                            onSignOut = performSignOut
                        )
                    }
                }
            }
        }
    }
}
}
