package com.example.appsaba.ui.scheduledmaintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appsaba.domain.model.*
import com.example.appsaba.domain.repository.EquipmentRepository
import com.example.appsaba.domain.repository.ScheduledMaintenanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

@HiltViewModel
class ScheduledMaintenanceViewModel @Inject constructor(
    private val repository: ScheduledMaintenanceRepository,
    private val equipmentRepository: EquipmentRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(ScheduledMaintenanceUiState())
    val uiState = mutableState.asStateFlow()
    private var activeToken: String? = null
    private var generation = 0L
    private var operationJob: Job? = null

    fun bindSession(token: String?, role: AppRole) {
        val effective = ScheduledMaintenanceUiState(role = role).canRead
        val normalized = token?.takeIf { it.isNotBlank() && effective }
        val effectiveRole = if (normalized == null) AppRole.UNASSIGNED else role
        if (activeToken == normalized && mutableState.value.role == effectiveRole) return
        generation++
        operationJob?.cancel()
        activeToken = normalized
        mutableState.value = ScheduledMaintenanceUiState(role = effectiveRole)
        if (normalized != null) refresh()
    }

    fun clearSession() = bindSession(null, AppRole.UNASSIGNED)
    fun isCurrentSession(token: String, role: AppRole) =
        activeToken == token && mutableState.value.role == role

    private fun current(operationGeneration: Long) = generation == operationGeneration
    private fun runOperation(mutating: Boolean = false, operation: suspend (String, Long) -> Unit) {
        val token = activeToken ?: return
        val operationGeneration = generation
        if (!mutableState.value.canRead || mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, feedback = null) }
        operationJob = viewModelScope.launch {
            try {
                operation(token, operationGeneration)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: HttpException) {
                if (current(operationGeneration)) mutableState.update { state ->
                    state.copy(
                        requiresRefresh = mutating || state.requiresRefresh,
                        confirmation = null,
                        feedback = when (error.code()) {
                            400 -> "Solicitud inválida (HTTP 400). Revisa los datos."
                            401 -> "Sesión vencida. Inicia sesión nuevamente."
                            403 -> "No tienes permiso (HTTP 403)."
                            404 -> "Registro no encontrado. Actualiza la lista."
                            409 -> "Conflicto de revisión o estado. Actualiza la lista."
                            else -> "El BFF respondió HTTP ${error.code()}. Actualiza antes de reintentar."
                        }
                    )
                }
            } catch (error: Exception) {
                if (current(operationGeneration)) mutableState.update {
                    it.copy(
                        requiresRefresh = mutating || it.requiresRefresh, confirmation = null,
                        feedback = if (mutating) "No se pudo confirmar el cambio. Actualiza antes de reintentar." else "No se pudo consultar el servidor."
                    )
                }
            } finally {
                if (current(operationGeneration)) mutableState.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun loadParking(
        token: String,
        operationGeneration: Long,
        parkingId: Long?,
        feedback: String? = null
    ) {
        val equipment = parkingId?.let { equipmentRepository.list(token, it) }.orEmpty()
        val items = parkingId?.let { repository.list(token, it) }.orEmpty()
        if (current(operationGeneration)) mutableState.update {
            it.copy(
                selectedParkingId = parkingId,
                equipment = equipment,
                items = items,
                catalogLoaded = true,
                requiresRefresh = false,
                feedback = feedback
            )
        }
    }

    fun refresh() = runOperation { token, operationGeneration ->
        val parkings = equipmentRepository.listParkings(token)
        if (!current(operationGeneration)) return@runOperation
        val state = mutableState.value
        val selected = state.selectedParkingId?.takeIf { id -> parkings.any { it.remoteId == id } }
            ?: parkings.firstOrNull()?.remoteId
        // If a write was uncertain, require a new draft after checking the catalog; never auto-replay.
        mutableState.update {
            it.copy(
                parkings = parkings,
                selectedParkingId = selected,
                catalogLoaded = false,
                draft = null,
                confirmation = null,
                equipment = if (selected == state.selectedParkingId) it.equipment else emptyList(),
                items = if (selected == state.selectedParkingId) it.items else emptyList()
            )
        }
        loadParking(token, operationGeneration, selected)
    }

    fun selectParking(parkingId: Long) {
        val state = mutableState.value
        if (state.busy || state.selectedParkingId == parkingId || state.parkings.none { it.remoteId == parkingId }) return
        mutableState.update {
            it.copy(
                selectedParkingId = parkingId, catalogLoaded = false, items = emptyList(),
                equipment = emptyList(), draft = null, confirmation = null, feedback = null
            )
        }
        runOperation { token, operationGeneration ->
            loadParking(
                token,
                operationGeneration,
                parkingId
            )
        }
    }

    fun filter(status: MaintenanceStatus?) {
        mutableState.update { it.copy(statusFilter = status) }
    }

    fun beginCreate() {
        val state = mutableState.value
        if (!state.canCreate) return
        mutableState.update {
            it.copy(
                draft = MaintenanceDraft(requireNotNull(state.selectedParkingId)),
                feedback = null
            )
        }
    }

    fun beginEdit(item: RemoteMaintenance) {
        val state = mutableState.value
        if (!state.allowsEdit(item)) return
        mutableState.update {
            it.copy(
                draft = MaintenanceDraft(
                    item.remoteParkingId, item,
                    MaintenanceDetails(
                        item.remoteEquipmentId,
                        item.title,
                        item.notes,
                        item.scheduledDate,
                        item.intervalDays.toString()
                    )
                ), feedback = null
            )
        }
    }

    fun changeDetails(details: MaintenanceDetails) {
        if (!mutableState.value.busy && !mutableState.value.requiresRefresh) mutableState.update {
            it.copy(
                draft = it.draft?.copy(details = details)
            )
        }
    }

    fun closeDraft() {
        if (!mutableState.value.busy) mutableState.update { it.copy(draft = null) }
    }

    fun save() {
        val state = mutableState.value
        val draft = state.draft ?: return
        if (!state.validDraft(draft)) return
        runOperation(mutating = true) { token, operationGeneration ->
            if (draft.original == null) repository.create(
                token,
                draft.parkingId,
                draft.details,
                draft.clientKey
            )
            else repository.update(token, draft.original, draft.details)
            if (!current(operationGeneration)) return@runOperation
            mutableState.update {
                it.copy(
                    draft = null,
                    catalogLoaded = false,
                    feedback = "Cambio guardado en BFF."
                )
            }
            loadParking(token, operationGeneration, draft.parkingId, "Cambio guardado en BFF.")
        }
    }

    fun requestAction(item: RemoteMaintenance, action: MaintenanceAction) {
        if (action in mutableState.value.allowedActions(item)) mutableState.update {
            it.copy(
                confirmation = MaintenanceConfirmation(item, action),
                feedback = null
            )
        }
    }

    fun dismissAction() {
        if (!mutableState.value.busy) mutableState.update { it.copy(confirmation = null) }
    }

    fun confirmAction() {
        val state = mutableState.value
        val confirmation = state.confirmation ?: return
        if (confirmation.action !in state.allowedActions(confirmation.item)) return
        runOperation(mutating = true) { token, operationGeneration ->
            repository.act(token, confirmation.item, confirmation.action)
            if (!current(operationGeneration)) return@runOperation
            mutableState.update {
                it.copy(
                    confirmation = null,
                    catalogLoaded = false,
                    feedback = "Estado actualizado en BFF."
                )
            }
            loadParking(
                token,
                operationGeneration,
                confirmation.item.remoteParkingId,
                "Estado actualizado en BFF."
            )
        }
    }
}
