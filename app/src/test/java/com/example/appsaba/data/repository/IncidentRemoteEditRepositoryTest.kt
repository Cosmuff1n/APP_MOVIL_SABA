package com.example.appsaba.data.repository

import com.example.appsaba.data.local.datasource.IncidentLocalDataSource
import com.example.appsaba.data.remote.datasource.IncidentRemoteDataSource
import com.example.appsaba.data.remote.dto.BffIncidentDto
import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.repository.ServiceRepository
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class IncidentRemoteEditRepositoryTest {
    private val local = mockk<IncidentLocalDataSource>(relaxed = true)
    private val services = mockk<ServiceRepository>(relaxed = true)
    private val remote = mockk<IncidentRemoteDataSource>()
    private val repository = IncidentRepositoryImpl(local, services, remote)
    private val incident = Incident(remoteId = 42, ticketCode = "R-42", parkingId = 7,
        serviceId = 8, failureType = "Motor", description = "No abre")

    @Test fun putSendsOnlyEditableFieldsAndUsesServerId() = runTest {
        val request = slot<BffIncidentDto>()
        coEvery { remote.update("token", 42L, capture(request)) } returns BffIncidentDto(
            id = 42, ticketCode = "R-42", parkingId = 7, serviceId = 8,
            failureType = "Motor", description = "Se detiene", status = "fuera-servicio", isResolved = false
        )
        val updated = repository.editRemote("token", incident, " Motor ", " Se detiene ", "fuera-servicio")
        assertEquals(BffIncidentDto(failureType = "Motor", description = "Se detiene",
            status = "fuera-servicio", isResolved = false), request.captured)
        assertEquals(42L, updated.remoteId)
        assertEquals("Se detiene", updated.description)
        coVerify(exactly = 0) { local.update(any()) }
    }

    @Test fun invalidOrResolvedTicketNeverCallsRemote() = runTest {
        val invalid = listOf(incident.copy(isResolved = true), incident.copy(remoteId = null), incident.copy(remoteId = 0))
        invalid.forEach { ticket ->
            val result = runCatching { repository.editRemote("token", ticket, "Motor", "No abre", "degradado") }
            assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        }
        coVerify(exactly = 0) { remote.update(any(), any(), any()) }
    }
}
