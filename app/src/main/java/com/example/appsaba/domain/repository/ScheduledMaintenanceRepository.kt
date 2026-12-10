package com.example.appsaba.domain.repository

import com.example.appsaba.domain.model.ScheduledMaintenance
import kotlinx.coroutines.flow.Flow

interface ScheduledMaintenanceRepository {
    fun observeAll(): Flow<List<ScheduledMaintenance>>
    fun observeByParking(parkingId: Long): Flow<List<ScheduledMaintenance>>
    suspend fun insert(item: ScheduledMaintenance): Long
    suspend fun update(item: ScheduledMaintenance): Int
    suspend fun delete(item: ScheduledMaintenance): Int
}
