// Cursor magnético: los botones principales se acercan un poco al puntero.
const SEL = ".btn:not(.ghost):not(.danger):not(:disabled)";
const MAX = 12;
const fino = matchMedia("(hover: hover) and (pointer: fine)");
const quieto = matchMedia("(prefers-reduced-motion: reduce)");
let actual = null;

const soltar = () => { if (actual) actual.style.translate = ""; actual = null; };

addEventListener("pointermove", (e) => {
  if (!fino.matches || quieto.matches) return soltar();
  const btn = e.target.closest?.(SEL);
  if (btn !== actual) { soltar(); actual = btn; }
  if (!btn) return;
  const r = btn.getBoundingClientRect();
  const x = (e.clientX - r.left - r.width / 2) / (r.width / 2);
  const y = (e.clientY - r.top - r.height / 2) / (r.height / 2);
  btn.style.translate = `${(x * MAX).toFixed(1)}px ${(y * MAX).toFixed(1)}px`;
}, { passive: true });
document.addEventListener("pointerleave", soltar);
