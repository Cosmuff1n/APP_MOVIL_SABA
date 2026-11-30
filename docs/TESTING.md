# SABA: Pruebas y verificación

- [SABA: Pruebas y verificación](#saba-pruebas-y-verificación)
- [1. Pruebas y verificación](#1-pruebas-y-verificación)
    - [Detallar herramientas, casos de prueba, resultados y cobertura real obtenida.](#detallar-herramientas-casos-de-prueba-resultados-y-cobertura-real-obtenida)
- [2. Herramientas\*\*](#2-herramientas)
- [3. Componentes que se probarán\*\*](#3-componentes-que-se-probarán)
- [4. Casos de prueba\*\*](#4-casos-de-prueba)
- [5. Resultados y cobertura\*\*](#5-resultados-y-cobertura)
- [6. Pruebas y criterios de aceptación](#6-pruebas-y-criterios-de-aceptación)


# 1. Pruebas y verificación

### Detallar herramientas, casos de prueba, resultados y cobertura real obtenida.

La aplicación deberá incorporar pruebas unitarias destinadas a comprobar el funcionamiento correcto de sus componentes lógicos.

# 2. Herramientas**

Se contempla utilizar JUnit como framework de pruebas, complementándolo con herramientas de simulación de dependencias como MockK cuando sea necesario.

# 3. Componentes que se probarán**

| **Componente**           | **Prueba propuesta**                                             |
| ------------------------ | ---------------------------------------------------------------- |
| `LoginViewModel`         | Comprobar el tratamiento de resultados de autenticación.         |
| `IncidentViewModel`      | Verificar validaciones y actualización de estado.                |
| `IncidentRepositoryImpl` | Verificar el comportamiento ante respuestas correctas y errores. |
| `ParkingRepositoryImpl`  | Verificar consultas de estacionamientos.                         |
| Mappers                  | Comprobar transformaciones entre modelos.                        |

# 4. Casos de prueba**

Cada prueba deberá documentarse con un identificador, el comportamiento esperado y el resultado obtenido.

| **ID** | **Caso**                                  | **Resultado esperado**                                       |
| ------ | ----------------------------------------- | ------------------------------------------------------------ |
| PU-01  | Autenticación fallida                     | Presentar un estado de error.                                |
| PU-02  | Registro de incidente con datos inválidos | Rechazar la operación.                                       |
| PU-03  | Consulta de incidentes exitosa            | Entregar los registros correspondientes.                     |
| PU-04  | Error de conexión con el servidor         | Gestionar el fallo sin cerrar inesperadamente la aplicación. |

# 5. Resultados y cobertura**

Una vez ejecutadas las pruebas, se incorporará un resumen con:

- Número total de pruebas ejecutadas.
- Cantidad de pruebas exitosas y fallidas.
- Porcentaje de cobertura obtenido.
- Problemas detectados.
- Correcciones realizadas.

El porcentaje deberá respaldarse mediante un reporte generado por la herramienta de cobertura utilizada.

# 6. Pruebas y criterios de aceptación

Para las pruebas del backend de SABA se propone utilizar **JUnit**, **Mockito** para dependencias simuladas, pruebas de controladores e integración y **JaCoCo** para reportes de cobertura, de acuerdo con los componentes reales.

| Nivel | Qué comprobar |
| --- | --- |
| `ServiceImpl` | Reglas y validaciones: éxito, recurso inexistente, revisión obsoleta, fallo de Client. |
| `Repository` / JPA | Persistencia, consultas y restricciones con una base de datos de prueba. |
| `Controller` | Rutas, validación de solicitudes, códigos HTTP y errores. |
| `Client` | Solicitudes a rutas internas, propagación de token, manejo de respuestas fallidas y tiempos de espera. |
| BFF | Ruteo a servicios, contratos expuestos a Retrofit y propagación de errores. |
| Integración extremo a extremo | Android → Retrofit → BFF → MS → BD y retorno a la interfaz; comportamiento con Room. |
| Seguridad | Rechazo de token inválido, caducado o sin permisos adecuados. |

**Un componente se marcará como terminado solamente cuando compile, se ejecute y supere las verificaciones indicadas**, no por la mera existencia de su archivo.

**Validación observada en AWS:** [DEPLOYMENT.md](DEPLOYMENT.md). No se han añadido cifras de cobertura ni resultados que no figuren en el informe fuente.
