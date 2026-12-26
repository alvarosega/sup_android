package com.alvarosega.trackingventas.sugerido.data.repository

import android.util.Log
import com.alvarosega.trackingventas.sugerido.data.remote.SugeridoApiService
import com.alvarosega.trackingventas.sugerido.data.remote.dto.SugeridoResponseDto
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SugeridoRepository @Inject constructor(
    private val sugeridoApiService: SugeridoApiService
) {
    companion object {
        private const val TAG = "SUGERIDO_REPO"
    }

    suspend fun getSugeridoCliente(
        clienteId: Long,
        ruta: String? = null,
        fechaCorte: String? = null,
        kpi: String? = null
    ): Result<SugeridoResponseDto> {
        return try {
            val response = sugeridoApiService.getSugeridoCliente(
                clienteId = clienteId,
                ruta = ruta,
                fechaCorte = fechaCorte,
                kpi = kpi
            )
            Log.d(TAG, "GET api/sugerido/clientes/$clienteId HTTP ${response.code()}")
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val err = response.errorBody()?.string()
                Log.w(TAG, "Error HTTP ${response.code()} en sugerido de cliente #$clienteId: $err")
                Result.failure(IllegalStateException("HTTP ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción consultando sugerido de cliente #$clienteId", e)
            Result.failure(e)
        }
    }
}
