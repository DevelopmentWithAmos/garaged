package com.example.core.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.app.router.FoundationTab
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GlassFallbackSurface
import com.example.ui.theme.GlassNavSurface
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LocalGarageFlowVisualSettings
import com.example.ui.theme.MainText
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SecondaryText

@Composable
fun AppHeader(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    showBackButton: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val glassEnabled = LocalGarageFlowVisualSettings.current.glassEffectsEnabled
    val headerBg = if (glassEnabled) Color(0xCCFFFFFF) else CardSurface

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBg)
            .border(width = 0.5.dp, color = HairlineBorder.copy(alpha = 0.8f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (showBackButton && onBackClick != null) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("header_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = PrimaryNavy
                        )
                    }
                }
                if (title == null) {
                    GarageFlowLogo(variant = GarageFlowLogoVariant.HORIZONTAL, markSize = 36.dp)
                } else {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MainText,
                            maxLines = 1
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SecondaryText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

private fun tabIcon(tab: FoundationTab, selected: Boolean): ImageVector = when (tab) {
    FoundationTab.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    FoundationTab.DESIGN -> if (selected) Icons.Rounded.Palette else Icons.Outlined.Palette
    FoundationTab.ROLES -> if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield
    FoundationTab.FIREBASE -> if (selected) Icons.Rounded.CloudQueue else Icons.Outlined.CloudQueue
}

/**
 * Floating translucent frosted-glass bottom navigation bar respecting system navigation insets.
 */
@Composable
fun GlassBottomNavigation(
    selectedTab: FoundationTab,
    onTabSelected: (FoundationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassEnabled = LocalGarageFlowVisualSettings.current.glassEffectsEnabled
    val pillShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (glassEnabled) 20.dp else 6.dp,
                    shape = pillShape,
                    ambientColor = PrimaryNavy.copy(alpha = 0.14f),
                    spotColor = ElectricBlue.copy(alpha = 0.18f)
                )
                .clip(pillShape)
                .background(
                    if (glassEnabled) {
                        Brush.verticalGradient(
                            listOf(GlassNavSurface, Color(0xDDF4F8FF))
                        )
                    } else {
                        Brush.verticalGradient(listOf(GlassFallbackSurface, CardSurface))
                    }
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.96f),
                            HairlineBorder
                        )
                    ),
                    shape = pillShape
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoundationTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val activeBg by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlueSoft else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navPillBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (isSelected) ElectricBlue else SecondaryText,
                    label = "navIconTint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) PrimaryNavy else SecondaryText,
                    label = "navLabelColor"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(GarageFlowRadius.pill))
                        .background(activeBg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(tab) }
                        )
                        .testTag("nav_tab_${tab.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tabIcon(tab, isSelected),
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = labelColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GarageFlowNavigationRail(
    selectedTab: FoundationTab,
    onTabSelected: (FoundationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = Color(0xECFFFFFF),
        contentColor = PrimaryNavy,
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            GarageFlowLogo(variant = GarageFlowLogoVariant.MARK_ONLY, markSize = 40.dp)
            Spacer(modifier = Modifier.height(12.dp))
        }
    ) {
        FoundationTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            NavigationRailItem(
                selected = selected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ElectricBlue,
                    selectedTextColor = PrimaryNavy,
                    indicatorColor = ElectricBlueSoft,
                    unselectedIconColor = SecondaryText,
                    unselectedTextColor = SecondaryText
                ),
                modifier = Modifier.testTag("rail_tab_${tab.id}")
            )
        }
    }
}
