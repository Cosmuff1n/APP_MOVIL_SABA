@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
package com.example.appsaba.ui.incidents

import android.content.Context
import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.model.RemoteIncidentReport
import com.example.appsaba.domain.repository.EquipmentRepository
import com.example.appsaba.domain.repository.IncidentRepository
import com.example.appsaba.domain.repository.ParkingRepository
import com.example.appsaba.domain.repository.ServiceRepository
import com.example.appsaba.testing.MainDispatcherRule
import io.mockk.*
import java.io.IOException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RemoteIncidentViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val parkings = mockk<ParkingRepository>(relaxed = true)
    private val services = mockk<ServiceRepository>(relaxed = true)
    private val repository = mockk<IncidentRepository>(relaxed = true)
    private val equipmentRepository = mockk<EquipmentRepository>(relaxed = true)
    private val remoteParking = Parking(id = -51, name = "Centro", address = "A", remoteId = 50)
    private val remoteEquipment = RemoteEquipment(8, 50, "Barrera", "Entrada", "", "operativo", null, 1, 100)
    private val draft = IncidentReportDraft(serviceId = 8, failure = "Motor", description = "No abre")

    private fun createViewModel(): IncidentViewModel {
        every { parkings.observeAll() } returns flowOf(emptyList())
        every { parkings.observeRemote() } returns flowOf(listOf(remoteParking))
        every { services.observeByParking(any()) } returns flowOf(emptyList())
        every { repository.observeByParking(any()) } returns flowOf(emptyList())
        coEvery { repository.listRemote(any()) } returns emptyList()
        coEvery { equipmentRepository.list("token", 50) } returns listOf(remoteEquipment)
        return IncidentViewModel(parkings, services, repository, mockk<Context>(relaxed = true), equipmentRepository)
    }

    private fun saved(report: RemoteIncidentReport) = Incident(remoteId = 99, ticketCode = report.ticketCode,
        parkingId = report.parkingId, serviceId = report.serviceId, reporterName = report.reporterName,
        failureType = report.failureType, description = report.description, status = report.status)

    @Test fun remoteReportUpdatesHistoryAndClosesSheetWithoutRoomWrite() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.selectParking(-51)
        viewModel.setRemoteToken("token")
        runCurrent()
        assertTrue(viewModel.uiState.value.canReportRemote)
        viewModel.openSheet(); runCurrent()
        viewModel.changeReportDraft(draft); runCurrent()
        coEvery { repository.createRemoteReport("token", any()) } coAnswers { saved(secondArg()) }
        viewModel.submitRemoteReport(); runCurrent()
        assertFalse(viewModel.uiState.value.isReportSheetVisible)
        assertEquals(99L, viewModel.uiState.value.incidents.single().remoteId)
        coVerify(exactly = 1) { repository.createRemoteReport("token", match { it.parkingId == 50L && it.serviceId == 8L }) }
        coVerify(exactly = 0) { repository.insert(any()) }
        viewModel.setRemoteToken(null)
    }

    @Test fun uncertainReportRetryKeepsExactTicketCodeAndPayload() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.selectParking(-51); viewModel.setRemoteToken("token"); runCurrent()
        viewModel.openSheet(); runCurrent(); viewModel.changeReportDraft(draft); runCurrent()
        val attempts = mutableListOf<RemoteIncidentReport>()
        coEvery { repository.createRemoteReport("token", capture(attempts)) } coAnswers {
            if (attempts.size == 1) throw IOException("lost response")
            saved(secondArg())
        }
        viewModel.submitRemoteReport(); runCurrent()
        assertTrue(viewModel.uiState.value.remoteReportUncertain)
        assertTrue(viewModel.uiState.value.isReportSheetVisible)
        viewModel.changeReportDraft(draft.copy(description = "changed"))
        viewModel.submitRemoteReport(); runCurrent()
        assertEquals(2, attempts.size)
        assertEquals(attempts[0], attempts[1])
        assertFalse(viewModel.uiState.value.isReportSheetVisible)
        viewModel.setRemoteToken(null)
    }

    @Test fun equipmentOutsideCatalogNeverSubmits() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        viewModel.selectParking(-51); viewModel.setRemoteToken("token"); runCurrent()
        viewModel.openSheet(); runCurrent(); viewModel.changeReportDraft(draft.copy(serviceId = 999)); runCurrent()
        viewModel.submitRemoteReport(); runCurrent()
        coVerify(exactly = 0) { repository.createRemoteReport(any(), any()) }
        assertTrue(viewModel.uiState.value.isReportSheetVisible)
        viewModel.setRemoteToken(null)
    }
}
