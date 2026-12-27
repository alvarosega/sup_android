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
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.graphics.Brush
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

/**
 * Iconografía vectorial minimalista propia de NEXO by TDB (trazo uniforme 2dp, sin peso extra de APK).
 */
enum class NexoGlyph {
    VISITAS,
    PIZARRA,
    ALTAS,
    RECHAZOS,
    PRECIOS,
    INNOVACIONES,
    EYE_OPEN,
    EYE_CLOSED,
    ADD_CLIENT,
    EDIT_CLIENT,
    HISTORY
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
        val strokePx = (w * 0.095f).coerceAtLeast(1.8.dp.toPx())
        val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            NexoGlyph.VISITAS -> {
                // Pin de mapa con punto interior y arco de ruta inferior
                val pinPath = Path().apply {
                    moveTo(w * 0.50f, h * 0.80f)
                    cubicTo(w * 0.50f, h * 0.80f, w * 0.20f, h * 0.56f, w * 0.20f, h * 0.37f)
                    cubicTo(w * 0.20f, h * 0.20f, w * 0.33f, h * 0.10f, w * 0.50f, h * 0.10f)
                    cubicTo(w * 0.67f, h * 0.10f, w * 0.80f, h * 0.20f, w * 0.80f, h * 0.37f)
                    cubicTo(w * 0.80f, h * 0.56f, w * 0.50f, h * 0.80f, w * 0.50f, h * 0.80f)
                    close()
                }
                drawPath(path = pinPath, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = w * 0.10f,
                    center = Offset(w * 0.50f, h * 0.37f),
                    style = stroke
                )
                drawLine(
                    color = tint.copy(alpha = 0.72f),
                    start = Offset(w * 0.24f, h * 0.90f),
                    end = Offset(w * 0.76f, h * 0.90f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.PIZARRA -> {
                // Barras ascendentes de KPI + línea base
                drawLine(
                    color = tint,
                    start = Offset(w * 0.14f, h * 0.86f),
                    end = Offset(w * 0.86f, h * 0.86f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.54f),
                    size = Size(w * 0.14f, h * 0.24f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.43f, h * 0.36f),
                    size = Size(w * 0.14f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.66f, h * 0.18f),
                    size = Size(w * 0.14f, h * 0.60f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                    style = stroke
                )
            }

            NexoGlyph.ALTAS -> {
                // Tienda / cliente + signo "+"
                val awningPath = Path().apply {
                    moveTo(w * 0.14f, h * 0.38f)
                    lineTo(w * 0.22f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.18f)
                    lineTo(w * 0.86f, h * 0.38f)
                    close()
                }
                drawPath(awningPath, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.20f, h * 0.38f),
                    end = Offset(w * 0.20f, h * 0.82f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.20f, h * 0.82f),
                    end = Offset(w * 0.56f, h * 0.82f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.80f, h * 0.38f),
                    end = Offset(w * 0.80f, h * 0.52f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                // Signo "+" inferior derecho
                drawLine(
                    color = tint,
                    start = Offset(w * 0.74f, h * 0.62f),
                    end = Offset(w * 0.74f, h * 0.88f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.61f, h * 0.75f),
                    end = Offset(w * 0.87f, h * 0.75f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.RECHAZOS -> {
                // Caja / paquete con alerta de exclamación
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.20f),
                    size = Size(w * 0.68f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.34f),
                    end = Offset(w * 0.50f, h * 0.55f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = tint,
                    radius = strokePx * 0.62f,
                    center = Offset(w * 0.50f, h * 0.69f)
                )
            }

            NexoGlyph.PRECIOS -> {
                // Etiqueta comercial de precio con perforación
                val tagPath = Path().apply {
                    moveTo(w * 0.16f, h * 0.16f)
                    lineTo(w * 0.52f, h * 0.16f)
                    lineTo(w * 0.86f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.52f)
                    close()
                }
                drawPath(tagPath, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = w * 0.065f,
                    center = Offset(w * 0.34f, h * 0.34f)
                )
            }

            NexoGlyph.INNOVACIONES -> {
                // Cubo 3D isométrico (refleja catálogo 3D .glb y lanzamientos)
                val hex = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.84f, h * 0.30f)
                    lineTo(w * 0.84f, h * 0.70f)
                    lineTo(w * 0.50f, h * 0.88f)
                    lineTo(w * 0.16f, h * 0.70f)
                    lineTo(w * 0.16f, h * 0.30f)
                    close()
                }
                drawPath(hex, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.30f),
                    end = Offset(w * 0.50f, h * 0.50f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.84f, h * 0.30f),
                    end = Offset(w * 0.50f, h * 0.50f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.50f),
                    end = Offset(w * 0.50f, h * 0.88f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }

            NexoGlyph.EYE_OPEN -> {
                val eyePath = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    cubicTo(w * 0.25f, h * 0.24f, w * 0.75f, h * 0.24f, w * 0.90f, h * 0.50f)
                    cubicTo(w * 0.75f, h * 0.76f, w * 0.25f, h * 0.76f, w * 0.10f, h * 0.50f)
                    close()
                }
                drawPath(eyePath, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = w * 0.12f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
            }

            NexoGlyph.EYE_CLOSED -> {
                val eyePath = Path().apply {
                    moveTo(w * 0.10f, h * 0.50f)
                    cubicTo(w * 0.25f, h * 0.24f, w * 0.75f, h * 0.24f, w * 0.90f, h * 0.50f)
                    cubicTo(w * 0.75f, h * 0.76f, w * 0.25f, h * 0.76f, w * 0.10f, h * 0.50f)
                    close()
                }
                drawPath(eyePath, color = tint.copy(alpha = 0.75f), style = stroke)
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
                    start = Offset(w * 0.50f, h * 0.34f),
                    end = Offset(w * 0.50f, h * 0.66f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.34f, h * 0.50f),
                    end = Offset(w * 0.66f, h * 0.50f),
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
                    radius = w * 0.35f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.30f),
                    end = Offset(w * 0.50f, h * 0.52f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.52f),
                    end = Offset(w * 0.66f, h * 0.60f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Marca oficial "NEXO by TDB" con tipografía arquitectónica y píldora cristalina.
 */
@Composable
fun NexoBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 9.dp)
    ) {
        Text(
            text = "NEXO",
            style = TextStyle(
                fontSize = if (compact) 23.sp else 34.sp,
                fontWeight = FontWeight.Black,
                color = IosColors.LabelPrimary,
                letterSpacing = if (compact) 3.2.sp else 5.2.sp
            )
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(IosColors.SystemBlue.copy(alpha = 0.12f))
                .border(
                    width = 0.8.dp,
                    color = IosColors.SystemBlue.copy(alpha = 0.30f),
                    shape = RoundedCornerShape(50)
                )
                .padding(
                    horizontal = if (compact) 8.dp else 10.dp,
                    vertical = if (compact) 3.dp else 4.dp
                )
        ) {
            Text(
                text = "by TDB",
                style = TextStyle(
                    fontSize = if (compact) 10.5.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosColors.SystemBlueDark,
                    letterSpacing = 0.6.sp
                )
            )
        }
    }
}

/**
 * Botón circular Liquid Glass con micro-escala táctil y soporte de carga.
 */
@Composable
fun NexoGlassCircleButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "glass_circle_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .glassCard(shape = CircleShape, elevation = 4.dp)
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
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Píldora semántica de estado o métrica (números tabulares integrados).
 */
@Composable
fun NexoStatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
    filled: Boolean = false
) {
    val containerColor = if (filled) accentColor else accentColor.copy(alpha = 0.13f)
    val contentColor = if (filled) Color.White else accentColor
    val borderColor = if (filled) Color(0x66FFFFFF) else accentColor.copy(alpha = 0.30f)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(0.75.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.5.dp)
                    .background(contentColor, CircleShape)
            )
        }
        Text(
            text = text,
            style = TextStyle(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            ).tabular(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Botón CTA principal Liquid Glass Refinado con degradado vivo y feedback táctil.
 */
@Composable
fun NexoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentStart: Color = Color(0xFF1A8CFF),
    accentEnd: Color = Color(0xFF005ED1),
    leadingIcon: ImageVector? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !isLoading) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f),
        label = "primary_btn_scale"
    )

    val effectiveStart = if (enabled) accentStart else accentStart.copy(alpha = 0.48f)
    val effectiveEnd = if (enabled) accentEnd else accentEnd.copy(alpha = 0.48f)

    Box(
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .height(54.dp)
            .glassTintedButton(
                accentStart = effectiveStart,
                accentEnd = effectiveEnd,
                shape = RoundedCornerShape(16.dp)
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
                strokeWidth = 2.4.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = text,
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.1.sp
                    )
                )
            }
        }
    }
}

/**
 * Campo de texto esmerilado de alto contraste con icono guía y halo al enfocar.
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
    val shape = RoundedCornerShape(15.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(if (isFocused) Color(0xEBFFFFFF) else Color(0xB8FFFFFF))
            .border(
                width = if (isFocused) 1.4.dp else 0.9.dp,
                color = if (isFocused) IosColors.SystemBlue else Color(0xCCFFFFFF),
                shape = shape
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = if (isFocused) IosColors.SystemBlue else IosColors.LabelTertiary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = TextStyle(
                        fontSize = 15.5.sp,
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
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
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
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}

/**
 * Banner interactivo de cola segura offline (Outbox 1 por 1).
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
    val bgBrush = if (hasValidationErrors) {
        Brush.linearGradient(listOf(Color(0xEBFFF0F0), Color(0xD9FFE4E4)))
    } else {
        Brush.linearGradient(listOf(Color(0xEBFFF8EB), Color(0xD9FFEFD6)))
    }
    val labelText = when {
        pendingOutboxCount > 0 && failedValidationCount > 0 ->
            "$pendingOutboxCount pendientes · $failedValidationCount error"
        pendingOutboxCount == 1 -> "1 pendiente por subir"
        pendingOutboxCount > 1 -> "$pendingOutboxCount pendientes por subir"
        failedValidationCount == 1 -> "1 registro con error de validación"
        else -> "$failedValidationCount registros con error de validación"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .border(1.dp, accentColor.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .clickable { onOpenDetails() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = labelText,
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    ).tabular(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Toca para ver detalle · Cola segura 1 a 1",
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        color = IosColors.LabelSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .background(IosColors.SystemBlue)
                .clickable {
                    if (pendingOutboxCount > 0) onSyncNow() else onOpenDetails()
                }
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Text(
                text = if (pendingOutboxCount > 0) "Sincronizar" else "Revisar",
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            )
        }
    }
}

/**
 * Tarjeta Hero Bento de ancho completo para el módulo principal destacado (p. ej. Visitas).
 */
@Composable
fun NexoBentoHeroTile(
    title: String,
    subtitle: String,
    glyph: NexoGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    isLocked: Boolean = false,
    accentStart: Color = Color(0xFF0E80FF),
    accentEnd: Color = Color(0xFF004EC4)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "bento_hero_scale"
    )

    val titleColor = if (isLocked) IosColors.LabelSecondary else Color.White
    val subtitleColor = if (isLocked) IosColors.LabelTertiary else Color.White.copy(alpha = 0.86f)
    val iconContainerBg = if (isLocked) Color(0x66FFFFFF) else Color(0x33FFFFFF)
    val iconTint = if (isLocked) IosColors.LabelSecondary else Color.White

    Row(
        modifier = modifier
            .scale(scale)
            .fillMaxWidth()
            .glassHeroCard(
                accentStart = accentStart,
                accentEnd = accentEnd,
                isLocked = isLocked
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(iconContainerBg)
                .border(
                    width = 0.9.dp,
                    color = if (isLocked) Color(0x70FFFFFF) else Color(0x75FFFFFF),
                    shape = RoundedCornerShape(17.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            NexoVectorGlyph(
                glyph = glyph,
                tint = iconTint,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor,
                        letterSpacing = (-0.3).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badgeText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isLocked) Color(0x330F172A) else Color(0x30FFFFFF))
                            .border(
                                0.7.dp,
                                if (isLocked) Color(0x330F172A) else Color(0x66FFFFFF),
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = TextStyle(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleColor
                            ).tabular(),
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleColor
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isLocked) Color(0x47FFFFFF) else Color(0x2BFFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLocked) Icons.Default.Lock else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (isLocked) 17.dp else 22.dp)
            )
        }
    }
}

/**
 * Tarjeta modular Bento Grid (funciona tanto en celda 2-columnas como en banner ancho automático).
 */
@Composable
fun NexoBentoTile(
    title: String,
    subtitle: String,
    glyph: NexoGlyph,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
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
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "bento_tile_scale"
    )

    val effectiveAccent = if (isLocked) IosColors.LabelTertiary else accentColor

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
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(effectiveAccent.copy(alpha = 0.14f))
                    .border(0.8.dp, effectiveAccent.copy(alpha = 0.28f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                NexoVectorGlyph(
                    glyph = glyph,
                    tint = effectiveAccent,
                    modifier = Modifier.size(23.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLocked) IosColors.LabelSecondary else IosColors.LabelPrimary,
                        letterSpacing = (-0.2).sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosColors.LabelSecondary
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isLocked) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = IosColors.LabelTertiary,
                    modifier = Modifier.size(18.dp)
                )
            } else if (!badgeText.isNullOrBlank()) {
                NexoStatusPill(
                    text = badgeText,
                    accentColor = badgeColor,
                    showDot = false,
                    filled = badgeFilled
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = IosColors.LabelTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .scale(scale)
                .defaultMinSize(minHeight = 148.dp)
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
                .padding(15.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Fila superior: ícono cristalino + insignia o candado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(effectiveAccent.copy(alpha = 0.14f))
                        .border(0.8.dp, effectiveAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    NexoVectorGlyph(
                        glyph = glyph,
                        tint = effectiveAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (isLocked) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0x66FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = IosColors.LabelTertiary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else if (!badgeText.isNullOrBlank()) {
                    NexoStatusPill(
                        text = badgeText,
                        accentColor = badgeColor,
                        showDot = false,
                        filled = badgeFilled
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bloque inferior: título + subtítulo de contexto
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLocked) IosColors.LabelSecondary else IosColors.LabelPrimary,
                        letterSpacing = (-0.25).sp,
                        lineHeight = 19.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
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

/**
 * Barra superior Liquid Glass unificada para las pantallas internas de NEXO by TDB.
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
            size = 40.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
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
                        fontWeight = FontWeight.Medium,
                        color = IosColors.LabelSecondary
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
