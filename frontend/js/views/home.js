// Inicio del estudiante: resumen, recomendación del motor adaptativo y avance por tema.
import { api } from "../api.js";
import { state } from "../state.js";
import { refreshUser } from "../main.js";
import { esc, pct, bar } from "../ui.js";

export function recommendationCard(rec) {
  if (!rec || rec.kind === "DONE") {
    return `<div class="callout"><b>Completaste toda la ruta.</b>${esc(rec?.reason || "Resolviste todos los ejercicios del curso.")} Puedes repetir los que más te costaron desde la ruta.</div>`;
  }
  const title = { REVIEW: "Repaso sugerido", UP: "Subimos la dificultad", NEXT: "Siguiente paso" }[rec.kind] || "Siguiente paso";
  const cls = rec.kind === "REVIEW" ? "warn" : "";
  return `<div class="callout ${cls}"><b>${title}: ${esc(rec.exerciseTitle)}</b>${esc(rec.reason)}
    <div style="margin-top:.7rem"><a class="btn" href="#/ejercicio/${rec.exerciseId}">${rec.kind === "REVIEW" ? "Repasar ahora" : "Continuar"}</a></div></div>`;
}

export default async function render(root) {
  const cid = state.courseId;
  const [rm, pg, me] = await Promise.all([api.roadmap(cid), api.progress(cid), api.me()]);
  refreshUser(me);
  const acc = pg.rollingAccuracy.length ? pg.rollingAccuracy[pg.rollingAccuracy.length - 1] : null;
  const nextLevelXp = 150 - (me.xp % 150);
  root.innerHTML = `<div class="head"><div><h1>Hola, ${esc(me.fullName.split(" ")[0])}</h1><p>${esc(rm.courseTitle)} · ${me.currentStreak} ${me.currentStreak === 1 ? "día" : "días"} de racha</p></div></div>
  <div class="grid g4" style="margin-bottom:1rem">
    <div class="card stat"><div class="k">Nivel</div><div class="v">${me.level} · ${esc(me.levelName)}</div><div class="d">${nextLevelXp} XP para el siguiente</div></div>
    <div class="card stat"><div class="k">Resueltos</div><div class="v tab">${pg.solvedCount} / ${pg.totalExercises}</div><div class="d">ejercicios de la ruta</div></div>
    <div class="card stat"><div class="k">Precisión reciente</div><div class="v tab">${pct(acc)}</div><div class="d">últimos 5 intentos</div></div>
    <div class="card stat"><div class="k">Intentos</div><div class="v tab">${pg.totalAttempts}</div><div class="d">registrados</div></div>
  </div>
  <div class="grid g2">
    <div class="card"><h2>Recomendado para ti</h2>${recommendationCard(rm.recommendation)}</div>
    <div class="card"><h2>Avance por tema <a class="small" href="#/ruta">Ver ruta</a></h2><div class="list">
      ${rm.topics.map((t) => `<div class="item ${t.unlocked ? "" : "locked"}"><div style="min-width:0;flex:1"><b>${esc(t.title)}</b><div class="mute small">${t.solvedCount} de ${t.totalCount} resueltos</div></div>
        <div style="width:90px">${bar(t.mastery)}</div><span class="pill ${t.done ? "ok" : t.unlocked ? "" : "gray"}">${t.done ? "Listo" : t.unlocked ? "Activo" : "Bloqueado"}</span></div>`).join("")}
    </div></div>
  </div>`;
}
