// Mi progreso: precisión móvil, dominio por tema, errores frecuentes y actividad semanal.
import { api } from "../api.js";
import { state } from "../state.js";
import { esc, pct, bar } from "../ui.js";

function chart(values) {
  if (values.length < 2) return `<p class="mute">Resuelve al menos 2 ejercicios para ver tu evolución.</p>`;
  const W = 560, H = 200, L = 36, B = 26, T = 12, R = 16, n = values.length;
  const x = (i) => L + (i * (W - L - R)) / (n - 1);
  const y = (v) => T + (1 - v) * (H - T - B);
  const line = values.map((v, i) => `${i ? "L" : "M"}${x(i).toFixed(1)} ${y(v).toFixed(1)}`).join(" ");
  const grid = [0, 0.5, 1].map((v) => `<line x1="${L}" x2="${W - R}" y1="${y(v)}" y2="${y(v)}" stroke="var(--line)"/><text x="${L - 6}" y="${y(v) + 4}" text-anchor="end">${v * 100}</text>`).join("");
  return `<svg viewBox="0 0 ${W} ${H}" width="100%" role="img" aria-label="Precisión móvil de tus últimos ${n} intentos">${grid}
    <path d="${line} L${x(n - 1)} ${y(0)} L${x(0)} ${y(0)}Z" fill="var(--accent)" opacity=".13"/>
    <path d="${line}" fill="none" stroke="var(--accent)" stroke-width="2.5" stroke-linejoin="round"/>
    <circle cx="${x(n - 1)}" cy="${y(values[n - 1])}" r="5" fill="var(--accent)"/>
    <text x="${x(0)}" y="${H - 6}">hace ${n - 1}</text><text x="${x(n - 1)}" y="${H - 6}" text-anchor="end">último</text></svg>`;
}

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
    <div class="card"><h2>Precisión móvil <span class="mute small" style="font-weight:400">promedio de 5 intentos</span></h2>${chart(p.rollingAccuracy)}</div>
    <div class="card"><h2>Dominio por tema</h2><div class="list">${p.topicMastery.map((t) => `<div><div style="display:flex;justify-content:space-between;font-size:.88rem;margin-bottom:.25rem"><span>${esc(t.shortTitle)}</span><b class="tab">${pct(t.mastery)}</b></div>${bar(t.mastery)}</div>`).join("")}</div></div>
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
