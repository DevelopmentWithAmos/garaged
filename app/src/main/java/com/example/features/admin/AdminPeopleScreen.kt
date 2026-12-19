package com.example.features.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreUserProfile
import com.example.data.models.UserRole
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.features.rbac.roleBadgeTone
import com.example.ui.theme.CardSurface
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPeopleScreen(
    users: List<FirestoreUserProfile>,
    garages: List<FirestoreGarage>,
    subscriptions: List<FirestoreSubscription>,
    auditLogs: List<FirestoreAuditLog>,
    isBusy: Boolean,
    onUpdateUserActive: (userId: String, userName: String, garageId: String, newActive: Boolean, notes: String) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Owners, 1 = Platform Users (Staff/Mech/Helper)
    var search by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf<Boolean?>(null) }
    var roleFilter by remember { mutableStateOf<UserRole?>(null) }
    var garageFilter by remember { mutableStateOf("All") }
    var selectedUser by remember { mutableStateOf<FirestoreUserProfile?>(null) }
    var confirmSuspendTarget by remember { mutableStateOf<Pair<FirestoreUserProfile, String>?>(null) }

    val garagesById = remember(garages) { garages.associateBy { it.id } }
    val subsByGarage = remember(subscriptions) { subscriptions.associateBy { it.garageId } }
    val garageOptions = remember(garages) { listOf("All") + garages.map { it.garageName }.distinct().sorted() }

    val filtered = remember(users, tabIndex, search, activeFilter, roleFilter, garageFilter, garagesById) {
        val q = search.trim().lowercase()
        users.filter { u ->
            val roleMatch = if (tabIndex == 0) {
                u.parsedRole == UserRole.OWNER
            } else {
                u.parsedRole in setOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER) &&
                    (roleFilter == null || u.parsedRole == roleFilter)
            }
            val activeMatch = activeFilter == null || u.active == activeFilter
            val gName = garagesById[u.garageId]?.garageName.orEmpty()
            val garageMatch = garageFilter == "All" || gName == garageFilter
            val queryMatch = q.isBlank() ||
                u.fullName.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.mobile.lowercase().contains(q) ||
                gName.lowercase().contains(q)
            roleMatch && activeMatch && garageMatch && queryMatch
        }
    }

    confirmSuspendTarget?.let { (user, notes) ->
        val nextActive = !user.active
        AdminConfirmActionDialog(
            title = if (nextActive) "Activate Account?" else "Suspend Platform Access?",
            message = if (nextActive) {
                "Restore access for ${user.fullName}. Ownership and garage RBAC permissions remain unchanged."
            } else {
                "Suspend ${user.fullName} from accessing GarageFlow. Ownership, financial records, and garage RBAC permissions are preserved."
            },
            confirmLabel = if (nextActive) "Activate" else "Suspend",
            isDestructive = !nextActive,
            requireReason = !nextActive,
            onDismiss = { confirmSuspendTarget = null },
            onConfirm = { reason ->
                val mergedNotes = if (reason.isNotBlank()) reason else notes
                onUpdateUserActive(user.uid.ifBlank { user.id }, user.fullName, user.garageId, nextActive, mergedNotes)
                confirmSuspendTarget = null
                selectedUser = null
            }
        )
    }

    selectedUser?.let { user ->
        val g = garagesById[user.garageId]
        val sub = subsByGarage[user.garageId]
        val userLogs = auditLogs.filter { it.targetId == user.uid || it.actorUid == user.uid }
        var notes by remember(user.uid) { mutableStateOf(user.adminNotes) }

        ModalBottomSheet(
            onDismissRequest = { selectedUser = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.fullName, style = MaterialTheme.typography.headlineSmall, color = PrimaryNavy)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    }
                    StatusBadge(
                        label = if (user.active) "Active" else "Suspended",
                        tone = if (user.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                    )
                }

                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    AdminDetailRow("Role", user.parsedRole.displayName)
                    AdminDetailRow("Mobile", user.mobile)
                    AdminDetailRow("Garage", g?.garageName ?: user.garageId)
                    AdminDetailRow("Subscription", sub?.let { "${it.planName} (${it.parsedStatus.label})" } ?: "—")
                    AdminDetailRow("Joined", formatTimestamp(user.createdAt))
                    AdminDetailRow("Email Verified", if (user.emailVerified) "Yes" else "No")
                }

                Text(
                    text = "Operational garage permissions are managed by the Garage Owner under RBAC rules and cannot be casually changed here.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )

                ModernTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Internal Admin Notes",
                    placeholder = "Add internal notes...",
                    singleLine = false
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = if (user.active) "Suspend Access" else "Activate Account",
                        enabled = !isBusy,
                        onClick = { confirmSuspendTarget = user to notes },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = "Save Notes",
                        enabled = !isBusy,
                        onClick = {
                            onUpdateUserActive(user.uid.ifBlank { user.id }, user.fullName, user.garageId, user.active, notes)
                            selectedUser = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Activity History (${userLogs.size})", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                if (userLogs.isEmpty()) {
                    Text("No activity logs recorded yet.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                } else {
                    userLogs.take(5).forEach { log ->
                        Text("• ${log.summary} (${formatTimestamp(log.createdAt)})", style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_people_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
    ) {
        item {
            SectionHeader(
                eyebrow = "Accounts",
                title = "Owners & Platform Users",
                subtitle = "Ownership and operational RBAC permissions are protected."
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePillChip("Owners", tabIndex == 0, { tabIndex = 0 }, Modifier.weight(1f))
                SelectablePillChip("Staff / Mech / Helper", tabIndex == 1, { tabIndex = 1 }, Modifier.weight(1f))
            }
        }

        item {
            ModernTextField(
                value = search,
                onValueChange = { search = it },
                label = "Search Accounts",
                placeholder = "Name, email, mobile, or garage...",
                leadingIcon = Icons.Outlined.Search
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePillChip("All", activeFilter == null, { activeFilter = null })
                SelectablePillChip("Active", activeFilter == true, { activeFilter = true })
                SelectablePillChip("Suspended", activeFilter == false, { activeFilter = false })
                if (tabIndex == 1) {
                    listOf(UserRole.STAFF, UserRole.MECHANIC, UserRole.HELPER).forEach { r ->
                        SelectablePillChip(r.displayName, roleFilter == r, {
                            roleFilter = if (roleFilter == r) null else r
                        })
                    }
                }
            }
        }

        if (tabIndex == 1 && garageOptions.size > 2) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    garageOptions.forEach { gName ->
                        SelectablePillChip("Garage: $gName", garageFilter == gName, { garageFilter = gName })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    title = if (tabIndex == 0) "No Matching Owners" else "No Matching Platform Users",
                    message = "Users appear here once registered via onboarding or synced to the users collection.",
                    icon = Icons.Outlined.Group
                )
            }
        } else {
            items(filtered, key = { it.uid.ifBlank { it.id } }) { user ->
                val gName = garagesById[user.garageId]?.garageName ?: "—"
                val sub = subsByGarage[user.garageId]
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 14.dp,
                    onClick = { selectedUser = user }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                            Text("${user.email} • ${user.mobile}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                        StatusBadge(
                            label = if (user.active) "Active" else "Suspended",
                            tone = if (user.active) BadgeTone.SUCCESS else BadgeTone.ERROR
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Garage: $gName${if (tabIndex == 0 && sub != null) " • ${sub.planName}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MainText
                        )
                        StatusBadge(label = user.parsedRole.displayName, tone = roleBadgeTone(user.parsedRole), showDot = false)
                    }
                }
            }
        }
    }
}
