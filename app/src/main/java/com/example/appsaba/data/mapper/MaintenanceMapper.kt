package com.example.appsaba.data.mapper

import com.example.appsaba.data.remote.dto.MaintenanceDto
import com.example.appsaba.data.remote.dto.MaintenanceRequestDto
import com.example.appsaba.domain.model.*

fun MaintenanceDto.toRemoteMaintenance(expectedParkingId: Long): RemoteMaintenance {
    require(expectedParkingId > 0 && parkingId == expectedParkingId)
    require(id != null && id > 0 && serviceId != null && serviceId > 0)
    require(!equipmentName.isNullOrBlank() && !title.isNullOrBlank() && notes != null)
    require(scheduledDate != null && parseMaintenanceDate(scheduledDate) != null)
    require(intervalDays != null && intervalDays in 0..365 && revision != null && revision >= 0)
    require(updatedAt != null && updatedAt >= 0 && equipmentRetired != null)
    require(previousId == null || (previousId > 0 && previousId != id))
    return RemoteMaintenance(
        id, expectedParkingId, serviceId, equipmentName, title, notes,
        scheduledDate, intervalDays, MaintenanceStatus.valueOf(requireNotNull(status)), revision,
        updatedAt, previousId, equipmentRetired
    )
}

fun MaintenanceDetails.toMaintenanceRequest(
    clientKey: String? = null,
    revision: Long? = null
): MaintenanceRequestDto {
    require(validationError == null)
    require((clientKey != null) != (revision != null))
    require(revision == null || revision >= 0)
    return MaintenanceRequestDto(
        requireNotNull(remoteEquipmentId), title.trim(), notes.trim(),
        scheduledDate, intervalDays.toInt(), clientKey, revision
    )
}
