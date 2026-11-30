# SABA: Sistema de diseño e interfaz

- [SABA: Sistema de diseño e interfaz](#saba-sistema-de-diseño-e-interfaz)
- [1. Organización visual](#1-organización-visual)
- [2. Pantallas y componentes funcionales](#2-pantallas-y-componentes-funcionales)
- [3. Usabilidad y accesibilidad (RNF propuestos)](#3-usabilidad-y-accesibilidad-rnf-propuestos)
- [4. Especificación visual pendiente](#4-especificación-visual-pendiente)

> El informe fuente describe la organización de Compose, pantallas y requisitos de usabilidad, pero no contiene una especificación visual formal. Esta página reúne los elementos documentados; no inventa colores, tipografías, dimensiones, tokens ni variantes de componentes.

# 1. Organización visual

| Elemento | Responsabilidad según el informe |
| --- | --- |
| Jetpack Compose | Construcción de las interfaces gráficas de Android. |
| `ui/components/AuthCard.kt` | Componente compartido identificado en la estructura de paquetes. |
| `ui/components/DataWidgets.kt` | Componentes compartidos identificados en la estructura de paquetes. |
| `ui/theme/` | Carpeta de tema identificada en la estructura; parámetros visuales no especificados. |
| `Screen`, `ViewModel`, `UiState` | Organización por funcionalidad; presentación, lógica de UI y estado inmutable. |
| `AppNavigation.kt` | Navegación de la aplicación según la estructura sugerida. |

# 2. Pantallas y componentes funcionales

| Pantalla | Elementos / comportamiento descrito |
| --- | --- |
| Login | Acceso local o Cognito, mensajes de error, navegación a Home. |
| Home | Estado operacional, acceso a módulos, estados de carga y error. |
| Incidentes | Consulta, formulario de registro, selección de estacionamiento y servicio, evidencia. |
| Guías | Lista de procedimientos, instrucciones, contacto de soporte y permisos de llamada. |
| Mantenciones | Consulta, formulario, fechas, selección de equipo e historial. |

El detalle completo de formularios, validaciones y navegación está en [03_USE_CASES_AND_FLOWS.md](03_USE_CASES_AND_FLOWS.md).

# 3. Usabilidad y accesibilidad (RNF propuestos)

- RNF-05: interfaz sencilla e intuitiva para personal en terreno.
- RNF-06: presentar información operacional con claridad.
- RNF-07: identificar estados visualmente sin depender solo del color.
- RNF-08: ordenar procedimientos para facilitar el diagnóstico inicial.

# 4. Especificación visual pendiente

El informe no fija paleta, tipografía, espaciados, iconografía, formas ni catálogo detallado de componentes. Para completar un sistema de diseño formal se deberán documentar los valores y componentes reales de `ui/theme/` y `ui/components/` a partir del código. No se presupone el uso de React en Android.

**Referencias:** 

- [Arquitectura](ARCHITECTURE.md)
- [Requerimientos](01_SCOPE_AND_REQUIREMENTS.md).
