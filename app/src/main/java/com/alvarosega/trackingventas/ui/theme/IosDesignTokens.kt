package com.alvarosega.trackingventas.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// PALETA LIQUID GLASS REFINADO — NEXO by TDB
// Alta legibilidad bajo luz solar directa manteniendo el ADN cristalino celeste/hielo.
object IosColors {
    // Gradiente atmosférico principal (#EFF7FF -> #A6D9F7)
    val BackgroundGradientStart = Color(0xFFEFF7FF)
    val BackgroundGradientEnd = Color(0xFFA2D6F7)

    val BackgroundGrouped = Color(0xFFEDF6FF)
    val BackgroundMesh = Brush.linearGradient(
        colors = listOf(
            BackgroundGradientStart,
            BackgroundGradientEnd
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 1300f)
    )

    // Superficies Liquid Glass Refinado (mayor opacidad esmerilada para lectura en campo)
    val CardSurface = Color(0xBDFFFFFF)          // ~74% cristal esmerilado nítido
    val CardSurfaceGlass = Color(0xA6FFFFFF)     // ~65% cristal equilibrado
    val CardSurfaceStrong = Color(0xDEFFFFFF)    // ~87% cristal denso para inputs/overlays
    val CardSurfaceSubtle = Color(0x70FFFFFF)    // ~44% cristal suave para estados bloqueados/pistas
    val BarSurfaceGlass = Color(0xCCFFFFFF)      // ~80% barras superior/inferior
    val DialogGlassSurface = Color(0xF5F3F9FF)   // ~96% vidrio hielo limpio para modales/sheets

    val BorderSeparator = Color(0xD9FFFFFF)      // Borde especular luminoso
    val BorderSubtle = Color(0x2E0F294A)         // Separador fino de alto contraste

    // Sombras frías sutiles (profundidad flotante real)
    val GlassShadowAmbient = Color(0x240E3766)
    val GlassShadowSpot = Color(0x1E0E3766)

    // Acentos Vivos y Nítidos sobre cristal claro
    val SystemBlue = Color(0xFF0070F3)
    val SystemBlueDark = Color(0xFF0051B8)
    val SystemBlueLight = Color(0x1F0070F3)

    val SystemGreen = Color(0xFF10A854)
    val SystemGreenDark = Color(0xFF0B803F)
    val SystemGreenLight = Color(0x1F10A854)

    val SystemRed = Color(0xFFE5352C)
    val SystemRedDark = Color(0xFFC0221A)
    val SystemRedLight = Color(0x1CE5352C)

    val SystemOrange = Color(0xFFEB7C00)
    val SystemOrangeDark = Color(0xFFC26400)
    val SystemOrangeLight = Color(0x1FEB7C00)

    val SystemAmber = SystemOrange
    val SystemAmberLight = SystemOrangeLight

    val SystemPurple = Color(0xFF7038E8)
    val SystemPurpleDark = Color(0xFF5321C4)
    val SystemPurpleLight = Color(0x1E7038E8)

    val SystemTeal = Color(0xFF0B9488)
    val SystemTealDark = Color(0xFF087168)
    val SystemTealLight = Color(0x1E0B9488)

    val SystemIndigo = Color(0xFF4F46E5)
    val SystemIndigoDark = Color(0xFF3730A3)
    val SystemIndigoLight = Color(0x1E4F46E5)

    // Tipografía de máximo contraste sobre cristal claro (legibilidad solar)
    val LabelPrimary = Color(0xFF0B1528)
    val LabelSecondary = Color(0xFF334155)
    val LabelTertiary = Color(0xFF52657E)
    val FillQuaternary = Color(0x40FFFFFF)

    // Gradientes Vivos para CTAs, insignias y acentos
    val BlueGradient = Brush.linearGradient(listOf(Color(0xFF1A8CFF), Color(0xFF005ED1)))
    val GreenGradient = Brush.linearGradient(listOf(Color(0xFF1EC767), Color(0xFF0C8F44)))
    val RedGradient = Brush.linearGradient(listOf(Color(0xFFFF4B42), Color(0xFFD12017)))
    val OrangeGradient = Brush.linearGradient(listOf(Color(0xFFFF981A), Color(0xFFD96D00)))
    val PurpleGradient = Brush.linearGradient(listOf(Color(0xFF8854F6), Color(0xFF6225DB)))
    val TealGradient = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF0D7D72)))
    val IndigoGradient = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF4338CA)))

    // Capas de Vidrio Refinado
    val GlassCardGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xCCFFFFFF), // Cristal esmerilado luminoso (~80%)
            Color(0xA3F4FAFF)  // Hielo suave (~64%)
        )
    )

    val GlassFloatingGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xE0FFFFFF), // Cristal nítido sobre mapa (~88%)
            Color(0xC7EEF6FD)  // Tinte hielo (~78%)
        )
    )

    val GlassSubtleGradient = Brush.linearGradient(
        colors = listOf(
            Color(0x80FFFFFF), // ~50%
            Color(0x59EEF6FF)  // ~35%
        )
    )

    // Bordes biselados especulares (efecto luz atrapada en el canto del cristal)
    val GlassBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xE8FFFFFF), // Reflejo nítido superior izquierdo (~91%)
            Color(0x80FFFFFF), // Transición media (~50%)
            Color(0x4DCAE4FF)  // Tinte celeste sutil inferior derecho (~30%)
        )
    )

    val GlassSubtleBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xA6FFFFFF),
            Color(0x47FFFFFF),
            Color(0x26BBD9F7)
        )
    )

    val GlassStrongBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xF5FFFFFF),
            Color(0x99FFFFFF),
            Color(0x59BBD9F7)
        )
    )
}

object IosDimensions {
    val CardCornerRadius = 22.dp
    val BentoCornerRadius = 24.dp
    val DialogCornerRadius = 26.dp
    val ButtonCornerRadius = 14.dp
    val BadgeCornerRadius = 10.dp
}

/**
 * Fondo atmosférico Liquid Glass Refinado con degradado celeste-hielo limpio y halos
 * suaves que aportan profundidad sin competir con la legibilidad del texto.
 */
fun Modifier.appGlassBackground(angleDegrees: Float = 148f): Modifier = this.drawWithCache {
    val angleRad = Math.toRadians(angleDegrees.toDouble())
    val dx = sin(angleRad).toFloat()
    val dy = -cos(angleRad).toFloat()
    val halfLength = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val start = Offset(center.x - dx * halfLength, center.y - dy * halfLength)
    val end = Offset(center.x + dx * halfLength, center.y + dy * halfLength)

    val baseGradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFF2F8FF),
            Color(0xFFD5ECFF),
            Color(0xFFA0D5F7)
        ),
        start = start,
        end = end
    )

    val topLeftPearlGlow = Brush.radialGradient(
        colors = listOf(Color(0xCCFFFFFF), Color(0x00FFFFFF)),
        center = Offset(size.width * 0.10f, size.height * 0.05f),
        radius = size.width * 0.90f
    )
    val topRightAzureOrb = Brush.radialGradient(
        colors = listOf(Color(0x361B8CFF), Color(0x001B8CFF)),
        center = Offset(size.width * 0.96f, size.height * 0.18f),
        radius = size.width * 0.80f
    )
    val midLeftIndigoMist = Brush.radialGradient(
        colors = listOf(Color(0x226688FF), Color(0x006688FF)),
        center = Offset(size.width * 0.04f, size.height * 0.56f),
        radius = size.width * 0.78f
    )
    val bottomRightCyanOrb = Brush.radialGradient(
        colors = listOf(Color(0x3600A3EB), Color(0x0000A3EB)),
        center = Offset(size.width * 0.92f, size.height * 0.92f),
        radius = size.width * 0.86f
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
 * Tarjeta Liquid Glass Refinado: cristal esmerilado de alta legibilidad, reflejo especular
 * superior y borde biselado nítido con sombra ambiental opcional.
 */
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(IosDimensions.CardCornerRadius),
    elevation: Dp = 0.dp,
    borderGradient: Brush = IosColors.GlassBorderGradient
): Modifier = this
    .then(
        if (elevation > 0.dp) {
            Modifier.shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = IosColors.GlassShadowAmbient,
                spotColor = IosColors.GlassShadowSpot
            )
        } else {
            Modifier
        }
    )
    .clip(shape)
    .drawWithCache {
        val bodyBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xC7FFFFFF),
                Color(0xA6FAFDFF),
                Color(0x94EDF6FF)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val topSpecularSheen = Brush.verticalGradient(
            colors = listOf(
                Color(0x52FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.30f
        )
        onDrawBehind {
            drawRect(brush = bodyBrush)
            drawRect(brush = topSpecularSheen)
        }
    }
    .border(1.dp, borderGradient, shape)

/**
 * Tarjeta Bento Liquid Glass Refinado con halo cromático sutil del módulo, brillo especular
 * superior y soporte para borde semántico (p. ej. Semáforo de Pizarra).
 */
fun Modifier.glassBentoCard(
    accentColor: Color = IosColors.SystemBlue,
    isLocked: Boolean = false,
    highlightBorderColor: Color? = null,
    shape: Shape = RoundedCornerShape(IosDimensions.BentoCornerRadius),
    elevation: Dp = if (isLocked) 0.dp else 8.dp
): Modifier = this
    .then(
        if (elevation > 0.dp) {
            Modifier.shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = IosColors.GlassShadowAmbient,
                spotColor = IosColors.GlassShadowSpot
            )
        } else {
            Modifier
        }
    )
    .clip(shape)
    .drawWithCache {
        val bodyBrush = if (isLocked) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x8CFFFFFF),
                    Color(0x66EEF5FC)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xD9FFFFFF),
                    Color(0xB8F9FCFF),
                    Color(0xA3EDF6FF)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }

        val accentAmbientGlow = if (isLocked) null else Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.13f),
                accentColor.copy(alpha = 0.03f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.16f, size.height * 0.14f),
            radius = maxOf(size.width, size.height) * 0.90f
        )

        val topSpecularSheen = Brush.verticalGradient(
            colors = listOf(
                Color(if (isLocked) 0x26FFFFFF else 0x61FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.28f
        )

        onDrawBehind {
            drawRect(brush = bodyBrush)
            if (accentAmbientGlow != null) {
                drawRect(brush = accentAmbientGlow)
            }
            drawRect(brush = topSpecularSheen)
        }
    }
    .then(
        when {
            highlightBorderColor != null -> Modifier.border(2.dp, highlightBorderColor, shape)
            isLocked -> Modifier.border(0.8.dp, IosColors.GlassSubtleBorderGradient, shape)
            else -> Modifier.border(1.dp, IosColors.GlassStrongBorderGradient, shape)
        }
    )

/**
 * Tarjeta Hero Bento para el módulo principal destacado (span completo).
 */
fun Modifier.glassHeroCard(
    accentStart: Color = Color(0xFF0B7CFF),
    accentEnd: Color = Color(0xFF0050C2),
    isLocked: Boolean = false,
    shape: Shape = RoundedCornerShape(IosDimensions.BentoCornerRadius)
): Modifier = this
    .then(
        if (!isLocked) {
            Modifier.shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = accentEnd.copy(alpha = 0.26f),
                spotColor = accentEnd.copy(alpha = 0.24f)
            )
        } else {
            Modifier
        }
    )
    .clip(shape)
    .drawWithCache {
        val bodyBrush = if (isLocked) {
            Brush.linearGradient(
                colors = listOf(Color(0x94FFFFFF), Color(0x70EEF5FC)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    accentStart.copy(alpha = 0.94f),
                    accentEnd.copy(alpha = 0.92f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }

        val specularOrb = if (isLocked) null else Brush.radialGradient(
            colors = listOf(
                Color(0x47FFFFFF),
                Color(0x00FFFFFF)
            ),
            center = Offset(size.width * 0.88f, size.height * 0.12f),
            radius = size.width * 0.65f
        )

        val topGlassLift = Brush.verticalGradient(
            colors = listOf(
                Color(if (isLocked) 0x26FFFFFF else 0x3DFFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.42f
        )

        onDrawBehind {
            drawRect(brush = bodyBrush)
            if (specularOrb != null) {
                drawRect(brush = specularOrb)
            }
            drawRect(brush = topGlassLift)
        }
    }
    .border(
        width = 1.dp,
        brush = if (isLocked) {
            IosColors.GlassSubtleBorderGradient
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xADFFFFFF),
                    Color(0x3DFFFFFF),
                    Color(0x26FFFFFF)
                )
            )
        },
        shape = shape
    )

/**
 * Botón de acción Liquid Glass translúcido con tinte vivo y brillo especular.
 */
fun Modifier.glassTintedButton(
    accentStart: Color,
    accentEnd: Color,
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier = this
    .shadow(
        elevation = 6.dp,
        shape = shape,
        ambientColor = accentEnd.copy(alpha = 0.24f),
        spotColor = accentEnd.copy(alpha = 0.20f)
    )
    .clip(shape)
    .drawWithCache {
        val tintedBody = Brush.linearGradient(
            colors = listOf(
                accentStart.copy(alpha = 0.92f),
                accentEnd.copy(alpha = 0.88f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val softTopSheen = Brush.verticalGradient(
            colors = listOf(
                Color(0x38FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.42f
        )
        onDrawBehind {
            drawRect(brush = tintedBody)
            drawRect(brush = softTopSheen)
        }
    }
    .border(
        width = 0.9.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0x9EFFFFFF),
                Color(0x2EFFFFFF)
            )
        ),
        shape = shape
    )

/**
 * Superficie Glass sutil para sub-elementos, pills o estados inactivos.
 */
fun Modifier.glassSubtleCard(
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color? = null
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val bodyBrush = Brush.linearGradient(
            colors = listOf(
                Color(0x8CFFFFFF),
                Color(0x66EEF6FF)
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
            Modifier.border(0.8.dp, borderColor, shape)
        } else {
            Modifier.border(0.8.dp, IosColors.GlassSubtleBorderGradient, shape)
        }
    )

/**
 * Superficie Glass esmerilada de mayor densidad para elementos flotantes sobre mapas.
 */
fun Modifier.glassFloatingCard(
    shape: Shape = RoundedCornerShape(18.dp),
    borderColor: Color? = null
): Modifier = this
    .shadow(
        elevation = 8.dp,
        shape = shape,
        ambientColor = IosColors.GlassShadowAmbient,
        spotColor = IosColors.GlassShadowSpot
    )
    .clip(shape)
    .background(IosColors.GlassFloatingGradient)
    .then(
        if (borderColor != null) {
            Modifier.border(0.9.dp, borderColor, shape)
        } else {
            Modifier.border(0.9.dp, IosColors.GlassStrongBorderGradient, shape)
        }
    )

/**
 * Barra superior/inferior translúcida con borde de cristal especular.
 */
fun Modifier.glassBar(
    borderColor: Color = IosColors.BorderSeparator
): Modifier = this
    .background(IosColors.BarSurfaceGlass)
    .border(0.6.dp, borderColor)
