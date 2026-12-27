package com.alvarosega.trackingventas.ui.visita

import com.alvarosega.trackingventas.data.local.entity.VisitaActivityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitaActivityRulesTest {

    @Test
    fun `open store statuses allow pop, marcaprecios and sticker but exclude tienda cerrada`() {
        val expected = setOf(
            VisitaActivityType.EXHIBICION_POP,
            VisitaActivityType.MARCAPRECIOS,
            VisitaActivityType.STICKER
        )
        assertEquals(expected, VisitaActivityRules.allowedActivitiesFor("PREVENTA"))
        assertEquals(expected, VisitaActivityRules.allowedActivitiesFor("SIN_DINERO"))
        assertEquals(expected, VisitaActivityRules.allowedActivitiesFor("CON_STOCK"))
    }

    @Test
    fun `tienda cerrada allows only tienda cerrada activity`() {
        assertEquals(
            setOf(VisitaActivityType.TIENDA_CERRADA),
            VisitaActivityRules.allowedActivitiesFor("TIENDA_CERRADA")
        )
    }

    @Test
    fun `ausente allows all four activity types`() {
        assertEquals(
            VisitaActivityType.entries.toSet(),
            VisitaActivityRules.allowedActivitiesFor("AUSENTE")
        )
    }

    @Test
    fun `null status allows no activity and reconciliation never auto-selects`() {
        assertTrue(VisitaActivityRules.allowedActivitiesFor(null).isEmpty())
        assertNull(VisitaActivityRules.reconcileSelectionOnStatusChange(null, "PREVENTA"))
        assertNull(VisitaActivityRules.reconcileSelectionOnStatusChange(null, "TIENDA_CERRADA"))
        assertNull(VisitaActivityRules.reconcileSelectionOnStatusChange(null, "AUSENTE"))
    }

    @Test
    fun `reconciliation clears invalid previous selection when switching status`() {
        assertNull(
            VisitaActivityRules.reconcileSelectionOnStatusChange(
                currentSelection = VisitaActivityType.EXHIBICION_POP,
                newStatus = "TIENDA_CERRADA"
            )
        )
        assertNull(
            VisitaActivityRules.reconcileSelectionOnStatusChange(
                currentSelection = VisitaActivityType.TIENDA_CERRADA,
                newStatus = "PREVENTA"
            )
        )
        assertEquals(
            VisitaActivityType.MARCAPRECIOS,
            VisitaActivityRules.reconcileSelectionOnStatusChange(
                currentSelection = VisitaActivityType.MARCAPRECIOS,
                newStatus = "AUSENTE"
            )
        )
    }

    @Test
    fun `evidences validation requires at least one evidence matching status`() {
        assertFalse(VisitaActivityRules.areEvidencesValidForStatus("PREVENTA", emptyList()))
        assertFalse(
            VisitaActivityRules.areEvidencesValidForStatus(
                "PREVENTA",
                listOf(VisitaActivityType.TIENDA_CERRADA)
            )
        )
        assertTrue(
            VisitaActivityRules.areEvidencesValidForStatus(
                "PREVENTA",
                listOf(VisitaActivityType.STICKER)
            )
        )
        assertTrue(
            VisitaActivityRules.areEvidencesValidForStatus(
                "AUSENTE",
                listOf(VisitaActivityType.TIENDA_CERRADA, VisitaActivityType.EXHIBICION_POP)
            )
        )
    }
}
