// Ruta de aprendizaje: temas en orden y siguiente ejercicio recomendado.
import { api } from "../api.js";
import { state } from "../state.js";
import { esc, pct, playClickSound } from "../ui.js";

export default async function render(root) {
  const rm = await api.roadmap(state.courseId);
  const rec = rm.recommendation;
  const recId = rec && rec.exerciseId;

  const nextCard = (!rec || rec.kind === "DONE")
    ? `<div class="callout"><b>¡Ruta completada!</b><p class="mute" style="margin-top:.2rem">${esc(rec?.reason || "Ya resolviste todos los ejercicios.")}</p></div>`
    : `<div class="callout ${rec.kind === "REVIEW" ? "warn" : ""}">
        <div class="small mute" style="font-weight:700;text-transform:uppercase;letter-spacing:.05em">${rec.kind === "REVIEW" ? "Repaso sugerido" : "Siguiente ejercicio"}</div>
        <b style="font-size:1.1rem;display:block;margin:.25rem 0 .2rem">${esc(rec.exerciseTitle)}</b>
        <p class="mute" style="margin:0">${esc(rec.reason)}</p>
        <div style="margin-top:.8rem"><a class="btn" id="rec-cta" href="#/ejercicio/${rec.exerciseId}">${rec.kind === "REVIEW" ? "Repasar ahora" : "Continuar"}</a></div>
      </div>`;

  const nodes = rm.topics.map((t, i) => {
    const dot = t.done ? "done" : t.unlocked ? "cur" : "";
    const status = t.done ? "Completado" : t.unlocked ? "Disponible" : "Bloqueado";
    const statusCls = t.done ? "ok" : t.unlocked ? "" : "gray";

    const chips = t.exercises.map((e) => {
      if (!t.unlocked) return `<span class="chip mute" aria-disabled="true">${esc(e.title)}</span>`;
      const isRec = e.id === recId;
      const cls = `${e.solved ? "ok" : ""} ${isRec ? "rec" : ""}`.trim();
      return `<a class="chip ${cls}" href="#/ejercicio/${e.id}" ${isRec ? 'aria-label="Siguiente: ' + esc(e.title) + '"' : ""}>${e.solved ? "✓ " : ""}${esc(e.title)}${isRec ? ' <span class="small" style="font-weight:700">(siguiente)</span>' : ""}</a>`;
    }).join("");

    return `<div class="node">
      <div class="dot ${dot}" aria-hidden="true">${t.done ? "✓" : i + 1}</div>
      <div style="min-width:0">
        <div style="display:flex;align-items:center;gap:.5rem;flex-wrap:wrap">
          <h3 style="margin:0">${esc(t.title)}</h3>
          <span class="pill ${statusCls}">${status}</span>
        </div>
        <div class="mute small" style="margin:.25rem 0 .6rem">${t.solvedCount} de ${t.totalCount} ejercicios resueltos · ${pct(t.mastery)} de dominio</div>
        <div class="chips">${chips}</div>
      </div>
    </div>`;
  }).join("");

  root.innerHTML = `
  <div class="head">
    <div>
      <h1>Mi ruta</h1>
      <p>${esc(rm.courseTitle)}</p>
    </div>
  </div>

  <div class="grid" style="gap:1rem;max-width:980px">
    <div class="card">
      <h2>Tu siguiente paso</h2>
      ${nextCard}
    </div>

    <div class="card">
      <h2>Temas</h2>
      <p class="mute small" style="margin:-.2rem 0 1rem">Avanza en orden. Al completar un tema se desbloquea el siguiente.</p>
      <div class="path">${nodes || `<div class="empty"><h2>Este curso aún no tiene contenido</h2><p>Avisa a tu docente para que agregue temas y ejercicios.</p></div>`}</div>
    </div>

    <details class="card">
      <summary style="cursor:pointer;font-weight:700;color:var(--ink)">¿Cómo se elige el siguiente ejercicio?</summary>
      <div class="list small" style="margin-top:.8rem">
        <div class="item">Se desbloquea un tema cuando terminas el anterior.</div>
        <div class="item">Si te cuesta un tema, la plataforma te sugiere un repaso.</div>
        <div class="item">Si vas bien, te propone un ejercicio un poco más difícil.</div>
        <div class="item">Las pistas te ayudan, pero dan un poco menos de XP.</div>
      </div>
    </details>
  </div>`;
  const cta = root.querySelector("#rec-cta"); if (cta) cta.addEventListener("click", () => playClickSound());
}