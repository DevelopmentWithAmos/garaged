package com.example.features.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCustomer
import com.example.data.models.FirestoreGarageInvoice
import com.example.data.models.FirestoreGarageMember
import com.example.data.models.FirestoreJobCard
import com.example.data.models.FirestoreOwnerNotification
import com.example.data.models.FirestoreSparePart
import com.example.data.models.FirestoreVehicle
import com.example.data.models.UserRole
import com.example.features.rbac.SelectablePillChip
import com.example.features.rbac.formatTimestamp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.SurfaceMuted
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

internal fun formatMoney(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    return formatter.format(amount)
}

@Composable
fun AddCustomerDialog(
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (branchId: String, name: String, phone: String, email: String, address: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var branchId by remember { mutableStateOf(defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Add Customer", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernTextField(name, { name = it; error = null }, "Full Name *", "e.g., Priya Nair", modifier = Modifier.testTag("dialog_customer_name"))
                ModernTextField(
                    phone,
                    { phone = it; error = null },
                    "Phone Number *",
                    "e.g., +91 9876543210",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.testTag("dialog_customer_phone")
                )
                ModernTextField(
                    email,
                    { email = it },
                    "Email (Optional)",
                    "priya@example.com",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                ModernTextField(address, { address = it }, "Address (Optional)", "Street, Area, City")
                ModernTextField(notes, { notes = it }, "Notes (Optional)", "Preferred time, fleet info")
                if (branches.size > 1) {
                    BranchSelectorChips(branches = branches, selectedBranchId = branchId, onSelect = { branchId = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Save",
                isLoading = isBusy,
                onClick = {
                    if (name.isBlank() || phone.isBlank()) {
                        error = "Customer name and phone number are required."
                    } else {
                        onSave(branchId, name.trim(), phone.trim(), email.trim(), address.trim(), notes.trim())
                    }
                },
                modifier = Modifier.testTag("dialog_customer_save")
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddVehicleDialog(
    customers: List<FirestoreCustomer>,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        branchId: String,
        customerId: String,
        customerName: String,
        regNumber: String,
        makeModel: String,
        vehicleType: String,
        fuelType: String,
        year: String,
        odometer: Long
    ) -> Unit
) {
    var selectedCustomerId by remember { mutableStateOf(customers.firstOrNull()?.id.orEmpty()) }
    var regNumber by remember { mutableStateOf("") }
    var makeModel by remember { mutableStateOf("") }
    var vehicleType by remember { mutableStateOf("CAR") }
    var fuelType by remember { mutableStateOf("Petrol") }
    var year by remember { mutableStateOf("") }
    var odometer by remember { mutableStateOf("") }
    var branchId by remember { mutableStateOf(defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Add Vehicle", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (customers.isEmpty()) {
                    Text(
                        "Add a customer first before registering a vehicle.",
                        color = StatusError,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Text("Select Customer *", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        customers.take(8).forEach { c ->
                            SelectablePillChip(
                                label = c.fullName.ifBlank { c.phone },
                                selected = selectedCustomerId == c.id,
                                onClick = { selectedCustomerId = c.id }
                            )
                        }
                    }
                }
                ModernTextField(regNumber, { regNumber = it.uppercase(); error = null }, "Registration Number *", "e.g., MH12AB1234", modifier = Modifier.testTag("dialog_vehicle_reg"))
                ModernTextField(makeModel, { makeModel = it; error = null }, "Make & Model *", "e.g., Hyundai Creta SX", modifier = Modifier.testTag("dialog_vehicle_model"))
                Text("Vehicle Type", style = MaterialTheme.typography.titleSmall, color = MainText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CAR", "BIKE", "EV", "OTHER").forEach { type ->
                        SelectablePillChip(label = type, selected = vehicleType == type, onClick = { vehicleType = type })
                    }
                }
                Text("Fuel Type", style = MaterialTheme.typography.titleSmall, color = MainText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Petrol", "Diesel", "CNG", "EV", "Hybrid").forEach { fuel ->
                        SelectablePillChip(label = fuel, selected = fuelType == fuel, onClick = { fuelType = fuel })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(
                        year,
                        { year = it.filter(Char::isDigit).take(4) },
                        "Year",
                        "2023",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    ModernTextField(
                        odometer,
                        { odometer = it.filter(Char::isDigit) },
                        "Odometer (km)",
                        "18500",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (branches.size > 1) {
                    BranchSelectorChips(branches = branches, selectedBranchId = branchId, onSelect = { branchId = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Register",
                isLoading = isBusy,
                enabled = customers.isNotEmpty(),
                onClick = {
                    val cust = customers.firstOrNull { it.id == selectedCustomerId }
                    if (cust == null || regNumber.isBlank() || makeModel.isBlank()) {
                        error = "Customer, registration number, and make/model are required."
                    } else {
                        onSave(
                            branchId,
                            cust.id,
                            cust.fullName,
                            regNumber.trim().uppercase(),
                            makeModel.trim(),
                            vehicleType,
                            fuelType,
                            year.trim(),
                            odometer.toLongOrNull() ?: 0L
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_vehicle_save")
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateJobCardDialog(
    vehicles: List<FirestoreVehicle>,
    customers: List<FirestoreCustomer>,
    members: List<FirestoreGarageMember>,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        branchId: String,
        vehicleId: String,
        vehicleReg: String,
        customerId: String,
        customerName: String,
        mechanicId: String,
        mechanicName: String,
        complaint: String,
        labourAmount: Double,
        partsAmount: Double,
        dueDateMs: Long
    ) -> Unit
) {
    val mechanics = remember(members) { members.filter { it.active && it.parsedRole == UserRole.MECHANIC } }
    var selectedVehicleId by remember { mutableStateOf(vehicles.firstOrNull()?.id.orEmpty()) }
    var manualVehicleReg by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableStateOf(customers.firstOrNull()?.id.orEmpty()) }
    var selectedMechanicId by remember { mutableStateOf(mechanics.firstOrNull()?.uid.orEmpty()) }
    var complaint by remember { mutableStateOf("") }
    var labourText by remember { mutableStateOf("") }
    var partsText by remember { mutableStateOf("") }
    var dueInDays by remember { mutableStateOf("2") }
    var branchId by remember { mutableStateOf(defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("New Job Card", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (vehicles.isNotEmpty()) {
                    Text("Select Vehicle", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        vehicles.take(8).forEach { v ->
                            SelectablePillChip(
                                label = "${v.regNumber} • ${v.makeModel}",
                                selected = selectedVehicleId == v.id,
                                onClick = {
                                    selectedVehicleId = v.id
                                    if (v.customerId.isNotBlank()) selectedCustomerId = v.customerId
                                    manualVehicleReg = ""
                                }
                            )
                        }
                    }
                } else {
                    ModernTextField(manualVehicleReg, { manualVehicleReg = it.uppercase() }, "Vehicle Reg Number *", "e.g., MH12AB1234")
                }

                if (customers.isNotEmpty() && selectedVehicleId.isBlank()) {
                    Text("Customer", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        customers.take(6).forEach { c ->
                            SelectablePillChip(c.fullName, selectedCustomerId == c.id, { selectedCustomerId = c.id })
                        }
                    }
                }

                if (mechanics.isNotEmpty()) {
                    Text("Assign Mechanic (Optional)", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectablePillChip("Unassigned", selectedMechanicId.isBlank(), { selectedMechanicId = "" })
                        mechanics.forEach { m ->
                            val id = m.uid.ifBlank { m.id }
                            SelectablePillChip(m.fullName.ifBlank { m.email }, selectedMechanicId == id, { selectedMechanicId = id })
                        }
                    }
                }

                ModernTextField(
                    complaint,
                    { complaint = it; error = null },
                    "Complaint / Service Request *",
                    "e.g., Brake noise & periodic oil service",
                    singleLine = false,
                    modifier = Modifier.testTag("dialog_job_complaint")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(
                        labourText,
                        { labourText = it },
                        "Est. Labour",
                        "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    ModernTextField(
                        partsText,
                        { partsText = it },
                        "Est. Parts",
                        "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                ModernTextField(
                    dueInDays,
                    { dueInDays = it.filter(Char::isDigit).take(3) },
                    "Target Delivery (days from now)",
                    "2",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (branches.size > 1) {
                    BranchSelectorChips(branches = branches, selectedBranchId = branchId, onSelect = { branchId = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Open Job Card",
                isLoading = isBusy,
                onClick = {
                    val vehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
                    val reg = vehicle?.regNumber ?: manualVehicleReg.trim().uppercase()
                    val cust = customers.firstOrNull { it.id == (vehicle?.customerId ?: selectedCustomerId) }
                    val mech = mechanics.firstOrNull { (it.uid.ifBlank { it.id }) == selectedMechanicId }
                    if (reg.isBlank() || complaint.isBlank()) {
                        error = "Vehicle registration and complaint are required."
                    } else {
                        val days = dueInDays.toLongOrNull() ?: 0L
                        val dueMs = if (days > 0L) System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days) else 0L
                        onSave(
                            branchId,
                            vehicle?.id.orEmpty(),
                            reg,
                            cust?.id ?: vehicle?.customerId.orEmpty(),
                            cust?.fullName ?: vehicle?.customerName.orEmpty(),
                            mech?.uid?.ifBlank { mech.id }.orEmpty(),
                            mech?.fullName.orEmpty(),
                            complaint.trim(),
                            labourText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            partsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            dueMs
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_job_save")
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateInvoiceDialog(
    jobCards: List<FirestoreJobCard>,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    gstEnabled: Boolean,
    gstRatePercent: Double,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        branchId: String,
        jobCardId: String,
        customerId: String,
        customerName: String,
        vehicleReg: String,
        labour: Double,
        parts: Double,
        discount: Double,
        tax: Double,
        collected: Double
    ) -> Unit
) {
    var selectedJobId by remember { mutableStateOf(jobCards.firstOrNull()?.id.orEmpty()) }
    val selectedJob = remember(jobCards, selectedJobId) { jobCards.firstOrNull { it.id == selectedJobId } }
    var vehicleReg by remember(selectedJobId) { mutableStateOf(selectedJob?.vehicleReg.orEmpty()) }
    var customerName by remember(selectedJobId) { mutableStateOf(selectedJob?.customerName.orEmpty()) }
    var labourText by remember(selectedJobId) { mutableStateOf(selectedJob?.labourAmount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var partsText by remember(selectedJobId) { mutableStateOf(selectedJob?.partsAmount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var discountText by remember { mutableStateOf("0") }
    var collectedText by remember { mutableStateOf("0") }
    var branchId by remember { mutableStateOf(defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var error by remember { mutableStateOf<String?>(null) }

    val labour = labourText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parts = partsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discount = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val subTotal = (labour + parts - discount).coerceAtLeast(0.0)
    val tax = if (gstEnabled) subTotal * (gstRatePercent / 100.0) else 0.0
    val grandTotal = subTotal + tax

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Create Invoice", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (jobCards.isNotEmpty()) {
                    Text("Link Job Card (Optional)", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SelectablePillChip("Manual", selectedJobId.isBlank(), { selectedJobId = "" })
                        jobCards.take(6).forEach { j ->
                            SelectablePillChip(j.vehicleReg, selectedJobId == j.id, { selectedJobId = j.id })
                        }
                    }
                }
                ModernTextField(vehicleReg, { vehicleReg = it.uppercase(); error = null }, "Vehicle Reg *", "MH12AB1234")
                ModernTextField(customerName, { customerName = it }, "Customer Name", "Walk-in / Customer")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(labourText, { labourText = it }, "Labour", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    ModernTextField(partsText, { partsText = it }, "Parts", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(discountText, { discountText = it }, "Discount", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    ModernTextField(collectedText, { collectedText = it }, "Collected Now", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(GarageFlowRadius.sm))
                        .background(SurfaceMuted)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tax (${if (gstEnabled) "${gstRatePercent}% GST" else "Off"})", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                        Text(formatMoney(tax), style = MaterialTheme.typography.bodySmall, color = MainText)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Grand Total", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                        Text(formatMoney(grandTotal), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PrimaryNavy)
                    }
                }
                if (branches.size > 1) {
                    BranchSelectorChips(branches = branches, selectedBranchId = branchId, onSelect = { branchId = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Create Invoice",
                isLoading = isBusy,
                onClick = {
                    val collected = collectedText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    when {
                        vehicleReg.isBlank() -> error = "Vehicle registration is required."
                        grandTotal <= 0.0 -> error = "Invoice grand total must be greater than zero."
                        collected > grandTotal -> error = "Collected amount cannot exceed grand total."
                        else -> onSave(
                            branchId,
                            selectedJob?.id.orEmpty(),
                            selectedJob?.customerId.orEmpty(),
                            customerName.trim(),
                            vehicleReg.trim().uppercase(),
                            labour,
                            parts,
                            discount,
                            tax,
                            collected
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_invoice_save")
            )
        }
    )
}

@Composable
fun RecordPaymentDialog(
    invoice: FirestoreGarageInvoice,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (amount: Double) -> Unit
) {
    val maxDue = invoice.pendingBalance
    var amountText by remember { mutableStateOf(if (maxDue > 0) String.format(Locale.US, "%.2f", maxDue) else "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Record Payment", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${invoice.vehicleReg} • Pending: ${formatMoney(maxDue)}", style = MaterialTheme.typography.bodyMedium, color = SecondaryText)
                ModernTextField(
                    amountText,
                    { amountText = it; error = null },
                    "Payment Amount *",
                    "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("dialog_payment_amount")
                )
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Record",
                isLoading = isBusy,
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        amt <= 0.0 -> error = "Enter an amount greater than zero."
                        amt > maxDue + 0.01 -> error = "Amount cannot exceed pending balance (${formatMoney(maxDue)})."
                        else -> onSave(amt.coerceAtMost(maxDue))
                    }
                },
                modifier = Modifier.testTag("dialog_payment_save")
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordExpenseDialog(
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (branchId: String, category: String, description: String, amount: Double) -> Unit
) {
    var category by remember { mutableStateOf("Spare Parts") }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var branchId by remember { mutableStateOf(defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text("Record Expense", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Category", style = MaterialTheme.typography.titleSmall, color = MainText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Spare Parts", "Rent", "Salaries", "Utilities", "Tools", "Other").forEach { cat ->
                        SelectablePillChip(cat, category == cat, { category = cat })
                    }
                }
                ModernTextField(description, { description = it; error = null }, "Description *", "e.g., Synthetic oil drum restock", modifier = Modifier.testTag("dialog_expense_desc"))
                ModernTextField(
                    amountText,
                    { amountText = it; error = null },
                    "Amount *",
                    "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.testTag("dialog_expense_amount")
                )
                if (branches.size > 1) {
                    BranchSelectorChips(branches = branches, selectedBranchId = branchId, onSelect = { branchId = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Save Expense",
                isLoading = isBusy,
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (description.isBlank() || amt <= 0.0) {
                        error = "Description and positive amount are required."
                    } else {
                        onSave(branchId, category, description.trim(), amt)
                    }
                },
                modifier = Modifier.testTag("dialog_expense_save")
            )
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditPartDialog(
    existing: FirestoreSparePart?,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        branchId: String,
        existingId: String?,
        partName: String,
        sku: String,
        category: String,
        quantity: Long,
        minStock: Long,
        unitCost: Double,
        sellingPrice: Double
    ) -> Unit
) {
    var partName by remember { mutableStateOf(existing?.partName.orEmpty()) }
    var sku by remember { mutableStateOf(existing?.sku.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "Filters") }
    var qtyText by remember { mutableStateOf(existing?.quantity?.toString() ?: "0") }
    var minStockText by remember { mutableStateOf(existing?.minStockThreshold?.toString() ?: "5") }
    var unitCostText by remember { mutableStateOf(existing?.unitCost?.toString() ?: "0") }
    var sellingText by remember { mutableStateOf(existing?.sellingPrice?.toString() ?: "0") }
    var branchId by remember { mutableStateOf(existing?.branchId?.ifBlank { defaultBranchId } ?: defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = { Text(if (existing == null) "Add Spare Part" else "Edit Spare Part", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModernTextField(partName, { partName = it; error = null }, "Part Name *", "e.g., Oil Filter Bosch", modifier = Modifier.testTag("dialog_part_name"))
                ModernTextField(sku, { sku = it.uppercase() }, "SKU / Part Code", "OF-4021")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Filters", "Brakes", "Oils", "Electrical", "Suspension", "General").forEach { cat ->
                        SelectablePillChip(cat, category == cat, { category = cat })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(qtyText, { qtyText = it.filter(Char::isDigit) }, "Quantity", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    ModernTextField(minStockText, { minStockText = it.filter(Char::isDigit) }, "Low Alert At", "5", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModernTextField(unitCostText, { unitCostText = it }, "Unit Cost", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    ModernTextField(sellingText, { sellingText = it }, "Sell Price", "0", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                if (branches.size > 1) {
                    BranchSelectorChips(branches = branches, selectedBranchId = branchId, onSelect = { branchId = it })
                }
                error?.let { Text(it, color = StatusError, style = MaterialTheme.typography.bodySmall) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = "Save Part",
                isLoading = isBusy,
                onClick = {
                    if (partName.isBlank()) {
                        error = "Part name is required."
                    } else {
                        onSave(
                            branchId,
                            existing?.id,
                            partName.trim(),
                            sku.trim(),
                            category,
                            qtyText.toLongOrNull() ?: 0L,
                            minStockText.toLongOrNull() ?: 5L,
                            unitCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            sellingText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        )
                    }
                },
                modifier = Modifier.testTag("dialog_part_save")
            )
        }
    )
}

@Composable
fun OwnerNotificationsDialog(
    notifications: List<FirestoreOwnerNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications ($unreadCount)", color = PrimaryNavy, style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_owner_notifications")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close notifications", tint = SecondaryText)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (unreadCount > 0) {
                    SecondaryButton(
                        text = "Mark All as Read",
                        leadingIcon = Icons.Outlined.DoneAll,
                        onClick = onMarkAllRead,
                        modifier = Modifier.fillMaxWidth().testTag("mark_all_notifications_read")
                    )
                }
                if (notifications.isEmpty()) {
                    EmptyState(
                        title = "You're All Caught Up",
                        message = "Job updates, low-stock warnings, payments, and team alerts will appear here in real time.",
                        icon = Icons.Outlined.Notifications
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(GarageFlowRadius.sm),
                                color = if (item.read) SurfaceMuted else ElectricBlueSoft.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.75.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.sm))
                                    .clickable { if (!item.read) onMarkRead(item.id) }
                                    .heightIn(min = 56.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 5.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (item.read) Color.Transparent else ElectricBlue)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = PrimaryNavy, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width(6.dp))
                                            StatusBadge(
                                                label = if (item.read) "Read" else "New",
                                                tone = if (item.read) BadgeTone.NEUTRAL else BadgeTone.INFO,
                                                showDot = false
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(item.message, style = MaterialTheme.typography.bodySmall, color = MainText)
                                        Spacer(Modifier.height(4.dp))
                                        Text(formatTimestamp(item.createdAt), style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BranchSelectorChips(
    branches: List<FirestoreBranch>,
    selectedBranchId: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Branch", style = MaterialTheme.typography.titleSmall, color = MainText)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            branches.forEach { b ->
                SelectablePillChip(label = b.name, selected = selectedBranchId == b.id, onClick = { onSelect(b.id) })
            }
        }
    }
}
