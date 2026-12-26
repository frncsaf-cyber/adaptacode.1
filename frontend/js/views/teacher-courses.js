// Docente: lista de cursos, nivel de cada curso, alta de curso nuevo y asignación de alumnos por nivel.
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { refreshCourses, go } from "../main.js";
import { $, esc, toast, copyText, playClickSound } from "../ui.js";
import { mountBear } from "../mascot.js";

const CFG = [
  ["reviewWindow", "Ventana de repaso (intentos)", 5, 1, 20, 1],
  ["reviewMinAttempts", "Mínimo de intentos para repaso", 4, 1, 20, 1],
  ["reviewThreshold", "Umbral de repaso (0–1)", 0.5, 0, 1, 0.05],
  ["levelUpWindow", "Ventana para subir dificultad", 5, 1, 20, 1],
  ["levelUpMinAttempts", "Mínimo de intentos para subir", 3, 1, 20, 1],
  ["levelUpThreshold", "Umbral para subir (0–1)", 0.85, 0, 1, 0.05],
];

const LEVELS = [
  ["LOW", "Bajo"],
  ["MEDIUM", "Medio"],
  ["HIGH", "Alto"],
];
const LEVEL_CLS = { LOW: "warn", MEDIUM: "", HIGH: "ok" };
const LEVEL_STRIP = { LOW: "strip-low", MEDIUM: "strip-mid", HIGH: "strip-high" };

export default async function render(root) {
  const [courses, pending] = await Promise.all([api.courses(), api.pendingStudents()]);
  state.courses = courses;

  const pendingHtml = pending.length
    ? `<div class="scroll"><table>
        <thead><tr><th>Alumno</th><th>Aciertos</th><th>Nivel</th><th>Clase a asignar</th><th></th></tr></thead>
        <tbody>
          ${pending.map((p) => {
            const hasSuggested = !!p.suggestedCourseId;
            const courseOptions = courses.map((c) => {
              const sel = hasSuggested ? c.id === p.suggestedCourseId : false;
              const tag = c.level === p.level ? " · Sugerida" : "";
              return `<option value="${c.id}" ${sel ? "selected" : ""}>${esc(c.title)} (${esc(c.levelLabel)}${tag})</option>`;
            }).join("");
            const note = hasSuggested
              ? `<div class="small mute" style="margin-top:.2rem">Sugerida: ${esc(p.suggestedCourseTitle)}</div>`
              : `<div class="small" style="margin-top:.2rem;color:var(--warn)">Sin curso de nivel ${esc(p.levelLabel)}; elige otro</div>`;

            return `<tr data-pending-row="${p.studentId}">
              <td><b>${esc(p.fullName)}</b></td>
              <td class="tab">${p.score} / ${p.totalQuestions}</td>
              <td><span class="pill ${LEVEL_CLS[p.level] || ""}">${esc(p.levelLabel)}</span></td>
              <td style="min-width:220px">
                ${courses.length
                  ? `<select class="assign-sel" data-sel-student="${p.studentId}" aria-label="Clase para ${esc(p.fullName)}">
                      ${!hasSuggested ? `<option value="">Selecciona una clase?</option>` : ""}
                      ${courseOptions}
                    </select>${note}`
                  : `<span class="small mute">Crea un curso primero para asignar.</span>`}
              </td>
              <td>
                <button type="button" class="btn sm" data-assign="${p.studentId}" ${courses.length ? "" : "disabled"}>Asignar</button>
              </td>
            </tr>`;
          }).join("")}
        </tbody>
      </table></div>`
    : `<div class="empty" style="padding:1.2rem 1rem">No hay alumnos pendientes por asignar.</div>`;

  root.innerHTML = `<div class="head"><div style="display:flex;align-items:center;gap:.8rem"><div id="bear" class="tutor-bear"></div><div><h1>Mis cursos</h1><p>Crea cursos por nivel, comparte su código y asigna alumnos que completaron la prueba.</p></div></div>
    <div class="actions"><button class="btn" id="new" type="button">+ Nuevo curso</button></div></div>

  <section class="card" style="margin-bottom:1.2rem" aria-labelledby="pending-title">
    <h2 id="pending-title">Alumnos por asignar <span class="pill ${pending.length ? "warn" : "gray"}">${pending.length}</span></h2>
    <p class="mute small" style="margin:-.35rem 0 .8rem">Estudiantes que ya hicieron la prueba de nivel y aún no tienen clase.</p>
    ${pendingHtml}
  </section>

  ${courses.length ? `<div class="grid g2">${courses.map((c) => `<article class="card course-card">
      <div class="course-strip ${LEVEL_STRIP[c.level] || "strip-mid"}">
        <span class="course-strip-label">Nivel ${esc(c.levelLabel || "Bajo")}</span>
      </div>
      <div style="padding-top:.2rem">
        <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:.6rem;flex-wrap:wrap">
          <h2>${esc(c.title)}</h2>
        </div>
        <p class="mute small" style="min-height:2.2em;margin-top:.35rem">${esc(c.description || "Sin descripción")}</p>
        <div class="course-code-box">
          <span class="mute small">Código del curso</span>
          <div class="course-code-row">
            <code class="mono course-code">${esc(c.joinCode)}</code>
            <button class="btn ghost sm" type="button" data-copy="${esc(c.joinCode)}">Copiar</button>
          </div>
        </div>
        <div class="course-level-row">
          <label class="small mute" for="lvl-${c.id}">Nivel del curso</label>
          <select id="lvl-${c.id}" class="course-lvl-sel" data-course-level="${c.id}" aria-label="Nivel de ${esc(c.title)}">
            ${LEVELS.map(([val, lbl]) => `<option value="${val}" ${c.level === val ? "selected" : ""}>${lbl}</option>`).join("")}
          </select>
        </div>
        <div class="actions" style="margin-top:.9rem">
          <a class="btn" data-sound="panel" href="#/docente/curso/${c.id}">Ver panel del grupo</a>
        </div>
      </div>
    </article>`).join("")}</div>`
    : `<div class="card empty"><h2>Aún no tienes cursos</h2>Crea tu primer curso para obtener un código que tus estudiantes usarán para unirse.<div style="margin-top:1rem"><button class="btn" id="new2" type="button">Crear mi primer curso</button></div></div>`}

  <dialog id="dlg" aria-labelledby="dlg-t"><form id="cf" method="dialog" novalidate><h2 id="dlg-t">Nuevo curso</h2>
    <div class="field"><label for="c-title">Nombre del curso</label><input id="c-title" type="text" maxlength="150" placeholder="Programación I — Grupo B" required></div>
    <div class="field"><label for="c-level">Nivel del curso</label>
      <select id="c-level">
        ${LEVELS.map(([val, lbl]) => `<option value="${val}">${lbl}</option>`).join("")}
      </select>
      <span class="hint">Se usa para sugerir este curso según el resultado de la prueba de nivel.</span>
    </div>
    <div class="field"><label for="c-desc">Descripción (opcional)</label><input id="c-desc" type="text" maxlength="400"></div>
    <details class="adv"><summary>Configuración adaptativa avanzada</summary><div class="cfg">${CFG.map(([k, l, v, mn, mx, st]) => `<div class="field" style="margin:0"><label for="cfg-${k}">${l}</label><input id="cfg-${k}" type="number" value="${v}" min="${mn}" max="${mx}" step="${st}"></div>`).join("")}</div></details>
    <p class="mute small">El curso se crea con la ruta de 6 temas y 18 ejercicios de JavaScript.</p>
    <div class="err" id="cerr" role="alert"></div>
    <div class="actions"><button class="btn ghost" type="button" id="cancel">Cancelar</button><button class="btn" type="submit" id="create">Crear curso</button></div></form></dialog>`;

  const bearEl = $("#bear", root); if (bearEl) mountBear(bearEl, { size: 78 });
  root.querySelectorAll('[data-sound="panel"]').forEach((el) => el.addEventListener("click", () => playClickSound()));
  const dlg = $("#dlg", root);
  const open = () => { $("#cerr", root).textContent = ""; dlg.showModal(); $("#c-title", root).focus(); };
  ["#new", "#new2"].forEach((s) => { const b = $(s, root); if (b) b.onclick = open; });
  $("#cancel", root).onclick = () => dlg.close();
  root.querySelectorAll("[data-copy]").forEach((b) => (b.onclick = () => copyText(b.dataset.copy)));

  // Cambiar nivel de un curso ya creado
  root.querySelectorAll("[data-course-level]").forEach((sel) => {
    sel.addEventListener("change", async () => {
      const courseId = Number(sel.dataset.courseLevel);
      const level = sel.value;
      sel.disabled = true;
      try {
        const updated = await api.updateCourseLevel(courseId, level);
        toast(`Nivel actualizado a ${updated.levelLabel}`);
        await render(root);
      } catch (e) {
        toast(e instanceof ApiError ? e.message : "No se pudo cambiar el nivel.", "bad");
        sel.disabled = false;
      }
    });
  });

  // Asignar alumno pendiente a la clase elegida
  root.querySelectorAll("[data-assign]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const studentId = Number(btn.dataset.assign);
      const sel = root.querySelector(`[data-sel-student="${studentId}"]`);
      const courseId = sel ? Number(sel.value) : 0;
      if (!courseId) {
        toast("Selecciona una clase para asignar al alumno.", "bad");
        return;
      }
      btn.disabled = true;
      try {
        await api.assignStudent(courseId, studentId);
        toast("Alumno asignado correctamente");
        await render(root);
      } catch (e) {
        toast(e instanceof ApiError ? e.message : "No se pudo asignar al alumno.", "bad");
        btn.disabled = false;
      }
    });
  });

  $("#cf", root).addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const err = $("#cerr", root), btn = $("#create", root);
    const title = $("#c-title", root).value.trim();
    if (!title) { err.textContent = "Escribe el nombre del curso."; return; }
    const level = $("#c-level", root).value;
    const adaptiveConfig = {};
    for (const [k, , , mn, mx] of CFG) {
      const v = Number($(`#cfg-${k}`, root).value);
      if (!Number.isFinite(v) || v < mn || v > mx) { err.textContent = "Revisa la configuración adaptativa: hay un valor fuera de rango."; return; }
      adaptiveConfig[k] = v;
    }
    btn.disabled = true; err.textContent = "";
    try {
      const c = await api.createCourse({ title, description: $("#c-desc", root).value.trim() || null, level, adaptiveConfig });
      dlg.close();
      await refreshCourses();
      toast(`Curso creado (${c.levelLabel}). Código: ${c.joinCode}`);
      go(`/docente/curso/${c.id}`);
    } catch (e) { err.textContent = e instanceof ApiError ? e.message : "No se pudo crear el curso."; }
    finally { btn.disabled = false; }
  });
}
