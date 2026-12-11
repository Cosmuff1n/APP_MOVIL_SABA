package com.example.appsaba.data.repository

import com.example.appsaba.data.remote.datasource.MaintenanceRemoteDataSource
import com.example.appsaba.data.remote.dto.MaintenanceDto
import com.example.appsaba.domain.model.*
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ScheduledMaintenanceRepositoryTest {
    private val source = mockk<MaintenanceRemoteDataSource>()
    private val repository = ScheduledMaintenanceRepositoryImpl(source)
    private val key = "39ed4115-f349-4f49-a3f1-9b73e75a91c9"
    private val dto = MaintenanceDto(30, 10, 22, "Barrera", "Lubricar", "", "2026-12-31", 7,
        "PENDING", 2, 100, null, false)
    private val details = MaintenanceDetails(22, " Lubricar ", "", "2026-12-31", "7")
    @Test fun creationSendsServerEquipmentAndStableRequestKey() = runTest {
        coEvery { source.create("token", 10, any()) } returns dto
        assertEquals(30L, repository.create("token", 10, details, key).remoteId)
        coVerify(exactly = 1) { source.create("token", 10, match { it.clientKey == key && it.serviceId == 22L && it.revision == null && it.title == "Lubricar" }) }
    }
    @Test fun updateUsesOriginalRevision() = runTest {
        coEvery { source.list("token", 10) } returns listOf(dto)
        coEvery { source.update("token", 10, 30, any()) } returns dto.copy(revision = 3)
        val original = repository.list("token", 10).single()
        assertEquals(3L, repository.update("token", original, details).revision)
        coVerify { source.update("token", 10, 30, match { it.revision == 2L && it.clientKey == null }) }
    }
    @Test fun rejectsWrongParkingAndDuplicateResponse() = runTest {
        coEvery { source.list("token", 10) } returns listOf(dto.copy(parkingId = 11))
        assertTrue(runCatching { repository.list("token", 10) }.isFailure)
        coEvery { source.list("token", 10) } returns listOf(dto, dto)
        assertTrue(runCatching { repository.list("token", 10) }.isFailure)
    }
    @Test fun invalidDetailsDoNotSendPost() = runTest {
        assertTrue(runCatching { repository.create("token", 10, details.copy(remoteEquipmentId = -22), key) }.isFailure)
        coVerify(exactly = 0) { source.create(any(), any(), any()) }
    }
    @Test fun completeForwardsRevisionAndAction() = runTest {
        coEvery { source.list("token", 10) } returns listOf(dto.copy(status = "IN_PROGRESS"))
        coEvery { source.transition("token", 10, 30, "complete", 2) } returns dto.copy(status = "COMPLETED", revision = 3)
        repository.act("token", repository.list("token", 10).single(), MaintenanceAction.COMPLETE)
        coVerify(exactly = 1) { source.transition("token", 10, 30, "complete", 2) }
    }
    @Test fun archiveForwardsRevisionWithoutPhysicalLocalDelete() = runTest {
        coEvery { source.list("token", 10) } returns listOf(dto)
        coEvery { source.archive("token", 10, 30, 2) } just Runs
        repository.act("token", repository.list("token", 10).single(), MaintenanceAction.ARCHIVE)
        coVerify(exactly = 1) { source.archive("token", 10, 30, 2) }
    }
}
