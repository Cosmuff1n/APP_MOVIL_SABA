package com.example.appsaba.data.remote.dto

data class MaintenanceDto(
    val id: Long?,
    val parkingId: Long?,
    val serviceId: Long?,
    val equipmentName: String?,
    val title: String?,
    val notes: String?,
    val scheduledDate: String?,
    val intervalDays: Int?,
    val status: String?,
    val revision: Long?,
    val updatedAt: Long?,
    val previousId: Long?,
    val equipmentRetired: Boolean?
)

data class MaintenanceRequestDto(
    val serviceId: Long, val title: String, val notes: String, val scheduledDate: String,
    val intervalDays: Int, val clientKey: String? = null, val revision: Long? = null
)
