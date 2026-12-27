package com.alvarosega.trackingventas.sanitization.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.sanitization.data.local.dao.ClientAuditDao
import com.alvarosega.trackingventas.sanitization.data.remote.SanitizationApiService
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import com.alvarosega.trackingventas.worker.SyncUploadCoordinator
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class SanitizationSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SanitizationSyncWorkerEntryPoint {
        fun clientAuditDao(): ClientAuditDao
        fun sanitizationApiService(): SanitizationApiService
    }

    override suspend fun doWork(): Result {
        return try {
            val entryPoint = EntryPointAccessors.fromApplication(
                applicationContext,
                SanitizationSyncWorkerEntryPoint::class.java
            )
            val clientAuditDao = entryPoint.clientAuditDao()
            val apiService = entryPoint.sanitizationApiService()

            val pendingAudits = clientAuditDao.getUnsyncedAudits(limit = SyncUploadCoordinator.MAX_PHOTO_ITEMS_PER_BATCH)
            if (pendingAudits.isEmpty()) {
                return Result.success()
            }

            SyncUploadCoordinator.applyBatchStartJitter()

            var shouldRetry = false

            for (audit in pendingAudits) {
                val clientIdPart = audit.clientId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val statusPart = audit.auditStatus.toRequestBody("text/plain".toMediaTypeOrNull())
                val latPart = audit.latitude.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val lonPart = audit.longitude.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val accPart = audit.accuracy.toString().toRequestBody("text/plain".toMediaTypeOrNull())
                val commentsPart = audit.comments.toRequestBody("text/plain".toMediaTypeOrNull())
                val auditedAtPart = audit.auditedAt.toRequestBody("text/plain".toMediaTypeOrNull())

                val listType = object : TypeToken<List<String>>() {}.type
                val photoPaths: List<String> = try {
                    Gson().fromJson(audit.photoPathsJson, listType) ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }

                val photoParts = mutableListOf<MultipartBody.Part>()
                val preparedPhotos = mutableListOf<ExifMetadataHelper.PreparedUploadPhoto>()
                val originalFiles = mutableListOf<File>()
                for (path in photoPaths) {
                    val file = File(path)
                    if (file.exists()) {
                        val prepared = ExifMetadataHelper.prepareUploadPhoto(applicationContext.cacheDir, file)
                        preparedPhotos.add(prepared)
                        originalFiles.add(file)
                        val requestFile = prepared.file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                        val part = MultipartBody.Part.createFormData("photos[]", prepared.uploadFileName, requestFile)
                        photoParts.add(part)
                    }
                }

                val response = try {
                    SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = photoParts.isNotEmpty()) {
                        apiService.uploadAudit(
                            clientId = clientIdPart,
                            auditStatus = statusPart,
                            latitude = latPart,
                            longitude = lonPart,
                            accuracy = accPart,
                            comments = commentsPart,
                            auditedAt = auditedAtPart,
                            photos = photoParts
                        )
                    }
                } finally {
                    // Eliminar siempre los archivos temporales comprimidos una vez enviada la petición
                    preparedPhotos.forEach { it.cleanup() }
                }

                val code = response.code()
                when {
                    SyncUploadCoordinator.isUnauthorized(code) -> {
                        Log.w("SanitizationSyncWorker", "HTTP 401: sesión revocada, deteniendo sincronización.")
                        return Result.failure()
                    }
                    SyncUploadCoordinator.isSuccessOrDuplicate(code) -> {
                        clientAuditDao.markAsSynced(listOf(audit.id))
                        originalFiles.forEach { f ->
                            try {
                                if (f.exists()) f.delete()
                            } catch (_: Exception) {
                            }
                        }
                    }
                    SyncUploadCoordinator.shouldPauseAndRetry(code) -> {
                        Log.w("SanitizationSyncWorker", "Servidor ocupado ($code). Pausando lote.")
                        SyncUploadCoordinator.coolDownOnServerPressure(code, response.headers()["Retry-After"])
                        shouldRetry = true
                        break
                    }
                    else -> {
                        Log.e("SanitizationSyncWorker", "Error permanente $code en auditoría ${audit.id}, se omite para no bloquear.")
                    }
                }
            }

            if (shouldRetry) Result.retry() else Result.success()
        } catch (e: Exception) {
            Log.e("SanitizationSyncWorker", "Error de red subiendo auditorías", e)
            Result.retry()
        }
    }
}