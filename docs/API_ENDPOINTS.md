# SABA: Contratos API y endpoints

- [SABA: Contratos API y endpoints](#saba-contratos-api-y-endpoints)
  - [Lectura del contrato](#lectura-del-contrato)
- [1. Contratos públicos y flujos de ejemplo](#1-contratos-públicos-y-flujos-de-ejemplo)
    - [Ejemplo A: consultar estacionamientos](#ejemplo-a-consultar-estacionamientos)
    - [Ejemplo B: crear un estacionamiento](#ejemplo-b-crear-un-estacionamiento)
- [2. Contratos anteriores y propuestos (referencia histórica)](#2-contratos-anteriores-y-propuestos-referencia-histórica)
  - [2.1 Contrato de Estacionamientos: compatibilidad con Android](#21-contrato-de-estacionamientos-compatibilidad-con-android)
  - [2.2 Contrato inicial propuesto para Incidencias](#22-contrato-inicial-propuesto-para-incidencias)
  - [2.3 Errores, contratos y observabilidad](#23-errores-contratos-y-observabilidad)


## Lectura del contrato

# 1. Contratos públicos y flujos de ejemplo

La única dirección que debe conocer Android para Parking e Incidents es:

```properties
BFF_API_BASE_URL=https://52-54-22-213.sslip.io/
```

Esta variable corresponde al entorno de **compilación Android**; es distinta de los archivos privados `deploy/*.env` de los contenedores. La barra final `/` forma parte de la URL base utilizada por Retrofit.

| Método | Ruta pública validada | Resultado observado |
| --- | --- | --- |
| `GET` | `/api/parking` | `401` sin token; `200` con token de Cognito en Postman |
| `GET` | `/api/incidents` | `401` sin token; `200` con token de Cognito en Postman |

La ruta pública de estacionamientos es **`/api/parking` (singular)**. No se debe cambiar arbitrariamente por `/api/parkings` al escribir el cliente o configurar el proxy. No se documentan como verificados todos los verbos CRUD ni adjuntos de Incidents: para eso se necesitan pruebas específicas.

### Ejemplo A: consultar estacionamientos

1. El usuario solicita actualizar estacionamientos en la interfaz Android.
2. `ViewModel → Repository → RepositoryImpl → RemoteDataSource/Retrofit` invoca `GET /api/parking` con el token Cognito.
3. Caddy recibe la conexión TLS y entrega la petición al BFF.
4. El BFF valida la autorización y utiliza el cliente RestClient para consultar Parking por la red `saba`.
5. Parking ejecuta `Controller → Service → ServiceImpl → Repository JPA`, obtiene datos desde su PostgreSQL y devuelve DTO JSON; Android procesa la respuesta y aplica su política de caché Room.

### Ejemplo B: crear un estacionamiento

1. Android solicita crear un estacionamiento mediante su flujo de repositorio y Retrofit.
2. La solicitud autenticada pasa por HTTPS/Caddy al BFF y de allí al microservicio Parking.
3. Parking valida y aplica las reglas de negocio en `ServiceImpl` y persiste mediante Repository JPA en su propia base remota.
4. La respuesta vuelve por Parking → BFF → Caddy → Android.
5. Android actualiza la interfaz y los datos locales según su implementación. La creación remota fue observada funcionando en el teléfono; la validación adicional independiente en Supabase sigue recomendada.

**Importante:** apagar EC2 deja temporalmente sin acceso las operaciones remotas; si Android permite ver algún registro sin conexión, corresponde a Room y no implica que el BFF siga disponible.

# 2. Contratos anteriores y propuestos (referencia histórica)

## 2.1 Contrato de Estacionamientos: compatibilidad con Android

El código actual de Android en `data/remote/apiservice/Ec2ParkingApiService.kt` define **estas rutas y métodos**, que deben preservarse en la interfaz pública del BFF salvo que se actualicen coordinadamente ambos extremos:

| Método HTTP | Ruta pública esperada | Contrato actual |
| --- | --- | --- |
| `GET` | `/api/parkings` | Devuelve `List<Ec2ParkingDto>`. |
| `POST` | `/api/parkings` | Recibe `Ec2ParkingCreateDto`; devuelve `Ec2ParkingDto`. |
| `PATCH` | `/api/parkings/{id}` | Recibe `Ec2ParkingPatchDto` con `revision` y cambios opcionales; devuelve `Ec2ParkingDto`. |
| `DELETE` | `/api/parkings/{id}` | Envía `If-Match` con la revisión; recibe una respuesta HTTP sin cuerpo obligatorio. |

En todas esas llamadas Android envía `Authorization: Bearer <access_token>`.

**Campos observados del DTO de respuesta (`Ec2ParkingDto`):** `id`, `name`, `address`, `commune`, `totalSpaces`, `freeSpaces`, `isActive`, `revision`, `updatedAt` y `status`.

**Cuerpo actual de creación:** `name`, `address`, `commune`, `totalSpaces`, `freeSpaces`, `isActive`.

**Cuerpo actual de modificación:** `revision`, `name` (opcional), `isActive` (opcional).

**Ejemplo ilustrativo de modificación:**

```http
PATCH /api/parkings/15
Authorization: Bearer <access_token>
Content-Type: application/json

{"revision": 2, "name": "Estacionamiento Central"}
```

El BFF podrá publicar `/api/parkings` y el microservicio interno utilizar `/parkings` o cualquier ruta explícitamente documentada. **No se deben confundir rutas públicas con internas.** La traducción entre ellas pertenecerá al Client del BFF.

Para prevenir pérdidas de cambios, la actualización y eliminación deberán comprobar la revisión que recibe Android y responder con un conflicto controlado si el registro fue modificado por otro usuario. El código HTTP concreto y el formato de `updatedAt` deberán cerrarse con el contrato definitivo del backend.

**Estado:** el contrato Retrofit Android existe; todavía no se ha demostrado que un microservicio Spring Boot y el BFF lo implementen.

## 2.2 Contrato inicial propuesto para Incidencias

El modelo de dominio Android `Incident.kt` contiene, entre otros, `ticketCode`, `parkingId`, `serviceId`, `reporterUserId`, `failureType`, `description`, `status`, `reportedAt`, datos de evidencia y campos de resolución. El microservicio no debe inventar significados alternativos para estas propiedades.

| Método | Ruta pública propuesta | Responsabilidad |
| --- | --- | --- |
| `GET` | `/api/incidents` | Listar incidentes según permisos y filtros. |
| `GET` | `/api/incidents/{id}` | Consultar detalle. |
| `POST` | `/api/incidents` | Registrar una incidencia. |
| `PUT` o `PATCH` | `/api/incidents/{id}` | Modificar datos o actualizar el estado. |
| `DELETE` | `/api/incidents/{id}` | Eliminar **solo si** las reglas de trazabilidad lo permiten. |

**Estas rutas todavía son propuestas.** Antes de codificarlas habrá que definir los DTO, estados permitidos, reglas de cierre, permisos, referencia al estacionamiento y comportamiento para evidencias.

Una ruta `DELETE` puede resultar inadecuada para datos auditables: si es necesario conservar la trazabilidad, deberá decidirse entre borrado lógico, cancelación o eliminación restringida. Esa decisión será funcional, no un cambio automático de arquitectura.

Las fotografías o vídeos que Android selecciona mediante URI local requieren un mecanismo de carga y almacenamiento remoto (archivo o almacenamiento de objetos); **no basta con guardar la URI local en PostgreSQL**.

## 2.3 Errores, contratos y observabilidad

Las respuestas deben ser coherentes en la cadena **Android → BFF → microservicio**:

| Situación | Respuesta esperada como referencia |
| --- | --- |
| Solicitud válida de consulta | `200 OK` |
| Recurso creado | `201 Created` |
| Datos no válidos | `400 Bad Request` |
| Token ausente o inválido | `401 Unauthorized` |
| Usuario autenticado sin permisos | `403 Forbidden` |
| Recurso inexistente | `404 Not Found` |
| Conflicto de revisión | `409 Conflict` o `412 Precondition Failed`, según contrato |
| Fallo inesperado del servicio | `500 Internal Server Error` |
| Servicio dependiente no disponible | Error controlado de integración; no devolver éxito ficticio |

Para el manejo de errores de SABA se utilizará el paquete `exception/`: excepciones específicas y un manejador global que devuelva respuestas comprensibles. **No se deben devolver trazas internas ni contraseñas en respuestas HTTP.**

**Seguridad:** [SECURITY.md](SECURITY.md)

**Validaciones y decisiones:** [02_BUSINESS_RULES.md](02_BUSINESS_RULES.md).
