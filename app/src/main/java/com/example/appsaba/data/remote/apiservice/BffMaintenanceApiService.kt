package com.example.appsaba.data.remote.apiservice

import com.example.appsaba.data.remote.dto.MaintenanceDto
import com.example.appsaba.data.remote.dto.MaintenanceRequestDto
import retrofit2.Response
import retrofit2.http.*

interface BffMaintenanceApiService {
    @GET("api/parking/{parkingId}/maintenances")
    suspend fun list(
        @Header("Authorization") auth: String,
        @Path("parkingId") parkingId: Long
    ): List<MaintenanceDto>

    @POST("api/parking/{parkingId}/maintenances")
    suspend fun create(
        @Header("Authorization") auth: String, @Path("parkingId") parkingId: Long,
        @Body request: MaintenanceRequestDto
    ): MaintenanceDto

    @PUT("api/parking/{parkingId}/maintenances/{id}")
    suspend fun update(
        @Header("Authorization") auth: String, @Path("parkingId") parkingId: Long,
        @Path("id") id: Long, @Body request: MaintenanceRequestDto
    ): MaintenanceDto

    @POST("api/parking/{parkingId}/maintenances/{id}/{action}")
    suspend fun transition(
        @Header("Authorization") auth: String, @Path("parkingId") parkingId: Long,
        @Path("id") id: Long, @Path("action") action: String, @Header("If-Match") revision: String
    ): MaintenanceDto

    @DELETE("api/parking/{parkingId}/maintenances/{id}")
    suspend fun archive(
        @Header("Authorization") auth: String, @Path("parkingId") parkingId: Long,
        @Path("id") id: Long, @Header("If-Match") revision: String
    ): Response<Unit>
}
