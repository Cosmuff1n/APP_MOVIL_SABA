@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
package com.example.appsaba.ui.scheduledmaintenance

import com.example.appsaba.domain.model.*
import com.example.appsaba.domain.repository.EquipmentRepository
import com.example.appsaba.domain.repository.ScheduledMaintenanceRepository
import com.example.appsaba.testing.MainDispatcherRule
import io.mockk.*
import java.io.IOException
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ScheduledMaintenanceViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repository = mockk<ScheduledMaintenanceRepository>()
    private val equipmentRepository = mockk<EquipmentRepository>()
    private val equipment = RemoteEquipment(22, 10, "Barrera", "Entrada", "", "operativo", null, 0, 100)
    private val pending = RemoteMaintenance(30, 10, 22, "Barrera", "Lubricar", "", "2026-12-31", 7,
        MaintenanceStatus.PENDING, 0, 100, null, false)
    private fun model(): ScheduledMaintenanceViewModel {
        coEvery { equipmentRepository.listParkings("token") } returns listOf(EquipmentParking(10, "Centro", true))
        coEvery { equipmentRepository.list("token", 10) } returns listOf(equipment)
        coEvery { repository.list("token", 10) } returns listOf(pending)
        return ScheduledMaintenanceViewModel(repository, equipmentRepository)
    }
    @Test fun plannerCreatesThenRefreshes() = runTest {
        val model = model()
        model.bindSession("token", AppRole.PARKING_LEADER); runCurrent()
        model.beginCreate(); model.changeDetails(MaintenanceDetails(22, "Lubricar", "", "2026-12-31", "7"))
        coEvery { repository.create("token", 10, any(), any()) } returns pending
        model.save(); runCurrent()
        assertNull(model.uiState.value.draft)
        assertEquals(listOf(pending), model.uiState.value.items)
        coVerify(exactly = 2) { repository.list("token", 10) }
        model.clearSession()
    }
    @Test fun technicianCannotCreateOrArchiveButCanStart() = runTest {
        val model = model()
        model.bindSession("token", AppRole.MAINTENANCE_TEAM); runCurrent()
        model.beginCreate(); model.requestAction(pending, MaintenanceAction.ARCHIVE)
        assertNull(model.uiState.value.draft); assertNull(model.uiState.value.confirmation)
        coEvery { repository.act("token", pending, MaintenanceAction.START) } just Runs
        model.requestAction(pending, MaintenanceAction.START); model.confirmAction(); runCurrent()
        coVerify(exactly = 1) { repository.act("token", pending, MaintenanceAction.START) }
        model.clearSession()
    }
    @Test fun failedWriteBlocksRepeatedSubmissionAndSessionClearRemovesData() = runTest {
        val model = model()
        model.bindSession("token", AppRole.ADMIN); runCurrent()
        model.beginCreate(); model.changeDetails(MaintenanceDetails(22, "Lubricar", "", "2026-12-31", "7"))
        coEvery { repository.create("token", 10, any(), any()) } throws IOException("lost")
        model.save(); runCurrent(); model.save(); runCurrent()
        assertTrue(model.uiState.value.requiresRefresh)
        coVerify(exactly = 1) { repository.create(any(), any(), any(), any()) }
        model.clearSession()
        assertTrue(model.uiState.value.items.isEmpty())
        assertEquals(AppRole.UNASSIGNED, model.uiState.value.role)
    }
}
