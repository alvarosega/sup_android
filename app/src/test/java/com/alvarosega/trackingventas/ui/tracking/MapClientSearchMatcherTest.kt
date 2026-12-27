package com.alvarosega.trackingventas.ui.tracking

import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MapClientSearchMatcherTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun pin(
        id: Long,
        name: String = "",
        day: String = "Lunes"
    ) = PlanRuteoEntity(
        clientId = id,
        clientName = name,
        route = "R01",
        day = day,
        address = null,
        latitude = -16.5,
        longitude = -68.15,
        status = "day"
    )

    @Test
    fun `search by exact client code ranks exact match first and accepts hash prefix`() {
        val clients = listOf(
            pin(12345L, "Tienda A"),
            pin(123L, "Tienda Exacta"),
            pin(91230L, "Tienda B")
        )

        val result = MapClientSearchMatcher.filter(clients = clients, query = "#123")

        assertEquals(listOf(123L, 12345L, 91230L), result.map { it.client.clientId })
    }

    @Test
    fun `search by client name is case and accent insensitive using directory names`() {
        val clients = listOf(
            pin(1001L, ""),
            pin(1002L, ""),
            pin(1003L, "")
        )
        val directory = mapOf(
            1001L to "Almacén San José",
            1002L to "Kiosco María",
            1003L to "Ferretería Norte"
        )

        val result = MapClientSearchMatcher.filter(
            clients = clients,
            query = "almacen jose",
            directoryNames = directory
        )

        assertEquals(1, result.size)
        assertEquals(1001L, result.first().client.clientId)
        assertEquals("Almacén San José", result.first().displayName)
    }

    @Test
    fun `detail client name overrides empty pin name and directory name`() {
        val basePin = pin(555L, "")
        val detailed = basePin.copy(clientName = "Minimarket Central", day = "Martes")

        val result = MapClientSearchMatcher.filter(
            clients = listOf(basePin),
            query = "central",
            directoryNames = mapOf(555L to "Nombre Antiguo"),
            detailClients = mapOf(555L to detailed)
        )

        assertEquals(1, result.size)
        assertEquals("Minimarket Central", result.first().displayName)
    }

    @Test
    fun `blank query returns clients sorted alphabetically with unnamed last`() {
        val clients = listOf(
            pin(30L, ""),
            pin(10L, "Zapatería"),
            pin(20L, "Abarrotes")
        )

        val result = MapClientSearchMatcher.filter(clients = clients, query = "")

        assertEquals(listOf(20L, 10L, 30L), result.map { it.client.clientId })
    }

    @Test
    fun `daily cache persists and clears client search directory by date and route`() {
        val dir = tempFolder.newFolder("cache_dir")
        val cache = MapDailyCacheManager(dir)

        cache.saveClientDirectoryForDate(
            date = "2026-04-20",
            route = "R01",
            namesById = mapOf(101L to "Tienda Sol", 202L to "Bazar Luna")
        )

        val freshInstance = MapDailyCacheManager(dir)
        val loaded = freshInstance.getClientDirectoryForDate("2026-04-20", "R01")
        assertEquals(mapOf(101L to "Tienda Sol", 202L to "Bazar Luna"), loaded)
        assertNull(freshInstance.getClientDirectoryForDate("2026-04-21", "R01"))
        assertNull(freshInstance.getClientDirectoryForDate("2026-04-20", "R02"))

        freshInstance.clearAll()
        assertNull(freshInstance.getClientDirectoryForDate("2026-04-20", "R01"))
        assertTrue(dir.listFiles().isNullOrEmpty())
    }
}
