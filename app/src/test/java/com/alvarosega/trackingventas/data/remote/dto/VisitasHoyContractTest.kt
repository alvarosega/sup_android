package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class VisitasHoyContractTest {

    private val gson = Gson()

    @Test
    fun `parsea exactamente el contrato JSON de GET api visitas hoy`() {
        val json = """
            [
              { "cliente_id": 12345, "estado": "PREVENTA", "es_preventa": true },
              { "cliente_id": 67890, "estado": "TIENDA_CERRADA", "es_preventa": false }
            ]
        """.trimIndent()

        val type = object : TypeToken<List<VisitaHoyDto>>() {}.type
        val parsed: List<VisitaHoyDto> = gson.fromJson(json, type)

        assertEquals(2, parsed.size)
        assertEquals(12345L, parsed[0].clienteId)
        assertEquals("PREVENTA", parsed[0].estado)
        assertTrue(parsed[0].esPreventa)

        assertEquals(67890L, parsed[1].clienteId)
        assertEquals("TIENDA_CERRADA", parsed[1].estado)
        assertFalse(parsed[1].esPreventa)
    }

    @Test
    fun `aplica las 3 reglas de coloreado combinando servidor y visitas offline en Room`() {
        val server = listOf(
            VisitaHoyDto(clienteId = 100L, estado = "PREVENTA", esPreventa = true),
            VisitaHoyDto(clienteId = 200L, estado = "TIENDA_CERRADA", esPreventa = false)
        )
        val localRoom = listOf(
            VisitaHoyLocalProjection(clientId = 300L, status = "PREVENTA"),
            VisitaHoyLocalProjection(clientId = 400L, status = "SIN_DINERO")
        )

        val summary = VisitaHoyStatusResolver.merge(server, localRoom)

        // 1. Cliente no visitado (ni servidor ni Room) -> null (pin normal / azul)
        assertFalse(summary.isVisited(999L))
        assertNull(summary.isPreventa(999L))

        // 2. Visitados con preventa -> true (pin verde)
        assertEquals(true, summary.isPreventa(100L))
        assertEquals(true, summary.isPreventa(300L))

        // 3. Visitados sin preventa -> false (pin rojo)
        assertEquals(false, summary.isPreventa(200L))
        assertEquals(false, summary.isPreventa(400L))

        // Contadores para la pantalla principal
        assertEquals(4, summary.totalVisitedCount)
        assertEquals(2, summary.preventaCount)
        assertEquals(2, summary.sinPreventaCount)
    }

    @Test
    fun `deduplica el mismo cliente entre servidor y Room y prioriza Preventa sobre otro estado`() {
        val server = listOf(
            VisitaHoyDto(clienteId = 12345L, estado = "TIENDA_CERRADA", esPreventa = false)
        )
        val localRoom = listOf(
            VisitaHoyLocalProjection(clientId = 12345L, status = "PREVENTA"),
            VisitaHoyLocalProjection(clientId = 12345L, status = "TIENDA_CERRADA")
        )

        val summary = VisitaHoyStatusResolver.merge(server, localRoom)

        assertEquals(1, summary.totalVisitedCount)
        assertEquals(1, summary.preventaCount)
        assertEquals(0, summary.sinPreventaCount)
        assertEquals(true, summary.isPreventa(12345L))
    }

    @Test
    fun `cache diario de visitas hoy persiste por fecha y ruta y se limpia en clearAll`() {
        val tempDir = Files.createTempDirectory("visitas_hoy_cache_test").toFile()
        try {
            val cache = MapDailyCacheManager(tempDir)
            val items = listOf(
                VisitaHoyDto(clienteId = 12345L, estado = "PREVENTA", esPreventa = true),
                VisitaHoyDto(clienteId = 67890L, estado = "AUSENTE", esPreventa = false)
            )

            cache.saveVisitasHoyForDate(date = "2026-12-27", route = "TDB 7A", visitas = items)

            // Mismo día y ruta -> hit
            val sameDay = cache.getVisitasHoyForDate(date = "2026-12-27", route = "TDB 7A")
            assertEquals(items, sameDay)

            // Día siguiente -> miss (nunca contamina con visitas de ayer)
            assertNull(cache.getVisitasHoyForDate(date = "2026-12-28", route = "TDB 7A"))

            // Otra ruta -> miss
            assertNull(cache.getVisitasHoyForDate(date = "2026-12-27", route = "TDB 8B"))

            // Reinicio de proceso (nueva instancia leyendo del mismo disco) -> hit
            val coldStartCache = MapDailyCacheManager(tempDir)
            assertEquals(items, coldStartCache.getVisitasHoyForDate(date = "2026-12-27", route = "TDB 7A"))

            // Logout -> clearAll borra caché
            coldStartCache.clearAll()
            assertNull(coldStartCache.getVisitasHoyForDate(date = "2026-12-27", route = "TDB 7A"))
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
