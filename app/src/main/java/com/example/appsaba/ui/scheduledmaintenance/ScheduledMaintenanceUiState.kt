package com.example.appsaba.ui.scheduledmaintenance

import com.example.appsaba.domain.model.*
import java.util.UUID

data class MaintenanceDraft(
    val parkingId: Long, val original: RemoteMaintenance? = null,
    val details: MaintenanceDetails = MaintenanceDetails(),
    val clientKey: String = UUID.randomUUID().toString()
)

data class MaintenanceConfirmation(val item: RemoteMaintenance, val action: MaintenanceAction)
data class ScheduledMaintenanceUiState(
    val role: AppRole = AppRole.UNASSIGNED,
    val parkings: List<EquipmentParking> = emptyList(),
    val selectedParkingId: Long? = null,
    val equipment: List<RemoteEquipment> = emptyList(),
    val items: List<RemoteMaintenance> = emptyList(),
    val statusFilter: MaintenanceStatus? = null,
    val busy: Boolean = false,
    val catalogLoaded: Boolean = false,
    val requiresRefresh: Boolean = false,
    val feedback: String? = null,
    val draft: MaintenanceDraft? = null,
    val confirmation: MaintenanceConfirmation? = null
) {
    val canRead
        get() = role in setOf(
            AppRole.ADMIN,
            AppRole.PARKING_LEADER,
            AppRole.MAINTENANCE_TEAM
        )
    val canPlan get() = role == AppRole.ADMIN || role == AppRole.PARKING_LEADER
    val canArchive get() = role == AppRole.ADMIN
    val canCreate get() = canPlan && catalogLoaded && !busy && !requiresRefresh && selectedParkingId != null && equipment.isNotEmpty()
    val visibleItems get() = items.filter { statusFilter == null || it.status == statusFilter }
    fun allowsEdit(item: RemoteMaintenance) =
        canPlan && catalogLoaded && !requiresRefresh && !busy && item in items &&
                item.remoteParkingId == selectedParkingId && item.status == MaintenanceStatus.PENDING

    fun allowedActions(item: RemoteMaintenance): List<MaintenanceAction> {
        if (!canRead || !catalogLoaded || requiresRefresh || busy || item !in items || item.remoteParkingId != selectedParkingId) return emptyList()
        return buildList {
            if (item.status == MaintenanceStatus.PENDING && !item.equipmentRetired) add(
                MaintenanceAction.START
            )
            if (item.status == MaintenanceStatus.IN_PROGRESS) add(MaintenanceAction.COMPLETE)
            if (canPlan && item.status in setOf(
                    MaintenanceStatus.PENDING,
                    MaintenanceStatus.IN_PROGRESS
                )
            ) add(MaintenanceAction.CANCEL)
            if (canArchive && item.status in setOf(
                    MaintenanceStatus.PENDING,
                    MaintenanceStatus.CANCELLED
                )
            ) add(MaintenanceAction.ARCHIVE)
        }
    }

    fun validDraft(candidate: MaintenanceDraft): Boolean =
        canPlan && catalogLoaded && !requiresRefresh && !busy &&
                candidate.parkingId == selectedParkingId && candidate.details.validationError == null &&
                equipment.any { it.remoteId == candidate.details.remoteEquipmentId && it.remoteParkingId == candidate.parkingId } &&
                (candidate.original == null || allowsEdit(candidate.original))
}
