# SABA: Casos de uso y flujos
- [SABA: Casos de uso y flujos](#saba-casos-de-uso-y-flujos)
  - [1. Flujos de la versión 3.0.0](#1-flujos-de-la-versión-300)
  - [2. Pantallas y validaciones](#2-pantallas-y-validaciones)
  - [3. Secuencia de demostración recomendada](#3-secuencia-de-demostración-recomendada)
  - [4. Historias de usuario del levantamiento original](#4-historias-de-usuario-del-levantamiento-original)
- [1. Historias de usuario y criterios de aceptación](#1-historias-de-usuario-y-criterios-de-aceptación)
    - [HU-01: Estado operacional \[MVP\]](#hu-01-estado-operacional-mvp)
    - [HU-02: Estado operacional \[MVP\]](#hu-02-estado-operacional-mvp)
    - [HU-03: Incidentes \[MVP\]](#hu-03-incidentes-mvp)
    - [HU-04: Incidentes \[MVP\]](#hu-04-incidentes-mvp)
    - [HU-05: Procedimientos \[MVP\]](#hu-05-procedimientos-mvp)
  - [HU-06: Directorio \[MVP\]](#hu-06-directorio-mvp)
    - [HU-07: Mantenimiento \[Posterior\]](#hu-07-mantenimiento-posterior)
    - [HU-08: Incidentes \[MVP\]](#hu-08-incidentes-mvp)
    - [HU-09: Incidentes \[MVP\]](#hu-09-incidentes-mvp)
    - [HU-10: Alertas \[Posterior\]](#hu-10-alertas-posterior)
    - [HU-11: Indicadores \[Posterior\]](#hu-11-indicadores-posterior)
    - [HU-12: Mantenimiento \[Posterior\]](#hu-12-mantenimiento-posterior)
    - [HU-13: Login y Registro \[MVP\]](#hu-13-login-y-registro-mvp)
    - [HU-14: Selector de Usuario  \[Posterior\]](#hu-14-selector-de-usuario--posterior)

## 1. Flujos de la versión 3.0.0

| Caso | Actor autorizado | Flujo y resultado |
|---|---|---|
| Acceder | Todos | Login Cognito → perfil desde grupos → Home; sin grupo único no hay permisos remotos. |
| Consultar parking | Cuatro perfiles | Seleccionar estacionamiento → consultar plazas y estado disponible; cliente sin módulos internos. |
| Administrar parking | ADMIN | Formulario → validar nombre/capacidad → POST o PATCH → refrescar; DELETE con revisión y restricciones de integridad. |
| Administrar equipos | ADMIN | Elegir parking → Revisar equipos → registrar/editar estado → persistencia remota; retiro lógico con revisión. |
| Consultar equipos | Trabajadores | Elegir parking → consultar catálogo/estado. |
| Reportar incidencia | Trabajadores | Elegir parking y equipo remoto → tipo, descripción y estado → POST → ticket e historial. |
| Editar/resolver incidencia | Trabajadores | Abrir ticket pendiente → actualizar datos o documentar resolución → PUT → historial; no reabrir resuelto. |
| Programar mantenimiento | ADMIN/Jefe | Elegir equipo activo → título, fecha, intervalo, notas → POST con UUID → PENDING. |
| Ejecutar mantenimiento | Trabajadores | Abrir tarea pendiente → iniciar → completar con revisiones actuales; si recurrente y equipo activo, verificar siguiente tarea. |
| Cancelar / archivar | ADMIN/Jefe para cancelar; ADMIN para archivar | Aplicar reglas de estado y revisión; conservar historial físico en PostgreSQL. |
| Consultar guías | Trabajadores | Abrir procedimiento → revisar pasos → marcador de soporte si corresponde. |
| Gestionar datos locales | ADMIN según UI | Operaciones Room de demostración; no confundir con CRUD remoto. |
| Cerrar sesión | Todos | Limpiar sesión y regresar al acceso; datos remotos permanecen. |

## 2. Pantallas y validaciones

Home prioriza Revisar equipos antes de Gestionar incidencias. El flujo operativo requiere estacionamiento y equipo existentes para los módulos remotos. Los estados de carga, lista vacía, error y éxito deben distinguirse. Los formularios de estacionamiento validan capacidad, los de equipos nombre/tipo/estado, los de incidencias vínculos y descripción, y los de mantenimiento fecha e intervalo. La revisión del servidor evita sobrescribir modificaciones concurrentes en los contratos que la exponen.

Login release ofrece Cognito; el formulario de acceso local se conserva solo en debug. Guías y mantención local incluyen recursos nativos; selector multimedia local no implica subida remota. Si AWS no está disponible, no ofrecer una escritura remota como exitosa; usar datos locales disponibles cuando corresponda.

## 3. Secuencia de demostración recomendada

ADMIN crea parking/equipo de prueba; Jefe reporta incidencia y programa mantenimiento; equipo de mantención consulta/resuelve la incidencia y ejecuta mantenimiento; CUSTOMER consulta parking sin acceso a rutas internas. Verificar persistencia con segunda sesión o consulta remota y comprobar una operación denegada. Usar registros de prueba autorizados, no datos reales.

## 4. Historias de usuario del levantamiento original

Los IDs HU se conservan para trazabilidad. Sus criterios son históricos/propuestos; las funciones efectivas son las descritas arriba. En particular, mantenimiento programado ya existe; evidencia remota, alertas push, reportes formales, directorio completo y selector multicuenta siguen sin acreditarse. No interpretar "MVP" o "Posterior" como resultado actual.

# 1. Historias de usuario y criterios de aceptación

Formato: Como \[rol\], quiero \[funcionalidad\], para \[beneficio\]. HU-01 a HU-07 se basan en ejemplos referenciales de la presentación, normalizados para documentación. HU-08 a HU-12 son complementarias. Los criterios de aceptación son propuestas para validación.

### HU-01: Estado operacional \[MVP\]

Como jefe de parking, quiero consultar el estado de los servicios tecnológicos críticos de mi estacionamiento, para identificar rápidamente afectaciones.

- Criterio propuesto: Ver servicios asociados al estacionamiento.
- Criterio propuesto: Distinguir estados disponible, degradado y fuera de servicio.

### HU-02: Estado operacional \[MVP\]

Como supervisor, quiero visualizar los estacionamientos con problemas operacionales, para priorizar la coordinación de contingencias.

- Criterio propuesto: Consultar la lista de estacionamientos.
- Criterio propuesto: Identificar y filtrar aquellos afectados.

### HU-03: Incidentes \[MVP\]

Como operador, quiero reportar incidentes adjuntando fotografías o videos desde galeria, para entregar evidencia al soporte.

- Criterio propuesto: Seleccionar parking y servicio afectado.
- Criterio propuesto: Describir el problema, adjuntar evidencia y registrar el incidente.

### HU-04: Incidentes \[MVP\]

Como especialista de soporte, quiero registrar acciones realizadas y su evidencia, para mantener trazabilidad de la atención.

- Criterio propuesto: Consultar incidente.
- Criterio propuesto: Registrar actividades, adjuntos y actualización de estado.

### HU-05: Procedimientos \[MVP\]

Como operador, quiero buscar procedimientos por problema tecnológico, para ejecutar un diagnóstico inicial sin depender de otra persona.

- Criterio propuesto: Buscar por servicio o tipo de falla.
- Criterio propuesto: Visualizar instrucciones iniciales ordenadas.

## HU-06: Directorio \[MVP\]

Como jefe de parking, quiero identificar el contacto y canal de escalamiento asociado al servicio, para solicitar ayuda al responsable adecuado.

- Criterio propuesto: Consultar contactos por servicio.
- Criterio propuesto: Distinguir soporte interno y proveedor externo.

### HU-07: Mantenimiento \[Posterior\]

Como responsable de mantenimiento, quiero registrar tareas realizadas y sus evidencias, para demostrar el cumplimiento del plan preventivo.

- Criterio propuesto: Seleccionar equipo intervenido.
- Criterio propuesto: Registrar actividad, fecha y evidencia; consultar historial.

### HU-08: Incidentes \[MVP\]

Como operador, quiero consultar los incidentes reportados, para conocer su estado de atención.

- Criterio propuesto: Visualizar incidentes propios y estados.

### HU-09: Incidentes \[MVP\]

Como jefe de parking, quiero validar que un incidente fue resuelto, para confirmar la recuperación del servicio.

- Criterio propuesto: Consultar evidencia de resolución y registrar validación.

### HU-10: Alertas \[Posterior\]

Como responsable tecnológico, quiero recibir alertas de fallas críticas, para conocer interrupciones oportunamente.

- Criterio propuesto: Visualizar alerta y servicio afectado.

### HU-11: Indicadores \[Posterior\]

Como supervisor, quiero consultar indicadores de disponibilidad, para analizar comportamiento operacional.

- Criterio propuesto: Consultar indicadores definidos con el cliente.

### HU-12: Mantenimiento \[Posterior\]

Como responsable de mantenimiento, quiero generar reportes de tareas ejecutadas, para respaldar el cumplimiento ante auditorías.

- Criterio propuesto: Obtener reporte con fechas y evidencia asociada.

### HU-13: Login y Registro \[MVP\]

Como [cualquier empleado], quiero acceder a la aplicación exitosamente en una pantalla de acceso segura.

- Criterio propuesto: Poder acceder (logearse) a la app mediante Cognito (si es en internet) o Room (si es local).

### HU-14: Selector de Usuario  \[Posterior\]

Como [cualquier empleado], quiero poder cambiar facilmente de usuario en caso de tener más de una cuenta en segundos.

- Criterio propuesto: Poder cambiar de usuario (logearse con otra cuenta en caso que la 2da cuenta no este logeada) a la app mediante un botón en la UI.

Referencias: [Alcance](01_SCOPE_AND_REQUIREMENTS.md), [Reglas](02_BUSINESS_RULES.md), [API](API_ENDPOINTS.md), [Diseño](DESIGN_SYSTEM.md).
