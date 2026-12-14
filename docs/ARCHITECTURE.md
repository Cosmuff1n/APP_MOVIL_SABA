# SABA: Arquitectura y estructura

- [SABA: Arquitectura y estructura](#saba-arquitectura-y-estructura)
- [1. Tecnologías y herramientas](#1-tecnologías-y-herramientas)
- [2. Arquitectura y Estructura del Proyecto](#2-arquitectura-y-estructura-del-proyecto)
  - [¿Por qué esta arquitectura?](#por-qué-esta-arquitectura)
  - [Diseño del backend — planificación original](#diseño-del-backend--planificación-original)
- [3. Arquitectura e integración de microservicios Spring Boot (CSR, Clients y BFF)](#3-arquitectura-e-integración-de-microservicios-spring-boot-csr-clients-y-bff)
  - [3.1 Objetivo](#31-objetivo)
  - [3.2 Alcance y responsabilidades](#32-alcance-y-responsabilidades)
  - [3.3 Arquitectura general de comunicación](#33-arquitectura-general-de-comunicación)
  - [3.4 Estructura prevista de carpetas](#34-estructura-prevista-de-carpetas)
  - [3.5 Patrón CSR dentro de cada microservicio](#35-patrón-csr-dentro-de-cada-microservicio)
  - [3.6 Clients HTTP](#36-clients-http)
  - [3.7 Backend for Frontend (BFF)](#37-backend-for-frontend-bff)
  - [3.14 Entorno de desarrollo y herramientas](#314-entorno-de-desarrollo-y-herramientas)
  - [3.8 Orden de implementación](#38-orden-de-implementación)
  - [3.9 Decisiones pendientes y restricciones](#39-decisiones-pendientes-y-restricciones)


# 1. Tecnologías y herramientas

Se utilizarán las siguentes herramientas:


| Herramienta/Tecnología                   | Función                                                                    |
| ---------------------------------------- | -------------------------------------------------------------------------- |
| Kotlin	                               | Lenguaje de programación utilizado para desarrollar la aplicación Android. |
| Jetpack Compose                          | Herramienta para construir las interfaces gráficas de la aplicación.       |
| Room	                                   | Biblioteca que permite almacenar y gestionar datos localmente por SQLite.  |
| AWS Cognito	                           | Servicio de autenticación que gestiona el inicio y cierre de sesión.       |
| Spring Boot	                           | Framework utilizado para desarrollar los microservicios del backend.       |
| Retrofit	                               | Biblioteca que realiza solicitudes HTTP y consumir APIs desde Android.     |
| JUnit	                                   | Framework utilizado para ejecutar pruebas unitarias.                       |

# 2. Arquitectura y Estructura del Proyecto

El flujo de datos sigue un patrón unireccional desacoplado:

```text
[Jetpack Compose UI] ◄──(StateFlow)── [ViewModel]
                                             │
                                     (Repository)
                                       /         \
                        (LocalDataSource)       (RemoteDataSource)
                                │                           │
                            [Room DAO]                  [Retrofit API]
                                │                           │
                            (SQLite DB)                 (Servidor REST)
```

## ¿Por qué esta arquitectura?

Separar el proyecto en capas (`domain`, `data`, `ui`, `di`) no es una formalidad: cada capa resuelve un problema concreto y, al aislarlas, un cambio en una no obliga a tocar las demás.

- **`domain`**: es el "centro" de la app. Define *qué* es cada objeto (ej. Parking) y *qué* se puede hacer con ésto, sin saber si los datos vienen de SQLite, de una API o de un archivo. Así, si mañana cambias Room por otra base de datos, esta capa no se entera.
- **`data`**: es el "cómo". Sabe hablar con Room (`local`) y con Retrofit (`remote`), y sabe traducir esos formatos técnicos al modelo de dominio (`mapper`). El `repository` de esta capa es quien decide, en la práctica, de dónde sale la información que ve el usuario.
- **`ui`**: es la "cara visible". Solo le importa mostrar datos y reaccionar a acciones del usuario (escribir, tocar un botón). No sabe ni le importa si detrás hay Room, Retrofit o ambos.
- **`di`**: es el "pegamento". Como cada capa depende de interfaces (no de implementaciones concretas) para no acoplarse, algo tiene que decidir *qué implementación real* se usa en cada caso; eso lo hace Hilt a través de estos módulos.

El flujo de datos es unidireccional: la UI nunca escribe directamente en la base de datos ni llama a la API; todo pasa por el ViewModel → Repository → (Room y/o Retrofit). Esto hace que, sin importar de dónde vengan los datos, la UI siempre reciba la misma forma de información (`Flow<List<OBJETO>>`) y se actualice sola cuando esos datos cambian.

La estructura de paquetes sugerida en `com.example.appsaba` es:

```text
com.example.appsaba/                                        
 ├── MainActivity.kt
 ├── SabaApplication.kt
 ├── AppNavigation.kt 
 ├── auth/
 │    ├── CognitoAuthManager.kt
 │    ├── CognitoLogoutRedirectActivity.kt
 │    └── CognitoAuthResult.kt #Se separa de dataclass CognitoTokens
 │
 ├── core/
 │    ├── config/                                           # Configuración de la App
 │    │    ├── AppConfig.kt                     
 │    │    └── CognitoConfig.kt                             
 │    └── jwt/                                              # Decodificador del Token JWT
 │         └── JwtDecoder.kt                                
 │
 ├── domain/
 │    ├── model/                                            # Modelos de Dominio
 │    │    ├── Incident.kt                                  
 │    │    ├── LoginSession.kt                              
 │    │    ├── Parking.kt                                    
 │    │    ├── Token.kt                                    
 │    │    ├── Service.kt                     
 │    │    ├── SessionUser.kt                 
 │    │    ├── Session.kt                                   
 │    │    └── User.kt                 
 │    └── repository/                                       # Sólo el Repositorio, Implementación está en data/repository/
 │         ├── IncidentRepository.kt             
 │         ├── LoginRepository.kt                
 │         ├── ParkingRepository.kt     
 │         ├── ServiceRepository.kt               
 │         └── UserRepository.kt  
 │
 ├── data/
 │    ├── local/                
 │    │    ├── entity/                                      # Entidades Room (Tablas)
 │    │    │    ├── IncidentEntity.kt                       
 │    │    │    ├── ParkingEntity.kt                        
 │    │    │    ├── ServiceEntity.kt                       
 │    │    │    └── UserEntity.kt                          
 │    │    ├── dao/                                         # DAOs con Consultas SQL
 │    │    │    ├── IncidentDao.kt                          
 │    │    │    ├── ParkingDao.kt                          
 │    │    │    ├── ServiceDao.kt                           
 │    │    │    └── UserDao.kt                              
 │    │    ├── AppDatabase.kt                               # RoomDatabase
 │    │    └── datasource/                                  # Fuentes de Datos Locales
 │    │         ├── IncidentLocalDataSource.kt              
 │    │         ├── ParkingLocalDataSource.kt               
 │    │         ├── ServiceLocalDataSource.kt               
 │    │         └── UserLocalDataSource.kt                  
 │    ├── remote/
 │    │    ├── dto/                                         # Data Transfer Object (JSON)
 │    │    │    ├── AuthDto.kt                                             
 │    │    │    └── Ec2ParkingDto.kt                                      
 │    │    ├── apiservice/                                  
 │    │    │    ├── AuthApiService.kt                           
 │    │    │    ├── Ec2ParkingApiService.kt                           
 │    │    │    ├── FakeAuthApiService.kt                           
 │    │    │    └── ApiService.kt                           
 │    │    ├── datasource/                                  # Fuente de Datos Remota
 │    │    │    ├── IncidentRemoteDataSource.kt              
 │    │    │    ├── ParkingRemoteDataSource.kt                  
 │    │    │    ├── ServiceRemoteDataSource.kt               
 │    │    │    └── UserRemoteDataSource.kt                  
 │    │    └── client/                         
 │    │         ├── Ec2RetrofitClient.kt                             
 │    │         └── RetrofitClient.kt  
 │    │     
 │    ├── mapper/                                           # Mapeadores DTO <-> Entity <-> Domain  
 │    │    ├── IncidentMapper.kt                                            
 │    │    ├── ParkingMapper.kt                                             
 │    │    ├── ServiceMapper.kt                                             
 │    │    └── UserMapper.kt                                             
 │    ├── repository/                                       # Implementación del Repositorio
 │    │    ├── IncidentRepositoryImpl.kt                             
 │    │    ├── LoginRepositoryImpl.kt                                
 │    │    ├── ParkingRepositoryImpl.kt                     
 │    │    ├── ServiceRepositoryImpl.kt                               
 │    │    └── UserRepositoryImpl.kt                                  
 ├── di/                
 │    ├── AuthModule.kt                                     # Proveedor Hilt para la Autenticación
 │    ├── DatabaseModule.kt                                 # Proveedor Hilt para Room
 │    ├── NetworkModule.kt                                  # Proveedor Hilt para Retrofit
 │    └── RepositoryModule.kt                               # Vinculación Hilt para Repositorio
 │
 └── ui/ #Carpetas ui/data/ y ui/navigation/ ya no existen
      ├── components/
      │     ├── AuthCard.kt                
      │     └── DataWidgets.kt                
      ├── common/
      │     ├── CommonUiState.kt                            # Estado inmutable de la UI
      │     └── CommonViewModel.kt                          # ViewModel
      ├── guides/                   
      │     ├── GuidesUiState.kt                            # Estado inmutable de la UI
      │     ├── GuidesViewModel.kt                          # ViewModel
      │     └── GuidesScreen.kt                             # Vista Compose (Formulario y Lista)
      ├── home/                 
      │     ├── HomeUiState.kt                              # Estado inmutable de la UI
      │     ├── HomeViewModel.kt                            # ViewModel
      │     └── HomeScreen.kt                               # Vista Compose (Formulario y Lista)
      ├── incidents/                    
      │     ├── IncidentUiState.kt                          # Estado inmutable de la UI
      │     ├── IncidentViewModel.kt                        # ViewModel
      │     └── IncidentScreen.kt                           # Vista Compose (Formulario y Lista)
      ├── login/                    
      │     ├── LoginUiState.kt                             # Estado inmutable de la UI
      │     ├── LoginViewModel.kt                           # ViewModel
      │     └── LoginScreen.kt                              # Vista Compose (Formulario y Lista)
      ├── maintenance/                  
      │     ├── MaintenanceUiState.kt                       # Estado inmutable de la UI
      │     ├── MaintenanceViewModel.kt                     # ViewModel
      │     └── MaintenanceScreen.kt                        # Vista Compose (Formulario y Lista)
      ├── parkings/                 
      │     ├── ParkingUiState.kt                           # Estado inmutable de la UI
      │     ├── ParkingViewModel.kt                         # ViewModel
      │     └── ParkingScreen.kt                            # Vista Compose (Formulario y Lista)
      ├── users/                    
      │     ├── UsersUiState.kt                             # Estado inmutable de la UI
      │     ├── UsersViewModel.kt                           # ViewModel
      │     └── UsersScreen.kt                              # Vista Compose (Formulario y Lista)
      └── theme/    

```

## Diseño del backend — planificación original

> Para el estado desplegado y comprobado consultar [DEPLOYMENT.md](DEPLOYMENT.md).

# 3. Arquitectura e integración de microservicios Spring Boot (CSR, Clients y BFF)


## 3.1 Objetivo

Se incorporarán microservicios desarrollados en **Java y Spring Boot** para gestionar información operacional compartida entre usuarios de SABA. La aplicación móvil continuará utilizando **Kotlin, Jetpack Compose, Room, Retrofit, Hilt y Amazon Cognito**, según la arquitectura definida en el capítulo 9.

En el backend se utilizará la arquitectura **Controller–Service–Repository (CSR)**, separación entre interfaz `Service` e implementación `ServiceImpl`, entidades JPA, DTO, manejo de excepciones, **Clients HTTP con `RestClient`** y un **Backend for Frontend (BFF)** como punto de entrada de la aplicación móvil.

El uso de BFF y Clients es una **decisión de diseño propuesta para SABA**. Se incorporarán porque permiten mantener una organización modular y conectar los servicios de forma controlada, evitando funciones vacías o llamadas innecesarias.

**Fuera del alcance:** reemplazar la arquitectura Android, crear un segundo servicio de login, operar cobros o boletas, o controlar barreras físicas.

## 3.2 Alcance y responsabilidades

| Proyecto backend | Responsabilidad principal | Persistencia | Estado |
| --- | --- | --- | --- |
| `parking` | Gestionar estacionamientos compartidos, sus características y su estado de activación. | Base de datos propia del servicio. | Proyecto Spring Boot creado; CRUD y persistencia por implementar/verificar. |
| `incidents` | Registrar, consultar y actualizar incidentes tecnológicos asociados a estacionamientos y servicios. | Base de datos propia del servicio. | Por desarrollar. |
| `springboot/maintenance` | Planificación, recurrencia, transiciones y archivo | `maintenance.scheduled_maintenance` |
| `bff` | Exponer a Android una API única y delegar solicitudes mediante Clients HTTP; eventualmente componer respuestas útiles para Home. | No requiere base de datos propia para actuar como BFF. | Por desarrollar. |

El primer objetivo será desarrollar **Estacionamientos** porque Android ya dispone de un contrato Retrofit remoto para ese recurso. **Incidencias** y **BFF** se incorporarán después de verificar el primer CRUD.

## 3.3 Arquitectura general de comunicación

```text
SABA ANDROID (arquitectura del capítulo 9; sin modificaciones estructurales)

[Compose Screen]  <-- StateFlow --  [ViewModel]
                                      |
                                [Repository]
                               /            \
                        [LocalDataSource] [RemoteDataSource]
                               |                |
                           [Room DAO]     [Retrofit API]
                               |                |
                           [SQLite]             | HTTP + token
                                                v
                                         [BFF SABA]
                     -----------   Controller -> Client
                   /                   /           \
                  v                   v             v
         [MS maintenance]    [MS parking]       [MS incidents]
             Controller      Controller         Controller
                 |               |                  |
              Service         Service              Service
                 |               |                  |
            ServiceImpl     ServiceImpl         ServiceImpl
                 |               |                  |
             Repository      Repository          Repository
                      \         |                  |
                           [BD parking]        [BD incidents]


Interacción interna *solo cuando una operación lo justifique*:

[MS incidents / ServiceImpl] -> [ParkingClient / RestClient] -> [MS parking]
```

**Dos tipos de Client distintos:**

- **Retrofit** es el cliente HTTP **Android → BFF**, ubicado en `data/remote/` de SABA.
- **RestClient** es el cliente HTTP **BFF → microservicios** o **microservicio → microservicio**, ubicado en carpetas `client/` del backend Spring Boot.

El BFF **no sustituye** la lógica de negocio del Service ni la persistencia de los Repository. Las bases de datos pertenecen a sus respectivos microservicios; ninguno consulta directamente la base de datos del otro.

## 3.4 Estructura prevista de carpetas

El backend se mantendrá **separado de `app/` y de los paquetes `com.example.appsaba`**.

```text
APP_MOVIL_SABA/
├── app/                                                # Android: arquitectura MVVM y Clean Architecture
└── springboot/                     
    ├── parking/                                        # Proyecto Gradle independiente
    │   └── src/main/java/<paquete_del_proyecto>/
    │       ├── <AplicacionSpringBoot>.java
    │       ├── controller/
    │       │   └── ParkingController.java
    │       ├── service/
    │       │   └── ParkingService.java
    │       ├── serviceimpl/
    │       │   └── ParkingServiceImpl.java
    │       ├── repository/
    │       │   └── ParkingRepository.java
    │       ├── model/
    │       │   └── ParkingEntity.java
    │       ├── dto/
    │       │   └── ParkingDto.java
    │       ├── exception/
    │       └── config/
    │
    ├── incidents/                                      # Proyecto Gradle independiente
    │   └── src/main/java/<paquete_del_proyecto>/
    │       ├── controller/
    │       │   └── IncidentController.java
    │       ├── service/
    │       │   └── IncidentService.java
    │       ├── serviceimpl/
    │       │   └── IncidentServiceImpl.java
    │       ├── repository/
    │       │   └── IncidentRepository.java
    │       ├── model/
    │       │   └── IncidentEntity.java
    │       ├── dto/
    │       │   └── IncidentDto.java
    │       ├── client/
    │       │   ├── ParkingClient.java
    │       │   └── ParkingClientImpl.java
    │       ├── exception/
    │       └── config/
    │
    ├── maintenance/                                      # Proyecto Gradle independiente
    │   └── src/main/java/<paquete_del_proyecto>/
    │       ├── controller/
    │       │   └── ScheduledMaintenanceController.java
    │       ├── service/
    │       │   └── ScheduledMaintenanceService.java
    │       ├── serviceimpl/
    │       │   └── ScheduledMaintenanceServiceImpl.java
    │       │   └── MaintenanceRules.java      
    │       ├── repository/
    │       │   └── ScheduledMaintenanceRepository.java
    │       ├── model/
    │       │   └── ScheduledMaintenanceEntity.java
    │       ├── dto/
    │       │   ├── MaintenanceDto.java
    │       │   └── MaintenanceRequest.java    
    │       ├── client/
    │       │   ├── ParkingClient.java
    │       │   └── ParkingClientImpl.java
    │       ├── exception/
    │       └── config/
    │
    └── bff/                                            # Proyecto Gradle independiente
        └── src/main/java/<paquete_del_proyecto>/
            ├── controller/
            │   ├── ParkingBffController.java
            │   └── IncidentBffController.java
            ├── client/
            │   ├── ParkingClient.java
            │   └── IncidentClient.java
            ├── dto/             # Solo si se requieren contratos propios del BFF
            ├── exception/
            └── config/
```

Las carpetas `config/`, `exception/` y `dto/` deben contener **solo clases que realmente se necesiten**. Los nombres de paquetes se determinarán a partir del `group` real de cada proyecto; no se renombrará el código Android para hacerlo coincidir con Spring Boot. Los recursos de Spring (`application.properties`/`application.yml`, migraciones SQL y pruebas) estarán en `src/main/resources/` y `src/test/` cuando se implementen.

## 3.5 Patrón CSR dentro de cada microservicio


| Carpeta | Componente | Responsabilidad |
| --- | --- | --- |
| `controller/` | `ParkingController` | Recibe peticiones HTTP, valida la entrada declarativa y devuelve respuestas y códigos HTTP. **No accede directamente a la base de datos.** |
| `service/` | `ParkingService` | Define la interfaz de operaciones del negocio, como listar, crear, modificar o eliminar. |
| `serviceimpl/` | `ParkingServiceImpl` | Implementa las reglas, coordina el Repository y realiza conversiones entre Entity y DTO. |
| `repository/` | `ParkingRepository` | Interfaz Spring Data JPA para consultas y persistencia. |
| `model/` | `ParkingEntity` | Representa la tabla en la base de datos del **servidor**, usando anotaciones JPA. |
| `dto/` | `ParkingDto` y, si procede, DTO de creación/actualización | Define el JSON de entrada/salida y sus validaciones. |
| `exception/` | Excepciones y controlador global | Traduce errores conocidos en respuestas HTTP comprensibles. |
| `client/` | Interfaces e implementaciones con `RestClient` | Comunica **un microservicio con otro**, cuando existe una dependencia funcional. |
| `config/` | Configuración de seguridad y componentes | Configura conexiones y protección de endpoints según la necesidad. |

**Ejemplo de flujo de escritura:**

```text
POST /api/parkings (Android)
  -> ParkingBffController
  -> ParkingClient (BFF, RestClient)
  -> ParkingController (microservicio)
  -> ParkingService (interfaz)
  -> ParkingServiceImpl
  -> ParkingRepository (JpaRepository)
  -> Base de datos parking
  -> Respuesta DTO hasta Android
```

`ParkingEntity` en Spring Boot **no es** `ParkingEntity.kt` de Room: representan almacenamiento en servidores y dispositivos diferentes. Tampoco debe confundirse `ParkingRepository.java` (Spring Data JPA) con `ParkingRepository.kt` (contrato de dominio Android).

## 3.6 Clients HTTP

Los Clients HTTP de SABA se diseñan mediante interfaces e implementaciones que utilizan **`RestClient.builder()`** y una `baseUrl` configurada. En el BFF, `ParkingBffController` delegará las solicitudes en `ParkingClient`, mediante `RestClient`. La tecnología seleccionada para estos Clients es `RestClient`, no Feign.

En resumen:

- El **Client del BFF para parking** enviará solicitudes al MS `parking`.
- El **Client del BFF para incidents** enviará solicitudes al MS `incidents`.
- El **Client interno de incidents para parking**, si se incorpora, consultará datos específicos del estacionamiento, sin conectarse a la base de datos ajena.

Se preferirán **DTO tipados** para las respuestas de SABA en vez de usar de forma generalizada `Object` o `Map<String,Object>`. Las URL de los servicios se definirán mediante propiedades y variables de entorno, **sin direcciones IP fijas en el código**.

## 3.7 Backend for Frontend (BFF)

El BFF será el **punto de entrada REST que utilizará Android**. En esta primera versión, los controladores del BFF actuan principalmente como **intermediarios (proxy)**, delegando a Clients sin implementar la lógica de cada microservicio.

Funciones previstas:

- Exponer rutas públicas consistentes para Retrofit.
- Reenviar solicitudes a `parking` o `incidents` mediante `RestClient`.
- Conservar los encabezados necesarios, incluidos tokens de acceso y precondiciones de modificación.
- Propagar o traducir errores sin transformar un `401`, `404` o `409` en un falso éxito.
- Si aporta valor, construir más adelante una respuesta de **Home** combinando datos de ambos microservicios. Esta agregación **no es necesaria para la primera versión del BFF**.

**No corresponde al BFF:** realizar consultas JPA a las bases de los servicios, almacenar directamente estacionamientos ni sustituir `ParkingServiceImpl` o `IncidentServiceImpl`.

Para evitar exponer los microservicios directamente a la app, la `baseUrl` de Retrofit apuntará al BFF **cuando este esté disponible y probado**. Hasta ese momento se mantendrá la integración remota actual sin romper la aplicación funcional.

## 3.14 Entorno de desarrollo y herramientas

El desarrollo se realizará en proyectos **Spring Boot Java + Gradle (Groovy)**, utilizando **Apache NetBeans**, de manera independiente del proyecto Android que se abre en Android Studio.

La configuración del proyecto `parking` fue cambiada por el equipo a **Java 26**; se deberá comprobar la compatibilidad concreta de las versiones de Spring Boot, Gradle y el JDK antes de fijar esa elección como estándar para los otros proyectos. No se requiere cambiar Java de Android.

Ejemplos de comandos desde la carpeta de cada proyecto Spring Boot:

```powershell
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

Cada microservicio y el BFF necesitarán **puertos diferentes**, configurados en sus archivos de propiedades. Los puertos, las URL base, el usuario y contraseña de PostgreSQL y demás parámetros de entorno deberán registrarse en un documento de configuración **sin incluir secretos reales**.

Para probar Android en un teléfono físico habrá que garantizar conectividad al BFF. Durante el desarrollo se podrá configurar una dirección local accesible o un túnel adecuado; para la entrega se documentará la URL final y las medidas de transporte seguro.

## 3.8 Orden de implementación

| Etapa | Trabajo | Resultado verificable | Estado |
| --- | --- | --- | --- |
| 1 | Confirmar proyecto `springboot/parking`, JDK, Gradle y arranque. | `bootRun` exitoso. | Proyecto creado; arranque por verificar. |
| 2 | Crear estructura CSR de `parking` con DTO, Entity, Repository, Service y ServiceImpl. | CRUD directo funcionando y persistencia comprobada. | Pendiente. |
| 3 | Aplicar validaciones, excepciones y control de revisión. | `PATCH` / `DELETE` manejan concurrencia y errores. | Pendiente. |
| 4 | Crear `bff` y su `ParkingClient` con `RestClient`. | `/api/parkings` opera a través del BFF. | Pendiente. |
| 5 | Integrar validación Cognito y probar seguridad. | Los endpoints protegidos rechazan tokens incorrectos. | Pendiente. |
| 6 | Conectar Retrofit de SABA al BFF y comprobar Room. | CRUD visible y persistente desde el dispositivo. | Pendiente. |
| 7 | Crear CSR del MS `incidents` y fijar contrato. | CRUD de incidentes comprobado. | Pendiente. |
| 8 | Crear `IncidentClient` en BFF e incorporar Client interservicio **si el caso de uso lo requiere**. | Registro de incidencia con comprobación remota controlada. | Pendiente. |
| 9 | Ejecutar pruebas, medir cobertura y documentar evidencias. | Reportes, pruebas y pasos de ejecución. | Pendiente. |

## 3.9 Decisiones pendientes y restricciones

Antes de dar por definitivo el backend, se deberá cerrar lo siguiente:

1. **Contrato del MS parking:** rutas internas, códigos HTTP, concurrencia, tipos y serialización de `updatedAt`, mapeo a `Ec2ParkingDto`.
2. **Contrato del MS incidents:** campos, estados, políticas de eliminación, evidencia y permisos de cierre.
3. **Client interservicio:** decidir si el registro de incidencias requiere validar estacionamientos en línea; si se usa, definir comportamiento ante indisponibilidad.
4. **Agregación Home:** determinar si hay una respuesta que justifique que el BFF consulte ambos servicios.
5. **Persistencia y despliegue:** versión de PostgreSQL, migraciones Flyway, configuración segura, puertos y ubicación del servidor.
6. **Seguridad:** reglas de acceso por roles y recurso, propagación de tokens y verificación JWT con Cognito.
7. **API externa:** deberá consumirse desde la app con Retrofit e integrarse a una pantalla; **esto está separado** del uso de los microservicios propios, y no debe confundirse con la comunicación interna por `RestClient`.

**Criterio de diseño:** conservar la arquitectura Android del capítulo 9; reproducir en el backend los patrones CSR, ServiceImpl, Clients y BFF que el equipo ya conoce; añadir clases únicamente cuando tengan una responsabilidad real y respaldarlas con pruebas y documentación.

**Documentos relacionados:** 
- [Flujo de datos](DATA_FLOW.md) 
- [API](API_ENDPOINTS.md) 
- [Seguridad](SECURITY.md) 
- [Base de datos](DATABASE.md) 
- [Pruebas](TESTING.md)
