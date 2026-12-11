package com.example.appsaba.ui.scheduledmaintenance

import com.example.appsaba.ui.theme.operationalSuccessColor
import com.example.appsaba.ui.theme.operationalWarningColor
import android.app.DatePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appsaba.domain.model.*
import java.time.LocalDate

@Composable
fun ScheduledMaintenanceScreen(token: String, role: AppRole) {
    val model: ScheduledMaintenanceViewModel = viewModel()
    val state by model.uiState.collectAsStateWithLifecycle()
    DisposableEffect(model, token, role) {
        model.bindSession(token, role)
        onDispose { model.clearSession() }
    }
    if (!model.isCurrentSession(token, role) || !state.canRead) return
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "PLANIFICACIÓN OPERACIONAL",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    "Mantenimientos programados",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (state.catalogLoaded) Text(
                    "${state.items.count { it.status == MaintenanceStatus.PENDING }} pendientes · ${state.items.count { it.status == MaintenanceStatus.IN_PROGRESS }} en ejecución",
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                else Text("Consulta el calendario del servidor.", color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        OutlinedButton(
            onClick = model::refresh,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.busy
        ) { Text("Actualizar desde BFF") }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.feedback?.let {
            Text(
                it,
                color = if (state.requiresRefresh) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
        Text("Estacionamiento remoto", fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.parkings.forEach { parking ->
                FilterChip(
                    selected = parking.remoteId == state.selectedParkingId,
                    enabled = !state.busy,
                    onClick = { model.selectParking(parking.remoteId) },
                    label = { Text(parking.name) })
            }
        }
        if (state.canCreate) Button(onClick = model::beginCreate, modifier = Modifier.fillMaxWidth()) { Text("Programar mantenimiento") }
        if (state.canPlan && state.catalogLoaded && state.equipment.isEmpty()) Text("Registra un equipo en Equipos en nube antes de programar.")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.statusFilter == null,
                onClick = { model.filter(null) },
                label = { Text("Todos") })
            MaintenanceStatus.entries.forEach { status ->
                FilterChip(
                    selected = state.statusFilter == status,
                    onClick = { model.filter(status) },
                    label = { Text(status.label) })
            }
        }
        if (state.catalogLoaded && state.visibleItems.isEmpty()) Text("No hay mantenimientos para esta selección.")
        state.visibleItems.forEach { item ->
            MaintenanceCard(
                item,
                state.allowsEdit(item),
                state.allowedActions(item),
                onEdit = { model.beginEdit(item) },
                onAction = { action -> model.requestAction(item, action) })
        }
    }
    state.draft?.let { draft ->
        MaintenanceEditor(
            draft,
            state.equipment,
            state.busy || state.requiresRefresh,
            state.validDraft(draft),
            state.feedback,
            model::changeDetails,
            model::save,
            model::closeDraft
        )
    }
    state.confirmation?.let { confirmation ->
        AlertDialog(
            onDismissRequest = model::dismissAction,
            title = { Text(confirmation.action.label) },
            text = {
                Text(
                    when (confirmation.action) {
                        MaintenanceAction.ARCHIVE -> "¿Archivar ${confirmation.item.title}? Se conserva el registro en la base de datos."
                        MaintenanceAction.COMPLETE -> "¿Completar ${confirmation.item.title}? Si es recurrente y el equipo sigue activo, se creará la próxima fecha."
                        MaintenanceAction.CANCEL -> "¿Cancelar ${confirmation.item.title}? No se generarán nuevas ocurrencias."
                        MaintenanceAction.START -> "¿Iniciar ${confirmation.item.title}?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = model::confirmAction,
                    enabled = !state.busy
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(
                    onClick = model::dismissAction,
                    enabled = !state.busy
                ) { Text("Volver") }
            })
    }
}

@Composable
private fun MaintenanceCard(
    item: RemoteMaintenance, canEdit: Boolean, actions: List<MaintenanceAction>,
    onEdit: () -> Unit, onAction: (MaintenanceAction) -> Unit
) {
    val statusColor = when (item.status) {
        MaintenanceStatus.PENDING -> operationalWarningColor()
        MaintenanceStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
        MaintenanceStatus.COMPLETED -> operationalSuccessColor()
        MaintenanceStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val date = parseMaintenanceDate(item.scheduledDate)
    val overdue = date != null && date.isBefore(maintenanceToday()) && item.status in setOf(
        MaintenanceStatus.PENDING,
        MaintenanceStatus.IN_PROGRESS
    )
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                item.title,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Text(item.equipmentName + if (item.equipmentRetired) " (retirado)" else "")
            Text(item.status.label, color = statusColor, fontWeight = FontWeight.SemiBold)
            Text(
                "Fecha: ${item.scheduledDate}" + if (overdue) " · Atrasado" else "",
                color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Text(if (item.intervalDays == 0) "Una vez" else "Cada ${item.intervalDays} días")
            if (item.notes.isNotBlank()) Text(item.notes)
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (canEdit) TextButton(onClick = onEdit) { Text("Editar") }
                actions.forEach { action -> TextButton(onClick = { onAction(action) }) { Text(action.label) } }
            }
        }
    }
}

@Composable
private fun MaintenanceEditor(
    draft: MaintenanceDraft,
    equipment: List<RemoteEquipment>,
    blocked: Boolean,
    valid: Boolean,
    feedback: String?,
    onChange: (MaintenanceDetails) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    val details = draft.details
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (draft.original == null) "Programar mantenimiento" else "Editar mantenimiento") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Equipo remoto", fontWeight = FontWeight.SemiBold)
                equipment.forEach { item ->
                    FilterChip(
                        selected = item.remoteId == details.remoteEquipmentId,
                        enabled = !blocked,
                        onClick = { onChange(details.copy(remoteEquipmentId = item.remoteId)) },
                        label = { Text(item.name) })
                }
                OutlinedTextField(
                    value = details.title,
                    onValueChange = { onChange(details.copy(title = it)) },
                    label = { Text("Título") },
                    singleLine = true,
                    enabled = !blocked
                )
                OutlinedTextField(
                    value = details.scheduledDate,
                    onValueChange = { onChange(details.copy(scheduledDate = it)) },
                    label = { Text("Fecha AAAA-MM-DD") },
                    singleLine = true,
                    enabled = !blocked
                )
                OutlinedButton(enabled = !blocked, onClick = {
                    val date = parseMaintenanceDate(details.scheduledDate) ?: maintenanceToday()
                    DatePickerDialog(context, { _, year, month, day ->
                        onChange(
                            details.copy(
                                scheduledDate = LocalDate.of(year, month + 1, day).toString()
                            )
                        )
                    }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                }) { Text("Elegir fecha") }
                Text("Repetición")
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("0" to "Una vez", "7" to "7 días", "30" to "30 días").forEach { option ->
                        FilterChip(
                            selected = details.intervalDays == option.first,
                            enabled = !blocked,
                            onClick = { onChange(details.copy(intervalDays = option.first)) },
                            label = { Text(option.second) })
                    }
                }
                OutlinedTextField(
                    value = details.intervalDays,
                    onValueChange = { onChange(details.copy(intervalDays = it)) },
                    label = { Text("Intervalo en días (0 = único)") },
                    enabled = !blocked,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = details.notes,
                    onValueChange = { onChange(details.copy(notes = it)) },
                    label = { Text("Observaciones") },
                    enabled = !blocked,
                    minLines = 2
                )
                details.validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                feedback?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = valid && !blocked
            ) { Text("Guardar en BFF") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cerrar") } })
}
