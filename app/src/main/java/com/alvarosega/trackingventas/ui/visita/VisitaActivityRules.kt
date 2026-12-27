package com.alvarosega.trackingventas.ui.visita

import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType

/**
 * Reglas reactivas entre el Estado de Atención de una visita y los tipos de actividad
 * permitidos para su evidencia fotográfica.
 */
object VisitaActivityRules {

    val STATUS_OPTIONS: List<String> = listOf(
        "PREVENTA",
        "TIENDA_CERRADA",
        "SIN_DINERO",
        "CON_STOCK",
        "AUSENTE"
    )

    private val OPEN_STORE_ACTIVITIES: Set<VisitaActivityType> = setOf(
        VisitaActivityType.EXHIBICION_POP,
        VisitaActivityType.MARCAPRECIOS,
        VisitaActivityType.STICKER
    )

    private val CLOSED_STORE_ACTIVITIES: Set<VisitaActivityType> = setOf(
        VisitaActivityType.TIENDA_CERRADA
    )

    private val ALL_ACTIVITIES: Set<VisitaActivityType> = VisitaActivityType.entries.toSet()

    /**
     * Devuelve el conjunto de tipos de actividad habilitados para [visitStatus].
     * Si [visitStatus] es nulo o vacío, devuelve conjunto vacío hasta que el vendedor elija estado.
     */
    fun allowedActivitiesFor(visitStatus: String?): Set<VisitaActivityType> {
        return when (visitStatus?.trim()?.uppercase()) {
            "PREVENTA", "SIN_DINERO", "CON_STOCK" -> OPEN_STORE_ACTIVITIES
            "TIENDA_CERRADA" -> CLOSED_STORE_ACTIVITIES
            "AUSENTE" -> ALL_ACTIVITIES
            else -> emptySet()
        }
    }

    /**
     * Al cambiar el estado de atención, conserva [currentSelection] solo si sigue siendo válido
     * para [newStatus]; nunca autoselecciona ningún tipo de actividad.
     */
    fun reconcileSelectionOnStatusChange(
        currentSelection: VisitaActivityType?,
        newStatus: String?
    ): VisitaActivityType? {
        if (currentSelection == null) return null
        val allowed = allowedActivitiesFor(newStatus)
        return if (currentSelection in allowed) currentSelection else null
    }

    /**
     * Valida que exista al menos una evidencia y que todas correspondan a una actividad
     * permitida para el estado de atención seleccionado.
     */
    fun areEvidencesValidForStatus(
        visitStatus: String?,
        evidenceActivities: List<VisitaActivityType>
    ): Boolean {
        if (evidenceActivities.isEmpty()) return false
        val allowed = allowedActivitiesFor(visitStatus)
        if (allowed.isEmpty()) return false
        return evidenceActivities.all { it in allowed }
    }
}
