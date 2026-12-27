package com.alvarosega.trackingventas.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.innovaciones.data.local.InnovacionModelCacheManager
import com.alvarosega.trackingventas.innovaciones.data.repository.InnovacionesRepository
import com.alvarosega.trackingventas.util.WifiNetworkChecker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Descarga en segundo plano los modelos 3D `.glb` de Innovaciones EXCLUSIVAMENTE en WiFi
 * (`NetworkType.UNMETERED` + verificación explícita `TRANSPORT_WIFI`).
 */
@HiltWorker
class Wifi3dPrefetchWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val innovacionesRepository: InnovacionesRepository,
    private val modelCacheManager: InnovacionModelCacheManager
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "WIFI_3D_PREFETCH"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!WifiNetworkChecker.isConnectedToWifi(appContext)) {
            Log.d(TAG, "Sin conexión WiFi (TRANSPORT_WIFI): cancelando descarga 3D para proteger datos móviles.")
            return@withContext Result.retry()
        }

        val items = innovacionesRepository.getCachedSnapshot()?.data
            ?: innovacionesRepository.fetchInnovaciones().getOrNull()?.data
            ?: return@withContext Result.success()

        val uncached3d = items.filter { it.hasValid3dModel && !modelCacheManager.isModelCached(it) }
        if (uncached3d.isEmpty()) {
            return@withContext Result.success()
        }

        Log.d(TAG, "Descargando ${uncached3d.size} modelo(s) 3D secuencialmente con WiFi...")
        for (item in uncached3d) {
            if (!WifiNetworkChecker.isConnectedToWifi(appContext)) {
                Log.w(TAG, "Se perdió WiFi durante descarga 3D; deteniendo inmediatamente.")
                return@withContext Result.retry()
            }
            modelCacheManager.getOrDownloadModel(item) { _ -> }
        }
        Result.success()
    }
}
