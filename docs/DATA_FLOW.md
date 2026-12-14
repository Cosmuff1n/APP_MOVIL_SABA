# SABA: Flujo de datos y sincronización
- [SABA: Flujo de datos y sincronización](#saba-flujo-de-datos-y-sincronización)
  - [1. Flujo general](#1-flujo-general)
  - [2. Room y reconciliación](#2-room-y-reconciliación)
  - [3. Ejemplos](#3-ejemplos)
  - [4. Verificación y límites](#4-verificación-y-límites)

## 1. Flujo general

1. El Screen recibe eventos y muestra `UiState`.
2. ViewModel valida campos y coordina la operación en corrutinas.
3. RepositoryImpl delega al DataSource correspondiente; los mappers separan modelos de dominio, entidades y DTO.
4. Ruta remota: Retrofit adjunta access token y llama al BFF HTTPS; Caddy reenvía al BFF, RestClient deriva a Parking, Incidents o Maintenance.
5. Controller → Service → ServiceImpl → Repository JPA → PostgreSQL. El servicio aplica autorización y reglas; Incidents/Maintenance consultan Parking por HTTP cuando necesitan el catálogo.
6. La respuesta vuelve a Retrofit, repositorio y ViewModel; StateFlow publica estado actualizado y Compose recompone. Los errores se reflejan en UI sin convertirlos en éxito.

## 2. Room y reconciliación

La caché remota de Parking usa `remoteId` diferenciado del ID SQLite. `ParkingRepositoryImpl` obtiene y valida el snapshot antes de reconciliarlo en una operación coordinada: actualiza registros remotos, retira los que ya no aparecen según la política de caché y conserva datos estrictamente locales. Si la consulta falla no borra la caché anterior. La revisión del servidor permite detectar edición obsoleta. Un fallo de caché posterior a una escritura remota exitosa no debe inducir a repetir el alta.

Equipos, incidencias y mantenimiento remoto se consultan mediante sus contratos REST y el estado de interfaz. No se promete una copia persistente íntegra ni un sistema general de escritura offline con reintentos. Los registros Room de mantenimiento/evidencia pertenecen al flujo local; la programación remota utiliza su propio modelo.

## 3. Ejemplos

- **Alta de estacionamiento:** ADMIN envía datos validados → Parking persiste → respuesta con identidad y revisión → caché y estado actualizado.
- **Incidencia:** trabajador selecciona parking y equipo remoto → Incidents verifica vínculo mediante Parking → guarda ticket → vuelve la respuesta. Si hay fallo de red, comprobar el ticket antes de repetir.
- **Mantención:** ADMIN/Jefe programa con `clientKey` → Maintenance valida equipo → persiste tarea → trabajador inicia y completa con revisión → se crea siguiente ocurrencia cuando corresponde.

## 4. Verificación y límites

Confirmar persistencia remota desde otro dispositivo/sesión limpia, Postman autenticado o consulta de BD. Cerrar/reabrir una app por sí solo también puede mostrar caché local. El cierre de sesión no borra datos de Supabase. Probar red caída, conflictos 409, sesión vencida y cambio de perfil; no asumir autorización por el hecho de tener datos en caché. Véase [API_ENDPOINTS.md](API_ENDPOINTS.md), [DATABASE.md](DATABASE.md) y [SECURITY.md](SECURITY.md).
