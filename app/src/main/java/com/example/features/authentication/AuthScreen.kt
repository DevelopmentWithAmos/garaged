package com.example.features.authentication

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.auth.attemptAutoSignIn
import com.example.core.auth.findActivity
import com.example.core.auth.onGoogleSignInClicked
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GarageFlowLogo
import com.example.core.widgets.GarageFlowLogoVariant
import com.example.core.widgets.GlassCard
import com.example.core.widgets.GradientButton
import com.example.core.widgets.StatusBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorBorder
import com.example.ui.theme.StatusSuccess

@Composable
fun AuthScreen(
    rememberSession: Boolean,
    onRememberSessionChange: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }
            .onFailure { Log.w("AuthScreen", "CredentialManager unavailable", it) }
            .getOrNull()
    }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var backPressedTime by remember { mutableLongStateOf(0L) }

    BackHandler {
        val currentTime = System.currentTimeMillis()
        if (currentTime - backPressedTime < 2000L) {
            context.findActivity()?.finish()
        } else {
            backPressedTime = currentTime
            android.widget.Toast.makeText(context, "Press back again to exit", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // Silent startup check only if Remember session is active
    LaunchedEffect(Unit) {
        if (rememberSession) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    AmbientGlowBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GarageFlowLogo(
                    variant = GarageFlowLogoVariant.VERTICAL_SPLASH,
                    markSize = 80.dp,
                    showTagline = true
                )

                Spacer(modifier = Modifier.height(28.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = GarageFlowRadius.xl,
                    contentPadding = 22.dp,
                    highlightBlueGlow = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sign in to GarageFlow",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        StatusBadge(
                            label = "Secured",
                            tone = BadgeTone.SUCCESS
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Authenticate with your Google account to register your garage or access your assigned role workspace.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )

                    AnimatedVisibility(visible = authError != null) {
                        Column {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                    .background(StatusErrorBg)
                                    .border(1.dp, StatusErrorBorder, RoundedCornerShape(GarageFlowRadius.sm))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = "Authentication error",
                                    tint = StatusError,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusError
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    GradientButton(
                        text = if (isLoading) "Connecting to Google..." else "Continue with Google",
                        isLoading = isLoading,
                        leadingIcon = if (isLoading) null else Icons.Outlined.VerifiedUser,
                        onClick = {
                            authError = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { message ->
                                    isLoading = false
                                    authError = message
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remember me",
                                style = MaterialTheme.typography.titleSmall,
                                color = MainText
                            )
                            Text(
                                text = "Attempt silent sign-in on next launch.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                        Switch(
                            checked = rememberSession,
                            onCheckedChange = onRememberSessionChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ElectricBlue,
                                uncheckedThumbColor = PrimaryNavy,
                                uncheckedTrackColor = HairlineBorder
                            ),
                            modifier = Modifier.testTag("remember_me_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "Role & Onboarding Policy",
                        style = MaterialTheme.typography.titleSmall,
                        color = PrimaryNavy
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    PolicyRow(
                        icon = Icons.Outlined.VerifiedUser,
                        tint = StatusSuccess,
                        text = "New owners complete a 3-step garage registration request starting as Pending Review."
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PolicyRow(
                        icon = Icons.Outlined.AdminPanelSettings,
                        tint = PrimaryNavy,
                        text = "Admin privileges cannot be self-assigned during public registration."
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PolicyRow(
                        icon = Icons.Outlined.Lock,
                        tint = ElectricBlue,
                        text = "Staff, Mechanic, and Helper accounts require an invite from an active garage owner."
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(GarageFlowRadius.md))
                        .background(ElectricBlueSoft.copy(alpha = 0.65f))
                        .border(1.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.md))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = ElectricBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Google Sign-In & Cloud Firestore are live. Email/Password login requires enabling the provider in Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MainText
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Protected by Firebase Authentication & tenant-isolated Firestore security rules.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PolicyRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )
    }
}
