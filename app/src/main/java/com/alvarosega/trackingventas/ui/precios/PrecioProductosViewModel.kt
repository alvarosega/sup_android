package com.alvarosega.trackingventas.ui.precios

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.ProductoPrecioDao
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.VisitaApiService
import com.alvarosega.trackingventas.data.remote.dto.ProductoPrecioItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
        const val MIN_QUERY_LENGTH = 1

        /**
         * Normaliza el término de búsqueda y devuelve null si está vacío.
         */
        internal fun normalizeSearchQuery(rawQuery: String): String? {
            val trimmed = rawQuery.trim()
            return trimmed.takeIf { it.length >= MIN_QUERY_LENGTH }
        }

        /**
         * Filtra una lista de precios localmente por nombre, categoría y/o código de barras
         * (usado como respaldo offline si falla la consulta al endpoint).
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

    private var searchJob: Job? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _lastSearchedQuery = MutableStateFlow<String?>(null)
    val lastSearchedQuery: StateFlow<String?> = _lastSearchedQuery.asStateFlow()

    private val _soloConPrecio = MutableStateFlow(false)
    val soloConPrecio: StateFlow<Boolean> = _soloConPrecio.asStateFlow()

    private val _productos = MutableStateFlow<List<ProductoPrecioItem>>(emptyList())
    val productos: StateFlow<List<ProductoPrecioItem>> = _productos.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isOfflineFallback = MutableStateFlow(false)
    val isOfflineFallback: StateFlow<Boolean> = _isOfflineFallback.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                File(context.filesDir, LEGACY_CACHE_FILE).takeIf { it.exists() }?.delete()
                File(context.filesDir, "$LEGACY_CACHE_FILE.tmp").takeIf { it.exists() }?.delete()
            } catch (_: Exception) {
            }
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
        if (newQuery.isBlank()) {
            searchJob?.cancel()
            _productos.value = emptyList()
            _lastSearchedQuery.value = null
            _errorMessage.value = null
            _isOfflineFallback.value = false
            _isLoading.value = false
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _searchQuery.value = ""
        _productos.value = emptyList()
        _lastSearchedQuery.value = null
        _errorMessage.value = null
        _isOfflineFallback.value = false
        _isLoading.value = false
    }

    fun toggleSoloConPrecio() {
        _soloConPrecio.value = !_soloConPrecio.value
        if (_lastSearchedQuery.value != null) {
            buscar()
        }
    }

    /**
     * Consulta `GET /api/productos/precios?q=<busqueda>` únicamente bajo demanda
     * según el término ingresado por el vendedor (nunca muestra todo el catálogo).
     */
    fun buscar() {
        val query = normalizeSearchQuery(_searchQuery.value)
        if (query == null) {
            _productos.value = emptyList()
            _lastSearchedQuery.value = null
            _errorMessage.value = "Ingresa un nombre o código para buscar"
            return
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            _errorMessage.value = null
            _isOfflineFallback.value = false
            _lastSearchedQuery.value = query

            val soloPrecioParam = if (_soloConPrecio.value) 1 else null

            try {
                val response = apiService.getProductosPrecios(
                    query = query,
                    soloConPrecio = soloPrecioParam
                )
                Log.d(TAG, "getProductosPrecios(q=$query) HTTP ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    _productos.value = response.body()!!.productos
                } else {
                    val err = response.errorBody()?.string()
                    Log.w(TAG, "Error HTTP ${response.code()} buscando precios: $err")
                    if (!tryOfflineFallback(query)) {
                        _productos.value = emptyList()
                        _errorMessage.value = "No se pudo consultar precios (HTTP ${response.code()})"
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error de red buscando precios para '$query'", e)
                if (!tryOfflineFallback(query)) {
                    _productos.value = emptyList()
                    _errorMessage.value = "Sin conexión a internet para buscar precios"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun tryOfflineFallback(query: String): Boolean {
        val cached = sessionPreferences.getProductosPreciosCache().orEmpty().ifEmpty {
            productoPrecioDao.getAll().map {
                ProductoPrecioItem(
                    producto = it.producto,
                    categoria = it.categoria,
                    codigoBarra = it.codigoBarra,
                    precioLista = it.precioLista,
                    precioMarcaje = it.precioMarcaje
                )
            }
        }
        if (cached.isEmpty()) return false
        val matches = filterCatalog(
            catalog = cached,
            query = query,
            soloConPrecio = _soloConPrecio.value
        )
        _productos.value = matches
        _isOfflineFallback.value = true
        return true
    }
}
