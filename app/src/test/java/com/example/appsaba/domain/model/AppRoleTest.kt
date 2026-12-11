package com.example.appsaba.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppRoleTest {

    @Test
    fun recognizesCustomerRole() {
        val groups = listOf("CUSTOMER")
        assertEquals(AppRole.CUSTOMER, AppRole.fromGroups(groups))
    }

    @Test
    fun recognizesAdministratorRole() {
        val groups = listOf("ADMIN")
        assertEquals(AppRole.ADMIN, AppRole.fromGroups(groups))
    }

    @Test
    fun recognizesParkingLeaderRole() {
        val groups = listOf("PARKING_LEADER")
        assertEquals(AppRole.PARKING_LEADER, AppRole.fromGroups(groups))
    }

    @Test
    fun recognizesMaintenanceTeamRole() {
        val groups = listOf("MAINTENANCE_TEAM")
        assertEquals(AppRole.MAINTENANCE_TEAM, AppRole.fromGroups(groups))
    }

    @Test
    fun rejectsEmptyGroups() {
        assertEquals(AppRole.UNASSIGNED, AppRole.fromGroups(emptyList()))
    }

    @Test
    fun rejectsUnknownRole() {
        val groups = listOf("UNKNOWN")
        assertEquals(AppRole.UNASSIGNED, AppRole.fromGroups(groups))
    }

    @Test
    fun rejectsAmbiguousRoles() {
        val groups = listOf("CUSTOMER", "ADMIN")
        assertEquals(AppRole.UNASSIGNED, AppRole.fromGroups(groups))
    }
}
