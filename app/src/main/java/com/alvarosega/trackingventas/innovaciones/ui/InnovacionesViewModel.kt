package com.alvarosega.trackingventas.innovaciones.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.innovaciones.data.local.InnovacionModelCacheManager
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.repository.InnovacionesRepository
import com.alvarosega.trackingventas.worker.SyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class InnovacionesViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: InnovacionesRepository
) : ViewModel() {

    private var listLoadJob: Job? = null
    private var batchPrefetchJob: Job? = null
    private val downloadJobs = mutableMapOf<Long, Job>()

    private val _mesActual = MutableStateFlow<String?>(null)
    val mesActual: StateFlow<String?> = _mesActual.asStateFlow()

    private val _allInnovaciones = MutableStateFlow<List<InnovacionDto>>(emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedMarca = MutableStateFlow<String?>(null)
    val selectedMarca: StateFlow<String?> = _selectedMarca.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _cachedModelIds = MutableStateFlow<Set<Long>>(emptySet())
    val cachedModelIds: StateFlow<Set<Long>> = _cachedModelIds.asStateFlow()

    private val _downloadingModels = MutableStateFlow<Map<Long, Float>>(emptyMap())
    val downloadingModels: StateFlow<Map<Long, Float>> = _downloadingModels.asStateFlow()

    private val _isBatchPrefetching = MutableStateFlow(false)
    val isBatchPrefetching: StateFlow<Boolean> = _isBatchPrefetching.asStateFlow()

    private val _batchPrefetchStatus = MutableStateFlow<String?>(null)
    val batchPrefetchStatus: StateFlow<String?> = _batchPrefetchStatus.asStateFlow()

    private val _active3dViewer = MutableStateFlow<Pair<InnovacionDto, File>?>(null)
    val active3dViewer: StateFlow<Pair<InnovacionDto, File>?> = _active3dViewer.asStateFlow()

    private val _activeImageViewer = MutableStateFlow<InnovacionDto?>(null)
    val activeImageViewer: StateFlow<InnovacionDto?> = _activeImageViewer.asStateFlow()

    private val _imageViewerWifiNotice = MutableStateFlow<String?>(null)
    val imageViewerWifiNotice: StateFlow<String?> = _imageViewerWifiNotice.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    val totalCount: StateFlow<Int> = _allInnovaciones
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val uncached3dCount: StateFlow<Int> = combine(_allInnovaciones, _cachedModelIds) { list, cachedIds ->
        list.count { it.hasValid3dModel && !cachedIds.contains(it.id) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val marcas: StateFlow<List<String>> = _allInnovaciones
        .map { list ->
            list.mapNotNull { it.marca?.trim()?.takeIf { m -> m.isNotEmpty() } }
                .distinct()
                .sorted()
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val innovaciones: StateFlow<List<InnovacionDto>> = combine(
        _allInnovaciones,
        _searchQuery,
        _selectedMarca
    ) { list, query, marca ->
        filterInnovaciones(list, query, marca)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        internal fun filterInnovaciones(
            list: List<InnovacionDto>,
            query: String,
            selectedMarca: String?
        ): List<InnovacionDto> {
            val tokens = query.trim().lowercase(Locale.ROOT)
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }

            return list.filter { item ->
                if (!selectedMarca.isNullOrBlank() &&
                    !item.marca.equals(selectedMarca, ignoreCase = true)
                ) {
                    return@filter false
                }
                if (tokens.isEmpty()) return@filter true

                val title = item.titulo.lowercase(Locale.ROOT)
                val brand = item.marca?.lowercase(Locale.ROOT).orEmpty()
                val category = item.categoria?.lowercase(Locale.ROOT).orEmpty()
                val desc = item.descripcion?.lowercase(Locale.ROOT).orEmpty()

                tokens.all { token ->
                    title.contains(token) ||
                        brand.contains(token) ||
                        category.contains(token) ||
                        desc.contains(token)
                }
            }
        }
    }

    init {
        val snapshot = repository.getCachedSnapshot()
        if (snapshot != null) {
            _mesActual.value = snapshot.mesActual
            _allInnovaciones.value = snapshot.data
            _cachedModelIds.value = repository.getCachedModelIds(snapshot.data)
        } else {
            viewModelScope.launch {
                val roomSnapshot = repository.getCachedSnapshotFromRoom()
                if (roomSnapshot != null && _allInnovaciones.value.isEmpty()) {
                    _mesActual.value = roomSnapshot.mesActual
                    _allInnovaciones.value = roomSnapshot.data
                    _cachedModelIds.value = repository.getCachedModelIds(roomSnapshot.data)
                }
            }
        }
        loadInnovaciones(forceRefresh = false)
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun selectMarca(marca: String?) {
        _selectedMarca.value = if (_selectedMarca.value == marca) null else marca
    }

    fun refresh() {
        loadInnovaciones(forceRefresh = true)
    }

    fun loadInnovaciones(forceRefresh: Boolean = false) {
        if (listLoadJob?.isActive == true && !forceRefresh) return
        listLoadJob?.cancel()
        listLoadJob = viewModelScope.launch {
            if (_allInnovaciones.value.isEmpty()) {
                val roomSnapshot = repository.getCachedSnapshotFromRoom()
                if (roomSnapshot != null) {
                    _mesActual.value = roomSnapshot.mesActual
                    _allInnovaciones.value = roomSnapshot.data
                    _cachedModelIds.value = repository.getCachedModelIds(roomSnapshot.data)
                }
            }

            val hasExisting = _allInnovaciones.value.isNotEmpty()
            if (hasExisting) {
                _isRefreshing.value = true
            } else {
                _isLoading.value = true
            }
            _errorMessage.value = null

            val result = repository.fetchInnovaciones()
            result.onSuccess { response ->
                _mesActual.value = response.mesActual
                _allInnovaciones.value = response.data
                _cachedModelIds.value = repository.getCachedModelIds(response.data)
            }.onFailure { err ->
                if (_allInnovaciones.value.isEmpty()) {
                    _errorMessage.value = err.message ?: "Sin conexión a internet para cargar Innovaciones"
                } else {
                    _statusToast.value = "Mostrando innovaciones guardadas (sin conexión)"
                }
            }

            _isLoading.value = false
            _isRefreshing.value = false
        }
    }

    /**
     * Abre el visor 3D al instante si el `.glb` ya existe en disco (0 bytes de red).
     * Si no está descargado:
     * - Con WiFi (`TRANSPORT_WIFI`): descarga bajo demanda mostrando barra de progreso.
     * - Sin WiFi (datos móviles / offline): NUNCA descarga el `.glb`, muestra la foto (si existe)
     *   con aviso claro y programa descarga automática cuando el dispositivo se conecte a WiFi.
     */
    fun onOpen3dModel(item: InnovacionDto) {
        if (!item.hasValid3dModel) {
            _statusToast.value = "Este producto no tiene modelo 3D disponible"
            return
        }

        // 1. Verificar caché permanente en disco (apertura instantánea 100% offline)
        val cachedFile = repository.getCachedModelFile(item)
        if (cachedFile != null) {
            _activeImageViewer.value = null
            _imageViewerWifiNotice.value = null
            _cachedModelIds.update { it + item.id }
            _active3dViewer.value = item to cachedFile
            return
        }

        // 2. Regla estricta: SOLO WiFi para descargar .glb
        if (!repository.isWifiConnected()) {
            val msg = InnovacionModelCacheManager.WIFI_REQUIRED_MESSAGE
            _statusToast.value = msg
            SyncScheduler.enqueueWifi3dPrefetch(appContext)
            if (item.hasImage) {
                _active3dViewer.value = null
                _imageViewerWifiNotice.value = msg
                _activeImageViewer.value = item
            }
            return
        }

        // 3. Evitar descargas duplicadas en paralelo para el mismo item
        if (downloadJobs[item.id]?.isActive == true) return

        val job = viewModelScope.launch {
            _downloadingModels.update { it + (item.id to 0.02f) }
            try {
                val result = repository.getOrDownloadModel(item) { progress ->
                    _downloadingModels.update { current ->
                        if (current.containsKey(item.id)) current + (item.id to progress) else current
                    }
                }
                result.onSuccess { file ->
                    _cachedModelIds.update { it + item.id }
                    _activeImageViewer.value = null
                    _imageViewerWifiNotice.value = null
                    _active3dViewer.value = item to file
                }.onFailure { err ->
                    val message = err.message ?: "No se pudo descargar el modelo 3D"
                    _statusToast.value = message
                    if (err is InnovacionModelCacheManager.WifiRequiredException && item.hasImage) {
                        _imageViewerWifiNotice.value = message
                        _activeImageViewer.value = item
                    }
                }
            } catch (_: CancellationException) {
                // Descarga cancelada manualmente por el usuario
            } finally {
                _downloadingModels.update { it - item.id }
                downloadJobs.remove(item.id)
            }
        }
        downloadJobs[item.id] = job
    }

    /**
     * Acción explícita "Descargar modelos 3D con WiFi".
     * - Si hay WiFi: descarga secuencialmente (1 por 1) los `.glb` faltantes en caché permanente.
     * - Si NO hay WiFi: encola `Wifi3dPrefetchWorker` con `NetworkType.UNMETERED` para descargar
     *   automáticamente en cuanto se conecte a WiFi.
     */
    fun downloadAll3dOnWifi() {
        val pendingItems = _allInnovaciones.value.filter {
            it.hasValid3dModel && repository.getCachedModelFile(it) == null
        }
        if (pendingItems.isEmpty()) {
            _statusToast.value = "Todos los modelos 3D ya están disponibles offline"
            return
        }

        if (!repository.isWifiConnected()) {
            SyncScheduler.enqueueWifi3dPrefetch(appContext)
            _statusToast.value = InnovacionModelCacheManager.WIFI_REQUIRED_MESSAGE
            return
        }

        if (batchPrefetchJob?.isActive == true) return

        batchPrefetchJob = viewModelScope.launch {
            _isBatchPrefetching.value = true
            var downloadedCount = 0
            try {
                for ((index, item) in pendingItems.withIndex()) {
                    if (!repository.isWifiConnected()) {
                        SyncScheduler.enqueueWifi3dPrefetch(appContext)
                        _statusToast.value = "Se perdió WiFi. Descarga pausada para proteger tus datos móviles."
                        break
                    }
                    _batchPrefetchStatus.value = "Descargando 3D ${index + 1}/${pendingItems.size} con WiFi..."
                    _downloadingModels.update { it + (item.id to 0.02f) }
                    val res = repository.getOrDownloadModel(item) { progress ->
                        _downloadingModels.update { current ->
                            if (current.containsKey(item.id)) current + (item.id to progress) else current
                        }
                    }
                    _downloadingModels.update { it - item.id }
                    res.onSuccess {
                        downloadedCount++
                        _cachedModelIds.update { it + item.id }
                    }
                }
                if (downloadedCount > 0) {
                    _statusToast.value = "$downloadedCount modelo(s) 3D guardados para uso offline"
                }
            } finally {
                _isBatchPrefetching.value = false
                _batchPrefetchStatus.value = null
            }
        }
    }

    fun cancelModelDownload(itemId: Long) {
        downloadJobs.remove(itemId)?.cancel()
        _downloadingModels.update { it - itemId }
    }

    fun onOpenImageDetail(item: InnovacionDto) {
        _active3dViewer.value = null
        _imageViewerWifiNotice.value = null
        _activeImageViewer.value = item
    }

    fun close3dViewer() {
        _active3dViewer.value = null
    }

    fun closeImageViewer() {
        _activeImageViewer.value = null
        _imageViewerWifiNotice.value = null
    }

    fun clearToast() {
        _statusToast.value = null
    }
}
