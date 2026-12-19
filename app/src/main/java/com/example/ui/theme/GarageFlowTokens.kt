package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object GarageFlowSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 40.dp
    val screenHorizontal = 16.dp
    val bottomNavClearance = 104.dp
}

object GarageFlowRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val pill = 999.dp
}

val GarageFlowShapes = Shapes(
    extraSmall = RoundedCornerShape(GarageFlowRadius.xs),
    small = RoundedCornerShape(GarageFlowRadius.sm),
    medium = RoundedCornerShape(GarageFlowRadius.md),
    large = RoundedCornerShape(GarageFlowRadius.lg),
    extraLarge = RoundedCornerShape(GarageFlowRadius.xl)
)

object GarageFlowGradients {
    val BrandPrimary = Brush.linearGradient(
        colors = listOf(PrimaryNavy, ElectricBlue)
    )

    val ElectricSweep = Brush.linearGradient(
        colors = listOf(ElectricBlueDeep, ElectricBlue, LightBlue)
    )

    val GlassHighlight = Brush.verticalGradient(
        colors = listOf(
            Color(0xF5FFFFFF),
            Color(0xD9F8FBFF)
        )
    )

    val AmbientBackdrop = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF9FBFF),
            GarageBackground,
            Color(0xFFEEF4FF)
        )
    )

    val HeroScrim = Brush.horizontalGradient(
        colors = listOf(
            Color(0xF2FFFFFF),
            Color(0xD9F5F8FF),
            Color(0x4DF5F8FF),
            Color(0x00F5F8FF)
        )
    )

    val SoftBlueBorder = Brush.linearGradient(
        colors = listOf(
            Color(0xE6FFFFFF),
            Color(0x6660A5FA),
            Color(0xB3E5EAF2)
        )
    )
}

/**
 * Allows toggling lower-end device performance fallback globally across glass surfaces.
 */
data class GarageFlowVisualSettings(
    val glassEffectsEnabled: Boolean = true
)

val LocalGarageFlowVisualSettings = staticCompositionLocalOf {
    GarageFlowVisualSettings(glassEffectsEnabled = true)
}
