package com.alvarosega.trackingventas.data.local

import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.dto.ModuleItemDto
import com.alvarosega.trackingventas.data.remote.dto.ModulesResponseDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers

class AppModulesContractTest {

    private val gson = Gson()

    @Test
    fun `getAppModules usa GET api app modulos con Accept application json`() {
        val method = AuthApiService::class.java.declaredMethods
            .firstOrNull { it.name == "getAppModules" }
        assertNotNull(method)

        val getAnn = method!!.getAnnotation(GET::class.java)
        assertNotNull(getAnn)
        assertEquals("api/app/modulos", getAnn!!.value)

        val headersAnn = method.getAnnotation(Headers::class.java)
        assertNotNull(headersAnn)
        assertTrue(headersAnn!!.value.any { it.equals("Accept: application/json", ignoreCase = true) })
    }

    @Test
    fun `ModulesResponseDto deserializa respuesta exacta y descarta codigos retirados`() {
        val json = """
            {
              "success": true,
              "ruta": "TDB 7A",
              "data": [
                { "id": 10, "code": "tracking", "name": "Tracking", "is_active": true, "order": 1, "config": {} },
                { "id": 11, "code": "oportunidades", "name": "Oportunidades", "is_active": true, "order": 2, "config": {} },
                { "id": 12, "code": "saneamiento", "name": "Saneamiento", "is_active": true, "order": 3, "config": {} },
                { "id": 4, "code": "innovaciones", "name": "Innovaciones", "is_active": true, "order": 1, "config": {} },
                { "id": 3, "code": "precios", "name": "Precios", "is_active": true, "order": 2, "config": {} },
                { "id": 1, "code": "visitas", "name": "Visitas", "is_active": true, "order": 3, "config": {} },
                { "id": 2, "code": "avance_mensual", "name": "Avance Mensual", "is_active": false, "order": 4, "config": {} },
                { "id": 5, "code": "sugerido", "name": "Sugerido", "is_active": true, "order": 5, "config": {} },
                { "id": 6, "code": "pedidos_rechazados", "name": "Rechazos", "is_active": false, "order": 6, "config": {} },
                { "id": 7, "code": "altas", "name": "Altas", "is_active": true, "order": 7, "config": {} }
              ]
            }
        """.trimIndent()

        val parsed = gson.fromJson(json, ModulesResponseDto::class.java)
        assertTrue(parsed.success)
        assertEquals("TDB 7A", parsed.ruta)

        val sanitized = ModuleConfigManager.sanitizeAndSortModules(parsed.data)

        // Códigos retirados deben ser ignorados completamente
        assertTrue(sanitized.none { it.code == "tracking" })
        assertTrue(sanitized.none { it.code == "oportunidades" })
        assertTrue(sanitized.none { it.code == "saneamiento" })
        assertTrue(ModuleConfigManager.isRetiredCode("tracking"))
        assertTrue(ModuleConfigManager.isRetiredCode("oportunidades"))
        assertTrue(ModuleConfigManager.isRetiredCode("saneamiento"))
        assertFalse(ModuleConfigManager.isRetiredCode("innovaciones"))

        // Orden exacto por `order`
        assertEquals(
            listOf("innovaciones", "precios", "visitas", "avance_mensual", "sugerido", "pedidos_rechazados", "altas"),
            sanitized.map { it.code }
        )

        // Menú principal oculta inactivos (`avance_mensual`, `pedidos_rechazados`) y respeta `order`
        val menuSections = ModuleConfigManager.resolveHomeMenuSections(parsed.data)
        assertEquals(
            listOf(
                HomeMenuSection.INNOVACIONES,
                HomeMenuSection.PRECIOS,
                HomeMenuSection.VISITAS,
                HomeMenuSection.ALTAS_EDICIONES
            ),
            menuSections
        )
    }

    @Test
    fun `resolveHomeMenuSections muestra todos los modulos activos ordenados y oculta inactivos`() {
        val modules = listOf(
            ModuleItemDto(id = 1, code = "precios", name = "Precios", isActive = true, order = 1),
            ModuleItemDto(id = 2, code = "visitas", name = "Visitas", isActive = true, order = 2),
            ModuleItemDto(id = 3, code = "avance_mensual", name = "Avance", isActive = true, order = 3),
            ModuleItemDto(id = 4, code = "innovaciones", name = "Innovaciones", isActive = false, order = 4),
            ModuleItemDto(id = 5, code = "pedidos_rechazados", name = "Rechazos", isActive = true, order = 5),
            ModuleItemDto(id = 6, code = "altas", name = "Altas", isActive = false, order = 6),
            ModuleItemDto(id = 7, code = "ediciones", name = "Ediciones", isActive = false, order = 7)
        )

        val sections = ModuleConfigManager.resolveHomeMenuSections(modules)
        assertEquals(
            listOf(
                HomeMenuSection.PRECIOS,
                HomeMenuSection.VISITAS,
                HomeMenuSection.PIZARRA_AVANCE,
                HomeMenuSection.PEDIDOS_RECHAZADOS
            ),
            sections
        )
    }
}
