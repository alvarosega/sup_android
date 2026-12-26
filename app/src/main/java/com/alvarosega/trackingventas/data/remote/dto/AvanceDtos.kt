package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ClienteAvanceResponseDto(
    @SerializedName(value = "status", alternate = ["success"]) val status: String? = "success",
    @SerializedName(value = "cliente_id", alternate = ["id"]) val clienteId: Long = 0L,
    @SerializedName("cliente") val cliente: String? = null,
    @SerializedName("dia_visita") val diaVisita: String? = null,
    @SerializedName("objetivo_al_dia") val objetivoAlDia: Double = 0.0,
    @SerializedName("venta_acumulada") val ventaAcumulada: Double = 0.0
)

data class RutaAvanceResponseDto(
    @SerializedName(value = "status", alternate = ["success"]) val status: String? = "success",
    @SerializedName("ruta") val ruta: String = "",
    @SerializedName("fecha_corte") val fechaCorte: String = "",
    @SerializedName("objetivo_mensual") val objetivoMensual: Double = 0.0,
    @SerializedName("objetivo_al_dia") val objetivoAlDia: Double = 0.0,
    @SerializedName("venta_acumulada") val ventaAcumulada: Double = 0.0,
    @SerializedName("pct_avance") val pctAvance: Double = 0.0
)
