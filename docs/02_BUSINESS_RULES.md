# SABA: Reglas de negocio y validaciones

- [SABA: Reglas de negocio y validaciones](#saba-reglas-de-negocio-y-validaciones)
- [1. Reglas funcionales](#1-reglas-funcionales)
- [2. Validación entre microservicios — propuesta original](#2-validación-entre-microservicios--propuesta-original)
  - [2.1 Caso de uso de comunicación entre microservicios](#21-caso-de-uso-de-comunicación-entre-microservicios)


> Consolidación editorial de las reglas y validaciones del informe. Los identificadores RN de esta página sirven para organizar la documentación; no representan reglas nuevas aprobadas. Las restricciones propuestas y las decisiones abiertas se distinguen de las verificaciones realizadas.

# 1. Reglas funcionales

| ID | Regla o validación | Origen / condición |
| --- | --- | --- |
| RN-01 | Acceder a pantallas protegidas solo con una sesión válida; informar fallos de autenticación. | HU-13 |
| RN-02 | Distinguir estados disponible, degradado y fuera de servicio; identificar estacionamientos afectados. | HU-01, HU-02, RF-01 a RF-04 |
| RN-03 | Asociar incidentes a un estacionamiento y servicio afectados; validar campos obligatorios y evitar registros insuficientes. | HU-03, RF-05 a RF-07. |
| RN-04 | Registrar actividades, evidencia y cambios de estado; conservar trazabilidad, responsable y fecha. | HU-04, HU-08, HU-09, RF-08 a RF-11, RNF-16 a RNF-18. |
| RN-05 | Validar la resolución de un incidente y registrar evidencia; decidir estados y permisos de cierre. | HU-09, RF-11. |
| RN-06 | Facilitar procedimientos por servicio o problema, diferenciando diagnóstico inicial de acciones que requieren personal autorizado. | HU-05, RF-12 a RF-15. |
| RN-07 | Identificar canal de escalamiento y distinguir soporte interno y proveedores externos. | HU-06, RF-16 a RF-19. |
| RN-08 | Validar equipo, fecha y campos obligatorios de una mantención; conservar historial y evidencia. | HU-07, HU-12, RF-24 a RF-28. |
| RN-09 | Mostrar errores de almacenamiento o comunicación y no devolver un éxito ficticio. |
| RN-10 | Autorizar por roles, permisos y recurso; rechazar tokens inválidos o sin permisos. | RNF-01 a RNF-04. |
| RN-11 | Comprobar la revisión en modificaciones y eliminaciones remotas para evitar pérdida de cambios. |
| RN-12 | Mantener las identidades locales y remotas diferenciadas; actualizar la caché según la política de sincronización. |
| RN-13 | Decidir la política de eliminación de incidentes según requisitos de auditoría, sin asumir borrado físico. |
| RN-14 | Definir mecanismo remoto de almacenamiento para evidencias; una URI local no basta para compartir archivos. |

# 2. Validación entre microservicios — propuesta original

## 2.1 Caso de uso de comunicación entre microservicios

Al registrar una incidencia referida al estacionamiento `15`, el servicio de Incidencias puede necesitar confirmar que ese estacionamiento existe.

1. `IncidentController` recibe la solicitud de registro.
2. `IncidentServiceImpl` valida los campos y solicita la comprobación a `ParkingClient`.
3. `ParkingClientImpl` consulta al MS Estacionamientos con `RestClient`.
4. Si el estacionamiento es válido, Incidencias guarda el registro en **su propia base de datos**.
5. Si no existe o la consulta falla, devuelve un error controlado; no se guarda silenciosamente una incidencia inconsistente.

Esta consulta es **una regla de negocio propuesta**, pendiente de confirmación. No se implementará una consulta entre servicios en cada operación si no aporta una validación o información necesaria. También deberán evitarse dependencias circulares entre servicios.

**Importante:** al estar los datos en bases separadas, no habrá una clave foránea SQL entre ambas bases. La referencia `parkingId` se verificará mediante la lógica del servicio, y habrá que definir el tratamiento de estacionamientos eliminados o desactivados.

**Referencias:** 
- [Requerimientos](01_SCOPE_AND_REQUIREMENTS.md) 
- [Casos de uso](03_USE_CASES_AND_FLOWS.md) 
- [API](API_ENDPOINTS.md) 
- [Seguridad](SECURITY.md).
