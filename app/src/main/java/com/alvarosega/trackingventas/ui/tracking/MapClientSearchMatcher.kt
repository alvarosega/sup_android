package com.alvarosega.trackingventas.ui.tracking

import com.alvarosega.trackingventas.data.local.entity.PlanRuteoEntity
import java.text.Normalizer
import java.util.Locale

data class MapClientSearchCandidate(
    val client: PlanRuteoEntity,
    val displayName: String,
    val dayLabel: String
)

/**
 * Motor puro de búsqueda de clientes en el mapa por nombre (insensible a mayúsculas y tildes)
 * o por código de cliente (`clientId`, con o sin prefijo `#`).
 */
object MapClientSearchMatcher {

    fun filter(
        clients: List<PlanRuteoEntity>,
        query: String,
        directoryNames: Map<Long, String> = emptyMap(),
        detailClients: Map<Long, PlanRuteoEntity> = emptyMap(),
        limit: Int = 40
    ): List<MapClientSearchCandidate> {
        val rawQuery = query.trim()
        val normalizedQuery = normalize(rawQuery)
        val numericQuery = rawQuery.removePrefix("#").trim()

        val candidates = clients.map { pin ->
            val detail = detailClients[pin.clientId]
            val resolvedName = sequenceOf(
                detail?.clientName,
                pin.clientName,
                directoryNames[pin.clientId]
            ).mapNotNull { it?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .firstOrNull()
                .orEmpty()

            val resolvedDay = pin.day.trim().ifBlank { detail?.day?.trim().orEmpty() }

            MapClientSearchCandidate(
                client = pin,
                displayName = resolvedName,
                dayLabel = resolvedDay
            )
        }

        if (normalizedQuery.isEmpty()) {
            return candidates
                .sortedWith(
                    compareBy<MapClientSearchCandidate> { it.displayName.isBlank() }
                        .thenBy { normalize(it.displayName) }
                        .thenBy { it.client.clientId }
                )
                .take(limit)
        }

        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }

        return candidates.mapNotNull { candidate ->
            val idStr = candidate.client.clientId.toString()
            val normName = normalize(candidate.displayName)

            val matchesAllTokens = tokens.all { token ->
                val cleanToken = token.removePrefix("#")
                (cleanToken.isNotEmpty() && idStr.contains(cleanToken)) ||
                    (normName.isNotEmpty() && normName.contains(token))
            }

            if (!matchesAllTokens) {
                null
            } else {
                val rank = when {
                    numericQuery.isNotEmpty() && idStr == numericQuery -> 0
                    numericQuery.isNotEmpty() && idStr.startsWith(numericQuery) -> 1
                    normName.isNotEmpty() && normName.startsWith(normalizedQuery) -> 2
                    numericQuery.isNotEmpty() && idStr.contains(numericQuery) -> 3
                    else -> 4
                }
                rank to candidate
            }
        }
            .sortedWith(
                compareBy<Pair<Int, MapClientSearchCandidate>> { it.first }
                    .thenBy { it.second.displayName.isBlank() }
                    .thenBy { normalize(it.second.displayName) }
                    .thenBy { it.second.client.clientId }
            )
            .take(limit)
            .map { it.second }
    }

    internal fun normalize(input: String): String {
        if (input.isBlank()) return ""
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "").lowercase(Locale.ROOT)
    }

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
}
