package com.example.features.owner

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.models.FirestoreAuditLog
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreOwnerPreferences
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.GarageType
import com.example.data.models.UserRole
import com.example.features.foundation.DesignSystemTab
import com.example.features.foundation.FirebaseTab
import com.example.features.foundation.FoundationUiState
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerSettingsAndBranchesScreen(
    garage: FirestoreGarage,
    branches: List<FirestoreBranch>,
    members: List<FirestoreGarageMember>,
    jobCards: List<FirestoreJobCard>,
    invoices: List<FirestoreGarageInvoice>,
    preferences: FirestoreOwnerPreferences,
    subscription: FirestoreSubscription?,
    plans: List<FirestoreSubscriptionPlan>,
    auditLogs: List<FirestoreAuditLog>,
    foundationState: FoundationUiState,
    isBusy: Boolean,
    bottomPadding: Dp,
    onUpdateGarageProfile: (FirestoreGarage) -> Unit,
    onSaveBranch: (
        existingId: String?,
        name: String,
        code: String,
        address: String,
        city: String,
        contactNumber: String,
        active: Boolean,
        staffIds: List<String>,
        mechanicIds: List<String>
    ) -> Unit,
    onSavePreferences: (FirestoreOwnerPreferences) -> Unit,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onTestFirebaseContract: () -> Unit,
    onPostMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }
    var editingBranch by remember { mutableStateOf<FirestoreBranch?>(null) }
    var showBranchDialog by remember { mutableStateOf(false) }

    val activePlan = remember(subscription, plans) {
        plans.firstOrNull { it.id == subscription?.planId || it.planName.equals(subscription?.planName, ignoreCase = true) }
    }
    val maxBranches = (activePlan?.maxBranches ?: 1L).toInt()
    val canAddBranch = branches.size < maxBranches

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SelectablePillChip("Profile", subTab == 0, { subTab = 0 }, Modifier.weight(1f))
            SelectablePillChip("Branches", subTab == 1, { subTab = 1 }, Modifier.weight(1f))
            SelectablePillChip("Settings", subTab == 2, { subTab = 2 }, Modifier.weight(1f))
            SelectablePillChip("System", subTab == 3, { subTab = 3 }, Modifier.weight(1f))
        }

        if (subTab == 3) {
            var sysTab by remember { mutableIntStateOf(0) }
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = GarageFlowSpacing.screenHorizontal, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectablePillChip("Design", sysTab == 0, { sysTab = 0 }, Modifier.weight(1f))
                    SelectablePillChip("Firebase", sysTab == 1, { sysTab = 1 }, Modifier.weight(1f))
                }
                if (sysTab == 0) {
                    DesignSystemTab(foundationState, onToggleGlassEffects, onDemoEmailChange, onDemoWorkshopCodeChange, onPostMessage)
                } else {
                    FirebaseTab(foundationState, onTestFirebaseContract, onPostMessage)
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("owner_settings_list"),
            contentPadding = PaddingValues(
                start = GarageFlowSpacing.screenHorizontal,
                end = GarageFlowSpacing.screenHorizontal,
                top = 6.dp,
                bottom = bottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.sm)
        ) {
            when (subTab) {
                0 -> item(key = "garage_profile_editor") {
                    GarageProfileForm(garage = garage, isBusy = isBusy, onSave = onUpdateGarageProfile)
                }

                1 -> {
                    item(key = "branches_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(
                                eyebrow = "Locations (${branches.size}/$maxBranches)",
                                title = "Branch Management",
                                subtitle = "Assign staff/mechanics and track branch performance"
                            )
                            if (!canAddBranch) {
                                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.Info, contentDescription = null, tint = StatusWarning)
                                        Text(
                                            "Your current plan allows up to $maxBranches branch(es). Contact Platform Admin to upgrade your subscription for more branches.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MainText
                                        )
                                    }
                                }
                            }
                            PrimaryButton(
                                text = if (canAddBranch) "Add New Branch" else "Plan Branch Limit Reached",
                                leadingIcon = Icons.Outlined.Add,
                                enabled = canAddBranch,
                                onClick = {
                                    editingBranch = null
                                    showBranchDialog = true
                                },
                                modifier = Modifier.fillMaxWidth().testTag("owner_add_branch_button")
                            )
                        }
                    }

                    if (branches.isEmpty()) {
                        item(key = "branches_empty") {
                            EmptyState(
                                title = "Single Main Garage Active",
                                message = "Add a branch record if you want to separate jobs, stock, and team members across locations.",
                                icon = Icons.Outlined.Store
                            )
                        }
                    } else {
                        items(branches, key = { it.id }) { branch ->
                            val bJobs = jobCards.count { it.branchId == branch.id }
                            val bRevenue = invoices.filter { it.branchId == branch.id }.sumOf { it.collectedAmount }
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(branch.name, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                        Text("${branch.city}${if (branch.code.isNotBlank()) " • ${branch.code}" else ""}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                    }
                                    StatusBadge(if (branch.active) "Active" else "Inactive", if (branch.active) BadgeTone.SUCCESS else BadgeTone.NEUTRAL)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "$bJobs job(s) • ${formatMoney(bRevenue)} collected • ${branch.assignedStaffIds.size} staff • ${branch.assignedMechanicIds.size} mechanic(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MainText
                                )
                                Spacer(Modifier.height(8.dp))
                                SecondaryButton(
                                    text = "Edit Branch & Team",
                                    leadingIcon = Icons.Outlined.Edit,
                                    onClick = {
                                        editingBranch = branch
                                        showBranchDialog = true
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                else -> {
                    item(key = "billing_tax_settings") {
                        OwnerAppSettingsCard(
                            preferences = preferences,
                            subscription = subscription,
                            onSavePreferences = onSavePreferences
                        )
                    }
                    item(key = "audit_logs_preview") {
                        SectionHeader(eyebrow = "Activity", title = "Recent Garage Audit Logs (${auditLogs.size})", subtitle = "Immutable action log stored in Firestore")
                    }
                    if (auditLogs.isEmpty()) {
                        item(key = "audit_empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                                Text("Actions such as profile edits, branch updates, invoices, and permission changes appear here.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                            }
                        }
                    } else {
                        items(auditLogs.take(12), key = { it.id }) { log ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                                    Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                }
                                if (log.summary.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(log.summary, style = MaterialTheme.typography.bodySmall, color = MainText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBranchDialog) {
        BranchEditorDialog(
            existing = editingBranch,
            members = members,
            isBusy = isBusy,
            onDismiss = { showBranchDialog = false },
            onSave = { name, code, addr, city, contact, active, staffIds, mechIds ->
                onSaveBranch(editingBranch?.id, name, code, addr, city, contact, active, staffIds, mechIds)
                showBranchDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GarageProfileForm(
    garage: FirestoreGarage,
    isBusy: Boolean,
    onSave: (FirestoreGarage) -> Unit
) {
    var name by remember(garage.id) { mutableStateOf(garage.garageName) }
    var type by remember(garage.id) { mutableStateOf(garage.parsedType) }
    var phone by remember(garage.id) { mutableStateOf(garage.contactNumber) }
    var email by remember(garage.id) { mutableStateOf(garage.email) }
    var address by remember(garage.id) { mutableStateOf(garage.address) }
    var city by remember(garage.id) { mutableStateOf(garage.city) }
    var state by remember(garage.id) { mutableStateOf(garage.state) }
    var pin by remember(garage.id) { mutableStateOf(garage.pinCode) }
    var gstin by remember(garage.id) { mutableStateOf(garage.gstin) }
    var businessReg by remember(garage.id) { mutableStateOf(garage.businessReg) }
    var workingDays by remember(garage.id) { mutableStateOf(garage.workingDays) }
    var openTime by remember(garage.id) { mutableStateOf(garage.openingTime) }
    var closeTime by remember(garage.id) { mutableStateOf(garage.closingTime) }
    var holidayNote by remember(garage.id) { mutableStateOf(garage.holidayNote) }

    LaunchedEffect(garage.updatedAt) {
        name = garage.garageName
        phone = garage.contactNumber
        email = garage.email
        address = garage.address
        city = garage.city
        state = garage.state
        pin = garage.pinCode
        gstin = garage.gstin
        businessReg = garage.businessReg
        workingDays = garage.workingDays
        openTime = garage.openingTime
        closeTime = garage.closingTime
        holidayNote = garage.holidayNote
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        SectionHeader(eyebrow = "Business Identity", title = "Garage Profile", subtitle = "Updates sync to Firestore and are audit logged")
        Spacer(Modifier.height(10.dp))
        ModernTextField(name, { name = it }, "Garage Name", "Apex Motors")
        Spacer(Modifier.height(8.dp))
        Text("Garage Type", style = MaterialTheme.typography.titleSmall, color = MainText)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GarageType.entries.forEach { t ->
                SelectablePillChip(t.label, type == t, { type = t })
            }
        }
        Spacer(Modifier.height(8.dp))
        ModernTextField(phone, { phone = it }, "Contact Number", "+91 9876543210", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        Spacer(Modifier.height(8.dp))
        ModernTextField(email, { email = it }, "Business Email", "hello@garage.com", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        Spacer(Modifier.height(8.dp))
        ModernTextField(address, { address = it }, "Address", "Street / Area")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernTextField(city, { city = it }, "City", "Pune", modifier = Modifier.weight(1f))
            ModernTextField(state, { state = it }, "State", "Maharashtra", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        ModernTextField(pin, { pin = it }, "PIN / Postal Code", "411001", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Spacer(Modifier.height(8.dp))
        ModernTextField(gstin, { gstin = it.uppercase() }, "GST / Tax Number", "27AABCU9603R1ZM")
        Spacer(Modifier.height(8.dp))
        ModernTextField(businessReg, { businessReg = it }, "Business Registration No.", "REG-12345")
        Spacer(Modifier.height(8.dp))
        ModernTextField(workingDays, { workingDays = it }, "Working Days", "Mon–Sat")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModernTextField(openTime, { openTime = it }, "Opening Time", "09:00", modifier = Modifier.weight(1f))
            ModernTextField(closeTime, { closeTime = it }, "Closing Time", "19:00", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        ModernTextField(holidayNote, { holidayNote = it }, "Holiday Schedule Note", "Closed on Sundays")
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = SecondaryText)
            Text(
                "Logo upload requires enabling Firebase Storage in the Firebase Console.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = "Save Garage Profile",
            leadingIcon = Icons.Outlined.Save,
            isLoading = isBusy,
            onClick = {
                onSave(
                    garage.copy(
                        garageName = name.trim(),
                        garageType = type.name,
                        contactNumber = phone.trim(),
                        email = email.trim(),
                        address = address.trim(),
                        city = city.trim(),
                        state = state.trim(),
                        pinCode = pin.trim(),
                        gstin = gstin.trim(),
                        businessReg = businessReg.trim(),
                        workingDays = workingDays.trim(),
                        openingTime = openTime.trim(),
                        closingTime = closeTime.trim(),
                        holidayNote = holidayNote.trim()
                    )
                )
            },
            modifier = Modifier.fillMaxWidth().testTag("save_garage_profile_button")
        )
    }
}

@Composable
private fun OwnerAppSettingsCard(
    preferences: FirestoreOwnerPreferences,
    subscription: FirestoreSubscription?,
    onSavePreferences: (FirestoreOwnerPreferences) -> Unit
) {
    var gstEnabled by remember(preferences.gstEnabled) { mutableStateOf(preferences.gstEnabled) }
    var gstRateText by remember(preferences.gstRatePercent) { mutableStateOf(preferences.gstRatePercent.toString()) }
    var prefix by remember(preferences.invoicePrefix) { mutableStateOf(preferences.invoicePrefix) }
    var notifEnabled by remember(preferences.notificationsEnabled) { mutableStateOf(preferences.notificationsEnabled) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            SectionHeader(eyebrow = "Billing", title = "Tax & Invoice Preferences", subtitle = "Applied to newly created invoices")
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable GST / Tax on Invoices", style = MaterialTheme.typography.titleSmall, color = MainText)
                Switch(
                    checked = gstEnabled,
                    onCheckedChange = { gstEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModernTextField(
                    gstRateText,
                    { gstRateText = it },
                    "GST Rate (%)",
                    "18",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                ModernTextField(prefix, { prefix = it.uppercase().take(8) }, "Invoice Prefix", "INV", modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("In-App Notifications", style = MaterialTheme.typography.titleSmall, color = MainText)
                Switch(
                    checked = notifEnabled,
                    onCheckedChange = { notifEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue)
                )
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Save Settings",
                leadingIcon = Icons.Outlined.Save,
                onClick = {
                    onSavePreferences(
                        preferences.copy(
                            gstEnabled = gstEnabled,
                            gstRatePercent = gstRateText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 18.0,
                            invoicePrefix = prefix.ifBlank { "INV" },
                            notificationsEnabled = notifEnabled
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("save_owner_settings_button")
            )
        }

        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            SectionHeader(eyebrow = "Plan", title = "Subscription Details", subtitle = "Managed by GarageFlow Platform Admin")
            Spacer(Modifier.height(8.dp))
            if (subscription == null) {
                Text("No active subscription record linked yet. Default starter limits apply (1 branch).", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(subscription.planName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    StatusBadge(
                        subscription.status,
                        if (subscription.status.equals("ACTIVE", true)) BadgeTone.SUCCESS else BadgeTone.WARNING
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("Expires: ${formatTimestamp(subscription.expiryDate)}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BranchEditorDialog(
    existing: FirestoreBranch?,
    members: List<FirestoreGarageMember>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        code: String,
        address: String,
        city: String,
        contact: String,
        active: Boolean,
        staffIds: List<String>,
        mechanicIds: List<String>
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember { mutableStateOf(existing?.code.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var city by remember { mutableStateOf(existing?.city.orEmpty()) }
    var contact by remember { mutableStateOf(existing?.contactNumber.orEmpty()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var staffIds by remember { mutableStateOf(existing?.assignedStaffIds?.toSet() ?: emptySet()) }
    var mechIds by remember { mutableStateOf(existing?.assignedMechanicIds?.toSet() ?: emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }

    val staffList = remember(members) { members.filter { it.parsedRole == UserRole.STAFF } }
    val mechList = remember(members) { members.filter { it.parsedRole == UserRole.MECHANIC } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(if (existing == null) "Add Branch" else "Edit Branch", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModernTextField(name, { name = it; error = null }, "Branch Name *", "e.g., Westside Workshop")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(code, { code = it.uppercase() }, "Branch Code", "BR-02", modifier = Modifier.weight(1f))
                    ModernTextField(city, { city = it }, "City", "Mumbai", modifier = Modifier.weight(1f))
                }
                ModernTextField(address, { address = it }, "Address", "Full street address")
                ModernTextField(contact, { contact = it }, "Contact Number", "+91 9876543210", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Branch Active", style = MaterialTheme.typography.titleSmall, color = MainText)
                    Switch(
                        checked = active,
                        onCheckedChange = { active = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusSuccess)
                    )
                }
                if (staffList.isNotEmpty()) {
                    HorizontalDivider(color = HairlineBorder)
                    Text("Assign Staff", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        staffList.forEach { m ->
                            val id = m.uid.ifBlank { m.id }
                            SelectablePillChip(m.fullName.ifBlank { m.email }, id in staffIds, {
                                staffIds = if (id in staffIds) staffIds - id else staffIds + id
                            })
                        }
                    }
                }
                if (mechList.isNotEmpty()) {
                    HorizontalDivider(color = HairlineBorder)
                    Text("Assign Mechanics", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        mechList.forEach { m ->
                            val id = m.uid.ifBlank { m.id }
                            SelectablePillChip(m.fullName.ifBlank { m.email }, id in mechIds, {
                                mechIds = if (id in mechIds) mechIds - id else mechIds + id
                            })
                        }
                    }
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") } },
        confirmButton = {
            PrimaryButton(
                text = "Save Branch",
                isLoading = isBusy,
                onClick = {
                    if (name.isBlank()) error = "Branch name is required."
                    else onSave(name.trim(), code.trim(), address.trim(), city.trim(), contact.trim(), active, staffIds.toList(), mechIds.toList())
                }
            )
        }
    )
}
