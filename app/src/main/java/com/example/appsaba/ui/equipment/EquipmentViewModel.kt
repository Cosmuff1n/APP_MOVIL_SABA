package com.example.appsaba.ui.equipment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.appsaba.domain.model.EquipmentDetails
import com.example.appsaba.domain.model.RemoteEquipment
import com.example.appsaba.domain.repository.EquipmentRepository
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
class EquipmentViewModel @Inject constructor(private val repository: EquipmentRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow(EquipmentUiState())
    val uiState = mutableState.asStateFlow()
    private var activeToken: String? = null
    private var generation = 0L
    private var operationJob: Job? = null

    fun bindSession(token: String?, canManage: Boolean) {
        val normalized = token?.takeIf { it.isNotBlank() }
        if (activeToken == normalized && mutableState.value.canManage == (normalized != null && canManage)) return
        generation++
        operationJob?.cancel()
        activeToken = normalized
        mutableState.value = EquipmentUiState(canManage = normalized != null && canManage)
        if (normalized != null) refresh()
    }

    fun clearSession() = bindSession(null, false)
    fun isCurrentSession(token: String, canManage: Boolean) =
        activeToken == token && mutableState.value.canManage == canManage

    private fun runOperation(operation: suspend (String, Long) -> Unit) {
        val token = activeToken ?: return
        val operationGeneration = generation
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, feedback = null) }
        operationJob = viewModelScope.launch {
            try {
                operation(token, operationGeneration)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: HttpException) {
                if (current(operationGeneration)) mutableState.update { state ->
                    state.copy(
                        feedback = when (error.code()) {
                            401 -> "Sesion vencida. Vuelve a iniciar sesion."
                            403 -> "No tienes permiso (HTTP 403)."
                            404 -> "Registro no encontrado. Actualiza el catalogo."
                            409 -> "El registro cambio. Actualiza antes de volver a editar."
                            else -> "Operacion rechazada por BFF (HTTP ${error.code()})."
                        }
                    )
                }
            } catch (error: Exception) {
                if (current(operationGeneration)) mutableState.update { it.copy(feedback = "No se pudo confirmar la operacion. Actualiza antes de reintentar.") }
            } finally {
                if (current(operationGeneration)) mutableState.update { it.copy(busy = false) }
            }
        }
    }

    private fun current(operationGeneration: Long) = generation == operationGeneration
    fun refresh() = runOperation { token, operationGeneration ->
        val parkings = repository.listParkings(token)
        val selected =
            mutableState.value.selectedRemoteParkingId?.takeIf { id -> parkings.any { it.remoteId == id } }
                ?: parkings.firstOrNull()?.remoteId
        val equipment = selected?.let { repository.list(token, it) }.orEmpty()
        if (current(operationGeneration)) mutableState.update {
            it.copy(
                parkings = parkings,
                selectedRemoteParkingId = selected,
                equipment = equipment,
                draft = null,
                pendingRetirement = null
            )
        }
    }

    fun selectParking(remoteId: Long) {
        val state = mutableState.value
        if (state.busy || state.parkings.none { it.remoteId == remoteId } || state.selectedRemoteParkingId == remoteId) return
        mutableState.value = state.withParking(remoteId)
        runOperation { token, operationGeneration ->
            val result = repository.list(token, remoteId)
            if (current(operationGeneration)) mutableState.update { it.copy(equipment = result) }
        }
    }

    fun beginCreate() {
        val state = mutableState.value
        if (!state.canCreate) return
        val remoteId = state.selectedRemoteParkingId ?: return
        mutableState.update { it.copy(draft = EquipmentDraft(remoteId), feedback = null) }
    }

    fun beginEdit(equipment: RemoteEquipment) {
        val state = mutableState.value
        if (!state.canManage || state.busy || equipment !in state.equipment || equipment.remoteParkingId != state.selectedRemoteParkingId) return
        val details = EquipmentDetails(
            equipment.name,
            equipment.type,
            equipment.detail,
            equipment.status,
            equipment.problem.orEmpty()
        )
        mutableState.update {
            it.copy(
                draft = EquipmentDraft(
                    equipment.remoteParkingId,
                    equipment,
                    details
                ), feedback = null
            )
        }
    }

    fun changeDetails(details: EquipmentDetails) {
        if (!mutableState.value.busy) mutableState.update { state ->
            state.copy(
                draft = state.draft?.copy(
                    details = details
                )
            )
        }
    }

    fun cancelDraft() {
        if (!mutableState.value.busy) mutableState.update { it.copy(draft = null) }
    }

    fun save() {
        val state = mutableState.value
        val draft = state.draft ?: return
        if (!state.canManage || !draft.isValid || state.busy || state.selectedRemoteParkingId != draft.remoteParkingId) return
        runOperation { token, operationGeneration ->
            val saved = if (draft.original == null) repository.create(
                token,
                draft.remoteParkingId,
                draft.details
            )
            else repository.update(token, draft.original, draft.details)
            if (current(operationGeneration)) mutableState.update { currentState ->
                currentState.copy(
                    equipment = (currentState.equipment.filterNot { it.remoteId == saved.remoteId } + saved).sortedBy { it.name },
                    draft = null, feedback = "Equipo guardado en BFF."
                )
            }
        }
    }

    fun requestRetirement(equipment: RemoteEquipment) {
        val state = mutableState.value
        if (state.canManage && !state.busy && equipment in state.equipment) mutableState.update {
            it.copy(
                pendingRetirement = equipment
            )
        }
    }

    fun cancelRetirement() {
        if (!mutableState.value.busy) mutableState.update { it.copy(pendingRetirement = null) }
    }

    fun retire() {
        val state = mutableState.value
        val item = state.pendingRetirement ?: return
        if (!state.canManage || state.busy || item !in state.equipment) return
        runOperation { token, operationGeneration ->
            repository.retire(token, item)
            if (current(operationGeneration)) mutableState.update { currentState ->
                currentState.copy(
                    equipment = currentState.equipment.filterNot { it.remoteId == item.remoteId },
                    pendingRetirement = null, feedback = "Equipo retirado del catalogo."
                )
            }
        }
    }
}
