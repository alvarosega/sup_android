package com.alvarosega.trackingventas.ui.pizarra

import com.alvarosega.trackingventas.data.remote.dto.KpisDetalleDto
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class SemaforoNivel {
    VERDE,
    AMARILLO,
    ROJO,
    POR_INICIAR
}

enum class EstadoJornada {
    POR_INICIAR,
    EN_CURSO,
    FINALIZADA
}

data class SemaforoDesempenoResult(
    val nivel: SemaforoNivel,
    val estadoJornada: EstadoJornada,
    val etiquetaEstado: String,
    val ritmoPct: Double,
    val desempenoPonderadoPct: Double,
    val puntosPonderados: Double,
    val pesoTotalActivo: Int,
    val tiempoTranscurridoPct: Double,
    val esperadoAhoraPct: Double,
    val horaInicioLabel: String,
    val horaFinLabel: String,
    val horaActualLabel: String
)

object PizarraSemaforoCalculator {

    private const val DEFAULT_START_MINUTES = 8 * 60   // 08:00
    private const val DEFAULT_END_MINUTES = 18 * 60    // 18:00
    private const val MIN_ELAPSED_DIVISOR_PCT = 2.0    // Evita divisiones extremas en los primeros ~12 min
    private val TIME_REGEX = Regex("(\\d{1,2}):(\\d{2})")
    private val BOLIVIA_TZ: TimeZone = TimeZone.getTimeZone("America/La_Paz")

    fun calcular(
        kpis: KpisDetalleDto,
        workdayLimitTime: String?,
        pizarraFecha: String?,
        currentTimeMillis: Long
    ): SemaforoDesempenoResult {
        val (startMinutes, endMinutes) = parseWorkdayWindow(workdayLimitTime)
        val horaInicioLabel = formatMinutesAsHHmm(startMinutes)
        val horaFinLabel = formatMinutesAsHHmm(endMinutes)

        // Hora actual en zona horaria de Bolivia (GMT-4)
        val cal = Calendar.getInstance(BOLIVIA_TZ).apply {
            timeInMillis = currentTimeMillis
        }
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = BOLIVIA_TZ
        }.format(Date(currentTimeMillis))
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val horaActualLabel = formatMinutesAsHHmm(nowMinutes)

        val isPastDate = !pizarraFecha.isNullOrBlank() && pizarraFecha.take(10) < todayStr
        val totalDuration = (endMinutes - startMinutes).coerceAtLeast(1).toDouble()

        val estadoJornada: EstadoJornada
        val tiempoTranscurridoPct: Double

        when {
            isPastDate -> {
                estadoJornada = EstadoJornada.FINALIZADA
                tiempoTranscurridoPct = 100.0
            }
            nowMinutes < startMinutes -> {
                estadoJornada = EstadoJornada.POR_INICIAR
                tiempoTranscurridoPct = 0.0
            }
            nowMinutes >= endMinutes -> {
                estadoJornada = EstadoJornada.FINALIZADA
                tiempoTranscurridoPct = 100.0
            }
            else -> {
                estadoJornada = EstadoJornada.EN_CURSO
                tiempoTranscurridoPct = (((nowMinutes - startMinutes).toDouble() / totalDuration) * 100.0)
                    .coerceIn(0.0, 100.0)
            }
        }

        // Ponderación proporcional (Opción A) de todos los KPIs activos de la Pizarra Unilever
        var puntosPonderados = 0.0
        var pesoTotalActivo = 0

        // 1. Horario (10)
        kpis.kpi1Horario?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 10
            val ratio = when {
                k.cumple == true -> 1.0
                (k.puntos ?: 0) > 0 -> ((k.puntos ?: 0).toDouble() / peso.toDouble()).coerceIn(0.0, 1.0)
                else -> 0.0
            }
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        // 2. Visitas (5) — Ponderado 50% App + 50% Web (cada una cuenta 0.5)
        kpis.kpi2Visitas?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 5
            val plan = k.carteraPlan ?: 0
            val appVis = (k.visitadosApp ?: 0).coerceAtLeast(0)
            val webVis = (k.visitadosWeb ?: 0).coerceAtLeast(0)
            val hasSplitData = (k.visitadosApp != null || k.visitadosWeb != null) &&
                (appVis > 0 || webVis > 0 || (k.totalVisitados ?: 0) == 0)
            val visitasPonderadas = if (hasSplitData) {
                val appCapped = if (plan > 0) appVis.coerceAtMost(plan) else appVis
                val webCapped = if (plan > 0) webVis.coerceAtMost(plan) else webVis
                (appCapped + webCapped) / 2.0
            } else {
                (k.totalVisitados ?: k.visitadosActivos ?: 0).toDouble()
            }
            val pct = if (plan > 0) {
                (visitasPonderadas / plan.toDouble()) * 100.0
            } else {
                k.coberturaPct ?: 0.0
            }
            val ratio = (pct / 100.0).coerceIn(0.0, 1.0)
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        // 3. Objetivo Diario (10)
        kpis.kpi3Objetivo?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 10
            val cuota = k.cuotaDiaria ?: 0.0
            val venta = k.ventaHoy ?: 0.0
            val pct = k.alcancePct ?: if (cuota > 0.0) (venta / cuota) * 100.0 else 0.0
            val ratio = (pct / 100.0).coerceIn(0.0, 1.0)
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        // 4. Efectividad (30)
        kpis.kpi4Efectividad?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 30
            val umbral = k.umbralPct?.takeIf { it > 0.0 } ?: 80.0
            val pct = k.efectividadPct ?: 0.0
            val ratio = if (k.cumple == true) 1.0 else (pct / umbral).coerceIn(0.0, 1.0)
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        // 5. Mín 70 (5)
        kpis.kpi5CompraMinima?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 5
            val sobre = k.compradoresSobreUmbral ?: 0
            val bajo = k.compradoresBajoUmbral ?: 0
            val total = (sobre + bajo).coerceAtLeast(k.compradores ?: 0)
            val ratio = when {
                k.cumple == true -> 1.0
                total > 0 -> (sobre.toDouble() / total.toDouble()).coerceIn(0.0, 1.0)
                else -> 0.0
            }
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        // 6. Reposición (15)
        kpis.kpi6Reposicion?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 15
            val umbral = k.umbralPct?.takeIf { it > 0.0 } ?: 20.0
            val pct = k.tasaPct ?: 0.0
            val ratio = if (k.cumple == true) 1.0 else (pct / umbral).coerceIn(0.0, 1.0)
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        // 7. Ampliación (solo si deja de estar pendiente de desarrollo)
        kpis.kpi7Ampliacion?.let { amp ->
            val isPendiente = amp.pendienteDesarrollo == true ||
                amp.estado == "PENDIENTE_DESARROLLO" ||
                amp.evaluado == false
            if (!isPendiente) {
                val peso = amp.puntosMax?.takeIf { it > 0 } ?: 20
                val umbral = amp.umbralPct?.takeIf { it > 0.0 } ?: 30.0
                val pct = amp.tasaPct ?: 0.0
                val ratio = if (amp.cumple == true) 1.0 else (pct / umbral).coerceIn(0.0, 1.0)
                puntosPonderados += peso * ratio
                pesoTotalActivo += peso
            }
        }

        // 8. Covers (5)
        kpis.kpi8Covers?.let { k ->
            val peso = k.puntosMax?.takeIf { it > 0 } ?: 5
            val umbral = k.umbralPct?.takeIf { it > 0.0 } ?: 50.0
            val pct = k.tasaPct ?: 0.0
            val ratio = if (k.cumple == true) 1.0 else (pct / umbral).coerceIn(0.0, 1.0)
            puntosPonderados += peso * ratio
            pesoTotalActivo += peso
        }

        val desempenoPonderadoPct = if (pesoTotalActivo > 0) {
            ((puntosPonderados / pesoTotalActivo.toDouble()) * 100.0).coerceIn(0.0, 100.0)
        } else {
            0.0
        }

        // Índice de ritmo vs jornada laboral:
        // Rojo: <= 40% | Amarillo: > 40% y <= 60% | Verde: > 60%
        val esperadoAhoraPct = tiempoTranscurridoPct
        val nivel: SemaforoNivel
        val ritmoPct: Double
        val etiquetaEstado: String

        when (estadoJornada) {
            EstadoJornada.POR_INICIAR -> {
                if (desempenoPonderadoPct > 0.0) {
                    ritmoPct = 100.0
                    nivel = SemaforoNivel.VERDE
                    etiquetaEstado = "ADELANTADO"
                } else {
                    ritmoPct = 0.0
                    nivel = SemaforoNivel.POR_INICIAR
                    etiquetaEstado = "POR INICIAR"
                }
            }
            EstadoJornada.EN_CURSO -> {
                val divisor = tiempoTranscurridoPct.coerceAtLeast(MIN_ELAPSED_DIVISOR_PCT)
                ritmoPct = ((desempenoPonderadoPct / divisor) * 100.0).coerceIn(0.0, 150.0)
                nivel = clasificarRitmo(ritmoPct)
                etiquetaEstado = when (nivel) {
                    SemaforoNivel.VERDE -> "EN RITMO"
                    SemaforoNivel.AMARILLO -> "ATENCIÓN"
                    SemaforoNivel.ROJO -> "ATRASADO"
                    SemaforoNivel.POR_INICIAR -> "POR INICIAR"
                }
            }
            EstadoJornada.FINALIZADA -> {
                ritmoPct = desempenoPonderadoPct
                nivel = clasificarRitmo(ritmoPct)
                etiquetaEstado = when (nivel) {
                    SemaforoNivel.VERDE -> "ÓPTIMO"
                    SemaforoNivel.AMARILLO -> "REGULAR"
                    SemaforoNivel.ROJO -> "CRÍTICO"
                    SemaforoNivel.POR_INICIAR -> "POR INICIAR"
                }
            }
        }

        return SemaforoDesempenoResult(
            nivel = nivel,
            estadoJornada = estadoJornada,
            etiquetaEstado = etiquetaEstado,
            ritmoPct = ritmoPct,
            desempenoPonderadoPct = desempenoPonderadoPct,
            puntosPonderados = puntosPonderados,
            pesoTotalActivo = pesoTotalActivo,
            tiempoTranscurridoPct = tiempoTranscurridoPct,
            esperadoAhoraPct = esperadoAhoraPct,
            horaInicioLabel = horaInicioLabel,
            horaFinLabel = horaFinLabel,
            horaActualLabel = if (isPastDate) horaFinLabel else horaActualLabel
        )
    }

    private fun clasificarRitmo(pct: Double): SemaforoNivel = when {
        pct <= 40.0 -> SemaforoNivel.ROJO
        pct <= 60.0 -> SemaforoNivel.AMARILLO
        else -> SemaforoNivel.VERDE
    }

    /**
     * Interpreta `limit_time`:
     * - Si viene un rango (ej. "08:00 - 18:00"), usa inicio y fin del rango.
     * - Si viene una sola hora (ej. "18:00"), usa 08:00 como inicio y esa hora como fin.
     * - Si es nulo o inválido, usa 08:00 a 18:00.
     */
    private fun parseWorkdayWindow(limitTime: String?): Pair<Int, Int> {
        if (limitTime.isNullOrBlank()) {
            return DEFAULT_START_MINUTES to DEFAULT_END_MINUTES
        }
        val matches = TIME_REGEX.findAll(limitTime).mapNotNull { match ->
            val h = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val m = match.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            if (h in 0..23 && m in 0..59) h * 60 + m else null
        }.toList()

        val (start, end) = when {
            matches.size >= 2 -> matches[0] to matches[1]
            matches.size == 1 -> DEFAULT_START_MINUTES to matches[0]
            else -> DEFAULT_START_MINUTES to DEFAULT_END_MINUTES
        }

        return if (end > start) start to end else DEFAULT_START_MINUTES to DEFAULT_END_MINUTES
    }

    private fun formatMinutesAsHHmm(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.US, "%02d:%02d", clamped / 60, clamped % 60)
    }
}
