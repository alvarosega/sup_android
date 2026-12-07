package com.alvarosega.trackingventas.di

import android.content.Context
import androidx.room.Room
import com.alvarosega.trackingventas.data.local.AppDatabase
import com.alvarosega.trackingventas.data.local.dao.DeviceEventDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.sanitization.data.local.dao.ClientAuditDao
import com.alvarosega.trackingventas.sanitization.data.local.dao.ReferenceClientDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.alvarosega.trackingventas.data.local.dao.SaneamientoDao
import com.alvarosega.trackingventas.data.local.dao.PedidoRechazadoDao
import com.alvarosega.trackingventas.data.local.dao.InventarioClienteDao
import com.alvarosega.trackingventas.data.local.MIGRATION_2_3
import com.alvarosega.trackingventas.data.local.MIGRATION_3_4
import com.alvarosega.trackingventas.data.local.MIGRATION_2_4
import com.alvarosega.trackingventas.data.local.MIGRATION_4_5
import com.alvarosega.trackingventas.data.local.MIGRATION_5_6
import com.alvarosega.trackingventas.data.local.MIGRATION_6_7
import com.alvarosega.trackingventas.data.local.MIGRATION_7_8
import com.alvarosega.trackingventas.data.local.MIGRATION_8_9
import com.alvarosega.trackingventas.data.local.MIGRATION_9_10
import com.alvarosega.trackingventas.data.local.MIGRATION_10_11
import com.alvarosega.trackingventas.data.local.MIGRATION_11_12
import com.alvarosega.trackingventas.data.local.MIGRATION_12_13
import com.alvarosega.trackingventas.data.local.MIGRATION_13_14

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
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_2_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
            .fallbackToDestructiveMigration()
            .enableMultiInstanceInvalidation()
            .build()
    }

    @Provides
    fun provideInventarioClienteDao(database: AppDatabase): InventarioClienteDao {
        return database.inventarioClienteDao()
    }

    @Provides
    fun providePedidoRechazadoDao(database: AppDatabase): PedidoRechazadoDao {
        return database.pedidoRechazadoDao()
    }

    @Provides
    fun provideSaneamientoDao(database: AppDatabase): SaneamientoDao {
        return database.saneamientoDao()
    }
    @Provides
    fun provideDeviceEventDao(database: AppDatabase): DeviceEventDao {
        return database.deviceEventDao()
    }

    @Provides
    fun providePlanRuteoDao(database: AppDatabase): PlanRuteoDao {
        return database.planRuteoDao()
    }

    @Provides
    fun provideVisitaDao(database: AppDatabase): VisitaDao {
        return database.visitaDao()
    }

    @Provides
    fun provideReferenceClientDao(database: AppDatabase): ReferenceClientDao {
        return database.referenceClientDao()
    }

    @Provides
    fun provideClientAuditDao(database: AppDatabase): ClientAuditDao {
        return database.clientAuditDao()
    }
}