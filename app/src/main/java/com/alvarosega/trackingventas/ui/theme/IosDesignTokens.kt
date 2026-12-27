package com.alvarosega.trackingventas.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

/**
 * SISTEMA ÓPTICO LIQUID GLASS — NEXO by TDB (Modo Claro + Modo Oscuro reactivos).
 *
 * Al estar respaldado por estado observable de Compose (`isDark`), todas las pantallas del
 * proyecto que consumen `IosColors` o los modificadores `glass*` se adaptan automáticamente
 * al cambiar entre tema claro y oscuro.
 */
object IosColors {
    var isDark by mutableStateOf(false)
        internal set

    // Fondo base
    val BackgroundGradientStart: Color
        get() = if (isDark) Color(0xFF060A12) else Color(0xFFF5F9FF)
    val BackgroundGradientEnd: Color
        get() = if (isDark) Color(0xFF0A172B) else Color(0xFFC4DFF9)

    val BackgroundGrouped: Color
        get() = if (isDark) Color(0xFF070C16) else Color(0xFFF1F7FE)

    val BackgroundMesh: Brush
        get() = Brush.linearGradient(
            colors = listOf(BackgroundGradientStart, BackgroundGradientEnd),
            start = Offset(0f, 0f),
            end = Offset(900f, 1300f)
        )

    // Superficies Liquid Glass (cristal puro translúcido en claro y cristal ahumado en oscuro)
    val CardSurface: Color
        get() = if (isDark) Color(0x1EFFFFFF) else Color(0xA6FFFFFF)
    val CardSurfaceGlass: Color
        get() = if (isDark) Color(0x16FFFFFF) else Color(0x8CFFFFFF)
    val CardSurfaceStrong: Color
        get() = if (isDark) Color(0x2BFFFFFF) else Color(0xD9FFFFFF)
    val CardSurfaceSubtle: Color
        get() = if (isDark) Color(0x10FFFFFF) else Color(0x59FFFFFF)
    val BarSurfaceGlass: Color
        get() = if (isDark) Color(0xCC0D1626) else Color(0xC2FFFFFF)
    val DialogGlassSurface: Color
        get() = if (isDark) Color(0xF5111B2E) else Color(0xF5F6FAFF)

    val BorderSeparator: Color
        get() = if (isDark) Color(0x2BFFFFFF) else Color(0xC7FFFFFF)
    val BorderSubtle: Color
        get() = if (isDark) Color(0x24FFFFFF) else Color(0x1F0F294A)

    // Sombras ambientales sutiles
    val GlassShadowAmbient: Color
        get() = if (isDark) Color(0x66000000) else Color(0x1A0F2F57)
    val GlassShadowSpot: Color
        get() = if (isDark) Color(0x52000000) else Color(0x140F2F57)

    // Acentos semánticos calibrados para ambos temas
    val SystemBlue: Color
        get() = if (isDark) Color(0xFF4CA3FF) else Color(0xFF006EE6)
    val SystemBlueDark: Color
        get() = if (isDark) Color(0xFF82C2FF) else Color(0xFF004FA8)
    val SystemBlueLight: Color
        get() = if (isDark) Color(0x264CA3FF) else Color(0x1A006EE6)

    val SystemGreen: Color
        get() = if (isDark) Color(0xFF34D375) else Color(0xFF109E4E)
    val SystemGreenDark: Color
        get() = if (isDark) Color(0xFF6CE89D) else Color(0xFF0B7A3B)
    val SystemGreenLight: Color
        get() = if (isDark) Color(0x2434D375) else Color(0x1A109E4E)

    val SystemRed: Color
        get() = if (isDark) Color(0xFFFF645C) else Color(0xFFE03128)
    val SystemRedDark: Color
        get() = if (isDark) Color(0xFFFF8F8A) else Color(0xFFB82119)
    val SystemRedLight: Color
        get() = if (isDark) Color(0x26FF645C) else Color(0x1AE03128)

    val SystemOrange: Color
        get() = if (isDark) Color(0xFFFFA940) else Color(0xFFE07600)
    val SystemOrangeDark: Color
        get() = if (isDark) Color(0xFFFFC478) else Color(0xFFB55D00)
    val SystemOrangeLight: Color
        get() = if (isDark) Color(0x26FFA940) else Color(0x1AE07600)

    val SystemAmber: Color
        get() = SystemOrange
    val SystemAmberLight: Color
        get() = SystemOrangeLight

    val SystemPurple: Color
        get() = if (isDark) Color(0xFFA580FF) else Color(0xFF6D3CE0)
    val SystemPurpleDark: Color
        get() = if (isDark) Color(0xFFC4ABFF) else Color(0xFF5124BA)
    val SystemPurpleLight: Color
        get() = if (isDark) Color(0x26A580FF) else Color(0x1A6D3CE0)

    val SystemTeal: Color
        get() = if (isDark) Color(0xFF2DD4BF) else Color(0xFF0B8F84)
    val SystemTealDark: Color
        get() = if (isDark) Color(0xFF6EE7DA) else Color(0xFF086E65)
    val SystemTealLight: Color
        get() = if (isDark) Color(0x242DD4BF) else Color(0x1A0B8F84)

    val SystemIndigo: Color
        get() = if (isDark) Color(0xFF818CF8) else Color(0xFF4F46E5)
    val SystemIndigoDark: Color
        get() = if (isDark) Color(0xFFA5B4FC) else Color(0xFF3730A3)
    val SystemIndigoLight: Color
        get() = if (isDark) Color(0x24818CF8) else Color(0x1A4F46E5)

    // Tipografía de máxima claridad en ambos temas
    val LabelPrimary: Color
        get() = if (isDark) Color(0xFFF3F7FC) else Color(0xFF0B1426)
    val LabelSecondary: Color
        get() = if (isDark) Color(0xFFA6B5CB) else Color(0xFF475569)
    val LabelTertiary: Color
        get() = if (isDark) Color(0xFF7789A4) else Color(0xFF64748B)
    val FillQuaternary: Color
        get() = if (isDark) Color(0x1AFFFFFF) else Color(0x45FFFFFF)

    // Gradientes vivos para CTAs e indicadores
    val BlueGradient: Brush
        get() = Brush.linearGradient(
            if (isDark) listOf(Color(0xFF3B9BFF), Color(0xFF1565D8))
            else listOf(Color(0xFF1482FF), Color(0xFF0057C7))
        )
    val GreenGradient: Brush
        get() = Brush.linearGradient(listOf(Color(0xFF1EC767), Color(0xFF0C8F44)))
    val RedGradient: Brush
        get() = Brush.linearGradient(listOf(Color(0xFFFF4B42), Color(0xFFD12017)))
    val OrangeGradient: Brush
        get() = Brush.linearGradient(listOf(Color(0xFFFF981A), Color(0xFFD96D00)))
    val PurpleGradient: Brush
        get() = Brush.linearGradient(listOf(Color(0xFF8854F6), Color(0xFF6225DB)))
    val TealGradient: Brush
        get() = Brush.linearGradient(listOf(Color(0xFF14B8A6), Color(0xFF0D7D72)))
    val IndigoGradient: Brush
        get() = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF4338CA)))

    // Capas de Vidrio Líquido
    val GlassCardGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x24FFFFFF), Color(0x10CFE3FF))
            } else {
                listOf(Color(0xC2FFFFFF), Color(0x8CF2F8FF))
            }
        )

    val GlassFloatingGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0xE0111D30), Color(0xCC0C1524))
            } else {
                listOf(Color(0xE6FFFFFF), Color(0xCCEEF6FD))
            }
        )

    val GlassSubtleGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x14FFFFFF), Color(0x09FFFFFF))
            } else {
                listOf(Color(0x73FFFFFF), Color(0x4DEEF6FF))
            }
        )

    // Bordes Fresnel de 4 paradas (reflejo especular sup-izq + desvanecimiento + rebote inf-der)
    val GlassBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0x47FFFFFF),
                    Color(0x14FFFFFF),
                    Color(0x08FFFFFF),
                    Color(0x24FFFFFF)
                )
            } else {
                listOf(
                    Color(0xF5FFFFFF),
                    Color(0x5EFFFFFF),
                    Color(0x2BFFFFFF),
                    Color(0x8CFFFFFF)
                )
            }
        )

    val GlassSubtleBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x2BFFFFFF), Color(0x0AFFFFFF), Color(0x17FFFFFF))
            } else {
                listOf(Color(0x9EFFFFFF), Color(0x33FFFFFF), Color(0x4DFFFFFF))
            }
        )

    val GlassStrongBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0x61FFFFFF),
                    Color(0x1FFFFFFF),
                    Color(0x0DFFFFFF),
                    Color(0x33FFFFFF)
                )
            } else {
                listOf(
                    Color(0xFFFFFFFF),
                    Color(0x75FFFFFF),
                    Color(0x38FFFFFF),
                    Color(0xA6FFFFFF)
                )
            }
        )
}

object IosDimensions {
    val CardCornerRadius = 24.dp
    val BentoCornerRadius = 26.dp
    val DialogCornerRadius = 28.dp
    val ButtonCornerRadius = 16.dp
    val BadgeCornerRadius = 10.dp
}

/**
 * Lienzo atmosférico sereno con profundidad óptica (Perla Glacial en modo claro,
 * Obsidiana Aurora en modo oscuro) para que el Liquid Glass refracte luz real.
 */
fun Modifier.appGlassBackground(angleDegrees: Float = 150f): Modifier = this.drawWithCache {
    val dark = IosColors.isDark
    val angleRad = Math.toRadians(angleDegrees.toDouble())
    val dx = sin(angleRad).toFloat()
    val dy = -cos(angleRad).toFloat()
    val halfLength = (abs(size.width * dx) + abs(size.height * dy)) / 2f
    val center = Offset(size.width / 2f, size.height / 2f)
    val start = Offset(center.x - dx * halfLength, center.y - dy * halfLength)
    val end = Offset(center.x + dx * halfLength, center.y + dy * halfLength)

    val baseGradient = if (dark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF060A13),
                Color(0xFF0B1424),
                Color(0xFF0A1A30)
            ),
            start = start,
            end = end
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFF6FAFF),
                Color(0xFFE3F0FC),
                Color(0xFFC5E1FA)
            ),
            start = start,
            end = end
        )
    }

    val topLeftVeil = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x16FFFFFF), Color(0x00FFFFFF))
        } else {
            listOf(Color(0xE6FFFFFF), Color(0x00FFFFFF))
        },
        center = Offset(size.width * 0.10f, size.height * 0.04f),
        radius = size.width * 0.92f
    )
    val topRightOrb = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x3B1D6BFF), Color(0x001D6BFF))
        } else {
            listOf(Color(0x293B82F6), Color(0x003B82F6))
        },
        center = Offset(size.width * 0.94f, size.height * 0.16f),
        radius = size.width * 0.85f
    )
    val midLeftOrb = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x2B4D38B8), Color(0x004D38B8))
        } else {
            listOf(Color(0x1F6366F1), Color(0x006366F1))
        },
        center = Offset(size.width * 0.05f, size.height * 0.56f),
        radius = size.width * 0.82f
    )
    val bottomRightOrb = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x2E0B83B0), Color(0x000B83B0))
        } else {
            listOf(Color(0x260EA5E9), Color(0x000EA5E9))
        },
        center = Offset(size.width * 0.92f, size.height * 0.90f),
        radius = size.width * 0.88f
    )

    onDrawBehind {
        drawRect(brush = baseGradient)
        drawRect(brush = topLeftVeil)
        drawRect(brush = topRightOrb)
        drawRect(brush = midLeftOrb)
        drawRect(brush = bottomRightOrb)
    }
}

/**
 * Superficie Liquid Glass genuina: translucidez equilibrada, menisco especular superior,
 * profundidad óptica inferior y canto Fresnel biselado de 4 paradas.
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
        val dark = IosColors.isDark
        val bodyBrush = if (dark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x21FFFFFF),
                    Color(0x12D4E6FF),
                    Color(0x0D99BDED)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xB8FFFFFF),
                    Color(0x8FF8FBFF),
                    Color(0x7DEBF4FD)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }
        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(if (dark) 0x1FFFFFFF else 0x5EFFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.34f
        )
        val cornerSpecular = Brush.radialGradient(
            colors = listOf(
                Color(if (dark) 0x1AFFFFFF else 0x4DFFFFFF),
                Color.Transparent
            ),
            center = Offset(size.width * 0.14f, size.height * 0.06f),
            radius = maxOf(size.width, size.height) * 0.65f
        )
        val bottomRim = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(if (dark) 0x33000000 else 0x0A153052)
            ),
            startY = size.height * 0.80f,
            endY = size.height
        )
        onDrawBehind {
            drawRect(brush = bodyBrush)
            drawRect(brush = topMeniscus)
            drawRect(brush = cornerSpecular)
            drawRect(brush = bottomRim)
        }
    }
    .border(1.dp, borderGradient, shape)

/**
 * Celda Bento Liquid Glass minimalista: cristal puro con refracción cromática ultra-delicada
 * (sin saturar la tarjeta) y soporte para borde semántico (p. ej. Semáforo de Pizarra).
 */
fun Modifier.glassBentoCard(
    accentColor: Color = IosColors.SystemBlue,
    isLocked: Boolean = false,
    highlightBorderColor: Color? = null,
    shape: Shape = RoundedCornerShape(IosDimensions.BentoCornerRadius),
    elevation: Dp = if (isLocked) 0.dp else 6.dp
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
        val dark = IosColors.isDark
        val bodyBrush = when {
            isLocked && dark -> Brush.linearGradient(
                colors = listOf(Color(0x12FFFFFF), Color(0x0AFFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            isLocked && !dark -> Brush.linearGradient(
                colors = listOf(Color(0x78FFFFFF), Color(0x54EDF4FC)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            dark -> Brush.linearGradient(
                colors = listOf(
                    Color(0x24FFFFFF),
                    Color(0x14D6E8FF),
                    Color(0x0E9CC0F0)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color(0xC2FFFFFF),
                    Color(0x94F8FBFF),
                    Color(0x82ECF4FE)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }

        val subtleRefraction = if (isLocked) null else Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = if (dark) 0.14f else 0.08f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.14f, size.height * 0.14f),
            radius = maxOf(size.width, size.height) * 0.78f
        )

        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(
                    when {
                        isLocked && dark -> 0x0FFFFFFF
                        isLocked -> 0x29FFFFFF
                        dark -> 0x24FFFFFF
                        else -> 0x69FFFFFF
                    }
                ),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.34f
        )

        val bottomRim = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(if (dark) 0x38000000 else 0x0A153052)
            ),
            startY = size.height * 0.82f,
            endY = size.height
        )

        onDrawBehind {
            drawRect(brush = bodyBrush)
            if (subtleRefraction != null) {
                drawRect(brush = subtleRefraction)
            }
            drawRect(brush = topMeniscus)
            drawRect(brush = bottomRim)
        }
    }
    .then(
        when {
            highlightBorderColor != null -> Modifier.border(1.8.dp, highlightBorderColor, shape)
            isLocked -> Modifier.border(0.8.dp, IosColors.GlassSubtleBorderGradient, shape)
            else -> Modifier.border(1.dp, IosColors.GlassStrongBorderGradient, shape)
        }
    )

/**
 * Tarjeta Hero Liquid Glass minimalista: mantiene el ADN cristalino del Bento Grid
 * con una refracción azulada luminosa en lugar de un bloque sólido opaco.
 */
fun Modifier.glassHeroCard(
    accentStart: Color = IosColors.SystemBlue,
    accentEnd: Color = IosColors.SystemIndigo,
    isLocked: Boolean = false,
    shape: Shape = RoundedCornerShape(IosDimensions.BentoCornerRadius)
): Modifier = this
    .then(
        if (!isLocked) {
            Modifier.shadow(
                elevation = 8.dp,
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
        val dark = IosColors.isDark
        val bodyBrush = when {
            isLocked && dark -> Brush.linearGradient(
                colors = listOf(Color(0x12FFFFFF), Color(0x0AFFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            isLocked && !dark -> Brush.linearGradient(
                colors = listOf(Color(0x78FFFFFF), Color(0x54EDF4FC)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            dark -> Brush.linearGradient(
                colors = listOf(
                    accentStart.copy(alpha = 0.28f),
                    Color(0x1CFFFFFF),
                    accentEnd.copy(alpha = 0.20f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color(0xDBFFFFFF),
                    Color(0xB8F0F7FF),
                    Color(0xA6DFEEFF)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }

        val refractiveAura = if (isLocked) null else Brush.radialGradient(
            colors = listOf(
                accentStart.copy(alpha = if (dark) 0.30f else 0.16f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.90f, size.height * 0.15f),
            radius = size.width * 0.72f
        )

        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(if (dark) 0x29FFFFFF else 0x78FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.38f
        )

        val bottomRim = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(if (dark) 0x3D000000 else 0x0D143054)
            ),
            startY = size.height * 0.80f,
            endY = size.height
        )

        onDrawBehind {
            drawRect(brush = bodyBrush)
            if (refractiveAura != null) {
                drawRect(brush = refractiveAura)
            }
            drawRect(brush = topMeniscus)
            drawRect(brush = bottomRim)
        }
    }
    .border(
        width = 1.dp,
        brush = if (isLocked) {
            IosColors.GlassSubtleBorderGradient
        } else if (IosColors.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x6BFFFFFF),
                    accentStart.copy(alpha = 0.32f),
                    Color(0x17FFFFFF),
                    Color(0x3DFFFFFF)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    accentStart.copy(alpha = 0.24f),
                    Color(0x4DFFFFFF),
                    Color(0xBAFFFFFF)
                )
            )
        },
        shape = shape
    )

/**
 * Botón CTA Liquid Glass translúcido con brillo especular superior.
 */
fun Modifier.glassTintedButton(
    accentStart: Color,
    accentEnd: Color,
    shape: Shape = RoundedCornerShape(IosDimensions.ButtonCornerRadius)
): Modifier = this
    .shadow(
        elevation = 6.dp,
        shape = shape,
        ambientColor = accentEnd.copy(alpha = 0.26f),
        spotColor = accentEnd.copy(alpha = 0.20f)
    )
    .clip(shape)
    .drawWithCache {
        val tintedBody = Brush.linearGradient(
            colors = listOf(
                accentStart.copy(alpha = 0.94f),
                accentEnd.copy(alpha = 0.90f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(0x45FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.44f
        )
        onDrawBehind {
            drawRect(brush = tintedBody)
            drawRect(brush = topMeniscus)
        }
    }
    .border(
        width = 0.9.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xADFFFFFF),
                Color(0x2EFFFFFF),
                Color(0x52FFFFFF)
            )
        ),
        shape = shape
    )

/**
 * Superficie Glass sutil para pills, separadores o estados secundarios.
 */
fun Modifier.glassSubtleCard(
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color? = null
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val dark = IosColors.isDark
        val bodyBrush = if (dark) {
            Brush.linearGradient(
                colors = listOf(Color(0x16FFFFFF), Color(0x0BFFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0x80FFFFFF), Color(0x59EEF6FF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }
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
