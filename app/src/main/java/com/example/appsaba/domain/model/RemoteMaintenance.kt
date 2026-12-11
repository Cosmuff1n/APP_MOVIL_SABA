package com.example.appsaba.domain.model

import java.time.LocalDate
import java.time.ZoneId

private val businessZone = ZoneId.of("America/Santiago")
fun maintenanceToday(): LocalDate = LocalDate.now(businessZone)
fun parseMaintenanceDate(value: String): LocalDate? = runCatching {
    require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(value))
    LocalDate.parse(value).also { require(it.year in 2000..2100) }
}.getOrNull()

enum class MaintenanceStatus(val label: String) {
    PENDING("Pendiente"), IN_PROGRESS("En ejecución"), COMPLETED("Completado"), CANCELLED("Cancelado")
}
enum class MaintenanceAction(val route: String, val label: String) {
    START("start", "Iniciar"), COMPLETE("complete", "Completar"), CANCEL("cancel", "Cancelar trabajo"), ARCHIVE("", "Archivar")
}
data class RemoteMaintenance(
    val remoteId: Long, val remoteParkingId: Long, val remoteEquipmentId: Long,
    val equipmentName: String, val title: String, val notes: String,
    val scheduledDate: String, val intervalDays: Int, val status: MaintenanceStatus,
    val revision: Long, val updatedAt: Long, val previousId: Long?, val equipmentRetired: Boolean
)
data class MaintenanceDetails(
    val remoteEquipmentId: Long? = null,
    val title: String = "",
    val notes: String = "",
    val scheduledDate: String = maintenanceToday().toString(),
    val intervalDays: String = "0"
) {
    val validationError: String? get() = when {
        remoteEquipmentId == null || remoteEquipmentId <= 0 -> "Selecciona un equipo remoto."
        title.isBlank() || title.length > 150 -> "Título obligatorio (máximo 150 caracteres)."
        notes.length > 1000 -> "Observaciones: máximo 1000 caracteres."
        parseMaintenanceDate(scheduledDate) == null -> "Fecha válida en formato AAAA-MM-DD (2000–2100)."
        intervalDays.toIntOrNull()?.let { it in 0..365 } != true -> "Intervalo de 0 a 365 días."
        else -> null
    }
}
