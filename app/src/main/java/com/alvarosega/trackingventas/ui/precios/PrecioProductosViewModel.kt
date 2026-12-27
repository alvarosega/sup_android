package com.alvarosega.trackingventas.ui.precios

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.ProductoPrecioDao
import com.alvarosega.trackingventas.data.local.entity.ProductoPrecioEntity
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.ProductoPrecioItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.io.File
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class PrecioProductosViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: VisitaApiService,
    private val sessionPreferences: SessionPreferences,
    private val productoPrecioDao: ProductoPrecioDao
) : ViewModel() {

    companion object {
        private const val TAG = "PRECIO_PRODUCTOS"
        private const val LEGACY_CACHE_FILE = "productos_precios_cache.json"

        /**
         * Filtra el catálogo localmente en memoria por nombre, categoría y/o código de barras
         * sin consumir datos móviles en cada búsqueda.
         */
        internal fun filterCatalog(
            catalog: List<ProductoPrecioItem>,
            query: String,
            selectedCategoria: String? = null,
            soloConPrecio: Boolean = false
        ): List<ProductoPrecioItem> {
            val normalizedQuery = query.trim().lowercase(Locale.ROOT)
            val tokens = if (normalizedQuery.isEmpty()) {
                emptyList()
            } else {
                normalizedQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
            }

            return catalog.filter { item ->
                if (soloConPrecio && item.precioLista == null && item.precioMarcaje == null) {
                    return@filter false
                }

                if (!selectedCategoria.isNullOrBlank() &&
                    !item.categoria.equals(selectedCategoria, ignoreCase = true)
                ) {
                    return@filter false
                }

                if (tokens.isEmpty()) return@filter true

                val nameLower = item.producto.lowercase(Locale.ROOT)
                val catLower = item.categoria.lowercase(Locale.ROOT)
                val barcodeLower = item.codigoBarra?.lowercase(Locale.ROOT).orEmpty()

                tokens.all { token ->
                    nameLower.contains(token) ||
                        catLower.contains(token) ||
                        barcodeLower.contains(token)
                }
            }
        }
    }

    private var loadJob: Job? = null

    private val _catalog = MutableStateFlow<List<ProductoPrecioItem>>(
        sessionPreferences.getProductosPreciosCache().orEmpty()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoria = MutableStateFlow<String?>(null)
    val selectedCategoria: StateFlow<String?> = _selectedCategoria.asStateFlow()

    private val _soloConPrecio = MutableStateFlow(false)
    val soloConPrecio: StateFlow<Boolean> = _soloConPrecio.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val totalCatalogo: StateFlow<Int> = _catalog
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = _catalog.value.size
        )

    val categorias: StateFlow<List<String>> = _catalog
        .map { list ->
            list.mapNotNull { it.categoria.trim().takeIf { c -> c.isNotEmpty() } }
                .distinct()
                .sorted()
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val productos: StateFlow<List<ProductoPrecioItem>> = combine(
        _catalog,
        _searchQuery,
        _selectedCategoria,
        _soloConPrecio
    ) { catalog, query, categoria, soloPrecio ->
        filterCatalog(
            catalog = catalog,
            query = query,
            selectedCategoria = categoria,
            soloConPrecio = soloPrecio
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = _catalog.value
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                File(context.filesDir, LEGACY_CACHE_FILE).takeIf { it.exists() }?.delete()
                File(context.filesDir, "$LEGACY_CACHE_FILE.tmp").takeIf { it.exists() }?.delete()
            } catch (_: Exception) {
            }
        }
        loadCatalogo(forceRefresh = false)
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun selectCategoria(categoria: String?) {
        _selectedCategoria.value = if (_selectedCategoria.value == categoria) null else categoria
    }

    fun toggleSoloConPrecio() {
        _soloConPrecio.value = !_soloConPrecio.value
    }

    fun refresh() {
        loadCatalogo(forceRefresh = true)
    }

    /**
     * Offline-first: carga primero desde memoria / Room (`producto_precio_local`) con 0 bytes de red.
     * Solo consulta `GET /api/productos/precios?solo_con_precio=1` (ETag / 304) si no hay caché
     * o si el vendedor presiona Actualizar.
     */
    fun loadCatalogo(forceRefresh: Boolean = false) {
        val cached = sessionPreferences.getProductosPreciosCache()
        if (!forceRefresh && cached != null && cached.isNotEmpty()) {
            _catalog.value = cached
            _errorMessage.value = null
            return
        }

        if (loadJob?.isActive == true && !forceRefresh) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.IO) {
            // 1. Lectura instantánea desde Room para operación 100% offline
            if (_catalog.value.isEmpty()) {
                val roomItems = productoPrecioDao.getAll().map {
                    ProductoPrecioItem(
                        producto = it.producto,
                        categoria = it.categoria,
                        codigoBarra = it.codigoBarra,
                        precioLista = it.precioLista,
                        precioMarcaje = it.precioMarcaje
                    )
                }
                if (roomItems.isNotEmpty()) {
                    sessionPreferences.saveProductosPrecios(roomItems)
                    _catalog.value = roomItems
                    if (!forceRefresh) {
                        _errorMessage.value = null
                        return@launch
                    }
                }
            }

            val hasExistingData = _catalog.value.isNotEmpty()
            if (hasExistingData) {
                _isRefreshing.value = true
            } else {
                _isLoading.value = true
            }
            _errorMessage.value = null

            try {
                val response = apiService.getProductosPrecios(soloConPrecio = 1)
                Log.d(TAG, "getProductosPrecios HTTP ${response.code()} (raw=${response.raw().networkResponse?.code})")
                if (response.isSuccessful && response.body() != null) {
                    val list = response.body()!!.productos
                    productoPrecioDao.replaceAll(
                        list.map {
                            ProductoPrecioEntity(
                                producto = it.producto,
                                categoria = it.categoria,
                                codigoBarra = it.codigoBarra,
                                precioLista = it.precioLista,
                                precioMarcaje = it.precioMarcaje
                            )
                        }
                    )
                    sessionPreferences.saveProductosPrecios(list)
                    _catalog.value = list
                } else {
                    val err = response.errorBody()?.string()
                    Log.w(TAG, "Error HTTP ${response.code()} cargando catálogo de precios: $err")
                    if (_catalog.value.isEmpty()) {
                        _errorMessage.value = "No se pudo actualizar los precios (HTTP ${response.code()})"
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error de red cargando catálogo de precios", e)
                if (_catalog.value.isEmpty()) {
                    _errorMessage.value = "Sin conexión a internet para actualizar precios"
                }
            } finally {
                _isLoading.value = false
                _isRefreshing.value = false
            }
        }
    }
}
