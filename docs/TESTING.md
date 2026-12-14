# SABA: Pruebas y verificación
- [SABA: Pruebas y verificación](#saba-pruebas-y-verificación)
  - [1. Herramientas y alcance](#1-herramientas-y-alcance)
  - [2. Suites existentes (ejemplos verificables en el código)](#2-suites-existentes-ejemplos-verificables-en-el-código)
  - [3. Ejecución desde la raíz (PowerShell)](#3-ejecución-desde-la-raíz-powershell)
  - [4. Casos de aceptación y regresión](#4-casos-de-aceptación-y-regresión)
  - [5. Resultados conocidos y pendientes](#5-resultados-conocidos-y-pendientes)
  - [6. Firma y verificación del APK](#6-firma-y-verificación-del-apk)

## 1. Herramientas y alcance

Android usa JUnit, MockK, corrutinas de prueba, Robolectric y Compose UI Test. Gradle habilita cobertura unitaria en debug; backend usa pruebas Java/Spring Boot, Mockito y pruebas de integración según servicio. La existencia de un archivo de prueba no acredita su ejecución ni cobertura.

## 2. Suites existentes (ejemplos verificables en el código)

| Área | Ejemplos |
|---|---|
| Roles / sesión | `AppRoleTest`, `SessionUserTest`, `ProfileUiPolicyTest` |
| Home / parking | `HomeScreenComposeTest`, `RemoteParkingFormViewModelTest`, `ParkingCacheReconciliationTest`, `ParkingRoomCacheIntegrationTest` |
| Equipos | `EquipmentRepositoryTest`, `EquipmentUiStateTest` |
| Incidencias | `RemoteIncidentReportTest`, `IncidentRemoteEditTest`, `RemoteIncidentCreationRepositoryTest` |
| Maintenance | `ScheduledMaintenanceViewModelTest`, `ScheduledMaintenanceRepositoryTest` |
| Parking backend | `ParkingControllerTest`, `ParkingServiceImplTest`, `EquipmentServiceIntegrationTest`, `EquipmentRbacHttpTest` |
| Incidents backend | `IncidentControllerTest`, `IncidentServiceImplTest`, `IncidentRepositoryIntegrationTest`, `ParkingClientImplTest` |
| Maintenance backend | `MaintenanceRulesTest`, `ScheduledMaintenanceIntegrationTest`, `MaintenanceDirectRbacTest`, `ParkingClientHttpTest` |
| BFF | `BffControllerTest`, `RbacHttpTest`, `MaintenanceBffRbacTest`, `MaintenanceClientForwardingTest` |

## 3. Ejecución desde la raíz (PowerShell)

```powershell
.\gradlew.bat --no-daemon --max-workers=1 :app:testDebugUnitTest
.\gradlew.bat --no-daemon --max-workers=1 :app:testDebugUnitTest --tests "*HomeScreenComposeTest"
.\springboot\parking\gradlew.bat -p springboot/parking --no-daemon --max-workers=1 test
.\springboot\incidents\gradlew.bat -p springboot/incidents --no-daemon --max-workers=1 test
.\springboot\maintenance\gradlew.bat -p springboot/maintenance --no-daemon --max-workers=1 test
.\springboot\bff\gradlew.bat -p springboot/bff --no-daemon --max-workers=1 test
```

Preparar SDK/variables Android y Java 26 para backend. Ejecutar secuencialmente si hay poca RAM; revisar si las pruebas de integración requieren configuración adicional. Los reportes de tareas `test` se encuentran bajo `build/reports/tests/` del módulo. En Android, el reporte corresponde a `testDebugUnitTest`. Consultar las tareas disponibles con `tasks --all` antes de solicitar un reporte de cobertura específico. No confundir porcentaje de pruebas aprobadas con cobertura de líneas/ramas.

## 4. Casos de aceptación y regresión

| ID | Caso | Resultado esperado |
|---|---|---|
| PU-01 | Login inválido o token vencido | Error controlado / 401 |
| PU-02 | Capacidad negativa o libres > total | Rechazo y feedback |
| PU-03 | Equipo de otro parking en incidencia | Rechazo de vínculo |
| PU-04 | Red caída | Error controlado, caché anterior no invalidada |
| PU-05 | Cliente consulta equipos/incidencias | 403 incluso por acceso directo |
| PU-06 | Revisión obsoleta de parking/equipo/maintenance | Conflicto y recarga |
| PU-07 | Incidencia resuelta | No reabrir/editar |
| PU-08 | Alta Maintenance con mismo UUID y datos | Recuperar registro existente |
| PU-09 | Completar mantenimiento recurrente | Sucesor válido sin duplicados |
| PU-10 | Reiniciar app y consultar desde otra sesión | Datos remotos conservados |
| PU-11 | Cambio de perfil y sesión | No reutilizar autorización previa |
| PU-12 | APK firmado instalado | Arranque, login y flujos principales |

Para una demostración unitaria: identificar una prueba existente, explicar Arrange/Act/Assert, dependencia simulada, expectativa y resultado. Ejecutar el test real en lugar de presentar una captura como evidencia única.

## 5. Resultados conocidos y pendientes

- El 11 de diciembre de 2026 Maintenance inició en EC2, conectó a PostgreSQL y aplicó Flyway V1 correctamente. El equipo informó persistencia funcional y la instalación de la release 3.0.0 en teléfono.
- Se generaron APK y AAB firmados según el equipo. Esto no certifica que todas las suites posteriores al parche 08/10A hayan sido ejecutadas.
- No se adjunta reporte final consolidado de tests ni cobertura verificada; registrar los resultados del commit entregado antes de declarar aceptación completa. No se inventa porcentaje de cobertura.
- Validar selección multimedia local, marcador nativo, modo oscuro y errores en dispositivo. No hay API pública de datos independiente acreditada en el código revisado; Cognito es proveedor de identidad y no sustituye automáticamente ese requisito de la pauta.

## 6. Firma y verificación del APK

```powershell
.\gradlew.bat --no-daemon --max-workers=1 :app:assembleRelease
.\gradlew.bat --no-daemon --max-workers=1 :app:bundleRelease
```

Usar `apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk` desde Android SDK Build Tools (ajustar ruta). Instalar con `adb install` el APK. Si la firma es distinta, hacer respaldo de datos locales y desinstalar versión previa antes de instalar; no compartir la clave de firma.