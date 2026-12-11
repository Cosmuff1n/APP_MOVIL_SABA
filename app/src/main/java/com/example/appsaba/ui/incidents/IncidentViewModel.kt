package com.example.appsaba.ui.incidents

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import retrofit2.HttpException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.appsaba.domain.model.Incident
import com.example.appsaba.domain.repository.IncidentRepository
import com.example.appsaba.domain.repository.ParkingRepository
import com.example.appsaba.domain.repository.ServiceRepository
import com.example.appsaba.ui.common.CommonViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.util.UUID

/** Responsable SOLO de incidencias: estado, formularios y operaciones de tickets. */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class IncidentViewModel @Inject constructor(
    parkings: ParkingRepository,
    services: ServiceRepository,
    private val repository: IncidentRepository,
    @ApplicationContext private val context: Context
) : CommonViewModel() {
    private val selected = MutableStateFlow<Long?>(null)
    private val tokenFlow = MutableStateFlow<String?>(null)
    private val remoteToken: String? get() = tokenFlow.value
    private var remoteJob: Job? = null
    private var sessionGeneration = 0L
    private val reportDraft = MutableStateFlow(IncidentReportDraft())
    private val editDraft = MutableStateFlow<IncidentEditDraft?>(null)
    private val remoteIncidents = MutableStateFlow<List<Incident>>(emptyList())
    private val remoteBusy = MutableStateFlow(false)
    private val remoteFeedback = MutableStateFlow<String?>(null)
    private val reportVisible = MutableStateFlow(false)
    private val serviceFlow = selected.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else services.observeByParking(id)
    }
    private val incidentFlow = selected.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeByParking(id)
    }
    val uiState: StateFlow<IncidentUiState> = combine(
        parkings.observeAll(), parkings.observeRemote(), selected, serviceFlow, incidentFlow,
        reportVisible, status, remoteIncidents, remoteBusy, remoteFeedback, tokenFlow, reportDraft, editDraft
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val parkingList = (values[0] as List<com.example.appsaba.domain.model.Parking>) +
            (values[1] as List<com.example.appsaba.domain.model.Parking>)
        val parkingId = values[2] as Long?
        val serviceList = values[3] as List<com.example.appsaba.domain.model.Service>
        val ticketList = values[4] as List<Incident>
        val shown = values[5] as Boolean
        val action = values[6] as com.example.appsaba.ui.common.CommonUiState
        val serverParkingId = parkingList.firstOrNull { it.id == parkingId }?.remoteId
        // Un solo listado visible. Incidencias remotas no se insertan en Room sin
        // resolver primero las FK locales parkingId/serviceId y las evidencias.
        val visible = ticketList.filter { it.parkingId == parkingId } +
            (if (serverParkingId != null && values[10] != null) (values[7] as List<Incident>).filter { it.parkingId == serverParkingId }
             else emptyList())
        IncidentUiState(
            parkings = parkingList,
            selectedParkingId = parkingId,
            services = serviceList.filter { it.parkingId == parkingId },
            incidents = visible,
            isReportSheetVisible = shown,
            busy = action.busy,
            feedback = action.feedback,
            remoteBusy = values[8] as Boolean,
            remoteFeedback = values[9] as String?,
            remoteAvailable = serverParkingId != null && values[10] != null,
            reportDraft = values[11] as IncidentReportDraft,
            editDraft = values[12] as IncidentEditDraft?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IncidentUiState())

    fun setRemoteToken(token: String?) {
        val normalized = token?.takeIf(String::isNotBlank)
        if (normalized == remoteToken) return
        sessionGeneration++
        remoteJob?.cancel()
        remoteJob = null
        remoteBusy.value = false
        tokenFlow.value = normalized
        editDraft.value = null
        reportDraft.value = IncidentReportDraft()
        reportVisible.value = false
        remoteIncidents.value = emptyList()
        remoteFeedback.value = null
        if (normalized != null) refreshRemote()
    }

    private fun remoteAction(operation: suspend (String) -> Unit) {
        val token = remoteToken ?: return
        val generation = sessionGeneration
        if (remoteBusy.value) return
        remoteBusy.value = true
        remoteFeedback.value = null
        remoteJob = viewModelScope.launch {
            try {
                operation(token)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: HttpException) {
                if (sessionGeneration == generation && remoteToken == token) remoteFeedback.value = "BFF: HTTP ${error.code()}; Room no fue modificado"
            } catch (error: Exception) {
                if (sessionGeneration == generation && remoteToken == token) remoteFeedback.value = "Sin conexión al BFF: ${error.localizedMessage}"
            } finally {
                if (sessionGeneration == generation && remoteToken == token) remoteBusy.value = false
            }
        }
    }

    private suspend fun reloadRemote(token: String) {
        val generation = sessionGeneration
        val data = repository.listRemote(token)
        if (generation == sessionGeneration && remoteToken == token) remoteIncidents.value = data
    }

    fun refreshRemote() = remoteAction { reloadRemote(it) }

    fun selectParking(id: Long?) {
        if (selected.value == id) return
        selected.value = id
        reportDraft.value = IncidentReportDraft()
        reportVisible.value = false
        editDraft.value = null
    }
    fun openSheet() {
        reportDraft.value = IncidentReportDraft()
        reportVisible.value = true
    }
    fun closeSheet() { reportVisible.value = false }
    fun changeReportDraft(draft: IncidentReportDraft) { reportDraft.value = draft }

    fun beginRemoteEdit(incident: Incident) {
        if (remoteToken == null || remoteBusy.value || incident.isResolved || (incident.remoteId ?: 0L) <= 0L) return
        remoteFeedback.value = null
        editDraft.value = IncidentEditDraft(incident)
    }

    fun changeRemoteEdit(draft: IncidentEditDraft) {
        if (!remoteBusy.value && editDraft.value?.incident == draft.incident) editDraft.value = draft
    }

    fun cancelRemoteEdit() {
        if (!remoteBusy.value) editDraft.value = null
    }

    fun saveRemoteEdit() {
        val draft = editDraft.value ?: return
        if (!draft.isValid) return
        val generation = sessionGeneration
        remoteAction { token ->
            val updated = repository.editRemote(token, draft.incident, draft.failure, draft.description, draft.status)
            if (generation == sessionGeneration && remoteToken == token) {
                // PUT ya fue confirmado: no repetir la escritura si falla una consulta posterior.
                remoteIncidents.value = remoteIncidents.value.map { item ->
                    if (item.remoteId == updated.remoteId) updated else item
                }
                editDraft.value = null
                remoteFeedback.value = "Incidencia actualizada en BFF"
            }
        }
    }

    fun reportIncident(parkingId: Long?, serviceId: Long?, failure: String,
                       description: String, severity: String, reporter: String, evidenceUri: Uri? = null) {
        if (parkingId == null || serviceId == null || failure.isBlank() || description.isBlank() ||
            description.length > 240 || severity !in setOf("degradado", "fuera-servicio")) {
            reject("Selecciona equipo, falla y gravedad; describe el problema (máx. 240).")
            return
        }
        execute("Incidencia registrada localmente en SQLite") {
            val ticket = "SABA-${UUID.randomUUID().toString().take(8).uppercase()}"
            val evidence = evidenceUri?.let { persistEvidence(it) }
            repository.insert(Incident(ticketCode = ticket, parkingId = parkingId, serviceId = serviceId,
                failureType = failure.trim(), description = description.trim(), status = severity,
                reporterName = reporter.trim(), evidenceUri = evidence?.first,
                evidenceFileName = evidence?.second, evidenceMimeType = evidence?.third))
        }
    }
    /** URI externa temporal → archivo privado estable antes de insertar el ticket en SQLite. */
    private suspend fun persistEvidence(uri: Uri): Triple<String, String, String> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = requireNotNull(resolver.getType(uri)) { "No se pudo identificar el archivo." }
        require(mime.startsWith("image/") || mime.startsWith("video/")) { "Selecciona imagen o video." }
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
        val filename = "evidencia_${UUID.randomUUID()}.$ext"
        val dir = File(context.filesDir, "incident_evidence")
        require(dir.isDirectory || dir.mkdirs()) { "No se pudo crear carpeta de evidencias." }
        val file = File(dir, filename)
        try {
            resolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "No se pudo abrir la evidencia." }
                FileOutputStream(file).use { output -> input.copyTo(output) }
            }
        } catch (exception: Exception) {
            file.delete()
            throw exception
        }
        Triple(Uri.fromFile(file).toString(), filename, mime)
    }

    fun resolveIncident(incident: Incident, resolvedBy: String, solution: String) {
        if (resolvedBy.isBlank() || solution.isBlank() || solution.length > 300) {
            reject("Indica quién resolvió y qué hizo (máx. 300 caracteres).")
            return
        }
        if (incident.remoteId != null) {
            remoteAction { token ->
                repository.resolveRemote(token, incident, resolvedBy, solution)
                reloadRemote(token)
            }
        } else {
            execute("Resolución guardada localmente") {
                repository.update(incident.copy(isResolved = true, resolvedByName = resolvedBy.trim(),
                    resolutionDescription = solution.trim(), resolvedAt = System.currentTimeMillis()))
            }
        }
    }
    fun deleteIncident(incident: Incident) {
        if (incident.remoteId != null) {
            reject("El backend de Incidencias no dispone de DELETE")
            return
        }
        execute("Ticket eliminado") { repository.delete(incident) }
    }
}
