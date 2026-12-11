package com.example.appsaba.ui.home

import com.example.appsaba.domain.model.SessionUser
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.ParkingDetails
import com.example.appsaba.domain.model.Service

data class HomeUiState(
    val user: SessionUser? = null,
    val decodeError: String? = null,
    val parkings: List<Parking> = emptyList(),
    val selectedParkingId: Long? = null,
    val services: List<Service> = emptyList(),
    val remoteParkings: List<Parking> = emptyList(),
    val remoteBusy: Boolean = false,
    val remoteFeedback: String = "Se muestra la ultima cache correcta de Room",
    val remoteParkingForm: RemoteParkingForm? = null,
    val remoteParkingFormError: String? = null,
    val pendingRemoteDelete: Parking? = null
) {
    val selectedParking: Parking? get() = parkings.firstOrNull { it.id == selectedParkingId }
    val hasOutage: Boolean get() = services.any { it.status == "fuera-servicio" }
    val hasDegraded: Boolean get() = services.any { it.status == "degradado" }
}

/** Borrador de UI. El snapshot original mantiene la revision que se esta editando. */
data class RemoteParkingForm(
    val original: Parking? = null,
    val name: String = original?.name.orEmpty(),
    val address: String = original?.address.orEmpty(),
    val commune: String = original?.commune.orEmpty(),
    val totalSpaces: String = (original?.totalSpaces ?: 0).toString(),
    val freeSpaces: String = (original?.freeSpaces ?: 0).toString(),
    val isActive: Boolean = original?.isActive ?: true
) {
    fun toDetails(): ParkingDetails {
        val total = requireNotNull(
            totalSpaces.trim().toIntOrNull()
        ) { "Capacidad total: ingresa un numero entero" }
        val free = requireNotNull(
            freeSpaces.trim().toIntOrNull()
        ) { "Plazas libres: ingresa un numero entero" }
        return ParkingDetails(name.trim(), address.trim(), commune.trim(), total, free, isActive)
    }
}
