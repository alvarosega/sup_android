package com.alvarosega.trackingventas.ui.saneamiento

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.location.LocationClient
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.ClienteEdicionItemDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EdicionesViewMode {
    LISTA,
    MAPA
}

data class EdicionesClientesUiState(
    val isLoading: Boolean = false,
    val clientes: List<ClienteEdicionItemDto> = emptyList(),
    val selectedDia: String? = null,
    val soloConAlertas: Boolean = false,
    val viewMode: EdicionesViewMode = EdicionesViewMode.LISTA,
    val searchQuery: String = "",
    val selectedClientOnMap: ClienteEdicionItemDto? = null,
    val userLat: Double? = null,
    val userLon: Double? = null
)

@HiltViewModel
class EdicionesClientesViewModel @Inject constructor(
    private val apiService: VisitaApiService,
    private val locationClient: LocationClient
) : ViewModel() {

    private val _uiState = MutableStateFlow(EdicionesClientesUiState())
    val uiState: StateFlow<EdicionesClientesUiState> = _uiState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var fetchJob: Job? = null

    companion object {
        private const val TAG = "EDICIONES_CLIENTES_VM"
        val DIAS_SEMANA = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")
    }

    init {
        fetchClientes()
        loadUserLocationSilently()
    }

    fun fetchClientes() {
        val state = _uiState.value
        val diaParam = state.selectedDia?.takeIf { it.isNotBlank() }
        val alertasParam = if (state.soloConAlertas) 1 else null

        fetchJob?.cancel()
        fetchJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = apiService.getEdicionesClientes(
                    dia = diaParam,
                    soloConAlertas = alertasParam
                )
                Log.d(TAG, "GET api/ediciones/clientes (dia=$diaParam, solo_con_alertas=$alertasParam) HTTP ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!
                    val currentSelectedId = _uiState.value.selectedClientOnMap?.clienteId
                    val refreshedSelected = currentSelectedId?.let { id ->
                        list.firstOrNull { it.clienteId == id }
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        clientes = list,
                        selectedClientOnMap = refreshedSelected
                    )
                } else {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    _errorMessage.value = "No se pudo cargar clientes de edición (${response.code()})"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción consultando GET /api/ediciones/clientes", e)
                _uiState.value = _uiState.value.copy(isLoading = false)
                _errorMessage.value = "Error de conexión al cargar clientes de edición"
            }
        }
    }

    private fun loadUserLocationSilently() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val loc = locationClient.getCurrentLocation()
                if (loc != null && loc.latitude != 0.0 && loc.longitude != 0.0) {
                    _uiState.value = _uiState.value.copy(
                        userLat = loc.latitude,
                        userLon = loc.longitude
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    fun setDiaFilter(dia: String?) {
        if (_uiState.value.selectedDia == dia) return
        _uiState.value = _uiState.value.copy(selectedDia = dia, selectedClientOnMap = null)
        fetchClientes()
    }

    fun toggleSoloConAlertas() {
        val next = !_uiState.value.soloConAlertas
        _uiState.value = _uiState.value.copy(soloConAlertas = next, selectedClientOnMap = null)
        fetchClientes()
    }

    fun setViewMode(mode: EdicionesViewMode) {
        if (_uiState.value.viewMode == mode) return
        _uiState.value = _uiState.value.copy(viewMode = mode)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun selectClientOnMap(client: ClienteEdicionItemDto?) {
        _uiState.value = _uiState.value.copy(selectedClientOnMap = client)
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
