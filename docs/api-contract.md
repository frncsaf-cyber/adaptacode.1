# Contrato de API REST — AdaptaCode (`/api/v1`)

Especificación de endpoints para el backend en **Spring Boot**.

## Convenciones generales

- **Base URL:** `/api/v1`
- **Formato:** `application/json; charset=utf-8`
- **Autenticación:** Header `Authorization: Bearer <accessToken>` en todas las rutas protegidas.
- **Formato estándar de error:**

```json
{
  "timestamp": "2026-12-12T07:05:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "El código de invitación docente expiró o no es válido.",
  "path": "/api/v1/auth/register"
}
```

---

## 1. Autenticación y usuario (`/auth`)

### `POST /auth/register`
Registra una cuenta nueva. Para crear rol `TEACHER`, es obligatorio enviar `inviteCode`.

**Request:**
```json
{
  "fullName": "Ana Torres",
  "email": "ana@institucion.edu.mx",
  "password": "MiPasswordSeguro123",
  "role": "STUDENT",
  "inviteCode": null,
  "timezone": "America/Mexico_City"
}
```

**Response (`201 Created`):**
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInSeconds": 86400,
  "user": {
    "id": 14,
    "fullName": "Ana Torres",
    "email": "ana@institucion.edu.mx",
    "role": "STUDENT",
    "xp": 0,
    "level": 1,
    "levelName": "Inicial",
    "currentStreak": 0
  }
}
```

### `POST /auth/login`
Inicia sesión con correo y contraseña. Devuelve `401 Unauthorized` si las credenciales fallan.

**Request:**
```json
{
  "email": "ana@institucion.edu.mx",
  "password": "MiPasswordSeguro123"
}
```
**Response (`200 OK`):** misma estructura que `/auth/register`.

### `POST /auth/forgot-password`
Solicita enlace/código de recuperación de contraseña. Responde siempre `202 Accepted` para no enumerar correos existentes.

### `POST /auth/reset-password`
Restablece la contraseña usando `token` y `newPassword`. Responde `200 OK` o `400 Bad Request` si el token expiró.

### `GET /auth/me`
Devuelve el perfil actualizado del usuario autenticado (`200 OK`).

---

## 2. Cursos, grupos y ruta adaptativa (`/courses`)

### `POST /courses` *(Solo `TEACHER`)*
Crea un nuevo curso/grupo y genera su `joinCode` único.

**Request:**
```json
{
  "title": "Programación I — Grupo A",
  "description": "Fundamentos de lógica y programación en JavaScript.",
  "language": "JAVASCRIPT",
  "adaptiveConfig": {
    "reviewWindow": 5,
    "reviewMinAttempts": 4,
    "reviewThreshold": 0.50,
    "levelUpWindow": 5,
    "levelUpMinAttempts": 3,
    "levelUpThreshold": 0.85
  }
}
```
**Response (`201 Created`):** objeto del curso con `id`, `slug`, `joinCode`, `adaptiveConfig`.

### `GET /courses` *(Autenticado)*
- Si es `STUDENT`: lista los cursos donde está inscrito.
- Si es `TEACHER`: lista los cursos que imparte.

### `POST /courses/join` *(Solo `STUDENT`)*
Inscribe al estudiante en un curso mediante su `joinCode`.

**Request:**
```json
{ "joinCode": "PROG1-A9K2" }
```
**Response (`200 OK`):** datos básicos del curso al que se unió.

### `GET /courses/{courseId}/roadmap` *(Estudiante inscrito)*
Devuelve los temas del curso, ejercicios con su estado (`solved`, `difficulty`, `unlocked`) y la **recomendación adaptativa actual**.

**Response (`200 OK`):**
```json
{
  "courseId": 1,
  "courseTitle": "Programación I — Grupo A",
  "recommendation": {
    "kind": "REVIEW",
    "topicSlug": "while",
    "reviewTopicSlug": "if",
    "exerciseId": 6,
    "exerciseTitle": "El mayor de tres",
    "reason": "Tu precisión reciente en Ciclos while es 25% (últimos 4 intentos). Antes de seguir, repasa Condicionales."
  },
  "topics": [
    {
      "id": 1,
      "slug": "var",
      "title": "Variables y operadores",
      "shortTitle": "Variables",
      "unlocked": true,
      "done": true,
      "mastery": 0.90,
      "solvedCount": 3,
      "totalCount": 3,
      "exercises": [
        { "id": 1, "slug": "v1", "title": "Área de un rectángulo", "difficulty": 1, "solved": true }
      ]
    }
  ]
}
```

---

## 3. Ejercicios, borradores e intentos (`/exercises`)

### `GET /exercises/{exerciseId}` *(Estudiante inscrito en el curso)*
Devuelve enunciado, plantilla inicial, borrador guardado del estudiante, pistas usadas y casos públicos. Valida que el tema esté desbloqueado (`403 Forbidden` si el tema sigue bloqueado).

### `PUT /exercises/{exerciseId}/draft` *(Estudiante)*
Guarda el código actual en `student_exercise_progress.draft_code`.

**Request:**
```json
{ "code": "function area(base, altura) {\n  return base * altura;\n}\n" }
```
**Response (`204 No Content`)**

### `POST /exercises/{exerciseId}/attempts` *(Estudiante)*
Registra el resultado de una ejecución del `Web Worker`, actualiza XP, racha, dominio por tema y genera el diagnóstico automático de Capa 1 + la nueva recomendación adaptativa.

**Request:**
```json
{
  "submittedCode": "function esPar(n) {\n  n % 2 === 0;\n}",
  "executionMs": 14,
  "timedOut": false,
  "fatalError": null,
  "logs": [],
  "results": [
    { "args": [4], "expected": true, "actual": null, "passed": false, "actualUndefined": true },
    { "args": [7], "expected": false, "actual": null, "passed": false, "actualUndefined": true }
  ]
}
```

**Response (`201 Created`):**
```json
{
  "attemptId": 482,
  "passed": false,
  "passedCases": 0,
  "totalCases": 3,
  "errorCategory": "falta return",
  "firstSolve": false,
  "xpAwarded": 2,
  "totalXp": 172,
  "level": 2,
  "levelName": "Básico",
  "currentStreak": 3,
  "tutorDiagnosis": "<code>esPar(4)</code> regresó <code>undefined</code>. ¿Falta un <b>return</b>?",
  "nextRecommendation": {
    "kind": "NEXT",
    "exerciseId": 4,
    "exerciseTitle": "¿Es par?"
  }
}
```

---

## 4. Tutor Híbrido (`/exercises/{exerciseId}/tutor`)

### `GET /exercises/{exerciseId}/tutor/messages` *(Estudiante)*
Devuelve el historial de chat del estudiante en ese ejercicio (`200 OK`).

### `POST /exercises/{exerciseId}/tutor/hint` *(Estudiante)*
Entrega la siguiente pista progresiva (`1`, `2` o `3`) de `exercises.hints_json` e incrementa `hints_used`. Si ya usó las 3, responde sin incrementar.

**Response (`200 OK`):**
```json
{
  "hintLevel": 1,
  "maxHints": 3,
  "source": "HINT",
  "message": "Pista 1 de 3. ¿Qué operación te dice lo que sobra al dividir entre 2?"
}
```

### `POST /exercises/{exerciseId}/tutor/chat` *(Estudiante)*
Envía una duda al Tutor Híbrido:
1. Evalúa reglas deterministas (petición de pista, petición de solución completa, pregunta sobre el último error).
2. Si es una duda conceptual abierta, consulta al proveedor LLM configurado en el servidor con el *system prompt* pedagógico (límite de peticiones por minuto por usuario).

**Request:**
```json
{
  "message": "¿Por qué no funciona si ya hice la división?",
  "currentCode": "function esPar(n) {\n  n % 2 === 0;\n}"
}
```

**Response (`200 OK`):**
```json
{
  "sender": "TUTOR",
  "source": "LLM",
  "message": "La comparación n % 2 === 0 sí calcula si es par, pero el resultado se queda dentro de la función. ¿Qué palabra clave necesitas agregar al inicio de esa línea para devolverlo?",
  "hintsUsed": 1
}
```

---

## 5. Progreso del estudiante (`/students/me`)

### `GET /students/me/progress?courseId={courseId}` *(Estudiante)*
Devuelve los datos para la vista **Mi progreso**:
- `rollingAccuracy`: arreglo de últimos 20 puntos (media móvil de 5 intentos).
- `topicMastery`: dominio por tema (`0.0` a `1.0` o `null`).
- `topErrors`: conteo agrupado de `error_category`.
- `last7DaysActivity`: conteo por día en la zona horaria del estudiante.

---

## 6. Panel docente y exportación (`/teacher/courses/{courseId}`)

### `GET /teacher/courses/{courseId}/dashboard` *(Solo `TEACHER` dueño del curso)*
Devuelve métricas globales del grupo, listado de estudiantes ordenado por prioridad de riesgo (`AT_RISK`, `ATTENTION`, `INACTIVE`, `ON_TRACK`), alertas activas y matriz para el mapa de calor.

**Response (`200 OK`):**
```json
{
  "courseId": 1,
  "courseTitle": "Programación I — Grupo A",
  "joinCode": "PROG1-A9K2",
  "summary": {
    "totalStudents": 28,
    "activeStudents": 26,
    "groupAccuracy": 0.72,
    "totalSolvedExercises": 214,
    "atRiskCount": 4,
    "hardestTopic": { "slug": "while", "shortTitle": "Ciclos while", "averageMastery": 0.65 }
  },
  "students": [
    {
      "studentId": 9,
      "fullName": "Luis Hernández",
      "currentTopic": "Condicionales",
      "solvedCount": 4,
      "totalExercises": 18,
      "accuracy": 0.45,
      "daysIdle": 6,
      "status": "AT_RISK",
      "alertReason": "6 días sin actividad y 45% de precisión",
      "topicMastery": { "var": 0.75, "if": 0.29, "while": null, "for": null, "arr": null, "fn": null }
    }
  ]
}
```

### `GET /teacher/courses/{courseId}/export?format=csv` *(Solo `TEACHER` dueño del curso)*
Descarga reporte CSV (`text/csv; charset=utf-8`) con columnas: `estudiante,correo,tema_actual,resueltos,total_ejercicios,precision,dias_inactivo,estado,xp`.
