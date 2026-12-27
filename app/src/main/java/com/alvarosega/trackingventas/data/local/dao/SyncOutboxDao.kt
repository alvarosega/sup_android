package com.alvarosega.trackingventas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncOutboxDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SyncOutboxEntity): Long

    /**
     * Obtiene un lote acotado de registros pendientes en estricto orden cronológico ASC.
     */
    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE status = '${SyncOutboxStatus.PENDING}'
        ORDER BY created_at ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getPendingBatchOrdered(limit: Int): List<SyncOutboxEntity>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE status = '${SyncOutboxStatus.PENDING}'")
    suspend fun countPending(): Int

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE status = '${SyncOutboxStatus.PENDING}'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_outbox WHERE status = '${SyncOutboxStatus.FAILED_VALIDATION}'")
    fun observeFailedValidationCount(): Flow<Int>

    @Query(
        """
        SELECT * FROM sync_outbox
        WHERE status IN ('${SyncOutboxStatus.PENDING}', '${SyncOutboxStatus.FAILED_VALIDATION}')
        ORDER BY
            CASE WHEN status = '${SyncOutboxStatus.FAILED_VALIDATION}' THEN 0 ELSE 1 END,
            created_at ASC,
            id ASC
        """
    )
    fun observeAllActive(): Flow<List<SyncOutboxEntity>>

    @Query(
        """
        SELECT COUNT(*) > 0 FROM sync_outbox
        WHERE entity_type = :entityType AND local_entity_id = :localEntityId
        """
    )
    suspend fun existsForLocalEntity(entityType: String, localEntityId: Long): Boolean

    @Query(
        """
        UPDATE sync_outbox
        SET status = '${SyncOutboxStatus.PENDING}',
            retry_count = retry_count + 1,
            last_http_code = :httpCode,
            last_error_message = :errorMessage,
            updated_at_ms = :updatedAtMs
        WHERE id = :id
        """
    )
    suspend fun markTransientRetry(
        id: Long,
        httpCode: Int?,
        errorMessage: String?,
        updatedAtMs: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE sync_outbox
        SET status = '${SyncOutboxStatus.PENDING}',
            last_http_code = 401,
            last_error_message = :errorMessage,
            updated_at_ms = :updatedAtMs
        WHERE id = :id
        """
    )
    suspend fun markPausedForAuth(
        id: Long,
        errorMessage: String,
        updatedAtMs: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE sync_outbox
        SET status = '${SyncOutboxStatus.FAILED_VALIDATION}',
            retry_count = retry_count + 1,
            last_http_code = :httpCode,
            last_error_message = :errorMessage,
            updated_at_ms = :updatedAtMs
        WHERE id = :id
        """
    )
    suspend fun markFailedValidation(
        id: Long,
        httpCode: Int,
        errorMessage: String,
        updatedAtMs: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE sync_outbox
        SET status = '${SyncOutboxStatus.PENDING}',
            last_error_message = NULL,
            updated_at_ms = :updatedAtMs
        WHERE id = :id
        """
    )
    suspend fun resetToPending(id: Long, updatedAtMs: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE sync_outbox
        SET status = '${SyncOutboxStatus.SYNCED}',
            updated_at_ms = :updatedAtMs
        WHERE id = :id
        """
    )
    suspend fun markAsSynced(id: Long, updatedAtMs: Long = System.currentTimeMillis())

    @Query("DELETE FROM sync_outbox WHERE id = :id")
    suspend fun deleteById(id: Long)
}
