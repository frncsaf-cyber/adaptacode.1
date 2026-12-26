// Pantalla de acceso: inicio de sesión y registro (estudiante o docente con código de invitación).
import { api, ApiError } from "../api.js";
import { startSession, go } from "../main.js";
import { $, esc, fieldErrors } from "../ui.js";

export default function render(root, { mode }) {
  const reg = mode === "registro";
  root.innerHTML = `<div class="auth3">
    <aside class="auth3-hero">
      <div class="auth3-grid" aria-hidden="true"></div>
      <div class="auth3-blob b1" aria-hidden="true"></div>
      <div class="auth3-blob b2" aria-hidden="true"></div>
      <div class="auth3-brand">
        <span class="brand"><span class="brand-mark">&lt;/&gt;</span>AdaptaCode</span>
        <span class="auth3-badge">BETA</span>
      </div>
      <div class="auth3-hero-body">
        <p class="auth3-eyebrow">Aprender JavaScript · Ruta adaptativa</p>
        <h1>Aprende a programar.<span class="hl">A tu ritmo.</span></h1>
        <p class="auth3-sub">Ejercicios corregidos en tu navegador y un tutor que da pistas sin entregar la respuesta.</p>
        <ul class="auth3-feats">
          <li><span class="tick">✓</span>Ejercicios que se ejecutan de verdad en tu navegador</li>
          <li><span class="tick">✓</span>Tutor con pistas en tres niveles</li>
          <li><span class="tick">✓</span>Seguimiento para estudiantes y panel para docentes</li>
        </ul>
      </div>
      <div class="auth3-code" aria-hidden="true">
        <div class="auth3-code-bar"><span></span><span></span><span></span><em>reto.js</em></div>
        <pre><code><span class="k">function</span> <span class="f">resolver</span>(n) {
  <span class="k">return</span> n * <span class="n">2</span>; <span class="c">// tu turno</span>
}</code></pre>
      </div>
    </aside>
    <main class="auth3-panel">
      <div class="auth3-switch">${reg ? "¿Ya tienes cuenta?" : "¿Primera vez?"} <a href="#/${reg ? "login" : "registro"}">${reg ? "Inicia sesión" : "Crea una cuenta"}</a></div>
      <section class="auth3-card" aria-label="${reg ? "Registro" : "Inicio de sesión"}">
        <form id="authf" novalidate>
          <h2>${reg ? "Crear cuenta" : "Iniciar sesión"}</h2>
          <p class="sub">${reg ? "Crea tu cuenta para empezar a practicar." : "Entra con tu correo para continuar."}</p>
          ${reg ? `<div class="field"><label for="fullName">Nombre completo</label><input id="fullName" type="text" autocomplete="name" required maxlength="150"><span class="fe" data-fe="fullName"></span></div>
          <fieldset class="field" style="border:0;padding:0;margin:0 0 .9rem"><legend>Tipo de cuenta</legend><div class="seg">
            <label><input type="radio" name="role" value="STUDENT" checked><span>Estudiante</span></label>
            <label><input type="radio" name="role" value="TEACHER"><span>Docente</span></label></div></fieldset>
          <div class="field" id="invite-wrap" hidden><label for="inviteCode">Código de invitación docente</label><input id="inviteCode" type="text" autocomplete="off" placeholder="DOCENTE-…"><span class="hint">Te lo entrega el administrador de la plataforma.</span></div>` : ""}
          <div class="field"><label for="email">Correo electrónico</label><input id="email" type="email" autocomplete="username" required maxlength="190"><span class="fe" data-fe="email"></span></div>
          <div class="field"><label for="password">Contraseña</label><input id="password" type="password" autocomplete="${reg ? "new-password" : "current-password"}" required minlength="${reg ? 6 : 1}"><span class="fe" data-fe="password"></span>${reg ? `<span class="hint">Mínimo 6 caracteres.</span>` : ""}</div>
          <div class="err" id="aerr" role="alert"></div>
          <button class="btn block" id="submit" type="submit">${reg ? "Crear cuenta" : "Entrar"}</button>
        </form>
        ${reg ? "" : `<div class="demo"><b>Cuentas de prueba</b><br>Estudiante: <code>alumno@demo.mx</code> · Docente: <code>docente@demo.mx</code><br>Contraseña: <code>demo123</code><br>
          <button type="button" class="linkbtn" data-demo="alumno@demo.mx">Entrar como estudiante</button> · <button type="button" class="linkbtn" data-demo="docente@demo.mx">Entrar como docente</button></div>`}
      </section>
      <p class="auth3-foot">Hecho para practicar programación a tu medida.</p>
    </main>
  </div>`;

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
