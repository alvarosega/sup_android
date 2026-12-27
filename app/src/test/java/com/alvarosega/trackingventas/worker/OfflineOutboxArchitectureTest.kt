package com.alvarosega.trackingventas.worker

import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.di.NetworkModule
import com.alvarosega.trackingventas.innovaciones.data.remote.InnovacionesApiService
import com.alvarosega.trackingventas.sugerido.data.remote.SugeridoApiService
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

/**
 * Verificación unitaria de la arquitectura Offline-First,
 * cola anti-saturación (`SyncOutboxWorker`), consumo mínimo de datos y contratos Retrofit finales.
 */
class OfflineOutboxArchitectureTest {

    @Test
    fun `SyncUploadCoordinator mantiene limites anti-saturacion estrictos`() {
        assertEquals(15, SyncUploadCoordinator.MAX_ITEMS_PER_BATCH)
        assertEquals(10L, SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS)
        assertEquals(30L, SyncUploadCoordinator.RETRY_BACKOFF_SECONDS)
        assertEquals(1_000L, SyncUploadCoordinator.MIN_INITIAL_JITTER_MS)
        assertEquals(5_000L, SyncUploadCoordinator.MAX_INITIAL_JITTER_MS)
        assertEquals(1_500L, SyncUploadCoordinator.MIN_INTER_UPLOAD_PAUSE_MS)
        assertEquals(2_000L, SyncUploadCoordinator.MAX_INTER_UPLOAD_PAUSE_MS)
    }

    @Test
    fun `classifyHttpCode cumple la regla sagrada de borrar UNICAMENTE en 200 o 201`() {
        // ÚNICAMENTE HTTP 200 y 201 -> SYNCED (permite borrar de sync_outbox y fotos temporales)
        assertEquals(OutboxHttpDecision.SYNCED, SyncUploadCoordinator.classifyHttpCode(200))
        assertEquals(OutboxHttpDecision.SYNCED, SyncUploadCoordinator.classifyHttpCode(201))

        // Otros códigos NO deben borrar silenciosamente
        assertFalse(SyncUploadCoordinator.isSuccessOrDuplicate(204))
        assertFalse(SyncUploadCoordinator.isSuccessOrDuplicate(409))

        // 429, 408 y 5xx -> TRANSIENT_RETRY (JAMÁS borrar, mantener PENDING + backoff >= 30s)
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(429))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(408))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(500))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(502))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(503))
        assertEquals(OutboxHttpDecision.TRANSIENT_RETRY, SyncUploadCoordinator.classifyHttpCode(504))

        // 401 -> PAUSE_FOR_AUTH (NO borrar outbox, pausar hasta re-login)
        assertEquals(OutboxHttpDecision.PAUSE_FOR_AUTH, SyncUploadCoordinator.classifyHttpCode(401))

        // 422 -> FAILED_VALIDATION (NO borrar silenciosamente; mostrar mensaje al usuario)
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
    fun `SyncScheduler centraliza cola unica y OkHttp mantiene cache 10MB`() {
        assertEquals("SyncOutboxWorker", SyncScheduler.OUTBOX_UNIQUE_WORK_NAME)
        assertEquals(10L * 1024 * 1024, NetworkModule.HTTP_CACHE_SIZE_BYTES)
        assertEquals("http_cache", NetworkModule.HTTP_CACHE_DIR_NAME)
        assertEquals("pending_uploads", ExifMetadataHelper.PENDING_UPLOADS_DIR_NAME)
        assertEquals(75, ExifMetadataHelper.JPEG_UPLOAD_QUALITY)
    }

    @Test
    fun `ningun servicio Retrofit expone endpoints retirados y todos incluyen Accept application json`() {
        val retiredPatterns = listOf(
            "tracking/sync",
            "workday/start",
            "workday/stop",
            "supervisor/workdays",
            "api/oportunidades",
            "api/saneamiento",
            "api/sanitization",
            "api/clientes/",
            "/rechazos",
            "pedido-rechazado",
            "pedidos_rechazados"
        )

        val apiInterfaces = listOf(
            AuthApiService::class.java,
            VisitaApiService::class.java,
            SugeridoApiService::class.java,
            InnovacionesApiService::class.java
        )

        apiInterfaces.forEach { iface ->
            iface.declaredMethods.forEach { method ->
                val getPath = method.getAnnotation(GET::class.java)?.value
                val postPath = method.getAnnotation(POST::class.java)?.value
                val endpoint = getPath ?: postPath ?: return@forEach

                retiredPatterns.forEach { forbidden ->
                    assertFalse(
                        "Endpoint retirado detectado en ${iface.simpleName}.${method.name}: $endpoint",
                        endpoint.contains(forbidden, ignoreCase = true)
                    )
                }

                val headers = method.getAnnotation(Headers::class.java)?.value?.toList().orEmpty()
                assertTrue(
                    "Falta @Headers(\"Accept: application/json\") en ${iface.simpleName}.${method.name}",
                    headers.any { it.equals("Accept: application/json", ignoreCase = true) }
                )
            }
        }
    }
}
