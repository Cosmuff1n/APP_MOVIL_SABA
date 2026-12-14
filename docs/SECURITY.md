# SABA: Autenticación y seguridad
- [SABA: Autenticación y seguridad](#saba-autenticación-y-seguridad)
  - [1. Autenticación Cognito](#1-autenticación-cognito)
  - [2. RBAC en BFF y microservicios](#2-rbac-en-bff-y-microservicios)
  - [3. Configuración y protección de secretos](#3-configuración-y-protección-de-secretos)
  - [4. Comprobaciones de seguridad](#4-comprobaciones-de-seguridad)
  - [5. Límites y producción](#5-límites-y-producción)

## 1. Autenticación Cognito

Android utiliza AppAuth con OAuth 2.0 / OpenID Connect, Authorization Code + PKCE y un cliente público de Cognito (sin secreto embebido en el APK). El navegador realiza el login y la aplicación recibe el retorno mediante el URI configurado. El ID token aporta datos de identidad; las llamadas de negocio utilizan exclusivamente el access token en `Authorization: Bearer <access_token>`.

La sesión y el perfil se representan en Android por el modelo de usuario y `AppRole`. Los datos decodificados en el cliente orientan la interfaz, pero no sustituyen la validación criptográfica del servidor. Al cerrar sesión se debe dejar de usar el token anterior; el cierre de sesión no elimina los datos remotos. No se promete revocación instantánea de todos los JWT ni persistencia indefinida de sesión.

## 2. RBAC en BFF y microservicios

Los `SecurityConfig` de BFF, Parking, Incidents y Maintenance protegen las rutas con Spring Security. El decoder valida firma, issuer y vigencia; `CognitoAccessTokenValidator` exige `token_use=access` y comprueba `client_id` cuando está configurado. `CognitoRoleConverter` solo reconoce los cuatro grupos funcionales; si no existe exactamente uno reconocido, no concede autoridades. Android devuelve `UNASSIGNED` en la misma situación. Los endpoints no autorizados se deniegan por defecto.

| Operación remota | ADMIN | PARKING_LEADER | MAINTENANCE_TEAM | CUSTOMER |
|---|:---:|:---:|:---:|:---:|
| Consultar estacionamientos | Sí | Sí | Sí | Sí |
| Crear, editar, eliminar estacionamientos | Sí | No | No | No |
| Consultar equipos | Sí | Sí | Sí | No |
| Crear, editar, retirar equipos | Sí | No | No | No |
| Consultar, crear, editar/resolver incidencias | Sí | Sí | Sí | No |
| Consultar mantenimientos | Sí | Sí | Sí | No |
| Programar, editar, cancelar mantenimientos | Sí | Sí | No | No |
| Iniciar y completar mantenimientos | Sí | Sí | Sí | No |
| Archivar mantenimientos | Sí | No | No | No |

`UNASSIGNED`: ninguna operación remota autorizada. La política refleja los `requestMatchers` del backend, no simplemente los botones de Android. No se ofrece un `DELETE` remoto de incidencias. No se presupone control individual por estacionamiento asignado ni registro de auditoría inmutable. La creación de cuentas/grupos se administra en Cognito, no mediante un CRUD público de usuarios.

## 3. Configuración y protección de secretos

- Android: `.env` en raíz o variables de compilación; `BFF_API_BASE_URL`, `COGNITO_ISSUER`, `COGNITO_CLIENT_ID`, `COGNITO_REDIRECT_URI`, `COGNITO_LOGOUT_URI`, `COGNITO_SCOPES`. La configuración pública del cliente no constituye una contraseña.
- Backend: `COGNITO_ISSUER_URI` y `COGNITO_APP_CLIENT_ID` en cada contenedor. Configurar ambos con valores reales para que la validación de cliente esté activa.
- Parking/Incidents: `DB_URL`, `DB_USER`, `DB_PASSWORD` por separado. Maintenance: `MAINTENANCE_DB_URL`, `MAINTENANCE_DB_USERNAME`, `MAINTENANCE_DB_PASSWORD`, en `.saba-maintenance.env` fuera del repositorio.
- PostgreSQL: conexión con TLS; Maintenance utiliza un rol con acceso a su esquema y sin permisos efectivos sobre Parking/equipos. RLS en las tablas de equipo y mantenimiento según las migraciones; verificar privilegios también en las tablas restantes. No exponer la contraseña PostgreSQL en Android.
- Red: TLS mediante Caddy, SSH restringido, puertos de negocio internos. No desactivar validación TLS.
- Firma: mantener `.jks` y archivo de propiedades fuera de Git; respaldo cifrado y acceso limitado.

No publicar cuentas de prueba, contraseñas, archivos `.env` reales ni JWT. Entregar configuración privada al responsable autorizado por un canal seguro y rotar las credenciales que hayan quedado expuestas, incluso si fueron eliminadas del último commit.

## 4. Comprobaciones de seguridad

Probar sin token (401), con token caducado/ID token (401), con token válido pero rol insuficiente (403), usuario sin grupo válido (403) y con cada perfil autorizado. Probar también rutas directas de servicios dentro de una red controlada; esconder botones no constituye seguridad. Ver [pruebas](TESTING.md).

## 5. Límites y producción

El login antiguo está disponible solo en debug tras el ajuste release. No tratarlo como mecanismo empresarial. Antes de un piloto real, revisar aislamiento por organización, auditoría, minimización de datos, gestión de usuarios, backups y procedimiento de rotación. Esta documentación no certifica una auditoría de seguridad externa.
