package com.alvarosega.trackingventas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private val NexoLiquidGlassColorScheme = lightColorScheme(
    primary = IosColors.SystemBlue,
    onPrimary = Color.White,
    primaryContainer = IosColors.SystemBlueLight,
    onPrimaryContainer = IosColors.LabelPrimary,
    secondary = IosColors.SystemPurple,
    onSecondary = Color.White,
    tertiary = IosColors.SystemGreen,
    onTertiary = Color.White,
    background = Color.Transparent,
    onBackground = IosColors.LabelPrimary,
    surface = IosColors.DialogGlassSurface,
    onSurface = IosColors.LabelPrimary,
    surfaceVariant = Color(0xB3FFFFFF),
    onSurfaceVariant = IosColors.LabelSecondary,
    outline = IosColors.BorderSubtle,
    outlineVariant = IosColors.BorderSeparator,
    error = IosColors.SystemRed,
    onError = Color.White
)

private const val MIN_FONT_SCALE = 0.90f
private const val MAX_FONT_SCALE = 1.05f

@Composable
fun TrackingVentasTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val currentDensity = LocalDensity.current
    val clampedDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    )

    CompositionLocalProvider(LocalDensity provides clampedDensity) {
        MaterialTheme(
            colorScheme = NexoLiquidGlassColorScheme,
            typography = Typography
        ) {
            ProvideTextStyle(value = Typography.bodyLarge) {
                content()
            }
        }
    }
}
