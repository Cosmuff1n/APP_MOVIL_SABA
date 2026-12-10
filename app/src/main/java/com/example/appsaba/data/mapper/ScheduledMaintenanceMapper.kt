package com.example.appsaba.data.mapper

import com.example.appsaba.data.local.entity.ScheduledMaintenanceEntity
import com.example.appsaba.domain.model.ScheduledMaintenance

fun ScheduledMaintenanceEntity.toDomain() = ScheduledMaintenance(
    id = id,
    parkingId = parkingId,
    serviceId = serviceId,
    scheduledDate = scheduledDate,
    description = description,
    maintenanceType = maintenanceType,
    status = status,
    technicianName = technicianName,
    createdAt = createdAt
)

fun ScheduledMaintenance.toEntity() = ScheduledMaintenanceEntity(
    id = id,
    parkingId = parkingId,
    serviceId = serviceId,
    scheduledDate = scheduledDate,
    description = description,
    maintenanceType = maintenanceType,
    status = status,
    technicianName = technicianName,
    createdAt = createdAt
)
