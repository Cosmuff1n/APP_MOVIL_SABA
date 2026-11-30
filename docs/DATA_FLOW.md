# SABA: Flujo de datos y sincronización

- [SABA: Flujo de datos y sincronización](#saba-flujo-de-datos-y-sincronización)
- [1. Flujo general](#1-flujo-general)
- [2. Integración con Room y sincronización](#2-integración-con-room-y-sincronización)


# 1. Flujo general

En [ARCHITECTURE.md](ARCHITECTURE.md) se define el flujo unidireccional de UI → ViewModel → Repository → fuentes de datos y el retorno reactivo mediante Flow/StateFlow. Room conserva los datos locales; Retrofit comunica Android con el BFF. El diseño no implica una cola de escritura offline ni sincronización bidireccional comprobada.

Para el diagrama completo Android → BFF → microservicios, consultar [ARCHITECTURE.md](ARCHITECTURE.md).

# 2. Integración con Room y sincronización

El backend no reemplazará `ParkingRepositoryImpl.kt`, `ParkingRemoteDataSource.kt` ni la persistencia local de Android.

Actualmente el repositorio Android puede solicitar estacionamientos remotos, convertirlos en entidades de caché y guardarlos con `ParkingLocalDataSource`. También dispone de acciones remotas para crear, renombrar, cambiar activación y eliminar estacionamientos. Cuando se implemente el BFF, esas operaciones seguirán usando los contratos del capítulo 9, cambiando únicamente la dirección remota y el contrato si fuera estrictamente necesario.

Se deberá definir y probar:

- Lectura remota y actualización de caché Room.
- Respuesta visible cuando el servidor no está disponible.
- Actualización de la caché después de un CRUD exitoso.
- Conflictos de edición mediante `revision`.
- Integridad de incidentes asociados al eliminar estacionamientos.
- Comportamiento de las modificaciones hechas sin conexión.

**Advertencia:** tener caché de lectura no implica disponer de una cola de sincronización offline ni de sincronización bidireccional automática; eso requeriría diseñarse y probarse explícitamente.

**Flujos observados:** [API_ENDPOINTS.md](API_ENDPOINTS.md)

**Persistencia reactiva:** [DATABASE.md](DATABASE.md).
