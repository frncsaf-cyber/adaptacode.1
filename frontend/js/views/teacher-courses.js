// Docente: lista de cursos y alta de un curso nuevo (con configuración adaptativa opcional).
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { refreshCourses, go } from "../main.js";
import { $, esc, toast, copyText } from "../ui.js";

const CFG = [
  ["reviewWindow", "Ventana de repaso (intentos)", 5, 1, 20, 1],
  ["reviewMinAttempts", "Mínimo de intentos para repaso", 4, 1, 20, 1],
  ["reviewThreshold", "Umbral de repaso (0–1)", 0.5, 0, 1, 0.05],
  ["levelUpWindow", "Ventana para subir dificultad", 5, 1, 20, 1],
  ["levelUpMinAttempts", "Mínimo de intentos para subir", 3, 1, 20, 1],
  ["levelUpThreshold", "Umbral para subir (0–1)", 0.85, 0, 1, 0.05],
];

export default async function render(root) {
  state.courses = await api.courses();
  const list = state.courses;
  root.innerHTML = `<div class="head"><div><h1>Mis cursos</h1><p>Crea un curso, comparte su código y da seguimiento a tu grupo.</p></div>
    <div class="actions"><button class="btn" id="new" type="button">+ Nuevo curso</button></div></div>
  ${list.length ? `<div class="grid g2">${list.map((c) => `<article class="card"><h2>${esc(c.title)}</h2>
      <p class="mute small" style="min-height:2.6em">${esc(c.description || "Sin descripción")}</p>
      <div class="actions" style="margin:.8rem 0"><span class="mute small">Código para estudiantes:</span><code class="mono pill" style="font-size:.85rem">${esc(c.joinCode)}</code><button class="btn ghost sm" type="button" data-copy="${esc(c.joinCode)}">Copiar</button></div>
      <a class="btn" href="#/docente/curso/${c.id}">Ver panel del grupo</a></article>`).join("")}</div>`
    : `<div class="card empty"><h2>Aún no tienes cursos</h2>Crea tu primer curso para obtener un código que tus estudiantes usarán para unirse.<div style="margin-top:1rem"><button class="btn" id="new2" type="button">Crear mi primer curso</button></div></div>`}
  <dialog id="dlg" aria-labelledby="dlg-t"><form id="cf" method="dialog" novalidate><h2 id="dlg-t">Nuevo curso</h2>
    <div class="field"><label for="c-title">Nombre del curso</label><input id="c-title" type="text" maxlength="150" placeholder="Programación I — Grupo B" required></div>
    <div class="field"><label for="c-desc">Descripción (opcional)</label><input id="c-desc" type="text" maxlength="400"></div>
    <details class="adv"><summary>Configuración adaptativa avanzada</summary><div class="cfg">${CFG.map(([k, l, v, mn, mx, st]) => `<div class="field" style="margin:0"><label for="cfg-${k}">${l}</label><input id="cfg-${k}" type="number" value="${v}" min="${mn}" max="${mx}" step="${st}"></div>`).join("")}</div></details>
    <p class="mute small">El curso se crea con la ruta de 6 temas y 18 ejercicios de JavaScript.</p>
    <div class="err" id="cerr" role="alert"></div>
    <div class="actions"><button class="btn ghost" type="button" id="cancel">Cancelar</button><button class="btn" type="submit" id="create">Crear curso</button></div></form></dialog>`;

  const dlg = $("#dlg", root);
  const open = () => { $("#cerr", root).textContent = ""; dlg.showModal(); $("#c-title", root).focus(); };
  ["#new", "#new2"].forEach((s) => { const b = $(s, root); if (b) b.onclick = open; });
  $("#cancel", root).onclick = () => dlg.close();
  root.querySelectorAll("[data-copy]").forEach((b) => (b.onclick = () => copyText(b.dataset.copy)));

  $("#cf", root).addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const err = $("#cerr", root), btn = $("#create", root);
    const title = $("#c-title", root).value.trim();
    if (!title) { err.textContent = "Escribe el nombre del curso."; return; }
    const adaptiveConfig = {};
    for (const [k, , , mn, mx] of CFG) {
      const v = Number($(`#cfg-${k}`, root).value);
      if (!Number.isFinite(v) || v < mn || v > mx) { err.textContent = "Revisa la configuración adaptativa: hay un valor fuera de rango."; return; }
      adaptiveConfig[k] = v;
    }
    btn.disabled = true; err.textContent = "";
    try {
      const c = await api.createCourse({ title, description: $("#c-desc", root).value.trim() || null, adaptiveConfig });
      dlg.close();
      await refreshCourses();
      toast(`Curso creado. Código: ${c.joinCode}`);
      go(`/docente/curso/${c.id}`);
    } catch (e) { err.textContent = e instanceof ApiError ? e.message : "No se pudo crear el curso."; }
    finally { btn.disabled = false; }
  });
}
