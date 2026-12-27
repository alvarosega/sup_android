package com.alvarosega.trackingventas.innovaciones.data.remote

import com.alvarosega.trackingventas.innovaciones.data.remote.dto.InnovacionesResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query

/**
 * Servicio Retrofit dedicado al módulo independiente Innovaciones.
 * Protegido con ETag / 304 Not Modified mediante OkHttp Cache.
 */
interface InnovacionesApiService {

    @Headers("Accept: application/json")
    @GET("api/innovaciones")
    suspend fun getInnovaciones(
        @Query("mes") mes: String? = null
    ): Response<InnovacionesResponseDto>
}
