# SABA: Alcance y requerimientos
- [SABA: Alcance y requerimientos](#saba-alcance-y-requerimientos)
  - [Estado del alcance — versión 3.0.0](#estado-del-alcance--versión-300)
    - [Perfiles implementados](#perfiles-implementados)
  - [Requerimientos del levantamiento original (referencia histórica)](#requerimientos-del-levantamiento-original-referencia-histórica)
- [1. Contexto, problema y objetivos](#1-contexto-problema-y-objetivos)
  - [1.1 Problema de negocio](#11-problema-de-negocio)
  - [1.2 Objetivo general](#12-objetivo-general)
  - [1.3 Objetivos específicos](#13-objetivos-específicos)
  - [1.4 Contexto tecnológico y límites](#14-contexto-tecnológico-y-límites)
- [2. MVP: alcance y flujo principal](#2-mvp-alcance-y-flujo-principal)
- [3. Módulos funcionales identificados](#3-módulos-funcionales-identificados)
- [4. Actores y perfiles preliminares](#4-actores-y-perfiles-preliminares)
- [5. Requerimientos funcionales](#5-requerimientos-funcionales)
  - [5.1 Estado operacional](#51-estado-operacional)
  - [5.2 Gestión de incidentes](#52-gestión-de-incidentes)
  - [5.3 Manuales y procedimientos](#53-manuales-y-procedimientos)
  - [5.4 Directorio y soporte](#54-directorio-y-soporte)
  - [5.5 Alertas](#55-alertas)
  - [5.6 Reportes e indicadores](#56-reportes-e-indicadores)
  - [5.7 Mantenimiento preventivo](#57-mantenimiento-preventivo)
- [6. Requerimientos no funcionales propuestos](#6-requerimientos-no-funcionales-propuestos)
  - [6.1 Seguridad y acceso](#61-seguridad-y-acceso)
  - [6.2 Usabilidad y accesibilidad](#62-usabilidad-y-accesibilidad)
  - [6.3 Rendimiento](#63-rendimiento)
  - [6.4 Disponibilidad y confiabilidad](#64-disponibilidad-y-confiabilidad)
  - [6.5 Compatibilidad e interoperabilidad](#65-compatibilidad-e-interoperabilidad)
  - [6.6 Trazabilidad y auditoría](#66-trazabilidad-y-auditoría)
  - [6.7 Mantenibilidad y escalabilidad](#67-mantenibilidad-y-escalabilidad)

## Estado del alcance — versión 3.0.0

El producto se orienta a continuidad operacional, no al control físico de equipos ni al cobro. Se distinguen las capacidades implementadas de los requerimientos preliminares; estos últimos se conservan a continuación como referencia de levantamiento, no como evidencia de cumplimiento contractual.

| Módulo | Estado en 3.0.0 |
|---|---|
| Estado operacional | Consulta de parking, capacidad y equipos según rol; administración remota ADMIN |
| Incidencias | Registro, consulta, edición y resolución remota; evidencia multimedia compartida pendiente |
| Guías | Procedimientos iniciales y acceso al marcador; contenido y contacto requieren validación real |
| Directorio | Contacto de demostración; directorio completo por proveedor pendiente |
| Alertas | Notificaciones push operacionales no acreditadas |
| Indicadores | Información operativa básica; métricas históricas/ROI no acreditados |
| Mantenimiento preventivo | Programación remota, recurrencia, estados y archivo; reporte formal y evidencia remota pendientes |
| Acceso | Cognito en release, cuatro perfiles; acceso local de prueba solo debug |
| Selector de usuario | Cierre e inicio de sesión; no se acredita selector multicuenta persistente |

### Perfiles implementados

| Perfil | Responsabilidad |
|---|---|
| ADMIN | Estacionamientos, equipos, incidencias y mantenimientos; administración local |
| PARKING_LEADER | Consulta operativa, incidencias, programación y ejecución de mantenimiento |
| MAINTENANCE_TEAM | Consulta operativa, incidencias y ejecución de mantenimiento |
| CUSTOMER | Consulta de estacionamientos, sin acceso a módulos internos |

Sin grupo funcional único: `UNASSIGNED`, sin permisos remotos. La matriz completa está en [SECURITY.md](SECURITY.md). La release utiliza Room para datos locales y caché, PostgreSQL para datos remotos mediante BFF y tres microservicios. No se promete funcionamiento offline integral.

## Requerimientos del levantamiento original (referencia histórica)

Las secciones siguientes mantienen sus IDs RF/RNF y prioridades originales para trazabilidad. Expresiones como "deberá", "posterior" y perfiles preliminares describen ese levantamiento, no necesariamente el estado de la release. Para las reglas y flujos efectivos consultar [02_BUSINESS_RULES.md](02_BUSINESS_RULES.md) y [03_USE_CASES_AND_FLOWS.md](03_USE_CASES_AND_FLOWS.md).

# 1. Contexto, problema y objetivos

## 1.1 Problema de negocio

La información sobre el estado de múltiples aspectos genera mucha confusión para los encargados de la empresa. 
Los servicios críticos, incidentes, procedimientos, canales de soporte y actividades ejecutadas están repartidos entre diferentes canales y responsables.
Esto dificulta la coordinación, el seguimiento y la trazabilidad de estos.

## 1.2 Objetivo general

Desarrollar una aplicación móvil que centralice información operacional y apoye la detección, reporte, seguimiento y resolución de incidentes tecnológicos en estacionamientos.

## 1.3 Objetivos específicos

- Agregar un sistema de acceso de encargados seguro.
- Mejorar los tiempos de respuesta ante incidentes.
- Aumentar la visibilidad de servicios críticos y estacionamientos afectados.
- Facilitar el acceso a procedimientos de primera atención y contactos de soporte.
- Reducir la dependencia del conocimiento individual.
- Mejorar la trazabilidad y conservar evidencia de intervenciones.

## 1.4 Contexto tecnológico y límites

La empresa opera una variedad de equipos:
- Barreras
- Cajeros
- Dispositivos de entrada/salida
- Lectura de patentes
- TAG
- Cámaras
- Servidores de boleta electrónica
- Sistemas POS y enlaces.  

Estos sistemas constituyen el entorno supervisado; mencionarlos no implica que la nueva aplicación deba reimplementar el cobro, la emisión de boletas o el control directo de barreras.

# 2. MVP: alcance y flujo principal

Definición propuesta: permitir a un trabajador identificar una afectación, consultar las primeras acciones, reportarla con evidencia, encontrar el canal adecuado de soporte, documentar su seguimiento y verificar la resolución. La empresa indicó que la continuidad operacional debe ser el foco principal del MVP.

1\. Acceder (o registrar primero) a la cuenta de empleado conectada a internet.

2\. Consultar el estado operacional e identificar el servicio afectado.

3\. Consultar el procedimiento de diagnóstico inicial.

4\. Registrar y reportar el incidente con evidencia.

5\. Identificar el contacto y canal de escalamiento apropiados.

6\. Registrar las actividades de atención y su evidencia.

7\. Validar la resolución y actualizar el estado del incidente.

# 3. Módulos funcionales identificados

| N.º | Módulo                       | Función central                                       | Prioridad sugerida |
| --- | ---------------------------- | ----------------------------------------------------- | ------------------ |
| 1   | Estado operacional           | Consultar estado por parking y servicio crítico.      | MVP                |
| 2   | Gestión de incidentes        | Registrar, seguir, documentar y cerrar incidentes.    | MVP                |
| 3   | Manuales y procedimientos    | Consultar guías para diagnóstico y primera actuación. | MVP                |
| 4   | Directorio y guía de soporte | Encontrar responsables y rutas de escalamiento.       | MVP                |
| 5   | Alertas operacionales        | Recibir avisos ante afectaciones críticas.            | Posterior          |
| 6   | Reportes e indicadores       | Consultar disponibilidad y métricas operacionales.    | Posterior          |
| 7   | Mantenimiento preventivo     | Registrar intervenciones, cumplimiento y evidencias.  | Posterior          |
| 8   | Login y Registro             | Acceso a la cuenta ya sea local (Room) o Api (Cognito)| MVP                |
| 9   | Selector de Usuario          | Seleccionar usuarios ya logeados en esquina superior  | Posterior          |

La asignación a MVP o fase posterior es una propuesta de priorización; los nueve módulos aparecen en la presentación, pero su entrega simultánea no fue confirmada.

# 4. Actores y perfiles preliminares

| Actor                        | Responsabilidad esperada                                                                       |
| ---------------------------- | ---------------------------------------------------------------------------------------------- |
| Operador de parking          | Detecta y reporta incidentes; consulta procedimientos.                                         |
| Jefe o subjefe de parking    | Supervisa el parking y coordina contingencias.                                                 |
| Supervisor o coordinador     | Consulta estados de distintos estacionamientos.                                                |
| Especialista TI              | Atiende incidentes y documenta acciones.                                                       |
| Responsable de mantenimiento | Registra actividades preventivas y evidencias.                                                 |
| Gerencia                     | Consulta indicadores e información consolidada.                                                |
| Proveedor externo            | Participa por medio de los canales de soporte definidos; su acceso a la app queda por validar. |

No todos los actores requieren necesariamente una cuenta en el MVP; un proveedor externo podría figurar solo como contacto.

# 5. Requerimientos funcionales

Los RF describen las capacidades y operaciones esperadas. Son una sistematización preliminar de la presentación, no una aprobación contractual.

## 5.1 Estado operacional

| ID    | El sistema deberá permitir / realizar                         |
| ----- | ------------------------------------------------------------- |
| RF-01 | Consultar el estado operacional de cada estacionamiento.      |
| RF-02 | Mostrar el estado de sus servicios tecnológicos críticos.     |
| RF-03 | Identificar visualmente estacionamientos con afectaciones.    |
| RF-04 | Permitir a supervisores consultar múltiples estacionamientos. |

## 5.2 Gestión de incidentes

| ID    | El sistema deberá permitir / realizar                          |
| ----- | -------------------------------------------------------------- |
| RF-05 | Registrar incidentes tecnológicos detectados en terreno.       |
| RF-06 | Asociar cada incidente a estacionamiento y servicio afectados. |
| RF-07 | Adjuntar fotografías o videos como evidencia del incidente.    |
| RF-08 | Consultar el estado de atención de un incidente.               |
| RF-09 | Registrar actividades ejecutadas durante su resolución.        |
| RF-10 | Adjuntar evidencia de las acciones de resolución.              |
| RF-11 | Registrar el cierre y la validación de resolución.             |

## 5.3 Manuales y procedimientos

| ID    | El sistema deberá permitir / realizar                                 |
| ----- | --------------------------------------------------------------------- |
| RF-12 | Consultar manuales y procedimientos operacionales.                    |
| RF-13 | Buscar procedimientos por servicio o problema.                        |
| RF-14 | Presentar instrucciones para primeras acciones de diagnóstico.        |
| RF-15 | Facilitar la consulta autónoma de instrucciones de primera respuesta. |

## 5.4 Directorio y soporte

| ID    | El sistema deberá permitir / realizar                                |
| ----- | -------------------------------------------------------------------- |
| RF-16 | Consultar directorio de contactos de soporte técnico.                |
| RF-17 | Identificar canales de escalamiento por servicio.                    |
| RF-18 | Distinguir contactos internos, mesa de ayuda y proveedores externos. |
| RF-19 | Identificar al responsable de recibir cada tipo de afectación.       |

## 5.5 Alertas

| ID    | El sistema deberá permitir / realizar                     |
| ----- | --------------------------------------------------------- |
| RF-20 | Recibir alertas operacionales ante afectaciones críticas. |
| RF-21 | Mostrar parking y servicio asociado a cada alerta.        |

## 5.6 Reportes e indicadores

| ID    | El sistema deberá permitir / realizar                                    |
| ----- | ------------------------------------------------------------------------ |
| RF-22 | Consultar indicadores de disponibilidad de servicios.                    |
| RF-23 | Presentar información operacional consolidada para seguimiento y mejora. |

## 5.7 Mantenimiento preventivo

| ID    | El sistema deberá permitir / realizar                 |
| ----- | ----------------------------------------------------- |
| RF-24 | Registrar mantenimientos preventivos en terreno.      |
| RF-25 | Asociar actividades a los equipos intervenidos.       |
| RF-26 | Registrar fechas de ejecución.                        |
| RF-27 | Adjuntar evidencia de mantenimientos.                 |
| RF-28 | Generar reportes de cumplimiento del plan preventivo. |

Nota: los criterios exactos de semáforo de estado, las fuentes de actualización y la interoperabilidad con sistemas existentes permanecen abiertos.

# 6. Requerimientos no funcionales propuestos

Los RNF expresan cualidades y restricciones esperadas. La reunión no los especifica con métricas definitivas; se proponen para negociación y verificación posterior.

## 6.1 Seguridad y acceso

| ID     | Requisito de calidad propuesto                                             |
| ------ | -------------------------------------------------------------------------- |
| RNF-01 | Autenticar usuarios autorizados con Tokens JWT.                            |
| RNF-02 | Restringir funcionalidades según roles y permisos.                         |
| RNF-03 | Proteger la información durante transmisión y almacenamiento.              |
| RNF-04 | Cumplir políticas de seguridad corporativas y normativa chilena aplicable. |

## 6.2 Usabilidad y accesibilidad

| ID     | Requisito de calidad propuesto                                          |
| ------ | ----------------------------------------------------------------------- |
| RNF-05 | Disponer de una interfaz sencilla e intuitiva para personal en terreno. |
| RNF-06 | Presentar información operacional con claridad.                         |
| RNF-07 | Identificar estados visualmente sin depender solo del color.            |
| RNF-08 | Ordenar los procedimientos para facilitar el diagnóstico inicial.       |

## 6.3 Rendimiento

| ID     | Requisito de calidad propuesto                                                  |
| ------ | ------------------------------------------------------------------------------- |
| RNF-09 | Ofrecer tiempos de respuesta adecuados en contingencias.                        |
| RNF-10 | Permitir registrar incidentes y evidencia sin demoras que afecten la operación. |

## 6.4 Disponibilidad y confiabilidad

| ID     | Requisito de calidad propuesto                                       |
| ------ | -------------------------------------------------------------------- |
| RNF-11 | Mantener accesible la información necesaria para atender incidentes. |
| RNF-12 | Preservar los incidentes y evidencias registrados con persistencia.  |
| RNF-13 | Prevenir pérdida de datos al registrar o actualizar incidentes.      |

## 6.5 Compatibilidad e interoperabilidad

| ID     | Requisito de calidad propuesto                                                       |
| ------ | ------------------------------------------------------------------------------------ |
| RNF-14 | Ser compatible con dispositivos móviles acordados con la empresa.                    |
| RNF-15 | Facilitar futuras integraciones con fuentes operacionales disponibles y autorizadas. |

## 6.6 Trazabilidad y auditoría

| ID     | Requisito de calidad propuesto                                    |
| ------ | ----------------------------------------------------------------- |
| RNF-16 | Mantener la trazabilidad de incidentes y resolución.              |
| RNF-17 | Identificar responsable y fecha de actividades.                   |
| RNF-18 | Preservar asociación entre evidencia e incidente o mantenimiento. |

## 6.7 Mantenibilidad y escalabilidad

| ID     | Requisito de calidad propuesto                                                  |
| ------ | ------------------------------------------------------------------------------- |
| RNF-19 | Mantener organización modular para agregar funcionalidades.                     |
| RNF-20 | Permitir actualizar procedimientos y contactos sin cambiar el código de la app. |
| RNF-21 | Incorporar nuevos parkings y servicios sin rediseño estructural.                |

Ejemplo de métrica por acordar: tiempo máximo de consulta del estado de un parking (p. ej., tres segundos en condiciones normales). No se afirma que esa cifra fuese exigida por el cliente. La disponibilidad de esta aplicación es distinta de la disponibilidad de los servicios que consulta.

**Documentos relacionados:**
- [Historias y flujos](03_USE_CASES_AND_FLOWS.md) 
- [Reglas de negocio](02_BUSINESS_RULES.md)
