package com.alvarosega.trackingventas.ui.tracking

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.alvarosega.trackingventas.data.local.dao.EdicionClienteDao
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.data.local.dao.SyncOutboxDao
import com.alvarosega.trackingventas.data.local.dao.VisitaDao
import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import com.alvarosega.trackingventas.data.local.entity.SyncOutboxEntity
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.location.LocationClient
import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.WorkdayStatusResponseDto
import com.alvarosega.trackingventas.data.remote.dto.EdicionesResumenResponseDto
import com.alvarosega.trackingventas.data.remote.dto.FronteraRutaDto
import com.alvarosega.trackingventas.data.remote.dto.PlanRuteoDto
import com.alvarosega.trackingventas.data.remote.dto.PuntoDto
import com.alvarosega.trackingventas.data.remote.dto.VisitaHoyDto
import com.alvarosega.trackingventas.data.remote.dto.VisitaHoyLocalProjection
import com.alvarosega.trackingventas.data.remote.dto.VisitaHoyStatusResolver
import com.alvarosega.trackingventas.data.remote.dto.VisitasHoySummary
import com.alvarosega.trackingventas.data.remote.dto.findDoubleVisitClientIds
import com.alvarosega.trackingventas.data.remote.dto.toEntity
import com.alvarosega.trackingventas.data.sync.MorningSyncManager
import com.alvarosega.trackingventas.data.time.ServerTimeManager
import com.alvarosega.trackingventas.worker.SyncScheduler
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class MapFilterType {
    TODOS, PENDIENTES, VISITADOS
}

enum class MapMode {
    VISITAS, CENSO, INVENTARIO
}

data class LocationPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float = 0f
)

data class MapCameraState(
    val latitude: Double,
    val longitude: Double,
    val zoomLevel: Double = 18.5
)

@HiltViewModel
class MainMapViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val locationClient: LocationClient,
    private val planRuteoDao: PlanRuteoDao,
    private val visitaDao: VisitaDao,
    private val syncOutboxDao: SyncOutboxDao,
    private val edicionClienteDao: EdicionClienteDao,
    private val visitaApiService: VisitaApiService,
    private val authApiService: AuthApiService,
    private val authRepository: com.alvarosega.trackingventas.data.repository.AuthRepository,
    private val moduleConfigManager: com.alvarosega.trackingventas.data.local.ModuleConfigManager,
    private val mapDailyCacheManager: MapDailyCacheManager,
    private val sessionPreferences: SessionPreferences,
    private val serverTimeManager: ServerTimeManager,
    private val morningSyncManager: MorningSyncManager
) : ViewModel() {

    val isOperationActive: StateFlow<Boolean> = sessionPreferences.isOperationActive
    val activeRoute: StateFlow<String> = sessionPreferences.activeRoute
    val userName: StateFlow<String> = sessionPreferences.username
    val activeDay: StateFlow<String> = sessionPreferences.activeDay
    val workdayLimitTime: StateFlow<String?> = sessionPreferences.workdayLimitTime
    val workdayStatus: StateFlow<WorkdayStatusResponseDto?> = sessionPreferences.workdayStatus
    val activeModules: StateFlow<Map<String, Boolean>> = moduleConfigManager.activeModules
    val homeMenuSections: StateFlow<List<com.alvarosega.trackingventas.data.local.HomeMenuSection>> =
        moduleConfigManager.homeMenuSections

    // Cola Offline (Outbox) — contador reactivo en vivo para barra superior y vista "Pendientes de sincronizar"
    val pendingOutboxCount: StateFlow<Int> = syncOutboxDao.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val failedValidationCount: StateFlow<Int> = syncOutboxDao.observeFailedValidationCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val activeOutboxItems: StateFlow<List<SyncOutboxEntity>> = syncOutboxDao.observeAllActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isMorningSyncRunning = MutableStateFlow(false)
    val isMorningSyncRunning: StateFlow<Boolean> = _isMorningSyncRunning.asStateFlow()

    private val _latestLocation = MutableStateFlow<LocationPoint?>(null)
    val latestLocation: StateFlow<LocationPoint?> = _latestLocation.asStateFlow()

    private val _selectedFilter = MutableStateFlow(MapFilterType.TODOS)
    val selectedFilter: StateFlow<MapFilterType> = _selectedFilter.asStateFlow()

    private val _mapMode = MutableStateFlow(MapMode.VISITAS)
    val mapMode: StateFlow<MapMode> = _mapMode.asStateFlow()

    fun setMapMode(mode: MapMode) {
        _mapMode.value = mode
    }

    // Fecha actual de Bolivia (YYYY-MM-DD) para combinar GET /api/visitas/hoy + visitas locales de hoy en Room
    private val _todayDate = MutableStateFlow(serverTimeManager.getBoliviaDate())
    private val _serverVisitasHoy = MutableStateFlow<List<VisitaHoyDto>>(
        mapDailyCacheManager.getVisitasHoyForDate(
            date = serverTimeManager.getBoliviaDate(),
            route = sessionPreferences.getActiveRouteDirect()
        ).orEmpty()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    private val localVisitasHoy: Flow<List<VisitaHoyLocalProjection>> = combine(
        _todayDate,
        activeRoute
    ) { date, route ->
        date to route.trim()
    }.flatMapLatest { (date, route) ->
        visitaDao.observeTodayVisitas(datePrefix = date, route = route)
    }

    /**
     * Resumen reactivo de visitas de hoy (servidor GET /api/visitas/hoy + visitas offline de hoy en Room).
     * Permite colorear pines en el mapa (verde Preventa / rojo sin preventa / azul pendiente) y mostrar
     * el contador en la pantalla principal sin recargar /api/plan-ruteo.
     */
    val visitasHoySummary: StateFlow<VisitasHoySummary> = combine(
        _serverVisitasHoy,
        localVisitasHoy
    ) { serverList, localList ->
        VisitaHoyStatusResolver.merge(serverList, localList)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, VisitasHoySummary())

    // Eagerly: mantiene los pines ya cargados en memoria mientras la app esté abierta en sesión,
    // evitando el parpadeo inicial vacío cada vez que se entra al mapa.
    val allClients: StateFlow<List<PlanRuteoEntity>> = planRuteoDao.getPendingClientsByDay()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todayScheduledClientsCount: StateFlow<Int> = allClients.map { clients ->
        clients.count { !it.status.equals("referencial", ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val filteredClients: StateFlow<List<PlanRuteoEntity>> = combine(
        allClients,
        _selectedFilter,
        visitasHoySummary
    ) { clients, filter, visitedSummary ->
        when (filter) {
            MapFilterType.TODOS -> clients
            MapFilterType.PENDIENTES -> clients.filter { !visitedSummary.isVisited(it.clientId) }
            MapFilterType.VISITADOS -> clients.filter { visitedSummary.isVisited(it.clientId) }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @Volatile
    private var _lastCameraState: MapCameraState? = null
    val lastCameraState: MapCameraState?
        get() = _lastCameraState

    fun saveCameraState(latitude: Double, longitude: Double, zoomLevel: Double) {
        if (latitude != 0.0 && longitude != 0.0 && zoomLevel in 5.0..22.0) {
            _lastCameraState = MapCameraState(latitude, longitude, zoomLevel)
        }
    }

    @Volatile
    private var lastGpsUpdatedAtMs: Long = 0L

    companion object {
        private const val GPS_SILENT_FRESHNESS_MS = 30_000L
    }

    private val _showAllClients = MutableStateFlow(false)
    val showAllClients: StateFlow<Boolean> = _showAllClients.asStateFlow()

    private val _isLoadingClients = MutableStateFlow(false)
    val isLoadingClients: StateFlow<Boolean> = _isLoadingClients.asStateFlow()

    // Caché en memoria de detalles de clientes consultados bajo demanda al tocar un pin
    private val _clientDetails = MutableStateFlow<Map<Long, PlanRuteoEntity>>(emptyMap())
    val clientDetails: StateFlow<Map<Long, PlanRuteoEntity>> = _clientDetails.asStateFlow()

    // Directorio ligero de nombres (clienteId -> nombre) para el buscador del mapa por nombre o código
    private val _clientSearchDirectory = MutableStateFlow<Map<Long, String>>(
        mapDailyCacheManager.getClientDirectoryForDate(
            date = serverTimeManager.getBoliviaDate(),
            route = sessionPreferences.getActiveRouteDirect()
        ).orEmpty()
    )
    val clientSearchDirectory: StateFlow<Map<Long, String>> = _clientSearchDirectory.asStateFlow()

    private val _isLoadingClientDirectory = MutableStateFlow(false)
    val isLoadingClientDirectory: StateFlow<Boolean> = _isLoadingClientDirectory.asStateFlow()

    @Volatile
    private var directorySyncedKey: String? = null

    /**
     * Carga bajo demanda los nombres de clientes para permitir búsqueda por nombre o código en el mapa:
     * 1) Reutiliza caché diario + tabla local `edicion_cliente_local` (0 tráfico si ya está disponible hoy).
     * 2) Consulta `GET /api/visitas/clientes` (ligero, ETag/304) una sola vez por día cuando el vendedor abre el buscador.
     */
    fun ensureClientSearchDirectoryLoaded(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val todayDate = serverTimeManager.getBoliviaDate()
            val routeName = sessionPreferences.getActiveRouteDirect().trim()
            val currentKey = "$todayDate|$routeName"

            val merged = LinkedHashMap<Long, String>(_clientSearchDirectory.value)

            // 1. Caché diario en disco/memoria
            val cachedDaily = mapDailyCacheManager.getClientDirectoryForDate(todayDate, routeName)
            if (cachedDaily != null) {
                cachedDaily.forEach { (id, name) ->
                    if (name.isNotBlank()) merged[id] = name
                }
            }

            // 2. Respaldo offline desde Room (edicion_cliente_local)
            try {
                edicionClienteDao.getAll().forEach { item ->
                    val cleanName = item.nombre.trim()
                    if (item.clienteId > 0L && cleanName.isNotEmpty() && !merged.containsKey(item.clienteId)) {
                        merged[item.clienteId] = cleanName
                    }
                }
            } catch (_: Exception) {
            }

            if (merged.size != _clientSearchDirectory.value.size) {
                _clientSearchDirectory.value = merged.toMap()
            }

            // Si ya tenemos caché diario fresco de servidor para hoy y no es forceRefresh, 0 red
            if (!forceRefresh && (directorySyncedKey == currentKey || (cachedDaily != null && cachedDaily.isNotEmpty()))) {
                directorySyncedKey = currentKey
                return@launch
            }

            if (_isLoadingClientDirectory.value) return@launch
            _isLoadingClientDirectory.value = true
            try {
                val response = visitaApiService.getVisitasClientes(dia = null)
                if (response.isSuccessful && response.body() != null) {
                    val fetched = LinkedHashMap<Long, String>(merged)
                    response.body()!!.forEach { dto ->
                        val cleanName = dto.nombre.trim()
                        if (dto.clienteId > 0L && cleanName.isNotEmpty()) {
                            fetched[dto.clienteId] = cleanName
                        }
                    }
                    _clientSearchDirectory.value = fetched.toMap()
                    mapDailyCacheManager.saveClientDirectoryForDate(todayDate, routeName, fetched)
                    directorySyncedKey = currentKey
                    Log.d("MAP_SEARCH", "Directorio ligero de búsqueda actualizado: ${fetched.size} clientes")
                }
            } catch (e: Exception) {
                Log.w("MAP_SEARCH", "Sin red para GET /api/visitas/clientes; buscando con caché local y códigos", e)
            } finally {
                _isLoadingClientDirectory.value = false
            }
        }
    }

    private val _loadingClientDetailId = MutableStateFlow<Long?>(null)
    val loadingClientDetailId: StateFlow<Long?> = _loadingClientDetailId.asStateFlow()

    private val _clientDetailErrorId = MutableStateFlow<Long?>(null)
    val clientDetailErrorId: StateFlow<Long?> = _clientDetailErrorId.asStateFlow()

    val doubleVisitClientIds: StateFlow<Set<Long>> = sessionPreferences.doubleVisitClientIds

    // Nivel 1 — Resumen de alertas/estados de Ediciones para badge en pantalla principal (ETag / 304)
    private val _edicionesResumen = MutableStateFlow<EdicionesResumenResponseDto?>(null)
    val edicionesResumen: StateFlow<EdicionesResumenResponseDto?> = _edicionesResumen.asStateFlow()

    fun fetchEdicionesResumen() {
        if (!isModuleActive(com.alvarosega.trackingventas.data.local.ModuleConfigManager.CODE_EDICIONES) &&
            !isModuleActive(com.alvarosega.trackingventas.data.local.ModuleConfigManager.CODE_ALTAS)
        ) {
            _edicionesResumen.value = null
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = visitaApiService.getEdicionesResumen()
                if (response.isSuccessful && response.body() != null) {
                    _edicionesResumen.value = response.body()
                    Log.d("EDICIONES_RESUMEN", "Resumen ediciones actualizado: ${response.body()}")
                }
            } catch (e: Exception) {
                Log.w("EDICIONES_RESUMEN", "No se pudo consultar GET /api/ediciones/resumen", e)
            }
        }
    }

    // Nivel 1 — Badge de Pedidos Rechazados en pantalla principal (GET /api/pedidos-rechazados/resumen, ETag / 304)
    private val _pendingRechazosCount = MutableStateFlow(0)
    val pendingRechazosCount: StateFlow<Int> = _pendingRechazosCount.asStateFlow()

    fun fetchPedidosRechazadosResumen() {
        if (!isModuleActive(com.alvarosega.trackingventas.data.local.ModuleConfigManager.CODE_PEDIDOS_RECHAZADOS)) {
            _pendingRechazosCount.value = 0
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = visitaApiService.getPedidosRechazadosResumen()
                if (response.isSuccessful && response.body() != null) {
                    _pendingRechazosCount.value = response.body()!!.totalPendientes.coerceAtLeast(0)
                    Log.d("RECHAZOS_RESUMEN", "Resumen pedidos rechazados: ${_pendingRechazosCount.value} pendientes")
                }
            } catch (e: Exception) {
                Log.w("RECHAZOS_RESUMEN", "No se pudo consultar GET /api/pedidos-rechazados/resumen", e)
            }
        }
    }

    /**
     * Consulta ligera `GET /api/visitas/hoy` (~1 KB, protegido con ETag / 304 Not Modified en OkHttp)
     * para colorear los pines visitados hoy en el mapa (verde Preventa / rojo sin preventa) y
     * actualizar el contador de la pantalla principal sin recargar `/api/plan-ruteo`.
     */
    fun fetchVisitasHoy() {
        viewModelScope.launch(Dispatchers.IO) {
            val todayDate = serverTimeManager.getBoliviaDate()
            val routeName = sessionPreferences.getActiveRouteDirect()
            val previousDate = _todayDate.value
            if (previousDate != todayDate) {
                _todayDate.value = todayDate
                _serverVisitasHoy.value = mapDailyCacheManager.getVisitasHoyForDate(todayDate, routeName).orEmpty()
            } else if (_serverVisitasHoy.value.isEmpty()) {
                mapDailyCacheManager.getVisitasHoyForDate(todayDate, routeName)?.let { cached ->
                    _serverVisitasHoy.value = cached
                }
            }

            try {
                val response = visitaApiService.getVisitasHoy()
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!
                    mapDailyCacheManager.saveVisitasHoyForDate(todayDate, routeName, list)
                    _serverVisitasHoy.value = list
                    Log.d("VISITAS_HOY", "GET /api/visitas/hoy actualizado: ${list.size} registro(s) para $todayDate")
                } else {
                    Log.w("VISITAS_HOY", "GET /api/visitas/hoy HTTP ${response.code()}; se mantiene caché diario + Room")
                }
            } catch (e: Exception) {
                Log.w("VISITAS_HOY", "Sin red en GET /api/visitas/hoy; operando con caché diario + Room local", e)
            }
        }
    }

    private var syncPlanJob: Job? = null
    private var detailLoadJob: Job? = null
    @Volatile
    private var dayClientIds: Set<Long> = emptySet()
    @Volatile
    private var hasLoadedDayClientIds: Boolean = false

    fun toggleShowAllClients() {
        val next = !_showAllClients.value
        _showAllClients.value = next
        syncPlanRuteo(showAll = next, forceRefresh = false)
    }

    fun loadClientDetail(clientId: Long, forceRefresh: Boolean = false) {
        if (clientId <= 0L) return
        if (!forceRefresh && _clientDetails.value.containsKey(clientId)) {
            _clientDetailErrorId.value = null
            return
        }

        detailLoadJob?.cancel()
        detailLoadJob = viewModelScope.launch(Dispatchers.IO) {
            _loadingClientDetailId.value = clientId
            _clientDetailErrorId.value = null
            try {
                val basePin = planRuteoDao.getClientById(clientId)
                    ?: allClients.value.firstOrNull { it.clientId == clientId }
                    ?: PlanRuteoEntity(
                        clientId = clientId,
                        clientName = "",
                        route = activeRoute.value.ifBlank { "SIN_RUTA" },
                        day = "",
                        address = null,
                        latitude = 0.0,
                        longitude = 0.0,
                        status = "active"
                    )

                val (clienteResp, avanceResp) = coroutineScope {
                    val clienteDeferred = async {
                        try {
                            visitaApiService.getVisitaClienteDetalle(clientId)
                        } catch (e: Exception) {
                            Log.w("MAP_DETAIL", "Error consultando GET /api/visitas/clientes/$clientId", e)
                            null
                        }
                    }
                    val avanceDeferred = async {
                        if (!isModuleActive(com.alvarosega.trackingventas.data.local.ModuleConfigManager.CODE_AVANCE_MENSUAL)) {
                            null
                        } else {
                            try {
                                visitaApiService.getAvanceCliente(clientId)
                            } catch (e: Exception) {
                                Log.w("MAP_DETAIL", "Error consultando GET /api/avance/mensual/clientes/$clientId", e)
                                null
                            }
                        }
                    }
                    Pair(clienteDeferred.await(), avanceDeferred.await())
                }

                var enriched = basePin
                var anySuccess = false

                val clienteData = if (clienteResp?.isSuccessful == true) clienteResp.body() else null
                if (clienteData != null) {
                    enriched = clienteData.mergeInto(enriched)
                    if (clienteData.hasDoubleVisit()) {
                        val updatedDoubleIds = sessionPreferences.getDoubleVisitClientIdsDirect() + clientId
                        sessionPreferences.saveDoubleVisitClientIds(updatedDoubleIds)
                    }
                    anySuccess = true
                }

                val avanceData = if (avanceResp?.isSuccessful == true) avanceResp.body() else null
                if (avanceData != null) {
                    enriched = enriched.copy(
                        clientName = enriched.clientName.ifBlank { avanceData.cliente?.trim().orEmpty() },
                        day = enriched.day.ifBlank { avanceData.diaVisita?.trim().orEmpty() },
                        objetivoAlDia = avanceData.objetivoAlDia,
                        ventaAcumulada = avanceData.ventaAcumulada
                    )
                    anySuccess = true
                }

                if (anySuccess) {
                    planRuteoDao.insertIfNotExists(listOf(enriched))
                    _clientDetails.value = _clientDetails.value + (clientId to enriched)
                    if (enriched.clientName.isNotBlank()) {
                        _clientSearchDirectory.value = _clientSearchDirectory.value + (clientId to enriched.clientName.trim())
                    }
                    _clientDetailErrorId.value = null
                    Log.d("MAP_DETAIL", "Detalle puntual cargado para cliente #$clientId: ${enriched.clientName} (${enriched.day})")
                } else {
                    _clientDetailErrorId.value = clientId
                }
            } catch (e: Exception) {
                Log.e("MAP_DETAIL", "Excepción cargando detalle bajo demanda del cliente #$clientId", e)
                _clientDetailErrorId.value = clientId
            } finally {
                if (_loadingClientDetailId.value == clientId) {
                    _loadingClientDetailId.value = null
                }
            }
        }
    }

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isRefreshingGps = MutableStateFlow(false)
    val isRefreshingGps: StateFlow<Boolean> = _isRefreshingGps.asStateFlow()

    private val _routeBoundary = MutableStateFlow<FronteraRutaDto?>(
        mapDailyCacheManager.getFronteraForDate(
            date = serverTimeManager.getBoliviaDate(),
            route = sessionPreferences.getActiveRouteDirect().ifBlank { null }
        )?.takeIf { it.hasBoundary }?.frontera
    )
    val routeBoundary: StateFlow<FronteraRutaDto?> = _routeBoundary.asStateFlow()

    /**
     * Descarga la frontera oficial de la ruta 1 vez al día (caché local diario por YYYY-MM-DD y ruta),
     * o inmediatamente si [forceRefresh] es true (aprovechando ETag / 304 Not Modified de OkHttp).
     */
    fun fetchFronteraRuta(rutaOpcional: String? = null, forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val todayDate = serverTimeManager.getBoliviaDate()
            val targetRoute = rutaOpcional ?: sessionPreferences.activeRoute.value.ifBlank { null }

            if (!forceRefresh) {
                val cached = mapDailyCacheManager.getFronteraForDate(todayDate, targetRoute)
                if (cached != null) {
                    _routeBoundary.value = if (cached.hasBoundary) cached.frontera else null
                    Log.d(
                        "FRONTERA_DEBUG",
                        "Frontera reutilizada desde caché diario ($todayDate, ruta=$targetRoute, puntos=${cached.frontera?.puntos?.size ?: 0})"
                    )
                    return@launch
                }
            }

            try {
                val response = visitaApiService.getFronteraRuta(targetRoute)
                Log.d("FRONTERA_DEBUG", "getFronteraRuta HTTP Code: ${response.code()}")
                when {
                    response.code() == 404 -> {
                        // Ruta sin frontera oficial registrada en dim_fronteras_rutas: manejo silencioso y cacheado para el día
                        _routeBoundary.value = null
                        mapDailyCacheManager.saveFronteraForDate(todayDate, targetRoute, null)
                        Log.d("FRONTERA_DEBUG", "Ruta sin frontera oficial (404); no se dibujará polígono en el mapa.")
                    }
                    response.isSuccessful && response.body() != null -> {
                        val rawJson = response.body()!!.string()
                        Log.d("FRONTERA_DEBUG", "Frontera JSON recibido (${rawJson.length} chars)")

                        val gson = Gson()
                        val parsedDto = try {
                            if (rawJson.trim().startsWith("[")) {
                                val listType = object : com.google.gson.reflect.TypeToken<List<PuntoDto>>() {}.type
                                val points: List<PuntoDto> = gson.fromJson(rawJson, listType) ?: emptyList()
                                FronteraRutaDto(puntos = points)
                            } else {
                                gson.fromJson(rawJson, FronteraRutaDto::class.java)
                            }
                        } catch (e: Exception) {
                            Log.e("FRONTERA_DEBUG", "Error parseando JSON de frontera", e)
                            null
                        }

                        if (parsedDto != null && parsedDto.puntos.size >= 3) {
                            _routeBoundary.value = parsedDto
                            mapDailyCacheManager.saveFronteraForDate(todayDate, targetRoute, parsedDto)
                            Log.d("FRONTERA_DEBUG", "Frontera guardada en caché diario con ${parsedDto.puntos.size} puntos")
                        } else {
                            _routeBoundary.value = null
                            mapDailyCacheManager.saveFronteraForDate(todayDate, targetRoute, null)
                            Log.w("FRONTERA_DEBUG", "Frontera vacía o sin suficientes puntos válidos en el JSON")
                        }
                    }
                    else -> {
                        val err = response.errorBody()?.string()
                        Log.w("FRONTERA_DEBUG", "Error HTTP ${response.code()} consultando frontera de ruta: $err")
                    }
                }
            } catch (e: Exception) {
                Log.w("FRONTERA_DEBUG", "Excepción consultando frontera de ruta; se mantiene estado/caché actual", e)
            }
        }
    }

    init {
        runMorningSync(forceRefresh = false)
        fetchVisitasHoy()
        fetchEdicionesResumen()
        fetchPedidosRechazadosResumen()
        forceRefreshGps(silent = true)
    }

    /**
     * Sincronización matutina ligera (secuencial, ~150 KB con ETag/304, sin descargar .glb).
     * Se ejecuta automáticamente una sola vez por día al abrir la app, o bajo demanda al pulsar
     * "Actualizar día" ([forceRefresh] = true).
     */
    fun runMorningSync(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            if (_isMorningSyncRunning.value) return@launch
            _isMorningSyncRunning.value = true
            try {
                val result = morningSyncManager.runMorningSync(
                    forceRefresh = forceRefresh,
                    includeAllClients = _showAllClients.value
                )
                // Refrescar frontera desde caché diario actualizado por MorningSyncManager
                val todayDate = serverTimeManager.getBoliviaDate()
                val routeName = sessionPreferences.getActiveRouteDirect().ifBlank { null }
                val cachedBoundary = mapDailyCacheManager.getFronteraForDate(todayDate, routeName)
                if (cachedBoundary != null) {
                    _routeBoundary.value = if (cachedBoundary.hasBoundary) cachedBoundary.frontera else null
                }

                if (forceRefresh) {
                    fetchVisitasHoy()
                    fetchEdicionesResumen()
                    fetchPedidosRechazadosResumen()
                    SyncScheduler.enqueueOutboxSync(appContext)
                    _statusMessage.value = if (result.succeededSteps > 0) {
                        "Día actualizado (${result.succeededSteps}/${result.totalSteps}) · Cola offline verificada"
                    } else {
                        "Sin señal: operando con datos guardados en el dispositivo"
                    }
                } else if (!result.executed) {
                    // Ya se sincronizó hoy; solo asegurar lectura de Room/caché diario sin red
                    refreshLocalWorkdaySchedule()
                    syncPlanRuteo(forceRefresh = false)
                    fetchFronteraRuta(forceRefresh = false)
                }
            } finally {
                _isMorningSyncRunning.value = false
            }
        }
    }

    /**
     * Disparo manual "Sincronizar ahora" usando ExistingWorkPolicy.KEEP para nunca duplicar Workers.
     */
    fun triggerManualOutboxSync() {
        SyncScheduler.enqueueOutboxSync(appContext)
        _statusMessage.value = "Sincronizando cola pendiente (1 por 1)..."
    }

    /**
     * Permite al vendedor reintentar un registro que quedó en FAILED_VALIDATION (HTTP 422)
     * después de corregir datos en backend o revisar el mensaje de error.
     */
    fun retryFailedOutboxItem(outboxId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            syncOutboxDao.resetToPending(outboxId)
            SyncScheduler.enqueueOutboxSync(appContext)
            _statusMessage.value = "Registro reencolado para sincronizar"
        }
    }

    fun refreshAppModules(forceRefresh: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!forceRefresh && moduleConfigManager.activeModules.value.isNotEmpty()) {
                return@launch
            }
            authRepository.syncAppModules()
        }
    }

    fun isModuleActive(code: String): Boolean {
        return moduleConfigManager.isModuleActive(code)
    }

    /**
     * Consulta GET /api/workday/status una sola vez al abrir la app o cuando cambia la fecha del día,
     * a menos que [forceRefresh] sea true (botón manual de recarga).
     * El resto del día evalúa localmente [start_time, end_time] con 0 tráfico de red.
     */
    fun checkWorkdayStatus(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val todayDate = serverTimeManager.getBoliviaDate()
            refreshLocalWorkdaySchedule()

            if (!forceRefresh && !sessionPreferences.shouldFetchWorkdayStatus(todayDate)) {
                Log.d("WORKDAY_DEBUG", "Horario laboral reutilizado desde caché local ($todayDate); sin petición HTTP.")
                return@launch
            }

            try {
                val response = authApiService.getWorkdayStatus()
                Log.d("WORKDAY_DEBUG", "getWorkdayStatus HTTP Code: ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    val status = response.body()!!
                    Log.d(
                        "WORKDAY_DEBUG",
                        "getWorkdayStatus: isActive=${status.isActive}, withinSchedule=${status.withinSchedule}, " +
                            "isWorkingDay=${status.isWorkingDay}, horario=${status.startTime}-${status.endTime}, " +
                            "date=${status.workDate}"
                    )
                    sessionPreferences.saveWorkdayStatus(status, fetchedDate = todayDate)
                } else {
                    refreshLocalWorkdaySchedule()
                }
            } catch (e: Exception) {
                Log.e("WORKDAY_DEBUG", "Excepción verificando horario laboral en backend; evaluando caché local", e)
                refreshLocalWorkdaySchedule()
            }
        }
    }

    /**
     * Reevalúa localmente la habilitación automática usando [start_time, end_time] en caché.
     * Retorna true si hubo un cambio de estado (ej. cruce de hora de inicio o cierre).
     */
    fun refreshLocalWorkdaySchedule(): Boolean {
        val previous = sessionPreferences.isOperationActiveDirect()
        val evaluated = sessionPreferences.evaluateWorkdayScheduleLocally(
            serverTimeManager.getSecureCurrentTimeMillis()
        )
        if (evaluated != null && evaluated != previous) {
            sessionPreferences.setOperationState(evaluated)
            return true
        }
        return false
    }

    fun forceRefreshGps(
        silent: Boolean = false,
        onLocationFound: ((Double, Double) -> Unit)? = null
    ) {
        val nowMs = System.currentTimeMillis()
        val existingLoc = _latestLocation.value
        if (silent && existingLoc != null && (nowMs - lastGpsUpdatedAtMs) < GPS_SILENT_FRESHNESS_MS) {
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val showSpinner = !silent || _latestLocation.value == null
            if (showSpinner) {
                _isRefreshingGps.value = true
            }
            try {
                val freshLocation = locationClient.getCurrentLocation()
                val spoofReason = locationClient.consumeLastSpoofingReason()
                if (spoofReason != null) {
                    _latestLocation.value = null
                    _statusMessage.value = "Ubicación simulada o Fake GPS detectado. Acción bloqueada."
                } else if (freshLocation != null) {
                    lastGpsUpdatedAtMs = System.currentTimeMillis()
                    _latestLocation.value = LocationPoint(
                        latitude = freshLocation.latitude,
                        longitude = freshLocation.longitude,
                        accuracy = freshLocation.accuracy
                    )
                    withContext(Dispatchers.Main) {
                        onLocationFound?.invoke(freshLocation.latitude, freshLocation.longitude)
                    }
                }
            } catch (e: Exception) {
                if (!silent) {
                    _statusMessage.value = "Error GPS: ${e.localizedMessage ?: "No disponible"}"
                }
            } finally {
                if (showSpinner) {
                    _isRefreshingGps.value = false
                }
            }
        }
    }

    fun setFilter(filter: MapFilterType) {
        _selectedFilter.value = filter
    }

    /**
     * Descarga el Plan de Ruteo (`GET /api/plan-ruteo` o `?todos=1`) 1 vez al día por ruta y modo,
     * reutilizando el caché local/memoria al navegar entre pantallas.
     * Solo consulta la red si cambió el día, no hay caché local o [forceRefresh] es true
     * (donde OkHttp enviará If-None-Match y aprovechará 304 Not Modified).
     */
    fun syncPlanRuteo(
        showAll: Boolean = _showAllClients.value,
        clearDetailCache: Boolean = false,
        forceRefresh: Boolean = false
    ) {
        syncPlanJob?.cancel()
        syncPlanJob = viewModelScope.launch(Dispatchers.IO) {
            val todayDate = serverTimeManager.getBoliviaDate()
            val routeName = sessionPreferences.activeRoute.value
            val todosParam = if (showAll) 1 else null

            // 1. Intentar reutilizar caché local diario (memoria + JSON en disco) sin peticiones HTTP
            if (!forceRefresh && !clearDetailCache) {
                val cachedDtos = mapDailyCacheManager.getPlanRuteoForDate(todayDate, routeName, showAll)
                if (cachedDtos != null) {
                    val cachedDayDtos = mapDailyCacheManager.getPlanRuteoForDate(todayDate, routeName, showAll = false)
                    if (cachedDayDtos != null) {
                        dayClientIds = cachedDayDtos.map { it.clienteId.toLong() }.toSet()
                        hasLoadedDayClientIds = true
                    } else if (!showAll) {
                        dayClientIds = cachedDtos.map { it.clienteId.toLong() }.toSet()
                        hasLoadedDayClientIds = true
                    }

                    val existingInRoom = planRuteoDao.getAllClientsDirect()
                    if (!mapDailyCacheManager.isRoomSyncedFor(todayDate, routeName, showAll) ||
                        (cachedDtos.isNotEmpty() && existingInRoom.isEmpty())
                    ) {
                        persistPlanDtosToRoom(
                            dtos = cachedDtos,
                            routeName = routeName,
                            showAll = showAll,
                            clearDetailCache = false
                        )
                        mapDailyCacheManager.markRoomSyncedFor(todayDate, routeName, showAll)
                    }

                    Log.d(
                        "SYNC_DEBUG",
                        "Plan de ruteo reutilizado desde caché diario ($todayDate, todos=$todosParam, pines=${cachedDtos.size}); 0 peticiones HTTP."
                    )
                    return@launch
                }
            }

            // 2. Descargar desde backend (OkHttp aprovechará ETag / 304 Not Modified automáticamente)
            _isLoadingClients.value = true
            Log.d("SYNC_DEBUG", "Iniciando GET api/plan-ruteo (todos=$todosParam, forceRefresh=$forceRefresh)...")
            try {
                // Reutilizar dayClientIds desde caché diario si ya se descargó hoy
                if (showAll && !forceRefresh && !hasLoadedDayClientIds) {
                    mapDailyCacheManager.getPlanRuteoForDate(todayDate, routeName, showAll = false)?.let { cachedDay ->
                        dayClientIds = cachedDay.map { it.clienteId.toLong() }.toSet()
                        hasLoadedDayClientIds = true
                    }
                }

                var responsePlan: retrofit2.Response<List<PlanRuteoDto>>
                var dayDtosOptional: retrofit2.Response<List<PlanRuteoDto>>? = null

                if (showAll && (!hasLoadedDayClientIds || clearDetailCache || forceRefresh)) {
                    coroutineScope {
                        val allDeferred = async { visitaApiService.getPlanRuteo(todos = 1) }
                        val dayDeferred = async {
                            try {
                                visitaApiService.getPlanRuteo(todos = null)
                            } catch (_: Exception) {
                                null
                            }
                        }
                        responsePlan = allDeferred.await()
                        dayDtosOptional = dayDeferred.await()
                    }
                } else {
                    responsePlan = visitaApiService.getPlanRuteo(todos = todosParam)
                }

                if (dayDtosOptional?.isSuccessful == true && dayDtosOptional?.body() != null) {
                    val dayList = dayDtosOptional!!.body()!!
                    dayClientIds = dayList.map { it.clienteId.toLong() }.toSet()
                    hasLoadedDayClientIds = true
                    mapDailyCacheManager.savePlanRuteoForDate(todayDate, routeName, showAll = false, pins = dayList)
                }

                Log.d("SYNC_DEBUG", "GET api/plan-ruteo?todos=$todosParam HTTP: ${responsePlan.code()}")

                if (responsePlan.isSuccessful && responsePlan.body() != null) {
                    val dtos = responsePlan.body()!!
                    mapDailyCacheManager.savePlanRuteoForDate(todayDate, routeName, showAll = showAll, pins = dtos)

                    if (!showAll) {
                        dayClientIds = dtos.map { it.clienteId.toLong() }.toSet()
                        hasLoadedDayClientIds = true
                    }

                    val count = persistPlanDtosToRoom(
                        dtos = dtos,
                        routeName = routeName,
                        showAll = showAll,
                        clearDetailCache = clearDetailCache
                    )
                    mapDailyCacheManager.markRoomSyncedFor(todayDate, routeName, showAll)
                    Log.d("SYNC_DEBUG", "Pines ligeros guardados en Room y caché diario: $count (todos=$todosParam, hoy=${dayClientIds.size})")

                    if (count == 0) {
                        _statusMessage.value = if (showAll) {
                            "No se encontraron clientes activos en la ruta"
                        } else {
                            "No hay clientes programados para hoy"
                        }
                    }
                } else {
                    Log.e("SYNC_DEBUG", "Error HTTP ${responsePlan.code()} en GET api/plan-ruteo")
                    _statusMessage.value = "No se pudo cargar el plan de ruteo (${responsePlan.code()})"
                }
            } catch (e: Exception) {
                Log.e("SYNC_DEBUG", "Excepción durante syncPlanRuteo", e)
                _statusMessage.value = "Fallo de red al sincronizar ruteo"
            } finally {
                _isLoadingClients.value = false
            }
        }
    }

    private suspend fun persistPlanDtosToRoom(
        dtos: List<PlanRuteoDto>,
        routeName: String,
        showAll: Boolean,
        clearDetailCache: Boolean
    ): Int {
        val doubleVisitIds = dtos.findDoubleVisitClientIds()
        sessionPreferences.saveDoubleVisitClientIds(doubleVisitIds)

        val entities = dtos.map { dto ->
            val isToday = !showAll || dayClientIds.contains(dto.clienteId.toLong())
            dto.toEntity(route = routeName).copy(
                status = if (isToday) "day" else "referencial"
            )
        }
        val uniqueEntities = entities.distinctBy { it.clientId }

        val unsyncedVisitedIds = visitaDao.getUnsyncedVisitedClientIds().toSet()
        if (clearDetailCache) {
            _clientDetails.value = emptyMap()
            planRuteoDao.clearPlanRuteo()
        }
        planRuteoDao.refreshPreservingVisited(uniqueEntities, unsyncedVisitedIds)
        return uniqueEntities.size
    }

    fun isGpsEnabled(): Boolean = locationClient.isGpsEnabled()

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Llama a POST /api/logout antes de limpiar el token, detiene WorkManager y borra sesión/cachés locales
                authRepository.logout()
            } finally {
                try {
                    _serverVisitasHoy.value = emptyList()
                    _clientSearchDirectory.value = emptyMap()
                    directorySyncedKey = null
                    _edicionesResumen.value = null
                    _pendingRechazosCount.value = 0
                    planRuteoDao.clearPlanRuteo()
                } catch (_: Exception) {
                }
                withContext(Dispatchers.Main) {
                    onComplete()
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
