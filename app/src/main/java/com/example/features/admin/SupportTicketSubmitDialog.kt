package com.example.features.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.Row
import com.example.core.widgets.ModernTextField
import com.example.data.models.TicketPriority
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

@Composable
fun SupportTicketSubmitDialog(
    onDismiss: () -> Unit,
    onSubmit: (subject: String, message: String, priority: TicketPriority) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(TicketPriority.MEDIUM) }
    val canSend = subject.trim().length >= 3 && message.trim().length >= 5

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text("Contact Platform Support", style = MaterialTheme.typography.titleLarge, color = PrimaryNavy)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModernTextField(subject, { subject = it }, "Subject", "Brief summary of your issue...")
                ModernTextField(message, { message = it }, "Message", "Describe how we can help...", singleLine = false)
                Text("Priority", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TicketPriority.LOW, TicketPriority.MEDIUM, TicketPriority.HIGH).forEach { p ->
                        SelectablePillChip(p.label, priority == p, { priority = p })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSend,
                onClick = { onSubmit(subject, message, priority) },
                modifier = Modifier.testTag("submit_support_ticket_button")
            ) {
                Text("Submit Ticket", color = if (canSend) ElectricBlue else SecondaryText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SecondaryText) }
        }
    )
}
