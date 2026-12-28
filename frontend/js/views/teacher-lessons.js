// Lecciones con IA: el docente pega su material, revisa las preguntas propuestas y publica.
import { api } from "../api.js";
import { $, esc, toast } from "../ui.js";

const TIPO = { MULTIPLE_CHOICE: "Opción múltiple", FILL_BLANK: "Completa el hueco", ORDER_LINES: "Ordena las líneas" };
const MIN = 100, MAX = 4000;

export function lessonsPanel(courseId) {
  const el = document.createElement("section");
  el.className = "tl";
  let published = [], draft = [], material = "", title = "", video = "", busy = false;

  const counter = () => `${material.trim().length} / ${MAX} caracteres (mínimo ${MIN})`;

  const question = (q, i) => {
    const id = `q${i}`;
    const body = q.type === "ORDER_LINES"
      ? `<label for="${id}-l">Líneas en el orden correcto (una por renglón)</label>
         <textarea id="${id}-l" class="input mono" rows="5" data-i="${i}" data-k="lines">${esc(q.lines.join("\n"))}</textarea>`
      : `${q.type === "FILL_BLANK" ? `<label for="${id}-c">Código (el hueco se escribe ___)</label>
         <textarea id="${id}-c" class="input mono" rows="3" data-i="${i}" data-k="codeSnippet">${esc(q.codeSnippet)}</textarea>` : ""}
         <fieldset><legend>Opciones (marca la correcta)</legend>
         ${q.options.map((o, n) => `<div class="tl-opt">
           <input type="radio" name="${id}-a" data-i="${i}" data-answer="${n}" ${o === q.answer ? "checked" : ""} aria-label="Opción ${n + 1} es la correcta">
           <input type="text" class="mono" value="${esc(o)}" data-i="${i}" data-opt="${n}" aria-label="Texto de la opción ${n + 1}">
         </div>`).join("")}</fieldset>`;
    return `<article class="tl-q">
      <div class="tl-q-top"><b>Pregunta ${i + 1}</b><span class="mute small">${TIPO[q.type]}</span>
        <button type="button" class="btn ghost sm" data-drop="${i}">Borrar</button></div>
      <label for="${id}-p">Enunciado</label>
      <textarea id="${id}-p" class="input" rows="2" data-i="${i}" data-k="prompt">${esc(q.prompt)}</textarea>
      ${body}
      <label for="${id}-e">Explicación que ve el alumno</label>
      <textarea id="${id}-e" class="input" rows="2" data-i="${i}" data-k="explanation">${esc(q.explanation)}</textarea>
    </article>`;
  };

  function draw() {
    el.innerHTML = `<h2>Lecciones con tu material</h2>
      <div class="tc-card tl-card">
        <label for="tl-mat">Pega el texto de un tema. La IA propone preguntas y tú decides cuáles se publican.</label>
        <textarea id="tl-mat" class="input" rows="6" maxlength="${MAX}" placeholder="Por ejemplo, tus apuntes sobre ciclos for. No incluyas datos personales.">${esc(material)}</textarea>
        <div class="tl-row"><span class="mute small" id="tl-count">${counter()}</span>
          <button type="button" class="btn" id="tl-gen" ${busy ? "disabled" : ""}>${busy ? "Generando…" : draft.length ? "Generar de nuevo" : "Generar preguntas"}</button></div>
      </div>
      ${draft.length ? `<div class="tc-card tl-card">
        <p><b>Revisa antes de publicar.</b> <span class="mute">La IA puede equivocarse: comprueba cada respuesta correcta.</span></p>
        <label for="tl-title">Título de la lección</label>
        <input id="tl-title" type="text" maxlength="120" value="${esc(title)}">
        ${draft.map(question).join("")}
        <label for="tl-video">Video tutorial (opcional, enlace de YouTube)</label>
        <input id="tl-video" type="url" value="${esc(video)}" placeholder="https://youtu.be/…">
        <div class="tl-row"><button type="button" class="btn ghost" id="tl-cancel">Descartar</button>
          <button type="button" class="btn" id="tl-pub" ${busy ? "disabled" : ""}>Publicar lección</button></div>
      </div>` : ""}
      ${published.length ? `<div class="tc-card tl-card"><b>Publicadas en este curso</b>
        ${published.map((l) => `<div class="tl-row tl-item"><span>${esc(l.title)} <span class="mute small">· ${l.questionCount} preguntas</span></span>
          <button type="button" class="btn ghost sm" data-remove="${l.id}">Quitar</button></div>
          <div class="tl-video"><input type="url" value="${esc(l.videoUrl || "")}" placeholder="Video de YouTube (opcional)" data-url="${l.id}" aria-label="Video de ${esc(l.title)}">
          <button type="button" class="btn ghost sm" data-save="${l.id}">Guardar video</button></div>`).join("")}</div>` : ""}`;

    $("#tl-mat", el).oninput = (e) => { material = e.target.value; $("#tl-count", el).textContent = counter(); };
    $("#tl-gen", el).onclick = generate;
    if (!draft.length) return bindRemove();
    $("#tl-title", el).oninput = (e) => { title = e.target.value; };
    $("#tl-video", el).oninput = (e) => { video = e.target.value; };
    $("#tl-cancel", el).onclick = () => { if (confirm("¿Descartar estas preguntas?")) { draft = []; draw(); } };
    $("#tl-pub", el).onclick = publish;
    el.querySelectorAll("[data-k]").forEach((t) => (t.oninput = () => {
      const q = draft[t.dataset.i];
      q[t.dataset.k] = t.dataset.k === "lines" ? t.value.split("\n").filter((x) => x.trim()) : t.value;
    }));
    el.querySelectorAll("[data-opt]").forEach((t) => (t.oninput = () => {
      const q = draft[t.dataset.i], n = Number(t.dataset.opt);
      const wasAnswer = el.querySelector(`[data-i="${t.dataset.i}"][data-answer="${n}"]`).checked;
      q.options[n] = t.value;
      if (wasAnswer) q.answer = t.value;
    }));
    el.querySelectorAll("[data-answer]").forEach((r) => (r.onchange = () => {
      const q = draft[r.dataset.i]; q.answer = q.options[r.dataset.answer];
    }));
    el.querySelectorAll("[data-drop]").forEach((b) => (b.onclick = () => { draft.splice(Number(b.dataset.drop), 1); draw(); }));
    bindRemove();
  }

  function bindRemove() {
    el.querySelectorAll("[data-save]").forEach((b) => (b.onclick = async () => {
      const url = el.querySelector(`[data-url="${b.dataset.save}"]`).value.trim();
      try { await api.setLessonVideo(courseId, b.dataset.save, url); toast(url ? "Video guardado" : "Video quitado"); await load(); }
      catch (e) { toast(e.message, "bad"); }
    }));
    el.querySelectorAll("[data-remove]").forEach((b) => (b.onclick = async () => {
      if (!confirm("Los alumnos dejarán de ver esta lección. ¿Quitarla?")) return;
      try { await api.removeLesson(courseId, b.dataset.remove); toast("Lección quitada"); await load(); }
      catch (e) { toast(e.message, "bad"); }
    }));
  }

  async function generate() {
    const text = material.trim();
    if (text.length < MIN) return toast(`Pega al menos ${MIN} caracteres de material.`, "bad");
    if (draft.length && !confirm("Se reemplazarán las preguntas actuales. ¿Continuar?")) return;
    busy = true; draw();
    try {
      const res = await api.generateLesson(courseId, text);
      draft = res.questions.map((q) => ({ ...q, options: q.options || [], lines: q.lines || [], codeSnippet: q.codeSnippet || "", answer: q.answer || "" }));
    } catch (e) { toast(e.message, "bad"); }
    busy = false; draw();
  }

  async function publish() {
    if (!title.trim()) { toast("Ponle un título a la lección.", "bad"); return $("#tl-title", el).focus(); }
    busy = true; draw();
    try {
      await api.publishLesson(courseId, { title: title.trim(), description: "", questions: draft, videoUrl: video.trim() });
      toast("Lección publicada");
      draft = []; material = ""; title = ""; video = "";
      await load().catch(() => {});
    } catch (e) { toast(e.message, "bad"); }
    busy = false; draw();
  }

  async function load() {
    published = await api.teacherLessons(courseId);
    draw();
  }

  draw();
  load().catch((e) => toast(e.message, "bad"));
  return el;
}
