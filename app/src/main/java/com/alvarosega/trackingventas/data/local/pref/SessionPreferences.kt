package com.alvarosega.trackingventas.data.local.pref

import android.content.Context
import com.alvarosega.trackingventas.data.remote.WorkdayStatusResponseDto
import com.alvarosega.trackingventas.data.remote.dto.AltasCatalogosResponseDto
import com.alvarosega.trackingventas.data.remote.dto.DistribuidorDto
import com.alvarosega.trackingventas.data.remote.dto.MotivoRechazoDto
import com.alvarosega.trackingventas.data.remote.dto.ProductoPrecioItem
import com.alvarosega.trackingventas.data.remote.dto.RutaAvanceResponseDto
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("tracking_session_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _isOperationActive = MutableStateFlow(isOperationActiveDirect())
    val isOperationActive: StateFlow<Boolean> = _isOperationActive.asStateFlow()

    private val _activeRoute = MutableStateFlow(getActiveRouteDirect())
    val activeRoute: StateFlow<String> = _activeRoute.asStateFlow()

    private val _username = MutableStateFlow(getUserNameDirect())
    val username: StateFlow<String> = _username.asStateFlow()

    private val _activeDay = MutableStateFlow("Lunes")
    val activeDay: StateFlow<String> = _activeDay.asStateFlow()

    private val _rutaAvance = MutableStateFlow(getRutaAvanceDirect())
    val rutaAvance: StateFlow<RutaAvanceResponseDto?> = _rutaAvance.asStateFlow()

    private val _workdayLimitTime = MutableStateFlow(getWorkdayLimitTimeDirect())
    val workdayLimitTime: StateFlow<String?> = _workdayLimitTime.asStateFlow()

    private val _workdayStatus = MutableStateFlow(getWorkdayStatusDirect())
    val workdayStatus: StateFlow<WorkdayStatusResponseDto?> = _workdayStatus.asStateFlow()

    private val _doubleVisitClientIds = MutableStateFlow(getDoubleVisitClientIdsDirect())
    val doubleVisitClientIds: StateFlow<Set<Long>> = _doubleVisitClientIds.asStateFlow()

    fun isOperationActiveDirect(): Boolean {
        return prefs.getBoolean(KEY_OPERATION_ACTIVE, false)
    }

    fun getActiveRouteDirect(): String {
        return prefs.getString(KEY_ASSIGNED_ROUTE, "") ?: ""
    }

    fun saveUserRoute(route: String) {
        val cleanRoute = route.trim()
        prefs.edit()
            .putString(KEY_ASSIGNED_ROUTE, cleanRoute)
            .commit()
        _activeRoute.value = cleanRoute
    }

    fun saveSessionUser(username: String, route: String) {
        val cleanUser = username.trim()
        val cleanRoute = route.trim()
        prefs.edit()
            .putString(KEY_USERNAME, cleanUser)
            .putString(KEY_ASSIGNED_ROUTE, cleanRoute)
            .commit()
        _username.value = cleanUser
        _activeRoute.value = cleanRoute
    }

    fun saveRutaAvance(avance: RutaAvanceResponseDto) {
        prefs.edit()
            .putString(KEY_RUTA_AVANCE_JSON, gson.toJson(avance))
            .apply()
        _rutaAvance.value = avance
    }

    fun getRutaAvanceDirect(): RutaAvanceResponseDto? {
        val raw = prefs.getString(KEY_RUTA_AVANCE_JSON, null) ?: return null
        return try {
            gson.fromJson(raw, RutaAvanceResponseDto::class.java)
        } catch (_: Exception) {
            null
        }
    }

    @Volatile
    private var workdayFetchedInSessionDate: String? = null

    fun saveWorkdayStatus(status: WorkdayStatusResponseDto, fetchedDate: String? = null) {
        val active = status.isOperationallyActive()
        val range = status.formattedScheduleRange()
        val effectiveDate = fetchedDate?.trim()?.takeIf { it.isNotBlank() }
            ?: status.workDate?.trim()?.takeIf { it.isNotBlank() }
        val editor = prefs.edit()
            .putString(KEY_WORKDAY_STATUS_JSON, gson.toJson(status))
            .putBoolean(KEY_OPERATION_ACTIVE, active)
        if (range != null) {
            editor.putString(KEY_LIMIT_TIME, range)
        }
        if (effectiveDate != null) {
            editor.putString(KEY_WORKDAY_FETCHED_DATE, effectiveDate)
            workdayFetchedInSessionDate = effectiveDate
        }
        editor.commit()
        _workdayStatus.value = status
        _isOperationActive.value = active
        if (range != null) {
            _workdayLimitTime.value = range
        }
    }

    /**
     * Indica si debe consultarse GET /api/workday/status al servidor:
     * solo una vez al abrir la app (sesión de proceso) o cuando cambie la fecha del día (YYYY-MM-DD).
     */
    fun shouldFetchWorkdayStatus(todayDate: String): Boolean {
        val cleanToday = todayDate.trim()
        if (cleanToday.isBlank()) return true
        return workdayFetchedInSessionDate != cleanToday
    }

    fun getWorkdayFetchedDateDirect(): String? {
        return prefs.getString(KEY_WORKDAY_FETCHED_DATE, null)
    }

    fun getWorkdayStatusDirect(): WorkdayStatusResponseDto? {
        val raw = prefs.getString(KEY_WORKDAY_STATUS_JSON, null) ?: return null
        return try {
            gson.fromJson(raw, WorkdayStatusResponseDto::class.java)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Evalúa localmente si la hora actual en Bolivia (America/La_Paz) cae dentro de
     * [start_time, end_time] del último GET /api/workday/status recibido.
     * Retorna null si no existe horario en caché o no se pueden parsear las horas.
     */
    fun evaluateWorkdayScheduleLocally(currentTimeMillis: Long): Boolean? {
        val cached = _workdayStatus.value ?: return null
        return evaluateWorkdaySchedule(cached, currentTimeMillis)
    }

    fun setOperationState(active: Boolean) {
        prefs.edit()
            .putBoolean(KEY_OPERATION_ACTIVE, active)
            .commit()
        _isOperationActive.value = active
    }

    fun saveDoubleVisitClientIds(ids: Set<Long>) {
        val stringSet = ids.map { it.toString() }.toSet()
        prefs.edit().putStringSet(KEY_DOUBLE_VISIT_CLIENT_IDS, stringSet).apply()
        _doubleVisitClientIds.value = ids
    }

    fun getDoubleVisitClientIdsDirect(): Set<Long> {
        val raw = prefs.getStringSet(KEY_DOUBLE_VISIT_CLIENT_IDS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    @Volatile
    private var altasCatalogosCache: AltasCatalogosResponseDto? = null

    @Volatile
    private var altasCatalogosSyncedInSession: Boolean = false

    fun saveAltasCatalogos(catalogos: AltasCatalogosResponseDto) {
        if (!catalogos.hasData()) return
        altasCatalogosCache = catalogos
        altasCatalogosSyncedInSession = true
        prefs.edit()
            .putString(KEY_ALTAS_CATALOGOS_JSON, gson.toJson(catalogos))
            .apply()
    }

    fun getAltasCatalogosDirect(): AltasCatalogosResponseDto? {
        altasCatalogosCache?.let { return it }
        val raw = prefs.getString(KEY_ALTAS_CATALOGOS_JSON, null) ?: return null
        return try {
            gson.fromJson(raw, AltasCatalogosResponseDto::class.java)
                ?.takeIf { it.hasData() }
                ?.also { altasCatalogosCache = it }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Evita re-consultar GET /api/altas/catalogos en cada apertura del formulario.
     * Si ya se validó en la sesión actual (o se guardó en caché local y se validó vía ETag),
     * no dispara peticiones redundantes.
     */
    fun shouldFetchAltasCatalogos(): Boolean {
        return !altasCatalogosSyncedInSession || getAltasCatalogosDirect() == null
    }

    @Volatile
    private var motivosRechazoCache: List<MotivoRechazoDto>? = null

    @Volatile
    private var motivosRechazoSyncedInSession: Boolean = false

    fun saveMotivosRechazo(motivos: List<MotivoRechazoDto>) {
        if (motivos.isEmpty()) return
        motivosRechazoCache = motivos
        motivosRechazoSyncedInSession = true
        prefs.edit()
            .putString(KEY_MOTIVOS_RECHAZO_JSON, gson.toJson(motivos))
            .apply()
    }

    fun getMotivosRechazoDirect(): List<MotivoRechazoDto> {
        motivosRechazoCache?.let { return it }
        val raw = prefs.getString(KEY_MOTIVOS_RECHAZO_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<MotivoRechazoDto>>() {}.type
            val parsed: List<MotivoRechazoDto> = gson.fromJson(raw, type) ?: emptyList()
            if (parsed.isNotEmpty()) motivosRechazoCache = parsed
            parsed
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun shouldFetchMotivosRechazo(): Boolean {
        return !motivosRechazoSyncedInSession || getMotivosRechazoDirect().isEmpty()
    }

    @Volatile
    private var distribuidoresRechazoCache: List<DistribuidorDto>? = null

    @Volatile
    private var distribuidoresRechazoSyncedInSession: Boolean = false

    fun saveDistribuidoresRechazo(distribuidores: List<DistribuidorDto>) {
        if (distribuidores.isEmpty()) return
        distribuidoresRechazoCache = distribuidores
        distribuidoresRechazoSyncedInSession = true
        prefs.edit()
            .putString(KEY_DISTRIBUIDORES_RECHAZO_JSON, gson.toJson(distribuidores))
            .apply()
    }

    fun getDistribuidoresRechazoDirect(): List<DistribuidorDto> {
        distribuidoresRechazoCache?.let { return it }
        val raw = prefs.getString(KEY_DISTRIBUIDORES_RECHAZO_JSON, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<DistribuidorDto>>() {}.type
            val parsed: List<DistribuidorDto> = gson.fromJson(raw, type) ?: emptyList()
            if (parsed.isNotEmpty()) distribuidoresRechazoCache = parsed
            parsed
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun shouldFetchDistribuidoresRechazo(): Boolean {
        return !distribuidoresRechazoSyncedInSession || getDistribuidoresRechazoDirect().isEmpty()
    }

    @Volatile
    private var productosPreciosCache: List<ProductoPrecioItem>? = null

    fun saveProductosPrecios(productos: List<ProductoPrecioItem>) {
        productosPreciosCache = productos
    }

    fun getProductosPreciosCache(): List<ProductoPrecioItem>? = productosPreciosCache

    fun getLastMorningSyncDateDirect(): String? {
        return prefs.getString(KEY_MORNING_SYNC_DATE, null)
    }

    fun shouldRunMorningSync(todayDate: String): Boolean {
        val clean = todayDate.trim()
        if (clean.isBlank()) return true
        return getLastMorningSyncDateDirect() != clean
    }

    fun markMorningSyncCompleted(todayDate: String) {
        val clean = todayDate.trim()
        if (clean.isBlank()) return
        prefs.edit().putString(KEY_MORNING_SYNC_DATE, clean).apply()
    }

    fun clearSession() {
        workdayFetchedInSessionDate = null
        altasCatalogosSyncedInSession = false
        motivosRechazoSyncedInSession = false
        distribuidoresRechazoSyncedInSession = false
        productosPreciosCache = null
        prefs.edit()
            .putBoolean(KEY_OPERATION_ACTIVE, false)
            .putString(KEY_ASSIGNED_ROUTE, "")
            .remove(KEY_USERNAME)
            .remove(KEY_LIMIT_TIME)
            .remove(KEY_WORKDAY_STATUS_JSON)
            .remove(KEY_WORKDAY_FETCHED_DATE)
            .remove(KEY_MORNING_SYNC_DATE)
            .remove(KEY_RUTA_AVANCE_JSON)
            .remove(KEY_DOUBLE_VISIT_CLIENT_IDS)
            .commit()
        _isOperationActive.value = false
        _activeRoute.value = ""
        _username.value = ""
        _workdayLimitTime.value = null
        _workdayStatus.value = null
        _rutaAvance.value = null
        _doubleVisitClientIds.value = emptySet()
    }

    fun setWorkdayLimitTime(timeStr: String?) {
        prefs.edit().putString(KEY_LIMIT_TIME, timeStr).apply()
        _workdayLimitTime.value = timeStr
    }

    fun getWorkdayLimitTimeDirect(): String? {
        return prefs.getString(KEY_LIMIT_TIME, null)
    }

    fun getUserNameDirect(): String {
        return prefs.getString(KEY_USERNAME, "") ?: ""
    }

    companion object {
        private const val KEY_OPERATION_ACTIVE = "key_operation_active"
        private const val KEY_ASSIGNED_ROUTE = "key_assigned_route"
        private const val KEY_LIMIT_TIME = "key_workday_limit_time"
        private const val KEY_WORKDAY_STATUS_JSON = "key_workday_status_json"
        private const val KEY_WORKDAY_FETCHED_DATE = "key_workday_fetched_date"
        private const val KEY_USERNAME = "username"
        private const val KEY_RUTA_AVANCE_JSON = "key_ruta_avance_json"
        private const val KEY_DOUBLE_VISIT_CLIENT_IDS = "key_double_visit_client_ids"
        private const val KEY_ALTAS_CATALOGOS_JSON = "key_altas_catalogos_json"
        private const val KEY_MOTIVOS_RECHAZO_JSON = "key_motivos_rechazo_json"
        private const val KEY_DISTRIBUIDORES_RECHAZO_JSON = "key_distribuidores_rechazo_json"
        private const val KEY_MORNING_SYNC_DATE = "key_morning_sync_date"

        private val TIME_REGEX = Regex("""(\d{1,2}):(\d{2})""")

        /**
         * Evalúa localmente si [currentTimeMillis] en zona horaria America/La_Paz se encuentra
         * dentro del rango [start_time, end_time] (inclusive) y en un día laboral activo.
         */
        fun evaluateWorkdaySchedule(
            cached: WorkdayStatusResponseDto,
            currentTimeMillis: Long
        ): Boolean? {
            val tz = TimeZone.getTimeZone("America/La_Paz")
            val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = tz
            }.format(Date(currentTimeMillis))

            if (!cached.workDate.isNullOrBlank() && cached.workDate.trim() != todayStr) {
                return false
            }

            if (cached.isWorkingDay == false) {
                return false
            }

            val startMinutes = parseTimeToMinutes(cached.startTime)
            val endMinutes = parseTimeToMinutes(cached.endTime)
                ?: parseTimeToMinutes(cached.limitTime)

            if (startMinutes == null || endMinutes == null || endMinutes <= startMinutes) {
                return null
            }

            val cal = Calendar.getInstance(tz).apply { timeInMillis = currentTimeMillis }
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            return nowMinutes in startMinutes..endMinutes
        }

        private fun parseTimeToMinutes(raw: String?): Int? {
            if (raw.isNullOrBlank()) return null
            val match = TIME_REGEX.find(raw.trim()) ?: return null
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: return null
            if (hour !in 0..23 || minute !in 0..59) return null
            return hour * 60 + minute
        }
    }
}