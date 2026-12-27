// Mi progreso: errores frecuentes, actividad semanal, logros y repaso.
import { api } from "../api.js";
import { state } from "../state.js";
import { esc } from "../ui.js";

export default async function render(root) {
  const p = await api.progress(state.courseId);
  const max = Math.max(1, ...p.last7DaysActivity.map((d) => d.attempts));
  const wd = (iso) => new Date(iso + "T12:00:00").toLocaleDateString("es-MX", { weekday: "narrow" });
  const achievements = p.achievements || [];
  const rev = p.reviewSuggestion;
  const revHref = rev ? (rev.kind === "LESSON" ? `#/leccion/${rev.targetId}` : `#/ejercicio/${rev.targetId}`) : "";

  root.innerHTML = `<div class="head"><div><h1>Mi progreso</h1><p>${p.totalAttempts} intentos · ${p.solvedCount} de ${p.totalExercises} ejercicios resueltos</p></div></div>
  ${rev ? `<div class="callout warn" style="margin-bottom:1rem">
    <div style="display:flex;justify-content:space-between;align-items:center;gap:1rem;flex-wrap:wrap">
      <div>
        <div class="small mute" style="font-weight:700;text-transform:uppercase;letter-spacing:.05em">Repasa tus errores</div>
        <b>${esc(rev.title)}</b>
        <p class="mute" style="margin:.15rem 0 0">${esc(rev.reason)}</p>
      </div>
      <a class="btn sm" href="${revHref}">Repasar</a>
    </div>
  </div>` : ""}
  <div class="grid g2">
    <div class="card"><h2>Errores más frecuentes</h2>${p.topErrors.length ? `<div class="list">${p.topErrors.map((e) => `<div class="item"><span style="text-transform:capitalize">${esc(e.category)}</span><span class="pill bad tab">${e.count}</span></div>`).join("")}</div>` : `<p class="mute">Sin errores registrados todavía.</p>`}</div>
    <div class="card"><h2>Actividad de los últimos 7 días</h2><div style="display:flex;gap:.5rem;align-items:flex-end;height:120px">${p.last7DaysActivity.map((d) => `<div style="flex:1;text-align:center;font-size:.72rem" class="mute"><div style="height:${Math.max(3, (d.attempts / max) * 84)}px;background:var(--accent);border-radius:4px 4px 0 0;margin-bottom:.25rem" title="${d.attempts} intentos"></div>${wd(d.date)}<div class="tab">${d.attempts}</div></div>`).join("")}</div></div>
  </div>
  ${achievements.length ? `<div class="card" style="margin-top:1rem">
    <h2>Logros <span class="pill ok">${achievements.filter((a) => a.unlocked).length} / ${achievements.length}</span></h2>
    <div class="badges-grid">
      ${achievements.map((a) => `<div class="badge-card ${a.unlocked ? "on" : "off"}">
        <span class="badge-mark" aria-hidden="true">${a.unlocked ? "★" : "○"}</span>
        <div><b>${esc(a.title)}</b><div class="small mute">${esc(a.description)}</div></div>
      </div>`).join("")}
    </div>
  </div>` : ""}`;
}
