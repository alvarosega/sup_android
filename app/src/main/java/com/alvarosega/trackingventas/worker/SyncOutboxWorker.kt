package com.alvarosega.trackingventas.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.data.local.SessionManager
import com.alvarosega.trackingventas.data.local.dao.InventarioClienteDao
import com.alvarosega.trackingventas.data.local.dao.PedidoRechazadoDao
import com.alvarosega.trackingventas.data.local.dao.SaneamientoDao
import com.alvarosega.trackingventas.data.local.dao.SyncOutboxDao
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxStatus
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxType
import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import com.alvarosega.trackingventas.data.local.entity.VisitaEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaEvidenceLocal
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.InventarioItemPayloadDto
import com.alvarosega.trackingventas.data.remote.dto.InventarioRequestDto
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.math.BigDecimal
import java.util.Locale
import java.util.UUID

/**
 * Worker ÚNICO de sincronización offline (`ExistingWorkPolicy.KEEP`, `NetworkType.CONNECTED`).
 *
 * Garantías anti-saturación y cero pérdida de datos:
 * 1. Jitter inicial aleatorio de 1 a 5 segundos antes de iniciar el lote.
 * 2. Procesa `sync_outbox` estrictamente 1 en 1 en orden cronológico (`ORDER BY created_at ASC`).
 * 3. Espera entre 1.5 y 2.0 segundos tras cada subida exitosa antes de enviar la siguiente.
 * 4. Lote máximo de 15 registros por ejecución; si quedan más, reprograma tras 10 segundos.
 * 5. Regla sagrada de NO borrado:
 *    - HTTP 200/201 (o 409 idempotente): marca SYNCED, borra de `sync_outbox` y borra fotos temporales.
 *    - HTTP 429, 5xx, 408 o error de red/timeout: JAMÁS borra; mantiene PENDING, `retry_count++`,
 *      detiene el ciclo y retorna `Result.retry()` con backoff exponencial (>= 30s).
 *    - HTTP 401: NO borra `sync_outbox`; pausa hasta que el usuario vuelva a iniciar sesión.
 *    - HTTP 422: NO borra; marca `FAILED_VALIDATION` guardando el error del servidor.
 */
@HiltWorker
class SyncOutboxWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncOutboxDao: SyncOutboxDao,
    private val visitaDao: VisitaDao,
    private val saneamientoDao: SaneamientoDao,
    private val pedidoRechazadoDao: PedidoRechazadoDao,
    private val inventarioClienteDao: InventarioClienteDao,
    private val apiService: VisitaApiService,
    private val sessionManager: SessionManager
) : CoroutineWorker(appContext, workerParams) {

    private val gson = Gson()

    companion object {
        private const val TAG = "SYNC_OUTBOX_WORKER"

        /**
         * Extrae un mensaje legible de un error HTTP 422 / 4xx de Laravel (`message` + `errors`).
         */
        fun parseServerErrorMessage(rawBody: String?, httpCode: Int): String {
            if (rawBody.isNullOrBlank()) return "Error del servidor (HTTP $httpCode)"
            return try {
                val root = JsonParser.parseString(rawBody).asJsonObject
                val errorsEl = root.get("errors")
                if (errorsEl != null && errorsEl.isJsonObject) {
                    val details = mutableListOf<String>()
                    for ((_, value) in errorsEl.asJsonObject.entrySet()) {
                        if (value.isJsonArray && value.asJsonArray.size() > 0) {
                            val first = value.asJsonArray[0]
                            if (first != null && !first.isJsonNull) {
                                details.add(first.asString)
                            }
                        } else if (value.isJsonPrimitive) {
                            details.add(value.asString)
                        }
                    }
                    if (details.isNotEmpty()) {
                        return details.joinToString(" · ")
                    }
                }
                val msg = root.get("message")?.takeIf { it.isJsonPrimitive }?.asString
                msg?.takeIf { it.isNotBlank() } ?: "Error de validación (HTTP $httpCode)"
            } catch (_: Exception) {
                rawBody.take(220)
            }
        }

        /**
         * Construye el payload multipart/form-data estricto de POST /api/visitas (1:N):
         * - Prohibido enviar `photo` o `photo_path` a nivel raíz (rechazados con 422).
         * - Evidencias indexadas como `evidences[i][photo]`, `evidences[i][activity_type]` y `evidences[i][captured_at]`.
         */
        fun buildVisitaMultipartBody(
            visita: VisitaEntity,
            evidences: List<Pair<VisitaEvidenceLocal, File>>
        ): MultipartBody {
            require(evidences.isNotEmpty()) {
                "Se requiere al menos una evidencia fotográfica para POST /api/visitas"
            }

            val builder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("uuid", visita.uuid)
                .addFormDataPart("status", visita.status)
                .addFormDataPart("route", visita.route)
                .addFormDataPart("is_opportunity", if (visita.isOpportunity) "1" else "0")
                .addFormDataPart("latitude", visita.latitude.toString())
                .addFormDataPart("longitude", visita.longitude.toString())
                .addFormDataPart("accuracy", visita.accuracy.toString())
                .addFormDataPart("visited_at", visita.visitedAt)
                .addFormDataPart("is_mock_location", if (visita.isMockLocation) "1" else "0")

            if (visita.clientId != null) {
                builder.addFormDataPart("client_id", visita.clientId.toString())
            }
            if (!visita.comments.isNullOrBlank()) {
                builder.addFormDataPart("comments", visita.comments)
            }
            if (!visita.opportunityClientName.isNullOrBlank()) {
                builder.addFormDataPart("opportunity_client_name", visita.opportunityClientName)
            }
            if (visita.distanceToClient != null) {
                builder.addFormDataPart("distance_to_client", visita.distanceToClient.toString())
            }

            evidences.forEachIndexed { index, (evidenceMeta, photoFile) ->
                val photoRequestBody = photoFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
                val normalizedType = VisitaActivityType.normalize(evidenceMeta.activityType, visita.status)
                builder.addFormDataPart("evidences[$index][photo]", photoFile.name, photoRequestBody)
                builder.addFormDataPart("evidences[$index][activity_type]", normalizedType)
                val capturedAt = evidenceMeta.capturedAt.trim().ifBlank { visita.visitedAt }
                if (capturedAt.isNotBlank()) {
                    builder.addFormDataPart("evidences[$index][captured_at]", capturedAt)
                }
            }

            return builder.build()
        }
    }

    private data class UploadOutcome(
        val httpCode: Int?,
        val errorBody: String? = null,
        val retryAfterHeader: String? = null,
        val networkException: Throwable? = null,
        val localFilesToDeleteOnSuccess: List<File> = emptyList(),
        val missingLocalEntity: Boolean = false,
        val localValidationError: String? = null
    )

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // 0. Rescatar cualquier registro local legado (pre-migración) que aún no esté en sync_outbox
            backfillLegacyUnsyncedRecords()

            // 1. Verificar sesión antes de consumir red (NO borrar nunca sync_outbox si no hay token)
            if (sessionManager.getToken().isNullOrBlank()) {
                Log.w(TAG, "Sin token de sesión activo: cola sync_outbox pausada intacta hasta re-login.")
                return@withContext Result.success()
            }

            val batch = syncOutboxDao.getPendingBatchOrdered(SyncUploadCoordinator.MAX_ITEMS_PER_BATCH)
            if (batch.isEmpty()) {
                Log.d(TAG, "Cola sync_outbox vacía: nada pendiente por subir.")
                return@withContext Result.success()
            }

            Log.d(TAG, "Iniciando lote secuencial de ${batch.size} registro(s) en sync_outbox.")

            // 2. Jitter inicial aleatorio de 1 a 5 segundos
            SyncUploadCoordinator.applyBatchStartJitter()

            var uploadedSuccessfullyInBatch = 0

            for ((index, entry) in batch.withIndex()) {
                // Pausa de 1.5 a 2.0 segundos tras cada subida exitosa antes de enviar el siguiente
                if (uploadedSuccessfullyInBatch > 0 && index > 0) {
                    SyncUploadCoordinator.applyInterUploadPause()
                }

                // Revalidar token antes de cada elemento
                if (sessionManager.getToken().isNullOrBlank()) {
                    Log.w(TAG, "Sesión cerrada durante el lote: pausando sync_outbox sin borrar registros.")
                    return@withContext Result.success()
                }

                val outcome = dispatchSingleOutboxEntry(entry)

                // Registro local ya no existe en su tabla base -> limpiar entrada huérfana
                if (outcome.missingLocalEntity) {
                    Log.w(TAG, "Entidad base inexistente para outbox #${entry.id} (${entry.entityType}/${entry.localEntityId}); limpiando entrada huérfana.")
                    syncOutboxDao.deleteById(entry.id)
                    continue
                }

                // Validación local faltante (ej. foto borrada manualmente del almacenamiento)
                if (outcome.localValidationError != null) {
                    Log.e(TAG, "Error local en outbox #${entry.id}: ${outcome.localValidationError}")
                    syncOutboxDao.markFailedValidation(
                        id = entry.id,
                        httpCode = 422,
                        errorMessage = outcome.localValidationError
                    )
                    continue
                }

                // Error de red / timeout -> JAMÁS borrar, mantener PENDING, retry_count++, detener ciclo y Result.retry()
                if (outcome.networkException != null || outcome.httpCode == null) {
                    val reason = outcome.networkException?.localizedMessage ?: "Error de red o timeout"
                    Log.w(TAG, "Fallo de red en outbox #${entry.id} (${entry.entityType}): $reason. Manteniendo PENDING y aplicando backoff.")
                    syncOutboxDao.markTransientRetry(
                        id = entry.id,
                        httpCode = null,
                        errorMessage = reason
                    )
                    return@withContext Result.retry()
                }

                val code = outcome.httpCode
                when (SyncUploadCoordinator.classifyHttpCode(code)) {
                    OutboxHttpDecision.SYNCED -> {
                        markUnderlyingEntitySynced(entry)
                        syncOutboxDao.markAsSynced(entry.id)
                        syncOutboxDao.deleteById(entry.id)
                        outcome.localFilesToDeleteOnSuccess.forEach { file ->
                            try {
                                if (file.exists()) file.delete()
                            } catch (_: Exception) {
                            }
                        }
                        uploadedSuccessfullyInBatch++
                        Log.d(TAG, "Outbox #${entry.id} (${entry.entityType}, uuid=${entry.uuid}) sincronizado (HTTP $code).")
                    }

                    OutboxHttpDecision.PAUSE_FOR_AUTH -> {
                        Log.w(TAG, "HTTP 401 en outbox #${entry.id}: conservando sync_outbox intacta hasta nuevo login.")
                        syncOutboxDao.markPausedForAuth(
                            id = entry.id,
                            errorMessage = "Sesión expirada. Inicia sesión para reanudar la sincronización."
                        )
                        return@withContext Result.success()
                    }

                    OutboxHttpDecision.TRANSIENT_RETRY -> {
                        val msg = parseServerErrorMessage(outcome.errorBody, code)
                        Log.w(TAG, "HTTP $code en outbox #${entry.id} (${entry.entityType}): $msg. Manteniendo PENDING y pausando lote.")
                        syncOutboxDao.markTransientRetry(
                            id = entry.id,
                            httpCode = code,
                            errorMessage = msg
                        )
                        SyncUploadCoordinator.coolDownOnServerPressure(code, outcome.retryAfterHeader)
                        return@withContext Result.retry()
                    }

                    OutboxHttpDecision.FAILED_VALIDATION -> {
                        val msg = parseServerErrorMessage(outcome.errorBody, code)
                        Log.e(TAG, "HTTP $code (FAILED_VALIDATION) en outbox #${entry.id} (${entry.entityType}): $msg")
                        syncOutboxDao.markFailedValidation(
                            id = entry.id,
                            httpCode = code,
                            errorMessage = msg
                        )
                    }
                }
            }

            // Si quedan más registros pendientes en la cola (> 15), reprogramar el siguiente lote tras 10 segundos
            val remainingPending = syncOutboxDao.countPending()
            if (remainingPending > 0) {
                Log.d(
                    TAG,
                    "Lote completado ($uploadedSuccessfullyInBatch subidos). Quedan $remainingPending pendientes; reprogramando siguiente lote en ${SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS}s."
                )
                SyncScheduler.enqueueNextOutboxBatch(
                    context = appContext,
                    delaySeconds = SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS
                )
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Excepción inesperada en SyncOutboxWorker; conservando cola y reintentando con backoff", e)
            Result.retry()
        }
    }

    private suspend fun dispatchSingleOutboxEntry(entry: SyncOutboxEntity): UploadOutcome {
        return when (entry.entityType) {
            SyncOutboxType.VISITA -> uploadVisita(entry)
            SyncOutboxType.ALTA, SyncOutboxType.EDICION -> uploadSaneamiento(entry)
            SyncOutboxType.PEDIDO_RECHAZADO -> uploadPedidoRechazado(entry)
            SyncOutboxType.INVENTARIO -> uploadInventario(entry)
            else -> UploadOutcome(
                httpCode = null,
                localValidationError = "Tipo de registro no soportado: ${entry.entityType}"
            )
        }
    }

    private suspend fun uploadVisita(entry: SyncOutboxEntity): UploadOutcome {
        val visita = visitaDao.getById(entry.localEntityId)
            ?: return UploadOutcome(httpCode = null, missingLocalEntity = true)
        if (visita.isSynced) {
            return UploadOutcome(httpCode = 200)
        }

        val validEvidences = visita.getEvidencesList()
            .map { ev -> ev to File(ev.filePath) }
            .filter { (_, file) -> file.exists() && file.length() > 0L }

        if (validEvidences.isEmpty()) {
            return UploadOutcome(
                httpCode = null,
                localValidationError = "No se encontró la fotografía de evidencia en el dispositivo."
            )
        }

        val preparedEvidences = validEvidences.map { (meta, originalFile) ->
            Triple(
                meta,
                originalFile,
                ExifMetadataHelper.prepareUploadPhoto(appContext.cacheDir, originalFile)
            )
        }

        return try {
            val uploadPairs = preparedEvidences.map { (meta, _, prepared) -> meta to prepared.file }
            val body = buildVisitaMultipartBody(visita, uploadPairs)
            val response = SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = true) {
                apiService.storeVisita(body)
            }
            UploadOutcome(
                httpCode = response.code(),
                errorBody = if (!response.isSuccessful) response.errorBody()?.string() else null,
                retryAfterHeader = response.headers()["Retry-After"],
                localFilesToDeleteOnSuccess = preparedEvidences.map { (_, originalFile, _) -> originalFile }
            )
        } catch (e: Exception) {
            UploadOutcome(httpCode = null, networkException = e)
        } finally {
            preparedEvidences.forEach { (_, _, prepared) -> prepared.cleanup() }
        }
    }

    private suspend fun uploadSaneamiento(entry: SyncOutboxEntity): UploadOutcome {
        val item = saneamientoDao.getById(entry.localEntityId)
            ?: return UploadOutcome(httpCode = null, missingLocalEntity = true)
        if (item.isSynced) {
            return UploadOutcome(httpCode = 200)
        }

        val file = item.localPhotoPath?.let { File(it) }
        if (item.tipoRegistro == "ALTA" && (file == null || !file.exists())) {
            return UploadOutcome(
                httpCode = null,
                localValidationError = "Alta sin archivo de foto de fachada en el dispositivo."
            )
        }

        var preparedPhoto: ExifMetadataHelper.PreparedUploadPhoto? = null
        return try {
            val builder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("uuid", entry.uuid)
                .addFormDataPart("created_at", item.createdAt.ifBlank { entry.createdAt })
                .addFormDataPart("tipo_registro", item.tipoRegistro)
                .addFormDataPart("route", item.route)
                .addFormDataPart("tipo_negocio", item.tipoNegocio)

            item.clienteId?.let {
                builder.addFormDataPart("cliente_id", it.toString())
                builder.addFormDataPart("codigo_cliente", it.toString())
            }
            item.nombres?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nombres", it) }
            item.apellidoPaterno?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("apellido_paterno", it) }
            item.apellidoMaterno?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("apellido_materno", it) }
            item.documentoIdentidad?.takeIf { it.isNotBlank() }?.let {
                builder.addFormDataPart("documento_identidad", it)
                builder.addFormDataPart("ci", it)
            }
            item.expedido?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("expedido", it) }
            item.complemento?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("complemento", it) }
            item.tipoDocumento?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("tipo_documento", it) }
            item.tipoNit?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("tipo_nit", it) }
            item.razonSocial?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("razon_social", it) }
            item.celular?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("celular", it) }
            item.direccion?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("direccion", it) }
            item.referencia?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("referencia", it) }

            if (item.tieneUbicacionVisitaDiferente) {
                builder.addFormDataPart("tiene_ubicacion_visita_diferente", "1")
                item.direccionVisita?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("direccion_visita", it) }
                item.referenciaVisita?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("referencia_visita", it) }
                item.latitudeVisita?.let { builder.addFormDataPart("latitud_visita", BigDecimal.valueOf(it).toPlainString()) }
                item.longitudeVisita?.let { builder.addFormDataPart("longitud_visita", BigDecimal.valueOf(it).toPlainString()) }
            }

            item.nombreFactura?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nombre_factura", it) }
            item.nit?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nit", it) }
            item.latitude?.let { builder.addFormDataPart("latitude", BigDecimal.valueOf(it).toPlainString()) }
            item.longitude?.let { builder.addFormDataPart("longitude", BigDecimal.valueOf(it).toPlainString()) }
            item.accuracy?.let { builder.addFormDataPart("accuracy", String.format(Locale.US, "%.2f", it)) }

            var hasPhoto = false
            if (file != null && file.exists()) {
                preparedPhoto = ExifMetadataHelper.prepareUploadPhoto(appContext.cacheDir, file)
                val photoBody = preparedPhoto.file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                builder.addFormDataPart("photo", preparedPhoto.uploadFileName, photoBody)
                hasPhoto = true
            }

            val body = builder.build()
            val response = SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = hasPhoto) {
                if (item.tipoRegistro == "EDICION") {
                    apiService.postEdicion(body)
                } else {
                    apiService.postAlta(body)
                }
            }

            UploadOutcome(
                httpCode = response.code(),
                errorBody = if (!response.isSuccessful) response.errorBody()?.string() else null,
                retryAfterHeader = response.headers()["Retry-After"],
                localFilesToDeleteOnSuccess = listOfNotNull(file)
            )
        } catch (e: Exception) {
            UploadOutcome(httpCode = null, networkException = e)
        } finally {
            preparedPhoto?.cleanup()
        }
    }

    private suspend fun uploadPedidoRechazado(entry: SyncOutboxEntity): UploadOutcome {
        val item = pedidoRechazadoDao.getById(entry.localEntityId)
            ?: return UploadOutcome(httpCode = null, missingLocalEntity = true)
        if (item.isSynced) {
            return UploadOutcome(httpCode = 200)
        }

        var preparedPhoto: ExifMetadataHelper.PreparedUploadPhoto? = null
        val photoFile = item.localPhotoPath?.let { File(it) }
        return try {
            val builder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("uuid", item.uuid)
                .addFormDataPart("motivo", item.motivo)

            item.distribuidor?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("distribuidor", it) }
            item.nroPreventa?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nro_preventa", it) }
            if (item.clienteId.isNotBlank()) {
                builder.addFormDataPart("cliente_id", item.clienteId)
                builder.addFormDataPart("codigo_cliente", item.clienteId)
            }
            item.clienteNombre?.takeIf { it.isNotBlank() }?.let {
                builder.addFormDataPart("cliente_nombre", it)
                builder.addFormDataPart("cliente", it)
            }
            item.comentarios?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("comentarios", it) }
            item.latitude?.let { lat ->
                val latStr = BigDecimal.valueOf(lat).toPlainString()
                builder.addFormDataPart("latitude", latStr)
                builder.addFormDataPart("lat", latStr)
            }
            item.longitude?.let { lon ->
                val lonStr = BigDecimal.valueOf(lon).toPlainString()
                builder.addFormDataPart("longitude", lonStr)
                builder.addFormDataPart("lng", lonStr)
            }
            item.accuracy?.let { acc ->
                builder.addFormDataPart("accuracy", String.format(Locale.US, "%.2f", acc))
            }
            item.tipoRechazo.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("tipo_rechazo", it) }
            item.fechaRechazo.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("fecha_rechazo", it) }
            item.itemsJson.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("items", it) }
            builder.addFormDataPart("is_mock", if (item.isMockLocation) "1" else "0")
            builder.addFormDataPart("is_mock_location", if (item.isMockLocation) "1" else "0")

            var hasPhoto = false
            if (photoFile != null && photoFile.exists()) {
                val prepared = ExifMetadataHelper.prepareUploadPhoto(appContext.cacheDir, photoFile)
                preparedPhoto = prepared
                val photoBody = prepared.file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                builder.addFormDataPart("photo", prepared.uploadFileName, photoBody)
                hasPhoto = true
            }

            val response = SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = hasPhoto) {
                apiService.storePedidoRechazadoMultipart(builder.build())
            }
            UploadOutcome(
                httpCode = response.code(),
                errorBody = if (!response.isSuccessful) response.errorBody()?.string() else null,
                retryAfterHeader = response.headers()["Retry-After"],
                localFilesToDeleteOnSuccess = listOfNotNull(photoFile)
            )
        } catch (e: Exception) {
            UploadOutcome(httpCode = null, networkException = e)
        } finally {
            preparedPhoto?.cleanup()
        }
    }

    private suspend fun uploadInventario(entry: SyncOutboxEntity): UploadOutcome {
        val item = inventarioClienteDao.getById(entry.localEntityId)
            ?: return UploadOutcome(httpCode = null, missingLocalEntity = true)
        if (item.isSynced) {
            return UploadOutcome(httpCode = 200)
        }

        val itemType = object : TypeToken<List<InventarioItemPayloadDto>>() {}.type
        val itemsList: List<InventarioItemPayloadDto> =
            gson.fromJson(item.itemsJson, itemType) ?: emptyList()

        if (itemsList.isEmpty()) {
            return UploadOutcome(
                httpCode = null,
                localValidationError = "Inventario sin productos censados."
            )
        }

        val request = InventarioRequestDto(
            uuid = item.uuid,
            clienteId = item.clienteId.toLongOrNull() ?: 0L,
            codigoCliente = item.codigoCliente ?: item.clienteId,
            clienteNombre = item.clienteNombre ?: "",
            fechaRegistro = item.createdAt,
            latitude = item.latitude,
            longitude = item.longitude,
            accuracy = item.accuracy?.toDouble(),
            isMockLocation = item.isMockLocation,
            observaciones = item.comments,
            items = itemsList
        )

        return try {
            val response = SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = false) {
                apiService.storeInventarioClienteJson(request)
            }
            UploadOutcome(
                httpCode = response.code(),
                errorBody = if (!response.isSuccessful) response.errorBody()?.string() else null,
                retryAfterHeader = response.headers()["Retry-After"]
            )
        } catch (e: Exception) {
            UploadOutcome(httpCode = null, networkException = e)
        }
    }

    private suspend fun markUnderlyingEntitySynced(entry: SyncOutboxEntity) {
        when (entry.entityType) {
            SyncOutboxType.VISITA -> visitaDao.markAsSynced(entry.localEntityId)
            SyncOutboxType.ALTA, SyncOutboxType.EDICION -> saneamientoDao.markAsSynced(entry.localEntityId)
            SyncOutboxType.PEDIDO_RECHAZADO -> pedidoRechazadoDao.markAsSynced(entry.localEntityId)
            SyncOutboxType.INVENTARIO -> inventarioClienteDao.markAsSynced(entry.localEntityId)
        }
    }

    /**
     * Garantiza cero pérdida de datos tras actualizar la app desde versiones sin `sync_outbox`:
     * registra en `sync_outbox` cualquier visita/alta/edición/rechazo/inventario local no sincronizado.
     */
    private suspend fun backfillLegacyUnsyncedRecords() {
        visitaDao.getPendingSyncVisitas().forEach { visita ->
            if (!syncOutboxDao.existsForLocalEntity(SyncOutboxType.VISITA, visita.id)) {
                val label = visita.opportunityClientName?.takeIf { it.isNotBlank() }
                    ?: visita.clientId?.let { "Cliente #$it" }
                    ?: "Visita"
                syncOutboxDao.insert(
                    SyncOutboxEntity(
                        uuid = visita.uuid.ifBlank { UUID.randomUUID().toString() },
                        entityType = SyncOutboxType.VISITA,
                        localEntityId = visita.id,
                        title = "Visita · $label",
                        createdAt = visita.visitedAt,
                        status = SyncOutboxStatus.PENDING
                    )
                )
            }
        }

        saneamientoDao.getPendingSync().forEach { item ->
            val type = if (item.tipoRegistro == "EDICION") SyncOutboxType.EDICION else SyncOutboxType.ALTA
            if (!syncOutboxDao.existsForLocalEntity(type, item.id)) {
                val prefix = if (type == SyncOutboxType.EDICION) "Edición" else "Alta"
                syncOutboxDao.insert(
                    SyncOutboxEntity(
                        uuid = UUID.randomUUID().toString(),
                        entityType = type,
                        localEntityId = item.id,
                        title = "$prefix · ${item.cliente.ifBlank { "Cliente" }}",
                        createdAt = item.createdAt,
                        status = SyncOutboxStatus.PENDING
                    )
                )
            }
        }

        pedidoRechazadoDao.getPendingSync().forEach { rechazo ->
            if (!syncOutboxDao.existsForLocalEntity(SyncOutboxType.PEDIDO_RECHAZADO, rechazo.id)) {
                val label = rechazo.clienteNombre?.takeIf { it.isNotBlank() } ?: "Cliente #${rechazo.clienteId}"
                syncOutboxDao.insert(
                    SyncOutboxEntity(
                        uuid = rechazo.uuid.ifBlank { UUID.randomUUID().toString() },
                        entityType = SyncOutboxType.PEDIDO_RECHAZADO,
                        localEntityId = rechazo.id,
                        title = "Pedido Rechazado · $label",
                        createdAt = rechazo.fechaRechazo,
                        status = SyncOutboxStatus.PENDING
                    )
                )
            }
        }

        inventarioClienteDao.getPendingSync().forEach { inv ->
            if (!syncOutboxDao.existsForLocalEntity(SyncOutboxType.INVENTARIO, inv.id)) {
                val label = inv.clienteNombre?.takeIf { it.isNotBlank() } ?: "Cliente #${inv.clienteId}"
                syncOutboxDao.insert(
                    SyncOutboxEntity(
                        uuid = inv.uuid.ifBlank { UUID.randomUUID().toString() },
                        entityType = SyncOutboxType.INVENTARIO,
                        localEntityId = inv.id,
                        title = "Inventario · $label",
                        createdAt = inv.createdAt,
                        status = SyncOutboxStatus.PENDING
                    )
                )
            }
        }
    }
}
