package com.example.core.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CardSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GarageFlowGradients
import com.example.ui.theme.GarageFlowRadius
import com.example.ui.theme.GlassAmbientBlue
import com.example.ui.theme.GlassAmbientDeep
import com.example.ui.theme.GlassFallbackSurface
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LightBlue
import com.example.ui.theme.LocalGarageFlowVisualSettings
import com.example.ui.theme.PrimaryNavy

/**
 * Reusable frosted-glass container card adhering to GarageFlow's white SaaS aesthetic.
 * Automatically degrades to a crisp solid surface when glass effects are disabled
 * for lower-end device performance.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = GarageFlowRadius.lg,
    contentPadding: Dp = 18.dp,
    highlightBlueGlow: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassEnabled = LocalGarageFlowVisualSettings.current.glassEffectsEnabled
    val shape = RoundedCornerShape(cornerRadius)

    val borderBrush = if (glassEnabled) {
        if (highlightBlueGlow) {
            GarageFlowGradients.SoftBlueBorder
        } else {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    HairlineBorder.copy(alpha = 0.85f)
                )
            )
        }
    } else {
        Brush.linearGradient(listOf(HairlineBorder, HairlineBorder))
    }

    val backgroundBrush = if (glassEnabled) {
        Brush.verticalGradient(
            colors = listOf(
                GlassWhiteHigh,
                if (highlightBlueGlow) Color(0xD9F0F6FF) else Color(0xE0F9FBFF)
            )
        )
    } else {
        Brush.verticalGradient(listOf(GlassFallbackSurface, CardSurface))
    }

    val elevation = if (glassEnabled) {
        if (highlightBlueGlow) 14.dp else 8.dp
    } else {
        2.dp
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (highlightBlueGlow) ElectricBlue.copy(alpha = 0.14f) else PrimaryNavy.copy(alpha = 0.08f),
                spotColor = if (highlightBlueGlow) ElectricBlue.copy(alpha = 0.16f) else PrimaryNavy.copy(alpha = 0.06f)
            )
            .clip(shape)
            .background(backgroundBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        if (glassEnabled && highlightBlueGlow) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlassAmbientBlue, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                )
            }
        }
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Full-screen atmospheric white background with subtle blue ambient light washes.
 */
@Composable
fun AmbientGlowBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glassEnabled = LocalGarageFlowVisualSettings.current.glassEffectsEnabled

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GarageFlowGradients.AmbientBackdrop)
    ) {
        if (glassEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LightBlue.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.06f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.88f, size.height * 0.06f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlassAmbientDeep, Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.34f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.08f, size.height * 0.34f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LightBlue.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.75f, size.height * 0.88f),
                        radius = size.width * 0.70f
                    ),
                    radius = size.width * 0.70f,
                    center = Offset(size.width * 0.75f, size.height * 0.88f)
                )
            }
        }
        content()
    }
}
