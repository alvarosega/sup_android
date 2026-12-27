package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

/**
 * Respuesta de GET /api/ediciones/cliente/{clienteId}.
 * Devuelve únicamente { success, data } con nombres de campo limpios.
 */
data class ClienteEdicionResponseDto(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: ClienteEdicionDataDto? = null
)

data class ClienteEdicionDataDto(
    @SerializedName("cliente_id") val clienteId: Long = 0L,
    @SerializedName("cliente") val cliente: String? = null,
    @SerializedName("nombres") val nombres: String? = null,
    @SerializedName("apellido_paterno") val apellidoPaterno: String? = null,
    @SerializedName("apellido_materno") val apellidoMaterno: String? = null,
    @SerializedName("tipo_negocio") val tipoNegocio: String? = null,
    @SerializedName("zona") val zona: String? = null,
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("dia") val dia: String? = null,
    @SerializedName("dias_visita") val diasVisita: List<String>? = null,
    @SerializedName("lista_precios") val listaPrecios: String? = null,
    @SerializedName("telefono") val telefono: String? = null,
    @SerializedName("celular") val celular: String? = null,
    @SerializedName("contacto") val contacto: String? = null,
    @SerializedName("documento_identidad") val documentoIdentidad: String? = null,
    @SerializedName("expedido") val expedido: String? = null,
    @SerializedName("complemento") val complemento: String? = null,
    @SerializedName("tipo_documento") val tipoDocumento: String? = null,
    @SerializedName("tipo_nit") val tipoNit: String? = null,
    @SerializedName("nombre_factura") val nombreFactura: String? = null,
    @SerializedName("razon_social") val razonSocial: String? = null,
    @SerializedName("nit") val nit: String? = null,
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null,
    @SerializedName("entrega") val entrega: UbicacionEntregaDto? = null,
    @SerializedName("tiene_ubicacion_visita_diferente") val tieneUbicacionVisitaDiferente: Boolean = false,
    @SerializedName("direccion_visita") val direccionVisita: String? = null,
    @SerializedName("referencia_visita") val referenciaVisita: String? = null,
    @SerializedName("latitud_visita") val latitudVisita: Double? = null,
    @SerializedName("longitud_visita") val longitudVisita: Double? = null,
    @SerializedName("visita") val visita: UbicacionVisitaDto? = null,
    @SerializedName("is_visited") val isVisited: Boolean? = null,
    @SerializedName("tiene_edicion_pendiente") val hasPendingReview: Boolean? = null,
    @SerializedName("requiere_saneamiento") val requiereSaneamiento: Boolean? = null,
    @SerializedName("saneamiento_obligatorio") val saneamientoObligatorio: Boolean? = null,
    @SerializedName("saneamiento_alertas") val saneamientoAlertas: List<String>? = null
) {
    fun mergeInto(base: PlanRuteoEntity): PlanRuteoEntity {
        val fullNameFallback = listOfNotNull(
            nombres?.trim()?.takeIf { it.isNotBlank() },
            apellidoPaterno?.trim()?.takeIf { it.isNotBlank() },
            apellidoMaterno?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" ").takeIf { it.isNotBlank() }

        val resolvedName = cliente?.trim()?.takeIf { it.isNotBlank() }
            ?: razonSocial?.trim()?.takeIf { it.isNotBlank() }
            ?: fullNameFallback
            ?: base.clientName

        val resolvedAddress = direccion?.trim()?.takeIf { it.isNotBlank() }
            ?: entrega?.direccion?.trim()?.takeIf { it.isNotBlank() }
            ?: base.address

        val resolvedRef = referencia?.trim()?.takeIf { it.isNotBlank() }
            ?: entrega?.referencia?.trim()?.takeIf { it.isNotBlank() }
            ?: base.referencia

        val alertasJson = if (!saneamientoAlertas.isNullOrEmpty()) {
            Gson().toJson(saneamientoAlertas)
        } else {
            base.saneamientoAlertasJson
        }

        val resolvedDay = base.day.takeIf { it.isNotBlank() }
            ?: diasVisita?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct()?.joinToString(", ")?.takeIf { it.isNotBlank() }
            ?: dia?.trim()?.takeIf { it.isNotBlank() }
            ?: ""

        return base.copy(
            clientName = resolvedName,
            route = ruta?.trim()?.takeIf { it.isNotBlank() } ?: base.route,
            day = resolvedDay,
            address = resolvedAddress,
            referencia = resolvedRef,
            tipoNegocio = tipoNegocio?.trim()?.takeIf { it.isNotBlank() } ?: base.tipoNegocio,
            zona = zona?.trim()?.takeIf { it.isNotBlank() } ?: base.zona,
            contacto = contacto?.trim()?.takeIf { it.isNotBlank() } ?: base.contacto,
            telefono = telefono?.trim()?.takeIf { it.isNotBlank() } ?: base.telefono,
            celular = celular?.trim()?.takeIf { it.isNotBlank() } ?: base.celular,
            nombreFactura = nombreFactura?.trim()?.takeIf { it.isNotBlank() }
                ?: razonSocial?.trim()?.takeIf { it.isNotBlank() }
                ?: base.nombreFactura,
            nit = nit?.trim()?.takeIf { it.isNotBlank() } ?: base.nit,
            isVisited = base.isVisited || (isVisited == true),
            hasPendingReview = hasPendingReview ?: base.hasPendingReview,
            requiereSaneamiento = (requiereSaneamiento == true || saneamientoObligatorio == true) || base.requiereSaneamiento,
            saneamientoObligatorio = saneamientoObligatorio ?: base.saneamientoObligatorio,
            saneamientoAlertasJson = alertasJson
        )
    }
}

data class UbicacionEntregaDto(
    @SerializedName("direccion") val direccion: String? = null,
    @SerializedName("referencia") val referencia: String? = null,
    @SerializedName("latitud") val latitud: Double? = null,
    @SerializedName("longitud") val longitud: Double? = null
)

data class UbicacionVisitaDto(
    @SerializedName("direccion_visita") val direccionVisita: String? = null,
    @SerializedName("referencia_visita") val referenciaVisita: String? = null,
    @SerializedName("latitud_visita") val latitudVisita: Double? = null,
    @SerializedName("longitud_visita") val longitudVisita: Double? = null
)

/**
 * Nivel 1 — Respuesta de GET /api/ediciones/resumen (protegido con ETag / 304 Not Modified).
 * Provee contadores para el badge/alerta en la pantalla principal.
 */
data class EdicionesResumenResponseDto(
    @SerializedName("total_con_alertas") val totalConAlertas: Int = 0,
    @SerializedName("total_pendientes") val totalPendientes: Int = 0,
    @SerializedName("total_aprobados") val totalAprobados: Int = 0,
    @SerializedName("total_rechazados") val totalRechazados: Int = 0
)

/**
 * Nivel 2 — Elemento de GET /api/ediciones/clientes (protegido con ETag / 304 Not Modified).
 * Las alertas y estado_edicion provienen exclusivamente del backend.
 */
data class ClienteEdicionItemDto(
    @SerializedName("cliente_id") val clienteId: Long = 0L,
    @SerializedName("nombre") val nombre: String = "",
    @SerializedName("dias_visita") val diasVisita: List<String> = emptyList(),
    @SerializedName("doble_visita") val dobleVisita: Boolean = false,
    @SerializedName("latitud") val latitud: Double = 0.0,
    @SerializedName("longitud") val longitud: Double = 0.0,
    @SerializedName("estado_edicion") val estadoEdicion: String = ESTADO_SIN_EDICION,
    @SerializedName("alertas") val alertas: List<String> = emptyList()
) {
    val estadoNormalizado: String
        get() = estadoEdicion.trim().uppercase(java.util.Locale.US).ifBlank { ESTADO_SIN_EDICION }

    val tieneAlertas: Boolean
        get() = alertas.isNotEmpty()

    companion object {
        const val ESTADO_SIN_EDICION = "SIN_EDICION"
        const val ESTADO_PENDIENTE = "PENDIENTE"
        const val ESTADO_APROBADO = "APROBADO"
        const val ESTADO_RECHAZADO = "RECHAZADO"
    }
}

/**
 * Respuesta de POST /api/altas y POST /api/ediciones (200 OK idempotente o 201 Created).
 */
data class AltaEdicionStoreResponseDto(
    @SerializedName("message") val message: String? = null,
    @SerializedName("id") val id: Long? = null,
    @SerializedName("tipo_registro") val tipoRegistro: String? = null,
    @SerializedName("zona") val zona: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null
)
