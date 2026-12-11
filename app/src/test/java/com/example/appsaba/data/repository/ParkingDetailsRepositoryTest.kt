package com.example.appsaba.data.repository

import com.example.appsaba.data.local.datasource.ParkingLocalDataSource
import com.example.appsaba.data.remote.datasource.ParkingRemoteDataSource
import com.example.appsaba.data.remote.dto.Ec2ParkingDto
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.ParkingDetails
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ParkingDetailsRepositoryTest {
    private val local = mockk<ParkingLocalDataSource>(relaxed = true)
    private val remote = mockk<ParkingRemoteDataSource>()
    private val subject = ParkingRepositoryImpl(local, remote)
    private val details = ParkingDetails("Centro", "Calle 1", "Santiago", 80, 12, true)
    private val parking = Parking(id = -8, name = "Antes", address = "A", remoteId = 7, revision = 3)
    private val response = Ec2ParkingDto(id = 7, name = "Centro", address = "Calle 1", commune = "Santiago",
        totalSpaces = 80, freeSpaces = 12, revision = 4)

    @Test fun createCachesServerResponseWithIndependentLocalIdentity() = runTest {
        coEvery { remote.createDetails("token", details) } returns response
        assertTrue(subject.createRemoteDetails("token", details))
        coVerify(exactly = 1) { local.upsertRemote(match { it.id == -8L && it.remoteId == 7L && it.revision == 4L && it.totalSpaces == 80 }) }
    }

    @Test fun updateUsesOriginalRevisionAndCachesNewRevision() = runTest {
        coEvery { remote.updateDetails("token", 7, 3, details) } returns response
        assertTrue(subject.updateRemoteDetails("token", parking, details))
        coVerify(exactly = 1) { local.upsertRemote(match { it.revision == 4L && it.freeSpaces == 12 }) }
    }

    @Test fun failedRemoteUpdateLeavesCacheUntouched() = runTest {
        coEvery { remote.updateDetails("token", 7, 3, details) } throws IllegalStateException("offline")
        assertTrue(runCatching { subject.updateRemoteDetails("token", parking, details) }.exceptionOrNull() is IllegalStateException)
        coVerify(exactly = 0) { local.upsertRemote(any()) }
    }

    @Test fun cacheFailureDoesNotRetryAlreadySuccessfulCreate() = runTest {
        coEvery { remote.createDetails("token", details) } returns response
        coEvery { local.upsertRemote(any()) } throws IllegalStateException("cache error")
        assertFalse(subject.createRemoteDetails("token", details))
        coVerify(exactly = 1) { remote.createDetails("token", details) }
    }
}
