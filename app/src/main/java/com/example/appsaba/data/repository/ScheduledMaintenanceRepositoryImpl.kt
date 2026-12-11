package com.example.appsaba.data.repository

import com.example.appsaba.data.mapper.toMaintenanceRequest
import com.example.appsaba.data.mapper.toRemoteMaintenance
import com.example.appsaba.data.remote.datasource.MaintenanceRemoteDataSource
import com.example.appsaba.domain.model.*
import com.example.appsaba.domain.repository.ScheduledMaintenanceRepository
import javax.inject.Inject

class ScheduledMaintenanceRepositoryImpl @Inject constructor(private val source: MaintenanceRemoteDataSource) :
    ScheduledMaintenanceRepository {
    override suspend fun list(token: String, parkingId: Long): List<RemoteMaintenance> {
        require(parkingId > 0)
        val result = source.list(token, parkingId).map { it.toRemoteMaintenance(parkingId) }
        require(result.map { it.remoteId }.distinct().size == result.size)
        return result
    }

    override suspend fun create(
        token: String,
        parkingId: Long,
        details: MaintenanceDetails,
        clientKey: String
    ): RemoteMaintenance {
        require(parkingId > 0 && java.util.UUID.fromString(clientKey).toString() == clientKey)
        return source.create(token, parkingId, details.toMaintenanceRequest(clientKey = clientKey))
            .toRemoteMaintenance(parkingId)
            .also { require(it.remoteEquipmentId == details.remoteEquipmentId) }
    }

    override suspend fun update(
        token: String,
        original: RemoteMaintenance,
        details: MaintenanceDetails
    ): RemoteMaintenance {
        require(original.remoteId > 0 && original.remoteParkingId > 0 && original.status == MaintenanceStatus.PENDING)
        return source.update(
            token,
            original.remoteParkingId,
            original.remoteId,
            details.toMaintenanceRequest(revision = original.revision)
        )
            .toRemoteMaintenance(original.remoteParkingId).also {
                require(it.remoteId == original.remoteId && it.remoteEquipmentId == details.remoteEquipmentId)
            }
    }

    override suspend fun act(
        token: String,
        original: RemoteMaintenance,
        action: MaintenanceAction
    ) {
        require(original.remoteId > 0 && original.remoteParkingId > 0 && original.revision >= 0)
        if (action == MaintenanceAction.ARCHIVE) {
            source.archive(token, original.remoteParkingId, original.remoteId, original.revision)
        } else {
            val result = source.transition(
                token,
                original.remoteParkingId,
                original.remoteId,
                action.route,
                original.revision
            )
                .toRemoteMaintenance(original.remoteParkingId)
            require(result.remoteId == original.remoteId && result.remoteEquipmentId == original.remoteEquipmentId)
        }
    }
}
