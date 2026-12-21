// Ejecuta el código del estudiante en un Web Worker aislado, con límite de 2 s,
// y devuelve el resultado en el formato que espera POST /exercises/{id}/attempts.
const WORKER_SRC = `
const safe = (v) => { try { const s = JSON.stringify(v); return s === undefined ? null : JSON.parse(s); } catch (_) { return String(v); } };
onmessage = (e) => {
  const { code, fn, cases } = e.data;
  const logs = [];
  const fakeConsole = { log: (...a) => logs.push(a.map(String).join(" ")) };
  let f;
  const t0 = performance.now();
  try {
    f = new Function("console", code + "\\n;return typeof " + fn + ' === "function" ? ' + fn + " : undefined")(fakeConsole);
  } catch (err) { postMessage({ fatalError: { name: err.name, message: err.message } }); return; }
  if (!f) { postMessage({ fatalError: { name: "NoFn", message: fn } }); return; }
  const results = [];
  for (const [args, expected] of cases) {
    try {
      const got = f(...JSON.parse(JSON.stringify(args)));
      results.push({ args, expected, actual: safe(got), actualUndefined: got === undefined,
        passed: JSON.stringify(got) === JSON.stringify(expected), errorName: null, errorMessage: null });
    } catch (err) {
      results.push({ args, expected, actual: null, actualUndefined: false, passed: false, errorName: err.name, errorMessage: err.message });
    }
  }
  postMessage({ results, logs: logs.slice(0, 50), executionMs: Math.round(performance.now() - t0) });
};`;

const TIMEOUT_MS = 2000;

export function runCode({ code, fnName, cases }) {
  return new Promise((resolve) => {
    let worker, url;
    const finish = (payload) => {
      clearTimeout(timer);
      if (worker) worker.terminate();
      if (url) URL.revokeObjectURL(url);
      resolve({ submittedCode: code, executionMs: 0, timedOut: false, fatalError: null, logs: [], results: [], ...payload });
    };
    let timer;
    try {
      url = URL.createObjectURL(new Blob([WORKER_SRC], { type: "text/javascript" }));
      worker = new Worker(url);
    } catch (_) {
      return finish({ fatalError: { name: "Worker", message: "Tu navegador no permitió ejecutar el código." } });
    }
    timer = setTimeout(() => finish({ timedOut: true, executionMs: TIMEOUT_MS }), TIMEOUT_MS);
    worker.onmessage = (e) => finish(e.data);
    worker.onerror = (e) => finish({ fatalError: { name: "Error", message: e.message || "Error al ejecutar" } });
    worker.postMessage({ code, fn: fnName, cases });
  });
}
