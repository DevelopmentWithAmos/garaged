package com.example.features.rbac

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.auth.AuthorizationService
import com.example.core.auth.MechanicSpecialization
import com.example.core.auth.Permission
import com.example.core.auth.RolePermissionPolicy
import com.example.core.auth.StaffDesignation
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.AuthSessionState
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestorePermissionLog
import com.example.data.models.UserRole
import com.example.features.authentication.AuthUiActionState
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.SubtleText
import com.example.ui.theme.SurfaceMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerPermissionEditorScreen(
    session: AuthSessionState.ActiveSession,
    actionState: AuthUiActionState,
    members: List<FirestoreGarageMember>,
    permissionLogs: List<FirestorePermissionLog>,
    bottomPadding: Dp,
    onAddMember: (
        garageId: String,
        fullName: String,
        email: String,
        role: UserRole,
        designation: String,
        specialization: String
    ) -> Unit,
    onSaveMemberPermissions: (
        garageId: String,
        member: FirestoreGarageMember,
        designation: String,
        specialization: String,
        active: Boolean,
        permissions: Set<Permission>,
        reason: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val garageId = session.garage?.id
    val editableMembers = remember(members) {
        members.filter { it.parsedRole in setOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER) }
    }

    var showAddForm by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }
    var newRole by remember { mutableStateOf(UserRole.STAFF) }
    var newDesignation by remember { mutableStateOf(StaffDesignation.SERVICE_ADVISOR) }
    var newSpecialization by remember { mutableStateOf(MechanicSpecialization.CAR_MECHANIC) }

    var selectedMemberId by remember { mutableStateOf<String?>(null) }
    val selectedMember = remember(editableMembers, selectedMemberId) {
        editableMembers.firstOrNull { it.id == selectedMemberId || it.uid == selectedMemberId }
            ?: editableMembers.firstOrNull()
    }

    var editDesignation by remember { mutableStateOf("") }
    var editSpecialization by remember { mutableStateOf("") }
    var editActive by remember { mutableStateOf(true) }
    var editPermissions by remember { mutableStateOf<Set<Permission>>(emptySet()) }
    var changeReason by remember { mutableStateOf("") }

    LaunchedEffect(selectedMember?.id, selectedMember?.updatedAt) {
        selectedMember?.let { m ->
            selectedMemberId = m.id.ifBlank { m.uid }
            editDesignation = m.designation.ifBlank {
                if (m.parsedRole == UserRole.STAFF) StaffDesignation.SERVICE_ADVISOR.label else ""
            }
            editSpecialization = m.specialization.ifBlank {
                if (m.parsedRole == UserRole.MECHANIC) MechanicSpecialization.CAR_MECHANIC.label else ""
            }
            editActive = m.active
            editPermissions = RolePermissionPolicy.sanitizeEffectivePermissions(m.parsedRole, m.permissions)
            changeReason = ""
        }
    }

    val groupedPermissions = remember {
        Permission.entries
            .filter { it !in Permission.PLATFORM_ONLY }
            .groupBy { it.category }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("permission_editor_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), highlightBlueGlow = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RBAC GOVERNANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Text(
                            text = "Permission Editor",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryNavy
                        )
                        Text(
                            text = "Role boundaries prevent privilege escalation. Every change is logged immutably.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    StatusBadge(
                        label = "${editableMembers.size} Editable",
                        tone = BadgeTone.INFO,
                        showDot = false
                    )
                }

                if (garageId != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    SecondaryButton(
                        text = if (showAddForm) "Close Add Member Form" else "Add Team Member",
                        leadingIcon = Icons.Outlined.PersonAdd,
                        onClick = { showAddForm = !showAddForm },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_add_member_button")
                    )
                }

                if (!actionState.feedbackMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = actionState.feedbackMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusSuccess
                    )
                }
                if (!actionState.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = actionState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusError
                    )
                }
            }
        }

        if (garageId == null) {
            item {
                EmptyState(
                    title = "No Active Garage Selected",
                    message = "Platform Admins can inspect garage-level member permissions after selecting or belonging to an active garage.",
                    icon = Icons.Outlined.Shield
                )
            }
            return@LazyColumn
        }

        item {
            AnimatedVisibility(visible = showAddForm) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Text(
                        text = "Add Garage Team Member",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryNavy
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "Full Name",
                        placeholder = "e.g., Arjun Patel",
                        modifier = Modifier.testTag("add_member_name_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernTextField(
                        value = newEmail,
                        onValueChange = { newEmail = it },
                        label = "Work Email",
                        placeholder = "arjun@garage.com",
                        modifier = Modifier.testTag("add_member_email_input")
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Role",
                        style = MaterialTheme.typography.titleSmall,
                        color = MainText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER).forEach { r ->
                            SelectablePillChip(
                                label = r.displayName,
                                selected = newRole == r,
                                onClick = { newRole = r }
                            )
                        }
                    }

                    if (newRole == UserRole.STAFF) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Staff Designation",
                            style = MaterialTheme.typography.titleSmall,
                            color = MainText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StaffDesignation.entries.forEach { d ->
                                SelectablePillChip(
                                    label = d.label,
                                    selected = newDesignation == d,
                                    onClick = { newDesignation = d }
                                )
                            }
                        }
                    }

                    if (newRole == UserRole.MECHANIC) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Specialization",
                            style = MaterialTheme.typography.titleSmall,
                            color = MainText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MechanicSpecialization.entries.forEach { s ->
                                SelectablePillChip(
                                    label = s.label,
                                    selected = newSpecialization == s,
                                    onClick = { newSpecialization = s }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryButton(
                        text = "Add Member & Assign Defaults",
                        isLoading = actionState.isAddingMember,
                        onClick = {
                            onAddMember(
                                garageId,
                                newName,
                                newEmail,
                                newRole,
                                if (newRole == UserRole.STAFF) newDesignation.label else "",
                                if (newRole == UserRole.MECHANIC) newSpecialization.label else ""
                            )
                            newName = ""
                            newEmail = ""
                            showAddForm = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_add_member_button")
                    )
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Select Member",
                title = "Garage Team (${editableMembers.size})",
                subtitle = "Owner and Admin roles cannot be altered here."
            )
        }

        if (editableMembers.isEmpty()) {
            item {
                EmptyState(
                    title = "No Editable Members Yet",
                    message = "Tap 'Add Team Member' above to create a Staff, Mechanic, or Helper record and customize their permissions.",
                    icon = Icons.Outlined.PersonAdd
                )
            }
        } else {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    editableMembers.forEach { m ->
                        val isSelected = selectedMember?.id == m.id
                        SelectablePillChip(
                            label = "${m.fullName.ifBlank { m.email }} • ${m.parsedRole.displayName}",
                            selected = isSelected,
                            onClick = { selectedMemberId = m.id.ifBlank { m.uid } }
                        )
                    }
                }
            }

            selectedMember?.let { member ->
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.fullName.ifBlank { member.email },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = member.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                            StatusBadge(label = member.parsedRole.displayName, tone = roleBadgeTone(member.parsedRole))
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                .background(SurfaceMuted)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Account Active",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MainText
                                )
                                Text(
                                    text = if (editActive) "User can access permitted modules" else "Blocked from workspace access",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                            }
                            Switch(
                                checked = editActive,
                                onCheckedChange = { editActive = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = StatusSuccess
                                ),
                                modifier = Modifier.testTag("member_active_switch")
                            )
                        }

                        if (member.parsedRole == UserRole.STAFF) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Designation (tap to apply preset)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MainText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StaffDesignation.entries.forEach { d ->
                                    SelectablePillChip(
                                        label = d.label,
                                        selected = editDesignation.equals(d.label, ignoreCase = true),
                                        onClick = {
                                            editDesignation = d.label
                                            val boundary = RolePermissionPolicy.assignableBoundaryFor(UserRole.STAFF)
                                            editPermissions = d.defaultPermissions().intersect(boundary)
                                        }
                                    )
                                }
                            }
                        }

                        if (member.parsedRole == UserRole.MECHANIC) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Specialization",
                                style = MaterialTheme.typography.titleSmall,
                                color = MainText
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MechanicSpecialization.entries.forEach { s ->
                                    SelectablePillChip(
                                        label = s.label,
                                        selected = editSpecialization.equals(s.label, ignoreCase = true),
                                        onClick = { editSpecialization = s.label }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        ModernTextField(
                            value = changeReason,
                            onValueChange = { changeReason = it },
                            label = "Audit Note (Optional)",
                            placeholder = "e.g., Added billing desk duties",
                            modifier = Modifier.testTag("permission_reason_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SecondaryButton(
                                text = "Restore Defaults",
                                leadingIcon = Icons.Outlined.Restore,
                                onClick = {
                                    val boundary = RolePermissionPolicy.assignableBoundaryFor(member.parsedRole)
                                    editPermissions = RolePermissionPolicy.defaultsFor(member.parsedRole).intersect(boundary)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("restore_defaults_button")
                            )
                            PrimaryButton(
                                text = "Save Changes",
                                isLoading = actionState.isSavingPermissions,
                                leadingIcon = Icons.Outlined.Save,
                                onClick = {
                                    onSaveMemberPermissions(
                                        garageId,
                                        member,
                                        editDesignation,
                                        editSpecialization,
                                        editActive,
                                        editPermissions,
                                        changeReason.trim()
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_permissions_button")
                            )
                        }
                    }
                }

                groupedPermissions.forEach { (category, perms) ->
                    item(key = "perm_group_$category") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            perms.forEachIndexed { idx, perm ->
                                val canGrant = AuthorizationService.canGrantPermission(
                                    actor = session.authContext,
                                    targetUserId = member.uid,
                                    targetRole = member.parsedRole,
                                    permission = perm
                                )
                                val checked = perm in editPermissions

                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = HairlineBorder,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = perm.label,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (canGrant) MainText else SubtleText
                                            )
                                            if (perm.isSensitive) {
                                                StatusBadge(
                                                    label = "Sensitive",
                                                    tone = BadgeTone.WARNING,
                                                    showDot = false
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (canGrant) perm.description else "Outside ${member.parsedRole.displayName} boundary",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (canGrant) SecondaryText else SubtleText
                                        )
                                    }
                                    if (canGrant) {
                                        Switch(
                                            checked = checked,
                                            onCheckedChange = { enabled ->
                                                editPermissions = if (enabled) editPermissions + perm else editPermissions - perm
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = ElectricBlue
                                            ),
                                            modifier = Modifier.testTag("perm_switch_${perm.key}")
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Locked by role boundary",
                                            tint = SubtleText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                eyebrow = "Immutable History",
                title = "Permission Change Logs (${permissionLogs.size})",
                subtitle = "Append-only audit trail stored in Firestore."
            )
        }

        if (permissionLogs.isEmpty()) {
            item {
                EmptyState(
                    title = "No Permission Changes Recorded",
                    message = "Whenever you save member permissions, a tamper-proof snapshot appears here.",
                    icon = Icons.Outlined.History
                )
            }
        } else {
            items(permissionLogs, key = { it.id }) { log ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = log.targetName.ifBlank { log.targetUserId },
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryNavy
                        )
                        Text(
                            text = formatTimestamp(log.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${log.previousPermissions.size} → ${log.updatedPermissions.size} permissions" +
                            if (log.reason.isNotBlank()) " • ${log.reason}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MainText
                    )
                    val added = log.updatedPermissions - log.previousPermissions.toSet()
                    val removed = log.previousPermissions - log.updatedPermissions.toSet()
                    if (added.isNotEmpty() || removed.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                if (added.isNotEmpty()) append("+${added.size} added ")
                                if (removed.isNotEmpty()) append("−${removed.size} removed")
                            }.trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (removed.isNotEmpty()) StatusWarning else StatusSuccess
                        )
                    }
                }
            }
        }
    }
}
