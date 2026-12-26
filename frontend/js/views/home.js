// Inicio del estudiante: resumen simple y siguiente paso recomendado.
import { api } from "../api.js";
import { state } from "../state.js";
import { refreshUser } from "../main.js";
import { $, esc, pct, bar, playClickSound } from "../ui.js";
import { mountBear } from "../mascot.js";

export function recommendationCard(rec) {
  if (!rec || rec.kind === "DONE") {
    return `<div class="callout"><b>¡Terminaste la ruta!</b><p class="mute" style="margin-top:.25rem">${esc(rec?.reason || "Resolviste todos los ejercicios del curso.")}</p>
      <div style="margin-top:.8rem"><a class="btn ghost" href="#/ruta">Ver mi ruta</a></div></div>`;
  }
  const label = { REVIEW: "Te conviene repasar", UP: "Listo para subir de nivel", NEXT: "Sigue con este ejercicio" }[rec.kind] || "Sigue con este ejercicio";
  const cls = rec.kind === "REVIEW" ? "warn" : "";
  const btn = rec.kind === "REVIEW" ? "Repasar ahora" : "Empezar ejercicio";
  return `<div class="callout ${cls}">
    <div class="small mute">${label}</div>
    <b style="font-size:1.15rem;margin:.25rem 0 .2rem">${esc(rec.exerciseTitle)}</b>
    <p class="mute" style="margin-top:.2rem">${esc(rec.reason)}</p>
    <div style="margin-top:.9rem"><a class="btn" id="rec-cta" href="#/ejercicio/${rec.exerciseId}">${btn}</a></div>
  </div>`;
}

export default async function render(root) {
  const cid = state.courseId;
  const [rm, pg, me] = await Promise.all([api.roadmap(cid), api.progress(cid), api.me()]);
  refreshUser(me);
  const acc = pg.rollingAccuracy.length ? pg.rollingAccuracy[pg.rollingAccuracy.length - 1] : null;
  const done = pg.totalExercises ? Math.round((pg.solvedCount / pg.totalExercises) * 100) : 0;

  root.innerHTML = `
  <div class="head"><div><h1>Hola, ${esc(me.fullName.split(" ")[0])}</h1><p>${esc(rm.courseTitle)}</p></div></div>

  <section class="std-hero" aria-label="Tu siguiente paso">
    <div id="bear" class="std-bear"></div>
    ${recommendationCard(rm.recommendation)}
  </section>

  <div class="std-cifras">
    <div><span>Nivel</span><b>${me.level}</b><small>${esc(me.levelName)}</small></div>
    <div><span>Racha</span><b>${me.currentStreak}</b><small>${me.currentStreak === 1 ? "día" : "días"}</small></div>
    <div><span>Precisión</span><b>${pct(acc)}</b><small>reciente</small></div>
    <div><span>Avance</span><b>${done}%</b><small>${pg.solvedCount} de ${pg.totalExercises} ejercicios</small></div>
  </div>

  <h2 class="std-h">Tu camino <a class="small" href="#/ruta">Ver ruta completa</a></h2>
  <ol class="std-camino">
    ${rm.topics.map((t, i) => `<li class="${t.done ? "done" : t.unlocked ? "open" : "locked"}">
      <span class="std-nodo" aria-hidden="true">${t.done ? "✓" : i + 1}</span>
      <div><b>${esc(t.title)}</b><div class="mute small">${t.done ? "Completado" : t.unlocked ? "Disponible" : "Bloqueado"} · ${t.solvedCount} de ${t.totalCount}</div>${bar(t.mastery)}</div>
    </li>`).join("")}
  </ol>`;
  mountBear($("#bear", root), { size: 120 });
}
