package com.alvarosega.trackingventas.innovaciones

import com.alvarosega.trackingventas.innovaciones.data.remote.InnovacionesApiService
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionesResponseDto
import com.alvarosega.trackingventas.innovaciones.ui.InnovacionesViewModel
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers

class InnovacionesContractTest {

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
    fun `InnovacionesResponseDto deserializa multiples fotos 1aN y precios en vivo`() {
        val json = """
            {
              "status": "success",
              "mes_actual": "2026-12",
              "total": 2,
              "data": [
                {
                  "id": 1,
                  "producto_norm": "REXONA CLINICAL AEROSOL 150ML",
                  "titulo": "REXONA CLINICAL AEROSOL 150ML",
                  "marca": "REXONA",
                  "categoria": "DEODORANTS",
                  "codigo_barra": "7779970675794",
                  "precio_lista": 28.5,
                  "precio_marcaje": 35.0,
                  "descripcion": "Nueva fórmula 3x protección...",
                  "mes_campana": "2026-12",
                  "fecha_inicio": "2026-12-01",
                  "fecha_fin": "2026-12-31",
                  "destacado": true,
                  "orden": 0,
                  "is_active": true,
                  "total_fotos": 2,
                  "fotos": [
                    {
                      "id": 11,
                      "photo_url": "https://alvarosega.com/storage/innovaciones/fotos/def.jpg",
                      "caption": "Exhibición",
                      "orden": 1
                    },
                    {
                      "id": 10,
                      "photo_url": "https://alvarosega.com/storage/innovaciones/fotos/abc.jpg",
                      "caption": "Frente",
                      "orden": 0
                    }
                  ],
                  "updated_at": "2026-12-27T15:00:00+00:00"
                },
                {
                  "id": 2,
                  "producto_norm": "DOVE SERUM CORPORAL",
                  "titulo": "DOVE SERUM CORPORAL",
                  "marca": "DOVE",
                  "categoria": "SKIN CARE",
                  "codigo_barra": null,
                  "precio_lista": 22.0,
                  "precio_marcaje": 27.0,
                  "destacado": false,
                  "orden": 1,
                  "is_active": true,
                  "total_fotos": 0,
                  "fotos": [],
                  "updated_at": "2026-12-27T15:05:00+00:00"
                }
              ]
            }
        """.trimIndent()

        val response = gson.fromJson(json, InnovacionesResponseDto::class.java)
        assertEquals("success", response.status)
        assertEquals("2026-12", response.mesActual)
        assertEquals(2, response.total)
        assertEquals(2, response.data.size)

        val rexona = response.data[0]
        assertEquals(1L, rexona.id)
        assertEquals("REXONA CLINICAL AEROSOL 150ML", rexona.productoNorm)
        assertEquals("7779970675794", rexona.codigoBarra)
        assertEquals(28.5, rexona.precioLista!!, 0.001)
        assertEquals(35.0, rexona.precioMarcaje!!, 0.001)
        assertEquals(2, rexona.effectiveTotalFotos)
        assertTrue(rexona.hasPhotos)
        assertEquals(2, rexona.orderedFotos.size)
        // Verifica orden ascendente por `orden`
        assertEquals("https://alvarosega.com/storage/innovaciones/fotos/abc.jpg", rexona.primaryPhotoUrl)
        assertEquals("Frente", rexona.orderedFotos[0].caption)
        assertEquals("Exhibición", rexona.orderedFotos[1].caption)
        assertTrue(rexona.destacado)

        val sinFotos = response.data[1]
        assertFalse(sinFotos.hasPhotos)
        assertNull(sinFotos.primaryPhotoUrl)
        assertEquals(0, sinFotos.effectiveTotalFotos)
    }

    @Test
    fun `filterInnovaciones filtra localmente por titulo marca categoria y codigo de barras`() {
        val items = listOf(
            InnovacionDto(
                id = 1,
                productoNorm = "REXONA CLINICAL AEROSOL 150ML",
                titulo = "REXONA CLINICAL AEROSOL 150ML",
                marca = "REXONA",
                categoria = "DEODORANTS",
                codigoBarra = "7779970675794"
            ),
            InnovacionDto(
                id = 2,
                productoNorm = "DOVE SERUM",
                titulo = "DOVE SERUM",
                marca = "DOVE",
                categoria = "SKIN CARE",
                codigoBarra = "7770001112223"
            )
        )

        assertEquals(1, InnovacionesViewModel.filterInnovaciones(items, "clinical", null).size)
        assertEquals(1, InnovacionesViewModel.filterInnovaciones(items, "7779970675794", null).size)
        assertEquals(1, InnovacionesViewModel.filterInnovaciones(items, "", "DOVE").size)
        assertEquals(0, InnovacionesViewModel.filterInnovaciones(items, "aerosol", "DOVE").size)
    }
}
