package com.example.appsaba.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.appsaba.domain.model.AppRole
import com.example.appsaba.core.jwt.JwtDecoder
import com.example.appsaba.ui.navigation.ProfileUiPolicy
import com.example.appsaba.domain.model.SessionUser
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.Service
import com.example.appsaba.ui.theme.AppSabaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.platform.LocalInspectionMode

@Composable
fun HomeScreen(
    accessToken: String,
    cognitoAccessToken: String? = null,
    onLogout: () -> Unit = {},
    onOpenLocalData: () -> Unit = {},
    onOpenGuides: () -> Unit = {},
    onReportIncident: () -> Unit = {},
    userRole: AppRole = AppRole.UNASSIGNED,
    onOpenMaintenance: () -> Unit = {}
) {
    val viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(accessToken) { viewModel.setSessionToken(accessToken) }
    val currentUser = remember(accessToken) { JwtDecoder.decode(accessToken).getOrNull() }
    HomeContent(
        state = state.copy(user = currentUser),
        cognitoAccessToken = cognitoAccessToken,
        parkings = state.parkings,
        selectedParkingId = state.selectedParkingId,
        services = state.services,
        onSelectParking = viewModel::selectParking,
        onLogout = onLogout,
        onOpenLocalData = onOpenLocalData,
        onOpenGuides = onOpenGuides,
        onReportIncident = onReportIncident,
        userRole = userRole,
        onOpenMaintenance = onOpenMaintenance
    )

}

@Composable
fun HomeContent(
    state: HomeUiState,
    cognitoAccessToken: String? = null,
    parkings: List<Parking> = emptyList(),
    selectedParkingId: Long? = null,
    services: List<Service> = emptyList(),
    onSelectParking: (Long) -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenLocalData: () -> Unit = {},
    onOpenGuides: () -> Unit = {},
    onReportIncident: () -> Unit = {},
    userRole: AppRole = state.user?.appRole ?: AppRole.UNASSIGNED,
    onOpenMaintenance: () -> Unit = {}
) {
    var detail by remember(userRole, state.user?.sub) { mutableStateOf<Service?>(null) }
    val parking = parkings.firstOrNull { it.id == selectedParkingId }
    val ownServices = services.filter { it.parkingId == selectedParkingId }
    val canManage = ProfileUiPolicy.canManageParkings(userRole)
    val worker = ProfileUiPolicy.isWorker(userRole)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ProfileWelcome(state.user?.displayName ?: "Usuario", userRole, onLogout)
        when {
            userRole == AppRole.UNASSIGNED -> {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Acceso pendiente", style = MaterialTheme.typography.titleMedium)
                        Text("Inicia sesión con una cuenta Cognito que tenga un grupo de SABA válido.")
                        if (state.user?.isExpired == true) Text(
                            "Sesión expirada.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            userRole == AppRole.CUSTOMER -> {
                Text(
                    "Estacionamientos",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Consulta el estado y la capacidad registrada de los estacionamientos.",
                    style = MaterialTheme.typography.bodyMedium
                )
                AmazonExtra(cognitoAccessToken, canManage = false)
            }

            worker -> {
                Text(
                    "Estado operacional",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (parkings.size > 1) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        parkings.forEach { item ->
                            FilterChip(
                                selected = item.id == selectedParkingId,
                                onClick = { onSelectParking(item.id) }, label = { Text(item.name) })
                        }
                    }
                }
                OperationalSummary(ownServices)
                if (parking == null) {
                    EmptyState(onOpenLocalData, canManage)
                } else {
                    ParkingStatusCard(parking, ownServices, onServiceClick = { detail = it })
                    Button(
                        onClick = onReportIncident, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Reportar falla crítica")
                    }
                }
                QuickActionsCard(
                    userRole,
                    onOpenLocalData,
                    onOpenGuides,
                    onReportIncident,
                    onOpenMaintenance
                )
                AmazonExtra(cognitoAccessToken, canManage)
            }
        }
        SessionCard(state, onOpenLocalData, onLogout, canManage)
    }

    if (worker) detail?.let { service ->
        ServiceDetailDialog(
            service = service, onDismiss = { detail = null },
            onProcedure = { detail = null; onOpenGuides() },
            onReport = { detail = null; onReportIncident() },
            onContactSau = { detail = null; onOpenGuides() })
    }
}

@Composable
private fun ProfileWelcome(name: String, role: AppRole, onLogout: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "SABA · ${ProfileUiPolicy.label(role)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Bienvenido, $name", style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                when (role) {
                    AppRole.ADMIN -> "Administración de estacionamientos y operación"
                    AppRole.PARKING_LEADER -> "Supervisión del estado operacional"
                    AppRole.MAINTENANCE_TEAM -> "Monitoreo y atención de equipos"
                    AppRole.CUSTOMER -> "Encuentra tu estacionamiento"
                    AppRole.UNASSIGNED -> "No hay permisos funcionales asignados"
                }, color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            TextButton(onClick = onLogout) { Text("Cerrar sesión") }
        }
    }
}

@Composable
private fun OperationalSummary(services: List<Service>) {
    Card(
        Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Resumen general",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Equipos del estacionamiento seleccionado · Room",
                style = MaterialTheme.typography.bodySmall
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Operativos" to services.count { it.status == "operativo" },
                    "Degradados" to services.count { it.status == "degradado" },
                    "Con fallas" to services.count { it.status == "fuera-servicio" }).forEach { (label, count) ->
                    Column(Modifier.weight(1f)) {
                        Text(
                            count.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    role: AppRole, onOpenLocalData: () -> Unit,
    onOpenGuides: () -> Unit, onReportIncident: () -> Unit, onOpenMaintenance: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Acciones rápidas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (role == AppRole.MAINTENANCE_TEAM) {
                Button(
                    onClick = onOpenMaintenance,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Revisar equipos") }
            } else {
                Button(
                    onClick = onReportIncident,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Gestionar incidencias") }
            }
            if (role == AppRole.MAINTENANCE_TEAM) {
                OutlinedButton(
                    onClick = onReportIncident,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Gestionar incidencias") }
            } else {
                OutlinedButton(
                    onClick = onOpenMaintenance,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Revisar equipos") }
            }
            OutlinedButton(
                onClick = onOpenGuides,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Consultar guías técnicas") }
            if (ProfileUiPolicy.canManageParkings(role)) {
                OutlinedButton(
                    onClick = onOpenLocalData,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Administrar datos locales (Room)") }
            }
        }
    }
}

@Composable
private fun ParkingStatusCard(
    parking: Parking,
    services: List<Service>,
    onServiceClick: (Service) -> Unit
) {
    val banner = when {
        services.any { it.status == "fuera-servicio" } -> "Con servicios fuera de servicio"
        services.any { it.status == "degradado" } -> "Con servicios degradados"
        services.isEmpty() -> "Sin servicios registrados"
        else -> "Todo operativo"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                parking.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            val location = listOf(parking.commune, parking.address).filter { it.isNotBlank() }
                .joinToString(" · ")
            if (location.isNotBlank()) Text(location, style = MaterialTheme.typography.bodySmall)
            ParkingCapacity(parking)
            Text(banner, style = MaterialTheme.typography.bodyMedium)
            services.forEach { service ->
                ServiceRow(service, onClick = { onServiceClick(service) })
            }
        }
    }
}

@Composable
private fun ServiceRow(service: Service, onClick: () -> Unit) {
    val look = statusLook(service.status)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(look.icon, contentDescription = look.label, tint = look.color)
        Spacer(Modifier.width(12.dp))
        Text(
            service.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(look.label, color = look.color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ServiceDetailDialog(
    service: Service,
    onDismiss: () -> Unit,
    onProcedure: () -> Unit,
    onReport: () -> Unit,
    onContactSau: () -> Unit
) {
    val look = statusLook(service.status)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(service.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Estado: ${look.label}", color = look.color, fontWeight = FontWeight.SemiBold)
                Text("Última actualización: ${formatTime(service.lastUpdatedAt)}")
                service.problem?.takeIf { it.isNotBlank() }?.let { Text("Problema: $it") }
                Spacer(Modifier.height(8.dp))
                Button(onClick = onProcedure, modifier = Modifier.fillMaxWidth()) {
                    Text("Ver procedimiento de primera respuesta")
                }
                OutlinedButton(
                    onClick = onReport,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Reportar incidencia") }
                OutlinedButton(
                    onClick = onContactSau,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Contactar SAU") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
private fun EmptyState(onOpenLocalData: () -> Unit, canManage: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Aún no hay estacionamientos registrados.",
                style = MaterialTheme.typography.bodyLarge
            )
            if (canManage) {
                Text("Crea uno (y sus servicios) en la sección de datos locales para ver su estado aquí.")
                Button(onClick = onOpenLocalData) { Text("Administrar datos locales") }
            } else Text("Solicita al administrador que registre el estacionamiento y sus equipos.")
        }
    }
}


@Composable
private fun SessionCard(
    state: HomeUiState,
    onOpenLocalData: () -> Unit,
    onLogout: () -> Unit,
    canManage: Boolean
) {
    var showDetails by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val user = state.user
            if (user != null) {
                Text("Usuario: ${user.displayName}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Roles: ${user.roles.joinToString()}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (canManage) TextButton(onClick = { showDetails = !showDetails }) {
                    Text(if (showDetails) "Ocultar detalles de sesión" else "Ver detalles de sesión")
                }
                if (canManage && showDetails) {
                    Text("ID (sub): ${user.sub}", style = MaterialTheme.typography.bodySmall)
                    Text("Emisor: ${user.iss}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Emitido: ${formatEpoch(user.iat)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Expira: ${formatEpoch(user.exp)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (user.isExpired) Text(
                    "Sesión expirada, vuelve a ingresar.",
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(state.decodeError ?: "Cargando sesión...")
            }
            if (canManage) OutlinedButton(
                onClick = onOpenLocalData,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Administrar datos locales (Room)")
            }
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cerrar sesión") }
        }
    }
}

private fun formatEpoch(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "-"
    return SimpleDateFormat(
        "dd-MM-yyyy HH:mm",
        Locale.getDefault()
    ).format(Date(epochSeconds * 1000))
}

/** Complemento visual, no sustituye el Home de la compañera. */
@Composable
private fun AmazonExtra(accessToken: String?, canManage: Boolean) {
    if (!LocalInspectionMode.current) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    if (canManage) "BFF · Retrofit" else "Estacionamientos registrados",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (canManage) "Estacionamientos del servidor y caché Room" else "Datos del servidor · última sincronización disponible",
                    style = MaterialTheme.typography.bodySmall
                )
                Ec2ParkingsSection(accessToken = accessToken, canManage = canManage)
            }
        }
    }
}

private data class StatusLook(val label: String, val color: Color, val icon: ImageVector)

private fun statusLook(status: String): StatusLook = when (status) {
    "operativo" -> StatusLook("Operativo", Color(0xFF2E7D32), Icons.Default.CheckCircle)
    "degradado" -> StatusLook("Degradado", Color(0xFFEF6C00), Icons.Default.Warning)
    else -> StatusLook("Fuera de servicio", Color(0xFFC62828), Icons.Default.Cancel)
}

private fun formatTime(epochMillis: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMillis))

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    val parking = Parking(
        id = 1,
        name = "Parking Plaza Italia",
        address = "Plaza Italia",
        commune = "Providencia"
    )
    AppSabaTheme {
        HomeContent(
            state = HomeUiState(
                user = SessionUser("1234567", listOf("superadmin"), "iss", "1", 0, 0)
            ),
            userRole = AppRole.ADMIN,
            parkings = listOf(parking),
            selectedParkingId = 1,
            services = listOf(
                Service(1, 1, "Barreras de entrada", "barriers"),
                Service(2, 1, "Lectura LPR", "lpr"),
                Service(3, 1, "Terminales POS", "pos"),
                Service(
                    4,
                    1,
                    "Cajero automático #2",
                    "atm",
                    status = "fuera-servicio",
                    problem = "Pantalla congelada"
                )
            )
        )
    }
}
