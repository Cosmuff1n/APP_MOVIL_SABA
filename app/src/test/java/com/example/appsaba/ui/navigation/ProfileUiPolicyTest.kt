package com.example.appsaba.ui.navigation

import com.example.appsaba.domain.model.AppRole
import org.junit.Assert.*
import org.junit.Test

class ProfileUiPolicyTest {
    @Test fun customerOnlyHasHome() {
        assertEquals(listOf(MainSection.HOME), ProfileUiPolicy.sections(AppRole.CUSTOMER))
        assertFalse(ProfileUiPolicy.canManageParkings(AppRole.CUSTOMER))
    }
    @Test fun unassignedCannotOpenInternalSections() {
        assertEquals(listOf(MainSection.HOME), ProfileUiPolicy.sections(AppRole.UNASSIGNED))
        assertFalse(ProfileUiPolicy.isWorker(AppRole.UNASSIGNED))
    }
    @Test fun adminRetainsEverySection() {
        assertEquals(MainSection.entries.toSet(), ProfileUiPolicy.sections(AppRole.ADMIN).toSet())
        assertTrue(ProfileUiPolicy.canManageParkings(AppRole.ADMIN))
    }
    @Test fun leaderCanOperateButNotOpenAdminPanel() {
        assertTrue(ProfileUiPolicy.allows(AppRole.PARKING_LEADER, MainSection.INCIDENTS))
        assertTrue(ProfileUiPolicy.allows(AppRole.PARKING_LEADER, MainSection.MAINTENANCE))
        assertTrue(ProfileUiPolicy.allows(AppRole.PARKING_LEADER, MainSection.GUIDES))
        assertFalse(ProfileUiPolicy.allows(AppRole.PARKING_LEADER, MainSection.ALL_DATA))
        assertFalse(ProfileUiPolicy.canManageParkings(AppRole.PARKING_LEADER))
    }
    @Test fun maintenancePrioritizesEquipmentAndRetainsGuides() {
        assertEquals(MainSection.MAINTENANCE, ProfileUiPolicy.sections(AppRole.MAINTENANCE_TEAM)[1])
        assertTrue(ProfileUiPolicy.allows(AppRole.MAINTENANCE_TEAM, MainSection.GUIDES))
        assertTrue(ProfileUiPolicy.allows(AppRole.MAINTENANCE_TEAM, MainSection.INCIDENTS))
        assertFalse(ProfileUiPolicy.allows(AppRole.MAINTENANCE_TEAM, MainSection.ALL_DATA))
        assertFalse(ProfileUiPolicy.canManageParkings(AppRole.MAINTENANCE_TEAM))
    }
}
