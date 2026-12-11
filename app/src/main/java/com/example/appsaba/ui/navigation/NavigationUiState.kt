package com.example.appsaba.ui.navigation

import com.example.appsaba.domain.model.AppRole

/** Estado de presentación. No concede permisos sobre la API. */
internal data class NavigationUiState(
    val role: AppRole = AppRole.UNASSIGNED,
    val currentSection: MainSection = MainSection.HOME,
    val dataInitialTab: Int = 0,
    val sessionRevision: Long = 0L
) {
    val visibleSection: MainSection
        get() = currentSection.takeIf { ProfileUiPolicy.allows(role, it) } ?: MainSection.HOME

    val sections: List<MainSection>
        get() = ProfileUiPolicy.sections(role)

    val showBottomBar: Boolean
        get() = visibleSection != MainSection.ALL_DATA && ProfileUiPolicy.isWorker(role)

    val canManageEquipment: Boolean
        get() = ProfileUiPolicy.canManageParkings(role)

    fun withRole(updatedRole: AppRole): NavigationUiState = copy(
        role = updatedRole,
        currentSection = currentSection.takeIf { ProfileUiPolicy.allows(updatedRole, it) }
            ?: MainSection.HOME
    )

    fun navigate(destination: MainSection, initialTab: Int = 0): NavigationUiState {
        if (!ProfileUiPolicy.allows(role, destination)) return this
        return copy(
            currentSection = destination,
            dataInitialTab = if (destination == MainSection.ALL_DATA) initialTab else dataInitialTab
        )
    }
}
