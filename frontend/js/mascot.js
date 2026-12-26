// Mini mascota: oso programador dibujado en canvas (animación suave).
export function mountBear(target, opts = {}) {
  if (!target) return { setTalking() {} };
  const size = opts.size || 132;
  const h = Math.round(size * 1.14);
  const dpr = window.devicePixelRatio || 1;
  const c = document.createElement("canvas");
  c.width = Math.round(size * dpr);
  c.height = Math.round(h * dpr);
  c.style.width = size + "px";
  c.style.height = h + "px";
  c.style.verticalAlign = "top";
  c.setAttribute("aria-label", "Mascota oso programador");
  c.setAttribute("role", "img");
  target.appendChild(c);
  const ctx = c.getContext("2d");
  ctx.scale(dpr, dpr);

  let t = 0;
  let blink = 0;
  let nextBlink = 60;
  let talking = false;

  function roundRect(x,y,w,h,r,fill,stroke){
    ctx.beginPath(); ctx.moveTo(x+r,y); ctx.arcTo(x+w,y,x+w,y+h,r); ctx.arcTo(x+w,y+h,x,y+h,r); ctx.arcTo(x,y+h,x,y,r); ctx.arcTo(x,y,x+w,y,r); ctx.closePath();
    if(fill){ctx.fillStyle=fill; ctx.fill();}
    if(stroke){ctx.strokeStyle=stroke; ctx.stroke();}
  }

  function draw(){
    ctx.clearRect(0,0,size,h);
    const talkBob = talking ? Math.sin(t*0.25)*2.2 : 0;
    const bob = Math.sin(t*0.05)*2.5 + talkBob;
    const cx = size/2;
    const cy = h/2 + bob + 6;

    // shadow
    ctx.fillStyle = "rgba(0,0,0,.10)";
    ctx.beginPath(); ctx.ellipse(cx, h-10 - bob*0.2, 34, 6, 0, 0, Math.PI*2); ctx.fill();

    // ears
    ctx.fillStyle = "#8B5A2B";
    ctx.beginPath(); ctx.arc(cx-28, cy-38, 13, 0, Math.PI*2); ctx.fill();
    ctx.beginPath(); ctx.arc(cx+28, cy-38, 13, 0, Math.PI*2); ctx.fill();
    ctx.fillStyle = "#D8A97A";
    ctx.beginPath(); ctx.arc(cx-28, cy-36, 7, 0, Math.PI*2); ctx.fill();
    ctx.beginPath(); ctx.arc(cx+28, cy-36, 7, 0, Math.PI*2); ctx.fill();

    // body
    ctx.fillStyle = "#A66A3A";
    roundRect(cx-28, cy+10, 56, 44, 18, "#A66A3A");
    // belly
    ctx.fillStyle = "#E7C9A8";
    ctx.beginPath(); ctx.ellipse(cx, cy+34, 16, 18, 0, 0, Math.PI*2); ctx.fill();

    // laptop
    ctx.fillStyle = "#344054";
    roundRect(cx-24, cy+44, 48, 6, 2, "#344054");
    ctx.fillStyle = "#1f2a37";
    roundRect(cx-20, cy+22, 40, 24, 3, "#1f2a37");
    ctx.fillStyle = "#7dd3fc";
    ctx.fillRect(cx-16, cy+26, 32, 16);
    // code lines on screen
    ctx.strokeStyle = "#0f172a";
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(cx-12, cy+31); ctx.lineTo(cx+2, cy+31);
    ctx.moveTo(cx-10, cy+36); ctx.lineTo(cx+10, cy+36);
    ctx.moveTo(cx-10, cy+41); ctx.lineTo(cx+4, cy+41);
    ctx.stroke();

    // head
    ctx.fillStyle = "#A66A3A";
    ctx.beginPath(); ctx.arc(cx, cy-10, 36, 0, Math.PI*2); ctx.fill();
    // muzzle
    ctx.fillStyle = "#E7C9A8";
    ctx.beginPath(); ctx.ellipse(cx, cy+2, 20, 15, 0, 0, Math.PI*2); ctx.fill();

    // eyes
    const eyeY = cy-14;
    const blinkAmt = Math.max(0, Math.sin(blink));
    if (blinkAmt > 0.1) {
      ctx.strokeStyle = "#2b1a10"; ctx.lineWidth = 2.2;
      ctx.beginPath(); ctx.moveTo(cx-16, eyeY); ctx.lineTo(cx-8, eyeY); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(cx+8, eyeY); ctx.lineTo(cx+16, eyeY); ctx.stroke();
    } else {
      ctx.fillStyle = "#2b1a10";
      ctx.beginPath(); ctx.arc(cx-12, eyeY, 3.2, 0, Math.PI*2); ctx.fill();
      ctx.beginPath(); ctx.arc(cx+12, eyeY, 3.2, 0, Math.PI*2); ctx.fill();
      ctx.fillStyle = "#fff";
      ctx.beginPath(); ctx.arc(cx-11, eyeY-1, 1.1, 0, Math.PI*2); ctx.fill();
      ctx.beginPath(); ctx.arc(cx+13, eyeY-1, 1.1, 0, Math.PI*2); ctx.fill();
    }

    // nose
    ctx.fillStyle = "#3b2416";
    ctx.beginPath(); ctx.moveTo(cx, cy-4); ctx.lineTo(cx-5, cy+2); ctx.lineTo(cx+5, cy+2); ctx.closePath(); ctx.fill();
    ctx.strokeStyle = "#3b2416"; ctx.lineWidth = 1.5;
    ctx.beginPath(); ctx.moveTo(cx, cy+2); ctx.lineTo(cx, cy+8); ctx.stroke();

    // mouth (talking animation)
    const mouthOpen = talking ? (Math.sin(t * 0.35) * 0.5 + 0.5) : 0;
    if (mouthOpen > 0.15) {
      ctx.fillStyle = "#5a2d1a";
      ctx.beginPath();
      ctx.ellipse(cx, cy+10, 4.5, 1.5 + mouthOpen * 3.5, 0, 0, Math.PI*2);
      ctx.fill();
      ctx.fillStyle = "#d46a6a";
      ctx.beginPath();
      ctx.ellipse(cx, cy+11 + mouthOpen*1.2, 2.5, 1 + mouthOpen*1.5, 0, 0, Math.PI*2);
      ctx.fill();
    } else {
      ctx.beginPath(); ctx.arc(cx-4, cy+8, 4, 0, Math.PI, false); ctx.stroke();
      ctx.beginPath(); ctx.arc(cx+4, cy+8, 4, 0, Math.PI, false); ctx.stroke();
    }

    // glasses (programmer)
    ctx.strokeStyle = "#1e5aa8"; ctx.lineWidth = 2.2;
    ctx.fillStyle = "rgba(173,216,255,.18)";
    ctx.beginPath(); ctx.roundRect(cx-24, eyeY-9, 18, 16, 5); ctx.fill(); ctx.stroke();
    ctx.beginPath(); ctx.roundRect(cx+6, eyeY-9, 18, 16, 5); ctx.fill(); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(cx-6, eyeY-2); ctx.lineTo(cx+6, eyeY-2); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(cx-24, eyeY-2); ctx.lineTo(cx-33, eyeY-5); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(cx+24, eyeY-2); ctx.lineTo(cx+33, eyeY-5); ctx.stroke();

    // little hard hat / programmer cap
    ctx.fillStyle = "#f4b400";
    roundRect(cx-18, cy-48, 36, 10, 4, "#f4b400");
    roundRect(cx-12, cy-56, 24, 12, 4, "#f4b400");
    ctx.fillStyle = "#d89a00";
    ctx.fillRect(cx-2, cy-56, 4, 12);

    // arms
    ctx.strokeStyle = "#A66A3A"; ctx.lineWidth = 10; ctx.lineCap = "round";
    if (talking) {
      const wave = Math.sin(t * 0.25) * 4;
      ctx.beginPath(); ctx.moveTo(cx-24, cy+20); ctx.quadraticCurveTo(cx-40, cy+26 + wave, cx-18, cy+36); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(cx+24, cy+20); ctx.quadraticCurveTo(cx+40, cy+26 - wave, cx+18, cy+36); ctx.stroke();
    } else {
      ctx.beginPath(); ctx.moveTo(cx-24, cy+20); ctx.quadraticCurveTo(cx-38, cy+30, cx-18, cy+36); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(cx+24, cy+20); ctx.quadraticCurveTo(cx+38, cy+30, cx+18, cy+36); ctx.stroke();
    }

    // speech bubbles when talking
    if (talking) {
      const a = 0.35 + (Math.sin(t*0.2)*0.15 + 0.15);
      ctx.fillStyle = `rgba(91,61,245,${a.toFixed(2)})`;
      const bx = cx + 38 + Math.sin(t*0.15)*2;
      const by = cy - 34 - Math.abs(Math.sin(t*0.12))*3;
      ctx.beginPath(); ctx.arc(bx, by, 3.5, 0, Math.PI*2); ctx.fill();
      ctx.beginPath(); ctx.arc(bx+8, by-7, 2.5, 0, Math.PI*2); ctx.fill();
      ctx.beginPath(); ctx.arc(bx+13, by-13, 1.8, 0, Math.PI*2); ctx.fill();
    }

    t++;
    nextBlink--;
    if (nextBlink <= 0) { blink = Math.PI; nextBlink = 90 + Math.random()*120; }
    if (blink > 0) { blink -= 0.25; if (blink < 0) blink = 0; }
    if (c.isConnected) requestAnimationFrame(draw);
  }
  draw();
  return { canvas: c, setTalking(v) { talking = !!v; } };
}
