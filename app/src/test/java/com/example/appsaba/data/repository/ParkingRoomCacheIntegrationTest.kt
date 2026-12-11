package com.example.appsaba.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.appsaba.data.local.AppDatabase
import com.example.appsaba.data.local.datasource.ParkingLocalDataSourceImpl
import com.example.appsaba.data.local.entity.ParkingEntity
import com.example.appsaba.data.local.entity.ServiceEntity
import com.example.appsaba.data.remote.datasource.ParkingRemoteDataSource
import com.example.appsaba.data.remote.dto.Ec2ParkingDto
import io.mockk.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ParkingRoomCacheIntegrationTest {
    private lateinit var database: AppDatabase
    private val remote = mockk<ParkingRemoteDataSource>()
    private lateinit var repository: ParkingRepositoryImpl

    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repository = ParkingRepositoryImpl(ParkingLocalDataSourceImpl(database.parkingDao()), remote, database)
    }
    @After fun close() { database.close() }

    @Test fun removedParkingIsHiddenButForeignKeysAndLocalParkingSurvive() = runBlocking {
        val parkingDao = database.parkingDao()
        val localId = parkingDao.insert(ParkingEntity(name = "Local", address = "A"))
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(7, "Centro"), Ec2ParkingDto(9, "Norte"))
        repository.refreshRemote("token")
        val serviceId = database.serviceDao().insert(ServiceEntity(parkingId = -8L, name = "Barrera local", type = "barrier"))
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(9, "Norte actualizado"))
        repository.refreshRemote("token")
        assertEquals(listOf(9L), repository.observeRemote().first().mapNotNull { it.remoteId })
        assertNotNull(parkingDao.getById(-8L))
        assertNull(parkingDao.getById(-8L)?.lastSyncedAt)
        assertEquals(-8L, database.serviceDao().getById(serviceId)?.parkingId)
        assertEquals(localId, repository.observeAll().first().single().id)
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(7, "Centro recuperado"))
        repository.refreshRemote("token")
        assertEquals(-8L, repository.observeRemote().first().single().id)
        assertNotNull(database.serviceDao().getById(serviceId))
    }
    @Test fun emptySnapshotDoesNotRemoveLocalParking() = runBlocking {
        database.parkingDao().insert(ParkingEntity(name = "Local", address = "A"))
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(7, "Centro"))
        repository.refreshRemote("token")
        coEvery { remote.list("token") } returns emptyList()
        repository.refreshRemote("token")
        assertTrue(repository.observeRemote().first().isEmpty())
        assertEquals(1, repository.observeAll().first().size)
    }
}
