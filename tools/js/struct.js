// ================= STRUCT: a small 2D frame solver for the ship's interior =================
// Decks and beams are frame members (axial + bending, rigid joints) joined at nodes. A gun is a node that carries its weight and the recoil of one shot
// (in the direction it fires). The hull's bottom and walls are supports with a limited bearing strength. Forces flow through whatever the geometry gives them:
// a triangulated truss carries a sideways recoil in its bars, a bare post has to bend; a long thin post buckles; a deck bends between its supports.
// Everything is linear, so one factorisation per structure answers every gun and every shot (the three unit loads of each gun are solved once).

const IW_DECK = 150, IW_BEAM = 24;          // out-of-plane width of a deck (it spans the beam of the ship) and of a post (px)
const SIG0 = 1.1, E0 = 900;                 // allowable stress of English Oak and its stiffness (load units per px2)
const NODE_TOL = 6, GUN_ATT = 18, KANC = 2e5, KROT = 6e5, BORE_H = 5;
const stSig = (w, wear) => SIG0 * Math.pow(structOf(w).h, 0.8) * intLoadMul(w) * (1 - Math.min(0.85, wear || 0));
const stYoung = (w) => { const m = structOf(w); return E0 * Math.pow(m.h, 0.7) * (m.iron ? 6 : 1); };

function hullEdges(blocks) {                // the skin of the hull: edges that face the outside, with their outward normals
  const out = [];
  for (const bl of blocks) {
    const P = bl.pts;
    for (let i = 0; i < P.length; i++) {
      const p = P[i], q = P[(i + 1) % P.length], dx = q[0] - p[0], dy = q[1] - p[1], l = Math.hypot(dx, dy); if (l < 1) continue;
      const mx = (p[0] + q[0]) / 2, my = (p[1] + q[1]) / 2;
      let nx = -dy / l, ny = dx / l;
      if (pointInPolyAny(P, mx + nx * 2.5, my + ny * 2.5)) { nx = -nx; ny = -ny; }
      if (blocks.some((o) => o !== bl && pointInPolyAny(o.pts, mx + nx * 2.5, my + ny * 2.5))) continue;          // a seam between two touching blocks is not skin
      out.push({ p, q, nx, ny });
    }
  }
  return out;
}
function nearestEdge(edges, x, y) { let best = null, bd = 1e9; for (const e of edges) { const r = distSeg(x, y, e.p, e.q).d; if (r < bd) { bd = r; best = e; } } return best ? { e: best, d: bd } : null; }

// ---- the model
function structBuild(d, probes) {
  const nodes = [], mem = [], edges = hullEdges(d.blocks);
  const nd = (x, y, tol) => { const T = tol === undefined ? NODE_TOL : tol; for (let i = 0; i < nodes.length; i++) if (Math.hypot(nodes[i].x - x, nodes[i].y - y) <= T) return i; nodes.push({ x, y, anc: null, lat: 0, rot: false, h: 0, colCap: 0 }); return nodes.length - 1; };
  const decks = d.decks || [], beams = d.beams || [], mounts = (d.mounts || []).slice();
  for (const p of probes || []) mounts.push({ x: p.x, y: p.y, probe: true });
  // gun nodes first, so a post that ends near a gun is welded to it
  const guns = mounts.map((m, mi) => {
    if (m.probe) { const n = nd(m.x, m.y, 1); return { n, kind: "probe", ax: m.x, ay: m.y, deck: -1, probe: true }; }
    let gy, kind = "weather", deck = -1;
    if (m.band !== undefined) { deck = gunDeck(d, m); if (deck >= 0) { gy = dkC(decks[deck], m.x); kind = "deck"; } else { gy = m.y; kind = "free"; } }
    else {
      const tp = topAt(d, m.x), ty = tp ? tp.y : m.y; gy = ty + 4;
      decks.forEach((D, i) => { if (m.x >= D.x0 - 2 && m.x <= D.x1 + 2 && dkTop(D, m.x) >= ty - 2 && dkTop(D, m.x) <= ty + 30 && (deck < 0 || dkTop(D, m.x) < dkTop(decks[deck], m.x))) deck = i; });          // a gun on the open deck also rests on a deck right under the planking
      if (deck >= 0) gy = dkC(decks[deck], m.x);
    }
    return { n: nd(m.x, gy, 1), kind, ax: m.x, ay: gy, deck, m };
  });
  const snapEnd = (x, y) => {
    for (const g of guns) if (!g.probe && Math.hypot(g.ax - x, g.ay - y) <= GUN_ATT) return g.n;
    for (const D of decks) if (x >= D.x0 - 2 && x <= D.x1 + 2 && Math.abs(y - dkC(D, x)) <= dkT(D, x) / 2 + 5) return nd(x, dkC(D, x));      // a post that meets a deck is joined to its middle
    return nd(x, y);
  };
  const par = [];
  decks.forEach((D, i) => {                                                  // a (curved) deck is a chain of short straight members
    const n = dkShaped(D) ? Math.max(1, Math.ceil((D.x1 - D.x0) / 34)) : 1; let prev = nd(D.x0, dkC(D, D.x0)), first = prev;
    for (let k = 1; k <= n; k++) { const x = D.x0 + (D.x1 - D.x0) * k / n, nn = nd(x, dkC(D, x)); par.push({ k: "deck", i, n0: prev, n1: nn, t: dkT(D, (x + D.x0 + (D.x1 - D.x0) * (k - 1) / n) / 2), w: D.w, wear: D.wear || 0, rot: true, end0: k === 1, end1: k === n }); prev = nn; }
  });
  beams.forEach((B, i) => par.push({ k: "beam", i, n0: snapEnd(B.a[0], B.a[1]), n1: snapEnd(B.b[0], B.b[1]), t: B.t, w: B.w, wear: B.wear || 0 }));
  par.forEach((p) => { p.a = nodes[p.n0]; p.b = nodes[p.n1]; });
  for (let i = 0; i < par.length; i++) for (let j = i + 1; j < par.length; j++) {          // members that cross are joined where they cross
    const A = par[i], B = par[j]; if (A.n0 === B.n0 || A.n0 === B.n1 || A.n1 === B.n0 || A.n1 === B.n1) continue;
    const rx = A.b.x - A.a.x, ry = A.b.y - A.a.y, sx = B.b.x - B.a.x, sy = B.b.y - B.a.y, den = rx * sy - ry * sx; if (Math.abs(den) < 1e-6) continue;
    const s = ((B.a.x - A.a.x) * sy - (B.a.y - A.a.y) * sx) / den, u = ((B.a.x - A.a.x) * ry - (B.a.y - A.a.y) * rx) / den;
    if (s > 0.04 && s < 0.96 && u > 0.04 && u < 0.96) nd(A.a.x + rx * s, A.a.y + ry * s);
  }
  const hullMem = [];
  for (const g of guns) {                                                  // the planking under the gun: a short, fat column to the bottom of the hull
    if (g.probe && g.kind === "probe") continue;
    const col = hullColumn(d, g.ax); if (!col || col[1] - g.ay < 6) continue;
    const cap = g.kind === "weather" ? hullCapAt(d, g.ax, g.ay) : 0.4 * hullCapAt(d, g.ax, g.ay);
    g.col = { n0: g.n, n1: nd(g.ax, col[1]), cap, hard: hullHard(d, g.ax, col[1] - 8), L: col[1] - g.ay }; nodes[g.col.n1].colCap += cap; nodes[g.col.n1].rot = true;
  }
  for (const g of guns) if (!g.probe) nodes[g.n].lat = Math.max(nodes[g.n].lat, (g.kind === "weather" ? 1.0 : 0.5) * hullCapAt(d, g.ax, g.ay));          // the planking holds a gun against sliding along the deck
  // split the members at every node that lies on them
  const Lof = (p) => Math.hypot(p.b.x - p.a.x, p.b.y - p.a.y);
  for (const p of par) {
    const L = Lof(p), ux = (p.b.x - p.a.x) / L, uy = (p.b.y - p.a.y) / L, pts = [{ s: 0, n: p.n0 }, { s: L, n: p.n1 }], tol = p.k === "deck" ? p.t / 2 + 4 : NODE_TOL;
    nodes.forEach((q, ni) => { if (ni === p.n0 || ni === p.n1) return; const s = (q.x - p.a.x) * ux + (q.y - p.a.y) * uy, perp = Math.abs((q.x - p.a.x) * uy - (q.y - p.a.y) * ux); if (s > 2 && s < L - 2 && perp <= tol) pts.push({ s, n: ni }); });
    pts.sort((a, b) => a.s - b.s);
    for (let k = 0; k + 1 < pts.length; k++) {
      if (pts[k].n === pts[k + 1].n) continue;
      const a = nodes[pts[k].n], b = nodes[pts[k + 1].n], L2 = Math.hypot(b.x - a.x, b.y - a.y); if (L2 < 1.5) continue;
      const wid = p.k === "deck" ? IW_DECK : IW_BEAM, m = structOf(p.w);
      mem.push({ k: p.k, src: p.i, n0: pts[k].n, n1: pts[k + 1].n, L: L2, t: p.t, wid, A: p.t * wid, I: wid * p.t * p.t * p.t / 12, S: wid * p.t * p.t / 6, E: stYoung(p.w), sa: stSig(p.w, p.wear), h: m.h, hull: false });
    }
    if (p.k === "deck") { if (p.end0) nodes[p.n0].rot = true; if (p.end1) nodes[p.n1].rot = true; }
    else { nodes[p.n0].h = Math.max(nodes[p.n0].h, structOf(p.w).h); nodes[p.n1].h = Math.max(nodes[p.n1].h, structOf(p.w).h); }
  }
  for (const g of guns) if (g.col) {
    const c = g.col, sa = SIG0 * Math.pow(c.hard, 0.8), A = Math.max(1, 0.3 * c.cap / sa);          // the planking is soft: it takes its share of the load but gives before the posts do
    mem.push({ k: "column", src: -1, gun: g, n0: c.n0, n1: c.n1, L: Math.max(6, c.L), t: 20, wid: A / 20, A, I: A * 33, S: A * 3.3, E: E0 * Math.pow(c.hard, 0.7), sa, h: c.hard, hull: true, capN: c.cap });
  }
  // supports: wherever a node touches the skin of the hull
  const anchors = [];
  nodes.forEach((q, ni) => {
    const ne = nearestEdge(edges, q.x, q.y); if (!ne || ne.d > 8) return;
    const e = ne.e; if (e.ny < -0.65) return;                               // the top surface holds nothing up from below
    const floor = e.ny > 0.5, col = hullColumn(d, q.x);
    let cap;
    if (floor) cap = floorCap(d, q.x);
    else { const xi = q.x - Math.sign(e.nx || 1) * 14, c2 = hullColumn(d, xi); cap = 0.75 * floorCap(d, c2 ? xi : q.x); }
    const bear = 1 + 0.45 * clamp(q.h - 1, 0, 3);
    q.anc = { cap: Math.max(1, cap * bear + q.colCap), floor, ai: anchors.length }; anchors.push(ni);
  });
  const lats = []; nodes.forEach((q, ni) => { if (q.lat > 0) lats.push(ni); });
  return { nodes, mem, guns, anchors, lats, d, nP: probes ? probes.length : 0, nReal: (d.mounts || []).length };
}

// ---- dense linear algebra (the models are small)
function luFactor(A, n) {
  const piv = new Int32Array(n);
  for (let k = 0; k < n; k++) {
    let p = k, mx = Math.abs(A[k * n + k]); for (let i = k + 1; i < n; i++) { const v = Math.abs(A[i * n + k]); if (v > mx) { mx = v; p = i; } }
    piv[k] = p;
    if (p !== k) for (let j = 0; j < n; j++) { const t = A[k * n + j]; A[k * n + j] = A[p * n + j]; A[p * n + j] = t; }
    const dk = A[k * n + k] || 1e-12;
    for (let i = k + 1; i < n; i++) { const f = A[i * n + k] / dk; if (f === 0) continue; A[i * n + k] = f; for (let j = k + 1; j < n; j++) A[i * n + j] -= f * A[k * n + j]; }
  }
  return piv;
}
function luSolve(A, piv, n, b) {
  for (let k = 0; k < n; k++) { const p = piv[k]; if (p !== k) { const t = b[k]; b[k] = b[p]; b[p] = t; } }          // all the row swaps first (rows were swapped whole), then the forward sweep
  for (let k = 0; k < n; k++) for (let i = k + 1; i < n; i++) b[i] -= A[i * n + k] * b[k];
  for (let i = n - 1; i >= 0; i--) { let s = b[i]; for (let j = i + 1; j < n; j++) s -= A[i * n + j] * b[j]; b[i] = s / (A[i * n + i] || 1e-12); }
  return b;
}
function memberK(m, nodes) {                  // 6x6 stiffness in global axes, and the rotation to local axes
  const a = nodes[m.n0], b = nodes[m.n1], L = m.L, c = (b.x - a.x) / L, s = (b.y - a.y) / L, EA = m.E * m.A / L, EI = m.E * m.I;
  const k = [[EA, 0, 0, -EA, 0, 0], [0, 12 * EI / L ** 3, 6 * EI / L ** 2, 0, -12 * EI / L ** 3, 6 * EI / L ** 2], [0, 6 * EI / L ** 2, 4 * EI / L, 0, -6 * EI / L ** 2, 2 * EI / L],
    [-EA, 0, 0, EA, 0, 0], [0, -12 * EI / L ** 3, -6 * EI / L ** 2, 0, 12 * EI / L ** 3, -6 * EI / L ** 2], [0, 6 * EI / L ** 2, 2 * EI / L, 0, -6 * EI / L ** 2, 4 * EI / L]];
  const T = [[c, s, 0, 0, 0, 0], [-s, c, 0, 0, 0, 0], [0, 0, 1, 0, 0, 0], [0, 0, 0, c, s, 0], [0, 0, 0, -s, c, 0], [0, 0, 0, 0, 0, 1]];
  const KT = k.map((r) => T[0].map((_, j) => r.reduce((t, v, q) => t + v * T[q][j], 0)));            // k * T
  const G = T[0].map((_, i) => KT[0].map((_, j) => T.reduce((t, row, q) => t + row[i] * KT[q][j], 0)));  // T' * k * T
  return { k, T, G };
}
function structSolve(M) {                      // factor once, then three unit loads per gun
  const N = M.nodes.length, n = 3 * N, K = new Float64Array(n * n);
  M.mem.forEach((m) => {
    const e = memberK(m, M.nodes); m.kk = e.k; m.T = e.T;
    const dof = [3 * m.n0, 3 * m.n0 + 1, 3 * m.n0 + 2, 3 * m.n1, 3 * m.n1 + 1, 3 * m.n1 + 2];
    for (let i = 0; i < 6; i++) for (let j = 0; j < 6; j++) K[dof[i] * n + dof[j]] += e.G[i][j];
  });
  for (const ni of M.lats) K[3 * ni * n + 3 * ni] += 2 * M.nodes[ni].lat;            // the planking gives a little before it lets go: a soft spring, so the deck shares the sideways push
  for (const ni of M.anchors) { K[3 * ni * n + 3 * ni] += KANC; K[(3 * ni + 1) * n + 3 * ni + 1] += KANC; if (M.nodes[ni].rot) K[(3 * ni + 2) * n + 3 * ni + 2] += KROT; }
  let dmax = 0; for (let i = 0; i < n; i++) dmax = Math.max(dmax, K[i * n + i]);
  for (let i = 0; i < n; i++) K[i * n + i] += 1e-9 * dmax + 1e-6;
  const piv = luFactor(K, n);
  M.n = n; M.lu = K; M.piv = piv;
  M.resp = M.guns.map((g) => [0, 1, 2].map((c) => {
    const b = new Float64Array(n); b[3 * g.n + c] = 1; luSolve(K, piv, n, b);
    return structForces(M, b);
  }));
  return M;
}
function structForces(M, u) {                  // member end forces and support reactions for a displacement field
  const mf = new Float64Array(M.mem.length * 4), ar = new Float64Array(M.anchors.length * 2 + M.lats.length);
  M.mem.forEach((m, j) => {
    const dof = [3 * m.n0, 3 * m.n0 + 1, 3 * m.n0 + 2, 3 * m.n1, 3 * m.n1 + 1, 3 * m.n1 + 2], ug = dof.map((q) => u[q]);
    const ul = m.T.map((row) => row.reduce((t, v, q) => t + v * ug[q], 0)), f = m.kk.map((row) => row.reduce((t, v, q) => t + v * ul[q], 0));
    mf[4 * j] = -f[0]; mf[4 * j + 1] = f[1]; mf[4 * j + 2] = f[2]; mf[4 * j + 3] = f[5];          // N (tension +), V, M at the two ends
  });
  M.anchors.forEach((ni, k) => { ar[2 * k] = -KANC * u[3 * ni]; ar[2 * k + 1] = -KANC * u[3 * ni + 1]; });
  M.lats.forEach((ni, k) => { ar[2 * M.anchors.length + k] = -2 * M.nodes[ni].lat * u[3 * ni]; });
  return { mf, ar };
}

// ---- strength checks
function memberUtil(m, N, V, M1, M2) {
  if (m.hull) return N <= 0 ? -N / m.capN : N / (0.3 * m.capN);
  const r = m.t / Math.sqrt(12), lam = 0.8 * m.L / r, scr = Math.PI * Math.PI * m.E / (lam * lam), sc = Math.min(m.sa, scr / 1.6);
  const ua = N >= 0 ? N / (m.A * m.sa) : -N / (m.A * sc), ub = Math.max(Math.abs(M1), Math.abs(M2)) / (m.S * m.sa), uv = Math.abs(V) / (m.A * 0.4 * m.sa);
  return Math.max(ua + ub, uv);
}
function memberWhy(m, N, V, M1, M2) {              // what is using up a member: axial, bending, shear (and whether it is buckling)
  if (m.hull) return "crushing " + Math.round(100 * (N <= 0 ? -N / m.capN : N / (0.3 * m.capN))) + "%";
  const r = m.t / Math.sqrt(12), lam = 0.8 * m.L / r, scr = Math.PI * Math.PI * m.E / (lam * lam), sc = Math.min(m.sa, scr / 1.6);
  const ua = N >= 0 ? N / (m.A * m.sa) : -N / (m.A * sc), ub = Math.max(Math.abs(M1), Math.abs(M2)) / (m.S * m.sa), uv = Math.abs(V) / (m.A * 0.4 * m.sa);
  return (N >= 0 ? "pull " : "push ") + Math.round(100 * ua) + "%, bending " + Math.round(100 * ub) + "%, shear " + Math.round(100 * uv) + "%" + (N < 0 && sc < m.sa * 0.98 ? ", buckling" : "") + ", length " + Math.round(m.L);
}
function anchorUtil(q, rx, ry) { const up = -ry, a = up >= 0 ? up / q.cap : -up / (0.3 * q.cap), b = Math.abs(rx) / ((q.floor ? 0.8 : 2.0) * q.cap); return Math.hypot(a, b); }
function structEval(M, gi, Fx, Fy, Mz) {       // utilisation of every member and support under one load on gun gi
  const R = M.resp[gi], mu = new Float64Array(M.mem.length);
  let worst = 0, weak = null;
  M.mem.forEach((m, j) => {
    const o = 4 * j, g = (q) => Fx * R[0].mf[o + q] + Fy * R[1].mf[o + q] + Mz * R[2].mf[o + q];
    const u = memberUtil(m, g(0), g(1), g(2), g(3)); mu[j] = u;
    if (u > worst) { worst = u; weak = { k: m.k, i: m.src, mem: j, gun: m.gun ? M.guns.indexOf(m.gun) : -1, why: memberWhy(m, g(0), g(1), g(2), g(3)) }; }
  });
  const au = new Float64Array(M.anchors.length);
  M.anchors.forEach((ni, k) => {
    const q = M.nodes[ni].anc, rx = Fx * R[0].ar[2 * k] + Fy * R[1].ar[2 * k] + Mz * R[2].ar[2 * k], ry = Fx * R[0].ar[2 * k + 1] + Fy * R[1].ar[2 * k + 1] + Mz * R[2].ar[2 * k + 1];
    const u = anchorUtil(q, rx, ry); au[k] = u;
    if (u > worst) { worst = u; weak = { k: q.floor ? "floor" : "wall", i: ni, mem: -1, gun: -1 }; }
  });
  M.lats.forEach((ni, k) => {
    const rx = Fx * R[0].ar[2 * M.anchors.length + k] + Fy * R[1].ar[2 * M.anchors.length + k] + Mz * R[2].ar[2 * M.anchors.length + k], u = Math.abs(rx) / M.nodes[ni].lat;
    if (u > worst) { worst = u; weak = { k: "column", i: ni, mem: -1, gun: -1 }; }
  });
  return { ratio: worst, weak, mu, au };
}

// ---- cache
const ST_CACHE = new Map();
function structKey(d, probes) {
  let s = (d.thick || 1) + "|";
  for (const bl of d.blocks) { s += (bl.mat || "") + (bl.wood === undefined ? "" : bl.wood) + ":"; for (const p of bl.pts) s += Math.round(p[0] * 10) + "," + Math.round(p[1] * 10) + ";"; }
  s += "|"; for (const m of d.mounts || []) s += m.type + "," + m.x + "," + m.y + "," + (m.band === undefined ? "-" : m.band) + ";";
  s += "|"; for (const D of d.decks || []) s += D.x0 + "," + D.x1 + "," + D.y + "," + D.t + "," + D.w + "," + (D.wear || 0).toFixed(3) + (D.pts ? "p" + JSON.stringify(D.pts) : "") + (D.tp ? "t" + JSON.stringify(D.tp) : "") + ";";
  s += "|"; for (const B of d.beams || []) s += B.a[0] + "," + B.a[1] + "," + B.b[0] + "," + B.b[1] + "," + B.t + "," + B.w + "," + (B.wear || 0).toFixed(3) + ";";
  s += "|"; for (const bd of d.bands || []) s += bd.y + "," + bd.t + ";";
  for (const p of probes || []) s += "P" + p.x + "," + p.y;
  return s;
}
let ST_FAST = null;                                  // the last structure of a runtime body: a broadside of hundreds of guns must not rebuild the key for every gun
function structSig(d) { let s = (d.decks || []).length * 7 + (d.beams || []).length * 13 + (d.mounts || []).length; for (const D of d.decks || []) s += D.x0 + D.x1 * 3 + D.y * 5 + D.t * 7 + D.w * 11 + (D.pts ? D.pts.reduce((a, q) => a + q[0] + q[1] * 3, 0) : 0) + (D.tp ? D.tp.reduce((a, q) => a + q[0] * 2 + q[1] * 5, 0) : 0); for (const B of d.beams || []) s += B.a[0] + B.a[1] * 3 + B.b[0] * 5 + B.b[1] * 7 + B.t * 11 + B.w * 13; return s; }
function structOfDesign(d, probes) {
  if (!probes && d.idzRun) { const sg = structSig(d); if (ST_FAST && ST_FAST.d === d && ST_FAST.sg === sg) return ST_FAST.M; const M = structOfDesign2(d); ST_FAST = { d, sg, M }; return M; }
  return structOfDesign2(d, probes);
}
function structOfDesign2(d, probes) {
  const key = structKey(d, probes), hit = ST_CACHE.get(key); if (hit) return hit;
  const M = structSolve(structBuild(d, probes)); ST_CACHE.set(key, M);
  if (ST_CACHE.size > 10) ST_CACHE.delete(ST_CACHE.keys().next().value);
  return M;
}
const structSize = (d) => structBuild(d).nodes.length;

// ---- the loads of a gun
const aimVec = (aimDeg) => [Math.cos(aimDeg * Math.PI / 180), Math.sin(aimDeg * Math.PI / 180)];
function gunForce(t, aimDeg, withRecoil) {        // weight down, recoil against the direction of fire, and the moment of the recoil about the mount
  const W = gunWeight(t), R = withRecoil ? gunRecoil(t) : 0, v = aimVec(aimDeg);
  const Fx = -R * v[0], Fy = W - R * v[1];
  return [Fx, Fy, Math.min(40, Math.max(BORE_H, (t.ph || 9) - 4)) * Fx];
}
function designAims(t) {                           // the worst directions a gun can fire in: flat to either side, and as steep as it goes
  if (t.emin !== undefined && t.emin === t.emax) return [-t.emin, -(180 - t.emin)];          // a fixed-angle gun (Mallet's mortar)
  const a = [-8, -172];
  if (t.emax >= 40) { a.push(-Math.min(t.emax, 80), -(180 - Math.min(t.emax, 80))); }
  if (t.emin >= 50) return [-Math.max(t.emin, 62), -(180 - Math.max(t.emin, 62)), -88];
  return a;
}
function gunKind(M, mi) { return M.guns[mi].kind; }
function gunSupport(d, mi) {                       // { kind: "weather" | "deck" | "frame" | "none", ratio, staticRatio, cap, weak, ... }
  const m = d.mounts[mi], t = CANNONS[m.type], W = gunWeight(t), R = gunRecoil(t), M = structOfDesign(d), g = M.guns[mi];
  const hasBeam = M.mem.some((q) => q.k === "beam" && (q.n0 === g.n || q.n1 === g.n));
  let kind = g.kind === "free" ? (hasBeam ? "frame" : "none") : g.kind;
  const ev0 = structEval(M, mi, 0, W, 0);
  let best = { ratio: 0, weak: null };
  for (const a of designAims(t)) { const F = gunForce(t, a, true), e = structEval(M, mi, F[0], F[1], F[2]); if (e.ratio > best.ratio) best = e; }
  const ratio = kind === "none" ? 9 : best.ratio;
  return { kind, deck: g.deck, cap: (W + R) / Math.max(1e-6, ratio), weight: W, recoil: R, load: W + R, ratio, staticRatio: kind === "none" ? 9 : ev0.ratio, weak: best.weak };
}
function gunShot(d, mi, aimDeg) {                  // the actual shot: what the structure carries right now
  const m = d.mounts[mi], t = CANNONS[m.type], M = structOfDesign(d), g = M.guns[mi];
  const hasBeam = M.mem.some((q) => q.k === "beam" && (q.n0 === g.n || q.n1 === g.n));
  const kind = g.kind === "free" ? (hasBeam ? "frame" : "none") : g.kind;
  const F = gunForce(t, aimDeg, true), e = structEval(M, mi, F[0], F[1], F[2]);
  return { kind, ratio: kind === "none" ? 9 : e.ratio, weak: e.weak, M };
}
function structProbe(d, x, y, Fy, Fx) {             // how big a push at a point the structure takes before something gives: returns capacity in load units
  const M = structOfDesign(d, [{ x, y }]), gi = M.guns.length - 1, e = structEval(M, gi, Fx || 0, Fy || 1, 0);
  return { cap: 1 / Math.max(1e-9, e.ratio) * (Fy || 1), weak: e.weak, M };
}
function interiorReport(d) {
  const per = (d.mounts || []).map((_, i) => gunSupport(d, i));
  return { per, none: per.filter((p) => p.kind === "none").length, over: per.filter((p) => p.kind !== "none" && p.ratio > 1).length, marginal: per.filter((p) => p.kind !== "none" && p.ratio > 0.7 && p.ratio <= 1).length };
}
function stressMap(d, mi) {                         // per deck and per beam: the highest utilisation (one gun's design load, or every gun's)
  const M = structOfDesign(d), deck = (d.decks || []).map(() => 0), beam = (d.beams || []).map(() => 0), floor = [];
  const upd = (e) => { M.mem.forEach((m, j) => { if (m.k === "deck") deck[m.src] = Math.max(deck[m.src], e.mu[j]); else if (m.k === "beam") beam[m.src] = Math.max(beam[m.src], e.mu[j]); }); M.anchors.forEach((ni, k) => floor.push([M.nodes[ni].x, M.nodes[ni].y, e.au[k]])); };
  (d.mounts || []).forEach((m, i) => { if (mi !== undefined && mi >= 0 && i !== mi) return; const t = CANNONS[m.type]; for (const a of designAims(t)) { const F = gunForce(t, a, true); upd(structEval(M, i, F[0], F[1], F[2])); } });
  const anc = {}; for (const f of floor) { const k = Math.round(f[0]) + "," + Math.round(f[1]); if (!anc[k] || anc[k][2] < f[2]) anc[k] = f; }
  return { deck, beam, anchors: Object.values(anc) };
}
function weakText(d, w, r) { return weakText0(d, w, r) + (w && w.why ? "  [" + w.why + "]" : ""); }
function weakText0(d, w, r) {            // r = the gun's utilisation (optional): puts a number on what is missing
  if (!w) return "";
  const need = r > 1 ? " - needs about " + Math.round((r - 1) * 100) + "% more" : "";
  if (w.k === "floor") return "the hull bottom can't take this much" + need + ". The beams only spread the load: put the feet on separate spots of the keel, and make the hull thicker (Thickness) or from a stronger wood";
  if (w.k === "wall") return "the hull side at the deck end can't take the recoil" + need + ". Thicker or stronger hull, a diagonal brace down to the bottom, and the deck ends on separate spots";
  if (w.k === "deck") return "deck " + (w.i + 1) + " bends too far (thicker wood, or posts under it)";
  if (w.k === "beam") {
    const B = (d.beams || [])[w.i], n = "beam " + (w.i + 1), iron = B && B.w === STRUCT_MATS.length - 1, thick = B && typeof INT_TMAX !== "undefined" && B.t >= INT_TMAX - 0.5;
    if (B && beamLen(B) > 90 && B.t < 14) return n + " buckles (too long and thin: thicker, or brace it)";
    if (B && Math.abs(B.b[0] - B.a[0]) < 0.35 * Math.abs(B.b[1] - B.a[1])) return n + " is a pillar and carries too much" + need + ": pillars take the weight but the recoil pushes sideways. Brace them: long diagonals from the gun's base down to the keel, left and right (a triangle), and a pillar right under the gun";
    if (B && iron && thick) return n + " is already the strongest (thickest iron) and still carries too much" + need + ": share the load. Add a second beam beside it (two stacked at most), or a diagonal so it forms a triangle, or move a post so more beams meet at the gun";
    if (B && iron) return n + " is overloaded" + need + ": make it thicker, add a second beam beside it, or brace it into a triangle";
    return n + " is overloaded" + need + ": use iron or a stronger wood, a second beam, or a triangle";
  }
  if (w.k === "column") return "the planking under the gun is crushed (spread the load into posts)";
  if (w.k === "floor") return "the hull bottom can't take this much (spread it over more posts)";
  if (w.k === "wall") return "the hull side can't take this much at that point";
  return "";
}
