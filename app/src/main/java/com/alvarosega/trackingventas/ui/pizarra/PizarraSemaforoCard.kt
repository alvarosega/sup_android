package com.alvarosega.trackingventas.ui.pizarra

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alvarosega.trackingventas.ui.theme.IosColors
import com.alvarosega.trackingventas.ui.theme.glassCard
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Semáforo de Desempeño de Pizarra Unilever.
 * Pondera el avance proporcional de los KPIs activos (80 pts) frente al tiempo transcurrido
 * de la jornada laboral (inicio -> límite).
 * Umbrales: Rojo <= 40% | Amarillo 41%–60% | Verde > 60%.
 */
@Composable
fun SemaforoDesempenoCard(
    result: SemaforoDesempenoResult,
    modifier: Modifier = Modifier
) {
    val activeColor = when (result.nivel) {
        SemaforoNivel.VERDE -> IosColors.SystemGreen
        SemaforoNivel.AMARILLO -> IosColors.SystemAmber
        SemaforoNivel.ROJO -> IosColors.SystemRed
        SemaforoNivel.POR_INICIAR -> IosColors.LabelSecondary
    }

    val desempenoRatio = (result.desempenoPonderadoPct / 100.0).toFloat().coerceIn(0f, 1f)
    val tiempoRatio = (result.tiempoTranscurridoPct / 100.0).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SEMÁFORO DE DESEMPEÑO",
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosColors.LabelSecondary,
                    letterSpacing = 0.6.sp
                )
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(activeColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = result.etiquetaEstado,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = activeColor
                    )
                )
            }
        }

        // Cuerpo: Semáforo vertical a la izquierda + métricas y barra de ritmo a la derecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TrafficLightCapsule(nivel = result.nivel)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Porcentaje principal de ritmo
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (result.nivel == SemaforoNivel.POR_INICIAR) {
                            "--"
                        } else {
                            "${result.ritmoPct.roundToInt()}%"
                        },
                        style = TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = activeColor,
                            lineHeight = 30.sp
                        )
                    )
                    Text(
                        text = when (result.estadoJornada) {
                            EstadoJornada.POR_INICIAR -> "inicia ${result.horaInicioLabel}"
                            EstadoJornada.EN_CURSO -> "ritmo vs horario"
                            EstadoJornada.FINALIZADA -> "cierre de jornada"
                        },
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosColors.LabelSecondary
                        ),
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }

                // Desempeño ponderado en puntos y porcentaje
                Text(
                    text = "Ponderado: ${formatSemaforoDecimal(result.puntosPonderados)}/${result.pesoTotalActivo} pts (${formatSemaforoDecimal(result.desempenoPonderadoPct)}%)",
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosColors.LabelPrimary
                    )
                )

                // Barra comparativa: Desempeño ponderado (barra) vs Avance del horario (pin vertical)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                ) {
                    val barH = 8.dp.toPx()
                    val yTop = (size.height - barH) / 2f
                    val radius = CornerRadius(barH / 2f, barH / 2f)

                    // Pista base (100% meta diaria / horario completo)
                    drawRoundRect(
                        color = IosColors.FillQuaternary,
                        topLeft = Offset(0f, yTop),
                        size = Size(size.width, barH),
                        cornerRadius = radius
                    )

                    // Avance ponderado del vendedor
                    val fillW = (size.width * desempenoRatio)
                        .coerceAtLeast(if (desempenoRatio > 0f) barH else 0f)
                    if (fillW > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(activeColor.copy(alpha = 0.78f), activeColor)
                            ),
                            topLeft = Offset(0f, yTop),
                            size = Size(fillW.coerceAtMost(size.width), barH),
                            cornerRadius = radius
                        )
                    }

                    // Pin vertical del tiempo transcurrido en el horario laboral
                    if (result.estadoJornada != EstadoJornada.POR_INICIAR) {
                        val pinX = (size.width * tiempoRatio)
                            .coerceIn(3.dp.toPx(), size.width - 3.dp.toPx())
                        drawLine(
                            color = IosColors.LabelPrimary,
                            start = Offset(pinX, 1.dp.toPx()),
                            end = Offset(pinX, size.height - 1.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Línea de tiempo laboral: Inicio · Hora actual (% jornada) · Fin
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = result.horaInicioLabel,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosColors.LabelSecondary
                        )
                    )
                    Text(
                        text = when (result.estadoJornada) {
                            EstadoJornada.POR_INICIAR -> "Hora ${result.horaActualLabel}"
                            EstadoJornada.EN_CURSO -> "${result.horaActualLabel} · ${result.tiempoTranscurridoPct.roundToInt()}% jornada"
                            EstadoJornada.FINALIZADA -> "100% jornada"
                        },
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosColors.LabelPrimary
                        )
                    )
                    Text(
                        text = result.horaFinLabel,
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosColors.LabelSecondary
                        )
                    )
                }

                // Leyenda compacta de rangos del semáforo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SemaforoThresholdChip(color = IosColors.SystemRed, text = "≤40%")
                    SemaforoThresholdChip(color = IosColors.SystemAmber, text = "41–60%")
                    SemaforoThresholdChip(color = IosColors.SystemGreen, text = ">60%")
                }
            }
        }
    }
}

@Composable
private fun TrafficLightCapsule(nivel: SemaforoNivel) {
    Box(
        modifier = Modifier
            .width(42.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(Color(0xFF1F242D))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.28f),
                shape = RoundedCornerShape(21.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .width(34.dp)
                .height(94.dp)
        ) {
            val cx = size.width / 2f
            val lensRadius = 10.5.dp.toPx()
            val ys = listOf(
                size.height * 0.19f,
                size.height * 0.50f,
                size.height * 0.81f
            )
            val colors = listOf(
                IosColors.SystemRed,
                IosColors.SystemAmber,
                IosColors.SystemGreen
            )
            val activeIndex = when (nivel) {
                SemaforoNivel.ROJO -> 0
                SemaforoNivel.AMARILLO -> 1
                SemaforoNivel.VERDE -> 2
                SemaforoNivel.POR_INICIAR -> -1
            }

            ys.forEachIndexed { idx, cy ->
                val isActive = idx == activeIndex
                val lensColor = colors[idx]
                val center = Offset(cx, cy)

                if (isActive) {
                    // Halo luminoso de la luz encendida
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                lensColor.copy(alpha = 0.55f),
                                lensColor.copy(alpha = 0.0f)
                            ),
                            center = center,
                            radius = lensRadius * 1.75f
                        ),
                        radius = lensRadius * 1.75f,
                        center = center
                    )
                }

                // Lente principal
                drawCircle(
                    color = if (isActive) lensColor else lensColor.copy(alpha = 0.22f),
                    radius = lensRadius,
                    center = center
                )

                // Brillo especular sutil cuando está activa
                if (isActive) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.45f),
                        radius = lensRadius * 0.30f,
                        center = Offset(cx - lensRadius * 0.28f, cy - lensRadius * 0.28f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SemaforoThresholdChip(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = TextStyle(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                color = IosColors.LabelSecondary
            )
        )
    }
}

private fun formatSemaforoDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (abs(rounded - rounded.roundToInt()) < 0.01) {
        rounded.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}
