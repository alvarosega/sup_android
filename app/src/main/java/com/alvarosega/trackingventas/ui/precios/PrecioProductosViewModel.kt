package com.alvarosega.trackingventas.ui.precios

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import javax.inject.Inject

@HiltViewModel
class PrecioProductosViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: VisitaApiService
) : ViewModel() {

    companion object {
        private const val TAG = "PRECIO_PRODUCTOS"
        private const val LEGACY_CACHE_FILE = "productos_precios_cache.json"
        const val MIN_QUERY_LENGTH = 2
        private const val SEARCH_LIMIT = 30
    }

    private var searchJob: Job? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _lastQueriedText = MutableStateFlow("")
    val lastQueriedText: StateFlow<String> = _lastQueriedText.asStateFlow()

    private val _soloConPrecio = MutableStateFlow(false)
    val soloConPrecio: StateFlow<Boolean> = _soloConPrecio.asStateFlow()

    private val _productos = MutableStateFlow<List<ProductoPrecioItem>>(emptyList())
    val productos: StateFlow<List<ProductoPrecioItem>> = _productos.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasSearched = MutableStateFlow(false)
    val hasSearched: StateFlow<Boolean> = _hasSearched.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        // Garantizar que no quede ningún archivo de catálogo almacenado en disco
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
            _lastQueriedText.value = ""
            _hasSearched.value = false
            _isLoading.value = false
            _errorMessage.value = null
        }
    }

    fun toggleSoloConPrecio() {
        _soloConPrecio.value = !_soloConPrecio.value
    }

    fun consultar() {
        val queryText = _searchQuery.value.trim()
        if (queryText.length < MIN_QUERY_LENGTH) {
            _errorMessage.value = "Escribe al menos $MIN_QUERY_LENGTH caracteres para consultar"
            return
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            _errorMessage.value = null
            _lastQueriedText.value = queryText
            try {
                val response = apiService.getProductosPrecios(
                    query = queryText,
                    categoria = null,
                    soloConPrecio = _soloConPrecio.value,
                    limit = SEARCH_LIMIT
                )
                Log.d(TAG, "getProductosPrecios(q=$queryText) HTTP ${response.code()}")
                if (response.isSuccessful && response.body() != null) {
                    _productos.value = response.body()!!.productos
                    _hasSearched.value = true
                } else {
                    val err = response.errorBody()?.string()
                    Log.w(TAG, "Error HTTP ${response.code()} buscando precios: $err")
                    _productos.value = emptyList()
                    _hasSearched.value = true
                    _errorMessage.value = "No se pudo consultar el precio (HTTP ${response.code()})"
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error de red buscando precios para '$queryText'", e)
                _productos.value = emptyList()
                _hasSearched.value = true
                _errorMessage.value = "Sin conexión a internet para consultar precios"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
