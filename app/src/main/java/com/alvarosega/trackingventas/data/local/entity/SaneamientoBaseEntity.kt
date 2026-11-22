package com.alvarosega.trackingventas.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saneamiento_base_local")
data class SaneamientoBaseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val clienteId: Long?,
    val tipoRegistro: String, // "ALTA" o "EDICION"
    val route: String,
    val cliente: String,
    val nombres: String? = null,
    val apellidoPaterno: String? = null,
    val apellidoMaterno: String? = null,
    val documentoIdentidad: String? = null,
    val expedido: String? = null,
    val complemento: String? = null,
    val tipoDocumento: String? = null,
    val tipoNit: String? = null,
    val razonSocial: String? = null,
    val listaPrecios: String? = null,
    val tipoNegocio: String,
    val zona: String,
    val contacto: String?,
    val telefono: String?,
    val celular: String?,
    val direccion: String?,
    val referencia: String?,
    val nombreFactura: String?,
    val nit: String?,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Float?,
    val tieneUbicacionVisitaDiferente: Boolean = false,
    val direccionVisita: String? = null,
    val referenciaVisita: String? = null,
    val latitudeVisita: Double? = null,
    val longitudeVisita: Double? = null,
    val localPhotoPath: String?,
    val createdAt: String,
    val isSynced: Boolean = false
)
