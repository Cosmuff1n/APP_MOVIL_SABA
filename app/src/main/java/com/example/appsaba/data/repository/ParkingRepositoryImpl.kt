package com.example.appsaba.data.repository

import com.example.appsaba.domain.model.Parking
import com.example.appsaba.domain.model.ParkingDetails
import com.example.appsaba.data.remote.dto.Ec2ParkingDto
import kotlinx.coroutines.CancellationException
import com.example.appsaba.domain.repository.ParkingRepository
import com.example.appsaba.data.local.datasource.ParkingLocalDataSource
import com.example.appsaba.data.local.entity.ParkingEntity
import com.example.appsaba.data.remote.datasource.ParkingRemoteDataSource
import com.example.appsaba.data.mapper.toDomain
import com.example.appsaba.data.mapper.toEntity
import com.example.appsaba.data.mapper.toCachedEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.map
import androidx.room.withTransaction
import com.example.appsaba.data.local.AppDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Un solo repositorio para datos locales y cache de parkings remotos del BFF. */
class ParkingRepositoryImpl @Inject constructor(
    private val source: ParkingLocalDataSource,
    private val remote: ParkingRemoteDataSource,
    private val database: AppDatabase? = null
) : ParkingRepository {
    // Serializa escrituras/consultas remotas incluso entre instancias Hilt.
    companion object {
        private val cacheLock = Mutex()
    }

    private suspend fun cacheTransaction(block: suspend () -> Unit) {
        if (database != null) database.withTransaction { block() } else block()
    }

    override fun observeAll() = source.observeAll().map { it.map(ParkingEntity::toDomain) }
    override fun observeActive() = source.observeActive().map { it.map(ParkingEntity::toDomain) }
    override fun observeRemote() = source.observeRemote().map { it.map(ParkingEntity::toDomain) }
    override suspend fun getById(parkingId: Long) = source.getById(parkingId)?.toDomain()
    override suspend fun insert(parking: Parking) = source.insert(parking.toEntity())
    override suspend fun update(parking: Parking) = source.update(parking.toEntity())
    override suspend fun delete(parking: Parking) = source.delete(parking.toEntity())

    override suspend fun refreshRemote(token: String) =
        cacheLock.withLock { refreshRemoteLocked(token) }

    private suspend fun refreshRemoteLocked(token: String) {
        // Una respuesta fallida o invalida nunca invalida la cache anterior.
        val snapshot = remote.list(token)
        require(snapshot.all { it.id >= 0 && it.id < Long.MAX_VALUE }) { "ID remoto invalido" }
        require(snapshot.map { it.id }.toSet().size == snapshot.size) { "IDs remotos duplicados" }
        val now = System.currentTimeMillis()
        val entries = snapshot.map { it.toCachedEntity(now) }
        cacheTransaction {
            entries.forEach { source.upsertRemote(it) }
            source.hideMissingRemote(snapshot.map { it.id }.toSet())
        }
    }

    override suspend fun createRemote(token: String, name: String) = cacheLock.withLock {
        remote.create(token, name); refreshRemoteLocked(token)
    }

    override suspend fun createRemoteDetails(token: String, details: ParkingDetails): Boolean =
        cacheLock.withLock {
            cacheSavedParking(remote.createDetails(token, details))
        }

    override suspend fun updateRemoteDetails(
        token: String,
        parking: Parking,
        details: ParkingDetails
    ): Boolean = cacheLock.withLock {
        cacheSavedParking(
            remote.updateDetails(
                token,
                remoteId(parking),
                revision(parking),
                details
            )
        )
    }

    // La escritura remota ya termino. Un fallo de cache no debe inducir a repetir el POST.
    private suspend fun cacheSavedParking(saved: Ec2ParkingDto): Boolean = try {
        source.upsertRemote(saved.toCachedEntity(System.currentTimeMillis()))
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        false
    }

    override suspend fun renameRemote(token: String, parking: Parking, name: String) =
        cacheLock.withLock {
            remote.rename(token, remoteId(parking), revision(parking), name); refreshRemoteLocked(
            token
        )
        }

    override suspend fun toggleRemote(token: String, parking: Parking) = cacheLock.withLock {
        remote.toggle(
            token,
            remoteId(parking),
            revision(parking),
            !parking.isActive
        ); refreshRemoteLocked(token)
    }

    override suspend fun deleteRemote(token: String, parking: Parking) = cacheLock.withLock {
        remote.delete(token, remoteId(parking), revision(parking))
        source.deleteCachedRemote(remoteId(parking))
        refreshRemoteLocked(token)
    }

    private fun remoteId(parking: Parking): Long =
        requireNotNull(parking.remoteId) { "Parking no remoto" }

    private fun revision(parking: Parking): Long =
        requireNotNull(parking.revision) { "Falta revision remota" }
}
