package com.alvarosega.trackingventas.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import com.alvarosega.trackingventas.data.local.entity.VisitaEntity
import com.alvarosega.trackingventas.data.local.entity.VisitaEvidenceLocal
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

class VisitaSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface VisitaSyncWorkerEntryPoint {
        fun visitaDao(): VisitaDao
        fun visitaApiService(): VisitaApiService
    }

    companion object {
        private const val TAG = "VISITA_DEBUG"

        /**
         * Construye el payload multipart/form-data estricto de POST /api/visitas (1:N):
         * - Sin campos `photo` ni `photo_path` a nivel raíz (rechazados con 422).
         * - Evidencias indexadas como `evidences[i][photo]`, `evidences[i][activity_type]` y `evidences[i][captured_at]`.
         */
        fun buildVisitaMultipartBody(
            visita: VisitaEntity,
            evidences: List<Pair<VisitaEvidenceLocal, File>>
        ): MultipartBody {
            require(evidences.isNotEmpty()) { "Se requiere al menos una evidencia fotográfica para POST /api/visitas" }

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

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Log.d(TAG, "VisitaSyncWorker: Ejecutando tarea doWork()")
        try {
            val entryPoint = EntryPointAccessors.fromApplication(
                applicationContext,
                VisitaSyncWorkerEntryPoint::class.java
            )
            val visitaDao = entryPoint.visitaDao()
            val apiService = entryPoint.visitaApiService()

            val pendingVisitas = visitaDao.getPendingSyncVisitas()
            Log.d(TAG, "VisitaSyncWorker: Visitas pendientes locales = ${pendingVisitas.size}")

            if (pendingVisitas.isEmpty()) {
                return@withContext Result.success()
            }

            SyncUploadCoordinator.applyBatchStartJitter()

            val batch = pendingVisitas.take(SyncUploadCoordinator.MAX_PHOTO_ITEMS_PER_BATCH)
            val skippedPermanentIds = mutableSetOf<Long>()
            var hitTransientError = false

            for (visita in batch) {
                val validEvidences = visita.getEvidencesList()
                    .map { ev -> ev to File(ev.filePath) }
                    .filter { (_, file) -> file.exists() && file.length() > 0L }

                if (validEvidences.isEmpty()) {
                    Log.e(TAG, "Ninguna evidencia fotográfica válida encontrada para visita ID ${visita.id}: ${visita.photoPath}")
                    skippedPermanentIds.add(visita.id)
                    continue
                }

                // Comprimir cada evidencia en JPEG 75% (archivo temporal) antes de construir el multipart 1:N
                val preparedEvidences = validEvidences.map { (evidenceMeta, originalFile) ->
                    Triple(
                        evidenceMeta,
                        originalFile,
                        ExifMetadataHelper.prepareUploadPhoto(applicationContext.cacheDir, originalFile)
                    )
                }

                val uploadPairs = preparedEvidences.map { (meta, _, prepared) -> meta to prepared.file }
                val totalKb = uploadPairs.sumOf { (_, f) -> f.length() } / 1024
                Log.d(TAG, "Enviando visita ID ${visita.id} (uuid=${visita.uuid}) con ${uploadPairs.size} evidencia(s) ($totalKb KB)")

                val multipartBody = buildVisitaMultipartBody(visita, uploadPairs)

                val response = try {
                    SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = true) {
                        apiService.storeVisita(multipartBody)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Error de red/timeout subiendo visita ${visita.id}: ${e.message}")
                    hitTransientError = true
                    break
                } finally {
                    // Eliminar siempre los archivos temporales comprimidos una vez enviada la petición
                    preparedEvidences.forEach { (_, _, prepared) -> prepared.cleanup() }
                }

                val code = response.code()
                Log.d(TAG, "storeVisita ID ${visita.id} (${uploadPairs.size} evidencias, $totalKb KB) HTTP $code")

                when {
                    SyncUploadCoordinator.isUnauthorized(code) -> {
                        Log.w(TAG, "HTTP 401 en VisitaSyncWorker: sesión revocada, deteniendo sincronización.")
                        return@withContext Result.failure()
                    }
                    SyncUploadCoordinator.isSuccessOrDuplicate(code) -> {
                        preparedEvidences.forEach { (_, originalFile, _) ->
                            try {
                                if (originalFile.exists()) originalFile.delete()
                            } catch (_: Exception) {
                            }
                        }
                        visitaDao.markAsSynced(visita.id)
                        Log.d(TAG, "Visita local ${visita.id} sincronizada completamente con ${uploadPairs.size} evidencia(s).")
                    }
                    SyncUploadCoordinator.shouldPauseAndRetry(code) -> {
                        val retryAfter = response.headers()["Retry-After"]
                        Log.w(TAG, "Servidor ocupado/saturado (HTTP $code) en visita ${visita.id}. Pausando lote.")
                        SyncUploadCoordinator.coolDownOnServerPressure(code, retryAfter)
                        hitTransientError = true
                        break
                    }
                    else -> {
                        // Error 4xx puntual (ej. 422): registrar y no congelar el resto de visitas válidas
                        val errBody = response.errorBody()?.string()
                        Log.e(TAG, "Error HTTP $code en visita ${visita.id} (se continúa con la cola): $errBody")
                        skippedPermanentIds.add(visita.id)
                    }
                }
            }

            if (hitTransientError) {
                return@withContext Result.retry()
            }

            val stillPending = visitaDao.getPendingSyncVisitas().count { it.id !in skippedPermanentIds }
            if (stillPending > 0) {
                Log.d(TAG, "Lote completado. Quedan $stillPending visita(s); agendando siguiente lote en ${SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS}s.")
                SyncScheduler.enqueueVisitaSync(
                    context = applicationContext,
                    delaySeconds = SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS,
                    policy = ExistingWorkPolicy.APPEND_OR_REPLACE
                )
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Fallo general en VisitaSyncWorker", e)
            Result.retry()
        }
    }
}
