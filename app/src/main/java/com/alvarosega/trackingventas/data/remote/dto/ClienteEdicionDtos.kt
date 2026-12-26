package com.alvarosega.trackingventas.data.remote.dto

import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

data class ClienteEdicionResponseDto(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName(value = "data", alternate = ["cliente"]) val data: ClienteEdicionDataDto? = null
)

data class ClienteEdicionDataDto(
    @SerializedName(value = "cliente_id", alternate = ["id", "codigo_cliente"]) val clienteId: Long = 0L,
    @SerializedName(value = "cliente", alternate = ["nombre", "nombre_cliente"]) val cliente: String? = null,
    @SerializedName("nombres") val nombres: String? = null,
    @SerializedName("apellido_paterno") val apellidoPaterno: String? = null,
    @SerializedName("apellido_materno") val apellidoMaterno: String? = null,
    @SerializedName(value = "tipo_negocio", alternate = ["tipo", "rubro"]) val tipoNegocio: String? = null,
    @SerializedName(value = "zona", alternate = ["zona_comercial", "nombre_zona"]) val zona: String? = null,
    @SerializedName(value = "route", alternate = ["ruta"]) val route: String? = null,
    @SerializedName(value = "dia", alternate = ["dia_visita"]) val dia: String? = null,
    @SerializedName("dias_visita") val diasVisita: List<String>? = null,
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
    @SerializedName("visita") val visita: UbicacionVisitaDto? = null,
    @SerializedName(value = "is_visited", alternate = ["visitado"]) val isVisited: Boolean? = null,
    @SerializedName(value = "tiene_edicion_pendiente", alternate = ["has_pending_review", "en_revision", "pendiente_revision"]) val hasPendingReview: Boolean? = null,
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
            route = route?.trim()?.takeIf { it.isNotBlank() } ?: base.route,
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
