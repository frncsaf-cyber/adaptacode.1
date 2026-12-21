# Arquitectura del Sistema — AdaptaCode

Documento de diseño para la evolución de **AdaptaCode** desde el prototipo cliente (`v0.9.0-beta`) hacia una plataforma web completa multi-curso con backend en **Spring Boot**, base de datos **MySQL** y **Tutor Híbrido (Reglas + LLM)**.

---

## 1. Decisiones de arquitectura

| Aspecto | Decisión adoptada | Justificación |
|---|---|---|
| **Lenguaje de ejercicios** | **JavaScript** (con diseño extensible por curso) | Ejecución inmediata y aislada en el navegador (`Web Worker`), cero latencia de compilación y bajo costo de infraestructura. |
| **Organización académica** | **Multi-curso y multi-grupo** | Un docente puede crear múltiples cursos/grupos con código de inscripción (`join_code`), habilitando escalabilidad real en distintas materias o semestres. |
| **Tutor inteligente** | **Híbrido (Reglas deterministas + LLM en backend)** | Las reglas resuelven al instante fallos claros y pistas estructuradas (costo \$0); el LLM entra desde el backend para dudas conversacionales manteniendo el bloqueo de soluciones completas. |
| **Seguridad y sesiones** | **Spring Security + JWT + BCrypt** | Autenticación stateless, separación estricta de roles (`STUDENT`, `TEACHER`, `ADMIN`) y registro docente protegido por código de invitación. |

---

## 2. Diagrama de arquitectura general

```mermaid
flowchart LR
    U["Navegador del Usuario (Estudiante / Docente)"]
    W["Web Worker (Sandbox JS · Timeout 2s)"]
    FE["Frontend Web (SPA)"]
    API["Backend API REST (Spring Boot 3)"]
    AD["Motor Adaptativo + Reglas Tutor"]
    DB[("MySQL 8 (Persistencia)")]
    LLM["Proveedor LLM (API Externa)"]

    U --> FE
    FE -->|"Ejecuta codigo localmente"| W
    W -->|"Resultados por caso + logs"| FE
    FE -->|"HTTPS / JSON + JWT"| API
    API --> AD
    AD --> DB
    API -->|"Prompt pedagogico + contexto"| LLM
    LLM -->|"Pista o explicacion guiada"| API
```

### Responsabilidades por capa

1. **Frontend (SPA)**
   - Renderiza vistas diferenciadas por rol (`STUDENT` / `TEACHER`).
   - Ejecuta el código del alumno en un `Web Worker` con límite de `2000 ms` para retroalimentación inmediata.
   - Guarda borradores periódicamente y envía los resultados de cada intento al backend.
   - Restringe la navegación a temas bloqueados según el estado real devuelto por la API.

2. **Backend (Spring Boot 3 · Java 21)**
   - **Auth & Seguridad:** emisión/validación de JWT, hash de contraseñas con `BCrypt`, códigos de invitación para rol `TEACHER` y flujo de recuperación de contraseña con tokens temporales.
   - **Motor Adaptativo:** evalúa el historial de intentos por curso/tema usando umbrales configurables en `courses.adaptive_config_json` (por defecto: repaso si precisión `< 50%` en últimos 5 intentos con mínimo 4; subir dificultad si precisión `>= 85%` con mínimo 3).
   - **Analítica Docente:** clasifica estudiantes en `ON_TRACK`, `ATTENTION`, `AT_RISK` o `INACTIVE`, calcula mapas de calor por tema y genera reportes exportables en CSV.
   - **Gateway del Tutor Híbrido:** mantiene la API key del LLM protegida en el servidor y aplica *rate limiting* por estudiante.

3. **Base de datos (MySQL 8)**
   - Almacena usuarios, cursos, inscripciones, catálogo de temas/ejercicios, progreso acumulado, historial de intentos y mensajes del tutor.

---

## 3. Flujo del Tutor Híbrido (Reglas + LLM)

```mermaid
flowchart TD
    Q["Estudiante ejecuta codigo o escribe duda"]
    R{"Capa 1: Falla determinista o peticion de pista?"}
    D["Motor de reglas (SyntaxError, NoFn, Timeout, falta return, Pista 1-3)"]
    G{"Pide solucion completa?"}
    NO["Respuesta fija: guia sin codigo completo"]
    L["Capa 2: Llamada a LLM en backend"]
    P["System Prompt estricto (solo preguntas guia y pistas conceptuales)"]
    S["Guardar mensaje en tutor_messages y responder"]

    Q --> R
    R -->|"Si"| D --> S
    R -->|"No (duda abierta)"| G
    G -->|"Si"| NO --> S
    G -->|"No"| L --> P --> S
```

### Reglas pedagógicas del System Prompt (Capa 2)
- El servidor envía al LLM: enunciado del ejercicio, código actual del estudiante, categoría de error y casos fallidos (sin enviar las soluciones modelo).
- Se instruye al modelo a **nunca escribir la función resuelta completa**, limitar su respuesta a 1–3 frases claras y terminar con una pregunta o micro-paso accionable.
- Si el estudiante solicita explícitamente la solución (`"dame el código"`, `"resuélvelo"`), se intercepta o redirige al sistema de pistas progresivas.

---

## 4. Modelo Entidad-Relación (ER)

```mermaid
erDiagram
    USERS ||--o{ TEACHER_INVITES : "genera / usa"
    USERS ||--o{ PASSWORD_RESET_TOKENS : "solicita"
    USERS ||--o{ COURSES : "imparte (teacher_id)"
    USERS ||--o{ ENROLLMENTS : "se inscribe (student_id)"
    COURSES ||--o{ ENROLLMENTS : "contiene"
    COURSES ||--o{ TOPICS : "organiza"
    TOPICS ||--o{ EXERCISES : "agrupa"
    USERS ||--o{ STUDENT_EXERCISE_PROGRESS : "mantiene"
    EXERCISES ||--o{ STUDENT_EXERCISE_PROGRESS : "registra"
    USERS ||--o{ ATTEMPTS : "realiza"
    COURSES ||--o{ ATTEMPTS : "pertenece"
    EXERCISES ||--o{ ATTEMPTS : "evalua"
    USERS ||--o{ TUTOR_MESSAGES : "conversa"
    EXERCISES ||--o{ TUTOR_MESSAGES : "contextualiza"

    USERS {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        enum role
        int xp
        int current_streak
        date last_activity_date
    }
    COURSES {
        bigint id PK
        varchar slug UK
        varchar title
        varchar language
        bigint teacher_id FK
        varchar join_code UK
        json adaptive_config_json
    }
    ENROLLMENTS {
        bigint id PK
        bigint course_id FK
        bigint student_id FK
        enum status
    }
    TOPICS {
        bigint id PK
        bigint course_id FK
        varchar slug
        varchar title
        varchar short_title
        int order_index
    }
    EXERCISES {
        bigint id PK
        bigint topic_id FK
        varchar slug
        varchar title
        tinyint difficulty
        varchar fn_name
        json cases_json
        json hints_json
        int order_index
    }
    STUDENT_EXERCISE_PROGRESS {
        bigint id PK
        bigint student_id FK
        bigint exercise_id FK
        mediumtext draft_code
        tinyint hints_used
        int attempts_count
        boolean is_solved
        int best_xp_awarded
    }
    ATTEMPTS {
        bigint id PK
        bigint student_id FK
        bigint course_id FK
        bigint exercise_id FK
        boolean passed
        varchar error_category
        int execution_ms
        int xp_awarded
        datetime created_at
    }
    TUTOR_MESSAGES {
        bigint id PK
        bigint student_id FK
        bigint exercise_id FK
        enum sender
        enum source
        text message
        tinyint hint_level
    }
```

---

## 5. Consideraciones de seguridad y evolución

1. **Integridad de XP y progreso:** aunque el código JS corre en el navegador del cliente para dar velocidad, el cálculo de XP, racha y desbloqueo de temas ocurre exclusivamente en el backend (con límites de reintentos y validación opcional futura en un entorno aislado Node/GraalJS si se requiere modo evaluación).
2. **Registro docente controlado:** el endpoint público de registro crea cuentas `STUDENT` por defecto; para crear una cuenta `TEACHER` se exige un `inviteCode` válido almacenado en `teacher_invites`.
3. **Zona horaria consistente:** las rachas y gráficas de actividad se calculan con la zona horaria del curso o del usuario (`America/Mexico_City` por defecto), evitando desfases nocturnos causados por UTC.
4. **Compatibilidad con el prototipo actual:** los campos `slug`, `fn_name`, `cases_json`, `hints_json` y `error_category` mantienen correspondencia directa con `TOPICS`, `EX` y `errKind` de `AdaptaCode_beta.html`, lo que facilita migrar el banco inicial de 18 ejercicios sin reescribir contenido.
