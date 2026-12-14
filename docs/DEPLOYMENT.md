# SABA: Despliegue AWS EC2 y operación
- [SABA: Despliegue AWS EC2 y operación](#saba-despliegue-aws-ec2-y-operación)
  - [1. Topología](#1-topología)
  - [2. Archivos y dependencias](#2-archivos-y-dependencias)
  - [3. Configuración de los servicios](#3-configuración-de-los-servicios)
    - [3.1 Preparar Maintenance](#31-preparar-maintenance)
  - [4. Construcción y despliegue en EC2](#4-construcción-y-despliegue-en-ec2)
  - [5. Verificación y diagnóstico](#5-verificación-y-diagnóstico)
  - [6. Entrega y operación futura](#6-entrega-y-operación-futura)

## 1. Topología

Entorno académico AWS Academy Learner Lab, EC2 `t3.medium` (2 vCPU, 4 GiB), Amazon Linux 2023, EBS 20 GiB. Caddy publica HTTPS; BFF y tres microservicios se ejecutan en Docker. Las bases PostgreSQL se alojan en dos proyectos Supabase. La disponibilidad depende del laboratorio; no es infraestructura de producción permanente.

| Servicio | Imagen | Puerto | Exposición |
|---|---|---|---|
| caddy | Caddy | 80/443 | Pública, TLS |
| bff | `saba-bff:local` | 8080 | Interna / loopback 127.0.0.1 |
| parking | `saba-parking:local` | 8081 | Interna |
| incidents | `saba-incidents:local` | 8082 | Interna |
| maintenance | `saba-maintenance:local` | 8083 | Interna |

Security Group: habilitar 80/443 para proxy y SSH 22 restringido a administración autorizada; no publicar 8080–8083. El dominio TLS debe resolver a la IP de la instancia. El Caddyfile reenvía a `bff:8080`; no deshabilitar la validación del certificado.

## 2. Archivos y dependencias

- `springboot/compose.yaml`, Caddyfile, Dockerfiles de Parking/Incidents/BFF y variables del despliegue original: configurados en EC2. El ZIP fuente inspeccionado no contiene estos archivos de infraestructura base; recuperarlos del respaldo de EC2 o del administrador antes de recrear el entorno.
- `springboot/compose.maintenance.yaml` y `springboot/maintenance/Dockerfile`: incluidos en el proyecto. El overlay usa `saba-maintenance:local`, 768 MiB de límite y `PARKING_BASE_URL=http://parking:8081`.
- Java 26 para los servicios; Gradle Wrapper por servicio. Versionar `gradle/wrapper/gradle-wrapper.jar`; si `.gitignore` excluye `*.jar`, conservar excepción `!**/gradle/wrapper/gradle-wrapper.jar`. No versionar artefactos `build/`.
- Dockerfiles de despliegue multi-stage: JDK 26 compila `bootJar`; JRE 26 ejecuta la aplicación empaquetada. No copiar `.env` al contexto ni a la imagen.

## 3. Configuración de los servicios

Entregar los valores reales por separado y de forma segura. No publicar contraseñas ni tokens. Los siguientes son nombres de variables, no credenciales.

| Servicio | Variables |
|---|---|
| Todos | `COGNITO_ISSUER_URI`, `COGNITO_APP_CLIENT_ID`; `SERVER_PORT` si se necesita cambiar el default |
| Parking | `DB_URL`, `DB_USER`, `DB_PASSWORD` |
| Incidents | `DB_URL`, `DB_USER`, `DB_PASSWORD`, `PARKING_SERVICE_URL=http://parking:8081` |
| BFF | `PARKING_SERVICE_URL=http://parking:8081`, `INCIDENTS_SERVICE_URL=http://incidents:8082`, `MAINTENANCE_BASE_URL=http://maintenance:8083` (este último tiene ese valor por defecto en el cliente) |
| Maintenance | `MAINTENANCE_DB_URL`, `MAINTENANCE_DB_USERNAME`, `MAINTENANCE_DB_PASSWORD`, `PARKING_BASE_URL=http://parking:8081` (overlay) |

Los archivos privados de Parking/Incidents/BFF se definen en el compose base del host; no asumir que están versionados. Configurar el mismo User Pool y cliente en todos. En Supabase abrir **Connect → Session pooler → JDBC**, copiar host y referencia reales del proyecto correspondiente; no asumir región o prefijo del host.

### 3.1 Preparar Maintenance

1. Respaldar BD. En el proyecto Parking, con usuario administrador, ejecutar una sola vez `springboot/maintenance/setup_supabase.sql` si el rol aún no existe; revisar antes si ya existe. Asignar contraseña robusta al rol por un canal privado y verificar privilegios; no utilizar la cuenta postgres desde Maintenance.
2. Guardar en el host `/home/ec2-user/.saba-maintenance.env` (ruta default del overlay). Alternativamente configurar `SABA_MAINTENANCE_ENV_FILE` para Compose. Crear con `umask 077` y `chmod 600`.

```dotenv
MAINTENANCE_DB_URL=jdbc:postgresql://HOST_SESSION_POOLER:5432/postgres?sslmode=require
MAINTENANCE_DB_USERNAME=saba_maintenance.PROJECT_REF
MAINTENANCE_DB_PASSWORD='REEMPLAZAR_EN_PRIVADO'
COGNITO_ISSUER_URI=https://cognito-idp.REGION.amazonaws.com/USER_POOL_ID
COGNITO_APP_CLIENT_ID=APP_CLIENT_ID
```

El host corregido durante el despliegue del 11 de diciembre fue `aws-1-us-east-2.pooler.supabase.com`; comprobar el valor vigente del proyecto. El usuario del pooler combina rol y referencia. `local.properties` no es necesario para este microservicio.

## 4. Construcción y despliegue en EC2

Usar el commit/rama autorizado de la entrega, no cambiar la rama final después del plazo académico. Respaldar configuración local, imágenes actuales y bases antes de recrear contenedores. Desde `~/APP_MOVIL_SABA/springboot`, con los Dockerfiles y compose base recuperados:

```bash
free -h
df -h /
sudo docker stats --no-stream
sudo docker compose -f compose.yaml -f compose.maintenance.yaml config --quiet
sudo docker compose -f compose.yaml -f compose.maintenance.yaml config --services
```

Deben aparecer los cinco servicios. Confirmar que los cinco comparten una red accesible por DNS de servicio; si el compose base define red explícita, el overlay debe incorporarse a esa misma red. No mostrar la salida completa de `config`, pues puede incluir secretos.

Construir secuencialmente para limitar RAM; no reconstruir servicios que no han cambiado. Para un despliegue desde cero (con los Dockerfiles correspondientes):

```bash
sudo docker build -t saba-parking:local ./parking
sudo docker build -t saba-incidents:local ./incidents
sudo docker build -t saba-maintenance:local ./maintenance
sudo docker build -t saba-bff:local ./bff
```

```bash
sudo docker compose -f compose.yaml -f compose.maintenance.yaml up -d parking incidents
sudo docker compose -f compose.yaml -f compose.maintenance.yaml up -d --no-deps --pull never maintenance
sudo docker compose -f compose.yaml -f compose.maintenance.yaml logs --tail=80 maintenance
```

Tras confirmar Hikari, Flyway y `Started MaintenanceApplication`, iniciar BFF y Caddy. Si se actualiza una imagen existente, recrear el contenedor correspondiente con `--force-recreate`; preservar los demás si están sanos.

```bash
sudo docker compose -f compose.yaml -f compose.maintenance.yaml up -d --no-deps --force-recreate --pull never bff
sudo docker compose -f compose.yaml -f compose.maintenance.yaml up -d caddy
sudo docker compose -f compose.yaml -f compose.maintenance.yaml ps
```

No ejecutar `down -v`, `git clean` ni borrar volúmenes sin respaldo. Caddy debe preservar sus volúmenes de certificados. Todas las operaciones normales deben usar ambos archivos Compose.

## 5. Verificación y diagnóstico

| Señal | Acción |
|---|---|
| Gradle no encuentra wrapper JAR | Comprobar que está incluido en Git y contexto Docker |
| `ENOTFOUND tenant/user` de pooler | Verificar host, referencia y rol LOGIN del proyecto; no asumir región |
| Error Flyway | Comprobar permisos, esquema y checksum; no borrar historial |
| 401/403 | Validar access token, grupo único y cliente Cognito; distinguir autenticación y autorización |
| 503 | Consultar logs de servicio dependiente, DNS y red Docker |
| OOM / falta de disco | Revisar RAM, recursos y logs; compilar secuencialmente |

Logs de Maintenance del 11 de diciembre: Hikari iniciado, V1 aplicada en `maintenance`, JPA iniciado y Tomcat 8083 activo; arranque en 11,316 s. El equipo confirmó instalación del APK y persistencia funcional. No se volvió a consultar el host al redactar esta documentación.

## 6. Entrega y operación futura

Para evaluar desde Android, usar URL HTTPS vigente en `.env` raíz y Cognito configurado; mantener Learner Lab encendido durante la defensa. Para reproducir en otro entorno son necesarios compose base, Dockerfiles de servicios anteriores, Caddyfile y credenciales privadas además del código versionado. Antes de una operación empresarial: cuenta de nube permanente, dominio, backup/restore probado, monitoreo, presupuesto y gestión de accesos. No hay compromiso de SLA ni publicación en tienda.
