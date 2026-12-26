package com.alvarosega.trackingventas.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkerParameters
import com.alvarosega.trackingventas.data.local.dao.InventarioClienteDao
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.InventarioItemPayloadDto
import com.alvarosega.trackingventas.data.remote.dto.InventarioRequestDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class InventarioSyncWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val inventarioClienteDao: InventarioClienteDao,
    private val apiService: VisitaApiService
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "INVENTARIO_SYNC"
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val pendientes = inventarioClienteDao.getPendingSync()
        if (pendientes.isEmpty()) {
            Log.d(TAG, "No hay inventarios de PDV pendientes de sincronizar")
            return@withContext Result.success()
        }

        SyncUploadCoordinator.applyBatchStartJitter()

        val batch = pendientes.take(SyncUploadCoordinator.MAX_JSON_ITEMS_PER_BATCH)
        val skippedPermanentIds = mutableSetOf<Long>()
        var hitTransientError = false

        for (item in batch) {
            try {
                val clientCode = item.codigoCliente ?: item.clienteId
                val clientName = item.clienteNombre ?: ""

                val itemType = object : TypeToken<List<InventarioItemPayloadDto>>() {}.type
                val itemsList: List<InventarioItemPayloadDto> = Gson().fromJson(item.itemsJson, itemType) ?: emptyList()

                if (itemsList.isEmpty()) {
                    Log.e(TAG, "Inventario ID ${item.id} no tiene ítems censados. Se omite.")
                    skippedPermanentIds.add(item.id)
                    continue
                }

                val request = InventarioRequestDto(
                    uuid = item.uuid,
                    clienteId = item.clienteId.toLongOrNull() ?: 0L,
                    codigoCliente = clientCode,
                    clienteNombre = clientName,
                    fechaRegistro = item.createdAt,
                    latitude = item.latitude,
                    longitude = item.longitude,
                    accuracy = item.accuracy?.toDouble(),
                    isMockLocation = item.isMockLocation,
                    observaciones = item.comments,
                    items = itemsList
                )

                Log.d(TAG, "Enviando Inventario JSON ID ${item.id} (UUID: ${item.uuid}, Cliente: ${item.clienteId}, Items: ${itemsList.size})")

                val response = SyncUploadCoordinator.executePacedUpload(isMultipartPhoto = false) {
                    apiService.storeInventarioClienteJson(request)
                }

                val code = response.code()
                Log.d(TAG, "storeInventarioClienteJson HTTP Status: $code")

                when {
                    SyncUploadCoordinator.isUnauthorized(code) -> {
                        Log.w(TAG, "HTTP 401 en InventarioSyncWorker: sesión revocada, deteniendo sincronización.")
                        return@withContext Result.failure()
                    }
                    SyncUploadCoordinator.isSuccessOrDuplicate(code) -> {
                        val body = response.body()
                        val isSuccess = body?.success == true || body?.idempotent == true || response.isSuccessful || code == 409
                        if (isSuccess) {
                            inventarioClienteDao.markAsSynced(item.id)
                            Log.d(TAG, "Inventario de PDV local ID ${item.id} sincronizado correctamente")
                        } else {
                            Log.e(TAG, "Respuesta no exitosa para inventario ID ${item.id}: ${body?.message}")
                            skippedPermanentIds.add(item.id)
                        }
                    }
                    SyncUploadCoordinator.shouldPauseAndRetry(code) -> {
                        Log.w(TAG, "Servidor ocupado (HTTP $code) en inventario ID ${item.id}. Pausando lote.")
                        SyncUploadCoordinator.coolDownOnServerPressure(code, response.headers()["Retry-After"])
                        hitTransientError = true
                        break
                    }
                    else -> {
                        val errBody = response.errorBody()?.string()
                        Log.e(TAG, "Error HTTP $code sincronizando inventario ID ${item.id} (se continúa): $errBody")
                        skippedPermanentIds.add(item.id)
                    }
                }
            } catch (e: Exception) {
                hitTransientError = true
                Log.e(TAG, "Excepción al sincronizar inventario de PDV ID ${item.id}", e)
                break
            }
        }

        if (hitTransientError) {
            return@withContext Result.retry()
        }

        if (inventarioClienteDao.getPendingSync().any { it.id !in skippedPermanentIds }) {
            SyncScheduler.enqueueInventarioSync(
                context = appContext,
                delaySeconds = SyncUploadCoordinator.NEXT_BATCH_DELAY_SECONDS,
                policy = ExistingWorkPolicy.APPEND_OR_REPLACE
            )
        }

        Result.success()
    }
}
