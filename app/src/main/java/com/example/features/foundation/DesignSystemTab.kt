package com.example.features.foundation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.constants.AppConstants
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.EmptyState
import com.example.core.widgets.ErrorState
import com.example.core.widgets.GarageFlowLogo
import com.example.core.widgets.GarageFlowLogoVariant
import com.example.core.widgets.GlassCard
import com.example.core.widgets.GradientButton
import com.example.core.widgets.LoadingIndicator
import com.example.core.widgets.ModernTextField
import com.example.core.widgets.PrimaryButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignSystemTab(
    uiState: FoundationUiState,
    onToggleGlassEffects: (Boolean) -> Unit,
    onDemoEmailChange: (String) -> Unit,
    onDemoWorkshopCodeChange: (String) -> Unit,
    onShowFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = GarageFlowSpacing.screenHorizontal,
            end = GarageFlowSpacing.screenHorizontal,
            top = GarageFlowSpacing.md,
            bottom = GarageFlowSpacing.bottomNavClearance
        ),
        verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.lg)
    ) {
        // Glassmorphism performance toggle
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                highlightBlueGlow = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.section_glass_mode),
                            style = MaterialTheme.typography.titleMedium,
                            color = MainText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (uiState.glassEffectsEnabled) {
                                "Translucent frosted surfaces & subtle ambient blue glow active."
                            } else {
                                "Low-overhead crisp solid white fallback active."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Switch(
                        checked = uiState.glassEffectsEnabled,
                        onCheckedChange = onToggleGlassEffects,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = ElectricBlue,
                            uncheckedThumbColor = PrimaryNavy,
                            uncheckedTrackColor = HairlineBorder
                        ),
                        modifier = Modifier.testTag("glass_effects_switch")
                    )
                }
            }
        }

        // Brand Logo Variants
        item {
            SectionHeader(
                eyebrow = "Identity",
                title = "GarageFlowLogo",
                subtitle = "Scalable vector monogram paired with Plus Jakarta Sans wordmark."
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GarageFlowLogo(
                        variant = GarageFlowLogoVariant.HORIZONTAL,
                        markSize = 42.dp,
                        showTagline = true
                    )
                    GarageFlowLogo(
                        variant = GarageFlowLogoVariant.MARK_ONLY,
                        markSize = 42.dp
                    )
                }
            }
        }

        // Color Palette Swatches
        item {
            SectionHeader(
                eyebrow = "Design Tokens",
                title = stringResource(R.string.section_colors),
                subtitle = "Consistent white SaaS palette across Android and iOS."
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppConstants.colorSwatches.forEach { (name, hex, colorLong) ->
                        Column(
                            modifier = Modifier.padding(end = 4.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 88.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(GarageFlowRadius.xs))
                                    .background(Color(colorLong))
                                    .border(
                                        width = 1.dp,
                                        color = HairlineBorder,
                                        shape = RoundedCornerShape(GarageFlowRadius.xs)
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MainText
                            )
                            Text(
                                text = hex,
                                style = MaterialTheme.typography.labelSmall,
                                color = SecondaryText
                            )
                        }
                    }
                }
            }
        }

        // Typography Scale
        item {
            SectionHeader(
                eyebrow = "Bundled Fonts",
                title = stringResource(R.string.section_typography),
                subtitle = "Plus Jakarta Sans display, Inter body, JetBrains Mono code."
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Display Medium 28sp",
                        style = MaterialTheme.typography.displayMedium,
                        color = PrimaryNavy
                    )
                    Text(
                        text = "Headline Medium 20sp — Service Overview",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MainText
                    )
                    Text(
                        text = "Body Large 15sp — Clean, legible operational copy designed for busy service bays and executive dashboards.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MainText
                    )
                    Text(
                        text = "VIN: GF-2026-IND-9482 • /role/mechanic",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                }
            }
        }

        // Buttons Showcase
        item {
            SectionHeader(
                eyebrow = "Interactions",
                title = stringResource(R.string.section_buttons)
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GradientButton(
                        text = stringResource(R.string.action_gradient),
                        leadingIcon = Icons.Outlined.AutoAwesome,
                        onClick = { onShowFeedback("GradientButton tapped") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("demo_gradient_button")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryButton(
                            text = stringResource(R.string.action_primary),
                            onClick = { onShowFeedback("PrimaryButton tapped") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("demo_primary_button")
                        )
                        SecondaryButton(
                            text = stringResource(R.string.action_secondary),
                            onClick = { onShowFeedback("SecondaryButton tapped") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("demo_secondary_button")
                        )
                    }
                }
            }
        }

        // Modern Text Fields Showcase
        item {
            SectionHeader(
                eyebrow = "Forms",
                title = stringResource(R.string.section_inputs),
                subtitle = "Clean white readable fields with electric blue focus borders."
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ModernTextField(
                        value = uiState.demoEmail,
                        onValueChange = onDemoEmailChange,
                        label = "Work Email",
                        placeholder = "owner@yourgarage.com",
                        leadingIcon = Icons.Outlined.Email,
                        helperText = "Try typing an invalid email to preview validation state.",
                        errorText = uiState.demoEmailError,
                        modifier = Modifier.testTag("demo_email_field")
                    )
                    ModernTextField(
                        value = uiState.demoWorkshopCode,
                        onValueChange = onDemoWorkshopCodeChange,
                        label = "Workshop Bay Code",
                        placeholder = "GF-BAY-01",
                        leadingIcon = Icons.Outlined.Tag,
                        modifier = Modifier.testTag("demo_bay_code_field")
                    )
                }
            }
        }

        // Status Badges Showcase
        item {
            SectionHeader(
                eyebrow = "Semantics",
                title = stringResource(R.string.section_badges)
            )
            Spacer(modifier = Modifier.height(10.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(label = "Completed", tone = BadgeTone.SUCCESS)
                    StatusBadge(label = "Pending", tone = BadgeTone.WARNING)
                    StatusBadge(label = "Blocked", tone = BadgeTone.ERROR)
                    StatusBadge(label = "In Progress", tone = BadgeTone.INFO)
                    StatusBadge(label = "Draft", tone = BadgeTone.NEUTRAL)
                }
            }
        }

        // Loading / Empty / Error States
        item {
            SectionHeader(
                eyebrow = "System Feedback",
                title = stringResource(R.string.section_feedback)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    LoadingIndicator(label = "Syncing foundation tokens...")
                }
                EmptyState(
                    title = stringResource(R.string.empty_jobs_title),
                    message = stringResource(R.string.empty_jobs_message),
                    actionLabel = "View Setup",
                    onActionClick = { onShowFeedback("Open Firebase tab to connect Firestore.") }
                )
                ErrorState(
                    title = stringResource(R.string.error_firebase_title),
                    message = stringResource(R.string.error_firebase_message),
                    retryLabel = stringResource(R.string.action_retry),
                    onRetry = { onShowFeedback("Firebase is not yet configured.") }
                )
            }
        }
    }
}
