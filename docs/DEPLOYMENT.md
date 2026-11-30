# SABA: Despliegue AWS EC2 y operación

>- [SABA — Despliegue AWS EC2 y operación](#saba--despliegue-aws-ec2-y-operación)
- [SABA: Despliegue AWS EC2 y operación](#saba-despliegue-aws-ec2-y-operación)
- [Despliegue del backend en AWS EC2: arquitectura, integración y operación](#despliegue-del-backend-en-aws-ec2-arquitectura-integración-y-operación)
- [1. Objetivo y papel de EC2 en SABA](#1-objetivo-y-papel-de-ec2-en-saba)
- [2. Arquitectura física y lógica: cómo se vincula EC2](#2-arquitectura-física-y-lógica-cómo-se-vincula-ec2)
- [3. Recursos AWS y configuración de red](#3-recursos-aws-y-configuración-de-red)
- [4. Contenerización: tres microservicios y Caddy](#4-contenerización-tres-microservicios-y-caddy)
- [5. Configuración y seguridad](#5-configuración-y-seguridad)
- [6. Resumen histórico del despliegue realizado](#6-resumen-histórico-del-despliegue-realizado)
- [7. Contratos públicos y flujos](#7-contratos-públicos-y-flujos)
- [8. Comandos de operación y diagnóstico](#8-comandos-de-operación-y-diagnóstico)
    - [Encendido y apagado del Learner Lab](#encendido-y-apagado-del-learner-lab)
    - [En caso de fallo](#en-caso-de-fallo)
- [9. Alcance efectivamente validado y pruebas pendientes](#9-alcance-efectivamente-validado-y-pruebas-pendientes)


# Despliegue del backend en AWS EC2: arquitectura, integración y operación

> **Registro de implementación — 25 de noviembre de 2026.** Este capítulo documenta el despliegue realizado y las pruebas observadas en AWS Academy Learner Lab.

# 1. Objetivo y papel de EC2 en SABA

**Amazon EC2** actúa como una **máquina virtual en AWS** donde se ejecuta el backend de SpringBoot. EC2 **no es una capa de negocio** ni sustituye al BFF, ni a Java ni a la base de datos; EC2 tiene la función de la capacidad de cómputo, red y almacenamiento para alojar contenedores Docker y poder tener arrancando los microservicios.

La App de Android puede acceder al BFF por una URL HTTPS pública sin necesitar de un computador ni de hechar a arrancar manualmente los Microservicios con CMD, siempre que la instancia EC2 este corriendo.

| Componente | Función dentro de la solución | ¿Dónde se ejecuta? |
| --- | --- | --- |
| **Android (Kotlin/Compose)** | Interfaz, ViewModels, repositorios, sesión y persistencia local con Room | Teléfono Samsung del usuario |
| **Amazon Cognito** | Inicio de sesión OAuth 2.0 Authorization Code + PKCE y emisión de access tokens | Servicio administrado de AWS |
| **EC2** | Host de Docker y punto de ejecución del backend | AWS Academy Learner Lab, `us-east-1` |
| **Caddy** | Terminación TLS/HTTPS y proxy inverso hacia BFF | Contenedor dentro de EC2 |
| **BFF (Spring Boot)** | Punto único de entrada HTTP para Android; valida JWT y delega solicitudes | Contenedor Docker dentro de EC2 |
| **Parking (Spring Boot)** | Reglas de negocio y persistencia remota de estacionamientos | Contenedor Docker dentro de EC2 |
| **Incidents (Spring Boot)** | Reglas de negocio y persistencia remota de incidencias | Contenedor Docker dentro de EC2 |
| **Supabase PostgreSQL** | Persistencia remota: una base de datos independiente por microservicio | Servicio externo administrado, **no** dentro de EC2 |
| **Room / SQLite** | Datos locales y caché del dispositivo, diferenciados de los datos remotos | Android, **no** dentro de EC2 |

**Distinción esencial:** EC2 aloja procesos y contenedores, pero los registros de negocio se guardan remotamente en Supabase, mientras que Room conserva sus propios datos locales. Detener EC2 no equivale a borrar automáticamente esos datos, aunque suspende el acceso al backend mientras la instancia está apagada.

# 2. Arquitectura física y lógica: cómo se vincula EC2

```text
                       DISPOSITIVO ANDROID
     ┌────────────────────────────────────────────────────┐
     │ Compose Screen → ViewModel → Repository (domain)   │
     │                              ↓                     │
     │                       RepositoryImpl               │
     │                       ↙            ↘              │
     │              LocalDataSource    RemoteDataSource   │
     │                    ↓                  ↓            │
     │              Room / SQLite      Retrofit + JWT     │
     └───────────────────────────────────────┬────────────┘
                                             │ HTTPS (443)
                      Access token obtenido  │
                      desde Amazon Cognito ──┤
                                             ▼
                         DOMINIO PÚBLICO
                   52-54-22-213.sslip.io
                                             │
     ┌──────────────────── AWS EC2 ──────────┼────────────┐
     │                   Docker Compose      │            │
     │                                       ▼            │
     │                         Caddy (80 / 443)           │
     │                               │                    │
     │                     red Docker privada `saba`      │
     │                               ▼                    │
     │                      BFF Spring Boot               │
     │                        puerto 8080                 │
     │                   Controller + RestClient          │
     │                        /            \              │
     │                       ▼              ▼             │
     │                 Parking 8081    Incidents 8082     │
     │                      │               │             │
     │         Controller → Service → ServiceImpl         │
     │                      │               │             │
     │                Repository JPA   Repository JPA     │
     └──────────────────────┼───────────────┼─────────────┘
                            │ TLS/JDBC      │ TLS/JDBC
                            ▼               ▼
                      Supabase BD      Supabase BD
                        Parking          Incidents
                       (separadas)      (separadas)

          Cuando corresponde, Incidents → Parking mediante
          ParkingClient / RestClient por la red privada Docker.
```

**EC2 envuelve el despliegue; no cambia el diseño de software.** Por ejemplo, `ParkingServiceImpl` conserva las reglas de negocio y `ParkingRepository` continúa utilizando JPA. La principal diferencia respecto del desarrollo local es la ubicación del proceso Java y la URL pública de Retrofit.

**Clientes HTTP en sus capas correspondientes:**

- **Retrofit:** Android → BFF por HTTPS, con `Authorization: Bearer <access_token>`.
- **Caddy:** proxy inverso de HTTPS público a HTTP privado; no implementa lógica del negocio ni autentica contra Cognito por sí mismo.
- **RestClient:** BFF → Parking/Incidents y, para los casos que lo requieran, Incidents → Parking.
- **JPA/JDBC:** cada microservicio → su propia base PostgreSQL; el BFF **no** se conecta a PostgreSQL para persistir estacionamientos o incidentes.

# 3. Recursos AWS y configuración de red

El entorno utilizado fue una instancia de AWS Academy Learner Lab con estos parámetros:

| Recurso | Configuración implementada | Razón |
| --- | --- | --- |
| Nombre de instancia | `saba-backend` | Identificar el host del backend |
| Región | `us-east-1` (N. Virginia) | Región del laboratorio |
| Tipo EC2 | `t3.medium` (2 vCPU, 4 GiB RAM) | Permitir ejecutar los cuatro contenedores |
| Sistema operativo | Amazon Linux 2023 (x86_64) | Host Linux compatible con Docker |
| Volumen raíz EBS | 20 GiB, ampliado desde 8 GiB | Espacio para compilación e imágenes Docker |
| Elastic IP | `52.54.22.213` | Mantener la dirección pública entre paradas/inicios normales de la instancia |
| Nombre DNS usado | `52-54-22-213.sslip.io` | Resolver el dominio a la Elastic IP para configurar HTTPS |
| Security Group TCP 80 | Entrada pública | HTTP y desafíos necesarios para obtención/renovación del certificado |
| Security Group TCP 443 | Entrada pública | API HTTPS accesible por Android/Postman |
| Security Group TCP 22 | Acceso SSH restringido a las fuentes autorizadas | Administración de la instancia |
| Puertos 8080, 8081, 8082 | **No abiertos al público en el Security Group** | Mantener internos BFF y microservicios |

`sslip.io` es un servicio DNS público que resuelve nombres basados en direcciones IP. **No es una dirección privada ni una garantía de disponibilidad permanente:** para una solución de producción sería preferible un dominio propio con DNS y políticas de operación administradas.

La Elastic IP no mantiene EC2 encendida: únicamente ayuda a conservar la dirección. Además, tanto EBS como la dirección IPv4 pública pueden consumir presupuesto aunque la instancia esté detenida. Se debe vigilar el crédito y las restricciones del Learner Lab.

# 4. Contenerización: tres microservicios y Caddy

El repositorio del backend se obtuvo en EC2 mediante Git desde el proyecto `APP_MOVIL_SABA`, conservando los tres proyectos Gradle independientes:

```text
APP_MOVIL_SABA/
├── app/                         # Android (no se ejecuta en EC2)
└── springboot/
    ├── compose.yaml             # Orquestación de cuatro contenedores
    ├── Caddyfile                # Regla de proxy HTTPS → BFF
    ├── deploy/
    │   ├── parking.env          # Variables privadas, no versionadas
    │   ├── incidents.env        # Variables privadas, no versionadas
    │   └── bff.env              # Variables privadas, no versionadas
    ├── parking/
    │   ├── Dockerfile
    │   └── .dockerignore
    ├── incidents/
    │   ├── Dockerfile
    │   └── .dockerignore
    └── bff/
        ├── Dockerfile
        └── .dockerignore
```

**Dockerfiles:** se utilizó una compilación *multi-stage*: una etapa con Eclipse Temurin **JDK 26** y Gradle que produce el `bootJar`, y otra etapa con **JRE 26** para ejecutar únicamente la aplicación compilada. Cada proyecto conserva su propio código y dependencias. Las imágenes se construyeron localmente en EC2 como `saba-parking:local`, `saba-incidents:local` y `saba-bff:local`.

**Docker Compose:** define los servicios, las variables externas, las dependencias y una red interna común llamada `saba`. Los nombres de servicio (`parking`, `incidents` y `bff`) actúan como nombres DNS privados dentro de esa red. Por eso `http://parking:8081` funciona desde el BFF sin utilizar la Elastic IP.

Resumen de conexiones de Compose:

| Contenedor | Puerto de aplicación | Publicación en host | Comunicación interna |
| --- | --- | --- | --- |
| `parking` | 8081 | Ninguna | Recibe solicitudes de BFF y, si corresponde, de Incidents |
| `incidents` | 8082 | Ninguna | Recibe solicitudes de BFF; puede consultar Parking |
| `bff` | 8080 | Solo `127.0.0.1:8080:8080` | Atiende `caddy` y utiliza RestClient para llamar a los servicios |
| `caddy` | 80/443 | `80:80` y `443:443` | Reenvía solicitudes a `http://bff:8080` |

El mapeo de puerto de BFF en el host es **solo loopback**, de modo que el acceso remoto pasa por Caddy. Los contenedores comparten la red Docker, por lo que Caddy puede alcanzar directamente `bff:8080` aunque el puerto del host esté limitado a `127.0.0.1`.

El archivo `Caddyfile` utilizado contiene:

```caddyfile
52-54-22-213.sslip.io {
    reverse_proxy bff:8080
}
```

Caddy gestiona la terminación HTTPS y la obtención/renovación del certificado TLS. Se agregaron volúmenes persistentes `caddy_data` y `caddy_config` para conservar sus datos y certificados. La configuración no utiliza `tls_insecure_skip_verify` ni exige desactivar la verificación TLS en Android o Postman.

**Las imágenes Docker y volúmenes locales persisten en el disco de EC2**, distinto de los datos de negocio almacenados en Supabase.

# 5. Configuración y seguridad

Véase el flujo de access token en [SECURITY.md](SECURITY.md).

# 6. Resumen histórico del despliegue realizado

| Etapa | Trabajo realizado | Resultado observado |
| --- | --- | --- |
| 1. Preparación del host | Crear EC2, conectar por SSH e instalar Git, Docker y Compose | Acceso administrativo y Docker operativo |
| 2. Recursos | Cambiar a `t3.medium`, ampliar EBS de 8 a 20 GiB y expandir sistema XFS | Recursos suficientes para construir y ejecutar imágenes |
| 3. Código | Clonar el repositorio y preparar los Dockerfile de Parking, Incidents y BFF | Tres imágenes Java 26 compiladas localmente |
| 4. Variables privadas | Configurar bases Supabase separadas y parámetros del User Pool Cognito | Servicios configurados sin credenciales en el repositorio |
| 5. Red interna | Crear `compose.yaml` con red `saba` y URLs `http://parking:8081`, `http://incidents:8082` | Comunicación privada entre servicios |
| 6. Inicio del backend | Iniciar Parking, Incidents y BFF con Docker Compose | Los tres contenedores quedaron `Up` |
| 7. Prueba inicial | Consultar BFF en `127.0.0.1:8080` sin token | Ambas rutas respondieron `401 Unauthorized` |
| 8. Acceso estable | Asociar Elastic IP y comprobar el DNS `sslip.io` | Nombre público resuelto hacia EC2 |
| 9. HTTPS | Habilitar 80/443, incorporar Caddy y resolver un conflicto inicial por puerto 443 ocupado | URL HTTPS pública operativa |
| 10. Seguridad real | Obtener access token de Cognito en Postman mediante PKCE | Se pudieron enviar consultas autenticadas |
| 11. Integración | Probar GET de Parking e Incidents a través de Caddy y BFF | Ambas solicitudes devolvieron `200 OK` |
| 12. Teléfono | Cambiar la URL base del BFF en Android y generar/instalar APK | Android accedió al BFF público y creó un estacionamiento |
| 13. Sesión | Cerrar sesión e iniciar nuevamente en Android | El estacionamiento seguía visible tras ingresar otra vez |

**Aclaración sobre la última prueba:** ver un estacionamiento tras reiniciar sesión es una buena evidencia funcional de continuidad, pero no demuestra de forma aislada que el registro se leyó nuevamente desde Supabase, porque Android también dispone de caché Room. Para verificar inequívocamente la persistencia remota se debe consultar el registro desde Postman, una instalación limpia u otro dispositivo, o verificarlo directamente en la tabla remota.

# 7. Contratos públicos y flujos

Véase [API_ENDPOINTS.md](API_ENDPOINTS.md).

# 8. Comandos de operación y diagnóstico

Todos los comandos siguientes se ejecutan **por SSH dentro de EC2**, en el directorio del backend:

```bash
cd ~/APP_MOVIL_SABA/springboot
```

| Objetivo | Comando |
| --- | --- |
| Validar sintaxis de Compose | `sudo docker compose config -q` |
| Ver los contenedores | `sudo docker compose ps` |
| Iniciar o reconciliar servicios | `sudo docker compose up -d` |
| Ver logs de Caddy | `sudo docker compose logs --tail=50 caddy` |
| Ver logs del BFF | `sudo docker compose logs --tail=50 bff` |
| Ver logs de Parking | `sudo docker compose logs --tail=50 parking` |
| Ver logs de Incidents | `sudo docker compose logs --tail=50 incidents` |
| Comprobar puertos ocupados | `sudo ss -ltnp` (identificar procesos en puertos 80 y 443) |
| Confirmar servicio Docker | `sudo systemctl status docker` |
| Consultar ruta protegida | `curl -i https://52-54-22-213.sslip.io/api/parking` |

La consulta `curl` anterior, **sin token**, normalmente devuelve `401`. Para probar la base remota y la aplicación, usar Postman con token válido o la app Android autenticada.

### Encendido y apagado del Learner Lab

- **Al terminar:** detener la instancia desde EC2 (`Stop instance`) y luego finalizar la sesión del laboratorio (`End Lab`) cuando corresponda. **No** utilizar `Terminate instance` ni `Reset Lab` si se quiere conservar el entorno.
- **Al regresar:** iniciar el laboratorio (`Start Lab`), revisar si `saba-backend` quedó detenida e iniciarla si es necesario; verificar la Elastic IP, Docker y `sudo docker compose ps`.
- Los servicios tienen configurado `restart: unless-stopped`. **Aun así no se ha demostrado todavía un ciclo completo de Stop/Start** con recuperación automática: conviene comprobar que Docker esté habilitado al arranque y que los cuatro contenedores se levanten como se espera.
- En Learner Lab no se garantiza operación 24/7. Una EC2 detenida, el cierre del laboratorio o el agotamiento del presupuesto dejarán la API temporalmente inaccesible.

### En caso de fallo

| Síntoma | Comprobación inicial |
| --- | --- |
| Android muestra error de conexión | Verificar que Lab y EC2 estén activos, dominio DNS y conexión HTTPS |
| HTTPS no responde | Verificar SG 80/443, estado de Caddy, logs TLS y posibles conflictos de puertos |
| `502 Bad Gateway` | Verificar BFF y conectividad `caddy → bff:8080` |
| `401 Unauthorized` con token | Revisar vigencia/tipo de token, issuer y client ID configurados; no compartir el JWT |
| `500` / errores internos | Revisar logs de BFF y del microservicio relacionado, sin publicar credenciales |
| Error PostgreSQL | Revisar variables `DB_*`, red hacia Supabase y el estado de la base correcta |
| Reinicio no levanta contenedores | Verificar Docker al arranque y la política de reinicio; usar `docker compose up -d` si corresponde |

# 9. Alcance efectivamente validado y pruebas pendientes

**Confirmado en la sesión de implementación del 25-11-2026:**

- Tres proyectos Spring Boot Java 26 compilados como imágenes Docker, más Caddy.
- BFF accesible mediante `https://52-54-22-213.sslip.io` con un certificado aceptado por el navegador del equipo de pruebas.
- Respuesta `401` en rutas protegidas cuando falta autenticación.
- Respuesta `200 OK` para `GET /api/parking` y `GET /api/incidents` desde Postman con access token de Cognito.
- Android accedió al BFF publicado por HTTPS; se observó la creación de un estacionamiento y su visualización después de cerrar e iniciar sesión nuevamente.

**Conclusión arquitectónica:** EC2 cumple el rol de **infraestructura de alojamiento y conectividad**, Docker Compose organiza su ejecución, Caddy ofrece el acceso HTTPS, el BFF mantiene el punto único de entrada y los servicios CSR preservan la lógica y persistencia separadas. La integración no requiere alterar los principios MVVM/Repository del cliente Android ni mezclar entidades Room con entidades JPA. La comunicación Android → HTTPS → BFF → microservicios fue probada; las pruebas pendientes delimitan el alcance exacto de la validación.
