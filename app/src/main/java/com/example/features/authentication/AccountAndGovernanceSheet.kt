package com.example.features.authentication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.AuthSessionState
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvitation
import com.example.data.models.InvitationStatus
import com.example.data.models.RegistrationStatus
import com.example.data.models.UserRole
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountAndGovernanceSheet(
    session: AuthSessionState.ActiveSession,
    actionState: AuthUiActionState,
    adminGarages: List<FirestoreGarage>,
    invitations: List<FirestoreGarageInvitation>,
    onDismiss: () -> Unit,
    onRefreshStatus: () -> Unit,
    onApproveGarage: (String) -> Unit,
    onRejectGarage: (String) -> Unit,
    onCreateInvite: (garageId: String, contact: String, role: UserRole) -> Unit,
    onRevokeInvite: (String) -> Unit,
    onOpenSupport: (() -> Unit)? = null,
    onSignOut: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inviteContact by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf(UserRole.MECHANIC) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PrimaryNavy
                    )
                    Text(
                        text = session.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
                StatusBadge(label = session.role.displayName, tone = BadgeTone.INFO)
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Email Verified", style = MaterialTheme.typography.bodyMedium, color = MainText)
                    StatusBadge(
                        label = if (session.emailVerified) "Verified" else "Unverified",
                        tone = if (session.emailVerified) BadgeTone.SUCCESS else BadgeTone.WARNING
                    )
                }
                session.garage?.let { g ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = g.garageName, style = MaterialTheme.typography.bodyMedium, color = MainText)
                        StatusBadge(
                            label = g.parsedStatus.label,
                            tone = if (g.parsedStatus == RegistrationStatus.ACTIVE) BadgeTone.SUCCESS else BadgeTone.WARNING
                        )
                    }
                }
            }

            if (!actionState.feedbackMessage.isNullOrBlank()) {
                Text(
                    text = actionState.feedbackMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusSuccess
                )
            }
            if (!actionState.errorMessage.isNullOrBlank()) {
                Text(
                    text = actionState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError
                )
            }

            // Platform Admin Garage Approvals Panel
            if (session.isPlatformAdmin) {
                Text(
                    text = "Garage Registrations (${adminGarages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryNavy
                )
                if (adminGarages.isEmpty()) {
                    Text(
                        text = "No garage registrations submitted yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                } else {
                    adminGarages.forEach { garage ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = garage.garageName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MainText
                                    )
                                    Text(
                                        text = "${garage.city}, ${garage.state} • ${garage.parsedType.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                }
                                StatusBadge(
                                    label = garage.parsedStatus.label,
                                    tone = when (garage.parsedStatus) {
                                        RegistrationStatus.ACTIVE -> BadgeTone.SUCCESS
                                        RegistrationStatus.PENDING -> BadgeTone.WARNING
                                        RegistrationStatus.REJECTED -> BadgeTone.ERROR
                                        RegistrationStatus.SUSPENDED -> BadgeTone.INFO
                                    }
                                )
                            }
                            if (garage.parsedStatus == RegistrationStatus.PENDING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryButton(
                                        text = "Approve",
                                        enabled = !actionState.isUpdatingGarage,
                                        onClick = { onApproveGarage(garage.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryButton(
                                        text = "Reject",
                                        enabled = !actionState.isUpdatingGarage,
                                        onClick = { onRejectGarage(garage.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Staff / Mechanic / Helper Invitations (Active Owner or Admin with a garage)
            val inviteGarageId = session.garage?.takeIf { it.parsedStatus == RegistrationStatus.ACTIVE }?.id
            if (inviteGarageId != null) {
                Text(
                    text = "Invite Team Member",
                    style = MaterialTheme.typography.titleMedium,
                    color = PrimaryNavy
                )
                ModernTextField(
                    value = inviteContact,
                    onValueChange = { inviteContact = it },
                    label = "Email or Mobile",
                    placeholder = "mechanic@yourgarage.com",
                    leadingIcon = Icons.Outlined.PersonAdd
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER).forEach { r ->
                        val selected = inviteRole == r
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(GarageFlowRadius.pill))
                                .background(if (selected) ElectricBlueSoft else SurfaceMuted)
                                .border(
                                    1.dp,
                                    if (selected) ElectricBlue else HairlineBorder,
                                    RoundedCornerShape(GarageFlowRadius.pill)
                                )
                                .clickable { inviteRole = r }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = r.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ElectricBlue else MainText
                            )
                        }
                    }
                }
                PrimaryButton(
                    text = "Send Role Invitation",
                    isLoading = actionState.isCreatingInvite,
                    onClick = {
                        onCreateInvite(inviteGarageId, inviteContact, inviteRole)
                        inviteContact = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                invitations.forEach { invite ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(SurfaceMuted)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = invite.invitedContact,
                                style = MaterialTheme.typography.bodySmall,
                                color = MainText
                            )
                            Text(
                                text = "${invite.parsedRole.displayName} • ${invite.parsedStatus.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                        if (invite.parsedStatus == InvitationStatus.PENDING) {
                            SecondaryButton(
                                text = "Revoke",
                                onClick = { onRevokeInvite(invite.id) }
                            )
                        }
                    }
                }
            }

            if (onOpenSupport != null && !session.isPlatformAdmin) {
                SecondaryButton(
                    text = "Contact Platform Support",
                    onClick = onOpenSupport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_contact_support_button")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SecondaryButton(
                    text = "Refresh",
                    leadingIcon = Icons.Outlined.Refresh,
                    onClick = onRefreshStatus,
                    modifier = Modifier.weight(1f)
                )
                PrimaryButton(
                    text = "Sign Out",
                    leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                    onClick = onSignOut,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_sign_out_button")
                )
            }
        }
    }
}
