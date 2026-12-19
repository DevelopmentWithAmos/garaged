package com.example.features.admin

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.AnnouncementAudience
import com.example.data.models.AnnouncementDeliveryMode
import com.example.data.models.AnnouncementType
import com.example.data.models.FirestorePlatformAnnouncement
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.FirestoreSupportTicket
import com.example.data.models.FirestoreTicketReply
import com.example.data.models.TicketPriority
import com.example.data.models.TicketStatus
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.google.firebase.Timestamp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminCommsAndSupportScreen(
    adminDisplayName: String,
    plans: List<FirestoreSubscriptionPlan>,
    announcements: List<FirestorePlatformAnnouncement>,
    tickets: List<FirestoreSupportTicket>,
    ticketReplies: List<FirestoreTicketReply>,
    isBusy: Boolean,
    onCreateAnnouncement: (String, String, AnnouncementType, AnnouncementAudience, String, AnnouncementDeliveryMode, Timestamp?) -> Unit,
    onSelectTicketForReplies: (String?) -> Unit,
    onUpdateTicket: (String, String, String, TicketPriority, TicketStatus, String, String) -> Unit,
    onSendReply: (String, String, String, String) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) } // 0 = Notifications, 1 = Support Tickets

    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annType by remember { mutableStateOf(AnnouncementType.GENERAL) }
    var annAudience by remember { mutableStateOf(AnnouncementAudience.ALL_GARAGES) }
    var annPlanName by remember { mutableStateOf("") }
    var annMode by remember { mutableStateOf(AnnouncementDeliveryMode.IMMEDIATE) }
    var confirmSendAnnouncement by remember { mutableStateOf(false) }

    var ticketQuery by remember { mutableStateOf("") }
    var ticketStatusFilter by remember { mutableStateOf<TicketStatus?>(null) }
    var ticketPriorityFilter by remember { mutableStateOf<TicketPriority?>(null) }
    var selectedTicket by remember { mutableStateOf<FirestoreSupportTicket?>(null) }

    LaunchedEffect(selectedTicket?.id) {
        onSelectTicketForReplies(selectedTicket?.id)
    }

    if (confirmSendAnnouncement) {
        AdminConfirmActionDialog(
            title = "Queue Platform Announcement?",
            message = "This announcement will be stored in Firestore with status QUEUED_FOR_BACKEND for dispatch by your Cloud Functions FCM worker.",
            confirmLabel = "Queue Announcement",
            onDismiss = { confirmSendAnnouncement = false },
            onConfirm = {
                onCreateAnnouncement(annTitle, annBody, annType, annAudience, annPlanName, annMode, null)
                annTitle = ""
                annBody = ""
                confirmSendAnnouncement = false
            }
        )
    }

    selectedTicket?.let { ticket ->
        var editStatus by remember(ticket.id) { mutableStateOf(ticket.parsedStatus) }
        var editPriority by remember(ticket.id) { mutableStateOf(ticket.parsedPriority) }
        var editAssignee by remember(ticket.id) { mutableStateOf(ticket.assignedTo) }
        var editNotes by remember(ticket.id) { mutableStateOf(ticket.internalNotes) }
        var replyBody by remember(ticket.id) { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { selectedTicket = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(ticket.subject, style = MaterialTheme.typography.headlineSmall, color = PrimaryNavy)
                Text("${ticket.submittedByName} (${ticket.submittedByRole}) • ${ticket.garageName.ifBlank { "Platform" }}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                    Text(ticket.message, style = MaterialTheme.typography.bodyMedium, color = MainText)
                }

                Text("Status", style = MaterialTheme.typography.titleSmall, color = MainText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TicketStatus.entries.forEach { st ->
                        SelectablePillChip(st.label, editStatus == st, { editStatus = st })
                    }
                }
                Text("Priority", style = MaterialTheme.typography.titleSmall, color = MainText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TicketPriority.entries.forEach { pr ->
                        SelectablePillChip(pr.label, editPriority == pr, { editPriority = pr })
                    }
                }
                ModernTextField(editAssignee, { editAssignee = it }, "Assign Support Staff", "e.g., Support Desk")
                ModernTextField(editNotes, { editNotes = it }, "Internal Notes", "Hidden from garage user...", singleLine = false)
                PrimaryButton(
                    text = "Save Ticket Update",
                    enabled = !isBusy,
                    onClick = {
                        onUpdateTicket(ticket.id, ticket.garageId, ticket.subject, editPriority, editStatus, editAssignee, editNotes)
                        selectedTicket = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = HairlineBorder)
                Text("Reply Thread (${ticketReplies.size})", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                ticketReplies.forEach { r ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${r.authorName} (${r.authorRole})", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            Text(formatTimestamp(r.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(r.body, style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                }
                ModernTextField(replyBody, { replyBody = it }, "Reply to User", "Write a helpful reply...", singleLine = false)
                PrimaryButton(
                    text = "Post Reply",
                    enabled = !isBusy && replyBody.isNotBlank(),
                    onClick = {
                        onSendReply(ticket.id, adminDisplayName, "ADMIN", replyBody)
                        replyBody = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_comms_list"),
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
                eyebrow = "Communications",
                title = "Notifications & Support Desk"
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePillChip("Notifications", tab == 0, { tab = 0 }, Modifier.weight(1f))
                SelectablePillChip("Support (${tickets.size})", tab == 1, { tab = 1 }, Modifier.weight(1f))
            }
        }

        if (tab == 0) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                    Text("Compose Announcement", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                    Text("Queued for secure FCM delivery via Cloud Functions.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    Spacer(modifier = Modifier.height(10.dp))
                    ModernTextField(annTitle, { annTitle = it }, "Title", "e.g., Scheduled Maintenance")
                    Spacer(modifier = Modifier.height(8.dp))
                    ModernTextField(annBody, { annBody = it }, "Message", "Write announcement details...", singleLine = false)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Type", style = MaterialTheme.typography.titleSmall, color = MainText)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnnouncementType.entries.forEach { t ->
                            SelectablePillChip(t.label, annType == t, { annType = t })
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Target Audience", style = MaterialTheme.typography.titleSmall, color = MainText)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnnouncementAudience.entries.forEach { a ->
                            SelectablePillChip(a.label, annAudience == a, { annAudience = a })
                        }
                    }
                    if (annAudience == AnnouncementAudience.SELECTED_PLAN && plans.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            plans.forEach { p ->
                                SelectablePillChip(p.planName, annPlanName == p.planName, { annPlanName = p.planName })
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnnouncementDeliveryMode.entries.forEach { m ->
                            SelectablePillChip(m.label, annMode == m, { annMode = m })
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    PrimaryButton(
                        text = "Queue Announcement",
                        enabled = !isBusy && annTitle.trim().length >= 3 && annBody.trim().length >= 5,
                        onClick = { confirmSendAnnouncement = true },
                        modifier = Modifier.fillMaxWidth().testTag("admin_queue_announcement_button")
                    )
                }
            }
            item {
                SectionHeader(eyebrow = "History", title = "Announcement Queue (${announcements.size})")
            }
            if (announcements.isEmpty()) {
                item {
                    EmptyState("No Announcements Yet", "Queued platform notices will appear here with backend delivery status.", icon = Icons.Outlined.Campaign)
                }
            } else {
                items(announcements, key = { it.id }) { a ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(a.title, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy, modifier = Modifier.weight(1f))
                            StatusBadge(a.deliveryStatus.replace("_", " "), BadgeTone.WARNING, showDot = false)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(a.message, style = MaterialTheme.typography.bodySmall, color = MainText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${a.parsedType.label} • ${a.parsedAudience.label} • ${formatTimestamp(a.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    }
                }
            }
        } else {
            item {
                ModernTextField(ticketQuery, { ticketQuery = it }, "Search Tickets", "Subject, user, or garage...", leadingIcon = Icons.Outlined.Search)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectablePillChip("All Status", ticketStatusFilter == null, { ticketStatusFilter = null })
                    TicketStatus.entries.forEach { st ->
                        SelectablePillChip(st.label, ticketStatusFilter == st, { ticketStatusFilter = st })
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectablePillChip("All Priority", ticketPriorityFilter == null, { ticketPriorityFilter = null })
                    TicketPriority.entries.forEach { pr ->
                        SelectablePillChip(pr.label, ticketPriorityFilter == pr, { ticketPriorityFilter = pr })
                    }
                }
            }
            val filteredTickets = tickets.filter { t ->
                val q = ticketQuery.trim().lowercase()
                val mq = q.isBlank() || t.subject.lowercase().contains(q) || t.garageName.lowercase().contains(q) || t.submittedByName.lowercase().contains(q)
                val ms = ticketStatusFilter == null || t.parsedStatus == ticketStatusFilter
                val mp = ticketPriorityFilter == null || t.parsedPriority == ticketPriorityFilter
                mq && ms && mp
            }
            if (filteredTickets.isEmpty()) {
                item {
                    EmptyState("No Support Tickets", "Requests submitted by garage users appear here in real time.", icon = Icons.Outlined.SupportAgent)
                }
            } else {
                items(filteredTickets, key = { it.id }) { t ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = { selectedTicket = t }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(t.subject, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy, modifier = Modifier.weight(1f))
                            StatusBadge(
                                label = t.parsedPriority.label,
                                tone = when (t.parsedPriority) {
                                    TicketPriority.URGENT, TicketPriority.HIGH -> BadgeTone.ERROR
                                    TicketPriority.MEDIUM -> BadgeTone.WARNING
                                    TicketPriority.LOW -> BadgeTone.NEUTRAL
                                },
                                showDot = false
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${t.submittedByName} • ${t.garageName.ifBlank { "Platform" }} • ${t.parsedStatus.label}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    }
                }
            }
        }
    }
}
