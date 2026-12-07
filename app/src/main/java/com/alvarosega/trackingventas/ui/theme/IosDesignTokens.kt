package com.alvarosega.trackingventas.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// PALETA SOBRIA SKY GLASSMORPHISM (#E6F3FF -> #87CEEB @ 145deg)
object IosColors {
    // Gradiente global solicitado (#E6F3FF -> #87CEEB a 145°)
    val BackgroundGradientStart = Color(0xFFE6F3FF)
    val BackgroundGradientEnd = Color(0xFF87CEEB)

    val BackgroundGrouped = Color(0xFFE6F3FF)
    val BackgroundMesh = Brush.linearGradient(
        colors = listOf(
            BackgroundGradientStart,
            BackgroundGradientEnd
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 1300f)
    )

    // Superficies Glass translúcidas (mayor transparencia y acabado sobrio)
    val CardSurface = Color(0x3DFFFFFF)          // ~24% cristal translúcido
    val CardSurfaceGlass = Color(0x30FFFFFF)     // ~19% cristal muy translúcido
    val CardSurfaceStrong = Color(0x7AFFFFFF)    // ~48% cristal para campos/overlays sobre mapa
    val CardSurfaceSubtle = Color(0x22FFFFFF)    // ~13% cristal sutil (pistas, inactivos)
    val BarSurfaceGlass = Color(0x3BFFFFFF)      // ~23% barras superior/inferior cristal
    val DialogGlassSurface = Color(0xE0EEF6FD)   // ~88% vidrio esmerilado para modales/sheets

    val BorderSeparator = Color(0xA6FFFFFF)      // Borde cristal translúcido
    val BorderSubtle = Color(0x521E3A5F)         // Separador sobrio fino

    // Acentos Vivos y Nítidos sobre cristal claro
    val SystemBlue = Color(0xFF007AFF)
    val SystemBlueDark = Color(0xFF005EC4)
    val SystemBlueLight = Color(0x28007AFF)

    val SystemGreen = Color(0xFF16B955)
    val SystemGreenDark = Color(0xFF0E9141)
    val SystemGreenLight = Color(0x2816B955)

    val SystemRed = Color(0xFFFF3B30)
    val SystemRedDark = Color(0xFFD6251B)
    val SystemRedLight = Color(0x26FF3B30)

    val SystemOrange = Color(0xFFFF8A00)
    val SystemOrangeDark = Color(0xFFD97200)
    val SystemOrangeLight = Color(0x28FF8A00)

    val SystemAmber = SystemOrange
    val SystemAmberLight = SystemOrangeLight

    val SystemPurple = Color(0xFF7C3AED)
    val SystemPurpleDark = Color(0xFF5B21B6)
    val SystemPurpleLight = Color(0x267C3AED)

    // Tipografía de alto contraste sobre cristal claro
    val LabelPrimary = Color(0xFF0F172A)
    val LabelSecondary = Color(0xFF334155)
    val LabelTertiary = Color(0xFF475569)
    val FillQuaternary = Color(0x2EFFFFFF)

    // Gradientes Vivos para bordes y acentos
    val BlueGradient = Brush.linearGradient(listOf(Color(0xFF1E90FF), Color(0xFF0062CC)))
    val GreenGradient = Brush.linearGradient(listOf(Color(0xFF22D467), Color(0xFF0E9F47)))
    val RedGradient = Brush.linearGradient(listOf(Color(0xFFFF4D42), Color(0xFFD92117)))
    val OrangeGradient = Brush.linearGradient(listOf(Color(0xFFFF9F1A), Color(0xFFE07400)))
    val PurpleGradient = Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)))

    // Capas de Vidrio Translúcido (Liquid Glass limpio y etéreo)
    val GlassCardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0x5CFFFFFF), // Cristal esmerilado suave (~36%)
            Color(0x38FFFFFF)  // Translúcido limpio (~22%)
        )
    )

    val GlassFloatingGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xC2FFFFFF), // Cristal legible sobre mapa (~76%)
            Color(0x99EEF6FD)  // Tinte hielo translúcido (~60%)
        )
    )

    val GlassSubtleGradient = Brush.linearGradient(
        colors = listOf(
            Color(0x36FFFFFF), // ~21%
            Color(0x1EFFFFFF)  // ~12%
        )
    )

    // Bordes hairline ultra-sutiles (sin contornos duros ni oscuros)
    val GlassBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0x88FFFFFF), // Reflejo fino superior izquierdo (~53%)
            Color(0x2EFFFFFF), // Transición casi invisible (~18%)
            Color(0x12FFFFFF)  // Desvanecido total inferior derecha (~7%)
        )
    )

    val GlassSubtleBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0x59FFFFFF), // ~35%
            Color(0x1AFFFFFF), // ~10%
            Color(0x0AFFFFFF)  // ~4%
        )
    )

    val GlassStrongBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xB3FFFFFF),
            Color(0x47FFFFFF),
            Color(0x21FFFFFF)
        )
    )
}

object IosDimensions {
    val CardCornerRadius = 20.dp
    val DialogCornerRadius = 22.dp
    val ButtonCornerRadius = 12.dp
    val BadgeCornerRadius = 8.dp
}

/**
 * Fondo atmosférico Sky Glassmorphism con degradado sedoso a 145° y nubes radiales
 * suaves para que las tarjetas translúcidas floten con profundidad real.
 */
fun Modifier.appGlassBackground(angleDegrees: Float = 145f): Modifier = this.drawWithCache {
    val angleRad = Math.toRadians(angleDegrees.toDouble())
    val dx = sin(angleRad).toFloat()
    val dy = -cos(angleRad).toFloat()
    val halfLength = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val start = Offset(center.x - dx * halfLength, center.y - dy * halfLength)
    val end = Offset(center.x + dx * halfLength, center.y + dy * halfLength)

    val baseGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFEAF4FF),
            Color(0xFFBBE0FB),
            Color(0xFF7EC9F2)
        ),
        start = start,
        end = end
    )

    val topLeftPearlGlow = Brush.radialGradient(
        colors = listOf(Color(0xADFFFFFF), Color(0x00FFFFFF)),
        center = Offset(size.width * 0.12f, size.height * 0.06f),
        radius = size.width * 0.92f
    )
    val topRightAzureOrb = Brush.radialGradient(
        colors = listOf(Color(0x422292FF), Color(0x002292FF)),
        center = Offset(size.width * 0.94f, size.height * 0.24f),
        radius = size.width * 0.85f
    )
    val midLeftIndigoMist = Brush.radialGradient(
        colors = listOf(Color(0x30638CFF), Color(0x00638CFF)),
        center = Offset(size.width * 0.05f, size.height * 0.58f),
        radius = size.width * 0.80f
    )
    val bottomRightCyanOrb = Brush.radialGradient(
        colors = listOf(Color(0x4200A6EB), Color(0x0000A6EB)),
        center = Offset(size.width * 0.90f, size.height * 0.90f),
        radius = size.width * 0.88f
    )

    onDrawBehind {
        drawRect(brush = baseGradient)
        drawRect(brush = topLeftPearlGlow)
        drawRect(brush = topRightAzureOrb)
        drawRect(brush = midLeftIndigoMist)
        drawRect(brush = bottomRightCyanOrb)
    }
}

/**
 * Tarjeta Liquid Glass etérea: cristal esmerilado limpio + borde hairline casi imperceptible.
 */
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 0.dp,
    borderGradient: Brush = IosColors.GlassBorderGradient
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val bodyBrush = Brush.linearGradient(
            colors = listOf(
                Color(0x61FFFFFF),
                Color(0x3DFFFFFF),
                Color(0x2EF2F8FF)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val softTopLift = Brush.verticalGradient(
            colors = listOf(
                Color(0x24FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.30f
        )
        onDrawBehind {
            drawRect(brush = bodyBrush)
            drawRect(brush = softTopLift)
        }
    }
    .border(0.6.dp, borderGradient, shape)

/**
 * Botón de acción Liquid Glass translúcido con tinte vivo y arista hairline ultra-sutil.
 */
fun Modifier.glassTintedButton(
    accentStart: Color,
    accentEnd: Color,
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val tintedBody = Brush.linearGradient(
            colors = listOf(
                accentStart.copy(alpha = 0.78f),
                accentEnd.copy(alpha = 0.66f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val softTopSheen = Brush.verticalGradient(
            colors = listOf(
                Color(0x2BFFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.38f
        )
        onDrawBehind {
            drawRect(brush = tintedBody)
            drawRect(brush = softTopSheen)
        }
    }
    .border(
        width = 0.6.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0x7AFFFFFF),
                Color(0x1FFFFFFF)
            )
        ),
        shape = shape
    )

/**
 * Superficie Glass ultra-sutil (casi sin borde) para sub-elementos o estados inactivos.
 */
fun Modifier.glassSubtleCard(
    shape: Shape = RoundedCornerShape(14.dp),
    borderColor: Color? = null
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val bodyBrush = Brush.linearGradient(
            colors = listOf(
                Color(0x38FFFFFF),
                Color(0x1FFFFFFF)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        onDrawBehind {
            drawRect(brush = bodyBrush)
        }
    }
    .then(
        if (borderColor != null) {
            Modifier.border(0.5.dp, borderColor, shape)
        } else {
            Modifier.border(0.5.dp, IosColors.GlassSubtleBorderGradient, shape)
        }
    )

/**
 * Superficie Glass esmerilada de mayor densidad para elementos flotantes sobre mapas.
 */
fun Modifier.glassFloatingCard(
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color? = null
): Modifier = this
    .clip(shape)
    .background(IosColors.GlassFloatingGradient)
    .then(
        if (borderColor != null) {
            Modifier.border(0.75.dp, borderColor, shape)
        } else {
            Modifier.border(0.75.dp, IosColors.GlassStrongBorderGradient, shape)
        }
    )

/**
 * Barra superior/inferior translúcida con borde de cristal hairline.
 */
fun Modifier.glassBar(
    borderColor: Color = IosColors.BorderSeparator
): Modifier = this
    .background(IosColors.BarSurfaceGlass)
    .border(0.5.dp, borderColor)
