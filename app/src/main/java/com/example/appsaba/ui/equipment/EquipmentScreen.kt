package com.example.appsaba.ui.equipment

import com.example.appsaba.ui.theme.operationalSuccessColor
import com.example.appsaba.ui.theme.operationalWarningColor
import com.example.appsaba.ui.theme.operationalErrorColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.AppRole
import com.example.appsaba.ui.scheduledmaintenance.ScheduledMaintenanceScreen
import androidx.compose.foundation.horizontalScroll
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.ui.maintenance.MaintenanceScreen

/** Mantencion local sigue disponible; el catalogo remoto se mantiene separado. */
@Composable
fun EquipmentMaintenancePanel(
    cognitoAccessToken: String?, canManageEquipment: Boolean,
    onManageEquipment: () -> Unit
) = EquipmentMaintenancePanel(
    cognitoAccessToken, canManageEquipment,
    onManageEquipment, AppRole.UNASSIGNED
)

@Composable
fun EquipmentMaintenancePanel(
    cognitoAccessToken: String?, canManageEquipment: Boolean,
    onManageEquipment: () -> Unit, role: AppRole
) {
    val token = cognitoAccessToken?.takeIf { it.isNotBlank() }
    val canSchedule = role in setOf(AppRole.ADMIN, AppRole.PARKING_LEADER, AppRole.MAINTENANCE_TEAM)
    var selectedPanel by remember(
        token,
        role
    ) { mutableStateOf(if (token != null) MaintenancePanelTab.EQUIPMENT else MaintenancePanelTab.LOCAL) }
    Column(Modifier.fillMaxSize()) {
        if (token != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedPanel == MaintenancePanelTab.EQUIPMENT,
                    onClick = { selectedPanel = MaintenancePanelTab.EQUIPMENT },
                    label = { Text("Equipos en nube") })
                if (canSchedule) FilterChip(
                    selected = selectedPanel == MaintenancePanelTab.SCHEDULED,
                    onClick = { selectedPanel = MaintenancePanelTab.SCHEDULED },
                    label = { Text("Programados") })
                FilterChip(
                    selected = selectedPanel == MaintenancePanelTab.LOCAL,
                    onClick = { selectedPanel = MaintenancePanelTab.LOCAL },
                    label = { Text("Datos locales") })
            }
        }
        Box(Modifier.weight(1f)) {
            when {
                selectedPanel == MaintenancePanelTab.EQUIPMENT && token != null -> EquipmentScreen(
                    token,
                    canManageEquipment
                )

                selectedPanel == MaintenancePanelTab.SCHEDULED && token != null && canSchedule -> ScheduledMaintenanceScreen(
                    token,
                    role
                )

                else -> MaintenanceScreen(
                    canManageEquipment = canManageEquipment,
                    onManageEquipment = onManageEquipment
                )
            }
        }
    }
}

private enum class MaintenancePanelTab { EQUIPMENT, SCHEDULED, LOCAL }

@Composable
fun EquipmentScreen(token: String, canManage: Boolean) {
    val equipmentViewModel: EquipmentViewModel = viewModel()
    val state = equipmentViewModel.uiState.collectAsStateWithLifecycle().value
    DisposableEffect(equipmentViewModel, token, canManage) {
        equipmentViewModel.bindSession(token, canManage)
        onDispose { equipmentViewModel.clearSession() }
    }
    if (!equipmentViewModel.isCurrentSession(token, canManage)) return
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
                Text("CATALOGO REMOTO", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
                Text(
                    "Equipos y servicios",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    "${state.equipment.count { it.status == "operativo" }} de ${state.equipment.size} operativos (estado registrado)",
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        OutlinedButton(
            onClick = equipmentViewModel::refresh,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.busy
        ) { Text("Actualizar desde BFF") }
        Text("Estacionamientos del servidor", fontWeight = FontWeight.SemiBold)
        state.parkings.forEach { parking ->
            FilterChip(
                selected = parking.remoteId == state.selectedRemoteParkingId,
                onClick = { equipmentViewModel.selectParking(parking.remoteId) },
                enabled = !state.busy,
                label = { Text(parking.name + if (parking.isActive) "" else " (inactivo)") })
        }
        if (state.canCreate) Button(onClick = equipmentViewModel::beginCreate, modifier = Modifier.fillMaxWidth()) { Text("Registrar equipo") }
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.feedback?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (!state.busy && state.equipment.isEmpty()) Text("No hay equipos remotos para este estacionamiento.")
        state.equipment.forEach { equipment ->
            EquipmentCard(
                equipment, state.canManage && !state.busy,
                onEdit = { equipmentViewModel.beginEdit(equipment) },
                onRetire = { equipmentViewModel.requestRetirement(equipment) })
        }
    }
    state.draft?.let { draft ->
        EquipmentEditor(
            draft, state.busy, state.feedback, equipmentViewModel::changeDetails,
            equipmentViewModel::save, equipmentViewModel::cancelDraft
        )
    }
    state.pendingRetirement?.let { equipment ->
        AlertDialog(
            onDismissRequest = equipmentViewModel::cancelRetirement,
            title = { Text("Retirar equipo") },
            text = {
                Column {
                    Text("¿Retirar ${equipment.name}? Se conservara su identidad historica."); state.feedback?.let {
                    Text(
                        it
                    )
                }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = equipmentViewModel::retire,
                    enabled = !state.busy
                ) { Text("Retirar") }
            },
            dismissButton = {
                TextButton(
                    onClick = equipmentViewModel::cancelRetirement,
                    enabled = !state.busy
                ) { Text("Cancelar") }
            })
    }
}

@Composable
private fun EquipmentCard(
    equipment: RemoteEquipment,
    canManage: Boolean,
    onEdit: () -> Unit,
    onRetire: () -> Unit
) {
    val statusColor = when (equipment.status) {
        "operativo" -> operationalSuccessColor()
        "degradado" -> operationalWarningColor()
        else -> operationalErrorColor()
    }
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(equipment.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(equipment.type)
            Text(equipment.status, color = statusColor, fontWeight = FontWeight.SemiBold)
            if (equipment.detail.isNotBlank()) Text(equipment.detail)
            equipment.problem?.let { Text(it) }
            Text("ID remoto: ${equipment.remoteId}", style = MaterialTheme.typography.labelSmall)
            if (canManage) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = onRetire) { Text("Retirar") }
            }
        }
    }
}

@Composable
private fun EquipmentEditor(
    draft: EquipmentDraft, busy: Boolean, feedback: String?,
    onChange: (EquipmentDetails) -> Unit, onSave: () -> Unit, onCancel: () -> Unit
) {
    val details = draft.details
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(if (draft.original == null) "Registrar equipo" else "Editar equipo") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = details.name,
                    onValueChange = { onChange(details.copy(name = it)) },
                    label = { Text("Nombre") },
                    enabled = !busy,
                    singleLine = true
                )
                OutlinedTextField(
                    value = details.type,
                    onValueChange = { onChange(details.copy(type = it)) },
                    label = { Text("Tipo") },
                    enabled = !busy,
                    singleLine = true
                )
                OutlinedTextField(
                    value = details.detail,
                    onValueChange = { onChange(details.copy(detail = it)) },
                    label = { Text("Detalle") },
                    enabled = !busy
                )
                listOf("operativo", "degradado", "fuera-servicio").forEach { status ->
                    FilterChip(
                        selected = details.status == status, enabled = !busy,
                        onClick = {
                            onChange(
                                details.copy(
                                    status = status,
                                    problem = if (status == "operativo") "" else details.problem
                                )
                            )
                        },
                        label = { Text(status) })
                }
                if (details.status != "operativo") OutlinedTextField(
                    value = details.problem,
                    onValueChange = { onChange(details.copy(problem = it)) },
                    label = { Text("Problema") },
                    enabled = !busy
                )
                details.validationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                feedback?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSave,
                enabled = !busy && draft.isValid
            ) { Text("Guardar en BFF") }
        },
        dismissButton = { TextButton(onClick = onCancel, enabled = !busy) { Text("Cancelar") } })
}
