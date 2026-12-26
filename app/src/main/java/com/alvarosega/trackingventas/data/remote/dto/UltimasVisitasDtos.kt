package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UltimasVisitasResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("cliente_id") val clienteId: Int = 0,
    @SerializedName("cliente") val cliente: String = "",
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("limit") val limit: Int = 4,
    @SerializedName("visitas") val visitas: List<UltimaVisitaItem> = emptyList()
)

data class UltimaVisitaItem(
    @SerializedName("fecha") val fecha: String = "",
    @SerializedName("hora") val hora: String = "",
    @SerializedName("fecha_hora") val fechaHora: String = "",
    @SerializedName("estado") val estado: String = "",
    @SerializedName("tipo") val tipo: String = "",
    @SerializedName("motivo") val motivo: String? = null,
    @SerializedName("comentario") val comentario: String? = null,
    @SerializedName("monto") val monto: Double = 0.0,
    @SerializedName("vendedor") val vendedor: String? = null,
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("origen") val origen: String = ""
)
