package com.alvarosega.trackingventas.ui.pizarra

import com.alvarosega.trackingventas.data.remote.dto.KpiAmpliacionDto
import com.alvarosega.trackingventas.data.remote.dto.KpiCompraMinimaDto
import com.alvarosega.trackingventas.data.remote.dto.KpiCoversDto
import com.alvarosega.trackingventas.data.remote.dto.KpiEfectividadDto
import com.alvarosega.trackingventas.data.remote.dto.KpiHorarioDto
import com.alvarosega.trackingventas.data.remote.dto.KpiObjetivoDto
import com.alvarosega.trackingventas.data.remote.dto.KpiReposicionDto
import com.alvarosega.trackingventas.data.remote.dto.KpiVisitasDto
import com.alvarosega.trackingventas.data.remote.dto.KpisDetalleDto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PizarraSemaforoCalculatorTest {

    private val boliviaTz = TimeZone.getTimeZone("America/La_Paz")

    private fun boliviaTimeMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(boliviaTz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun buildKpis(
        horarioCumple: Boolean = false,
        appVis: Int = 0,
        webVis: Int = 0,
        plan: Int = 40,
        objetivoPct: Double = 0.0,
        efectividadPct: Double = 0.0,
        sobre70: Int = 0,
        bajo70: Int = 0,
        reposicionPct: Double = 0.0,
        coversPct: Double = 0.0
    ): KpisDetalleDto = KpisDetalleDto(
        kpi1Horario = KpiHorarioDto(puntos = if (horarioCumple) 10 else 0, puntosMax = 10, cumple = horarioCumple),
        kpi2Visitas = KpiVisitasDto(puntos = 0, puntosMax = 5, carteraPlan = plan, visitadosApp = appVis, visitadosWeb = webVis),
        kpi3Objetivo = KpiObjetivoDto(puntos = 0, puntosMax = 10, alcancePct = objetivoPct),
        kpi4Efectividad = KpiEfectividadDto(puntos = 0, puntosMax = 30, efectividadPct = efectividadPct, umbralPct = 80.0),
        kpi5CompraMinima = KpiCompraMinimaDto(puntos = 0, puntosMax = 5, compradoresSobreUmbral = sobre70, compradoresBajoUmbral = bajo70),
        kpi6Reposicion = KpiReposicionDto(puntos = 0, puntosMax = 15, tasaPct = reposicionPct, umbralPct = 20.0),
        kpi7Ampliacion = KpiAmpliacionDto(puntos = 0, puntosMax = 20, pendienteDesarrollo = true, evaluado = false),
        kpi8Covers = KpiCoversDto(puntos = 0, puntosMax = 5, tasaPct = coversPct, umbralPct = 50.0)
    )

    @Test
    fun midWorkday_greenWhenAbove60PercentPace() {
        // 13:00 en jornada 08:00-18:00 => 50% de jornada transcurrida
        // Desempeño ponderado: Horario 10 + Visitas (50%->2.5) + Obj (50%->5) + Efec (40/80->15) = 32.5 / 80 = 40.625%
        // Ritmo = 40.625 / 50 = 81.25% => VERDE (> 60%)
        val now = boliviaTimeMillis(2026, 12, 8, 13, 0)
        val kpis = buildKpis(
            horarioCumple = true,
            appVis = 20,
            webVis = 20,
            plan = 40,
            objetivoPct = 50.0,
            efectividadPct = 40.0
        )

        val res = PizarraSemaforoCalculator.calcular(
            kpis = kpis,
            workdayLimitTime = "18:00",
            pizarraFecha = "2026-12-08",
            currentTimeMillis = now
        )

        assertEquals(EstadoJornada.EN_CURSO, res.estadoJornada)
        assertEquals(80, res.pesoTotalActivo)
        assertEquals(50.0, res.tiempoTranscurridoPct, 0.01)
        assertEquals(32.5, res.puntosPonderados, 0.01)
        assertEquals(81.25, res.ritmoPct, 0.01)
        assertEquals(SemaforoNivel.VERDE, res.nivel)
    }

    @Test
    fun midWorkday_yellowBetween41And60PercentPace() {
        // 13:00 en jornada 08:00-18:00 => 50% jornada
        // Desempeño ponderado: Horario 10 + Efectividad (26.67/80 -> 10 pts) = 20 / 80 = 25%
        // Ritmo = 25 / 50 = 50% => AMARILLO (41%..60%)
        val now = boliviaTimeMillis(2026, 12, 8, 13, 0)
        val kpis = buildKpis(
            horarioCumple = true,
            efectividadPct = 80.0 / 3.0
        )

        val res = PizarraSemaforoCalculator.calcular(
            kpis = kpis,
            workdayLimitTime = "18:00",
            pizarraFecha = "2026-12-08",
            currentTimeMillis = now
        )

        assertEquals(50.0, res.ritmoPct, 0.1)
        assertEquals(SemaforoNivel.AMARILLO, res.nivel)
    }

    @Test
    fun midWorkday_redAtOrBelow40PercentPace() {
        // 13:00 en jornada 08:00-18:00 => 50% jornada
        // Desempeño ponderado: 16 / 80 = 20% => Ritmo = 20 / 50 = 40.0% => ROJO (<= 40%)
        val now = boliviaTimeMillis(2026, 12, 8, 13, 0)
        val kpis = buildKpis(
            horarioCumple = true, // 10 pts
            objetivoPct = 60.0    // 6 pts => total 16 pts
        )

        val res = PizarraSemaforoCalculator.calcular(
            kpis = kpis,
            workdayLimitTime = "18:00",
            pizarraFecha = "2026-12-08",
            currentTimeMillis = now
        )

        assertEquals(40.0, res.ritmoPct, 0.01)
        assertEquals(SemaforoNivel.ROJO, res.nivel)
    }

    @Test
    fun parsesRangeScheduleAndBeforeStartState() {
        val now = boliviaTimeMillis(2026, 12, 8, 7, 30)
        val kpis = buildKpis()

        val res = PizarraSemaforoCalculator.calcular(
            kpis = kpis,
            workdayLimitTime = "08:30 - 17:30",
            pizarraFecha = "2026-12-08",
            currentTimeMillis = now
        )

        assertEquals("08:30", res.horaInicioLabel)
        assertEquals("17:30", res.horaFinLabel)
        assertEquals(EstadoJornada.POR_INICIAR, res.estadoJornada)
        assertEquals(SemaforoNivel.POR_INICIAR, res.nivel)
    }

    @Test
    fun visitsWeight50AppAnd50WebCorrectly() {
        // 37/38 en App y 38/38 en Web => 37.5 / 38 visitas => 5 * (37.5/38) = 4.9342 pts
        val now = boliviaTimeMillis(2026, 12, 8, 18, 30)
        val kpis = buildKpis(
            appVis = 37,
            webVis = 38,
            plan = 38
        )

        val res = PizarraSemaforoCalculator.calcular(
            kpis = kpis,
            workdayLimitTime = "18:00",
            pizarraFecha = "2026-12-08",
            currentTimeMillis = now
        )

        assertEquals(EstadoJornada.FINALIZADA, res.estadoJornada)
        assertEquals(5.0 * (37.5 / 38.0), res.puntosPonderados, 0.01)
    }
}
