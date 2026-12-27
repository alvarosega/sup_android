package com.alvarosega.trackingventas.worker

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.random.Random

/**
 * Clasificación estricta de respuestas HTTP del Outbox para garantizar
 * CERO PÉRDIDA DE DATOS y CERO SATURACIÓN del servidor.
 */
enum class OutboxHttpDecision {
    /** HTTP 200, 201 o 409 (duplicado idempotente ya persistido): marcar SYNCED y limpiar. */
    SYNCED,
    /** HTTP 401 (token expirado/usuario inactivo): NO borrar outbox, pausar y pedir re-login. */
    PAUSE_FOR_AUTH,
    /** HTTP 429, 408, 5xx o timeout/red: JAMÁS borrar, mantener PENDING, retry_count++ y backoff exponencial >= 30s. */
    TRANSIENT_RETRY,
    /** HTTP 422 (validación): NO borrar silenciosamente; marcar FAILED_VALIDATION guardando el error del servidor. */
    FAILED_VALIDATION
}

/**
 * Coordina TODAS las subidas offline para que:
 * 1. Solo exista 1 subida HTTP a la vez en toda la app (Mutex global + único SyncOutboxWorker KEEP).
 * 2. Jitter inicial aleatorio de 1 a 5 segundos antes de iniciar el lote.
 * 3. Pausa estricta de 1.5 a 2.0 segundos entre cada subida exitosa.
 * 4. Lotes máximos de 15 registros por ejecución; si quedan más, reprograma tras 10 segundos.
 */
object SyncUploadCoordinator {

    const val MAX_ITEMS_PER_BATCH = 15
    const val MAX_PHOTO_ITEMS_PER_BATCH = 15
    const val MAX_JSON_ITEMS_PER_BATCH = 15
    const val NEXT_BATCH_DELAY_SECONDS = 10L
    const val RETRY_BACKOFF_SECONDS = 30L

    const val MIN_INITIAL_JITTER_MS = 1_000L
    const val MAX_INITIAL_JITTER_MS = 5_000L
    const val MIN_INTER_UPLOAD_PAUSE_MS = 1_500L
    const val MAX_INTER_UPLOAD_PAUSE_MS = 2_000L
    private const val MAX_RETRY_AFTER_WAIT_MS = 15_000L

    private val uploadMutex = Mutex()

    @Volatile
    private var lastUploadFinishedElapsedMs: Long = 0L

    /**
     * Jitter inicial aleatorio de 1 a 5 segundos al arrancar el worker, evitando que
     * decenas de vendedores que recuperan señal simultáneamente golpeen el servidor a la vez.
     */
    suspend fun applyBatchStartJitter() {
        delay(Random.nextLong(MIN_INITIAL_JITTER_MS, MAX_INITIAL_JITTER_MS + 1L))
    }

    /**
     * Pausa obligatoria de 1.5 a 2.0 segundos entre cada subida exitosa dentro del lote.
     */
    suspend fun applyInterUploadPause() {
        delay(Random.nextLong(MIN_INTER_UPLOAD_PAUSE_MS, MAX_INTER_UPLOAD_PAUSE_MS + 1L))
    }

    /**
     * Ejecuta una única subida HTTP estrictamente serializada (1 en 1) en toda la aplicación.
     */
    suspend fun <T> executePacedUpload(
        isMultipartPhoto: Boolean = true,
        block: suspend () -> T
    ): T = uploadMutex.withLock {
        val minGapMs = if (isMultipartPhoto) MIN_INTER_UPLOAD_PAUSE_MS else 500L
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
     * Decide el destino exacto de un registro en `sync_outbox` según el código HTTP.
     * Garantiza que NINGÚN error (429, 5xx, 408, 401, 422) borre jamás un registro pendiente.
     */
    fun classifyHttpCode(httpCode: Int): OutboxHttpDecision {
        return when {
            isSuccessOrDuplicate(httpCode) -> OutboxHttpDecision.SYNCED
            isUnauthorized(httpCode) -> OutboxHttpDecision.PAUSE_FOR_AUTH
            httpCode == 422 -> OutboxHttpDecision.FAILED_VALIDATION
            shouldPauseAndRetry(httpCode) -> OutboxHttpDecision.TRANSIENT_RETRY
            else -> OutboxHttpDecision.FAILED_VALIDATION
        }
    }

    /**
     * Regla estricta de cero pérdida de datos: borrar de la cola ÚNICAMENTE con HTTP 200 o 201
     * (el backend Laravel responde 200 en duplicados idempotentes y 201 en registros nuevos).
     */
    fun isSuccessOrDuplicate(httpCode: Int): Boolean {
        return httpCode == 200 || httpCode == 201
    }

    /**
     * 401 indica token revocado o usuario inactivo: NO borrar outbox, pausar hasta re-login.
     */
    fun isUnauthorized(httpCode: Int): Boolean {
        return httpCode == 401
    }

    /**
     * Errores transitorios o de saturación donde debemos mantener PENDING y reintentar con backoff >= 30s.
     */
    fun shouldPauseAndRetry(httpCode: Int): Boolean {
        return httpCode == 429 ||
            httpCode == 408 ||
            httpCode == 403 ||
            httpCode in 500..599
    }

    /**
     * Si el servidor devuelve Retry-After ante 429/503, esperar una pausa prudente antes
     * de ceder el control al backoff exponencial de WorkManager.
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
