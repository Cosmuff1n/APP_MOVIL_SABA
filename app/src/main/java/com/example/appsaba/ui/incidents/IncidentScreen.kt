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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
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
import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.Service
import com.example.appsaba.ui.components.ConfirmDelete
import com.example.appsaba.ui.components.RecordCard
import com.example.appsaba.ui.theme.AppSabaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// colores

internal val BluePrimary = Color(0xFF0B6FB8)
internal val BlueDark = Color(0xFF0A5A94)
internal val BlueSoft = Color(0xFFEAF4FB)
internal val BlueBorder = Color(0xFFBFDDF1)
internal val ScreenBg = Color(0xFFF5F7FA)
internal val TextDark = Color(0xFF111827)
internal val TextMuted = Color(0xFF6B7280)
internal val FieldBorder = Color(0xFFD9E2EC)
internal val WarnBg = Color(0xFFFFF6DD)
internal val WarnBorder = Color(0xFFF2B01E)
internal val WarnDot = Color(0xFFF2B01E)
internal val DangerDot = Color(0xFFE5484D)
internal val SuccessGreen = Color(0xFF1E9E6A)
internal val SuccessBg = Color(0xFFE6F6EF)

// Presentación del módulo de incidencias; las operaciones pertenecen al ViewModel.
@Composable
fun IncidentScreen(cognitoAccessToken: String? = null, idToken: String? = null) {
    val context = LocalContext.current
    val model: IncidentViewModel = viewModel()
    val uiState by model.uiState.collectAsStateWithLifecycle()
    DisposableEffect(cognitoAccessToken, idToken) {
        model.bindRemoteSession(cognitoAccessToken, idToken)
        onDispose { model.setRemoteToken(null) }
    }
    val parkings = uiState.parkings
    val selectedId = uiState.selectedParkingId
    val allServices = uiState.services
    val feedback = uiState.feedback
    val busy = uiState.busy || uiState.remoteBusy
    val showSheet = uiState.isReportSheetVisible

    // Elegir un parking real y no mostrar datos cruzados cuando cambie.
    LaunchedEffect(parkings, selectedId, uiState.remoteBusy, uiState.remoteReportUncertain) {
        val valid = selectedId?.takeIf { id -> parkings.any { it.id == id } }
        val target = valid ?: parkings.firstOrNull()?.id
        if (target != selectedId) model.selectParking(target)
    }
    LaunchedEffect(feedback) {
        feedback?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            model.feedbackShown()
        }
    }
    val selected = parkings.firstOrNull { it.id == selectedId }
    val services = allServices.filter { it.parkingId == selectedId }
    val incidentByTicketId = uiState.incidentByTicketId
    val tickets = uiState.tickets
    IncidentsContent(
        tickets = tickets,
        showSheet = showSheet,
        onOpenSheet = model::openSheet,
        onCloseSheet = model::closeSheet,
        onCreateTicket = { ticket ->
            if (uiState.remoteReportCode != null || selected?.remoteId != null) model.submitRemoteReport() else {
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
            }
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
        allowLocalReport = selected?.remoteId == null,
        onEditTicket = { ticket -> incidentByTicketId[ticket.id]?.let(model::beginRemoteEdit) },
        reportDraft = uiState.reportDraft,
        onReportDraftChange = model::changeReportDraft,
        remoteSessionAvailable = !cognitoAccessToken.isNullOrBlank(),
        remoteCatalog = if (uiState.remoteReportCode != null || selected?.remoteId != null) uiState.remoteCatalog else null,
        canReportRemote = uiState.canReportRemote,
        remoteReportUncertain = uiState.remoteReportUncertain,
        onAbandonRemoteReport = model::abandonRemoteReport
    )
    uiState.editDraft?.let { draft ->
        IncidentEditDialog(
            draft = draft,
            busy = uiState.remoteBusy,
            feedback = uiState.remoteFeedback,
            onChange = model::changeRemoteEdit,
            onSave = model::saveRemoteEdit,
            onDismiss = model::cancelRemoteEdit
        )
    }
}

@Composable
internal fun IncidentsContent(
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
    allowLocalReport: Boolean = true,
    onEditTicket: ((Ticket) -> Unit)? = null,
    reportDraft: IncidentReportDraft? = null,
    onReportDraftChange: ((IncidentReportDraft) -> Unit)? = null,
    remoteSessionAvailable: Boolean = false,
    remoteCatalog: RemoteIncidentCatalog? = null,
    canReportRemote: Boolean = false,
    remoteReportUncertain: Boolean = false,
    onAbandonRemoteReport: () -> Unit = {}
) {
    val activos = tickets.count { it.activo }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ScreenBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { IncidentsHeader(parkingName) }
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
        if (remoteAvailable || remoteSessionAvailable) {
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
        if (allowLocalReport || canReportRemote) {
            item { ReportButton(onClick = onOpenSheet) }
        } else {
            item {
                Text(
                    when {
                        remoteCatalog?.loading == true -> "Consultando equipos del servidor..."
                        remoteCatalog?.error != null -> remoteCatalog.error
                        !remoteAvailable -> "Inicia sesión con Cognito para reportar en la nube."
                        else -> "No hay equipos disponibles en el catálogo remoto. Registra uno en Mantención y actualiza."
                    },
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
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
                    ticket = ticket,
                    onResolve = onResolveTicket,
                    onDelete = onDeleteTicket,
                    busy = busy,
                    onEdit = onEditTicket
                )
            }
        }
    }

    // Formulario de reporte del mismo módulo.
    if (showSheet) {
        ReportIncidentSheet(
            onDismiss = onCloseSheet,
            onSubmit = onCreateTicket,
            services = services,
            draft = reportDraft,
            onDraftChange = onReportDraftChange,
            remoteEquipment = remoteCatalog?.equipment,
            busy = busy,
            remoteFeedback = remoteFeedback,
            uncertain = remoteReportUncertain,
            onAbandon = onAbandonRemoteReport
        )
    }
}

@Composable
private fun IncidentsHeader(parkingName: String) {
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
                "Incidencias",
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
        }

        // Campana de notificaciones con punto rojo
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

        // Avatar con iniciales (luego vendrá del usuario de Cognito)
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(BluePrimary),
            contentAlignment = Alignment.Center
        ) {
            Text("CD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
    ticket: Ticket,
    onResolve: (Ticket, String, String) -> Unit,
    onDelete: (Ticket) -> Unit,
    busy: Boolean,
    onEdit: ((Ticket) -> Unit)? = null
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
            // Misma acción de resolver; el ViewModel decide Room o BFF según remoteId.
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ticket.activo) {
                    if (ticket.isRemote && onEdit != null) {
                        TextButton(enabled = !busy, onClick = { onEdit(ticket) }) {
                            Text("Editar ticket")
                        }
                    }
                    TextButton(enabled = !busy, onClick = { showResolve = true }) {
                        Text("Resolver")
                    }
                }
                if (!ticket.isRemote) {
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
                    OutlinedTextField(
                        value = resolver,
                        onValueChange = { resolver = it },
                        label = { Text("Quién resolvió") }
                    )
                    OutlinedTextField(
                        value = solution,
                        onValueChange = { if (it.length <= 300) solution = it },
                        label = { Text("Qué hizo (máx. 300 caracteres)") }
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
                ) { Text("Guardar resolución") }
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

@Composable
internal fun IncidentsAdminScreen(
    incidents: List<Incident>, services: List<Service>,
    parkingId: Long?, busy: Boolean, model: IncidentViewModel
) {
    var serviceId by remember(parkingId) { mutableStateOf<Long?>(null) }
    var failure by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var reporter by remember { mutableStateOf("") }
    var severity by remember { mutableStateOf("degradado") }
    var resolving by remember { mutableStateOf<Incident?>(null) }
    var resolver by remember { mutableStateOf("") }
    var solution by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Incident?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("3. Incidencias", style = MaterialTheme.typography.titleLarge)
        if (parkingId == null) {
            Text("Primero debes crear un estacionamiento.")
        } else if (services.isEmpty()) {
            Text("Este estacionamiento no tiene equipos. Crea uno en Equipos.")
        } else {
            Text("Reportar una falla", style = MaterialTheme.typography.titleMedium)
            Text("Equipo: ${services.find { it.id == serviceId }?.name ?: "Elige uno"}")
            services.forEach { service ->
                FilterChip(
                    selected = serviceId == service.id, onClick = { serviceId = service.id },
                    label = { Text(service.name) })
            }
            OutlinedTextField(
                value = failure, onValueChange = { failure = it },
                label = { Text("Tipo de falla") }, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description, onValueChange = { description = it },
                label = { Text("Descripción (máx. 240 caracteres)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2
            )
            OutlinedTextField(
                value = reporter,
                onValueChange = { reporter = it },
                label = { Text("Nombre de quien reporta (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Gravedad:")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("degradado", "fuera-servicio").forEach { status ->
                    FilterChip(
                        selected = severity == status, onClick = { severity = status },
                        label = { Text(status) })
                }
            }
            Button(enabled = !busy, onClick = {
                model.reportIncident(parkingId, serviceId, failure, description, severity, reporter)
            }) { Text("Registrar ticket local") }
        }
        Text(
            "Historial: ${incidents.size} · Abiertas: ${incidents.count { !it.isResolved }}",
            style = MaterialTheme.typography.titleMedium
        )
        if (incidents.isEmpty()) Text("Aún no hay incidencias registradas.")
        incidents.forEach { incident ->
            RecordCard("${incident.ticketCode} · ${if (incident.isResolved) "Resuelto" else "Abierto"}") {
                Text("Equipo: ${services.find { it.id == incident.serviceId }?.name ?: incident.serviceId}")
                Text("${incident.failureType} · ${incident.status}")
                Text(incident.description)
                Text(
                    "Reportó: ${incident.reporterName.ifBlank { "No indicado" }} · ${
                        localTime(
                            incident.reportedAt
                        )
                    }"
                )
                if (incident.isResolved) {
                    Text("Resuelto por: ${incident.resolvedByName.orEmpty()}")
                    Text(incident.resolutionDescription.orEmpty())
                } else {
                    if (resolving?.id == incident.id) {
                        OutlinedTextField(
                            value = resolver, onValueChange = { resolver = it },
                            label = { Text("Quién resolvió") }, modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = solution,
                            onValueChange = { solution = it },
                            label = { Text("Qué hizo (máx. 300)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(enabled = !busy, onClick = {
                                model.resolveIncident(incident, resolver, solution)
                            }) { Text("Guardar resolución") }
                            TextButton(onClick = { resolving = null }) { Text("Cancelar") }
                        }
                    } else {
                        Button(onClick = {
                            resolving = incident; resolver = ""; solution = ""
                        }) { Text("Resolver") }
                    }
                }
                if (incident.remoteId == null) {
                    TextButton(
                        enabled = !busy,
                        onClick = { pendingDelete = incident }) { Text("Eliminar ticket") }
                }
            }
        }
    }
    pendingDelete?.let { incident ->
        ConfirmDelete(
            "el ticket '${incident.ticketCode}'",
            onConfirm = { pendingDelete = null; model.deleteIncident(incident) },
            onCancel = { pendingDelete = null })
    }
}

private fun localTime(epochMillis: Long): String =
    SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.getDefault()).format(Date(epochMillis))

private val fallas = listOf(
    "Falla en cajero automático",
    "Barrera no abre",
    "Sensor defectuoso",
    "Otro"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportIncidentSheet(
    onDismiss: () -> Unit,
    onSubmit: (Ticket) -> Unit,
    services: List<Service> = emptyList(),
    draft: IncidentReportDraft? = null,
    onDraftChange: ((IncidentReportDraft) -> Unit)? = null,
    remoteEquipment: List<RemoteEquipment>? = null,
    busy: Boolean = false,
    remoteFeedback: String? = null,
    uncertain: Boolean = false,
    onAbandon: () -> Unit = {}
) {
    var standaloneDraft by remember { mutableStateOf(IncidentReportDraft()) }
    val currentDraft = draft ?: standaloneDraft
    fun change(next: IncidentReportDraft) {
        if (busy || uncertain) return
        if (onDraftChange != null) onDraftChange(next) else standaloneDraft = next
    }
    val isRemoteReport = remoteEquipment != null
    val choices = if (isRemoteReport) remoteEquipment.orEmpty().map { it.remoteId to it.name }
        else services.map { it.id to it.name }
    val selectedServiceId = currentDraft.serviceId
    LaunchedEffect(choices, selectedServiceId, busy, uncertain) {
        if (!uncertain && choices.none { it.first == selectedServiceId }) {
            val firstId = choices.firstOrNull()?.first
            if (firstId != selectedServiceId) change(currentDraft.copy(serviceId = firstId))
        }
    }
    val equipo = choices.firstOrNull { it.first == selectedServiceId }
    val falla = currentDraft.failure
    val estado = currentDraft.severity
    val obs = currentDraft.description

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Encabezado
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "NUEVA INCIDENCIA",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Reportar un incidente",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ScreenBg)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                }
            }

            FormField("Equipo afectado") {
                if (choices.isEmpty()) {
                    Text(if (isRemoteReport) "No hay equipos remotos disponibles." else
                        "No hay equipos en este parking. Agrégalos en Administrar datos locales.", color = TextMuted)
                } else {
                    val labels = choices.map { "${it.second} (#${it.first})" }
                    val selectedLabel = equipo?.let { "${it.second} (#${it.first})" }.orEmpty()
                    SimpleDropdown(labels, selectedLabel) { label ->
                        change(currentDraft.copy(serviceId = choices.firstOrNull {
                            "${it.second} (#${it.first})" == label
                        }?.first))
                    }
                }
            }

            FormField("Tipo de falla") {
                SimpleDropdown(fallas, falla) { change(currentDraft.copy(failure = it)) }
            }

            FormField("Estado") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatusCard(
                        title = "Degradado",
                        subtitle = "Operación parcial",
                        dot = WarnDot,
                        selectedBg = WarnBg,
                        selectedBorder = WarnBorder,
                        selected = estado == EstadoEquipo.DEGRADADO,
                        modifier = Modifier.weight(1f)
                    ) { change(currentDraft.copy(severity = EstadoEquipo.DEGRADADO)) }

                    StatusCard(
                        title = "Fuera de servicio",
                        subtitle = "Fuera de servicio",
                        dot = DangerDot,
                        selectedBg = Color(0xFFFFF0F0),
                        selectedBorder = DangerDot,
                        selected = estado == EstadoEquipo.FUERA_DE_SERVICIO,
                        modifier = Modifier.weight(1f)
                    ) { change(currentDraft.copy(severity = EstadoEquipo.FUERA_DE_SERVICIO)) }
                }
            }

            FormField("Observaciones") {
                OutlinedTextField(
                    value = obs,
                    onValueChange = { if (it.length <= 240) change(currentDraft.copy(description = it)) },
                    placeholder = { Text("Describe qué ocurrió, síntomas observados y contexto…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    shape = RoundedCornerShape(14.dp),
                    supportingText = {
                        Text(
                            "${obs.length}/240",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    }
                )
            }

            if (!isRemoteReport) FormField("Evidencia mediante fotografía o video (Opcional)") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(BorderStroke(1.dp, BlueBorder), RoundedCornerShape(16.dp))
                        .clickable { /* TODO: cámara / galería */ }
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = BlueDark)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Agregar fotografía o video",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        "Opcional · Captura o selecciona desde la galería",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }

            InfoCard("Registro automático", if (isRemoteReport) "Ticket guardado en PostgreSQL mediante BFF" else "Ticket generado y guardado en Room (SQLite)")
            InfoCard(
                "Historial de incidencias",
                if (isRemoteReport) "El reporte se incorpora al historial del servidor. Adjuntos remotos aún no disponibles."
                else "Al publicar, la incidencia se mostrará en el historial local."
            )
            if (isRemoteReport) remoteFeedback?.let { Text(it, color = TextMuted) }
            if (uncertain) {
                Text("No se confirmó el resultado. Reintenta el mismo ticket o consulta el historial antes de iniciar otro.", color = TextMuted)
                TextButton(onClick = onAbandon, enabled = !busy) { Text("Cerrar y consultar historial") }
            }

            Button(
                onClick = {
                    onSubmit(
                        Ticket(
                            id = selectedServiceId?.toString().orEmpty(),
                            equipo = equipo?.second.orEmpty(),
                            tipoFalla = falla,
                            estado = estado,
                            observaciones = obs
                        )
                    )
                },
                enabled = !busy && (uncertain || (equipo != null && currentDraft.isValid)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BluePrimary)
            ) {
                Text(if (busy) "Guardando..." else if (uncertain) "Reintentar mismo ticket" else "Publicar incidencia", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FormField(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdown(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusCard(
    title: String,
    subtitle: String,
    dot: Color,
    selectedBg: Color,
    selectedBorder: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) selectedBg else ScreenBg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) selectedBorder else FieldBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            Spacer(Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
        }
        Text(subtitle, fontSize = 10.sp, color = TextMuted)
    }
}

@Composable
private fun InfoCard(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BlueSoft)
            .padding(14.dp)
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Text(detail, fontSize = 11.sp, color = TextMuted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncidentEditDialog(
    draft: IncidentEditDraft,
    busy: Boolean,
    feedback: String?,
    onChange: (IncidentEditDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Editar incidencia") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(draft.incident.ticketCode, color = TextMuted)
                OutlinedTextField(
                    value = draft.failure,
                    onValueChange = { onChange(draft.copy(failure = it)) },
                    enabled = !busy,
                    label = { Text("Tipo de falla") },
                    supportingText = { Text("${draft.failure.length}/120") }
                )
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { onChange(draft.copy(description = it)) },
                    enabled = !busy,
                    label = { Text("Observaciones") },
                    supportingText = { Text("${draft.description.length}/240") },
                    minLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("degradado", "fuera-servicio").forEach { severity ->
                        FilterChip(
                            selected = draft.status == severity,
                            onClick = { onChange(draft.copy(status = severity)) },
                            enabled = !busy,
                            label = { Text(if (severity == "degradado") "Degradado" else "Fuera de servicio") }
                        )
                    }
                }
                feedback?.let { Text(it, color = TextMuted) }
            }
        },
        confirmButton = {
            Button(enabled = !busy && draft.isValid, onClick = onSave) {
                Text(if (busy) "Guardando..." else "Guardar en BFF")
            }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancelar") } }
    )
}
