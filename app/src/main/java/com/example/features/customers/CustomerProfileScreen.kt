package com.example.features.customers

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.data.models.CommunicationChannel
import com.example.data.models.CommunicationTemplateType
import com.example.data.models.CustomerAnalyticsCalculator
import com.example.data.models.CustomerCommunicationTemplates
import com.example.data.models.CustomerComputedSummary
import com.example.data.models.FinancialFilter
import com.example.data.models.FirestoreCommunicationLog
import com.example.data.models.FirestoreCustomerFollowUp
import com.example.data.models.FirestoreCustomerNote
import com.example.data.models.FirestoreVehicle
import com.example.data.models.FollowUpCategory
import com.example.data.models.InvoicePaymentStatus
import com.example.data.models.PhoneNormalizer
import com.example.features.owner.formatMoney
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private fun formatDateOnly(ms: Long): String {
    if (ms <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerProfileScreen(
    summary: CustomerComputedSummary,
    garageName: String,
    notes: List<FirestoreCustomerNote>,
    followUps: List<FirestoreCustomerFollowUp>,
    commLogs: List<FirestoreCommunicationLog>,
    canUpdateCustomer: Boolean,
    canArchiveCustomer: Boolean,
    canManageNotes: Boolean,
    canSeeSensitiveNotes: Boolean,
    canCommunicate: Boolean,
    isBusy: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onEditCustomer: () -> Unit,
    onToggleArchive: (Boolean) -> Unit,
    onAddVehicle: () -> Unit,
    onEditVehicle: (FirestoreVehicle, String, String, String, String, String, Long) -> Unit,
    onCreateJobCard: () -> Unit,
    onViewInvoices: () -> Unit,
    onSaveNote: (existingId: String?, content: String, sensitive: Boolean) -> Unit,
    onSaveFollowUp: (title: String, category: FollowUpCategory, dueDateMs: Long, notes: String) -> Unit,
    onToggleFollowUpDone: (FirestoreCustomerFollowUp, Boolean) -> Unit,
    onLogCommunication: (CommunicationChannel, String, String) -> Unit,
    onPostNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customer = summary.customer
    var profileTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Vehicles, 2=History, 3=Finance, 4=Notes, 5=Comms
    var financialFilter by remember { mutableStateOf(FinancialFilter.ALL) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<FirestoreCustomerNote?>(null) }
    var showFollowUpDialog by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<FirestoreVehicle?>(null) }
    var selectedTemplate by remember { mutableStateOf(CommunicationTemplateType.VEHICLE_RECEIVED) }

    BackHandler(onBack = onBack)

    val timeline = remember(summary.vehicles, summary.jobCards, summary.invoices, followUps) {
        CustomerAnalyticsCalculator.buildTimeline(summary.vehicles, summary.jobCards, summary.invoices, followUps)
    }

    val visibleNotes = remember(notes, canSeeSensitiveNotes) {
        if (canSeeSensitiveNotes) notes else notes.filter { !it.sensitive }
    }

    val launchIntent: (Intent, CommunicationChannel, String, String) -> Unit = { intent, channel, templateKey, preview ->
        runCatching {
            context.startActivity(intent)
            onLogCommunication(channel, templateKey, preview)
            onPostNotice("Opened ${channel.label} app. Delivery is not automated or confirmed.")
        }.onFailure {
            onPostNotice("No app available on this device for ${channel.label}.")
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Profile sub-tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("customer_profile_back")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to customer list", tint = PrimaryNavy)
            }
            listOf("Overview", "Vehicles", "History", "Finance", "Notes", "Comms").forEachIndexed { idx, label ->
                SelectablePillChip(label, profileTab == idx, { profileTab = idx })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("customer_profile_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            // Persistent Profile Header Card
            item(key = "profile_header") {
                GlassCard(modifier = Modifier.fillMaxWidth(), highlightBlueGlow = true, contentPadding = 16.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(customer.fullName, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                            Text("${customer.effectiveCustomerId} • ${customer.phone}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            if (customer.email.isNotBlank()) Text(customer.email, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Text("Customer since ${formatTimestamp(customer.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                        StatusBadge(
                            label = if (customer.archived) "Archived" else "Active",
                            tone = if (customer.archived) BadgeTone.NEUTRAL else BadgeTone.SUCCESS
                        )
                    }

                    if (summary.segments.isNotEmpty() || customer.customLabels.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            summary.segments.forEach { seg ->
                                val tone = when (seg.name) {
                                    "PENDING_PAYMENT", "SERVICE_DUE" -> BadgeTone.WARNING
                                    "INACTIVE" -> BadgeTone.NEUTRAL
                                    else -> BadgeTone.INFO
                                }
                                StatusBadge(seg.label, tone, showDot = false)
                            }
                            customer.customLabels.forEach { lbl ->
                                StatusBadge(lbl, BadgeTone.NEUTRAL, showDot = false)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (canCommunicate) {
                            SecondaryButton("Call", leadingIcon = Icons.Outlined.Call, onClick = {
                                launchIntent(
                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}")),
                                    CommunicationChannel.CALL, "DIRECT_CALL", "Dialer opened for ${customer.phone}"
                                )
                            })
                            if (customer.whatsappConsent) {
                                SecondaryButton("WhatsApp", leadingIcon = Icons.AutoMirrored.Outlined.Message, onClick = {
                                    val digits = PhoneNormalizer.whatsappDigits(customer.phone)
                                    val msg = CustomerCommunicationTemplates.render(CommunicationTemplateType.VEHICLE_RECEIVED, customer.fullName, garageName)
                                    launchIntent(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=${Uri.encode(msg)}")),
                                        CommunicationChannel.WHATSAPP, "WHATSAPP_DIRECT", msg
                                    )
                                })
                            }
                        }
                        if (canUpdateCustomer) {
                            SecondaryButton("Edit", leadingIcon = Icons.Outlined.Edit, onClick = onEditCustomer)
                        }
                        SecondaryButton("Add Vehicle", leadingIcon = Icons.Outlined.DirectionsCar, onClick = onAddVehicle)
                        SecondaryButton("Job Card", leadingIcon = Icons.AutoMirrored.Outlined.Assignment, onClick = onCreateJobCard)
                        SecondaryButton("Invoices", leadingIcon = Icons.AutoMirrored.Outlined.ReceiptLong, onClick = onViewInvoices)
                        if (canArchiveCustomer) {
                            SecondaryButton(
                                text = if (customer.archived) "Restore" else "Archive",
                                leadingIcon = if (customer.archived) Icons.Outlined.Restore else Icons.Outlined.Archive,
                                onClick = { onToggleArchive(!customer.archived) }
                            )
                        }
                    }
                }
            }

            when (profileTab) {
                0 -> {
                    item(key = "overview_kpis") {
                        SectionHeader(eyebrow = "Live Data", title = "Customer Overview", subtitle = "Computed from linked vehicles, jobs & invoices")
                    }
                    item(key = "overview_grid") {
                        val metrics = listOf(
                            "Vehicles" to "${summary.vehicles.size}",
                            "Total Visits" to "${summary.totalVisits}",
                            "Completed Jobs" to "${summary.completedJobs}",
                            "Pending Jobs" to "${summary.pendingJobs}",
                            "Total Billed" to formatMoney(summary.totalBilled),
                            "Total Paid" to formatMoney(summary.totalPaid),
                            "Outstanding" to formatMoney(summary.outstandingBalance),
                            "Last Service" to formatDateOnly(summary.lastVisitMs),
                            "Next Service Due" to formatDateOnly(summary.nextServiceDueMs)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            metrics.chunked(2).forEach { pair ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { (label, value) ->
                                        GlassCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                            Spacer(Modifier.height(2.dp))
                                            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    if (summary.incompleteFields.isNotEmpty()) {
                        item(key = "incomplete_banner") {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = StatusWarning)
                                    Text(
                                        "Incomplete profile — missing: ${summary.incompleteFields.joinToString(", ")}.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MainText
                                    )
                                }
                            }
                        }
                    }
                    item(key = "consent_summary") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Text("Contact Preferences & Consents", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                            Spacer(Modifier.height(6.dp))
                            Text("Preferred: ${customer.preferredContactMethod}", style = MaterialTheme.typography.bodySmall, color = MainText)
                            Text("WhatsApp: ${if (customer.whatsappConsent) "Opted in" else "Not consented"} • SMS: ${if (customer.smsConsent) "Opted in" else "Not consented"} • Marketing: ${if (customer.marketingConsent) "Opted in" else "Opted out"}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            if (customer.address.isNotBlank() || customer.city.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(listOf(customer.address, customer.city, customer.state, customer.pinCode).filter { it.isNotBlank() }.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                        }
                    }
                }

                1 -> {
                    item(key = "vehicles_cta") {
                        PrimaryButton("Add Vehicle to Customer", leadingIcon = Icons.Outlined.Add, onClick = onAddVehicle, modifier = Modifier.fillMaxWidth())
                    }
                    if (summary.vehicles.isEmpty()) {
                        item(key = "vehicles_empty") {
                            EmptyState("No Vehicles Linked", "Add a vehicle to start tracking service history and job cards.", icon = Icons.Outlined.DirectionsCar)
                        }
                    } else {
                        items(summary.vehicles, key = { it.id }) { v ->
                            val latestJob = summary.jobCards.filter { it.vehicleId == v.id || it.vehicleReg.equals(v.regNumber, true) }
                                .maxByOrNull { it.updatedAt?.toDate()?.time ?: 0L }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(v.regNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                                        Text("${v.makeModel} • ${v.vehicleType} • ${v.fuelType}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                        Text("Odometer: ${v.odometer} km • Status: ${latestJob?.parsedStatus?.label ?: "No active job"}", style = MaterialTheme.typography.labelSmall, color = MainText)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SecondaryButton("Edit", leadingIcon = Icons.Outlined.Edit, onClick = { editingVehicle = v }, modifier = Modifier.weight(1f))
                                    PrimaryButton("Job Card", leadingIcon = Icons.AutoMirrored.Outlined.Assignment, onClick = onCreateJobCard, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item(key = "history_header") {
                        SectionHeader(eyebrow = "Unified Timeline", title = "Service History (${timeline.size})", subtitle = "Live projection from linked jobs, invoices, vehicles & follow-ups")
                    }
                    if (timeline.isEmpty()) {
                        item(key = "history_empty") {
                            EmptyState("No History Recorded", "Vehicle check-ins, job updates, invoices, and follow-ups appear here automatically.", icon = Icons.Outlined.History)
                        }
                    } else {
                        items(timeline, key = { it.id }) { ev ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy, modifier = Modifier.weight(1f))
                                    StatusBadge(ev.targetType, BadgeTone.INFO, showDot = false)
                                }
                                if (ev.detail.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = MainText)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    listOfNotNull(
                                        formatDateOnly(ev.timestampMs),
                                        ev.vehicleReg.takeIf { it.isNotBlank() },
                                        ev.staffName.takeIf { it.isNotBlank() }?.let { "By $it" }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SecondaryText
                                )
                            }
                        }
                    }
                }

                3 -> {
                    item(key = "finance_summary") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Text("Financial History", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                            Text("Billed amounts are kept separate from collected payments.", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column { Text("Billed", style = MaterialTheme.typography.labelSmall, color = SecondaryText); Text(formatMoney(summary.totalBilled), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy) }
                                Column { Text("Collected", style = MaterialTheme.typography.labelSmall, color = SecondaryText); Text(formatMoney(summary.totalPaid), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StatusSuccess) }
                                Column { Text("Pending", style = MaterialTheme.typography.labelSmall, color = SecondaryText); Text(formatMoney(summary.outstandingBalance), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = StatusError) }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FinancialFilter.entries.forEach { f ->
                                    SelectablePillChip(f.label, financialFilter == f, { financialFilter = f })
                                }
                            }
                        }
                    }
                    val filteredInv = summary.invoices.filter { inv ->
                        when (financialFilter) {
                            FinancialFilter.ALL -> true
                            FinancialFilter.PAID -> inv.parsedPaymentStatus == InvoicePaymentStatus.PAID
                            FinancialFilter.PARTIAL -> inv.parsedPaymentStatus == InvoicePaymentStatus.PARTIAL
                            FinancialFilter.PENDING -> inv.parsedPaymentStatus == InvoicePaymentStatus.UNPAID
                        }
                    }
                    if (filteredInv.isEmpty()) {
                        item(key = "fin_empty") {
                            EmptyState("No Matching Invoices", "No invoices match the selected payment filter.", icon = Icons.AutoMirrored.Outlined.ReceiptLong)
                        }
                    } else {
                        items(filteredInv, key = { it.id }) { inv ->
                            val tone = when (inv.parsedPaymentStatus) {
                                InvoicePaymentStatus.PAID -> BadgeTone.SUCCESS
                                InvoicePaymentStatus.PARTIAL -> BadgeTone.WARNING
                                InvoicePaymentStatus.UNPAID -> BadgeTone.ERROR
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(inv.vehicleReg.ifBlank { "Invoice" }, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                    StatusBadge(inv.parsedPaymentStatus.label, tone)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("Billed: ${formatMoney(inv.grandTotal)} • Paid: ${formatMoney(inv.collectedAmount)} • Pending: ${formatMoney(inv.pendingBalance)}", style = MaterialTheme.typography.bodySmall, color = MainText)
                                Text(formatTimestamp(inv.updatedAt ?: inv.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                    }
                }

                4 -> {
                    item(key = "notes_actions") {
                        if (canManageNotes) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryButton("Add Note", leadingIcon = Icons.Outlined.Add, onClick = { editingNote = null; showNoteDialog = true }, modifier = Modifier.weight(1f))
                                SecondaryButton("Follow-Up", leadingIcon = Icons.Outlined.CheckCircle, onClick = { showFollowUpDialog = true }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    item(key = "fu_section") {
                        SectionHeader(eyebrow = "Tasks", title = "Follow-Ups (${followUps.count { !it.completed }} open)")
                    }
                    if (followUps.isEmpty()) {
                        item(key = "fu_empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Text("No follow-ups scheduled for this customer.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                        }
                    } else {
                        items(followUps, key = { it.id }) { fu ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(fu.title, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                                        Text("${fu.parsedCategory.label} • Due ${formatDateOnly(fu.dueDateMs)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                    if (canManageNotes) {
                                        Switch(
                                            checked = fu.completed,
                                            onCheckedChange = { onToggleFollowUpDone(fu, it) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusSuccess)
                                        )
                                    } else {
                                        StatusBadge(if (fu.completed) "Done" else "Open", if (fu.completed) BadgeTone.SUCCESS else BadgeTone.WARNING, showDot = false)
                                    }
                                }
                            }
                        }
                    }
                    item(key = "notes_section") {
                        SectionHeader(eyebrow = "Instructions", title = "Customer Notes (${visibleNotes.size})")
                    }
                    if (visibleNotes.isEmpty()) {
                        item(key = "notes_empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Text("No customer notes recorded yet.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                        }
                    } else {
                        items(visibleNotes, key = { it.id }) { note ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = canManageNotes) { editingNote = note; showNoteDialog = true },
                                contentPadding = 12.dp
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(note.createdByName.ifBlank { "Staff" }, style = MaterialTheme.typography.labelMedium, color = PrimaryNavy)
                                    if (note.sensitive) StatusBadge("Sensitive", BadgeTone.WARNING, showDot = false)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(note.content, style = MaterialTheme.typography.bodySmall, color = MainText)
                                Text(formatTimestamp(note.updatedAt ?: note.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                            }
                        }
                    }
                }

                else -> {
                    item(key = "comms_card") {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            SectionHeader(
                                eyebrow = "Templates",
                                title = "Customer Communication",
                                subtitle = "Automated WhatsApp/SMS requires external provider setup; actions below open device apps & log intent."
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CommunicationTemplateType.entries.forEach { t ->
                                    SelectablePillChip(t.label, selectedTemplate == t, { selectedTemplate = t })
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            val firstReg = summary.vehicles.firstOrNull()?.regNumber.orEmpty()
                            val dueAmt = if (summary.outstandingBalance > 0.01) formatMoney(summary.outstandingBalance) else ""
                            val preview = CustomerCommunicationTemplates.render(selectedTemplate, customer.fullName, garageName, firstReg, dueAmt)
                            Text(preview, style = MaterialTheme.typography.bodySmall, color = MainText)
                            Spacer(Modifier.height(10.dp))
                            if (!canCommunicate) {
                                Text("You do not have customer.communication permission.", style = MaterialTheme.typography.bodySmall, color = StatusError)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SecondaryButton("Call", leadingIcon = Icons.Outlined.Call, onClick = {
                                        launchIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customer.phone}")), CommunicationChannel.CALL, selectedTemplate.name, preview)
                                    })
                                    if (customer.whatsappConsent) {
                                        PrimaryButton("WhatsApp", leadingIcon = Icons.AutoMirrored.Outlined.Message, onClick = {
                                            val digits = PhoneNormalizer.whatsappDigits(customer.phone)
                                            launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=${Uri.encode(preview)}")), CommunicationChannel.WHATSAPP, selectedTemplate.name, preview)
                                        })
                                    }
                                    if (customer.smsConsent) {
                                        SecondaryButton("SMS", leadingIcon = Icons.AutoMirrored.Outlined.Message, onClick = {
                                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${customer.phone}")).apply {
                                                putExtra("sms_body", preview)
                                            }
                                            launchIntent(intent, CommunicationChannel.SMS, selectedTemplate.name, preview)
                                        })
                                    }
                                    if (customer.email.isNotBlank()) {
                                        SecondaryButton("Email", leadingIcon = Icons.Outlined.Email, onClick = {
                                            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${customer.email}")).apply {
                                                putExtra(Intent.EXTRA_SUBJECT, "$garageName • ${selectedTemplate.label}")
                                                putExtra(Intent.EXTRA_TEXT, preview)
                                            }
                                            launchIntent(intent, CommunicationChannel.EMAIL, selectedTemplate.name, preview)
                                        })
                                    }
                                }
                                if (!customer.whatsappConsent || !customer.smsConsent) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "WhatsApp/SMS buttons stay hidden until the customer opts in via Edit Profile.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                            }
                        }
                    }
                    item(key = "comms_history_hdr") {
                        SectionHeader(eyebrow = "Audit Log", title = "Communication History (${commLogs.size})")
                    }
                    items(commLogs, key = { it.id }) { log ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${log.parsedChannel.label} • ${log.templateType}", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                                StatusBadge(log.deliveryState, BadgeTone.INFO, showDot = false)
                            }
                            if (log.preview.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(log.preview, style = MaterialTheme.typography.bodySmall, color = MainText)
                            }
                            Text("${log.actorName.ifBlank { "Staff" }} • ${formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        CustomerNoteDialog(
            existing = editingNote,
            canMarkSensitive = canSeeSensitiveNotes,
            isBusy = isBusy,
            onDismiss = { showNoteDialog = false },
            onSave = { content, sensitive ->
                onSaveNote(editingNote?.id, content, sensitive)
                showNoteDialog = false
            }
        )
    }

    if (showFollowUpDialog) {
        CustomerFollowUpDialog(
            isBusy = isBusy,
            onDismiss = { showFollowUpDialog = false },
            onSave = { title, cat, dueMs, note ->
                onSaveFollowUp(title, cat, dueMs, note)
                showFollowUpDialog = false
            }
        )
    }

    editingVehicle?.let { veh ->
        EditVehicleDialog(
            vehicle = veh,
            isBusy = isBusy,
            onDismiss = { editingVehicle = null },
            onSave = { reg, model, type, fuel, year, odo ->
                onEditVehicle(veh, reg, model, type, fuel, year, odo)
                editingVehicle = null
            }
        )
    }
}

@Composable
private fun CustomerNoteDialog(
    existing: FirestoreCustomerNote?,
    canMarkSensitive: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }
    var sensitive by remember { mutableStateOf(existing?.sensitive ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(if (existing == null) "Add Customer Note" else "Edit Note", color = PrimaryNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernTextField(content, { content = it; error = null }, "Note Content *", "e.g., Call before additional repairs", singleLine = false)
                if (canMarkSensitive) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sensitive Note (Owner/authorized only)", style = MaterialTheme.typography.bodySmall, color = MainText, modifier = Modifier.weight(1f))
                        Switch(checked = sensitive, onCheckedChange = { sensitive = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusWarning))
                    }
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton("Save", isLoading = isBusy, onClick = {
                if (content.trim().length < 2) error = "Enter at least 2 characters."
                else onSave(content.trim(), sensitive)
            })
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerFollowUpDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, FollowUpCategory, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(FollowUpCategory.CALLBACK) }
    var dueDays by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Schedule Follow-Up", color = PrimaryNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FollowUpCategory.entries.forEach { c ->
                        SelectablePillChip(c.label, category == c, { category = c })
                    }
                }
                ModernTextField(title, { title = it; error = null }, "Follow-Up Title *", "e.g., Confirm estimate approval")
                ModernTextField(dueDays, { dueDays = it.filter(Char::isDigit).take(3) }, "Due in (days)", "1", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                ModernTextField(note, { note = it }, "Extra Notes", "Optional context", singleLine = false)
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton("Schedule", isLoading = isBusy, onClick = {
                if (title.trim().length < 2) error = "Title is required."
                else {
                    val days = dueDays.toLongOrNull() ?: 1L
                    val dueMs = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.coerceAtLeast(0L))
                    onSave(title.trim(), category, dueMs, note.trim())
                }
            })
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditVehicleDialog(
    vehicle: FirestoreVehicle,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long) -> Unit
) {
    var reg by remember { mutableStateOf(vehicle.regNumber) }
    var model by remember { mutableStateOf(vehicle.makeModel) }
    var type by remember { mutableStateOf(vehicle.vehicleType) }
    var fuel by remember { mutableStateOf(vehicle.fuelType) }
    var year by remember { mutableStateOf(vehicle.year) }
    var odo by remember { mutableStateOf(vehicle.odometer.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Edit Vehicle", color = PrimaryNavy) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernTextField(reg, { reg = it.uppercase() }, "Registration Number", "MH12AB1234")
                ModernTextField(model, { model = it }, "Make & Model", "Hyundai Creta")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CAR", "BIKE", "EV", "OTHER").forEach { SelectablePillChip(it, type == it, { type = it }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Petrol", "Diesel", "CNG", "EV", "Hybrid").forEach { SelectablePillChip(it, fuel == it, { fuel = it }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(year, { year = it.filter(Char::isDigit).take(4) }, "Year", "2023", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    ModernTextField(odo, { odo = it.filter(Char::isDigit) }, "Odometer", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton("Update", isLoading = isBusy, enabled = reg.isNotBlank() && model.isNotBlank(), onClick = {
                onSave(reg.trim().uppercase(), model.trim(), type, fuel, year.trim(), odo.toLongOrNull() ?: 0L)
            })
        }
    )
}
