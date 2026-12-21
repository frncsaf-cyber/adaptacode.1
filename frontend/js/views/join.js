// Unirse a un curso con el código que entrega el docente.
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { refreshCourses, go } from "../main.js";
import { $, esc, toast } from "../ui.js";

export default function render(root) {
  const mine = state.courses;
  root.innerHTML = `<div class="head"><div><h1>Unirse a un curso</h1><p>Pide a tu docente el código del curso.</p></div></div>
  <div class="grid g2" style="align-items:start"><form class="card" id="joinf" novalidate>
    <div class="field"><label for="code">Código del curso</label><input id="code" type="text" autocomplete="off" autocapitalize="characters" maxlength="16" placeholder="AC-XXXXXX"></div>
    <div class="err" id="jerr" role="alert"></div><button class="btn" type="submit">Unirme</button></form>
    <div class="card"><h2>Mis cursos</h2>${mine.length ? `<div class="list">${mine.map((c) => `<div class="item"><div><b>${esc(c.title)}</b><div class="mute small">Docente: ${esc(c.teacherName)}</div></div>${c.id === state.courseId ? `<span class="pill ok">Activo</span>` : ""}</div>`).join("")}</div>`
      : `<div class="empty">Todavía no estás en ningún curso.</div>`}</div></div>`;
  const input = $("#code", root);
  input.focus();
  $("#joinf", root).addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const code = input.value.trim();
    const err = $("#jerr", root);
    err.textContent = "";
    if (!code) { err.textContent = "Escribe el código del curso."; return; }
    try {
      const c = await api.joinCourse(code);
      await refreshCourses(c.id);
      toast(`Te uniste a ${c.title}`);
      go("/ruta");
    } catch (e) { err.textContent = e instanceof ApiError ? e.message : "No se pudo unir al curso."; }
  });
}
