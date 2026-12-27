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
    fun parsesVisitaClienteDetalleWithoutDuplicateClienteAndNullableEmptyFields() {
        // Verifica que se eliminó el campo duplicado 'cliente'
        val fieldNames = VisitaClienteDetalleDto::class.java.declaredFields.map { it.name }.toSet()
        assertFalse("No debe declarar el duplicado 'cliente'", fieldNames.contains("cliente"))

        val json = """
            {
              "cliente_id": 12345,
              "nombre": "TIENDA DOÑA MARIA",
              "ruta": "TDB 7A",
              "estado": "Activo",
              "tipo_negocio": null,
              "zona": null,
              "direccion": "AV. PRINCIPAL 123",
              "referencia": null,
              "contacto": null,
              "telefono": null,
              "celular": "70012345",
              "nombre_factura": null,
              "nit": null,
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
        assertEquals("TIENDA DOÑA MARIA", dto.nombre)
        assertEquals(null, dto.tipoNegocio)
        assertEquals(null, dto.zona)
        assertEquals(null, dto.telefono)
        assertEquals(null, dto.nit)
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
    fun parsesUltimasVisitasUsingEstadoAndEvidencesPhotoUrl() {
        val itemFields = UltimaVisitaItem::class.java.declaredFields.map { it.name }.toSet()
        assertFalse("No debe declarar el duplicado 'tipo'", itemFields.contains("tipo"))
        assertFalse("No debe declarar 'photoUrl' a nivel raíz", itemFields.contains("photoUrl"))

        val evFields = UltimaVisitaEvidenceDto::class.java.declaredFields.map { it.name }.toSet()
        assertFalse("No debe declarar 'photoPath' dentro de evidences", evFields.contains("photoPath"))

        val json = """
            {
              "status": "success",
              "cliente_id": 12345,
              "cliente": "TIENDA DOÑA MARIA",
              "ruta": "TDB 7A",
              "total": 2,
              "limit": 4,
              "visitas": [
                {
                  "fecha": "2026-12-26",
                  "hora": "09:15",
                  "fecha_hora": "2026-12-26 09:15:00",
                  "estado": "PREVENTA",
                  "motivo": null,
                  "comentario": "Pedido OK",
                  "monto": 250.5,
                  "vendedor": "JUAN",
                  "ruta": "TDB 7A",
                  "origen": "APP",
                  "evidences": [
                    {
                      "id": 101,
                      "activity_type": "EXHIBICION_POP",
                      "photo_url": "https://alvarosega.com/storage/visitas/ev1.jpg",
                      "captured_at": "2026-12-26 09:14:10",
                      "audit_status": "APROBADO"
                    },
                    {
                      "id": 102,
                      "activity_type": "MARCAPRECIOS",
                      "photo_url": "https://alvarosega.com/storage/visitas/ev2.jpg",
                      "captured_at": "2026-12-26 09:14:40",
                      "audit_status": "PENDIENTE"
                    }
                  ]
                },
                {
                  "fecha": "2026-12-19",
                  "hora": "10:00",
                  "fecha_hora": "2026-12-19 10:00:00",
                  "estado": "VENTA ERP",
                  "monto": 180.0,
                  "origen": "ERP",
                  "evidences": null
                }
              ]
            }
        """.trimIndent()

        val resp = gson.fromJson(json, UltimasVisitasResponse::class.java)
        assertEquals(2, resp.visitas.size)

        val appVisit = resp.visitas[0]
        assertEquals("PREVENTA", appVisit.estado)
        assertEquals(2, appVisit.validEvidences().size)
        assertEquals("https://alvarosega.com/storage/visitas/ev1.jpg", appVisit.primaryPhotoUrl())
        assertEquals(101L, appVisit.validEvidences()[0].id)
        assertEquals("EXHIBICION_POP", appVisit.validEvidences()[0].activityType)
        assertEquals("APROBADO", appVisit.validEvidences()[0].auditStatus)

        val erpVisit = resp.visitas[1]
        assertEquals("VENTA ERP", erpVisit.estado)
        assertTrue(erpVisit.validEvidences().isEmpty())
        assertEquals(null, erpVisit.primaryPhotoUrl())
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
