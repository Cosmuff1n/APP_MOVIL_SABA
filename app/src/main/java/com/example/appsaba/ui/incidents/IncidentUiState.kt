package com.example.appsaba.ui.incidents

import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.Service
import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.model.RemoteIncidentReport

data class IncidentUiState(
    val parkings: List<Parking> = emptyList(),
    val selectedParkingId: Long? = null,
    val services: List<Service> = emptyList(),
    val incidents: List<Incident> = emptyList(),
    val isReportSheetVisible: Boolean = false,
    val busy: Boolean = false,
    val feedback: String? = null,
    /** Estado de la consulta remota dentro del mismo UiState. */
    val remoteBusy: Boolean = false,
    val remoteFeedback: String? = null,
    val remoteAvailable: Boolean = false,
    val reportDraft: IncidentReportDraft = IncidentReportDraft(),
    val editDraft: IncidentEditDraft? = null,
    val remoteCatalog: RemoteIncidentCatalog = RemoteIncidentCatalog(),
    val remoteReportCode: String? = null,
    val remoteReportUncertain: Boolean = false
) {
    val selectedRemoteParkingId: Long?
        get() = parkings.firstOrNull { it.id == selectedParkingId }?.remoteId

    val canReportRemote: Boolean
        get() = remoteAvailable && !remoteBusy && !remoteCatalog.loading && remoteCatalog.error == null &&
                selectedRemoteParkingId != null && remoteCatalog.parkingId == selectedRemoteParkingId && remoteCatalog.equipment.isNotEmpty()

    val incidentByTicketId: Map<String, Incident>
        get() = incidents.associateBy { incident ->
            incident.remoteId?.let { "remote:$it" } ?: incident.id.toString()
        }

    val tickets: List<Ticket>
        get() = incidentByTicketId.map { (ticketId, incident) ->
            Ticket(
                id = ticketId,
                equipo = if (incident.remoteId != null) remoteCatalog.equipment.firstOrNull {
                    it.remoteId == incident.serviceId && it.remoteParkingId == incident.parkingId
                }?.name ?: "Servicio remoto #${incident.serviceId}"
                else services.firstOrNull { it.id == incident.serviceId }?.name
                    ?: "Equipo #${incident.serviceId}",
                tipoFalla = incident.failureType,
                estado = when (incident.status) {
                    "fuera-servicio" -> EstadoEquipo.FUERA_DE_SERVICIO
                    "degradado" -> EstadoEquipo.DEGRADADO
                    else -> EstadoEquipo.FUNCIONAL
                },
                observaciones = incident.description,
                activo = !incident.isResolved,
                isRemote = incident.remoteId != null
            )
        }
}


enum class EstadoEquipo { FUNCIONAL, DEGRADADO, FUERA_DE_SERVICIO }

data class Ticket(
    val id: String,
    val equipo: String,
    val tipoFalla: String,
    val estado: EstadoEquipo,
    val observaciones: String,
    val activo: Boolean = true,
    val isRemote: Boolean = false
)

/** Borrador de reporte local; los IDs de Room no se envían al BFF. */
data class IncidentReportDraft(
    val serviceId: Long? = null,
    val failure: String = "Falla en cajero automático",
    val severity: EstadoEquipo = EstadoEquipo.DEGRADADO,
    val description: String = ""
) {
    val isValid: Boolean
        get() = serviceId?.let { it > 0 } == true && failure.isNotBlank() && failure.trim().length <= 120 &&
                description.isNotBlank() && description.length <= 240 && severity != EstadoEquipo.FUNCIONAL
}

/** PUT conserva identidad y relaciones, solo modifica datos de una incidencia abierta. */
data class IncidentEditDraft(
    val incident: Incident,
    val failure: String = incident.failureType,
    val description: String = incident.description,
    val status: String = incident.status
) {
    val isValid: Boolean
        get() = incident.remoteId?.let { it > 0 } == true && !incident.isResolved &&
                failure.isNotBlank() && failure.trim().length <= 120 && description.isNotBlank() &&
                description.trim().length <= 240 && status in setOf("degradado", "fuera-servicio")
}

/** Catalogo en memoria ligado al estacionamiento remoto seleccionado; nunca contiene IDs Room. */
data class RemoteIncidentCatalog(
    val parkingId: Long? = null,
    val equipment: List<RemoteEquipment> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val generation: Long = -1L
) {
    fun report(draft: IncidentReportDraft, code: String, reporter: String): RemoteIncidentReport? {
        val selectedParkingId = parkingId ?: return null
        val selectedEquipmentId = draft.serviceId ?: return null
        if (loading || error != null || !draft.isValid || equipment.none {
                it.remoteId == selectedEquipmentId && it.remoteParkingId == selectedParkingId
            }) return null
        return RemoteIncidentReport(
            code, selectedParkingId, selectedEquipmentId, reporter.trim(),
            draft.failure.trim(), draft.description.trim(),
            if (draft.severity == EstadoEquipo.FUERA_DE_SERVICIO) "fuera-servicio" else "degradado"
        )
            .takeIf { it.isValid }
    }
}
