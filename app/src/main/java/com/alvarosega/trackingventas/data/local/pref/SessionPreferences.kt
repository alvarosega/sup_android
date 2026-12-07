package com.alvarosega.trackingventas.data.local.pref

import android.content.Context
import com.alvarosega.trackingventas.data.remote.dto.RutaAvanceResponseDto
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _activeDay = MutableStateFlow("Lunes")
    val activeDay: StateFlow<String> = _activeDay.asStateFlow()

    private val _rutaAvance = MutableStateFlow(getRutaAvanceDirect())
    val rutaAvance: StateFlow<RutaAvanceResponseDto?> = _rutaAvance.asStateFlow()

    fun isOperationActiveDirect(): Boolean {
        return prefs.getBoolean(KEY_OPERATION_ACTIVE, false)
    }

    fun getActiveRouteDirect(): String {
        return prefs.getString(KEY_ASSIGNED_ROUTE, "") ?: ""
    }

    fun saveUserRoute(route: String) {
        prefs.edit()
            .putString(KEY_ASSIGNED_ROUTE, route)
            .commit()
        _activeRoute.value = route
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

    fun setOperationState(active: Boolean) {
        prefs.edit()
            .putBoolean(KEY_OPERATION_ACTIVE, active)
            .commit()
        _isOperationActive.value = active
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean(KEY_OPERATION_ACTIVE, false)
            .putString(KEY_ASSIGNED_ROUTE, "")
            .remove(KEY_LIMIT_TIME)
            .remove(KEY_RUTA_AVANCE_JSON)
            .commit()
        _isOperationActive.value = false
        _activeRoute.value = ""
        _rutaAvance.value = null
    }

    private val _workdayLimitTime = MutableStateFlow(getWorkdayLimitTimeDirect())
    val workdayLimitTime: StateFlow<String?> = _workdayLimitTime.asStateFlow()

    fun setWorkdayLimitTime(timeStr: String?) {
        prefs.edit().putString(KEY_LIMIT_TIME, timeStr).apply()
        _workdayLimitTime.value = timeStr
    }

    fun getWorkdayLimitTimeDirect(): String? {
        return prefs.getString(KEY_LIMIT_TIME, null)
    }

    fun getUserNameDirect(): String {
        return prefs.getString(KEY_USERNAME, "")?.ifBlank { getActiveRouteDirect() }
            ?: getActiveRouteDirect()
    }

    companion object {
        private const val KEY_OPERATION_ACTIVE = "key_operation_active"
        private const val KEY_ASSIGNED_ROUTE = "key_assigned_route"
        private const val KEY_LIMIT_TIME = "key_workday_limit_time"
        private const val KEY_USERNAME = "username"
        private const val KEY_RUTA_AVANCE_JSON = "key_ruta_avance_json"
    }
}