# SABA: Reglas de negocio y validaciones
- [SABA: Reglas de negocio y validaciones](#saba-reglas-de-negocio-y-validaciones)
  - [1. Reglas funcionales de la versión 3.0.0](#1-reglas-funcionales-de-la-versión-300)
  - [2. Validación entre microservicios](#2-validación-entre-microservicios)
  - [3. Ciclo de mantenimiento programado](#3-ciclo-de-mantenimiento-programado)
  - [4. Validaciones de entrada y errores](#4-validaciones-de-entrada-y-errores)

## 1. Reglas funcionales de la versión 3.0.0

| ID | Regla |
|---|---|
| RN-01 | Operaciones remotas requieren access token válido y un grupo funcional reconocido único. |
| RN-02 | Distinguir plazas disponibles de salud de equipos; estados de equipo `operativo`, `degradado`, `fuera-servicio`. |
| RN-03 | Incidencia requiere parking y equipo remotos positivos; validar pertenencia en Parking al registrar. |
| RN-04 | Ticket único; conservar fecha y descripción del incidente. Evidencia multimedia compartida no implementada. |
| RN-05 | Resolución requiere datos de resolución; registro resuelto no se edita ni reabre. |
| RN-06 | Guías apoyan diagnóstico inicial; no sustituyen protocolos autorizados. |
| RN-07 | Contacto de soporte mediante marcador; número y procedimientos de demostración requieren validación empresarial. |
| RN-08 | Mantenimiento exige equipo activo, título, fecha válida e intervalo de 0–365 días. |
| RN-09 | Informar fallos controlados; no devolver éxito ficticio ni borrar caché ante consulta fallida. |
| RN-10 | Permisos por operación en BFF y servicio; ADMIN gestiona parking/equipos, trabajadores gestionan incidencias. |
| RN-11 | Revisiones remotas en Parking, equipos y Maintenance; `If-Match` para retiros, borrado y transiciones. |
| RN-12 | Separar IDs locales y remotos; reconciliar caché de Parking sin confundir datos locales. |
| RN-13 | No existe DELETE de incidencias; retiro de equipo y archivo de mantenimiento son lógicos. |
| RN-14 | URI local no equivale a almacenamiento remoto de evidencia. |
| RN-15 | Plazas libres y capacidad no negativas; libres no supera capacidad. |
| RN-16 | Maintenance usa `clientKey` UUID único para alta; repetir solicitud equivalente devuelve registro existente, reutilizar con datos distintos genera conflicto. |

## 2. Validación entre microservicios

Al registrar una incidencia, `IncidentServiceImpl` utiliza el cliente HTTP de Parking para comprobar que el equipo pertenece al estacionamiento. Maintenance consulta el catálogo activo al programar/editar/iniciar y al gestionar la recurrencia. Si el catálogo no está disponible, el servicio no debe asumir que el equipo es válido. Los IDs son referencias remotas y no FK entre bases; no hay transacción distribuida. Los equipos retirados no se usan para nuevas programaciones.

## 3. Ciclo de mantenimiento programado

| Origen | Acción | Destino | Roles |
|---|---|---|---|
| — | Crear | PENDING | ADMIN, PARKING_LEADER |
| PENDING | Editar | PENDING | ADMIN, PARKING_LEADER |
| PENDING | Iniciar | IN_PROGRESS | ADMIN, PARKING_LEADER, MAINTENANCE_TEAM |
| PENDING / IN_PROGRESS | Cancelar | CANCELLED | ADMIN, PARKING_LEADER |
| IN_PROGRESS | Completar | COMPLETED | ADMIN, PARKING_LEADER, MAINTENANCE_TEAM |
| PENDING / CANCELLED | Archivar | CANCELLED + archived | ADMIN |

COMPLETED y CANCELLED son estados terminales para transiciones ordinarias. Archivo no es borrado físico; la operación solo permite pendientes o cancelados. Completar una tarea con intervalo positivo y equipo activo genera la siguiente ocurrencia, tomando la fecha originalmente planificada y saltando períodos ya vencidos; intervalo 0 no genera sucesor. La regla se ejecuta al completar, no mediante un cron automático. `previousId` enlaza las ocurrencias y es único. El cálculo usa la zona de negocio del servicio.

## 4. Validaciones de entrada y errores

Los DTO validan estructura y longitud; los ServiceImpl validan relaciones, permisos de operación (junto a Spring Security), fechas, estados y conflictos. La UI valida para dar feedback antes de enviar, pero el backend vuelve a validar. Ver [API_ENDPOINTS.md](API_ENDPOINTS.md) para campos, límites y códigos, y [SECURITY.md](SECURITY.md) para matriz RBAC. Los conflictos 409 requieren refrescar el recurso, no sobrescribir a ciegas. La validación de revisión no supone control optimista expuesto en todos los contratos (Incidents no expone revisión HTTP).
