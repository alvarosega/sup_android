package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class HistorialAltasResponseDto(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("total") val total: Int? = 0,
    @SerializedName("filtros") val filtros: FiltrosHistorialAltasDto? = null,
    @SerializedName("data") val data: List<ItemAltaHistorialDto> = emptyList()
)

data class FiltrosHistorialAltasDto(
    @SerializedName("fecha_desde") val fechaDesde: String? = null,
    @SerializedName("fecha_hasta") val fechaHasta: String? = null,
    @SerializedName("dias") val dias: Int? = 30,
    @SerializedName("estado_revision") val estadoRevision: String? = null,
    @SerializedName("search") val search: String? = null
)

data class ItemAltaHistorialDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("tipo_registro") val tipoRegistro: String? = "ALTA",
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("cliente") val cliente: String? = "Cliente",
    @SerializedName("nombres") val nombres: String? = null,
    @SerializedName("apellido_paterno") val apellidoPaterno: String? = null,
    @SerializedName("apellido_materno") val apellidoMaterno: String? = null,
    @SerializedName("tipo_negocio") val tipoNegocio: String? = null,
    @SerializedName("zona") val zona: String? = null,
    @SerializedName("lista_precios") val listaPrecios: String? = null,
    @SerializedName("contacto") val contacto: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("celular") val celular: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName("documento_identidad") val documentoIdentidad: String? = null,
    @SerializedName("expedido") val expedido: String? = null,
    @SerializedName("complemento") val complemento: String? = null,
    @SerializedName("tipo_documento") val tipoDocumento: String? = null,
    @SerializedName("tipo_nit") val tipoNit: String? = null,
    @SerializedName("nombre_factura") val nombreFactura: String? = null,
    @SerializedName("razon_social") val razonSocial: String? = null,
    @SerializedName("nit") val nit: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("accuracy") val accuracy: Float? = null,
    @SerializedName("photo_path") val photoPath: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("estado_revision") val estadoRevision: String? = "PENDIENTE",
    @SerializedName("revisado_at") val revisadoAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("fecha") val fecha: String? = null,
    @SerializedName("hora") val hora: String? = null
)
