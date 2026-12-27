package com.alvarosega.trackingventas.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.data.local.dao.SaneamientoDao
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
import java.util.Locale

@HiltWorker
class SaneamientoSyncWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters,
    private val saneamientoDao: SaneamientoDao,
    private val apiService: VisitaApiService
) : CoroutineWorker(appContext, params) {

    companion object {
        private const val TAG = "SANEAMIENTO_SYNC_WORKER"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val pendientes = saneamientoDao.getPendingSync()
        if (pendientes.isEmpty()) {
            Log.d(TAG, "No hay registros de saneamiento/alta pendientes de sincronizar.")
            return@withContext Result.success()
        }

        Log.d(TAG, "Iniciando sincronización de ${pendientes.size} registros de saneamiento/alta.")
        SyncUploadCoordinator.applyBatchStartJitter()

        val batch = pendientes.take(SyncUploadCoordinator.MAX_PHOTO_ITEMS_PER_BATCH)
        val skippedPermanentIds = mutableSetOf<Long>()
        var hitTransientError = false

        for (item in batch) {
            try {
                val file = item.localPhotoPath?.let { File(it) }

                // ALTA exige foto de fachada obligatoria
                if (item.tipoRegistro == "ALTA" && (file == null || !file.exists())) {
                    Log.e(TAG, "Alta sin archivo de foto local válido para saneamiento ID: ${item.id}")
                    skippedPermanentIds.add(item.id)
                    continue
                }

                val builder = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("tipo_registro", item.tipoRegistro)
                    .addFormDataPart("route", item.route)
                    .addFormDataPart("tipo_negocio", item.tipoNegocio)

                item.clienteId?.let {
                    builder.addFormDataPart("cliente_id", it.toString())
                    builder.addFormDataPart("codigo_cliente", it.toString())
                }

                // Nombres y apellidos obligatorios en Alta
                item.nombres?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nombres", it) }
                item.apellidoPaterno?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("apellido_paterno", it) }
                item.apellidoMaterno?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("apellido_materno", it) }

                // Documento e identificación tributaria (opcionales)
                item.documentoIdentidad?.takeIf { it.isNotBlank() }?.let {
                    builder.addFormDataPart("documento_identidad", it)
                    builder.addFormDataPart("ci", it)
                }
                item.expedido?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("expedido", it) }
                item.complemento?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("complemento", it) }
                item.tipoDocumento?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("tipo_documento", it) }
                item.tipoNit?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("tipo_nit", it) }
                item.razonSocial?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("razon_social", it) }

                // Contacto y ubicación
                item.celular?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("celular", it) }
                item.direccion?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("direccion", it) }
                item.referencia?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("referencia", it) }

                // Ubicación de visita separada si está activa
                if (item.tieneUbicacionVisitaDiferente) {
                    builder.addFormDataPart("tiene_ubicacion_visita_diferente", "1")
                    item.direccionVisita?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("direccion_visita", it) }
                    item.referenciaVisita?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("referencia_visita", it) }
                    item.latitudeVisita?.let { builder.addFormDataPart("latitud_visita", java.math.BigDecimal.valueOf(it).toPlainString()) }
                    item.longitudeVisita?.let { builder.addFormDataPart("longitud_visita", java.math.BigDecimal.valueOf(it).toPlainString()) }
                }

                item.nombreFactura?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nombre_factura", it) }
                item.nit?.takeIf { it.isNotBlank() }?.let { builder.addFormDataPart("nit", it) }
                item.latitude?.let { builder.addFormDataPart("latitude", java.math.BigDecimal.valueOf(it).toPlainString()) }
                item.longitude?.let { builder.addFormDataPart("longitude", java.math.BigDecimal.valueOf(it).toPlainString()) }
                item.accuracy?.let { builder.addFormDataPart("accuracy", String.format(Locale.US, "%.2f", it)) }

                // Archivo binario de foto de fachada (compresión JPEG 75% en archivo temporal)
                var hasPhoto = false
                var preparedPhoto: ExifMetadataHelper.PreparedUploadPhoto? = null
                if (file != null && file.exists()) {
                    preparedPhoto = ExifMetadataHelper.prepareUploadPhoto(appContext.cacheDir, file)
                    val photoBody = preparedPhoto.file.asRequestBody("image/jpeg".toMediaTypeOrNull())
                    builder.addFormDataPart("photo", preparedPhoto.uploadFileName, photoBody)
                    hasPhoto = true
                }

                val body = builder.build()
                val response = try {
                    SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = hasPhoto) {
                        if (item.tipoRegistro == "EDICION") {
                            apiService.postEdicion(body)
                        } else {
                            apiService.postAlta(body)
                        }
                    }
                } finally {
                    // Eliminar siempre el archivo temporal comprimido una vez enviada la petición
                    preparedPhoto?.cleanup()
                }

                val code = response.code()
                when {
                    SyncUploadCoordinator.isUnauthorized(code) -> {
                        Log.w(TAG, "HTTP 401 en SaneamientoSyncWorker: sesión revocada, deteniendo sincronización.")
                        return@withContext Result.failure()
                    }
                    SyncUploadCoordinator.isSuccessOrDuplicate(code) -> {
                        saneamientoDao.markAsSynced(item.id)
                        if (file != null && file.exists()) {
                            try {
                                file.delete()
                            } catch (_: Exception) {
                            }
                        }
                        Log.d(TAG, "Registro saneamiento/alta ID ${item.id} (${item.tipoRegistro}) sincronizado exitosamente.")
                    }
                    SyncUploadCoordinator.shouldPauseAndRetry(code) -> {
                        Log.w(TAG, "Servidor ocupado (HTTP $code) en saneamiento ID ${item.id}. Pausando lote.")
                        SyncUploadCoordinator.coolDownOnServerPressure(code, response.headers()["Retry-After"])
                        hitTransientError = true
                        break
                    }
                    else -> {
                        Log.e(TAG, "Error backend al enviar saneamiento ID ${item.id}: Code $code, Error: ${response.errorBody()?.string()}")
                        skippedPermanentIds.add(item.id)
                    }
                }
            } catch (e: Exception) {
                hitTransientError = true
                Log.e(TAG, "Excepción al sincronizar registro saneamiento ID ${item.id}", e)
                break
            }
        }

        if (hitTransientError) {
            return@withContext Result.retry()
        }

        if (saneamientoDao.getPendingSync().any { it.id !in skippedPermanentIds }) {
            SyncScheduler.enqueueSaneamientoSync(
                context = appContext,
                delaySeconds = SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS,
                policy = ExistingWorkPolicy.APPEND_OR_REPLACE
            )
        }

        Result.success()
    }
}
