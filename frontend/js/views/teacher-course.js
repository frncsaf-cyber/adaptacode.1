// Panel docente de un curso: indicadores, seguimiento por estudiante, alertas, mapa de calor y exportación CSV.
import { api } from "../api.js";
import { $, esc, pct, bar, STATUS, toast, copyText } from "../ui.js";
import { mountBear } from "../mascot.js";
import { lessonsPanel } from "./teacher-lessons.js?v=2";

const TOPIC_LABEL = { var: "Variables", if: "Condic.", while: "While", for: "For", arr: "Arreglos", fn: "Funciones" };

export default async function render(root, { id }) {
  let filter = "ALL", query = "", tab = "students";
  let d = await api.dashboard(id);
  const lessons = lessonsPanel(id); // se conserva entre redibujados para no perder el borrador

  function draw() {
    const s = d.summary;
    const rows = d.students.filter((r) => (filter === "ALL" || r.status === filter) && (!query || (r.fullName + " " + r.email).toLowerCase().includes(query)));
    const alerts = d.students.filter((r) => r.status === "AT_RISK" || r.status === "ATTENTION");
    const slugs = d.students.length ? Object.keys(d.students[0].topicMastery) : [];
    const counts = Object.fromEntries(Object.keys(STATUS).map((k) => [k, d.students.filter((r) => r.status === k).length]));
    const heat = (v) => (v == null ? `<div class="c" style="background:var(--line);color:var(--mute)">·</div>` : `<div class="c" style="background:hsl(${Math.round(v * 115)},55%,34%)" title="${Math.round(v * 100)}%">${Math.round(v * 100)}</div>`);

    root.innerHTML = `<div class="tc-page">
      <div class="tc-head">
        <div style="display:flex;align-items:center;gap:.8rem">
          <div id="bear" class="tutor-bear"></div>
          <div>
          <h1>${esc(d.courseTitle)}</h1>
          <p>${s.totalStudents} ${s.totalStudents === 1 ? "estudiante inscrito" : "estudiantes inscritos"} · código <code class="mono">${esc(d.joinCode)}</code></p>
          </div>
        </div>
        <div class="tc-actions">
          <a class="btn ghost" href="#/docente">← Mis cursos</a>
          <button class="btn ghost" id="copy" type="button">Copiar código</button>
          <button class="btn ghost" id="refresh" type="button">Actualizar</button>
          <button class="btn tc-csv" id="csv" type="button">Exportar CSV</button>
        </div>
      </div>

      ${d.students.length ? `
      <section class="tc-alerts" aria-label="Alertas del grupo">
        <h2>Necesitan ayuda ${alerts.length ? `<span class="tc-count">${alerts.length}</span>` : ""}</h2>
        ${alerts.length
          ? `<div class="tc-alert-grid">${alerts.map((r) => `<article class="tc-alert ${r.status === "AT_RISK" ? "bad" : "warn"}">
              <div class="tc-alert-top"><b>${esc(r.fullName)}</b><span class="pill ${r.status === "AT_RISK" ? "bad" : "warn"}">${STATUS[r.status].label}</span></div>
              <p>${esc(r.alertReason || "")}</p>
              <span class="tc-alert-topic">Va en: ${esc(r.currentTopic)}</span>
            </article>`).join("")}</div>`
          : `<p class="tc-noalerts">Sin alertas por ahora. El grupo va bien.</p>`}
      </section>

      <div class="tc-kpis">
        <div class="tc-kpi"><div class="k">Precisión del grupo</div><div class="v tab">${pct(s.groupAccuracy)}</div></div>
        <div class="tc-kpi"><div class="k">Ejercicios resueltos</div><div class="v tab">${s.totalSolvedExercises}</div></div>
        <div class="tc-kpi"><div class="k">Tema más difícil</div><div class="v tc-kpi-topic">${s.hardestTopic ? esc(s.hardestTopic.shortTitle) : "—"}</div></div>
      </div>

      <div class="tc-tabs" role="tablist" aria-label="Vista del grupo">
        <button class="tc-tab" type="button" role="tab" aria-selected="${tab === "students"}" data-tab="students">Estudiantes</button>
        <button class="tc-tab" type="button" role="tab" aria-selected="${tab === "heat"}" data-tab="heat">Mapa de calor</button>
      </div>

      <div class="tc-card">
        <div ${tab === "students" ? "" : "hidden"}>
          <div class="tc-toolbar">
            <input type="search" id="q" placeholder="Buscar por nombre o correo" aria-label="Buscar estudiante" value="${esc(query)}">
            <div class="tc-chips" role="group" aria-label="Filtrar por estado"><button class="tc-chip" type="button" data-f="ALL" aria-pressed="${filter === "ALL"}">Todos (${d.students.length})</button>${Object.entries(STATUS).map(([k, v]) => `<button class="tc-chip" type="button" data-f="${k}" aria-pressed="${filter === k}">${v.label} (${counts[k]})</button>`).join("")}</div>
          </div>
          <div class="scroll"><table class="tc-table">
            <thead><tr><th>Estudiante</th><th>Tema actual</th><th>Resueltos</th><th>Precisión</th><th>Inactividad</th><th>Estado</th></tr></thead>
            <tbody>
              ${rows.map((r) => { const st = STATUS[r.status] || STATUS.INACTIVE; return `<tr>
                <td><b>${esc(r.fullName)}</b><div class="tc-mail">${esc(r.email)}</div></td>
                <td>${esc(r.currentTopic)}</td>
                <td class="tab">${r.solvedCount}/${r.totalExercises}</td>
                <td class="tc-acc">${r.accuracy == null ? "—" : `<span class="tab">${pct(r.accuracy)}</span>${bar(r.accuracy)}`}</td>
                <td class="tab">${r.daysIdle == null ? "—" : r.daysIdle + " d"}</td>
                <td><span class="pill ${st.cls}">${st.label}</span></td>
              </tr>`; }).join("") || `<tr><td colspan="6" class="tc-empty">Ningún estudiante coincide con el filtro.</td></tr>`}
            </tbody>
          </table></div>
        </div>

        <div ${tab === "heat" ? "" : "hidden"}>
          <p class="tc-heat-note">% de dominio por tema y estudiante.</p>
          <div class="scroll"><div class="heat" style="grid-template-columns:120px repeat(${slugs.length},minmax(46px,1fr))"><div></div>${slugs.map((k) => `<div class="mute" style="text-align:center">${esc(TOPIC_LABEL[k] || k)}</div>`).join("")}
          ${d.students.map((r) => `<div style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis" title="${esc(r.fullName)}">${esc(r.fullName.split(" ")[0])}</div>${slugs.map((k) => heat(r.topicMastery[k])).join("")}`).join("")}</div></div>
        </div>
      </div>`
      : `<div class="tc-card tc-empty-state"><h2>Todavía no hay estudiantes</h2><p>Comparte el código <b class="mono">${esc(d.joinCode)}</b> para que se unan desde la opción «Unirse a un curso».</p></div>`}
    </div>`;

    $(".tc-page", root).appendChild(lessons);
    const bearEl = $("#bear", root); if (bearEl) mountBear(bearEl, { size: 72 });
    $("#copy", root).onclick = () => copyText(d.joinCode);
    $("#refresh", root).onclick = async () => { try { d = await api.dashboard(id); draw(); toast("Datos actualizados"); } catch (e) { toast(e.message, "bad"); } };
    const csvBtn = $("#csv", root);
    if (csvBtn) csvBtn.onclick = async () => {
      const paso = (clase, texto) => { csvBtn.className = "btn tc-csv " + clase; csvBtn.textContent = texto; };
      csvBtn.disabled = true;
      paso("cargando", "Exportando…");
      try {
        const blob = await api.downloadCsv(id);
        const a = document.createElement("a");
        a.href = URL.createObjectURL(blob); a.download = `adaptacode-curso-${id}.csv`;
        document.body.appendChild(a); a.click(); a.remove(); setTimeout(() => URL.revokeObjectURL(a.href), 1000);
        paso("listo", "Listo");
        await new Promise((ok) => setTimeout(ok, 1500));
      } catch (e) { toast(e.message, "bad"); }
      finally { paso("", "Exportar CSV"); csvBtn.disabled = false; }
    };
    const q = $("#q", root);
    if (q) q.oninput = () => { query = q.value.trim().toLowerCase(); const pos = q.selectionStart; draw(); const n = $("#q", root); n.focus(); n.setSelectionRange(pos, pos); };
    root.querySelectorAll("[data-f]").forEach((b) => (b.onclick = () => { filter = b.dataset.f; draw(); }));
    root.querySelectorAll("[data-tab]").forEach((b) => (b.onclick = () => { tab = b.dataset.tab; draw(); }));
  }
  draw();
}
