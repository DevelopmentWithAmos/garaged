package com.example.features.authentication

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.auth.findActivity
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.AppHeader
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.GradientButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreUserProfile
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorBorder
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessBorder
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningBorder
import com.example.ui.theme.SurfaceMuted

@Composable
fun ApprovalStatusScreen(
    profile: FirestoreUserProfile,
    garage: FirestoreGarage,
    isRejected: Boolean,
    emailVerified: Boolean,
    actionState: AuthUiActionState,
    onRefreshStatus: () -> Unit,
    onSendVerificationEmail: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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

    AmbientGlowBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                title = if (isRejected) "Registration Declined" else "Awaiting Approval",
                subtitle = "Owner Onboarding Status",
                trailingContent = {
                    StatusBadge(
                        label = if (isRejected) "Rejected" else "Pending",
                        tone = if (isRejected) BadgeTone.ERROR else BadgeTone.WARNING
                    )
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        highlightBlueGlow = !isRejected
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isRejected) StatusErrorBg else StatusWarningBg)
                                .border(
                                    1.dp,
                                    if (isRejected) StatusErrorBorder else StatusWarningBorder,
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRejected) Icons.Outlined.Block else Icons.Outlined.HourglassTop,
                                contentDescription = null,
                                tint = if (isRejected) StatusError else StatusWarning,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (isRejected) {
                                "Garage registration was not approved"
                            } else {
                                "Your garage request is under review"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isRejected) {
                                "Restricted Owner features remain locked. Please contact platform administration for more information."
                            } else {
                                "Restricted Owner dashboard features are locked until an authorized GarageFlow Admin approves your garage."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(GarageFlowRadius.md))
                                .background(SurfaceMuted)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.md))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            InfoLine("Garage ID", garage.id.ifBlank { profile.garageId })
                            InfoLine("Garage Name", garage.garageName)
                            InfoLine("Category", garage.parsedType.label)
                            InfoLine("Location", "${garage.city}, ${garage.state} ${garage.pinCode}")
                            InfoLine("Owner", profile.fullName)
                        }

                        if (!actionState.feedbackMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = actionState.feedbackMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccess
                            )
                        }
                        if (!actionState.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = actionState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusError
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        GradientButton(
                            text = "Refresh Approval Status",
                            isLoading = actionState.isRefreshingStatus,
                            leadingIcon = Icons.Outlined.Refresh,
                            onClick = onRefreshStatus,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("refresh_approval_button")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SecondaryButton(
                            text = "Sign Out",
                            leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pending_sign_out_button")
                        )
                    }

                    // Email Verification Status Card
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (emailVerified) StatusSuccessBg else StatusWarningBg)
                                    .border(
                                        1.dp,
                                        if (emailVerified) StatusSuccessBorder else StatusWarningBorder,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (emailVerified) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread,
                                    contentDescription = null,
                                    tint = if (emailVerified) StatusSuccess else StatusWarning,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Email Verification",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MainText
                                )
                                Text(
                                    text = profile.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                            StatusBadge(
                                label = if (emailVerified) "Verified" else "Unverified",
                                tone = if (emailVerified) BadgeTone.SUCCESS else BadgeTone.WARNING
                            )
                        }
                        if (!emailVerified) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SecondaryButton(
                                    text = "Resend Email",
                                    enabled = !actionState.isSendingVerification,
                                    onClick = onSendVerificationEmail,
                                    modifier = Modifier.weight(1f)
                                )
                                SecondaryButton(
                                    text = "Check Status",
                                    enabled = !actionState.isRefreshingStatus,
                                    onClick = onRefreshStatus,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = PrimaryNavy
        )
    }
}
