package com.example.appsaba.data.repository

import com.example.appsaba.data.local.datasource.ScheduledMaintenanceLocalDataSource
import com.example.appsaba.data.local.entity.ScheduledMaintenanceEntity
import com.example.appsaba.data.mapper.toDomain
import com.example.appsaba.data.mapper.toEntity
import com.example.appsaba.domain.model.ScheduledMaintenance
import com.example.appsaba.domain.repository.ScheduledMaintenanceRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.map

class ScheduledMaintenanceRepositoryImpl @Inject constructor(
    private val source: ScheduledMaintenanceLocalDataSource
) : ScheduledMaintenanceRepository {
    override fun observeAll() = source.observeAll().map { list -> list.map(ScheduledMaintenanceEntity::toDomain) }
    override fun observeByParking(parkingId: Long) = source.observeByParking(parkingId).map { list -> list.map(ScheduledMaintenanceEntity::toDomain) }
    override suspend fun insert(item: ScheduledMaintenance) = source.insert(item.toEntity())
    override suspend fun update(item: ScheduledMaintenance) = source.update(item.toEntity())
    override suspend fun delete(item: ScheduledMaintenance) = source.delete(item.toEntity())
}
