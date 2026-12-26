package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.google.gson.annotations.SerializedName

/**
 * Respuesta ligera de GET /api/plan-ruteo (y GET /api/plan-ruteo?todos=1).
 * Contiene únicamente los campos necesarios para dibujar los pines en el mapa.
 */
data class PlanRuteoDto(
    @SerializedName("cliente_id") val clienteId: Int,
    @SerializedName("latitud") val latitud: Double,
    @SerializedName("longitud") val longitud: Double,
    @SerializedName("doble_visita") val dobleVisita: Boolean = false,
    @SerializedName("dias_visita") val diasVisita: List<String>? = null
)

fun PlanRuteoDto.formattedDiasVisita(): String {
    return diasVisita
        .orEmpty()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(", ")
}

fun PlanRuteoDto.toEntity(route: String = ""): PlanRuteoEntity {
    return PlanRuteoEntity(
        clientId = this.clienteId.toLong(),
        clientName = "",
        route = route.ifBlank { "SIN_RUTA" },
        day = this.formattedDiasVisita(),
        address = null,
        latitude = this.latitud,
        longitude = this.longitud,
        status = "active",
        isVisited = false
    )
}

/**
 * Obtiene los cliente_id marcados con doble día de visita (doble_visita = true o 2+ días en dias_visita).
 */
fun List<PlanRuteoDto>.findDoubleVisitClientIds(): Set<Long> {
    return this
        .filter { pin ->
            pin.dobleVisita ||
                pin.diasVisita.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct().size >= 2
        }
        .map { it.clienteId.toLong() }
        .toSet()
}
