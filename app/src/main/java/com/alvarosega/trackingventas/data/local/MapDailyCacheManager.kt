package com.alvarosega.trackingventas.data.local

import android.content.Context
import android.util.Log
import com.alvarosega.trackingventas.data.remote.dto.FronteraRutaDto
import com.alvarosega.trackingventas.data.remote.dto.PlanRuteoDto
import com.alvarosega.trackingventas.data.remote.dto.VisitaHoyDto
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Caché local diario (por fecha YYYY-MM-DD y ruta) para datos estáticos del mapa:
 * - Frontera de la ruta (GET /api/fronteras/ruta)
 * - Plan de Ruteo del día (GET /api/plan-ruteo) y completo (GET /api/plan-ruteo?todos=1)
 *
 * Combina caché en memoria (acceso inmediato al navegar entre pantallas) con persistencia en
 * archivos JSON dentro de [cacheRootDir] para sobrevivir reinicios de proceso en el mismo día.
 */
@Singleton
class MapDailyCacheManager internal constructor(
    private val cacheRootDir: File
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        File(context.filesDir, CACHE_DIR_NAME)
    )

    companion object {
        private const val TAG = "MAP_DAILY_CACHE"
        const val CACHE_DIR_NAME = "map_daily_cache"
        private const val FRONTERA_FILE = "frontera_daily.json"
        private const val PLAN_DAY_FILE = "plan_ruteo_day_daily.json"
        private const val PLAN_ALL_FILE = "plan_ruteo_all_daily.json"
        private const val VISITAS_HOY_FILE = "visitas_hoy_daily.json"
        private const val CLIENT_DIRECTORY_FILE = "visitas_clientes_directory_daily.json"
    }

    data class CachedFronteraEntry(
        val date: String = "",
        val route: String = "",
        val hasBoundary: Boolean = false,
        val frontera: FronteraRutaDto? = null
    )

    data class CachedPlanRuteoEntry(
        val date: String = "",
        val route: String = "",
        val pins: List<PlanRuteoDto> = emptyList()
    )

    data class CachedVisitasHoyEntry(
        val date: String = "",
        val route: String = "",
        val visitas: List<VisitaHoyDto> = emptyList()
    )

    data class CachedClientDirectoryEntry(
        val date: String = "",
        val route: String = "",
        val namesById: Map<String, String> = emptyMap()
    )

    private val gson = Gson()

    @Volatile
    private var memoryFrontera: CachedFronteraEntry? = null

    @Volatile
    private var memoryPlanDay: CachedPlanRuteoEntry? = null

    @Volatile
    private var memoryPlanAll: CachedPlanRuteoEntry? = null

    @Volatile
    private var memoryVisitasHoy: CachedVisitasHoyEntry? = null

    @Volatile
    private var memoryClientDirectory: CachedClientDirectoryEntry? = null

    @Volatile
    private var lastLoadedRoomKey: String? = null

    private fun normalizeRoute(route: String?): String = route?.trim().orEmpty()

    // ---------------------------------------------------------
    // FRONTERA DE LA RUTA (GET /api/fronteras/ruta)
    // ---------------------------------------------------------

    fun getFronteraForDate(date: String, route: String?): CachedFronteraEntry? {
        val cleanDate = date.trim()
        val cleanRoute = normalizeRoute(route)

        memoryFrontera?.let { cached ->
            if (cached.date == cleanDate && cached.route == cleanRoute) {
                return cached
            }
        }

        val disk = readJson(FRONTERA_FILE, CachedFronteraEntry::class.java)
        if (disk != null && disk.date == cleanDate && disk.route == cleanRoute) {
            memoryFrontera = disk
            return disk
        }
        return null
    }

    fun saveFronteraForDate(date: String, route: String?, frontera: FronteraRutaDto?) {
        val entry = CachedFronteraEntry(
            date = date.trim(),
            route = normalizeRoute(route),
            hasBoundary = frontera != null && frontera.puntos.size >= 3,
            frontera = frontera?.takeIf { it.puntos.size >= 3 }
        )
        memoryFrontera = entry
        writeJson(FRONTERA_FILE, entry)
    }

    // ---------------------------------------------------------
    // PLAN DE RUTEO (GET /api/plan-ruteo y ?todos=1)
    // ---------------------------------------------------------

    fun getPlanRuteoForDate(date: String, route: String?, showAll: Boolean): List<PlanRuteoDto>? {
        val cleanDate = date.trim()
        val cleanRoute = normalizeRoute(route)

        val mem = if (showAll) memoryPlanAll else memoryPlanDay
        if (mem != null && mem.date == cleanDate && mem.route == cleanRoute) {
            return mem.pins
        }

        val fileName = if (showAll) PLAN_ALL_FILE else PLAN_DAY_FILE
        val disk = readJson(fileName, CachedPlanRuteoEntry::class.java)
        if (disk != null && disk.date == cleanDate && disk.route == cleanRoute) {
            if (showAll) memoryPlanAll = disk else memoryPlanDay = disk
            return disk.pins
        }
        return null
    }

    fun savePlanRuteoForDate(date: String, route: String?, showAll: Boolean, pins: List<PlanRuteoDto>) {
        val entry = CachedPlanRuteoEntry(
            date = date.trim(),
            route = normalizeRoute(route),
            pins = pins
        )
        if (showAll) {
            memoryPlanAll = entry
            writeJson(PLAN_ALL_FILE, entry)
        } else {
            memoryPlanDay = entry
            writeJson(PLAN_DAY_FILE, entry)
        }
    }

    fun buildRoomStateKey(date: String, route: String?, showAll: Boolean): String {
        return "${date.trim()}|${normalizeRoute(route)}|$showAll"
    }

    fun isRoomSyncedFor(date: String, route: String?, showAll: Boolean): Boolean {
        return lastLoadedRoomKey == buildRoomStateKey(date, route, showAll)
    }

    fun markRoomSyncedFor(date: String, route: String?, showAll: Boolean) {
        lastLoadedRoomKey = buildRoomStateKey(date, route, showAll)
    }

    // ---------------------------------------------------------
    // VISITAS DE HOY (GET /api/visitas/hoy)
    // ---------------------------------------------------------

    fun getVisitasHoyForDate(date: String, route: String?): List<VisitaHoyDto>? {
        val cleanDate = date.trim()
        val cleanRoute = normalizeRoute(route)

        memoryVisitasHoy?.let { cached ->
            if (cached.date == cleanDate && cached.route == cleanRoute) {
                return cached.visitas
            }
        }

        val disk = readJson(VISITAS_HOY_FILE, CachedVisitasHoyEntry::class.java)
        if (disk != null && disk.date == cleanDate && disk.route == cleanRoute) {
            memoryVisitasHoy = disk
            return disk.visitas
        }
        return null
    }

    fun saveVisitasHoyForDate(date: String, route: String?, visitas: List<VisitaHoyDto>) {
        val entry = CachedVisitasHoyEntry(
            date = date.trim(),
            route = normalizeRoute(route),
            visitas = visitas
        )
        memoryVisitasHoy = entry
        writeJson(VISITAS_HOY_FILE, entry)
    }

    // ---------------------------------------------------------
    // DIRECTORIO LIGERO DE NOMBRES PARA BUSCADOR DEL MAPA (GET /api/visitas/clientes)
    // ---------------------------------------------------------

    fun getClientDirectoryForDate(date: String, route: String?): Map<Long, String>? {
        val cleanDate = date.trim()
        val cleanRoute = normalizeRoute(route)

        memoryClientDirectory?.let { cached ->
            if (cached.date == cleanDate && cached.route == cleanRoute) {
                return cached.namesById.mapNotNull { (k, v) ->
                    k.toLongOrNull()?.let { id -> id to v }
                }.toMap()
            }
        }

        val disk = readJson(CLIENT_DIRECTORY_FILE, CachedClientDirectoryEntry::class.java)
        if (disk != null && disk.date == cleanDate && disk.route == cleanRoute) {
            memoryClientDirectory = disk
            return disk.namesById.mapNotNull { (k, v) ->
                k.toLongOrNull()?.let { id -> id to v }
            }.toMap()
        }
        return null
    }

    fun saveClientDirectoryForDate(date: String, route: String?, namesById: Map<Long, String>) {
        val entry = CachedClientDirectoryEntry(
            date = date.trim(),
            route = normalizeRoute(route),
            namesById = namesById.mapKeys { it.key.toString() }
        )
        memoryClientDirectory = entry
        writeJson(CLIENT_DIRECTORY_FILE, entry)
    }

    fun clearRoomSyncMark() {
        lastLoadedRoomKey = null
    }

    fun clearAll() {
        memoryFrontera = null
        memoryPlanDay = null
        memoryPlanAll = null
        memoryVisitasHoy = null
        memoryClientDirectory = null
        lastLoadedRoomKey = null
        try {
            if (cacheRootDir.exists()) {
                cacheRootDir.listFiles()?.forEach { it.delete() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error limpiando caché diario del mapa", e)
        }
    }

    private fun <T> readJson(fileName: String, clazz: Class<T>): T? {
        val file = File(cacheRootDir, fileName)
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            gson.fromJson(file.readText(Charsets.UTF_8), clazz)
        } catch (e: Exception) {
            Log.w(TAG, "Error leyendo caché $fileName; se ignorará", e)
            null
        }
    }

    private fun writeJson(fileName: String, value: Any) {
        try {
            if (!cacheRootDir.exists()) {
                cacheRootDir.mkdirs()
            }
            val target = File(cacheRootDir, fileName)
            val tmp = File(cacheRootDir, "$fileName.tmp")
            tmp.writeText(gson.toJson(value), Charsets.UTF_8)
            if (!tmp.renameTo(target)) {
                target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error escribiendo caché $fileName", e)
        }
    }
}
