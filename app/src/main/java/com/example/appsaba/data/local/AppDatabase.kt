package com.example.appsaba.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.appsaba.data.local.dao.IncidentDao
import com.example.appsaba.data.local.dao.ParkingDao
import com.example.appsaba.data.local.dao.ScheduledMaintenanceDao
import com.example.appsaba.data.local.dao.ServiceDao
import com.example.appsaba.data.local.dao.UserDao
import com.example.appsaba.data.local.entity.IncidentEntity
import com.example.appsaba.data.local.entity.ParkingEntity
import com.example.appsaba.data.local.entity.ScheduledMaintenanceEntity
import com.example.appsaba.data.local.entity.ServiceEntity
import com.example.appsaba.data.local.entity.UserEntity

/** Una base SQLite local para las cinco Entities de Saba. */
@Database(
    entities = [
        UserEntity::class,
        ParkingEntity::class,
        ServiceEntity::class,
        IncidentEntity::class,
        ScheduledMaintenanceEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun parkingDao(): ParkingDao
    abstract fun serviceDao(): ServiceDao
    abstract fun incidentDao(): IncidentDao
    abstract fun scheduledMaintenanceDao(): ScheduledMaintenanceDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `remote_parkings` (
                    `id` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `address` TEXT NOT NULL,
                    `commune` TEXT NOT NULL,
                    `totalSpaces` INTEGER NOT NULL,
                    `freeSpaces` INTEGER NOT NULL,
                    `isActive` INTEGER NOT NULL,
                    `revision` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `lastSyncedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )""".trimIndent())
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE parkings ADD COLUMN remoteId INTEGER")
                db.execSQL("ALTER TABLE parkings ADD COLUMN revision INTEGER")
                db.execSQL("ALTER TABLE parkings ADD COLUMN remoteUpdatedAt INTEGER")
                db.execSQL("ALTER TABLE parkings ADD COLUMN lastSyncedAt INTEGER")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_parkings_remoteId ON parkings (remoteId)")
                db.execSQL("""INSERT OR IGNORE INTO parkings
                    (id, name, address, commune, totalSpaces, freeSpaces, isActive,
                     remoteId, revision, remoteUpdatedAt, lastSyncedAt)
                    SELECT -(id+1), name, address, commune, totalSpaces, freeSpaces, isActive,
                           id, revision, updatedAt, lastSyncedAt
                    FROM remote_parkings WHERE id >= 0 AND id < 9223372036854775807""".trimIndent())
                db.execSQL("DROP TABLE IF EXISTS remote_parkings")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `scheduled_maintenances` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `parkingId` INTEGER NOT NULL,
                    `serviceId` INTEGER NOT NULL,
                    `scheduledDate` INTEGER NOT NULL,
                    `description` TEXT NOT NULL,
                    `maintenanceType` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `technicianName` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    FOREIGN KEY(`parkingId`) REFERENCES `parkings`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`serviceId`) REFERENCES `services`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )""".trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_scheduled_maintenances_parkingId` ON `scheduled_maintenances` (`parkingId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_scheduled_maintenances_serviceId` ON `scheduled_maintenances` (`serviceId`)")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "saba_database"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build().also { database -> INSTANCE = database }
            }
        }
    }
}
