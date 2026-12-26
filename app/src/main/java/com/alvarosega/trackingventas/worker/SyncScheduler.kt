package com.alvarosega.trackingventas.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Planificador centralizado para todos los workers de sincronización offline.
 * Aplica siempre restricciones de red y BackoffPolicy.EXPONENTIAL (30s) para proteger el servidor.
 */
object SyncScheduler {

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun enqueueVisitaSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
        val builder = OneTimeWorkRequestBuilder<VisitaSyncWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                SyncUploadCoordinator.RETRY_BACKOFF_SECONDS,
                TimeUnit.SECONDS
            )
        if (delaySeconds > 0L) {
            builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
            "VisitaSyncWorker",
            policy,
            builder.build()
        )
    }

    fun enqueueInventarioSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
        val builder = OneTimeWorkRequestBuilder<InventarioSyncWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                SyncUploadCoordinator.RETRY_BACKOFF_SECONDS,
                TimeUnit.SECONDS
            )
        if (delaySeconds > 0L) {
            builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
            "InventarioSyncWorker",
            policy,
            builder.build()
        )
    }

    fun enqueueRechazoSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
        val builder = OneTimeWorkRequestBuilder<RechazoSyncWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                SyncUploadCoordinator.RETRY_BACKOFF_SECONDS,
                TimeUnit.SECONDS
            )
        if (delaySeconds > 0L) {
            builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
            "RechazoSyncWorker",
            policy,
            builder.build()
        )
    }

    fun enqueueSaneamientoSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
        val builder = OneTimeWorkRequestBuilder<SaneamientoSyncWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                SyncUploadCoordinator.RETRY_BACKOFF_SECONDS,
                TimeUnit.SECONDS
            )
        if (delaySeconds > 0L) {
            builder.setInitialDelay(delaySeconds, TimeUnit.SECONDS)
        }
        WorkManager.getInstance(context).enqueueUniqueWork(
            "SaneamientoSyncWorker",
            policy,
            builder.build()
        )
    }

    /**
     * Reactiva de forma escalonada (0s, 2s, 4s, 6s) todos los workers pendientes cuando el usuario
     * pulsa Sincronizar o vuelve a la pantalla principal con conexión.
     */
    fun enqueueAllPendingSyncs(context: Context) {
        enqueueVisitaSync(context, delaySeconds = 0L, policy = ExistingWorkPolicy.KEEP)
        enqueueInventarioSync(context, delaySeconds = 2L, policy = ExistingWorkPolicy.KEEP)
        enqueueRechazoSync(context, delaySeconds = 4L, policy = ExistingWorkPolicy.KEEP)
        enqueueSaneamientoSync(context, delaySeconds = 6L, policy = ExistingWorkPolicy.KEEP)
    }

    /**
     * Cancela al arranque cualquier trabajo previo de WorkManager del módulo retirado de
     * tracking GPS que haya podido quedar encolado en dispositivos ya instalados.
     */
    fun cancelLegacyTrackingWork(context: Context) {
        try {
            val wm = WorkManager.getInstance(context)
            LEGACY_TRACKING_WORK_NAMES.forEach { name ->
                wm.cancelUniqueWork(name)
            }
            LEGACY_TRACKING_WORK_TAGS.forEach { tag ->
                wm.cancelAllWorkByTag(tag)
            }
        } catch (_: Exception) {
        }
    }

    private val LEGACY_TRACKING_WORK_NAMES = listOf(
        "TrackingPeriodicSync",
        "TrackingForegroundSync",
        "TrackingSyncWorker",
        "LocationSyncWorker",
        "DeviceEventSyncWorker"
    )

    private val LEGACY_TRACKING_WORK_TAGS = listOf(
        "tracking_sync",
        "location_tracking"
    )
}
