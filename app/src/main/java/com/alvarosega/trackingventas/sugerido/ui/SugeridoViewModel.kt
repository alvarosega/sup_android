package com.alvarosega.trackingventas.sugerido.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarosega.trackingventas.data.local.dao.PlanRuteoDao
import com.alvarosega.trackingventas.sugerido.data.remote.dto.SugeridoResponseDto
import com.alvarosega.trackingventas.sugerido.data.repository.SugeridoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SugeridoViewModel @Inject constructor(
    private val sugeridoRepository: SugeridoRepository,
    private val planRuteoDao: PlanRuteoDao
) : ViewModel() {

    companion object {
        private const val TAG = "SUGERIDO_VM"
    }

    private val _sugeridoState = MutableStateFlow<SugeridoResponseDto?>(null)
    val sugeridoState: StateFlow<SugeridoResponseDto?> = _sugeridoState.asStateFlow()

    private val _isLoadingSugerido = MutableStateFlow(false)
    val isLoadingSugerido: StateFlow<Boolean> = _isLoadingSugerido.asStateFlow()

    @Volatile
    private var latestClientId: Long = 0L

    fun fetchSugeridoCliente(
        clienteId: Long,
        ruta: String? = null,
        fechaCorte: String? = null,
        kpi: String? = null,
        onLoaded: ((SugeridoResponseDto) -> Unit)? = null,
        onError: (() -> Unit)? = null
    ) {
        if (clienteId <= 0L) {
            clear()
            return
        }
        latestClientId = clienteId
        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingSugerido.value = true
            try {
                val result = sugeridoRepository.getSugeridoCliente(
                    clienteId = clienteId,
                    ruta = ruta,
                    fechaCorte = fechaCorte,
                    kpi = kpi
                )
                if (latestClientId != clienteId) return@launch

                result.onSuccess { body ->
                    _sugeridoState.value = body
                    planRuteoDao.updateClienteAvance(
                        clientId = clienteId,
                        objetivoAlDia = body.objetivoAlDia,
                        ventaAcumulada = body.ventaAcumulada
                    )
                    Log.d(
                        TAG,
                        "Sugerido cargado para cliente #$clienteId: SKUs=${body.sugeridos.size}, Obj=${body.objetivoAlDia}, Acum=${body.ventaAcumulada}"
                    )
                    onLoaded?.invoke(body)
                }.onFailure {
                    _sugeridoState.value = null
                    onError?.invoke()
                }
            } finally {
                if (latestClientId == clienteId) {
                    _isLoadingSugerido.value = false
                }
            }
        }
    }

    fun clear() {
        latestClientId = 0L
        _sugeridoState.value = null
        _isLoadingSugerido.value = false
    }
}
