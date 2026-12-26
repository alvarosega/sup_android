package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import com.alvarosega.trackingventas.data.local.entity.VisitaEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaEvidenceLocal
import com.alvarosega.trackingventas.worker.VisitaSyncWorker
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VisitaContractTest {

    private val gson = Gson()

    @Test
    fun parsesVisitaClienteDetalleAndMergesIntoPinEntity() {
        val json = """
            {
              "cliente_id": 12345,
              "nombre": "TIENDA DOÑA MARIA",
              "cliente": "TIENDA DOÑA MARIA",
              "ruta": "TDB 7A",
              "estado": "Activo",
              "tipo_negocio": "TDB A",
              "zona": "ZONA SUR",
              "direccion": "AV. PRINCIPAL 123",
              "referencia": "FRENTE A LA PLAZA",
              "contacto": "MARIA",
              "telefono": "",
              "celular": "70012345",
              "nombre_factura": "MARIA PEREZ",
              "nit": "1234567",
              "latitud": -16.4839,
              "longitud": -68.2089,
              "dias_visita": ["Lunes", "Jueves"],
              "doble_visita": true,
              "is_visited": false,
              "visita_estado": "PENDIENTE",
              "visited_at": null
            }
        """.trimIndent()

        val dto = gson.fromJson(json, VisitaClienteDetalleDto::class.java)
        assertEquals(12345L, dto.clienteId)
        assertEquals("TIENDA DOÑA MARIA", dto.cliente)
        assertEquals(listOf("Lunes", "Jueves"), dto.diasVisita)
        assertTrue(dto.hasDoubleVisit())

        val basePin = PlanRuteoEntity(
            clientId = 12345L,
            clientName = "",
            route = "TDB 7A",
            day = "",
            address = null,
            latitude = -16.4839,
            longitude = -68.2089,
            status = "day"
        )
        val merged = dto.mergeInto(basePin)
        assertEquals("TIENDA DOÑA MARIA", merged.clientName)
        assertEquals("Lunes, Jueves", merged.day)
        assertEquals("AV. PRINCIPAL 123", merged.address)
        assertEquals("70012345", merged.celular)
        assertEquals("day", merged.status)
        assertFalse(merged.isVisited)
    }

    @Test
    fun parsesLightweightVisitasClientesList() {
        val json = """
            [
              {
                "cliente_id": 12345,
                "nombre": "TIENDA DOÑA MARIA",
                "ruta": "TDB 7A",
                "dia": "Lunes",
                "dias_visita": ["Lunes", "Jueves"],
                "doble_visita": true,
                "status": "visited",
                "is_visited": false,
                "visita_estado": "PENDIENTE"
              }
            ]
        """.trimIndent()

        val type = object : TypeToken<List<VisitaClienteLigeroDto>>() {}.type
        val list: List<VisitaClienteLigeroDto> = gson.fromJson(json, type)

        assertEquals(1, list.size)
        val item = list.first()
        assertEquals(12345L, item.clienteId)
        assertEquals("TIENDA DOÑA MARIA", item.nombre)
        assertEquals(listOf("Lunes", "Jueves"), item.diasVisita)
        assertTrue(item.dobleVisita)
        assertEquals("PENDIENTE", item.visitaEstado)
    }

    @Test
    fun buildsStrictOneToManyMultipartWithoutRootPhotoOrPhotoPath() {
        val photo1 = File.createTempFile("evidencia_1_", ".jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
            deleteOnExit()
        }
        val photo2 = File.createTempFile("evidencia_2_", ".jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
            deleteOnExit()
        }

        val evidences = listOf(
            VisitaEvidenceLocal(photo1.absolutePath, VisitaActivityType.EXHIBICION_POP.apiValue, "2026-12-26 10:15:00"),
            VisitaEvidenceLocal(photo2.absolutePath, VisitaActivityType.MARCAPRECIOS.apiValue, "2026-12-26 10:16:05")
        )
        val visita = VisitaEntity(
            id = 1L,
            uuid = "11111111-2222-3333-4444-555555555555",
            clientId = 12345L,
            route = "TDB 7A",
            status = "PREVENTA",
            isOpportunity = false,
            distanceToClient = 18.5,
            isMockLocation = false,
            latitude = -16.4839,
            longitude = -68.2089,
            accuracy = 8.0f,
            photoPath = "${photo1.absolutePath}|${photo2.absolutePath}",
            comments = "Cliente atendido",
            visitedAt = "2026-12-26 10:16:30",
            evidencesJson = gson.toJson(evidences)
        )

        val multipart = VisitaSyncWorker.buildVisitaMultipartBody(
            visita = visita,
            evidences = listOf(evidences[0] to photo1, evidences[1] to photo2)
        )

        val partNames = multipart.parts.mapNotNull { part ->
            val disposition = part.headers?.get("Content-Disposition") ?: return@mapNotNull null
            Regex("""name="([^"]+)"""").find(disposition)?.groupValues?.getOrNull(1)
        }

        // Regla estricta: NO enviar photo ni photo_path a nivel raíz
        assertFalse("No debe incluir 'photo' a nivel raíz", partNames.contains("photo"))
        assertFalse("No debe incluir 'photo_path' a nivel raíz", partNames.contains("photo_path"))

        // Campos de visita requeridos y opcionales
        assertTrue(partNames.contains("uuid"))
        assertTrue(partNames.contains("status"))
        assertTrue(partNames.contains("route"))
        assertTrue(partNames.contains("is_opportunity"))
        assertTrue(partNames.contains("client_id"))
        assertTrue(partNames.contains("latitude"))
        assertTrue(partNames.contains("longitude"))
        assertTrue(partNames.contains("accuracy"))
        assertTrue(partNames.contains("visited_at"))
        assertTrue(partNames.contains("comments"))
        assertTrue(partNames.contains("distance_to_client"))
        assertTrue(partNames.contains("is_mock_location"))

        // Evidencias 1:N indexadas
        assertTrue(partNames.contains("evidences[0][photo]"))
        assertTrue(partNames.contains("evidences[0][activity_type]"))
        assertTrue(partNames.contains("evidences[0][captured_at]"))
        assertTrue(partNames.contains("evidences[1][photo]"))
        assertTrue(partNames.contains("evidences[1][activity_type]"))
        assertTrue(partNames.contains("evidences[1][captured_at]"))
    }

    @Test
    fun legacyVisitaEntityFallsBackToValidActivityTypeWithoutEvidencesJson() {
        val legacyClosedVisit = VisitaEntity(
            clientId = 99L,
            route = "TDB 1A",
            status = "TIENDA_CERRADA",
            latitude = -16.48,
            longitude = -68.20,
            accuracy = 12f,
            photoPath = "/tmp/a.jpg|/tmp/b.jpg",
            comments = null,
            visitedAt = "2026-12-26 09:00:00",
            evidencesJson = null
        )

        val resolved = legacyClosedVisit.getEvidencesList()
        assertEquals(2, resolved.size)
        assertEquals("TIENDA_CERRADA", resolved[0].activityType)
        assertEquals("2026-12-26 09:00:00", resolved[0].capturedAt)
        assertEquals("/tmp/b.jpg", resolved[1].filePath)
    }
}
