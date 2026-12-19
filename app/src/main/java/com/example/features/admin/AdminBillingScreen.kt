package com.example.features.admin

import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.data.models.BillingCycle
import com.example.data.models.FirestoreGarage
import com.example.data.models.FirestorePlatformPayment
import com.example.data.models.FirestoreSubscription
import com.example.data.models.FirestoreSubscriptionPlan
import com.example.data.models.PaymentRecordStatus
import com.example.data.models.SubscriptionStatus
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusSuccess

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminBillingScreen(
    plans: List<FirestoreSubscriptionPlan>,
    subscriptions: List<FirestoreSubscription>,
    payments: List<FirestorePlatformPayment>,
    garages: List<FirestoreGarage>,
    isBusy: Boolean,
    onSavePlan: (
        existingPlanId: String?, planName: String, monthlyPrice: Double, yearlyPrice: Double,
        currency: String, trialDays: Long, maxBranches: Long, maxStaff: Long,
        maxMechanics: Long, maxHelpers: Long, storageLimitMb: Long, features: List<String>, active: Boolean
    ) -> Unit,
    onAssignSubscription: (
        existingSubId: String?, garageId: String, garageName: String, ownerId: String,
        planId: String, planName: String, billingCycle: BillingCycle, status: SubscriptionStatus,
        paymentStatus: PaymentRecordStatus, durationDays: Long
    ) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Plans, 1 = Subscriptions, 2 = Payments

    var editingPlan by remember { mutableStateOf<FirestoreSubscriptionPlan?>(null) }
    var showPlanSheet by remember { mutableStateOf(false) }

    var assigningSubForGarage by remember { mutableStateOf<FirestoreGarage?>(null) }
    var confirmPlanSave by remember { mutableStateOf<(() -> Unit)?>(null) }

    var paymentQuery by remember { mutableStateOf("") }
    var paymentStatusFilter by remember { mutableStateOf<PaymentRecordStatus?>(null) }
    var selectedPayment by remember { mutableStateOf<FirestorePlatformPayment?>(null) }

    confirmPlanSave?.let { action ->
        AdminConfirmActionDialog(
            title = "Confirm Billing Change",
            message = "Changes to plans or subscriptions are logged immutably and never delete existing garage data or auto-charge customers.",
            confirmLabel = "Save Change",
            onDismiss = { confirmPlanSave = null },
            onConfirm = {
                action()
                confirmPlanSave = null
            }
        )
    }

    if (showPlanSheet) {
        val base = editingPlan
        var name by remember(base) { mutableStateOf(base?.planName.orEmpty()) }
        var monthly by remember(base) { mutableStateOf(base?.monthlyPrice?.toString() ?: "0") }
        var yearly by remember(base) { mutableStateOf(base?.yearlyPrice?.toString() ?: "0") }
        var currency by remember(base) { mutableStateOf(base?.currency ?: "INR") }
        var trialDays by remember(base) { mutableStateOf((base?.trialDays ?: 14L).toString()) }
        var branches by remember(base) { mutableStateOf((base?.maxBranches ?: 1L).toString()) }
        var staff by remember(base) { mutableStateOf((base?.maxStaff ?: 5L).toString()) }
        var mechs by remember(base) { mutableStateOf((base?.maxMechanics ?: 5L).toString()) }
        var helpers by remember(base) { mutableStateOf((base?.maxHelpers ?: 5L).toString()) }
        var storage by remember(base) { mutableStateOf((base?.storageLimitMb ?: 1024L).toString()) }
        var featuresText by remember(base) { mutableStateOf(base?.features?.joinToString(", ").orEmpty()) }
        var active by remember(base) { mutableStateOf(base?.active ?: true) }

        ModalBottomSheet(
            onDismissRequest = { showPlanSheet = false; editingPlan = null },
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
                Text(if (base == null) "Create Subscription Plan" else "Edit ${base.planName}", style = MaterialTheme.typography.headlineSmall, color = PrimaryNavy)
                ModernTextField(name, { name = it }, "Plan Name", "e.g., Professional")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(monthly, { monthly = it }, "Monthly Price", "1999", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    ModernTextField(yearly, { yearly = it }, "Yearly Price", "19990", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(currency, { currency = it }, "Currency", "INR", Modifier.weight(1f))
                    ModernTextField(trialDays, { trialDays = it }, "Trial Days", "14", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(branches, { branches = it }, "Max Branches", "1", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    ModernTextField(storage, { storage = it }, "Storage (MB)", "1024", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(staff, { staff = it }, "Max Staff", "5", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    ModernTextField(mechs, { mechs = it }, "Max Mech.", "5", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    ModernTextField(helpers, { helpers = it }, "Max Helper", "5", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                ModernTextField(featuresText, { featuresText = it }, "Features (comma separated)", "RBAC, Analytics, Audit Logs", singleLine = false)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Plan Active", style = MaterialTheme.typography.titleSmall, color = MainText)
                    Switch(checked = active, onCheckedChange = { active = it }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusSuccess))
                }
                PrimaryButton(
                    text = if (base == null) "Create Plan" else "Save Plan Updates",
                    enabled = !isBusy,
                    onClick = {
                        confirmPlanSave = {
                            onSavePlan(
                                base?.id, name,
                                monthly.toDoubleOrNull() ?: 0.0,
                                yearly.toDoubleOrNull() ?: 0.0,
                                currency,
                                trialDays.toLongOrNull() ?: 14L,
                                branches.toLongOrNull() ?: 1L,
                                staff.toLongOrNull() ?: 5L,
                                mechs.toLongOrNull() ?: 5L,
                                helpers.toLongOrNull() ?: 5L,
                                storage.toLongOrNull() ?: 1024L,
                                featuresText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                active
                            )
                            showPlanSheet = false
                            editingPlan = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    assigningSubForGarage?.let { garage ->
        val existingSub = subscriptions.firstOrNull { it.garageId == garage.id }
        var pickedPlan by remember(garage.id) {
            mutableStateOf(plans.firstOrNull { it.id == existingSub?.planId } ?: plans.firstOrNull())
        }
        var cycle by remember(garage.id) { mutableStateOf(existingSub?.parsedCycle ?: BillingCycle.MONTHLY) }
        var subStatus by remember(garage.id) { mutableStateOf(existingSub?.parsedStatus ?: SubscriptionStatus.TRIAL) }
        var durationDays by remember(garage.id) { mutableStateOf(if (cycle == BillingCycle.YEARLY) "365" else "30") }

        ModalBottomSheet(
            onDismissRequest = { assigningSubForGarage = null },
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
                Text("Assign Plan: ${garage.garageName}", style = MaterialTheme.typography.headlineSmall, color = PrimaryNavy)
                Text("Manual authorized plan assignment only — does NOT charge any card.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plans.forEach { p ->
                        SelectablePillChip(p.planName, pickedPlan?.id == p.id, { pickedPlan = p })
                    }
                }
                Text("Billing Cycle", style = MaterialTheme.typography.titleSmall, color = MainText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillingCycle.entries.forEach { c ->
                        SelectablePillChip(c.label, cycle == c, {
                            cycle = c
                            durationDays = if (c == BillingCycle.YEARLY) "365" else "30"
                        })
                    }
                }
                Text("Subscription Status", style = MaterialTheme.typography.titleSmall, color = MainText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionStatus.entries.forEach { st ->
                        SelectablePillChip(st.label, subStatus == st, { subStatus = st })
                    }
                }
                ModernTextField(durationDays, { durationDays = it }, "Duration (days)", "30", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                PrimaryButton(
                    text = "Apply Subscription",
                    enabled = !isBusy && pickedPlan != null,
                    onClick = {
                        val p = pickedPlan ?: return@PrimaryButton
                        confirmPlanSave = {
                            onAssignSubscription(
                                existingSub?.id, garage.id, garage.garageName, garage.ownerId,
                                p.id, p.planName, cycle, subStatus,
                                existingSub?.parsedPaymentStatus ?: PaymentRecordStatus.PENDING,
                                durationDays.toLongOrNull() ?: 30L
                            )
                            assigningSubForGarage = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    selectedPayment?.let { p ->
        ModalBottomSheet(
            onDismissRequest = { selectedPayment = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Payment Record", style = MaterialTheme.typography.headlineSmall, color = PrimaryNavy)
                AdminDetailRow("Payment ID", p.id)
                AdminDetailRow("Garage", p.garageName)
                AdminDetailRow("Owner", p.ownerName.ifBlank { p.ownerId })
                AdminDetailRow("Plan", p.planName)
                AdminDetailRow("Amount", "${p.currency} ${p.amount}")
                AdminDetailRow("Method", p.paymentMethod)
                AdminDetailRow("Ref", p.transactionRef)
                AdminDetailRow("Status", p.parsedStatus.label)
                AdminDetailRow("Date", formatTimestamp(p.createdAt))
                Text(
                    "Payment statuses are written exclusively by verified payment gateway webhooks. Card numbers and CVVs are never stored.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_billing_list"),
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
                eyebrow = "SaaS Monetization",
                title = "Plans, Subscriptions & Payments"
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePillChip("Plans", tab == 0, { tab = 0 }, Modifier.weight(1f))
                SelectablePillChip("Subs", tab == 1, { tab = 1 }, Modifier.weight(1f))
                SelectablePillChip("Payments", tab == 2, { tab = 2 }, Modifier.weight(1f))
            }
        }

        when (tab) {
            0 -> {
                item {
                    PrimaryButton(
                        text = "Create Subscription Plan",
                        leadingIcon = Icons.Outlined.Add,
                        onClick = { editingPlan = null; showPlanSheet = true },
                        modifier = Modifier.fillMaxWidth().testTag("admin_create_plan_button")
                    )
                }
                if (plans.isEmpty()) {
                    item {
                        EmptyState(
                            title = "No Subscription Plans Created",
                            message = "Create configurable plans like Free Trial, Basic, Professional, or Enterprise.",
                            icon = Icons.Outlined.Layers
                        )
                    }
                } else {
                    items(plans, key = { it.id }) { plan ->
                        val subsCount = subscriptions.count { it.planId == plan.id || it.planName == plan.planName }
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = { editingPlan = plan; showPlanSheet = true }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(plan.planName, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                    Text("${plan.currency} ${plan.monthlyPrice.toInt()}/mo • ${plan.yearlyPrice.toInt()}/yr • ${plan.trialDays}d trial", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                }
                                StatusBadge(if (plan.active) "Active" else "Inactive", if (plan.active) BadgeTone.SUCCESS else BadgeTone.NEUTRAL)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Limits: ${plan.maxBranches} branch, ${plan.maxStaff} staff, ${plan.maxMechanics} mech, ${plan.maxHelpers} helper • $subsCount subscribers", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                        }
                    }
                }
            }

            1 -> {
                if (plans.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Text("Create at least one Subscription Plan in the Plans tab before assigning subscriptions to garages.", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        }
                    }
                }
                if (garages.isEmpty()) {
                    item {
                        EmptyState("No Garages Yet", "Registered garages will appear here for subscription management.", icon = Icons.Outlined.Layers)
                    }
                } else {
                    items(garages, key = { it.id }) { garage ->
                        val sub = subscriptions.firstOrNull { it.garageId == garage.id }
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(garage.garageName, style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                    Text(sub?.let { "${it.planName} • ${it.parsedCycle.label} • Exp ${formatTimestamp(it.expiryDate)}" } ?: "No subscription assigned", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                }
                                StatusBadge(
                                    label = sub?.parsedStatus?.label ?: "Unassigned",
                                    tone = when (sub?.parsedStatus) {
                                        SubscriptionStatus.ACTIVE -> BadgeTone.SUCCESS
                                        SubscriptionStatus.TRIAL -> BadgeTone.WARNING
                                        SubscriptionStatus.EXPIRED, SubscriptionStatus.CANCELLED, SubscriptionStatus.SUSPENDED -> BadgeTone.ERROR
                                        else -> BadgeTone.NEUTRAL
                                    }
                                )
                            }
                            if (plans.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                SecondaryButton(
                                    text = if (sub == null) "Assign Plan" else "Change Subscription",
                                    onClick = { assigningSubForGarage = garage },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.Icon(Icons.Outlined.Shield, contentDescription = "Backend verified", tint = ElectricBlue)
                            Text(
                                text = "Read-only ledger: payments are verified strictly via backend payment-gateway webhooks (Stripe/Razorpay). Clients cannot mark payments paid.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MainText
                            )
                        }
                    }
                }
                item {
                    ModernTextField(paymentQuery, { paymentQuery = it }, "Search Payments", "Garage, owner, ref, or plan...", leadingIcon = Icons.Outlined.Search)
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectablePillChip("All", paymentStatusFilter == null, { paymentStatusFilter = null })
                        PaymentRecordStatus.entries.forEach { st ->
                            SelectablePillChip(st.label, paymentStatusFilter == st, { paymentStatusFilter = st })
                        }
                    }
                }
                val filteredPayments = payments.filter { p ->
                    val q = paymentQuery.trim().lowercase()
                    val mQuery = q.isBlank() || p.garageName.lowercase().contains(q) || p.ownerName.lowercase().contains(q) || p.transactionRef.lowercase().contains(q) || p.planName.lowercase().contains(q)
                    val mStatus = paymentStatusFilter == null || p.parsedStatus == paymentStatusFilter
                    mQuery && mStatus
                }
                if (filteredPayments.isNotEmpty()) {
                    item {
                        SecondaryButton(
                            text = "Export Payment CSV",
                            leadingIcon = Icons.Outlined.FileDownload,
                            onClick = {
                                val csv = buildString {
                                    appendLine("PaymentId,Garage,Owner,Plan,Amount,Currency,Method,Ref,Status,Date")
                                    filteredPayments.forEach { p ->
                                        appendLine("${p.id},\"${p.garageName}\",\"${p.ownerName}\",\"${p.planName}\",${p.amount},${p.currency},\"${p.paymentMethod}\",\"${p.transactionRef}\",${p.paymentStatus},\"${formatTimestamp(p.createdAt)}\"")
                                    }
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "GarageFlow Payments Report")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Export Payment Report"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (filteredPayments.isEmpty()) {
                    item {
                        EmptyState("No Payment Records", "Verified gateway transactions will appear here automatically once a payment webhook is configured.", icon = Icons.Outlined.CreditCard)
                    }
                } else {
                    items(filteredPayments, key = { it.id }) { p ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp, onClick = { selectedPayment = p }) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.currency} ${p.amount.toInt()} • ${p.garageName}", style = MaterialTheme.typography.titleMedium, color = PrimaryNavy)
                                    Text("${p.planName} • ${p.transactionRef.ifBlank { "No Ref" }}", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                                }
                                StatusBadge(
                                    label = p.parsedStatus.label,
                                    tone = when (p.parsedStatus) {
                                        PaymentRecordStatus.SUCCEEDED -> BadgeTone.SUCCESS
                                        PaymentRecordStatus.PENDING -> BadgeTone.WARNING
                                        PaymentRecordStatus.FAILED, PaymentRecordStatus.REFUNDED -> BadgeTone.ERROR
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
