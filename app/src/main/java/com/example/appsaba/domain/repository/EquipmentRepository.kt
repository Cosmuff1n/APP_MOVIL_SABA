package com.example.appsaba.domain.repository

import com.example.appsaba.domain.model.EquipmentParking
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.model.EquipmentDetails

interface EquipmentRepository {
    suspend fun listParkings(token: String): List<EquipmentParking>
    suspend fun list(token: String, remoteParkingId: Long): List<RemoteEquipment>
    suspend fun create(
        token: String,
        remoteParkingId: Long,
        details: EquipmentDetails
    ): RemoteEquipment

    suspend fun update(
        token: String,
        equipment: RemoteEquipment,
        details: EquipmentDetails
    ): RemoteEquipment

    suspend fun retire(token: String, equipment: RemoteEquipment)
}
