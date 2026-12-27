package com.alvarosega.trackingventas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Caché persistente en Room de GET /api/productos/precios?solo_con_precio=1
 * para búsqueda 100% offline por nombre, categoría y código de barras.
 */
@Entity(
    tableName = "producto_precio_local",
    indices = [Index(value = ["codigo_barra"]), Index(value = ["categoria"])]
)
data class ProductoPrecioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "producto") val producto: String,
    @ColumnInfo(name = "categoria") val categoria: String,
    @ColumnInfo(name = "codigo_barra") val codigoBarra: String? = null,
    @ColumnInfo(name = "precio_lista") val precioLista: Double? = null,
    @ColumnInfo(name = "precio_marcaje") val precioMarcaje: Double? = null
)

/**
 * Caché persistente en Room de GET /api/ediciones/clientes (clientes con alertas o editados).
 */
@Entity(tableName = "edicion_cliente_local")
data class EdicionClienteEntity(
    @PrimaryKey @ColumnInfo(name = "cliente_id") val clienteId: Long,
    @ColumnInfo(name = "nombre") val nombre: String,
    @ColumnInfo(name = "ruta") val ruta: String? = null,
    @ColumnInfo(name = "dia_visita") val diaVisita: String? = null,
    @ColumnInfo(name = "latitude") val latitude: Double? = null,
    @ColumnInfo(name = "longitude") val longitude: Double? = null,
    @ColumnInfo(name = "estado_edicion") val estadoEdicion: String? = null,
    @ColumnInfo(name = "alertas_json") val alertasJson: String = "[]"
)

/**
 * Caché persistente en Room de GET /api/pedidos-rechazados/preventas-pendientes.
 */
@Entity(tableName = "preventa_pendiente_local")
data class PreventaPendienteEntity(
    @PrimaryKey @ColumnInfo(name = "nro_preventa") val nroPreventa: Long,
    @ColumnInfo(name = "cliente_id") val clienteId: String = "",
    @ColumnInfo(name = "payload_json") val payloadJson: String
)

/**
 * Caché persistente en Room del listado ligero de GET /api/innovaciones (múltiples fotos + precios).
 */
@Entity(tableName = "innovacion_local")
data class InnovacionEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "mes_actual") val mesActual: String? = null,
    @ColumnInfo(name = "destacado") val destacado: Boolean = false,
    @ColumnInfo(name = "orden") val orden: Int = 0,
    @ColumnInfo(name = "payload_json") val payloadJson: String
)
