package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ProductosPreciosResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("total") val total: Int = 0,
    @SerializedName("productos") val productos: List<ProductoPrecioItem> = emptyList()
)

data class ProductoPrecioItem(
    @SerializedName("producto") val producto: String = "",
    @SerializedName("categoria") val categoria: String = "",
    @SerializedName("codigo_barra") val codigoBarra: String? = null,
    @SerializedName("precio_lista") val precioLista: Double? = null,
    @SerializedName("precio_marcaje") val precioMarcaje: Double? = null
)
