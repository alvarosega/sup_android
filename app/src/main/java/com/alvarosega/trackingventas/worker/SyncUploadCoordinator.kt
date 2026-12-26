package com.alvarosega.trackingventas.worker

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/**
 * Coordina TODAS las subidas offline (Visitas, Inventario, Rechazos, Saneamiento) para que:
 * 1. Solo exista 1 subida HTTP a la vez en toda la app (Mutex global), evitando ráfagas paralelas.
 * 2. Se respete una pausa controlada entre peticiones (1.5s entre fotos, 0.5s entre JSON) para no
 *    saturar el servidor cuando el vendedor recupera internet al final del día.
 * 3. Se procesen lotes acotados por ejecución, guardando progreso tras cada registro/foto.
 */
object SyncUploadCoordinator {

    const val MAX_PHOTO_ITEMS_PER_BATCH = 8
    const val MAX_JSON_ITEMS_PER_BATCH = 15
    const val NEXT_BATCH_DELAY_SECONDS = 5L
    const val RETRY_BACKOFF_SECONDS = 30L

    private const val PHOTO_UPLOAD_GAP_MS = 1_500L
    private const val JSON_UPLOAD_GAP_MS = 450L
    private const val MIN_JITTER_MS = 400L
    private const val MAX_JITTER_MS = 1_800L
    private const val MAX_RETRY_AFTER_WAIT_MS = 15_000L

    private val uploadMutex = Mutex()

    @Volatile
    private var lastUploadFinishedElapsedMs: Long = 0L

    /**
     * Jitter aleatorio al arrancar un lote para evitar que decenas de vendedores
     * que recuperan señal al mismo tiempo golpeen el servidor en el mismo milisegundo.
     */
    suspend fun applyBatchStartJitter() {
        delay(Random.nextLong(MIN_JITTER_MS, MAX_JITTER_MS))
    }

    /**
     * Ejecuta una única subida HTTP serializada con pausa mínima garantizada respecto
     * a la última subida realizada por cualquier worker de la aplicación.
     */
    suspend fun <T> executePacedUpload(
        isMultipartPhoto: Boolean,
        block: suspend () -> T
    ): T = uploadMutex.withLock {
        val minGapMs = if (isMultipartPhoto) PHOTO_UPLOAD_GAP_MS else JSON_UPLOAD_GAP_MS
        val lastEnd = lastUploadFinishedElapsedMs
        if (lastEnd > 0L) {
            val elapsed = SystemClock.elapsedRealtime() - lastEnd
            val remaining = minGapMs - elapsed
            if (remaining > 0L) {
                delay(remaining)
            }
        }
        return try {
            block()
        } finally {
            lastUploadFinishedElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    /**
     * 2xx o 409 (UUID duplicado ya persistido en backend) cuentan como sincronizado.
     */
    fun isSuccessOrDuplicate(httpCode: Int): Boolean {
        return httpCode in 200..299 || httpCode == 409
    }

    /**
     * 401 indica token revocado o usuario inactivo: detener el worker sin reintentar en bucle.
     */
    fun isUnauthorized(httpCode: Int): Boolean {
        return httpCode == 401
    }

    /**
     * Errores transitorios o de saturación donde debemos frenar el lote y reintentar con backoff.
     */
    fun shouldPauseAndRetry(httpCode: Int): Boolean {
        return httpCode == 429 ||
            httpCode == 408 ||
            httpCode == 403 ||
            httpCode in 500..599
    }

    /**
     * Si el servidor devuelve Retry-After (en segundos) ante un 429/503, esperar una pausa
     * prudente antes de ceder el control al backoff exponencial de WorkManager.
     */
    suspend fun coolDownOnServerPressure(httpCode: Int, retryAfterHeader: String?) {
        val headerSeconds = retryAfterHeader?.trim()?.toLongOrNull()
        val waitMs = when {
            headerSeconds != null && headerSeconds > 0L ->
                (headerSeconds * 1000L).coerceAtMost(MAX_RETRY_AFTER_WAIT_MS)
            httpCode == 429 -> 5_000L
            httpCode in 500..599 -> 3_000L
            else -> 0L
        }
        if (waitMs > 0L) {
            delay(waitMs)
        }
    }
}
