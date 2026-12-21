# AdaptaCode

Plataforma web para aprender programación en **JavaScript** con ruta adaptativa, tutor por reglas (con LLM opcional) y panel docente. Proyecto de tesis.

**Versión 1.0.0-rc1** · Roles: **alumno** y **docente**

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-ready-2496ED?logo=docker&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-blue.svg)

| Alumno | Docente |
|---|---|
| ![Ejercicio](capturas_adaptacode/v1/alumno-ejercicio.png) | ![Panel docente](capturas_adaptacode/v1/docente-panel.png) |

## Qué incluye

**Alumno**
- Registro/inicio de sesión, unirse a un curso con código (`PROG1-JS`).
- Ruta de 6 temas y 18 ejercicios con desbloqueo adaptativo y recomendación de siguiente paso (avanzar, repasar, subir dificultad).
- Editor con ejecución real en el navegador (Web Worker, límite de 2 s), borrador autoguardado, `Ctrl+Enter` para ejecutar.
- Tutor: diagnóstico de errores comunes, pistas en 3 niveles y chat. No entrega la solución completa.
- Progreso: XP, nivel, racha, precisión móvil, dominio por tema, errores frecuentes y actividad semanal.

**Docente**
- Registro con código de invitación, creación de cursos (con el temario completo clonado) y código para compartir.
- Panel por curso: KPIs, búsqueda y filtro por estado (en riesgo, atención, inactivo, al corriente), alertas, mapa de calor por tema y exportación a CSV.

## Arquitectura

```
frontend/   SPA en JavaScript puro (módulos ES, sin build). Se empaqueta dentro del jar.
backend/    Spring Boot 3.4 · Java 21 · MySQL 8 · Flyway · JWT · Swagger
docs/       arquitectura, esquema SQL, semillas y contrato de API
legacy/     prototipo original de un solo archivo (localStorage), solo referencia
```

El backend sirve el frontend y la API en el mismo puerto (`/` y `/api/v1`), así que no hay CORS ni configuración extra.

## Cómo ejecutarlo

**Opción A: Docker (recomendada)**

```bash
docker compose up --build
# abre http://localhost:8080
```

**Opción B: local** (Java 21, Maven y MySQL 8 con una base `adaptacode`)

```bash
cd backend
export DB_USERNAME=root DB_PASSWORD=tu_password
mvn spring-boot:run
# abre http://localhost:8080
```

Swagger: `http://localhost:8080/swagger-ui.html`. Variables de entorno: ver `.env.example`.

### Cuentas y códigos de demostración (con `SEED_DEMO=true`)

| Qué | Valor |
|---|---|
| Docente | `docente@demo.mx` / `demo123` |
| Alumno | `alumno@demo.mx` / `demo123` |
| Código de invitación para registrar docentes | `DOCENTE-ADAPTA-2026` |
| Código del curso demo | `PROG1-JS` |

> **Antes de publicar en internet:** pon `SEED_DEMO=false`, cambia `JWT_SECRET` y `DB_PASSWORD`, y cambia el código de invitación de docentes.

## Limitaciones conocidas

- El código del alumno se ejecuta en su navegador y el servidor confía en el resultado. Un alumno técnico podría falsificarlo. Para evaluaciones con nota, hay que ejecutar en servidor (sandbox).
- Los ejercicios son de JavaScript (Java no corre en el navegador).
- El tutor usa reglas. Con `LLM_ENABLED=true` y una `LLM_API_KEY` también puede responder un modelo de lenguaje.
- La recuperación de contraseña existe en la API, pero no envía correo, por eso no hay pantalla en la interfaz.
- Cobertura de pruebas: pruebas unitarias del motor adaptativo y del tutor en el backend. La interfaz no tiene pruebas automatizadas en el repo.

## Pruebas

```bash
cd backend
mvn test
```

Incluye pruebas unitarias del motor adaptativo y del tutor (no requieren base de datos).

## Documentación

- [`docs/arquitectura.md`](docs/arquitectura.md) — arquitectura y decisiones
- [`docs/api-contract.md`](docs/api-contract.md) — contrato de la API
- [`docs/schema.sql`](docs/schema.sql) / [`docs/seed.sql`](docs/seed.sql) — esquema y datos
- [`Documentacion_AdaptaCode.md`](Documentacion_AdaptaCode.md) — documentación del proyecto
- [`Avance_AdaptaCode_explicacion.pdf`](Avance_AdaptaCode_explicacion.pdf) — avance de tesis

## Licencia

[MIT](LICENSE)
