// Pantalla de acceso: inicio de sesión y registro (estudiante o docente con código de invitación).
import { api, ApiError } from "../api.js";
import { startSession, go } from "../main.js";
import { $, esc, fieldErrors } from "../ui.js";

export default function render(root, { mode }) {
  const reg = mode === "registro";
  root.innerHTML = `<div class="auth"><section class="hero" aria-label="Presentación">
    <div class="brand">AdaptaCode<span class="beta">BETA</span></div>
    <h1>Aprende a programar a tu ritmo, con un tutor que se adapta a ti.</h1>
    <p>La plataforma mide tus aciertos y errores en cada intento, ajusta la dificultad, inserta repasos cuando hacen falta y te da pistas sin regalarte la respuesta.</p>
    <ul><li>Ejercicios que se ejecutan en tu navegador con pruebas automáticas</li><li>Tutor con pistas en tres niveles</li><li>Seguimiento del grupo para el docente</li></ul>
  </section>
  <section class="formwrap"><form class="box" id="authf" novalidate>
    <h2 style="font-size:1.4rem">${reg ? "Crear cuenta" : "Iniciar sesión"}</h2>
    <p class="mute" style="margin:.2rem 0 1.2rem">${reg ? "Crea tu cuenta para empezar a practicar." : "Entra con tu correo para continuar."}</p>
    ${reg ? `<div class="field"><label for="fullName">Nombre completo</label><input id="fullName" type="text" autocomplete="name" required maxlength="150"><span class="fe" data-fe="fullName"></span></div>
    <fieldset class="field" style="border:0;padding:0;margin:0 0 .9rem"><legend>Tipo de cuenta</legend><div class="seg">
      <label><input type="radio" name="role" value="STUDENT" checked><span>Estudiante</span></label>
      <label><input type="radio" name="role" value="TEACHER"><span>Docente</span></label></div></fieldset>
    <div class="field" id="invite-wrap" hidden><label for="inviteCode">Código de invitación docente</label><input id="inviteCode" type="text" autocomplete="off" placeholder="DOCENTE-…"><span class="hint">Te lo entrega el administrador de la plataforma.</span></div>` : ""}
    <div class="field"><label for="email">Correo electrónico</label><input id="email" type="email" autocomplete="username" required maxlength="190"><span class="fe" data-fe="email"></span></div>
    <div class="field"><label for="password">Contraseña</label><input id="password" type="password" autocomplete="${reg ? "new-password" : "current-password"}" required minlength="${reg ? 6 : 1}"><span class="fe" data-fe="password"></span>${reg ? `<span class="hint">Mínimo 6 caracteres.</span>` : ""}</div>
    <div class="err" id="aerr" role="alert"></div>
    <button class="btn block" id="submit" type="submit">${reg ? "Crear cuenta" : "Entrar"}</button>
    <p class="mute small" style="text-align:center;margin-top:1rem">${reg ? "¿Ya tienes cuenta?" : "¿Primera vez?"} <a href="#/${reg ? "login" : "registro"}">${reg ? "Inicia sesión" : "Crea una cuenta"}</a></p>
    ${reg ? "" : `<div class="demo"><b>Cuentas de prueba (beta)</b><br>Estudiante: <code>alumno@demo.mx</code> · Docente: <code>docente@demo.mx</code><br>Contraseña: <code>demo123</code><br>
      <button type="button" class="linkbtn" data-demo="alumno@demo.mx">Entrar como estudiante</button> · <button type="button" class="linkbtn" data-demo="docente@demo.mx">Entrar como docente</button></div>`}
  </form></section></div>`;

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
  $("#email", root).focus();
}
