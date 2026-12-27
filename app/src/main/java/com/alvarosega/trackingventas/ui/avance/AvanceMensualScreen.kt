package com.alvarosega.trackingventas.ui.avance

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.data.remote.dto.RutaAvanceResponseDto
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.NexoGlassButton
import com.alvarosega.trackingventas.ui.theme.NexoGlassCircleButton
import com.alvarosega.trackingventas.ui.theme.NexoGlyph
import com.alvarosega.trackingventas.ui.theme.NexoStatusPill
import com.alvarosega.trackingventas.ui.theme.NexoTopBar
import com.alvarosega.trackingventas.ui.theme.NexoVectorGlyph
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassCard
import com.alvarosega.trackingventas.ui.theme.tabular
import java.util.Locale
import kotlin.math.abs

@Composable
fun AvanceMensualScreen(
    viewModel: AvanceMensualViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val rutaAvance by viewModel.rutaAvance.collectAsState()
    val activeRoute by viewModel.activeRoute.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isUnavailable by viewModel.isUnavailable.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .appGlassBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            NexoTopBar(
                title = "Avance Mensual",
                subtitle = rutaAvance?.fechaCorte?.takeIf { it.isNotBlank() }?.let { "Corte $it" },
                onNavigateBack = onNavigateBack,
                actions = {
                    NexoGlassCircleButton(
                        onClick = { viewModel.fetchAvanceMensual() },
                        contentDescription = "Actualizar",
                        icon = Icons.Default.Refresh,
                        tint = IosColors.SystemBlue,
                        isLoading = isLoading
                    )
                }
            )

            when {
                isLoading && rutaAvance == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = IosColors.SystemBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Cargando avance mensual...",
                                style = TextStyle(fontSize = 13.5.sp, color = IosColors.LabelSecondary)
                            )
                        }
                    }
                }

                rutaAvance != null -> {
                    AvanceMensualContent(
                        avance = rutaAvance!!,
                        fallbackRoute = activeRoute
                    )
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(26.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NexoVectorGlyph(
                                glyph = NexoGlyph.AVANCE_MENSUAL,
                                tint = IosColors.SystemBlue,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = if (isUnavailable) {
                                    "Sin avance mensual disponible"
                                } else {
                                    "No se pudo cargar el avance mensual"
                                },
                                style = TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IosColors.LabelPrimary
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isUnavailable) {
                                    "Aún no existen objetivos mensuales registrados para tu ruta."
                                } else {
                                    "Verifica tu conexión e intenta actualizar nuevamente."
                                },
                                style = TextStyle(
                                    fontSize = 13.sp,
                                    color = IosColors.LabelSecondary,
                                    lineHeight = 18.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            NexoGlassButton(
                                text = "Actualizar",
                                tintColor = IosColors.SystemBlue,
                                onClick = { viewModel.fetchAvanceMensual() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvanceMensualContent(
    avance: RutaAvanceResponseDto,
    fallbackRoute: String
) {
    val pctColor = when {
        avance.objetivoAlDia <= 0.0 && avance.objetivoMensual <= 0.0 -> IosColors.LabelSecondary
        avance.pctAvance >= 100.0 -> IosColors.SystemGreen
        avance.pctAvance >= 50.0 -> IosColors.SystemAmber
        else -> IosColors.SystemRed
    }
    val arcRatio = (avance.pctAvance / 100.0).toFloat().coerceIn(0f, 1f)
    val ventaVsMes = if (avance.objetivoMensual > 0.0) {
        (avance.ventaAcumulada / avance.objetivoMensual).toFloat().coerceIn(0f, 1f)
    } else 0f
    val diaVsMes = if (avance.objetivoMensual > 0.0 && avance.objetivoAlDia > 0.0) {
        (avance.objetivoAlDia / avance.objetivoMensual).toFloat().coerceIn(0f, 1f)
    } else null

    val pctMensual = if (avance.objetivoMensual > 0.0) {
        (avance.ventaAcumulada / avance.objetivoMensual) * 100.0
    } else 0.0

    val diferenciaAlDia = avance.ventaAcumulada - avance.objetivoAlDia
    val restanteMensual = (avance.objetivoMensual - avance.ventaAcumulada).coerceAtLeast(0.0)
    val routeLabel = avance.ruta.ifBlank { fallbackRoute }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Tarjeta Hero de Avance de Ruta
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(shape = RoundedCornerShape(26.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = routeLabel.ifBlank { "Mi Ruta" },
                    style = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelPrimary
                    )
                )
                NexoStatusPill(
                    text = if (avance.pctAvance >= 100.0) {
                        "EN META"
                    } else {
                        String.format(Locale.US, "%.1f%% al día", avance.pctAvance)
                    },
                    accentColor = pctColor,
                    showDot = true
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AvanceMensualArcGauge(
                    progress = arcRatio,
                    color = pctColor,
                    centerText = String.format(Locale.US, "%.1f%%", avance.pctAvance),
                    subText = "al día",
                    size = 104.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Avance sobre meta mensual",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosColors.LabelSecondary
                        )
                    )

                    // Barra bullet: venta acumulada vs objetivo a la fecha sobre objetivo mensual
                    val trackColor = IosColors.FillQuaternary
                    val barColor = IosColors.SystemBlue
                    val markerColor = IosColors.SystemAmber
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                    ) {
                        val barH = 8.dp.toPx()
                        val yTop = (size.height - barH) / 2f
                        val radius = CornerRadius(barH / 2f, barH / 2f)

                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(0f, yTop),
                            size = Size(size.width, barH),
                            cornerRadius = radius
                        )

                        val fillW = (size.width * ventaVsMes).coerceAtLeast(if (ventaVsMes > 0f) barH else 0f)
                        if (fillW > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(barColor.copy(alpha = 0.78f), barColor)
                                ),
                                topLeft = Offset(0f, yTop),
                                size = Size(fillW.coerceAtMost(size.width), barH),
                                cornerRadius = radius
                            )
                        }

                        if (diaVsMes != null && diaVsMes > 0f) {
                            val pinX = (size.width * diaVsMes).coerceIn(3.dp.toPx(), size.width - 3.dp.toPx())
                            drawLine(
                                color = markerColor,
                                start = Offset(pinX, 0f),
                                end = Offset(pinX, size.height),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f%% del mes", pctMensual),
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosColors.SystemBlue
                            ).tabular()
                        )
                        Text(
                            text = "Bs. ${formatBs(avance.ventaAcumulada)}",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosColors.LabelPrimary
                            ).tabular()
                        )
                    }
                }
            }
        }

        // 2. Cuadrícula Bento 2x2 de montos clave
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvanceMetricCard(
                label = "Venta acumulada",
                value = "Bs. ${formatBs(avance.ventaAcumulada)}",
                accentColor = IosColors.SystemBlue,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            AvanceMetricCard(
                label = "Objetivo al día",
                value = "Bs. ${formatBs(avance.objetivoAlDia)}",
                accentColor = IosColors.SystemAmber,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvanceMetricCard(
                label = "Objetivo mensual",
                value = "Bs. ${formatBs(avance.objetivoMensual)}",
                accentColor = IosColors.LabelPrimary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            AvanceMetricCard(
                label = if (diferenciaAlDia >= 0.0) "Superávit al día" else "Brecha al día",
                value = "${if (diferenciaAlDia >= 0.0) "+" else "-"}Bs. ${formatBs(abs(diferenciaAlDia))}",
                accentColor = if (diferenciaAlDia >= 0.0) IosColors.SystemGreen else IosColors.SystemRed,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // 3. Saldo restante para cerrar meta mensual
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassCard(shape = RoundedCornerShape(22.dp))
                .padding(horizontal = 18.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            if (restanteMensual <= 0.0) IosColors.SystemGreen else IosColors.SystemBlue,
                            CircleShape
                        )
                )
                Text(
                    text = if (restanteMensual <= 0.0) "Meta mensual alcanzada" else "Restante del mes",
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = IosColors.LabelSecondary
                    )
                )
            }
            Text(
                text = "Bs. ${formatBs(restanteMensual)}",
                style = TextStyle(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (restanteMensual <= 0.0) IosColors.SystemGreen else IosColors.LabelPrimary
                ).tabular()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun AvanceMetricCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .glassCard(shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(accentColor, CircleShape)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosColors.LabelSecondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = TextStyle(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                letterSpacing = (-0.25).sp
            ).tabular(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AvanceMensualArcGauge(
    progress: Float,
    color: Color,
    centerText: String,
    subText: String,
    size: Dp = 104.dp
) {
    val trackColor = IosColors.FillQuaternary
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 9.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = 270f * progress.coerceIn(0f, 1f)
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(color.copy(alpha = 0.65f), color)
                    ),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerText,
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosColors.LabelPrimary
                ).tabular()
            )
            Text(
                text = subText,
                style = TextStyle(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosColors.LabelSecondary
                )
            )
        }
    }
}

private fun formatBs(amount: Double): String = String.format(Locale.US, "%,.2f", amount)
