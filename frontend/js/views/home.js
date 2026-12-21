// Inicio del estudiante: resumen simple y siguiente paso recomendado.
import { api } from "../api.js";
import { state } from "../state.js";
import { refreshUser } from "../main.js";
import { esc, pct, bar } from "../ui.js";

export function recommendationCard(rec) {
  if (!rec || rec.kind === "DONE") {
    return `<div class="callout"><b>¡Terminaste la ruta!</b><p class="mute" style="margin-top:.25rem">${esc(rec?.reason || "Resolviste todos los ejercicios del curso.")}</p>
      <div style="margin-top:.8rem"><a class="btn ghost" href="#/ruta">Ver mi ruta</a></div></div>`;
  }
  const label = { REVIEW: "Te conviene repasar", UP: "Listo para subir de nivel", NEXT: "Sigue con este ejercicio" }[rec.kind] || "Sigue con este ejercicio";
  const cls = rec.kind === "REVIEW" ? "warn" : "";
  const btn = rec.kind === "REVIEW" ? "Repasar ahora" : "Empezar ejercicio";
  return `<div class="callout ${cls}">
    <div class="small mute" style="font-weight:700;text-transform:uppercase;letter-spacing:.05em">${label}</div>
    <b style="font-size:1.15rem;margin:.25rem 0 .2rem">${esc(rec.exerciseTitle)}</b>
    <p class="mute" style="margin-top:.2rem">${esc(rec.reason)}</p>
    <div style="margin-top:.9rem"><a class="btn" href="#/ejercicio/${rec.exerciseId}">${btn}</a></div>
  </div>`;
}

export default async function render(root) {
  const cid = state.courseId;
  const [rm, pg, me] = await Promise.all([api.roadmap(cid), api.progress(cid), api.me()]);
  refreshUser(me);
  const acc = pg.rollingAccuracy.length ? pg.rollingAccuracy[pg.rollingAccuracy.length - 1] : null;
  const done = pg.totalExercises ? Math.round((pg.solvedCount / pg.totalExercises) * 100) : 0;

  root.innerHTML = `
  <div class="head">
    <div>
      <h1>Hola, ${esc(me.fullName.split(" ")[0])}</h1>
      <p>${esc(rm.courseTitle)}</p>
    </div>
  </div>

  <div class="grid g2" style="margin-bottom:1rem">
    <div class="card">
      <h2>Tu siguiente paso</h2>
      ${recommendationCard(rm.recommendation)}
    </div>

    <div class="card">
      <h2>Tu progreso</h2>
      <div class="grid" style="gap:.9rem">
        <div>
          <div style="display:flex;justify-content:space-between;gap:1rem;margin-bottom:.35rem">
            <span class="mute small">Avance del curso</span>
            <b class="small">${pg.solvedCount} de ${pg.totalExercises} ejercicios</b>
          </div>
          ${bar(done / 100)}
        </div>
        <div class="grid g3" style="gap:.75rem">
          <div class="mini-stat"><div class="k">Nivel</div><div class="v">${me.level}</div><div class="d">${esc(me.levelName)}</div></div>
          <div class="mini-stat"><div class="k">Racha</div><div class="v">${me.currentStreak}</div><div class="d">${me.currentStreak === 1 ? "día" : "días"}</div></div>
          <div class="mini-stat"><div class="k">Precisión</div><div class="v">${pct(acc)}</div><div class="d">reciente</div></div>
        </div>
        <p class="mute small" style="margin:0">La plataforma elige tu siguiente ejercicio según cómo te vaya.</p>
      </div>
    </div>
  </div>

  <div class="card">
    <h2>Temas del curso <a class="small" href="#/ruta">Ver ruta completa</a></h2>
    <div class="list">
      ${rm.topics.map((t) => `
        <div class="item ${t.unlocked ? "" : "locked"}">
          <div style="min-width:0;flex:1">
            <b>${esc(t.title)}</b>
            <div class="mute small">${t.solvedCount} de ${t.totalCount} ejercicios resueltos</div>
          </div>
          <div style="width:120px">${bar(t.mastery)}</div>
          <span class="pill ${t.done ? "ok" : t.unlocked ? "" : "gray"}">${t.done ? "Completado" : t.unlocked ? "Disponible" : "Bloqueado"}</span>
        </div>`).join("")}
    </div>
  </div>`;
}
