package com.example.appsaba.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.appsaba.domain.model.AppRole
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.Service
import com.example.appsaba.domain.model.SessionUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    accessToken: String,
    cognitoAccessToken: String? = null,
    userRole: AppRole = AppRole.ADMIN,
    onLogout: () -> Unit = {},
    onOpenLocalData: () -> Unit = {},
    onOpenGuides: () -> Unit = {},
    onReportIncident: () -> Unit = {}
) {
    val viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(accessToken) { viewModel.setSessionToken(accessToken) }
    HomeContent(
        state = state,
        cognitoAccessToken = cognitoAccessToken,
        userRole = userRole,
        parkings = state.parkings,
        selectedParkingId = state.selectedParkingId,
        services = state.services,
        onSelectParking = viewModel::selectParking,
        onLogout = onLogout,
        onOpenLocalData = onOpenLocalData,
        onOpenGuides = onOpenGuides,
        onReportIncident = onReportIncident
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    cognitoAccessToken: String? = null,
    userRole: AppRole = AppRole.ADMIN,
    parkings: List<Parking> = emptyList(),
    selectedParkingId: Long? = null,
    services: List<Service> = emptyList(),
    onSelectParking: (Long) -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenLocalData: () -> Unit = {},
    onOpenGuides: () -> Unit = {},
    onReportIncident: () -> Unit = {}
) {
    var detail by remember { mutableStateOf<Service?>(null) }
    val parking = parkings.firstOrNull { it.id == selectedParkingId }
    val ownServices = services.filter { it.parkingId == selectedParkingId }
    val tokenType = if (cognitoAccessToken != null) "Cognito OAuth2" else "Local Session"

    val welcomeMessage = when (userRole) {
        AppRole.MAINTENANCE_TEAM -> "Bienvenido jefe de mantenimiento"
        AppRole.PARKING_LEADER -> "Bienvenido jefe de estacionamiento"
        AppRole.ADMIN -> "Bienvenido administrador"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                welcomeMessage,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                Spacer(Modifier.width(4.dp))
                Text("Cerrar sesión")
            }
        }

        Text(
            "Estado operacional",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        if (parkings.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                parkings.forEach { p ->
                    FilterChip(
                        selected = p.id == selectedParkingId,
                        onClick = { onSelectParking(p.id) },
                        label = { Text(p.name) }
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Resumen general",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Equipos Operativos", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${ownServices.count { it.status == "operativo" }}/${ownServices.size}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text("Incidencias Activas", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${state.activeIncidentsCount}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Column {
                        Text("Mant. Programados", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${state.scheduledMaintenancesCount}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (parking == null) {
            EmptyState(onOpenLocalData)
        } else {
            ParkingStatusCard(parking, ownServices, onServiceClick = { detail = it })
            Button(
                onClick = onReportIncident,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reportar falla crítica")
            }
        }

        QuickActionsCard(
            userRole = userRole,
            onOpenLocalData = onOpenLocalData,
            onOpenGuides = onOpenGuides
        )

        Ec2ParkingsSection(accessToken = cognitoAccessToken)

        SessionCard(
            user = state.user,
            tokenType = tokenType,
            onLogout = onLogout
        )
    }

    detail?.let { service ->
        ServiceDetailDialog(
            service = service,
            parkingName = parking?.name ?: "",
            onDismiss = { detail = null },
            onOpenGuides = onOpenGuides,
            onReportIncident = onReportIncident
        )
    }
}

@Composable
private fun EmptyState(onOpenLocalData: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Aún no hay estacionamientos registrados.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Usa el panel de datos locales de Room para crear estacionamientos y vincular sus equipos.",
                style = MaterialTheme.typography.bodySmall
            )
            Button(onClick = onOpenLocalData) {
                Text("Administrar datos locales")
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
    val statusSummary = when {
        services.isEmpty() -> "Sin servicios registrados"
        services.any { it.status == "fuera-servicio" } -> "Con servicios fuera de servicio"
        services.any { it.status == "degradado" } -> "Con servicios degradados"
        else -> "Todo operativo"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        parking.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${parking.commune} · ${parking.address}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                StatusBadge(
                    total = parking.totalSpaces,
                    free = parking.freeSpaces
                )
            }

            Text(
                statusSummary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    services.any { it.status == "fuera-servicio" } -> MaterialTheme.colorScheme.error
                    services.any { it.status == "degradado" } -> Color(0xFFF59E0B)
                    else -> Color(0xFF10B981)
                }
            )

            Text(
                "Capacidad: ${parking.freeSpaces} libres de ${parking.totalSpaces}",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                "Servicios tecnológicos del estacionamiento",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (services.isEmpty()) {
                Text(
                    "No hay equipos asociados a este estacionamiento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    services.forEach { s ->
                        ServiceItem(service = s, onClick = { onServiceClick(s) })
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(total: Int, free: Int) {
    val ratio = if (total > 0) free.toFloat() / total else 0f
    val (color, label) = when {
        ratio < 0.1f -> MaterialTheme.colorScheme.error to "Crítico"
        ratio < 0.3f -> Color(0xFFF59E0B) to "Alerta"
        else -> Color(0xFF10B981) to "Normal"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ServiceItem(service: Service, onClick: () -> Unit) {
    val (icon, color) = when (service.status) {
        "operativo" -> Icons.Default.CheckCircle to Color(0xFF10B981)
        "degradado" -> Icons.Default.Warning to Color(0xFFF59E0B)
        else -> Icons.Default.Cancel to MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    service.name,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    service.type,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                service.status.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun QuickActionsCard(
    userRole: AppRole = AppRole.ADMIN,
    onOpenLocalData: () -> Unit,
    onOpenGuides: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Acciones rápidas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (userRole == AppRole.ADMIN) {
                    OutlinedButton(
                        onClick = onOpenLocalData,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Datos locales")
                    }
                }
                OutlinedButton(
                    onClick = onOpenGuides,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Guías")
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    user: SessionUser?,
    tokenType: String,
    onLogout: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Información de sesión",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text("Tipo de autenticación: $tokenType", style = MaterialTheme.typography.bodySmall)

            if (user != null) {
                if (user.rut.isNotBlank()) Text("RUT / Usuario: ${user.rut}", style = MaterialTheme.typography.bodySmall)
                if (user.roles.isNotEmpty()) Text("Roles JWT: ${user.roles.joinToString()}", style = MaterialTheme.typography.bodySmall)
                if (user.exp > 0) {
                    val expDate = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date(user.exp * 1000))
                    Text("Expira: $expDate (${user.secondsRemaining}s)", style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Text("Modo invitado / Token genérico", style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = onLogout,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Text("Cerrar sesión")
            }
        }
    }
}

@Composable
private fun ServiceDetailDialog(
    service: Service,
    parkingName: String,
    onDismiss: () -> Unit,
    onOpenGuides: () -> Unit = {},
    onReportIncident: () -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(service.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Estacionamiento: $parkingName", fontWeight = FontWeight.SemiBold)
                Text("Tipo: ${service.type}")
                Text("Detalle: ${service.detail.ifBlank { "Sin detalle" }}")
                Text("Estado: ${service.status.replaceFirstChar { it.uppercase() }}")
                if (!service.problem.isNullOrBlank()) {
                    Text("Problema reportado: ${service.problem}", color = MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onDismiss(); onOpenGuides() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver procedimiento de primera respuesta")
                }
                Button(
                    onClick = { onDismiss(); onReportIncident() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reportar incidencia")
                }
                OutlinedButton(
                    onClick = { onDismiss(); onOpenGuides() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Contactar SAU")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
