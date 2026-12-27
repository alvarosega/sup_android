package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

class AltasEdicionesContractTest {

    private val gson = Gson()

    @Test
    fun visitaApiService_hasZeroDeprecatedSaneamientoOrClientesEndpoints() {
        val methods = VisitaApiService::class.java.declaredMethods
        val allPaths = methods.flatMap { method ->
            listOfNotNull(
                method.getAnnotation(GET::class.java)?.value,
                method.getAnnotation(POST::class.java)?.value
            )
        }

        assertTrue(
            "No debe quedar ningún endpoint /api/saneamiento*",
            allPaths.none { it.contains("saneamiento", ignoreCase = true) }
        )
        assertTrue(
            "No debe quedar el endpoint retirado /api/clientes/{id}",
            allPaths.none { it.startsWith("api/clientes/") }
        )

        // Endpoints exactos activos (incluyendo carga en 3 niveles de Ediciones)
        assertTrue(allPaths.contains("api/altas/catalogos"))
        assertTrue(allPaths.contains("api/altas/historial"))
        assertTrue(allPaths.contains("api/altas"))
        assertTrue(allPaths.contains("api/ediciones/resumen"))
        assertTrue(allPaths.contains("api/ediciones/clientes"))
        assertTrue(allPaths.contains("api/ediciones/cliente/{clienteId}"))
        assertTrue(allPaths.contains("api/ediciones"))
        assertTrue(allPaths.contains("api/ediciones/historial"))

        // Todos envían Accept: application/json
        val requiredMethods = setOf(
            "getAltasCatalogos",
            "getHistorialAltas",
            "postAlta",
            "getEdicionesResumen",
            "getEdicionesClientes",
            "getClienteEdicion",
            "postEdicion",
            "getHistorialEdiciones"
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
    fun parsesNivel1EdicionesResumenForMainScreenBadge() {
        val json = """
            {
              "total_con_alertas": 14,
              "total_pendientes": 3,
              "total_aprobados": 5,
              "total_rechazados": 1
            }
        """.trimIndent()

        val dto = gson.fromJson(json, EdicionesResumenResponseDto::class.java)
        assertEquals(14, dto.totalConAlertas)
        assertEquals(3, dto.totalPendientes)
        assertEquals(5, dto.totalAprobados)
        assertEquals(1, dto.totalRechazados)
    }

    @Test
    fun resolvesDefaultVisitDayFromServerWorkDate() {
        assertEquals("Lunes", com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-21"))
        assertEquals("Martes", com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-22"))
        assertEquals("Miércoles", com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-23"))
        assertEquals("Jueves", com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-24"))
        assertEquals("Viernes", com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-25"))
        assertEquals("Sábado", com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-26"))
        assertNull(com.alvarosega.trackingventas.ui.saneamiento.EdicionesClientesViewModel.resolveVisitDayFromDate("2026-12-27"))
    }

    @Test
    fun parsesEdicionesClientesListWithBackendEstadoAndAlertasOnly() {
        val json = """
            [
              {
                "cliente_id": 12345,
                "nombre": "TIENDA DOÑA MARIA",
                "dias_visita": ["Lunes", "Jueves"],
                "doble_visita": true,
                "latitud": -16.4839,
                "longitud": -68.2089,
                "estado_edicion": "SIN_EDICION",
                "alertas": ["Sin número de celular ni teléfono de contacto"]
              },
              {
                "cliente_id": 12346,
                "nombre": "ALMACEN CENTRAL",
                "dias_visita": ["Martes"],
                "doble_visita": false,
                "latitud": -16.4900,
                "longitud": -68.2100,
                "estado_edicion": "PENDIENTE",
                "alertas": []
              },
              {
                "cliente_id": 12347,
                "nombre": "KIOSCO SUR",
                "dias_visita": ["Miércoles"],
                "doble_visita": false,
                "latitud": -16.4950,
                "longitud": -68.2150,
                "estado_edicion": "APROBADO",
                "alertas": []
              },
              {
                "cliente_id": 12348,
                "nombre": "MINIMARKET NORTE",
                "dias_visita": ["Viernes"],
                "doble_visita": false,
                "latitud": -16.4990,
                "longitud": -68.2200,
                "estado_edicion": "RECHAZADO",
                "alertas": ["Coordenadas fuera de zona"]
              }
            ]
        """.trimIndent()

        val listType = object : com.google.gson.reflect.TypeToken<List<ClienteEdicionItemDto>>() {}.type
        val items: List<ClienteEdicionItemDto> = gson.fromJson(json, listType)

        assertEquals(4, items.size)

        val first = items[0]
        assertEquals(12345L, first.clienteId)
        assertEquals("TIENDA DOÑA MARIA", first.nombre)
        assertEquals(listOf("Lunes", "Jueves"), first.diasVisita)
        assertTrue(first.dobleVisita)
        assertEquals(-16.4839, first.latitud, 0.0001)
        assertEquals(-68.2089, first.longitud, 0.0001)
        assertEquals(ClienteEdicionItemDto.ESTADO_SIN_EDICION, first.estadoNormalizado)
        assertTrue(first.tieneAlertas)
        assertEquals(listOf("Sin número de celular ni teléfono de contacto"), first.alertas)

        assertEquals(ClienteEdicionItemDto.ESTADO_PENDIENTE, items[1].estadoNormalizado)
        assertFalse(items[1].tieneAlertas)
        assertEquals(ClienteEdicionItemDto.ESTADO_APROBADO, items[2].estadoNormalizado)
        assertEquals(ClienteEdicionItemDto.ESTADO_RECHAZADO, items[3].estadoNormalizado)
        assertEquals(listOf("Coordenadas fuera de zona"), items[3].alertas)

        // Verifica que PlanRuteoEntityKt ya no define validaciones locales de datos incorrectos
        val entityExtMethods = Class.forName("com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntityKt")
            .declaredMethods
            .map { it.name }
        assertFalse(
            "No debe existir validación local requiereCorreccion en el cliente Android",
            entityExtMethods.contains("requiereCorreccion")
        )
        assertFalse(
            "No debe existir validación local tieneDatosIncompletos en el cliente Android",
            entityExtMethods.contains("tieneDatosIncompletos")
        )
    }

    @Test
    fun parsesFlatAltasCatalogosResponse() {
        val json = """
            {
              "success": true,
              "expedidos": ["LP", "SC", "CBBA"],
              "tipos_documento": ["CI - CÉDULA DE IDENTIDAD", "NIT"],
              "tipos_nit": ["CI", "RG", "RTS"],
              "tipos_negocio": ["TDB A", "ALMACÉN"]
            }
        """.trimIndent()

        val dto = gson.fromJson(json, AltasCatalogosResponseDto::class.java)
        assertTrue(dto.success)
        assertTrue(dto.hasData())
        assertEquals(listOf("LP", "SC", "CBBA"), dto.expedidos)
        assertEquals(listOf("CI - CÉDULA DE IDENTIDAD", "NIT"), dto.tiposDocumento)
        assertEquals(listOf("CI", "RG", "RTS"), dto.tiposNit)
        assertEquals(listOf("TDB A", "ALMACÉN"), dto.tiposNegocio)
    }

    @Test
    fun parsesHistorialAltasExclusivelyFromDataKey() {
        val cleanJson = """
            {
              "success": true,
              "total": 1,
              "filtros": {
                "fecha_desde": "2026-12-01",
                "fecha_hasta": "2026-12-27",
                "dias": 30,
                "estado_revision": "PENDIENTE",
                "search": null
              },
              "data": [
                {
                  "id": 901,
                  "ruta": "TDB 7A",
                  "cliente": "TIENDA NUEVA",
                  "tipo_negocio": "TDB A",
                  "zona": "ZONA SUR",
                  "documento_identidad": "8765432",
                  "latitud": -16.501,
                  "longitud": -68.123,
                  "photo_url": "https://alvarosega.com/storage/alta_901.jpg",
                  "estado_revision": "PENDIENTE",
                  "fecha": "2026-12-26",
                  "hora": "10:15:00"
                }
              ]
            }
        """.trimIndent()

        val parsed = gson.fromJson(cleanJson, HistorialAltasResponseDto::class.java)
        assertTrue(parsed.success)
        assertEquals(1, parsed.total)
        assertEquals("PENDIENTE", parsed.filtros?.estadoRevision)
        assertEquals(1, parsed.data.size)
        val item = parsed.data.first()
        assertEquals(901L, item.id)
        assertEquals("TDB 7A", item.ruta)
        assertEquals("8765432", item.documentoIdentidad)
        assertEquals(-16.501, item.latitud!!, 0.0001)
        assertEquals(-68.123, item.longitud!!, 0.0001)

        // Verifica que ya no se aceptan claves duplicadas retiradas (altas / items)
        val removedDuplicateJson = """{ "success": true, "altas": [{ "id": 1 }], "items": [{ "id": 2 }] }"""
        val emptyParsed = gson.fromJson(removedDuplicateJson, HistorialAltasResponseDto::class.java)
        assertTrue(emptyParsed.data.isEmpty())
    }

    @Test
    fun parsesClienteEdicionExclusivelyFromDataAndCleanFieldNames() {
        val cleanJson = """
            {
              "success": true,
              "data": {
                "cliente_id": 12345,
                "cliente": "TIENDA DOÑA MARIA",
                "ruta": "TDB 7A",
                "zona": "ZONA SUR",
                "documento_identidad": "1234567",
                "latitud": -16.4839,
                "longitud": -68.2089,
                "celular": "70012345",
                "direccion": "AV. PRINCIPAL 123"
              }
            }
        """.trimIndent()

        val parsed = gson.fromJson(cleanJson, ClienteEdicionResponseDto::class.java)
        assertTrue(parsed.success)
        val data = parsed.data!!
        assertEquals(12345L, data.clienteId)
        assertEquals("TDB 7A", data.ruta)
        assertEquals("ZONA SUR", data.zona)
        assertEquals("1234567", data.documentoIdentidad)
        assertEquals(-16.4839, data.latitud!!, 0.0001)
        assertEquals(-68.2089, data.longitud!!, 0.0001)

        // Verifica que claves duplicadas retiradas ya no se mapean
        val deprecatedWrapper = """{ "success": true, "cliente": { "cliente_id": 999 } }"""
        assertNull(gson.fromJson(deprecatedWrapper, ClienteEdicionResponseDto::class.java).data)

        val deprecatedFields = """
            {
              "success": true,
              "data": {
                "cliente_id": 12345,
                "route": "OLD",
                "zona_comercial": "OLD_ZONA",
                "territorio": "OLD_TERR",
                "ci": "OLD_CI",
                "latitude": -10.0,
                "longitude": -60.0
              }
            }
        """.trimIndent()
        val parsedDeprecated = gson.fromJson(deprecatedFields, ClienteEdicionResponseDto::class.java).data!!
        assertNull(parsedDeprecated.ruta)
        assertNull(parsedDeprecated.zona)
        assertNull(parsedDeprecated.documentoIdentidad)
        assertNull(parsedDeprecated.latitud)
        assertNull(parsedDeprecated.longitud)

        // Verifica por reflexión que ningún @SerializedName declare alternates legacy
        val dtoClasses = listOf(
            AltasCatalogosResponseDto::class.java,
            HistorialAltasResponseDto::class.java,
            ItemAltaHistorialDto::class.java,
            ClienteEdicionResponseDto::class.java,
            ClienteEdicionDataDto::class.java,
            EdicionesResumenResponseDto::class.java,
            ClienteEdicionItemDto::class.java,
            HistorialEdicionesResponseDto::class.java,
            ItemEdicionHistorialDto::class.java
        )
        for (cls in dtoClasses) {
            for (field in cls.declaredFields) {
                val ann = field.getAnnotation(SerializedName::class.java) ?: continue
                assertEquals(
                    "${cls.simpleName}.${field.name} no debe mantener alternates duplicados",
                    0,
                    ann.alternate.size
                )
            }
        }
    }

    @Test
    fun parsesHistorialEdicionesAndStoreResponse() {
        val json = """
            {
              "success": true,
              "total": 1,
              "filtros": { "dias": 30, "estado_revision": "APROBADO" },
              "data": [
                {
                  "id": 501,
                  "cliente_id": 12345,
                  "ruta": "TDB 7A",
                  "cliente": "TIENDA DOÑA MARIA",
                  "tipo_negocio": "TDB A",
                  "celular": "70012345",
                  "direccion": "AV. PRINCIPAL 123",
                  "referencia": "FRENTE A LA PLAZA",
                  "latitud": -16.4839,
                  "longitud": -68.2089,
                  "photo_url": "https://alvarosega.com/storage/edicion_501.jpg",
                  "estado_revision": "APROBADO",
                  "revisado_at": "2026-12-26 15:00:00",
                  "fecha": "2026-12-26",
                  "hora": "14:22:10",
                  "created_at": "2026-12-26 14:22:10"
                }
              ]
            }
        """.trimIndent()

        val resp = gson.fromJson(json, HistorialEdicionesResponseDto::class.java)
        assertTrue(resp.success)
        assertEquals(1, resp.total)
        assertEquals("APROBADO", resp.filtros?.estadoRevision)
        val item = resp.data.single()
        assertEquals(501L, item.id)
        assertEquals(12345L, item.clienteId)
        assertEquals("TDB 7A", item.ruta)
        assertEquals("TIENDA DOÑA MARIA", item.cliente)
        assertEquals("TDB A", item.tipoNegocio)
        assertEquals("70012345", item.celular)
        assertEquals("AV. PRINCIPAL 123", item.direccion)
        assertEquals("FRENTE A LA PLAZA", item.referencia)
        assertEquals(-16.4839, item.latitud!!, 0.0001)
        assertEquals(-68.2089, item.longitud!!, 0.0001)
        assertEquals("https://alvarosega.com/storage/edicion_501.jpg", item.photoUrl)
        assertEquals("APROBADO", item.estadoRevision)
        assertEquals("2026-12-26 15:00:00", item.revisadoAt)
        assertEquals("2026-12-26", item.fecha)
        assertEquals("14:22:10", item.hora)

        val storeJson = """
            {
              "message": "Registro guardado correctamente",
              "id": 502,
              "tipo_registro": "EDICION",
              "zona": "ZONA SUR",
              "photo_url": "https://alvarosega.com/storage/edicion_502.jpg"
            }
        """.trimIndent()
        val storeResp = gson.fromJson(storeJson, AltaEdicionStoreResponseDto::class.java)
        assertFalse(storeResp.message.isNullOrBlank())
        assertEquals(502L, storeResp.id)
        assertEquals("EDICION", storeResp.tipoRegistro)
        assertEquals("ZONA SUR", storeResp.zona)
        assertEquals("https://alvarosega.com/storage/edicion_502.jpg", storeResp.photoUrl)
    }
}
