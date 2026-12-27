package com.alvarosega.trackingventas.innovaciones.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.innovaciones.data.repository.InnovacionesRepository
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import dagger.hilt.android.lifecycle.HiltViewModel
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
    private val repository: InnovacionesRepository
) : ViewModel() {

    private var listLoadJob: Job? = null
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

    private val _active3dViewer = MutableStateFlow<Pair<InnovacionDto, File>?>(null)
    val active3dViewer: StateFlow<Pair<InnovacionDto, File>?> = _active3dViewer.asStateFlow()

    private val _activeImageViewer = MutableStateFlow<InnovacionDto?>(null)
    val activeImageViewer: StateFlow<InnovacionDto?> = _activeImageViewer.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    val totalCount: StateFlow<Int> = _allInnovaciones
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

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
     * Abre el visor 3D al instante si el `.glb` ya existe en disco (0 bytes de red),
     * o descarga bajo demanda mostrando barra de progreso en la tarjeta.
     */
    fun onOpen3dModel(item: InnovacionDto) {
        if (!item.hasValid3dModel) {
            _statusToast.value = "Este producto no tiene modelo 3D disponible"
            return
        }

        // 1. Verificar caché permanente en disco (apertura instantánea offline)
        val cachedFile = repository.getCachedModelFile(item)
        if (cachedFile != null) {
            _activeImageViewer.value = null
            _cachedModelIds.update { it + item.id }
            _active3dViewer.value = item to cachedFile
            return
        }

        // 2. Evitar descargas duplicadas en paralelo para el mismo item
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
                    _active3dViewer.value = item to file
                }.onFailure { err ->
                    _statusToast.value = err.message ?: "No se pudo descargar el modelo 3D"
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

    fun cancelModelDownload(itemId: Long) {
        downloadJobs.remove(itemId)?.cancel()
        _downloadingModels.update { it - itemId }
    }

    fun onOpenImageDetail(item: InnovacionDto) {
        _active3dViewer.value = null
        _activeImageViewer.value = item
    }

    fun close3dViewer() {
        _active3dViewer.value = null
    }

    fun closeImageViewer() {
        _activeImageViewer.value = null
    }

    fun clearToast() {
        _statusToast.value = null
    }
}
