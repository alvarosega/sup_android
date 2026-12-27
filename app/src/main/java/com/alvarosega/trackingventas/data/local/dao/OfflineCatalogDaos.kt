package com.alvarosega.trackingventas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.alvarosega.trackingventas.data.local.entity.EdicionClienteEntity
import com.alvarosega.trackingventas.data.local.entity.InnovacionEntity
import com.alvarosega.trackingventas.data.local.entity.PreventaPendienteEntity
import com.alvarosega.trackingventas.data.local.entity.ProductoPrecioEntity

@Dao
interface ProductoPrecioDao {
    @Query("SELECT * FROM producto_precio_local ORDER BY producto ASC")
    suspend fun getAll(): List<ProductoPrecioEntity>

    @Query("DELETE FROM producto_precio_local")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ProductoPrecioEntity>)

    @Transaction
    suspend fun replaceAll(items: List<ProductoPrecioEntity>) {
        clearAll()
        if (items.isNotEmpty()) insertAll(items)
    }
}

@Dao
interface EdicionClienteDao {
    @Query("SELECT * FROM edicion_cliente_local ORDER BY nombre ASC")
    suspend fun getAll(): List<EdicionClienteEntity>

    @Query("DELETE FROM edicion_cliente_local")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<EdicionClienteEntity>)

    @Transaction
    suspend fun replaceAll(items: List<EdicionClienteEntity>) {
        clearAll()
        if (items.isNotEmpty()) insertAll(items)
    }
}

@Dao
interface PreventaPendienteDao {
    @Query("SELECT * FROM preventa_pendiente_local ORDER BY nro_preventa DESC")
    suspend fun getAll(): List<PreventaPendienteEntity>

    @Query("DELETE FROM preventa_pendiente_local WHERE nro_preventa = :nroPreventa")
    suspend fun deleteByNroPreventa(nroPreventa: Long)

    @Query("DELETE FROM preventa_pendiente_local")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PreventaPendienteEntity>)

    @Transaction
    suspend fun replaceAll(items: List<PreventaPendienteEntity>) {
        clearAll()
        if (items.isNotEmpty()) insertAll(items)
    }
}

@Dao
interface InnovacionDao {
    @Query("SELECT * FROM innovacion_local ORDER BY destacado DESC, orden ASC, id ASC")
    suspend fun getAll(): List<InnovacionEntity>

    @Query("DELETE FROM innovacion_local")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<InnovacionEntity>)

    @Transaction
    suspend fun replaceAll(items: List<InnovacionEntity>) {
        clearAll()
        if (items.isNotEmpty()) insertAll(items)
    }
}
