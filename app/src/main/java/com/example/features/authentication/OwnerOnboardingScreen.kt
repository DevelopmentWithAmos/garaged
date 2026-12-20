package com.example.features.authentication

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PinDrop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.auth.findActivity
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.AppHeader
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.GradientButton
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.StatusBadge
import com.example.data.models.GarageType
import com.example.data.models.OwnerOnboardingDraft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorBorder
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SurfaceMuted

private val countryCodes = listOf("+91", "+1", "+44", "+971", "+61")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerOnboardingScreen(
    initialName: String,
    email: String,
    emailVerified: Boolean,
    isSubmitting: Boolean,
    serverError: String?,
    onSubmit: (OwnerOnboardingDraft) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(1) }
    var draft by remember {
        mutableStateOf(
            OwnerOnboardingDraft(
                fullName = initialName,
                email = email
            )
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    var backPressedTime by remember { mutableLongStateOf(0L) }

    BackHandler(enabled = step > 1) {
        step -= 1
        validationError = null
    }

    BackHandler(enabled = step == 1) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - backPressedTime < 2000L) {
            context.findActivity()?.finish()
        } else {
            backPressedTime = currentTime
            android.widget.Toast.makeText(context, "Press back again to exit", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun validateStep1(): Boolean {
        val digits = draft.mobileNumber.filter { it.isDigit() }
        return when {
            draft.fullName.trim().length < 2 -> {
                validationError = "Please enter the owner's full name (at least 2 characters)."
                false
            }
            digits.length < 7 || digits.length > 14 -> {
                validationError = "Please enter a valid mobile number."
                false
            }
            !draft.acceptedTerms -> {
                validationError = "Please accept the Terms & Conditions to continue."
                false
            }
            else -> {
                validationError = null
                true
            }
        }
    }

    fun validateStep2(): Boolean {
        val contactDigits = draft.contactNumber.filter { it.isDigit() }
        return when {
            draft.garageName.trim().length < 2 -> {
                validationError = "Please enter your garage name."
                false
            }
            contactDigits.length < 7 || draft.contactNumber.trim().length < 8 || draft.contactNumber.trim().length > 20 -> {
                validationError = "Please enter a valid garage contact number (8–20 characters)."
                false
            }
            draft.address.trim().length < 5 -> {
                validationError = "Please enter the complete street address (at least 5 characters)."
                false
            }
            draft.city.trim().length < 2 -> {
                validationError = "Please enter the city."
                false
            }
            draft.state.trim().length < 2 -> {
                validationError = "Please enter the state."
                false
            }
            draft.pinCode.trim().length < 4 || draft.pinCode.trim().length > 12 -> {
                validationError = "Please enter a valid PIN / postal code."
                false
            }
            else -> {
                validationError = null
                true
            }
        }
    }

    AmbientGlowBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                title = "Garage Onboarding",
                subtitle = "Step $step of 3",
                showBackButton = step > 1,
                onBackClick = {
                    if (step > 1) {
                        step -= 1
                        validationError = null
                    }
                },
                trailingContent = {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("onboarding_sign_out")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Logout,
                            contentDescription = "Sign out",
                            tint = PrimaryNavy
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Stepper Progress Bar
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StepPill(number = 1, label = "Owner", active = step == 1, completed = step > 1)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(2.dp)
                                    .padding(horizontal = 6.dp)
                                    .background(if (step > 1) ElectricBlue else HairlineBorder)
                            )
                            StepPill(number = 2, label = "Garage", active = step == 2, completed = step > 2)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(2.dp)
                                    .padding(horizontal = 6.dp)
                                    .background(if (step > 2) ElectricBlue else HairlineBorder)
                            )
                            StepPill(number = 3, label = "Confirm", active = step == 3, completed = false)
                        }
                    }

                    val shownError = validationError ?: serverError
                    if (!shownError.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(GarageFlowRadius.sm))
                                .background(StatusErrorBg)
                                .border(1.dp, StatusErrorBorder, RoundedCornerShape(GarageFlowRadius.sm))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = shownError,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusError
                            )
                        }
                    }

                    AnimatedContent(targetState = step, label = "onboardingStep") { currentStep ->
                        when (currentStep) {
                            1 -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Owner Details",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = "Register as a Garage Owner. Your request will start as Pending Review.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                ModernTextField(
                                    value = draft.fullName,
                                    onValueChange = { draft = draft.copy(fullName = it) },
                                    label = "Full Name",
                                    placeholder = "e.g. Rajesh Kumar",
                                    leadingIcon = Icons.Outlined.Person,
                                    modifier = Modifier.testTag("onboarding_full_name")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Country Code",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MainText
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    countryCodes.forEach { code ->
                                        val selected = draft.countryCode == code
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(GarageFlowRadius.pill))
                                                .background(if (selected) ElectricBlueSoft else SurfaceMuted)
                                                .border(
                                                    1.dp,
                                                    if (selected) ElectricBlue else HairlineBorder,
                                                    RoundedCornerShape(GarageFlowRadius.pill)
                                                )
                                                .clickable { draft = draft.copy(countryCode = code) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) ElectricBlue else MainText
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                ModernTextField(
                                    value = draft.mobileNumber,
                                    onValueChange = { draft = draft.copy(mobileNumber = it.filter { ch -> ch.isDigit() || ch == ' ' }) },
                                    label = "Mobile Number",
                                    placeholder = "9876543210",
                                    leadingIcon = Icons.Outlined.Phone,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.testTag("onboarding_mobile")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                ModernTextField(
                                    value = draft.email,
                                    onValueChange = {},
                                    enabled = false,
                                    label = "Email Address (from Google)",
                                    placeholder = "owner@garage.com",
                                    leadingIcon = Icons.Outlined.Email,
                                    helperText = if (emailVerified) "Verified by Google Sign-In" else "Pending verification"
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { draft = draft.copy(acceptedTerms = !draft.acceptedTerms) }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Checkbox(
                                        checked = draft.acceptedTerms,
                                        onCheckedChange = { draft = draft.copy(acceptedTerms = it) },
                                        colors = CheckboxDefaults.colors(checkedColor = ElectricBlue),
                                        modifier = Modifier.testTag("onboarding_terms_checkbox")
                                    )
                                    Text(
                                        text = "I agree to GarageFlow Terms & Conditions and privacy guidelines.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MainText
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                GradientButton(
                                    text = "Next: Garage Details",
                                    onClick = {
                                        if (validateStep1()) {
                                            if (draft.contactNumber.isBlank()) {
                                                draft = draft.copy(contactNumber = draft.fullMobileWithCode)
                                            }
                                            step = 2
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_next_step_1")
                                )
                            }

                            2 -> GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Garage Details",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = PrimaryNavy
                                )
                                Text(
                                    text = "Provide your workshop address and primary vehicle categories.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SecondaryText
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                ModernTextField(
                                    value = draft.garageName,
                                    onValueChange = { draft = draft.copy(garageName = it) },
                                    label = "Garage Name",
                                    placeholder = "e.g. Apex Precision Motors",
                                    leadingIcon = Icons.Outlined.Business,
                                    modifier = Modifier.testTag("onboarding_garage_name")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Garage Type",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MainText
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GarageType.entries.forEach { type ->
                                        val selected = draft.garageType == type
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(GarageFlowRadius.pill))
                                                .background(if (selected) ElectricBlueSoft else SurfaceMuted)
                                                .border(
                                                    1.dp,
                                                    if (selected) ElectricBlue else HairlineBorder,
                                                    RoundedCornerShape(GarageFlowRadius.pill)
                                                )
                                                .clickable { draft = draft.copy(garageType = type) }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("garage_type_${type.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = type.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) ElectricBlue else MainText
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                ModernTextField(
                                    value = draft.contactNumber,
                                    onValueChange = { draft = draft.copy(contactNumber = it) },
                                    label = "Garage Contact Number",
                                    placeholder = "+919876543210",
                                    leadingIcon = Icons.Outlined.Phone,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.testTag("onboarding_contact_number")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ModernTextField(
                                    value = draft.address,
                                    onValueChange = { draft = draft.copy(address = it) },
                                    label = "Full Garage Address",
                                    placeholder = "42 Industrial Ring Road, Block B",
                                    leadingIcon = Icons.Outlined.LocationOn,
                                    singleLine = false,
                                    modifier = Modifier.testTag("onboarding_address")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ModernTextField(
                                        value = draft.city,
                                        onValueChange = { draft = draft.copy(city = it) },
                                        label = "City",
                                        placeholder = "Bengaluru",
                                        leadingIcon = Icons.Outlined.LocationCity,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_city")
                                    )
                                    ModernTextField(
                                        value = draft.state,
                                        onValueChange = { draft = draft.copy(state = it) },
                                        label = "State",
                                        placeholder = "Karnataka",
                                        leadingIcon = Icons.Outlined.Map,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("onboarding_state")
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                ModernTextField(
                                    value = draft.pinCode,
                                    onValueChange = { draft = draft.copy(pinCode = it.filter { ch -> ch.isLetterOrDigit() || ch == '-' }) },
                                    label = "PIN / Postal Code",
                                    placeholder = "560001",
                                    leadingIcon = Icons.Outlined.PinDrop,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    modifier = Modifier.testTag("onboarding_pincode")
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SecondaryButton(
                                        text = "Back",
                                        onClick = {
                                            validationError = null
                                            step = 1
                                        },
                                        modifier = Modifier.weight(0.4f)
                                    )
                                    GradientButton(
                                        text = "Review Request",
                                        onClick = { if (validateStep2()) step = 3 },
                                        modifier = Modifier
                                            .weight(0.6f)
                                            .testTag("onboarding_next_step_2")
                                    )
                                }
                            }

                            else -> GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                highlightBlueGlow = true
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Review & Submit",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PrimaryNavy
                                    )
                                    StatusBadge(label = "Starts Pending", tone = BadgeTone.WARNING)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                ReviewSection(
                                    title = "Owner Details",
                                    onEdit = { step = 1 },
                                    rows = listOf(
                                        "Name" to draft.fullName.trim(),
                                        "Mobile" to draft.fullMobileWithCode,
                                        "Email" to draft.email
                                    )
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ReviewSection(
                                    title = "Garage Details",
                                    onEdit = { step = 2 },
                                    rows = listOf(
                                        "Garage Name" to draft.garageName.trim(),
                                        "Type" to draft.garageType.label,
                                        "Contact" to draft.contactNumber.trim(),
                                        "Address" to "${draft.address.trim()}, ${draft.city.trim()}, ${draft.state.trim()} ${draft.pinCode.trim()}"
                                    )
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Submitting creates a unique garage ID in Cloud Firestore with status PENDING. Restricted owner features remain locked until an authorized Admin approves the request.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SecondaryText
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                GradientButton(
                                    text = "Submit Garage Registration",
                                    isLoading = isSubmitting,
                                    onClick = { onSubmit(draft) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_submit_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepPill(
    number: Int,
    label: String,
    active: Boolean,
    completed: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(
                    when {
                        completed -> StatusSuccess
                        active -> ElectricBlue
                        else -> SurfaceMuted
                    }
                )
                .border(
                    1.dp,
                    when {
                        completed -> StatusSuccess
                        active -> ElectricBlue
                        else -> HairlineBorder
                    },
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (active) Color.White else SecondaryText
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active || completed) PrimaryNavy else SecondaryText
        )
    }
}

@Composable
private fun ReviewSection(
    title: String,
    onEdit: () -> Unit,
    rows: List<Pair<String, String>>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GarageFlowRadius.md))
            .background(SurfaceMuted)
            .border(1.dp, HairlineBorder, RoundedCornerShape(GarageFlowRadius.md))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = PrimaryNavy
            )
            TextButton(onClick = onEdit) {
                Text(text = "Edit", color = ElectricBlue)
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        rows.forEach { (k, v) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = k, style = MaterialTheme.typography.bodySmall, color = SecondaryText)
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    text = v,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MainText
                )
            }
        }
    }
}
