package com.example.appsaba.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.appsaba.data.local.entity.ScheduledMaintenanceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledMaintenanceDao {
    @Query("SELECT * FROM scheduled_maintenances ORDER BY scheduledDate ASC")
    fun observeAll(): Flow<List<ScheduledMaintenanceEntity>>

    @Query("SELECT * FROM scheduled_maintenances WHERE parkingId = :parkingId ORDER BY scheduledDate ASC")
    fun observeByParking(parkingId: Long): Flow<List<ScheduledMaintenanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScheduledMaintenanceEntity): Long

    @Update
    suspend fun update(entity: ScheduledMaintenanceEntity): Int

    @Delete
    suspend fun delete(entity: ScheduledMaintenanceEntity): Int
}
