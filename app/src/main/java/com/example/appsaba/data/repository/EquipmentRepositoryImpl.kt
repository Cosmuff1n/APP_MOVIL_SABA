package com.example.appsaba.data.repository

import com.example.appsaba.data.mapper.toEquipment
import com.example.appsaba.data.mapper.toEquipmentRequest
import com.example.appsaba.data.remote.datasource.EquipmentRemoteDataSource
import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.EquipmentParking
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.repository.EquipmentRepository
import javax.inject.Inject

class EquipmentRepositoryImpl @Inject constructor(
    private val source: EquipmentRemoteDataSource
) : EquipmentRepository {
    override suspend fun listParkings(token: String) = source.listParkings(token).map { parking ->
        require(parking.id > 0)
        EquipmentParking(parking.id, parking.name, parking.isActive)
    }

    override suspend fun list(token: String, remoteParkingId: Long): List<RemoteEquipment> {
        require(remoteParkingId > 0)
        return source.list(token, remoteParkingId).map { it.toEquipment(remoteParkingId) }
    }

    override suspend fun create(
        token: String,
        remoteParkingId: Long,
        details: EquipmentDetails
    ): RemoteEquipment {
        require(remoteParkingId > 0)
        return source.create(token, remoteParkingId, details.toEquipmentRequest())
            .toEquipment(remoteParkingId)
    }

    override suspend fun update(
        token: String,
        equipment: RemoteEquipment,
        details: EquipmentDetails
    ): RemoteEquipment {
        require(equipment.remoteId > 0 && equipment.remoteParkingId > 0)
        val updated = source.update(
            token, equipment.remoteParkingId, equipment.remoteId,
            details.toEquipmentRequest(equipment.revision)
        ).toEquipment(equipment.remoteParkingId)
        require(updated.remoteId == equipment.remoteId)
        return updated
    }

    override suspend fun retire(token: String, equipment: RemoteEquipment) {
        require(equipment.remoteId > 0 && equipment.remoteParkingId > 0 && equipment.revision >= 0)
        source.retire(token, equipment.remoteParkingId, equipment.remoteId, equipment.revision)
    }
}
