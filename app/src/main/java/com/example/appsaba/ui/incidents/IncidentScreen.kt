package com.example.appsaba.ui.incidents

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appsaba.domain.model.AppRole
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.Service
import com.example.appsaba.ui.theme.AppSabaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val BluePrimary = Color(0xFF0B6FB8)
internal val BlueDark = Color(0xFF0A5A94)
internal val BlueSoft = Color(0xFFEAF4FB)
internal val BlueBorder = Color(0xFFBFDDF1)
internal val ScreenBg = Color(0xFFF5F7FA)
internal val TextDark = Color(0xFF111827)
internal val TextMuted = Color(0xFF6B7280)
internal val FieldBorder = Color(0xFFE5E7EB)
internal val DangerDot = Color(0xFFEF4444)
internal val WarnDot = Color(0xFFF59E0B)
internal val WarnBg = Color(0xFFFFFBEB)
internal val WarnBorder = Color(0xFFFDE68A)
internal val SuccessGreen = Color(0xFF10B981)
internal val SuccessBg = Color(0xFFECFDF5)

@Composable
fun IncidentScreen(
    cognitoAccessToken: String? = null,
    userRole: AppRole = AppRole.ADMIN,
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val model: IncidentViewModel = viewModel()
    val uiState by model.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(cognitoAccessToken) { model.setRemoteToken(cognitoAccessToken) }
    val parkings = uiState.parkings
    val selectedId = uiState.selectedParkingId
    val allServices = uiState.services
    val allIncidents = uiState.incidents
    val feedback = uiState.feedback
    val busy = uiState.busy || uiState.remoteBusy
    val showSheet = uiState.isReportSheetVisible

    LaunchedEffect(parkings, selectedId) {
        val valid = selectedId?.takeIf { id -> parkings.any { it.id == id } }
        val target = valid ?: parkings.firstOrNull()?.id
        if (target != null && target != selectedId) model.selectParking(target)
    }
    LaunchedEffect(feedback) {
        feedback?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            model.feedbackShown()
        }
    }
    val selected = parkings.firstOrNull { it.id == selectedId }
    val services = allServices.filter { it.parkingId == selectedId }
    val incidents = allIncidents
    val incidentByTicketId = incidents.associateBy { incident ->
        incident.remoteId?.let { "remote:$it" } ?: incident.id.toString()
    }
    val tickets = incidents.map { incident ->
        Ticket(
            id = incident.remoteId?.let { "remote:$it" } ?: incident.id.toString(),
            equipo = if (incident.remoteId != null) "Servicio remoto #${incident.serviceId}"
            else services.firstOrNull { it.id == incident.serviceId }?.name
                ?: "Equipo #${incident.serviceId}",
            tipoFalla = incident.failureType,
            estado = when (incident.status) {
                "fuera-servicio" -> EstadoEquipo.FUERA_DE_SERVICIO
                "degradado" -> EstadoEquipo.DEGRADADO
                else -> EstadoEquipo.FUNCIONAL
            },
            observaciones = incident.description,
            activo = !incident.isResolved,
            isRemote = incident.remoteId != null,
            resolvedByName = incident.resolvedByName,
            resolutionDescription = incident.resolutionDescription,
            resolvedAt = incident.resolvedAt
        )
    }
    IncidentsContent(
        userRole = userRole,
        onLogout = onLogout,
        tickets = tickets,
        showSheet = showSheet,
        onOpenSheet = model::openSheet,
        onCloseSheet = model::closeSheet,
        onCreateTicket = { ticket ->
            model.reportIncident(
                selectedId,
                services.firstOrNull { it.id == ticket.id.toLongOrNull() }?.id,
                ticket.tipoFalla,
                ticket.observaciones,
                when (ticket.estado) {
                    EstadoEquipo.FUERA_DE_SERVICIO -> "fuera-servicio"
                    else -> "degradado"
                },
                ""
            )
            model.closeSheet()
        },
        parkings = parkings,
        selectedParkingId = selectedId,
        services = services,
        onSelectParking = { model.selectParking(it) },
        onResolveTicket = { ticket, resolver, solution ->
            incidentByTicketId[ticket.id]?.let {
                model.resolveIncident(it, resolver, solution)
            }
        },
        onDeleteTicket = { ticket ->
            incidentByTicketId[ticket.id]?.let(model::deleteIncident)
        },
        busy = busy,
        parkingName = selected?.name ?: "SIN ESTACIONAMIENTO",
        remoteAvailable = uiState.remoteAvailable,
        remoteBusy = uiState.remoteBusy,
        remoteFeedback = uiState.remoteFeedback,
        onRefreshRemote = model::refreshRemote,
        allowLocalReport = selected?.remoteId == null
    )
}

@Composable
internal fun IncidentsContent(
    userRole: AppRole = AppRole.ADMIN,
    onLogout: () -> Unit = {},
    tickets: List<Ticket>,
    showSheet: Boolean,
    onOpenSheet: () -> Unit,
    onCloseSheet: () -> Unit,
    onCreateTicket: (Ticket) -> Unit,
    parkings: List<Parking> = emptyList(),
    selectedParkingId: Long? = null,
    services: List<Service> = emptyList(),
    onSelectParking: (Long) -> Unit = {},
    onResolveTicket: (Ticket, String, String) -> Unit = { _, _, _ -> },
    onDeleteTicket: (Ticket) -> Unit = {},
    busy: Boolean = false,
    parkingName: String = "PARKING PLAZA ITALIA",
    remoteAvailable: Boolean = false,
    remoteBusy: Boolean = false,
    remoteFeedback: String? = null,
    onRefreshRemote: () -> Unit = {},
    allowLocalReport: Boolean = true
) {
    val activos = tickets.count { it.activo }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { IncidentsHeader(parkingName, userRole, onLogout) }
        if (parkings.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    parkings.forEach { parking ->
                        FilterChip(
                            selected = selectedParkingId == parking.id,
                            onClick = { onSelectParking(parking.id) },
                            label = { Text(parking.name) }
                        )
                    }
                }
            }
        }
        if (remoteAvailable) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "BFF · Consulta integrada",
                        color = TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onRefreshRemote, enabled = !remoteBusy) {
                        Text(if (remoteBusy) "Consultando..." else "Actualizar")
                    }
                }
                remoteFeedback?.let { Text(it, fontSize = 12.sp, color = TextMuted) }
            }
        }
        item { OperationalBanner(activos) }

        if (allowLocalReport && (userRole == AppRole.ADMIN || userRole == AppRole.PARKING_LEADER)) {
            item { ReportButton(onClick = onOpenSheet) }
        }

        item {
            Column {
                Text(
                    "HISTORIAL DEL EQUIPO",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Todos los tickets",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
            }
        }

        if (tickets.isEmpty()) {
            item { EmptyState() }
        } else {
            items(tickets, key = { it.id }) { ticket ->
                TicketItem(
                    userRole = userRole,
                    ticket = ticket,
                    onResolve = onResolveTicket,
                    onDelete = onDeleteTicket,
                    busy = busy
                )
            }
        }
    }

    if (showSheet) {
        ReportIncidentSheet(
            onDismiss = onCloseSheet,
            onSubmit = onCreateTicket,
            services = services
        )
    }
}

@Composable
private fun IncidentsHeader(parkingName: String, userRole: AppRole, onLogout: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                parkingName.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = BluePrimary,
                letterSpacing = 1.sp
            )
            Text(
                "Incidencias (${userRole.label})",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, FieldBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Notifications, "Notificaciones", tint = TextDark)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(DangerDot)
            )
        }

        Spacer(Modifier.width(8.dp))

        IconButton(onClick = onLogout) {
            Icon(
                Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = "Cerrar sesión",
                tint = DangerDot
            )
        }
    }
}

@Composable
private fun OperationalBanner(activas: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(BlueDark, BluePrimary)))
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "SEGUIMIENTO OPERACIONAL",
                    color = Color(0xFF9AD7FF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Incidencias del parking",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Consulta tickets activos y reparaciones completadas.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.15f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "$activas",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "ACTIVAS",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ReportButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BlueSoft)
            .border(1.dp, BlueBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BluePrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color.White)
        }

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                "Reportar incidencia",
                fontWeight = FontWeight.SemiBold,
                color = BlueDark,
                fontSize = 14.sp
            )
            Text(
                "Registra una nueva falla operacional",
                fontSize = 11.sp,
                color = TextMuted
            )
        }

        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = BlueDark)
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(BorderStroke(1.dp, FieldBorder), RoundedCornerShape(20.dp))
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(SuccessBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = SuccessGreen)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Sin tickets registrados",
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = TextDark
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Las nuevas incidencias aparecerán aquí para su seguimiento.",
            fontSize = 11.sp,
            color = TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TicketItem(
    userRole: AppRole = AppRole.ADMIN,
    ticket: Ticket,
    onResolve: (Ticket, String, String) -> Unit,
    onDelete: (Ticket) -> Unit,
    busy: Boolean
) {
    var showResolve by remember(ticket.id) { mutableStateOf(false) }
    var showDelete by remember(ticket.id) { mutableStateOf(false) }
    var resolver by remember(ticket.id) { mutableStateOf("") }
    var solution by remember(ticket.id) { mutableStateOf("") }

    val dotColor = if (!ticket.activo) SuccessGreen else when (ticket.estado) {
        EstadoEquipo.FUNCIONAL -> SuccessGreen
        EstadoEquipo.DEGRADADO -> WarnDot
        EstadoEquipo.FUERA_DE_SERVICIO -> DangerDot
    }
    val estadoTexto = if (!ticket.activo) "Resuelto" else when (ticket.estado) {
        EstadoEquipo.FUNCIONAL -> "Funcional"
        EstadoEquipo.DEGRADADO -> "Degradado"
        EstadoEquipo.FUERA_DE_SERVICIO -> "Fuera de servicio"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    ticket.equipo,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    modifier = Modifier.weight(1f)
                )
                Text(estadoTexto, fontSize = 11.sp, color = TextMuted)
            }
            Spacer(Modifier.height(4.dp))
            Text(ticket.tipoFalla, color = TextMuted, fontSize = 13.sp)
            if (ticket.observaciones.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(ticket.observaciones, fontSize = 13.sp, color = TextDark)
            }

            if (!ticket.activo) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SuccessBg)
                        .padding(8.dp)
                ) {
                    Column {
                        val dateFormatted = ticket.resolvedAt?.let {
                            SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(it))
                        } ?: "Fecha desconocida"
                        Text(
                            "Resuelto por: ${ticket.resolvedByName.orEmpty().ifBlank { "Técnico de Mantenimiento" }} ($dateFormatted)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                        if (!ticket.resolutionDescription.isNullOrBlank()) {
                            Text(
                                "Solución: ${ticket.resolutionDescription}",
                                fontSize = 11.sp,
                                color = TextDark
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ticket.activo && (userRole == AppRole.ADMIN || userRole == AppRole.MAINTENANCE_TEAM)) {
                    TextButton(enabled = !busy, onClick = { showResolve = true }) {
                        Text("Resolver con horario")
                    }
                }
                if (!ticket.isRemote && userRole == AppRole.ADMIN) {
                    TextButton(enabled = !busy, onClick = { showDelete = true }) {
                        Text("Eliminar ticket", color = DangerDot)
                    }
                }
            }
        }
    }
    if (showResolve) {
        AlertDialog(
            onDismissRequest = { showResolve = false },
            title = { Text("Resolver incidencia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Hora de resolución: ${SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale.getDefault()).format(Date())}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BluePrimary
                    )
                    OutlinedTextField(
                        value = resolver,
                        onValueChange = { resolver = it },
                        label = { Text("Técnico responsable") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = solution,
                        onValueChange = { if (it.length <= 300) solution = it },
                        label = { Text("Detalle de la solución (máx. 300 caracteres)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !busy && resolver.isNotBlank() && solution.isNotBlank(),
                    onClick = {
                        onResolve(ticket, resolver, solution)
                        showResolve = false
                    }
                ) { Text("Marcar Resuelto") }
            },
            dismissButton = { TextButton(onClick = { showResolve = false }) { Text("Cancelar") } }
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Eliminar ticket") },
            text = { Text("¿Eliminar este ticket guardado en Room?") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    onDelete(ticket)
                    showDelete = false
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancelar") } }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun IncidentsContentPreview() {
    AppSabaTheme {
        IncidentsContent(
            tickets = listOf(
                Ticket(
                    id = "1",
                    equipo = "Barrera de entrada #1",
                    tipoFalla = "No lee tarjetas RFID",
                    estado = EstadoEquipo.DEGRADADO,
                    observaciones = "Revisar antena y cableado",
                    activo = true
                )
            ),
            showSheet = false,
            onOpenSheet = {},
            onCloseSheet = {},
            onCreateTicket = {}
        )
    }
}
