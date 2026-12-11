package com.example.appsaba.ui.incidents

import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.model.Service
import org.junit.Assert.*
import org.junit.Test

class IncidentRemoteEditTest {
    private val remote = Incident(remoteId = 42, ticketCode = "R-42", parkingId = 7,
        serviceId = 8, failureType = "Motor", description = "No abre")

    @Test fun openRemoteDraftIsValidAndKeepsIdentity() {
        val draft = IncidentEditDraft(remote).copy(description = "Se detiene")
        assertTrue(draft.isValid)
        assertEquals(42L, draft.incident.remoteId)
        assertEquals(7L, draft.incident.parkingId)
        assertEquals(8L, draft.incident.serviceId)
    }

    @Test fun resolvedOrLocalTicketCannotBeEditedRemotely() {
        assertFalse(IncidentEditDraft(remote.copy(isResolved = true)).isValid)
        assertFalse(IncidentEditDraft(remote.copy(remoteId = null)).isValid)
        assertFalse(IncidentEditDraft(remote.copy(remoteId = 0)).isValid)
    }

    @Test fun editRejectsInvalidTextAndStatus() {
        val draft = IncidentEditDraft(remote)
        assertFalse(draft.copy(failure = " ").isValid)
        assertFalse(draft.copy(failure = "x".repeat(121)).isValid)
        assertFalse(draft.copy(description = "x".repeat(241)).isValid)
        assertFalse(draft.copy(status = "operativo").isValid)
    }

    @Test fun reportRequiresEquipmentAndDescription() {
        val draft = IncidentReportDraft(serviceId = 8, description = "No abre")
        assertTrue(draft.isValid)
        assertFalse(draft.copy(serviceId = null).isValid)
        assertFalse(draft.copy(description = " ").isValid)
        assertFalse(draft.copy(severity = EstadoEquipo.FUNCIONAL).isValid)
    }

    @Test fun remoteAndLocalTicketIdentitiesDoNotCollide() {
        val local = remote.copy(id = 42, remoteId = null)
        val service = Service(id = 8, parkingId = 7, name = "Barrera", type = "barrier")
        val state = IncidentUiState(incidents = listOf(local, remote), services = listOf(service))
        assertEquals(setOf("42", "remote:42"), state.incidentByTicketId.keys)
        assertEquals("Barrera", state.tickets.first { !it.isRemote }.equipo)
        assertEquals("Servicio remoto #8", state.tickets.first { it.isRemote }.equipo)
    }
}
