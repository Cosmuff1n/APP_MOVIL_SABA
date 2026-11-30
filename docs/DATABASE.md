# SABA: Persistencia local y remota

- [SABA: Persistencia local y remota](#saba-persistencia-local-y-remota)
- [1. Persistencia de datos](#1-persistencia-de-datos)
    - [Documentar las entidades, DAOs, relaciones, repositorios y operaciones realizadas con Room.](#documentar-las-entidades-daos-relaciones-repositorios-y-operaciones-realizadas-con-room)
  - [1.1 Entidades](#11-entidades)
  - [1.2 Data Access Objects (DAO)](#12-data-access-objects-dao)
  - [1.3 Repositorios y fuentes de datos](#13-repositorios-y-fuentes-de-datos)
    - [1.3.1 AppDatabase.kt](#131-appdatabasekt)
    - [1.3.2 ParkingLocalDataSource.kt](#132-parkinglocaldatasourcekt)
- [2. Diseño inicial de persistencia backend](#2-diseño-inicial-de-persistencia-backend)
  - [2.1 Persistencia y migraciones en el backend](#21-persistencia-y-migraciones-en-el-backend)


# 1. Persistencia de datos

### Documentar las entidades, DAOs, relaciones, repositorios y operaciones realizadas con Room.

SABA utiliza Room como mecanismo de persistencia local, permitiendo almacenar información en una base de datos SQLite dentro del dispositivo Android.

La gestión de los datos sigue la estructura definida en el proyecto, separando entidades, DAOs, fuentes de datos y repositorios.

## 1.1 Entidades

Las entidades representan las tablas utilizadas para almacenar la información local.

| **Entidad**      | **Responsabilidad**                                          |
| ---------------- | ------------------------------------------------------------ |
| `UserEntity`     | Almacenar información local de usuarios.                     |
| `IncidentEntity` | Representar los incidentes registrados.                      |
| `ParkingEntity`  | Representar los estacionamientos.                            |
| `ServiceEntity`  | Representar los servicios asociados al contexto operacional. |

Los campos, claves primarias y relaciones deben documentarse a partir de las declaraciones reales de cada entidad.

**Por qué existe:** Room necesita una clase anotada para saber cómo crear y leer la tabla SQL. `@Entity(tableName = "parkings")` le dice "crea una tabla llamada `parkings`" y cada propiedad se vuelve una columna. `@PrimaryKey(autoGenerate = true)` delega en SQLite la generación del `id`, para no tener que inventarlo a mano.

**Por qué no es lo mismo que `Parking` (domain):** porque si mañana cambias un detalle de la tabla (por ejemplo, agregar una columna interna de auditoría), no quieres que ese detalle "se filtre" al resto de la app. `ParkingEntity` es la representación de la fila en SQLite; `Parking` es el concepto de negocio.

Representa la estructura de la tabla `parkings` en SQLite:

```kotlin
package com.example.appsaba.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parkings")
data class ParkingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val address: String,
    val commune: String = "",
    val totalSpaces: Int = 0,
    val freeSpaces: Int = 0,
    val isActive: Boolean = true
)
```


## 1.2 Data Access Objects (DAO)

Los DAOs proporcionan los métodos necesarios para interactuar con SQLite mediante Room.

Los archivos correspondientes son:

- UserDao.kt
- IncidentDao.kt
- ParkingDao.kt
- ServiceDao.kt

Estos componentes encapsulan las consultas y operaciones de acceso a los datos.

**Por qué existe:** el DAO (*Data Access Object*) es el único lugar del proyecto donde se escribe SQL. Room genera automáticamente la implementación de esta interfaz a partir de las anotaciones (`@Query`, `@Insert`, `@Query` para `DELETE`), así que nunca escribes el código que ejecuta esas consultas, solo la firma.

**Qué sentido tiene:** que `observeAll()` devuelva `Flow<List<ParkingEntity>>` (en vez de una lista simple) significa que Room **emite un nuevo valor automáticamente cada vez que la tabla cambia**. Eso es lo que permite que, más adelante, el ViewModel "escuche" la tabla y la UI se actualice sola sin tener que refrescar manualmente.

**¿Qué es `Flow` exactamente?** Es un flujo de datos asíncrono de Kotlin: en vez de pedir un valor una sola vez (como hace una función `suspend fun observe(): List<Parking>`), un `Flow` representa **una secuencia de valores en el tiempo** a la que alguien se "suscribe" con `.collect { ... }`. Pensarlo como una especie de "radio" al que te sintonizas: no pides un dato puntual, sino que te quedas escuchando y te avisan cada vez que hay uno nuevo.

Aplicado a `observeAll(): Flow<List<ParkingEntity>>`:
- Es un flujo **frío** (*cold*): no hace nada hasta que alguien lo colecciona
- Room se encarga de **emitir una nueva lista completa cada vez que la tabla `parkings` cambia** (un `INSERT` o `DELETE`), sin que nadie tenga que pedirlo explícitamente ni volver a ejecutar la consulta a mano.
- Se cancela solo: cuando el que está coleccionando desaparece (por ejemplo, la pantalla se cierra y `viewModelScope` se cancela), Room deja de emitir y libera los recursos.
- Es la base de que toda la cadena Room → Repository → ViewModel → Compose sea **reactiva**: un cambio en SQLite se propaga solo hasta la UI, sin botones de "refrescar" ni *polling*.

Define las operaciones de base de datos. Retorna `Flow` para observación reactiva:

```kotlin
package com.example.appsaba.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.appsaba.data.local.entity.ParkingEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkingDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(parking: ParkingEntity): Long

    @Update
    suspend fun update(parking: ParkingEntity): Int

    @Delete
    suspend fun delete(parking: ParkingEntity): Int

    @Query("SELECT * FROM parkings ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<ParkingEntity>>

    @Query("SELECT * FROM parkings WHERE isActive = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeActive(): Flow<List<ParkingEntity>>

    @Query("SELECT * FROM parkings WHERE id = :parkingId LIMIT 1")
    suspend fun getById(parkingId: Long): ParkingEntity?
}
```

## 1.3 Repositorios y fuentes de datos

La aplicación separa las operaciones de almacenamiento de la lógica de presentación.

Por ejemplo, el acceso a los incidentes sigue la siguiente estructura:

```
IncidentViewModel → IncidentRepository → IncidentRepositoryImpl → IncidentLocalDataSource → IncidentDao → Room
```

De esta manera, la interfaz no necesita acceder directamente a la base de datos.

La integración posterior con fuentes remotas deberá respetar esta misma separación de responsabilidades.

### 1.3.1 AppDatabase.kt
**Por qué existe:** es el punto único de acceso a la base de datos física. `@Database(entities = [...], version = 1)` le dice a Room qué tablas debe crear y en qué versión de esquema está la base; `abstract fun parkingDao()` expone el DAO para que Hilt pueda inyectarlo en otros lugares. Solo debe existir **una instancia** de esta clase en toda la app (por eso más adelante se inyecta como `@Singleton`).

```kotlin
package com.example.appsaba.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.appsaba.data.local.entity.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserEntity::class,
        ParkingEntity::class,
        ServiceEntity::class,
        IncidentEntity::class
    ],
    version = 2,
    exportSchema = false // MVP: pendiente configurar exportacion y migraciones versionadas
)
```

### 1.3.2 ParkingLocalDataSource.kt
**¿Por qué existe si ya tenemos el DAO?** Esta es la pregunta obligada, porque en este proyecto `ParkingLocalDataSourceImpl` solo **delega 1:1** cada método al `ParkingDao` — no agrega ninguna lógica propia. La razón de que exista igual no es técnica sino de **desacoplamiento de capas**:

- El `ParkingDao` es una interfaz de **Room**: sus tipos, anotaciones (`@Dao`, `@Query`, `@Insert`) y semántica solo tienen sentido porque Room las entiende. Si el `Repository` inyectara el DAO directamente, quedaría atado a Room.
- El `ParkingLocalDataSource` es una interfaz **neutral**: dice "la fuente de datos local sabe `getById()`, `insert()`, etc.", sin mencionar Room para nada. La implementación (`ParkingLocalDataSourceImpl`) es la *única* clase que conoce al DAO; todo lo demás (Repository, ViewModel, UI) ni se entera de que existe.
- En pruebas, se puede reemplazar `ParkingLocalDataSource` por una implementación falsa sin tocar Room ni el dispositivo, al testear el Repository o el ViewModel de forma aislada.
- Si el día de mañana cambias Room por otra librería de persistencia, o agregas una segunda fuente local (por ejemplo, un cache en memoria), el cambio queda contenido en esta capa: el Repository no se entera.

**Siendo honestos:** en un proyecto de este tamaño, con un solo DAO y sin planes de cambiar de librería, esta capa hoy es principalmente *boilerplate* — no evita ningún bug ni agrega comportamiento. Es una decisión de **Clean Architecture por consistencia y escalabilidad a futuro**, no una necesidad técnica inmediata. Si el proyecto fuera a quedarse siempre así de simple, se podría inyectar el `ParkingDao` directamente en el Repository sin perder nada hoy; la ventaja de mantener el `DataSource` aparece recién cuando el proyecto crece (más fuentes de datos, más pruebas, cambios de librería).

Abstrae las llamadas directas al DAO:

```kotlin
package com.example.appsaba.data.local.datasource

import com.example.appsaba.data.local.entity.ParkingEntity
import com.example.appsaba.data.local.ParkingDao
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface ParkingLocalDataSource {
    fun observeAll(): Flow<List<ParkingEntity>>
    fun observeActive(): Flow<List<ParkingEntity>>
    suspend fun getById(parkingId: Long): ParkingEntity?
    suspend fun insert(parking: ParkingEntity): Long
    suspend fun update(parking: ParkingEntity): Int
    suspend fun delete(parking: ParkingEntity): Int
}

class ParkingLocalDataSourceImpl @Inject constructor(
    private val dao: ParkingDao
) : ParkingLocalDataSource {
    override fun observeAll() = dao.observeAll()
    override fun observeActive() = dao.observeActive()
    override suspend fun getById(parkingId: Long) = dao.getById(parkingId)
    override suspend fun insert(parking: ParkingEntity) = dao.insert(parking)
    override suspend fun update(parking: ParkingEntity) = dao.update(parking)
    override suspend fun delete(parking: ParkingEntity) = dao.delete(parking)
}

```

# 2. Diseño inicial de persistencia backend

> La utilización de Supabase PostgreSQL separado por servicio se documenta como despliegue realizado en [DEPLOYMENT.md](DEPLOYMENT.md); no se confirma aquí la implementación de Flyway.

## 2.1 Persistencia y migraciones en el backend

Para la persistencia del backend de SABA se propone utilizar:

- **PostgreSQL**, con una base de datos o esquema de propiedad exclusiva para cada microservicio.
- **Spring Data JPA**, mediante entidades `@Entity` y repositorios `JpaRepository`.
- **Flyway**, para migraciones SQL versionadas y repetibles en diferentes entornos.
- Validaciones de campos mediante **Jakarta Bean Validation**, donde corresponda.

Como ejemplo del diseño propuesto para SABA, `IncidentRepository` extendería `JpaRepository<IncidentEntity, Long>`, y `IncidentServiceImpl` realizaría conversiones entre `IncidentEntity` e `IncidentDto`. Se contempla configurar Flyway y la validación del esquema JPA; su implementación debe verificarse.

**Diferencia clave con Room:** PostgreSQL almacena los datos remotos compartidos. Room/SQLite conserva registros locales y caché en el dispositivo. Los IDs SQLite (`Parking.id`) y los IDs remotos (`Parking.remoteId`) no se deben mezclar. El proyecto Android ya distingue esas identidades y almacena metadatos como `revision` y `lastSyncedAt`.

No se utilizarán claves foráneas entre bases de datos de microservicios; la consistencia de referencias remotas se definirá mediante contratos y reglas de negocio.
