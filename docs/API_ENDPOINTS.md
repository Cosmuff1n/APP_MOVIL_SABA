# SABA: Contratos API y endpoints
- [SABA: Contratos API y endpoints](#saba-contratos-api-y-endpoints)
  - [Lectura del contrato](#lectura-del-contrato)
  - [1. Parking (8081)](#1-parking-8081)
  - [2. Equipos — Parking](#2-equipos--parking)
  - [3. Incidents (8082)](#3-incidents-8082)
  - [4. Maintenance (8083)](#4-maintenance-8083)
  - [5. Respuestas y errores](#5-respuestas-y-errores)

## Lectura del contrato

Rutas verificadas en los controladores de BFF y servicios del proyecto base de diciembre, más los parches 08 y 10A (sin cambios de API). Acceso desde Android: `BFF_API_BASE_URL` HTTPS. Todos los endpoints de negocio requieren `Authorization: Bearer <access_token>`. JSON para cuerpos de POST/PUT/PATCH. `id`, `parkingId`, `serviceId` en rutas son IDs remotos, nunca claves Room. Para permisos consultar [SECURITY.md](SECURITY.md).

## 1. Parking (8081)

| Método | Ruta | Operación | Datos |
|---|---|---|---|
| GET | `/api/parking` | Listar | — |
| GET | `/api/parking/{id}` | Detalle | — |
| POST | `/api/parking` | Crear | `name`, `address`, `commune`, `totalSpaces`, `freeSpaces`, `isActive` |
| PATCH | `/api/parking/{id}` | Editar | `revision` + uno o más campos editables |
| DELETE | `/api/parking/{id}` | Eliminar | Encabezado `If-Match: <revision>` |

`ParkingDto`: `id`, `name`, `address`, `commune`, `totalSpaces`, `freeSpaces`, `isActive`, `revision`, `updatedAt`, `status`. POST no admite identidad, revisión, fecha o estado del servidor. Capacidad y plazas libres no negativas; plazas libres <= capacidad. Nombre obligatorio (máx. 150), dirección máx. 255, comuna máx. 120. La eliminación puede fallar por restricciones de integridad de equipos.

Ejemplo de POST (datos ficticios):

```json
{"name":"Parking de prueba","address":"Dirección de prueba","commune":"Santiago","totalSpaces":100,"freeSpaces":80,"isActive":true}
```

Ejemplo de PATCH (usar la revisión devuelta por GET):

```json
{"revision":0,"freeSpaces":75}
```

## 2. Equipos — Parking

Base: `/api/parking/{parkingId}/services`.

| Método | Sufijo | Operación |
|---|---|---|
| GET | ninguno | Listar equipos no retirados |
| GET | `/{serviceId}` | Detalle |
| POST | ninguno | Crear equipo |
| PUT | `/{serviceId}` | Actualizar equipo con `revision` |
| DELETE | `/{serviceId}` | Retiro lógico con `If-Match` |

`EquipmentRequest`: `name` (150), `type` (100), `detail` (500), `status`, `problem` (500), `revision` solo en actualización. Nombre, tipo y estado obligatorios. Estados: `operativo`, `degradado`, `fuera-servicio`. Respuesta `EquipmentDto` agrega `id`, `parkingId`, `updatedAt`, `revision`. El retiro oculta el equipo del catálogo activo y conserva referencias históricas.

```json
{"name":"Barrera entrada","type":"barriers","detail":"Acceso principal","status":"operativo"}
```

## 3. Incidents (8082)

| Método | Ruta | Operación |
|---|---|---|
| GET | `/api/incidents` | Listar; filtros opcionales `parkingId`, `serviceId` |
| GET | `/api/incidents/{id}` | Detalle |
| POST | `/api/incidents` | Registrar |
| PUT | `/api/incidents/{id}` | Editar o resolver |

`IncidentDto`: `id`, `ticketCode`, `parkingId`, `serviceId`, `reporterName`, `failureType`, `description`, `status`, `reportedAt`, `isResolved`, `resolvedByName`, `resolutionDescription`, `resolvedAt`. No incluye IDs Room, URI de evidencia ni revisión en el contrato HTTP. El servidor asigna ID y fechas; el ticket es único. POST requiere ticket, vínculos remotos válidos, tipo y descripción; valida el equipo contra Parking. PUT no cambia identidad, ticket, vínculos ni fechas; exige `failureType`, `description`, `status` e `isResolved`. Una incidencia resuelta no se vuelve a editar ni reabrir. Estado: `degradado` o `fuera-servicio`.

POST de ejemplo (reemplazar IDs por los del catálogo remoto):

```json
{"ticketCode":"DEMO-001","parkingId":1,"serviceId":2,"reporterName":"Operador de prueba","failureType":"Falla de barrera","description":"No responde a la apertura","status":"fuera-servicio"}
```

PUT de resolución:

```json
{"failureType":"Falla de barrera","description":"No responde a la apertura","status":"fuera-servicio","isResolved":true,"resolvedByName":"Técnico de prueba","resolutionDescription":"Se verificó la recuperación del equipo"}
```

No existe DELETE de incidencias. Límites: ticket 60, nombres 150, tipo 120, descripción 240, resolución 300 caracteres. Los nombres declarados en el ticket no equivalen a auditoría de identidad inmutable.

## 4. Maintenance (8083)

Base: `/api/parking/{parkingId}/maintenances`.

| Método | Sufijo | Operación | Concurrencia |
|---|---|---|---|
| GET | ninguno | Listar | — |
| GET | `/{id}` | Detalle | — |
| POST | ninguno | Programar | `clientKey` UUID, sin revisión |
| PUT | `/{id}` | Editar pendiente | `revision` en JSON, sin `clientKey` |
| POST | `/{id}/start` | Iniciar | `If-Match` |
| POST | `/{id}/complete` | Completar | `If-Match` |
| POST | `/{id}/cancel` | Cancelar | `If-Match` |
| DELETE | `/{id}` | Archivar pendiente/cancelado | `If-Match` |

`MaintenanceRequest`: `serviceId`, `title` (máx. 150), `notes` (máx. 1000), `scheduledDate` ISO `AAAA-MM-DD` (2000–2100), `intervalDays` (0–365), `clientKey` (UUID para alta), `revision` (edición). `0` significa tarea única. Respuesta `MaintenanceDto`: `id`, `parkingId`, `serviceId`, `equipmentName`, `title`, `notes`, `scheduledDate`, `intervalDays`, `status`, `revision`, `updatedAt`, `previousId`, `equipmentRetired`. El siguiente mantenimiento se crea al completar una tarea recurrente si el equipo sigue activo; omite períodos vencidos y mantiene el anclaje al calendario original.

```json
{"serviceId":2,"title":"Revisión preventiva","notes":"Verificar sensores","scheduledDate":"2026-12-20","intervalDays":30,"clientKey":"1c6d3d0a-3e85-4a1d-8c0d-0beaaaba1a72"}
```

Ejemplo de transición (desde un entorno con token válido; usar ID y revisión actuales):

```http
POST /api/parking/1/maintenances/3/start
Authorization: Bearer <access_token>
If-Match: 0
```

## 5. Respuestas y errores

| Código | Interpretación |
|---|---|
| 200 | Consulta o modificación exitosa |
| 201 | Creación, con `Location` en los controladores de negocio |
| 204 | Eliminación/retiro/archivo sin cuerpo |
| 400 | Datos, ruta o encabezado inválidos |
| 401 | Token inválido o ausente |
| 403 | Rol insuficiente |
| 404 | Recurso inexistente |
| 409 | Conflicto de revisión, integridad, ticket duplicado o transición inválida |
| 503 | Dependencia HTTP no disponible (según manejador) |

No asumir que todos los servicios devuelven exactamente el mismo cuerpo de error. Ante 409, refrescar y revisar antes de reintentar. Las revisiones son valores del servidor; no incrementarlas arbitrariamente en el cliente. Ante fallo de red tras un POST, comprobar el resultado antes de repetirlo. Incidents usa código de ticket único; Maintenance ofrece idempotencia por `clientKey` para solicitudes equivalentes.
