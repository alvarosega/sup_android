package com.alvarosega.trackingventas.worker

import com.alvarosega.trackingventas.di.NetworkModule
import com.alvarosega.trackingventas.innovaciones.data.local.InnovacionModelCacheManager
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verificación unitaria de las 5 reglas críticas de arquitectura Offline-First,
 * cola anti-saturación (`SyncOutboxWorker`), consumo mínimo de datos y `.glb` solo WiFi.
 */
class OfflineOutboxArchitectureTest {

    @Test
    fun `SyncUploadCoordinator mantiene limites anti-saturacion estrictos`() {
        assertEquals(15, SyncUploadCoordinator.MAX_ITEMS_PER_BATCH)
        assertEquals(10L, SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS)
        assertTrue(SyncUploadCoordinator.RETRY_BACKOFF_SECONDS >= 30L)
        assertEquals(1_000L, SyncUploadCoordinator.MIN_INITIAL_JITTER_MS)
        assertEquals(5_000L, SyncUploadCoordinator.MAX_INITIAL_JITTER_MS)
        assertEquals(1_500L, SyncUploadCoordinator.MIN_INTER_UPLOAD_PAUSE_MS)
        assertEquals(2_000L, SyncUploadCoordinator.MAX_INTER_UPLOAD_PAUSE_MS)
    }

    @Test
    fun `classifyHttpCode cumple la regla sagrada de NO borrado ante errores`() {
        // 200, 201 y 409 (duplicado idempotente) -> SYNCED
        assertEquals(OutboxHttpDecision.SYNCED, SyncUploadCoordinator.classifyHttpCode(200))
        assertEquals(OutboxHttpDecision.SYNCED, SyncUploadCoordinator.classifyHttpCode(201))
        assertEquals(OutboxHttpDecision.SYNCED, SyncUploadCoordinator.classifyHttpCode(409))

        // 429, 408 y 5xx -> TRANSIENT_RETRY (JAMÁS borrar, mantener PENDING + backoff >= 30s)
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(429))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(408))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(500))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(502))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(503))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(504))

        // 401 -> PAUSE_FOR_AUTH (NO borrar outbox, pausar hasta re-login)
        assertEquals(OutboxHttpDecision.PAUSE_FOR_AUTH, SyncUploadCoordinator.classifyHttpCode(401))

        // 422 -> FAILED_VALIDATION (NO borrar silenciosamente; mostrar al usuario)
        assertEquals(OutboxHttpDecision.FAILED_VALIDATION, SyncUploadCoordinator.classifyHttpCode(422))
    }

    @Test
    fun `parseServerErrorMessage extrae detalles de validacion Laravel 422`() {
        val laravel422 = """
            {
              "message": "The given data was invalid.",
              "errors": {
                "cliente_id": ["El cliente seleccionado no existe."],
                "foto": ["La fotografía es obligatoria."]
              }
            }
        """.trimIndent()

        val parsed = SyncOutboxWorker.parseServerErrorMessage(laravel422, 422)
        assertTrue(parsed.contains("El cliente seleccionado no existe."))
        assertTrue(parsed.contains("La fotografía es obligatoria."))

        val messageOnly = """{"message": "Jornada fuera de horario permitido."}"""
        assertEquals(
            "Jornada fuera de horario permitido.",
            SyncOutboxWorker.parseServerErrorMessage(messageOnly, 422)
        )
    }

    @Test
    fun `SyncScheduler centraliza cola unica y prefetch 3D en WiFi`() {
        assertEquals("SyncOutboxWorker", SyncScheduler.OUTBOX_UNIQUE_WORK_NAME)
        assertEquals("Wifi3dPrefetchWorker", SyncScheduler.WIFI_3D_PREFETCH_WORK_NAME)
    }

    @Test
    fun `NetworkModule y almacenamiento offline cumplen reglas de ahorro de datos`() {
        assertEquals(10L * 1024 * 1024, NetworkModule.HTTP_CACHE_SIZE_BYTES)
        assertEquals("http_cache", NetworkModule.HTTP_CACHE_DIR_NAME)
        assertEquals("pending_uploads", ExifMetadataHelper.PENDING_UPLOADS_DIR_NAME)
        assertEquals(
            "El modelo 3D se descargará cuando estés conectado a WiFi",
            InnovacionModelCacheManager.WIFI_REQUIRED_MESSAGE
        )
        val wifiEx = InnovacionModelCacheManager.WifiRequiredException()
        assertEquals(InnovacionModelCacheManager.WIFI_REQUIRED_MESSAGE, wifiEx.message)
    }
}
