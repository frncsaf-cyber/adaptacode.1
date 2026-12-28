// Reproductor de lección estilo Duolingo: 5 preguntas, 3 vidas, retroalimentación verde/roja.
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { refreshUser, go } from "../main.js";
import { $, esc, toast, playCorrectSound, playWrongSound } from "../ui.js";
import { BASE_VIDEOS, youtubeId } from "../video.js";

function heartsHtml(lives, maxLives) {
  let out = "";
  for (let i = 0; i < maxLives; i++) {
    out += `<span class="heart ${i < lives ? "on" : "off"}" aria-hidden="true">${i < lives ? "♥" : "♡"}</span>`;
  }
  return `<div class="hearts" role="img" aria-label="${lives} de ${maxLives} vidas">${out}<span class="small tab" style="margin-left:.25rem"><b>${lives}</b></span></div>`;
}

function buildStepTrace(slug, orderIndex) {
  if (slug === "while" && orderIndex === 2) {
    return {
      headers: ["Vuelta", "i", "i <= 3", "Imprime"],
      rows: [["1", "1", "true", "1"], ["2", "2", "true", "2"], ["3", "3", "true", "3"], ["4", "4", "false (sale)", "—"]],
    };
  }
  if (slug === "while" && orderIndex === 3) {
    return {
      headers: ["Vuelta", "i", "suma (después)", "i++"],
      rows: [["1", "1", "1", "2"], ["2", "2", "3", "3"], ["3", "3", "6", "4"], ["4", "4", "10", "5"], ["5", "5", "15", "6 (sale)"]],
    };
  }
  if (slug === "for" && orderIndex === 1) {
    return {
      headers: ["Vuelta", "i", "i < 4", "Entra"],
      rows: [["1", "0", "true", "Sí"], ["2", "1", "true", "Sí"], ["3", "2", "true", "Sí"], ["4", "3", "true", "Sí"], ["5", "4", "false", "No (termina)"]],
    };
  }
  if (slug === "for" && orderIndex === 3) {
    return {
      headers: ["Vuelta", "i", "r = r * i"],
      rows: [["inicio", "—", "1"], ["1", "2", "2"], ["2", "3", "6"], ["3", "4", "24"], ["4", "5", "120"]],
    };
  }
  if (slug === "for" && orderIndex === 5) {
    return {
      headers: ["Vuelta", "i", "i <= 6", "Imprime"],
      rows: [["1", "0", "true", "0"], ["2", "2", "true", "2"], ["3", "4", "true", "4"], ["4", "6", "true", "6"], ["5", "8", "false", "—"]],
    };
  }
  return null;
}

export default async function render(root, { id }) {
  const lessonId = Number(id);
  if (!lessonId) return go("/lecciones");

  let session;
  try {
    session = await api.startLesson(lessonId);
  } catch (e) {
    if (e instanceof ApiError && e.code === "LESSON_LOCKED") {
      toast(e.message, "bad");
      return go("/lecciones");
    }
    throw e;
  }

  const questions = session.questions;
  const maxLives = session.maxLives || 3;
  let lives = session.livesRemaining;
  let idx = session.currentIndex || 0;
  let correctCount = 0;
  let feedback = null; // respuesta devuelta por el backend tras contestar
  let finalState = null; // { status, xpAwarded, alreadyCompleted, totalXp, level, levelName, currentStreak }

  // Estado temporal de la respuesta actual del usuario
  let selectedChoice = "";
  let fillValue = "";
  let orderedLines = [];

  function resetInputForCurrent() {
    const q = questions[idx];
    selectedChoice = "";
    fillValue = "";
    orderedLines = q && q.type === "ORDER_LINES" ? [...q.options] : [];
  }
  resetInputForCurrent();

  function renderFinish() {
    const ok = finalState.status === "COMPLETED";
    const xpMsg = !ok
      ? "Perdiste tus 3 vidas. Repasa las explicaciones y vuelve a intentarlo."
      : finalState.alreadyCompleted
        ? "Lección repasada. Ya habías ganado el XP de esta lección."
        : `¡Ganaste +${finalState.xpAwarded} XP! Ahora tienes ${finalState.totalXp} XP (Nivel ${finalState.level} · ${esc(finalState.levelName)}).`;

    const videoId = youtubeId(session.videoUrl || BASE_VIDEOS[session.lessonSlug]);

    root.innerHTML = `
      <div class="quiz-wrap">
        <div class="card lesson-finish ${ok ? "ok" : "bad"}">
          <div class="finish-icon" aria-hidden="true">${ok ? "✓" : "✕"}</div>
          <h1>${ok ? "¡Lección completada!" : "Se acabaron tus vidas"}</h1>
          <p class="mute" style="margin:.45rem 0 1.2rem">${xpMsg}</p>
          <div class="grid g3" style="gap:.75rem;margin-bottom:1.2rem">
            <div class="mini-stat"><div class="k">Aciertos</div><div class="v tab">${correctCount} / ${questions.length}</div></div>
            <div class="mini-stat"><div class="k">Vidas</div><div class="v tab">${lives} / ${maxLives}</div></div>
            <div class="mini-stat"><div class="k">XP ganado</div><div class="v tab">${ok ? "+" + finalState.xpAwarded : "0"}</div></div>
          </div>
          ${videoId ? `<div class="lesson-video"><button type="button" class="btn ghost" id="video">Ver solución en video</button></div>` : ""}
          <div class="actions" style="justify-content:center">
            ${ok
              ? `<a class="btn" href="#/lecciones">Volver al camino</a><button type="button" class="btn ghost" id="retry">Repasar lección</button>`
              : `<button type="button" class="btn" id="retry">Reintentar lección</button><a class="btn ghost" href="#/lecciones">Volver al camino</a>`}
          </div>
        </div>
      </div>`;

    const videoBtn = $("#video", root);
    if (videoBtn) videoBtn.onclick = () => {
      videoBtn.parentElement.innerHTML = `<iframe src="https://www.youtube-nocookie.com/embed/${videoId}" title="Video de la solución" allow="encrypted-media; picture-in-picture; fullscreen" allowfullscreen referrerpolicy="strict-origin-when-cross-origin"></iframe>
        <a class="small" href="https://www.youtube.com/watch?v=${videoId}" target="_blank" rel="noopener">Abrir en YouTube</a>`;
    };
    const retry = $("#retry", root);
    if (retry) retry.onclick = () => render(root, { id: lessonId });
  }

  function drawQuestion() {
    if (finalState) return renderFinish();
    const q = questions[idx];
    const total = questions.length;
    const progressPct = Math.round(((idx + (feedback ? 1 : 0)) / total) * 100);
    const locked = !!feedback;

    let bodyHtml = "";
    if (q.type === "MULTIPLE_CHOICE") {
      bodyHtml = `<div class="quiz-options" role="radiogroup" aria-label="Opciones">
        ${q.options.map((opt) => {
          const isSel = selectedChoice === opt;
          return `<button type="button" class="quiz-opt ${isSel ? "selected" : ""}" data-opt="${esc(opt)}" ${locked ? "disabled" : ""} aria-pressed="${isSel}">
            <span class="quiz-opt-dot" aria-hidden="true">${isSel ? "●" : ""}</span>
            <span class="mono">${esc(opt)}</span>
          </button>`;
        }).join("")}
      </div>`;
    } else if (q.type === "FILL_BLANK") {
      const codeHtml = q.codeSnippet
        ? `<pre class="quiz-code"><code>${esc(q.codeSnippet).replace("___", `<span class="blank-slot">${fillValue ? esc(fillValue) : "___"}</span>`)}</code></pre>`
        : "";
      bodyHtml = `${codeHtml}
        <div class="field" style="margin-top:.8rem">
          <label for="fill-in">Escribe tu respuesta (o toca una ficha)</label>
          <input id="fill-in" type="text" class="mono" autocomplete="off" spellcheck="false" placeholder="Tu respuesta…" value="${esc(fillValue)}" ${locked ? "disabled" : ""}>
        </div>
        <div class="chip-bank" aria-label="Fichas de ayuda">
          ${q.options.map((chip) => `<button type="button" class="chip bank-chip ${fillValue === chip ? "on" : ""}" data-chip="${esc(chip)}" ${locked ? "disabled" : ""}>${esc(chip)}</button>`).join("")}
        </div>`;
    } else if (q.type === "ORDER_LINES") {
      bodyHtml = `<p class="small mute" style="margin-bottom:.6rem">Usa las flechas ↑ ↓ para colocar las líneas en el orden correcto.</p>
        <div class="order-list" role="list">
          ${orderedLines.map((line, i) => `<div class="order-item" role="listitem">
            <span class="order-num tab" aria-hidden="true">${i + 1}</span>
            <code class="order-code">${esc(line)}</code>
            <div class="order-btns">
              <button type="button" class="btn ghost sm" data-up="${i}" ${locked || i === 0 ? "disabled" : ""} aria-label="Subir línea ${i + 1}">↑</button>
              <button type="button" class="btn ghost sm" data-down="${i}" ${locked || i === orderedLines.length - 1 ? "disabled" : ""} aria-label="Bajar línea ${i + 1}">↓</button>
            </div>
          </div>`).join("")}
        </div>`;
    }

    const typeLabel = {
      MULTIPLE_CHOICE: "Opción múltiple",
      FILL_BLANK: "Completa el hueco",
      ORDER_LINES: "Ordena las líneas",
    }[q.type] || q.type;

    const expectedHtml = !feedback?.correct && feedback?.correctAnswerDisplay
      ? (q.type === "ORDER_LINES" || feedback.correctAnswerDisplay.includes("\n")
          ? `<div class="small" style="margin-top:.45rem">Respuesta esperada:</div><pre class="quiz-code expected-code"><code>${esc(feedback.correctAnswerDisplay)}</code></pre>`
          : `<p class="small" style="margin-top:.35rem">Respuesta esperada: <code class="mono">${esc(feedback.correctAnswerDisplay)}</code></p>`)
      : "";

    const trace = feedback ? buildStepTrace(session.lessonSlug, q.orderIndex) : null;
    const traceHtml = trace
      ? `<details class="trace-box"><summary>Ver paso a paso</summary><div class="scroll"><table class="trace-table"><thead><tr>${trace.headers.map((h) => `<th>${esc(h)}</th>`).join("")}</tr></thead><tbody>${trace.rows.map((r) => `<tr>${r.map((c) => `<td class="mono">${esc(c)}</td>`).join("")}</tr>`).join("")}</tbody></table></div></details>`
      : "";

    const feedbackHtml = feedback
      ? `<div class="lesson-feedback ${feedback.correct ? "ok" : "bad"}" role="status" aria-live="polite">
          <div style="flex:1;min-width:0">
            <b>${feedback.correct ? "¡Correcto!" : "Incorrecto"}</b>
            <p>${esc(feedback.explanation)}</p>
            ${expectedHtml}
            ${traceHtml}
          </div>
          <button type="button" class="btn ${feedback.correct ? "" : "danger"}" id="continue">
            ${feedback.attemptStatus === "COMPLETED"
              ? "Ver resultado"
              : feedback.attemptStatus === "FAILED"
                ? "Ver resumen"
                : "Siguiente"}
          </button>
        </div>`
      : "";

    root.innerHTML = `
      <div class="quiz-wrap">
        <div class="lesson-topbar">
          <a class="btn ghost sm" href="#/lecciones">← Salir</a>
          <div class="bar ok lesson-progress" role="progressbar" aria-valuenow="${progressPct}" aria-valuemin="0" aria-valuemax="100">
            <i style="width:${progressPct}%"></i>
          </div>
          ${heartsHtml(lives, maxLives)}
        </div>

        <div class="card quiz-card">
          <div class="quiz-meta">
            <span class="small mute"><b>${esc(session.lessonTitle)}</b> · Pregunta ${idx + 1} de ${total}</span>
            <span class="pill gray">${esc(typeLabel)}</span>
          </div>

          <h2 class="quiz-prompt">${esc(q.prompt)}</h2>
          ${q.type !== "FILL_BLANK" && q.codeSnippet ? `<pre class="quiz-code"><code>${esc(q.codeSnippet)}</code></pre>` : ""}

          ${bodyHtml}

          <div class="err" id="lerr" role="alert"></div>

          ${!feedback ? `<div class="actions" style="justify-content:flex-end">
            <button type="button" class="btn" id="check">Comprobar</button>
          </div>` : ""}
        </div>

        ${feedbackHtml}
      </div>`;

    if (!locked) {
      root.querySelectorAll("[data-opt]").forEach((btn) => {
        btn.onclick = () => { selectedChoice = btn.dataset.opt; drawQuestion(); };
      });
      const fillIn = $("#fill-in", root);
      if (fillIn) {
        fillIn.addEventListener("input", () => {
          fillValue = fillIn.value;
          const slot = $(".blank-slot", root);
          if (slot) slot.textContent = fillValue || "___";
          root.querySelectorAll("[data-chip]").forEach((c) => c.classList.toggle("on", c.dataset.chip === fillValue));
        });
        fillIn.addEventListener("keydown", (ev) => {
          if (ev.key === "Enter") { ev.preventDefault(); $("#check", root)?.click(); }
        });
      }
      root.querySelectorAll("[data-chip]").forEach((chip) => {
        chip.onclick = () => { fillValue = chip.dataset.chip; drawQuestion(); };
      });
      root.querySelectorAll("[data-up]").forEach((btn) => {
        btn.onclick = () => {
          const i = Number(btn.dataset.up);
          if (i > 0) { [orderedLines[i - 1], orderedLines[i]] = [orderedLines[i], orderedLines[i - 1]]; drawQuestion(); }
        };
      });
      root.querySelectorAll("[data-down]").forEach((btn) => {
        btn.onclick = () => {
          const i = Number(btn.dataset.down);
          if (i < orderedLines.length - 1) { [orderedLines[i + 1], orderedLines[i]] = [orderedLines[i], orderedLines[i + 1]]; drawQuestion(); }
        };
      });

      const check = $("#check", root);
      if (check) check.onclick = async () => {
        const err = $("#lerr", root);
        err.textContent = "";
        let payload;
        if (q.type === "MULTIPLE_CHOICE") {
          if (!selectedChoice) { err.textContent = "Selecciona una opción."; return; }
          payload = { questionId: q.id, answerText: selectedChoice };
        } else if (q.type === "FILL_BLANK") {
          if (!fillValue.trim()) { err.textContent = "Escribe o elige una respuesta."; return; }
          payload = { questionId: q.id, answerText: fillValue };
        } else {
          payload = { questionId: q.id, answerLines: orderedLines };
        }
        check.disabled = true;
        try {
          const res = await api.answerLesson(lessonId, session.attemptId, payload);
          lives = res.livesRemaining;
          correctCount = res.correctCount;
          feedback = res;
          if (res.correct) playCorrectSound(); else playWrongSound();
          if (res.attemptStatus === "COMPLETED" && state.user) {
            refreshUser({
              ...state.user,
              xp: res.totalXp,
              level: res.level,
              levelName: res.levelName,
              currentStreak: res.currentStreak,
            });
          }
          drawQuestion();
        } catch (e) {
          err.textContent = e instanceof ApiError ? e.message : "No se pudo comprobar tu respuesta.";
          check.disabled = false;
        }
      };
    } else {
      const cont = $("#continue", root);
      if (cont) cont.onclick = () => {
        if (feedback.attemptStatus === "COMPLETED" || feedback.attemptStatus === "FAILED") {
          finalState = {
            status: feedback.attemptStatus,
            xpAwarded: feedback.xpAwarded,
            alreadyCompleted: feedback.alreadyCompleted,
            totalXp: feedback.totalXp,
            level: feedback.level,
            levelName: feedback.levelName,
            currentStreak: feedback.currentStreak,
          };
          feedback = null;
          renderFinish();
        } else {
          idx = feedback.currentIndex;
          feedback = null;
          resetInputForCurrent();
          drawQuestion();
        }
      };
    }
  }

  drawQuestion();
}
