// ================= SAILS: masts, rigs and sails drawn from maths, and the wind force they produce =================
// A mast is one generic object { x, y (deck), h (height px, stretchable), rig: "square"|"lateen"|"gaff", tiers (square rig only) }.
// Fore-, main- and mizzenmast are just different positions and sizes of the same thing.
// All shapes are generated in ship-local px (y up = negative). facing = +1 when the bow points toward +x (player), -1 for mirrored enemies.
const RIGS = {
  square: { name: "Square rig", down: 1.00, up: 0.12 },    // great running before the wind, hopeless against it
  lateen: { name: "Lateen",     down: 0.75, up: 0.55 },    // triangular sail on a slanted yard: sails closer to the wind
  gaff:   { name: "Gaff sail",  down: 0.80, up: 0.45 },    // fore-and-aft four-sided sail on a boom and a gaff
  sprit:  { name: "Bowsprit (no sail)", down: 0, up: 0, fixed: true },       // a spar leaning out over the bow, bolted on: never topples
  staysail: { name: "Staysail (ropes only)", down: 0.85, up: 0.65, fixed: true },  // a triangular sail hung by ropes between masts: no wood at all
  jibsail: { name: "Jib (rope to mast + bowsprit)", down: 0.80, up: 0.70, fixed: true },   // tall narrow triangle: head roped to the foremast, two lower corners roped to the bowsprit
  sprittop: { name: "Sprit topsail (mast on the bowsprit)", down: 1.0, up: 0.12, fixed: true },   // a little mast stepped on the bowsprit tip with a platform, a yard and a square sail
  jib:    { name: "Bowsprit + gaff sail", down: 0.90, up: 0.60, fixed: true }, // the same spar with a gaff-type sail (boom + gaff) hung under it
};
const RIG_LIST = ["square", "lateen", "gaff", "sprit", "jib", "staysail", "jibsail", "sprittop"];
const BOW_LEAN = 1.2, JIB_SQ = 0.45;     // the bowsprit's sail faces forward, so from the side it is drawn squished to this fraction of its true width      // a bowsprit's lean from vertical (rad): about 21 degrees above the horizontal
const isRopeSail = (m) => m.rig === "staysail" || m.rig === "jibsail";                  // sails with no wood at all: they hang by ropes
const isSpar = (m) => m.rig === "sprit" || m.rig === "jib";                                // the bowsprits
const leans = (m) => isSpar(m);                                                          // fixed spars that lean out over the bow
const isFixed = (m) => !!(RIGS[m.rig] && RIGS[m.rig].fixed);
function jibGeom(m, f) {                  // the jib: tack (x,y) forward, clew back along the slope of the bowsprit, head high and leaning aft
  f = f || 1; const Lb = 0.42 * m.h * sailWide(m, 0), a = Math.PI / 2 - BOW_LEAN, ph = 0.32;
  const T = [m.x, m.y], C = [m.x - Math.cos(a) * f * Lb, m.y + Math.sin(a) * Lb], M = [(T[0] + C[0]) / 2, (T[1] + C[1]) / 2];
  const hh = m.h * sailH(m, 0);                                    // the sail-height multiplier shortens / lengthens the cloth from top to bottom
  return { T, C, H: [M[0] - Math.sin(ph) * f * hh, M[1] - Math.cos(ph) * hh] };
}
function mastTip(m, f) { if (m.rig === "jibsail") return jibGeom(m, f).H; if (m.rig === "staysail") return [m.x - (f || 1) * 0.38 * m.h * sailH(m, 0), m.y - m.h * sailH(m, 0)]; return leans(m) ? [m.x + Math.sin(BOW_LEAN) * m.h * (f || 1), m.y - Math.cos(BOW_LEAN) * m.h] : [m.x, m.y - m.h]; }
function mastCom(m, f) { const t = mastTip(m, f); return [m.x + (t[0] - m.x) * 0.55, m.y + (t[1] - m.y) * 0.55]; }     // where the wind pushes
const sailThick = (m, i) => (m.ss && m.ss[i] !== undefined ? m.ss[i] : (m.sw || 1));      // cloth thickness of one sail (x)
const yardThick = (m, i) => (m.ys && m.ys[i] !== undefined ? m.ys[i] : 1);                // thickness of the spar holding that sail's head (x)
const sailWide = (m, i) => (m.sx && m.sx[i] !== undefined ? m.sx[i] : 1);                  // how wide / long one sail is (x)
function mastDir(m, f) { const t = mastTip(m, f); return [(t[0] - m.x) / m.h, (t[1] - m.y) / m.h]; }     // axis of a fixed spar / stay per unit of length
const sailH = (m, i) => (m.sv && m.sv[i] !== undefined ? m.sv[i] : 1);                    // how tall one sail is (x)
const sailOff = (m, i) => (m.so && m.so[i] !== undefined ? m.so[i] : 0);                  // how far one sail is moved up (+) / down (-) the mast, as a fraction of the mast height
const isSpecial = (m) => !["square", "lateen", "gaff"].includes(m.rig);                  // bowsprits, jibs, staysails, sprit topsails: their own category, with their own limit
// vertical placement of one sail on its mast: its natural extent [a, b] (fractions of the mast height above the foot) is scaled by the sail's height
// (about its top for a hanging square sail, else about its foot) and slid up / down the mast, never off the mast. Returns u -> u'.
function vmap(m, i, a, b, top) {
  if (hasCust(m, i)) {                    // custom sails are free: no clamping to the mast (massive triangles, junk sails...)
    const Hc = clamp(sailH(m, i), 0.25, 8), oc = sailOff(m, i);
    if (top) { const t2 = b + oc; return (u) => t2 - (b - u) * Hc; }
    const a2 = a + oc; return (u) => a2 + (u - a) * Hc;
  }
  const len0 = b - a, Hf = clamp(sailH(m, i), 0.25, Math.min(3, 0.95 / len0)), len = len0 * Hf, off = sailOff(m, i);
  if (top) { const t2 = clamp(b + off, 0.04 + len, 1); return (u) => t2 - (b - u) * Hf; }
  const a2 = clamp(a + off, 0.04, 1 - len); return (u) => a2 + (u - a) * Hf;
}
// ---- modular sails: any sail on a mast (square / lateen / gaff / sprit topsail) can be replaced by a free polygon
// cs[i] = { v: [[u, w], ...], k: [curve per edge] }: u in -1..1 across the sail's width (+ = toward the bow), w in 0..1 from its head down to its foot;
// k[j] = how far edge j bows outward at its middle, as a fraction of that edge's length (negative = dips in).
const CUST_MAX = 12, CUST_MIN = 3;
const CUST_PRESETS = {
  trap: { name: "Trapezoid", v: [[-0.62, 0], [0.62, 0], [1, 1], [-1, 1]], k: [0, 0, 0.04, 0] },
  rect: { name: "Rectangle", v: [[-1, 0], [1, 0], [1, 1], [-1, 1]], k: [-0.03, 0, 0.02, 0] },
  tri:  { name: "Triangle", v: [[0, 0], [1, 1], [-1, 1]], k: [0, 0.02, 0.04] },
  gaff: { name: "Gaff (boom + gaff spar)", v: [[1, 0.24], [-0.44, 0], [-1, 1], [1, 1]], k: [0.03, 0.04, 0.03, 0], sp: [[0, 1], [2, 3]] },   // spars join two corners: here the gaff (head) and the boom (foot)
};
CUST_PRESETS.junk = { name: "Junk (Chinese, battened)", v: [[-1, 0], [1, 0], [1.08, 1], [-1.08, 1]], k: [-0.05, 0.03, 0.03, 0.03], sp: [[[-1.06,0.2],[1.06,0.2]],[[-1.06,0.4],[1.06,0.4]],[[-1.06,0.6],[1.06,0.6]],[[-1.06,0.8],[1.06,0.8]], [[-1.0,0.0],[1.0,0.0]]] };   // full-width battens run across the cloth, a bit past the edges
const CUST_LIST = ["trap", "rect", "tri", "gaff", "junk"];
const hasCust = (m, i) => !!(m && m.cs && m.cs[i] && m.cs[i].v && !isFixed(m));
function sailFrame(m, i, f) {            // where a sail's normalized box sits: centre x, top y, width, height (ship-local px, upright mast)
  f = f || 1; const h = m.h, bx = m.x, by = m.y;
  if (m.rig === "square" || m.rig === "sprittop") {
    const n = m.rig === "sprittop" ? 1 : clamp(m.tiers | 0, 1, 3), band = (h * 0.8) / n, topU = 0.9 - (i * band) / h, botU = topU - (band * 0.9) / h, U = vmap(m, i, botU, topU, true);
    return { cx: bx, ytop: by - h * U(topU), W: h * 0.6 * (0.72 + 0.28 * (n > 1 ? i / (n - 1) : 1)) * sailWide(m, i), H: h * (U(topU) - U(botU)) };
  }
  if (m.rig === "lateen") { const L = h * 0.95 * sailWide(m, 0), U = vmap(m, 0, 0.2, 0.98, false); return { cx: bx - f * 0.11 * L, ytop: by - h * U(0.98), W: L, H: h * (U(0.98) - U(0.2)) }; }
  if (m.rig === "gaff") { const Lg = h * 0.62 * sailWide(m, 0), U = vmap(m, 0, 0.2, 0.86, false); return { cx: bx - f * Lg * 0.5, ytop: by - h * U(0.86), W: Lg, H: h * (U(0.86) - U(0.2)) }; }
  return null;
}
const custW = (fr, f, p) => [fr.cx + f * p[0] * fr.W / 2, fr.ytop + p[1] * fr.H];
// a spar end is either a corner number (it follows that corner) or a free point [u, w] (it can go anywhere, e.g. a gaff longer than the sail)
const custEnd = (cs, fr, f, e) => (typeof e === "number" ? (cs.v[e] ? custW(fr, f, cs.v[e]) : null) : Array.isArray(e) ? custW(fr, f, e) : null);
function custTopYard(cs) {              // the default yard along the head of the sail, as two free ends
  const wmin = Math.min(...cs.v.map((p) => p[1])), top = cs.v.filter((p) => p[1] <= wmin + 0.04);
  let u0 = Math.min(...top.map((p) => p[0])), u1 = Math.max(...top.map((p) => p[0]));
  if (u1 - u0 < 0.3) { const c = (u0 + u1) / 2; u0 = c - 0.15; u1 = c + 0.15; }
  return [[u0, wmin], [u1, wmin]];
}
function custEdge(cs, fr, f, j, n) {     // the points of edge j (vertex j to the next), curved by k[j]
  const nv = cs.v.length, wv = cs.v.map((p) => custW(fr, f, p)), a = wv[j], b = wv[(j + 1) % nv], k = (cs.k && cs.k[j]) || 0;
  let ar = 0; for (let q = 0; q < nv; q++) { const p1 = wv[q], p2 = wv[(q + 1) % nv]; ar += p1[0] * p2[1] - p2[0] * p1[1]; }
  const dx = b[0] - a[0], dy = b[1] - a[1], L = Math.hypot(dx, dy) || 1, sg = ar > 0 ? 1 : -1;
  const c = [(a[0] + b[0]) / 2 + sg * dy / L * 2 * k * L, (a[1] + b[1]) / 2 - sg * dx / L * 2 * k * L];
  return k ? bez2(a, c, b, n) : [a, b];
}
const nSails = (m) => (m.rig === "sprittop" ? 1 : m.rig === "square" ? clamp(m.tiers | 0, 1, 3) : m.rig === "sprit" ? 0 : 1);
const MAST_MIN = 50, MAX_MASTS = 10, MAX_SPECIAL = 12, HULL_SUB = 0.1, CORNER_LOSS = 0.25, ROPE_T = 500, ROPE_EA = 14000, ROPE_C = 0.5, LOAD_K = 20, RUST_S = 1.0, PHI_BREAK = 1.15, SAIL_K = 50, SAIL_EXP = 0.6, HEEL_ARM = 0.4, OARS = 40;
// Drive grows with sail area^0.75 (big sails make the wind less effective per px^2). HEEL_ARM shortens the heeling lever:
// a real hull is much wider than this side view shows, so it resists rolling far better than a 2D slice would.

// tallest legal mast: its top may not go above the ceiling of the dock
const mastMaxH = (k) => Math.max(MAST_MIN, Math.floor((k.y + LIM_Y) / 5) * 5);
// quadratic Bezier: n+1 points from a to b bending toward control c
function bez2(a, c, b, n) {
  const out = [];
  for (let i = 0; i <= n; i++) { const t = i / n, u = 1 - t; out.push([u * u * a[0] + 2 * u * t * c[0] + t * t * b[0], u * u * a[1] + 2 * u * t * c[1] + t * t * b[1]]); }
  return out;
}
// the whole mast as polygons/lines; wind = { dir: +1/-1 (toward which way it blows), speed: 0..1.2 }, t = clock (flutter)
function mastShape(m, facing, t, wind, furled) {
  const f = facing || 1, bx = m.x, by = m.y, h = m.h;
  const dir = wind ? wind.dir : 0, sp = wind ? clamp(wind.speed, 0, 1.2) : 0;
  const X = (fwd) => bx + fwd * f;                                  // fwd > 0 = toward the bow
  const pw = (m.pw || 7) / 2;
  let sl = 0, bm = 1;                                   // slack (corner not tied) sails hang loose and flutter more
  const setS = (n) => { sl = m.slackS && m.slackS[n] ? m.slackS[n] : 0; bm = 1 - 0.45 * sl; };
  const out = { pole: [[bx - pw, by], [bx + pw, by], [bx + pw * 0.47, by - h], [bx - pw * 0.47, by - h]], sails: [], yards: [], folds: [], bundles: [], flag: null, corners: [], verts: [], vertsAt: {}, rings: [] };
  if (isRopeSail(m)) {                 // placeholder pole (never drawn or hit: a staysail has no wood, the luff is just a rope)
    const tp = mastTip(m, f), dx = tp[0] - bx, dy = tp[1] - by, L0 = Math.hypot(dx, dy) || 1, nx = -dy / L0 * 3, ny = dx / L0 * 3;
    out.pole = [[bx + nx, by + ny], [bx - nx, by - ny], [tp[0] - nx, tp[1] - ny], [tp[0] + nx, tp[1] + ny]];
  }
  const flutter = (ph, amp) => amp * (1 + 1.6 * sl) * Math.sin(t * 2.7 + ph);
  const customSail = (i, n) => {          // a sail the player shaped: hangs from a yard along its top edge, two lowest corners to rope down
    let cs = m.cs[i]; const fr = sailFrame(m, i, f), W = fr.W, Hs = fr.H;
    if (m.pulls && m.pulls.length) {          // a rope with tension pulls / pushes the exact vertex it is tied to (the polygon stays clean)
      const w0 = cs.v.map((p) => custW(fr, f, p)); let cs2 = null;
      for (const pl of m.pulls) {
        const mag = pl[4]; if (!mag) continue;
        let bj = -1, bd = 2.5; w0.forEach((q, j) => { const dd = Math.hypot(q[0] - pl[0], q[1] - pl[1]); if (dd < bd) { bd = dd; bj = j; } });
        if (bj < 0) continue;
        const L = Math.hypot(pl[2] - pl[0], pl[3] - pl[1]) || 1;
        cs2 = cs2 || Object.assign({}, cs, { v: cs.v.map((p) => p.slice()) });
        cs2.v[bj][0] += f * (pl[2] - pl[0]) / L * mag / (W / 2 || 1); cs2.v[bj][1] += (pl[3] - pl[1]) / L * mag / (Hs || 1);
      }
      if (cs2) cs = cs2;
    }
    const wv = cs.v.map((p) => custW(fr, f, p));
    const wmin = Math.min(...cs.v.map((p) => p[1])), top = cs.v.filter((p) => p[1] <= wmin + 0.04);
    let u0 = Math.min(...top.map((p) => p[0])), u1 = Math.max(...top.map((p) => p[0]));
    if (u1 - u0 < 0.3) { const c = (u0 + u1) / 2; u0 = c - 0.15; u1 = c + 0.15; }
    const yy = fr.ytop + wmin * Hs;
    if (cs.sp) { for (const [a, b] of cs.sp) { const p = custEnd(cs, fr, f, a), q = custEnd(cs, fr, f, b); if (p && q && Math.hypot(q[0] - p[0], q[1] - p[1]) > 1) out.yards.push([p[0], p[1], q[0], q[1], 2.8, i]); } }      // spars the player made: free ends or tied to corners
    else out.yards.push([fr.cx + f * u0 * W / 2, yy, fr.cx + f * u1 * W / 2, yy, 2.6, i]);
    const low = wv.map((q, j) => ({ q, w: cs.v[j][1] })).sort((a, b) => b.w - a.w).slice(0, 2).map((o) => o.q).sort((a, b) => a[0] - b[0]);
    out.corners.push(low.length > 1 ? low : [low[0], low[0]]); out.verts.push(wv); out.vertsAt[i] = wv;
    if (cs.rg) for (const j of cs.rg) if (wv[j]) out.rings.push(wv[j]);          // the corners the player fitted an iron ring to
    setS(i);
    if (m.sailGone) return;
    if (furled) { out.bundles.push([fr.cx + f * u0 * W / 2, yy + 2.5, fr.cx + f * u1 * W / 2, yy + 2.5, 5]); return; }
    const bulge = bm * dir * 0.22 * W * (0.3 + 0.7 * sp) * (1 + flutter(i * 1.7, 0.08));
    const wind = (x, y) => {                  // the cloth billows between its corners; the corners themselves (where ropes tie on) never move
      let dm = 1e9; for (const q of wv) dm = Math.min(dm, Math.hypot(q[0] - x, q[1] - y));
      const t = Math.min(1, dm / 18), g = t * t * (3 - 2 * t);
      const u = (x - fr.cx) / ((f * W / 2) || 1), w = clamp((y - fr.ytop) / (Hs || 1), 0, 1);
      return [x + g * bulge * (1 - Math.min(1, u * u)) * Math.sin(Math.PI * w) * 0.6, y + g * flutter(i + u * 4, 1.6) * w];
    };
    let raw = [];
    for (let j = 0; j < cs.v.length; j++) { const e = custEdge(cs, fr, f, j, 8); raw = raw.concat(e.slice(0, -1)); }
    const pts = raw.map((q) => wind(q[0], q[1]));
    out.sails.push(pts);
    for (const u of [-0.5, 0, 0.5]) {         // fold lines: a vertical scan through the cloth, measured on the cloth's own outline (before it billows), one line for every stretch that really is cloth, so a curved or hollow edge never gets a fold across empty air
      const x = fr.cx + f * u * W / 2, ys = [];
      for (let q = 0; q < raw.length; q++) { const a = raw[q], b = raw[(q + 1) % raw.length]; if ((a[0] - x) * (b[0] - x) < 0) ys.push(a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0])); }
      ys.sort((p, q) => p - q);
      for (let q = 0; q + 1 < ys.length; q += 2) {
        const y0 = ys[q] + 2, y1 = ys[q + 1] - 2; if (y1 - y0 < 12) continue;
        const ln = []; for (let k = 0; k <= 6; k++) ln.push(wind(x, y0 + (y1 - y0) * k / 6)); out.folds.push(ln);
      }
    }
  };
  if (m.rig === "square" || m.rig === "sprittop") {
    const n = m.rig === "sprittop" ? 1 : clamp(m.tiers | 0, 1, 3), band = (h * 0.8) / n;
    for (let i = 0; i < n; i++) {
      if (hasCust(m, i)) { customSail(i); continue; }
      const topU = 0.9 - (i * band) / h, botU = topU - (band * 0.9) / h, U = vmap(m, i, botU, topU, true), ytop = by - h * U(topU), Hs = h * (U(topU) - U(botU)), Wy = h * 0.6 * (0.72 + 0.28 * (n > 1 ? i / (n - 1) : 1)) * sailWide(m, i);
      out.yards.push([bx - Wy * 0.53, ytop, bx + Wy * 0.53, ytop, 2.6, i]);
      out.corners.push([[bx - Wy / 2 * (1 - 0.14 * 0), ytop + Hs], [bx + Wy / 2, ytop + Hs]]);
      setS(i);
      if (m.sailGone) continue;
      if (furled) { out.bundles.push([bx - Wy * 0.5, ytop + 2.5, bx + Wy * 0.5, ytop + 2.5, 5]); continue; }
      const bulge = bm * dir * 0.22 * Wy * (0.3 + 0.7 * sp) * (1 + flutter(i * 1.7, 0.08));
      // surface: u in [-1,1] across the yard, v in [0,1] down the sail. The belly bulges with the wind, the foot sags.
      const P = (u, v) => [bx + u * (Wy / 2) * (1 - 0.14 * Math.sin(Math.PI * v)) + bulge * (1 - u * u) * Math.sin(Math.PI * v) * 0.6,
        ytop + v * Hs * (1 + 0.14 * (1 - u * u) * v) + flutter(i + u * 4, 1.6) * v];
      const N = 8, pts = [];
      for (let k = 0; k <= N; k++) pts.push(P(-1 + (2 * k) / N, 0));
      for (let k = 1; k <= N; k++) pts.push(P(1, k / N));
      for (let k = 1; k <= N; k++) pts.push(P(1 - (2 * k) / N, 1));
      for (let k = N - 1; k >= 1; k--) pts.push(P(-1, k / N));
      out.sails.push(pts);
      for (const u of [-0.5, 0, 0.5]) { const ln = []; for (let k = 0; k <= 6; k++) ln.push(P(u, k / 6)); out.folds.push(ln); }
    }
  } else if ((m.rig === "lateen" || m.rig === "gaff") && hasCust(m, 0)) {
    customSail(0);
  } else if (m.rig === "lateen") {
    const L = h * 0.95 * sailWide(m, 0);
    const U = vmap(m, 0, 0.2, 0.98, false), tack = [X(0.40 * L), by - h * U(0.2)], peak = [X(-0.18 * L), by - h * U(0.98)], clew = [X(-0.62 * L), by - h * U(0.22)];
    out.yards.push([tack[0], tack[1], peak[0], peak[1], 3, 0]);
    out.corners.push([tack, clew]); setS(0);
    if (m.sailGone) { /* torn away */ }
    else if (furled) out.bundles.push([tack[0], tack[1], peak[0], peak[1], 6]);
    else {
      const bw = bm * dir * 0.16 * L * (0.3 + 0.7 * sp) * (1 + flutter(0.5, 0.1));
      const mid = (p, q) => [(p[0] + q[0]) / 2, (p[1] + q[1]) / 2];
      const luff = bez2(tack, [mid(tack, peak)[0] + bw * 0.35, mid(tack, peak)[1]], peak, 8);
      const leech = bez2(peak, [mid(peak, clew)[0] + bw, mid(peak, clew)[1] + flutter(1, 2)], clew, 10);
      const foot = bez2(clew, [mid(clew, tack)[0] + bw * 0.4, mid(clew, tack)[1] + 0.1 * L + flutter(2, 2)], tack, 10);
      out.sails.push(luff.concat(leech.slice(1), foot.slice(1)));
      for (const s of [0.3, 0.55, 0.8]) { const a = luff[Math.round(s * 8)], b = foot[Math.round((1 - s) * 10)]; out.folds.push(bez2(a, [(a[0] + b[0]) / 2 + bw * 0.5, (a[1] + b[1]) / 2], b, 6)); }
    }
  } else if (m.rig === "gaff") {
    const Lg = h * 0.62 * sailWide(m, 0);
    const U = vmap(m, 0, 0.2, 0.86, false), M1 = [bx, by - h * U(0.2)], B = [X(-Lg), by - h * U(0.2)], G = [X(-Lg * 0.72), by - h * U(0.86)], M2 = [bx, by - h * U(0.7)];
    out.yards.push([M1[0], M1[1], B[0], B[1], 3.2, 0], [M2[0], M2[1], G[0], G[1], 2.6, 0]);
    out.corners.push([M1, B]); setS(0);
    if (m.sailGone) { /* torn away */ }
    else if (furled) out.bundles.push([M1[0], M1[1] - 4, B[0], B[1] - 4, 5]);
    else {
      const bw = bm * dir * 0.18 * Lg * (0.3 + 0.7 * sp) * (1 + flutter(0.9, 0.1));
      const mid = (p, q) => [(p[0] + q[0]) / 2, (p[1] + q[1]) / 2];
      const foot = bez2(M1, [mid(M1, B)[0] + bw * 0.3, mid(M1, B)[1] + 0.07 * Lg + flutter(0, 1.5)], B, 10);
      const leech = bez2(B, [mid(B, G)[0] + bw, mid(B, G)[1] + flutter(1.3, 2)], G, 10);
      const head = bez2(G, [mid(G, M2)[0] + bw * 0.3, mid(G, M2)[1] - 3], M2, 8);
      out.sails.push(foot.concat(leech.slice(1), head.slice(1)));
      for (const s of [0.3, 0.6]) { const a = foot[Math.round(s * 10)], b = head[Math.round((1 - s) * 8)]; out.folds.push(bez2(a, [(a[0] + b[0]) / 2 + bw * 0.6, (a[1] + b[1]) / 2], b, 6)); }
    }
  }
  const pullAll = (sails) => {
  if (m.pulls && m.pulls.length) {   // sheets (ropes) stretch the sail corners toward where they are tied down
    for (const sp of sails) for (const [sx, sy, hx, hy, mag, cust] of m.pulls) {
      if (mag === 0 || cust) continue;           // custom sails move the exact vertex instead (see customSail)
      let bi = -1, bd = 1e9;
      for (let i = 0; i < sp.length; i++) { const d2 = Math.hypot(sp[i][0] - sx, sp[i][1] - sy); if (d2 < bd) { bd = d2; bi = i; } }
      if (bd > 22) continue;
      const L2 = Math.hypot(hx - sx, hy - sy) || 1, mv = mag !== undefined ? mag : Math.min(18, 0.2 * L2), ux = (hx - sx) / L2, uy = (hy - sy) / L2;
      for (let di = -4; di <= 4; di++) {
        const j = (bi + di + sp.length) % sp.length, w = 1 - Math.abs(di) / 5;
        sp[j] = [sp[j][0] + ux * mv * w, sp[j][1] + uy * mv * w];
      }
    }
  }
  };
  pullAll(out.sails);
  if (!isFixed(m)) {                // pennant at the masthead: a travelling sine wave streaming downwind
    const d = dir || 1, fl = [], fl2 = [];
    for (let k = 0; k <= 8; k++) { const s = k / 8, y = by - h - 4 + 2.6 * s * Math.sin(6 * s - t * 7), x = bx + d * s * 24; fl.push([x, y - 3 * (1 - s)]); fl2.push([x, y + 3 * (1 - s)]); }
    out.flag = fl.concat(fl2.reverse());
  }
  const rotA = (m.phi || 0) + (leans(m) ? BOW_LEAN * f : 0);
  if (rotA) {                        // the mast is leaning on its (rusty) hinge (or is a bowsprit): turn everything about the foot
    const c = Math.cos(rotA), sn = Math.sin(rotA), R = (p) => [bx + (p[0] - bx) * c - (p[1] - by) * sn, by + (p[0] - bx) * sn + (p[1] - by) * c];
    out.pole = out.pole.map(R); if (out.flag) out.flag = out.flag.map(R);
    out.sails = out.sails.map((l) => l.map(R)); out.folds = out.folds.map((l) => l.map(R));
    out.yards = out.yards.map((y) => { const p = R([y[0], y[1]]), q = R([y[2], y[3]]); return [p[0], p[1], q[0], q[1], y[4], y[5]]; });
    out.bundles = out.bundles.map((y) => { const p = R([y[0], y[1]]), q = R([y[2], y[3]]); return [p[0], p[1], q[0], q[1], y[4]]; });
    out.rings = out.rings.map(R); out.corners = out.corners.map((c2) => c2.map(R)); out.verts = out.verts.map((l) => l.map(R)); for (const kk in out.vertsAt) out.vertsAt[kk] = out.vertsAt[kk].map(R);
  }
  if (m.rig === "jib") {            // a forward-facing sail hung from a horizontal yard that crosses the bowsprit; seen from the side it is squished
    const ps = clamp(0.8 + sailOff(m, 0), 0.2, 1), ax = bx + Math.sin(BOW_LEAN) * f * h * ps, ay = by - Math.cos(BOW_LEAN) * h * ps;       // where the yard sits on the spar
    const Wy = h * 0.6 * sailWide(m, 0) * JIB_SQ, Hs = h * 0.46 * sailH(m, 0), ytop = ay;
    out.yards.push([ax - Wy * 0.53, ytop, ax + Wy * 0.53, ytop, 2.6, 0]);
    out.corners.push([[ax - Wy / 2, ytop + Hs], [ax + Wy / 2, ytop + Hs]]);
    setS(0);
    if (m.sailGone) { /* torn away */ }
    else if (furled) out.bundles.push([ax - Wy * 0.5, ytop + 2.5, ax + Wy * 0.5, ytop + 2.5, 5]);
    else {
      const bulge = bm * dir * 0.22 * Wy * (0.3 + 0.7 * sp) * (1 + flutter(0.4, 0.08));
      const P = (u, v) => [ax + u * (Wy / 2) * (1 - 0.14 * Math.sin(Math.PI * v)) + bulge * (1 - u * u) * Math.sin(Math.PI * v) * 0.6,
        ytop + v * Hs * (1 + 0.14 * (1 - u * u) * v) + flutter(u * 4, 1.6) * v];
      const N = 8, pts = [];
      for (let k = 0; k <= N; k++) pts.push(P(-1 + (2 * k) / N, 0));
      for (let k = 1; k <= N; k++) pts.push(P(1, k / N));
      for (let k = 1; k <= N; k++) pts.push(P(1 - (2 * k) / N, 1));
      for (let k = N - 1; k >= 1; k--) pts.push(P(-1, k / N));
      out.sails.push(pts);
      pullAll([pts]);
      for (const u of [-0.5, 0, 0.5]) { const ln = []; for (let k = 0; k <= 6; k++) ln.push(P(u, k / 6)); out.folds.push(ln); }
    }
  }
  if (m.rig === "staysail") {       // triangle: head high on the stay, tack on deck at the front, clew trailing back along the deck
    const Hd = mastTip(m, f), T = [bx, by];
    const vx = -0.38 * h * sailH(m, 0), vy = -h * sailH(m, 0), vl = Math.hypot(vx, vy), sgn = m.flip ? -1 : 1;           // isosceles: the clew sits on the perpendicular bisector of the luff (head-tack), pointing sideways
    const dd = vl * 0.8 * sailWide(m, 0), C = [(Hd[0] + T[0]) / 2 + (vy / vl) * f * dd * sgn, (Hd[1] + T[1]) / 2 + (-vx / vl) * dd * sgn];
    out.corners.push([T, C]); setS(0);       // the two LOWER corners are the ones that get roped (the head hangs from the stay by itself)
    if (m.sailGone) { /* torn away */ }
    else if (furled) out.bundles.push([T[0], T[1], Hd[0], Hd[1], 6]);
    else {
      const bw = bm * dir * 0.12 * h * (0.3 + 0.7 * sp) * (1 + flutter(0.5, 0.1));
      const mid = (p, q) => [(p[0] + q[0]) / 2, (p[1] + q[1]) / 2];
      const luff = bez2(T, [mid(T, Hd)[0], mid(T, Hd)[1]], Hd, 8);
      const leech = bez2(Hd, [mid(Hd, C)[0] + bw, mid(Hd, C)[1] + flutter(1, 2)], C, 10);
      const foot = bez2(C, [mid(C, T)[0] + bw * 0.3, mid(C, T)[1] + 0.06 * h + flutter(2, 2)], T, 10);
      const pts = luff.concat(leech.slice(1), foot.slice(1));
      out.sails.push(pts); pullAll([pts]);
      for (const q of [0.3, 0.55, 0.8]) { const a = luff[Math.round(q * 8)], b = foot[Math.round((1 - q) * 10)]; out.folds.push(bez2(a, [(a[0] + b[0]) / 2 + bw * 0.4, (a[1] + b[1]) / 2], b, 6)); }
    }
  }
  if (m.rig === "jibsail") {        // tall narrow triangle hung between the bowsprit (two lower corners) and the foremast (head)
    const { T, C, H } = jibGeom(m, f);
    out.corners.push([T, C]); setS(0);       // only the two lower corners are roped (the head is fixed to the foremast)
    if (m.sailGone) { /* torn away */ }
    else if (furled) out.bundles.push([T[0], T[1], H[0], H[1], 6]);
    else {
      const bw = bm * dir * 0.1 * m.h * (0.3 + 0.7 * sp) * (1 + flutter(0.5, 0.1));
      const mid = (p, q) => [(p[0] + q[0]) / 2, (p[1] + q[1]) / 2];
      const luff = bez2(T, [mid(T, H)[0] + bw * 0.3, mid(T, H)[1]], H, 8);
      const leech = bez2(H, [mid(H, C)[0] + bw, mid(H, C)[1] + flutter(1, 2)], C, 10);
      const foot = bez2(C, [mid(C, T)[0], mid(C, T)[1] + 0.03 * m.h + flutter(2, 1.5)], T, 6);
      const pts = luff.concat(leech.slice(1), foot.slice(1));
      out.sails.push(pts); pullAll([pts]);
      for (const q of [0.3, 0.55, 0.8]) { const a = luff[Math.round(q * 8)], b = leech[Math.round((1 - q) * 10)]; out.folds.push(bez2(a, [(a[0] + b[0]) / 2 + bw * 0.3, (a[1] + b[1]) / 2], b, 6)); }
    }
  }
  return out;
}
const _saCache = {};
function sailAreas(m) {                 // per sail: px^2 of canvas and the "yard weight" (spar length x base thickness), from the maths at zero wind
  const key = m.rig + m.h + "/" + (m.tiers | 0) + "/" + (m.sx ? m.sx.join(",") : "") + "/" + (m.sv ? m.sv.join(",") : "") + "/" + (m.cs ? JSON.stringify(m.cs) : "");
  if (_saCache[key] === undefined) {
    const sh = mastShape({ x: 0, y: 0, h: m.h, rig: m.rig, tiers: m.tiers, sx: m.sx, sv: m.sv, cs: m.cs }, 1, 0, null, false);
    const fwd = m.rig === "jib" ? 1 / JIB_SQ : 1;      // a forward-facing sail catches the wind with its full width, however thin it is drawn
    const arr = sh.sails.map((sp) => ({ a: Math.abs(polyArea(sp)) * fwd, cov: 0 }));
    for (const y of sh.yards) if (arr[y[5] || 0]) arr[y[5] || 0].cov += Math.hypot(y[2] - y[0], y[3] - y[1]) * y[4] * fwd;
    _saCache[key] = arr;
  }
  return _saCache[key];
}
function sailArea(m) { return m ? sailAreas(m).reduce((t, o) => t + o.a, 0) : 0; }          // px^2 of canvas
// drive of the sails: a thicker head spar covers canvas and stiff, thick cloth catches less wind, so thickness is subtracted from power
const yardFactor = (o, ys) => clamp(1 - 2 * o.cov * (ys - 1) / Math.max(1, o.a), 0.2, 1.2);
const clothFactor = (ss) => 1 / (1 + 0.25 * (ss - 1));
function sailPowerArea(m) { if (!m) return 0; let t = 0; sailAreas(m).forEach((o, i) => { t += o.a * yardFactor(o, yardThick(m, i)) * clothFactor(sailThick(m, i)); }); return t; }
function sailWeighted(m) { let t = 0; sailAreas(m).forEach((o, i) => { t += o.a * sailThick(m, i); }); return t; }
// light spars and canvas: rigging is a few % of the ship. pw = pole thickness (px), sw = sail cloth thickness (x)
function mastMass(m) { return (isRopeSail(m) ? 0 : m.h * (m.pw || 7) * 0.735 * A2M * 0.3 * mastWoodMass(m)) + (m.sailGone ? 0 : sailWeighted(m) * A2M * 0.03 + sailAreas(m).reduce((t, o, i) => t + o.cov * (yardThick(m, i) - 1), 0) * A2M * 0.3); }
function mastCost(m) { return Math.round(30 + m.h * 0.5 + (sailWeighted(m) / 1000) * 8 + (m.pw || 7) * m.h * 0.01); }
const mastHp = (m) => (30 + m.h * 0.45) * Math.pow((m.pw || 7) / 7, 1.5) * mastWoodHp(m);

const SAIL_PAL = { pole: [104, 72, 42], yard: [84, 58, 34], sail: [238, 230, 208], fold: [176, 168, 142], flag: [196, 44, 44], hole: [58, 46, 36] };
// which sail picture a sail gets: 0 square, 1 trapezoid, 2 triangular
function sailTexIdx(m, si) {
  if (hasCust(m, si)) {
    const v = m.cs[si].v; if (v.length === 3) return 2;
    const ys = v.map((p) => p[1]), y0 = Math.min(...ys), y1 = Math.max(...ys), sp = (f) => { const xs = v.filter((p) => f(p[1], y0, y1)).map((p) => p[0]); return xs.length ? Math.max(...xs) - Math.min(...xs) : 0; };
    const top = sp((y) => y <= y0 + 0.2 * (y1 - y0) + 1e-6), bot = sp((y) => y >= y1 - 0.2 * (y1 - y0) - 1e-6);
    const r = bot > 0.01 ? top / bot : 1; return r < 0.3 ? 2 : r < 0.85 ? 1 : 0;
  }
  return m.rig === "lateen" || m.rig === "jib" || m.rig === "staysail" || m.rig === "jibsail" ? 2 : m.rig === "gaff" ? 1 : 0;
}
// a spar (yard / gaff / boom): the wood picture along it, rope bindings near both ends and an iron cap with a ring on BOTH ends
function drawYard(dr, m, y, YARD, tf) {
  const th = y[4] * yardThick(m, y[5] || 0), L = Math.hypot(y[2] - y[0], y[3] - y[1]);
  if (L < 4) return;
  const ux = (y[2] - y[0]) / L, uy = (y[3] - y[1]) / L, nx = -uy * th / 2, ny = ux * th / 2;
  const quad = [[y[0] + nx, y[1] + ny], [y[2] + nx, y[3] + ny], [y[2] - nx, y[3] - ny], [y[0] - nx, y[1] - ny]];
  if (!gSparFill(dr, quad, "yard", YARD, tf, y[0], y[1], ux, uy, 255)) { gLine(dr, y[0], y[1], y[2], y[3], th, rgb(YARD, 1), 255, tf); return; }
  if (L < 22 || th < 2) return;
  const far = Math.abs(y[2] - m.x) >= Math.abs(y[0] - m.x), ends = far ? [[y[2], y[3], -1], [y[0], y[1], 1]] : [[y[0], y[1], 1], [y[2], y[3], -1]];       // the outer end first: it gets the iron cap
  ends.forEach(([ex, ey, dir], i) => {
    const bl = Math.max(2.2, th * 0.9);
    for (const off of [3.4, 3.4 + bl * 1.1]) { const s = off * th * 0.6 + bl / 2 - 0.5; gBand(dr, "rope", ex + ux * dir * s, ey + uy * dir * s, -uy, ux, th * 1.18, bl, tf, 255); }
    { gBand(dr, "metal", ex + ux * dir * th * 0.55, ey + uy * dir * th * 0.55, -uy, ux, th * 1.3, th * 1.1, tf, 255); gRing(dr, ex, ey, Math.max(4.5, th * 1.8), tf, 1); }          // the iron cap carries a ring: a place to tie a rope
  });
}
// fittings on the mast pole: m.sty 1 = rope bindings, 2 = iron bands, 3 = both alternating
function mastFittings(dr, m, tf) {
  const n = Math.max(2, Math.round(m.h / 52)), pwid = m.pw || 7;
  for (let i = 0; i < n; i++) {
    const f = 0.1 + 0.8 * (n === 1 ? 0.5 : i / (n - 1)), w = pwid * (1 - 0.53 * f) * 1.14, key = m.sty === 1 ? "rope" : m.sty === 2 ? "metal" : (i % 2 ? "metal" : "rope");
    const h = Math.max(2.4, w * (key === "rope" ? 0.62 : 0.5));
    gBand(dr, key, m.x, m.y - m.h * f, 1, 0, w, h, tf, 255);
  }
}
function drawFittings(dr, m, tf0, YARD) {          // bands, crosstrees and the crow's nest: drawn BEFORE the sails, so they never show through the cloth
  let tf = tf0;
  if (m.phi) { const c = Math.cos(m.phi), sn = Math.sin(m.phi), bx = m.x, by = m.y; tf = (x, y) => { const X = x - bx, Y = y - by, r = [bx + X * c - Y * sn, by + X * sn + Y * c]; return tf0 ? tf0(r[0], r[1]) : r; }; }          // a leaning mast carries its bands, crosstrees and nest with it (about the foot, as the pole turns)
  if (!isRopeSail(m) && !isFixed(m) && m.sty) mastFittings(dr, m, tf);
  for (const x of xtPts(m)) {                                          // crosstrees (the "top" picture, or a bar with two braces) and the crow's nest (the nest picture, or a barrel with a rim)
    const pwh = (m.pw || 7) / 2;
    if (x.nest) { const A = CANNON_ART.nest; if (A && gSprite(dr, "nest", m.x, x.y, 0, 1, false, Math.max(2 * x.w, (m.pw || 7) * 5) / A.w, tf, 255, null)) continue; }
    else { const A = CANNON_ART.top; if (A && gSprite(dr, "top", m.x, x.y, 0, 1, false, (2 * x.w) / A.w, tf, 255, null)) continue; }
    if (!x.nest) {
      gLine(dr, x.x0, x.y, x.x1, x.y, 3.6, rgb(YARD, 1), 255, tf);
      for (const sg of [-1, 1]) gLine(dr, m.x + sg * pwh, x.y + Math.min(16, x.w * 0.9), m.x + sg * x.w * 0.9, x.y + 1, 1.8, rgb(YARD, 0.85), 255, tf);
      for (const sg of [-1, 1]) gCircle(dr, m.x + sg * x.w, x.y, 2.2, rgb(YARD, 1.3), 255, tf, 8);
    } else {
      const hh = Math.max(11, x.w * 0.9), bw = x.w * 0.78;
      gPoly(dr, [[m.x - bw, x.y], [m.x + bw, x.y], [m.x + x.w, x.y - hh], [m.x - x.w, x.y - hh]], rgb(YARD, 1.05), 255, tf);
      for (let q = -2; q <= 2; q++) gLine(dr, m.x + q * bw / 2.4, x.y, m.x + q * x.w / 2.4, x.y - hh, 0.8, rgb(YARD, 0.6), 255, tf);
      gLine(dr, m.x - x.w, x.y - hh, m.x + x.w, x.y - hh, 2.2, rgb(YARD, 1.35), 255, tf);
      gLine(dr, m.x - bw, x.y - hh * 0.5, m.x + bw * 1.1, x.y - hh * 0.5, 1.2, rgb(YARD, 0.55), 255, tf);
      gLine(dr, m.x - bw, x.y, m.x + bw, x.y, 2.4, rgb(YARD, 0.7), 255, tf);
    }
  }
}
// draw one mast; tf maps ship-local -> output coordinates (world or dock screen)
function drawMast(dr, m, facing, tf, t, wind, furled, tear, holes) {
  const sh = mastShape(m, facing, t, wind, furled), k = 1 - 0.35 * clamp(tear || 0, 0, 1);
  const mtb = mastTimber(m), POLE = mtb ? mtb.col.map((v) => v * 0.72) : SAIL_PAL.pole, YARD = mtb ? mtb.col.map((v) => v * 0.62) : SAIL_PAL.yard;
  if (isRopeSail(m)) { const tp = mastTip(m, facing); if (!gRope(dr, m.x, m.y, tp[0], tp[1], 3, null, 255, tf, 0.3)) gLine(dr, m.x, m.y, tp[0], tp[1], 1.8, "205;170;105", 255, tf); }       // a staysail has no wood: its luff is a rope
  else if (!gSparFill(dr, sh.pole, "mast", POLE, tf, m.x, m.y, 1, 0, 255)) gPoly(dr, sh.pole, rgb(POLE, 1), 255, tf);          // the mast picture has its grain along its own height: it goes up the mast unrotated
  if (!isRopeSail(m)) gRibbonLoop(dr, sh.pole, 1.4, rgb(POLE, 0.55), 255, tf);
  drawFittings(dr, m, tf, YARD);          // behind the sails
  const hpoly = sailHolePoly;
  const restSh = wind ? mastShape(Object.assign({}, m, { pulls: null, slackS: null }), facing, 0, null, false) : null;          // the same sail with no wind and no pull: what the cloth looks like at rest
  const restOf = (si) => (restSh ? restSh.sails[si] : sh.sails[si]);
  const clothMesh = (si, outline, pieces) => { const rs = restOf(si); return !!rs && rs.length === outline.length && gClothMesh(dr, outline, rs, pieces, sailTexIdx(m, si), k, tf, 255, m.x, m.y, stint(si), leans(m) || isRopeSail(m) || m.rig === "sprittop" ? 0 : (m.phi || 0)); };          // only cloth that is really turned with a leaning mast has its picture turned (a bowsprit sail hangs straight from its yard)
  let flatCloth = false;
  const stint = (si) => (m.sct && m.sct[si] ? m.sct[si] : null), sflat = (si) => { const c = stint(si); return c ? SAIL_PAL.sail.map((v, i) => v * c[i] / 255) : SAIL_PAL.sail; };          // the sail's own colour (shipyard RGB sliders), natural cloth if none
  const cloth = (poly, si, outline, pieces) => { if (!clothMesh(si, outline, pieces) && !gClothBands(dr, outline, pieces, sailTexIdx(m, si), k, tf, 255, m.y, stint(si))) { flatCloth = true; gPoly(dr, poly, rgb(sflat(si), k), 255, tf); } };          // the cloth picture bent with the sail, or flat cloth if the picture is not there
  sh.sails.forEach((s, si) => {
    const hs = (holes || []).filter((hl) => (hl[4] === undefined ? 0 : hl[4]) === si).map((hl) => hpoly(s, hl));
    let wp = [s];
    if (hs.length) {                  // the cloth really has holes: cut them out so you see what is behind
      let pcs = convexPartsNC(s.map((q) => [q[0], q[1]])).map((c) => c.pts);
      for (const h of hs) { const nx = []; for (const q of pcs) { if (satGap(q, h) >= -0.2) nx.push(q); else for (const r of convexDiff(q, h)) if (Math.abs(polyArea(r)) > 0.3) nx.push(r); } pcs = nx; }
      wp = pcs;
      if (!clothMesh(si, s, pcs) && !gClothBands(dr, s, pcs, sailTexIdx(m, si), k, tf, 255, m.y, stint(si))) { flatCloth = true; for (const q of pcs) gPoly(dr, q, rgb(sflat(si), k), 255, tf); }
      for (const h of hs) for (let i = 0; i < h.length; i++) { const q = h[(i + 1) % h.length]; gLine(dr, h[i][0], h[i][1], q[0], q[1], 0.9, rgb(SAIL_PAL.fold, 0.85), 255, tf); }
    } else { const cvx = (() => { let sg = 0; for (let i = 0; i < s.length; i++) { const a = s[i], b = s[(i + 1) % s.length], c = s[(i + 2) % s.length], z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]); if (Math.abs(z) < 1e-6) continue; if (!sg) sg = Math.sign(z); else if (Math.sign(z) !== sg) return false; } return true; })(); wp = cvx ? [s] : convexPartsNC(s.map((q) => [q[0], q[1]])).map((c) => { let cx = 0, cy = 0; for (const q of c.pts) { cx += q[0]; cy += q[1]; } cx /= c.pts.length; cy /= c.pts.length; return c.pts.map((q) => { const dx = q[0] - cx, dy = q[1] - cy, l = Math.hypot(dx, dy) || 1; return [q[0] + dx / l * 0.5, q[1] + dy / l * 0.5]; }); }); cloth(s, si, s, wp.length ? wp : [s]); }          // the cloth is filled in convex pieces: a curved (dented) outline cut as one piece left bare patches
    const wh = m.swh && m.swh[si] ? m.swh[si] : 0; if (wh > 0) for (const q of wp) gPoly(dr, q, rgb([255, 255, 255], k), Math.round(255 * 0.85 * wh), tf);          // bleached cloth: white laid over the picture
    gRibbonLoop(dr, s, 0.5 + 0.8 * sailThick(m, si), rgb(SAIL_PAL.fold, 0.8), 255, tf);            // the whole edge is one shape
  });
  const foldCol = SAIL_PAL.fold.map((v, i) => v * 0.588 + SAIL_PAL.sail[i] * k * 0.412);            // the fold shade is drawn OPAQUE (the colour a 60% line would give on the cloth): where a translucent line overlapped itself or another fold it came out darker in patches
  if (flatCloth) for (const ln of sh.folds) gRibbon(dr, ln, 1.2, rgb(foldCol, 1), 255, tf);          // painted fold lines only where the cloth picture is missing
  for (const b of sh.bundles) {          // a furled sail: the folded cloth picture hangs under its yard (a plain thick line if the picture is not there)
    const L = Math.hypot(b[2] - b[0], b[3] - b[1]), A = CANNON_ART.furl, fl = b[2] < b[0] ? [b[2], b[3], b[0], b[1]] : [b[0], b[1], b[2], b[3]];
    if (A && L > 6 && gSprite(dr, "furl", (fl[0] + fl[2]) / 2, (fl[1] + fl[3]) / 2 - 1, fl[2] - fl[0], fl[3] - fl[1], false, L / A.w, tf, 255, null)) continue;
    gLine(dr, b[0], b[1], b[2], b[3], b[4], rgb(SAIL_PAL.sail, 0.85), 255, tf);
  }
  for (const y of sh.yards) drawYard(dr, m, y, YARD, tf);
  for (const r of sh.rings || []) gRing(dr, r[0], r[1] - 1, 7, tf, 1);          // rings on the sail corners the player chose
  if (m.rig === "sprittop") {       // the little platform (top) with its rail, just under the sail
    const py = m.y - m.h * 0.2, w = m.h * 0.2, X0 = m.x - w, X1 = m.x + w;
    gPoly(dr, [[X0, py], [X1, py], [X1 - 2, py + 5], [X0 + 2, py + 5]], rgb(YARD, 1), 255, tf);
    gLine(dr, X0, py - 7, X1, py - 7, 1, rgb(YARD, 1), 255, tf);
    for (let q = 0; q <= 6; q++) { const x = X0 + (2 * w * q) / 6; gLine(dr, x, py - 7, x, py, 0.8, rgb(YARD, 1), 255, tf); }
  }
  if (holes) sh.sails.forEach((s, si) => {      // torn strips of cloth hang from the edge of each hole (nothing flies out of a sail)
    for (const hl of holes) {
      if ((hl[4] === undefined ? 0 : hl[4]) !== si) continue;
      const bb = bbOf(s), cx0 = bb[0] + hl[0] * (bb[2] - bb[0]), cy0 = bb[1] + hl[1] * (bb[3] - bb[1]), r = hl[2] || 4, sd = hl[3] || 0.5;
      for (let i = 0; i < 6; i++) {
        const ang = (i / 6) * 6.2832 + sd * 6, jit = 0.6 + 0.8 * Math.abs(Math.sin(sd * 57 + i * 3.1)), L = r * (0.5 + 0.9 * jit), w = Math.max(0.7, r * 0.22);
        const cx = Math.cos(ang), sy = Math.sin(ang), droop = 0.4 * L;
        gPoly(dr, [[cx0 + cx * r * 0.95 - sy * w, cy0 + sy * r * 0.95 + cx * w], [cx0 + cx * (r + L), cy0 + sy * (r + L) + droop], [cx0 + cx * r * 0.95 + sy * w, cy0 + sy * r * 0.95 - cx * w]], rgb(SAIL_PAL.sail, 0.8 + 0.12 * jit), 255, tf);
      }
    }
  });
  if (sh.flag) gPoly(dr, sh.flag, rgb(SAIL_PAL.flag, 1), 255, tf);
}
// a ratline ladder: two side lines w apart and the rungs between them, from p to q (already in output coordinates; w in the same units)
function drawLadder(dr, p, q, w, alpha, th) {
  const L = Math.hypot(q[0] - p[0], q[1] - p[1]); if (L < 4) return;
  if (!inView(Math.min(p[0], q[0]) - w, Math.min(p[1], q[1]) - w, Math.max(p[0], q[0]) + w, Math.max(p[1], q[1]) + w)) return;          // off the screen
  const dx = (q[0] - p[0]) / L, dy = (q[1] - p[1]) / L, nx = -dy * w / 2, ny = dx * w / 2, t1 = th || 1;
  const step = Math.max(8 * t1, L / 45);
  if (VIEW.on && step * VIEW.z < 2) {            // the rungs are closer than two screen pixels: they would only blur into one tone, so that tone is drawn as one strip
    gPoly(dr, [[p[0] + nx, p[1] + ny], [q[0] + nx, q[1] + ny], [q[0] - nx, q[1] - ny], [p[0] - nx, p[1] - ny]], "190;160;112", Math.round(alpha * 0.55), null);
  }
  for (const sg of [-1, 1]) gLine(dr, p[0] + nx * sg, p[1] + ny * sg, q[0] + nx * sg, q[1] + ny * sg, 1.5 * t1, "176;146;100", alpha, null);
  if (VIEW.on && step * VIEW.z < 2) return;
  for (let s = step * 0.6; s < L - 2; s += step) { const x = p[0] + dx * s, y = p[1] + dy * s; gLine(dr, x + nx, y + ny, x - nx, y - ny, 1.1 * t1, "198;168;120", alpha, null); }
}
// wind force of one body's sails. dir = +1/-1 the way the helm wants to go, 0 = just drifting. Returns [[fx, fy, wx, wy]...] (world)
function sailForces(b, dir, wind, furled) {
  const out = [];
  if (!b.masts || furled) return out;
  const cosH = Math.cos(b.ang), spill = cosH > 0 ? cosH * cosH : 0;      // a heeled ship spills wind: drive falls with cos^2(heel)
  const list = [];
  let total = 0;
  for (const m of b.masts) {
    if (!m.alive) continue;
    const r = RIGS[m.rig], eff = dir === 0 ? r.down * 0.3 : (dir * wind.dir > 0 ? r.down : r.up);
    const Ae = (sailPowerArea(m) / 1000) * (1 - 0.7 * clamp(m.tear, 0, 1)) * eff * (m.sailF === undefined ? 1 : m.sailF) * Math.max(0, Math.cos(m.phi || 0));   // each untied lower corner costs a quarter of that sail's power
    list.push([m, Ae]); total += Ae;
  }
  if (total <= 0.0001) return out;
  let hullA = 0; for (const bl of b.blocks) if (bl.alive) hullA += bl.area;
  const net = Math.max(total * 0.25, total - HULL_SUB * hullA / 1000);       // a big hull eats part of the sail's drive (weight is in the mass)
  const F = SAIL_K * Math.pow(net, SAIL_EXP) * wind.speed * (dir === 0 ? wind.dir : dir) * spill;   // all sails together: diminishing returns
  for (const [m, Ae] of list) {
    const cm = mastCom(m, b.facing), p = worldOf(b, cm[0], cm[1]);
    out.push([F * (Ae / total), 0, p[0], b.y + (p[1] - b.y) * HEEL_ARM]);
  }
  return out;
}

// ================= ROPES: stays hold masts up, tied corners give sails their power =================
// design.ropes = [{ a: [x,y], b: [x,y] }]. Every end is classified by where it lands:
//   hull (on a block) / pole (on a mast) / sail (on a mast's sail) / free.
//   hull + pole = a STAY (mast rigging): a mast needs stays on both sides (tied high up), or it collapses.
//   Every sail has two lower corners. A corner counts as tied when a rope ends on it and the rope's other end is
//   fastened to something (hull, mast or another sail). Each untied corner costs a quarter of that sail's power:
//   both tied = 100%, one tied = 75%, none = 50%.
let _ri = { key: "", val: null };
const CORNER_TOL = 10, TN_MAX = 80;
// ---- crosstrees and the crow's nest: k.xt = [{ f: height on the mast (0..1), wf: half width / mast height, nest: 1 for a crow's nest }]
const XT_MAX = 3, XT_WF = 0.1;
const xtList = (k) => (k && !isFixed(k) && !isRopeSail(k) && Array.isArray(k.xt) ? k.xt : []);
function xtPts(k) { return xtList(k).map((q) => { const w = Math.max(6, (q.wf || XT_WF) * k.h), y = k.y - clamp(q.f, 0.2, 1) * k.h; return { y, x0: k.x - w, x1: k.x + w, w, f: q.f, nest: !!q.nest }; }); }
function ropeInfo(d, facing) {
  const f = facing || 1, masts = d.masts || [], ropes = d.ropes || [];
  const key = f + "|" + JSON.stringify([d.blocks.map((b) => b.pts), masts, ropes]);
  if (_ri.key === key) return _ri.val;
  const hulls = expandBlocks(d.blocks).map((bl) => normalizePoly(bl.pts));
  const shapes = masts.map((k) => mastShape(Object.assign({}, k, { pulls: null, slackS: null }), f, 0, null, false));
  const cls = (p) => {
    const ringNear = () => { for (let mi = 0; mi < masts.length; mi++) { if (masts[mi].sailGone) continue; const sh = shapes[mi]; for (const c of sh.corners) for (const q of c) if (Math.hypot(q[0] - p[0], q[1] - p[1]) <= CORNER_TOL) return mi; for (const k2 in (sh.vertsAt || {})) for (const q of sh.vertsAt[k2]) if (Math.hypot(q[0] - p[0], q[1] - p[1]) <= CORNER_TOL) return mi; } return -1; };
    for (let i = 0; i < hulls.length; i++) if (pointInPoly(hulls[i], p[0], p[1], 6)) { const rm = ringNear(); if (rm >= 0) return { t: "sail", mi: rm }; return { t: "hull", blk: i }; }          // a sail corner lying over the hull is still a SAIL corner (sails are roped to the hull!)
    for (let i = 0; i < masts.length; i++) if (isRopeSail(masts[i])) for (const cp of shapes[i].corners[0] || []) if (Math.hypot(cp[0] - p[0], cp[1] - p[1]) <= CORNER_TOL) return { t: "sail", mi: i };       // a staysail's head / tack wins over whatever it hangs in front of
    for (let i = 0; i < masts.length; i++) for (const x of xtPts(masts[i])) { if (distSeg(p[0], p[1], [x.x0, x.y], [x.x1, x.y]).d <= (x.nest ? 7 : 5)) return { t: "pole", mi: i, frac: clamp((masts[i].y - x.y) / masts[i].h, 0.05, 1) }; }          // a crosstree / the rim of a crow's nest is part of the mast
    for (let i = 0; i < masts.length; i++) {
      const k = masts[i];
      if (isRopeSail(k)) continue;         // no wood to tie a rope to
      if (isFixed(k)) {                         // a slanted bowsprit: near its axis
        const r = distSeg(p[0], p[1], [k.x, k.y], mastTip(k, f));
        if (r.d <= (k.pw || 7) / 2 + 7 && Math.hypot(p[0] - k.x, p[1] - k.y) > 2) return { t: "pole", mi: i, frac: Math.hypot(r.x - k.x, r.y - k.y) / k.h };
        continue;
      }
      if (Math.abs(p[0] - k.x) <= (k.pw || 7) / 2 + 7 && p[1] <= k.y - 10 && p[1] >= k.y - k.h - 8) return { t: "pole", mi: i, frac: (k.y - p[1]) / k.h };
    }
    { let bi = -1, bd = CORNER_TOL + 1e-9;                  // a rope end sitting on a sail's corner belongs to THAT sail, even if it lies inside another sail's canvas
      shapes.forEach((sh, i) => { if (!masts[i].sailGone) for (const c of sh.corners) for (const cp of c) { const dd = Math.hypot(cp[0] - p[0], cp[1] - p[1]); if (dd < bd) { bd = dd; bi = i; } } });
      if (bi >= 0) return { t: "sail", mi: bi }; }
    for (let i = 0; i < masts.length; i++) for (const sp of shapes[i].sails) {
      let near = pointInPolyAny(sp, p[0], p[1]);
      for (let j = 0; j < sp.length && !near; j++) if (Math.hypot(sp[j][0] - p[0], sp[j][1] - p[1]) <= 16) near = true;
      if (near) return { t: "sail", mi: i };
    }
    for (const sh of shapes) for (const y of sh.yards) if (distSeg(p[0], p[1], [y[0], y[1]], [y[2], y[3]]).d <= (y[4] || 2.6) / 2 + 5) return { t: "sail", mi: shapes.indexOf(sh) };          // a rope can be tied anywhere along a spar (gaff, boom, yard)
    return { t: "free" };
  };
  const out = { ropes: [], masts: masts.map((k, i) => ({ left: 0, right: 0, rigged: false, pulls: [], sails: shapes[i].corners.map((c, si) => ({ c: c.map((q) => [q[0], q[1]]), att: c.map(() => false), area: Math.abs(polyArea(shapes[i].sails[si] || [[0, 0]])) })), sailF: 1, slackS: [] })) };
  const apCache = [];
  for (const r of ropes) {
    const ca = cls(r.a), cb = cls(r.b), o = { a: r.a, b: r.b, kind: "loose", ca, cb, corners: [], tie: false };
    o.t = r.t; o.w = r.w;
    if (r.t === "rat") { o.da = [0, 0]; o.db = [0, 0]; o.hb = [ca, cb].filter((e) => e.t === "hull").map((e) => e.blk); o.mm = [ca, cb].filter((e) => e.t === "pole" || e.t === "sail").map((e) => e.mi); out.ropes.push(o); continue; }          // a ratline ladder carries nothing: no stay, no pull on a sail
    const h = ca.t === "hull" ? ca : cb.t === "hull" ? cb : null, other = h === ca ? cb : ca, hp = h === ca ? r.a : r.b, op = h === ca ? r.b : r.a;
    if (h && other.t === "pole") { o.kind = "stay"; o.mi = other.mi; o.frac = other.frac; o.blk = h.blk; o.hx = hp[0]; }
    else if (h && other.t === "sail") { o.kind = "sheet"; o.mi = other.mi; o.blk = h.blk; o.hx = hp[0]; }
    // corners this rope ties down (its other end must be fastened to something). tn = the tension arrow: > 0 pulls the tied corner toward the other end, < 0 pushes it away
    const tn = clamp(+r.tn || 0, -TN_MAX, TN_MAX); o.da = [0, 0]; o.db = [0, 0];
    [[ca, cb, r.a, r.b, "da"], [cb, ca, r.b, r.a, "db"]].forEach(([mine, theirs, pt, tp, dk]) => {
      const free = theirs.t === "free";                     // a rope whose other end hangs in the air still tenses the sail, it just does not count as tied down
      let tied = false;
      out.masts.forEach((m, mi) => m.sails.forEach((sa, si) => sa.c.forEach((cp, ci) => {
        if (Math.hypot(cp[0] - pt[0], cp[1] - pt[1]) <= CORNER_TOL) {
          const cu = hasCust(masts[mi], si);
          if (!free) { o.corners.push([mi, si, ci]); sa.att[ci] = true; }
          tied = true; m.pulls.push([cp[0], cp[1], tp[0], tp[1], tn, cu ? 1 : 0]);
        }
      })));
      shapes.forEach((sh, mi) => Object.keys(sh.vertsAt || {}).forEach((sk) => { const si = +sk; sh.vertsAt[sk].forEach((vp) => {          // a custom sail can also be pulled from any other vertex (not a required corner)
        if (Math.hypot(vp[0] - pt[0], vp[1] - pt[1]) > CORNER_TOL) return;
        const cl = out.masts[mi].sails[si]; if (cl && cl.c.some((c) => Math.hypot(c[0] - vp[0], c[1] - vp[1]) < 0.5)) return;
        tied = true; out.masts[mi].pulls.push([vp[0], vp[1], tp[0], tp[1], tn, 1]);
      }); }));
      if (!tied) masts.forEach((k, mi) => {                  // any other ring (yard / spar end, outline extreme): pulls the cloth next to it
        if (tied) return;
        const aps = apCache[mi] || (apCache[mi] = attachPoints(k));
        if (aps.some((q) => Math.hypot(q[0] - pt[0], q[1] - pt[1]) <= CORNER_TOL) || shapes[mi].yards.some((y) => distSeg(pt[0], pt[1], [y[0], y[1]], [y[2], y[3]]).d <= (y[4] || 2.6) / 2 + 5)) { tied = true; out.masts[mi].pulls.push([pt[0], pt[1], tp[0], tp[1], tn, 0]); }
      });
      if (tied) { o.tie = true; o[dk === "da" ? "tieA" : "tieB"] = true; }
      if (tied && tn) { const L = Math.hypot(tp[0] - pt[0], tp[1] - pt[1]) || 1; o[dk] = [(tp[0] - pt[0]) / L * tn, (tp[1] - pt[1]) / L * tn]; }
    });
    o.hb = [ca, cb].filter((e) => e.t === "hull").map((e) => e.blk);
    o.mm = [ca, cb].filter((e) => e.t === "pole" || e.t === "sail").map((e) => e.mi);
    out.ropes.push(o);
  }
  masts.forEach((k, i) => {
    const m = out.masts[i];
    for (const o of out.ropes) if (o.kind === "stay" && o.mi === i && o.frac >= 0.35) { if (o.hx < k.x - 4) m.left++; else if (o.hx > k.x + 4) m.right++; }
    m.rigged = isFixed(k) || (m.left > 0 && m.right > 0) || (k.h <= 70 && m.left + m.right > 0);
    sailPower(m, k.rig);
  });
  _ri = { key, val: out };
  return out;
}
function sailPower(m, rig) {                 // area-weighted drive factor and per-sail slackness from the tied corners
  let a = 0, p = 0; m.slackS = [];
  if (m.sailGone) { m.sailF = 0; return; }
  for (const s of m.sails) {
    const n = s.att.length, lost = s.att.filter((v) => !v).length; let f = 1 - 2 * CORNER_LOSS * lost / n;      // each untied corner costs its share of half the sail's power
    if ((rig === "staysail" || rig === "jibsail") && lost === n) f = 0.15;       // nothing holds it up: it hangs and flaps
    a += s.area; p += s.area * f; m.slackS.push(lost / n); s.f = f;
  }
  m.sailF = a > 0 ? p / a : 1;
}
// the same corner rules on a live ship: ropes can be shot through, anchors can be shot away
function rigRecompute(b) {
  for (const k of b.masts) if (k.sails) for (const s of k.sails) s.att = s.c.map(() => false);
  for (const r of b.ropes) {
    if (!r.alive) continue;
    if (r.hb.some((i) => !b.blocks[i].alive)) { r.alive = false; continue; }
    if (r.mm.some((i) => !b.masts[i] || !b.masts[i].alive)) continue;
    for (const [mi, si, ci] of r.corners) b.masts[mi].sails[si].att[ci] = true;
  }
  for (const k of b.masts) if (k.sails) sailPower(k, k.rig);
  b.rigDirty = false;
}

// ================= MAST PHYSICS =================
// The mast stands on a rusty hinge at the deck: it can tip, but the bearing grinds (static friction that must be overcome,
// slightly less once it moves, so it sticks and jerks). Gravity, the wind on the sails, and the ship's own rolling and
// heaving all push on it. Ropes are tension-only springs from the hull (or other masts) to points on the mast; they stretch,
// carry the load, and SNAP when it gets too much. A mast that tips past ~66 degrees comes down.
const ropeGauge = (b, r) => { let g = 1; for (const i of r.mm) if (b.masts[i]) g = Math.max(g, b.masts[i].rg || 1); return r.t === "shroud" ? g * 1.25 : g; };          // a shroud is laid up thicker: it carries a quarter more
function mastLoad(k, wind, furled) {     // sideways wind load on one mast's sails (px-kg units), whichever way the ship steers
  if (!wind) return 0;
  return LOAD_K * (sailArea(k) / 1000) * (k.sailF === undefined ? 1 : k.sailF) * (1 - 0.7 * clamp(k.tear || 0, 0, 1)) * wind.speed * wind.dir * (furled ? 0.1 : 1);
}
function ropeEndLocal(b, e) {             // ship-local position of one rope end
  if (e.h) return [e.x, e.y];
  const k = b.masts[e.mi], c = Math.cos(k.phi || 0), s = Math.sin(k.phi || 0);
  return [k.x + e.ox * c - e.oy * s, k.y + e.ox * s + e.oy * c];
}
function rigStep(b, dt, wind, furled, breakFn, snapFn) {
  if (b.rigDirty) rigRecompute(b);
  const ms = b.masts;
  if (!ms.length) return;
  // the ship's own acceleration (from the last frame's velocity change, smoothed) shakes the masts
  const lg = b._lag || (b._lag = { vx: b.vx, vy: b.vy, w: b.w, ax: 0, ay: 0, al: 0 });
  if (dt > 1e-6) {
    const ra = (b.vx - lg.vx) / dt, rb = (b.vy - lg.vy) / dt, rc = (b.w - lg.w) / dt;
    lg.ax += (clamp(ra, -3000, 3000) - lg.ax) * 0.5; lg.ay += (clamp(rb, -3000, 3000) - lg.ay) * 0.5; lg.al += (clamp(rc, -60, 60) - lg.al) * 0.5;
    lg.vx = b.vx; lg.vy = b.vy; lg.w = b.w;
  }
  // many/thick ropes make the system stiff: use enough sub-steps that the stiffest mast stays stable
  let wmax = 0;
  for (let i = 0; i < ms.length; i++) {
    const k = ms[i]; if (!k.alive || isFixed(k)) continue;
    const m = Math.max(0.005, mastMass(k)), Lc = k.h * 0.55, I = m * (Lc * Lc + k.h * k.h / 12);
    let kr = 0, cr = 0;
    for (const r of b.ropes) {
      if (!r.alive || !r.ea || !r.eb || r.t === "rat") continue;
      for (const e of [r.ea, r.eb]) if (!e.h && e.mi === i) { const g2 = Math.pow(ropeGauge(b, r), 2), rr = e.ox * e.ox + e.oy * e.oy; kr += (ROPE_EA * g2 / r.L0) * rr; cr += ROPE_C * g2 * rr; }
    }
    wmax = Math.max(wmax, Math.sqrt(kr / I) + cr / I);
  }
  const n = Math.max(1, Math.min(160, Math.ceil(Math.max(dt * 240, dt * wmax * 0.7)))), h = dt / n;
  const cosA = Math.cos(b.ang), sinA = Math.sin(b.ang);
  const P = (x, y) => { const dx = x - b.cx, dy = y - b.cy; return [b.x + dx * cosA - dy * sinA, b.y + dx * sinA + dy * cosA]; };
  const hullV = (wx, wy) => [b.vx - b.w * (wy - b.y), b.vy + b.w * (wx - b.x)];
  for (const k of ms) { k.rigLoad = 0; k.wload = isFixed(k) ? 0 : mastLoad(k, wind, furled && b.player); }
  ms.forEach((sk, j) => {                // a staysail pushes on the masts its ropes are tied to
    if (!isRopeSail(sk) || !sk.alive) return;
    const Lj = mastLoad(sk, wind, furled && b.player), cnt = new Map(); let tot = 0;
    for (const r of b.ropes) {
      if (!r.alive || !r.ea || !r.eb || r.t === "rat") continue;
      for (const [x, y] of [[r.ea, r.eb], [r.eb, r.ea]]) if (x.mi === j && x.t === "sail" && !y.h && y.t === "pole" && ms[y.mi] && ms[y.mi].alive && !isFixed(ms[y.mi])) { cnt.set(y.mi, (cnt.get(y.mi) || 0) + 1); tot++; }
    }
    for (const [mi, c] of cnt) ms[mi].wload += Lj * c / tot;
  });
  for (let step = 0; step < n; step++) {
    const Q = ms.map(() => 0);
    for (const r of b.ropes) {
      if (!r.alive || !r.ea || !r.eb || r.t === "rat") continue;
      const ia = r.ea.h ? -1 : r.ea.mi, ib = r.eb.h ? -1 : r.eb.mi;
      if ((ia >= 0 && !ms[ia].alive) || (ib >= 0 && !ms[ib].alive)) continue;
      if (ia >= 0 && ia === ib) continue;                         // both ends on the same mast: internal, no net effect
      const la = ropeEndLocal(b, r.ea), lb = ropeEndLocal(b, r.eb), pa = P(la[0], la[1]), pb = P(lb[0], lb[1]);
      const dx = pb[0] - pa[0], dy = pb[1] - pa[1], L = Math.hypot(dx, dy) || 1e-6, ext = L - r.L0;
      if (ext <= 0) { r.T = 0; continue; }
      const velOf = (i, p) => {
        if (i < 0) return hullV(p[0], p[1]);
        const k = ms[i], H = P(k.x, k.y), hv = hullV(H[0], H[1]), om = b.w + (k.om || 0);
        return [hv[0] - om * (p[1] - H[1]), hv[1] + om * (p[0] - H[0])];
      };
      const va = velOf(ia, pa), vb = velOf(ib, pb), ux = dx / L, uy = dy / L, ldot = (vb[0] - va[0]) * ux + (vb[1] - va[1]) * uy;
      const g2 = Math.pow(ropeGauge(b, r), 2);
      const T = Math.max(0, (ROPE_EA * g2 / r.L0) * ext + ROPE_C * g2 * ldot);
      if (T > ROPE_T * g2) {                                         // too much load: it snaps
        r.alive = false; b.rigDirty = true; if (snapFn) snapFn(b, r, [(pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2]);
        continue;
      }
      r.T = T;
      const fr = T / (ROPE_T * g2);
      for (const [i, p, sgn] of [[ia, pa, 1], [ib, pb, -1]]) if (i >= 0) {
        const k = ms[i], H = P(k.x, k.y), rx = p[0] - H[0], ry = p[1] - H[1];
        Q[i] += sgn * T * (ux * -ry + uy * rx);                       // force on that end . d(position)/d(angle)
        if (fr > k.rigLoad) k.rigLoad = fr;
      }
    }
    for (let i = 0; i < ms.length; i++) {
      const k = ms[i];
      if (!k.alive || isFixed(k)) continue;
      const m = Math.max(0.005, mastMass(k)), Lc = k.h * 0.55, I = m * (Lc * Lc + k.h * k.h / 12);
      const th = b.ang + (k.phi || 0), st = Math.sin(th), ct = Math.cos(th);
      const H = P(k.x, k.y), rx = H[0] - b.x, ry = H[1] - b.y;
      const ahx = lg.ax - lg.al * ry - b.w * b.w * rx, ahy = lg.ay + lg.al * rx - b.w * b.w * ry;        // acceleration of the hinge point
      const q = Q[i] + m * PXG * Lc * st                                // gravity
        + (ct > 0 ? k.wload * Lc * ct : 0)                              // wind on the sails (centre of effort ~ 55% up)
        - m * (ahx * Lc * ct + ahy * Lc * st)                           // the deck moving under it
        - I * lg.al;                                                    // ...and rolling (we integrate the angle relative to the hull)
      // the rusty bearing: sticks until the push beats the static friction, then slips with a little less
      const pwk = (k.pw || 7) / 7, tauS = RUST_S * (k.rust || 1) * pwk * pwk * m * PXG * Lc, tauK = 0.7 * tauS;   // a thicker pole = a sturdier step
      let om = k.om || 0;
      if (Math.abs(om) < 1e-4 && Math.abs(q) <= tauS) om = 0;
      else {
        const dir = Math.abs(om) > 1e-4 ? Math.sign(om) : Math.sign(q);
        const nom = om + ((q - dir * tauK) / I) * h - 1.2 * om * h;
        om = (Math.abs(om) > 1e-4 && om * nom < 0 && Math.abs(q) <= tauS) ? 0 : nom;
      }
      om = clamp(om, -8, 8);
      k.om = om; k.phi = (k.phi || 0) + om * h;
    }
  }
  for (const k of ms) if (k.alive && Math.abs(k.phi || 0) > PHI_BREAK) breakFn(b, k);
}
function ropeLocalPts(b, r) {            // ship-local ends of a live rope (mast-tied ends follow the leaning mast)
  return [r.ea ? ropeEndLocal(b, r.ea) : r.a, r.eb ? ropeEndLocal(b, r.eb) : r.b];
}
function ropeLen(r) { return Math.hypot(r.b[0] - r.a[0], r.b[1] - r.a[1]); }
function attachPoints(k) {              // places where a rope can be tied: the two LOWER corners of each sail (the top hangs from its yard / mast by itself)
  const sh = mastShape(Object.assign({}, k, { pulls: null, slack: false }), 1, 0, null, false), out = [];
  for (const c of sh.corners) for (const q of c) out.push(q);
  for (const q of sh.rings || []) out.push(q);          // the corners fitted with a ring are rope points too
  const seen = new Set();
  return out.map((p) => [Math.round(p[0]), Math.round(p[1])]).filter((p) => { const key = p[0] + "," + p[1]; if (seen.has(key)) return false; seen.add(key); return true; });
}
function mastEnds(d, mi) {              // rope ends tied to this mast (pole or sail): [[ropeIndex, "a"|"b"]]
  const ends = [];
  if (!(d.masts || [])[mi]) return ends;
  const info = ropeInfo(d, 1);
  (d.ropes || []).forEach((r, i) => {
    const o = info.ropes[i];
    if ((o.ca.t === "pole" || o.ca.t === "sail") && o.ca.mi === mi) ends.push([i, "a"]);
    if ((o.cb.t === "pole" || o.cb.t === "sail") && o.cb.mi === mi) ends.push([i, "b"]);
  });
  return ends;
}
function clearMastRopes(d, mi) {
  const info = ropeInfo(d, 1);
  d.ropes = (d.ropes || []).filter((r, i) => { const o = info.ropes[i]; return !(((o.ca.t === "pole" || o.ca.t === "sail") && o.ca.mi === mi) || ((o.cb.t === "pole" || o.cb.t === "sail") && o.cb.mi === mi)); });
}
// ---- changing a mast / sail without wrecking the lines around it
// Only the rope ends that were tied to THIS sail's canvas move (each one to the matching corner of the new sail); stays on the pole, hull ropes and every
// other mast's ropes are left exactly where they were. If the sail had been fully roped, any new corner that ends up without a line gets one.
function retargetSails(d, mi, mutate) {
  const plain = (q) => Object.assign({}, q, { pulls: null, slackS: null }), k0 = d.masts[mi];
  d.ropes = d.ropes || [];
  const info = ropeInfo(d, 1), old = mastShape(plain(k0), 1, 0, null, false), owned = [];
  d.ropes.forEach((r, ri) => { for (const e of ["a", "b"]) { const cl = info.ropes[ri][e === "a" ? "ca" : "cb"]; if (cl.t === "sail" && cl.mi === mi) owned.push({ ri, e, p: r[e].slice() }); } });
  mutate(d.masts[mi]);
  const nw = mastShape(plain(d.masts[mi]), 1, 0, null, false), all = [];
  nw.corners.forEach((c, si) => c.forEach((q, ci) => all.push({ q, si, ci })));
  const drop = new Set();
  for (const o of owned) {
    if (!all.length) { drop.add(o.ri); continue; }
    let from = null;                                                   // which old corner was this end sitting on?
    old.corners.forEach((c, si) => c.forEach((q, ci) => { if (Math.hypot(q[0] - o.p[0], q[1] - o.p[1]) <= CORNER_TOL + 2) from = { si, ci }; }));
    let best = null, bd = 1e9;
    for (const c of all) {                                             // same sail + same corner number if it still exists, else the nearest corner
      const dd = Math.hypot(c.q[0] - o.p[0], c.q[1] - o.p[1]) - (from && from.si === c.si && from.ci === c.ci ? 1e6 : 0);
      if (dd < bd) { bd = dd; best = c; }
    }
    d.ropes[o.ri][o.e] = [Math.round(best.q[0]), Math.round(best.q[1])];
  }
  d.ropes = d.ropes.filter((r, ri) => !drop.has(ri) && Math.hypot(r.a[0] - r.b[0], r.a[1] - r.b[1]) > 8);
  const seen = new Set();                                              // two lines that now run between the same two points are one line
  d.ropes = d.ropes.filter((r) => { const a = r.a.join(","), b = r.b.join(","), key = a < b ? a + "|" + b : b + "|" + a; if (seen.has(key)) return false; seen.add(key); return true; });
}
// removing a mast / sail takes away the lines that were tied to it (they would only dangle)
function dropMast(d, mi) {
  const info = ropeInfo(d, 1);
  d.ropes = (d.ropes || []).filter((r, i) => { const o = info.ropes[i]; return !(((o.ca.t === "pole" || o.ca.t === "sail") && o.ca.mi === mi) || ((o.cb.t === "pole" || o.cb.t === "sail") && o.cb.mi === mi)); });
  d.masts.splice(mi, 1);
}
function autoRigJib(d, mi) {
  const k = d.masts[mi], sh = mastShape(Object.assign({}, k, { pulls: null, slackS: null }), 1, 0, null, false), [tk, cl] = sh.corners[0], hd = mastTip(k, 1);
  const addR = (a, b) => { if (a && b && d.ropes.length < MAX_ROPES && Math.hypot(a[0] - b[0], a[1] - b[1]) > 12) d.ropes.push({ a, b }); };
  const hp = [Math.round(hd[0]), Math.round(hd[1])];
  let bm = -1, bx = -1e9;                                  // the mast closest to the bowsprit = the foremost ordinary mast
  d.masts.forEach((m2, j) => { if (j !== mi && !isFixed(m2) && m2.x > bx) { bx = m2.x; bm = j; } });
  if (bm >= 0) {
    const m2 = d.masts[bm], lo = m2.y - m2.h * 0.92, hi = m2.y - 14;
    let ty = Math.round(clamp(hd[1] - 16, lo, hi));
    if (Math.hypot(ty - hp[1], m2.x - hp[0]) < 14) ty = Math.round(clamp(hd[1] + 16, lo, hi));
    const Fl = LOAD_K * ((sailArea(m2) + sailArea(k)) / 1000) * 1.2;      // that mast now carries this sail's wind load too
    m2.rg = Math.max(m2.rg || 1, clamp(Math.ceil(Math.sqrt(1.2 * Fl / (0.5 * ROPE_T)) * 4) / 4, 1, 6));
  }
  let sp = -1, sd = 1e9;                                   // nearest bowsprit
  d.masts.forEach((m2, j) => { if (j !== mi && (m2.rig === "sprit" || m2.rig === "jib")) { const r = distSeg(tk[0], tk[1], [m2.x, m2.y], mastTip(m2, 1)); if (r.d < sd) { sd = r.d; sp = j; } } });
  for (const [pt, sgn] of [[tk, 1], [cl, -1]]) {
    const p0 = [Math.round(pt[0]), Math.round(pt[1])];
    if (sp >= 0) {
      const m2 = d.masts[sp], tip = mastTip(m2, 1), ax = [(tip[0] - m2.x) / m2.h, (tip[1] - m2.y) / m2.h], s0 = (pt[0] - m2.x) * ax[0] + (pt[1] - m2.y) * ax[1];
      for (const sg of [sgn, -sgn]) {                      // a rope needs some length: tie to a point 18 px along the spar
        const s2 = clamp(s0 + sg * 18, 14, m2.h - 4), q = [Math.round(m2.x + ax[0] * s2), Math.round(m2.y + ax[1] * s2)];
        if (Math.hypot(q[0] - p0[0], q[1] - p0[1]) > 12) { addR(p0, q); break; }
      }
    } else for (let s2 = 40; s2 >= 10; s2 -= 6) { const x = Math.round(pt[0] + s2 * sgn), t = topAt(d, x); if (t) { addR(p0, [x, Math.round(t.y)]); break; } }
  }
}
function clearByCorners(d, k) {            // remove the ropes whose end sits exactly on one of this sail's corners (the ones auto-rig made for it)
  const sh = mastShape(Object.assign({}, k, { pulls: null, slackS: null }), 1, 0, null, false), cs = [];
  for (const c of sh.corners) for (const p of c) cs.push(p);
  d.ropes = (d.ropes || []).filter((r) => !cs.some((p) => Math.hypot(p[0] - r.a[0], p[1] - r.a[1]) <= 2.5 || Math.hypot(p[0] - r.b[0], p[1] - r.b[1]) <= 2.5));
}
function sparNear(d, x, y, skip) {         // nearest bowsprit to a point: { j, r } (r from distSeg)
  let best = null;
  d.masts.forEach((m2, j) => { if (j !== skip && isSpar(m2)) { const r = distSeg(x, y, [m2.x, m2.y], mastTip(m2, 1)); if (!best || r.d < best.r.d) best = { j, r }; } });
  return best;
}
function autoRig(d, mi) {               // stays fore and aft, and a rope on every lower sail corner
  const k = d.masts[mi]; if (!k) return;
  d.ropes = d.ropes || [];
  if (isRopeSail(k)) clearByCorners(d, k); else { clearMastRopes(d, mi); if (k.rig === "sprittop") clearByCorners(d, k); }
  if (k.rig === "sprittop") {            // the top corners of the sail are roped down to the bowsprit, one each side of the little mast
    const sh = mastShape(Object.assign({}, k, { pulls: null, slackS: null }), 1, 0, null, false), sp = sparNear(d, k.x, k.y, mi);
    if (sp) {
      const m2 = d.masts[sp.j], tip = mastTip(m2, 1), ax = [(tip[0] - m2.x) / m2.h, (tip[1] - m2.y) / m2.h], s0 = (k.x - m2.x) * ax[0] + (k.y - m2.y) * ax[1];
      (sh.corners[0] || []).forEach((pt, ci) => {
        const sg = ci === 0 ? -1 : 1, p0 = [Math.round(pt[0]), Math.round(pt[1])];
        for (const g of [sg, -sg]) {
          const s2 = clamp(s0 + g * 22, 10, m2.h - 2), q = [Math.round(m2.x + ax[0] * s2), Math.round(m2.y + ax[1] * s2)];
          if (Math.hypot(q[0] - p0[0], q[1] - p0[1]) > 12 && d.ropes.length < MAX_ROPES) { d.ropes.push({ a: p0, b: q }); break; }
        }
      });
    }
    return;
  }
  if (k.rig === "jibsail") {             // head roped to the foremost mast, the two lower corners roped to the bowsprit
    autoRigJib(d, mi); return;
  }
  if (k.rig === "staysail") {            // tack and clew (its two lower corners) roped to the deck; the head hangs from the stay by itself
    const sh = mastShape(Object.assign({}, k, { pulls: null, slackS: null }), 1, 0, null, false), tk = sh.corners[0][0], cl = sh.corners[0][1], hd = mastTip(k, 1);
    let bm = -1, bd = 1e9;
    d.masts.forEach((m2, j) => { if (j !== mi && !isFixed(m2) && Math.abs(m2.x - hd[0]) < bd) { bd = Math.abs(m2.x - hd[0]); bm = j; } });
    const addR = (a, b) => { if (a && b && d.ropes.length < MAX_ROPES && Math.hypot(a[0] - b[0], a[1] - b[1]) > 12) d.ropes.push({ a, b }); };
    for (const [pt, dir] of [[tk, 1], [cl, -1]]) {
      const p0 = [Math.round(pt[0]), Math.round(pt[1])];
      let done = false;
      for (const dd of [dir, -dir]) { for (let s2 = 40; s2 >= 10 && !done; s2 -= 6) { const x = Math.round(pt[0] + dd * s2), t = topAt(d, x); if (t && Math.hypot(x - p0[0], t.y - p0[1]) > 12) { addR(p0, [x, Math.round(t.y)]); done = true; } } if (done) break; }
    }
    if (bm >= 0) {                        // the mast carries this sail's wind load as well: size its rigging for both
      const m2 = d.masts[bm], Fl = LOAD_K * ((sailArea(m2) + sailArea(k)) / 1000) * 1.2;
      m2.rg = Math.max(m2.rg || 1, clamp(Math.ceil(Math.sqrt(1.2 * Fl / (0.5 * ROPE_T)) * 4) / 4, 1, 6));
    }
    return;
  }
  const anchor = (x0, dir, s0) => {
    for (let s = s0; s >= 10; s -= 6) { const x = Math.round(x0 + dir * s), t = topAt(d, x); if (t) return [x, Math.round(t.y)]; }
    return null;
  };
  const add = (a, b) => { if (a && b && d.ropes.length < MAX_ROPES && Math.hypot(a[0] - b[0], a[1] - b[1]) > 12) d.ropes.push({ a, b }); };
  const s0 = clamp(k.h * 0.45, 30, 400);
  const pairs = clamp(Math.round(k.h / 70), 2, 5);
  for (let j = 0; j < (isFixed(k) ? 0 : pairs); j++) {
    const fr = pairs === 1 ? 0.85 : 0.9 - (0.45 * j) / (pairs - 1), sc = 0.55 + 0.45 * (fr - 0.45) / 0.45;
    for (const dir of [-1, 1]) add([k.x, Math.round(k.y - k.h * fr)], anchor(k.x, dir, s0 * sc));
  }
  // heavier rigging for bigger sails: size the rope gauge to the wind load it must carry
  const Fl = LOAD_K * (sailArea(k) / 1000) * 1.2;
  k.rg = clamp(Math.ceil(Math.sqrt(1.2 * Fl / (0.5 * ROPE_T)) * 4) / 4, 1, 6);
  const sh = mastShape(Object.assign({}, k, { pulls: null, slackS: null }), 1, 0, null, false);
  const cs = sh.corners.map((c) => c.map((p) => [Math.round(p[0]), Math.round(p[1])])).sort((p, q) => Math.max(p[0][1], p[1][1]) - Math.max(q[0][1], q[1][1]));   // top sail first
  cs.forEach((c, n) => {
    const lowest = n === cs.length - 1;
    c.forEach((pt, ci) => {
      if (!lowest) { add(pt, cs[n + 1][ci]); return; }       // upper sails are tied down to the corner of the sail below
      const dir = pt[0] >= k.x ? 1 : -1;
      let h = null; for (let o = 8; o <= 60 && !h; o += 8) h = anchor(pt[0], dir, o) || anchor(pt[0], -dir, o);
      add(pt, h);
    });
  });
}
// moving or changing a crosstree takes the ropes tied to it along (a rope end on the bar keeps its place on the bar; if the bar goes, it slides onto the mast)
function xtEdit(d, mi, mutate) {
  const k = d.masts[mi]; if (!k) return;
  const old = xtPts(k), recs = [];
  (d.ropes || []).forEach((r, ri) => { for (const e of ["a", "b"]) { const p = r[e]; if (Math.abs(p[0] - k.x) <= (k.pw || 7) / 2 + 1) continue; for (let j = 0; j < old.length; j++) if (distSeg(p[0], p[1], [old[j].x0, old[j].y], [old[j].x1, old[j].y]).d <= 7) { recs.push({ ri, e, j, u: (p[0] - k.x) / old[j].w, y: old[j].y }); break; } } });
  const map = mutate(k) || ((j) => j), nw = xtPts(k);
  for (const q of recs) { const nj = map(q.j), x = nw[nj]; d.ropes[q.ri][q.e] = x ? [Math.round(k.x + clamp(q.u, -1.05, 1.05) * x.w), Math.round(x.y)] : [Math.round(k.x), Math.round(q.y)]; }
}
function autoShrouds(d, mi) {            // shrouds (and a ratline ladder up each side) from the crosstrees, or from the mast head if it has none, down to the sides of the deck; upper crosstrees get a topmast shroud to the one below
  const k = (d.masts || [])[mi]; if (!k || isFixed(k) || isRopeSail(k)) return 0;
  d.ropes = d.ropes || [];
  const info = ropeInfo(d, 1); d.ropes = d.ropes.filter((r, i) => !((r.t === "shroud" || r.t === "rat") && info.ropes[i].mm.indexOf(mi) >= 0));
  const xs = xtPts(k).filter((x) => !x.nest).sort((p, q) => q.y - p.y), seen = new Set(d.ropes.map((r) => r.a.join(",") + "|" + r.b.join(",")));
  const low = xs.length ? xs[0] : { y: k.y - k.h * 0.78, x0: k.x, x1: k.x, w: 0 };
  const end = (x, dir) => [Math.round(dir < 0 ? x.x0 : x.x1), Math.round(x.y)];
  const s0 = clamp(k.h * 0.45, 30, 400); let n = 0;
  const add = (a, b) => { const key = a.join(",") + "|" + b.join(","); if (!a || !b || seen.has(key) || d.ropes.length >= MAX_ROPES || Math.hypot(a[0] - b[0], a[1] - b[1]) < 14) return; seen.add(key); const r = { a, b, t: "shroud" }; d.ropes.push(r); n++; return r; };
  for (const dir of [-1, 1]) {
    const side = [];
    for (const sc of [0.55, 0.8, 1.05]) { for (let s = s0 * sc; s >= 10; s -= 6) { const x = Math.round(k.x + dir * s), t = topAt(d, x); if (t) { const r = add(end(low, dir), [x, Math.round(t.y)]); if (r) side.push(r); break; } } }
    for (let j = 1; j < xs.length; j++) add(end(xs[j], dir), end(xs[j - 1], dir));
    const mid = side[Math.floor(side.length / 2)];
    if (mid && d.ropes.length < MAX_ROPES) d.ropes.push({ a: mid.a.slice(), b: mid.b.slice(), t: "rat", w: 10 });          // the ratline ladder up the middle shroud
  }
  return n;
}
function autoRigAll(d) { d.ropes = []; (d.masts || []).forEach((k, i) => { if (!isRopeSail(k)) autoRig(d, i); }); (d.masts || []).forEach((k, i) => { if (isRopeSail(k)) autoRig(d, i); }); }

// ================= NOTHING HANGS IN THE AIR =================
// Hull blocks must all touch each other; paint, masts, balustrades and rope ends must touch something solid (paint may hang on other paint that
// is itself attached). In the shipyard bad edits are refused; at sea whatever is not attached simply falls off (pruneDesign).
const TOUCH = 1.6;
const bbOf = (p) => { let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (const q of p) { if (q[0] < x0) x0 = q[0]; if (q[0] > x1) x1 = q[0]; if (q[1] < y0) y0 = q[1]; if (q[1] > y1) y1 = q[1]; } return [x0, y0, x1, y1]; };
function polysTouch(A, B, tol, bA, bB) {
  const a = bA || bbOf(A), b = bB || bbOf(B);
  if (a[0] > b[2] + tol || b[0] > a[2] + tol || a[1] > b[3] + tol || b[1] > a[3] + tol) return false;
  for (const p of A) if (pointInPolyAny(B, p[0], p[1])) return true;
  for (const p of B) if (pointInPolyAny(A, p[0], p[1])) return true;
  const nA = A.length, nB = B.length;
  for (let i = 0; i < nA; i++) {
    const p = A[i], q = A[(i + 1) % nA];
    for (let j = 0; j < nB; j++) {
      const r = B[j], s = B[(j + 1) % nB];
      if (segsCross(p, q, r, s)) return true;
      if (distSeg(r[0], r[1], p, q).d <= tol || distSeg(s[0], s[1], p, q).d <= tol || distSeg(p[0], p[1], r, s).d <= tol || distSeg(q[0], q[1], r, s).d <= tol) return true;
    }
  }
  return false;
}
function thinPoly(x0, y0, x1, y1, w) {          // a segment as a thin rectangle
  const L = Math.hypot(x1 - x0, y1 - y0) || 1, nx = -(y1 - y0) / L * w, ny = (x1 - x0) / L * w;
  return [[x0 + nx, y0 + ny], [x1 + nx, y1 + ny], [x1 - nx, y1 - ny], [x0 - nx, y0 - ny]];
}
let _att = { k: "", v: null };
function attachInfo(d) {                        // { paint: [ok], masts: [ok], rails: [ok], ropes: [ok], bad: n }
  const key = JSON.stringify([d.blocks, d.masts, d.ropes, d.paint, d.rails]);
  if (_att.k === key) return _att.v;
  const blocks = expandBlocks(d.blocks || []).map((b) => b.pts), masts = d.masts || [], ropes = d.ropes || [], paint = d.paint || [];
  const anchors = blocks.map((p) => ({ p, b: bbOf(p) }));
  const add = (poly) => anchors.push({ p: poly, b: bbOf(poly) });
  const mOk = masts.map((k) => isRopeSail(k) || (k.rig !== "sprittop" && blocks.some((P) => ptNearPoly(P, k.x, k.y, 8))));       // rope sails: decided below, by their ropes
  masts.forEach((k, i) => { if (k.rig === "sprittop" || (k.rig === "jib" && !mOk[i])) mOk[i] = masts.some((m, j) => isSpar(m) && mOk[j] && distSeg(k.x, k.y, [m.x, m.y], mastTip(m, 1)).d < 60); });      // a sprit topsail stands on a bowsprit
  masts.forEach((k, i) => {
    if (!mOk[i]) return;
    const sh = mastShape(k, 1, 0, null, false);
    if (!isRopeSail(k)) add(sh.pole);
    for (const s of sh.sails) if (s && s.length > 2) add(s);
    for (const y of sh.yards) add(thinPoly(y[0], y[1], y[2], y[3], (y[4] || 2.6) / 2 + 0.5));
  });
  const ri = ropes.length ? ropeInfo(d, 1).ropes : [];
  const pA = paint.map((p) => ({ p: p.pts, b: bbOf(p.pts) })), pOk = paint.map(() => false), rOk = ropes.map(() => false);
  const endOk = (c, pt) => {
    if (c.t === "hull") return true;
    if (c.t === "pole" || c.t === "sail") return !!mOk[c.mi];
    return pA.some((q, j) => pOk[j] && ptNearPoly(q.p, pt[0], pt[1], TOUCH));         // a rope may end on (attached) paint, never in empty air
  };
  for (let it = 0; it < 6; it++) {
    let ch = false;
    ropes.forEach((r, i) => { if (rOk[i]) return; const o = ri[i]; if (o && endOk(o.ca, r.a) && endOk(o.cb, r.b)) { rOk[i] = true; ch = true; add(thinPoly(r.a[0] + o.da[0], r.a[1] + o.da[1], r.b[0] + o.db[0], r.b[1] + o.db[1], 1.5)); } });
    paint.forEach((_, i) => {
      if (pOk[i]) return;
      if (anchors.some((a) => polysTouch(pA[i].p, a.p, TOUCH, pA[i].b, a.b))) { pOk[i] = true; ch = true; add(pA[i].p); }
    });
    if (!ch) break;
  }
  masts.forEach((k, i) => {                    // a rope sail hangs by its ropes: at least one must run to the hull or a standing mast
    if (!isRopeSail(k)) return;
    mOk[i] = ropes.some((r, j) => rOk[j] && ri[j] && ri[j].mm.includes(i) && [ri[j].ca, ri[j].cb].some((c) => c.t === "hull" || ((c.t === "pole" || c.t === "sail") && !isRopeSail(masts[c.mi]) && mOk[c.mi])));
  });
  ropes.forEach((r, j) => { if (rOk[j] && ri[j].mm.some((m) => !mOk[m])) rOk[j] = false; });
  const rb = railsBuild(d), railOk = (d.rails || []).map((_, i) => !!(rb[i] && rb[i].pillars.length));
  const bad = pOk.filter((v) => !v).length + mOk.filter((v) => !v).length + railOk.filter((v) => !v).length + rOk.filter((v) => !v).length;
  _att = { k: key, v: { paint: pOk, masts: mOk, rails: railOk, ropes: rOk, bad } };
  return _att.v;
}
function pruneDesign(d) {                       // a copy of the design without whatever hangs in the air (what actually goes to sea)
  let c = JSON.parse(JSON.stringify(d));
  for (let it = 0; it < 3; it++) {
    const a = attachInfo(c); if (!a.bad) break;
    c.paint = (c.paint || []).filter((_, i) => a.paint[i]);
    c.rails = (c.rails || []).filter((_, i) => a.rails[i]);
    c.ropes = (c.ropes || []).filter((_, i) => a.ropes[i]);
    c.masts = (c.masts || []).filter((_, i) => a.masts[i]);
  }
  return c;
}
function custFolded(k, si) {                    // a custom sail whose outline crosses itself
  const cs = k.cs && k.cs[si]; if (!cs) return false;
  const fr = sailFrame(k, si, 1), poly = [];
  for (let j = 0; j < cs.v.length; j++) { const e = custEdge(cs, fr, 1, j, 8); for (let q = 0; q < e.length - 1; q++) poly.push(e[q]); }
  return !!foldProblem(poly);
}

function sailHolePoly(s, hl) {            // a hole in a sail: hl = [u, v, radius, seed, sailIndex] with u, v relative to the sail's bounding box, so it moves with the cloth
  const bb = bbOf(s), cx = bb[0] + hl[0] * (bb[2] - bb[0]), cy = bb[1] + hl[1] * (bb[3] - bb[1]), r = hl[2] || 4, sd = hl[3] || 0.5, pts = [];
  for (let i = 0; i < 10; i++) { const a = (i / 10) * 6.2832, j = 0.82 + 0.3 * Math.abs(Math.sin(sd * 57 + i * 2.3)); pts.push([cx + Math.cos(a) * r * j, cy + Math.sin(a) * r * j]); }
  return convexHull(pts);
}
