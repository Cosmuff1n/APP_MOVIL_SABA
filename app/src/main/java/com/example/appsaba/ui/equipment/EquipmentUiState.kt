package com.example.appsaba.ui.equipment

import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.EquipmentParking
import com.example.appsaba.domain.model.RemoteEquipment

data class EquipmentDraft(
    val remoteParkingId: Long,
    val original: RemoteEquipment? = null,
    val details: EquipmentDetails = EquipmentDetails()
) {
    val isValid: Boolean
        get() = remoteParkingId > 0 && details.validationError == null &&
                (original == null || original.remoteParkingId == remoteParkingId)
}

data class EquipmentUiState(
    val parkings: List<EquipmentParking> = emptyList(),
    val selectedRemoteParkingId: Long? = null,
    val equipment: List<RemoteEquipment> = emptyList(),
    val draft: EquipmentDraft? = null,
    val pendingRetirement: RemoteEquipment? = null,
    val canManage: Boolean = false,
    val busy: Boolean = false,
    val feedback: String? = null
) {
    val selectedParking: EquipmentParking? get() = parkings.firstOrNull { it.remoteId == selectedRemoteParkingId }
    val canCreate: Boolean get() = canManage && !busy && selectedParking != null
    fun withParking(parkingId: Long?): EquipmentUiState = copy(
        selectedRemoteParkingId = parkingId,
        equipment = emptyList(), draft = null, pendingRetirement = null, feedback = null
    )
}
