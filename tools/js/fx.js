// ---------- muzzle fire, smoke and dust: a live particle system. It is the particles.py template (JSON emitters: bursts, rates, angle / speed / lifetime ranges,
// gravity, drag, wobble, size / alpha / colour over life) run inside the game, so every shot is simulated afresh with some randomness and is turned to the barrel's angle.
// Units inside a shot are template px (the particles.py "world" px) measured from the muzzle; they are scaled by `sc` to game px, so a bigger gun is the same effect, bigger.
// The flash is added light (drawn on S.gfxA, blend ADD, a template emitter with blend "additive"); fire, smoke, dust, sparks are normal paint (S.gfx).
const FX = { q: 0.7, cap: 1100, hard: 2600, live: 0, shots: [], recent: [], h: 1 / 48, maxShots: 400, budget: 900 };        // q = how many of the template's particles are really made (a phone-friendly 70 %); cap = most live particles at once
const fxTex = (k) => ((PARTS.fx = PARTS.fx || {})[k] = PARTS.fx[k] || partTex(FX_ART[k].uri, false));
const fxHex = (h) => { h = h.replace("#", ""); if (h.length === 3) h = h.split("").map((c) => c + c).join(""); return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16)]; };
const fxStops = (st) => typeof st === "string" ? [[0, fxHex(st)]] : st.map((s, i) => typeof s === "string" ? [i / Math.max(1, st.length - 1), fxHex(s)] : [s.t, fxHex(s.color)]);
const fxCurve = (v) => !Array.isArray(v) ? [[0, v]] : Array.isArray(v[0]) ? v : v.length === 1 ? [[0, v[0]]] : v.map((x, i) => [i / (v.length - 1), x]);
function fxEval(pts, t) {
  if (pts.length === 1 || t <= pts[0][0]) return pts[0][1];
  for (let i = 1; i < pts.length; i++) if (t <= pts[i][0]) { const a = pts[i - 1], b = pts[i], k = b[0] === a[0] ? 0 : (t - a[0]) / (b[0] - a[0]); return a[1] + (b[1] - a[1]) * k; }
  return pts[pts.length - 1][1];
}
function fxColor(st, t) {
  let c = st[st.length - 1][1];
  if (t <= st[0][0]) c = st[0][1];
  else for (let i = 1; i < st.length; i++) if (t <= st[i][0]) { const a = st[i - 1], b = st[i], k = b[0] === a[0] ? 0 : (t - a[0]) / (b[0] - a[0]); c = [a[1][0] + (b[1][0] - a[1][0]) * k, a[1][1] + (b[1][1] - a[1][1]) * k, a[1][2] + (b[1][2] - a[1][2]) * k]; break; }
  return (Math.round(c[0]) << 16) | (Math.round(c[1]) << 8) | Math.round(c[2]);
}
const fxR = (v, d) => v === undefined || v === null ? (d || 0) : Array.isArray(v) ? v[0] + (v[1] - v[0]) * Math.random() : v;
const FX_FIRE = [{ t: 0, color: "#ffffff" }, { t: 0.2, color: "#ffe27a" }, { t: 0.55, color: "#ff7a1a" }, { t: 1, color: "#8a2410" }];
const FX_FIRE_DIRTY = [{ t: 0, color: "#fff0b8" }, { t: 0.25, color: "#ff9a2a" }, { t: 0.6, color: "#c2411a" }, { t: 1, color: "#3a1a10" }];
const FX_SMOKE_GREY = ["#d8d2c8", "#8a847c", "#4a4642"], FX_SMOKE_DARK = ["#9a948c", "#58534e", "#2a2826"], FX_SMOKE_BROWN = ["#cfc4b0", "#7a7062", "#403a34"], FX_DUST = ["#d6c39a", "#9a8560", "#6a5a40"];
// a puff of ground dust. pos y = null means "at the deck" (the game puts it under the gun)
const fxDust = (x, area, n, t, ang, speed, size, life) => ({ name: "dust", pos: [x, null], area: "rect", area_size: area, bursts: [{ time: t, count: n }], angle: ang, speed, lifetime: life, gravity: [0, -3], drag: 2.2, shape: "circle", soft: 0.8, size, color: FX_DUST, alpha: [0.7, 0.4, 0], layer: 1 });
// the guns. `ext` = how far the fire reaches in template px (the game scales this to the gun's blast length). Add a gun: copy one, change the numbers, name it in CANNONS with `blast: "<key>"`.
const FXG = {
  carronade: { ext: 33, dur: 1.2, flash_n: 3, flash_size: [11, 5], flash_life: 0.1, fire_n: 110, fire_spread: 34, fire_speed: [70, 150], fire_life: [0.14, 0.32], fire_size: [7, 4, 1.5], spark_n: 14, spark_speed: [50, 110], spark_gravity: 90, smoke_n: 36, smoke_spread: 44, smoke_speed: [30, 85], smoke_life: [0.7, 1.1], smoke_rise: 10, smoke_size: [4, 9, 13], smoke_color: FX_SMOKE_GREY, smoke_alpha: [0.8, 0.55, 0], wisp_end: 0.5, wisp_rate: 50, ember_n: 6, extra: [] },
  bombard: { ext: 40, dur: 1.6, flash_n: 3, flash_size: [13, 6], flash_life: 0.12, fire_n: 90, fire_spread: 40, fire_speed: [45, 110], fire_life: [0.2, 0.45], fire_size: [9, 6, 2], fire_color: FX_FIRE_DIRTY, spark_n: 40, spark_speed: [30, 100], spark_gravity: 70, smoke_n: 50, smoke_spread: 50, smoke_speed: [25, 75], smoke_life: [1.0, 1.5], smoke_rise: 8, smoke_size: [6, 12, 17], smoke_color: FX_SMOKE_BROWN, smoke_alpha: [0.85, 0.65, 0], wisp_end: 0.8, wisp_rate: 45, ember_n: 10,
    extra: [{ name: "stone_chips", pos: [3, 0], bursts: [{ time: 0, count: 18 }], rel: [-40, 40], speed: [40, 110], lifetime: [0.4, 0.9], gravity: [0, 120], drag: 0.6, shape: "square", size: [1.4, 0.8], color: ["#8a7a66", "#5a4e40"], alpha: [1, 1, 0.6], layer: 3 }] },
  rodman: { ext: 78, dur: 1.9, flash_n: 5, flash_size: [26, 10], flash_life: 0.14, fire_n: 260, fire_spread: 26, fire_speed: [140, 320], fire_life: [0.22, 0.55], fire_size: [11, 7, 2.5], spark_n: 50, spark_speed: [100, 240], spark_gravity: 100, smoke_n: 70, smoke_spread: 45, smoke_speed: [60, 170], smoke_life: [1.0, 1.6], smoke_rise: 10, smoke_size: [8, 16, 22], smoke_color: FX_SMOKE_DARK, smoke_alpha: [0.8, 0.55, 0], smoke_radius: 5, wisp_end: 0.7, wisp_rate: 60, ember_n: 14,
    extra: [{ name: "shockwave", pos: [3, 0], area: "circle", radius: 4, edge_only: true, radial: true, bursts: [{ time: 0.01, count: 60 }], angle: [0, 0], speed: [150, 190], lifetime: [0.2, 0.3], drag: 5, shape: "circle", soft: 0.8, size: [3, 5, 6], color: ["#ffffff", "#e8e4dc"], alpha: [0.45, 0.3, 0], layer: 6 },
      fxDust(26, [60, 3], 46, 0.02, [-170, -10], [15, 70], [5, 10, 15], [0.9, 1.5])] },
  mallet: { ext: 89, dur: 2.1, flash_n: 5, flash_size: [22, 9], flash_life: 0.14, fire_n: 260, fire_spread: 18, fire_speed: [170, 360], fire_life: [0.3, 0.75], fire_size: [10, 6, 2], spark_n: 40, spark_speed: [60, 200], spark_gravity: 110, smoke_n: 64, smoke_spread: 26, smoke_speed: [60, 170], smoke_life: [1.2, 1.9], smoke_rise: 12, smoke_size: [7, 14, 20], smoke_color: FX_SMOKE_DARK, smoke_alpha: [0.8, 0.55, 0], smoke_radius: 5, wisp_end: 0.9, wisp_rate: 60, ember_n: 12,
    extra: [fxDust(0, [10, 2], 34, 0.02, [-12, 12], [50, 120], [5, 10, 14], [0.9, 1.4]), fxDust(0, [10, 2], 34, 0.02, [168, 192], [50, 120], [5, 10, 14], [0.9, 1.4])] },
};
function fxLerp(a, b, t) {                                         // blend two gun templates (numbers and number lists); anything else comes from the nearer one
  if (typeof a === "number" && typeof b === "number") return a + (b - a) * t;
  if (Array.isArray(a) && Array.isArray(b) && a.length === b.length && a.every((x) => typeof x === "number") && b.every((x) => typeof x === "number")) return a.map((x, i) => x + (b[i] - x) * t);
  return t < 0.5 ? a : b;
}
// the template for a gun type: its own (ct.blast) or, for the others, a mix of the carronade and the Rodman by size; the mortars (steep guns) follow the Mallet's mortar
function fxGun(ct) {
  if (ct.blast && FXG[ct.blast]) return FXG[ct.blast];
  if (ct.emin >= 50 && ct.shell) return FXG.mallet;
  const t = clamp((ct.len * 0.7 + ct.wid * 2 - 30) / 190, 0, 1), a = FXG.carronade, b = FXG.rodman, g = {};
  for (const k of Object.keys(b)) g[k] = fxLerp(a[k], b[k], t);
  g.extra = t < 0.5 ? a.extra : b.extra; return g;
}
// the template -> emitter list (the particles.py build()). d = the barrel angle in degrees (right-facing frame, up is negative); all positions are from the muzzle
function fxBuild(g, d, drop, sc, K) {
  const n = (c) => Math.max(1, Math.round(c * FX.q * K.n)), ang = (lo, hi) => [d + lo, d + hi], E = [];
  E.push({ pos: [0, 0], bursts: [{ time: 0, count: n(g.flash_n) }], angle: ang(-20, 20), speed: [0, 20], lifetime: [0.07, g.flash_life], shape: "circle", soft: 0.9, size: g.flash_size, color: ["#ffffff", "#ffe27a"], alpha: [0.9, 0.7, 0], blend: "additive", layer: 5 });
  E.push({ pos: [0, 0], bursts: [{ time: 0, count: n(g.fire_n) }], angle: ang(-g.fire_spread, g.fire_spread), speed: g.fire_speed, lifetime: g.fire_life, drag: 3, shape: "circle", soft: 0.9, size: g.fire_size, color: g.fire_color || FX_FIRE, alpha: [0.8, 0.75, 0], layer: 4 });          // (additive light washes out to white over a bright sea, so the fire is painted; only the flash is added light)
  E.push({ pos: [0, 0], bursts: [{ time: 0, count: n(g.spark_n) }], angle: ang(-45, 45), speed: g.spark_speed, lifetime: [0.3, 0.8], gravity: [0, g.spark_gravity], drag: 1.2, shape: "circle", size: [0.9, 0.4], color: ["#ffffff", "#ffd84a", "#ff7a1a"], alpha: [1, 1, 0], layer: 3 });
  E.push({ pos: [0, 0], area: "circle", radius: g.smoke_radius || 3, bursts: [{ time: 0.02, count: n(g.smoke_n) }], angle: ang(-g.smoke_spread, g.smoke_spread), speed: g.smoke_speed, lifetime: g.smoke_life, gravity: [0, -g.smoke_rise], drag: 2.2, shape: "circle", soft: 0.9, size: g.smoke_size, color: g.smoke_color, alpha: g.smoke_alpha || [0.7, 0.45, 0], layer: 1 });
  E.push({ pos: [0, 0], area: "circle", radius: 2, start: 0.06, end: g.wisp_end, rate: g.wisp_rate * FX.q * K.n, angle: [-90, 10], speed: [4, 18], lifetime: [0.5, 1.0], gravity: [0, -14], drag: 1.0, wobble: 20, shape: "circle", soft: 1.0, size: [2, 5, 7], color: g.smoke_color.slice(0, 2), alpha: [0.5, 0.35, 0], layer: 0 });
  E.push({ pos: [0, 0], bursts: [{ time: 0.03, count: n(g.ember_n) }], angle: [-80, 40], speed: [10, 35], lifetime: [0.5, 1.1], gravity: [0, -12], drag: 0.8, wobble: 25, wobble_freq: 8, shape: "circle", size: 0.7, color: ["#ffd84a", "#ff5a1a"], alpha: [1, 1, 0], layer: 2 });
  for (const x of g.extra || []) {
    const e = Object.assign({}, x, { pos: [x.pos[0], x.pos[1] === null ? drop / sc : x.pos[1]] });
    if (x.rel) e.angle = ang(x.rel[0], x.rel[1]);                   // a fan along the barrel
    e.bursts = x.bursts.map((b) => ({ time: b.time, count: n(b.count) })); E.push(e);
  }
  for (const e of E) { e.cur = { size: fxCurve(e.size === undefined ? 4 : e.size), alpha: fxCurve(e.alpha === undefined ? 1 : e.alpha), col: fxStops(e.color || "#ffffff") }; e.bi = 0; e.acc = 0; if (e.bursts) e.bursts.sort((a, b) => a.time - b.time); }
  return E;
}
function fxMake(sh, e) {
  if (FX.live >= (e.layer <= 1 ? FX.cap : FX.hard)) return;          // crowded: smoke and dust go first, the flash and fire of a shot are always made
  let px = e.pos[0], py = e.pos[1];
  if (e.area === "circle") { const a = Math.random() * 6.2832, r = e.edge_only ? e.radius : e.radius * Math.sqrt(Math.random()); px += Math.cos(a) * r; py += Math.sin(a) * r; }
  else if (e.area === "rect") { px += (Math.random() - 0.5) * e.area_size[0]; py += (Math.random() - 0.5) * e.area_size[1]; }
  let a = fxR(e.angle, 0) * Math.PI / 180;
  if (e.radial && (px - e.pos[0] || py - e.pos[1])) a = Math.atan2(py - e.pos[1], px - e.pos[0]);
  const sp = fxR(e.speed, 0) * sh.K.s, life = Math.max(1e-3, fxR(e.lifetime, 1));
  const p = { x: px, y: py, vx: Math.cos(a) * sp, vy: Math.sin(a) * sp, age: 0, life, e, ph: Math.random() * 6.2832 };
  sh.lay[e.layer || 0].push(p); sh.live++; FX.live++;
}
// one live shot: template turned to the barrel. x, y = the muzzle (game px), ang = the barrel angle (rad, up is negative), drop = how far the deck is below the muzzle
function fxSpawn(x, y, ang, ct, drop) {
  const g = fxGun(ct), flip = Math.cos(ang) < 0, ar = flip ? Math.atan2(Math.sin(ang), -Math.cos(ang)) : ang;
  // many guns at once (a broadside): every gun still gets its fire, each with fewer particles so the whole volley stays within FX.budget
  const now = S.t || 0; FX.recent = FX.recent.filter((q) => now - q < 0.5); FX.recent.push(now);
  const n0 = g.fire_n + g.smoke_n + g.spark_n + g.flash_n + g.ember_n + g.wisp_rate * 0.6 + 30, lod = clamp(FX.budget / (FX.recent.length * n0 * FX.q), 0.12, 1);
  const sc = clamp(blastSize(ct).L / g.ext, 0.3, 8), K = { n: (0.85 + Math.random() * 0.3) * lod, s: 0.9 + Math.random() * 0.2, big: Math.min(1.7, Math.pow(1 / lod, 0.3)) };   // every shot a little different; thinner puffs are drawn a little bigger so a crowded volley still reads as fire
  if (FX.shots.length >= FX.maxShots) FX.shots.shift();
  FX.shots.push({ x, y, sx: flip ? -1 : 1, sc, t: 0, acc: 0, dur: g.dur, ang, K, live: 0, lay: [[], [], [], [], [], [], []], em: fxBuild(g, ar * 180 / Math.PI, drop, sc, K) });
}
function fxStepShot(sh, h) {
  const t = sh.t;
  for (const e of sh.em) {
    if (e.bursts) while (e.bi < e.bursts.length && e.bursts[e.bi].time <= t + h) { if (e.bursts[e.bi].time >= t - 1e-9) for (let i = 0; i < e.bursts[e.bi].count; i++) fxMake(sh, e); e.bi++; }
    if (e.rate && t >= (e.start || 0) && (e.end === undefined || t < e.end)) { e.acc += e.rate * h; while (e.acc >= 1) { e.acc -= 1; fxMake(sh, e); } }
  }
  for (const L of sh.lay) {
    let w = 0;
    for (let i = 0; i < L.length; i++) {
      const p = L[i], e = p.e;
      if (e.gravity) { p.vx += e.gravity[0] * h; p.vy += e.gravity[1] * h; }
      if (e.drag) { const k = Math.max(0, 1 - e.drag * h); p.vx *= k; p.vy *= k; }
      if (e.wobble) p.vx += Math.sin(p.age * (e.wobble_freq || 4) + p.ph) * e.wobble * h;
      p.x += p.vx * h; p.y += p.vy * h; p.age += h;
      if (p.age < p.life) L[w++] = p;
    }
    L.length = w;
  }
  sh.live = sh.lay.reduce((n, L) => n + L.length, 0); sh.t += h;
}
function fxStep(dt) {
  if (!FX.shots.length) { FX.live = 0; return; }
  FX.live = FX.shots.reduce((n, sh) => n + sh.live, 0);
  for (const sh of FX.shots) { sh.acc += Math.min(dt, 0.1); let n = 0; while (sh.acc >= FX.h && n++ < 5) { fxStepShot(sh, FX.h); sh.acc -= FX.h; } }
  FX.shots = FX.shots.filter((sh) => sh.live > 0 || sh.t < sh.dur * 0.1 + 0.2);
}
const FX_SOFT = { 0.8: "s8", 0.9: "s9", 1: "s10" };
function fxDraw(dr, drAdd) {
  if (!FX.shots.length) return;
  const gN = dr.getRendererObject && dr.getRendererObject(), gA = drAdd && drAdd.getRendererObject ? drAdd.getRendererObject() : gN;
  if (!gN || PARTS.dead) return;
  const T = {}; for (const k of Object.keys(FX_ART)) { const t = fxTex(k); T[k] = texReady(gN, t) ? t : null; }
  for (let L = 0; L < 7; L++) for (const sh of FX.shots) {
    const lay = sh.lay[L], sc = sh.sc, szc = sc * sh.K.big;
    for (let i = 0; i < lay.length; i++) {
      const p = lay[i], e = p.e, k = p.age / p.life; if (k >= 1) continue;
      const size = fxEval(e.cur.size, k) * szc, al = fxEval(e.cur.alpha, k); if (size <= 0.2 || al <= 0) continue;
      const key = e.shape === "square" ? "sq" : e.soft ? FX_SOFT[e.soft] || "s9" : "hc", t = T[key]; if (!t) continue;
      const g = e.blend === "additive" ? gA : gN, x = sh.x + sh.sx * p.x * sc, y = sh.y + p.y * sc, r = size / 2, s = size / FX_ART[key].w;
      try {
        g.beginTextureFill({ texture: t, color: fxColor(e.cur.col, k), alpha: Math.min(1, al), matrix: new PIXI.Matrix(s, 0, 0, s, x - r, y - r) });
        g.moveTo(x - r, y - r); g.lineTo(x + r, y - r); g.lineTo(x + r, y + r); g.lineTo(x - r, y + r); g.closePath(); g.endFill();
      } catch (er) { PARTS.dead = true; return; }
    }
  }
}
