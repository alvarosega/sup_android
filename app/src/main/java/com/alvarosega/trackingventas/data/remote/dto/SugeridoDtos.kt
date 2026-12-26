package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

data class SugeridoResponseDto(
    @SerializedName(value = "status", alternate = ["success"]) val status: String? = "success",
    @SerializedName("cliente") val cliente: String? = null,
    @SerializedName(value = "cliente_id", alternate = ["id"]) val clienteId: Long = 0L,
    @SerializedName("ruta") val ruta: String? = null,
    @SerializedName("dia_visita") val diaVisita: String? = null,
    @SerializedName("total_sugerido") val totalSugerido: Double? = 0.0,
    @SerializedName("total_skus_sugeridos") val totalSkusSugeridos: Int? = 0,
    @SerializedName("total_skus") val totalSkus: Int? = null,
    @SerializedName("objetivo_al_dia") val objetivoAlDia: Double = 0.0,
    @SerializedName("venta_acumulada") val ventaAcumulada: Double = 0.0,
    @SerializedName(value = "sugeridos", alternate = ["items", "data"]) val sugeridos: List<ProductoSugeridoDto> = emptyList()
)

data class ProductoSugeridoDto(
    @SerializedName("producto") val producto: String = "",
    @SerializedName("cant_sugerida") val cantSugerida: Int = 0,
    @SerializedName("estado") val estado: String = "",
    @SerializedName("pct_avance") val pctAvance: Double = 0.0,
    @SerializedName("precio_lista") val precioLista: Double? = null,
    @SerializedName("precio_marcaje") val precioMarcaje: Double? = null,
    @SerializedName("historico_mensual") val historicoMensual: List<HistoricoMensualProductoDto> = emptyList(),
    @SerializedName("historico_compras") val historicoCompras: List<HistoricoCompraProductoDto> = emptyList()
)

data class HistoricoMensualProductoDto(
    @SerializedName("mes") val mes: String = "",
    @SerializedName("etiqueta") val etiqueta: String = "",
    @SerializedName("es_mes_actual") val esMesActual: Boolean = false,
    @SerializedName("cantidad") val cantidad: Int = 0,
    @SerializedName("monto_bs") val montoBs: Double = 0.0
)

data class HistoricoCompraProductoDto(
    @SerializedName("fecha") val fecha: String = "",
    @SerializedName("cantidad") val cantidad: Int = 0,
    @SerializedName("monto_bs") val montoBs: Double = 0.0,
    @SerializedName("es_mes_actual") val esMesActual: Boolean = false
)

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
