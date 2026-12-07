package com.alvarosega.trackingventas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SoberGlassColorScheme = lightColorScheme(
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
    surfaceVariant = Color(0x66FFFFFF),
    onSurfaceVariant = IosColors.LabelSecondary,
    outline = IosColors.BorderSubtle,
    outlineVariant = IosColors.BorderSeparator,
    error = IosColors.SystemRed,
    onError = Color.White
)

@Composable
fun TrackingVentasTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SoberGlassColorScheme,
        typography = Typography,
        content = content
    )
}
