# Documentación de `legacy/AdaptaCode_beta.html`

## 1. Descripción general
`legacy/AdaptaCode_beta.html` es una **aplicación web de una sola página (SPA)** contenida en un único archivo HTML. Su objetivo es enseñar programación en **JavaScript** mediante ejercicios que se ejecutan en el navegador, con un motor adaptativo que recomienda qué hacer después y un tutor que da pistas/diagnósticos.

- **Tipo:** prototipo funcional (etiqueta `BETA v0.9.0-beta`).
- **Tecnologías:** HTML + CSS + JavaScript puro (sin frameworks ni backend).
- **Persistencia:** `localStorage` del navegador (con respaldo en memoria si falla).
- **Ejecución:** se abre directamente en un navegador (archivo local).

## 2. Estructura del archivo
El archivo está organizado en bloques dentro del mismo `.html`:

1. **`<head>` / estilos (CSS)**
   - Define variables de tema (`:root`) para colores, tipografías y modo claro/oscuro.
   - Soporta tema oscuro por `prefers-color-scheme` y por atributo `data-theme`.
   - Define el layout general: barra lateral + área principal, tarjetas, rutas, editor, consola y chat del tutor.
   - Incluye reglas responsivas (`@media (max-width:860px)`) para móvil/tableta.

2. **HTML base**
   - `<div id="app"></div>`: contenedor donde se renderiza toda la interfaz.

3. **JavaScript (varios `<script>`)**
   - **Datos:** temas (`TOPICS`) y ejercicios (`EX`).
   - **Almacenamiento y estado:** carga/guardado, hash de contraseña, progreso, usuarios demo.
   - **Motor adaptativo:** cálculo de dominio, recomendación, nivel/XP, racha.
   - **Ejecución de código:** evaluación segura en un **Web Worker** con límite de tiempo.
   - **Tutor:** diagnóstico de errores y pistas en 3 niveles.
   - **Vistas/UI:** funciones que generan el HTML de cada pantalla (`authView`, `dashView`, `rutaView`, `exView`, `progView`, `docView`).
   - **Eventos:** delegación de clics, submit de formularios, guardado de borradores y atajos de teclado.
   - **Arranque:** `initDB()` + selección de vista inicial + `render()`.

## 3. Pantallas y funcionamiento

### 3.1. Inicio de sesión / registro
![Pantalla de inicio de sesión](capturas_adaptacode/01-login.png)

- Permite **iniciar sesión** o **crear cuenta** (alternable con el botón "Crear cuenta / Iniciar sesión").
- Campos de registro: nombre, rol (`Estudiante` o `Docente`), correo y contraseña.
- La contraseña se guarda como hash simple (`hsh`) en `localStorage` (no es seguridad real; es solo para el prototipo).
- Incluye accesos rápidos a cuentas demo:
  - Estudiante: `alumno@demo.mx` / `demo123`
  - Docente: `docente@demo.mx` / `demo123`
- Al autenticarse se guarda la sesión (`DB.session`) y se renderiza la vista según el rol.

### 3.2. Panel del estudiante (Inicio)
![Dashboard del estudiante](capturas_adaptacode/02-dashboard-alumno.png)

Muestra un resumen del progreso del estudiante:
- **Nivel y XP** (sube con intentos/ejercicios resueltos).
- **Resueltos** (`solved / total`).
- **Precisión** (últimos 20 intentos).
- **Intentos** registrados y **racha** de días.
- **"Recomendado para ti"**: tarjeta generada por el motor adaptativo (siguiente ejercicio, subida de dificultad o repaso).
- Lista de temas con barra de dominio y estado (Bloqueado / Activo / Listo).
- Historial de últimos intentos.

### 3.3. Ruta de aprendizaje
![Ruta de aprendizaje](capturas_adaptacode/03-ruta.png)

- Presenta los 6 temas en orden: Variables y operadores, Condicionales, Ciclos while, Ciclos for, Arreglos, Funciones.
- Cada tema muestra ejercicios, progreso y dominio.
- **Reglas de desbloqueo/adaptación:**
  - Un tema se desbloquea al completar todos los ejercicios del anterior.
  - Si la precisión reciente en el tema actual es baja (< 50% en los últimos 5 intentos, con al menos 4), se inserta un **repaso** del tema previo.
  - Si la precisión es alta (>= 85% con al menos 3 intentos), se recomienda el ejercicio pendiente de **mayor dificultad**.
  - Las pistas usadas reducen el XP ganado en el ejercicio.

### 3.4. Ejercicio (editor + consola + tutor)
![Vista de ejercicio](capturas_adaptacode/04-ejercicio.png)

Cada ejercicio incluye:
- Enunciado, tema, dificultad y estado (resuelto/no resuelto).
- **Editor de código** (textarea) con plantilla inicial (`starter`).
- Botones: **Ejecutar**, **Pista**, **Restablecer**.
- **Consola**: muestra el resultado de cada caso de prueba (esperado vs obtenido) y errores.
- **Tutor IA (reglas)**: chat lateral que diagnostica errores y entrega pistas.

![Ejecución con feedback del tutor](capturas_adaptacode/05-ejercicio-feedback.png)

**Cómo se evalúa un ejercicio:**
1. Al pulsar **Ejecutar** (o `Ctrl + Enter`), el código se envía a un **Web Worker** (`runCode`).
2. El worker construye la función del estudiante y la ejecuta contra los casos de prueba (`cases`) del ejercicio.
3. Compara la salida con `JSON.stringify` para validar el resultado.
4. Se muestra el detalle por caso en la consola y se registra el intento.
5. El tutor genera un mensaje: éxito, diagnóstico del fallo o sugerencia de pista.

**Seguridad/aislamiento de la ejecución:**
- El código del alumno corre en un **Worker** (no en el hilo principal de la UI).
- Tiene un **tiempo límite de 2 segundos**; si se excede, se marca como posible ciclo infinito.
- El worker captura errores de sintaxis, referencias no definidas y excepciones en tiempo de ejecución.

**Tutor (diagnóstico y pistas):**
- Pistas en **3 niveles** por ejercicio (la 3ª muestra la solución/código de la pista).
- Diagnostica casos comunes: función no encontrada, error de sintaxis, ciclo infinito, `undefined` por falta de `return`, tipo incorrecto, resultado incorrecto.
- No entrega la solución completa si se le pide explícitamente.

### 3.5. Mi progreso
![Mi progreso](capturas_adaptacode/06-progreso.png)

- Gráfica SVG de **precisión móvil** (promedio de los últimos 5 intentos a lo largo del tiempo).
- **Dominio por tema** (barras).
- **Errores más frecuentes** (agrupados por tipo).
- **Actividad de los últimos 7 días**.

### 3.6. Panel docente
![Panel docente](capturas_adaptacode/07-panel-docente.png)

Visible solo para usuarios con rol `docente`:
- Métricas del grupo: precisión promedio, ejercicios resueltos, alumnos en riesgo, tema más difícil.
- Tabla de seguimiento por estudiante (tema actual, resueltos, precisión, estado).
- Alertas automáticas (riesgo/atención) según precisión e inactividad.
- **Mapa de calor** por tema y estudiante.

## 4. Modelo de datos

### 4.1. Temas (`TOPICS`)
Arreglo de objetos con `id`, `name` y `short`. Define la ruta base:
`var`, `if`, `while`, `for`, `arr`, `fn`.

### 4.2. Ejercicios (`EX`)
Cada ejercicio define:
- `id`, `t` (tema), `d` (dificultad 1-3), `title`, `prompt`.
- `fn`: nombre de la función que el alumno debe implementar.
- `starter`: código inicial.
- `cases`: casos de prueba `[argumentos, resultadoEsperado]`.
- `hints`: 3 pistas progresivas.

La app crea un índice `EXBY` para acceso rápido por id.

## 5. Persistencia y estado
- Clave de almacenamiento: `adaptacode_v1` en `localStorage`.
- Estructura guardada (`DB`): `{ session, users, prog }`.
  - `users[email]`: nombre, rol, hash de contraseña, bandera demo.
  - `prog[email]`: progreso (`solved`, `att`, `hist`, `xp`, `days`, `log`, `drafts`, `hint`).
- `initDB()` siembra usuarios demo y progreso de ejemplo la primera vez.
- Los borradores del editor se guardan por ejercicio (`p.drafts[ex.id]`) al escribir.

## 6. Motor adaptativo (resumen)
- **Dominio por tema:** promedio de aciertos recientes (`hist`).
- **Recomendación (`recommend`)**:
  - Si todo está completo → mensaje de finalización.
  - Si el tema actual va mal → sugiere **repaso** del tema anterior.
  - Si va muy bien → sugiere ejercicio más difícil pendiente.
  - En caso normal → siguiente ejercicio pendiente.
- **XP/Nivel:** `+2` por intento; al resolver por primera vez se otorga más XP según dificultad y se descuenta por pistas usadas. Nivel = `floor(xp/150)+1`.
- **Racha:** cuenta días consecutivos con actividad.

## 7. Eventos e interacción
- Delegación de `click` para acciones (`data-act`): navegar, abrir ejercicio, ejecutar, pista, reset, cambiar modo auth, demo, logout, tema.
- `submit`: login/registro y envío de mensajes al tutor.
- `input`: guarda borrador del código.
- `keydown` en el editor: `Tab` inserta espacios; `Ctrl/Cmd + Enter` ejecuta.

## 8. Cómo ejecutarlo
1. Abrir `legacy/AdaptaCode_beta.html` en un navegador moderno (doble clic).
2. Entrar con una cuenta demo o crear una cuenta.
3. Resolver ejercicios; el progreso queda guardado en el navegador (localStorage).

> **Nota técnica (copia de trabajo):** para visualizar correctamente la copia usada en esta documentación se agregó `<meta charset="UTF-8">` en el encabezado, ya que el archivo contiene acentos/ñ y sin esa declaración el navegador puede interpretarlo con una codificación incorrecta. El archivo original no fue modificado.
