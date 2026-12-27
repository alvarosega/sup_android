package com.alvarosega.trackingventas.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ExifMetadataHelper {

    private const val TAG = "PHOTO_COMPRESS"
    private const val UPLOAD_TMP_DIR_NAME = "upload_compressed_tmp"
    const val PENDING_UPLOADS_DIR_NAME = "pending_uploads"
    private const val MAX_ORIGINAL_TRY_LONG_SIDE_PX = 1920
    private const val MAX_LONG_SIDE_PX = 1280
    private const val FALLBACK_LONG_SIDE_PX = 960
    const val JPEG_UPLOAD_QUALITY = 75
    const val DEFAULT_MAX_UPLOAD_BYTES = 380_000L // Objetivo ~250–400 KB por foto

    private val PRESERVED_EXIF_TAGS = listOf(
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_USER_COMMENT
    )

    /**
     * Resultado de preparar una imagen para subida multipart.
     * Si [isTempFile] es true, el archivo temporal DEBE eliminarse con [cleanup] al terminar la petición HTTP.
     */
    data class PreparedUploadPhoto(
        val file: File,
        val uploadFileName: String,
        val isTempFile: Boolean
    ) {
        fun cleanup() {
            if (isTempFile) {
                try {
                    if (file.exists()) {
                        file.delete()
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    /**
     * Comprime una foto a JPEG calidad 75% manteniendo proporción y orientación EXIF y la guarda
     * en `<filesDir>/pending_uploads/` ANTES de registrar el elemento en la cola offline `sync_outbox`.
     * Si el archivo origen ya está dentro de `pending_uploads/`, lo normaliza in-place.
     */
    fun compressToPendingUpload(
        filesDir: File,
        sourceFile: File,
        quality: Int = JPEG_UPLOAD_QUALITY,
        maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES
    ): File {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return sourceFile
        val pendingDir = File(filesDir, PENDING_UPLOADS_DIR_NAME).apply { mkdirs() }
        if (sourceFile.parentFile?.absolutePath == pendingDir.absolutePath) {
            ensureUploadSize(sourceFile, maxBytes)
            return sourceFile
        }

        val targetFile = File(pendingDir, "pending_${UUID.randomUUID()}.jpg")
        return try {
            val preservedTags = readPreservedExifTags(sourceFile)
            val orientation = readExifOrientation(sourceFile)
            if (isJpegFile(sourceFile) &&
                orientation == ExifInterface.ORIENTATION_NORMAL &&
                sourceFile.length() <= maxBytes
            ) {
                sourceFile.copyTo(targetFile, overwrite = true)
            } else {
                val ok = compressSourceIntoTarget(
                    sourceFile = sourceFile,
                    targetFile = targetFile,
                    maxBytes = maxBytes,
                    jpegQuality = quality
                )
                if (!ok || !targetFile.exists() || targetFile.length() <= 0L) {
                    targetFile.delete()
                    return sourceFile
                }
                applyPreservedExifTags(targetFile, preservedTags)
            }
            Log.d(
                TAG,
                "compressToPendingUpload ${sourceFile.name} -> ${targetFile.name} (${sourceFile.length() / 1024} KB -> ${targetFile.length() / 1024} KB, JPEG $quality%)"
            )
            // Eliminar archivo temporal de captura original si ya copiamos la versión comprimida a pending_uploads
            try {
                if (sourceFile.absolutePath != targetFile.absolutePath && sourceFile.exists()) {
                    sourceFile.delete()
                }
            } catch (_: Exception) {
            }
            targetFile
        } catch (t: Throwable) {
            Log.w(TAG, "Fallo en compressToPendingUpload para ${sourceFile.name}, usando archivo origen", t)
            if (targetFile.exists()) targetFile.delete()
            ensureUploadSize(sourceFile, maxBytes)
            sourceFile
        }
    }

    /**
     * Comprime localmente [sourceFile] en un archivo JPEG temporal (calidad 75%, orientación EXIF
     * respetada, sin recorte ni deformación y manteniendo las dimensiones originales siempre que
     * quepa dentro de [maxBytes] ~250–400 KB; si supera el presupuesto, escala proporcionalmente).
     *
     * El archivo temporal se crea en `<cacheDir>/upload_compressed_tmp/` y el caller debe invocar
     * [PreparedUploadPhoto.cleanup] en un bloque `finally` una vez enviada la petición.
     */
    fun prepareUploadPhoto(
        cacheDir: File,
        sourceFile: File,
        quality: Int = JPEG_UPLOAD_QUALITY,
        maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES
    ): PreparedUploadPhoto {
        val uploadName = ensureJpgExtension(sourceFile.name)
        if (!sourceFile.exists() || sourceFile.length() <= 0L) {
            return PreparedUploadPhoto(sourceFile, uploadName, isTempFile = false)
        }

        val beforeBytes = sourceFile.length()
        val tmpDir = File(cacheDir, UPLOAD_TMP_DIR_NAME).apply { mkdirs() }
        cleanupStaleTempFiles(tmpDir)

        val tempFile = File(tmpDir, "upload_${UUID.randomUUID()}.jpg")
        return try {
            val preservedTags = readPreservedExifTags(sourceFile)
            val orientation = readExifOrientation(sourceFile)

            // Si ya es un JPEG con orientación normal y dentro del presupuesto (ej. ya comprimido en captura),
            // crea copia temporal limpia o re-comprime a calidad 75% solo si hace falta.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) {
                tempFile.delete()
                return PreparedUploadPhoto(sourceFile, uploadName, isTempFile = false)
            }

            if (isJpegFile(sourceFile) &&
                orientation == ExifInterface.ORIENTATION_NORMAL &&
                beforeBytes <= maxBytes
            ) {
                sourceFile.copyTo(tempFile, overwrite = true)
                Log.d(
                    TAG,
                    "prepareUploadPhoto ${sourceFile.name}: ya optimizada (${beforeBytes / 1024} KB, ${width}x${height})"
                )
                return PreparedUploadPhoto(tempFile, uploadName, isTempFile = true)
            }

            val compressed = compressSourceIntoTarget(
                sourceFile = sourceFile,
                targetFile = tempFile,
                maxBytes = maxBytes,
                jpegQuality = quality
            )
            if (!compressed || !tempFile.exists() || tempFile.length() <= 0L) {
                tempFile.delete()
                return PreparedUploadPhoto(sourceFile, uploadName, isTempFile = false)
            }

            applyPreservedExifTags(tempFile, preservedTags)
            Log.d(
                TAG,
                "prepareUploadPhoto ${sourceFile.name}: ${beforeBytes / 1024} KB -> ${tempFile.length() / 1024} KB (calidad $quality%)"
            )
            PreparedUploadPhoto(tempFile, uploadName, isTempFile = true)
        } catch (t: Throwable) {
            Log.e(TAG, "Error preparando foto comprimida temporal para ${sourceFile.name}", t)
            if (tempFile.exists()) tempFile.delete()
            ensureUploadSize(sourceFile, maxBytes)
            PreparedUploadPhoto(sourceFile, uploadName, isTempFile = false)
        }
    }

    /**
     * Corrige orientación EXIF, comprime en JPEG 75% (preservando proporción exacta sin recorte ni
     * deformación, objetivo ~250–400 KB) e inyecta metadatos EXIF oficiales sellados con el
     * timestamp del servidor y las coordenadas GPS.
     */
    fun compressAndInjectMetadata(
        photoFile: File,
        location: Location?,
        sellerCode: String,
        serverTimeMillis: Long,
        maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES
    ) {
        if (!photoFile.exists() || photoFile.length() <= 0L) return

        val beforeBytes = photoFile.length()
        try {
            val compressed = compressFileToBudget(
                photoFile = photoFile,
                maxBytes = maxBytes,
                initialQuality = JPEG_UPLOAD_QUALITY
            )
            if (!compressed) {
                Log.w(TAG, "No se pudo decodificar ${photoFile.name} (${beforeBytes / 1024} KB)")
                return
            }

            // Inyectar metadatos EXIF limpios (orientación normal porque ya se aplicó al bitmap)
            val exif = ExifInterface(photoFile.absolutePath)
            exif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )

            val gpsDate = SimpleDateFormat("yyyy:MM:dd", Locale.US).format(Date(serverTimeMillis))
            val gpsTime = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(serverTimeMillis))
            exif.setAttribute(ExifInterface.TAG_GPS_DATESTAMP, gpsDate)
            exif.setAttribute(ExifInterface.TAG_GPS_TIMESTAMP, gpsTime)

            if (location != null) {
                val latRef = if (location.latitude >= 0) "N" else "S"
                exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, decimalToDms(abs(location.latitude)))
                exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, latRef)

                val lonRef = if (location.longitude >= 0) "E" else "W"
                exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, decimalToDms(abs(location.longitude)))
                exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, lonRef)

                val isMock = LocationAntiSpoofingHelper.isMockFlagSet(location)
                exif.setAttribute(
                    ExifInterface.TAG_USER_COMMENT,
                    "SELLER:$sellerCode|ACCURACY:${location.accuracy}|MOCK:$isMock"
                )
            } else {
                exif.setAttribute(
                    ExifInterface.TAG_USER_COMMENT,
                    "SELLER:$sellerCode|SOURCE:CAMERAX"
                )
            }

            exif.saveAttributes()
            Log.d(
                TAG,
                "compressAndInjectMetadata ${photoFile.name}: ${beforeBytes / 1024} KB -> ${photoFile.length() / 1024} KB"
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Error comprimiendo/inyectando EXIF en ${photoFile.name}", t)
            ensureUploadSize(photoFile, maxBytes)
        }
    }

    /**
     * Comprime siempre in-place a JPEG calidad 75% respetando dimensiones (dentro del presupuesto),
     * relación de aspecto, orientación EXIF y metadatos preservados (para fotos de cámara/galería).
     */
    fun compressToJpeg75(photoFile: File, maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES) {
        if (!photoFile.exists() || photoFile.length() <= 0L) return
        val beforeBytes = photoFile.length()
        try {
            val preservedTags = readPreservedExifTags(photoFile)
            val compressed = compressFileToBudget(
                photoFile = photoFile,
                maxBytes = maxBytes,
                initialQuality = JPEG_UPLOAD_QUALITY
            )
            if (!compressed) {
                Log.w(TAG, "compressToJpeg75 no pudo decodificar ${photoFile.name} (${beforeBytes / 1024} KB)")
                return
            }
            applyPreservedExifTags(photoFile, preservedTags)
            Log.d(
                TAG,
                "compressToJpeg75 ${photoFile.name}: ${beforeBytes / 1024} KB -> ${photoFile.length() / 1024} KB (JPEG $JPEG_UPLOAD_QUALITY%)"
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Error en compressToJpeg75 para ${photoFile.name}", t)
            ensureUploadSize(photoFile, maxBytes)
        }
    }

    /**
     * Red de seguridad in-place: si una foto acumulada offline o de galería supera [maxBytes]
     * o tiene orientación EXIF rotada, la normaliza y comprime en JPEG calidad 75% preservando EXIF.
     */
    fun ensureUploadSize(photoFile: File, maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES) {
        if (!photoFile.exists()) return
        val orientation = readExifOrientation(photoFile)
        if (photoFile.length() <= maxBytes &&
            orientation == ExifInterface.ORIENTATION_NORMAL &&
            isJpegFile(photoFile)
        ) {
            return
        }

        val beforeBytes = photoFile.length()
        try {
            val preservedTags = readPreservedExifTags(photoFile)
            val compressed = compressFileToBudget(
                photoFile = photoFile,
                maxBytes = maxBytes,
                initialQuality = JPEG_UPLOAD_QUALITY
            )
            if (!compressed) {
                Log.w(TAG, "ensureUploadSize no pudo decodificar ${photoFile.name} (${beforeBytes / 1024} KB)")
                return
            }

            applyPreservedExifTags(photoFile, preservedTags)

            Log.d(
                TAG,
                "ensureUploadSize ${photoFile.name}: ${beforeBytes / 1024} KB -> ${photoFile.length() / 1024} KB"
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Error en ensureUploadSize para ${photoFile.name} (${beforeBytes / 1024} KB)", t)
        }
    }

    private fun compressFileToBudget(
        photoFile: File,
        maxBytes: Long,
        initialQuality: Int
    ): Boolean {
        val tmpFile = File(photoFile.parentFile, "${photoFile.name}.tmp")
        return try {
            val ok = compressSourceIntoTarget(
                sourceFile = photoFile,
                targetFile = tmpFile,
                maxBytes = maxBytes,
                jpegQuality = initialQuality
            )
            if (ok && tmpFile.exists() && tmpFile.length() > 0L) {
                if (!tmpFile.renameTo(photoFile)) {
                    tmpFile.inputStream().use { input ->
                        FileOutputStream(photoFile).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    tmpFile.delete()
                }
                true
            } else {
                false
            }
        } finally {
            if (tmpFile.exists()) {
                tmpFile.delete()
            }
        }
    }

    /**
     * Comprime [sourceFile] hacia [targetFile] respetando la orientación EXIF y sin recortar ni
     * deformar. Intenta primero conservar dimensiones originales a calidad [jpegQuality] (75%) si
     * la imagen no excede [MAX_ORIGINAL_TRY_LONG_SIDE_PX]; si supera [maxBytes], escala
     * proporcionalmente manteniendo la relación de aspecto exacta.
     */
    private fun compressSourceIntoTarget(
        sourceFile: File,
        targetFile: File,
        maxBytes: Long,
        jpegQuality: Int
    ): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        val originalMaxSide = max(bounds.outWidth, bounds.outHeight)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        // 1. Si las dimensiones originales son manejables, intenta conservar exactamente width x height a calidad 75%
        if (originalMaxSide <= MAX_ORIGINAL_TRY_LONG_SIDE_PX) {
            val originalOriented = decodeScaledAndOriented(sourceFile, maxLongSidePx = null)
            if (originalOriented != null) {
                try {
                    writeJpeg(originalOriented, targetFile, jpegQuality)
                    if (targetFile.length() in 1L..maxBytes) {
                        return true
                    }
                } finally {
                    originalOriented.recycle()
                }
            }
        }

        // 2. Escala proporcionalmente (sin recorte ni deformación) y comprime a calidad 75% (con fallback suave)
        val primaryBitmap = decodeScaledAndOriented(sourceFile, MAX_LONG_SIDE_PX) ?: return false
        try {
            writeCompressedWithBudget(
                bitmap = primaryBitmap,
                targetFile = targetFile,
                maxBytes = maxBytes,
                qualitySteps = listOf(jpegQuality, 65, 55)
            )
        } finally {
            primaryBitmap.recycle()
        }

        // 3. Segundo pase proporcional si la textura es extrema y aún supera maxBytes
        if (targetFile.length() > maxBytes) {
            val smallerBitmap = decodeScaledAndOriented(sourceFile, FALLBACK_LONG_SIDE_PX)
            if (smallerBitmap != null) {
                try {
                    writeCompressedWithBudget(
                        bitmap = smallerBitmap,
                        targetFile = targetFile,
                        maxBytes = maxBytes,
                        qualitySteps = listOf(jpegQuality, 60, 50)
                    )
                } finally {
                    smallerBitmap.recycle()
                }
            }
        }

        return targetFile.exists() && targetFile.length() > 0L
    }

    private fun decodeScaledAndOriented(photoFile: File, maxLongSidePx: Int?): Bitmap? {
        val orientation = readExifOrientation(photoFile)

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(photoFile.absolutePath, boundsOptions)
        val originalWidth = boundsOptions.outWidth
        val originalHeight = boundsOptions.outHeight
        if (originalWidth <= 0 || originalHeight <= 0) return null

        val maxDim = max(originalWidth, originalHeight)
        var sampleSize = 1
        if (maxLongSidePx != null) {
            while ((maxDim / sampleSize) > maxLongSidePx * 2) {
                sampleSize *= 2
            }
        }

        var decoded: Bitmap? = null
        var attempt = 0
        while (decoded == null && attempt < 3) {
            try {
                val decodeOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                decoded = BitmapFactory.decodeFile(photoFile.absolutePath, decodeOptions)
            } catch (oom: OutOfMemoryError) {
                Log.w(TAG, "OOM decodificando ${photoFile.name} con sampleSize=$sampleSize, reintentando", oom)
                sampleSize *= 2
                attempt++
            }
        }
        val baseBitmap = decoded ?: return null

        val orientedBitmap = applyExifOrientation(baseBitmap, orientation)
        if (orientedBitmap != baseBitmap) {
            baseBitmap.recycle()
        }

        if (maxLongSidePx == null) {
            return orientedBitmap
        }

        val currentMaxSide = max(orientedBitmap.width, orientedBitmap.height)
        if (currentMaxSide <= maxLongSidePx) {
            return orientedBitmap
        }

        val scale = maxLongSidePx.toFloat() / currentMaxSide.toFloat()
        val targetWidth = (orientedBitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (orientedBitmap.height * scale).roundToInt().coerceAtLeast(1)
        val scaledBitmap = Bitmap.createScaledBitmap(orientedBitmap, targetWidth, targetHeight, true)
        if (scaledBitmap != orientedBitmap) {
            orientedBitmap.recycle()
        }
        return scaledBitmap
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun writeJpeg(bitmap: Bitmap, targetFile: File, quality: Int) {
        FileOutputStream(targetFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.flush()
        }
    }

    private fun writeCompressedWithBudget(
        bitmap: Bitmap,
        targetFile: File,
        maxBytes: Long,
        qualitySteps: List<Int>
    ) {
        for (quality in qualitySteps) {
            writeJpeg(bitmap, targetFile, quality)
            if (targetFile.length() <= maxBytes) {
                break
            }
        }
    }

    private fun readExifOrientation(photoFile: File): Int {
        return try {
            ExifInterface(photoFile.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }

    private fun readPreservedExifTags(photoFile: File): List<Pair<String, String>> {
        val existingExif = try {
            ExifInterface(photoFile.absolutePath)
        } catch (_: Exception) {
            return emptyList()
        }
        return PRESERVED_EXIF_TAGS.mapNotNull { tag ->
            existingExif.getAttribute(tag)?.let { tag to it }
        }
    }

    private fun applyPreservedExifTags(targetFile: File, preservedTags: List<Pair<String, String>>) {
        try {
            val newExif = ExifInterface(targetFile.absolutePath)
            newExif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )
            preservedTags.forEach { (tag, value) ->
                newExif.setAttribute(tag, value)
            }
            newExif.saveAttributes()
        } catch (_: Exception) {
        }
    }

    private fun isJpegFile(file: File): Boolean {
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(3)
                val read = input.read(header)
                read == 3 &&
                    header[0] == 0xFF.toByte() &&
                    header[1] == 0xD8.toByte() &&
                    header[2] == 0xFF.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun ensureJpgExtension(fileName: String): String {
        val trimmed = fileName.trim().ifBlank { "photo.jpg" }
        val lower = trimmed.lowercase(Locale.US)
        return if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            trimmed
        } else {
            val dotIdx = trimmed.lastIndexOf('.')
            val base = if (dotIdx > 0) trimmed.substring(0, dotIdx) else trimmed
            "$base.jpg"
        }
    }

    private fun cleanupStaleTempFiles(tmpDir: File) {
        try {
            val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
            tmpDir.listFiles()?.forEach { f ->
                if (f.isFile && f.lastModified() < cutoff) {
                    f.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun decimalToDms(coordinate: Double): String {
        val degrees = coordinate.toInt()
        val remainder = (coordinate - degrees) * 60.0
        val minutes = remainder.toInt()
        val seconds = ((remainder - minutes) * 60.0 * 1000).toInt()
        return "$degrees/1,$minutes/1,$seconds/1000"
    }
}
