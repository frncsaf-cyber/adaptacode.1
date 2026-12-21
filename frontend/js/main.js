// Punto de entrada: sesión, enrutador por hash y estructura general de la aplicación.
import { api, setToken, hasToken, setUnauthorizedHandler } from "./api.js";
import { $, esc, toast, loading, errorBox } from "./ui.js";
import { state, LAST_COURSE_KEY } from "./state.js";

const VIEWS = {
  login: () => import("./views/auth.js"),
  registro: () => import("./views/auth.js"),
  inicio: () => import("./views/home.js"),
  ruta: () => import("./views/roadmap.js"),
  ejercicio: () => import("./views/exercise.js"),
  progreso: () => import("./views/progress.js"),
  unirse: () => import("./views/join.js"),
  docente: () => import("./views/teacher-courses.js"),
  curso: () => import("./views/teacher-course.js"),
};
const PUBLIC = new Set(["login", "registro"]);
const STUDENT_ONLY = new Set(["inicio", "ruta", "ejercicio", "progreso", "unirse"]);
const TEACHER_ONLY = new Set(["docente", "curso"]);

const app = $("#app");
let shellFor = null; // clave del usuario para el que se dibujó la estructura

/* ---------- tema ---------- */
try { const t = localStorage.getItem("adaptacode.theme"); if (t) document.documentElement.dataset.theme = t; } catch (_) { /* sin almacenamiento */ }
function toggleTheme() {
  const root = document.documentElement;
  const dark = root.dataset.theme ? root.dataset.theme === "dark" : matchMedia("(prefers-color-scheme:dark)").matches;
  root.dataset.theme = dark ? "light" : "dark";
  try { localStorage.setItem("adaptacode.theme", root.dataset.theme); } catch (_) { /* sin almacenamiento */ }
}

/* ---------- sesión ---------- */
export async function startSession(authResponse) {
  setToken(authResponse.accessToken);
  state.user = authResponse.user;
  await loadCourses();
  shellFor = null;
  go(state.user.role === "TEACHER" || state.user.role === "ADMIN" ? "/docente" : "/inicio");
}
export function logout(message) {
  setToken(null);
  state.user = null; state.courses = []; state.courseId = null; shellFor = null;
  if (message) toast(message, "bad");
  go("/login");
}
async function loadCourses() {
  state.courses = await api.courses();
  let saved = null;
  try { saved = Number(localStorage.getItem(LAST_COURSE_KEY)); } catch (_) { /* sin almacenamiento */ }
  state.courseId = state.courses.some((c) => c.id === saved) ? saved : state.courses[0]?.id ?? null;
}
export async function refreshCourses(selectId) {
  await loadCourses();
  if (selectId) setCourse(selectId, false);
  shellFor = null;
}
function setCourse(id, rerender = true) {
  state.courseId = Number(id);
  try { localStorage.setItem(LAST_COURSE_KEY, String(state.courseId)); } catch (_) { /* sin almacenamiento */ }
  if (rerender) route();
}
export function refreshUser(user) {
  state.user = user;
  const box = $("#me-level");
  if (box && isStudent()) box.textContent = `Nivel ${user.level} · ${user.levelName} · ${user.xp} XP`;
}

const isTeacher = () => state.user && (state.user.role === "TEACHER" || state.user.role === "ADMIN");
const isStudent = () => state.user && state.user.role === "STUDENT";
export const go = (path) => { if (location.hash === "#" + path) route(); else location.hash = "#" + path; };

/* ---------- estructura ---------- */
function drawShell() {
  const u = state.user;
  const links = isTeacher()
    ? [["docente", "Mis cursos"]]
    : [["inicio", "Inicio"], ["ruta", "Ruta de aprendizaje"], ["progreso", "Mi progreso"], ["unirse", "Unirse a un curso"]];
  const picker = isStudent() && state.courses.length
    ? `<div class="course-pick"><label for="course-sel">Curso</label><select id="course-sel" aria-label="Curso activo">${state.courses.map((c) => `<option value="${c.id}" ${c.id === state.courseId ? "selected" : ""}>${esc(c.title)}</option>`).join("")}</select></div>`
    : "";
  app.innerHTML = `<div class="shell"><aside class="side">
    <a class="brand" href="#/${isTeacher() ? "docente" : "inicio"}">AdaptaCode<span class="beta">BETA</span></a><div class="ver">v0.9 · ${isTeacher() ? "docente" : "estudiante"}</div>
    ${picker}
    <nav class="nav" aria-label="Principal">${links.map(([k, n]) => `<a href="#/${k}" data-nav="${k}">${n}</a>`).join("")}</nav>
    <div class="me"><b title="${esc(u.fullName)}">${esc(u.fullName)}</b><span id="me-level" class="small">${isStudent() ? `Nivel ${u.level} · ${esc(u.levelName)} · ${u.xp} XP` : "Docente"}</span>
    <div class="row"><button class="btn sm" id="btn-theme" type="button">Tema</button><button class="btn sm" id="btn-logout" type="button">Salir</button></div></div>
  </aside><main class="main" id="view" tabindex="-1"></main></div>`;
  $("#btn-theme").onclick = toggleTheme;
  $("#btn-logout").onclick = () => logout();
  const sel = $("#course-sel");
  if (sel) sel.onchange = () => setCourse(sel.value);
  shellFor = u.id + ":" + state.courses.map((c) => c.id).join(",");
}

/* ---------- enrutador ---------- */
function parse() {
  const parts = (location.hash.replace(/^#\/?/, "") || "").split("/").filter(Boolean);
  if (parts[0] === "docente" && parts[1] === "curso") return { name: "curso", params: { id: parts[2] } };
  if (parts[0] === "ejercicio") return { name: "ejercicio", params: { id: parts[1] } };
  return { name: parts[0] || "", params: {} };
}

let routeToken = 0;
export async function route() {
  const mine = ++routeToken;
  const { name, params } = parse();

  if (!state.user) {
    if (!PUBLIC.has(name)) return go("/login");
    shellFor = null;
    const mod = await VIEWS[name]();
    if (mine === routeToken) mod.default(app, { ...params, mode: name });
    return;
  }
  if (PUBLIC.has(name) || !VIEWS[name]) return go(isTeacher() ? "/docente" : "/inicio");
  if (isTeacher() && STUDENT_ONLY.has(name)) return go("/docente");
  if (isStudent() && TEACHER_ONLY.has(name)) return go("/inicio");
  if (isStudent() && name !== "unirse" && !state.courseId) return go("/unirse");

  const key = state.user.id + ":" + state.courses.map((c) => c.id).join(",");
  if (shellFor !== key || !$("#view")) drawShell();
  const nav = name === "curso" ? "docente" : name === "ejercicio" ? "ruta" : name;
  document.querySelectorAll("[data-nav]").forEach((a) => {
    if (a.dataset.nav === nav) a.setAttribute("aria-current", "page"); else a.removeAttribute("aria-current");
  });

  const view = $("#view");
  view.innerHTML = loading();
  try {
    const mod = await VIEWS[name]();
    if (mine !== routeToken) return;
    await mod.default(view, params);
    if (mine === routeToken) { scrollTo(0, 0); }
  } catch (err) {
    if (mine !== routeToken) return;
    view.innerHTML = errorBox(err.message || "Error inesperado.");
  }
}

/* ---------- arranque ---------- */
setUnauthorizedHandler(() => { if (state.user) logout("Tu sesión expiró. Inicia sesión de nuevo."); });
addEventListener("hashchange", route);

(async function boot() {
  if (hasToken()) {
    try {
      state.user = await api.me();
      await loadCourses();
    } catch (_) { setToken(null); state.user = null; }
  }
  if (!location.hash || location.hash === "#") location.hash = state.user ? (isTeacher() ? "#/docente" : "#/inicio") : "#/login";
  else route();
})();
