package com.alvarosega.trackingventas.innovaciones.data.local

import android.content.Context
import android.util.Log
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.util.WifiNetworkChecker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gestiona la descarga bajo demanda y la caché permanente en disco de los modelos 3D (.glb)
 * en `context.filesDir/innovaciones_3d/innov_${id}_${updatedAtHash}.glb`.
 *
 * Garantiza:
 * - 0 bytes de red al abrir un modelo previamente descargado.
 * - Escritura atómica (.tmp -> .glb) + validación de cabecera binaria glTF ("glTF").
 * - Limpieza automática de versiones antiguas cuando cambia `updated_at` o cuando
 *   una innovación deja de venir en el listado activo.
 */
@Singleton
class InnovacionModelCacheManager @Inject constructor(
    @ApplicationContext context: Context,
    private val okHttpClient: OkHttpClient
) {
    private val appContext: Context = context.applicationContext
    private val modelsDir: File = File(appContext.filesDir, MODELS_DIR_NAME)

    /**
     * Excepción lanzada cuando se intenta descargar un modelo 3D `.glb` sin conexión WiFi
     * (`NetworkCapabilities.TRANSPORT_WIFI`). Garantiza 0 MB consumidos en datos móviles.
     */
    class WifiRequiredException(
        message: String = WIFI_REQUIRED_MESSAGE
    ) : IOException(message)

    companion object {
        private const val TAG = "INNOV_3D_CACHE"
        const val MODELS_DIR_NAME = "innovaciones_3d"
        const val WIFI_REQUIRED_MESSAGE = "El modelo 3D se descargará cuando estés conectado a WiFi"
        private const val BUFFER_SIZE = 16 * 1024
        private const val MIN_GLB_HEADER_BYTES = 12L

        /**
         * Hash determinístico de 12 caracteres hex a partir de `updated_at`.
         */
        fun computeUpdatedAtHash(updatedAt: String?): String {
            val normalized = updatedAt?.trim().orEmpty().ifEmpty { "v0" }
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(normalized.toByteArray(Charsets.UTF_8))
            return digest.take(6).joinToString("") { "%02x".format(it) }
        }

        fun expectedFileName(id: Long, updatedAt: String?): String {
            return "innov_${id}_${computeUpdatedAtHash(updatedAt)}.glb"
        }

        /**
         * Valida que el archivo exista y comience con los 4 bytes mágicos de glTF binario ("glTF").
         */
        fun isValidGlbFile(file: File): Boolean {
            if (!file.exists() || !file.isFile || file.length() < MIN_GLB_HEADER_BYTES) return false
            return try {
                val header = ByteArray(4)
                file.inputStream().use { input ->
                    if (input.read(header) < 4) return false
                }
                header[0] == 0x67.toByte() && // 'g'
                    header[1] == 0x6C.toByte() && // 'l'
                    header[2] == 0x54.toByte() && // 'T'
                    header[3] == 0x46.toByte()    // 'F'
            } catch (_: Exception) {
                false
            }
        }

        /**
         * Elimina versiones obsoletas (otro `updated_at`) o modelos de innovaciones que ya
         * no forman parte del listado activo.
         */
        fun cleanupStaleModelsInDir(dir: File, activeItems: List<InnovacionDto>): Int {
            if (!dir.exists() || !dir.isDirectory) return 0
            val activeExpectedNames = activeItems
                .filter { it.hasValid3dModel }
                .map { expectedFileName(it.id, it.updatedAt) }
                .toSet()

            var deletedCount = 0
            dir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                val name = file.name
                val shouldDelete = when {
                    name.endsWith(".glb") -> name !in activeExpectedNames
                    name.endsWith(".tmp") -> (System.currentTimeMillis() - file.lastModified()) > 5 * 60 * 1000L
                    else -> false
                }
                if (shouldDelete && file.delete()) {
                    deletedCount++
                }
            }
            return deletedCount
        }

        fun formatBytes(bytes: Long?): String {
            if (bytes == null || bytes <= 0L) return ""
            return when {
                bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
                bytes >= 1024L -> String.format(Locale.US, "%d KB", (bytes + 512L) / 1024L)
                else -> "$bytes B"
            }
        }
    }

    private fun ensureDir(): File {
        if (!modelsDir.exists()) {
            modelsDir.mkdirs()
        }
        return modelsDir
    }

    fun getTargetFile(item: InnovacionDto): File {
        return File(ensureDir(), expectedFileName(item.id, item.updatedAt))
    }

    fun getCachedModelFile(item: InnovacionDto): File? {
        if (!item.hasValid3dModel) return null
        val target = File(modelsDir, expectedFileName(item.id, item.updatedAt))
        return if (isValidGlbFile(target)) target else null
    }

    fun isModelCached(item: InnovacionDto): Boolean = getCachedModelFile(item) != null

    fun getCachedIds(items: List<InnovacionDto>): Set<Long> {
        return items.filter { isModelCached(it) }.map { it.id }.toSet()
    }

    fun cleanupStaleModels(activeItems: List<InnovacionDto>) {
        val deleted = cleanupStaleModelsInDir(modelsDir, activeItems)
        if (deleted > 0) {
            Log.d(TAG, "Limpieza de modelos 3D obsoletos: $deleted archivo(s) eliminado(s)")
        }
    }

    fun isWifiAvailable(): Boolean = WifiNetworkChecker.isConnectedToWifi(appContext)

    /**
     * Descarga el archivo `.glb` EXCLUSIVAMENTE en WiFi (`TRANSPORT_WIFI`)
     * o devuelve al instante el archivo ya cacheado en disco (0 bytes de red).
     */
    suspend fun getOrDownloadModel(
        item: InnovacionDto,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val existing = getCachedModelFile(item)
        if (existing != null) {
            onProgress(1f)
            return@withContext Result.success(existing)
        }

        // Regla estricta: NUNCA descargar archivos .glb por datos móviles (3G/4G/5G)
        if (!WifiNetworkChecker.isConnectedToWifi(appContext)) {
            Log.d(TAG, "Bloqueada descarga 3D id=${item.id}: sin WiFi (TRANSPORT_WIFI requerido)")
            return@withContext Result.failure(WifiRequiredException())
        }

        val url = item.modelo3dUrl?.trim()
        if (url.isNullOrBlank()) {
            return@withContext Result.failure(IllegalArgumentException("URL de modelo 3D no disponible"))
        }

        val targetFile = getTargetFile(item)
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")

        try {
            if (tempFile.exists()) tempFile.delete()

            // No duplicar binarios .glb dentro de la caché HTTP de 10 MB destinada a JSON/ETag
            val request = Request.Builder()
                .url(url)
                .cacheControl(CacheControl.Builder().noStore().build())
                .get()
                .build()

            val call = okHttpClient.newCall(request)
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Error descargando modelo 3D (HTTP ${response.code})")
                    )
                }

                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Respuesta vacía del servidor"))

                val declaredTotal = body.contentLength().takeIf { it > 0L }
                    ?: item.modelo3dSizeBytes?.takeIf { it > 0L }
                    ?: -1L

                onProgress(0.02f)

                var downloaded = 0L
                val buffer = ByteArray(BUFFER_SIZE)
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (declaredTotal > 0L) {
                                val pct = (downloaded.toFloat() / declaredTotal.toFloat()).coerceIn(0.02f, 0.99f)
                                onProgress(pct)
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (!isValidGlbFile(tempFile)) {
                tempFile.delete()
                return@withContext Result.failure(
                    IllegalStateException("El archivo descargado no es un modelo 3D (.glb) válido")
                )
            }

            if (targetFile.exists()) targetFile.delete()
            val renamed = tempFile.renameTo(targetFile)
            if (!renamed) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            // Limpiar versiones previas del mismo ID con otro updated_at
            modelsDir.listFiles()?.forEach { candidate ->
                if (candidate.isFile &&
                    candidate.name.startsWith("innov_${item.id}_") &&
                    candidate.name.endsWith(".glb") &&
                    candidate.name != targetFile.name
                ) {
                    candidate.delete()
                }
            }

            onProgress(1f)
            Log.d(TAG, "Modelo 3D guardado en disco: ${targetFile.name} (${targetFile.length()} bytes)")
            Result.success(targetFile)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Log.w(TAG, "Fallo descargando modelo 3D id=${item.id}", e)
            Result.failure(e)
        }
    }
}
