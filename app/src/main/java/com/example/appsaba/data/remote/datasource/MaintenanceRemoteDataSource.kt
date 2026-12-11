package com.example.appsaba.data.remote.datasource

import com.example.appsaba.data.remote.apiservice.BffMaintenanceApiService
import com.example.appsaba.data.remote.dto.MaintenanceDto
import com.example.appsaba.data.remote.dto.MaintenanceRequestDto
import javax.inject.Inject
import retrofit2.HttpException

interface MaintenanceRemoteDataSource {
    suspend fun list(token: String, parkingId: Long): List<MaintenanceDto>
    suspend fun create(
        token: String,
        parkingId: Long,
        request: MaintenanceRequestDto
    ): MaintenanceDto

    suspend fun update(
        token: String,
        parkingId: Long,
        id: Long,
        request: MaintenanceRequestDto
    ): MaintenanceDto

    suspend fun transition(
        token: String,
        parkingId: Long,
        id: Long,
        action: String,
        revision: Long
    ): MaintenanceDto

    suspend fun archive(token: String, parkingId: Long, id: Long, revision: Long)
}

class MaintenanceRemoteDataSourceImpl @Inject constructor(private val api: BffMaintenanceApiService) :
    MaintenanceRemoteDataSource {
    private fun auth(token: String): String {
        require(token.isNotBlank()); return "Bearer $token"
    }

    override suspend fun list(token: String, parkingId: Long) = api.list(auth(token), parkingId)
    override suspend fun create(token: String, parkingId: Long, request: MaintenanceRequestDto) =
        api.create(auth(token), parkingId, request)

    override suspend fun update(
        token: String,
        parkingId: Long,
        id: Long,
        request: MaintenanceRequestDto
    ) = api.update(auth(token), parkingId, id, request)

    override suspend fun transition(
        token: String,
        parkingId: Long,
        id: Long,
        action: String,
        revision: Long
    ): MaintenanceDto {
        require(action in setOf("start", "complete", "cancel"))
        return api.transition(auth(token), parkingId, id, action, revision.toString())
    }

    override suspend fun archive(token: String, parkingId: Long, id: Long, revision: Long) {
        val response = api.archive(auth(token), parkingId, id, revision.toString())
        if (!response.isSuccessful) throw HttpException(response)
    }
}
