package com.example.features.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.GlassCard
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestorePlatformSettings
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

@Composable
fun AdminLogsAndSettingsScreen(
    auditLogs: List<FirestoreAuditLog>,
    settings: FirestorePlatformSettings,
    isBusy: Boolean,
    onSaveSettings: (FirestorePlatformSettings) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Audit Logs, 1 = Settings
    var logQuery by remember { mutableStateOf("") }

    var platformName by remember { mutableStateOf(settings.platformName) }
    var supportEmail by remember { mutableStateOf(settings.supportEmail) }
    var supportPhone by remember { mutableStateOf(settings.supportPhone) }
    var defaultPlanName by remember { mutableStateOf(settings.defaultPlanName) }
    var trialDays by remember { mutableStateOf(settings.defaultTrialDays.toString()) }
    var notificationsEnabled by remember { mutableStateOf(settings.notificationsEnabled) }
    var maintenanceMode by remember { mutableStateOf(settings.maintenanceMode) }
    var termsUrl by remember { mutableStateOf(settings.termsUrl) }
    var privacyUrl by remember { mutableStateOf(settings.privacyUrl) }
    var policyNote by remember { mutableStateOf(settings.policyNote) }
    var confirmSettingsSave by remember { mutableStateOf(false) }

    LaunchedEffect(settings.updatedAt) {
        platformName = settings.platformName
        supportEmail = settings.supportEmail
        supportPhone = settings.supportPhone
        defaultPlanName = settings.defaultPlanName
        trialDays = settings.defaultTrialDays.toString()
        notificationsEnabled = settings.notificationsEnabled
        maintenanceMode = settings.maintenanceMode
        termsUrl = settings.termsUrl
        privacyUrl = settings.privacyUrl
        policyNote = settings.policyNote
    }

    if (confirmSettingsSave) {
        AdminConfirmActionDialog(
            title = if (maintenanceMode) "Enable Maintenance Mode?" else "Save Platform Settings?",
            message = if (maintenanceMode) {
                "Maintenance Mode flags the platform for maintenance across connected clients. Confirm to save and audit-log."
            } else {
                "Update global GarageFlow platform configuration and record this change in audit logs."
            },
            confirmLabel = "Confirm & Save",
            isDestructive = maintenanceMode,
            onDismiss = { confirmSettingsSave = false },
            onConfirm = {
                onSaveSettings(
                    settings.copy(
                        platformName = platformName,
                        supportEmail = supportEmail,
                        supportPhone = supportPhone,
                        defaultPlanName = defaultPlanName,
                        defaultTrialDays = trialDays.toLongOrNull() ?: 14L,
                        notificationsEnabled = notificationsEnabled,
                        maintenanceMode = maintenanceMode,
                        termsUrl = termsUrl,
                        privacyUrl = privacyUrl,
                        policyNote = policyNote
                    )
                )
                confirmSettingsSave = false
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_logs_settings_list"),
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
                eyebrow = "Governance & Config",
                title = "Audit Logs & Platform Settings"
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePillChip("Audit Logs (${auditLogs.size})", tab == 0, { tab = 0 }, Modifier.weight(1f))
                SelectablePillChip("Settings", tab == 1, { tab = 1 }, Modifier.weight(1f))
            }
        }

        if (tab == 0) {
            item {
                ModernTextField(logQuery, { logQuery = it }, "Search Logs", "Action, target, actor UID, or summary...", leadingIcon = Icons.Outlined.Search)
            }
            val filtered = auditLogs.filter { l ->
                val q = logQuery.trim().lowercase()
                q.isBlank() || l.action.lowercase().contains(q) || l.summary.lowercase().contains(q) || l.actorUid.lowercase().contains(q) || l.targetType.lowercase().contains(q) || l.garageId.lowercase().contains(q)
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState("No Matching Audit Logs", "All sensitive Admin and Owner events are recorded here immutably.", icon = Icons.Outlined.Security)
                }
            } else {
                items(filtered, key = { it.id }) { log ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(log.action.replace("_", " "), BadgeTone.INFO, showDot = false)
                            Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(log.summary, style = MaterialTheme.typography.bodyMedium, color = MainText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Actor: ${log.actorUid.take(12)} • Target: ${log.targetType} (${log.targetId.take(10)})", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Text("Branding & Support", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernTextField(platformName, { platformName = it }, "Platform Name", "GarageFlow")
                    Spacer(modifier = Modifier.height(8.dp))
                    ModernTextField(supportEmail, { supportEmail = it }, "Support Email", "support@garageflow.app")
                    Spacer(modifier = Modifier.height(8.dp))
                    ModernTextField(supportPhone, { supportPhone = it }, "Support Phone", "+91...")
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Text("Subscription Defaults & Switches", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernTextField(defaultPlanName, { defaultPlanName = it }, "Default Plan Name", "Free Trial")
                    Spacer(modifier = Modifier.height(8.dp))
                    ModernTextField(trialDays, { trialDays = it }, "Default Trial Days", "14", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Platform Notifications", style = MaterialTheme.typography.titleSmall, color = MainText)
                        Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusSuccess))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall, color = if (maintenanceMode) StatusError else MainText)
                            Text("Flags maintenance banner for connected apps", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                        Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusError))
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Text("Policies & Legal Links", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernTextField(termsUrl, { termsUrl = it }, "Terms of Service URL", "https://...")
                    Spacer(modifier = Modifier.height(8.dp))
                    ModernTextField(privacyUrl, { privacyUrl = it }, "Privacy Policy URL", "https://...")
                    Spacer(modifier = Modifier.height(8.dp))
                    ModernTextField(policyNote, { policyNote = it }, "Policy Summary Note", "Optional policy note...", singleLine = false)
                    Spacer(modifier = Modifier.height(14.dp))
                    PrimaryButton(
                        text = "Save Platform Settings",
                        enabled = !isBusy,
                        onClick = { confirmSettingsSave = true },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_settings_button")
                    )
                }
            }
        }
    }
}
