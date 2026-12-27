package com.alvarosega.trackingventas

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.alvarosega.trackingventas.worker.SyncScheduler
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import javax.inject.Inject
import org.osmdroid.config.Configuration as OsmConfig

@HiltAndroidApp
class TrackingApp : Application(), Configuration.Provider, ImageLoaderFactory {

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

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "coil_image_cache"))
                    .maxSizeBytes(50L * 1024 * 1024) // 50 MB en disco para fotos de Innovaciones/catálogo
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory) // <-- ESTO RESUELVE LA INSTANCIACIÓN DE HILT
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()
}
