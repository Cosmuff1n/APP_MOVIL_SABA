# SABA: Persistencia local y remota
- [SABA: Persistencia local y remota](#saba-persistencia-local-y-remota)
  - [1. Persistencia local (Room)](#1-persistencia-local-room)
    - [1.1 Identidades y migraciones](#11-identidades-y-migraciones)
  - [2. Persistencia del backend](#2-persistencia-del-backend)
    - [2.1 Tablas remotas](#21-tablas-remotas)
    - [2.2 Separación del esquema Maintenance](#22-separación-del-esquema-maintenance)
    - [2.3 Diagnóstico no destructivo](#23-diagnóstico-no-destructivo)

## 1. Persistencia local (Room)

`AppDatabase` define la base `saba_database`, versión 3, con cuatro entidades, sus DAO y migraciones incrementales. Room administra SQLite; no equivale a una base PostgreSQL embebida. El acceso se encapsula en LocalDataSource y RepositoryImpl; Flow permite observar cambios de consultas.

| Tabla / entidad | Campos y relaciones relevantes | DAO |
|---|---|---|
| `parkings` / ParkingEntity | ID local, nombre, dirección, comuna, capacidad, libres, activo; `remoteId` único opcional, revisión y fechas de sincronización | ParkingDao |
| `services` / ServiceEntity | `parkingId` local (FK RESTRICT), nombre, tipo, detalle, estado, fecha, problema | ServiceDao |
| `incidents` / IncidentEntity | ticket único, referencias a parking/equipo/usuarios locales (RESTRICT), descripción, estado, evidencia URI local, datos de resolución | IncidentDao |
| `users` / UserEntity | Identidad local de demostración y datos de usuario | UserDao |

### 1.1 Identidades y migraciones

- 1→2: introduce `remote_parkings` como caché de la API.
- 2→3: incorpora `remoteId`, `revision`, `remoteUpdatedAt`, `lastSyncedAt` e índice único en `parkings`; traslada la caché con ID local negativo `-(remoteId+1)` y elimina la tabla auxiliar. Los IDs locales autogenerados y remotos no se mezclan.
- El parche 06 amplía la reconciliación de la caché sin modificar la versión de Room. Equipos e incidencias remotos no constituyen una réplica íntegra de las tablas locales. Maintenance programado remoto no añade una quinta entidad Room.

La URI de evidencia apunta a un recurso accesible por el dispositivo, no a un archivo compartido en PostgreSQL. No se declara sincronización offline de adjuntos.

## 2. Persistencia del backend

| Servicio | Proyecto / esquema | Tabla | Migración |
|---|---|---|---|
| Parking | Proyecto Parking, `public` | `parkings` | V1 `create_parkings` |
| Parking | Proyecto Parking, `public` | `parking_equipment` | V2 `create_equipment` |
| Incidents | Proyecto Incidents | `incidents` | V1 `create_incidents` |
| Maintenance | Proyecto Parking, `maintenance` | `scheduled_maintenance` | V1 `create_scheduled_maintenance` |

Cada servicio gestiona sus entidades mediante JPA y migraciones Flyway; `ddl-auto=validate` verifica el contrato ORM. BFF no tiene repositorios de datos de negocio. No modificar una migración ya aplicada sin analizar checksum y procedimiento de migración posterior.

### 2.1 Tablas remotas

**`parkings`**: ID generado, `name`, `address`, `commune`, `total_spaces`, `free_spaces`, `is_active`, `revision`, `updated_at`. Restricciones de nombre y capacidad (0 <= libres <= total).

**`parking_equipment`**: ID generado, `parking_id` FK a `parkings` con DELETE RESTRICT, `name`, `type`, `detail`, `status`, `problem`, `retired`, `revision`, `updated_at`. Índice `(parking_id, retired)`. El retiro es lógico; la FK impide borrar un parking mientras conserva equipos vinculados. RLS habilitado y revocación de acceso a roles `anon`, `authenticated` en V2.

**`incidents`**: ID, `ticket_code` único, `parking_id`, `service_id`, `reporter_name`, `failure_type`, `description`, `status`, `reported_at`, `is_resolved`, `resolved_by_name`, `resolution_description`, `resolved_at`, `revision`. Índices por estacionamiento, equipo y fecha. Los IDs de Parking se validan por HTTP; no hay FK distribuida. No se almacenan archivos ni URI de Android. La revisión interna JPA no se expone en `IncidentDto`.

**`maintenance.scheduled_maintenance`**: ID, `parking_id`, `equipment_id`, `equipment_name`, `client_key` único, `previous_id` único y FK a la misma tabla (RESTRICT), `title`, `notes`, `scheduled_date`, `interval_days`, `status`, `archived`, `revision`, `updated_at`. Índice por estacionamiento, equipo y fecha. Check de estados, intervalo 0–365, archivo solo cancelado y título no vacío. Los IDs de equipos y estacionamientos se validan por HTTP; se conserva el nombre histórico. La recurrencia crea un sucesor enlazado a la ocurrencia anterior.

### 2.2 Separación del esquema Maintenance

En el proyecto Parking se creó `maintenance` con rol `saba_maintenance` de LOGIN y privilegios de uso/creación en ese esquema. Se configura `search_path` y Flyway guarda su historial en `maintenance.flyway_schema_history`; no modifica el historial de Parking. V1 habilita RLS y revoca acceso público, anon y authenticated. El script `springboot/maintenance/setup_supabase.sql` debe ejecutarse una sola vez por un administrador autorizado; verificar privilegios efectivos y asignar una contraseña fuera de Git.

La creación de Maintenance fue validada en EC2 el 11 de diciembre de 2026: conexión Hikari, aplicación de V1 y Hibernate inicializado. La comprobación no implica que se haya realizado una auditoría de todos los privilegios del proyecto.

### 2.3 Diagnóstico no destructivo

```sql
SELECT version, description, success
FROM maintenance.flyway_schema_history;

SELECT table_schema, table_name
FROM information_schema.tables
WHERE table_schema = 'maintenance';
```

El resultado esperado tras el despliegue es V1 exitosa y la tabla de mantenimientos. Consultar el proyecto correspondiente para `parkings` y `incidents`. No ejecutar `DROP`, limpiar Flyway ni modificar datos reales como parte de la defensa. Véase [DEPLOYMENT.md](DEPLOYMENT.md) y [DATA_FLOW.md](DATA_FLOW.md).
