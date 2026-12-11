package com.example.appsaba.data.remote.datasource

import com.example.appsaba.data.remote.apiservice.BffEquipmentApiService
import com.example.appsaba.data.remote.apiservice.Ec2ParkingApiService
import com.example.appsaba.data.remote.dto.EquipmentDto
import com.example.appsaba.data.remote.dto.EquipmentRequestDto
import com.example.appsaba.data.remote.dto.Ec2ParkingDto
import javax.inject.Inject
import retrofit2.HttpException

interface EquipmentRemoteDataSource {
    suspend fun listParkings(token: String): List<Ec2ParkingDto>
    suspend fun list(token: String, parkingId: Long): List<EquipmentDto>
    suspend fun create(token: String, parkingId: Long, request: EquipmentRequestDto): EquipmentDto
    suspend fun update(
        token: String,
        parkingId: Long,
        serviceId: Long,
        request: EquipmentRequestDto
    ): EquipmentDto

    suspend fun retire(token: String, parkingId: Long, serviceId: Long, revision: Long)
}

class EquipmentRemoteDataSourceImpl @Inject constructor(
    private val api: BffEquipmentApiService,
    private val parkingApi: Ec2ParkingApiService
) : EquipmentRemoteDataSource {
    private fun auth(token: String): String {
        require(token.isNotBlank())
        return "Bearer $token"
    }

    override suspend fun listParkings(token: String) = parkingApi.getParkings(auth(token))
    override suspend fun list(token: String, parkingId: Long) = api.list(auth(token), parkingId)
    override suspend fun create(token: String, parkingId: Long, request: EquipmentRequestDto) =
        api.create(auth(token), parkingId, request)

    override suspend fun update(
        token: String,
        parkingId: Long,
        serviceId: Long,
        request: EquipmentRequestDto
    ) =
        api.update(auth(token), parkingId, serviceId, request)

    override suspend fun retire(token: String, parkingId: Long, serviceId: Long, revision: Long) {
        val response = api.retire(auth(token), parkingId, serviceId, revision.toString())
        if (!response.isSuccessful) throw HttpException(response)
    }
}
