package com.example.appsaba.data.repository

import com.example.appsaba.data.local.datasource.IncidentLocalDataSource
import com.example.appsaba.data.remote.datasource.IncidentRemoteDataSource
import com.example.appsaba.data.remote.dto.BffIncidentDto
import com.example.appsaba.domain.model.RemoteIncidentReport
import com.example.appsaba.domain.repository.ServiceRepository
import io.mockk.*
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class RemoteIncidentCreationRepositoryTest {
    private val local = mockk<IncidentLocalDataSource>(relaxed = true)
    private val services = mockk<ServiceRepository>(relaxed = true)
    private val remote = mockk<IncidentRemoteDataSource>()
    private val repository = IncidentRepositoryImpl(local, services, remote)
    private val report = RemoteIncidentReport("SABA-stable", 50, 8, "Ana", "Motor", "No abre", "degradado")
    private val response = BffIncidentDto(id = 99, ticketCode = report.ticketCode, parkingId = 50,
        serviceId = 8, reporterName = "Ana", failureType = "Motor", description = "No abre", status = "degradado")

    @Test fun sendsCompletePostUsingStableIdentityWithoutRoomWrites() = runTest {
        coEvery { remote.create("token", any()) } returns response
        val saved = repository.createRemoteReport("token", report)
        assertEquals(99L, saved.remoteId)
        coVerify(exactly = 1) { remote.create("token", match { it.ticketCode == report.ticketCode && it.parkingId == 50L && it.serviceId == 8L && it.id == null && it.reportedAt == null }) }
        coVerify(exactly = 0) { local.insert(any()) }
    }
    @Test fun lostResponseIsReconciledByGetWithoutRepeatingPost() = runTest {
        coEvery { remote.create("token", any()) } throws IOException("lost response")
        coEvery { remote.list("token") } returns listOf(response)
        assertEquals(99L, repository.createRemoteReport("token", report).remoteId)
        coVerify(exactly = 1) { remote.create(any(), any()) }
        coVerify(exactly = 1) { remote.list("token") }
    }
    @Test fun differentTicketCannotConfirmAnUncertainPost() = runTest {
        coEvery { remote.create("token", any()) } throws IOException("offline")
        coEvery { remote.list("token") } returns listOf(response.copy(serviceId = 9))
        assertTrue(runCatching { repository.createRemoteReport("token", report) }.exceptionOrNull() is IOException)
        coVerify(exactly = 1) { remote.create(any(), any()) }
    }
    @Test fun invalidLocalOrMissingIdentityNeverCallsRemote() = runTest {
        assertTrue(runCatching { repository.createRemoteReport("token", report.copy(parkingId = -51)) }.isFailure)
        assertTrue(runCatching { repository.createRemoteReport("token", report.copy(serviceId = 0)) }.isFailure)
        coVerify(exactly = 0) { remote.create(any(), any()) }
    }
    @Test fun responseWithUnexpectedIdentityIsRejected() = runTest {
        coEvery { remote.create("token", any()) } returns response.copy(ticketCode = "another")
        assertTrue(runCatching { repository.createRemoteReport("token", report) }.isFailure)
        coVerify(exactly = 0) { local.insert(any()) }
    }
}
