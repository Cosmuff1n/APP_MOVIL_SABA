package com.example.appsaba.ui.incidents

import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.model.Parking
import org.junit.Assert.*
import org.junit.Test

class RemoteIncidentReportTest {
    private val equipment = RemoteEquipment(8, 50, "Barrera", "Entrada", "", "operativo", null, 1, 100)
    private val catalog = RemoteIncidentCatalog(50, listOf(equipment))
    private val draft = IncidentReportDraft(serviceId = 8, failure = "Motor", description = " No abre ")
    private val remoteParking = Parking(id = -51, name = "Centro", address = "A", remoteId = 50)

    @Test fun reportUsesServerParkingAndEquipment() {
        val report = requireNotNull(catalog.report(draft, "SABA-fixed", " Ana "))
        assertEquals(50L, report.parkingId)
        assertEquals(8L, report.serviceId)
        assertEquals("Ana", report.reporterName)
        assertEquals("No abre", report.description)
        assertEquals("degradado", report.status)
    }
    @Test fun rejectsEquipmentFromDifferentParking() {
        assertNull(catalog.copy(equipment = listOf(equipment.copy(remoteParkingId = 51))).report(draft, "SABA-fixed", "Ana"))
        assertNull(catalog.report(draft.copy(serviceId = 123), "SABA-fixed", "Ana"))
    }
    @Test fun unavailableCatalogAndInvalidDraftCannotSubmit() {
        assertNull(catalog.copy(loading = true).report(draft, "SABA-fixed", "Ana"))
        assertNull(catalog.copy(error = "HTTP 403").report(draft, "SABA-fixed", "Ana"))
        assertNull(catalog.report(draft.copy(description = ""), "SABA-fixed", "Ana"))
        assertNull(catalog.report(draft.copy(serviceId = -8), "SABA-fixed", "Ana"))
    }
    @Test fun canReportOnlyForSelectedRemoteParking() {
        val state = IncidentUiState(parkings = listOf(remoteParking), selectedParkingId = -51,
            remoteAvailable = true, remoteCatalog = catalog)
        assertTrue(state.canReportRemote)
        assertFalse(state.copy(remoteAvailable = false).canReportRemote)
        assertFalse(state.copy(remoteBusy = true).canReportRemote)
        assertFalse(state.copy(remoteCatalog = catalog.copy(parkingId = 51)).canReportRemote)
    }
    @Test fun reconcilesOnlyTheSameRemoteTicket() {
        val report = requireNotNull(catalog.report(draft, "SABA-fixed", "Ana"))
        val incident = Incident(remoteId = 99, ticketCode = report.ticketCode, parkingId = 50,
            serviceId = 8, reporterName = "Ana", failureType = "Motor", description = "No abre")
        assertTrue(report.matches(incident))
        assertFalse(report.matches(incident.copy(remoteId = null)))
        assertFalse(report.matches(incident.copy(ticketCode = "another")))
        assertFalse(report.matches(incident.copy(serviceId = 9)))
        assertFalse(report.matches(incident.copy(description = "different")))
    }
    @Test fun usesRemoteEquipmentNameWithoutLocalIdCollision() {
        val remoteIncident = Incident(remoteId = 99, ticketCode = "SABA-fixed", parkingId = 50,
            serviceId = 8, failureType = "Motor", description = "No abre")
        val state = IncidentUiState(incidents = listOf(remoteIncident), remoteCatalog = catalog)
        assertEquals("Barrera", state.tickets.single().equipo)
        assertEquals("Servicio remoto #8", state.copy(remoteCatalog = catalog.copy(equipment = emptyList())).tickets.single().equipo)
    }
}
