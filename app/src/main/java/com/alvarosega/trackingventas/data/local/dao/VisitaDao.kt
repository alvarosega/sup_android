package com.alvarosega.trackingventas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.alvarosega.trackingventas.data.local.entity.VisitaEntity
import com.alvarosega.trackingventas.data.remote.dto.VisitaHoyLocalProjection
import kotlinx.coroutines.flow.Flow

@Dao
interface VisitaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVisita(visita: VisitaEntity): Long

    @Query("SELECT * FROM visitas WHERE isSynced = 0")
    suspend fun getPendingSyncVisitas(): List<VisitaEntity>

    @Query("SELECT * FROM visitas WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VisitaEntity?

    @Query("UPDATE visitas SET isSynced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Long)

    @Query("UPDATE visitas SET photoPath = :photoPath WHERE id = :id")
    suspend fun updatePhotoPath(id: Long, photoPath: String)

    @Query("SELECT DISTINCT clientId FROM visitas WHERE clientId IS NOT NULL")
    suspend fun getAllVisitedClientIds(): List<Long>

    @Query("SELECT DISTINCT clientId FROM visitas WHERE clientId IS NOT NULL AND isSynced = 0")
    suspend fun getUnsyncedVisitedClientIds(): List<Long>

    @Query(
        "SELECT clientId, status FROM visitas " +
            "WHERE clientId IS NOT NULL " +
            "AND visitedAt LIKE :datePrefix || '%' " +
            "AND (:route = '' OR route = :route)"
    )
    fun observeTodayVisitas(datePrefix: String, route: String = ""): Flow<List<VisitaHoyLocalProjection>>
}