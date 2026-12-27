package com.alvarosega.trackingventas

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.alvarosega.trackingventas.worker.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import org.osmdroid.config.Configuration as OsmConfig

@HiltAndroidApp
class TrackingApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()

        // Limpia en el arranque cualquier trabajo heredado de tracking GPS en WorkManager
        SyncScheduler.cancelLegacyTrackingWork(this)

        // Inicialización nativa de OSMDroid con caché de tiles ampliado en disco y memoria
        // para que al reingresar al mapa las calles carguen al instante sin re-descargar mosaicos
        val osmConfig = OsmConfig.getInstance()
        osmConfig.load(this, getSharedPreferences("${packageName}_osm", MODE_PRIVATE))
        osmConfig.userAgentValue = packageName
        osmConfig.tileFileSystemCacheMaxBytes = 100L * 1024 * 1024 // 100 MB en disco
        osmConfig.tileFileSystemCacheTrimBytes = 80L * 1024 * 1024
        osmConfig.expirationExtendedDuration = 1000L * 60 * 60 * 24 * 14 // 14 días extra en caché local
        osmConfig.cacheMapTileCount = 24
        osmConfig.cacheMapTileOvershoot = 24
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory) // <-- ESTO RESUELVE LA INSTANCIACIÓN DE HILT
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
