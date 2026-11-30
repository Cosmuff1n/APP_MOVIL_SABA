# SABA: Casos de uso y flujos

- [SABA: Casos de uso y flujos](#saba-casos-de-uso-y-flujos)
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
- [2. Funcionalidades y pantallas](#2-funcionalidades-y-pantallas)
    - [Describir cada funcionalidad, sus formularios, validaciones, navegación y comportamiento esperado.](#describir-cada-funcionalidad-sus-formularios-validaciones-navegación-y-comportamiento-esperado)
  - [2.1 Pantalla de Login](#21-pantalla-de-login)
  - [2.2 Gestión de incidentes](#22-gestión-de-incidentes)
  - [2.3 Pantalla de Guías](#23-pantalla-de-guías)
  - [2.4 Pantalla de Mantenciones](#24-pantalla-de-mantenciones)
  - [2.5 Pantalla Home](#25-pantalla-home)


> Las historias, criterios y flujos conservan su carácter propuesto o esperado; no equivalen a una certificación de implementación.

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

# 2. Funcionalidades y pantallas

### Describir cada funcionalidad, sus formularios, validaciones, navegación y comportamiento esperado.

La aplicación SABA dispone de diferentes módulos orientados a la supervisión tecnológica de estacionamientos, gestión de incidentes y consulta de información operacional.

Cada funcionalidad se encuentra organizada en su propio módulo de interfaz, siguiendo la arquitectura establecida para el proyecto.

## 2.1 Pantalla de Login

**Archivos relacionados:**

- ui/login/LoginScreen.kt
- ui/login/LoginViewModel.kt
- ui/login/LoginUiState.kt
- auth/CognitoAuthManager.kt

**Descripción:**

El módulo de inicio de sesión permite autenticar a los usuarios para acceder a las funcionalidades de SABA.

La aplicación contempla dos mecanismos de acceso:

- **Autenticación remota:** mediante Amazon Cognito, utilizando el flujo Authorization Code con PKCE.
- **Acceso local:** mediante datos almacenados en Room, según lo contemplado en los requerimientos del proyecto. Su funcionamiento específico debe verificarse en la implementación actual.

**Flujo de funcionamiento:**

1. El usuario accede a la pantalla de Login.
2. Selecciona el método de autenticación (local o Cognito).
3. El sistema procesa las credenciales mediante el método seleccionado.
4. Si la autenticación es exitosa, el usuario logra entrar.
5. El usuario accede a la pantalla Home.

**Validaciones:**

- Verificar que la autenticación haya finalizado correctamente.
- Evitar el acceso a pantallas protegidas sin una sesión válida.
- Mostrar mensajes de error cuando falle la autenticación.

## 2.2 Gestión de incidentes

**Archivos relacionados:**

- ui/incidents/IncidentScreen.kt
- ui/incidents/IncidentViewModel.kt
- ui/incidents/IncidentUiState.kt

**Descripción:**

Este módulo permite registrar, consultar y gestionar incidentes tecnológicos que afectan a los estacionamientos.

**Funcionalidades previstas:**

- Consultar incidentes registrados.
- Registrar un nuevo incidente.
- Asociar incidentes a estacionamientos y servicios.
- Consultar el estado de atención.
- Adjuntar evidencia fotográfica o audiovisual.
- Registrar actividades de resolución.
- Validar el cierre de incidentes.

**Flujo esperado:**

1. El usuario ingresa al módulo de incidentes.
2. Consulta los incidentes existentes o inicia un nuevo registro.
3. Completa el formulario con la información correspondiente.
4. El sistema valida los datos ingresados.
5. Se registra el incidente mediante el repositorio correspondiente.

**Validaciones propuestas:**

- Verificar los campos obligatorios.
- Comprobar que exista un estacionamiento seleccionado.
- Evitar registros con información insuficiente.
- Informar errores de almacenamiento o comunicación.

## 2.3 Pantalla de Guías

**Archivos relacionados:**

- ui/guides/GuidesScreen.kt
- ui/guides/GuidesViewModel.kt
- ui/guides/GuidesUiState.kt

**Descripción:**

El módulo de Guías y Procedimientos tiene como objetivo facilitar el acceso a instrucciones de diagnóstico y primera atención ante problemas tecnológicos presentes en los estacionamientos.
Su propósito es orientar a los trabajadores durante la identificación y atención inicial de fallas, reduciendo la dependencia del personal especializado para consultas básicas.

**Funcionalidades previstas:**

-  Consultar guías y procedimientos técnicos.
-  Identificar procedimientos relacionados con servicios o equipos tecnológicos.
-  Acceder a instrucciones de diagnóstico inicial.
-  Consultar recomendaciones para la primera atención de incidentes.
-  Facilitar la identificación de situaciones que requieren asistencia técnica especializada.
-  Contactar al número de soporte técnico


**Flujo de funcionamiento:**

1.  El usuario ingresa a la pantalla de Guías.
2.  Consulta las guías o procedimientos disponibles.
3.  Selecciona la guía relacionada con el problema identificado.
4.  Visualiza las instrucciones y recomendaciones.
5.  Utiliza la información para orientar el diagnóstico inicial o solicitar asistencia especializada.
6.  (Opcional) Puede llamar al número de contacto de soporte técnico para asistencia detallada de persona a persona.


**Consideraciones funcionales:**

-  Presentar las instrucciones de manera clara y ordenada.
-  Permitir una navegación sencilla entre los procedimientos.
-  Diferenciar las acciones de diagnóstico inicial de aquellas que requieren personal autorizado.
-  Informar cuando no exista un procedimiento disponible para el problema consultado.
-  Agregar permisos al boton de llamada


## 2.4 Pantalla de Mantenciones

**Archivos relacionados:**

- ui/maintenance/MaintenanceScreen.kt
- ui/maintenance/MaintenanceViewModel.kt
- ui/maintenance/MaintenanceUiState.kt

**Descripción:**

El módulo de Mantenciones tiene como objetivo permitir a los trabajadores consultar, registrar y realizar seguimiento de las actividades de mantenimiento preventivo de los equipos tecnológicos presentes en los estacionamientos.
Su propósito es facilitar el control de las intervenciones realizadas, mantener un historial de los trabajos ejecutados y conservar evidencias que permitan verificar el cumplimiento de las tareas de mantenimiento.

**Funcionalidades previstas:**

-  Consultar las mantenciones registradas.
-  Registrar nuevas actividades de mantenimiento.
-  Asociar cada mantención a un equipo o servicio tecnológico.
-  Registrar fechas y descripciones de las intervenciones.
-  Adjuntar evidencia de las actividades realizadas.
-  Consultar el historial de mantenciones.
-  Generar reportes de las actividades ejecutadas.



**Flujo de funcionamiento:**

1.  El usuario ingresa a la pantalla de Mantenciones.
2.  Consulta las mantenciones existentes o selecciona la opción para registrar una nueva.
3.  Selecciona el equipo intervenido e ingresa los detalles de la actividad.
4.  El sistema valida los datos ingresados y registra la información.
5.  El usuario puede consultar posteriormente el historial de las intervenciones.



**Validaciones:**

-  Verificar que los campos obligatorios estén completos.
-  Comprobar que se haya seleccionado un equipo válido.
-  Validar que las fechas ingresadas sean correctas.
-  Evitar registros incompletos.
-  Informar errores durante el almacenamiento de información.


## 2.5 Pantalla Home

**Archivos relacionados:**

- ui/home/HomeScreen.kt
- ui/home/HomeViewModel.kt
- ui/home/HomeUiState.kt

**Descripción:**

La pantalla Home constituye la interfaz principal de SABA, desde la cual el usuario puede acceder a las distintas funcionalidades disponibles dentro de la aplicación.
Su propósito es proporcionar un punto de acceso centralizado a los módulos del sistema y facilitar la consulta de información operacional relevante para los trabajadores.

**Funcionalidades previstas:**

-  Presentar la interfaz principal después del inicio de sesión.
-  Facilitar la navegación hacia las funcionalidades de la aplicación.
-  Permitir el acceso a los módulos de Incidencias, Guías y Mantenciones, según las opciones habilitadas.
-  Proporcionar acceso a información general de los estacionamientos y sus servicios.
-  Facilitar la consulta del estado operacional cuando esa información se encuentre disponible.


**Flujo de funcionamiento:**

1.  El usuario inicia sesión correctamente.
2.  La aplicación presenta la pantalla Home.
3.  El usuario visualiza las opciones y la información disponible.
4.  Selecciona el módulo al que desea acceder.
5.  La aplicación navega a la pantalla correspondiente.


**Validaciones:**

-  Comprobar que el usuario tenga una sesión válida para acceder a la pantalla.
-  Mostrar correctamente las opciones de navegación disponibles.
-  Evitar la navegación hacia rutas inexistentes.
-  Gestionar los estados de carga y error cuando se consulte información operacional.
-  Mantener una presentación clara y organizada de los elementos de la interfaz.

**Flujos relacionados:** 
- [Flujo técnico de datos](DATA_FLOW.md)
- [Despliegue y flujos remotos observados](DEPLOYMENT.md)
