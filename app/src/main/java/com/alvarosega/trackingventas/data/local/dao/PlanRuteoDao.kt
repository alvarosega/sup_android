package com.alvarosega.trackingventas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanRuteoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIfNotExists(planes: List<PlanRuteoEntity>)

    @Query("SELECT * FROM plan_ruteo_local")
    fun getPendingClientsByDay(): Flow<List<PlanRuteoEntity>>

    @Query("SELECT * FROM plan_ruteo_local")
    suspend fun getAllClientsDirect(): List<PlanRuteoEntity>

    @Query("SELECT * FROM plan_ruteo_local WHERE clientId = :clientId LIMIT 1")
    suspend fun getClientById(clientId: Long): PlanRuteoEntity?

    @Query("SELECT clientId FROM plan_ruteo_local WHERE isVisited = 1")
    suspend fun getVisitedClientIds(): List<Long>

    @Query("UPDATE plan_ruteo_local SET isVisited = 1 WHERE clientId = :clientId")
    suspend fun markClientVisited(clientId: Long)

    @Query("UPDATE plan_ruteo_local SET objetivo_al_dia = :objetivoAlDia, venta_acumulada = :ventaAcumulada WHERE clientId = :clientId")
    suspend fun updateClienteAvance(clientId: Long, objetivoAlDia: Double, ventaAcumulada: Double)

    @Query("DELETE FROM plan_ruteo_local")
    suspend fun clearPlanRuteo()

    @Transaction
    suspend fun refreshPreservingVisited(
        remotePlanes: List<PlanRuteoEntity>,
        unsyncedVisitedClientIds: Set<Long> = emptySet()
    ) {
        val existingById = getAllClientsDirect().associateBy { it.clientId }
        val merged = remotePlanes.map { pin ->
            val existing = existingById[pin.clientId]
            val visited = (existing?.isVisited == true) ||
                unsyncedVisitedClientIds.contains(pin.clientId)
            if (existing != null && existing.clientName.isNotBlank()) {
                existing.copy(
                    day = pin.day.ifBlank { existing.day },
                    latitude = pin.latitude,
                    longitude = pin.longitude,
                    status = pin.status,
                    isVisited = visited
                )
            } else {
                pin.copy(isVisited = visited)
            }
        }
        clearPlanRuteo()
        insertIfNotExists(merged)
    }
}