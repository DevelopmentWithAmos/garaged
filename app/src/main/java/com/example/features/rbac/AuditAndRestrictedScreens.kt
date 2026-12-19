package com.example.features.rbac

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestorePermissionLog
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@Composable
fun AuditLogsScreen(
    auditLogs: List<FirestoreAuditLog>,
    permissionLogs: List<FirestorePermissionLog>,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("audit_logs_list"),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = bottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
    ) {
        item {
            SectionHeader(
                eyebrow = "Security & Compliance",
                title = "Immutable Audit Trail",
                subtitle = "Logs are append-only in Firestore and cannot be altered or deleted by clients."
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectablePillChip(
                    label = "Activity Logs (${auditLogs.size})",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                SelectablePillChip(
                    label = "Permission Logs (${permissionLogs.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectedTab == 0) {
            if (auditLogs.isEmpty()) {
                item {
                    EmptyState(
                        title = "No Activity Events Yet",
                        message = "Garage approvals, onboarding submissions, and member updates appear here automatically.",
                        icon = Icons.Outlined.Security
                    )
                }
            } else {
                items(auditLogs, key = { it.id }) { log ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(
                                label = log.action.replace("_", " "),
                                tone = BadgeTone.INFO,
                                showDot = false
                            )
                            Text(
                                text = formatTimestamp(log.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = log.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MainText
                        )
                        if (log.targetType.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Target: ${log.targetType} (${log.targetId.take(12)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }
        } else {
            if (permissionLogs.isEmpty()) {
                item {
                    EmptyState(
                        title = "No Permission Changes Yet",
                        message = "Changes made in the Permission Editor will be logged permanently here.",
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
                            text = "${log.previousPermissions.size} → ${log.updatedPermissions.size} permissions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MainText
                        )
                        if (log.reason.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Reason: ${log.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccessRestrictedScreen(
    routeName: String,
    roleLabel: String,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .testTag("access_restricted_card"),
            contentPadding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StatusBadge(label = "403 • Access Restricted", tone = BadgeTone.ERROR)
                Spacer(modifier = Modifier.height(14.dp))
                androidx.compose.material3.Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Access Restricted",
                    tint = StatusError
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Permission Required",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PrimaryNavy,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Your current role ($roleLabel) does not have permission to access \"$routeName\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SecondaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                PrimaryButton(
                    text = "Back to Dashboard",
                    onClick = onBackToDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restricted_back_button")
                )
            }
        }
    }
}
