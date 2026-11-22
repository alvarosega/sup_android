package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ClienteEdicionResponseDto(
    @SerializedName(value = "success", alternate = ["status"]) val success: Boolean = false,
    @SerializedName(value = "data", alternate = ["cliente"]) val data: ClienteEdicionDataDto? = null
)

data class ClienteEdicionDataDto(
    @SerializedName(value = "cliente_id", alternate = ["id", "codigo_cliente"]) val clienteId: Long = 0L,
    @SerializedName("cliente") val cliente: String? = null,
    @SerializedName("nombres") val nombres: String? = null,
    @SerializedName("apellido_paterno") val apellidoPaterno: String? = null,
    @SerializedName("apellido_materno") val apellidoMaterno: String? = null,
    @SerializedName("tipo_negocio") val tipoNegocio: String? = null,
    @SerializedName("zona") val zona: String? = null,
    @SerializedName(value = "route", alternate = ["ruta"]) val route: String? = null,
    @SerializedName("lista_precios") val listaPrecios: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("celular") val celular: String? = null,
    @SerializedName("contacto") val contacto: String? = null,
    @SerializedName(value = "documento_identidad", alternate = ["ci", "documento"]) val documentoIdentidad: String? = null,
    @SerializedName("expedido") val expedido: String? = null,
    @SerializedName("complemento") val complemento: String? = null,
    @SerializedName("tipo_documento") val tipoDocumento: String? = null,
    @SerializedName("tipo_nit") val tipoNit: String? = null,
    @SerializedName("nombre_factura") val nombreFactura: String? = null,
    @SerializedName("razon_social") val razonSocial: String? = null,
    @SerializedName("nit") val nit: String? = null,
    @SerializedName(value = "direccion", alternate = ["address"]) val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName(value = "latitude", alternate = ["latitud"]) val latitude: Double? = null,
    @SerializedName(value = "longitude", alternate = ["longitud"]) val longitude: Double? = null,
    @SerializedName("entrega") val entrega: UbicacionEntregaDto? = null,
    @SerializedName("tiene_ubicacion_visita_diferente") val tieneUbicacionVisitaDiferente: Boolean = false,
    @SerializedName("direccion_visita") val direccionVisita: String? = null,
    @SerializedName("referencia_visita") val referenciaVisita: String? = null,
    @SerializedName(value = "latitud_visita", alternate = ["latitude_visita"]) val latitudVisita: Double? = null,
    @SerializedName(value = "longitud_visita", alternate = ["longitude_visita"]) val longitudVisita: Double? = null,
    @SerializedName("visita") val visita: UbicacionVisitaDto? = null
)

data class UbicacionEntregaDto(
    @SerializedName(value = "direccion", alternate = ["address"]) val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName(value = "latitud", alternate = ["latitude"]) val latitud: Double? = null,
    @SerializedName(value = "longitud", alternate = ["longitude"]) val longitud: Double? = null
)

data class UbicacionVisitaDto(
    @SerializedName("direccion_visita") val direccionVisita: String? = null,
    @SerializedName("referencia_visita") val referenciaVisita: String? = null,
    @SerializedName(value = "latitud_visita", alternate = ["latitude_visita"]) val latitudVisita: Double? = null,
    @SerializedName(value = "longitud_visita", alternate = ["longitude_visita"]) val longitudVisita: Double? = null
)
