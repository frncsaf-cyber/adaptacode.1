// Punto de entrada: sesión, enrutador por hash y estructura general de la aplicación.
import { api, setToken, hasToken, setUnauthorizedHandler } from "./api.js";
import { $, esc, toast, loading, errorBox } from "./ui.js";
import { state, LAST_COURSE_KEY } from "./state.js";
import "./magnet.js?v=2";

const VIEWS = {
  login: () => import("./views/auth.js"),
  registro: () => import("./views/auth.js"),
  inicio: () => import("./views/home.js"),
  lecciones: () => import("./views/lessons.js?v=2"),
  leccion: () => import("./views/lesson.js?v=2"),
  ruta: () => import("./views/roadmap.js"),
  ejercicio: () => import("./views/exercise.js"),
  progreso: () => import("./views/progress.js?v=2"),
  unirse: () => import("./views/join.js"),
  "prueba-nivel": () => import("./views/placement.js"),
  espera: () => import("./views/waiting.js"),
  docente: () => import("./views/teacher-courses.js"),
  curso: () => import("./views/teacher-course.js?v=3"),
};
const PUBLIC = new Set(["login", "registro"]);
const STUDENT_ONLY = new Set(["inicio", "lecciones", "leccion", "ruta", "ejercicio", "progreso", "unirse", "prueba-nivel", "espera"]);
const TEACHER_ONLY = new Set(["docente", "curso"]);

const app = $("#app");
let shellFor = null; // clave del usuario para el que se dibujó la estructura

/* ---------- sesión ---------- */
export async function startSession(authResponse) {
  setToken(authResponse.accessToken);
  state.user = authResponse.user;
  state.placement = null;
  await loadCourses();
  if (isStudent() && state.courses.length === 0) {
    await loadPlacementStatus();
  }
  shellFor = null;
  go(homePath());
}
export function logout(message) {
  setToken(null);
  state.user = null; state.courses = []; state.courseId = null; state.placement = null; shellFor = null;
  if (message) toast(message, "bad");
  go("/login");
}
async function loadCourses() {
  state.courses = await api.courses();
  let saved = null;
  try { saved = Number(localStorage.getItem(LAST_COURSE_KEY)); } catch (_) { /* sin almacenamiento */ }
  state.courseId = state.courses.some((c) => c.id === saved) ? saved : state.courses[0]?.id ?? null;
}
export async function loadPlacementStatus() {
  if (!isStudent()) { state.placement = null; return null; }
  state.placement = await api.placementStatus();
  return state.placement;
}
export async function refreshCourses(selectId) {
  await loadCourses();
  if (selectId) setCourse(selectId, false);
  if (isStudent() && state.courses.length > 0) state.placement = null;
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
const homePath = () => {
  if (isTeacher()) return "/docente";
  if (state.courseId) return "/inicio";
  return state.placement && state.placement.completed ? "/espera" : "/prueba-nivel";
};
export const go = (path) => { if (location.hash === "#" + path) route(); else location.hash = "#" + path; };

/* ---------- estructura ---------- */
function drawShell() {
  const u = state.user;
  const hasCourse = isStudent() && state.courses.length > 0;
  const links = isTeacher()
    ? [["docente", "Mis cursos"]]
    : hasCourse
      ? [["inicio", "Inicio"], ["lecciones", "Lecciones"], ["ruta", "Mi ruta"], ["progreso", "Mi progreso"]]
      : [];
  const picker = hasCourse
    ? `<label class="course-pick" title="Curso activo"><span class="sr">Curso</span><select id="course-sel" aria-label="Curso activo">${state.courses.map((c) => `<option value="${c.id}" ${c.id === state.courseId ? "selected" : ""}>${esc(c.title)}</option>`).join("")}</select></label>`
    : "";
  const firstName = esc((u.fullName || "").split(" ")[0] || "Usuario");
  const chipName = isTeacher() ? "Docente" : firstName;
  app.innerHTML = `<div class="shell${isTeacher() ? " shell-tch" : " shell-tch shell-std"}">
    <header class="topbar">
      <a class="brand" href="#${homePath()}"><span class="brand-mark" aria-hidden="true">&lt;/&gt;</span>AdaptaCode</a>
      ${links.length ? `<nav class="nav" aria-label="Principal">${links.map(([k, n]) => `<a href="#/${k}" data-nav="${k}">${n}</a>`).join("")}</nav>` : ""}
      <div class="topbar-right">
        ${picker}
        ${isStudent() ? `<a class="topbar-link" href="#/unirse">Unirme a un curso</a>` : ""}
        <span class="user-chip" title="${esc(u.fullName)}">${chipName}</span>
        <button class="btn ghost sm" id="btn-logout" type="button">Salir</button>
      </div>
    </header>
    <main class="main" id="view" tabindex="-1"></main>
  </div>`;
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
  if (parts[0] === "leccion") return { name: "leccion", params: { id: parts[1] } };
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
  if (PUBLIC.has(name) || !VIEWS[name]) return go(homePath());
  if (isTeacher() && STUDENT_ONLY.has(name)) return go("/docente");
  if (isStudent() && TEACHER_ONLY.has(name)) return go(homePath());

  if (isStudent()) {
    if (!state.courseId) {
      if (!state.placement) {
        try { await loadPlacementStatus(); } catch (_) { /* se reintenta en la vista */ }
      }
      const completed = !!(state.placement && state.placement.completed);
      if (name === "prueba-nivel" && completed) return go("/espera");
      if (name === "espera" && !completed) return go("/prueba-nivel");
      if (name !== "unirse" && name !== "prueba-nivel" && name !== "espera") {
        return go(completed ? "/espera" : "/prueba-nivel");
      }
    } else if (name === "prueba-nivel" || name === "espera") {
      return go("/inicio");
    }
  }

  const key = state.user.id + ":" + state.courses.map((c) => c.id).join(",");
  if (shellFor !== key || !$("#view")) drawShell();
  const nav = name === "curso" ? "docente" : name === "ejercicio" ? "ruta" : name === "leccion" ? "lecciones" : name;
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
      if (isStudent() && !state.courseId) {
        await loadPlacementStatus();
      }
    } catch (_) { setToken(null); state.user = null; }
  }
  if (!location.hash || location.hash === "#") location.hash = state.user ? "#" + homePath() : "#/login";
  else route();
})();