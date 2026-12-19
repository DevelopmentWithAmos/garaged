package com.example.features.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.widgets.ModernTextField
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError

@Composable
fun AdminConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = false,
    requireReason: Boolean = false,
    reasonLabel: String = "Reason (required)",
    reasonPlaceholder: String = "Explain why this action is being taken...",
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    val canConfirm = !requireReason || reason.trim().length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = if (isDestructive) StatusError else PrimaryNavy
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MainText
                )
                if (requireReason) {
                    ModernTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = reasonLabel,
                        placeholder = reasonPlaceholder,
                        singleLine = false,
                        modifier = Modifier.testTag("admin_confirm_reason_input")
                    )
                }
                Text(
                    text = "This action will be recorded in the immutable audit log.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canConfirm,
                onClick = { onConfirm(reason.trim()) },
                modifier = Modifier.testTag("admin_confirm_action_button")
            ) {
                Text(
                    text = confirmLabel,
                    color = if (!canConfirm) SecondaryText else if (isDestructive) StatusError else ElectricBlue,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = SecondaryText)
            }
        }
    )
}

@Composable
fun AdminDetailRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MainText,
            modifier = Modifier.weight(0.58f)
        )
    }
    Spacer(modifier = Modifier.height(2.dp))
}
