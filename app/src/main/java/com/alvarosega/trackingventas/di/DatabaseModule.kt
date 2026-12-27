package com.alvarosega.trackingventas.di

import android.content.Context
import androidx.room.Room
import com.alvarosega.trackingventas.data.local.AppDatabase
import com.alvarosega.trackingventas.data.local.MIGRATION_10_11
import com.alvarosega.trackingventas.data.local.MIGRATION_11_12
import com.alvarosega.trackingventas.data.local.MIGRATION_12_13
import com.alvarosega.trackingventas.data.local.MIGRATION_13_14
import com.alvarosega.trackingventas.data.local.MIGRATION_14_15
import com.alvarosega.trackingventas.data.local.MIGRATION_15_16
import com.alvarosega.trackingventas.data.local.MIGRATION_16_17
import com.alvarosega.trackingventas.data.local.MIGRATION_2_3
import com.alvarosega.trackingventas.data.local.MIGRATION_2_4
import com.alvarosega.trackingventas.data.local.MIGRATION_3_4
import com.alvarosega.trackingventas.data.local.MIGRATION_4_5
import com.alvarosega.trackingventas.data.local.MIGRATION_5_6
import com.alvarosega.trackingventas.data.local.MIGRATION_6_7
import com.alvarosega.trackingventas.data.local.MIGRATION_7_8
import com.alvarosega.trackingventas.data.local.MIGRATION_8_9
import com.alvarosega.trackingventas.data.local.MIGRATION_9_10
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
import com.alvarosega.trackingventas.sanitization.data.local.dao.ClientAuditDao
import com.alvarosega.trackingventas.sanitization.data.local.dao.ReferenceClientDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "tracking_ventas_db"
        )
            .addMigrations(
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_2_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17
            )
            .fallbackToDestructiveMigration()
            .enableMultiInstanceInvalidation()
            .build()
    }

    @Provides
    fun provideInventarioClienteDao(database: AppDatabase): InventarioClienteDao = database.inventarioClienteDao()

    @Provides
    fun providePedidoRechazadoDao(database: AppDatabase): PedidoRechazadoDao = database.pedidoRechazadoDao()

    @Provides
    fun provideSaneamientoDao(database: AppDatabase): SaneamientoDao = database.saneamientoDao()

    @Provides
    fun providePlanRuteoDao(database: AppDatabase): PlanRuteoDao = database.planRuteoDao()

    @Provides
    fun provideVisitaDao(database: AppDatabase): VisitaDao = database.visitaDao()

    @Provides
    fun provideReferenceClientDao(database: AppDatabase): ReferenceClientDao = database.referenceClientDao()

    @Provides
    fun provideClientAuditDao(database: AppDatabase): ClientAuditDao = database.clientAuditDao()

    @Provides
    fun provideSyncOutboxDao(database: AppDatabase): SyncOutboxDao = database.syncOutboxDao()

    @Provides
    fun provideProductoPrecioDao(database: AppDatabase): ProductoPrecioDao = database.productoPrecioDao()

    @Provides
    fun provideEdicionClienteDao(database: AppDatabase): EdicionClienteDao = database.edicionClienteDao()

    @Provides
    fun providePreventaPendienteDao(database: AppDatabase): PreventaPendienteDao = database.preventaPendienteDao()

    @Provides
    fun provideInnovacionDao(database: AppDatabase): InnovacionDao = database.innovacionDao()
}
