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
 * Principios ópticos:
 * - Sin `Modifier.shadow` sobre vidrio translúcido (evita el sangrado gris debajo del cristal).
 * - Bordes hairline ultra-finos (`0.45.dp`) con refracción Fresnel de 4 paradas.
 * - Translucidez real con menisco especular superior y rebote cáustico inferior.
 */
object IosColors {
    var isDark by mutableStateOf(false)
        internal set

    // Fondo base
    val BackgroundGradientStart: Color
        get() = if (isDark) Color(0xFF040812) else Color(0xFFEDF5FF)
    val BackgroundGradientEnd: Color
        get() = if (isDark) Color(0xFF0A1B36) else Color(0xFFA7D4FA)

    val BackgroundGrouped: Color
        get() = if (isDark) Color(0xFF060B16) else Color(0xFFECF4FD)

    val BackgroundMesh: Brush
        get() = Brush.linearGradient(
            colors = listOf(BackgroundGradientStart, BackgroundGradientEnd),
            start = Offset(0f, 0f),
            end = Offset(900f, 1300f)
        )

    // Superficies cristalinas translúcidas
    val CardSurface: Color
        get() = if (isDark) Color(0x18FFFFFF) else Color(0x66FFFFFF)
    val CardSurfaceGlass: Color
        get() = if (isDark) Color(0x12FFFFFF) else Color(0x4DFFFFFF)
    val CardSurfaceStrong: Color
        get() = if (isDark) Color(0x26FFFFFF) else Color(0xADFFFFFF)
    val CardSurfaceSubtle: Color
        get() = if (isDark) Color(0x0DFFFFFF) else Color(0x38FFFFFF)
    val BarSurfaceGlass: Color
        get() = if (isDark) Color(0xB8091222) else Color(0x99FFFFFF)
    val DialogGlassSurface: Color
        get() = if (isDark) Color(0xEB0C1628) else Color(0xEBEEF6FF)

    val BorderSeparator: Color
        get() = if (isDark) Color(0x29FFFFFF) else Color(0x9EFFFFFF)
    val BorderSubtle: Color
        get() = if (isDark) Color(0x1FFFFFFF) else Color(0x1A0B1D36)

    // Acentos nítidos y contenidos
    val SystemBlue: Color
        get() = if (isDark) Color(0xFF54A8FF) else Color(0xFF006BE6)
    val SystemBlueDark: Color
        get() = if (isDark) Color(0xFF8CC7FF) else Color(0xFF004CA6)
    val SystemBlueLight: Color
        get() = if (isDark) Color(0x2454A8FF) else Color(0x1A006BE6)

    val SystemGreen: Color
        get() = if (isDark) Color(0xFF34D678) else Color(0xFF0E9B4C)
    val SystemGreenDark: Color
        get() = if (isDark) Color(0xFF70EB9F) else Color(0xFF097538)
    val SystemGreenLight: Color
        get() = if (isDark) Color(0x2234D678) else Color(0x1A0E9B4C)

    val SystemRed: Color
        get() = if (isDark) Color(0xFFFF665E) else Color(0xFFDE2E26)
    val SystemRedDark: Color
        get() = if (isDark) Color(0xFFFF928D) else Color(0xFFB51E17)
    val SystemRedLight: Color
        get() = if (isDark) Color(0x24FF665E) else Color(0x1ADE2E26)

    val SystemOrange: Color
        get() = if (isDark) Color(0xFFFFAA44) else Color(0xFFDD7300)
    val SystemOrangeDark: Color
        get() = if (isDark) Color(0xFFFFC57C) else Color(0xFFB35A00)
    val SystemOrangeLight: Color
        get() = if (isDark) Color(0x24FFAA44) else Color(0x1ADD7300)

    val SystemAmber: Color
        get() = SystemOrange
    val SystemAmberLight: Color
        get() = SystemOrangeLight

    val SystemPurple: Color
        get() = if (isDark) Color(0xFFA986FF) else Color(0xFF6B39DE)
    val SystemPurpleDark: Color
        get() = if (isDark) Color(0xFFC8B0FF) else Color(0xFF4F22B8)
    val SystemPurpleLight: Color
        get() = if (isDark) Color(0x24A986FF) else Color(0x1A6B39DE)

    val SystemTeal: Color
        get() = if (isDark) Color(0xFF2ED8C3) else Color(0xFF0A8D82)
    val SystemTealDark: Color
        get() = if (isDark) Color(0xFF74EBDD) else Color(0xFF076C63)
    val SystemTealLight: Color
        get() = if (isDark) Color(0x222ED8C3) else Color(0x1A0A8D82)

    val SystemIndigo: Color
        get() = if (isDark) Color(0xFF8590FF) else Color(0xFF4C44E3)
    val SystemIndigoDark: Color
        get() = if (isDark) Color(0xFFAAB4FF) else Color(0xFF352EA1)
    val SystemIndigoLight: Color
        get() = if (isDark) Color(0x228590FF) else Color(0x1A4C44E3)

    // Tipografía de alto contraste sobre vidrio translúcido
    val LabelPrimary: Color
        get() = if (isDark) Color(0xFFF5F9FF) else Color(0xFF071122)
    val LabelSecondary: Color
        get() = if (isDark) Color(0xFFA5B5CC) else Color(0xFF3F5168)
    val LabelTertiary: Color
        get() = if (isDark) Color(0xFF7689A6) else Color(0xFF5D708A)
    val FillQuaternary: Color
        get() = if (isDark) Color(0x17FFFFFF) else Color(0x3DFFFFFF)

    // Gradientes vivos para CTAs
    val BlueGradient: Brush
        get() = Brush.linearGradient(
            if (isDark) listOf(Color(0xFF3A9BFF), Color(0xFF1462D4))
            else listOf(Color(0xFF1482FF), Color(0xFF0055C4))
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

    // Capas base de vidrio
    val GlassCardGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x21FFFFFF), Color(0x0CCCE3FF))
            } else {
                listOf(Color(0x75FFFFFF), Color(0x3DF0F7FF))
            }
        )

    val GlassFloatingGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0xD60E192C), Color(0xBD091221))
            } else {
                listOf(Color(0xD1FFFFFF), Color(0xA6ECF5FD))
            }
        )

    val GlassSubtleGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x12FFFFFF), Color(0x07FFFFFF))
            } else {
                listOf(Color(0x4DFFFFFF), Color(0x29EEF6FF))
            }
        )

    // Bordes Fresnel ultra-finos (4 paradas: destello sup-izq -> aire -> rebote inf-der)
    val GlassBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0x52FFFFFF),
                    Color(0x12FFFFFF),
                    Color(0x05FFFFFF),
                    Color(0x29FFFFFF)
                )
            } else {
                listOf(
                    Color(0xE8FFFFFF),
                    Color(0x42FFFFFF),
                    Color(0x14FFFFFF),
                    Color(0x75FFFFFF)
                )
            }
        )

    val GlassSubtleBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0x2EFFFFFF), Color(0x08FFFFFF), Color(0x17FFFFFF))
            } else {
                listOf(Color(0x8CFFFFFF), Color(0x21FFFFFF), Color(0x3DFFFFFF))
            }
        )

    val GlassStrongBorderGradient: Brush
        get() = Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    Color(0x6BFFFFFF),
                    Color(0x1AFFFFFF),
                    Color(0x08FFFFFF),
                    Color(0x36FFFFFF)
                )
            } else {
                listOf(
                    Color(0xFAFFFFFF),
                    Color(0x59FFFFFF),
                    Color(0x1FFFFFFF),
                    Color(0x94FFFFFF)
                )
            }
        )
}

object IosDimensions {
    val CardCornerRadius = 24.dp
    val BentoCornerRadius = 26.dp
    val DialogCornerRadius = 28.dp
    val ButtonCornerRadius = 50.dp
    val BadgeCornerRadius = 50.dp
    val GlassHairlineBorder = 0.45.dp
}

/**
 * Lienzo luminoso de profundidad líquida (Aurora Perla en claro, Aurora Obsidiana en oscuro):
 * aporta gradientes suaves de luz detrás del cristal para que la translucidez cobre vida real.
 */
fun Modifier.appGlassBackground(angleDegrees: Float = 148f): Modifier = this.drawWithCache {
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
                Color(0xFF040812),
                Color(0xFF091428),
                Color(0xFF0B1F3D)
            ),
            start = start,
            end = end
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFF0F7FF),
                Color(0xFFCDE6FD),
                Color(0xFF9ACCF8)
            ),
            start = start,
            end = end
        )
    }

    val topLeftPearl = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x21FFFFFF), Color(0x00FFFFFF))
        } else {
            listOf(Color(0xFAFFFFFF), Color(0x00FFFFFF))
        },
        center = Offset(size.width * 0.12f, size.height * 0.05f),
        radius = size.width * 0.88f
    )
    val topRightSapphire = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x521E72FF), Color(0x001E72FF))
        } else {
            listOf(Color(0x47288BFF), Color(0x00288BFF))
        },
        center = Offset(size.width * 0.92f, size.height * 0.18f),
        radius = size.width * 0.86f
    )
    val midLeftIris = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x3D5B42E0), Color(0x005B42E0))
        } else {
            listOf(Color(0x336C7CFF), Color(0x006C7CFF))
        },
        center = Offset(size.width * 0.06f, size.height * 0.54f),
        radius = size.width * 0.84f
    )
    val bottomRightCyan = Brush.radialGradient(
        colors = if (dark) {
            listOf(Color(0x450699CC), Color(0x000699CC))
        } else {
            listOf(Color(0x4200A6EB), Color(0x0000A6EB))
        },
        center = Offset(size.width * 0.90f, size.height * 0.88f),
        radius = size.width * 0.90f
    )

    onDrawBehind {
        drawRect(brush = baseGradient)
        drawRect(brush = topLeftPearl)
        drawRect(brush = topRightSapphire)
        drawRect(brush = midLeftIris)
        drawRect(brush = bottomRightCyan)
    }
}

/**
 * Cristal líquido puro: alta translucidez, destello curvo de menisco, reflejo cáustico
 * diagonal y borde hairline ultra-fino (`0.45.dp`) sin sombra gris opaca.
 */
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(IosDimensions.CardCornerRadius),
    elevation: Dp = 0.dp,
    borderGradient: Brush = IosColors.GlassBorderGradient
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val dark = IosColors.isDark
        val bodyBrush = if (dark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x1FFFFFFF),
                    Color(0x0FD6E9FF),
                    Color(0x0A99C2F2)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0x78FFFFFF),
                    Color(0x4AF6FAFF),
                    Color(0x3AE6F2FE)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }
        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(if (dark) 0x26FFFFFF else 0x6BFFFFFF),
                Color(if (dark) 0x08FFFFFF else 0x17FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.42f
        )
        val topLeftCaustic = Brush.radialGradient(
            colors = listOf(
                Color(if (dark) 0x1FFFFFFF else 0x5EFFFFFF),
                Color.Transparent
            ),
            center = Offset(size.width * 0.14f, size.height * 0.04f),
            radius = maxOf(size.width, size.height) * 0.62f
        )
        val bottomBounce = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(if (dark) 0x14FFFFFF else 0x2EFFFFFF)
            ),
            startY = size.height * 0.84f,
            endY = size.height
        )
        onDrawBehind {
            drawRect(brush = bodyBrush)
            drawRect(brush = topMeniscus)
            drawRect(brush = topLeftCaustic)
            drawRect(brush = bottomBounce)
        }
    }
    .border(IosDimensions.GlassHairlineBorder, borderGradient, shape)

/**
 * Celda Bento Liquid Glass: cristal limpio ultra-translúcido con borde hairline `0.45.dp`
 * (y borde semántico fino `1.1.dp` cuando aplica Semáforo).
 */
fun Modifier.glassBentoCard(
    accentColor: Color = IosColors.SystemBlue,
    isLocked: Boolean = false,
    highlightBorderColor: Color? = null,
    shape: Shape = RoundedCornerShape(IosDimensions.BentoCornerRadius),
    elevation: Dp = 0.dp
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val dark = IosColors.isDark
        val bodyBrush = when {
            isLocked && dark -> Brush.linearGradient(
                colors = listOf(Color(0x0EFFFFFF), Color(0x06FFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            isLocked && !dark -> Brush.linearGradient(
                colors = listOf(Color(0x4AFFFFFF), Color(0x2BECF4FC)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            dark -> Brush.linearGradient(
                colors = listOf(
                    Color(0x21FFFFFF),
                    Color(0x10D9ECFF),
                    Color(0x0A9EC4F5)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color(0x7DFFFFFF),
                    Color(0x4CF5FAFF),
                    Color(0x3AE6F2FE)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }

        val liquidRefraction = if (isLocked) null else Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = if (dark) 0.16f else 0.09f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.14f, size.height * 0.12f),
            radius = maxOf(size.width, size.height) * 0.80f
        )

        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(
                    when {
                        isLocked && dark -> 0x0DFFFFFF
                        isLocked -> 0x26FFFFFF
                        dark -> 0x29FFFFFF
                        else -> 0x73FFFFFF
                    }
                ),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.40f
        )

        val bottomBounce = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(if (dark) 0x16FFFFFF else 0x33FFFFFF)
            ),
            startY = size.height * 0.84f,
            endY = size.height
        )

        onDrawBehind {
            drawRect(brush = bodyBrush)
            if (liquidRefraction != null) {
                drawRect(brush = liquidRefraction)
            }
            drawRect(brush = topMeniscus)
            drawRect(brush = bottomBounce)
        }
    }
    .then(
        when {
            highlightBorderColor != null -> Modifier.border(1.1.dp, highlightBorderColor.copy(alpha = 0.85f), shape)
            isLocked -> Modifier.border(IosDimensions.GlassHairlineBorder, IosColors.GlassSubtleBorderGradient, shape)
            else -> Modifier.border(IosDimensions.GlassHairlineBorder, IosColors.GlassStrongBorderGradient, shape)
        }
    )

/**
 * Tarjeta Hero Liquid Glass: cristal puro con refracción luminosa azul y canto hairline `0.5.dp`.
 */
fun Modifier.glassHeroCard(
    accentStart: Color = IosColors.SystemBlue,
    accentEnd: Color = IosColors.SystemIndigo,
    isLocked: Boolean = false,
    shape: Shape = RoundedCornerShape(IosDimensions.BentoCornerRadius)
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val dark = IosColors.isDark
        val bodyBrush = when {
            isLocked && dark -> Brush.linearGradient(
                colors = listOf(Color(0x0EFFFFFF), Color(0x06FFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            isLocked && !dark -> Brush.linearGradient(
                colors = listOf(Color(0x4AFFFFFF), Color(0x2BECF4FC)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            dark -> Brush.linearGradient(
                colors = listOf(
                    accentStart.copy(alpha = 0.24f),
                    Color(0x18FFFFFF),
                    accentEnd.copy(alpha = 0.16f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color(0x94FFFFFF),
                    Color(0x61EEF7FF),
                    Color(0x4DD9ECFF)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }

        val refractiveGlow = if (isLocked) null else Brush.radialGradient(
            colors = listOf(
                accentStart.copy(alpha = if (dark) 0.30f else 0.16f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.88f, size.height * 0.15f),
            radius = size.width * 0.72f
        )

        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(if (dark) 0x2EFFFFFF else 0x80FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.42f
        )

        val bottomBounce = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(if (dark) 0x1AFFFFFF else 0x38FFFFFF)
            ),
            startY = size.height * 0.82f,
            endY = size.height
        )

        onDrawBehind {
            drawRect(brush = bodyBrush)
            if (refractiveGlow != null) {
                drawRect(brush = refractiveGlow)
            }
            drawRect(brush = topMeniscus)
            drawRect(brush = bottomBounce)
        }
    }
    .border(
        width = 0.5.dp,
        brush = if (isLocked) {
            IosColors.GlassSubtleBorderGradient
        } else {
            IosColors.GlassStrongBorderGradient
        },
        shape = shape
    )

/**
 * Botón Liquid Glass translúcido con tinte vivo, brillo de lente convexa y borde `0.5.dp`.
 */
fun Modifier.glassTintedButton(
    accentStart: Color,
    accentEnd: Color,
    shape: Shape = RoundedCornerShape(IosDimensions.ButtonCornerRadius)
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val tintedBody = Brush.linearGradient(
            colors = listOf(
                accentStart.copy(alpha = 0.82f),
                accentEnd.copy(alpha = 0.76f)
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(0x52FFFFFF),
                Color(0x14FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.48f
        )
        val bottomBounce = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0x2BFFFFFF)
            ),
            startY = size.height * 0.82f,
            endY = size.height
        )
        onDrawBehind {
            drawRect(brush = tintedBody)
            drawRect(brush = topMeniscus)
            drawRect(brush = bottomBounce)
        }
    }
    .border(
        width = 0.5.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xC7FFFFFF),
                Color(0x36FFFFFF),
                Color(0x66FFFFFF)
            )
        ),
        shape = shape
    )

/**
 * Botón píldora Liquid Glass neutro/esmerilado para acciones táctiles minimalistas.
 */
fun Modifier.glassPillButton(
    tintColor: Color? = null,
    shape: Shape = RoundedCornerShape(50)
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val dark = IosColors.isDark
        val bodyBrush = when {
            tintColor != null -> Brush.linearGradient(
                colors = listOf(
                    tintColor.copy(alpha = if (dark) 0.28f else 0.16f),
                    tintColor.copy(alpha = if (dark) 0.16f else 0.08f)
                ),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            dark -> Brush.linearGradient(
                colors = listOf(Color(0x24FFFFFF), Color(0x10FFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
            else -> Brush.linearGradient(
                colors = listOf(Color(0x8AFFFFFF), Color(0x4DFFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        }
        val topMeniscus = Brush.verticalGradient(
            colors = listOf(
                Color(if (dark) 0x2BFFFFFF else 0x73FFFFFF),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.48f
        )
        onDrawBehind {
            drawRect(brush = bodyBrush)
            drawRect(brush = topMeniscus)
        }
    }
    .border(
        width = IosDimensions.GlassHairlineBorder,
        brush = IosColors.GlassStrongBorderGradient,
        shape = shape
    )

/**
 * Superficie Glass sutil con borde hairline ultra-fino.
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
                colors = listOf(Color(0x14FFFFFF), Color(0x08FFFFFF)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0x59FFFFFF), Color(0x33EEF6FF)),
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
            Modifier.border(IosDimensions.GlassHairlineBorder, borderColor, shape)
        } else {
            Modifier.border(IosDimensions.GlassHairlineBorder, IosColors.GlassSubtleBorderGradient, shape)
        }
    )

/**
 * Superficie Glass flotante de mayor densidad sobre mapas, con borde hairline `0.5.dp`.
 */
fun Modifier.glassFloatingCard(
    shape: Shape = RoundedCornerShape(18.dp),
    borderColor: Color? = null
): Modifier = this
    .clip(shape)
    .background(IosColors.GlassFloatingGradient)
    .then(
        if (borderColor != null) {
            Modifier.border(0.5.dp, borderColor, shape)
        } else {
            Modifier.border(0.5.dp, IosColors.GlassStrongBorderGradient, shape)
        }
    )

/**
 * Barra superior/inferior translúcida con línea hairline.
 */
fun Modifier.glassBar(
    borderColor: Color = IosColors.BorderSeparator
): Modifier = this
    .background(IosColors.BarSurfaceGlass)
    .border(IosDimensions.GlassHairlineBorder, borderColor)
