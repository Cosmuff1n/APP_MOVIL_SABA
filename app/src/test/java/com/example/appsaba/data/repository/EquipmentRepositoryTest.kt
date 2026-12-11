package com.example.appsaba.data.repository

import com.example.appsaba.data.remote.datasource.EquipmentRemoteDataSource
import com.example.appsaba.data.remote.dto.Ec2ParkingDto
import com.example.appsaba.data.remote.dto.EquipmentDto
import com.example.appsaba.data.remote.dto.EquipmentRequestDto
import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.RemoteEquipment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class EquipmentRepositoryTest {
    private class FakeRemote : EquipmentRemoteDataSource {
        var request: EquipmentRequestDto? = null
        var receivedParking: Long? = null
        var receivedService: Long? = null
        var receivedRevision: Long? = null
        var receivedToken: String? = null
        var responseParking = 50L
        override suspend fun listParkings(token: String) = listOf(Ec2ParkingDto(id = 50, name = "Centro"))
        override suspend fun list(token: String, parkingId: Long) = listOf(response())
        override suspend fun create(token: String, parkingId: Long, request: EquipmentRequestDto): EquipmentDto {
            receivedToken = token; receivedParking = parkingId; this.request = request
            return response()
        }
        override suspend fun update(token: String, parkingId: Long, serviceId: Long, request: EquipmentRequestDto): EquipmentDto {
            receivedToken = token; receivedParking = parkingId; receivedService = serviceId; this.request = request
            return response()
        }
        override suspend fun retire(token: String, parkingId: Long, serviceId: Long, revision: Long) {
            receivedToken = token; receivedParking = parkingId; receivedService = serviceId; receivedRevision = revision
        }
        private fun response() = EquipmentDto(8, responseParking, "Barrera", "Barrera", "Entrada", "operativo", null, 2, 1000)
    }
    private val source = FakeRemote()
    private val repository = EquipmentRepositoryImpl(source)
    private val details = EquipmentDetails("Barrera", "Barrera")
    private val item = RemoteEquipment(8, 50, "Barrera", "Barrera", "", "operativo", null, 1, 1000)

    @Test fun createUsesServerParkingAndNoClientRevision() = runBlocking {
        val saved = repository.create("token", 50, details)
        assertEquals(8L, saved.remoteId)
        assertEquals(50L, source.receivedParking)
        assertEquals("token", source.receivedToken)
        assertNull(source.request?.revision)
    }
    @Test fun updateSendsEquipmentIdentityAndOriginalRevision() = runBlocking {
        repository.update("token", item, details)
        assertEquals(8L, source.receivedService)
        assertEquals(50L, source.receivedParking)
        assertEquals(1L, source.request?.revision)
    }
    @Test fun retirementSendsRevisionInDataSourceContract() = runBlocking {
        repository.retire("token", item)
        assertEquals(8L, source.receivedService)
        assertEquals(50L, source.receivedParking)
        assertEquals(1L, source.receivedRevision)
    }
    @Test fun rejectsResponseForWrongParking() = runBlocking {
        source.responseParking = 51
        assertTrue(runCatching { repository.list("token", 50) }.isFailure)
    }
    @Test fun listParkingsUsesServerIdentity() = runBlocking {
        assertEquals(50L, repository.listParkings("token").single().remoteId)
    }
}
