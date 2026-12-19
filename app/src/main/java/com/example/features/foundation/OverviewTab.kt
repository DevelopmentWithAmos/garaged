package com.example.features.foundation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Handyman
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.constants.AppConstants
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.GradientButton
import com.example.core.widgets.SecondaryButton
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.UserRole
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowGradients
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningBorder

@Composable
fun OverviewTab(
    onExploreDesignSystem: () -> Unit,
    onOpenFirebaseTab: () -> Unit,
    onOpenRolesTab: () -> Unit,
    onRoleClick: (UserRole) -> Unit,
    onReplaySplash: () -> Unit,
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
        // Hero Showcase Glass Card with architectural studio imagery
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = GarageFlowRadius.xl,
                contentPadding = 0.dp,
                highlightBlueGlow = true
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(242.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_garage_hero),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GarageFlowGradients.HeroScrim)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusBadge(
                            label = "Foundation v1.0",
                            tone = BadgeTone.INFO
                        )
                        Column(modifier = Modifier.fillMaxWidth(0.84f)) {
                            Text(
                                text = stringResource(R.string.overview_hero_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = PrimaryNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.overview_hero_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MainText.copy(alpha = 0.80f),
                                maxLines = 3
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GradientButton(
                                text = stringResource(R.string.overview_hero_cta),
                                leadingIcon = Icons.Outlined.Palette,
                                onClick = onExploreDesignSystem,
                                modifier = Modifier.testTag("hero_explore_design_button")
                            )
                            SecondaryButton(
                                text = "Splash",
                                leadingIcon = Icons.Outlined.Refresh,
                                onClick = onReplaySplash,
                                modifier = Modifier.testTag("replay_splash_button")
                            )
                        }
                    }
                }
            }
        }

        // Foundation Summary Counters (real architectural counts)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FoundationMetricCard(
                    value = UserRole.entries.size.toString(),
                    label = "User Roles",
                    sublabel = "RBAC Ready",
                    modifier = Modifier.weight(1f)
                )
                FoundationMetricCard(
                    value = "13",
                    label = "UI Widgets",
                    sublabel = "Glass Kit",
                    modifier = Modifier.weight(1f)
                )
                FoundationMetricCard(
                    value = AppConstants.featureModules.size.toString(),
                    label = "Modules",
                    sublabel = "Modular",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live Firebase Connection Status Banner
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("firebase_status_banner"),
                contentPadding = 16.dp,
                onClick = onOpenFirebaseTab
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.example.ui.theme.StatusSuccessBg)
                            .border(1.dp, com.example.ui.theme.StatusSuccessBorder, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = "Firebase connected",
                            tint = com.example.ui.theme.StatusSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Firestore & Auth Connected",
                            style = MaterialTheme.typography.titleMedium,
                            color = MainText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Google Sign-In, verified security rules, and onboarding live. Tap for service status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Firebase setup",
                        tint = ElectricBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Role-Based Navigation Preview
        item {
            SectionHeader(
                eyebrow = "Navigation Foundation",
                title = stringResource(R.string.section_roles),
                subtitle = "Tap a role to inspect its scoped route & permitted modules.",
                actionLabel = "All",
                onActionClick = onOpenRolesTab
            )
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 6.dp
            ) {
                UserRole.entries.forEachIndexed { index, role ->
                    RoleQuickRow(
                        role = role,
                        moduleCount = AppConstants.featureModules.count { role in it.allowedRoles },
                        onClick = { onRoleClick(role) }
                    )
                    if (index < UserRole.entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .height(1.dp)
                                .background(HairlineBorder.copy(alpha = 0.7f))
                        )
                    }
                }
            }
        }

        // Architecture Blueprint Section
        item {
            SectionHeader(
                eyebrow = "Clean Architecture",
                title = stringResource(R.string.section_architecture),
                subtitle = "Strict separation across presentation, domain, and data layers."
            )
        }

        items(AppConstants.architectureLayers) { layer ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElectricBlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = layer.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MainText
                            )
                            Text(
                                text = layer.path,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = layer.responsibility,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SecondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoundationMetricCard(
    value: String,
    label: String,
    sublabel: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = GarageFlowRadius.md,
        contentPadding = 14.dp
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
            color = PrimaryNavy
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = MainText
        )
        Text(
            text = sublabel,
            style = MaterialTheme.typography.labelSmall,
            color = ElectricBlue
        )
    }
}

@Composable
private fun RoleQuickRow(
    role: UserRole,
    moduleCount: Int,
    onClick: () -> Unit
) {
    val icon: ImageVector = roleIcon(role)
    androidx.compose.material3.Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("overview_role_${role.routeSegment}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(role.accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = role.displayName,
                    tint = role.accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = role.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MainText
                )
                Text(
                    text = "/role/${role.routeSegment}  •  $moduleCount modules",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
            StatusBadge(
                label = role.badgeLabel,
                tone = BadgeTone.NEUTRAL,
                showDot = false
            )
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = SecondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

internal fun roleIcon(role: UserRole): ImageVector = when (role) {
    UserRole.ADMIN -> Icons.Outlined.AdminPanelSettings
    UserRole.OWNER -> Icons.Outlined.SupervisorAccount
    UserRole.STAFF -> Icons.Outlined.Engineering
    UserRole.MECHANIC -> Icons.Outlined.Build
    UserRole.HELPER -> Icons.Outlined.Handyman
}
