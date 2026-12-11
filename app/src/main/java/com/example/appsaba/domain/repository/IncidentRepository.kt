package com.example.appsaba.domain.repository

import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.model.RemoteIncidentReport
import kotlinx.coroutines.flow.Flow

interface IncidentRepository {
    fun observeByParking(parkingId: Long): Flow<List<Incident>>
    fun observeActiveByParking(parkingId: Long): Flow<List<Incident>>
    fun observeByService(serviceId: Long): Flow<List<Incident>>
    fun observeActiveCount(parkingId: Long): Flow<Int>
    suspend fun getById(incidentId: Long): Incident?
    suspend fun insert(incident: Incident): Long
    suspend fun update(incident: Incident): Int
    suspend fun delete(incident: Incident): Int

    // Identidad remota independiente de Room; requiere Cognito Access Token.
    suspend fun listRemote(token: String): List<Incident>
    suspend fun createRemote(token: String, parkingId: Long, serviceId: Long,
                             reporterName: String, failureType: String,
                             description: String, status: String): Incident
    /** Envia un reporte con identidad estable para reconciliar un POST de resultado incierto. */
    suspend fun createRemoteReport(token: String, report: RemoteIncidentReport): Incident =
        createRemote(token, report.parkingId, report.serviceId, report.reporterName,
            report.failureType, report.description, report.status)
    suspend fun editRemote(token: String, incident: Incident, failureType: String,
                           description: String, status: String): Incident
    suspend fun resolveRemote(token: String, incident: Incident,
                              resolvedByName: String, resolutionDescription: String): Incident
}
