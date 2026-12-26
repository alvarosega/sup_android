package com.alvarosega.trackingventas.sugerido

import com.alvarosega.trackingventas.sugerido.data.remote.SugeridoApiService
import com.alvarosega.trackingventas.sugerido.data.remote.dto.SugeridoResponseDto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers

class SugeridoContractTest {

    private val gson = Gson()

    @Test
    fun sugeridoApiServicePointsToDedicatedEndpointWithAcceptJsonHeader() {
        val method = SugeridoApiService::class.java.methods.firstOrNull { it.name == "getSugeridoCliente" }
        assertNotNull("Debe existir getSugeridoCliente en SugeridoApiService", method)

        val getAnnotation = method!!.getAnnotation(GET::class.java)
        assertNotNull(getAnnotation)
        assertEquals("api/sugerido/clientes/{clienteId}", getAnnotation!!.value)

        val headersAnnotation = method.getAnnotation(Headers::class.java)
        assertNotNull(headersAnnotation)
        assertTrue(headersAnnotation!!.value.contains("Accept: application/json"))
    }

    @Test
    fun parsesFullSugeridoContractWithPricesAndHistory() {
        val json = """
            {
              "status": "success",
              "cliente": "TIENDA DOÑA MARIA",
              "cliente_id": 12345,
              "ruta": "TDB 7A",
              "dia_visita": "Lunes",
              "objetivo_al_dia": 450.0,
              "venta_acumulada": 320.5,
              "total_sugerido": 180.0,
              "total_skus_sugeridos": 1,
              "total_skus": 5,
              "sugeridos": [
                {
                  "producto": "CLOSE UP CD RED HOT 6X90G",
                  "cant_sugerida": 6,
                  "estado": "INFALTABLE",
                  "pct_avance": 65.5,
                  "precio_lista": 12.5,
                  "precio_marcaje": 15.0,
                  "historico_mensual": [
                    {
                      "mes": "2026-12",
                      "etiqueta": "Dic",
                      "es_mes_actual": true,
                      "cantidad": 4,
                      "monto_bs": 50.0
                    }
                  ],
                  "historico_compras": [
                    {
                      "fecha": "2026-12-10",
                      "cantidad": 4,
                      "monto_bs": 50.0,
                      "es_mes_actual": true
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val dto = gson.fromJson(json, SugeridoResponseDto::class.java)
        assertEquals("success", dto.status)
        assertEquals("TIENDA DOÑA MARIA", dto.cliente)
        assertEquals(12345L, dto.clienteId)
        assertEquals("TDB 7A", dto.ruta)
        assertEquals("Lunes", dto.diaVisita)
        assertEquals(450.0, dto.objetivoAlDia, 0.001)
        assertEquals(320.5, dto.ventaAcumulada, 0.001)
        assertEquals(180.0, dto.totalSugerido ?: 0.0, 0.001)
        assertEquals(1, dto.totalSkusSugeridos)
        assertEquals(5, dto.totalSkus)
        assertEquals(1, dto.sugeridos.size)

        val sku = dto.sugeridos.first()
        assertEquals("CLOSE UP CD RED HOT 6X90G", sku.producto)
        assertEquals(6, sku.cantSugerida)
        assertEquals("INFALTABLE", sku.estado)
        assertEquals(65.5, sku.pctAvance, 0.001)
        assertEquals(12.5, sku.precioLista ?: 0.0, 0.001)
        assertEquals(15.0, sku.precioMarcaje ?: 0.0, 0.001)
        assertEquals(1, sku.historicoMensual.size)
        assertEquals(1, sku.historicoCompras.size)
    }
}
