package com.alvarosega.trackingventas.data.local

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("tracking_session_prefs", Context.MODE_PRIVATE)

    private val unauthorizedHandled = AtomicBoolean(false)

    private val _unauthorizedEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val unauthorizedEvents: SharedFlow<String> = _unauthorizedEvents.asSharedFlow()

    private val _sessionExpiredMessage = MutableStateFlow<String?>(null)
    val sessionExpiredMessage: StateFlow<String?> = _sessionExpiredMessage.asStateFlow()

    companion object {
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_RUTA = "user_ruta"
        private const val KEY_ROLE = "user_role"
    }

    fun saveSession(
        token: String,
        userId: Long,
        username: String,
        ruta: String?,
        role: String?
    ) {
        val cleanRuta = ruta?.trim().orEmpty()
        val finalRole = role?.ifBlank { "vendedor" } ?: "vendedor"

        unauthorizedHandled.set(false)
        _sessionExpiredMessage.value = null

        prefs.edit()
            .putString(KEY_TOKEN, token)
            .putLong(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username.trim())
            .putString(KEY_RUTA, cleanRuta)
            .putString(KEY_ROLE, finalRole)
            .commit()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)
    fun getRole(): String = prefs.getString(KEY_ROLE, "vendedor") ?: "vendedor"
    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, -1L)
    fun getUsername(): String = prefs.getString(KEY_USERNAME, "") ?: ""
    fun getRuta(): String = prefs.getString(KEY_RUTA, "") ?: ""

    /**
     * Garantiza que múltiples respuestas HTTP 401 simultáneas solo disparen una limpieza
     * y redirección a Login. Devuelve true únicamente en la primera llamada tras una sesión activa.
     */
    fun tryBeginUnauthorizedHandling(): Boolean {
        if (getToken().isNullOrBlank()) return false
        return unauthorizedHandled.compareAndSet(false, true)
    }

    fun notifySessionExpired(reason: String) {
        _sessionExpiredMessage.value = reason
        _unauthorizedEvents.tryEmit(reason)
    }

    fun consumeSessionExpiredMessage(): String? {
        val msg = _sessionExpiredMessage.value
        _sessionExpiredMessage.value = null
        return msg
    }

    fun clearSession() {
        prefs.edit().clear().commit()
    }
}
