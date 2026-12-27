package com.alvarosega.trackingventas.data.remote

import com.alvarosega.trackingventas.data.remote.dto.LoginRequestDto
import com.alvarosega.trackingventas.data.remote.dto.LoginResponseDto
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

/**
 * Estado automático del horario laboral devuelto por GET /api/workday/status.
 */
data class WorkdayStatusResponseDto(
    @SerializedName("server_time") val serverTime: String? = null,
    @SerializedName("route") val route: String? = null,
    @SerializedName("is_working_day") val isWorkingDay: Boolean? = null,
    @SerializedName("start_time") val startTime: String? = null,
    @SerializedName("end_time") val endTime: String? = null,
    @SerializedName("limit_time") val limitTime: String? = null,
    @SerializedName("within_schedule") val withinSchedule: Boolean? = null,
    @SerializedName("is_active") val isActive: Boolean = false,
    @SerializedName("status") val status: String? = null,
    @SerializedName("action") val action: String? = null,
    @SerializedName("work_date") val workDate: String? = null
) {
    /**
     * Determina si la operación debe estar habilitada automáticamente según horario
     * usando únicamente is_active / within_schedule (y is_working_day).
     * Ignora action (KEEP_TRACKING / STOP_TRACKING) ya que el módulo de tracking fue retirado.
     */
    fun isOperationallyActive(): Boolean {
        return isActive &&
            (withinSchedule != false) &&
            (isWorkingDay != false)
    }

    /**
     * Devuelve el rango horario formateado como "HH:mm - HH:mm" si existen start_time y end_time,
     * o recurre a limit_time si alguno no viene presente.
     */
    fun formattedScheduleRange(): String? {
        val start = normalizeHHmm(startTime)
        val end = normalizeHHmm(endTime)
        return when {
            start != null && end != null -> "$start - $end"
            !limitTime.isNullOrBlank() -> limitTime.trim()
            else -> null
        }
    }

    companion object {
        private val TIME_HHMM_REGEX = Regex("""(\d{1,2}):(\d{2})""")

        fun normalizeHHmm(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val match = TIME_HHMM_REGEX.find(raw.trim()) ?: return null
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: return null
            if (hour !in 0..23 || minute !in 0..59) return null
            return String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
        }
    }
}

interface AuthApiService {

    @Headers(
        "Accept: application/json",
        "Content-Type: application/json"
    )
    @POST("api/login")
    suspend fun login(@Body request: LoginRequestDto): Response<LoginResponseDto>

    @Headers("Accept: application/json")
    @POST("api/logout")
    suspend fun logout(): Response<okhttp3.ResponseBody>

    @Headers("Accept: application/json")
    @GET("api/app/modulos")
    suspend fun getAppModules(): Response<com.alvarosega.trackingventas.data.remote.dto.ModulesResponseDto>

    @Headers("Accept: application/json")
    @GET("api/workday/status")
    suspend fun getWorkdayStatus(): Response<WorkdayStatusResponseDto>
}