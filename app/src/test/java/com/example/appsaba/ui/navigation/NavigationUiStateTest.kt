package com.example.appsaba.ui.navigation

import com.example.appsaba.domain.model.AppRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationUiStateTest {
    @Test fun customerCannotNavigateToInternalSections() {
        val state = NavigationUiState(role = AppRole.CUSTOMER)
        assertEquals(state, state.navigate(MainSection.INCIDENTS))
        assertEquals(state, state.navigate(MainSection.ALL_DATA, 1))
        assertFalse(state.showBottomBar)
    }

    @Test fun adminCanOpenDataWithRequestedTab() {
        val state = NavigationUiState(role = AppRole.ADMIN).navigate(MainSection.ALL_DATA, 1)
        assertEquals(MainSection.ALL_DATA, state.visibleSection)
        assertEquals(1, state.dataInitialTab)
        assertFalse(state.showBottomBar)
        assertTrue(state.canManageEquipment)
    }

    @Test fun workerCanNavigateToMaintenanceButNotAdministration() {
        val state = NavigationUiState(role = AppRole.MAINTENANCE_TEAM).navigate(MainSection.MAINTENANCE)
        assertEquals(MainSection.MAINTENANCE, state.visibleSection)
        assertTrue(state.showBottomBar)
        assertEquals(state, state.navigate(MainSection.ALL_DATA))
        assertFalse(state.canManageEquipment)
    }

    @Test fun losingRoleReturnsToHome() {
        val state = NavigationUiState(role = AppRole.ADMIN)
            .navigate(MainSection.ALL_DATA, 1).withRole(AppRole.UNASSIGNED)
        assertEquals(MainSection.HOME, state.currentSection)
        assertEquals(MainSection.HOME, state.visibleSection)
        assertFalse(state.showBottomBar)
    }

    @Test fun workerTabOrderIsPreserved() {
        val state = NavigationUiState(role = AppRole.MAINTENANCE_TEAM)
        assertEquals(MainSection.MAINTENANCE, state.sections[1])
    }

    @Test fun newSessionStartsAtHomeWithoutPreviousTab() {
        val state = NavigationUiState(role = AppRole.CUSTOMER, sessionRevision = 2)
        assertEquals(MainSection.HOME, state.visibleSection)
        assertEquals(0, state.dataInitialTab)
    }
}
