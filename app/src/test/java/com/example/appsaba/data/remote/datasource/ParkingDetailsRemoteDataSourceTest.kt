package com.example.appsaba.data.remote.datasource

import com.example.appsaba.data.remote.apiservice.Ec2ParkingApiService
import com.example.appsaba.data.remote.dto.*
import com.example.appsaba.domain.model.ParkingDetails
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ParkingDetailsRemoteDataSourceTest {
    private val api = mockk<Ec2ParkingApiService>()
    private val subject = ParkingRemoteDataSourceImpl(api)
    private val details = ParkingDetails(" Centro ", " Calle 1 ", " Santiago ", 80, 12, false)
    private val response = Ec2ParkingDto(id = 7, name = "Centro", revision = 4)

    @Test fun createSendsAllFieldsAndReturnsServerResponse() = runTest {
        val expected = Ec2ParkingCreateDto("Centro", "Calle 1", "Santiago", 80, 12, false)
        coEvery { api.createParking("Bearer token", expected) } returns response
        assertEquals(response, subject.createDetails("token", details))
        coVerify(exactly = 1) { api.createParking("Bearer token", expected) }
    }

    @Test fun updateSendsRemoteIdentityAndOriginalRevision() = runTest {
        val expected = Ec2ParkingPatchDto(revision = 3, name = "Centro", isActive = false,
            address = "Calle 1", commune = "Santiago", totalSpaces = 80, freeSpaces = 12)
        coEvery { api.patchParking("Bearer token", 7, expected) } returns response
        assertEquals(response, subject.updateDetails("token", 7, 3, details))
        coVerify(exactly = 1) { api.patchParking("Bearer token", 7, expected) }
    }
}
