package com.example.appsaba.ui.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.appsaba.ui.common.SabaDataScreen
import com.example.appsaba.ui.guides.GuidesScreen
import com.example.appsaba.ui.home.HomeScreen
import com.example.appsaba.ui.incidents.IncidentScreen
import com.example.appsaba.ui.equipment.EquipmentMaintenancePanel

import androidx.lifecycle.viewmodel.compose.viewModel

private data class MainTab(val label: String, val icon: ImageVector)

private val mainTabs = mapOf(
    MainSection.HOME to MainTab("Inicio", Icons.Default.Home),
    MainSection.INCIDENTS to MainTab("Incidencias", Icons.Default.Warning),
    MainSection.GUIDES to MainTab("Guías", Icons.Default.Info),
    MainSection.MAINTENANCE to MainTab("Mantención", Icons.Default.Build)
)

@Composable
internal fun NavigationScreen(
    accessToken: String,
    cognitoAccessToken: String? = null,
    onLogout: () -> Unit
) {
    val navigationViewModel: NavigationViewModel = viewModel()
    val state = navigationViewModel.uiState.collectAsState().value

    // MainActivity entrega el ID token en accessToken por compatibilidad histórica.
    DisposableEffect(navigationViewModel, accessToken, cognitoAccessToken) {
        navigationViewModel.bindSession(accessToken, cognitoAccessToken)
        onDispose { navigationViewModel.clearSession() }
    }

    // No mostrar permisos de la sesión anterior durante el cambio de cuenta.
    if (!navigationViewModel.isCurrentSession(
            accessToken,
            cognitoAccessToken,
            state.sessionRevision
        )
    ) return

    Scaffold(bottomBar = {
        if (state.showBottomBar) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                val orderedSections = listOf(
                    MainSection.HOME,
                    MainSection.MAINTENANCE,
                    MainSection.INCIDENTS,
                    MainSection.GUIDES
                )
                orderedSections.filter { it in state.sections }.forEach { section ->
                    mainTabs[section]?.let { tab ->
                        NavigationBarItem(
                            selected = state.visibleSection == section,
                            onClick = { navigationViewModel.navigate(section) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    }) { innerPadding ->
        Box(Modifier
            .fillMaxSize()
            .padding(innerPadding)) {
            when (state.visibleSection) {
                MainSection.HOME -> HomeScreen(
                    accessToken = accessToken,
                    cognitoAccessToken = cognitoAccessToken,
                    onLogout = onLogout,
                    onOpenLocalData = { navigationViewModel.navigate(MainSection.ALL_DATA) },
                    onOpenGuides = { navigationViewModel.navigate(MainSection.GUIDES) },
                    onReportIncident = { navigationViewModel.navigate(MainSection.INCIDENTS) },
                    userRole = state.role,
                    onOpenMaintenance = { navigationViewModel.navigate(MainSection.MAINTENANCE) }
                )

                MainSection.INCIDENTS -> IncidentScreen(
                    cognitoAccessToken = cognitoAccessToken,
                    idToken = accessToken
                )

                MainSection.GUIDES -> GuidesScreen()
                MainSection.MAINTENANCE -> EquipmentMaintenancePanel(
                    cognitoAccessToken = cognitoAccessToken,
                    canManageEquipment = state.canManageEquipment,
                    onManageEquipment = { navigationViewModel.navigate(MainSection.ALL_DATA, 1) },
                    role = state.role
                )

                MainSection.ALL_DATA -> SabaDataScreen(
                    onBack = { navigationViewModel.navigate(MainSection.HOME) },
                    initialTab = state.dataInitialTab,
                    onLogout = onLogout
                )
            }
        }
    }
}
