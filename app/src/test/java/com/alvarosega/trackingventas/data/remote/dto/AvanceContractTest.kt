package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers

class AvanceContractTest {

    private val gson = Gson()

    @Test
    fun retrofitEndpointsMatchSeparatedAvanceDiarioAndMensualPaths() {
        val diarioMethod = VisitaApiService::class.java.methods.firstOrNull { it.name == "getPizarraResumen" }
        assertNotNull(diarioMethod)
        assertEquals("api/avance/diario", diarioMethod!!.getAnnotation(GET::class.java)?.value)
        assertTrue(diarioMethod.getAnnotation(Headers::class.java)?.value?.contains("Accept: application/json") == true)

        val mensualRutaMethod = VisitaApiService::class.java.methods.firstOrNull { it.name == "getRutaAvance" }
        assertNotNull(mensualRutaMethod)
        assertEquals("api/avance/mensual", mensualRutaMethod!!.getAnnotation(GET::class.java)?.value)
        assertTrue(mensualRutaMethod.getAnnotation(Headers::class.java)?.value?.contains("Accept: application/json") == true)

        val mensualClienteMethod = VisitaApiService::class.java.methods.firstOrNull { it.name == "getAvanceCliente" }
        assertNotNull(mensualClienteMethod)
        assertEquals("api/avance/mensual/clientes/{clienteId}", mensualClienteMethod!!.getAnnotation(GET::class.java)?.value)
        assertTrue(mensualClienteMethod.getAnnotation(Headers::class.java)?.value?.contains("Accept: application/json") == true)
    }

    @Test
    fun parsesAvanceDiarioResponseWithoutRankingOrGlobalKpis() {
        val json = """
            {
              "status": "success",
              "fecha": "2026-12-26",
              "dia_semana": "Sábado",
              "mi_ruta": {
                "ruta": "TDB 7A",
                "vendedor": "NOMBRE VENDEDOR",
                "canal": "TDB",
                "score_total": 85,
                "aprobado": true,
                "kpis": {
                  "kpi1_horario": { "puntos": 10, "puntos_max": 10, "cumple": true },
                  "kpi2_visitas": { "puntos": 10, "puntos_max": 10, "cumple": true },
                  "kpi3_objetivo": { "puntos": 15, "puntos_max": 15, "cumple": true, "cuota_diaria": 1500.0, "venta_hoy": 1600.0 },
                  "kpi4_efectividad": { "puntos": 10, "puntos_max": 10, "cumple": true },
                  "kpi5_compra_minima": { "puntos": 10, "puntos_max": 10, "cumple": true },
                  "kpi6_reposicion": { "puntos": 10, "puntos_max": 10, "cumple": true },
                  "kpi7_ampliacion": { "puntos": 10, "puntos_max": 10, "cumple": true },
                  "kpi8_covers": { "puntos": 10, "puntos_max": 10, "cumple": true }
                }
              }
            }
        """.trimIndent()

        val dto = gson.fromJson(json, PizarraResponseDto::class.java)
        assertEquals("success", dto.status)
        assertEquals("2026-12-26", dto.fecha)
        assertEquals("Sábado", dto.diaSemana)
        assertNotNull(dto.miRuta)
        assertEquals("TDB 7A", dto.miRuta?.ruta)
        assertEquals("NOMBRE VENDEDOR", dto.miRuta?.vendedor)
        assertEquals("TDB", dto.miRuta?.canal)
        assertEquals(85, dto.miRuta?.scoreTotal)
        assertEquals(true, dto.miRuta?.aprobado)
        assertEquals(1500.0, dto.miRuta?.kpis?.kpi3Objetivo?.cuotaDiaria ?: 0.0, 0.001)
    }

    @Test
    fun parsesAvanceMensualRutaAndClienteResponses() {
        val rutaJson = """
            {
              "status": "success",
              "ruta": "TDB 7A",
              "fecha_corte": "2026-12-26",
              "objetivo_mensual": 45000.0,
              "objetivo_al_dia": 32000.0,
              "venta_acumulada": 28500.5,
              "pct_avance": 89.1
            }
        """.trimIndent()
        val ruta = gson.fromJson(rutaJson, RutaAvanceResponseDto::class.java)
        assertEquals("success", ruta.status)
        assertEquals("TDB 7A", ruta.ruta)
        assertEquals("2026-12-26", ruta.fechaCorte)
        assertEquals(45000.0, ruta.objetivoMensual, 0.001)
        assertEquals(32000.0, ruta.objetivoAlDia, 0.001)
        assertEquals(28500.5, ruta.ventaAcumulada, 0.001)
        assertEquals(89.1, ruta.pctAvance, 0.001)

        val clienteJson = """
            {
              "status": "success",
              "cliente_id": 12345,
              "objetivo_al_dia": 450.0,
              "venta_acumulada": 320.5
            }
        """.trimIndent()
        val cliente = gson.fromJson(clienteJson, ClienteAvanceResponseDto::class.java)
        assertEquals("success", cliente.status)
        assertEquals(12345L, cliente.clienteId)
        assertEquals(450.0, cliente.objetivoAlDia, 0.001)
        assertEquals(320.5, cliente.ventaAcumulada, 0.001)
    }

    @Test
    fun kpiDtosDoNotDependOnRemovedNombreField() {
        val kpiClasses = listOf(
            KpiHorarioDto::class.java,
            KpiVisitasDto::class.java,
            KpiObjetivoDto::class.java,
            KpiEfectividadDto::class.java,
            KpiCompraMinimaDto::class.java,
            KpiReposicionDto::class.java,
            KpiAmpliacionDto::class.java,
            KpiCoversDto::class.java
        )
        kpiClasses.forEach { clazz ->
            val fields = clazz.declaredFields.map { it.name }.toSet()
            assertTrue(
                "${clazz.simpleName} no debe contener el campo eliminado 'nombre'",
                !fields.contains("nombre")
            )
        }
    }
}
