package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.ui.precios.PrecioProductosViewModel
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers

class ProductosPreciosContractTest {

    private val gson = Gson()

    @Test
    fun `getProductosPrecios endpoint usa api productos precios con Accept json`() {
        val method = VisitaApiService::class.java.declaredMethods
            .firstOrNull { it.name == "getProductosPrecios" }
        assertNotNull("Debe existir getProductosPrecios en VisitaApiService", method)

        val getAnn = method!!.getAnnotation(GET::class.java)
        assertNotNull(getAnn)
        assertEquals("api/productos/precios", getAnn!!.value)

        val headersAnn = method.getAnnotation(Headers::class.java)
        assertNotNull(headersAnn)
        assertTrue(headersAnn!!.value.any { it.equals("Accept: application/json", ignoreCase = true) })
    }

    @Test
    fun `ProductosPreciosResponse deserializa codigo_barra y precios correctamente`() {
        val json = """
            {
              "status": "success",
              "total": 2,
              "productos": [
                {
                  "producto": "CLOSE UP REDHOT 6X90G",
                  "categoria": "CUIDADO AVANZADO",
                  "codigo_barra": "7779970675794",
                  "precio_lista": 15.5,
                  "precio_marcaje": 18.0
                },
                {
                  "producto": "JABON SIN PRECIO 100G",
                  "categoria": "LIMPIEZA",
                  "codigo_barra": null,
                  "precio_lista": null,
                  "precio_marcaje": null
                }
              ]
            }
        """.trimIndent()

        val response = gson.fromJson(json, ProductosPreciosResponse::class.java)
        assertEquals("success", response.status)
        assertEquals(2, response.total)
        assertEquals(2, response.productos.size)

        val first = response.productos[0]
        assertEquals("CLOSE UP REDHOT 6X90G", first.producto)
        assertEquals("CUIDADO AVANZADO", first.categoria)
        assertEquals("7779970675794", first.codigoBarra)
        assertEquals(15.5, first.precioLista!!, 0.0001)
        assertEquals(18.0, first.precioMarcaje!!, 0.0001)

        val second = response.productos[1]
        assertNull(second.codigoBarra)
        assertNull(second.precioLista)
        assertNull(second.precioMarcaje)
    }

    @Test
    fun `filterCatalog filtra localmente por nombre categoria codigo_barra y soloConPrecio`() {
        val catalog = listOf(
            ProductoPrecioItem(
                producto = "CLOSE UP REDHOT 6X90G",
                categoria = "CUIDADO AVANZADO",
                codigoBarra = "7779970675794",
                precioLista = 15.5,
                precioMarcaje = 18.0
            ),
            ProductoPrecioItem(
                producto = "SEDAL CERAMIDAS 340ML",
                categoria = "CAPILAR",
                codigoBarra = "7791293041234",
                precioLista = 28.0,
                precioMarcaje = 32.0
            ),
            ProductoPrecioItem(
                producto = "MUESTRA PROMOCIONAL",
                categoria = "CUIDADO AVANZADO",
                codigoBarra = null,
                precioLista = null,
                precioMarcaje = null
            )
        )

        // Sin filtros devuelve todo el catálogo
        assertEquals(3, PrecioProductosViewModel.filterCatalog(catalog, "").size)

        // Por código de barras (parcial o completo)
        val byBarcode = PrecioProductosViewModel.filterCatalog(catalog, "7779970675794")
        assertEquals(1, byBarcode.size)
        assertEquals("CLOSE UP REDHOT 6X90G", byBarcode.first().producto)

        val byPartialBarcode = PrecioProductosViewModel.filterCatalog(catalog, "041234")
        assertEquals(1, byPartialBarcode.size)
        assertEquals("SEDAL CERAMIDAS 340ML", byPartialBarcode.first().producto)

        // Por nombre multi-palabra (insensible a mayúsculas)
        val byName = PrecioProductosViewModel.filterCatalog(catalog, "close red")
        assertEquals(1, byName.size)
        assertEquals("CLOSE UP REDHOT 6X90G", byName.first().producto)

        // Por categoría en texto libre
        val byCatText = PrecioProductosViewModel.filterCatalog(catalog, "capilar")
        assertEquals(1, byCatText.size)
        assertEquals("SEDAL CERAMIDAS 340ML", byCatText.first().producto)

        // Por chip de categoría + soloConPrecio
        val byCatChipAndPrice = PrecioProductosViewModel.filterCatalog(
            catalog = catalog,
            query = "",
            selectedCategoria = "CUIDADO AVANZADO",
            soloConPrecio = true
        )
        assertEquals(1, byCatChipAndPrice.size)
        assertEquals("CLOSE UP REDHOT 6X90G", byCatChipAndPrice.first().producto)
    }

    @Test
    fun `normalizeSearchQuery rechaza búsquedas vacías y limpia espacios`() {
        assertNull(PrecioProductosViewModel.normalizeSearchQuery(""))
        assertNull(PrecioProductosViewModel.normalizeSearchQuery("   "))
        assertEquals("sedal", PrecioProductosViewModel.normalizeSearchQuery("  sedal  "))
        assertEquals("7779970675794", PrecioProductosViewModel.normalizeSearchQuery("7779970675794"))
    }
}
