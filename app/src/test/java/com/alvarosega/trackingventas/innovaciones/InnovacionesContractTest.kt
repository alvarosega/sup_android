package com.alvarosega.trackingventas.innovaciones

import com.alvarosega.trackingventas.innovaciones.data.local.InnovacionModelCacheManager
import com.alvarosega.trackingventas.innovaciones.data.remote.InnovacionesApiService
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionesResponseDto
import com.alvarosega.trackingventas.innovaciones.ui.InnovacionesViewModel
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.http.GET
import retrofit2.http.Headers
import java.io.File

class InnovacionesContractTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val gson = Gson()

    @Test
    fun `getInnovaciones usa GET api innovaciones con Accept application json`() {
        val method = InnovacionesApiService::class.java.declaredMethods
            .firstOrNull { it.name == "getInnovaciones" }
        assertNotNull("Debe existir getInnovaciones en InnovacionesApiService", method)

        val getAnn = method!!.getAnnotation(GET::class.java)
        assertNotNull(getAnn)
        assertEquals("api/innovaciones", getAnn!!.value)

        val headersAnn = method.getAnnotation(Headers::class.java)
        assertNotNull(headersAnn)
        assertTrue(headersAnn!!.value.any { it.equals("Accept: application/json", ignoreCase = true) })
    }

    @Test
    fun `InnovacionesResponseDto deserializa foto modelo 3D y ambos modos correctamente`() {
        val json = """
            {
              "status": "success",
              "mes_actual": "2026-12",
              "total": 3,
              "data": [
                {
                  "id": 1,
                  "titulo": "Rexona Clinical Aerosol 150ml",
                  "marca": "Rexona",
                  "categoria": "Deodorants",
                  "descripcion": "Nueva fórmula 3x protección...",
                  "precio_lista": 28.5,
                  "precio_marcaje": 35.0,
                  "mes_campana": "2026-12",
                  "fecha_inicio": "2026-12-01",
                  "fecha_fin": "2026-12-31",
                  "imagen_url": "https://alvarosega.com/storage/innovaciones/imagenes/abc.jpg",
                  "tiene_modelo_3d": true,
                  "modelo_3d_url": "https://alvarosega.com/storage/innovaciones/modelos/mod3d_xyz.glb",
                  "modelo_3d_size_bytes": 1245184,
                  "destacado": true,
                  "orden": 1,
                  "is_active": true,
                  "updated_at": "2026-12-27T14:30:00+00:00"
                },
                {
                  "id": 2,
                  "titulo": "Dove Serum Solo 3D",
                  "marca": "Dove",
                  "categoria": "Skin Care",
                  "imagen_url": null,
                  "tiene_modelo_3d": true,
                  "modelo_3d_url": "https://alvarosega.com/storage/innovaciones/modelos/dove.glb",
                  "modelo_3d_size_bytes": 512000,
                  "destacado": false,
                  "orden": 2,
                  "updated_at": "2026-12-27T15:00:00+00:00"
                },
                {
                  "id": 3,
                  "titulo": "Omo Matic Solo Foto",
                  "marca": "Omo",
                  "categoria": "Home Care",
                  "imagen_url": "https://alvarosega.com/storage/innovaciones/imagenes/omo.jpg",
                  "tiene_modelo_3d": false,
                  "modelo_3d_url": null,
                  "modelo_3d_size_bytes": null,
                  "destacado": false,
                  "orden": 3,
                  "updated_at": "2026-12-27T16:00:00+00:00"
                }
              ]
            }
        """.trimIndent()

        val response = gson.fromJson(json, InnovacionesResponseDto::class.java)
        assertEquals("success", response.status)
        assertEquals("2026-12", response.mesActual)
        assertEquals(3, response.total)
        assertEquals(3, response.data.size)

        val both = response.data[0]
        assertEquals(1L, both.id)
        assertEquals("Rexona Clinical Aerosol 150ml", both.titulo)
        assertEquals("Rexona", both.marca)
        assertEquals(28.5, both.precioLista!!, 0.001)
        assertEquals(35.0, both.precioMarcaje!!, 0.001)
        assertTrue(both.hasImage)
        assertTrue(both.hasValid3dModel)
        assertEquals(1245184L, both.modelo3dSizeBytes)
        assertTrue(both.destacado)

        val only3d = response.data[1]
        assertNull(only3d.imagenUrl)
        assertFalse(only3d.hasImage)
        assertTrue(only3d.hasValid3dModel)

        val onlyPhoto = response.data[2]
        assertTrue(onlyPhoto.hasImage)
        assertFalse(onlyPhoto.hasValid3dModel)
    }

    @Test
    fun `cache 3D valida cabecera glTF y limpia versiones obsoletas e innovaciones retiradas`() {
        val dir = tempFolder.newFolder("innovaciones_3d")

        val v1Updated = "2026-12-20T10:00:00+00:00"
        val v2Updated = "2026-12-27T14:30:00+00:00"
        val hashV1 = InnovacionModelCacheManager.computeUpdatedAtHash(v1Updated)
        val hashV2 = InnovacionModelCacheManager.computeUpdatedAtHash(v2Updated)
        assertNotEquals(hashV1, hashV2)

        val validGlbBytes = byteArrayOf(
            0x67, 0x6C, 0x54, 0x46, // "glTF"
            0x02, 0x00, 0x00, 0x00, // version 2
            0x10, 0x00, 0x00, 0x00, // length
            0x00, 0x00, 0x00, 0x00
        )

        val oldVersionFile = File(dir, InnovacionModelCacheManager.expectedFileName(1L, v1Updated)).apply {
            writeBytes(validGlbBytes)
        }
        val currentVersionFile = File(dir, InnovacionModelCacheManager.expectedFileName(1L, v2Updated)).apply {
            writeBytes(validGlbBytes)
        }
        val retiredItemFile = File(dir, InnovacionModelCacheManager.expectedFileName(99L, v1Updated)).apply {
            writeBytes(validGlbBytes)
        }
        val invalidHtmlFile = File(dir, "bad.glb").apply {
            writeText("<html>404 Not Found</html>")
        }

        assertTrue(InnovacionModelCacheManager.isValidGlbFile(currentVersionFile))
        assertFalse(InnovacionModelCacheManager.isValidGlbFile(invalidHtmlFile))

        val activeItems = listOf(
            InnovacionDto(
                id = 1L,
                titulo = "Rexona Clinical",
                tieneModelo3d = true,
                modelo3dUrl = "https://alvarosega.com/storage/innovaciones/modelos/rexona.glb",
                updatedAt = v2Updated
            )
        )

        val deleted = InnovacionModelCacheManager.cleanupStaleModelsInDir(dir, activeItems)
        assertEquals(3, deleted)
        assertTrue("La versión vigente debe conservarse en disco", currentVersionFile.exists())
        assertFalse("La versión antigua por cambio de updated_at debe borrarse", oldVersionFile.exists())
        assertFalse("El modelo de una innovación retirada debe borrarse", retiredItemFile.exists())
        assertFalse("Archivos .glb huérfanos deben borrarse", invalidHtmlFile.exists())
    }

    @Test
    fun `formatBytes y filterInnovaciones funcionan correctamente`() {
        assertEquals("1.2 MB", InnovacionModelCacheManager.formatBytes(1245184L))
        assertEquals("500 KB", InnovacionModelCacheManager.formatBytes(512000L))
        assertEquals("", InnovacionModelCacheManager.formatBytes(null))

        val items = listOf(
            InnovacionDto(id = 1, titulo = "Rexona Clinical Aerosol", marca = "Rexona", categoria = "Deodorants"),
            InnovacionDto(id = 2, titulo = "Dove Serum", marca = "Dove", categoria = "Skin Care")
        )
        assertEquals(1, InnovacionesViewModel.filterInnovaciones(items, "clinical", null).size)
        assertEquals(1, InnovacionesViewModel.filterInnovaciones(items, "", "Dove").size)
        assertEquals(0, InnovacionesViewModel.filterInnovaciones(items, "aerosol", "Dove").size)
    }
}
