package com.example.appsaba.data.remote.apiservice

import com.example.appsaba.data.remote.dto.EquipmentDto
import com.example.appsaba.data.remote.dto.EquipmentRequestDto
import retrofit2.http.*
import retrofit2.Response

interface BffEquipmentApiService {
    @GET("api/parking/{parkingId}/services")
    suspend fun list(
        @Header("Authorization") authorization: String,
        @Path("parkingId") parkingId: Long
    ): List<EquipmentDto>

    @POST("api/parking/{parkingId}/services")
    suspend fun create(
        @Header("Authorization") authorization: String,
        @Path("parkingId") parkingId: Long, @Body request: EquipmentRequestDto
    ): EquipmentDto

    @PUT("api/parking/{parkingId}/services/{serviceId}")
    suspend fun update(
        @Header("Authorization") authorization: String,
        @Path("parkingId") parkingId: Long, @Path("serviceId") serviceId: Long,
        @Body request: EquipmentRequestDto
    ): EquipmentDto

    @DELETE("api/parking/{parkingId}/services/{serviceId}")
    suspend fun retire(
        @Header("Authorization") authorization: String,
        @Path("parkingId") parkingId: Long, @Path("serviceId") serviceId: Long,
        @Header("If-Match") revision: String
    ): Response<Unit>
}
