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
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

object ExifMetadataHelper {

    private const val TAG = "PHOTO_COMPRESS"
    private const val MAX_LONG_SIDE_PX = 1280
    private const val FALLBACK_LONG_SIDE_PX = 960
    private const val INITIAL_JPEG_QUALITY = 75
    private const val DEFAULT_MAX_UPLOAD_BYTES = 280_000L

    /**
     * Corrige orientación EXIF, redimensiona (lado mayor <= 1280px), comprime garantizando
     * <= [maxBytes] (~120-280 KB) e inyecta los metadatos EXIF oficiales sellados con el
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
                initialQuality = INITIAL_JPEG_QUALITY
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
     * Red de seguridad previa al envío al servidor: si una foto acumulada offline o de galería
     * pesa más de [maxBytes], la corrige de orientación y la reduce iterativamente hasta quedar
     * <= [maxBytes], preservando los metadatos EXIF existentes.
     */
    fun ensureUploadSize(photoFile: File, maxBytes: Long = DEFAULT_MAX_UPLOAD_BYTES) {
        if (!photoFile.exists() || photoFile.length() <= maxBytes) return

        val beforeBytes = photoFile.length()
        try {
            // Preservar metadatos EXIF críticos antes de recomprimir (la orientación se hornea en el bitmap)
            val existingExif = try { ExifInterface(photoFile.absolutePath) } catch (_: Exception) { null }
            val preservedTags = listOf(
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_DATESTAMP,
                ExifInterface.TAG_GPS_TIMESTAMP,
                ExifInterface.TAG_USER_COMMENT
            ).mapNotNull { tag ->
                existingExif?.getAttribute(tag)?.let { tag to it }
            }

            val compressed = compressFileToBudget(
                photoFile = photoFile,
                maxBytes = maxBytes,
                initialQuality = 72
            )
            if (!compressed) {
                Log.w(TAG, "ensureUploadSize no pudo decodificar ${photoFile.name} (${beforeBytes / 1024} KB)")
                return
            }

            val newExif = ExifInterface(photoFile.absolutePath)
            newExif.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )
            preservedTags.forEach { (tag, value) ->
                newExif.setAttribute(tag, value)
            }
            newExif.saveAttributes()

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
        val primaryBitmap = decodeScaledAndOriented(photoFile, MAX_LONG_SIDE_PX) ?: return false
        try {
            writeCompressedWithBudget(
                bitmap = primaryBitmap,
                targetFile = photoFile,
                maxBytes = maxBytes,
                qualitySteps = listOf(initialQuality, 64, 54, 45)
            )
        } finally {
            primaryBitmap.recycle()
        }

        // Segundo pase con menor resolución si la escena tiene textura extrema y aún supera maxBytes
        if (photoFile.length() > maxBytes) {
            val smallerBitmap = decodeScaledAndOriented(photoFile, FALLBACK_LONG_SIDE_PX)
            if (smallerBitmap != null) {
                try {
                    writeCompressedWithBudget(
                        bitmap = smallerBitmap,
                        targetFile = photoFile,
                        maxBytes = maxBytes,
                        qualitySteps = listOf(65, 52, 42)
                    )
                } finally {
                    smallerBitmap.recycle()
                }
            }
        }
        return true
    }

    private fun decodeScaledAndOriented(photoFile: File, maxLongSidePx: Int): Bitmap? {
        val orientation = try {
            ExifInterface(photoFile.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(photoFile.absolutePath, boundsOptions)
        val originalWidth = boundsOptions.outWidth
        val originalHeight = boundsOptions.outHeight
        if (originalWidth <= 0 || originalHeight <= 0) return null

        val maxDim = max(originalWidth, originalHeight)
        var sampleSize = 1
        while ((maxDim / sampleSize) > maxLongSidePx * 2) {
            sampleSize *= 2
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

    private fun writeCompressedWithBudget(
        bitmap: Bitmap,
        targetFile: File,
        maxBytes: Long,
        qualitySteps: List<Int>
    ) {
        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        try {
            for (quality in qualitySteps) {
                FileOutputStream(tmpFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    out.flush()
                }
                if (tmpFile.length() <= maxBytes) {
                    break
                }
            }

            if (tmpFile.exists() && tmpFile.length() > 0L) {
                if (!tmpFile.renameTo(targetFile)) {
                    tmpFile.inputStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    tmpFile.delete()
                }
            }
        } finally {
            if (tmpFile.exists()) {
                tmpFile.delete()
            }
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
