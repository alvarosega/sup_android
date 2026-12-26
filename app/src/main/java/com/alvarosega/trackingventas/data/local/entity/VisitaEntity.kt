package com.alvarosega.trackingventas.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

enum class VisitaActivityType(val apiValue: String, val label: String) {
    EXHIBICION_POP("EXHIBICION_POP", "Exhibición POP"),
    MARCAPRECIOS("MARCAPRECIOS", "Marcaprecios"),
    STICKER("STICKER", "Sticker"),
    TIENDA_CERRADA("TIENDA_CERRADA", "Tienda Cerrada");

    companion object {
        private val VALID_VALUES: Set<String> = entries.map { it.apiValue }.toSet()

        fun defaultForVisitStatus(visitStatus: String?): VisitaActivityType {
            return if (visitStatus?.trim()?.uppercase() == "TIENDA_CERRADA") {
                TIENDA_CERRADA
            } else {
                EXHIBICION_POP
            }
        }

        fun normalize(raw: String?, visitStatus: String? = null): String {
            val upper = raw?.trim()?.uppercase()
            if (upper != null && upper in VALID_VALUES) return upper
            return defaultForVisitStatus(visitStatus).apiValue
        }

        fun fromApiValue(raw: String?, visitStatus: String? = null): VisitaActivityType {
            val normalized = normalize(raw, visitStatus)
            return entries.firstOrNull { it.apiValue == normalized } ?: EXHIBICION_POP
        }
    }
}

data class VisitaEvidenceLocal(
    val filePath: String,
    val activityType: String,
    val capturedAt: String
)

@Entity(tableName = "visitas")
data class VisitaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val clientId: Long?,
    val route: String,
    val status: String,
    val isOpportunity: Boolean = false,
    val opportunityClientName: String? = null,
    val distanceToClient: Double? = null,
    val isMockLocation: Boolean = false,
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val photoPath: String,
    val comments: String?,
    val visitedAt: String,
    val isSynced: Boolean = false,
    val evidencesJson: String? = null
) {
    fun getPhotoPathList(): List<String> {
        return if (photoPath.isBlank()) emptyList()
        else photoPath.split("|").filter { it.isNotBlank() }
    }

    /**
     * Devuelve la lista estructurada de evidencias (1:N) con tipo de actividad válido y fecha de captura.
     * Mantiene compatibilidad con visitas locales guardadas antes de la columna evidencesJson.
     */
    fun getEvidencesList(): List<VisitaEvidenceLocal> {
        if (!evidencesJson.isNullOrBlank()) {
            val parsed = try {
                val type = object : TypeToken<List<VisitaEvidenceLocal>>() {}.type
                Gson().fromJson<List<VisitaEvidenceLocal>>(evidencesJson, type).orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            val cleaned = parsed
                .filter { it.filePath.isNotBlank() }
                .map { item ->
                    item.copy(
                        activityType = VisitaActivityType.normalize(item.activityType, status),
                        capturedAt = item.capturedAt.ifBlank { visitedAt }
                    )
                }
            if (cleaned.isNotEmpty()) return cleaned
        }

        val fallbackType = VisitaActivityType.normalize(null, status)
        return getPhotoPathList().map { path ->
            VisitaEvidenceLocal(
                filePath = path,
                activityType = fallbackType,
                capturedAt = visitedAt
            )
        }
    }
}
