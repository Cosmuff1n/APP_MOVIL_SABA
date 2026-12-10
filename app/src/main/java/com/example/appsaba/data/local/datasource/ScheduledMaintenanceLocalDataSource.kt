package com.example.appsaba.data.local.datasource

import com.example.appsaba.data.local.dao.ScheduledMaintenanceDao
import com.example.appsaba.data.local.entity.ScheduledMaintenanceEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface ScheduledMaintenanceLocalDataSource {
    fun observeAll(): Flow<List<ScheduledMaintenanceEntity>>
    fun observeByParking(parkingId: Long): Flow<List<ScheduledMaintenanceEntity>>
    suspend fun insert(entity: ScheduledMaintenanceEntity): Long
    suspend fun update(entity: ScheduledMaintenanceEntity): Int
    suspend fun delete(entity: ScheduledMaintenanceEntity): Int
}

class ScheduledMaintenanceLocalDataSourceImpl @Inject constructor(
    private val dao: ScheduledMaintenanceDao
) : ScheduledMaintenanceLocalDataSource {
    override fun observeAll() = dao.observeAll()
    override fun observeByParking(parkingId: Long) = dao.observeByParking(parkingId)
    override suspend fun insert(entity: ScheduledMaintenanceEntity) = dao.insert(entity)
    override suspend fun update(entity: ScheduledMaintenanceEntity) = dao.update(entity)
    override suspend fun delete(entity: ScheduledMaintenanceEntity) = dao.delete(entity)
}
