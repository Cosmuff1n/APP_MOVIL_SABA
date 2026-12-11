package com.example.appsaba.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.appsaba.domain.model.Parking
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

/** La pantalla no conoce DAO ni Retrofit: unicamente emite eventos al ViewModel. */
@Composable
fun Ec2ParkingsSection(accessToken: String?, canManage: Boolean = false) {
    val model: HomeViewModel = viewModel()
    val state by model.uiState.collectAsState()
    val cached = state.remoteParkings
    val busy = state.remoteBusy

    LaunchedEffect(accessToken) { model.setRemoteToken(accessToken) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (canManage) Text(
            "BFF + Room (cache integrada)",
            style = MaterialTheme.typography.titleMedium
        )
        Text(state.remoteFeedback, style = MaterialTheme.typography.bodySmall)
        if (accessToken.isNullOrBlank()) {
            Text("Para operaciones remotas entra con Cognito. Room local sigue disponible.")
        } else {
            OutlinedButton(
                enabled = !busy,
                onClick = model::refreshRemote
            ) { Text("Actualizar desde BFF") }
            if (canManage) {
                Button(enabled = !busy, onClick = { model.openRemoteParkingForm() }) {
                    Text("Nuevo estacionamiento BFF")
                }
                state.remoteParkingForm?.let { form ->
                    RemoteParkingEditor(
                        form,
                        busy,
                        state.remoteParkingFormError,
                        state.remoteFeedback,
                        model::changeRemoteParkingForm,
                        model::saveRemoteParkingForm,
                        model::closeRemoteParkingForm
                    )
                }
            }
        }
        if (cached.isEmpty()) Text("Sin estacionamientos remotos en cache")
        cached.forEach { parking ->
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        parking.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val location =
                        listOf(parking.commune, parking.address).filter { it.isNotBlank() }
                            .joinToString(" · ")
                    if (location.isNotBlank()) Text(
                        location,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        if (parking.isActive) "Activo" else "Inactivo",
                        color = if (parking.isActive)
                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (canManage) Text(
                        "#${parking.remoteId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    ParkingCapacity(parking)
                    if (!accessToken.isNullOrBlank() && canManage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                enabled = !busy,
                                onClick = { model.openRemoteParkingForm(parking) }) { Text("Editar") }
                            TextButton(enabled = !busy, onClick = { model.toggleRemote(parking) }) {
                                Text(if (parking.isActive) "Desactivar" else "Activar")
                            }
                            TextButton(
                                enabled = !busy,
                                onClick = { model.requestRemoteDelete(parking) }) { Text("Eliminar") }
                        }
                        if (state.pendingRemoteDelete?.id == parking.id) {
                            Row {
                                Text("¿Eliminar en BFF?")
                                TextButton(
                                    enabled = !busy,
                                    onClick = model::confirmRemoteDelete
                                ) { Text("Confirmar") }
                                TextButton(onClick = model::cancelRemoteDelete) { Text("Cancelar") }
                            }
                        }
                    }
                }
            }
        }
        if (canManage) Text(
            "Los IDs remotos y locales son independientes; la cache se conserva sin Internet.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** Indicador de capacidad registrada, no una medición en tiempo real. */
@Composable
internal fun ParkingCapacity(parking: Parking) {
    if (parking.totalSpaces <= 0 || parking.freeSpaces !in 0..parking.totalSpaces) {
        Text("Capacidad no informada", style = MaterialTheme.typography.bodySmall)
        return
    }
    val fraction = parking.freeSpaces.toFloat() / parking.totalSpaces
    Text(
        "${parking.freeSpaces} libres de ${parking.totalSpaces} · capacidad registrada",
        style = MaterialTheme.typography.bodySmall
    )
    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
}


@Composable
private fun RemoteParkingEditor(
    form: RemoteParkingForm,
    busy: Boolean,
    error: String?,
    feedback: String,
    onChange: ((RemoteParkingForm) -> RemoteParkingForm) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(if (form.original == null) "Nuevo estacionamiento" else "Editar estacionamiento") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    form.name,
                    { value -> onChange { it.copy(name = value) } },
                    label = { Text("Nombre") },
                    enabled = !busy,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    form.address,
                    { value -> onChange { it.copy(address = value) } },
                    label = { Text("Direccion") },
                    enabled = !busy,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    form.commune,
                    { value -> onChange { it.copy(commune = value) } },
                    label = { Text("Comuna") },
                    enabled = !busy,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    form.totalSpaces,
                    { value -> onChange { it.copy(totalSpaces = value) } },
                    label = { Text("Capacidad total") },
                    enabled = !busy,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    form.freeSpaces,
                    { value -> onChange { it.copy(freeSpaces = value) } },
                    label = { Text("Plazas libres") },
                    enabled = !busy,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Switch(
                        checked = form.isActive,
                        onCheckedChange = { value -> onChange { it.copy(isActive = value) } },
                        enabled = !busy
                    )
                    Text(if (form.isActive) "Activo" else "Inactivo")
                }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                Text(feedback, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = onSave
            ) { Text("Guardar en BFF") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Cancelar") } }
    )
}
