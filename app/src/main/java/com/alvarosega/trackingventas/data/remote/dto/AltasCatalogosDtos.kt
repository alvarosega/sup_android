package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Respuesta de GET /api/altas/catalogos (con soporte ETag / 304).
 * Devuelve los catálogos directamente en el objeto raíz.
 */
data class AltasCatalogosResponseDto(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("expedidos") val expedidos: List<String> = emptyList(),
    @SerializedName("tipos_documento") val tiposDocumento: List<String> = emptyList(),
    @SerializedName("tipos_nit") val tiposNit: List<String> = emptyList(),
    @SerializedName("tipos_negocio") val tiposNegocio: List<String> = emptyList()
) {
    fun hasData(): Boolean =
        expedidos.isNotEmpty() ||
            tiposDocumento.isNotEmpty() ||
            tiposNit.isNotEmpty() ||
            tiposNegocio.isNotEmpty()
}
