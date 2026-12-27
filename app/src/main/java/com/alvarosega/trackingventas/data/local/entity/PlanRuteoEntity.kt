package com.alvarosega.trackingventas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = "plan_ruteo_local")
data class PlanRuteoEntity(
    @PrimaryKey
    val clientId: Long,
    val clientName: String,
    val route: String,
    val day: String,
    val address: String?,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    val isVisited: Boolean = false,
    val tipoNegocio: String? = null,
    val zona: String? = null,
    val contacto: String? = null,
    val telefono: String? = null,
    val celular: String? = null,
    val referencia: String? = null,
    val nombreFactura: String? = null,
    val nit: String? = null,
    val hasPendingReview: Boolean = false,
    val requiereSaneamiento: Boolean = false,
    val saneamientoObligatorio: Boolean = false,
    val saneamientoAlertasJson: String? = null,
    val saneamientoCamposJson: String? = null,
    val calidadScore: Int? = null,
    @ColumnInfo(name = "objetivo_al_dia", defaultValue = "0.0")
    val objetivoAlDia: Double = 0.0,
    @ColumnInfo(name = "venta_acumulada", defaultValue = "0.0")
    val ventaAcumulada: Double = 0.0
)

fun PlanRuteoEntity.getSaneamientoAlertas(): List<String> {
    if (saneamientoAlertasJson.isNullOrBlank()) return emptyList()
    return try {
        val type = object : TypeToken<List<String>>() {}.type
        Gson().fromJson(saneamientoAlertasJson, type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }
}
