package com.example.appsaba.domain.model

/** Solicitud remota: todas las claves pertenecen al servidor. El codigo permanece estable al reintentar. */
data class RemoteIncidentReport(
    val ticketCode: String,
    val parkingId: Long,
    val serviceId: Long,
    val reporterName: String,
    val failureType: String,
    val description: String,
    val status: String
) {
    val isValid: Boolean get() = ticketCode.isNotBlank() && ticketCode.length <= 60 &&
        parkingId > 0 && serviceId > 0 && reporterName.trim().length <= 150 &&
        failureType.isNotBlank() && failureType.trim().length <= 120 &&
        description.isNotBlank() && description.trim().length <= 240 &&
        status in setOf("degradado", "fuera-servicio")

    fun matches(incident: Incident): Boolean = incident.remoteId?.let { it > 0 } == true &&
        incident.ticketCode == ticketCode && incident.parkingId == parkingId && incident.serviceId == serviceId &&
        incident.reporterName == reporterName.trim() && incident.failureType == failureType.trim() &&
        incident.description == description.trim() && incident.status == status
}
