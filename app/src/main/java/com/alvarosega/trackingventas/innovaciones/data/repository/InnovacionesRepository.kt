package com.alvarosega.trackingventas.innovaciones.data.repository

import android.content.Context
import android.util.Log
import com.alvarosega.trackingventas.data.local.dao.InnovacionDao
import com.alvarosega.trackingventas.data.local.entity.InnovacionEntity
import com.alvarosega.trackingventas.innovaciones.data.local.InnovacionModelCacheManager
import com.alvarosega.trackingventas.innovaciones.data.remote.InnovacionesApiService
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionesResponseDto
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InnovacionesRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val apiService: InnovacionesApiService,
    private val modelCacheManager: InnovacionModelCacheManager,
    private val innovacionDao: InnovacionDao
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    @Volatile
    private var memorySnapshot: InnovacionesResponseDto? = null

    companion object {
        private const val TAG = "INNOVACIONES_REPO"
        private const val PREFS_NAME = "innovaciones_snapshot_prefs"
        private const val KEY_SNAPSHOT_JSON = "last_innovaciones_response_json"
    }

    fun getCachedSnapshot(): InnovacionesResponseDto? {
        memorySnapshot?.let { return it }
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null) ?: return null
        return try {
            gson.fromJson(raw, InnovacionesResponseDto::class.java)?.also {
                memorySnapshot = it
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getCachedSnapshotFromRoom(): InnovacionesResponseDto? = withContext(Dispatchers.IO) {
        val entities = innovacionDao.getAll()
        if (entities.isEmpty()) return@withContext getCachedSnapshot()
        val parsed = entities.mapNotNull { entity ->
            try {
                gson.fromJson(entity.payloadJson, InnovacionDto::class.java)
            } catch (_: Exception) {
                null
            }
        }
        if (parsed.isEmpty()) return@withContext getCachedSnapshot()
        InnovacionesResponseDto(
            status = "success",
            mesActual = entities.firstOrNull()?.mesActual,
            total = parsed.size,
            data = parsed
        ).also { memorySnapshot = it }
    }

    private suspend fun saveSnapshot(response: InnovacionesResponseDto) {
        memorySnapshot = response
        prefs.edit()
            .putString(KEY_SNAPSHOT_JSON, gson.toJson(response))
            .apply()
        val entities = response.data.map { dto ->
            InnovacionEntity(
                id = dto.id,
                mesActual = response.mesActual,
                destacado = dto.destacado,
                orden = dto.orden,
                payloadJson = gson.toJson(dto)
            )
        }
        innovacionDao.replaceAll(entities)
    }

    /**
     * Consulta GET /api/innovaciones aprovechando automáticamente OkHttp Cache / ETag 304.
     * Solo guarda JSON ligero en Room (NUNCA descarga archivos `.glb` automáticamente).
     */
    suspend fun fetchInnovaciones(mes: String? = null): Result<InnovacionesResponseDto> =
        withContext(Dispatchers.IO) {
            try {
                val response = apiService.getInnovaciones(mes = mes)
                Log.d(
                    TAG,
                    "GET /api/innovaciones HTTP ${response.code()} (net=${response.raw().networkResponse?.code})"
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val sorted = body.copy(
                        data = body.data.sortedWith(
                            compareByDescending<InnovacionDto> { it.destacado }
                                .thenBy { it.orden }
                                .thenBy { it.id }
                        )
                    )
                    if (mes.isNullOrBlank()) {
                        saveSnapshot(sorted)
                        modelCacheManager.cleanupStaleModels(sorted.data)
                    }
                    Result.success(sorted)
                } else {
                    Result.failure(
                        IllegalStateException("No se pudo obtener Innovaciones (HTTP ${response.code()})")
                    )
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error consultando /api/innovaciones", e)
                Result.failure(e)
            }
        }

    fun isWifiConnected(): Boolean = modelCacheManager.isWifiAvailable()

    fun getCachedModelFile(item: InnovacionDto): File? = modelCacheManager.getCachedModelFile(item)

    fun getCachedModelIds(items: List<InnovacionDto>): Set<Long> = modelCacheManager.getCachedIds(items)

    suspend fun getOrDownloadModel(
        item: InnovacionDto,
        onProgress: (Float) -> Unit
    ): Result<File> = modelCacheManager.getOrDownloadModel(item, onProgress)
}
