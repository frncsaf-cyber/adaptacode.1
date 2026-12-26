// Camino de lecciones estilo Duolingo: 6 temas en orden, desbloqueados secuencialmente.
import { api } from "../api.js";
import { esc, playClickSound } from "../ui.js";

export default async function render(root) {
  const lessons = await api.lessons();
  const completedCount = lessons.filter((l) => l.completed).length;
  const totalXpEarned = lessons.reduce((acc, l) => acc + (l.xpEarned || 0), 0);
  const progressPct = lessons.length ? Math.round((completedCount / lessons.length) * 100) : 0;

  root.innerHTML = `
    <div class="head">
      <div>
        <h1>Lecciones</h1>
        <p>Avanza en orden por los 6 temas. Cada lección tiene 5 preguntas y 3 vidas.</p>
      </div>
      <div class="actions">
        <span class="pill ok">${completedCount} de ${lessons.length} completadas</span>
        <span class="pill">${totalXpEarned} XP ganados</span>
      </div>
    </div>

    <div class="card" style="max-width:760px;margin:0 auto 1rem">
      <div style="display:flex;justify-content:space-between;gap:1rem;margin-bottom:.35rem">
        <span class="small mute">Progreso del camino</span>
        <b class="small tab">${progressPct}%</b>
      </div>
      <div class="bar ok" role="progressbar" aria-valuenow="${progressPct}" aria-valuemin="0" aria-valuemax="100">
        <i style="width:${progressPct}%"></i>
      </div>
    </div>

    <div class="lesson-path" role="list">
      ${lessons.map((l, i) => {
        const cls = l.completed ? "done" : l.unlocked ? "open" : "locked";
        const align = i % 2 === 0 ? "left" : "right";
        const badge = l.completed
          ? `<span class="pill ok">Completada · +${l.xpEarned} XP</span>`
          : l.unlocked
            ? `<span class="pill">+${l.xpReward} XP</span>`
            : `<span class="pill gray">Bloqueada</span>`;
        const action = l.unlocked
          ? `<a class="btn ${l.completed ? "ghost" : ""} sm" ${!l.completed ? 'data-sound="1"' : ""} href="#/leccion/${l.id}">${l.completed ? "Repasar" : "Empezar"}</a>`
          : `<span class="small mute">Completa la lección anterior</span>`;

        return `<article class="lesson-step ${cls} ${align}" role="listitem">
          <div class="lesson-node-col" aria-hidden="true">
            <div class="lesson-node ${cls}">${l.completed ? "✓" : l.unlocked ? l.orderIndex : "🔒"}</div>
          </div>
          <div class="card lesson-card ${cls}">
            <div class="lesson-card-top">
              <div>
                <div class="small mute">Tema ${l.orderIndex} de ${lessons.length}</div>
                <h2>${esc(l.title)}</h2>
              </div>
              ${badge}
            </div>
            <p class="mute small" style="margin:.35rem 0 .8rem">${esc(l.description)}</p>
            <div class="lesson-card-foot">
              <span class="small mute">${l.questionCount} preguntas · 3 vidas</span>
              ${action}
            </div>
          </div>
        </article>`;
      }).join("")}
    </div>`;
  root.querySelectorAll('[data-sound="1"]').forEach((el) => el.addEventListener('click', () => playClickSound()));
}