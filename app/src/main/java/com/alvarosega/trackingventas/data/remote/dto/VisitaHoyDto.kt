package com.alvarosega.trackingventas.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Elemento devuelto por `GET /api/visitas/hoy` (protegido con ETag / 304 Not Modified, ~1 KB).
 *
 * Ejemplo de respuesta:
 * ```json
 * [
 *   { "cliente_id": 12345, "estado": "PREVENTA", "es_preventa": true },
 *   { "cliente_id": 67890, "estado": "TIENDA_CERRADA", "es_preventa": false }
 * ]
 * ```
 */
data class VisitaHoyDto(
    @SerializedName("cliente_id")
    val clienteId: Long,
    @SerializedName("estado")
    val estado: String? = null,
    @SerializedName("es_preventa")
    val esPreventa: Boolean = false
)

/**
 * Proyección ligera desde Room (`visitas`) para las visitas registradas hoy en el dispositivo
 * (incluye registros offline aún en `sync_outbox` y registros ya sincronizados).
 */
data class VisitaHoyLocalProjection(
    val clientId: Long,
    val status: String
)

/**
 * Estado deduplicado de clientes visitados hoy combinando `GET /api/visitas/hoy` y Room local.
 */
data class VisitasHoySummary(
    /** Mapa `clienteId -> esPreventa` (`true` = verde Preventa, `false` = rojo sin preventa). */
    val statusByClientId: Map<Long, Boolean> = emptyMap()
) {
    val totalVisitedCount: Int get() = statusByClientId.size
    val preventaCount: Int get() = statusByClientId.values.count { it }
    val sinPreventaCount: Int get() = statusByClientId.values.count { !it }

    fun isVisited(clientId: Long): Boolean = statusByClientId.containsKey(clientId)
    fun isPreventa(clientId: Long): Boolean? = statusByClientId[clientId]
}

object VisitaHoyStatusResolver {

    /**
     * Determina si un estado guardado localmente en Room corresponde a una Preventa.
     */
    fun isLocalStatusPreventa(status: String?): Boolean {
        return status?.trim().equals("PREVENTA", ignoreCase = true)
    }

    /**
     * Combina las visitas de hoy provenientes del servidor (`GET /api/visitas/hoy`) con las
     * visitas guardadas hoy en Room (incluyendo visitas offline aún no sincronizadas).
     *
     * Reglas de coloreado y conteo:
     * 1. Si un `cliente_id` no aparece en ninguno -> no estará en el mapa (pin azul / normal).
     * 2. Si `es_preventa == true` (en servidor o `PREVENTA` en Room hoy) -> `true` (pin verde).
     * 3. Si `es_preventa == false` (visitado sin preventa / otro estado) -> `false` (pin rojo).
     * 4. Deduplica por `cliente_id`; si el mismo cliente tuvo más de una visita hoy y alguna fue
     *    Preventa, prevalece `true` (verde).
     */
    fun merge(
        serverVisitas: List<VisitaHoyDto>,
        localVisitas: List<VisitaHoyLocalProjection>
    ): VisitasHoySummary {
        val merged = LinkedHashMap<Long, Boolean>()

        serverVisitas.forEach { item ->
            if (item.clienteId > 0L) {
                val prev = merged[item.clienteId] ?: false
                merged[item.clienteId] = prev || item.esPreventa
            }
        }

        localVisitas.forEach { local ->
            if (local.clientId > 0L) {
                val prev = merged[local.clientId] ?: false
                merged[local.clientId] = prev || isLocalStatusPreventa(local.status)
            }
        }

        return VisitasHoySummary(statusByClientId = merged)
    }
}
