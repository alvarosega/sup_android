package com.alvarosega.trackingventas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

private fun buildLightGlassColorScheme() = lightColorScheme(
    primary = Color(0xFF006EE6),
    onPrimary = Color.White,
    primaryContainer = Color(0x1A006EE6),
    onPrimaryContainer = Color(0xFF0B1426),
    secondary = Color(0xFF6D3CE0),
    onSecondary = Color.White,
    tertiary = Color(0xFF109E4E),
    onTertiary = Color.White,
    background = Color.Transparent,
    onBackground = Color(0xFF0B1426),
    surface = Color(0xF5F6FAFF),
    onSurface = Color(0xFF0B1426),
    surfaceVariant = Color(0xB3FFFFFF),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0x1F0F294A),
    outlineVariant = Color(0xC7FFFFFF),
    error = Color(0xFFE03128),
    onError = Color.White
)

private fun buildDarkGlassColorScheme() = darkColorScheme(
    primary = Color(0xFF4CA3FF),
    onPrimary = Color(0xFF061326),
    primaryContainer = Color(0x264CA3FF),
    onPrimaryContainer = Color(0xFFF3F7FC),
    secondary = Color(0xFFA580FF),
    onSecondary = Color(0xFF140B29),
    tertiary = Color(0xFF34D375),
    onTertiary = Color(0xFF052412),
    background = Color.Transparent,
    onBackground = Color(0xFFF3F7FC),
    surface = Color(0xF5111B2E),
    onSurface = Color(0xFFF3F7FC),
    surfaceVariant = Color(0x24FFFFFF),
    onSurfaceVariant = Color(0xFFA6B5CB),
    outline = Color(0x24FFFFFF),
    outlineVariant = Color(0x2BFFFFFF),
    error = Color(0xFFFF645C),
    onError = Color(0xFF2B0604)
)

private const val MIN_FONT_SCALE = 0.90f
private const val MAX_FONT_SCALE = 1.05f

@Composable
fun TrackingVentasTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Sincroniza inmediatamente la paleta reactiva Liquid Glass para todas las pantallas
    IosColors.isDark = darkTheme

    val colorScheme = if (darkTheme) buildDarkGlassColorScheme() else buildLightGlassColorScheme()
    val currentDensity = LocalDensity.current
    val clampedDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    )

    CompositionLocalProvider(LocalDensity provides clampedDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography
        ) {
            ProvideTextStyle(value = Typography.bodyLarge) {
                content()
            }
        }
    }
}
