package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlanRuteoDtoTest {

    private val gson = Gson()

    @Test
    fun parsesLightweightPinArrayWithOnlyThreeFields() {
        val json = """
            [
              {
                "cliente_id": 12345,
                "latitud": -17.783327,
                "longitud": -63.182140
              }
            ]
        """.trimIndent()

        val type = object : TypeToken<List<PlanRuteoDto>>() {}.type
        val pins: List<PlanRuteoDto> = gson.fromJson(json, type)

        assertEquals(1, pins.size)
        val pin = pins.first()
        assertEquals(12345, pin.clienteId)
        assertEquals(-17.783327, pin.latitud, 0.000001)
        assertEquals(-63.182140, pin.longitud, 0.000001)

        val entity = pin.toEntity(route = "TDB 7A")
        assertEquals(12345L, entity.clientId)
        assertEquals(-17.783327, entity.latitude, 0.000001)
        assertEquals(-63.182140, entity.longitude, 0.000001)
        assertEquals("TDB 7A", entity.route)
        assertEquals("", entity.clientName)
        assertEquals("active", entity.status)
        assertFalse(entity.isVisited)
    }

    @Test
    fun mergesOnDemandClienteDetailIntoLightweightEntity() {
        val pinEntity = PlanRuteoDto(
            clienteId = 12345,
            latitud = -17.783327,
            longitud = -63.182140
        ).toEntity(route = "TDB 7A")

        val detailJson = """
            {
              "success": true,
              "data": {
                "cliente_id": 12345,
                "cliente": "TIENDA DOÑA ROSA",
                "ruta": "TDB 7A",
                "zona": "ZONA SUR",
                "documento_identidad": "1234567",
                "direccion": "Av. Banzer Km 4",
                "celular": "71234567",
                "tipo_negocio": "Almacén",
                "dia": "Martes",
                "latitud": -17.783327,
                "longitud": -63.182140
              }
            }
        """.trimIndent()

        val response = gson.fromJson(detailJson, ClienteEdicionResponseDto::class.java)
        val merged = response.data!!.mergeInto(pinEntity)

        assertEquals(12345L, merged.clientId)
        assertEquals("TIENDA DOÑA ROSA", merged.clientName)
        assertEquals("Av. Banzer Km 4", merged.address)
        assertEquals("71234567", merged.celular)
        assertEquals("Almacén", merged.tipoNegocio)
        assertEquals("Martes", merged.day)
        assertEquals("ZONA SUR", merged.zona)
        assertEquals(-17.783327, merged.latitude, 0.000001)
        assertEquals(-63.182140, merged.longitude, 0.000001)
    }

    @Test
    fun parsesDobleVisitaFlagAndDiasVisitaAndPreservesThemOnMerge() {
        val json = """
            [
              {
                "cliente_id": 101,
                "latitud": -16.4839,
                "longitud": -68.2089,
                "doble_visita": true,
                "dias_visita": ["Lunes", "Jueves"]
              },
              {
                "cliente_id": 202,
                "latitud": -16.4850,
                "longitud": -68.2100,
                "doble_visita": false,
                "dias_visita": ["Martes"]
              },
              {
                "cliente_id": 303,
                "latitud": -16.4860,
                "longitud": -68.2110
              }
            ]
        """.trimIndent()

        val type = object : TypeToken<List<PlanRuteoDto>>() {}.type
        val pins: List<PlanRuteoDto> = gson.fromJson(json, type)

        assertEquals(3, pins.size)
        assertEquals(true, pins[0].dobleVisita)
        assertEquals(listOf("Lunes", "Jueves"), pins[0].diasVisita)
        assertEquals("Lunes, Jueves", pins[0].toEntity("TDB 1A").day)
        assertEquals(false, pins[1].dobleVisita)
        assertEquals("Martes", pins[1].toEntity("TDB 1A").day)
        assertEquals(false, pins[2].dobleVisita)
        assertEquals("", pins[2].toEntity("TDB 1A").day)
        assertEquals(setOf(101L), pins.findDoubleVisitClientIds())

        // mergeInto conserva "Lunes, Jueves" aunque el detalle individual traiga solo un día
        val detail = ClienteEdicionDataDto(clienteId = 101L, cliente = "TIENDA CENTRAL", dia = "Lunes")
        val merged = detail.mergeInto(pins[0].toEntity("TDB 1A"))
        assertEquals("Lunes, Jueves", merged.day)
        assertEquals("TIENDA CENTRAL", merged.clientName)
    }

    @Test
    fun parsesOfficialFronteraRutaResponse() {
        val json = """
            {
              "ruta": "TDB 7A",
              "canal": "TDB",
              "version": 1,
              "origen": "MANUAL",
              "total_puntos": 3,
              "puntos": [
                { "latitud": -17.7812, "longitud": -63.1821 },
                { "latitud": -17.7820, "longitud": -63.1830 },
                { "latitud": -17.7830, "longitud": -63.1810 }
              ]
            }
        """.trimIndent()

        val dto = gson.fromJson(json, FronteraRutaDto::class.java)
        assertEquals("TDB 7A", dto.ruta)
        assertEquals("TDB", dto.canal)
        assertEquals(1, dto.version)
        assertEquals("MANUAL", dto.origen)
        assertEquals(3, dto.totalPuntos)
        assertEquals(3, dto.puntos.size)
        assertEquals(-17.7812, dto.puntos.first().latitud, 0.000001)
        assertEquals(-63.1821, dto.puntos.first().longitud, 0.000001)
    }
}
