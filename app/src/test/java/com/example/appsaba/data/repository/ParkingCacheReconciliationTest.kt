package com.example.appsaba.data.repository

import com.example.appsaba.data.local.datasource.ParkingLocalDataSource
import com.example.appsaba.data.remote.datasource.ParkingRemoteDataSource
import com.example.appsaba.data.remote.dto.Ec2ParkingDto
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ParkingCacheReconciliationTest {
    private val local = mockk<ParkingLocalDataSource>(relaxed = true)
    private val remote = mockk<ParkingRemoteDataSource>()
    private val repository = ParkingRepositoryImpl(local, remote)

    @Test fun successfulSnapshotUpsertsBeforeHidingMissingRemoteIds() = runTest {
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(7, "Centro"), Ec2ParkingDto(9, "Norte"))
        repository.refreshRemote("token")
        coVerifyOrder {
            remote.list("token")
            local.upsertRemote(match { it.remoteId == 7L && it.id == -8L })
            local.upsertRemote(match { it.remoteId == 9L && it.id == -10L })
            local.hideMissingRemote(setOf(7L, 9L))
        }
    }
    @Test fun authoritativeEmptySnapshotHidesAllRemoteRows() = runTest {
        coEvery { remote.list("token") } returns emptyList()
        repository.refreshRemote("token")
        coVerify(exactly = 1) { local.hideMissingRemote(emptySet()) }
        coVerify(exactly = 0) { local.upsertRemote(any()) }
    }
    @Test fun failedGetDoesNotInvalidateCache() = runTest {
        coEvery { remote.list("token") } throws IllegalStateException("offline")
        assertTrue(runCatching { repository.refreshRemote("token") }.isFailure)
        coVerify(exactly = 0) { local.hideMissingRemote(any()) }
        coVerify(exactly = 0) { local.upsertRemote(any()) }
    }
    @Test fun invalidSnapshotDoesNotPartiallyUpdateCache() = runTest {
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(7, "Centro"), Ec2ParkingDto(-1, "Invalid"))
        assertTrue(runCatching { repository.refreshRemote("token") }.isFailure)
        coVerify(exactly = 0) { local.hideMissingRemote(any()) }
        coVerify(exactly = 0) { local.upsertRemote(any()) }
    }
    @Test fun duplicateServerIdsAreRejectedBeforeWriting() = runTest {
        coEvery { remote.list("token") } returns listOf(Ec2ParkingDto(7, "A"), Ec2ParkingDto(7, "B"))
        assertTrue(runCatching { repository.refreshRemote("token") }.isFailure)
        coVerify(exactly = 0) { local.hideMissingRemote(any()) }
        coVerify(exactly = 0) { local.upsertRemote(any()) }
    }
}
