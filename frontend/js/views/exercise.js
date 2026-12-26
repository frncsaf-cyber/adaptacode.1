// Ejercicio: editor, ejecución en el navegador, envío del intento a la API y tutor.
import { api, ApiError } from "../api.js";
import { state } from "../state.js";
import { runCode } from "../runner.js";
import { refreshUser } from "../main.js";
import { $, esc, safeHtml, toast, dots, playReplySound, playCorrectSound, playWrongSound } from "../ui.js";
import { mountBear } from "../mascot.js";

const show = (v) => (v === undefined ? "undefined" : JSON.stringify(v));
const ERROR_INTENT = /error|compila|falla|no funciona|qu[eé] tengo|por qu[eé]|mal\b/i;

export default async function render(root, { id }) {
  const [ex, history] = await Promise.all([api.exercise(id), api.tutorMessages(id)]);
  const cases = JSON.parse(ex.casesJson);
  let hintsUsed = ex.hintsUsed;
  let lastDiagnosis = null;
  let solved = ex.solved;
  let saveTimer = null;
  let dirty = false;

  root.innerHTML = `<div class="ex-page">
  <div class="ex-head"><div>
    <a class="ex-back" href="#/ruta">← Volver a la ruta</a>
    <h1>${esc(ex.title)}</h1>
    <div class="ex-meta"><span>${esc(ex.topicName)}</span><span class="sep">·</span><span title="${ex.difficulty} de 3">Dificultad ${dots(ex.difficulty)}</span><span class="sep">·</span><span id="solved-pill">${solved ? `<span class="pill ok">Resuelto</span>` : ""}</span></div>
  </div></div>
  <div class="ex"><div style="min-width:0">
    <div class="ex-prompt"><span class="ex-label">Enunciado</span><p>${esc(ex.prompt)}</p></div>
    <div class="editor"><div class="bar2"><span>${esc(ex.fnName)}.js</span><span>Ctrl + Enter para ejecutar</span></div>
      <div class="code"><div class="gutter" id="gutter" aria-hidden="true">1</div><textarea id="code" spellcheck="false" autocapitalize="off" autocomplete="off" aria-label="Editor de código"></textarea></div></div>
    <div class="ex-actions"><button class="btn ex-run" id="run" type="button">Ejecutar</button><button class="btn ghost" id="hint" type="button">Pedir pista</button><button class="btn ghost" id="reset" type="button">Restablecer</button><span class="mute small" id="savestate" aria-live="polite"></span></div>
    <div class="ex-console"><div class="ex-console-head"><span>Consola</span></div><div class="console" id="con" aria-live="polite"><span class="t">Ejecuta tu código para ver los resultados de las pruebas.</span></div></div>
    <div id="next"></div></div>
  <aside class="card tutor ex-tutor" aria-label="Tutor"><header><div class="tutor-head"><div id="bear" class="tutor-bear"></div><div><span class="ex-label ex-tutor-label">Asistente</span><h2>Tutor</h2><p class="mute small" style="margin:.15rem 0 0">Te doy pistas, no la respuesta.</p></div></div><span class="pill gray" id="hl"></span></header>
    <div class="msgs" id="msgs" role="log" aria-live="polite"></div>
    <div class="quick"><button class="chip" type="button" data-q="Dame una pista">Dame una pista</button><button class="chip" type="button" data-q="¿Qué error tengo?">¿Qué error tengo?</button></div>
    <form class="say" id="say"><input id="saytx" type="text" placeholder="Escribe tu duda…" autocomplete="off" aria-label="Mensaje para el tutor" maxlength="500"><button class="btn" type="submit">Enviar</button></form></aside></div></div>`;

  const ta = $("#code", root), gutter = $("#gutter", root), con = $("#con", root), msgs = $("#msgs", root);
  const bear = mountBear($("#bear", root), { size: 84 });
  ta.value = ex.draftCode ?? ex.starterCode ?? "";

  const fit = () => {
    ta.style.height = "auto";
    ta.style.height = Math.max(300, ta.scrollHeight) + "px";
    const n = ta.value.split("\n").length;
    gutter.textContent = Array.from({ length: n }, (_, i) => i + 1).join("\n");
  };
  fit();
  const hintPill = () => ($("#hl", root).textContent = `Pistas ${hintsUsed}/3`);
  hintPill();

  /* ----- chat ----- */
  const addMsg = (html, mine = false) => {
    const d = document.createElement("div");
    d.className = "msg " + (mine ? "me" : "bot");
    d.innerHTML = safeHtml(html);
    msgs.appendChild(d); msgs.scrollTop = msgs.scrollHeight;
    return d;
  };
  if (history.length) history.forEach((m) => addMsg(m.message, m.sender === "USER"));
  else addMsg("Hola, soy tu tutor. Resuelve el ejercicio y ejecuta tu código. Si te atoras, pide una <b>pista</b> o pregúntame por tu error.");

  /* ----- borrador ----- */
  const flush = async () => {
    clearTimeout(saveTimer);
    if (!dirty) return;
    dirty = false;
    try { await api.saveDraft(id, ta.value); $("#savestate", root).textContent = "Borrador guardado"; } catch (_) { $("#savestate", root).textContent = "No se pudo guardar el borrador"; dirty = true; }
  };
  ta.addEventListener("input", () => {
    fit(); dirty = true; $("#savestate", root).textContent = "";
    clearTimeout(saveTimer); saveTimer = setTimeout(flush, 1500);
  });
  ta.addEventListener("blur", flush);
  ta.addEventListener("keydown", (e) => {
    if (e.key === "Escape") { ta.dataset.free = "1"; return; }
    if (e.key === "Tab" && !e.shiftKey && !ta.dataset.free) {
      e.preventDefault();
      ta.setRangeText("  ", ta.selectionStart, ta.selectionEnd, "end");
      ta.dispatchEvent(new Event("input"));
    } else if (e.key === "Enter" && (e.ctrlKey || e.metaKey)) { e.preventDefault(); run(); }
    else if (e.key !== "Tab" && e.key !== "Shift") delete ta.dataset.free;
  });

  /* ----- ejecutar ----- */
  const runBtn = $("#run", root);
  async function run() {
    if (runBtn.disabled) return;
    if (!ta.value.trim()) { toast("Escribe tu código antes de ejecutar.", "bad"); return; }
    runBtn.disabled = true; runBtn.textContent = "Ejecutando…";
    const payload = await runCode({ code: ta.value, fnName: ex.fnName, cases });
    renderConsole(payload);
    bear.setTalking(true);
    try {
      const prevLevel = state.user.level;
      const res = await api.submitAttempt(id, payload);
      dirty = false;
      lastDiagnosis = res.tutorDiagnosis;
      const extra = res.passed
        ? ` ${res.firstSolve ? `Ganaste <b>${res.xpAwarded} XP</b>.` : "Ya lo habías resuelto antes."}`
        : " ¿Quieres una pista?";
      addMsg((res.passed ? "<b>¡Correcto!</b>" : "") + (res.passed ? "" : res.tutorDiagnosis) + extra);
      if (res.passed) playCorrectSound(); else playWrongSound();
      refreshUser({ ...state.user, xp: res.totalXp, level: res.level, levelName: res.levelName, currentStreak: res.currentStreak });
      if (res.passed) {
        solved = true; $("#solved-pill", root).innerHTML = `<span class="pill ok">✓ Resuelto</span>`;
        if (res.firstSolve) toast(`+${res.xpAwarded} XP`);
        if (res.level > prevLevel) toast(`¡Subiste a nivel ${res.level} · ${res.levelName}!`);
      }
      const rec = res.nextRecommendation;
      const successGif = `<img class="ex-gif" src="assets/donexd.gif" alt="Ejercicio correcto">`;
      $("#next", root).innerHTML = res.passed && rec && rec.kind !== "DONE" && rec.exerciseId
        ? `<div class="ex-result">
             ${successGif}
             <div class="ex-result-body"><b>${rec.kind === "REVIEW" ? "Repaso sugerido" : "Siguiente"}: ${esc(rec.exerciseTitle)}</b><p class="mute">${esc(rec.reason || "")}</p><div class="ex-result-go"><a class="btn ex-run" href="#/ejercicio/${rec.exerciseId}">Ir al ejercicio</a></div></div>
           </div>`
        : res.passed ? `<div class="ex-result">${successGif}<div class="ex-result-body"><b>¡Terminaste toda la ruta!</b><p class="mute">Buen trabajo.</p></div></div>` : "";
    } catch (e) {
      addMsg(`No pude registrar este intento: ${esc(e.message)}`);
      toast(e.message, "bad");
    } finally { runBtn.disabled = false; runBtn.textContent = "Ejecutar"; bear.setTalking(false); }
  }
  runBtn.onclick = run;

  function renderConsole(p) {
    if (p.timedOut) { con.innerHTML = `<span class="f">Tiempo agotado: el código tardó más de 2 segundos. Revisa si hay un ciclo infinito.</span>`; return; }
    if (p.fatalError) {
      const f = p.fatalError;
      const txt = f.name === "NoFn" ? `No se encontró la función ${f.message}.` : `${f.name}: ${f.message}`;
      con.innerHTML = `<span class="f">${esc(txt)}</span>`; return;
    }
    const lines = p.results.map((r) => `<div><span class="${r.passed ? "p" : "f"}">${r.passed ? "✔" : "✘"}</span> ${esc(ex.fnName)}(${esc(r.args.map(show).join(", "))}) → ${r.errorName ? esc(r.errorName + ": " + r.errorMessage) : esc(r.actualUndefined ? "undefined" : show(r.actual))}${r.passed ? "" : ` <span class="t">(esperado ${esc(show(r.expected))})</span>`}</div>`);
    const ok = p.results.filter((r) => r.passed).length;
    con.innerHTML = `<div class="t">${ok} de ${p.results.length} pruebas · ${p.executionMs} ms</div>` + lines.join("") + (p.logs.length ? `<div class="t">console.log: ${esc(p.logs.join(" | "))}</div>` : "");
  }

  /* ----- tutor ----- */
  const hintBtn = $("#hint", root);
  hintBtn.onclick = async () => {
    hintBtn.disabled = true;
    bear.setTalking(true);
    try { const h = await api.tutorHint(id); hintsUsed = h.hintLevel; hintPill(); addMsg(h.message); playReplySound(); }
    catch (e) { toast(e.message, "bad"); }
    finally { hintBtn.disabled = false; bear.setTalking(false); }
  };
  const resetBtn = $("#reset", root);
  let resetTimer;
  resetBtn.onclick = () => {
    if (resetBtn.dataset.armed) {
      ta.value = ex.starterCode ?? ""; fit(); dirty = true; flush();
      resetBtn.textContent = "Restablecer"; delete resetBtn.dataset.armed; clearTimeout(resetTimer); toast("Código restablecido");
    } else {
      resetBtn.dataset.armed = "1"; resetBtn.textContent = "¿Seguro? Pulsa otra vez";
      resetTimer = setTimeout(() => { resetBtn.textContent = "Restablecer"; delete resetBtn.dataset.armed; }, 3000);
    }
  };
  async function ask(text) {
    addMsg(esc(text), true);
    if (lastDiagnosis && ERROR_INTENT.test(text) && !/pista|ayuda/i.test(text)) { bear.setTalking(true); addMsg(lastDiagnosis); playReplySound(); setTimeout(() => bear.setTalking(false), 600); return; }
    const wait = addMsg("…");
    bear.setTalking(true);
    try {
      const r = await api.tutorChat(id, text, ta.value);
      wait.innerHTML = safeHtml(r.message);
      hintsUsed = Math.max(hintsUsed, r.hintsUsed ?? 0); hintPill();
      playReplySound();
    } catch (e) { wait.innerHTML = safeHtml("No pude responder ahora: " + esc(e.message)); }
    finally { bear.setTalking(false); }
    msgs.scrollTop = msgs.scrollHeight;
  }
  $("#say", root).addEventListener("submit", (ev) => {
    ev.preventDefault();
    const input = $("#saytx", root);
    const t = input.value.trim();
    if (!t) return;
    input.value = ""; ask(t);
  });
  root.querySelectorAll("[data-q]").forEach((b) => b.addEventListener("click", () => ask(b.dataset.q)));

  window.addEventListener("hashchange", flush, { once: true });
}
