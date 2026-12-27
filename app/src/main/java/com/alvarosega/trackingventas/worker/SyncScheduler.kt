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
 * Planificador centralizado para la cola única anti-saturación [SyncOutboxWorker].
 *
 * Garantiza:
 * - Un ÚNICO `OneTimeWorkRequest` con [ExistingWorkPolicy.KEEP] y `NetworkType.CONNECTED`,
 *   asegurando que nunca corran dos workers de subida en paralelo.
 * - `BackoffPolicy.EXPONENTIAL` con mínimo 30 segundos ante 429 / 5xx / timeout.
 */
object SyncScheduler {

    const val OUTBOX_UNIQUE_WORK_NAME = "SyncOutboxWorker"

    private val LEGACY_PARALLEL_WORKER_NAMES = listOf(
        "VisitaSyncWorker",
        "InventarioSyncWorker",
        "RechazoSyncWorker",
        "SaneamientoSyncWorker",
        "SanitizationSyncWorker",
        "Wifi3dPrefetchWorker"
    )

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /**
     * Encola el único worker secuencial [SyncOutboxWorker] con `ExistingWorkPolicy.KEEP`
     * para impedir cualquier ejecución paralela.
     */
    fun enqueueOutboxSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) {
        val builder = OneTimeWorkRequestBuilder<SyncOutboxWorker>()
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
            OUTBOX_UNIQUE_WORK_NAME,
            policy,
            builder.build()
        )
    }

    /**
     * Reprograma el siguiente lote (cuando quedan > 15 registros) tras 10 segundos.
     */
    fun enqueueNextOutboxBatch(
        context: Context,
        delaySeconds: Long = SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS
    ) {
        enqueueOutboxSync(
            context = context,
            delaySeconds = delaySeconds,
            policy = ExistingWorkPolicy.APPEND_OR_REPLACE
        )
    }

    // Compatibilidad con llamadores existentes: todos canalizan al único SyncOutboxWorker con KEEP.
    fun enqueueVisitaSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) = enqueueOutboxSync(context, delaySeconds, policy)

    fun enqueueInventarioSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) = enqueueOutboxSync(context, delaySeconds, policy)

    fun enqueueRechazoSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) = enqueueOutboxSync(context, delaySeconds, policy)

    fun enqueueSaneamientoSync(
        context: Context,
        delaySeconds: Long = 0L,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.KEEP
    ) = enqueueOutboxSync(context, delaySeconds, policy)

    /**
     * Reactiva la cola única `sync_outbox` con `ExistingWorkPolicy.KEEP` (nunca en paralelo).
     */
    fun enqueueAllPendingSyncs(context: Context) {
        enqueueOutboxSync(context, delaySeconds = 0L, policy = ExistingWorkPolicy.KEEP)
    }

    /**
     * Cancela al arranque cualquier trabajo previo de WorkManager del módulo retirado de
     * tracking GPS, prefetch 3D retirado y los antiguos 4 workers paralelos.
     */
    fun cancelLegacyTrackingWork(context: Context) {
        try {
            val wm = WorkManager.getInstance(context)
            (LEGACY_TRACKING_WORK_NAMES + LEGACY_PARALLEL_WORKER_NAMES).forEach { name ->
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
