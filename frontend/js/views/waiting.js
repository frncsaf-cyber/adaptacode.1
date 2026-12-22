// Pantalla de espera después de la prueba de nivel, con opción de unirse mediante código de clase.
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { refreshCourses, loadPlacementStatus, go } from "../main.js";
import { $, esc, toast } from "../ui.js";

const LEVEL_CLS = { LOW: "warn", MEDIUM: "ok", HIGH: "ok" };

export default async function render(root) {
  const status = await loadPlacementStatus();
  if (status && status.enrolled) {
    await refreshCourses();
    return go("/inicio");
  }
  if (!status || !status.completed) {
    return go("/prueba-nivel");
  }

  const lvlCls = LEVEL_CLS[status.level] || "";

  root.innerHTML = `
    <div class="waiting-wrap">
      <div class="card waiting-card">
        <span class="pill ${lvlCls}" style="margin-bottom:.6rem">Nivel ${esc(status.levelLabel)}</span>
        <h1>Esperando a que tu profesor te asigne</h1>
        <p class="mute" style="margin:.45rem 0 1.2rem">
          Ya completaste tu prueba de nivel. Tu docente podrá asignarte al curso adecuado para ti.
        </p>

        <div class="grid g2" style="gap:.75rem;margin-bottom:1.2rem">
          <div class="mini-stat">
            <div class="k">Aciertos</div>
            <div class="v tab">${status.score} / ${status.totalQuestions}</div>
            <div class="d">Prueba inicial</div>
          </div>
          <div class="mini-stat">
            <div class="k">Nivel asignado</div>
            <div class="v">${esc(status.levelLabel)}</div>
            <div class="d">Sugerido para tu clase</div>
          </div>
        </div>

        <button type="button" class="btn ghost block" id="check-assign" style="margin-bottom:1.2rem">
          Verificar si ya me asignaron
        </button>

        <div class="waiting-divider"><span>o si ya tienes un código de clase</span></div>

        <form id="joinf" novalidate style="margin-top:.9rem">
          <div class="field">
            <label for="code">Código del curso</label>
            <input id="code" type="text" autocomplete="off" autocapitalize="characters" maxlength="16" placeholder="AC-XXXXXX">
          </div>
          <div class="err" id="jerr" role="alert"></div>
          <button class="btn block" type="submit" id="jbtn">Unirme con código</button>
        </form>
      </div>
    </div>`;

  $("#check-assign", root).onclick = async () => {
    const btn = $("#check-assign", root);
    btn.disabled = true;
    try {
      await refreshCourses();
      if (state.courseId) {
        toast("¡Ya fuiste asignado a una clase!");
        go("/inicio");
      } else {
        toast("Aún no tienes una clase asignada. Intenta más tarde.");
      }
    } catch (_) {
      toast("No se pudo verificar en este momento.", "bad");
    } finally {
      btn.disabled = false;
    }
  };

  $("#joinf", root).addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const code = $("#code", root).value.trim();
    const err = $("#jerr", root);
    const btn = $("#jbtn", root);
    err.textContent = "";
    if (!code) { err.textContent = "Escribe el código del curso."; return; }
    btn.disabled = true;
    try {
      const c = await api.joinCourse(code);
      await refreshCourses(c.id);
      toast(`Te uniste a ${c.title}`);
      go("/inicio");
    } catch (e) {
      err.textContent = e instanceof ApiError ? e.message : "No se pudo unir al curso.";
    } finally {
      btn.disabled = false;
    }
  });
}
