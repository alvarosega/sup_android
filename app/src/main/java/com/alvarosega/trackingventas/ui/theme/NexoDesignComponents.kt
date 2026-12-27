package com.alvarosega.trackingventas.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Iconografía vectorial minimalista propia de NEXO by TDB (trazos limpios, sin peso extra en APK).
 */
enum class NexoGlyph {
    VISITAS,
    PIZARRA,
    AVANCE_MENSUAL,
    ALTAS,
    RECHAZOS,
    PRECIOS,
    INNOVACIONES,
    EYE_OPEN,
    EYE_CLOSED,
    ADD_CLIENT,
    EDIT_CLIENT,
    HISTORY,
    SUN,
    MOON
}

@Composable
fun NexoVectorGlyph(
    glyph: NexoGlyph,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.defaultMinSize(22.dp)) {
        val w = size.width
        val h = size.height
        val strokePx = (w * 0.082f).coerceAtLeast(1.6.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            NexoGlyph.VISITAS -> {
                val pinPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.80f)
                    cubicTo(w * 0.50f, h * 0.80f, w * 0.21f, h * 0.56f, w * 0.21f, h * 0.37f)
                    cubicTo(w * 0.21f, h * 0.20f, w * 0.34f, h * 0.11f, w * 0.50f, h * 0.11f)
                    cubicTo(w * 0.66f, h * 0.11f, w * 0.79f, h * 0.20f, w * 0.79f, h * 0.37f)
                    cubicTo(w * 0.79f, h * 0.56f, w * 0.50f, h * 0.80f, w * 0.50f, h * 0.80f)
                    close()
                }
                drawPath(path = pinPath, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = w * 0.095f,
                    center = Offset(w * 0.50f, h * 0.37f),
                    style = stroke
                )
                drawLine(
                    color = tint.copy(alpha = 0.60f),
                    start = Offset(w * 0.26f, h * 0.90f),
                    end = Offset(w * 0.74f, h * 0.90f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.PIZARRA -> {
                drawLine(
                    color = tint.copy(alpha = 0.70f),
                    start = Offset(w * 0.14f, h * 0.86f),
                    end = Offset(w * 0.86f, h * 0.86f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.54f),
                    size = Size(w * 0.14f, h * 0.23f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.43f, h * 0.36f),
                    size = Size(w * 0.14f, h * 0.41f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.66f, h * 0.18f),
                    size = Size(w * 0.14f, h * 0.59f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke
                )
            }

            NexoGlyph.AVANCE_MENSUAL -> {
                val trend = Path().apply {
                    moveTo(w * 0.16f, h * 0.72f)
                    lineTo(w * 0.40f, h * 0.48f)
                    lineTo(w * 0.56f, h * 0.60f)
                    lineTo(w * 0.84f, h * 0.26f)
                }
                drawPath(path = trend, color = tint, style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.66f, h * 0.26f)
                    lineTo(w * 0.84f, h * 0.26f)
                    lineTo(w * 0.84f, h * 0.44f)
                }
                drawPath(path = arrow, color = tint, style = stroke)
                drawLine(
                    color = tint.copy(alpha = 0.55f),
                    start = Offset(w * 0.14f, h * 0.84f),
                    end = Offset(w * 0.86f, h * 0.84f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.ALTAS -> {
                val awningPath = Path().apply {
                    moveTo(w * 0.15f, h * 0.38f)
                    lineTo(w * 0.23f, h * 0.18f)
                    lineTo(w * 0.77f, h * 0.18f)
                    lineTo(w * 0.85f, h * 0.38f)
                    close()
                }
                drawPath(awningPath, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.21f, h * 0.38f),
                    end = Offset(w * 0.21f, h * 0.82f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.21f, h * 0.82f),
                    end = Offset(w * 0.54f, h * 0.82f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.79f, h * 0.38f),
                    end = Offset(w * 0.79f, h * 0.52f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.74f, h * 0.63f),
                    end = Offset(w * 0.74f, h * 0.87f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.62f, h * 0.75f),
                    end = Offset(w * 0.86f, h * 0.75f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.RECHAZOS -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.17f, h * 0.20f),
                    size = Size(w * 0.66f, h * 0.62f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.34f),
                    end = Offset(w * 0.50f, h * 0.54f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = tint,
                    radius = strokePx * 0.58f,
                    center = Offset(w * 0.50f, h * 0.68f)
                )
            }

            NexoGlyph.PRECIOS -> {
                val tagPath = Path().apply {
                    moveTo(w * 0.17f, h * 0.17f)
                    lineTo(w * 0.52f, h * 0.17f)
                    lineTo(w * 0.85f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.85f)
                    lineTo(w * 0.17f, h * 0.52f)
                    close()
                }
                drawPath(tagPath, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = w * 0.06f,
                    center = Offset(w * 0.35f, h * 0.35f)
                )
            }

            NexoGlyph.INNOVACIONES -> {
                val hex = Path().apply {
                    moveTo(w * 0.50f, h * 0.13f)
                    lineTo(w * 0.83f, h * 0.31f)
                    lineTo(w * 0.83f, h * 0.69f)
                    lineTo(w * 0.50f, h * 0.87f)
                    lineTo(w * 0.17f, h * 0.69f)
                    lineTo(w * 0.17f, h * 0.31f)
                    close()
                }
                drawPath(hex, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.17f, h * 0.31f),
                    end = Offset(w * 0.50f, h * 0.50f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.83f, h * 0.31f),
                    end = Offset(w * 0.50f, h * 0.50f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.50f, h * 0.87f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.EYE_OPEN -> {
                val eyePath = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    cubicTo(w * 0.25f, h * 0.25f, w * 0.75f, h * 0.25f, w * 0.90f, h * 0.50f)
                    cubicTo(w * 0.75f, h * 0.75f, w * 0.25f, h * 0.75f, w * 0.10f, h * 0.50f)
                    close()
                }
                drawPath(eyePath, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = w * 0.11f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
            }

            NexoGlyph.EYE_CLOSED -> {
                val eyePath = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    cubicTo(w * 0.25f, h * 0.25f, w * 0.75f, h * 0.25f, w * 0.90f, h * 0.50f)
                    cubicTo(w * 0.75f, h * 0.75f, w * 0.25f, h * 0.75f, w * 0.10f, h * 0.50f)
                    close()
                }
                drawPath(eyePath, color = tint.copy(alpha = 0.65f), style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.18f, h * 0.82f),
                    end = Offset(w * 0.82f, h * 0.18f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.ADD_CLIENT -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.34f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.35f),
                    end = Offset(w * 0.50f, h * 0.65f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.35f, h * 0.50f),
                    end = Offset(w * 0.65f, h * 0.50f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.EDIT_CLIENT -> {
                val pencil = Path().apply {
                    moveTo(w * 0.20f, h * 0.80f)
                    lineTo(w * 0.25f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.17f)
                    lineTo(w * 0.83f, h * 0.32f)
                    lineTo(w * 0.40f, h * 0.75f)
                    close()
                }
                drawPath(pencil, color = tint, style = stroke)
            }

            NexoGlyph.HISTORY -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.34f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.31f),
                    end = Offset(w * 0.50f, h * 0.52f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.52f),
                    end = Offset(w * 0.65f, h * 0.60f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.SUN -> {
                val c = Offset(w * 0.50f, h * 0.50f)
                drawCircle(
                    color = tint,
                    radius = w * 0.20f,
                    center = c,
                    style = stroke
                )
                val innerR = w * 0.32f
                val outerR = w * 0.42f
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0)
                    val dx = cos(rad).toFloat()
                    val dy = sin(rad).toFloat()
                    drawLine(
                        color = tint,
                        start = Offset(c.x + dx * innerR, c.y + dy * innerR),
                        end = Offset(c.x + dx * outerR, c.y + dy * outerR),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }

            NexoGlyph.MOON -> {
                val moonPath = Path().apply {
                    moveTo(w * 0.60f, h * 0.16f)
                    cubicTo(w * 0.34f, h * 0.18f, w * 0.17f, h * 0.40f, w * 0.22f, h * 0.64f)
                    cubicTo(w * 0.27f, h * 0.84f, w * 0.50f, h * 0.92f, w * 0.72f, h * 0.80f)
                    cubicTo(w * 0.77f, h * 0.77f, w * 0.81f, h * 0.73f, w * 0.84f, h * 0.68f)
                    cubicTo(w * 0.64f, h * 0.70f, w * 0.48f, h * 0.56f, w * 0.48f, h * 0.38f)
                    cubicTo(w * 0.48f, h * 0.29f, w * 0.53f, h * 0.21f, w * 0.60f, h * 0.16f)
                    close()
                }
                drawPath(path = moonPath, color = tint, style = stroke)
            }
        }
    }
}

/**
 * Marca minimalista "NEXO by TDB".
 */
@Composable
fun NexoBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (compact) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "NEXO",
                style = TextStyle(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    color = IosColors.LabelPrimary,
                    letterSpacing = 3.sp
                )
            )
            Text(
                text = "by TDB",
                modifier = Modifier.padding(bottom = 2.dp),
                style = TextStyle(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosColors.LabelTertiary,
                    letterSpacing = 0.4.sp
                )
            )
        }
    } else {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "NEXO",
                style = TextStyle(
                    fontSize = 33.sp,
                    fontWeight = FontWeight.Black,
                    color = IosColors.LabelPrimary,
                    letterSpacing = 6.sp
                )
            )
            Text(
                text = "by TDB",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosColors.LabelTertiary,
                    letterSpacing = 2.2.sp
                )
            )
        }
    }
}

/**
 * Botón circular Liquid Glass minimalista para alternar Modo Claro / Modo Oscuro.
 */
@Composable
fun NexoThemeToggleButton(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    val controller = LocalNexoThemeController.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "theme_toggle_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .glassPillButton(shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = controller.onToggleDark
            ),
        contentAlignment = Alignment.Center
    ) {
        NexoVectorGlyph(
            glyph = if (controller.isDark) NexoGlyph.SUN else NexoGlyph.MOON,
            tint = if (controller.isDark) Color(0xFFFFD36E) else IosColors.LabelPrimary,
            modifier = Modifier.size(17.dp)
        )
    }
}

/**
 * Cápsula flotante Liquid Glass (estilo barra de controles iOS 26) con borde hairline `0.45.dp`.
 */
@Composable
fun NexoGlassActionCapsule(
    isDark: Boolean,
    isSyncing: Boolean,
    onToggleTheme: () -> Unit,
    onSyncClick: () -> Unit,
    onLogoutClick: () -> Unit,
    syncIcon: ImageVector,
    logoutIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(38.dp)
            .glassPillButton(shape = RoundedCornerShape(50))
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleTheme),
            contentAlignment = Alignment.Center
        ) {
            NexoVectorGlyph(
                glyph = if (isDark) NexoGlyph.SUN else NexoGlyph.MOON,
                tint = if (isDark) Color(0xFFFFD36E) else IosColors.LabelPrimary,
                modifier = Modifier.size(16.dp)
            )
        }

        Box(
            modifier = Modifier
                .width(0.45.dp)
                .height(14.dp)
                .background(IosColors.BorderSubtle)
        )

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(enabled = !isSyncing, onClick = onSyncClick),
            contentAlignment = Alignment.Center
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    color = IosColors.SystemBlue,
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 1.8.dp
                )
            } else {
                Icon(
                    imageVector = syncIcon,
                    contentDescription = "Actualizar día",
                    tint = IosColors.LabelPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .width(0.45.dp)
                .height(14.dp)
                .background(IosColors.BorderSubtle)
        )

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onLogoutClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = logoutIcon,
                contentDescription = "Cerrar Sesión",
                tint = IosColors.SystemRed.copy(alpha = 0.85f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/**
 * Botón píldora Liquid Glass reutilizable (translúcido puro o con tinte sutil, borde `0.45.dp`).
 */
@Composable
fun NexoGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tintColor: Color? = null,
    textColor: Color = tintColor ?: IosColors.LabelPrimary,
    leadingIcon: ImageVector? = null,
    height: Dp = 44.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "glass_pill_btn_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .height(height)
            .glassPillButton(tintColor = tintColor, shape = RoundedCornerShape(50))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) textColor else textColor.copy(alpha = 0.45f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = TextStyle(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) textColor else textColor.copy(alpha = 0.45f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Botón circular Liquid Glass con borde `0.45.dp`.
 */
@Composable
fun NexoGlassCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "glass_circle_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .glassPillButton(shape = CircleShape)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = tint,
                modifier = Modifier.size(16.dp),
                strokeWidth = 1.8.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Píldora minimalista de métrica o estado (cifras tabulares).
 */
@Composable
fun NexoStatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
    filled: Boolean = false
) {
    if (filled) {
        // Burbuja de alerta sólida estilo iOS (circular en 1 dígito, píldora en 2+ dígitos)
        Box(
            modifier = modifier
                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                .clip(RoundedCornerShape(50))
                .background(accentColor)
                .border(0.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 6.5.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ).tabular(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        return
    }

    val containerColor = accentColor.copy(alpha = if (IosColors.isDark) 0.18f else 0.11f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(5.5.dp)
                    .background(accentColor, CircleShape)
            )
        }
        Text(
            text = text,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            ).tabular(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Botón CTA principal Liquid Glass en formato píldora con menisco especular y borde `0.5.dp`.
 */
@Composable
fun NexoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentStart: Color = if (IosColors.isDark) Color(0xFF3395FF) else Color(0xFF0E7BFF),
    accentEnd: Color = if (IosColors.isDark) Color(0xFF1560D4) else Color(0xFF0052C2),
    leadingIcon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "primary_btn_scale"
    )

    val effectiveStart = if (enabled) accentStart else accentStart.copy(alpha = 0.42f)
    val effectiveEnd = if (enabled) accentEnd else accentEnd.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .height(50.dp)
            .glassTintedButton(
                accentStart = effectiveStart,
                accentEnd = effectiveEnd,
                shape = RoundedCornerShape(50)
            )
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(19.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        letterSpacing = 0.1.sp
                    )
                )
            }
        }
    }
}

/**
 * Campo de texto cristalino minimalista con borde hairline `0.45.dp`.
 */
@Composable
fun NexoGlassInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingContent: (@Composable () -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val dark = IosColors.isDark
    val shape = RoundedCornerShape(16.dp)

    val containerBg = when {
        dark && isFocused -> Color(0x21FFFFFF)
        dark -> Color(0x10FFFFFF)
        isFocused -> Color(0xB8FFFFFF)
        else -> Color(0x61FFFFFF)
    }
    val borderColor = when {
        isFocused -> IosColors.SystemBlue.copy(alpha = 0.78f)
        dark -> Color(0x24FFFFFF)
        else -> Color(0xA6FFFFFF)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .background(containerBg)
            .border(
                width = if (isFocused) 0.9.dp else IosDimensions.GlassHairlineBorder,
                color = borderColor,
                shape = shape
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = if (isFocused) IosColors.SystemBlue else IosColors.LabelTertiary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(11.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontSize = 14.5.sp,
                        color = IosColors.LabelTertiary,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                visualTransformation = visualTransformation,
                cursorBrush = SolidColor(IosColors.SystemBlue),
                textStyle = TextStyle(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosColors.LabelPrimary
                ),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailingContent()
        }
    }
}

/**
 * Banner minimalista de cola segura offline con botón píldora Liquid Glass.
 */
@Composable
fun NexoOfflineOutboxBanner(
    pendingOutboxCount: Int,
    failedValidationCount: Int,
    onOpenDetails: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasValidationErrors = failedValidationCount > 0
    val accentColor = if (hasValidationErrors) IosColors.SystemRed else IosColors.SystemAmber
    val labelText = when {
        pendingOutboxCount > 0 && failedValidationCount > 0 ->
            "$pendingOutboxCount pendientes · $failedValidationCount error"
        pendingOutboxCount == 1 -> "1 registro pendiente"
        pendingOutboxCount > 1 -> "$pendingOutboxCount registros pendientes"
        failedValidationCount == 1 -> "1 error de validación"
        else -> "$failedValidationCount errores de validación"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(22.dp))
            .border(0.6.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .clickable { onOpenDetails() }
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(accentColor, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = labelText,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelPrimary
                    ).tabular(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Cola segura 1 a 1",
                    style = TextStyle(
                        fontSize = 11.sp,
                        color = IosColors.LabelTertiary
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        NexoGlassButton(
            text = if (pendingOutboxCount > 0) "Sincronizar" else "Revisar",
            tintColor = accentColor,
            height = 34.dp,
            onClick = { if (pendingOutboxCount > 0) onSyncNow() else onOpenDetails() }
        )
    }
}

/**
 * Tarjeta Hero Bento Liquid Glass con botón píldora cristalino táctil integrado.
 */
@Composable
fun NexoBentoHeroTile(
    title: String,
    glyph: NexoGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    badgeText: String? = null,
    isLocked: Boolean = false,
    footerContent: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "bento_hero_scale"
    )

    val effectiveAccent = if (isLocked) IosColors.LabelTertiary else IosColors.SystemBlue

    Column(
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .glassHeroCard(
                accentStart = IosColors.SystemBlue,
                accentEnd = IosColors.SystemIndigo,
                isLocked = isLocked
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                NexoVectorGlyph(
                    glyph = glyph,
                    tint = effectiveAccent,
                    modifier = Modifier.size(26.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            style = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLocked) IosColors.LabelSecondary else IosColors.LabelPrimary,
                                letterSpacing = (-0.3).sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!badgeText.isNullOrBlank()) {
                            NexoStatusPill(
                                text = badgeText,
                                accentColor = effectiveAccent,
                                showDot = false
                            )
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = IosColors.LabelSecondary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isLocked) {
                Spacer(modifier = Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = IosColors.LabelTertiary,
                    modifier = Modifier.size(16.dp)
                )
            } else if (!actionLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                // Botón píldora Liquid Glass táctil dentro del Hero (opcional)
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .glassPillButton(tintColor = IosColors.SystemBlue, shape = RoundedCornerShape(50))
                        .padding(start = 13.dp, end = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.SystemBlue
                        )
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = IosColors.SystemBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (footerContent != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IosDimensions.GlassHairlineBorder)
                    .background(IosColors.BorderSubtle)
            )
            footerContent()
        }
    }
}

/**
 * Celda modular Bento Grid ultra-minimalista: ícono limpio directo sobre el cristal
 * (sin cajas interiores), borde hairline `0.45.dp` y subtítulo opcional.
 */
@Composable
fun NexoBentoTile(
    title: String,
    glyph: NexoGlyph,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color = accentColor,
    badgeFilled: Boolean = false,
    highlightBorderColor: Color? = null,
    isLocked: Boolean = false,
    isWide: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "bento_tile_scale"
    )

    val effectiveIconTint = if (isLocked) IosColors.LabelTertiary else accentColor

    if (isWide) {
        Row(
            modifier = modifier
                .scale(scale)
                .fillMaxWidth()
                .glassBentoCard(
                    accentColor = accentColor,
                    isLocked = isLocked,
                    highlightBorderColor = highlightBorderColor
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NexoVectorGlyph(
                glyph = glyph,
                tint = effectiveIconTint,
                modifier = Modifier.size(24.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLocked) IosColors.LabelSecondary else IosColors.LabelPrimary,
                        letterSpacing = (-0.25).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = IosColors.LabelTertiary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val showAlertBubble = !badgeText.isNullOrBlank() && badgeFilled
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showAlertBubble) {
                    NexoStatusPill(
                        text = badgeText,
                        accentColor = badgeColor,
                        showDot = false,
                        filled = true
                    )
                }
                if (isLocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = IosColors.LabelTertiary,
                        modifier = Modifier.size(15.dp)
                    )
                } else if (!showAlertBubble && !badgeText.isNullOrBlank()) {
                    NexoStatusPill(
                        text = badgeText,
                        accentColor = badgeColor,
                        showDot = false,
                        filled = false
                    )
                } else if (!showAlertBubble) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .glassPillButton(shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = IosColors.LabelSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .scale(scale)
                .defaultMinSize(minHeight = if (subtitle.isNullOrBlank()) 112.dp else 132.dp)
                .glassBentoCard(
                    accentColor = accentColor,
                    isLocked = isLocked,
                    highlightBorderColor = highlightBorderColor
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NexoVectorGlyph(
                    glyph = glyph,
                    tint = effectiveIconTint,
                    modifier = Modifier.size(24.dp)
                )

                val showAlertBubble = !badgeText.isNullOrBlank() && badgeFilled
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showAlertBubble) {
                        NexoStatusPill(
                            text = badgeText,
                            accentColor = badgeColor,
                            showDot = false,
                            filled = true
                        )
                    }
                    if (isLocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = IosColors.LabelTertiary.copy(alpha = 0.75f),
                            modifier = Modifier.size(14.dp)
                        )
                    } else if (!showAlertBubble && !badgeText.isNullOrBlank()) {
                        NexoStatusPill(
                            text = badgeText,
                            accentColor = badgeColor,
                            showDot = false,
                            filled = false
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLocked) IosColors.LabelSecondary else IosColors.LabelPrimary,
                        letterSpacing = (-0.25).sp,
                        lineHeight = 19.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = IosColors.LabelTertiary,
                            lineHeight = 15.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Barra superior Liquid Glass unificada para pantallas internas.
 */
@Composable
fun NexoTopBar(
    title: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        NexoGlassCircleButton(
            onClick = onNavigateBack,
            contentDescription = "Volver",
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            tint = IosColors.LabelPrimary,
            size = 38.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IosColors.LabelPrimary,
                    letterSpacing = (-0.3).sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = IosColors.LabelTertiary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = actions
        )
    }
}
