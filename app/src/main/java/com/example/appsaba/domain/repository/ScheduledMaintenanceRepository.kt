package com.example.appsaba.domain.repository

import com.example.appsaba.domain.model.MaintenanceAction
import com.example.appsaba.domain.model.MaintenanceDetails
import com.example.appsaba.domain.model.RemoteMaintenance

interface ScheduledMaintenanceRepository {
    suspend fun list(token: String, parkingId: Long): List<RemoteMaintenance>
    suspend fun create(
        token: String,
        parkingId: Long,
        details: MaintenanceDetails,
        clientKey: String
    ): RemoteMaintenance

    suspend fun update(
        token: String,
        original: RemoteMaintenance,
        details: MaintenanceDetails
    ): RemoteMaintenance

    suspend fun act(token: String, original: RemoteMaintenance, action: MaintenanceAction)
}
