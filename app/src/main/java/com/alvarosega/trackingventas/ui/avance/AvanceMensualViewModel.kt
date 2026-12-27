package com.alvarosega.trackingventas.ui.avance

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.RutaAvanceResponseDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AvanceMensualViewModel @Inject constructor(
    private val apiService: VisitaApiService,
    private val sessionPreferences: SessionPreferences,
    private val moduleConfigManager: ModuleConfigManager
) : ViewModel() {

    companion object {
        private const val TAG = "AVANCE_MENSUAL_DEBUG"
    }

    val rutaAvance: StateFlow<RutaAvanceResponseDto?> = sessionPreferences.rutaAvance
    val activeRoute: StateFlow<String> = sessionPreferences.activeRoute

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isUnavailable = MutableStateFlow(false)
    val isUnavailable: StateFlow<Boolean> = _isUnavailable.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        fetchAvanceMensual()
    }

    fun fetchAvanceMensual() {
        if (!moduleConfigManager.isModuleActive(ModuleConfigManager.CODE_AVANCE_MENSUAL)) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            try {
                val response = apiService.getRutaAvance()
                Log.d(TAG, "GET /api/avance/mensual HTTP Code: ${response.code()}")
                when {
                    response.isSuccessful && response.body() != null -> {
                        _isUnavailable.value = false
                        _errorMessage.value = null
                        sessionPreferences.saveRutaAvance(response.body()!!)
                    }
                    response.code() == 404 -> {
                        _isUnavailable.value = true
                        _errorMessage.value = null
                    }
                    else -> {
                        _errorMessage.value = "Error al consultar avance mensual (${response.code()})"
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Sin red consultando GET /api/avance/mensual (se mantiene caché local)", e)
                if (sessionPreferences.getRutaAvanceDirect() == null) {
                    _errorMessage.value = "Sin conexión para consultar el avance mensual"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
