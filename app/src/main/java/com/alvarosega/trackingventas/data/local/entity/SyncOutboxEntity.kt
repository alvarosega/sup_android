package com.alvarosega.trackingventas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncOutboxStatus {
    const val PENDING = "PENDING"
    const val FAILED_VALIDATION = "FAILED_VALIDATION"
    const val SYNCED = "SYNCED"
}

object SyncOutboxType {
    const val VISITA = "VISITA"
    const val ALTA = "ALTA"
    const val EDICION = "EDICION"
    const val PEDIDO_RECHAZADO = "PEDIDO_RECHAZADO"
    const val INVENTARIO = "INVENTARIO"
}

/**
 * Cola persistente (Outbox) en Room para sincronización offline 100% segura y secuencial.
 * Garantiza cero pérdida de datos ante falta de señal, 429, 5xx, 401 o 422.
 */
@Entity(
    tableName = "sync_outbox",
    indices = [
        Index(value = ["status", "created_at"]),
        Index(value = ["entity_type", "local_entity_id"])
    ]
)
data class SyncOutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "uuid") val uuid: String,
    @ColumnInfo(name = "entity_type") val entityType: String,
    @ColumnInfo(name = "local_entity_id") val localEntityId: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "status") val status: String = SyncOutboxStatus.PENDING,
    @ColumnInfo(name = "retry_count") val retryCount: Int = 0,
    @ColumnInfo(name = "last_http_code") val lastHttpCode: Int? = null,
    @ColumnInfo(name = "last_error_message") val lastErrorMessage: String? = null,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long = System.currentTimeMillis()
)
