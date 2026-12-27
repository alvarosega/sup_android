package com.alvarosega.trackingventas.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.data.local.dao.PedidoRechazadoDao
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

@HiltWorker
class RechazoSyncWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val pedidoRechazadoDao: PedidoRechazadoDao,
    private val apiService: VisitaApiService
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "RECHAZO_SYNC"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val pendientes = pedidoRechazadoDao.getPendingSync()
        if (pendientes.isEmpty()) {
            Log.d(TAG, "No hay pedidos rechazados pendientes de sincronizar")
            return@withContext Result.success()
        }

        SyncUploadCoordinator.applyBatchStartJitter()

        val batch = pendientes.take(SyncUploadCoordinator.MAX_PHOTO_ITEMS_PER_BATCH)
        val skippedPermanentIds = mutableSetOf<Long>()
        var hitTransientError = false

        for (item in batch) {
            try {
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
                    val latStr = java.math.BigDecimal.valueOf(lat).toPlainString()
                    builder.addFormDataPart("latitude", latStr)
                    builder.addFormDataPart("lat", latStr)
                }

                item.longitude?.let { lon ->
                    val lonStr = java.math.BigDecimal.valueOf(lon).toPlainString()
                    builder.addFormDataPart("longitude", lonStr)
                    builder.addFormDataPart("lng", lonStr)
                }

                item.accuracy?.let { acc ->
                    builder.addFormDataPart("accuracy", String.format(java.util.Locale.US, "%.2f", acc))
                }

                item.tipoRechazo.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("tipo_rechazo", it) }
                item.fechaRechazo.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("fecha_rechazo", it) }
                item.itemsJson?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("items", it) }

                builder.addFormDataPart("is_mock", if (item.isMockLocation) "1" else "0")
                builder.addFormDataPart("is_mock_location", if (item.isMockLocation) "1" else "0")

                var hasPhoto = false
                var preparedPhoto: ExifMetadataHelper.PreparedUploadPhoto? = null
                item.localPhotoPath?.let { path ->
                    val file = File(path)
                    if (file.exists()) {
                        val prepared = ExifMetadataHelper.prepareUploadPhoto(appContext.cacheDir, file)
                        preparedPhoto = prepared
                        val photoBody = prepared.file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                        builder.addFormDataPart("photo", prepared.uploadFileName, photoBody)
                        hasPhoto = true
                    }
                }

                val response = try {
                    SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = hasPhoto) {
                        apiService.storePedidoRechazadoMultipart(builder.build())
                    }
                } finally {
                    // Eliminar siempre el archivo temporal comprimido una vez enviada la petición
                    preparedPhoto?.cleanup()
                }

                val code = response.code()
                when {
                    SyncUploadCoordinator.isUnauthorized(code) -> {
                        Log.w(TAG, "HTTP 401 en RechazoSyncWorker: sesión revocada, deteniendo sincronización.")
                        return@withContext Result.failure()
                    }
                    SyncUploadCoordinator.isSuccessOrDuplicate(code) -> {
                        pedidoRechazadoDao.markAsSynced(item.id)
                        Log.d(TAG, "Pedido Rechazado local ID ${item.id} (UUID: ${item.uuid}) sincronizado con éxito")
                        item.localPhotoPath?.let { path ->
                            val file = File(path)
                            if (file.exists()) file.delete()
                        }
                    }
                    SyncUploadCoordinator.shouldPauseAndRetry(code) -> {
                        Log.w(TAG, "Servidor ocupado (HTTP $code) en rechazo ID ${item.id}. Pausando lote.")
                        SyncUploadCoordinator.coolDownOnServerPressure(code, response.headers()["Retry-After"])
                        hitTransientError = true
                        break
                    }
                    else -> {
                        val errBody = response.errorBody()?.string()
                        Log.e(TAG, "Error HTTP $code sincronizando rechazo ID ${item.id} (se continúa): $errBody")
                        skippedPermanentIds.add(item.id)
                    }
                }
            } catch (e: Exception) {
                hitTransientError = true
                Log.e(TAG, "Excepción al sincronizar pedido rechazado ID ${item.id}", e)
                break
            }
        }

        if (hitTransientError) {
            return@withContext Result.retry()
        }

        if (pedidoRechazadoDao.getPendingSync().any { it.id !in skippedPermanentIds }) {
            SyncScheduler.enqueueRechazoSync(
                context = appContext,
                delaySeconds = SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS,
                policy = ExistingWorkPolicy.APPEND_OR_REPLACE
            )
        }

        Result.success()
    }
}
