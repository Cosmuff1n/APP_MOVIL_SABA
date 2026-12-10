package com.example.appsaba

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.appsaba.core.jwt.JwtDecoder
import com.example.appsaba.domain.model.AppRole
import com.example.appsaba.ui.common.SabaDataScreen
import com.example.appsaba.ui.guides.GuidesScreen
import com.example.appsaba.ui.home.HomeScreen
import com.example.appsaba.ui.incidents.IncidentScreen
import com.example.appsaba.ui.maintenance.MaintenanceScreen

private enum class MainSection { HOME, INCIDENTS, GUIDES, MAINTENANCE, ALL_DATA }

private data class MainTab(
    val label: String,
    val section: MainSection,
    val icon: ImageVector
)

private val allTabs = listOf(
    MainTab("Inicio", MainSection.HOME, Icons.Default.Home),
    MainTab("Incidencias", MainSection.INCIDENTS, Icons.Default.Warning),
    MainTab("Guías", MainSection.GUIDES, Icons.Default.Info),
    MainTab("Mantenimiento", MainSection.MAINTENANCE, Icons.Default.Build)
)

@Composable
fun AppNavigation(accessToken: String, cognitoAccessToken: String? = null, onLogout: () -> Unit) {
    val sessionUser = remember(accessToken) { JwtDecoder.decode(accessToken).getOrNull() }
    val activeRole = remember(sessionUser) {
        AppRole.fromKey(sessionUser?.roles?.firstOrNull())
    }

    val visibleTabs = remember(activeRole) {
        when (activeRole) {
            AppRole.ADMIN, AppRole.PARKING_LEADER -> allTabs
            AppRole.MAINTENANCE_TEAM -> allTabs.filter { it.section == MainSection.HOME || it.section == MainSection.INCIDENTS || it.section == MainSection.MAINTENANCE }
        }
    }

    val initialSection = MainSection.HOME
    var currentSection by rememberSaveable { mutableStateOf(initialSection) }
    var dataInitialTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            if (currentSection != MainSection.ALL_DATA) {
                NavigationBar {
                    visibleTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentSection == tab.section,
                            onClick = { currentSection = tab.section },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentSection) {
                MainSection.HOME -> HomeScreen(
                    accessToken = accessToken,
                    cognitoAccessToken = cognitoAccessToken,
                    userRole = activeRole,
                    onLogout = onLogout,
                    onOpenLocalData = { dataInitialTab = 0; currentSection = MainSection.ALL_DATA },
                    onOpenGuides = { currentSection = MainSection.GUIDES },
                    onReportIncident = { currentSection = MainSection.INCIDENTS }
                )
                MainSection.INCIDENTS -> IncidentScreen(
                    cognitoAccessToken = cognitoAccessToken,
                    userRole = activeRole,
                    onLogout = onLogout
                )
                MainSection.GUIDES -> GuidesScreen()
                MainSection.MAINTENANCE -> MaintenanceScreen(
                    userRole = activeRole,
                    onLogout = onLogout,
                    onManageEquipment = { dataInitialTab = 1; currentSection = MainSection.ALL_DATA }
                )
                MainSection.ALL_DATA -> SabaDataScreen(
                    onBack = {
                        currentSection = if (activeRole == AppRole.MAINTENANCE_TEAM) MainSection.INCIDENTS else MainSection.HOME
                    },
                    initialTab = dataInitialTab,
                    onLogout = onLogout
                )
            }
        }
    }
}
