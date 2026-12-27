package com.alvarosega.trackingventas.innovaciones.data.repository

import android.content.Context
import android.util.Log
import com.alvarosega.trackingventas.data.local.dao.InnovacionDao
import com.alvarosega.trackingventas.data.local.entity.InnovacionEntity
import com.alvarosega.trackingventas.innovaciones.data.remote.InnovacionesApiService
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionFotoDto
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionesResponseDto
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repositorio offline-first del módulo Innovaciones (múltiples fotografías + precios en vivo).
 * - Consulta `GET /api/innovaciones` aprovechando ETag / 304 Not Modified de OkHttp.
 * - Persiste el listado en Room (`innovacion_local`) para consulta 100% offline.
 * - Las fotografías se cachean en disco automáticamente con Coil (50 MB en `coil_image_cache`).
 */
@Singleton
class InnovacionesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: InnovacionesApiService,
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
        private const val LEGACY_3D_DIR = "innovaciones_3d"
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
     * Limpia cualquier directorio legado `innovaciones_3d` que pudiera quedar en disco tras
     * retirar el soporte 3D `.glb`.
     */
    private fun cleanupLegacy3dCacheIfPresent() {
        try {
            val legacyDir = File(context.filesDir, LEGACY_3D_DIR)
            if (legacyDir.exists()) {
                legacyDir.deleteRecursively()
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Consulta `GET /api/innovaciones` aprovechando automáticamente OkHttp Cache / ETag 304
     * y persiste la respuesta en Room para operación 100% offline.
     */
    suspend fun fetchInnovaciones(mes: String? = null): Result<InnovacionesResponseDto> =
        withContext(Dispatchers.IO) {
            cleanupLegacy3dCacheIfPresent()
            try {
                val response = apiService.getInnovaciones(mes = mes)
                Log.d(
                    TAG,
                    "GET /api/innovaciones HTTP ${response.code()} (net=${response.raw().networkResponse?.code})"
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val normalizedItems = body.data
                        .map { item ->
                            item.copy(
                                fotos = item.fotos
                                    .filter { it.hasValidUrl }
                                    .sortedWith(compareBy<InnovacionFotoDto> { it.orden }.thenBy { it.id })
                            )
                        }
                        .sortedWith(
                            compareByDescending<InnovacionDto> { it.destacado }
                                .thenBy { it.orden }
                                .thenBy { it.id }
                        )
                    val sorted = body.copy(data = normalizedItems)
                    if (mes.isNullOrBlank()) {
                        saveSnapshot(sorted)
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
}
