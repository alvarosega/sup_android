package com.alvarosega.trackingventas.data.remote

import android.content.Context
import android.util.Log
import androidx.work.WorkManager
import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.data.local.SessionManager
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.Response
import org.json.JSONObject
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessionManager: SessionManager,
    private val sessionPreferences: SessionPreferences,
    private val moduleConfigManager: ModuleConfigManager,
    private val mapDailyCacheManager: MapDailyCacheManager,
    private val httpCache: Cache
) : Interceptor {

    companion object {
        private const val TAG = "AUTH_INTERCEPTOR"
        private const val DEFAULT_EXPIRED_MESSAGE =
            "Tu sesión ha expirado o tu cuenta fue desactivada. Inicia sesión nuevamente."
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val path = originalRequest.url.encodedPath
        val isLoginRequest = path.endsWith("/api/login")
        val isLogoutRequest = path.endsWith("/api/logout")

        val requestBuilder = originalRequest.newBuilder()

        // Garantizar Accept: application/json sin tocar Cache-Control ni Accept-Encoding (gzip/ETag)
        if (originalRequest.header("Accept").isNullOrBlank()) {
            requestBuilder.header("Accept", "application/json")
        }

        // Adjuntar Bearer token en todas las peticiones autenticadas (fuera de /api/login)
        if (!isLoginRequest) {
            val token = sessionManager.getToken()
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
        }

        val response = chain.proceed(requestBuilder.build())

        // Manejo global de HTTP 401 (usuario inactivo / token revocado) fuera de /api/login y /api/logout
        if (response.code == 401 && !isLoginRequest && !isLogoutRequest) {
            val backendMessage = extractBackendMessage(response) ?: DEFAULT_EXPIRED_MESSAGE
            if (sessionManager.tryBeginUnauthorizedHandling()) {
                Log.w(TAG, "HTTP 401 recibido en $path -> cerrando sesión globalmente: $backendMessage")
                forceLocalLogout(backendMessage)
            }
        }

        return response
    }

    private fun extractBackendMessage(response: Response): String? {
        return try {
            val raw = response.peekBody(8192L).string()
            if (raw.isBlank()) return null
            val json = JSONObject(raw)
            json.optString("message").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun forceLocalLogout(reason: String) {
        try {
            WorkManager.getInstance(context).cancelAllWork()
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelando WorkManager tras 401", e)
        }

        try {
            LocationAntiSpoofingHelper.resetHistory()
        } catch (_: Exception) {
        }

        try {
            httpCache.evictAll()
        } catch (_: Exception) {
        }

        mapDailyCacheManager.clearAll()
        moduleConfigManager.clearModules()
        sessionManager.clearSession()
        sessionPreferences.clearSession()
        sessionManager.notifySessionExpired(reason)
    }
}
