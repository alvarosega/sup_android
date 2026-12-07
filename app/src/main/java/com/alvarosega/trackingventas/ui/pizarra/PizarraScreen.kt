package com.alvarosega.trackingventas.ui.pizarra

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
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
import com.alvarosega.trackingventas.ui.theme.appGlassBackground
import com.alvarosega.trackingventas.ui.theme.glassBar
import com.alvarosega.trackingventas.ui.theme.glassCard
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val IosSystemBlue = IosColors.SystemBlue
private val IosSystemGreen = IosColors.SystemGreen
private val IosSystemRed = IosColors.SystemRed
private val IosSystemAmber = IosColors.SystemAmber
private val IosLabelPrimary = IosColors.LabelPrimary
private val IosLabelSecondary = IosColors.LabelSecondary
private val IosFillQuaternary = IosColors.FillQuaternary

private enum class KpiChartStyle {
    ANALOG_CLOCK,
    DUAL_VISIT_RINGS,
    TARGET_BARS,
    SEMI_GAUGE,
    STACKED_MIN70,
    BULLET_TARGET,
    PENDING_BLUEPRINT,
    WAFFLE_MATRIX
}

private data class VisualKpiItem(
    val titulo: String,
    val puntosLabel: String,
    val accentColor: Color,
    val chartStyle: KpiChartStyle,
    val centerText: String,
    val subLabel: String,
    val progressRatio: Float = 0f,
    val targetMarkerRatio: Float? = null,
    val clockHour: Int? = null,
    val clockMinute: Int? = null,
    val targetHour: Int = 8,
    val targetMinute: Int = 10,
    val appVisits: Int = 0,
    val webVisits: Int = 0,
    val planVisits: Int = 0,
    val splitPositiveCount: Int = 0,
    val splitNegativeCount: Int = 0,
    val barValueLabel: String = "",
    val barGoalLabel: String = ""
)

@Composable
fun PizarraScreen(
    viewModel: PizarraViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val pizarraState by viewModel.pizarraState.collectAsState()
    val rutaAvance by viewModel.rutaAvance.collectAsState()
    val rutaAvanceUnavailable by viewModel.rutaAvanceUnavailable.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMsg by viewModel.errorMessage.collectAsState()

    LaunchedEffect(errorMsg) {
        errorMsg?.let {
            Toast.makeText(appContext, it, Toast.LENGTH_SHORT).show()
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

            // Barra Superior Glass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .glassBar()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateBack() }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Atrás",
                        tint = IosSystemBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Inicio",
                        style = TextStyle(fontSize = 15.sp, color = IosSystemBlue, fontWeight = FontWeight.Normal)
                    )
                }

                Text(
                    text = "Pizarra Unilever",
                    style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = IosLabelPrimary)
                )

                IconButton(onClick = { viewModel.fetchPizarraResumen() }) {
                    if (isLoading) {
                        CircularProgressIndicator(color = IosSystemBlue, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = IosSystemBlue)
                    }
                }
            }

            if (isLoading && pizarraState == null && rutaAvance == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = IosSystemBlue)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Cargando Pizarra Unilever...", fontSize = 14.sp, color = IosLabelSecondary)
                    }
                }
            } else {
                val miRuta = pizarraState?.miRuta
                val kpis = miRuta?.kpis

                // Fallback visual desde kpi3_objetivo si /api/visitas/ruta/avance devuelve 404
                val effectiveAvance: RutaAvanceResponseDto? = rutaAvance ?: kpis?.kpi3Objetivo?.let { obj ->
                    val mensual = obj.metaMensual ?: 0.0
                    val acumulado = (obj.facturadoPrevio ?: 0.0) + (obj.ventaHoy ?: 0.0)
                    val pctFallback = if (mensual > 0.0) (acumulado / mensual) * 100.0 else 0.0
                    RutaAvanceResponseDto(
                        ruta = "",
                        fechaCorte = "",
                        objetivoMensual = mensual,
                        objetivoAlDia = 0.0,
                        ventaAcumulada = acumulado,
                        pctAvance = pctFallback
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. AVANCE DE RUTA (DIRECTO, SIN RUTA/DÍA/CANAL)
                    if (effectiveAvance != null) {
                        AvanceRutaCard(
                            avance = effectiveAvance,
                            isFromEndpoint = rutaAvance != null,
                            showEndpointFallbackNote = rutaAvance == null && rutaAvanceUnavailable
                        )
                    }

                    // 2. INDICADORES DE DESEMPEÑO (8 TARJETAS CON NOMBRES, PONDERACIONES Y GRÁFICOS VARIADOS)
                    if (kpis != null) {
                        val visualKpis = buildList {
                            // 1. Horario (10)
                            kpis.kpi1Horario?.let { k ->
                                val rawHora = k.horaMovil?.ifBlank { null }
                                    ?: k.horaWeb?.ifBlank { null }
                                    ?: k.primerCheckin?.ifBlank { null }
                                val horaCorta = rawHora?.take(5) ?: "--:--"
                                val parsedTime = parseHourMinute(horaCorta)
                                val umbralCorto = k.umbral?.take(5) ?: "08:10"
                                val parsedTarget = parseHourMinute(umbralCorto)
                                val retraso = k.retrasoMinutos ?: 0
                                val cumple = k.cumple == true
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 10
                                val color = when {
                                    rawHora == null -> IosLabelSecondary
                                    cumple -> IosSystemGreen
                                    else -> IosSystemRed
                                }
                                add(
                                    VisualKpiItem(
                                        titulo = "1. Horario ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = color,
                                        chartStyle = KpiChartStyle.ANALOG_CLOCK,
                                        centerText = horaCorta,
                                        subLabel = when {
                                            rawHora == null -> "Meta $umbralCorto"
                                            cumple -> "A tiempo (≤ $umbralCorto)"
                                            else -> "+${retraso}m (Meta $umbralCorto)"
                                        },
                                        clockHour = parsedTime?.first,
                                        clockMinute = parsedTime?.second,
                                        targetHour = parsedTarget?.first ?: 8,
                                        targetMinute = parsedTarget?.second ?: 10
                                    )
                                )
                            }

                            // 2. Visitas (5) — Ponderado 50% App + 50% Web (cada una vale 0.5 de visita)
                            kpis.kpi2Visitas?.let { k ->
                                val plan = k.carteraPlan ?: 0
                                val appVis = (k.visitadosApp ?: 0).coerceAtLeast(0)
                                val webVis = (k.visitadosWeb ?: 0).coerceAtLeast(0)
                                val hasSplitData = (k.visitadosApp != null || k.visitadosWeb != null) &&
                                    (appVis > 0 || webVis > 0 || (k.totalVisitados ?: 0) == 0)
                                val visitasPonderadas: Double = if (hasSplitData) {
                                    val appCapped = if (plan > 0) appVis.coerceAtMost(plan) else appVis
                                    val webCapped = if (plan > 0) webVis.coerceAtMost(plan) else webVis
                                    (appCapped + webCapped) / 2.0
                                } else {
                                    (k.totalVisitados ?: k.visitadosActivos ?: 0).toDouble()
                                }
                                val pctPonderado: Double = if (plan > 0) {
                                    (visitasPonderadas / plan.toDouble()) * 100.0
                                } else {
                                    k.coberturaPct ?: 0.0
                                }
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 5
                                val visitasFmt = formatHalfVisit(visitasPonderadas)
                                val pctFmt = formatCleanPct(pctPonderado)
                                add(
                                    VisualKpiItem(
                                        titulo = "2. Visitas ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = if (pctPonderado >= 100.0) IosSystemGreen else if (pctPonderado >= 70.0) IosSystemAmber else IosSystemRed,
                                        chartStyle = KpiChartStyle.DUAL_VISIT_RINGS,
                                        centerText = "$visitasFmt/$plan",
                                        subLabel = "$pctFmt% (½ App + ½ Web)",
                                        progressRatio = (pctPonderado / 100.0).toFloat().coerceIn(0f, 1f),
                                        appVisits = appVis,
                                        webVisits = webVis,
                                        planVisits = plan
                                    )
                                )
                            }

                            // 3. Objetivo Diario (10)
                            kpis.kpi3Objetivo?.let { k ->
                                val pct = k.alcancePct ?: 0.0
                                val cumple = k.cumple == true
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 10
                                val venta = k.ventaHoy ?: 0.0
                                val cuota = k.cuotaDiaria ?: 0.0
                                add(
                                    VisualKpiItem(
                                        titulo = "3. Objetivo Diario ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = if (cumple) IosSystemGreen else if (pct >= 50.0) IosSystemAmber else IosSystemRed,
                                        chartStyle = KpiChartStyle.TARGET_BARS,
                                        centerText = "${String.format(Locale.US, "%.0f", pct)}%",
                                        subLabel = "Bs ${formatCompactAmount(venta)} / ${formatCompactAmount(cuota)}",
                                        progressRatio = (pct / 100.0).toFloat().coerceIn(0f, 1.15f),
                                        barValueLabel = formatCompactAmount(venta),
                                        barGoalLabel = formatCompactAmount(cuota)
                                    )
                                )
                            }

                            // 4. Efectividad (30)
                            kpis.kpi4Efectividad?.let { k ->
                                val pct = k.efectividadPct ?: 0.0
                                val umbral = k.umbralPct?.takeIf { it > 0.0 } ?: 80.0
                                val cumple = k.cumple == true
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 30
                                add(
                                    VisualKpiItem(
                                        titulo = "4. Efectividad ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = if (cumple) IosSystemGreen else if (pct >= umbral * 0.6) IosSystemAmber else IosSystemRed,
                                        chartStyle = KpiChartStyle.SEMI_GAUGE,
                                        centerText = "${String.format(Locale.US, "%.0f", pct)}%",
                                        subLabel = "${k.compradores ?: 0}/${k.carteraPlan ?: 0} • Meta ${umbral.toInt()}%",
                                        progressRatio = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                        targetMarkerRatio = (umbral / 100.0).toFloat().coerceIn(0f, 1f)
                                    )
                                )
                            }

                            // 5. Mín 70 (5)
                            kpis.kpi5CompraMinima?.let { k ->
                                val sobre = k.compradoresSobreUmbral ?: 0
                                val bajo = k.compradoresBajoUmbral ?: 0
                                val total = (sobre + bajo).coerceAtLeast(k.compradores ?: 0)
                                val cumple = k.cumple == true
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 5
                                val montoMin = k.montoMinimoEstandar?.takeIf { it > 0.0 } ?: 70.0
                                add(
                                    VisualKpiItem(
                                        titulo = "5. Mín 70 ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = if (cumple) IosSystemGreen else if (total == 0) IosLabelSecondary else IosSystemRed,
                                        chartStyle = KpiChartStyle.STACKED_MIN70,
                                        centerText = "$sobre/$total",
                                        subLabel = "Compra ≥ Bs ${String.format(Locale.US, "%.0f", montoMin)}",
                                        progressRatio = if (total > 0) sobre.toFloat() / total.toFloat() else 0f,
                                        splitPositiveCount = sobre,
                                        splitNegativeCount = bajo
                                    )
                                )
                            }

                            // 6. Reposición (15)
                            kpis.kpi6Reposicion?.let { k ->
                                val pct = k.tasaPct ?: 0.0
                                val umbral = k.umbralPct?.takeIf { it > 0.0 } ?: 20.0
                                val cumple = k.cumple == true
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 15
                                add(
                                    VisualKpiItem(
                                        titulo = "6. Reposición ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = if (cumple) IosSystemGreen else if (pct >= umbral * 0.5) IosSystemAmber else IosSystemRed,
                                        chartStyle = KpiChartStyle.BULLET_TARGET,
                                        centerText = "${String.format(Locale.US, "%.0f", pct)}%",
                                        subLabel = "${k.skusMatch ?: 0}/${k.skusEsperados ?: 0} SKUs • Meta ${umbral.toInt()}%",
                                        progressRatio = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                        targetMarkerRatio = (umbral / 100.0).toFloat().coerceIn(0f, 1f)
                                    )
                                )
                            }

                            // 7. Ampliación (Pend.)
                            val amp = kpis.kpi7Ampliacion
                            val isAmpPendiente = amp == null || amp.pendienteDesarrollo == true || amp.estado == "PENDIENTE_DESARROLLO" || amp.evaluado == false
                            if (isAmpPendiente) {
                                add(
                                    VisualKpiItem(
                                        titulo = "7. Ampliación (Pend.)",
                                        puntosLabel = "Pend.",
                                        accentColor = IosLabelSecondary,
                                        chartStyle = KpiChartStyle.PENDING_BLUEPRINT,
                                        centerText = "Pend.",
                                        subLabel = "Próximamente"
                                    )
                                )
                            } else {
                                val pct = amp.tasaPct ?: 0.0
                                val umbral = amp.umbralPct?.takeIf { it > 0.0 } ?: 30.0
                                val cumple = amp.cumple == true
                                val peso = amp.puntosMax?.takeIf { it > 0 } ?: 20
                                add(
                                    VisualKpiItem(
                                        titulo = "7. Ampliación ($peso)",
                                        puntosLabel = "${amp.puntos ?: 0}/$peso",
                                        accentColor = if (cumple) IosSystemGreen else IosSystemRed,
                                        chartStyle = KpiChartStyle.BULLET_TARGET,
                                        centerText = "${String.format(Locale.US, "%.0f", pct)}%",
                                        subLabel = "${amp.skusAmpliacion ?: 0}/${amp.totalSkus ?: 0} SKUs • Meta ${umbral.toInt()}%",
                                        progressRatio = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                        targetMarkerRatio = (umbral / 100.0).toFloat().coerceIn(0f, 1f)
                                    )
                                )
                            }

                            // 8. Covers (5)
                            kpis.kpi8Covers?.let { k ->
                                val pct = k.tasaPct ?: 0.0
                                val umbral = k.umbralPct?.takeIf { it > 0.0 } ?: 50.0
                                val cumple = k.cumple == true
                                val peso = k.puntosMax?.takeIf { it > 0 } ?: 5
                                add(
                                    VisualKpiItem(
                                        titulo = "8. Covers ($peso)",
                                        puntosLabel = "${k.puntos ?: 0}/$peso",
                                        accentColor = if (cumple) IosSystemGreen else if (pct >= umbral * 0.5) IosSystemAmber else IosSystemRed,
                                        chartStyle = KpiChartStyle.WAFFLE_MATRIX,
                                        centerText = "${String.format(Locale.US, "%.0f", pct)}%",
                                        subLabel = "${k.cumplen ?: 0}/${k.totalCompradores ?: 0} • Meta ${umbral.toInt()}%",
                                        progressRatio = (pct / 100.0).toFloat().coerceIn(0f, 1f),
                                        targetMarkerRatio = (umbral / 100.0).toFloat().coerceIn(0f, 1f)
                                    )
                                )
                            }
                        }

                        // Cabecera limpia con puntaje acumulado compacto
                        val score = miRuta.scoreTotal ?: 0
                        val scoreColor = if (miRuta.aprobado == true) IosSystemGreen else if (score >= 40) IosSystemAmber else IosSystemBlue
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "INDICADORES DE DESEMPEÑO",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IosLabelSecondary,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(scoreColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$score / 80 pts",
                                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = scoreColor)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            visualKpis.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { item ->
                                        VisualKpiTile(
                                            item = item,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // 3. RANKING DE RUTAS VISUAL CON MINI BARRAS
                    val ranking = pizarraState?.ranking.orEmpty()
                    if (ranking.isNotEmpty()) {
                        Text(
                            text = "RANKING DE RUTAS",
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary, letterSpacing = 0.5.sp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassCard(shape = RoundedCornerShape(18.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ranking.forEach { r ->
                                val isMe = r.esMiRuta == true
                                val score = r.scoreTotal ?: 0
                                val barRatio = (score / 80f).coerceIn(0f, 1f)
                                val scoreColor = if (r.aprobado == true) IosSystemGreen else if (score > 0) IosSystemBlue else IosLabelSecondary

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isMe) IosColors.SystemBlueLight else Color.Transparent)
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "#${r.rank ?: 0}",
                                                style = TextStyle(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isMe) IosSystemBlue else IosLabelPrimary
                                                ),
                                                modifier = Modifier.width(26.dp)
                                            )
                                            Text(
                                                text = "${r.ruta ?: "Ruta"} • ${r.vendedor ?: "Vendedor"}",
                                                style = TextStyle(
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isMe) FontWeight.Bold else FontWeight.Medium,
                                                    color = IosLabelPrimary
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "$score pts",
                                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = scoreColor)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(IosFillQuaternary)
                                    ) {
                                        if (barRatio > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(barRatio)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(scoreColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

/**
 * Tarjeta visual principal de Avance de Ruta: Arco radial 270° + Barra Bullet comparativa
 * (Avance acumulado vs Objetivo a la fecha sobre el Objetivo mensual).
 */
@Composable
private fun AvanceRutaCard(
    avance: RutaAvanceResponseDto,
    isFromEndpoint: Boolean,
    showEndpointFallbackNote: Boolean
) {
    val pctColor = when {
        !isFromEndpoint && avance.objetivoMensual <= 0.0 -> IosLabelSecondary
        isFromEndpoint && avance.objetivoAlDia <= 0.0 -> IosLabelSecondary
        avance.pctAvance >= 100.0 -> IosSystemGreen
        avance.pctAvance >= 50.0 -> IosSystemAmber
        else -> IosSystemRed
    }
    val arcRatio = (avance.pctAvance / 100.0).toFloat().coerceIn(0f, 1f)
    val ventaVsMes = if (avance.objetivoMensual > 0.0) {
        (avance.ventaAcumulada / avance.objetivoMensual).toFloat().coerceIn(0f, 1f)
    } else 0f
    val diaVsMes = if (isFromEndpoint && avance.objetivoMensual > 0.0) {
        (avance.objetivoAlDia / avance.objetivoMensual).toFloat().coerceIn(0f, 1f)
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(shape = RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "AVANCE DE RUTA",
                style = TextStyle(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = IosLabelSecondary,
                    letterSpacing = 0.6.sp
                )
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(pctColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (avance.pctAvance >= 100.0) "EN META" else String.format(Locale.US, "%.1f%%", avance.pctAvance),
                    style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = pctColor)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Arco radial de 270° con gradiente
            AvanceArcGauge(
                progress = arcRatio,
                color = pctColor,
                centerText = String.format(Locale.US, "%.1f%%", avance.pctAvance),
                subText = if (isFromEndpoint) "al día" else "mensual",
                size = 88.dp
            )

            // Barra Bullet comparativa + valores clave
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Barra comparativa única: Acumulado vs pin de Objetivo al día sobre Objetivo mensual
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    val barH = 8.dp.toPx()
                    val yTop = (size.height - barH) / 2f
                    val radius = CornerRadius(barH / 2f, barH / 2f)

                    // Fondo = 100% Objetivo mensual
                    drawRoundRect(
                        color = IosFillQuaternary,
                        topLeft = Offset(0f, yTop),
                        size = Size(size.width, barH),
                        cornerRadius = radius
                    )

                    // Avance acumulado
                    val fillW = (size.width * ventaVsMes).coerceAtLeast(if (ventaVsMes > 0f) barH else 0f)
                    if (fillW > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                listOf(IosSystemBlue.copy(alpha = 0.78f), IosSystemBlue)
                            ),
                            topLeft = Offset(0f, yTop),
                            size = Size(fillW.coerceAtMost(size.width), barH),
                            cornerRadius = radius
                        )
                    }

                    // Pin vertical del Objetivo a la fecha
                    if (diaVsMes != null && diaVsMes > 0f) {
                        val pinX = (size.width * diaVsMes).coerceIn(3.dp.toPx(), size.width - 3.dp.toPx())
                        drawLine(
                            color = IosSystemAmber,
                            start = Offset(pinX, 0f),
                            end = Offset(pinX, size.height),
                            strokeWidth = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                AvanceLegendRow(
                    dotColor = IosLabelSecondary.copy(alpha = 0.45f),
                    label = "Obj. mensual",
                    value = "Bs. ${String.format(Locale.US, "%,.2f", avance.objetivoMensual)}",
                    valueColor = IosLabelPrimary
                )
                AvanceLegendRow(
                    dotColor = IosSystemAmber,
                    label = "Obj. a la fecha",
                    value = if (isFromEndpoint) {
                        "Bs. ${String.format(Locale.US, "%,.2f", avance.objetivoAlDia)}"
                    } else {
                        "Pendiente API"
                    },
                    valueColor = if (isFromEndpoint) IosLabelPrimary else IosSystemAmber
                )
                AvanceLegendRow(
                    dotColor = IosSystemBlue,
                    label = "Avance",
                    value = "Bs. ${String.format(Locale.US, "%,.2f", avance.ventaAcumulada)}",
                    valueColor = IosSystemBlue
                )
            }
        }

        if (showEndpointFallbackNote) {
            Text(
                text = "Nota: /api/visitas/ruta/avance respondió 404 en el servidor; mostrando meta mensual y acumulado de Pizarra.",
                style = TextStyle(fontSize = 10.sp, color = IosSystemAmber, fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
private fun AvanceLegendRow(
    dotColor: Color,
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = TextStyle(fontSize = 10.sp, color = IosLabelSecondary)
            )
        }
        Text(
            text = value,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = valueColor)
        )
    }
}

@Composable
private fun AvanceArcGauge(
    progress: Float,
    color: Color,
    centerText: String,
    subText: String,
    size: Dp = 88.dp
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 8.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Pista 270°
            drawArc(
                color = color.copy(alpha = 0.15f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Avance
            val sweep = progress.coerceIn(0f, 1f) * 270f
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to color.copy(alpha = 0.72f),
                        0.5f to color,
                        1.0f to color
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
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = IosLabelPrimary),
                maxLines = 1
            )
            Text(
                text = subText,
                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VisualKpiTile(
    item: VisualKpiItem,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .glassCard(shape = RoundedCornerShape(18.dp))
            .padding(horizontal = 11.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Título exacto con ponderación (sin truncar)
        Text(
            text = item.titulo,
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = IosLabelPrimary
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        // Área de gráfico de altura uniforme (76dp) con visualización especializada por KPI
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
            contentAlignment = Alignment.Center
        ) {
            when (item.chartStyle) {
                KpiChartStyle.ANALOG_CLOCK -> {
                    MiniAnalogClockChart(
                        hour = item.clockHour,
                        minute = item.clockMinute,
                        targetHour = item.targetHour,
                        targetMinute = item.targetMinute,
                        timeText = item.centerText,
                        color = item.accentColor
                    )
                }

                KpiChartStyle.DUAL_VISIT_RINGS -> {
                    MiniDualVisitRingsChart(
                        appVisits = item.appVisits,
                        webVisits = item.webVisits,
                        planVisits = item.planVisits,
                        weightedText = item.centerText,
                        weightedPctText = "${formatCleanPct(item.progressRatio * 100.0)}%"
                    )
                }

                KpiChartStyle.TARGET_BARS -> {
                    MiniTargetBarsChart(
                        progress = item.progressRatio,
                        color = item.accentColor,
                        pctText = item.centerText,
                        valueLabel = item.barValueLabel,
                        goalLabel = item.barGoalLabel
                    )
                }

                KpiChartStyle.SEMI_GAUGE -> {
                    MiniSemiGaugeChart(
                        progress = item.progressRatio,
                        targetRatio = item.targetMarkerRatio ?: 0.8f,
                        color = item.accentColor,
                        centerText = item.centerText
                    )
                }

                KpiChartStyle.STACKED_MIN70 -> {
                    MiniStackedMin70Chart(
                        positiveCount = item.splitPositiveCount,
                        negativeCount = item.splitNegativeCount,
                        centerText = item.centerText
                    )
                }

                KpiChartStyle.BULLET_TARGET -> {
                    MiniBulletTargetChart(
                        progress = item.progressRatio,
                        targetRatio = item.targetMarkerRatio ?: 0.2f,
                        color = item.accentColor,
                        pctText = item.centerText
                    )
                }

                KpiChartStyle.PENDING_BLUEPRINT -> {
                    MiniPendingChart()
                }

                KpiChartStyle.WAFFLE_MATRIX -> {
                    MiniWaffleMatrixChart(
                        progress = item.progressRatio,
                        targetRatio = item.targetMarkerRatio ?: 0.5f,
                        color = item.accentColor,
                        pctText = item.centerText
                    )
                }
            }
        }

        // Pie de tarjeta: dato resumido + pill de puntos obtenidos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.subLabel,
                style = TextStyle(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = IosLabelSecondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(item.accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = item.puntosLabel,
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = item.accentColor
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 1. Horario (10): Reloj analógico minimalista con zona verde de puntualidad (07:00 → umbral)
 * y manecillas reales para la hora de primer check-in.
 */
@Composable
private fun MiniAnalogClockChart(
    hour: Int?,
    minute: Int?,
    targetHour: Int,
    targetMinute: Int,
    timeText: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(62.dp)) {
            val radius = size.minDimension / 2f - 3.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)

            // Esfera base
            drawCircle(
                color = color.copy(alpha = 0.08f),
                radius = radius,
                center = center
            )
            drawCircle(
                color = color.copy(alpha = 0.28f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Zona de puntualidad (07:00 hasta umbral, ej. 08:10)
            val startHourAngle = -90f + 7f * 30f
            val endHourAngle = -90f + ((targetHour % 12) + targetMinute / 60f) * 30f
            val targetSweep = (endHourAngle - startHourAngle).coerceIn(10f, 90f)
            val arcInset = 4.dp.toPx()
            drawArc(
                color = IosSystemGreen.copy(alpha = 0.35f),
                startAngle = startHourAngle,
                sweepAngle = targetSweep,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = Size(size.width - arcInset * 2, size.height - arcInset * 2),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            // 12 marcas de hora
            for (i in 0 until 12) {
                val angleRad = ((-90.0 + i * 30.0) * PI / 180.0)
                val isMajor = i % 3 == 0
                val innerR = radius - if (isMajor) 5.dp.toPx() else 3.dp.toPx()
                val outerR = radius - 1.dp.toPx()
                drawLine(
                    color = IosLabelSecondary.copy(alpha = if (isMajor) 0.55f else 0.3f),
                    start = Offset(
                        center.x + (innerR * cos(angleRad)).toFloat(),
                        center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angleRad)).toFloat(),
                        center.y + (outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 1.4.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Manecillas reales si hay hora marcada
            if (hour != null && minute != null) {
                val hourAngleRad = ((-90.0 + ((hour % 12) + minute / 60.0) * 30.0) * PI / 180.0)
                val minAngleRad = ((-90.0 + minute * 6.0) * PI / 180.0)

                // Manecilla hora
                drawLine(
                    color = color,
                    start = center,
                    end = Offset(
                        center.x + (radius * 0.48f * cos(hourAngleRad)).toFloat(),
                        center.y + (radius * 0.48f * sin(hourAngleRad)).toFloat()
                    ),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Manecilla minuto
                drawLine(
                    color = IosLabelPrimary.copy(alpha = 0.85f),
                    start = center,
                    end = Offset(
                        center.x + (radius * 0.68f * cos(minAngleRad)).toFloat(),
                        center.y + (radius * 0.68f * sin(minAngleRad)).toFloat()
                    ),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                // Manecilla punteada en 08:10 cuando aún no marca
                val refRad = ((-90.0 + ((targetHour % 12) + targetMinute / 60.0) * 30.0) * PI / 180.0)
                drawLine(
                    color = IosLabelSecondary.copy(alpha = 0.45f),
                    start = center,
                    end = Offset(
                        center.x + (radius * 0.55f * cos(refRad)).toFloat(),
                        center.y + (radius * 0.55f * sin(refRad)).toFloat()
                    ),
                    strokeWidth = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                    cap = StrokeCap.Round
                )
            }

            // Pivote central
            drawCircle(
                color = color,
                radius = 2.6.dp.toPx(),
                center = center
            )
        }

        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = timeText,
                style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = color),
                maxLines = 1
            )
            Text(
                text = "inicio",
                style = TextStyle(fontSize = 9.sp, color = IosLabelSecondary)
            )
        }
    }
}

/**
 * 2. Visitas (5): Doble anillo concéntrico (exterior = App 50%, interior = Web 50%)
 * + resumen visual ponderado (cada visita App o Web aporta 0.5).
 */
@Composable
private fun MiniDualVisitRingsChart(
    appVisits: Int,
    webVisits: Int,
    planVisits: Int,
    weightedText: String,
    weightedPctText: String
) {
    val appRatio = if (planVisits > 0) (appVisits.toFloat() / planVisits.toFloat()).coerceIn(0f, 1f) else 0f
    val webRatio = if (planVisits > 0) (webVisits.toFloat() / planVisits.toFloat()).coerceIn(0f, 1f) else 0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(62.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeOuter = 5.5.dp.toPx()
                val strokeInner = 5.5.dp.toPx()
                val gap = 3.dp.toPx()

                // Anillo exterior: App (Azul)
                val outerInset = strokeOuter / 2f
                val outerSize = Size(size.width - strokeOuter, size.height - strokeOuter)
                drawArc(
                    color = IosSystemBlue.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(outerInset, outerInset),
                    size = outerSize,
                    style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                )
                if (appRatio > 0f) {
                    drawArc(
                        color = IosSystemBlue,
                        startAngle = -90f,
                        sweepAngle = appRatio * 360f,
                        useCenter = false,
                        topLeft = Offset(outerInset, outerInset),
                        size = outerSize,
                        style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                    )
                }

                // Anillo interior: Web (Verde)
                val innerInset = strokeOuter + gap + strokeInner / 2f
                val innerDim = (size.width - innerInset * 2f).coerceAtLeast(8f)
                val innerSize = Size(innerDim, innerDim)
                drawArc(
                    color = IosSystemGreen.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = innerSize,
                    style = Stroke(width = strokeInner, cap = StrokeCap.Round)
                )
                if (webRatio > 0f) {
                    drawArc(
                        color = IosSystemGreen,
                        startAngle = -90f,
                        sweepAngle = webRatio * 360f,
                        useCenter = false,
                        topLeft = Offset(innerInset, innerInset),
                        size = innerSize,
                        style = Stroke(width = strokeInner, cap = StrokeCap.Round)
                    )
                }
            }

            Text(
                text = weightedPctText,
                style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = IosLabelPrimary),
                maxLines = 1
            )
        }

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = weightedText,
                style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = IosLabelPrimary),
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(IosSystemBlue))
                Text(
                    text = "App $appVisits/$planVisits",
                    style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary),
                    maxLines = 1
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(IosSystemGreen))
                Text(
                    text = "Web $webVisits/$planVisits",
                    style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, color = IosLabelSecondary),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 3. Objetivo Diario (10): Gráfico de columnas verticales comparativas (Cuota vs Venta Hoy).
 */
@Composable
private fun MiniTargetBarsChart(
    progress: Float,
    color: Color,
    pctText: String,
    valueLabel: String,
    goalLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Columnas verticales
        Canvas(
            modifier = Modifier
                .width(64.dp)
                .height(64.dp)
        ) {
            val bottomPad = 6.dp.toPx()
            val topPad = 6.dp.toPx()
            val usableH = size.height - bottomPad - topPad
            val barW = 18.dp.toPx()
            val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())

            // Línea punteada de meta (cuota 100%)
            drawLine(
                color = IosLabelSecondary.copy(alpha = 0.35f),
                start = Offset(0f, topPad),
                end = Offset(size.width, topPad),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
            )

            // Línea base
            drawLine(
                color = IosLabelSecondary.copy(alpha = 0.25f),
                start = Offset(0f, size.height - bottomPad),
                end = Offset(size.width, size.height - bottomPad),
                strokeWidth = 1.2.dp.toPx()
            )

            // Columna izquierda: Cuota (100% referencia)
            val goalX = 6.dp.toPx()
            drawRoundRect(
                color = IosLabelSecondary.copy(alpha = 0.22f),
                topLeft = Offset(goalX, topPad),
                size = Size(barW, usableH),
                cornerRadius = corner
            )

            // Columna derecha: Venta Hoy
            val saleRatio = progress.coerceIn(0f, 1f)
            val saleH = (usableH * saleRatio).coerceAtLeast(if (saleRatio > 0f) 6.dp.toPx() else 3.dp.toPx())
            val saleX = size.width - barW - 6.dp.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(color, color.copy(alpha = 0.72f))
                ),
                topLeft = Offset(saleX, size.height - bottomPad - saleH),
                size = Size(barW, saleH),
                cornerRadius = corner
            )
        }

        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = pctText,
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color),
                maxLines = 1
            )
            Text(
                text = "Hoy $valueLabel",
                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = IosLabelPrimary),
                maxLines = 1
            )
            Text(
                text = "Meta $goalLabel",
                style = TextStyle(fontSize = 9.sp, color = IosLabelSecondary),
                maxLines = 1
            )
        }
    }
}

/**
 * 4. Efectividad (30): Velocímetro semicircular de 180° con aguja/indicador y marca de umbral (80%).
 */
@Composable
private fun MiniSemiGaugeChart(
    progress: Float,
    targetRatio: Float,
    color: Color,
    centerText: String
) {
    Box(
        modifier = Modifier
            .width(106.dp)
            .height(68.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .width(102.dp)
                .height(62.dp)
        ) {
            val strokePx = 8.dp.toPx()
            val radius = (size.width - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height - 6.dp.toPx())
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            // Pista semicircular 180°
            drawArc(
                color = color.copy(alpha = 0.16f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Arco activo
            val sweep = progress.coerceIn(0f, 1f) * 180f
            if (sweep > 0f) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.65f), color)
                    ),
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Marca de umbral (ej. 80%)
            val markerAngleRad = ((180.0 + targetRatio.coerceIn(0.05f, 0.98f) * 180.0) * PI / 180.0)
            val innerR = radius - strokePx * 0.65f
            val outerR = radius + strokePx * 0.65f
            drawLine(
                color = IosLabelPrimary.copy(alpha = 0.78f),
                start = Offset(
                    center.x + (innerR * cos(markerAngleRad)).toFloat(),
                    center.y + (innerR * sin(markerAngleRad)).toFloat()
                ),
                end = Offset(
                    center.x + (outerR * cos(markerAngleRad)).toFloat(),
                    center.y + (outerR * sin(markerAngleRad)).toFloat()
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Punto brillante en el extremo del valor actual
            val tipAngleRad = ((180.0 + sweep) * PI / 180.0)
            val tx = center.x + (radius * cos(tipAngleRad)).toFloat()
            val ty = center.y + (radius * sin(tipAngleRad)).toFloat()
            drawCircle(color = Color.White, radius = strokePx * 0.45f, center = Offset(tx, ty))
            drawCircle(color = color, radius = strokePx * 0.28f, center = Offset(tx, ty))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 2.dp)
        ) {
            Text(
                text = centerText,
                style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = IosLabelPrimary),
                maxLines = 1
            )
            Text(
                text = "efectividad",
                style = TextStyle(fontSize = 8.5.sp, color = IosLabelSecondary)
            )
        }
    }
}

/**
 * 5. Mín 70 (5): Barra apilada horizontal (verde ≥ Bs 70 vs rojo < Bs 70) + contadores visuales.
 */
@Composable
private fun MiniStackedMin70Chart(
    positiveCount: Int,
    negativeCount: Int,
    centerText: String
) {
    val total = positiveCount + negativeCount
    val posRatio = if (total > 0) positiveCount.toFloat() / total.toFloat() else 0f
    val negRatio = if (total > 0) negativeCount.toFloat() / total.toFloat() else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = centerText,
            style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = IosLabelPrimary)
        )

        // Barra apilada verde / roja
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = IosFillQuaternary,
                size = size,
                cornerRadius = r
            )
            if (total > 0) {
                val posW = size.width * posRatio
                if (posW > 0f) {
                    drawRoundRect(
                        color = IosSystemGreen,
                        topLeft = Offset.Zero,
                        size = Size(posW, size.height),
                        cornerRadius = r
                    )
                }
                val negW = size.width * negRatio
                if (negW > 0f) {
                    val gap = if (posW > 0f) 2.dp.toPx() else 0f
                    drawRoundRect(
                        color = IosSystemRed,
                        topLeft = Offset((posW + gap).coerceAtMost(size.width), 0f),
                        size = Size((negW - gap).coerceAtLeast(0f), size.height),
                        cornerRadius = r
                    )
                }
            }
        }

        // Mini leyendas de conteo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "✓ $positiveCount sobre",
                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = IosSystemGreen)
            )
            Text(
                text = "✕ $negativeCount bajo",
                style = TextStyle(fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (negativeCount > 0) IosSystemRed else IosLabelSecondary)
            )
        }
    }
}

/**
 * 6. Reposición (15): Gráfico Bullet horizontal con marcador vertical de meta (20%).
 * Ideal para metas porcentuales bajas donde un círculo luciría casi vacío incluso al cumplir.
 */
@Composable
private fun MiniBulletTargetChart(
    progress: Float,
    targetRatio: Float,
    color: Color,
    pctText: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = pctText,
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = color)
            )
            Text(
                text = "tasa",
                style = TextStyle(fontSize = 9.sp, color = IosLabelSecondary),
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }

        // Escala visual adaptada: si la meta es 20%, mostramos escala hasta max(50%, progreso+10%) para que el avance sea súper legible
        val scaleMax = maxOf(0.5f, targetRatio * 2.2f, progress).coerceAtMost(1f)
        val scaledProgress = (progress / scaleMax).coerceIn(0f, 1f)
        val scaledTarget = (targetRatio / scaleMax).coerceIn(0.08f, 0.94f)

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val barH = 10.dp.toPx()
            val yTop = (size.height - barH) / 2f
            val r = CornerRadius(barH / 2f, barH / 2f)

            // Zona cualitativa base
            drawRoundRect(
                color = IosFillQuaternary,
                topLeft = Offset(0f, yTop),
                size = Size(size.width, barH),
                cornerRadius = r
            )

            // Zona previa a la meta
            drawRoundRect(
                color = color.copy(alpha = 0.14f),
                topLeft = Offset(0f, yTop),
                size = Size(size.width * scaledTarget, barH),
                cornerRadius = r
            )

            // Barra de avance real
            val fillW = size.width * scaledProgress
            if (fillW > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(color.copy(alpha = 0.72f), color)),
                    topLeft = Offset(0f, yTop),
                    size = Size(fillW.coerceAtLeast(barH * 0.6f).coerceAtMost(size.width), barH),
                    cornerRadius = r
                )
            }

            // Línea vertical de meta
            val targetX = size.width * scaledTarget
            drawLine(
                color = IosLabelPrimary.copy(alpha = 0.8f),
                start = Offset(targetX, 1.dp.toPx()),
                end = Offset(targetX, size.height - 1.dp.toPx()),
                strokeWidth = 2.2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 7. Ampliación (Pend.): Anillo punteado limpio indicando estado pendiente de desarrollo.
 */
@Composable
private fun MiniPendingChart() {
    Box(
        modifier = Modifier.size(68.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.dp.toPx()
            val inset = strokePx / 2f
            drawArc(
                color = IosLabelSecondary.copy(alpha = 0.30f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokePx, size.height - strokePx),
                style = Stroke(
                    width = strokePx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                    cap = StrokeCap.Round
                )
            )
        }
        Text(
            text = "Pend.",
            style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = IosLabelSecondary)
        )
    }
}

/**
 * 8. Covers (5): Matriz Waffle de 10 puntos (2 filas × 5 columnas) con línea divisora de meta (50%).
 */
@Composable
private fun MiniWaffleMatrixChart(
    progress: Float,
    targetRatio: Float,
    color: Color,
    pctText: String
) {
    val filledDots = (progress.coerceIn(0f, 1f) * 10f).roundToInt()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = pctText,
            style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = color)
        )

        Canvas(
            modifier = Modifier
                .width(106.dp)
                .height(32.dp)
        ) {
            val cols = 5
            val rows = 2
            val dotR = 5.dp.toPx()
            val hSpacing = (size.width - dotR * 2f) / (cols - 1)
            val vSpacing = size.height - dotR * 2f

            // Dibujar 10 puntos (llenando columna por columna para que el 50% sea la mitad exacta)
            var idx = 0
            for (c in 0 until cols) {
                for (r in 0 until rows) {
                    val cx = dotR + c * hSpacing
                    val cy = dotR + r * vSpacing
                    val isFilled = idx < filledDots
                    drawCircle(
                        color = if (isFilled) color else color.copy(alpha = 0.16f),
                        radius = dotR,
                        center = Offset(cx, cy)
                    )
                    idx++
                }
            }

            // Línea vertical de referencia de meta (ej. 50% justo al centro)
            val targetX = size.width * targetRatio.coerceIn(0.1f, 0.9f)
            drawLine(
                color = IosLabelPrimary.copy(alpha = 0.55f),
                start = Offset(targetX, 0f),
                end = Offset(targetX, size.height),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f)),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun parseHourMinute(hhmm: String): Pair<Int, Int>? {
    val parts = hhmm.split(":")
    if (parts.size < 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    return h to m
}

private fun formatCompactAmount(amount: Double): String {
    return if (amount >= 1000.0) {
        String.format(Locale.US, "%.1fk", amount / 1000.0)
    } else {
        String.format(Locale.US, "%.0f", amount)
    }
}

private fun formatHalfVisit(value: Double): String {
    val isWhole = kotlin.math.abs(value - value.roundToInt()) < 0.01
    return if (isWhole) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}

private fun formatCleanPct(pct: Double): String {
    val rounded = (pct * 10.0).roundToInt() / 10.0
    return if (kotlin.math.abs(rounded - rounded.roundToInt()) < 0.01) {
        rounded.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}
