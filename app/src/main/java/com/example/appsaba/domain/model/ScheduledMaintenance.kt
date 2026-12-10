package com.example.appsaba.domain.model

data class ScheduledMaintenance(
    val id: Long = 0L,
    val parkingId: Long,
    val serviceId: Long,
    val scheduledDate: Long,
    val description: String,
    val maintenanceType: String = "Preventivo Mensual",
    val status: String = "programado",
    val technicianName: String = "Equipo de Mantenimiento",
    val createdAt: Long = System.currentTimeMillis()
)
