package com.alvarosega.trackingventas.innovaciones.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Respuesta de GET /api/innovaciones (protegida con ETag / 304 Not Modified).
 * Soporta múltiples fotografías (1:N) y precios en vivo desde el catálogo unificado.
 */
data class InnovacionesResponseDto(
    @SerializedName("status") val status: String = "",
    @SerializedName("mes_actual") val mesActual: String? = null,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("data") val data: List<InnovacionDto> = emptyList()
)

data class InnovacionFotoDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("photo_url") val photoUrl: String = "",
    @SerializedName("caption") val caption: String? = null,
    @SerializedName("orden") val orden: Int = 0
) {
    val hasValidUrl: Boolean
        get() = photoUrl.isNotBlank()
}

data class InnovacionDto(
    @SerializedName("id") val id: Long = 0L,
    @SerializedName("producto_norm") val productoNorm: String? = null,
    @SerializedName("titulo") val titulo: String = "",
    @SerializedName("marca") val marca: String? = null,
    @SerializedName("categoria") val categoria: String? = null,
    @SerializedName("codigo_barra") val codigoBarra: String? = null,
    @SerializedName("precio_lista") val precioLista: Double? = null,
    @SerializedName("precio_marcaje") val precioMarcaje: Double? = null,
    @SerializedName("descripcion") val descripcion: String? = null,
    @SerializedName("mes_campana") val mesCampana: String? = null,
    @SerializedName("fecha_inicio") val fechaInicio: String? = null,
    @SerializedName("fecha_fin") val fechaFin: String? = null,
    @SerializedName("destacado") val destacado: Boolean = false,
    @SerializedName("orden") val orden: Int = 0,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("total_fotos") val totalFotos: Int = 0,
    @SerializedName("fotos") val fotos: List<InnovacionFotoDto> = emptyList(),
    @SerializedName("updated_at") val updatedAt: String? = null
) {
    val orderedFotos: List<InnovacionFotoDto>
        get() = fotos
            .filter { it.hasValidUrl }
            .sortedWith(compareBy<InnovacionFotoDto> { it.orden }.thenBy { it.id })

    val primaryPhotoUrl: String?
        get() = orderedFotos.firstOrNull()?.photoUrl

    val hasPhotos: Boolean
        get() = orderedFotos.isNotEmpty()

    val effectiveTotalFotos: Int
        get() = if (totalFotos > 0) totalFotos else orderedFotos.size
}
