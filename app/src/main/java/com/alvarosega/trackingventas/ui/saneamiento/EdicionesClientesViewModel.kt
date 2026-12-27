package com.alvarosega.trackingventas.ui.saneamiento

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.EdicionClienteDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.entity.EdicionClienteEntity
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.location.LocationClient
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.ClienteEdicionItemDto
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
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
    private val locationClient: LocationClient,
    sessionPreferences: SessionPreferences,
    serverTimeManager: ServerTimeManager,
    private val planRuteoDao: PlanRuteoDao,
    private val edicionClienteDao: EdicionClienteDao
) : ViewModel() {

    private val gson = Gson()

    private val initialDia: String? =
        resolveVisitDayFromDate(sessionPreferences.getWorkdayStatusDirect()?.workDate)
            ?: resolveVisitDayFromDate(serverTimeManager.getBoliviaDate())

    private val _uiState = MutableStateFlow(EdicionesClientesUiState(selectedDia = initialDia))
    val uiState: StateFlow<EdicionesClientesUiState> = _uiState.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var fetchJob: Job? = null

    companion object {
        private const val TAG = "EDICIONES_CLIENTES_VM"
        val DIAS_SEMANA = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")

        /**
         * Mapea una fecha YYYY-MM-DD (zona horaria Bolivia) al día de visita hábil (Lunes..Sábado).
         * Retorna null para Domingo o fecha inválida.
         */
        fun resolveVisitDayFromDate(dateStr: String?): String? {
            if (dateStr.isNullOrBlank()) return null
            return try {
                val tz = TimeZone.getTimeZone("America/La_Paz")
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    isLenient = false
                    timeZone = tz
                }
                val parsed = sdf.parse(dateStr.trim()) ?: return null
                val cal = Calendar.getInstance(tz).apply { time = parsed }
                when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> "Lunes"
                    Calendar.TUESDAY -> "Martes"
                    Calendar.WEDNESDAY -> "Miércoles"
                    Calendar.THURSDAY -> "Jueves"
                    Calendar.FRIDAY -> "Viernes"
                    Calendar.SATURDAY -> "Sábado"
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    init {
        initializeDefaultDayAndFetch()
        loadUserLocationSilently()
    }

    private fun initializeDefaultDayAndFetch() {
        viewModelScope.launch(Dispatchers.IO) {
            var targetDia = _uiState.value.selectedDia
            if (targetDia == null) {
                // Respaldo (ej. domingo): tomar el día principal cargado en el plan de ruteo del día si existe
                val localDay = try {
                    planRuteoDao.getAllClientsDirect()
                        .asSequence()
                        .filter { !it.status.equals("referencial", ignoreCase = true) }
                        .flatMap { it.day.split(",").asSequence() }
                        .map { it.trim() }
                        .firstOrNull { day -> DIAS_SEMANA.any { it.equals(day, ignoreCase = true) } }
                        ?.let { matched -> DIAS_SEMANA.first { it.equals(matched, ignoreCase = true) } }
                } catch (_: Exception) {
                    null
                }
                if (localDay != null) {
                    targetDia = localDay
                    _uiState.value = _uiState.value.copy(selectedDia = localDay)
                }
            }
            fetchClientesInternal(targetDia)
        }
    }

    fun fetchClientes() {
        val diaParam = _uiState.value.selectedDia?.takeIf { it.isNotBlank() }
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch(Dispatchers.IO) {
            fetchClientesInternal(diaParam)
        }
    }

    private suspend fun loadFromRoomForDia(diaParam: String?): List<ClienteEdicionItemDto> {
        val cachedEntities = try {
            edicionClienteDao.getAll()
        } catch (_: Exception) {
            emptyList()
        }
        if (cachedEntities.isEmpty()) return emptyList()

        val listType = object : TypeToken<List<String>>() {}.type
        val allDtos = cachedEntities.map { entity ->
            val dias = entity.diaVisita.orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            val alertas = try {
                gson.fromJson<List<String>>(entity.alertasJson, listType) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
            ClienteEdicionItemDto(
                clienteId = entity.clienteId,
                nombre = entity.nombre,
                diasVisita = dias,
                dobleVisita = dias.size > 1,
                latitud = entity.latitude ?: 0.0,
                longitud = entity.longitude ?: 0.0,
                estadoEdicion = entity.estadoEdicion ?: ClienteEdicionItemDto.ESTADO_SIN_EDICION,
                alertas = alertas
            )
        }
        return if (diaParam.isNullOrBlank()) {
            allDtos
        } else {
            allDtos.filter { item ->
                item.diasVisita.any { it.equals(diaParam, ignoreCase = true) }
            }
        }
    }

    private suspend fun persistToRoom(list: List<ClienteEdicionItemDto>, replaceEntireCache: Boolean) {
        try {
            val entities = list.map { dto ->
                EdicionClienteEntity(
                    clienteId = dto.clienteId,
                    nombre = dto.nombre,
                    ruta = null,
                    diaVisita = dto.diasVisita.joinToString(", "),
                    latitude = dto.latitud,
                    longitude = dto.longitud,
                    estadoEdicion = dto.estadoEdicion,
                    alertasJson = gson.toJson(dto.alertas)
                )
            }
            if (replaceEntireCache) {
                edicionClienteDao.replaceAll(entities)
            } else if (entities.isNotEmpty()) {
                edicionClienteDao.insertAll(entities)
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar caché offline de ediciones", e)
        }
    }

    private suspend fun fetchClientesInternal(diaParam: String?) {
        // 1. Offline-first: cargar inmediatamente lo cacheado en Room para no mostrar pantalla vacía sin señal
        val localCached = loadFromRoomForDia(diaParam)
        if (localCached.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(clientes = localCached)
        }

        _uiState.value = _uiState.value.copy(isLoading = true)
        try {
            // Nivel 2: GET /api/ediciones/clientes (opcional ?dia=Lunes), protegido con ETag / 304
            val response = apiService.getEdicionesClientes(dia = diaParam)
            Log.d(TAG, "GET api/ediciones/clientes (dia=$diaParam) HTTP ${response.code()}")
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!
                persistToRoom(list, replaceEntireCache = diaParam.isNullOrBlank())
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
                if (_uiState.value.clientes.isEmpty()) {
                    _errorMessage.value = "No se pudo cargar clientes de edición (${response.code()})"
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción consultando GET /api/ediciones/clientes", e)
            _uiState.value = _uiState.value.copy(isLoading = false)
            if (_uiState.value.clientes.isEmpty()) {
                _errorMessage.value = "Sin conexión y sin datos locales de ediciones"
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
