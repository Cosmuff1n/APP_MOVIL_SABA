package com.example.appsaba.ui.scheduledmaintenance

import com.example.appsaba.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class ScheduledMaintenanceUiStateTest {
    private val parking = EquipmentParking(10, "Centro", true)
    private val equipment = RemoteEquipment(22, 10, "Barrera", "Entrada", "", "operativo", null, 0, 100)
    private val item = RemoteMaintenance(30, 10, 22, "Barrera", "Lubricar", "", "2026-12-31", 7,
        MaintenanceStatus.PENDING, 0, 100, null, false)
    private val details = MaintenanceDetails(22, "Lubricar", "", "2026-12-31", "7")
    private fun state(role: AppRole, item: RemoteMaintenance = this.item) = ScheduledMaintenanceUiState(
        role = role, parkings = listOf(parking), selectedParkingId = 10, equipment = listOf(equipment),
        items = listOf(item), catalogLoaded = true)
    @Test fun invalidDatesAndLeapYears() {
        assertNotNull(details.copy(scheduledDate = "2026-02-29").validationError)
        assertNull(details.copy(scheduledDate = "2028-02-29").validationError)
        assertNotNull(details.copy(scheduledDate = "12/31/2026").validationError)
    }
    @Test fun acceptsOnceAndBoundedRecurrenceOnly() {
        assertNull(details.copy(intervalDays = "0").validationError)
        assertNull(details.copy(intervalDays = "365").validationError)
        assertNotNull(details.copy(intervalDays = "366").validationError)
        assertNotNull(details.copy(intervalDays = "-1").validationError)
    }
    @Test fun rejectsBlankTitleAndLocalEquipmentId() {
        assertNotNull(details.copy(title = "   ").validationError)
        assertNotNull(details.copy(remoteEquipmentId = -22).validationError)
    }
    @Test fun adminCanPlanAndArchive() {
        val ui = state(AppRole.ADMIN)
        assertTrue(ui.canCreate)
        assertTrue(ui.allowsEdit(item))
        assertEquals(listOf(MaintenanceAction.START, MaintenanceAction.CANCEL, MaintenanceAction.ARCHIVE), ui.allowedActions(item))
    }
    @Test fun leaderCanPlanButNotArchive() {
        val ui = state(AppRole.PARKING_LEADER)
        assertTrue(ui.validDraft(MaintenanceDraft(10, details = details)))
        assertFalse(MaintenanceAction.ARCHIVE in ui.allowedActions(item))
    }
    @Test fun technicianCanOnlyExecute() {
        val ui = state(AppRole.MAINTENANCE_TEAM)
        assertFalse(ui.canCreate)
        assertFalse(ui.allowsEdit(item))
        assertEquals(listOf(MaintenanceAction.START), ui.allowedActions(item))
        val started = item.copy(status = MaintenanceStatus.IN_PROGRESS)
        assertEquals(listOf(MaintenanceAction.COMPLETE), state(AppRole.MAINTENANCE_TEAM, started).allowedActions(started))
    }
    @Test fun deniesCustomerAndUnassigned() {
        for (role in listOf(AppRole.CUSTOMER, AppRole.UNASSIGNED)) {
            assertFalse(state(role).canRead)
            assertTrue(state(role).allowedActions(item).isEmpty())
        }
    }
    @Test fun retiredEquipmentCannotStartButCanBeCancelled() {
        val retired = item.copy(equipmentRetired = true)
        assertEquals(listOf(MaintenanceAction.CANCEL, MaintenanceAction.ARCHIVE), state(AppRole.ADMIN, retired).allowedActions(retired))
    }
    @Test fun completedRecordIsReadOnlyAndFilterWorks() {
        val done = item.copy(status = MaintenanceStatus.COMPLETED)
        val ui = state(AppRole.ADMIN, done)
        assertFalse(ui.allowsEdit(done)); assertTrue(ui.allowedActions(done).isEmpty())
        assertTrue(ui.copy(statusFilter = MaintenanceStatus.PENDING).visibleItems.isEmpty())
    }
    @Test fun rejectsWrongParkingAndStaleCatalog() {
        val ui = state(AppRole.ADMIN)
        assertFalse(ui.validDraft(MaintenanceDraft(10, details = details.copy(remoteEquipmentId = 999))))
        assertFalse(ui.validDraft(MaintenanceDraft(11, details = details)))
        assertFalse(ui.copy(requiresRefresh = true).validDraft(MaintenanceDraft(10, details = details)))
        assertTrue(ui.copy(catalogLoaded = false).allowedActions(item).isEmpty())
    }
}
