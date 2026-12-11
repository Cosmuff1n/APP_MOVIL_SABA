package com.example.appsaba.ui.navigation

import com.example.appsaba.domain.model.AppRole

/** Política de presentación. Spring Security conserva la autorización de la API. */
internal enum class MainSection { HOME, INCIDENTS, GUIDES, MAINTENANCE, ALL_DATA }

internal object ProfileUiPolicy {
    fun sections(role: AppRole): List<MainSection> = when (role) {
        AppRole.ADMIN -> listOf(
            MainSection.HOME,
            MainSection.INCIDENTS,
            MainSection.GUIDES,
            MainSection.MAINTENANCE,
            MainSection.ALL_DATA
        )

        AppRole.PARKING_LEADER -> listOf(
            MainSection.HOME,
            MainSection.INCIDENTS,
            MainSection.GUIDES,
            MainSection.MAINTENANCE
        )

        AppRole.MAINTENANCE_TEAM -> listOf(
            MainSection.HOME,
            MainSection.MAINTENANCE,
            MainSection.INCIDENTS,
            MainSection.GUIDES
        )

        AppRole.CUSTOMER, AppRole.UNASSIGNED -> listOf(MainSection.HOME)
    }

    fun allows(role: AppRole, section: MainSection): Boolean = section in sections(role)

    fun canManageParkings(role: AppRole): Boolean = role == AppRole.ADMIN

    fun isWorker(role: AppRole): Boolean = role == AppRole.ADMIN ||
            role == AppRole.PARKING_LEADER || role == AppRole.MAINTENANCE_TEAM

    fun label(role: AppRole): String = when (role) {
        AppRole.ADMIN -> "Administración"
        AppRole.PARKING_LEADER -> "Jefatura de estacionamiento"
        AppRole.MAINTENANCE_TEAM -> "Equipo de mantenimiento"
        AppRole.CUSTOMER -> "Cliente"
        AppRole.UNASSIGNED -> "Sin perfil asignado"
    }
}
