package com.example.appsaba.ui.equipment

import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.EquipmentParking
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.data.mapper.toEquipment
import com.example.appsaba.data.mapper.toEquipmentRequest
import com.example.appsaba.data.remote.dto.EquipmentDto
import org.junit.Assert.*
import org.junit.Test

class EquipmentUiStateTest {
    private val details = EquipmentDetails("Barrera A", "Barrera")
    private val item = RemoteEquipment(8, 50, "Barrera", "Barrera", "", "operativo", null, 2, 1000)
    @Test fun onlyAdminCanCreateForSelectedRemoteParking() {
        val state = EquipmentUiState(parkings = listOf(EquipmentParking(50, "Centro", true)), selectedRemoteParkingId = 50)
        assertFalse(state.canCreate)
        assertTrue(state.copy(canManage = true).canCreate)
        assertFalse(state.copy(canManage = true, busy = true).canCreate)
    }
    @Test fun rejectsMissingRemoteIdentity() {
        assertFalse(EquipmentDraft(0, details = details).isValid)
    }
    @Test fun editingCannotMoveEquipmentBetweenParkings() {
        assertFalse(EquipmentDraft(51, item, details).isValid)
        assertTrue(EquipmentDraft(50, item, details).isValid)
    }
    @Test fun selectingAnotherParkingClearsOldEquipmentAndDraft() {
        val state = EquipmentUiState(selectedRemoteParkingId = 50, equipment = listOf(item),
            draft = EquipmentDraft(50, item, details), pendingRetirement = item)
        val changed = state.withParking(51)
        assertEquals(51L, changed.selectedRemoteParkingId)
        assertTrue(changed.equipment.isEmpty())
        assertNull(changed.draft)
        assertNull(changed.pendingRetirement)
    }
    @Test fun rejectsUnknownStatusAndBlankName() {
        assertNotNull(details.copy(status = "inventado").validationError)
        assertNotNull(details.copy(name = " ").validationError)
    }
    @Test fun updatePreservesRevisionAndNormalizesText() {
        val request = details.copy(name = " Equipo ", problem = "Anterior").toEquipmentRequest(2)
        assertEquals("Equipo", request.name)
        assertEquals(2L, request.revision)
        assertNull(request.problem)
    }
    @Test fun serverResponseCannotInjectEquipmentFromDifferentParking() {
        val dto = EquipmentDto(8, 51, "Equipo", "Barrera", "", "operativo", null, 0, 1000)
        assertTrue(runCatching { dto.toEquipment(50) }.isFailure)
        assertEquals(8L, dto.toEquipment(51).remoteId)
    }
    @Test fun serverResponseMustHaveRevision() {
        val dto = EquipmentDto(8, 50, "Equipo", "Barrera", "", "operativo", null, null, 1000)
        assertTrue(runCatching { dto.toEquipment(50) }.isFailure)
    }
}
