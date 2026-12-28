// Cliente HTTP de la API de AdaptaCode. Maneja el token JWT y los errores de forma uniforme.
const BASE = "/api/v1";
const TOKEN_KEY = "adaptacode.token";

let token = null;
try { token = localStorage.getItem(TOKEN_KEY); } catch (_) { /* almacenamiento no disponible */ }

let onUnauthorized = () => {};
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn; };
export const hasToken = () => !!token;

export function setToken(value) {
  token = value || null;
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  } catch (_) { /* sin almacenamiento: la sesión dura mientras la página siga abierta */ }
}

export class ApiError extends Error {
  constructor(status, body) {
    super((body && body.message) || "No se pudo completar la solicitud.");
    this.status = status;
    this.code = body && body.code;
    this.details = (body && body.details) || null;
  }
}

async function request(method, path, body, raw = false) {
  const headers = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (token) headers.Authorization = "Bearer " + token;
  let res;
  try {
    res = await fetch(BASE + path, { method, headers, body: body !== undefined ? JSON.stringify(body) : undefined });
  } catch (_) {
    throw new ApiError(0, { code: "NETWORK", message: "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo." });
  }
  if (res.status === 401 && token && !path.startsWith("/auth/")) onUnauthorized();
  if (!res.ok) {
    let payload = null;
    try { payload = await res.json(); } catch (_) { /* respuesta sin cuerpo JSON */ }
    throw new ApiError(res.status, payload);
  }
  if (raw) return res;
  if (res.status === 204) return null;
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

const get = (p) => request("GET", p);
const post = (p, b) => request("POST", p, b === undefined ? {} : b);
const put = (p, b) => request("PUT", p, b);
const patch = (p, b) => request("PATCH", p, b);
const del = (p) => request("DELETE", p);

export const api = {
  login: (email, password) => post("/auth/login", { email, password }),
  register: (data) => post("/auth/register", data),
  me: () => get("/auth/me"),
  courses: () => get("/courses"),
  createCourse: (data) => post("/courses", data),
  updateCourseLevel: (courseId, level) => patch(`/teacher/courses/${courseId}/level`, { level }),
  joinCourse: (joinCode) => post("/courses/join", { joinCode }),
  roadmap: (courseId) => get(`/courses/${courseId}/roadmap`),
  exercise: (id) => get(`/exercises/${id}`),
  saveDraft: (id, code) => put(`/exercises/${id}/draft`, { code }),
  submitAttempt: (id, payload) => post(`/exercises/${id}/attempts`, payload),
  tutorMessages: (id) => get(`/exercises/${id}/tutor/messages`),
  tutorHint: (id) => post(`/exercises/${id}/tutor/hint`),
  tutorChat: (id, message, currentCode) => post(`/exercises/${id}/tutor/chat`, { message, currentCode }),
  progress: (courseId) => get(`/students/me/progress?courseId=${encodeURIComponent(courseId)}`),
  dashboard: (courseId) => get(`/teacher/courses/${courseId}/dashboard`),
  pendingStudents: () => get("/teacher/pending-students"),
  assignStudent: (courseId, studentId) => post(`/teacher/courses/${courseId}/assign-student`, { studentId }),
  placementStatus: () => get("/placement/status"),
  placementQuestions: () => get("/placement/questions"),
  submitPlacement: (answers) => post("/placement/submit", { answers }),
  lessons: () => get("/lessons"),
  startLesson: (lessonId) => post(`/lessons/${lessonId}/start`),
  answerLesson: (lessonId, attemptId, payload) => post(`/lessons/${lessonId}/attempts/${attemptId}/answer`, payload),
  teacherLessons: (courseId) => get(`/teacher/courses/${courseId}/lessons`),
  generateLesson: (courseId, material) => post(`/teacher/courses/${courseId}/lessons/generate`, { material }),
  publishLesson: (courseId, data) => post(`/teacher/courses/${courseId}/lessons`, data),
  setLessonVideo: (courseId, lessonId, videoUrl) => put(`/teacher/courses/${courseId}/lessons/${lessonId}/video`, { videoUrl }),
  removeLesson: (courseId, lessonId) => del(`/teacher/courses/${courseId}/lessons/${lessonId}`),
  async downloadCsv(courseId) {
    const res = await request("GET", `/teacher/courses/${courseId}/export`, undefined, true);
    return res.blob();
  },
};
