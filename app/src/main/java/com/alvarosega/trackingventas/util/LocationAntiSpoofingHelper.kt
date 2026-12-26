package com.alvarosega.trackingventas.util

import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Log

object LocationAntiSpoofingHelper {

    private const val TAG = "ANTI_SPOOFING"

    // Umbral conservador de teletransportación imposible por tierra (> 2 km a > 306 km/h en <= 60s)
    private const val TELEPORT_MIN_DISTANCE_METERS = 2_000f
    private const val TELEPORT_MAX_SPEED_MPS = 85.0 // ~306 km/h
    private const val TELEPORT_MAX_WINDOW_MS = 60_000L
    private const val MAX_FUTURE_SKEW_NS = 15_000_000_000L // 15 segundos

    @Volatile
    private var lastVerifiedLocation: Location? = null

    @Volatile
    private var lastVerifiedElapsedRealtimeMs: Long = 0L

    private val KNOWN_FAKE_GPS_PACKAGES = setOf(
        "com.lexa.fakegps",
        "com.lexa.fakegpsdonate",
        "com.theappninjas.fakegps",
        "com.theappninjas.gpsjoystick",
        "com.incorporateapps.fakegps.fre",
        "com.incorporateapps.fakegps",
        "com.incorporateapps.fakegps_route",
        "com.fakegps.mock",
        "com.location.fakegps",
        "com.ondrik.fakegps",
        "org.maptask.fakegps",
        "com.mobi.fake.gps",
        "com.lbe.parallel",
        "com.roaming.fakegps",
        "ru.gavrikov.mocklocations",
        "com.blogspot.newapphorizons.fakegps",
        "org.hola.gpslocation",
        "com.fly.gps",
        "com.gsmartstudio.fakegps",
        "com.evezzon.fakegps",
        "com.pe.fakegpsrun"
    )

    /**
     * Lee de forma segura el flag oficial del sistema Android indicando proveedor simulado.
     */
    fun isMockFlagSet(location: Location?): Boolean {
        if (location == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }
    }

    /**
     * Evalúa si una lectura de ubicación proviene de un proveedor simulado o aplicación de Fake GPS.
     * Retorna TRUE si la ubicación es FALSA / SIMULADA.
     */
    fun isMockLocation(location: Location?, context: Context): Boolean {
        return detectSpoofingReason(location, context) != null
    }

    /**
     * Retorna el motivo concreto si se detecta ubicación simulada / Fake GPS, o null si es legítima.
     */
    fun detectSpoofingReason(location: Location?, context: Context): String? {
        // 1. Detección de apps conocidas de Fake GPS instaladas (compatible con Android 11+ vía <queries>)
        val fakeApp = findInstalledFakeGpsPackage(context)
        if (fakeApp != null) {
            Log.w(TAG, "Aplicación de Fake GPS detectada en el sistema: $fakeApp")
            return "Aplicación de GPS falso detectada ($fakeApp)"
        }

        // 2. Verificación de ajustes del sistema (ALLOW_MOCK_LOCATION en versiones antiguas)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            try {
                @Suppress("DEPRECATION")
                val mockSetting = Settings.Secure.getString(context.contentResolver, Settings.Secure.ALLOW_MOCK_LOCATION)
                if (mockSetting != null && mockSetting != "0") {
                    Log.w(TAG, "Ajuste ALLOW_MOCK_LOCATION activo")
                    return "Ajuste de ubicación simulada activo"
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error leyendo ajuste de mock location", e)
            }
        }

        if (location == null) return null

        // 3. Verificación oficial de API Android (Android 12+ location.isMock y anteriores isFromMockProvider)
        if (isMockFlagSet(location)) {
            Log.w(TAG, "Ubicación detectada como MOCK vía API oficial Android")
            return "Proveedor de ubicación simulada activo"
        }

        // 4. Verificación de coordenadas vacías o corruptas (0,0) o fuera de rango válido
        if (location.latitude == 0.0 && location.longitude == 0.0) {
            Log.w(TAG, "Ubicación corrupta (0,0)")
            return "Coordenadas GPS inválidas (0,0)"
        }
        if (location.latitude !in -90.0..90.0 || location.longitude !in -180.0..180.0) {
            Log.w(TAG, "Coordenadas fuera de rango geográfico")
            return "Coordenadas GPS fuera de rango"
        }

        // 5. Consistencia de reloj monótono (detecta inyección de timestamps futuros manipulados)
        if (location.elapsedRealtimeNanos > 0L) {
            val nowNanos = SystemClock.elapsedRealtimeNanos()
            if (location.elapsedRealtimeNanos - nowNanos > MAX_FUTURE_SKEW_NS) {
                Log.w(TAG, "Ubicación con elapsedRealtimeNanos adelantado al reloj del sistema")
                return "Marca temporal GPS inconsistente"
            }
        }

        // 6. Detección de teletransportación imposible respecto a la última lectura real verificada
        val prev = lastVerifiedLocation
        val prevElapsedMs = lastVerifiedElapsedRealtimeMs
        if (prev != null && prevElapsedMs > 0L) {
            val nowMs = SystemClock.elapsedRealtime()
            val dtMs = nowMs - prevElapsedMs
            if (dtMs in 1_000L..TELEPORT_MAX_WINDOW_MS) {
                val results = FloatArray(1)
                Location.distanceBetween(
                    prev.latitude,
                    prev.longitude,
                    location.latitude,
                    location.longitude,
                    results
                )
                val distMeters = results[0]
                val speedMps = distMeters / (dtMs / 1000.0)
                if (distMeters > TELEPORT_MIN_DISTANCE_METERS && speedMps > TELEPORT_MAX_SPEED_MPS) {
                    Log.w(TAG, "Teletransportación detectada: ${distMeters}m en ${dtMs}ms (${speedMps} m/s)")
                    return "Salto geográfico imposible detectado"
                }
            }
        }

        return null
    }

    /**
     * Registra una ubicación ya verificada como real para detección de teletransportaciones posteriores.
     */
    fun recordVerifiedRealLocation(location: Location) {
        lastVerifiedLocation = Location(location)
        lastVerifiedElapsedRealtimeMs = SystemClock.elapsedRealtime()
    }

    fun resetHistory() {
        lastVerifiedLocation = null
        lastVerifiedElapsedRealtimeMs = 0L
    }

    /**
     * Verifica si el dispositivo tiene instalada alguna aplicación conocida de Fake GPS.
     * Usa getPackageInfo por paquete para garantizar compatibilidad con <queries> en Android 11+.
     */
    fun isFakeGpsAppInstalled(context: Context): Boolean {
        return findInstalledFakeGpsPackage(context) != null
    }

    fun findInstalledFakeGpsPackage(context: Context): String? {
        val pm = context.packageManager
        for (pkg in KNOWN_FAKE_GPS_PACKAGES) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                return pkg
            } catch (_: PackageManager.NameNotFoundException) {
                // No instalada
            } catch (_: Exception) {
                // Continuar con el resto
            }
        }
        return null
    }
}
