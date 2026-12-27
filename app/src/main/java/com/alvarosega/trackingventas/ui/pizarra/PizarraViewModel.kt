package com.alvarosega.trackingventas.ui.pizarra

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.PizarraResponseDto
import com.alvarosega.trackingventas.data.remote.dto.RutaAvanceResponseDto
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PizarraViewModel @Inject constructor(
    private val apiService: VisitaApiService,
    private val authApiService: AuthApiService,
    private val sessionPreferences: SessionPreferences,
    private val serverTimeManager: ServerTimeManager,
    private val moduleConfigManager: ModuleConfigManager
) : ViewModel() {

    companion object {
        private const val TAG = "PIZARRA_DEBUG"
    }

    private val _pizarraState = MutableStateFlow<PizarraResponseDto?>(null)
    val pizarraState: StateFlow<PizarraResponseDto?> = _pizarraState.asStateFlow()

    val rutaAvance: StateFlow<RutaAvanceResponseDto?> = sessionPreferences.rutaAvance

    val workdayLimitTime: StateFlow<String?> = sessionPreferences.workdayLimitTime

    private val _currentTimeMillis = MutableStateFlow(serverTimeManager.getSecureCurrentTimeMillis())
    val currentTimeMillis: StateFlow<Long> = _currentTimeMillis.asStateFlow()

    private val _rutaAvanceUnavailable = MutableStateFlow(false)
    val rutaAvanceUnavailable: StateFlow<Boolean> = _rutaAvanceUnavailable.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        fetchPizarraResumen()
    }

    fun refreshCurrentTime() {
        _currentTimeMillis.value = serverTimeManager.getSecureCurrentTimeMillis()
    }

    private fun fetchWorkdaySchedule() {
        val todayDate = serverTimeManager.getBoliviaDate()
        if (!sessionPreferences.shouldFetchWorkdayStatus(todayDate)) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = authApiService.getWorkdayStatus()
                if (response.isSuccessful && response.body() != null) {
                    sessionPreferences.saveWorkdayStatus(response.body()!!, fetchedDate = todayDate)
                    refreshCurrentTime()
                }
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo actualizar horario laboral (se usa valor en caché)", e)
            }
        }
    }

    fun fetchRutaAvance() {
        if (!moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_AVANCE_MENSUAL)) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = apiService.getRutaAvance()
                Log.d(TAG, "GET /api/avance/mensual HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    _rutaAvanceUnavailable.value = false
                    sessionPreferences.saveRutaAvance(response.body()!!)
                } else if (response.code() == 404) {
                    _rutaAvanceUnavailable.value = true
                }
            } catch (e: Exception) {
                Log.e(TAG, "Sin red o error consultando avance mensual de ruta (se mantiene caché offline)", e)
            }
        }
    }

    fun fetchPizarraResumen(fecha: String? = null) {
        if (!moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_AVANCE_MENSUAL) &&
            !moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_PIZARRA) &&
            !moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_AVANCE_DIARIO)
        ) {
            return
        }
        refreshCurrentTime()
        fetchWorkdaySchedule()
        fetchRutaAvance()
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val response = apiService.getPizarraResumen(fecha = fecha)
                Log.d(TAG, "GET /api/avance/diario HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    _pizarraState.value = body
                    _errorMessage.value = null
                    refreshCurrentTime()
                    Log.d(TAG, "Avance diario cargado exitosamente: Score ${body.miRuta?.scoreTotal} pts")
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "Error HTTP ${response.code()} consultando Avance Diario: $err")
                    _errorMessage.value = "Error al consultar la Pizarra (${response.code()})"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción consultando Avance Diario", e)
                _errorMessage.value = "Error de red al consultar la Pizarra"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
