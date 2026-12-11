package com.example.appsaba.domain.model

/** Los IDs provienen exclusivamente de PostgreSQL, nunca de ServiceEntity de Room. */
data class EquipmentParking(val remoteId: Long, val name: String, val isActive: Boolean)

data class RemoteEquipment(
    val remoteId: Long,
    val remoteParkingId: Long,
    val name: String,
    val type: String,
    val detail: String,
    val status: String,
    val problem: String?,
    val revision: Long,
    val updatedAt: Long
)

data class EquipmentDetails(
    val name: String = "",
    val type: String = "",
    val detail: String = "",
    val status: String = "operativo",
    val problem: String = ""
) {
    val validationError: String?
        get() = when {
            name.isBlank() || name.trim().length > 150 -> "Nombre obligatorio (maximo 150 caracteres)."
            type.isBlank() || type.trim().length > 100 -> "Tipo obligatorio (maximo 100 caracteres)."
            detail.trim().length > 500 || problem.trim().length > 500 -> "Detalle y problema: maximo 500 caracteres."
            status !in setOf("operativo", "degradado", "fuera-servicio") -> "Estado no valido."
            else -> null
        }
}
