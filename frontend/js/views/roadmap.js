// Ruta de aprendizaje: temas en orden, estado de cada ejercicio y repaso sugerido.
import { api } from "../api.js";
import { state } from "../state.js";
import { esc, pct, dots } from "../ui.js";

export default async function render(root) {
  const rm = await api.roadmap(state.courseId);
  const rec = rm.recommendation;
  const recId = rec && rec.exerciseId;
  const nodes = rm.topics.map((t, i) => {
    const review = rec && rec.kind === "REVIEW" && rec.topicSlug === t.slug;
    const dot = t.done ? "done" : t.unlocked ? "cur" : "";
    const reviewNode = review
      ? `<div class="node"><div class="dot rev" aria-hidden="true">↺</div><div><h3>Repaso sugerido</h3><p class="mute small" style="margin:.2rem 0 .5rem">${esc(rec.reason)}</p>
         <div class="chips"><a class="chip rec" href="#/ejercicio/${rec.exerciseId}">${esc(rec.exerciseTitle)}</a></div></div></div>` : "";
    const chips = t.exercises.map((e) => t.unlocked
      ? `<a class="chip ${e.solved ? "ok" : ""} ${e.id === recId ? "rec" : ""}" href="#/ejercicio/${e.id}" title="Dificultad ${e.difficulty} de 3">${e.solved ? "✓ " : ""}${esc(e.title)} <span class="mute" aria-hidden="true">${dots(e.difficulty)}</span></a>`
      : `<span class="chip mute">${esc(e.title)}</span>`).join("");
    return reviewNode + `<div class="node"><div class="dot ${dot}" aria-hidden="true">${t.done ? "✓" : i + 1}</div><div style="min-width:0">
      <h3>${esc(t.title)} <span class="pill ${t.done ? "ok" : t.unlocked ? "" : "gray"}">${t.done ? "Completado" : t.unlocked ? "En curso" : "Bloqueado"}</span></h3>
      <div class="mute small" style="margin:.2rem 0 .5rem">${t.solvedCount}/${t.totalCount} ejercicios · dominio ${pct(t.mastery)}</div><div class="chips">${chips}</div></div></div>`;
  }).join("");

  root.innerHTML = `<div class="head"><div><h1>Mi ruta de aprendizaje</h1><p>${esc(rm.courseTitle)} · se ajusta con cada intento</p></div><span class="pill">Modo adaptativo activo</span></div>
  <div class="grid g2" style="align-items:start"><div class="card"><div class="path">${nodes || `<div class="empty"><h2>Este curso aún no tiene contenido</h2>Avisa a tu docente para que agregue temas y ejercicios.</div>`}</div></div>
  <div class="card"><h2>Cómo se adapta</h2><div class="list small">
    <div class="item">Un tema se desbloquea al resolver todos los ejercicios del anterior.</div>
    <div class="item">Si fallas más de la mitad de tus últimos intentos en el tema actual, se sugiere un <b>repaso</b> del tema previo.</div>
    <div class="item">Si aciertas casi todo, se sugiere el ejercicio <b>más difícil</b> pendiente.</div>
    <div class="item">Usar pistas reduce un poco los XP del ejercicio.</div></div></div></div>`;
}
