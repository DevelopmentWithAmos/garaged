package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.auth.findActivity

private val GarageFlowLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = ElectricBlueSoft,
    onPrimaryContainer = PrimaryNavy,
    secondary = PrimaryNavy,
    onSecondary = Color.White,
    secondaryContainer = PrimaryNavySoft,
    onSecondaryContainer = PrimaryNavyDark,
    tertiary = LightBlue,
    onTertiary = PrimaryNavyDark,
    tertiaryContainer = LightBlueSoft,
    onTertiaryContainer = PrimaryNavy,
    background = GarageBackground,
    onBackground = MainText,
    surface = CardSurface,
    onSurface = MainText,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = SecondaryText,
    surfaceContainerLowest = CardSurface,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = GarageBackground,
    surfaceContainerHigh = AmbientIce,
    surfaceContainerHighest = Color(0xFFE6EEF9),
    outline = HairlineBorder,
    outlineVariant = Color(0xFFEDF1F7),
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

@Composable
fun GarageFlowTheme(
    glassEffectsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
            }
        }
    }

    CompositionLocalProvider(
        LocalGarageFlowVisualSettings provides GarageFlowVisualSettings(
            glassEffectsEnabled = glassEffectsEnabled
        )
    ) {
        MaterialTheme(
            colorScheme = GarageFlowLightColorScheme,
            typography = GarageFlowTypography,
            shapes = GarageFlowShapes,
            content = content
        )
    }
}
