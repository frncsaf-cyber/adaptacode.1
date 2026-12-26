// Pantalla de acceso: inicio de sesión y registro (estudiante o docente con código de invitación).
import { api, ApiError } from "../api.js";
import { startSession, go } from "../main.js";
import { $, esc, fieldErrors, playClickSound } from "../ui.js";

export default function render(root, { mode }) {
  const reg = mode === "registro";
  root.innerHTML = `<div class="lp">
    <header class="lp-menu"><b class="lp-logo">AdaptaCode</b>
      <nav aria-label="Portada"><button type="button" data-ir="ruta-lp">Lecciones</button><button type="button" data-ir="nivel">Tu nivel</button><button type="button" data-ir="faq">Preguntas</button></nav>
      <button type="button" class="btn" data-abrir>Acceder</button></header>
    <section class="lp-hero">
      <h1>Aprende a programar a tu nivel</h1>
      <p>Lecciones cortas y ejercicios que se ajustan a lo que ya sabes.</p>
      <a class="btn lg" href="#/registro" data-sound>Comenzar</a>
      <button type="button" class="linkbtn" data-abrir>Ya tengo cuenta</button>
    </section>
    <ul class="lp-temas"><li>Variables</li><li>Condicionales</li><li>Ciclos while</li><li>Ciclos for</li><li>Arreglos</li><li>Funciones</li></ul>
    <section id="ruta-lp"><h2>Tu camino, paso a paso</h2><ol class="lp-ruta"><li>Variables</li><li>Condicionales</li><li>Ciclos while</li><li>Ciclos for</li><li>Arreglos</li><li>Funciones</li></ol></section>
    <section id="nivel"><h2>El ejercicio cambia contigo</h2>
      <div class="lp-demo"><div class="niveles" role="group" aria-label="Nivel de ejemplo"><button type="button" data-n="0" aria-pressed="true">Bajo</button><button type="button" data-n="1" aria-pressed="false">Medio</button><button type="button" data-n="2" aria-pressed="false">Alto</button></div>
      <p id="reto" aria-live="polite"></p><pre><code id="codigo"></code></pre></div></section>
    <section id="faq"><h2>Preguntas frecuentes</h2><details><summary>¿Necesito saber programar?</summary><p>No. La prueba de nivel te coloca desde el nivel bajo si vas empezando.</p></details><details><summary>¿Cómo sabe mi nivel?</summary><p>Con una prueba de 10 preguntas. Después ajusta tu siguiente ejercicio según cómo te vaya.</p></details><details><summary>¿Sirve para docentes?</summary><p>Sí. Pones nivel a tus cursos, asignas alumnos y ves quién necesita ayuda.</p></details></section>
    <section class="lp-fin"><h2>¿Listo para tu primera lección?</h2><a class="btn lg" href="#/registro">Comenzar</a></section>
    <dialog id="acceso" aria-label="Acceso"><button type="button" class="linkbtn cerrar" data-cerrar>Cerrar</button>
  <form class="box" id="authf" novalidate>
    <h2 style="font-size:1.4rem">${reg ? "Crear cuenta" : "Iniciar sesión"}</h2>
    <p class="mute" style="margin:.2rem 0 1.2rem">${reg ? "Crea tu cuenta para empezar a practicar." : "Entra con tu correo para continuar."}</p>
    ${reg ? `<div class="field"><label for="fullName">Nombre completo</label><input id="fullName" type="text" autocomplete="name" required maxlength="150"><span class="fe" data-fe="fullName"></span></div>
    <fieldset class="field" style="border:0;padding:0;margin:0 0 .9rem"><legend>Tipo de cuenta</legend><div class="seg">
      <label><input type="radio" name="role" value="STUDENT" checked><span>Estudiante</span></label>
      <label><input type="radio" name="role" value="TEACHER"><span>Docente</span></label></div></fieldset>
    <div class="field" id="invite-wrap" hidden><label for="inviteCode">Código de invitación docente</label><input id="inviteCode" type="text" autocomplete="off" placeholder="DOCENTE-?"><span class="hint">Te lo entrega el administrador de la plataforma.</span></div>` : ""}
    <div class="field"><label for="email">Correo electrónico</label><input id="email" type="email" autocomplete="username" required maxlength="190"><span class="fe" data-fe="email"></span></div>
    <div class="field"><label for="password">Contraseña</label><input id="password" type="password" autocomplete="${reg ? "new-password" : "current-password"}" required minlength="${reg ? 6 : 1}"><span class="fe" data-fe="password"></span>${reg ? `<span class="hint">Mínimo 6 caracteres.</span>` : ""}</div>
    <div class="err" id="aerr" role="alert"></div>
    <button class="btn block" id="submit" type="submit">${reg ? "Crear cuenta" : "Entrar"}</button>
    <p class="mute small" style="text-align:center;margin-top:1rem">${reg ? "¿Ya tienes cuenta?" : "¿Primera vez?"} <a href="#/${reg ? "login" : "registro"}">${reg ? "Inicia sesión" : "Crea una cuenta"}</a></p>
    ${reg ? "" : `<div class="demo"><b>Cuentas de prueba</b><br>Estudiante: <code>alumno@demo.mx</code> · Docente: <code>docente@demo.mx</code><br>Contraseña: <code>demo123</code><br>
      <button type="button" class="linkbtn" data-demo="alumno@demo.mx">Entrar como estudiante</button> · <button type="button" class="linkbtn" data-demo="docente@demo.mx">Entrar como docente</button></div>`}
  </form></dialog></div>`;

  const dlg = $("#acceso", root);
  root.querySelectorAll("[data-sound]").forEach((el) => el.addEventListener("click", () => playClickSound()));
  const focusField = () => $(reg ? "#fullName" : "#email", root)?.focus();
  const openDialog = () => { dlg.showModal(); focusField(); };
  root.querySelectorAll("[data-abrir]").forEach((b) => (b.onclick = () => { playClickSound(); if (reg) go("/login"); else openDialog(); }));
  root.querySelector("[data-cerrar]").onclick = () => { if (reg) go("/login"); else dlg.close(); };
  root.querySelectorAll("[data-ir]").forEach((b) => (b.onclick = () => $("#" + b.dataset.ir, root).scrollIntoView({ behavior: "smooth" })));
  const retos = [
    ["Muestra un saludo en la consola.", 'console.log("____");'],
    ["Suma los números del 1 al 5.", "let total = 0;\nfor (let i = 1; i ____ 5; i++) {\n  total += i;\n}"],
    ["Devuelve solo los números pares.", "function pares(lista) {\n  return lista.____(n => n % 2 === 0);\n}"],
  ];
  const ver = (n) => {
    $("#reto", root).textContent = retos[n][0];
    $("#codigo", root).textContent = retos[n][1];
    root.querySelectorAll("[data-n]").forEach((b) => b.setAttribute("aria-pressed", String(+b.dataset.n === n)));
  };
  root.querySelectorAll("[data-n]").forEach((b) => (b.onclick = () => ver(+b.dataset.n)));
  ver(0);
  if (reg) {
    root.querySelectorAll('a[href="#/registro"]').forEach((a) => (a.onclick = (ev) => { ev.preventDefault(); openDialog(); }));
    dlg.addEventListener("cancel", () => go("/login"));
    openDialog();
  }

  const form = $("#authf", root);
  const err = $("#aerr", root);
  const submit = $("#submit", root);
  const roleVal = () => (form.querySelector("input[name=role]:checked") || {}).value || "STUDENT";

  if (reg) {
    form.querySelectorAll("input[name=role]").forEach((r) => r.addEventListener("change", () => {
      $("#invite-wrap", root).hidden = roleVal() !== "TEACHER";
    }));
  }

  async function doSubmit(email, password) {
    err.textContent = "";
    form.querySelectorAll("[data-fe]").forEach((s) => (s.textContent = ""));
    submit.disabled = true;
    try {
      const res = reg
        ? await api.register({
            fullName: $("#fullName", root).value.trim(), email, password, role: roleVal(),
            inviteCode: roleVal() === "TEACHER" ? $("#inviteCode", root).value.trim() : null,
            timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
          })
        : await api.login(email, password);
      await startSession(res);
    } catch (e) {
      const fe = fieldErrors(e);
      Object.entries(fe).forEach(([k, v]) => { const s = form.querySelector(`[data-fe="${k}"]`); if (s) s.textContent = v; });
      err.textContent = e instanceof ApiError ? e.message : "Ocurrió un error inesperado.";
    } finally { submit.disabled = false; }
  }

  form.addEventListener("submit", (ev) => {
    ev.preventDefault();
    const email = $("#email", root).value.trim();
    const password = $("#password", root).value;
    if (!email || !password) { err.textContent = "Escribe tu correo y tu contraseña."; return; }
    if (reg && password.length < 6) { err.textContent = "La contraseña debe tener al menos 6 caracteres."; return; }
    if (reg && !$("#fullName", root).value.trim()) { err.textContent = "Escribe tu nombre completo."; return; }
    doSubmit(email, password);
  });

  root.querySelectorAll("[data-demo]").forEach((b) => b.addEventListener("click", () => doSubmit(b.dataset.demo, "demo123")));
}
