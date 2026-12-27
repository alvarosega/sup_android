package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class HistorialEdicionesResponseDto(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("total") val total: Int? = 0,
    @SerializedName("filtros") val filtros: FiltrosHistorialAltasDto? = null,
    @SerializedName("data") val data: List<ItemEdicionHistorialDto> = emptyList()
)

data class ItemEdicionHistorialDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("cliente_id") val clienteId: Long? = null,
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("cliente") val cliente: String? = "Cliente",
    @SerializedName("tipo_negocio") val tipoNegocio: String? = null,
    @SerializedName("celular") val celular: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("estado_revision") val estadoRevision: String? = "PENDIENTE",
    @SerializedName("revisado_at") val revisadoAt: String? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("hora") val hora: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
