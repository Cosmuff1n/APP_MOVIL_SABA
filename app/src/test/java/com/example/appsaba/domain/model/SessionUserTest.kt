package com.example.appsaba.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionUserTest {
    private fun cognitoUser(vararg groups: String) = SessionUser(
        exp = Long.MAX_VALUE,
        cognitoGroups = groups.toList(),
        tokenUse = "id"
    )

    @Test
    fun resolvesAllFourCognitoProfiles() {
        listOf(AppRole.CUSTOMER, AppRole.PARKING_LEADER,
            AppRole.MAINTENANCE_TEAM, AppRole.ADMIN).forEach { role ->
            assertEquals(role, cognitoUser(role.name).appRole)
        }
    }

    @Test
    fun localRolesDoNotGrantCognitoPrivileges() {
        val user = SessionUser(roles = listOf("ADMIN"), exp = Long.MAX_VALUE)
        assertEquals(AppRole.UNASSIGNED, user.appRole)
    }

    @Test
    fun nameDoesNotGrantPrivileges() {
        val user = cognitoUser("CUSTOMER").copy(name = "ADMIN")
        assertEquals(AppRole.CUSTOMER, user.appRole)
        assertEquals("ADMIN", user.displayName)
    }

    @Test
    fun missingOrAmbiguousGroupsAreUnassigned() {
        assertEquals(AppRole.UNASSIGNED, cognitoUser().appRole)
        assertEquals(AppRole.UNASSIGNED, cognitoUser("UNKNOWN").appRole)
        assertEquals(AppRole.UNASSIGNED, cognitoUser("ADMIN", "CUSTOMER").appRole)
    }

    @Test
    fun expiredSessionDoesNotResolvePrivilegedRole() {
        assertEquals(AppRole.UNASSIGNED, cognitoUser("ADMIN").copy(exp = 0).appRole)
    }

    @Test
    fun accessTokenIsNotUsedAsIdentityToken() {
        assertEquals(AppRole.UNASSIGNED, cognitoUser("ADMIN").copy(tokenUse = "access").appRole)
    }

    @Test
    fun displayNameFallsBackToExistingIdentity() {
        assertEquals("Charlie", SessionUser(rut = "correo", name = "Charlie").displayName)
        assertEquals("correo", SessionUser(rut = "correo").displayName)
        assertEquals("Usuario", SessionUser().displayName)
    }
}
