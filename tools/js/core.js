const BUILD_ID = "@@BUILD@@";
// ================= CORE: constants, geometry, materials, design model, saving =================
const PXG = 980;                  // gravity in px/s^2 (must match the scene's Physics2 gravity 9.8 m/s^2 at 100 px/m)
const A2M = 1e-4;                 // px^2 -> m^2
const RHO = 1.0;                  // water density: kg per m^2 of displaced area (2D world)
const SEA = 560;                  // calm water Y
const WAVES = [[10, 560, 60], [3, 300, -100]];  // [amplitude px, wavelength px, speed px/s]
const COL_W = 12;                 // width of one water column (px)
const W_TENS = 0.02, W_DAMP = 0.06, W_SPREAD = 0.12, W_MAXD = 22;   // damped: ripples die fast instead of rolling on
const SPLASH_V = 0.4, SPLASH_R = 0.5;                                 // splash strength / width scale

// How ships feel in water. KV = up/down damping (bigger = settles faster, less trampoline),
// KH = damping when sliding sideways through water, WDAMP = extra spin damping, STRIP = buoyancy slice width (px).
const BUOY = { KV: 8, KH: 0.7, KHQ: 0.002, WDAMP: 0.35, STRIP: 8, SUNK_LIFT: 0.05, FLOOD: 0.5 };

// Hull materials. dens = mass per area relative to water (below 1 floats, above 1 sinks on its own),
// hp = hit points per 1000 px^2, cost = gold per 1000 px^2 * 10.
const MATS = {
  cork:    { name: "Cork",     dens: 0.10, hp: 24,  cost: 0.9, col: [214, 184, 120], tex: 4 },
  oak:     { name: "Oak",      dens: 0.26, hp: 56, cost: 1.0, col: [146, 98, 56], tex: 1 },
  iron:    { name: "Iron",     dens: 1.15, hp: 136, cost: 2.2, col: [120, 134, 152] },
  ballast: { name: "Ballast",  dens: 2.6,  hp: 96, cost: 1.5, col: [70, 68, 78] },
  // wreckage: not buildable (not in MAT_LIST). Broken masts, sails and guns are waterlogged and heavy, so they sink.
  wreck:   { name: "Wreckage", dens: 1.5,  hp: 1,  cost: 0,   col: [104, 72, 42] },
  cloth:   { name: "Sailcloth", dens: 1.25, hp: 1, cost: 0,   col: [226, 218, 196] },
  metal:   { name: "Gun metal", dens: 3.0, hp: 1,  cost: 0,   col: [74, 78, 88] },
};
function convexHull(pts) {            // monotone chain
  const p = pts.slice().sort((a, b) => a[0] - b[0] || a[1] - b[1]);
  if (p.length < 3) return p;
  const cr = (o, a, b) => (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]);
  const lo = [], up = [];
  for (const q of p) { while (lo.length >= 2 && cr(lo[lo.length - 2], lo[lo.length - 1], q) <= 0) lo.pop(); lo.push(q); }
  for (let i = p.length - 1; i >= 0; i--) { const q = p[i]; while (up.length >= 2 && cr(up[up.length - 2], up[up.length - 1], q) <= 0) up.pop(); up.push(q); }
  lo.pop(); up.pop();
  return lo.concat(up);
}
// wood textures (src/woods.js): a block uses its own .tex (index, -1 = flat colour) or its material's default. .tint = [r,g,b] multiplies the wood (or replaces the flat colour).
const texOk = (t) => Number.isInteger(t) && (t === -1 || (t >= 0 && t < WOODS.length) || (t >= WOOD_VERT && t - WOOD_VERT < WOODS.length));      // a texture number: -1 flat colour, a picture, or a picture with its planks standing up
const blockTex = (bl) => (bl.tex !== undefined ? bl.tex : MATS[bl.mat].tex !== undefined ? MATS[bl.mat].tex : -1);
const goodTint = (t) => Array.isArray(t) && t.length === 3 && t.every((v) => isFinite(v) && v >= 0 && v <= 255);
const MAT_LIST = ["cork", "oak", "iron", "ballast"];

// Cannon tiers (the "upgrade"): mass in kg, dmg/spd/reload are multipliers on the ammo.
const SHELL_MORTAR = { name: "Mortar bomb", obj: "BallShell", spd: 1.0, dmg: 20, hull: 1.0, can: 1.0, reload: 1.0, blast: { r: 170, dmg: 70, push: 2.2 } };
const SHELL_RODMAN = { name: "Rodman shot", obj: "BallRodman", spd: 1.0, dmg: 170, hull: 1.6, can: 1.2, reload: 1.0 };                                  // 1,080 lb solid iron ball of the 20-inch Rodman
const SHELL_JAIVANA = { name: "Jaivana shot", obj: "BallJaivana", spd: 1.15, dmg: 50, hull: 1.4, can: 1.1, reload: 1.0 };                              // the 50 kg iron ball of Jaigarh's great gun
const SHELL_MALLET = { name: "Mallet shell", obj: "BallMallet", spd: 0.95, dmg: 40, hull: 1.0, can: 1.0, reload: 1.0, blast: { r: 300, dmg: 140, push: 4.0 } };   // the 2,940 lb shell of Mallet's 36-inch mortar
const SHELL_CARCASS = { name: "Carcass shell", obj: "BallShell", spd: 1.0, dmg: 10, hull: 0.5, can: 0.5, reload: 1.0, fire: { life: 16, frac: 0.55, spread: 80, every: 2.2 } };   // incendiary: lodges in the target and burns it (damage over time)
// space = deck width it needs; decks = how many decks tall (needs that much hull below it); emin/emax = elevation limits in degrees; rec = recoil, cal = shot diameter scale
const CANNONS = [
  { name: "Swivel gun", dr: 0.193,  mass: 0.001, hp: 35,  len: 28,  wid: 6,  dmg: 0.85, spd: 0.8, reload: 0.75, cost: 100,  cal: 0.7, space: 14, decks: 1, objs: { 0: "BallSmall" } },
  { name: "Culverin", dr: 0.187,    mass: 0.025, hp: 60,  len: 38,  wid: 8,  dmg: 1.00, spd: 1.0, reload: 1.00, cost: 200,  cal: 1.0, space: 16, decks: 1, art: "culverin", sideArt: "gun_culverin" },
  { name: "Long gun", dr: 0.19,    mass: 0.035, hp: 85,  len: 50,  wid: 10, dmg: 1.30, spd: 1.28, reload: 1.50, cost: 380,  cal: 1.2, space: 18, decks: 1, sideArt: "gun_long" },
  { name: "Carronade", dr: 0.432,   mass: 0.02, hp: 75,  len: 26,  wid: 15, dmg: 1.90, spd: 0.62, reload: 0.90, cost: 280,  cal: 1.5, space: 22, decks: 1, rec: 1.2, objs: { 2: "BallChain4" }, blast: "carronade", sideArt: "gun_carronade", sk: 1.5 },
  { name: "Bombard", dr: 0.621,     mass: 0.09, hp: 130, len: 42,  wid: 20, dmg: 2.70, spd: 0.55, reload: 2.60, cost: 520,  cal: 1.9, space: 30, decks: 1, rec: 1.8, emin: 5, emax: 60, blast: "bombard", sideArt: "gun_bombard" },
  { name: "36-pounder", dr: 0.185,  mass: 0.04, hp: 150, len: 70,  wid: 14, dmg: 2.40, spd: 1.6, reload: 2.20, cost: 680,  cal: 1.55, space: 28, decks: 1, rec: 1.6, emin: 0, emax: 50, sideArt: "gun_long", sk: 1.08 },
  { name: "Mortar", dr: 0.688,      mass: 0.036, hp: 150, len: 30,  wid: 26, dmg: 1.00, spd: 0.85, reload: 3.50, cost: 1100, cal: 1.7, space: 44, decks: 2, rec: 2.2, emin: 55, emax: 88, shell: SHELL_MORTAR, side: false },
  { name: "Basilisk", dr: 0.264,    mass: 0.08, hp: 230, len: 120, wid: 22, dmg: 4.20, spd: 2.1, reload: 4.50, cost: 1900, cal: 2.1, space: 64, decks: 1, rec: 3.0, emin: 0, emax: 25, side: false },
  { name: "Carcass mortar", dr: 0.632, mass: 0.013, hp: 140, len: 30, wid: 26, dmg: 0.6, spd: 0.85, reload: 5.0, cost: 1300, cal: 1.5, space: 44, decks: 2, rec: 2.0, emin: 55, emax: 88, shell: SHELL_CARCASS, side: false },
  // the great guns of history: each fires only its own shot, and each needs a hull, decks and timbers built for it (see the interior editor: they are heavy)
  // real sizes at the scale of the 13-inch sea mortar (3 ft 7 in barrel = 30 px, so 1 m = 27.5 px): len = barrel from the trunnion, wid = body diameter, ph = height of the trunnion above the deck, space = footprint along the deck
  { name: "Mallet's mortar", dr: 0.864, mass: 0.43, hp: 520, len: 75, wid: 44, dmg: 1.0, spd: 0.9, reload: 14, cost: 7500, cal: 1.8, space: 125, decks: 3, rec: 3.0, emin: 40, emax: 50, shell: SHELL_MALLET, side: false, look: "mallet", ph: 29.6, art: "mallet", art2: "mallet_c", fwd: true, blast: "mallet" },        // 11 ft barrel in a sloped cast-iron bed, 14-15 ft overall, 6-7 ft high
  { name: "Jaivana", dr: 0.199, mass: 0.7, hp: 480, len: 91, wid: 20, dmg: 2.0, spd: 2.6, reload: 10, cost: 6500, cal: 1.3, space: 262, decks: 2, rec: 7.0, emin: -4, emax: 12, shell: SHELL_JAIVANA, side: false, look: "jaivana", ph: 60, trail: 93 },       // 20 ft 2 in barrel + a wooden trail = 31 ft, on two 9 ft wheels (14.5 ft high)
  { name: "20-inch Rodman", dr: 0.7, mass: 0.82, hp: 600, len: 170, wid: 55, dmg: 2.4, spd: 1.9, reload: 16, cost: 9500, cal: 1.7, space: 225, decks: 2, rec: 4.4, emin: 0, emax: 35, shell: SHELL_RODMAN, side: false, look: "rodman", ph: 80, trail: 50, art0: "rodman_s", art: "rodman", art2: "rodman_c", art3: "rodman_k", blast: "rodman" },       // 20 ft 3 in barrel on an iron barbette carriage and chassis rail, ~26 ft long, ~20 ft high
];
const VMUL = 1.8, DMG_MUL = 1.6;      // every shot leaves the barrel faster and hits harder than before
const DECK_PX = 55;                    // one deck of headroom/hull depth
const fwdOnly = (t, band) => !!(t.fwd || (t.art === "culverin" && band === undefined));          // guns that cannot turn round: a deck culverin and Mallet's mortar only fire the way the ship faces
function clampAim(a, t) {               // world aim angle (deg, up is negative) limited to the gun's elevation range
  const right = Math.cos(a * rad) >= 0, e0 = right ? -a : 180 + a;
  const e = clamp(e0, t.emin === undefined ? 5 : t.emin, t.emax === undefined ? 90 : t.emax);
  return right ? -e : -(180 - e);
}
function hullDepthAt(d, x) {            // vertical extent of hull under x
  let top = 1e9, bot = -1e9;
  for (const bl of d.blocks) { const sp = vSpan(bl.pts, x); if (sp) { top = Math.min(top, sp[0]); bot = Math.max(bot, sp[1]); } }
  return bot > top ? bot - top : 0;
}
// ---------- side bands: coloured strips along the hull with gun ports ----------
const MAX_BANDS = 6, MAX_DECO = 100, MAX_GSEG = 20;      // side bands (gun ports) and decoration bands (no guns, may be much thinner, optional zigzag) are counted separately
const DECO_MIN_T = 3, ZZ_DEF = { zl: 16, zh: 8 };       // a decoration band may be about half as thin as the thinnest gun band (8)
const bandHalf = (bd) => bd.t / 2 + (bd.zz ? (bd.zh || ZZ_DEF.zh) / 2 : 0);
const bandHalfAt = (bd, x) => bandTAt(bd, x) / 2 + (bd.zz ? (bd.zh || ZZ_DEF.zh) / 2 : 0);      // the same at one x (thickness can vary along the band)      // half the height a band occupies (a zigzag swings zh above / below its centre line)
const BAND_COLS = [
  { name: "Black", col: [34, 34, 38] }, { name: "Ochre", col: [214, 170, 62] }, { name: "White", col: [232, 228, 214] },
  { name: "Red", col: [172, 44, 40] }, { name: "Blue", col: [48, 84, 150] }, { name: "Green", col: [52, 120, 70] },
  { name: "Orange", col: [214, 120, 40] }, { name: "Grey", col: [128, 132, 140] }, { name: "Gold", col: [236, 196, 70] }, { name: "Purple", col: [100, 56, 130] },
];
const portSize = (t) => t.wid + 8;                                        // a gun port is a square this big
const bandBarrel = (t, aimDeg) => t.len * (0.3 + 0.7 * Math.abs(Math.cos(aimDeg * rad)));   // the barrel foreshortens as it turns toward / away from you
// A band's centre line can bend: bd.cv = how far the two ends are from the middle (px, + = ends lower), applied as a parabola over [x0, x1];
// bd.pts = [[x, dy], ...] single control points (sorted by x) that push the line up / down locally. The band keeps its vertical thickness t everywhere.
// Thickness can vary too: bd.tv / bd.tf = how much thicker the stern / bow END is than the middle (px, + thicker, parabola over [x0, x1], like cv / cf);
// bd.tp = [[x, dt], ...] control points that add dt px of thickness locally (smooth, like pts). bandTAt = the band's thickness at x.
const bandVarT = (bd) => !!(((bd.tv || bd.tf) && bd.x1 > bd.x0) || (bd.tp && bd.tp.length));
function bandTPar(bd, x) { if ((!bd.tv && !bd.tf) || !(bd.x1 > bd.x0)) return 0; const u = clamp((x - (bd.x0 + bd.x1) / 2) / ((bd.x1 - bd.x0) / 2), -1, 1); const a = u > 0 && bd.tf !== undefined ? bd.tf : (bd.tv || 0); return a * u * u; }
const bandTAt = (bd, x) => Math.max(1, (bd.t + bandTPar(bd, x) + (bd.tp && bd.tp.length ? splineAt(bd.tp, x) : 0)) / (bd.rt ? Math.cos(bd.rt * rad) : 1));
// TRIM BANDS (decoration): a straight golden trim picture (bd.trim = which of TRIM_ART) that is not curved but turned as a whole: bd.rt = its angle in degrees (about x = 0, + = the bow end lower).
// bd.t is its thickness ACROSS the strip; the vertical thickness the rest of the code works with is t / cos(rt), so the strip stays a true rectangle.
const TRIM_MAX_ROT = 75, TRIM_MAX_T = 64, TRIM_MIN_T = 6;
const isTrim = (bd) => bd.trim !== undefined;
const bandCurved = (bd) => !!(((bd.cv || bd.cf) && bd.x1 > bd.x0) || (bd.pts && bd.pts.length) || bandVarT(bd) || bd.rt);
function bandParab(bd, x) { if ((!bd.cv && !bd.cf) || !(bd.x1 > bd.x0)) return 0; const u = clamp((x - (bd.x0 + bd.x1) / 2) / ((bd.x1 - bd.x0) / 2), -1, 1); const a = u > 0 && bd.cf !== undefined ? bd.cf : (bd.cv || 0); return a * u * u; }   // bd.cf (optional) = the bow (+x) end's own amount
function splineAt(pts, x) {                  // smooth curve through control points [[x, dy]] (flat beyond the first / last point)
  const n = pts ? pts.length : 0; if (!n) return 0;
  if (n === 1 || x <= pts[0][0]) return pts[0][1];
  if (x >= pts[n - 1][0]) return pts[n - 1][1];
  let i = 0; while (i < n - 2 && x > pts[i + 1][0]) i++;
  const x0 = pts[i][0], x1 = pts[i + 1][0], y0 = pts[i][1], y1 = pts[i + 1][1], h = x1 - x0 || 1e-6, t = (x - x0) / h;
  const sl = (j) => j === 0 ? (pts[1][1] - pts[0][1]) / ((pts[1][0] - pts[0][0]) || 1e-6) : j === n - 1 ? (pts[n - 1][1] - pts[n - 2][1]) / ((pts[n - 1][0] - pts[n - 2][0]) || 1e-6) : (pts[j + 1][1] - pts[j - 1][1]) / ((pts[j + 1][0] - pts[j - 1][0]) || 1e-6);
  const m0 = sl(i) * h, m1 = sl(i + 1) * h, t2 = t * t, t3 = t2 * t;
  return (2 * t3 - 3 * t2 + 1) * y0 + (t3 - 2 * t2 + t) * m0 + (-2 * t3 + 3 * t2) * y1 + (t3 - t2) * m1;
}
const bandYAt = (bd, x) => bd.y + bandParab(bd, x) + (bd.pts && bd.pts.length ? splineAt(bd.pts, x) : 0) + (bd.rt ? Math.tan(bd.rt * rad) * x : 0);      // height of the band's centre line at x
function bandPolysCurved(bd, bi, bl, k, out) {      // bl is convex: slice it in columns, keep the part inside the band's strip
  const P = bl.pts; let xa = Infinity, xb = -Infinity; for (const p of P) { xa = Math.min(xa, p[0]); xb = Math.max(xb, p[0]); }
  const xs = [xa, xb]; for (const p of P) xs.push(p[0]); for (let x = Math.ceil(xa / 3) * 3; x < xb; x += 3) xs.push(x);
  xs.sort((a, b) => a - b);
  let run = [];
  const flush = () => {
    if (run.length >= 2) {
      const up = run.map((r) => [r.x, r.top]), dn = run.map((r) => [r.x, r.bot]).reverse(), edges = [];
      for (let i = 0; i + 1 < run.length; i++) { if (run[i].ct && run[i + 1].ct) edges.push([run[i].x, run[i].top, run[i + 1].x, run[i + 1].top]); if (run[i].cb && run[i + 1].cb) edges.push([run[i].x, run[i].bot, run[i + 1].x, run[i + 1].bot]); }
      const pts = up.concat(dn);
      if (Math.abs(polyArea(pts)) > 4) out.push({ bi, blk: k, pts, edges });
    }
    run = [];
  };
  let lastX = -1e9;
  for (const x of xs) {
    if (x - lastX < 0.01) continue; lastX = x;
    const sp = vSpan(P, x), yc = bandYAt(bd, x), th2 = bandTAt(bd, x) / 2, t0 = yc - th2, t1 = yc + th2;
    if (!sp) { flush(); continue; }
    const top = Math.max(t0, sp[0]), bot = Math.min(t1, sp[1]);
    if (bot - top < 0.4) { flush(); continue; }
    run.push({ x, top, bot, ct: t0 >= sp[0], cb: t1 <= sp[1] });
  }
  flush();
}
// End lines: any band (side band, decoration, zigzag) may have bd.ea (stern end, x) and / or bd.eb (bow end, x): it stops there instead of running along the whole hull.
const bandEnds = (bd) => bd.ea !== undefined || bd.eb !== undefined;
function clipPolyX(P, lo, hi) {                  // a polygon cut to lo <= x <= hi
  let out = P;
  for (const [bound, keepGE] of [[lo, true], [hi, false]]) {
    if (!isFinite(bound) || Math.abs(bound) > 1e8) continue;
    const inp = out; out = [];
    for (let i = 0; i < inp.length; i++) {
      const a = inp[i], b = inp[(i + 1) % inp.length], ia = keepGE ? a[0] >= bound : a[0] <= bound, ib = keepGE ? b[0] >= bound : b[0] <= bound;
      if (ia) out.push(a);
      if (ia !== ib) out.push([bound, a[1] + (b[1] - a[1]) * ((bound - a[0]) / (b[0] - a[0]))]);
    }
  }
  return out;
}
function clipSegX(e, lo, hi) {                   // a drawn outline segment [x1, y1, x2, y2] cut to lo <= x <= hi, or null
  let t0 = 0, t1 = 1; const dx = e[2] - e[0];
  if (Math.abs(dx) < 1e-9) return e[0] >= lo && e[0] <= hi ? e : null;
  for (const [bound, ge] of [[lo, true], [hi, false]]) { const u = (bound - e[0]) / dx, inside = ge ? (e[0] >= bound) : (e[0] <= bound), insideEnd = ge ? (e[2] >= bound) : (e[2] <= bound); if (!inside && !insideEnd) return null; if (!inside) t0 = Math.max(t0, u); else if (!insideEnd) t1 = Math.min(t1, u); }
  return t0 < t1 ? [e[0] + dx * t0, e[1] + (e[3] - e[1]) * t0, e[0] + dx * t1, e[1] + (e[3] - e[1]) * t1] : null;
}
function bandPolys(blocks, bands) {
  const out = bandPolys0(blocks, bands);
  if (!(bands || []).some(bandEnds)) return out;
  const res = [];
  for (const q of out) {
    const bd = bands[q.bi]; if (!bd || !bandEnds(bd)) { res.push(q); continue; }
    const lo = bd.ea === undefined ? -1e9 : bd.ea, hi = bd.eb === undefined ? 1e9 : bd.eb, pts = clipPolyX(q.pts, lo, hi);
    if (pts.length < 3 || Math.abs(polyArea(pts)) < 1) continue;
    const r = { bi: q.bi, blk: q.blk, pts };
    if (q.edges) {
      r.edges = q.edges.map((e) => clipSegX(e, lo, hi)).filter(Boolean);
      for (const b of [lo, hi]) { if (Math.abs(b) > 1e8) continue; const on = pts.filter((p) => Math.abs(p[0] - b) < 1e-6); if (on.length >= 2) { const ys = on.map((p) => p[1]); r.edges.push([b, Math.min(...ys), b, Math.max(...ys)]); } }       // the cut end is outlined too
    }
    res.push(r);
  }
  return res;
}
function bandPolys0(blocks, bands) {         // [{ bi, blk, pts, edges? }]: every band cut to the shape of each block
  const out = [];
  (bands || []).forEach((bd, bi) => blocks.forEach((bl, k) => {
    if (bl.alive === false) return;
    if (bd.zz) { bandPolysZig(bd, bi, bl, k, out); return; }
    if (bandCurved(bd)) { bandPolysCurved(bd, bi, bl, k, out); return; }
    let q = null;
    const y0 = bd.y - bd.t / 2, y1 = bd.y + bd.t / 2;
    // first cut: y >= y0
    const cut1 = []; const P = bl.pts;
    for (let i = 0; i < P.length; i++) {
      const a = P[i], b = P[(i + 1) % P.length], ina = a[1] >= y0, inb = b[1] >= y0;
      if (ina) cut1.push(a);
      if (ina !== inb) cut1.push([a[0] + ((b[0] - a[0]) * (y0 - a[1])) / (b[1] - a[1]), y0]);
    }
    if (cut1.length >= 3) {
      const cut2 = [];
      for (let i = 0; i < cut1.length; i++) {
        const a = cut1[i], b = cut1[(i + 1) % cut1.length], ina = a[1] <= y1, inb = b[1] <= y1;
        if (ina) cut2.push(a);
        if (ina !== inb) cut2.push([a[0] + ((b[0] - a[0]) * (y1 - a[1])) / (b[1] - a[1]), y1]);
      }
      if (cut2.length >= 3 && Math.abs(polyArea(cut2)) > 4) q = cut2;
    }
    if (q) out.push({ bi, blk: k, pts: q });
  }));
  return out;
}
function clipConvex(subj, clip) {              // Sutherland-Hodgman: subject polygon cut to a convex clip polygon (either winding)
  const sgn = polyArea(clip) >= 0 ? 1 : -1;
  let out = subj;
  for (let i = 0; i < clip.length && out.length; i++) {
    const a = clip[i], b = clip[(i + 1) % clip.length], inp = out; out = [];
    const side = (p) => sgn * ((b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0]));
    for (let j = 0; j < inp.length; j++) {
      const p = inp[j], q = inp[(j + 1) % inp.length], sp = side(p), sq = side(q);
      if (sp >= 0) out.push(p);
      if ((sp >= 0) !== (sq >= 0)) { const u = sp / (sp - sq); out.push([p[0] + (q[0] - p[0]) * u, p[1] + (q[1] - p[1]) * u]); }
    }
  }
  return out;
}
function clipSegConvex(a, b, clip) {             // the part of segment a-b inside a convex polygon, or null
  const sgn = polyArea(clip) >= 0 ? 1 : -1; let t0 = 0, t1 = 1;
  for (let i = 0; i < clip.length; i++) {
    const c = clip[i], e = clip[(i + 1) % clip.length];
    const f = (p) => sgn * ((e[0] - c[0]) * (p[1] - c[1]) - (e[1] - c[1]) * (p[0] - c[0])), fa = f(a), fb = f(b);
    if (fa < 0 && fb < 0) return null;
    if (fa < 0 || fb < 0) { const u = fa / (fa - fb); if (fa < 0) t0 = Math.max(t0, u); else t1 = Math.min(t1, u); }
  }
  return t0 < t1 ? [[a[0] + (b[0] - a[0]) * t0, a[1] + (b[1] - a[1]) * t0], [a[0] + (b[0] - a[0]) * t1, a[1] + (b[1] - a[1]) * t1]] : null;
}
// a zigzag band: a triangle wave (bd.zl = length of one tooth, bd.zh = its height) along the band's centre line; vertical thickness t like every band
function zigY(bd, x) {
  const zl = Math.max(2, bd.zl || ZZ_DEF.zl), zh = bd.zh === undefined ? ZZ_DEF.zh : bd.zh, org = bd.x1 > bd.x0 ? bd.x0 : 0;
  let ph = ((x - org) % zl + zl) % zl / zl; const w = ph < 0.5 ? ph * 2 : (1 - ph) * 2;
  return bandYAt(bd, x) + zh * (w - 0.5);
}
function bandPolysZig(bd, bi, bl, k, out) {
  const P = bl.pts; let xa = Infinity, xb = -Infinity; for (const p of P) { xa = Math.min(xa, p[0]); xb = Math.max(xb, p[0]); }
  const lo = Math.max(xa, bd.x1 > bd.x0 ? bd.x0 : -1e9), hi = Math.min(xb, bd.x1 > bd.x0 ? bd.x1 : 1e9); if (!(hi > lo + 0.5)) return;
  const zl = Math.max(2, bd.zl || ZZ_DEF.zl), half = zl / 2, org = bd.x1 > bd.x0 ? bd.x0 : 0, xs = [lo];
  for (let m = Math.floor((lo - org) / half) + 1; org + m * half < hi; m++) xs.push(org + m * half);
  xs.push(hi);
  for (let i = 0; i + 1 < xs.length; i++) {
    const xp = xs[i], xq = xs[i + 1]; if (xq - xp < 0.05) continue;
    const yp = zigY(bd, xp), yq = zigY(bd, xq);
    const hp = bandTAt(bd, xp) / 2, hq = bandTAt(bd, xq) / 2, quad = [[xp, yp - hp], [xq, yq - hq], [xq, yq + hq], [xp, yp + hp]];      // neighbouring pieces share their vertical edges exactly, so there is no seam
    const c = clipConvex(quad, P); if (c.length < 3 || Math.abs(polyArea(c)) < 0.3) continue;
    const edges = [], ea = clipSegConvex([xp, yp - hp], [xq, yq - hq], P), eb = clipSegConvex([xp, yp + hp], [xq, yq + hq], P);
    if (ea) edges.push([ea[0][0], ea[0][1], ea[1][0], ea[1][1]]); if (eb) edges.push([eb[0][0], eb[0][1], eb[1][0], eb[1][1]]);
    out.push({ bi, blk: k, pts: c, edges });
  }
}
function bandPolysCached(blocks, bands, cache) {           // the same as bandPolys, remembered while nothing changed (a hundred zigzags are not cheap)
  if (!cache) return bandPolys(blocks, bands);
  let h = 0; for (let i = 0; i < blocks.length; i++) { const bl = blocks[i]; h = (h * 31 + (bl.alive === false ? 7 : 3) + bl.pts.length) | 0; for (const p of bl.pts) h = (h * 17 + Math.round(p[0] * 4) * 3 + Math.round(p[1] * 4)) | 0; }
  for (const bd of bands || []) { h = (h * 31 + 5) | 0; for (const k in bd) { const v = bd[k]; h = (h * 31 + (typeof v === "number" ? Math.round(v * 64) : Array.isArray(v) ? v.reduce((s, q) => s + (typeof q === "number" ? q : 1), 0) * 7 + v.length : v ? 1 : 0)) | 0; } }          // a number, not a JSON string, so it costs nothing per frame
  const key = h + "|" + blocks.length + "|" + (bands ? bands.length : -1);
  if (cache.key !== key) { cache.key = key; cache.polys = bandPolys(blocks, bands); }
  return cache.polys;
}
function hullSpanAtY(d, y) {                // [left, right] of the hull at height y, or null
  let lo = Infinity, hi = -Infinity;
  for (const bl of d.blocks) {
    const P = bl.pts;
    for (let i = 0; i < P.length; i++) {
      const a = P[i], b = P[(i + 1) % P.length];
      if ((a[1] - y) * (b[1] - y) > 0 || a[1] === b[1]) continue;
      const x = a[0] + ((b[0] - a[0]) * (y - a[1])) / (b[1] - a[1]);
      lo = Math.min(lo, x); hi = Math.max(hi, x);
    }
  }
  return hi > lo ? [lo, hi] : null;
}
function dropBand(d, i) {                    // remove a band and the guns in its ports
  d.bands.splice(i, 1);
  d.mounts = d.mounts.filter((m) => m.band !== i);
  for (const m of d.mounts) if (m.band !== undefined && m.band > i) m.band--;
}
function mountProblem(d) {              // '' if all guns fit, otherwise what is wrong (fast even with hundreds of guns)
  const ms = d.mounts, bands = d.bands || [];
  for (let i = 0; i < ms.length; i++) {
    const m = ms[i], t = CANNONS[m.type];
    if (m.band !== undefined) {
      const bd = bands[m.band];
      if (!bd) return t.name + " " + (i + 1) + " has lost its band";
      if (bd.dc) return t.name + " " + (i + 1) + " is on a decoration band: guns need a side band";
      if (bd.gs && (m.x < bd.x0 - 1 || m.x > bd.x1 + 1)) return t.name + " " + (i + 1) + " is outside its gun segment";
      if (!bd.gs && ((bd.ea !== undefined && m.x < bd.ea - 1) || (bd.eb !== undefined && m.x > bd.eb + 1))) return t.name + " " + (i + 1) + " is past the end line of its band";
      if (t.side === false) return t.name + " " + (i + 1) + " is too big for a gun port: put it on deck";
      if (bandTAt(bd, m.x) < portSize(t)) return t.name + " " + (i + 1) + " needs a band at least " + portSize(t) + " px thick where it sits";
      if (!d.blocks.some((bl) => pointInPolyAny(bl.pts, m.x, m.y))) return t.name + " " + (i + 1) + " is not on the hull";
    } else if (t.decks > 1 && hullDepthAt(d, m.x) < t.decks * DECK_PX) return t.name + " " + (i + 1) + " needs " + t.decks + " decks of hull under it (" + t.decks * DECK_PX + " px)";
  }
  const order = ms.map((_, i) => i).sort((a, b) => ms[a].x - ms[b].x);          // neighbours only: nothing interacts over 70 px
  for (let a = 0; a < order.length; a++) {
    const i = order[a], m = ms[i], t = CANNONS[m.type];
    for (let c = a + 1; c < order.length; c++) {
      const j = order[c], o = ms[j];
      if (o.x - m.x >= 70) break;
      const u = CANNONS[o.type], lo = Math.min(i, j) + 1, hi = Math.max(i, j) + 1;
      if (m.band !== undefined || o.band !== undefined) {
        if (m.band === o.band && Math.abs(o.x - m.x) < (portSize(t) + portSize(u)) / 2 + 2) return "gun ports " + lo + " and " + hi + " overlap";
      } else if (Math.max(t.space, u.space) >= 24 && Math.abs(o.x - m.x) < (t.space + u.space) / 2) return t.name + " " + (i + 1) + " and " + u.name + " " + (j + 1) + " are too close";
    }
  }
  return "";
}
const AMMO_BAR = { name: "Bar shot", obj: "BallBar", spd: 0.95, dmg: 13, hull: 0.4, can: 2.2, reload: 1.4, mast: 1.8, rope: 1.8 };         // two balls on an iron bar: rigging and masts, not planks
const AMMO = [
  { name: "Round shot", obj: "BallRound",  spd: 1.00, dmg: 22, hull: 1.0, can: 1.0, reload: 1.0 },
  { name: "Heavy shot", obj: "BallHeavy",  spd: 0.80, dmg: 40, hull: 1.3, can: 1.0, reload: 2.2 },
  { name: "Chain shot", obj: "BallChain",  spd: 1.05, dmg: 12, hull: 0.4, can: 3.5, reload: 1.3 },
  { name: "Powder keg", obj: "BallBarrel", spd: 0.75, dmg: 15, hull: 1.0, can: 1.0, reload: 3.0, blast: { r: 130, dmg: 45, push: 1.6 } },
];
// ---- ammunition stores: batteries (rectangles inside the ship, shipyard-only outline) and structures hold the magazine
// Everything that can sit in a magazine. size = storage units one piece takes, val = how expensive / valuable (what a leak drops first, when damage is low).
const AMMO_ITEMS = AMMO.concat([SHELL_MORTAR, SHELL_CARCASS, AMMO_BAR, SHELL_RODMAN, SHELL_JAIVANA, SHELL_MALLET]);
const AMMO_META = [
  { size: 1,   val: 1, col: "#aab0b8", ab: "ROUND" },
  { size: 2,   val: 3, col: "#6b717c", ab: "HEAVY" },
  { size: 1.5, val: 2, col: "#cfd0e6", ab: "CHAIN" },
  { size: 3,   val: 4, col: "#c98a3a", ab: "KEG" },
  { size: 4,   val: 6, col: "#e0664a", ab: "MORTAR" },
  { size: 3,   val: 7, col: "#ffa530", ab: "CARCASS" },
  { size: 1.5, val: 2, col: "#c9cfe0", ab: "BAR" },
  { size: 12,  val: 9, col: "#b0845a", ab: "RODMAN" },
  { size: 9,   val: 8, col: "#a08a70", ab: "JAIVANA" },
  { size: 16,  val: 10, col: "#d4623a", ab: "MALLET" },
];
// how each shot looks and spins: k = picture scale (the art is twice its game size), r = collision radius at calibre 1, spin = degrees per second it tumbles
const BALL_LOOK = { BallRound: { k: 0.5, r: 11 }, BallSmall: { k: 0.5, r: 11 }, BallHeavy: { k: 0.5, r: 15 }, BallChain: { k: 0.5, r: 9, spin: 520 }, BallChain4: { k: 0.5, r: 15, spin: 380 }, BallBar: { k: 0.5, r: 10, spin: 460 },
  BallBarrel: { k: 1, r: 17 }, BallShell: { k: 0.5, r: 13 }, BallRodman: { k: 0.5, r: 12 }, BallJaivana: { k: 0.5, r: 12 }, BallMallet: { k: 0.5, r: 12 } };
const MAX_BATTS = 12, BATT_PX = 60, STRUCT_PX = 160, BASE_CAP = 60, BATT_MINSZ = 12, BATT_MAXSZ = 500;   // px^2 of battery per storage unit, px^2 of structure per unit, the always-there racks, size limits
const HOLE_P = 0.15, LEAK_EVERY = 20, LEAK_BASE = 0.4;                                                       // chance a hit opens a hole, seconds between leak checks, base chance a leak check loses a piece
const battArea = (r) => Math.max(0, r.x1 - r.x0) * Math.max(0, r.y1 - r.y0);
function ptNearPoly(P, x, y, tol) {     // inside the polygon or within tol px of its outline
  if (pointInPolyAny(P, x, y)) return true;
  for (let i = 0; i < P.length; i++) if (distSeg(x, y, P[i], P[(i + 1) % P.length]).d <= tol) return true;
  return false;
}
function battInside(d, r) {             // a battery must lie completely inside hull / structure blocks (sampled on a fine grid)
  const nx = Math.max(2, Math.ceil((r.x1 - r.x0) / 8)), ny = Math.max(2, Math.ceil((r.y1 - r.y0) / 8));
  for (let i = 0; i <= nx; i++) for (let j = 0; j <= ny; j++) {
    const x = r.x0 + (r.x1 - r.x0) * i / nx, y = r.y0 + (r.y1 - r.y0) * j / ny;
    if (!(d.blocks || []).some((bl) => ptNearPoly(bl.pts, x, y, 1))) return false;
  }
  return true;
}
function ammoCapacity(d) {              // storage units: batteries + structure blocks + a small baseline
  let bt = 0, st = 0; for (const r of d.batts || []) if (battInside(d, r)) bt += battArea(r) / BATT_PX;      // a battery sticking out of the ship holds nothing
  for (const bl of d.blocks || []) if (bl.st) st += blockArea(bl) / STRUCT_PX;
  return { batt: Math.round(bt), struct: Math.round(st), base: BASE_CAP, total: Math.round(bt) + Math.round(st) + BASE_CAP };
}
function ammoLoadout(d) {               // what the ship carries when a run starts (buying ammo comes later)
  const cap = ammoCapacity(d).total, has = (sh) => (d.mounts || []).some((m) => CANNONS[m.type].shell === sh);
  const w = [0.45, 0.25, 0.15, 0.15, has(SHELL_MORTAR) ? 0.25 : 0, has(SHELL_CARCASS) ? 0.25 : 0, 0.06, has(SHELL_RODMAN) ? 0.3 : 0, has(SHELL_JAIVANA) ? 0.3 : 0, has(SHELL_MALLET) ? 0.3 : 0], tw = w.reduce((t, v) => t + v, 0);
  return w.map((v, i) => Math.max(v > 0 && i >= 4 ? 2 : 0, Math.floor((cap * v / tw) / AMMO_META[i].size)));         // a ship with a mortar always starts with a couple of its bombs
}
function battsOk(a) {
  if (!Array.isArray(a) || a.length > MAX_BATTS) return false;
  for (const r of a) {
    if (!r || ![r.x0, r.y0, r.x1, r.y1].every((v) => isFinite(v) && Math.abs(v) <= LIM_X * 2)) return false;
    const w = r.x1 - r.x0, h = r.y1 - r.y0; if (w < BATT_MINSZ || h < BATT_MINSZ || w > BATT_MAXSZ || h > BATT_MAXSZ) return false;
  }
  for (let i = 0; i < a.length; i++) for (let j = i + 1; j < a.length; j++) if (a[i].x0 < a[j].x1 - 0.5 && a[j].x0 < a[i].x1 - 0.5 && a[i].y0 < a[j].y1 - 0.5 && a[j].y0 < a[i].y1 - 0.5) return false;
  return true;
}
const NO_BUDGET = true;   // design phase: the shipyard does not limit what a ship may cost (set false to bring the gold budget back)
const BUDGET0 = 1500, MAX_BLOCKS = 40, MAX_PAINT = 200, MAX_VERTS = 100, MAX_MOUNTS = 700, LIM_X = 2800, LIM_Y = 1400;   // the shipyard work area (it was 1400 x 700): room for first-rates and giants
const MAX_ROPES = 200, MAX_WINDOWS = 40;       // a first rate has hundreds of lines
const WATER_BOTTOM = SEA + 12000;   // the sea goes down this far: no pan or zoom-out reaches the end
const STORE_KEY = "cannon_pool_v2";

const game = runtimeScene.getGame();
const input = game.getInputManager();
const layer = runtimeScene.getLayer("");
const rad = Math.PI / 180;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v));

// ---------- polygon geometry (all hull blocks are convex polygons, vertex order normalised so area > 0) ----------
function polyArea(p) { let a = 0; for (let i = 0; i < p.length; i++) { const q = p[(i + 1) % p.length]; a += p[i][0] * q[1] - q[0] * p[i][1]; } return a / 2; }
function polyCentroid(p) {
  let a = 0, cx = 0, cy = 0;
  for (let i = 0; i < p.length; i++) {
    const q = p[(i + 1) % p.length], c = p[i][0] * q[1] - q[0] * p[i][1];
    a += c; cx += (p[i][0] + q[0]) * c; cy += (p[i][1] + q[1]) * c;
  }
  if (Math.abs(a) < 1e-6) return [p[0][0], p[0][1]];
  return [cx / (3 * a), cy / (3 * a)];
}
function polyInertiaO(p) {          // integral of (x^2+y^2) dA about the coordinate origin
  let s = 0;
  for (let i = 0; i < p.length; i++) {
    const q = p[(i + 1) % p.length], c = p[i][0] * q[1] - q[0] * p[i][1];
    s += c * (p[i][0] * p[i][0] + p[i][0] * q[0] + q[0] * q[0] + p[i][1] * p[i][1] + p[i][1] * q[1] + q[1] * q[1]);
  }
  return Math.abs(s / 12);
}
function normalizePoly(p) { return polyArea(p) < 0 ? p.slice().reverse() : p; }
function isConvex(p) {
  if (p.length < 3) return false;
  const sg = Math.sign(polyArea(p)); if (sg === 0) return false;
  for (let i = 0; i < p.length; i++) {
    const a = p[i], b = p[(i + 1) % p.length], c = p[(i + 2) % p.length];
    const cr = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]);
    if (cr * sg < -1e-6) return false;
  }
  return true;
}
// "folded" blocks: edges that cross each other, or corners so sharp that the piece is folded back onto itself
function segsCross(a, b, c, d) {
  const o = (p, q, r) => (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0]);
  const d1 = o(a, b, c), d2 = o(a, b, d), d3 = o(c, d, a), d4 = o(c, d, b);
  return d1 * d2 < 0 && d3 * d4 < 0;
}
function foldProblem(p) {            // a hull block may take any shape as long as it does not twist through itself
  const n = p.length;
  for (let i = 0; i < n; i++) for (let j = i + 2; j < n; j++) {
    if (i === 0 && j === n - 1) continue;
    if (segsCross(p[i], p[(i + 1) % n], p[j], p[(j + 1) % n])) return "its edges cross each other (twisted)";
  }
  for (let i = 0; i < n; i++) for (let j = i + 1; j < n; j++) if (Math.hypot(p[i][0] - p[j][0], p[i][1] - p[j][1]) < 1) return "two corners sit on top of each other";
  return "";
}
// ---------- concave blocks: the physics only knows convex pieces, so a block is cut into convex parts (ear clipping + merging) ----------
const _cp = new Map();
function convexParts(pts0) {         // -> [{ pts, inner: [bool per edge: true = cut line, not part of the block's outline] }]
  const key = JSON.stringify(pts0);
  if (_cp.has(key)) return _cp.get(key);
  const P = normalizePoly(pts0.map((p) => [p[0], p[1]])), n = P.length;
  let out;
  if (isConvex(P)) out = [{ pts: P, inner: P.map(() => false) }];
  else {
    const idx = P.map((_, i) => i), tris = [];
    const cross = (a, b, c) => (P[b][0] - P[a][0]) * (P[c][1] - P[a][1]) - (P[b][1] - P[a][1]) * (P[c][0] - P[a][0]);
    const inTri = (a, b, c, q) => cross(a, b, q) >= -1e-9 && cross(b, c, q) >= -1e-9 && cross(c, a, q) >= -1e-9;
    let guard = 0;
    while (idx.length > 3 && guard++ < 200) {
      let cut = false;
      for (let k = 0; k < idx.length; k++) {
        const a = idx[(k + idx.length - 1) % idx.length], b = idx[k], c = idx[(k + 1) % idx.length];
        if (cross(a, b, c) <= 1e-9) continue;                             // reflex or flat corner: not an ear
        let clear = true;
        for (const q of idx) if (q !== a && q !== b && q !== c && inTri(a, b, c, q)) { clear = false; break; }
        if (!clear) continue;
        tris.push([a, b, c]); idx.splice(k, 1); cut = true; break;
      }
      if (!cut) break;
    }
    if (idx.length === 3) tris.push([idx[0], idx[1], idx[2]]);
    if (idx.length > 3 || !tris.length) out = convexHullParts(P);          // should not happen for a valid (non-twisted) block
    else {
      let polys = tris.map((t) => t.slice());
      let merged = true;
      while (merged) {                                                    // Hertel-Mehlhorn: glue neighbours while the result stays convex
        merged = false;
        outer: for (let i = 0; i < polys.length; i++) for (let j = i + 1; j < polys.length; j++) {
          const A = polys[i], B = polys[j];
          for (let x = 0; x < A.length; x++) {
            const a = A[x], b = A[(x + 1) % A.length], y = B.indexOf(b);
            if (y < 0 || B[(y + 1) % B.length] !== a) continue;
            const Ar = A.slice(x + 1).concat(A.slice(0, x + 1));          // starts at b, ends at a
            const Br = B.slice(y + 1).concat(B.slice(0, y + 1));          // starts at a, ends at b
            const M = Ar.concat(Br.slice(1, Br.length - 1));
            if (isConvex(M.map((q) => P[q]))) { polys.splice(j, 1); polys[i] = M; merged = true; break outer; }
          }
        }
      }
      out = polys.map((poly) => ({ pts: poly.map((q) => P[q]), inner: poly.map((u, i) => poly[(i + 1) % poly.length] !== (u + 1) % n) }));
    }
  }
  if (_cp.size > 400) _cp.clear();
  _cp.set(key, out);
  return out;
}
function convexHullParts(P) { const h = convexHull(P); return [{ pts: h, inner: h.map(() => false) }]; }
function expandBlocks(blocks) {      // design blocks -> convex parts that carry the block's look: [{ pts, mat, tex, tint, src, inner }]
  const out = [];
  blocks.forEach((bl, src) => { for (const c of convexParts(bl.pts)) out.push({ pts: c.pts, mat: bl.mat, wood: bl.wood, tex: bl.tex, cl: bl.cl, tint: bl.tint, src, inner: c.inner }); });
  return out;
}
function pointInPolyAny(P, x, y) {      // ray casting, works for the curvy (non-convex) sail outlines
  let inside = false;
  for (let i = 0, j = P.length - 1; i < P.length; j = i++) {
    if ((P[i][1] > y) !== (P[j][1] > y) && x < ((P[j][0] - P[i][0]) * (y - P[i][1])) / (P[j][1] - P[i][1]) + P[i][0]) inside = !inside;
  }
  return inside;
}
function pointInPoly(p, x, y, pad) {   // convex, area > 0; pad > 0 grows the polygon
  for (let i = 0; i < p.length; i++) {
    const a = p[i], b = p[(i + 1) % p.length];
    const ex = b[0] - a[0], ey = b[1] - a[1], l = Math.hypot(ex, ey) || 1;
    if ((ex * (y - a[1]) - ey * (x - a[0])) / l < -(pad || 0)) return false;
  }
  return true;
}
function vSpan(p, x) {              // vertical extent [top, bottom] of a convex polygon at x, or null
  let lo = Infinity, hi = -Infinity;
  for (let i = 0; i < p.length; i++) {
    const a = p[i], b = p[(i + 1) % p.length];
    if ((a[0] - x) * (b[0] - x) > 0) continue;
    if (a[0] === b[0]) { lo = Math.min(lo, a[1], b[1]); hi = Math.max(hi, a[1], b[1]); continue; }
    const y = a[1] + ((b[1] - a[1]) * (x - a[0])) / (b[0] - a[0]);
    lo = Math.min(lo, y); hi = Math.max(hi, y);
  }
  return lo === Infinity ? null : [lo, hi];
}
// separation between two convex polygons along their edge normals: > 0 = gap, < 0 = overlap depth
function satGap(A, B) {
  let best = -1e9;
  for (const [P, Q] of [[A, B], [B, A]]) {
    const sg = Math.sign(polyArea(P)) || 1;
    for (let i = 0; i < P.length; i++) {
      const a = P[i], b = P[(i + 1) % P.length];
      let nx = (b[1] - a[1]) * sg, ny = -(b[0] - a[0]) * sg; const l = Math.hypot(nx, ny) || 1; nx /= l; ny /= l;
      let mn = 1e9; for (const q of Q) mn = Math.min(mn, (q[0] - a[0]) * nx + (q[1] - a[1]) * ny);
      best = Math.max(best, mn);
    }
  }
  return best;
}
// circle vs convex polygon: null, or { d, nx, ny, px, py } (n points from the polygon toward the circle centre)
function circlePoly(cx, cy, r, P) {
  let bd = 1e9, bx = 0, by = 0, inside = true, inN = null, inD = -1e9;
  const sg = Math.sign(polyArea(P)) || 1;
  for (let i = 0; i < P.length; i++) {
    const a = P[i], b = P[(i + 1) % P.length], ex = b[0] - a[0], ey = b[1] - a[1], l2 = ex * ex + ey * ey || 1;
    const t = clamp(((cx - a[0]) * ex + (cy - a[1]) * ey) / l2, 0, 1), qx = a[0] + ex * t, qy = a[1] + ey * t, d = Math.hypot(cx - qx, cy - qy);
    if (d < bd) { bd = d; bx = qx; by = qy; }
    const l = Math.sqrt(l2), sd = ((cy - a[1]) * ex - (cx - a[0]) * ey) * sg / l;   // > 0 means inside this edge
    if (sd < 0) inside = false;
    if (-sd > inD) { inD = -sd; inN = [(ey * sg) / l, (-ex * sg) / l]; }
  }
  if (inside) return { d: 0, nx: inN[0], ny: inN[1], px: cx, py: cy };
  if (bd > r) return null;
  return { d: bd, nx: (cx - bx) / (bd || 1), ny: (cy - by) / (bd || 1), px: bx, py: by };
}

// ---------- design model: { blocks: [{ pts: [[x,y]..], mat }], mounts: [{ x, y, type }] } in ship-local px ----------
const cloneDesign = (d) => JSON.parse(JSON.stringify(d));
function blockArea(bl) { return Math.abs(polyArea(bl.pts)); }
function hostBlock(blocks, x, y) {    // which block carries a mount at (x, y); blocks = array with .pts
  let best = null, bd = 1e9;
  for (const bl of blocks) {
    if (bl.alive === false) continue;
    if (pointInPoly(bl.pts, x, y + 4, 3)) return bl;
    const c = polyCentroid(bl.pts), d = Math.hypot(c[0] - x, c[1] - y);
    if (d < bd) { bd = d; best = bl; }
  }
  return best;
}
function topAt(design, x, skip) {     // highest block surface at x -> { y, block } or null
  let best = null;
  design.blocks.forEach((bl, i) => {
    if (i === skip) return;
    const sp = vSpan(bl.pts, x);
    if (sp && (!best || sp[0] < best.y)) best = { y: sp[0], block: i };
  });
  return best;
}
// ---------- balustrades: d.rails = [{x0, x1, h, sp, eh, mode, col}] -- pillars stand along the top surface (deck or sterncastle) between x0 and x1.
// mode 0 = the two end posts are taller (+eh) with a finial, mode 1 = every pillar the same. col = "#rrggbb". Decoration only: no weight.
const MAX_POST_EH = 80, MAX_RAILS = 16, MAX_PILLARS = 80, RAIL_DEF = { h: 14, sp: 9, eh: 10, mode: 0, col: "#a0703c" };
const goodHex = (s) => typeof s === "string" && /^#[0-9a-fA-F]{6}$/.test(s);
const hexRgb = (s) => [1, 3, 5].map((i) => parseInt(s.slice(i, i + 2), 16));
const svgPts = (s) => s.trim().split(/\s+/).map((q) => q.split(",").map(Number));      // an SVG polygon "points" string -> [[x, y], ...]
const BALUSTER_SVG = svgPts("-0.3,0 -0.3,-0.14 -0.55,-0.24 -0.55,-0.46 -0.28,-0.58 -0.3,-0.78 -0.45,-0.82 -0.45,-1 0.45,-1 0.45,-0.82 0.3,-0.78 0.28,-0.58 0.55,-0.46 0.55,-0.24 0.3,-0.14 0.3,0");   // x: -0.55..0.55 of the width, y: 0 (base) .. -1 (top)
const POST_FINIAL_SVG = svgPts("0,-6.2 2.2,-5.6 3.2,-3.8 2.6,-1.8 3.4,-0.6 3.4,1.2 -3.4,1.2 -3.4,-0.6 -2.6,-1.8 -3.2,-3.8 -2.2,-5.6");   // in px, origin = top of the stem
function railsBuild(d) {
  const out = [];
  for (const r of d.rails || []) {
    const len = r.x1 - r.x0, n = Math.max(2, Math.min(MAX_PILLARS, Math.round(len / r.sp) + 1)), ps = [];
    const link = (stern) => {                  // an end post linked to the balustrade on the higher step next to it: { x, y, h } of that balustrade's end, or null
      const x = stern ? r.x0 : r.x1, t = topAt(d, x); if (!t) return null;
      let best = null;
      for (const o of d.rails) {
        if (o === r) continue;
        const ox = stern ? o.x1 : o.x0, dx = Math.abs(ox - x); if (dx > 40) continue;
        const to = topAt(d, ox); if (!to || to.y > t.y - 3) continue;
        if (!best || dx < best.dx) best = { dx, x: ox, y: to.y, h: o.h };
      }
      return best;
    };
    const L0 = r.lk0 ? link(true) : null, L1 = r.lk1 ? link(false) : null;
    for (let j = 0; j < n; j++) {
      const x = Math.round((r.x0 + len * j / (n - 1)) * 10) / 10, t = topAt(d, x); if (!t) continue;
      const end = (r.mode === 0 && (j === 0 || j === n - 1)) || (r.mode === 2 && j === 0) || (r.mode === 3 && j === n - 1);      // mode 0 both ends taller, 2 only the stern end, 3 only the bow end, 1 none
      const ex = j === 0 ? r.eh : r.eh2 !== undefined ? r.eh2 : r.eh;      // each end post has its own extra height (eh = stern/left, eh2 = bow/right; eh2 missing = same as eh)
      const L = j === 0 ? L0 : j === n - 1 ? L1 : null;
      if (L) ps.push({ j, x, y: t.y, h: Math.min(600, Math.max(r.h, t.y - L.y + L.h)), end: true, link: { x: L.x, y: L.y, h: L.h } });      // tall enough that its top meets the upper balustrade's top rail
      else ps.push({ j, x, y: t.y, h: end ? r.h + ex : r.h, end });
    }
    out.push({ col: r.col, h: r.h, eh: r.eh, mode: r.mode, pillars: ps });
  }
  return out;
}
const hullThick = (d) => { const t = +(d && d.thick); return t >= 0.5 && t <= 2.5 ? t : 1; };      // planking thickness of the whole ship: 1 = normal
const thickMass = (t) => 0.6 + 0.4 * t;                       // thicker planks weigh and cost more
function designStats(d) {
  let cost = 0, dry = 0, disp = 0;
  const tm = thickMass(hullThick(d));
  for (const bl of d.blocks) {
    const a = blockArea(bl), m = matOf(bl);
    cost += (a / 1000) * m.cost * 10 * tm; dry += a * A2M * m.dens * tm; disp += a * A2M * RHO;
  }
  for (const m of d.mounts) { cost += CANNONS[m.type].cost; dry += CANNONS[m.type].mass; }
  { const it = interiorStats(d); cost += it.cost; dry += it.mass; }
  cost += 30 * (d.bands || []).filter((k) => !k.dc).length + 3 * (d.bands || []).filter((k) => k.dc).length + 4 * (d.windows || []).length + 3 * (d.paint || []).length + 6 * (d.rails || []).length;
  for (const r of d.batts || []) cost += battArea(r) / 200;      // paint blocks weigh nothing
  for (const k of d.masts || []) { cost += mastCost(k); dry += mastMass(k); }
  if ((d.ropes || []).length) {
    const ri = ropeInfo(d, 1);
    d.ropes.forEach((r, i) => { let g = 1; for (const m of ri.ropes[i].mm) g = Math.max(g, d.masts[m].rg || 1); cost += Math.max(1, Math.hypot(r.b[0] - r.a[0], r.b[1] - r.a[1]) / 100 * 3 * g * g); });
  }
  return { cost: Math.round(cost), dry, disp };
}
function designProblems(d) {          // structural rules for a legal ship
  const out = { overlap: false, disconnected: false, empty: d.blocks.length === 0, folded: false, foldWhy: "" };
  d.blocks.forEach((bl, i) => { const w = foldProblem(bl.pts); if (w && !out.folded) { out.folded = true; out.foldWhy = "block " + (i + 1) + ": " + w; } });
  const E = d.blocks.length ? expandBlocks(d.blocks) : [], n = E.length, par = E.map((_, i) => i);
  const find = (i) => (par[i] === i ? i : (par[i] = find(par[i])));
  for (let i = 0; i < n; i++) for (let j = i + 1; j < n; j++) {
    const g = satGap(E[i].pts, E[j].pts);
    if (g < -3 && E[i].src !== E[j].src && !d.blocks[E[i].src].st && !d.blocks[E[j].src].st) out.overlap = true;        // structures may sit on the hull
    if (g <= 3 || E[i].src === E[j].src) par[find(i)] = find(j);
  }
  for (let i = 1; i < n; i++) if (find(i) !== find(0)) out.disconnected = true;
  return out;
}
function validDesign(d) {
  try {
    if (!d || !Array.isArray(d.blocks) || !Array.isArray(d.mounts) || d.blocks.length > MAX_BLOCKS) return false;
    if (d.batts !== undefined && !battsOk(d.batts)) return false;
    if (!interiorOk(d)) return false;
    if (d.thick !== undefined && !(d.thick >= 0.5 && d.thick <= 2.5)) return false;
    for (const b of d.blocks) {
      if (b.tex !== undefined && !(texOk(b.tex))) return false;
      if (b.tint !== undefined && !goodTint(b.tint)) return false;
      if (b.wood !== undefined && !(b.mat === 'oak' && timberOf(b.wood))) return false;
      if (!MATS[b.mat] || !Array.isArray(b.pts) || b.pts.length < 3 || b.pts.length > MAX_VERTS) return false;
      for (const p of b.pts) if (!isFinite(p[0]) || !isFinite(p[1])) return false;
    }
    for (const m of d.mounts) if (!isFinite(m.x) || !isFinite(m.y) || !CANNONS[m.type]) return false;
    if (d.bands !== undefined) { if (!Array.isArray(d.bands) || d.bands.filter((k) => k.dc).length > MAX_DECO || d.bands.filter((k) => !k.dc && !k.gs).length > MAX_BANDS || d.bands.filter((k) => k.gs).length > MAX_GSEG) return false; for (const k of d.bands) { if (!isFinite(k.y) || !isFinite(k.t) || k.t < (k.dc ? DECO_MIN_T : 4) || k.t > 100 || !BAND_COLS[k.c]) return false; if (k.dc !== undefined && k.dc !== 1) return false; if (k.gs !== undefined && (k.gs !== 1 || k.dc || !(isFinite(k.x0) && isFinite(k.x1) && k.x1 > k.x0))) return false; if (k.zz !== undefined && (k.zz !== 1 || k.dc !== 1 || !(isFinite(k.zl) && k.zl >= 4 && k.zl <= 120 && isFinite(k.zh) && k.zh >= 1 && k.zh <= 60))) return false; if (k.tex !== undefined && !(texOk(k.tex))) return false; if (k.tint !== undefined && !goodTint(k.tint)) return false; if (k.trim !== undefined && !(Number.isInteger(k.trim) && k.trim >= 0 && k.trim < TRIM_ART.length && k.dc === 1 && !k.zz && !k.gs && k.t >= TRIM_MIN_T && k.t <= TRIM_MAX_T && k.cv === undefined && k.cf === undefined && !(k.pts && k.pts.length) && k.tv === undefined && k.tf === undefined && !(k.tp && k.tp.length))) return false; if (k.rt !== undefined && !(k.trim !== undefined && isFinite(k.rt) && Math.abs(k.rt) <= TRIM_MAX_ROT)) return false; if ((k.ea !== undefined && !isFinite(k.ea)) || (k.eb !== undefined && !isFinite(k.eb)) || (k.ea !== undefined && k.eb !== undefined && !(k.eb > k.ea)) || (k.gs && bandEnds(k))) return false; if ((k.cv !== undefined || k.cf !== undefined) && !((k.cv === undefined || (isFinite(k.cv) && Math.abs(k.cv) <= 200)) && (k.cf === undefined || (isFinite(k.cf) && Math.abs(k.cf) <= 200)) && isFinite(k.x0) && isFinite(k.x1))) return false; if ((k.tv !== undefined || k.tf !== undefined) && !((k.tv === undefined || (isFinite(k.tv) && Math.abs(k.tv) <= 150)) && (k.tf === undefined || (isFinite(k.tf) && Math.abs(k.tf) <= 150)) && isFinite(k.x0) && isFinite(k.x1))) return false; if (k.tp !== undefined) { if (!Array.isArray(k.tp) || k.tp.length > 40) return false; for (const q of k.tp) if (!Array.isArray(q) || !isFinite(q[0]) || !isFinite(q[1]) || Math.abs(q[1]) > 200) return false; } if (k.pts !== undefined) { if (!Array.isArray(k.pts) || k.pts.length > 40) return false; for (const q of k.pts) if (!Array.isArray(q) || !isFinite(q[0]) || !isFinite(q[1]) || Math.abs(q[1]) > 400) return false; } } }
    for (const m of d.mounts) if (m.band !== undefined && !(d.bands && d.bands[m.band] && !d.bands[m.band].dc)) return false;
    if (d.masts !== undefined) { if (!Array.isArray(d.masts) || d.masts.filter((k) => !isSpecial(k)).length > MAX_MASTS || d.masts.filter(isSpecial).length > MAX_SPECIAL) return false; for (const k of d.masts) { if (!isFinite(k.x) || !isFinite(k.y) || !isFinite(k.h) || !RIGS[k.rig]) return false; if (k.sty !== undefined && !(Number.isInteger(k.sty) && k.sty >= 0 && k.sty <= 3)) return false; if (k.sct !== undefined && !(Array.isArray(k.sct) && k.sct.length <= 3 && k.sct.every((v) => v === null || (Array.isArray(v) && v.length === 3 && v.every((q) => isFinite(q) && q >= 0 && q <= 255))))) return false; if (k.swh !== undefined && !(Array.isArray(k.swh) && k.swh.length <= 3 && k.swh.every((v) => v === null || (isFinite(v) && v >= 0 && v <= 1)))) return false; if (k.xt !== undefined && !(Array.isArray(k.xt) && k.xt.length <= XT_MAX && k.xt.every((q) => q && isFinite(q.f) && q.f >= 0.2 && q.f <= 1 && isFinite(q.wf) && q.wf >= 0.03 && q.wf <= 0.3))) return false; for (const key of ["ss", "ys", "sx", "sv"]) if (k[key] !== undefined && !(Array.isArray(k[key]) && k[key].length <= 3 && k[key].every((v) => isFinite(v) && v >= 0.15 && v <= 8))) return false; if (k.so !== undefined && !(Array.isArray(k.so) && k.so.length <= 3 && k.so.every((v) => isFinite(v) && v >= -3 && v <= 3))) return false; if (k.cs !== undefined && !(Array.isArray(k.cs) && k.cs.length <= 3 && k.cs.every((c) => c === null || (c && Array.isArray(c.v) && c.v.length >= CUST_MIN && c.v.length <= CUST_MAX && c.v.every((p) => Array.isArray(p) && p.length === 2 && isFinite(p[0]) && isFinite(p[1]) && Math.abs(p[0]) <= 4.5 && p[1] >= -2.5 && p[1] <= 3.5) && (c.rg === undefined || (Array.isArray(c.rg) && c.rg.length <= c.v.length && c.rg.every((q) => Number.isInteger(q) && q >= 0 && q < c.v.length))) && (c.k === undefined || (Array.isArray(c.k) && c.k.length === c.v.length && c.k.every((q) => isFinite(q) && Math.abs(q) <= 0.5))) && (c.sp === undefined || (Array.isArray(c.sp) && c.sp.length <= 8 && c.sp.every((q) => Array.isArray(q) && q.length === 2 && q.every((e) => (Number.isInteger(e) && e >= 0 && e < c.v.length) || (Array.isArray(e) && e.length === 2 && isFinite(e[0]) && isFinite(e[1]) && Math.abs(e[0]) <= 8 && e[1] >= -4 && e[1] <= 5)) && q[0] !== q[1]))))))) return false; } }
    if (d.windows !== undefined) { if (!Array.isArray(d.windows) || d.windows.length > MAX_WINDOWS) return false; for (const w of d.windows) if (!isFinite(w.x) || !isFinite(w.y) || !isFinite(w.w) || !isFinite(w.h) || w.w < 6 || w.w > 60 || w.h < 6 || w.h > 90 || !Number.isInteger(w.s) || w.s < 0 || w.s > 11 || (w.fl !== undefined && typeof w.fl !== "boolean")) return false; }
    if (d.paint !== undefined) { if (!Array.isArray(d.paint) || d.paint.length > MAX_PAINT) return false; for (const p of d.paint) { if (!p || !Array.isArray(p.pts) || p.pts.length < 3 || p.pts.length > MAX_VERTS) return false; for (const q of p.pts) if (!isFinite(q[0]) || !isFinite(q[1])) return false; if (p.mat !== undefined && !MATS[p.mat]) return false; if (p.tex !== undefined && !(texOk(p.tex))) return false; if (p.tint !== undefined && !goodTint(p.tint)) return false; } }
    if (d.rails !== undefined) { if (!Array.isArray(d.rails) || d.rails.length > MAX_RAILS) return false; for (const r of d.rails) { if (!r || !isFinite(r.x0) || !isFinite(r.x1) || !(r.x1 > r.x0) || Math.abs(r.x0) > LIM_X || Math.abs(r.x1) > LIM_X || !isFinite(r.h) || r.h < 6 || r.h > 60 || !isFinite(r.sp) || r.sp < 4 || r.sp > 40 || !isFinite(r.eh) || r.eh < 0 || r.eh > MAX_POST_EH || (r.eh2 !== undefined && !(isFinite(r.eh2) && r.eh2 >= 0 && r.eh2 <= MAX_POST_EH)) || (!(r.mode >= 0 && r.mode <= 3 && Number.isInteger(r.mode)) || (r.lk0 !== undefined && typeof r.lk0 !== 'boolean') || (r.lk1 !== undefined && typeof r.lk1 !== 'boolean')) || !goodHex(r.col)) return false; } }
    if (d.ropes !== undefined) { if (!Array.isArray(d.ropes) || d.ropes.length > MAX_ROPES) return false; for (const r of d.ropes) if (!r.a || !r.b || !isFinite(r.a[0]) || !isFinite(r.a[1]) || !isFinite(r.b[0]) || !isFinite(r.b[1]) || (r.tn !== undefined && !(isFinite(r.tn) && Math.abs(r.tn) <= 80)) || (r.t !== undefined && r.t !== "shroud" && r.t !== "rat") || (r.w !== undefined && !(isFinite(r.w) && r.w >= 4 && r.w <= 40))) return false; }
    return true;
  } catch (e) { return false; }
}
function defaultDesign() {
  const d = {
    blocks: [
      { mat: "oak", pts: [[-130, -20], [130, -20], [106, 40], [-106, 40]] },        // main hull
      { mat: "oak", pts: [[106, 40], [130, -20], [172, -38]] },                      // rising bow
      { mat: "cork", pts: [[-130, -20], [-130, -50], [-84, -50], [-84, -20]] },      // stern deck (light)
      { mat: "ballast", pts: [[-50, 40], [50, 40], [40, 50], [-40, 50]] },          // ballast keel (low weight keeps it upright)
    ],
    mounts: [{ x: -30, y: -20, type: 1 }, { x: 40, y: -20, type: 1 }],
    masts: defaultMasts(),
    batts: [{ x0: -100, y0: -10, x1: 60, y1: 30 }],        // the ammunition store
    ropes: [],
  };
  autoRigAll(d); d.decks = []; d.beams = []; autoInterior(d);
  return d;
}
function defaultMasts() {
  return [{ x: 95, y: -20, h: 90, rig: "square", tiers: 2 }, { x: 5, y: -20, h: 115, rig: "square", tiers: 2 }, { x: -100, y: -50, h: 70, rig: "lateen", tiers: 1 }];
}
function enemyDesign(wave) {          // enemies are built from the very same blocks (facing right; mirrored when spawned)
  const L = 95 + 6 * Math.min(wave, 8), H = 22 + 2 * Math.min(wave, 8), r = 0.8;
  const d = {
    blocks: [
      { mat: "oak", pts: [[-L, -H], [L, -H], [L * r, H + 8], [-L * r, H + 8]] },
      { mat: "oak", pts: [[L * r, H + 8], [L, -H], [L + 34, -H - 14]] },
    ],
    mounts: [{ x: -L * 0.35, y: -H, type: wave >= 5 ? 1 : 0 }],
  };
  d.masts = [{ x: -L * 0.05, y: -H, h: 70 + 3 * Math.min(wave, 8), rig: wave % 2 ? "square" : "gaff", tiers: wave >= 4 ? 2 : 1 }];
  if (wave >= 3) d.mounts.push({ x: L * 0.3, y: -H, type: wave >= 7 ? 1 : 0 });
  if (wave >= 6) d.mounts.push({ x: -L * 0.75, y: -H, type: 0 });
  d.ropes = []; autoRigAll(d); autoInterior(d);
  return d;
}
function mirrorDesign(d) {
  const m = cloneDesign(d);
  for (const b of m.blocks) b.pts = normalizePoly(b.pts.map((p) => [-p[0], p[1]]));
  for (const p of m.paint || []) p.pts = normalizePoly(p.pts.map((q) => [-q[0], q[1]]));
  for (const r of m.rails || []) { const a = -r.x1, b = -r.x0; r.x0 = a; r.x1 = b; if (r.mode === 2) r.mode = 3; else if (r.mode === 3) r.mode = 2; { const l = r.lk0; r.lk0 = r.lk1; r.lk1 = l; if (r.lk0 === undefined) delete r.lk0; if (r.lk1 === undefined) delete r.lk1; } if (r.eh2 !== undefined) { const e = r.eh; r.eh = r.eh2; r.eh2 = e; } }
  for (const bd of m.bands || []) { if (bd.rt) bd.rt = -bd.rt; if (bd.cf !== undefined || bd.cv !== undefined) { const s = bd.cv, f = bd.cf; if (f !== undefined) { bd.cv = f; if (s !== undefined) bd.cf = s; else delete bd.cf; } } if (bd.x1 > bd.x0) { const a = -bd.x1, b = -bd.x0; bd.x0 = a; bd.x1 = b; } if (bandEnds(bd)) { const a = bd.eb === undefined ? undefined : -bd.eb, b = bd.ea === undefined ? undefined : -bd.ea; delete bd.ea; delete bd.eb; if (a !== undefined) bd.ea = a; if (b !== undefined) bd.eb = b; } if (bd.pts) bd.pts = bd.pts.map((q) => [-q[0], q[1]]).reverse(); if (bd.tp) bd.tp = bd.tp.map((q) => [-q[0], q[1]]).reverse(); if (bd.tf !== undefined || bd.tv !== undefined) { const s2 = bd.tv, f2 = bd.tf; if (f2 !== undefined) { bd.tv = f2; if (s2 !== undefined) bd.tf = s2; else delete bd.tf; } } }
  for (const r of m.batts || []) { const a = -r.x1, b = -r.x0; r.x0 = a; r.x1 = b; }
  for (const c of m.mounts) c.x = -c.x;
  for (const k of m.masts || []) k.x = -k.x;
  for (const w of m.windows || []) { w.x = -w.x; w.fl = !w.fl; }
  for (const r of m.ropes || []) { r.a[0] = -r.a[0]; r.b[0] = -r.b[0]; }
  mirrorInterior(m);
  return m;
}

// ---------- shared data (survives scene changes; saved in the browser) ----------
// ---- saving: the browser's localStorage AND (when GDevelop's desktop preview allows it) a file in the home folder.
// Preview windows can get a different localStorage every run, so the file is what keeps ships between sessions.
const SAVE_FILE = "CannonPool_save.json";
function diskPath() { try { if (typeof require !== "function" || (typeof process !== "undefined" && process.env && process.env.CP_NODISK)) return null; return require("path").join(require("os").homedir(), SAVE_FILE); } catch (e) { return null; } }
function diskRead() { try { const p = diskPath(); if (!p) return null; const fs = require("fs"); return fs.existsSync(p) ? fs.readFileSync(p, "utf8") : null; } catch (e) { return null; } }
function diskWrite(txt) { try { const p = diskPath(); if (!p) return false; require("fs").writeFileSync(p, txt); return true; } catch (e) { return false; } }
function goodGalleryEntry(g) { return g && typeof g.name === "string" && g.design && validDesign(g.design); }
function mergeGalleries(...lists) {                         // union by name, the most recently saved copy wins
  const by = new Map();
  for (const L of lists) if (Array.isArray(L)) for (const g of L) if (goodGalleryEntry(g)) { const k = g.name.toLowerCase(), o = by.get(k); if (!o || (g.saved || 0) > (o.saved || 0)) by.set(k, g); }
  return Array.from(by.values()).slice(0, 30);
}
function shared() {
  if (game.__cpShared) return game.__cpShared;
  let sh = { design: defaultDesign(), gold: 0, best: 0, runs: 0 }, blobs = [];
  try { const raw = localStorage.getItem(STORE_KEY); if (raw) blobs.push(JSON.parse(raw)); } catch (e) { /* storage may be unavailable */ }
  try { const raw = diskRead(); if (raw) blobs.push(JSON.parse(raw)); } catch (e) { /* ignore */ }
  blobs = blobs.filter((o) => o && typeof o === "object").sort((x, y) => (y.__saved || 0) - (x.__saved || 0));
  const o = blobs.find((b) => validDesign(b.design));        // newest blob whose current ship is valid
  if (o) { sh = Object.assign(sh, o); if (!sh.design.decks) sh.design.decks = []; if (!sh.design.beams) sh.design.beams = []; if (!sh.design.masts) sh.design.masts = defaultMasts(); if (!sh.design.ropes) sh.design.ropes = []; }
  sh.gallery = mergeGalleries(...blobs.map((b) => b.gallery));    // the gallery never depends on the current ship being valid
  game.__cpShared = sh;
  return sh;
}
function saveShared() {                                      // true when at least one place kept it
  let ok = false;
  try { const sh = game.__cpShared; sh.__saved = Date.now(); const txt = JSON.stringify(sh); try { localStorage.setItem(STORE_KEY, txt); ok = true; } catch (e) { /* quota / blocked */ } if (diskWrite(txt)) ok = true; } catch (e) { /* ignore */ }
  return ok;
}
function blankDesign() {                                     // "New ship": a clean hull to build on, nothing else
  return { blocks: [{ mat: "oak", pts: [[-130, -20], [130, -20], [106, 40], [-106, 40]] }, { mat: "ballast", pts: [[-50, 40], [50, 40], [40, 50], [-40, 50]] }], mounts: [], masts: [], ropes: [], decks: [], beams: [] };
}

function distSeg(px, py, a, b) {
  const ex = b[0] - a[0], ey = b[1] - a[1], l2 = ex * ex + ey * ey || 1, t = clamp(((px - a[0]) * ex + (py - a[1]) * ey) / l2, 0, 1);
  const qx = a[0] + ex * t, qy = a[1] + ey * t;
  return { d: Math.hypot(px - qx, py - qy), x: qx, y: qy };
}

// ================= CUTTING SHAPES OUT OF CONVEX PIECES (craters, bullet tunnels, holes in cloth) =================
function clipKeep(P, nx, ny, c) {         // Sutherland-Hodgman against one half-plane: keep nx*x + ny*y <= c
  const out = [], n = P.length;
  for (let i = 0; i < n; i++) {
    const a = P[i], b = P[(i + 1) % n], fa = nx * a[0] + ny * a[1] - c, fb = nx * b[0] + ny * b[1] - c;
    if (fa <= 0) out.push(a);
    if ((fa < 0 && fb > 0) || (fa > 0 && fb < 0)) { const t = fa / (fa - fb); out.push([a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t]); }
  }
  return out;
}
function convexDiff(A, C) {               // convex A minus convex C = a few convex, non-overlapping pieces (one per edge of C)
  const n = C.length, cc = polyCentroid(C), pieces = [];
  let rest = A;
  for (let i = 0; i < n && rest.length >= 3; i++) {
    const p = C[i], q = C[(i + 1) % n];
    let nx = q[1] - p[1], ny = -(q[0] - p[0]); const L = Math.hypot(nx, ny); if (L < 1e-9) continue;
    nx /= L; ny /= L; let c = nx * p[0] + ny * p[1];
    if (nx * cc[0] + ny * cc[1] > c) { nx = -nx; ny = -ny; c = -c; }             // (nx, ny) points away from C
    const out = clipKeep(rest, -nx, -ny, -c);                                      // the part of the rest beyond this edge
    if (out.length >= 3 && Math.abs(polyArea(out)) > 1e-3) pieces.push(out);
    rest = clipKeep(rest, nx, ny, c);                                              // what is still inside this edge continues
  }
  return pieces;
}
function convexPartsNC(pts) { const key = JSON.stringify(pts), r = convexParts(pts); _cp.delete(key); return r; }      // same, but not remembered (shapes that change every frame)
function ptsDistBoundary(P, x, y) { let d = 1e9; for (let i = 0; i < P.length; i++) { const r = distSeg(x, y, P[i], P[(i + 1) % P.length]).d; if (r < d) d = r; } return d; }
function carvePolys(parts, C, minArea) {   // parts = [{ pts, inner }] (convex). Returns the pieces left after cutting convex C out: [{ pts, inner, fresh }]
  const out = [];
  for (const part of parts) {
    const pcs = convexDiff(part.pts, C).map((q) => normalizePoly(q)).filter((q) => Math.abs(polyArea(q)) >= (minArea || 6));
    pcs.forEach((q) => {
      const n = q.length, inner = [], fresh = [];
      for (let i = 0; i < n; i++) {
        const a = q[i], b = q[(i + 1) % n], m = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2];
        const onC = ptsDistBoundary(C, m[0], m[1]) <= 0.8;
        let inn = false;
        if (!onC) {
          for (const o of pcs) if (o !== q && ptsDistBoundary(o, m[0], m[1]) <= 0.8) { inn = true; break; }
          if (!inn && part.inner) for (let k = 0; k < part.pts.length; k++) if (part.inner[k] && distSeg(m[0], m[1], part.pts[k], part.pts[(k + 1) % part.pts.length]).d <= 0.8) { inn = true; break; }
        }
        inner.push(inn); fresh.push(onC);
      }
      out.push({ pts: q, inner, fresh });
    });
  }
  return out;
}
function jaggedBlob(cx, cy, rx, ry, ang, n, jit) {       // an irregular convex blob (ellipse rx along ang, ry across), like a splintered crater
  const pts = [], c = Math.cos(ang), s = Math.sin(ang);
  for (let i = 0; i < n; i++) {
    const t = (i / n) * 6.2832 + Math.random() * 0.2, k = 1 - jit + Math.random() * 2 * jit, x = Math.cos(t) * rx * k, y = Math.sin(t) * ry * k;
    pts.push([cx + x * c - y * s, cy + x * s + y * c]);
  }
  return convexHull(pts);
}

function fragmentPoly(poly, n, grain, spread) {       // break a convex piece into n+1 convex fragments with random cuts, mostly along the grain (long slivers)
  let pcs = [poly];
  for (let i = 0; i < n; i++) {
    let bi = 0, ba = 0; pcs.forEach((q, k) => { const a = Math.abs(polyArea(q)); if (a > ba) { ba = a; bi = k; } });
    const q = pcs[bi], c = polyCentroid(q), a = grain + (Math.random() - 0.5) * 2 * (spread === undefined ? 0.6 : spread), off = (Math.random() - 0.5) * 0.5;
    const nx = -Math.sin(a), ny = Math.cos(a), bb = bbOf(q), size = Math.max(bb[2] - bb[0], bb[3] - bb[1]), cc = nx * (c[0] + nx * off * size * 0.3) + ny * (c[1] + ny * off * size * 0.3);
    const A = clipKeep(q, nx, ny, cc), B = clipKeep(q, -nx, -ny, -cc);
    if (A.length < 3 || B.length < 3 || Math.abs(polyArea(A)) < 2 || Math.abs(polyArea(B)) < 2) break;
    pcs.splice(bi, 1, A, B);
  }
  return pcs;
}
function convexClip(A, C) {                           // convex A intersected with convex C
  const n = C.length, cc = polyCentroid(C); let r = A;
  for (let i = 0; i < n && r.length >= 3; i++) {
    const p = C[i], q = C[(i + 1) % n]; let nx = q[1] - p[1], ny = -(q[0] - p[0]); const L = Math.hypot(nx, ny); if (L < 1e-9) continue;
    nx /= L; ny /= L; let c = nx * p[0] + ny * p[1];
    if (nx * cc[0] + ny * cc[1] > c) { nx = -nx; ny = -ny; c = -c; }
    r = clipKeep(r, nx, ny, c);
  }
  return r.length >= 3 ? r : [];
}

// a shot rubs the barrel on its way out: aimed up it rides on the lower wall and rolls forward, aimed down it rubs the upper wall and spins backwards, level it only wobbles a little - and there is always some randomness (degrees per second)
function barrelSpin(aimDeg) {
  const a = aimDeg * rad, dir = Math.cos(a) >= 0 ? 1 : -1, up = Math.atan2(-Math.sin(a), Math.abs(Math.cos(a))) / rad;          // up = degrees above the horizon
  return dir * (clamp(up / 45, -2, 2) * 300 * (0.7 + Math.random() * 0.6) + (Math.random() - 0.5) * 260);
}


// ---------- air drag. A real ball does not fly in a vacuum: it loses speed as v*|v| (quadratic drag) and comes down steeper. Each gun has `dr` = (range with drag) / (range in a vacuum) at the best angle, from the table of real guns (Culverin 0.187 ... Mallet's mortar 0.864; the 20-inch Rodman's row was cut off, 0.70 is a guess).
// To keep the practical reach of every gun as it was, the muzzle speed is raised by 1/sqrt(dr) (so the far shots arrive with the energy they used to have, and near shots hit harder, capped by the damage scale).
const DRAG_VREF = 1000, VCAP = 9000;          // fastest muzzle speed (px/s) the physics engine is asked to carry
function ballFlight(k, v, angRad, X, level) {          // fly a shot (px, px/s, up is +y). level: until it is back at height 0 -> {x}; otherwise until x = X -> {y, t}; null if it never gets there
  const dt = 1 / 60; let x = 0, y = 0, vx = v * Math.cos(angRad), vy = v * Math.sin(angRad), t = 0;
  for (let i = 0; i < 2400; i++) {
    const f = 1 / (1 + k * Math.hypot(vx, vy) * dt); vx *= f; vy *= f; vy -= PXG * dt;
    const nx = x + vx * dt, ny = y + vy * dt;
    if (level) { if (ny < 0 && vy < 0) return { x: x + (nx - x) * (y / (y - ny)), t }; }
    else if (nx >= X) { const u = (X - x) / (nx - x); return { y: y + (ny - y) * u, t: t + dt * u }; }
    else if (vx <= 0.5 || (ny < -4000 && vy < 0)) return null;
    x = nx; y = ny; t += dt;
  }
  return null;
}
const _dragK0 = {};
function dragK0(r) {                                    // the drag k (1/px) that, at DRAG_VREF px/s and 45 degrees, throws exactly r times the vacuum range
  const key = r.toFixed(4); if (_dragK0[key] !== undefined) return _dragK0[key];
  const target = r * DRAG_VREF * DRAG_VREF / PXG; let lo = 0, hi = 0.05;
  for (let i = 0; i < 40; i++) { const m = (lo + hi) / 2, rg = ballFlight(m, DRAG_VREF, Math.PI / 4, 0, true); if (rg && rg.x > target) lo = m; else hi = m; }
  return (_dragK0[key] = (lo + hi) / 2);
}
const _dragFor = new Map();
function dragFor(ct, am) {                             // { k: drag per px, boost: muzzle speed multiplier } for one gun firing one kind of shot
  const a = am || AMMO_ITEMS[0], key = ct.name + "|" + a.name; let o = _dragFor.get(key); if (o) return o;
  const r = ct.dr || 1, base = a.spd * ct.spd * VMUL * 1000;
  if (r >= 1) o = { k: 0, boost: 1 };
  else { const boost = clamp(1 / Math.sqrt(r), 1, Math.max(1, VCAP / base)), vref = base * boost; o = { k: dragK0(r) * (DRAG_VREF * DRAG_VREF) / (vref * vref), boost }; }
  _dragFor.set(key, o); return o;
}

function dragSolve(k, vmax, e0, e1, ddx, up) {            // the speed and elevation that land a shot with air drag on a target ddx away and `up` higher (flat arc first, then the high one)
  const X = ddx, miss = (v, ang) => { const f = ballFlight(k, v, ang, X, false); return f ? f.y - up : -1e9; };
  const hit = (v, ang) => { const f = ballFlight(k, v, ang, X, false); return { ang, v, t: f ? f.t : ddx / (v * Math.cos(ang)) }; };
  if (e0 === e1) {
    const th = e0 * rad; if (miss(vmax, th) < 0) return null;
    let lo = 100, hi = vmax; for (let i = 0; i < 28; i++) { const m = (lo + hi) / 2; if (miss(m, th) < 0) lo = m; else hi = m; }
    return hit(Math.max(hi, 100), th);
  }
  const a0 = Math.max(e0, 1), a1 = Math.min(e1, 89);
  const vmin = Math.sqrt(PXG * (up + Math.sqrt(up * up + X * X))) * 0.98;          // the slowest shot that could reach the target even with no air at all: slower ones cannot hit, so they are not tried (this is what made a far shot take tens of ms)
  if (vmin > vmax) return null;
  { let any = false; for (let a = a0; a <= a1 + 1.99 && !any; a += 2) if (miss(vmax, Math.min(a, a1) * rad) >= 0) any = true; if (!any) return null; }          // even the fastest shot lands short at every elevation: no slower one can do better (a shot's height at the target only grows with its speed)
  for (let v = 500 + 60 * Math.max(0, Math.floor((vmin - 500) / 60)); v <= vmax + 59; v += 60) {
    const vv = Math.min(v, vmax); let pa = a0, pf = miss(vv, a0 * rad);
    for (let a = a0 + 2; a <= a1 + 1.99; a += 2) {
      const an = Math.min(a, a1), f = miss(vv, an * rad);
      if ((pf < 0) !== (f < 0) && pf > -1e8) { let lo = pa, hi = an, fl = pf; for (let i = 0; i < 14; i++) { const m = (lo + hi) / 2, fm = miss(vv, m * rad); if ((fm < 0) === (fl < 0)) { lo = m; fl = fm; } else hi = m; } return hit(vv, (lo + hi) / 2 * rad); }
      pa = an; pf = f; if (an >= a1) break;
    }
    if (vv >= vmax) break;
  }
  return null;
}
