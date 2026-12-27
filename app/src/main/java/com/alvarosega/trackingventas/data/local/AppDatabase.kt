package com.alvarosega.trackingventas.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.alvarosega.trackingventas.data.local.dao.EdicionClienteDao
import com.alvarosega.trackingventas.data.local.dao.InnovacionDao
import com.alvarosega.trackingventas.data.local.dao.InventarioClienteDao
import com.alvarosega.trackingventas.data.local.dao.PedidoRechazadoDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.PreventaPendienteDao
import com.alvarosega.trackingventas.data.local.dao.ProductoPrecioDao
import com.alvarosega.trackingventas.data.local.dao.SaneamientoDao
import com.alvarosega.trackingventas.data.local.dao.SyncOutboxDao
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.data.local.entity.EdicionClienteEntity
import com.alvarosega.trackingventas.data.local.entity.InnovacionEntity
import com.alvarosega.trackingventas.data.local.entity.InventarioClienteEntity
import com.alvarosega.trackingventas.data.local.entity.PedidoRechazadoEntity
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.PreventaPendienteEntity
import com.alvarosega.trackingventas.data.local.entity.ProductoPrecioEntity
import com.alvarosega.trackingventas.data.local.entity.SaneamientoBaseEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaEntity
import com.alvarosega.trackingventas.sanitization.data.local.dao.ClientAuditDao
import com.alvarosega.trackingventas.sanitization.data.local.dao.ReferenceClientDao
import com.alvarosega.trackingventas.sanitization.data.local.entity.ClientAuditEntity
import com.alvarosega.trackingventas.sanitization.data.local.entity.ReferenceClientEntity

@Database(
    entities = [
        PlanRuteoEntity::class,
        VisitaEntity::class,
        ReferenceClientEntity::class,
        ClientAuditEntity::class,
        SaneamientoBaseEntity::class,
        PedidoRechazadoEntity::class,
        InventarioClienteEntity::class,
        SyncOutboxEntity::class,
        ProductoPrecioEntity::class,
        EdicionClienteEntity::class,
        PreventaPendienteEntity::class,
        InnovacionEntity::class
    ],
    version = 17,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun planRuteoDao(): PlanRuteoDao
    abstract fun visitaDao(): VisitaDao
    abstract fun referenceClientDao(): ReferenceClientDao
    abstract fun clientAuditDao(): ClientAuditDao
    abstract fun saneamientoDao(): SaneamientoDao
    abstract fun pedidoRechazadoDao(): PedidoRechazadoDao
    abstract fun inventarioClienteDao(): InventarioClienteDao
    abstract fun syncOutboxDao(): SyncOutboxDao
    abstract fun productoPrecioDao(): ProductoPrecioDao
    abstract fun edicionClienteDao(): EdicionClienteDao
    abstract fun preventaPendienteDao(): PreventaPendienteDao
    abstract fun innovacionDao(): InnovacionDao
}
