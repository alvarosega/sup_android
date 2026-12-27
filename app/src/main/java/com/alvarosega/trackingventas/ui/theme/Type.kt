package com.alvarosega.trackingventas.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.R

private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val InterGoogleFont = GoogleFont("Inter")

val InterFontFamily = FontFamily(
    Font(googleFont = InterGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = InterGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = InterGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = InterGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Bold),
    Font(googleFont = InterGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.ExtraBold),
    Font(googleFont = InterGoogleFont, fontProvider = googleFontProvider, weight = FontWeight.Black)
)

private val DefaultTypography = Typography()

val Typography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(
        fontFamily = InterFontFamily,
        letterSpacing = (-0.8).sp
    ),
    displayMedium = DefaultTypography.displayMedium.copy(
        fontFamily = InterFontFamily,
        letterSpacing = (-0.5).sp
    ),
    displaySmall = DefaultTypography.displaySmall.copy(
        fontFamily = InterFontFamily,
        letterSpacing = (-0.3).sp
    ),
    headlineLarge = DefaultTypography.headlineLarge.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = DefaultTypography.headlineMedium.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = DefaultTypography.headlineSmall.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = DefaultTypography.titleLarge.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = DefaultTypography.titleMedium.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.15).sp
    ),
    titleSmall = DefaultTypography.titleSmall.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = DefaultTypography.bodyLarge.copy(fontFamily = InterFontFamily),
    bodyMedium = DefaultTypography.bodyMedium.copy(fontFamily = InterFontFamily),
    bodySmall = DefaultTypography.bodySmall.copy(fontFamily = InterFontFamily),
    labelLarge = DefaultTypography.labelLarge.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = DefaultTypography.labelMedium.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = DefaultTypography.labelSmall.copy(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold
    )
)

/**
 * Helper para números tabulares (métricas, puntajes, horarios, precios y contadores).
 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
