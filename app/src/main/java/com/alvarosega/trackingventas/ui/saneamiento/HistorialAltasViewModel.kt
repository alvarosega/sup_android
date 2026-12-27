package com.alvarosega.trackingventas.ui.saneamiento

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.SaneamientoDao
import com.alvarosega.trackingventas.data.local.entity.SaneamientoBaseEntity
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.ItemAltaHistorialDto
import com.alvarosega.trackingventas.data.remote.dto.ItemEdicionHistorialDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistorialTab {
    ALTAS,
    EDICIONES
}

data class HistorialAltasUiState(
    val activeTab: HistorialTab = HistorialTab.ALTAS,
    val isLoading: Boolean = false,
    val items: List<ItemAltaHistorialDto> = emptyList(),
    val edicionesItems: List<ItemEdicionHistorialDto> = emptyList(),
    val totalCount: Int = 0,
    val selectedDias: Int = 30,
    val selectedEstado: String = "TODOS",
    val searchQuery: String = "",
    val selectedItemDetail: ItemAltaHistorialDto? = null,
    val selectedEdicionDetail: ItemEdicionHistorialDto? = null
)

@HiltViewModel
class HistorialAltasViewModel @Inject constructor(
    private val apiService: VisitaApiService,
    private val saneamientoDao: SaneamientoDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistorialAltasUiState())
    val uiState: StateFlow<HistorialAltasUiState> = _uiState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    companion object {
        private const val TAG = "HISTORIAL_ALTAS_VM"
    }

    init {
        fetchCurrentTab()
    }

    fun selectTab(tab: HistorialTab) {
        if (_uiState.value.activeTab == tab) return
        _uiState.value = _uiState.value.copy(
            activeTab = tab,
            selectedItemDetail = null,
            selectedEdicionDetail = null
        )
        fetchCurrentTab()
    }

    fun fetchCurrentTab() {
        when (_uiState.value.activeTab) {
            HistorialTab.ALTAS -> fetchHistorialAltas()
            HistorialTab.EDICIONES -> fetchHistorialEdiciones()
        }
    }

    fun fetchHistorialAltas() {
        val currentState = _uiState.value
        val dias = currentState.selectedDias
        val estadoParam = if (currentState.selectedEstado == "TODOS") null else currentState.selectedEstado
        val searchParam = currentState.searchQuery.ifBlank { null }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = apiService.getHistorialAltas(
                    dias = dias,
                    estadoRevision = estadoParam,
                    search = searchParam
                )
                Log.d(TAG, "getHistorialAltas HTTP Code: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteItems = body.data

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        items = remoteItems,
                        totalCount = body.total ?: remoteItems.size
                    )
                    Log.d(TAG, "Histórico de Altas cargado con éxito: ${remoteItems.size} registros")
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "Error HTTP ${response.code()} en getHistorialAltas: $err")
                    loadLocalOfflineAltas()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción de red al consultar historial de altas (cargando locales)", e)
                loadLocalOfflineAltas()
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    fun fetchHistorialEdiciones() {
        val currentState = _uiState.value
        val dias = currentState.selectedDias
        val estadoParam = if (currentState.selectedEstado == "TODOS") null else currentState.selectedEstado
        val searchParam = currentState.searchQuery.ifBlank { null }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val response = apiService.getHistorialEdiciones(
                    dias = dias,
                    estadoRevision = estadoParam,
                    search = searchParam
                )
                Log.d(TAG, "getHistorialEdiciones HTTP Code: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteItems = body.data

                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        edicionesItems = remoteItems,
                        totalCount = body.total ?: remoteItems.size
                    )
                    Log.d(TAG, "Histórico de Ediciones cargado con éxito: ${remoteItems.size} registros")
                } else {
                    val err = response.errorBody()?.string()
                    Log.e(TAG, "Error HTTP ${response.code()} en getHistorialEdiciones: $err")
                    loadLocalOfflineEdiciones()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción de red al consultar historial de ediciones (cargando locales)", e)
                loadLocalOfflineEdiciones()
            } finally {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    private suspend fun loadLocalOfflineAltas() {
        val pendingLocals = saneamientoDao.getPendingSync()
            .filter { it.tipoRegistro == "ALTA" }
            .map { it.toItemAltaHistorialDto() }

        _uiState.value = _uiState.value.copy(
            items = pendingLocals,
            totalCount = pendingLocals.size
        )
    }

    private suspend fun loadLocalOfflineEdiciones() {
        val pendingLocals = saneamientoDao.getPendingSync()
            .filter { it.tipoRegistro == "EDICION" }
            .map { it.toItemEdicionHistorialDto() }

        _uiState.value = _uiState.value.copy(
            edicionesItems = pendingLocals,
            totalCount = pendingLocals.size
        )
    }

    fun setDiasFilter(dias: Int) {
        _uiState.value = _uiState.value.copy(selectedDias = dias)
        fetchCurrentTab()
    }

    fun setEstadoFilter(estado: String) {
        _uiState.value = _uiState.value.copy(selectedEstado = estado)
        fetchCurrentTab()
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun selectItemDetail(item: ItemAltaHistorialDto?) {
        _uiState.value = _uiState.value.copy(selectedItemDetail = item)
    }

    fun selectEdicionDetail(item: ItemEdicionHistorialDto?) {
        _uiState.value = _uiState.value.copy(selectedEdicionDetail = item)
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private fun SaneamientoBaseEntity.toItemAltaHistorialDto(): ItemAltaHistorialDto {
        return ItemAltaHistorialDto(
            id = this.id,
            tipoRegistro = "ALTA",
            ruta = this.route,
            cliente = this.cliente,
            nombres = this.nombres,
            apellidoPaterno = this.apellidoPaterno,
            apellidoMaterno = this.apellidoMaterno,
            tipoNegocio = this.tipoNegocio,
            zona = this.zona,
            celular = this.celular,
            telefono = this.telefono,
            direccion = this.direccion,
            referencia = this.referencia,
            documentoIdentidad = this.documentoIdentidad,
            expedido = this.expedido,
            latitud = this.latitude,
            longitud = this.longitude,
            photoUrl = this.localPhotoPath,
            estadoRevision = "PENDIENTE",
            createdAt = this.createdAt
        )
    }

    private fun SaneamientoBaseEntity.toItemEdicionHistorialDto(): ItemEdicionHistorialDto {
        return ItemEdicionHistorialDto(
            id = this.id,
            clienteId = this.clienteId,
            ruta = this.route,
            cliente = this.cliente,
            tipoNegocio = this.tipoNegocio,
            celular = this.celular,
            direccion = this.direccion,
            referencia = this.referencia,
            latitud = this.latitude,
            longitud = this.longitude,
            photoUrl = this.localPhotoPath,
            estadoRevision = "PENDIENTE",
            createdAt = this.createdAt
        )
    }
}
