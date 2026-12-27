package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

class PedidosRechazadosContractTest {

    private val gson = Gson()

    @Test
    fun visitaApiService_usesOnlyPedidosRechazadosPrefixWithAcceptJson() {
        val methods = VisitaApiService::class.java.declaredMethods
        val allPaths = methods.flatMap { method ->
            listOfNotNull(
                method.getAnnotation(GET::class.java)?.value,
                method.getAnnotation(POST::class.java)?.value
            )
        }

        // Cero alias antiguos retirados
        assertTrue(allPaths.none { it.contains("api/rechazos", ignoreCase = true) })
        assertTrue(allPaths.none { it.contains("api/pedido-rechazado", ignoreCase = true) })
        assertTrue(allPaths.none { it.contains("api/pedidos_rechazados", ignoreCase = true) })

        // Endpoints exactos vigentes bajo /api/pedidos-rechazados/*
        assertTrue(allPaths.contains("api/pedidos-rechazados/resumen"))
        assertTrue(allPaths.contains("api/pedidos-rechazados/motivos"))
        assertTrue(allPaths.contains("api/pedidos-rechazados/distribuidores"))
        assertTrue(allPaths.contains("api/pedidos-rechazados/preventas-pendientes"))
        assertTrue(allPaths.contains("api/pedidos-rechazados/historial"))
        assertTrue(allPaths.contains("api/pedidos-rechazados"))

        val requiredMethods = setOf(
            "getPedidosRechazadosResumen",
            "getMotivosRechazo",
            "getDistribuidores",
            "getPreventasPendientes",
            "getHistorialRechazos",
            "storePedidoRechazadoMultipart"
        )
        for (name in requiredMethods) {
            val method = methods.firstOrNull { it.name == name }
            assertNotNull("Método $name debe existir en VisitaApiService", method)
            val headers = method!!.getAnnotation(Headers::class.java)?.value?.toList().orEmpty()
            assertTrue(
                "$name debe incluir header Accept: application/json",
                headers.any { it.equals("Accept: application/json", ignoreCase = true) }
            )
        }
    }

    @Test
    fun parsesResumenAndMotivosCatalog() {
        val resumen = gson.fromJson("""{ "total_pendientes": 3 }""", PedidosRechazadosResumenResponseDto::class.java)
        assertEquals(3, resumen.totalPendientes)

        val motivosJson = """
            {
              "success": true,
              "motivos": [
                { "id": 1, "codigo": "SIN_DINERO", "nombre": "Cliente sin dinero" },
                { "id": 2, "codigo": "CERRADO", "nombre": "Local cerrado" }
              ]
            }
        """.trimIndent()
        val motivos = gson.fromJson(motivosJson, MotivosResponseDto::class.java)
        assertTrue(motivos.success)
        assertEquals(2, motivos.motivos.size)
        assertEquals("SIN_DINERO", motivos.motivos[0].codigo)
        assertEquals("Cliente sin dinero", motivos.motivos[0].nombre)
    }

    @Test
    fun parsesDistribuidoresExclusivelyFromDataKey() {
        val cleanJson = """
            {
              "success": true,
              "total": 2,
              "data": [
                { "id": 10, "nombre": "JUAN PEREZ" },
                { "id": 11, "nombre": "CARLOS LOPEZ" }
              ]
            }
        """.trimIndent()
        val parsed = gson.fromJson(cleanJson, DistribuidoresResponseDto::class.java)
        assertTrue(parsed.success)
        assertEquals(2, parsed.total)
        assertEquals(2, parsed.data.size)
        assertEquals("JUAN PEREZ", parsed.data[0].nombre)

        // Claves duplicadas retiradas ya no deben mapearse
        val legacyJson = """
            {
              "success": true,
              "distribuidores": [{ "id": 1, "nombre": "OLD" }],
              "repartidores": [{ "id": 2, "nombre": "OLD2" }]
            }
        """.trimIndent()
        val legacyParsed = gson.fromJson(legacyJson, DistribuidoresResponseDto::class.java)
        assertTrue(legacyParsed.data.isEmpty())
    }

    @Test
    fun parsesPreventasPendientesAndHistorialExclusivelyFromDataKey() {
        val preventasJson = """
            {
              "success": true,
              "total": 1,
              "filtros": { "dias": 30 },
              "data": [
                {
                  "nro_preventa": 77889,
                  "cliente_id": "12345",
                  "cliente_nombre": "TIENDA DOÑA MARIA",
                  "tipo_sugerido": "PARCIAL"
                }
              ]
            }
        """.trimIndent()
        val preventas = gson.fromJson(preventasJson, PreventasPendientesResponseDto::class.java)
        assertTrue(preventas.success)
        assertEquals(1, preventas.total)
        assertEquals(1, preventas.data.size)
        assertEquals(77889L, preventas.data.first().nroPreventa)

        val legacyPreventas = """{ "success": true, "preventas": [{ "nro_preventa": 1 }], "pedidos": [{ "nro_preventa": 2 }], "items": [{ "nro_preventa": 3 }] }"""
        assertTrue(gson.fromJson(legacyPreventas, PreventasPendientesResponseDto::class.java).data.isEmpty())

        val historialJson = """
            {
              "success": true,
              "fecha": "2026-12-27",
              "dias": 30,
              "total": 1,
              "data": [
                {
                  "id": 500,
                  "uuid": "abc-123",
                  "nro_preventa": 77889,
                  "cliente_id": "12345",
                  "cliente_nombre": "TIENDA DOÑA MARIA",
                  "motivo": "CERRADO",
                  "tipo_rechazo": "TOTAL",
                  "fecha_rechazo": "2026-12-26 11:00:00"
                }
              ]
            }
        """.trimIndent()
        val historial = gson.fromJson(historialJson, HistorialResponseDto::class.java)
        assertTrue(historial.success)
        assertEquals("2026-12-27", historial.fecha)
        assertEquals(30, historial.dias)
        assertEquals(1, historial.total)
        assertEquals(1, historial.data.size)
        assertEquals("abc-123", historial.data.first().uuid)

        val legacyHistorial = """{ "success": true, "rechazos": [{ "id": 1, "uuid": "x", "cliente_id": "1", "motivo": "A" }] }"""
        assertTrue(gson.fromJson(legacyHistorial, HistorialResponseDto::class.java).data.isEmpty())
    }
}
