# 2.4 Seguimiento con Scrum

Una vez analizado el proyecto AdaptaCode con base en los recursos de arquitectura de software y a partir de la cadena de valor (módulos funcionales del sistema), se generaron las historias de usuario para dar seguimiento al desarrollo mediante la metodología ágil Scrum. Esto permitió organizar el trabajo en incrementos funcionales (Sprints), priorizar los requisitos del sistema y validar avances de forma iterativa, desde la autenticación hasta el panel docente y el motor adaptativo.

Para el desarrollo de AdaptaCode se definieron cuatro Sprints, alineados a los módulos principales del sistema: (1) autenticación y gestión de usuarios, (2) cursos y ruta adaptativa, (3) ejercicios/evaluación y tutor inteligente, y (4) progreso del alumno y panel docente.

## 2.4.1 Historias de Usuario de los Sprints (Módulos)

Las historias de usuario se derivaron de los requerimientos funcionales del sistema y se agruparon por módulo conforme a la cadena de valor de AdaptaCode. Se redactan con el formato: *Como [rol] quiero [funcionalidad] para [beneficio]*.

| ID | Sprint | Historia de usuario |
|---|---|---|
| HU1 | SP1. Autenticación y usuarios | Como alumno quiero registrarme e iniciar sesión con mi correo y contraseña para acceder a mi cuenta y continuar mi aprendizaje. |
| HU2 | SP1. Autenticación y usuarios | Como docente quiero registrarme con un código de invitación para crear y administrar cursos dentro de la plataforma. |
| HU3 | SP1. Autenticación y usuarios | Como usuario autenticado quiero que el sistema proteja mis rutas con sesión/JWT para que solo yo acceda a mi información según mi rol. |
| HU4 | SP2. Cursos y ruta adaptativa | Como alumno quiero unirme a un curso mediante un código para acceder al temario y a los ejercicios correspondientes. |
| HU5 | SP2. Cursos y ruta adaptativa | Como alumno quiero visualizar una ruta de aprendizaje por temas y ejercicios para conocer mi avance y qué puedo resolver. |
| HU6 | SP2. Cursos y ruta adaptativa | Como alumno quiero que el sistema desbloquee ejercicios y recomiende el siguiente paso (avanzar, repasar o subir dificultad) para aprender a mi ritmo. |
| HU7 | SP3. Ejercicios y tutor | Como alumno quiero resolver ejercicios de JavaScript en un editor dentro de la plataforma para practicar sin instalar herramientas externas. |
| HU8 | SP3. Ejercicios y tutor | Como alumno quiero ejecutar y validar mi código en el navegador (con límite de tiempo) para recibir retroalimentación inmediata sobre mi solución. |
| HU9 | SP3. Ejercicios y tutor | Como alumno quiero recibir pistas por niveles y mensajes del tutor cuando me equivoco para entender mi error sin que me den la solución completa. |
| HU10 | SP4. Progreso y panel docente | Como alumno quiero ver mi progreso (XP, nivel, racha, precisión y dominio por tema) para identificar mis fortalezas y áreas de mejora. |
| HU11 | SP4. Progreso y panel docente | Como docente quiero crear cursos y obtener un código de inscripción para compartirlo con mis alumnos. |
| HU12 | SP4. Progreso y panel docente | Como docente quiero ver un panel con métricas, alertas y mapa de calor por alumno/tema para detectar quién necesita apoyo y exportar el reporte a CSV. |

## 2.4.2 Tareas de Historias de Usuario

Las tareas descomponen cada historia de usuario en actividades técnicas concretas (diseño, implementación, integración y validación). Esta descomposición permitió asignar responsabilidades claras, estimar el trabajo y dar seguimiento al avance de cada Sprint en el tablero.

| ID tarea | Historia | Descripción de la tarea |
|---|---|---|
| T1 | HU1, SP1 | Diseñar la interfaz de registro e inicio de sesión (formularios, validaciones y mensajes de error). |
| T2 | HU1, SP1 | Implementar endpoints de registro/login de alumno (`/api/v1/auth`) y persistencia de usuarios en MySQL. |
| T3 | HU1, SP1 | Implementar generación y validación de JWT en el backend (filtro de seguridad y configuración Spring Security). |
| T4 | HU2, SP1 | Implementar registro de docente con validación de código de invitación. |
| T5 | HU3, SP1 | Proteger rutas por rol (ALUMNO/DOCENTE) y manejar sesión/expiración de token en el frontend. |
| T6 | HU4, SP2 | Implementar inscripción a curso por código y creación de matrícula (`enrollments`). |
| T7 | HU5, SP2 | Modelar temario (tópicos y ejercicios) y endpoint de ruta del alumno con estado de desbloqueo. |
| T8 | HU5, SP2 | Construir la vista de ruta de aprendizaje en el frontend (módulos, ejercicios, estado y navegación). |
| T9 | HU6, SP2 | Implementar motor adaptativo (reglas de avance/repaso/subir dificultad) con configuración por curso. |
| T10 | HU6, SP2 | Integrar recomendación de siguiente ejercicio y actualización de progreso tras cada intento. |
| T11 | HU7, SP3 | Desarrollar la vista de ejercicio con editor de código, enunciado y plantilla inicial. |
| T12 | HU8, SP3 | Implementar ejecución de código JavaScript en Web Worker con límite de 2 segundos y captura de salida/errores. |
| T13 | HU8, SP3 | Implementar evaluación de intentos en backend (registro de `attempts`, resultado aprobado/no aprobado y retroalimentación). |
| T14 | HU9, SP3 | Implementar tutor por reglas (diagnóstico de errores comunes y pistas en 3 niveles) sin revelar la solución completa. |
| T15 | HU9, SP3 | Implementar chat de tutor y persistencia de mensajes (con soporte opcional de LLM por configuración). |
| T16 | HU10, SP4 | Calcular y exponer métricas de progreso (XP, nivel, racha, precisión móvil, dominio por tema y actividad semanal). |
| T17 | HU10, SP4 | Construir vista de progreso del alumno con indicadores y resumen por tema. |
| T18 | HU11, SP4 | Implementar creación de cursos por docente, clonación de temario base y generación de código de curso. |
| T19 | HU12, SP4 | Implementar panel docente con KPIs, búsqueda, filtros, alertas y mapa de calor por tema/alumno. |
| T20 | HU12, SP4 | Implementar exportación de reporte del curso a CSV y pruebas unitarias del motor adaptativo/tutor. |

## 2.4.3 Seguimiento de las tareas en Jira o en Trello

Para el seguimiento visual del trabajo se utilizó un tablero Kanban (Trello), herramienta que permite organizar tareas en tarjetas dentro de columnas que representan su estado. Este tipo de tablero facilita la gestión ágil porque muestra de forma clara qué trabajo está pendiente, en proceso, en validación o concluido, además de permitir asignar responsables, prioridades y evidencias.

El tablero del proyecto AdaptaCode se organizó con las columnas del flujo Scrum/Kanban:

- **Hacer (To Do):** tareas planificadas del Sprint que aún no inician.
- **Haciendo (In Progress):** tareas en desarrollo activo.
- **Probando (Testing):** tareas implementadas que se están validando (pruebas funcionales/unitarias).
- **Terminado (Done):** tareas completadas y verificadas.

Cada tarjeta se nombró con su identificador (por ejemplo, `T12, HU8, SP3: Ejecución en Web Worker`) e incluyó descripción, checklist técnico y etiqueta del Sprint/módulo. *(Insertar aquí captura del tablero Trello/Jira con las columnas Hacer, Haciendo, Probando y Terminado.)*

## 2.4.4 Desarrollo de las Tareas

El desarrollo se realizó de manera incremental por Sprint. En cada iteración se tomaron las tareas prioritarias del tablero, se implementaron en el backend (Spring Boot/MySQL) y/o frontend (SPA en JavaScript), y se validaron antes de marcarlas como terminadas. A continuación se describen las tareas más relevantes y su evidencia.

- **SP1 (Autenticación):** se implementó el registro e inicio de sesión por rol, junto con la emisión/validación de JWT y la protección de rutas. Esto permitió separar la experiencia de alumno y docente.
- **SP2 (Ruta adaptativa):** se construyó el temario, la inscripción por código de curso y la ruta con desbloqueo progresivo; el motor adaptativo determina si el alumno avanza, repasa o sube de dificultad según su desempeño reciente.
- **SP3 (Ejercicios y tutor):** se integró el editor con ejecución real de JavaScript en un Web Worker (límite de 2 s) y el registro de intentos. El tutor por reglas diagnostica errores comunes y ofrece pistas en niveles sin entregar la solución completa.
- **SP4 (Progreso y docente):** se implementó el módulo de progreso (XP, nivel, racha, dominio por tema) y el panel docente con KPIs, alertas, mapa de calor y exportación CSV.

**Evidencias del desarrollo/funcionamiento:**

![Inicio de sesión](../capturas_adaptacode/v1/login.png)
*Figura 1. Pantalla de autenticación (SP1).*

![Ruta y ejercicio del alumno](../capturas_adaptacode/v1/alumno-ejercicio.png)
*Figura 2. Vista de ejercicio con editor y validación (SP2/SP3).*

![Progreso del alumno](../capturas_adaptacode/v1/alumno-progreso.png)
*Figura 3. Módulo de progreso del alumno (SP4).*

![Panel docente](../capturas_adaptacode/v1/docente-panel.png)
*Figura 4. Panel docente con seguimiento por grupo (SP4).*

## 2.4.5 Completar los Sprints

Cada Sprint se dio por concluido cuando sus historias de usuario cumplieron los criterios de aceptación y las tareas asociadas pasaron de "Probando" a "Terminado" en el tablero. La culminación se validó con pruebas funcionales del flujo completo y, en el backend, con pruebas unitarias de los componentes de lógica principal.

| Sprint | Resultado | Evidencia de culminación |
|---|---|---|
| SP1. Autenticación y usuarios | Registro/login funcional para alumno y docente; sesión con JWT y control de acceso por rol. | Inicio de sesión operativo y redirección por rol (Fig. 1). |
| SP2. Cursos y ruta adaptativa | Inscripción por código (`PROG1-JS`), temario de 6 temas/18 ejercicios y desbloqueo/recomendación adaptativa. | Ruta visible con ejercicios desbloqueados según avance. |
| SP3. Ejercicios y tutor | Editor con ejecución en navegador, evaluación de intentos y tutor con pistas por niveles/chat. | Ejecución y retroalimentación en la vista de ejercicio (Fig. 2). |
| SP4. Progreso y panel docente | Métricas de progreso del alumno y panel docente con alertas, mapa de calor y exportación CSV. | Vistas de progreso y panel docente operativas (Fig. 3 y Fig. 4); pruebas `mvn test` exitosas para motor adaptativo y tutor. |

La integración final se verificó con el levantamiento del sistema completo mediante Docker (`docker compose up --build`), confirmando la operación conjunta de frontend, API y base de datos.

## 2.4.6 Conclusión del capítulo

En este capítulo se definió el seguimiento del desarrollo de AdaptaCode mediante la metodología Scrum, lo que permitió transformar los requerimientos del sistema en historias de usuario y tareas técnicas organizadas por Sprints. La descomposición por módulos (autenticación, ruta adaptativa, ejercicios/tutor y progreso/panel docente) facilitó una implementación incremental, con validación continua de cada incremento funcional.

Como resultado, se obtuvo una plataforma web funcional que integra un motor de evaluación adaptativa, un tutor de apoyo y un panel de seguimiento docente, cumpliendo los objetivos planteados para el proyecto. En el siguiente capítulo, “Casos de Prueba y Resultados Obtenidos”, se presentan las pruebas realizadas y los resultados que evidencian el correcto funcionamiento del sistema.
