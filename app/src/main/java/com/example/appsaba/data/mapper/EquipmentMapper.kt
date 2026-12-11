package com.example.appsaba.data.mapper

import com.example.appsaba.data.remote.dto.EquipmentDto
import com.example.appsaba.data.remote.dto.EquipmentRequestDto
import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.RemoteEquipment

fun EquipmentDto.toEquipment(expectedParkingId: Long): RemoteEquipment {
    val remoteId = requireNotNull(id)
    val remoteParkingId = requireNotNull(parkingId)
    val currentRevision = requireNotNull(revision)
    require(remoteId > 0 && remoteParkingId > 0 && remoteParkingId == expectedParkingId && currentRevision >= 0)
    val details = EquipmentDetails(
        requireNotNull(name), requireNotNull(type), detail.orEmpty(),
        requireNotNull(status), problem.orEmpty()
    )
    require(details.validationError == null)
    return RemoteEquipment(
        remoteId, remoteParkingId, details.name, details.type, details.detail,
        details.status, problem, currentRevision, requireNotNull(updatedAt)
    )
}

fun EquipmentDetails.toEquipmentRequest(revision: Long? = null): EquipmentRequestDto {
    require(validationError == null) { validationError.orEmpty() }
    require(revision == null || revision >= 0)
    return EquipmentRequestDto(
        name.trim(), type.trim(), detail.trim(), status,
        problem.trim().takeIf { it.isNotEmpty() && status != "operativo" }, revision
    )
}
