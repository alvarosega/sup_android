package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.google.gson.annotations.SerializedName

/**
 * Respuesta puntual de GET /api/visitas/clientes/{clienteId} al tocar un pin en el mapa.
 */
data class VisitaClienteDetalleDto(
    @SerializedName(value = "cliente_id", alternate = ["id"]) val clienteId: Long = 0L,
    @SerializedName("nombre") val nombre: String? = null,
    @SerializedName("cliente") val cliente: String? = null,
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("estado") val estado: String? = null,
    @SerializedName("tipo_negocio") val tipoNegocio: String? = null,
    @SerializedName("zona") val zona: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName("contacto") val contacto: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("celular") val celular: String? = null,
    @SerializedName("nombre_factura") val nombreFactura: String? = null,
    @SerializedName("nit") val nit: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("dias_visita") val diasVisita: List<String>? = null,
    @SerializedName("doble_visita") val dobleVisita: Boolean = false,
    @SerializedName("is_visited") val isVisited: Boolean = false,
    @SerializedName("visita_estado") val visitaEstado: String? = null,
    @SerializedName("visited_at") val visitedAt: String? = null
) {
    fun formattedDiasVisita(): String {
        return diasVisita
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    }

    fun hasDoubleVisit(): Boolean {
        return dobleVisita || diasVisita.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct().size >= 2
    }

    fun mergeInto(base: PlanRuteoEntity): PlanRuteoEntity {
        val resolvedName = cliente?.trim()?.takeIf { it.isNotBlank() }
            ?: nombre?.trim()?.takeIf { it.isNotBlank() }
            ?: base.clientName

        val resolvedDay = formattedDiasVisita().takeIf { it.isNotBlank() }
            ?: base.day

        val resolvedLat = latitud?.takeIf { it != 0.0 } ?: base.latitude
        val resolvedLon = longitud?.takeIf { it != 0.0 } ?: base.longitude

        return base.copy(
            clientName = resolvedName,
            route = ruta?.trim()?.takeIf { it.isNotBlank() } ?: base.route,
            day = resolvedDay,
            address = direccion?.trim()?.takeIf { it.isNotBlank() } ?: base.address,
            referencia = referencia?.trim()?.takeIf { it.isNotBlank() } ?: base.referencia,
            tipoNegocio = tipoNegocio?.trim()?.takeIf { it.isNotBlank() } ?: base.tipoNegocio,
            zona = zona?.trim()?.takeIf { it.isNotBlank() } ?: base.zona,
            contacto = contacto?.trim()?.takeIf { it.isNotBlank() } ?: base.contacto,
            telefono = telefono?.trim()?.takeIf { it.isNotBlank() } ?: base.telefono,
            celular = celular?.trim()?.takeIf { it.isNotBlank() } ?: base.celular,
            nombreFactura = nombreFactura?.trim()?.takeIf { it.isNotBlank() } ?: base.nombreFactura,
            nit = nit?.trim()?.takeIf { it.isNotBlank() } ?: base.nit,
            latitude = resolvedLat,
            longitude = resolvedLon,
            isVisited = base.isVisited || isVisited
        )
    }
}

/**
 * Elemento ligero devuelto por GET /api/visitas/clientes (opcional ?dia=Lunes).
 */
data class VisitaClienteLigeroDto(
    @SerializedName("cliente_id") val clienteId: Long = 0L,
    @SerializedName("nombre") val nombre: String = "",
    @SerializedName("ruta") val ruta: String = "",
    @SerializedName("dia") val dia: String? = null,
    @SerializedName("dias_visita") val diasVisita: List<String>? = null,
    @SerializedName("doble_visita") val dobleVisita: Boolean = false,
    @SerializedName("status") val status: String = "",
    @SerializedName("is_visited") val isVisited: Boolean = false,
    @SerializedName("visita_estado") val visitaEstado: String = ""
)
