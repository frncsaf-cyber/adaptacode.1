// Mi progreso como reporte del tutor: error principal, dominio por tema, semana y logros.
import { api } from "../api.js";
import { state } from "../state.js";
import { $, esc } from "../ui.js";
import { mountBear } from "../mascot.js";

// Ejemplo fijo por cada categoría que clasifica TutorService (no es el código del alumno).
const EJEMPLOS = {
  "falta return": ["se te olvida el return", "function suma(a, b) {\n  a + b;", "  return a + b;", "\n}"],
  "variable no definida": ["usar variables sin declararlas", "total = total + n;", "let total = 0;\ntotal = total + n;", ""],
  "bucle": ["los ciclos que no terminan", "while (i < 5) {\n  total += i;", "  total += i;\n  i++;", "\n}"],
  "sintaxis": ["la sintaxis", "if (x > 0 {", "if (x > 0) {", "\n}"],
  "nombre de función": ["cambiar el nombre de la función", "function sumar(a, b) {", "function suma(a, b) {", "\n}"],
  "resultado incorrecto": ["llegar al resultado esperado", "for (let i = 1; i < n; i++)", "for (let i = 1; i <= n; i++)", ""],
};

export default async function render(root) {
  const [p, rm] = await Promise.all([api.progress(state.courseId), api.roadmap(state.courseId)]);
  const top = p.topErrors[0];
  const ej = top && EJEMPLOS[top.category];
  const rev = p.reviewSuggestion;
  const href = rev ? (rev.kind === "LESSON" ? `#/leccion/${rev.targetId}` : `#/ejercicio/${rev.targetId}`) : "";
  const logros = p.achievements || [];
  const max = Math.max(1, ...p.last7DaysActivity.map((d) => d.attempts));
  const dia = (iso) => new Date(iso + "T12:00:00").toLocaleDateString("es-MX", { weekday: "short" });
  const frase = ej ? `Lo que más te cuesta: ${ej[0]}.` : top ? `Lo que más te cuesta: ${top.category}.` : "Todavía no tengo errores tuyos que revisar.";
  const antes = ej && ej[1].slice(0, ej[1].lastIndexOf("\n") + 1);

  root.innerHTML = `<div class="rep">
    <h1>Mi progreso</h1>
    <p class="mute">${p.solvedCount} de ${p.totalExercises} ejercicios resueltos en ${p.totalAttempts} intentos</p>

    <section class="rep-oso">
      <div id="bear"></div>
      <div class="rep-globo">
        <h2>${esc(frase)}</h2>
        ${top ? `<p class="mute">Te ha pasado ${top.count} ${top.count === 1 ? "vez" : "veces"}.</p>` : ""}
        ${ej ? `<div class="rep-codigo"><figure><figcaption>Así falla</figcaption><pre>${esc(ej[1] + ej[3])}</pre></figure>
          <figure class="bien"><figcaption>Así funciona</figcaption><pre>${esc(antes + ej[2] + ej[3])}</pre></figure></div>` : ""}
        ${rev ? `<a class="btn" href="${href}">Repasar ${esc(rev.title)}</a>` : ""}
      </div>
    </section>

    <section><h2>Lo que dominas</h2>
      <ol class="rep-linea">${rm.topics.map((t) => `<li class="${t.done ? "done" : t.unlocked ? "open" : "locked"}" style="--m:${Math.round((t.mastery || 0) * 100)}">
        <span class="rep-punto" aria-hidden="true"></span><b>${esc(t.shortTitle || t.title)}</b><span class="mute small">${t.unlocked ? Math.round((t.mastery || 0) * 100) + "%" : "Bloqueado"}</span></li>`).join("")}</ol>
    </section>

    <section><h2>Tu semana</h2>
      <ul class="rep-semana">${p.last7DaysActivity.map((d) => `<li><span class="rep-dia" style="--i:${d.attempts ? 0.25 + 0.75 * (d.attempts / max) : 0}">${d.attempts}</span><span class="small mute">${dia(d.date)}</span></li>`).join("")}</ul>
      <p class="mute small">El número es de intentos por día.</p>
    </section>

    ${logros.length ? `<section><h2>Logros, ${logros.filter((a) => a.unlocked).length} de ${logros.length}</h2>
      <ul class="rep-sellos">${logros.map((a) => `<li class="${a.unlocked ? "on" : ""}"><b>${esc(a.title)}</b><span class="small">${esc(a.description)}</span></li>`).join("")}</ul>
    </section>` : ""}
  </div>`;
  mountBear($("#bear", root), { size: 130 });
}
