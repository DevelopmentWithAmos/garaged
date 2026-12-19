package com.example.features.foundation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.core.constants.AppConstants
import com.example.core.widgets.AmbientGlowBackground
import com.example.core.widgets.AppHeader
import com.example.core.widgets.BadgeTone
import com.example.core.widgets.GlassCard
import com.example.core.widgets.SectionHeader
import com.example.core.widgets.StatusBadge
import com.example.data.models.UserRole
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowSpacing
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.SubtleText

@Composable
fun RolePlaceholderScreen(
    role: UserRole,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val permittedModules = AppConstants.featureModules.filter { role in it.allowedRoles }
    val restrictedModules = AppConstants.featureModules.filter { role !in it.allowedRoles }

    AmbientGlowBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                title = "${role.displayName} Route",
                subtitle = "/role/${role.routeSegment}",
                showBackButton = true,
                onBackClick = onBack,
                trailingContent = {
                    StatusBadge(
                        label = role.badgeLabel,
                        tone = BadgeTone.INFO,
                        showDot = false
                    )
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = GarageFlowSpacing.screenHorizontal,
                        vertical = GarageFlowSpacing.md
                    ),
                    verticalArrangement = Arrangement.spacedBy(GarageFlowSpacing.md)
                ) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            highlightBlueGlow = true
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(role.accentColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = roleIcon(role),
                                        contentDescription = role.displayName,
                                        tint = role.accentColor,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${role.displayName} Workspace",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = PrimaryNavy
                                    )
                                    Text(
                                        text = "Scope: ${role.accessScope}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlue
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = role.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MainText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            StatusBadge(
                                label = "Dashboard Not Implemented Yet — Foundation Ready",
                                tone = BadgeTone.WARNING
                            )
                        }
                    }

                    item {
                        SectionHeader(
                            eyebrow = "Role Guard",
                            title = "Permitted Modules (${permittedModules.size})",
                            subtitle = "Accessible routes once Firebase Auth claims are connected."
                        )
                    }

                    items(permittedModules) { module ->
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = 16.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Permitted",
                                    tint = StatusSuccess,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = module.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MainText
                                    )
                                    Text(
                                        text = module.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryText
                                    )
                                }
                                Text(
                                    text = module.routePath,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue
                                )
                            }
                        }
                    }

                    if (restrictedModules.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            SectionHeader(
                                eyebrow = "Access Control",
                                title = "Restricted Modules (${restrictedModules.size})"
                            )
                        }
                        items(restrictedModules) { module ->
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Restricted",
                                        tint = SubtleText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = module.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SecondaryText
                                        )
                                        Text(
                                            text = "Requires higher role claim",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SubtleText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
