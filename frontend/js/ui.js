// Utilidades de interfaz: escape de HTML, formato, avisos y componentes pequeños.
export const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
export const $ = (sel, root = document) => root.querySelector(sel);
export const $$ = (sel, root = document) => [...root.querySelectorAll(sel)];

/** Acepta solo un puñado de etiquetas de formato (los mensajes del tutor llegan con <b>, <code>, <i>). */
const ALLOWED = new Set(["B", "I", "EM", "STRONG", "CODE", "BR"]);
export function safeHtml(html) {
  const tpl = document.createElement("template");
  tpl.innerHTML = String(html ?? "");
  const walk = (node) => {
    [...node.childNodes].forEach((child) => {
      if (child.nodeType === 1) {
        if (!ALLOWED.has(child.tagName)) { child.replaceWith(document.createTextNode(child.textContent)); return; }
        [...child.attributes].forEach((a) => child.removeAttribute(a.name));
        walk(child);
      } else if (child.nodeType !== 3) child.remove();
    });
  };
  walk(tpl.content);
  return tpl.innerHTML;
}

export const pct = (v) => (v == null ? "—" : Math.round(v * 100) + "%");
export const barClass = (v) => (v == null ? "" : v >= 0.75 ? "ok" : v >= 0.55 ? "warn" : "bad");
export const bar = (v, cls) => `<div class="bar ${cls ?? barClass(v)}" role="img" aria-label="${pct(v)}"><i style="width:${Math.round((v || 0) * 100)}%"></i></div>`;
export const dots = (n) => "●".repeat(n) + "○".repeat(Math.max(0, 3 - n));

export const STATUS = {
  AT_RISK: { label: "En riesgo", cls: "bad", order: 0 },
  ATTENTION: { label: "Atención", cls: "warn", order: 1 },
  INACTIVE: { label: "Sin actividad", cls: "gray", order: 2 },
  ON_TRACK: { label: "En ruta", cls: "ok", order: 3 },
};

export function toast(message, kind = "ok") {
  let box = $("#toasts");
  if (!box) { box = document.createElement("div"); box.id = "toasts"; box.setAttribute("role", "status"); box.setAttribute("aria-live", "polite"); document.body.appendChild(box); }
  const t = document.createElement("div");
  t.className = "toast" + (kind === "bad" ? " bad" : "");
  t.textContent = message;
  box.appendChild(t);
  setTimeout(() => t.remove(), kind === "bad" ? 5000 : 2800);
}

export const loading = () => `<div class="loading" aria-label="Cargando"><div class="spin"></div></div>`;
export const errorBox = (msg) => `<div class="callout bad" role="alert"><b>No se pudo cargar esta pantalla</b>${esc(msg)}</div>`;

export async function copyText(text) {
  const legacyCopy = () => {
    try {
      const ta = document.createElement("textarea");
      ta.value = text;
      ta.setAttribute("readonly", "");
      ta.style.position = "fixed";
      ta.style.top = "-1000px";
      ta.style.opacity = "0";
      document.body.appendChild(ta);
      ta.focus();
      ta.select();
      ta.setSelectionRange(0, text.length);
      const ok = document.execCommand("copy");
      ta.remove();
      return ok;
    } catch (_) { return false; }
  };
  let copied = false;
  if (navigator.clipboard && window.isSecureContext) {
    try {
      copied = await Promise.race([
        navigator.clipboard.writeText(text).then(() => true),
        new Promise((resolve) => setTimeout(() => resolve(false), 800)),
      ]);
    } catch (_) { copied = false; }
  }
  if (!copied) copied = legacyCopy();
  if (copied) toast("Copiado al portapapeles");
  else toast("No se pudo copiar. Cópialo manualmente: " + text, "bad");
}

/** Convierte los errores de validación del backend en un mapa campo → mensaje. */
export function fieldErrors(err) { return (err && err.details) || {}; }

export function playClickSound() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return;
    const ctx = playClickSound._ctx || (playClickSound._ctx = new Ctx());
    if (ctx.state === "suspended") ctx.resume().catch(() => {});
    const t = ctx.currentTime;
    const o = ctx.createOscillator();
    const g = ctx.createGain();
    o.type = "triangle";
    o.frequency.setValueAtTime(1200, t);
    o.frequency.exponentialRampToValueAtTime(220, t + 0.035);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(0.08, t + 0.004);
    g.gain.exponentialRampToValueAtTime(0.0001, t + 0.06);
    o.connect(g);
    g.connect(ctx.destination);
    o.start(t);
    o.stop(t + 0.07);
  } catch {}
}

export function playReplySound() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return;
    const ctx = playReplySound._ctx || (playReplySound._ctx = new Ctx());
    if (ctx.state === "suspended") ctx.resume().catch(() => {});
    const t = ctx.currentTime;
    const o = ctx.createOscillator();
    const g = ctx.createGain();
    o.type = "sine";
    o.frequency.setValueAtTime(520, t);
    o.frequency.exponentialRampToValueAtTime(880, t + 0.08);
    g.gain.setValueAtTime(0.0001, t);
    g.gain.exponentialRampToValueAtTime(0.12, t + 0.02);
    g.gain.exponentialRampToValueAtTime(0.0001, t + 0.28);
    o.connect(g);
    g.connect(ctx.destination);
    o.start(t);
    o.stop(t + 0.3);
  } catch {}
}

export function playCorrectSound() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return;
    const ctx = playCorrectSound._ctx || (playCorrectSound._ctx = new Ctx());
    if (ctx.state === "suspended") ctx.resume().catch(() => {});
    const t = ctx.currentTime;
    const notes = [
      { freq: 987.77, start: 0, dur: 0.22, gain: 0.14 },
      { freq: 1318.51, start: 0.11, dur: 0.55, gain: 0.16 },
    ];
    for (const n of notes) {
      const o1 = ctx.createOscillator();
      const o2 = ctx.createOscillator();
      const g = ctx.createGain();
      o1.type = "sine";
      o2.type = "triangle";
      o1.frequency.setValueAtTime(n.freq, t + n.start);
      o2.frequency.setValueAtTime(n.freq * 2, t + n.start);
      const g2 = ctx.createGain();
      g2.gain.setValueAtTime(0.18, t + n.start);
      g.gain.setValueAtTime(0.0001, t + n.start);
      g.gain.exponentialRampToValueAtTime(n.gain, t + n.start + 0.012);
      g.gain.exponentialRampToValueAtTime(0.0001, t + n.start + n.dur);
      o1.connect(g);
      o2.connect(g2);
      g2.connect(g);
      g.connect(ctx.destination);
      o1.start(t + n.start);
      o2.start(t + n.start);
      o1.stop(t + n.start + n.dur + 0.02);
      o2.stop(t + n.start + n.dur + 0.02);
    }
  } catch {}
}

export function playWrongSound() {
  try {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return;
    const ctx = playWrongSound._ctx || (playWrongSound._ctx = new Ctx());
    if (ctx.state === "suspended") ctx.resume().catch(() => {});
    const t = ctx.currentTime;
    const steps = [
      { f0: 330, f1: 235, start: 0, dur: 0.16, gain: 0.13 },
      { f0: 235, f1: 145, start: 0.15, dur: 0.34, gain: 0.15 },
    ];
    for (const s of steps) {
      const o = ctx.createOscillator();
      const g = ctx.createGain();
      o.type = "triangle";
      o.frequency.setValueAtTime(s.f0, t + s.start);
      o.frequency.exponentialRampToValueAtTime(s.f1, t + s.start + s.dur);
      g.gain.setValueAtTime(0.0001, t + s.start);
      g.gain.exponentialRampToValueAtTime(s.gain, t + s.start + 0.015);
      g.gain.exponentialRampToValueAtTime(0.0001, t + s.start + s.dur);
      o.connect(g);
      g.connect(ctx.destination);
      o.start(t + s.start);
      o.stop(t + s.start + s.dur + 0.02);
    }
  } catch {}
}

export function formatDate(iso) {
  try { return new Date(iso).toLocaleString("es-MX", { day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" }); }
  catch (_) { return ""; }
}
