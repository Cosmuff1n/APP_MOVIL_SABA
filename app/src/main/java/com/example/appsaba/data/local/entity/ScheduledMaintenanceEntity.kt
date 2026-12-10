package com.example.appsaba.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scheduled_maintenances",
    foreignKeys = [
        ForeignKey(
            entity = ParkingEntity::class,
            parentColumns = ["id"],
            childColumns = ["parkingId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["parkingId"]),
        Index(value = ["serviceId"])
    ]
)
data class ScheduledMaintenanceEntity(
    @PrimaryKey(autoGenerate = true)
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
