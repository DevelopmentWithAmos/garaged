package com.example.features.customers

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.data.models.CustomerAnalyticsCalculator
import com.example.data.models.FirestoreBranch
import com.example.data.models.FirestoreCustomer
import com.example.data.models.PhoneNormalizer
import com.example.data.models.PreferredContactMethod
import com.example.data.models.VoiceCustomerParser
import com.example.features.rbac.SelectablePillChip
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.SurfaceMuted
import java.util.concurrent.TimeUnit

data class CustomerSaveRequest(
    val branchId: String,
    val fullName: String,
    val phone: String,
    val alternateMobile: String,
    val email: String,
    val address: String,
    val city: String,
    val state: String,
    val pinCode: String,
    val preferredContactMethod: String,
    val whatsappConsent: Boolean,
    val smsConsent: Boolean,
    val marketingConsent: Boolean,
    val notes: String,
    val customLabels: List<String>,
    val nextServiceDueMs: Long,
    val optionalVehicleReg: String = "",
    val optionalVehicleModel: String = ""
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerRegistrationDialog(
    existing: FirestoreCustomer?,
    allCustomers: List<FirestoreCustomer>,
    branches: List<FirestoreBranch>,
    defaultBranchId: String,
    canManageCustomLabels: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenExisting: (FirestoreCustomer) -> Unit,
    onLinkVehicleToExisting: (FirestoreCustomer) -> Unit,
    onSave: (CustomerSaveRequest) -> Unit
) {
    val isEdit = existing != null
    var fastMode by remember { mutableStateOf(false) }
    var allowInternational by remember { mutableStateOf(true) }

    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var altPhone by remember { mutableStateOf(existing?.alternateMobile.orEmpty()) }
    var email by remember { mutableStateOf(existing?.email.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var city by remember { mutableStateOf(existing?.city.orEmpty()) }
    var state by remember { mutableStateOf(existing?.state.orEmpty()) }
    var pinCode by remember { mutableStateOf(existing?.pinCode.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var preferredContact by remember { mutableStateOf(PreferredContactMethod.safeParse(existing?.preferredContactMethod)) }
    var whatsappConsent by remember { mutableStateOf(existing?.whatsappConsent ?: false) }
    var smsConsent by remember { mutableStateOf(existing?.smsConsent ?: false) }
    var marketingConsent by remember { mutableStateOf(existing?.marketingConsent ?: false) }
    var labelsText by remember { mutableStateOf(existing?.customLabels?.joinToString(", ").orEmpty()) }
    var serviceDueDays by remember { mutableStateOf("") }
    var branchId by remember { mutableStateOf(existing?.branchId?.ifBlank { defaultBranchId } ?: defaultBranchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
    var optionalVehicleReg by remember { mutableStateOf("") }
    var optionalVehicleModel by remember { mutableStateOf("") }

    var voiceTranscript by remember { mutableStateOf<String?>(null) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var duplicateOverrideConfirmed by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Real-time normalized duplicate detection (never auto-merges)
    val duplicateMatches = remember(allCustomers, phone, existing?.id) {
        if (phone.filter(Char::isDigit).length >= 7) {
            CustomerAnalyticsCalculator.findDuplicateMatches(allCustomers, phone, existing?.id)
        } else emptyList()
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (spoken.isNotBlank()) {
                val draft = VoiceCustomerParser.parse(spoken)
                voiceTranscript = spoken
                voiceError = null
                if (draft.fullName.isNotBlank()) fullName = draft.fullName
                if (draft.mobile.isNotBlank()) phone = draft.mobile
                if (draft.email.isNotBlank()) email = draft.email
                if (draft.vehicleReg.isNotBlank()) optionalVehicleReg = draft.vehicleReg
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                text = if (isEdit) "Edit Customer Profile" else "Smart Customer Registration",
                color = PrimaryNavy,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isEdit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectablePillChip("Full Form", !fastMode, { fastMode = false }, Modifier.weight(1f))
                        SelectablePillChip("Fast Mode", fastMode, { fastMode = true }, Modifier.weight(1f))
                    }
                    SecondaryButton(
                        text = "Voice Entry (Review First)",
                        leadingIcon = Icons.Outlined.Mic,
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: My customer name is Rahul Kumar and mobile number is...")
                            }
                            runCatching { voiceLauncher.launch(intent) }.onFailure {
                                voiceError = "Speech recognition is not available on this device. Please type details manually."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("customer_voice_entry_button")
                    )
                }

                voiceTranscript?.let { spoken ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(SurfaceMuted)
                            .padding(10.dp)
                    ) {
                        Text("Voice transcript (verify fields before saving):", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = PrimaryNavy)
                        Text("\"$spoken\"", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    }
                }
                voiceError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }

                ModernTextField(
                    value = fullName,
                    onValueChange = { fullName = it; validationError = null },
                    label = "Full Name *",
                    placeholder = "e.g., Rahul Kumar",
                    modifier = Modifier.testTag("reg_customer_name")
                )

                ModernTextField(
                    value = phone,
                    onValueChange = { phone = it; validationError = null; duplicateOverrideConfirmed = false },
                    label = "Mobile Number *",
                    placeholder = "e.g., 9876543210 or +919876543210",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.testTag("reg_customer_phone")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow International Numbers", style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                    Switch(
                        checked = allowInternational,
                        onCheckedChange = { allowInternational = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue)
                    )
                }

                // Duplicate detection panel — never auto-merges
                if (duplicateMatches.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(GarageFlowRadius.sm))
                            .background(StatusWarningBg)
                            .border(0.75.dp, StatusWarning, RoundedCornerShape(GarageFlowRadius.sm))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = StatusWarning)
                            Text(
                                text = "${duplicateMatches.size} Matching Customer(s) Found",
                                style = MaterialTheme.typography.titleSmall,
                                color = PrimaryNavy
                            )
                        }
                        Text(
                            text = "Records are never auto-merged. Open an existing customer or link a new vehicle instead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MainText
                        )
                        duplicateMatches.forEach { match ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CardSurface)
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("${match.fullName} • ${match.effectiveCustomerId}", style = MaterialTheme.typography.labelLarge, color = PrimaryNavy)
                                Text(match.phone + if (match.email.isNotBlank()) " • ${match.email}" else "", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onOpenExisting(match) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Open Profile", color = ElectricBlue)
                                    }
                                    TextButton(onClick = { onLinkVehicleToExisting(match) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Link Vehicle", color = PrimaryNavy)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Create separate record anyway", style = MaterialTheme.typography.labelSmall, color = MainText, modifier = Modifier.weight(1f))
                            Switch(
                                checked = duplicateOverrideConfirmed,
                                onCheckedChange = { duplicateOverrideConfirmed = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = StatusWarning)
                            )
                        }
                    }
                }

                if (fastMode && !isEdit) {
                    HorizontalDivider(color = HairlineBorder)
                    Text("Optional Vehicle (Quick Check-in)", style = MaterialTheme.typography.titleSmall, color = PrimaryNavy)
                    ModernTextField(optionalVehicleReg, { optionalVehicleReg = it.uppercase() }, "Registration Number", "MH12AB1234")
                    ModernTextField(optionalVehicleModel, { optionalVehicleModel = it }, "Make & Model", "Hyundai i20")
                } else {
                    ModernTextField(altPhone, { altPhone = it }, "Alternate Mobile (Optional)", "+91 9876543211", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                    ModernTextField(email, { email = it; validationError = null }, "Email Address (Optional)", "rahul@example.com", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                    ModernTextField(address, { address = it }, "Address (Optional)", "Street / Area")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModernTextField(city, { city = it }, "City", "Pune", modifier = Modifier.weight(1f))
                        ModernTextField(state, { state = it }, "State", "Maharashtra", modifier = Modifier.weight(1f))
                    }
                    ModernTextField(pinCode, { pinCode = it.filter(Char::isDigit).take(10) }, "PIN Code", "411001", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    ModernTextField(notes, { notes = it }, "Customer Notes (Optional)", "Preferred time, instructions", singleLine = false)

                    if (canManageCustomLabels) {
                        ModernTextField(labelsText, { labelsText = it }, "Custom Labels (comma-separated)", "Fleet, Corporate")
                    }
                    ModernTextField(
                        serviceDueDays,
                        { serviceDueDays = it.filter(Char::isDigit).take(3) },
                        "Next Service Reminder (days from now)",
                        "90",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    Text("Preferred Contact Method", style = MaterialTheme.typography.titleSmall, color = MainText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreferredContactMethod.entries.forEach { method ->
                            SelectablePillChip(method.label, preferredContact == method, { preferredContact = method })
                        }
                    }

                    HorizontalDivider(color = HairlineBorder)
                    Text("Communication Consents (Configured Separately)", style = MaterialTheme.typography.titleSmall, color = MainText)
                    ConsentRow("WhatsApp updates consent", whatsappConsent) { whatsappConsent = it }
                    ConsentRow("SMS updates consent", smsConsent) { smsConsent = it }
                    ConsentRow("Marketing messages consent", marketingConsent) { marketingConsent = it }

                    if (branches.size > 1) {
                        Text("Branch", style = MaterialTheme.typography.titleSmall, color = MainText)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            branches.forEach { b ->
                                SelectablePillChip(b.name, branchId == b.id, { branchId = b.id })
                            }
                        }
                    }
                }

                validationError?.let {
                    Spacer(Modifier.height(2.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = StatusError)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
        confirmButton = {
            PrimaryButton(
                text = if (isEdit) "Save Changes" else "Save Customer",
                isLoading = isBusy,
                onClick = {
                    val trimmedName = fullName.trim()
                    val trimmedPhone = phone.trim()
                    when {
                        trimmedName.length < 2 -> validationError = "Full name is required (at least 2 characters)."
                        !PhoneNormalizer.isValid(trimmedPhone, allowInternational) ->
                            validationError = if (allowInternational) "Enter a valid Indian or international mobile number."
                            else "Enter a valid 10-digit Indian mobile number."
                        !PhoneNormalizer.isValidEmail(email) -> validationError = "Enter a valid email address."
                        duplicateMatches.isNotEmpty() && !duplicateOverrideConfirmed ->
                            validationError = "Duplicate mobile detected. Open the existing record or confirm creating a separate record."
                        else -> {
                            val days = serviceDueDays.toLongOrNull() ?: 0L
                            val dueMs = when {
                                days > 0L -> System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days)
                                existing != null -> existing.nextServiceDueMs
                                else -> 0L
                            }
                            onSave(
                                CustomerSaveRequest(
                                    branchId = branchId,
                                    fullName = trimmedName,
                                    phone = trimmedPhone,
                                    alternateMobile = altPhone.trim(),
                                    email = email.trim(),
                                    address = address.trim(),
                                    city = city.trim(),
                                    state = state.trim(),
                                    pinCode = pinCode.trim(),
                                    preferredContactMethod = preferredContact.name,
                                    whatsappConsent = whatsappConsent,
                                    smsConsent = smsConsent,
                                    marketingConsent = marketingConsent,
                                    notes = notes.trim(),
                                    customLabels = labelsText.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                    nextServiceDueMs = dueMs,
                                    optionalVehicleReg = optionalVehicleReg.trim().uppercase(),
                                    optionalVehicleModel = optionalVehicleModel.trim()
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("reg_customer_save_button")
            )
        }
    )
}

@Composable
private fun ConsentRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MainText, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricBlue)
        )
    }
}
