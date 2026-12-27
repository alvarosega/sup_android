package com.alvarosega.trackingventas.innovaciones.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionDto
import com.alvarosega.trackingventas.innovaciones.data.repository.InnovacionesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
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
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class InnovacionesViewModel @Inject constructor(
    private val repository: InnovacionesRepository
) : ViewModel() {

    private var listLoadJob: Job? = null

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

    private val _activeGalleryItem = MutableStateFlow<InnovacionDto?>(null)
    val activeGalleryItem: StateFlow<InnovacionDto?> = _activeGalleryItem.asStateFlow()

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
                val productNorm = item.productoNorm?.lowercase(Locale.ROOT).orEmpty()
                val brand = item.marca?.lowercase(Locale.ROOT).orEmpty()
                val category = item.categoria?.lowercase(Locale.ROOT).orEmpty()
                val barcode = item.codigoBarra?.lowercase(Locale.ROOT).orEmpty()
                val desc = item.descripcion?.lowercase(Locale.ROOT).orEmpty()

                tokens.all { token ->
                    title.contains(token) ||
                        productNorm.contains(token) ||
                        brand.contains(token) ||
                        category.contains(token) ||
                        barcode.contains(token) ||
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
        } else {
            viewModelScope.launch {
                val roomSnapshot = repository.getCachedSnapshotFromRoom()
                if (roomSnapshot != null && _allInnovaciones.value.isEmpty()) {
                    _mesActual.value = roomSnapshot.mesActual
                    _allInnovaciones.value = roomSnapshot.data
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

    fun onOpenGallery(item: InnovacionDto) {
        _activeGalleryItem.value = item
    }

    fun closeGallery() {
        _activeGalleryItem.value = null
    }

    fun clearToast() {
        _statusToast.value = null
    }
}
