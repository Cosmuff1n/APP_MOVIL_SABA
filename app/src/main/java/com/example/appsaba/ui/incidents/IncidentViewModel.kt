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
import com.example.appsaba.domain.model.RemoteIncidentReport
import com.example.appsaba.domain.repository.EquipmentRepository
import com.example.appsaba.core.jwt.JwtDecoder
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
    private val parkings: ParkingRepository,
    services: ServiceRepository,
    private val repository: IncidentRepository,
    @ApplicationContext private val context: Context,
    private val equipmentRepository: EquipmentRepository? = null
) : CommonViewModel() {
    private val selected = MutableStateFlow<Long?>(null)
    private val tokenFlow = MutableStateFlow<String?>(null)
    private val remoteToken: String? get() = tokenFlow.value
    private var remoteJob: Job? = null
    private var sessionGeneration = 0L
    private val reportDraft = MutableStateFlow(IncidentReportDraft())
    private val remoteReportCode = MutableStateFlow<String?>(null)
    private var reporterName = ""
    private val pendingReportFlow = MutableStateFlow<RemoteIncidentReport?>(null)
    private var pendingReport: RemoteIncidentReport?
        get() = pendingReportFlow.value
        set(value) {
            pendingReportFlow.value = value
        }
    private val catalogRefresh = MutableStateFlow(0L)
    private val remoteCatalog = combine(
        tokenFlow,
        selected,
        parkings.observeRemote(),
        catalogRefresh
    ) { token, localSelection, remoteParkings, refresh ->
        Triple(token, remoteParkings.firstOrNull { it.id == localSelection }?.remoteId, refresh)
    }.distinctUntilChanged().flatMapLatest { (token, parkingId, _) ->
        val generation = sessionGeneration
        flow {
            if (token == null || parkingId == null || equipmentRepository == null) {
                emit(RemoteIncidentCatalog())
            } else {
                emit(
                    RemoteIncidentCatalog(
                        parkingId = parkingId,
                        loading = true,
                        generation = generation
                    )
                )
                val equipment = equipmentRepository.list(token, parkingId)
                require(equipment.all { it.remoteParkingId == parkingId && it.remoteId > 0 }) { "Catalogo remoto invalido" }
                emit(
                    RemoteIncidentCatalog(
                        parkingId = parkingId,
                        equipment = equipment,
                        generation = generation
                    )
                )
            }
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(
                RemoteIncidentCatalog(
                    parkingId = parkingId,
                    error = "No se pudo consultar equipos del BFF.",
                    generation = generation
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemoteIncidentCatalog())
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
        parkings.observeAll(),
        parkings.observeRemote(),
        selected,
        serviceFlow,
        incidentFlow,
        reportVisible,
        status,
        remoteIncidents,
        remoteBusy,
        remoteFeedback,
        tokenFlow,
        reportDraft,
        editDraft,
        remoteCatalog,
        remoteReportCode,
        pendingReportFlow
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
            editDraft = values[12] as IncidentEditDraft?,
            remoteCatalog = (values[13] as RemoteIncidentCatalog).takeIf { it.parkingId == serverParkingId && it.generation == sessionGeneration && values[10] != null }
                ?: RemoteIncidentCatalog(),
            remoteReportCode = values[14] as String?,
            remoteReportUncertain = values[15] != null
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), IncidentUiState())

    fun bindRemoteSession(token: String?, idToken: String?) {
        reporterName =
            idToken?.let { JwtDecoder.decode(it).getOrNull()?.displayName }.orEmpty().take(150)
        setRemoteToken(token)
    }

    fun setRemoteToken(token: String?) {
        val normalized = token?.takeIf(String::isNotBlank)
        if (normalized == remoteToken) return
        sessionGeneration++
        remoteJob?.cancel()
        remoteJob = null
        remoteBusy.value = false
        tokenFlow.value = normalized
        if (normalized == null) reporterName = ""
        editDraft.value = null
        reportDraft.value = IncidentReportDraft()
        remoteReportCode.value = null
        pendingReport = null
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
                if (sessionGeneration == generation && remoteToken == token) remoteFeedback.value =
                    "BFF: HTTP ${error.code()}; Room no fue modificado"
            } catch (error: Exception) {
                if (sessionGeneration == generation && remoteToken == token) remoteFeedback.value =
                    "Sin conexión al BFF: ${error.localizedMessage}"
            } finally {
                if (sessionGeneration == generation && remoteToken == token) remoteBusy.value =
                    false
            }
        }
    }

    private suspend fun reloadRemote(token: String) {
        val generation = sessionGeneration
        val data = repository.listRemote(token)
        if (generation == sessionGeneration && remoteToken == token) remoteIncidents.value = data
    }

    fun refreshRemote() = remoteAction { token ->
        reloadRemote(token)
        if (equipmentRepository != null) parkings.refreshRemote(token)
        catalogRefresh.value += 1
    }

    fun selectParking(id: Long?) {
        if (selected.value == id || pendingReport != null || (reportVisible.value && remoteBusy.value)) return
        selected.value = id
        reportDraft.value = IncidentReportDraft()
        remoteReportCode.value = null
        reportVisible.value = false
        editDraft.value = null
    }

    fun openSheet() {
        if (remoteBusy.value || pendingReport != null) return
        val state = uiState.value
        if (state.selectedRemoteParkingId != null && !state.canReportRemote) return
        reportDraft.value = IncidentReportDraft()
        remoteReportCode.value =
            if (state.selectedRemoteParkingId != null) "SABA-${UUID.randomUUID()}" else null
        reportVisible.value = true
    }

    fun closeSheet() {
        if (remoteBusy.value || pendingReport != null) return
        reportVisible.value = false
        remoteReportCode.value = null
    }

    fun changeReportDraft(draft: IncidentReportDraft) {
        if (!remoteBusy.value && pendingReport == null) reportDraft.value = draft
    }

    fun submitRemoteReport() {
        val code = remoteReportCode.value ?: return
        val state = uiState.value
        if (!reportVisible.value || remoteBusy.value || remoteToken == null) return
        val catalog = remoteCatalog.value
        if (pendingReport == null && (catalog.generation != sessionGeneration || catalog.parkingId != state.selectedRemoteParkingId)) return
        val request =
            pendingReport ?: catalog.report(reportDraft.value, code, reporterName) ?: return
        if (request.parkingId != state.selectedRemoteParkingId || selected.value != state.selectedParkingId) return
        val generation = sessionGeneration
        remoteAction { token ->
            pendingReport = request
            try {
                val saved = repository.createRemoteReport(token, request)
                if (generation == sessionGeneration && remoteToken == token) {
                    remoteIncidents.value =
                        (remoteIncidents.value.filterNot { it.remoteId == saved.remoteId } + saved)
                            .sortedByDescending { it.reportedAt }
                    reportVisible.value = false
                    remoteReportCode.value = null
                    reportDraft.value = IncidentReportDraft()
                    pendingReport = null
                    remoteFeedback.value = "Incidencia registrada en BFF"
                }
            } catch (error: HttpException) {
                // Errores definitivos permiten editar. En conflictos o fallos de servidor,
                // conservar el mismo contenido/codigo para reconciliar un POST previo.
                if (generation == sessionGeneration && error.code() in 400..499 && error.code() != 409) pendingReport =
                    null
                throw error
            }
        }
    }

    /** Abandono explicito del borrador tras resultado incierto, sin repetir POST. */
    fun abandonRemoteReport() {
        if (remoteBusy.value) return
        pendingReport = null
        reportVisible.value = false
        remoteReportCode.value = null
        reportDraft.value = IncidentReportDraft()
        refreshRemote()
    }

    fun beginRemoteEdit(incident: Incident) {
        if (remoteToken == null || remoteBusy.value || incident.isResolved || (incident.remoteId
                ?: 0L) <= 0L
        ) return
        remoteFeedback.value = null
        editDraft.value = IncidentEditDraft(incident)
    }

    fun changeRemoteEdit(draft: IncidentEditDraft) {
        if (!remoteBusy.value && editDraft.value?.incident == draft.incident) editDraft.value =
            draft
    }

    fun cancelRemoteEdit() {
        if (!remoteBusy.value) editDraft.value = null
    }

    fun saveRemoteEdit() {
        val draft = editDraft.value ?: return
        if (!draft.isValid) return
        val generation = sessionGeneration
        remoteAction { token ->
            val updated = repository.editRemote(
                token,
                draft.incident,
                draft.failure,
                draft.description,
                draft.status
            )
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

    fun reportIncident(
        parkingId: Long?, serviceId: Long?, failure: String,
        description: String, severity: String, reporter: String, evidenceUri: Uri? = null
    ) {
        if (parkingId == null || serviceId == null || failure.isBlank() || description.isBlank() ||
            description.length > 240 || severity !in setOf("degradado", "fuera-servicio")
        ) {
            reject("Selecciona equipo, falla y gravedad; describe el problema (máx. 240).")
            return
        }
        execute("Incidencia registrada localmente en SQLite") {
            val ticket = "SABA-${UUID.randomUUID().toString().take(8).uppercase()}"
            val evidence = evidenceUri?.let { persistEvidence(it) }
            repository.insert(
                Incident(
                    ticketCode = ticket,
                    parkingId = parkingId,
                    serviceId = serviceId,
                    failureType = failure.trim(),
                    description = description.trim(),
                    status = severity,
                    reporterName = reporter.trim(),
                    evidenceUri = evidence?.first,
                    evidenceFileName = evidence?.second,
                    evidenceMimeType = evidence?.third
                )
            )
        }
    }

    /** URI externa temporal → archivo privado estable antes de insertar el ticket en SQLite. */
    private suspend fun persistEvidence(uri: Uri): Triple<String, String, String> =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val mime =
                requireNotNull(resolver.getType(uri)) { "No se pudo identificar el archivo." }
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
                val generation = sessionGeneration
                val saved = repository.resolveRemote(token, incident, resolvedBy, solution)
                if (generation == sessionGeneration && remoteToken == token) {
                    remoteIncidents.value = remoteIncidents.value.map { item ->
                        if (item.remoteId == saved.remoteId) saved else item
                    }
                    remoteFeedback.value = "Incidencia resuelta en BFF"
                }
                try {
                    reloadRemote(token)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (generation == sessionGeneration && remoteToken == token) {
                        remoteFeedback.value =
                            "Resolucion guardada en BFF. Actualiza el historial cuando vuelva la conexion."
                    }
                }
            }
        } else {
            execute("Resolución guardada localmente") {
                repository.update(
                    incident.copy(
                        isResolved = true,
                        resolvedByName = resolvedBy.trim(),
                        resolutionDescription = solution.trim(),
                        resolvedAt = System.currentTimeMillis()
                    )
                )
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
