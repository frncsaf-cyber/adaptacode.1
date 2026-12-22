// Prueba de nivel (una sola vez para alumnos sin clase): 10 preguntas calificadas en backend.
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { go } from "../main.js";
import { $, esc, toast } from "../ui.js";

const DIFF_LABEL = { EASY: "Fácil", MEDIUM: "Media", HARD: "Difícil" };
const DIFF_CLS = { EASY: "ok", MEDIUM: "warn", HARD: "bad" };

export default async function render(root) {
  let questions;
  try {
    questions = await api.placementQuestions();
  } catch (e) {
    if (e instanceof ApiError && e.code === "PLACEMENT_ALREADY_COMPLETED") {
      state.placement = await api.placementStatus();
      return go("/espera");
    }
    if (e instanceof ApiError && e.code === "ALREADY_ENROLLED") {
      return go("/inicio");
    }
    throw e;
  }

  let idx = 0;
  const answers = new Map(); // questionId -> selectedOption

  function draw() {
    const q = questions[idx];
    const total = questions.length;
    const selected = answers.get(q.id);
    const doneCount = answers.size;
    const pctDone = Math.round(((idx + 1) / total) * 100);
    const diffLabel = DIFF_LABEL[q.difficulty] || q.difficulty;
    const diffCls = DIFF_CLS[q.difficulty] || "gray";

    root.innerHTML = `
      <div class="quiz-wrap">
        <div class="head" style="margin-bottom:.9rem">
          <div>
            <h1>Prueba de nivel</h1>
            <p>Responde estas ${total} preguntas para conocer tu nivel inicial. Solo se realiza una vez.</p>
          </div>
          <a class="topbar-link-dark small" href="#/unirse">¿Ya tienes código de clase?</a>
        </div>

        <div class="card quiz-card">
          <div class="quiz-meta">
            <span class="small mute"><b>Pregunta ${idx + 1}</b> de ${total} · ${doneCount} respondidas</span>
            <span class="pill ${diffCls}">${esc(diffLabel)}</span>
          </div>
          <div class="bar quiz-bar" role="progressbar" aria-valuenow="${idx + 1}" aria-valuemin="1" aria-valuemax="${total}">
            <i style="width:${pctDone}%"></i>
          </div>

          <h2 class="quiz-prompt">${esc(q.prompt)}</h2>
          ${q.codeSnippet ? `<pre class="quiz-code"><code>${esc(q.codeSnippet)}</code></pre>` : ""}

          <div class="quiz-options" role="radiogroup" aria-label="Opciones de respuesta">
            ${q.options.map((opt) => {
              const isSel = selected === opt;
              return `<button type="button" class="quiz-opt ${isSel ? "selected" : ""}" data-opt="${esc(opt)}" aria-pressed="${isSel}">
                <span class="quiz-opt-dot" aria-hidden="true">${isSel ? "●" : ""}</span>
                <span class="mono">${esc(opt)}</span>
              </button>`;
            }).join("")}
          </div>

          <div class="err" id="perr" role="alert"></div>

          <div class="quiz-nav">
            <button type="button" class="btn ghost" id="prev" ${idx === 0 ? "disabled" : ""}>Anterior</button>
            <div class="quiz-dots" aria-hidden="true">
              ${questions.map((item, i) => `<button type="button" class="qdot ${i === idx ? "cur" : ""} ${answers.has(item.id) ? "ans" : ""}" data-jump="${i}" title="Pregunta ${i + 1}"></button>`).join("")}
            </div>
            ${idx < total - 1
              ? `<button type="button" class="btn" id="next">Siguiente</button>`
              : `<button type="button" class="btn" id="finish">Finalizar prueba</button>`}
          </div>
        </div>
      </div>`;

    root.querySelectorAll("[data-opt]").forEach((btn) => {
      btn.onclick = () => {
        answers.set(q.id, btn.dataset.opt);
        draw();
      };
    });
    root.querySelectorAll("[data-jump]").forEach((btn) => {
      btn.onclick = () => {
        idx = Number(btn.dataset.jump);
        draw();
      };
    });

    const prev = $("#prev", root);
    if (prev) prev.onclick = () => { if (idx > 0) { idx--; draw(); } };

    const next = $("#next", root);
    if (next) next.onclick = () => {
      if (!answers.has(q.id)) {
        $("#perr", root).textContent = "Elige una opción para continuar.";
        return;
      }
      idx++;
      draw();
    };

    const finish = $("#finish", root);
    if (finish) finish.onclick = async () => {
      const err = $("#perr", root);
      if (answers.size < total) {
        const missing = questions.findIndex((item) => !answers.has(item.id));
        err.textContent = `Te faltan ${total - answers.size} pregunta(s) por responder.`;
        if (missing >= 0) { idx = missing; draw(); $("#perr", root).textContent = "Responde esta pregunta para finalizar la prueba."; }
        return;
      }
      finish.disabled = true;
      err.textContent = "";
      try {
        const payload = questions.map((item) => ({ questionId: item.id, selectedOption: answers.get(item.id) }));
        const res = await api.submitPlacement(payload);
        state.placement = { enrolled: false, completed: true, ...res };
        toast(`Prueba completada. Nivel: ${res.levelLabel}`);
        go("/espera");
      } catch (e) {
        err.textContent = e instanceof ApiError ? e.message : "No se pudo enviar la prueba.";
        finish.disabled = false;
      }
    };
  }

  draw();
}
