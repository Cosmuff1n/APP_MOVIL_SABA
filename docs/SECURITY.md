# SABA: Autenticación y seguridad

- [SABA: Autenticación y seguridad](#saba-autenticación-y-seguridad)
- [1. Autenticación y seguridad](#1-autenticación-y-seguridad)
    - [Explicar el funcionamiento de Amazon Cognito, el inicio y cierre de sesión, y el tratamiento de credenciales y tokens.](#explicar-el-funcionamiento-de-amazon-cognito-el-inicio-y-cierre-de-sesión-y-el-tratamiento-de-credenciales-y-tokens)
  - [1.1 Autenticación mediante Cognito](#11-autenticación-mediante-cognito)
  - [1.2 Gestión de sesiones](#12-gestión-de-sesiones)
  - [1.3 Consideraciones de seguridad](#13-consideraciones-de-seguridad)
- [2. Amazon Cognito y seguridad del backend](#2-amazon-cognito-y-seguridad-del-backend)
- [3. Configuración y seguridad: variables de entorno](#3-configuración-y-seguridad-variables-de-entorno)
    - [Flujo de seguridad del access token](#flujo-de-seguridad-del-access-token)


# 1. Autenticación y seguridad

### Explicar el funcionamiento de Amazon Cognito, el inicio y cierre de sesión, y el tratamiento de credenciales y tokens.

SABA incorpora Amazon Cognito para gestionar la autenticación remota de los usuarios.

## 1.1 Autenticación mediante Cognito

La autenticación utiliza el flujo **Authorization Code con PKCE**, diseñado para permitir que una aplicación móvil autentique usuarios sin incluir un secreto de cliente dentro de la aplicación.

Entre sus componentes se encuentran:

| **Componente**                     | **Responsabilidad**                                     |
| ---------------------------------- | ------------------------------------------------------- |
| `CognitoAuthManager.kt`            | Gestionar las operaciones de autenticación con Cognito. |
| `CognitoAuthResult.kt`             | Representar el resultado del proceso de autenticación.  |
| `CognitoConfig.kt`                 | Centralizar la configuración de Cognito.                |
| `CognitoLogoutRedirectActivity.kt` | Procesar la redirección asociada al cierre de sesión.   |
| `JwtDecoder.kt`                    | Decodificar información de tokens JWT.                  |

## 1.2 Gestión de sesiones

La aplicación utiliza modelos de dominio relacionados con los usuarios y las sesiones, como LoginSession, SessionUser, Session y Token.

La documentación definitiva deberá explicar cómo se conserva la sesión, cómo se comprueba su vigencia y qué información se elimina al cerrar sesión.

## 1.3 Consideraciones de seguridad

- Evitar almacenar contraseñas en texto plano.
- No incluir credenciales privadas en el repositorio.
- Proteger los tokens de autenticación.
- Utilizar conexiones HTTPS para transmitir información sensible.
- Comprobar que los servicios protegidos validen las credenciales correspondientes.

# 2. Amazon Cognito y seguridad del backend

**No se creará un microservicio `auth`.** La pantalla de Login y el flujo Cognito con Authorization Code + PKCE seguirán perteneciendo a Android. Lo único que necesita el backend es **validar y autorizar** las solicitudes que reciba.

Flujo esperado:

1. SABA obtiene un **access token** de Cognito.
2. Retrofit envía `Authorization: Bearer <token>` al BFF.
3. El BFF valida la autenticidad y vigencia del token y, cuando delega, transmite el token necesario al microservicio correspondiente.
4. El microservicio también verifica el JWT y aplica sus reglas de autorización antes de permitir operaciones sensibles.
5. Las solicitudes inválidas o no autorizadas reciben códigos de error apropiados; no se ejecutan operaciones protegidas.

Se propone **Spring Security OAuth2 Resource Server** para validar firma, emisor, expiración y los claims pertinentes de tokens Cognito. La configuración deberá ajustarse al User Pool real, sin publicar secretos. La validación de autorización debe considerar también permisos y recursos, no solo que la firma del JWT sea válida.

# 3. Configuración y seguridad: variables de entorno

Se mantuvieron las credenciales fuera de Git y del código fuente. En EC2 se utilizaron tres archivos `.env` bajo `springboot/deploy/`, referenciados por `env_file` de Docker Compose:

| Archivo | Variables relevantes | Uso |
| --- | --- | --- |
| `deploy/parking.env` | `DB_URL`, `DB_USER`, `DB_PASSWORD`, `COGNITO_ISSUER_URI`, `COGNITO_APP_CLIENT_ID` | Conexión a PostgreSQL Parking y validación Cognito |
| `deploy/incidents.env` | `DB_URL`, `DB_USER`, `DB_PASSWORD`, `COGNITO_ISSUER_URI`, `COGNITO_APP_CLIENT_ID` | Conexión a PostgreSQL Incidents y validación Cognito |
| `deploy/bff.env` | `COGNITO_ISSUER_URI`, `COGNITO_APP_CLIENT_ID` | Validación Cognito en BFF |
| `compose.yaml` | `PARKING_SERVICE_URL=http://parking:8081`, `INCIDENTS_SERVICE_URL=http://incidents:8082` | Descubrimiento de servicios en la red Docker |

Para Incidents también se estableció `PARKING_SERVICE_URL=http://parking:8081` para su cliente HTTP interno. Los archivos de entorno se crearon con permisos restrictivos (`chmod 600`) y se excluyeron del control de versiones en la copia del repositorio de EC2.

**Nunca** se deben subir al repositorio contraseñas de Supabase, tokens de sesión, claves privadas ni archivos `.env` reales. Los valores de este capítulo se presentan únicamente como nombres de variables y URL no secretas.

### Flujo de seguridad del access token

1. Android abre el flujo **Cognito Authorization Code + PKCE** e inicia sesión.
2. Cognito entrega un **access token**; la aplicación lo conserva mediante su gestor de sesión existente.
3. `RemoteDataSource` / Retrofit llama a `https://52-54-22-213.sslip.io/` enviando `Authorization: Bearer <token>`.
4. Caddy termina HTTPS y reenvía la solicitud al BFF; no sustituye la validación del JWT.
5. El BFF valida el token mediante su configuración de Cognito y delega la solicitud con `RestClient`, propagando la autorización al microservicio correspondiente.
6. El microservicio también valida la credencial según su configuración de seguridad, ejecuta el flujo CSR y accede a su propia base de datos.

Un `401 Unauthorized` sin token es **esperado**, no una caída del servidor. Por sí solo comprueba que se llega a una ruta protegida, pero **no** demuestra que un token real funcione ni que la base de datos responda.

**Operación de infraestructura:** [DEPLOYMENT.md](DEPLOYMENT.md). Los apartados de gestión de sesión y autorización por recurso que permanecen pendientes no se consideran comprobados.
