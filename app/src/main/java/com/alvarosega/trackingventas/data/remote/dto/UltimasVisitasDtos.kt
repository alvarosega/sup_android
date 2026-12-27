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

data class UltimaVisitaEvidenceDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("activity_type") val activityType: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("captured_at") val capturedAt: String? = null,
    @SerializedName("audit_status") val auditStatus: String? = null
)

data class UltimaVisitaItem(
    @SerializedName("fecha") val fecha: String = "",
    @SerializedName("hora") val hora: String = "",
    @SerializedName("fecha_hora") val fechaHora: String = "",
    @SerializedName("estado") val estado: String = "",
    @SerializedName("motivo") val motivo: String? = null,
    @SerializedName("comentario") val comentario: String? = null,
    @SerializedName("monto") val monto: Double = 0.0,
    @SerializedName("vendedor") val vendedor: String? = null,
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("evidences") val evidences: List<UltimaVisitaEvidenceDto>? = null,
    @SerializedName("origen") val origen: String = ""
) {
    /** Devuelve todas las evidencias con una photo_url válida. */
    fun validEvidences(): List<UltimaVisitaEvidenceDto> {
        return evidences
            .orEmpty()
            .filter { !it.photoUrl.isNullOrBlank() }
    }

    /** URL de la primera evidencia fotográfica registrada en la visita, si existe. */
    fun primaryPhotoUrl(): String? {
        return validEvidences().firstOrNull()?.photoUrl?.trim()
    }
}
