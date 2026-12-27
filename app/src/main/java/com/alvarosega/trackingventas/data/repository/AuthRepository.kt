package com.alvarosega.trackingventas.data.repository

import android.content.Context
import android.util.Log
import androidx.work.WorkManager
import com.alvarosega.trackingventas.data.local.MapDailyCacheManager
import com.alvarosega.trackingventas.data.local.ModuleConfigManager
import com.alvarosega.trackingventas.data.local.SessionManager
import com.alvarosega.trackingventas.data.local.pref.SessionPreferences
import com.alvarosega.trackingventas.data.remote.AuthApiService
import com.alvarosega.trackingventas.data.remote.dto.LoginRequestDto
import com.alvarosega.trackingventas.util.LocationAntiSpoofingHelper
import com.alvarosega.trackingventas.worker.SyncScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Cache
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val apiService: AuthApiService,
    private val sessionManager: SessionManager,
    private val sessionPreferences: SessionPreferences,
    private val moduleConfigManager: ModuleConfigManager,
    private val mapDailyCacheManager: MapDailyCacheManager,
    private val httpCache: Cache,
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "AUTH_REPO"
        private const val LOGOUT_NETWORK_TIMEOUT_MS = 5_000L
    }

    suspend fun login(usernameInput: String, passwordInput: String): Result<String> {
        val cleanUsername = usernameInput.trim()

        return try {
            val response = apiService.login(LoginRequestDto(cleanUsername, passwordInput))

            if (response.isSuccessful && response.body() != null) {
                val authData = response.body()!!.data
                val user = authData.user

                if (user.isActive == false) {
                    return Result.failure(
                        Exception("Tu cuenta se encuentra inactiva. Contacta al administrador.")
                    )
                }

                val previousUsername = sessionPreferences.getUserNameDirect()
                if (previousUsername.isNotBlank() && !previousUsername.equals(user.username, ignoreCase = true)) {
                    try {
                        httpCache.evictAll()
                    } catch (_: Exception) {
                    }
                }

                val userRuta = user.ruta?.trim().orEmpty()
                val userRole = user.role?.name?.ifBlank { "vendedor" } ?: "vendedor"

                sessionManager.saveSession(
                    token = authData.token,
                    userId = user.id,
                    username = user.username,
                    ruta = userRuta,
                    role = userRole
                )

                // Guarda usuario y ruta por separado (sin asumir username == ruta)
                sessionPreferences.saveSessionUser(username = user.username, route = userRuta)

                // Sincronizar permisos y módulos asignados
                syncAppModules()

                // Reanudar automáticamente la cola sync_outbox pendiente (ej. tras un 401 previo)
                SyncScheduler.enqueueOutboxSync(context)

                Log.d(TAG, "Login exitoso. User: ${user.username}, Ruta: '$userRuta', Role: $userRole")
                Result.success(userRole)
            } else {
                val errorRaw = response.errorBody()?.string() ?: ""
                val cleanError = parseApiError(errorRaw, response.code())
                Log.e(TAG, "Login fallido HTTP ${response.code()}: $cleanError")
                Result.failure(Exception(cleanError))
            }
        } catch (e: SocketTimeoutException) {
            Log.e(TAG, "Timeout en login", e)
            Result.failure(Exception("Tiempo de espera agotado. Verifica tu conexión e intenta nuevamente."))
        } catch (e: UnknownHostException) {
            Log.e(TAG, "Sin conexión en login", e)
            Result.failure(Exception("Sin conexión a internet. Verifica tus datos móviles o Wi-Fi."))
        } catch (e: ConnectException) {
            Log.e(TAG, "No se pudo conectar al servidor en login", e)
            Result.failure(Exception("No se pudo conectar con el servidor. Intenta nuevamente en unos segundos."))
        } catch (e: IOException) {
            Log.e(TAG, "Error de red en login", e)
            Result.failure(Exception("Error de conexión de red. Verifica tu señal e intenta nuevamente."))
        } catch (e: Exception) {
            Log.e(TAG, "Excepción inesperada en login", e)
            Result.failure(Exception("No se pudo iniciar sesión. Intenta nuevamente."))
        }
    }

    suspend fun syncAppModules(): Boolean {
        return try {
            val response = apiService.getAppModules()
            if (response.isSuccessful && response.body()?.success == true) {
                val modules = response.body()!!.data
                moduleConfigManager.updateModules(modules)
                Log.d(TAG, "Módulos de la aplicación sincronizados correctamente: ${modules.size}")
                true
            } else {
                Log.e(TAG, "Error HTTP ${response.code()} al sincronizar módulos de app")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallo de red al consultar módulos de la aplicación", e)
            false
        }
    }

    suspend fun logout() {
        try {
            // Best-effort con timeout corto para no bloquear el cierre si no hay buena red
            withTimeoutOrNull(LOGOUT_NETWORK_TIMEOUT_MS) {
                val resp = apiService.logout()
                Log.d(TAG, "POST /api/logout HTTP ${resp.code()}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo notificar el logout al servidor (posible falta de red o 401)", e)
        } finally {
            // Cancela siempre tareas en segundo plano de WorkManager
            try {
                WorkManager.getInstance(context).cancelAllWork()
            } catch (e: Exception) {
                Log.w(TAG, "Error cancelando workers en logout", e)
            }

            try {
                LocationAntiSpoofingHelper.resetHistory()
            } catch (_: Exception) {
            }

            try {
                httpCache.evictAll()
            } catch (_: Exception) {
            }

            // Limpia siempre token, módulos, caché diario y sesión local
            mapDailyCacheManager.clearAll()
            moduleConfigManager.clearModules()
            sessionManager.clearSession()
            sessionPreferences.clearSession()
        }
    }

    private fun parseApiError(rawJson: String, statusCode: Int): String {
        // 429: Límite de 10 intentos por minuto (throttle:10,1)
        if (statusCode == 429) {
            return "Demasiados intentos de inicio de sesión. Espera 1 minuto antes de volver a intentarlo."
        }

        if (rawJson.isBlank()) {
            return when (statusCode) {
                401 -> "Credenciales incorrectas o cuenta inactiva."
                422 -> "Credenciales incorrectas o usuario inactivo."
                else -> "Error en el servidor ($statusCode). Intenta nuevamente."
            }
        }

        return try {
            val json = JSONObject(rawJson)

            // 1. Para 422 (y validación general), priorizar errors.username[0]
            if (json.has("errors")) {
                val errorsObj = json.optJSONObject("errors")
                if (errorsObj != null) {
                    val usernameErrors = errorsObj.optJSONArray("username")
                    if (usernameErrors != null && usernameErrors.length() > 0) {
                        val firstMsg = usernameErrors.optString(0)
                        if (firstMsg.isNotBlank()) return firstMsg
                    }
                    val keys = errorsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val arr = errorsObj.optJSONArray(key)
                        if (arr != null && arr.length() > 0) {
                            val msg = arr.optString(0)
                            if (msg.isNotBlank()) return msg
                        }
                    }
                }
            }

            // 2. Fallback al campo 'message'
            val msg = json.optString("message")
            if (msg.isNotBlank()) return msg

            "Credenciales incorrectas o usuario inactivo."
        } catch (_: Exception) {
            "Error de autenticación ($statusCode)."
        }
    }

    fun getUserRole(): String = sessionManager.getRole()
    fun isUserLoggedIn(): Boolean = !sessionManager.getToken().isNullOrBlank()
}
