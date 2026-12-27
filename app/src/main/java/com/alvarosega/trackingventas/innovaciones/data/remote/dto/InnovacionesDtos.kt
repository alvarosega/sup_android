package com.alvarosega.trackingventas.innovaciones.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Respuesta de GET /api/innovaciones (protegida con ETag / 304 Not Modified).
 */
data class InnovacionesResponseDto(
    @SerializedName("status") val status: String = "",
    @SerializedName("mes_actual") val mesActual: String? = null,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("data") val data: List<InnovacionDto> = emptyList()
)

data class InnovacionDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("titulo") val titulo: String = "",
    @SerializedName("marca") val marca: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("precio_lista") val precioLista: Double? = null,
    @SerializedName("precio_marcaje") val precioMarcaje: Double? = null,
    @SerializedName("mes_campana") val mesCampana: String? = null,
    @SerializedName("fecha_inicio") val fechaInicio: String? = null,
    @SerializedName("fecha_fin") val fechaFin: String? = null,
    @SerializedName("imagen_url") val imagenUrl: String? = null,
    @SerializedName("tiene_modelo_3d") val tieneModelo3d: Boolean = false,
    @SerializedName("modelo_3d_url") val modelo3dUrl: String? = null,
    @SerializedName("modelo_3d_size_bytes") val modelo3dSizeBytes: Long? = null,
    @SerializedName("destacado") val destacado: Boolean = false,
    @SerializedName("orden") val orden: Int = 0,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("updated_at") val updatedAt: String? = null
) {
    val hasImage: Boolean
        get() = !imagenUrl.isNullOrBlank()

    val hasValid3dModel: Boolean
        get() = tieneModelo3d && !modelo3dUrl.isNullOrBlank()
}
