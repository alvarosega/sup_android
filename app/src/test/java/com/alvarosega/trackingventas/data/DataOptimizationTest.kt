package com.alvarosega.trackingventas.data

import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.WorkdayStatusResponseDto
import com.alvarosega.trackingventas.data.remote.dto.FronteraRutaDto
import com.alvarosega.trackingventas.data.remote.dto.PlanRuteoDto
import com.alvarosega.trackingventas.data.remote.dto.PuntoDto
import com.alvarosega.trackingventas.di.NetworkModule
import com.alvarosega.trackingventas.util.ExifMetadataHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Calendar
import java.util.TimeZone

class DataOptimizationTest {

    @Test
    fun networkModuleConfigures10MbHttpCache() {
        assertEquals("http_cache", NetworkModule.HTTP_CACHE_DIR_NAME)
        assertEquals(10L * 1024 * 1024, NetworkModule.HTTP_CACHE_SIZE_BYTES)
    }

    @Test
    fun dailyCacheStoresAndReusesFronteraAndPlanRuteoPerDateAndRoute() {
        val tempDir = Files.createTempDirectory("map_daily_cache_test").toFile()
        try {
            val manager = MapDailyCacheManager(tempDir)
            val frontera = FronteraRutaDto(
                ruta = "TDB 7A",
                canal = "TDB",
                version = 1,
                origen = "MANUAL",
                totalPuntos = 3,
                puntos = listOf(
                    PuntoDto(-16.48, -68.20),
                    PuntoDto(-16.49, -68.21),
                    PuntoDto(-16.50, -68.20)
                )
            )

            manager.saveFronteraForDate("2026-12-26", "TDB 7A", frontera)

            // Reutiliza en memoria el mismo día y ruta
            val hit = manager.getFronteraForDate("2026-12-26", "TDB 7A")
            assertNotNull(hit)
            assertTrue(hit!!.hasBoundary)
            assertEquals(3, hit.frontera?.puntos?.size)

            // Cambia el día -> miss automático
            assertNull(manager.getFronteraForDate("2026-12-27", "TDB 7A"))

            // Cambia la ruta -> miss automático
            assertNull(manager.getFronteraForDate("2026-12-26", "TDB 8B"))

            // Persiste en disco al recrear el manager (simulando reinicio de proceso)
            val reloaded = MapDailyCacheManager(tempDir)
            val diskHit = reloaded.getFronteraForDate("2026-12-26", "TDB 7A")
            assertNotNull(diskHit)
            assertEquals(3, diskHit!!.frontera?.puntos?.size)

            // Caché de 404 (ruta sin frontera oficial)
            reloaded.saveFronteraForDate("2026-12-26", "TDB 9C", null)
            val noBoundaryHit = reloaded.getFronteraForDate("2026-12-26", "TDB 9C")
            assertNotNull(noBoundaryHit)
            assertFalse(noBoundaryHit!!.hasBoundary)
            assertNull(noBoundaryHit.frontera)

            // Plan de Ruteo (día vs todos=1 separados)
            val dayPins = listOf(
                PlanRuteoDto(101, -16.48, -68.20, dobleVisita = true, diasVisita = listOf("Lunes", "Jueves"))
            )
            val allPins = listOf(
                PlanRuteoDto(101, -16.48, -68.20, dobleVisita = true, diasVisita = listOf("Lunes", "Jueves")),
                PlanRuteoDto(102, -16.49, -68.21, dobleVisita = false, diasVisita = listOf("Martes"))
            )
            reloaded.savePlanRuteoForDate("2026-12-26", "TDB 7A", showAll = false, pins = dayPins)
            reloaded.savePlanRuteoForDate("2026-12-26", "TDB 7A", showAll = true, pins = allPins)

            val freshReader = MapDailyCacheManager(tempDir)
            assertEquals(1, freshReader.getPlanRuteoForDate("2026-12-26", "TDB 7A", showAll = false)?.size)
            assertEquals(2, freshReader.getPlanRuteoForDate("2026-12-26", "TDB 7A", showAll = true)?.size)
            assertNull(freshReader.getPlanRuteoForDate("2026-12-27", "TDB 7A", showAll = false))

            // Limpieza total en logout
            freshReader.clearAll()
            assertNull(freshReader.getFronteraForDate("2026-12-26", "TDB 7A"))
            assertNull(freshReader.getPlanRuteoForDate("2026-12-26", "TDB 7A", showAll = false))
            assertNull(freshReader.getPlanRuteoForDate("2026-12-26", "TDB 7A", showAll = true))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun evaluatesWorkdayScheduleLocallyWithinStartAndEndTimeWithoutNetwork() {
        val status = WorkdayStatusResponseDto(
            isWorkingDay = true,
            startTime = "07:20",
            endTime = "19:00",
            isActive = true,
            withinSchedule = true,
            workDate = "2026-12-26"
        )

        val beforeStart = boliviaMillis(2026, 12, 26, 7, 19)
        val atStart = boliviaMillis(2026, 12, 26, 7, 20)
        val midDay = boliviaMillis(2026, 12, 26, 13, 30)
        val atEnd = boliviaMillis(2026, 12, 26, 19, 0)
        val afterEnd = boliviaMillis(2026, 12, 26, 19, 1)
        val nextDay = boliviaMillis(2026, 12, 27, 10, 0)

        assertEquals(false, SessionPreferences.evaluateWorkdaySchedule(status, beforeStart))
        assertEquals(true, SessionPreferences.evaluateWorkdaySchedule(status, atStart))
        assertEquals(true, SessionPreferences.evaluateWorkdaySchedule(status, midDay))
        assertEquals(true, SessionPreferences.evaluateWorkdaySchedule(status, atEnd))
        assertEquals(false, SessionPreferences.evaluateWorkdaySchedule(status, afterEnd))
        assertEquals(false, SessionPreferences.evaluateWorkdaySchedule(status, nextDay))

        val nonWorkingDay = status.copy(isWorkingDay = false)
        assertEquals(false, SessionPreferences.evaluateWorkdaySchedule(nonWorkingDay, midDay))
    }

    @Test
    fun preparedUploadPhotoDeletesOnlyTemporaryCompressedFiles() {
        val tmpFile = File.createTempFile("upload_tmp_", ".jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val originalFile = File.createTempFile("upload_orig_", ".jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        try {
            val tempPrepared = ExifMetadataHelper.PreparedUploadPhoto(tmpFile, "photo.jpg", isTempFile = true)
            tempPrepared.cleanup()
            assertFalse("El archivo temporal comprimido debe eliminarse tras cleanup()", tmpFile.exists())

            val origPrepared = ExifMetadataHelper.PreparedUploadPhoto(originalFile, "photo.jpg", isTempFile = false)
            origPrepared.cleanup()
            assertTrue("El archivo original no temporal no debe eliminarse por cleanup()", originalFile.exists())
        } finally {
            if (tmpFile.exists()) tmpFile.delete()
            if (originalFile.exists()) originalFile.delete()
        }
    }

    private fun boliviaMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("America/La_Paz"))
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
