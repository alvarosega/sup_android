package com.alvarosega.trackingventas.sugerido.data.remote

import com.alvarosega.trackingventas.sugerido.data.remote.dto.SugeridoResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Servicio Retrofit dedicado al módulo independiente Pedido Sugerido (SugeridoController).
 */
interface SugeridoApiService {

    @Headers("Accept: application/json")
    @GET("api/sugerido/clientes/{clienteId}")
    suspend fun getSugeridoCliente(
        @Path("clienteId") clienteId: Long,
        @Query("ruta") ruta: String? = null,
        @Query("fecha_corte") fechaCorte: String? = null,
        @Query("kpi") kpi: String? = null
    ): Response<SugeridoResponseDto>
}
