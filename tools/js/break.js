// ================= BREAKING PHYSICS: hull integrity (pieces cut off or hanging by a thread fall away), cannonball holes carved into the hull, wood splinters =================
// Loaded after run.js (same scope): uses its helpers (spawnDebris, mastBreak, cannonBreak, sinkBody, hullFrac, fx, say, splash...)
const localOf = (b, x, y) => { const dx = x - b.x, dy = y - b.y, c = Math.cos(b.ang), s = Math.sin(b.ang); return [dx * c + dy * s + b.cx, -dx * s + dy * c + b.cy]; };
function contactLen(A, B) {               // how long the shared boundary of two convex parts is (parallel edges that lie on top of each other)
  let tot = 0;
  for (let i = 0; i < A.length; i++) {
    const p = A[i], q = A[(i + 1) % A.length], ux = q[0] - p[0], uy = q[1] - p[1], L = Math.hypot(ux, uy); if (L < 1e-6) continue;
    const nx = ux / L, ny = uy / L;
    for (let j = 0; j < B.length; j++) {
      const r = B[j], t = B[(j + 1) % B.length], vx = t[0] - r[0], vy = t[1] - r[1], M = Math.hypot(vx, vy); if (M < 1e-6) continue;
      if (Math.abs((nx * vy - ny * vx) / M) > 0.15) continue;
      const d1 = Math.abs((r[0] - p[0]) * ny - (r[1] - p[1]) * nx), d2 = Math.abs((t[0] - p[0]) * ny - (t[1] - p[1]) * nx); if (d1 > 4 || d2 > 4) continue;
      const t1 = (r[0] - p[0]) * nx + (r[1] - p[1]) * ny, t2 = (t[0] - p[0]) * nx + (t[1] - p[1]) * ny, lo = Math.max(0, Math.min(t1, t2)), hi = Math.min(L, Math.max(t1, t2));
      if (hi > lo) tot += hi - lo;
    }
  }
  return tot;
}
function buildLinks(b) {                  // [i, j, length]: parts of one block and overlapping structures are rock solid, touching blocks hold by the length they share
  const out = [];
  for (let i = 0; i < b.blocks.length; i++) for (let j = i + 1; j < b.blocks.length; j++) {
    const A = b.blocks[i], B = b.blocks[j];
    const g = satGap(A.pts, B.pts); if (g > 3) continue;
    if (g < -3 && A.src !== B.src) { out.push([i, j, 1e9]); continue; }
    out.push([i, j, Math.max(0.5, contactLen(A.pts, B.pts))]);
  }
  b.links = out; return out;
}
const CRUMBLE_AREA = 1500;
const THIN_CUT = 4, THIN_HANG = 14;       // a boundary under 4 px is no connection at all; under 14 px it hangs by a thread
function hullComps(b, minLen) {
  const n = b.blocks.length, par = b.blocks.map((_, i) => i), find = (i) => (par[i] === i ? i : (par[i] = find(par[i])));
  for (const [i, j, len] of b.links) if (len >= minLen && b.blocks[i].alive && b.blocks[j].alive) par[find(i)] = find(j);
  const m = new Map();
  b.blocks.forEach((bl, i) => { if (!bl.alive) return; const r = find(i); if (!m.has(r)) m.set(r, { blocks: [], area: 0, ids: [] }); const c = m.get(r); c.blocks.push(bl); c.ids.push(i); c.area += bl.area; });
  return Array.from(m.values());
}
function edgeAlong(a0, a1, Q) {            // does the segment a0-a1 lie along an edge of polygon Q (parallel, within 4 px, overlapping)?
  const dx = a1[0] - a0[0], dy = a1[1] - a0[1], L = Math.hypot(dx, dy); if (L < 1e-6) return false;
  const nx = dx / L, ny = dy / L;
  for (let j = 0; j < Q.length; j++) {
    const r = Q[j], t = Q[(j + 1) % Q.length], vx = t[0] - r[0], vy = t[1] - r[1], M = Math.hypot(vx, vy); if (M < 1e-6) continue;
    if (Math.abs((nx * vy - ny * vx) / M) > 0.15) continue;
    if (Math.abs((r[0] - a0[0]) * ny - (r[1] - a0[1]) * nx) > 4 || Math.abs((t[0] - a0[0]) * ny - (t[1] - a0[1]) * nx) > 4) continue;
    const t1 = (r[0] - a0[0]) * nx + (r[1] - a0[1]) * ny, t2 = (t[0] - a0[0]) * nx + (t[1] - a0[1]) * ny;
    if (Math.min(L, Math.max(t1, t2)) - Math.max(0, Math.min(t1, t2)) > 2) return true;
  }
  return false;
}
const seamKey = (x) => (x.grp !== undefined ? x.grp : x.src);
function markSeams(b, list) {              // cut lines between the pieces of one original block are not part of the shape: no outline there, so the hull never looks cracked like glass
  const all = b.blocks.filter((x) => x.alive);
  for (const A of list) {
    if (!A.alive) continue;
    for (const B of all) {
      if (B === A || seamKey(B) !== seamKey(A)) continue;
      for (const [X, Y] of [[A, B], [B, A]]) for (let i = 0; i < X.pts.length; i++) {
        if ((X.fresh && X.fresh[i]) || (X.inner && X.inner[i])) continue;
        if (edgeAlong(X.pts[i], X.pts[(i + 1) % X.pts.length], Y.pts)) { if (!X.inner || X.inner.length !== X.pts.length) X.inner = X.pts.map(() => false); X.inner[i] = true; }
      }
    }
  }
}
function markFresh(b, dead) {              // the edges of the hull that faced a part that is now gone are torn: they show raw wood
  for (const A of b.blocks) {
    if (!A.alive || dead.indexOf(A) >= 0) continue;
    for (let i = 0; i < A.pts.length; i++) {
      if (A.inner && A.inner[i]) continue;
      const p = A.pts[i], q = A.pts[(i + 1) % A.pts.length];
      if (dead.some((D) => edgeAlong(p, q, D.pts))) { if (!A.fresh || A.fresh.length !== A.pts.length) A.fresh = A.pts.map(() => false); A.fresh[i] = true; }
    }
  }
}
function tornSegs(b, dead) {                // world segments of the dead parts' edges that rested against what is still alive
  const alive = b.blocks.filter((x) => x.alive && dead.indexOf(x) < 0).map((x) => worldPts(b, x)), out = [];
  for (const D of dead) { const W = worldPts(b, D); for (let i = 0; i < W.length; i++) { const p = W[i], q = W[(i + 1) % W.length]; if ((D.fresh && D.fresh[i]) || alive.some((Q) => edgeAlong(p, q, Q))) out.push([p, q]); } }
  return out;
}
function hostOver(blocks, x, y) {   // the standing block that really lies under (x, y); none -> the paint is over air and stays hidden
  for (const bl of blocks) if (bl.alive !== false && pointInPoly(bl.pts, x, y, 3)) return bl;
  return DEAD_HOST;
}
function paintCut(b, Cs, removed) {       // paint that lay over hull that is gone for good (broken off / destroyed) is cut away with it, so no decoration hangs in the air
  if (!b.paint || !b.paint.length || b.paint.length >= 500) return;
  const rm = new Set(removed || []); let np = b.paint;
  for (const C of Cs) {
    const nx = [];
    for (const pn of np) {
      if (pn.host && rm.has(pn.host)) { nx.push(pn); continue; }                  // it rode on the lost piece: hidden with it already
      const parts = convexPartsNC(pn.pts).map((c) => ({ pts: c.pts, inner: c.inner }));
      if (!parts.some((q) => satGap(q.pts, C) < -0.5)) { nx.push(pn); continue; }
      for (const q of carvePolys(parts, C, 6)) { const gg = polyCentroid(q.pts); nx.push(Object.assign({}, pn, { pts: q.pts, inner: q.inner, fresh: q.fresh, host: hostOver(b.blocks, gg[0], gg[1]) })); }
    }
    np = nx;
  }
  b.paint = np;
}
function detachBlocks(b, list, kick) {    // a piece of the hull breaks off and drifts away as wreckage, taking its guns and masts with it
  if (!list.length) return;
  const pieces = [];
  const torn = tornSegs(b, list); markFresh(b, list);
  let tot = 0; for (const bl of list) { bl.alive = false; tot += bl.area; pieces.push({ pts: worldPts(b, bl), mat: bl.mat, wood: bl.wood, tex: blockTex(bl), tint: bl.tint }); }
  b.dirty = true; b.rigDirty = true; silDrop(b, list); paintCut(b, list.map((bl) => bl.pts), list);                 // the silhouette and the decks lose the piece too
  const c = polyCentroid(pieces[0].pts);
  if (tot < CRUMBLE_AREA) {                 // a small shard is not a ship part: it just crumbles into splinters that fall into the sea
    for (const k of b.masts) if (k.alive && list.indexOf(k.host) >= 0) mastBreak(b, k);
    for (const cn of b.cannons) if (cn.alive && list.indexOf(cn.host) >= 0) cannonBreak(b, cn);
    woodChips(pieces, c[0], c[1], 0, -1, 140, 0, 0.1, 0.5);
    return;
  }
  fx(c[0], c[1], 1.0, 0.4, "255;180;80");
  for (const k of b.masts) if (k.alive && list.indexOf(k.host) >= 0) mastBreak(b, k);
  for (const cn of b.cannons) if (cn.alive && list.indexOf(cn.host) >= 0) cannonBreak(b, cn);
  pieces.forEach((q, i) => { q.torn = torn; q.grp = seamKey(list[i]); });
  spawnDebris(b, pieces, c, 14, kick === undefined ? 0.6 : kick);
  if (b.player) say("The hull is breaking apart!");
  const f = hullFrac(b);
  if (!b.sunk && !b.debris && (f < (b.team === 0 ? 0.2 : 0.35) || !b.blocks.some((k) => k.alive))) sinkBody(b);
}
function integrity(b) {                   // pieces cut off from the biggest part fall away now; pieces joined only by a thin neck follow when it gives way
  if (b.debris || b.sunk) return;
  if (!b.links) buildLinks(b);
  const hard = hullComps(b, THIN_CUT); if (!hard.length) return;
  let main = hard[0]; for (const c of hard) if (c.area > main.area) main = c;
  for (const c of hard) if (c !== main) detachBlocks(b, c.blocks, 0.7);
  const soft = hullComps(b, THIN_HANG).filter((c) => c.blocks.some((x) => x.alive)); if (!soft.length) { b.hang = []; return; }
  let smain = soft[0]; for (const c of soft) if (c.area > smain.area) smain = c;
  const old = b.hang || [], list = [];
  for (const c of soft) {
    if (c === smain) continue;
    let neck = 0; for (const [i, j, len] of b.links) if (len < THIN_HANG && ((c.ids.indexOf(i) >= 0) !== (c.ids.indexOf(j) >= 0)) && b.blocks[i].alive && b.blocks[j].alive) neck += len;
    const prev = old.find((h) => h.blocks[0] === c.blocks[0]);
    list.push({ blocks: c.blocks, neck, t: prev ? prev.t : clamp(0.5 + neck * 0.18 - c.area / 20000, 0.25, 5) });
  }
  b.hang = list;
}
function hangStep(b, dt) {
  if (!b.hang || !b.hang.length) return;
  for (const h of b.hang.slice()) { h.t -= dt; if (h.t <= 0) { detachBlocks(b, h.blocks.filter((x) => x.alive), 0.5); b.hang = b.hang.filter((q) => q !== h); b.linkCheck = true; } }
}
// ---- hits: the ball makes an entry hole (it stops in the wood: a dent) or goes right through (entry + a bigger, ragged exit hole), splinters fly
const SPL_MAX = 240;
function splinters(wx, wy, dx, dy, bore, n, maxSz, col, spread, vs, fast) {      // vs = speed scale (heavy hits: slow, they drop near the hole), fast = share that still shoots out
  S.spl = S.spl || [];
  const a0 = Math.atan2(dy, dx);
  for (let i = 0; i < n && S.spl.length < SPL_MAX; i++) {
    const a = a0 + (Math.random() - 0.5) * spread, sp = Math.random() < (fast || 0) ? 220 + Math.random() * 300 : (70 + Math.random() * 300) * (vs === undefined ? 1 : vs), sz = 1.2 + Math.random() * maxSz;
    S.spl.push({ x: wx, y: wy, vx: Math.cos(a) * sp, vy: Math.sin(a) * sp - 40, rot: Math.random() * 6.28, w: (Math.random() - 0.5) * 16, sz, len: sz * (1.6 + Math.random() * 2.6), t: 0, life: 0.8 + Math.random() * 1.1, col });
  }
}
function updateSplinters(dt) {
  if (!S.spl || !S.spl.length) return;
  for (const q of S.spl) {
    if (q.delay > 0) { q.delay -= dt; continue; }
    q.t += dt; q.vy += PXG * 0.5 * dt; q.x += q.vx * dt; q.y += q.vy * dt; q.rot += q.w * dt;
    if (q.y > surfaceY(q.x)) { q.t = 1e9; if (S.spl.length < SPL_MAX - 20 && Math.random() < 0.5) splash(q.x, 1, 1); }
  }
  S.spl = S.spl.filter((q) => q.t < q.life);
}
const RESIST = { cork: 0.6, oak: 1, iron: 3, ballast: 2.5, wreck: 1, cloth: 0.3, metal: 3 };
const DEAD_HOST = { alive: false };
function carveHull(b, shapes, want) {       // cut convex shapes (world coordinates) out of the hull: the wood really is gone. Returns the pieces of wood that came out (world coordinates)
  if (shapes.length && typeof shapes[0][0] === "number") shapes = [shapes];
  const removed = [];
  if (b.blocks.length > 320) return removed;
  const Cs = shapes.map((sh) => sh.map((q) => localOf(b, q[0], q[1]))), gone = new Set(), fresh = [];
  Cs.forEach((C, ci) => {
    if (b.blocks.length > 360) return;
    for (const bl of b.blocks.slice()) {
      if (!bl.alive || satGap(bl.pts, C) >= -0.5) continue;
      const R = convexClip(bl.pts, C), okR = R.length >= 3 && Math.abs(polyArea(R)) > 5;
      if (okR && b.voids) { b.voids.push(R); b.voidVer = (b.voidVer || 0) + 1; if (b.voids.length > VOID_MAX) b.voids.shift(); }               // the hole shows what is behind the planking
      if (want && ci < want && okR) removed.push({ pts: R.map((q) => worldOf(b, q[0], q[1])), mat: bl.mat, wood: bl.wood, tex: bl.tex, tint: bl.tint });
      const pcs = carvePolys([{ pts: bl.pts, inner: bl.inner }], C, 8);
      bl.alive = false; gone.add(bl); b.dirty = true;
      let kept = 0;
      for (const q of pcs) {
        const area = Math.abs(polyArea(q.pts)), g = polyCentroid(q.pts), mh = bl.maxHp * area / Math.max(1, bl.area);       // strength per area stays the same, so does the damage the block had taken
        const nb = { pts: q.pts, mat: bl.mat, wood: bl.wood, tex: bl.tex, tint: bl.tint, inner: q.inner, fresh: q.fresh, src: bl.src, grp: bl.grp, area, gx: g[0], gy: g[1], io: polyInertiaO(q.pts), hp: mh * clamp(bl.hp / bl.maxHp, 0, 1), maxHp: mh, alive: true };
        b.blocks.push(nb); fresh.push(nb);
        kept += mh;
      }
      b.maxHp -= Math.max(0, bl.maxHp - kept);                 // the wood that is gone no longer counts towards the ship's strength
    }
  });
  if (!gone.size) return removed;
  const inC = (x, y) => Cs.some((C) => pointInPolyAny(C, x, y)), reh = (x, y) => hostBlock(b.blocks, x, y) || DEAD_HOST;
  for (const cn of b.cannons) if (cn.alive && gone.has(cn.host)) { if (inC(cn.mx, cn.my)) cannonBreak(b, cn); else cn.host = reh(cn.mx, cn.my); }
  for (const k of b.masts) if (k.alive && gone.has(k.host)) { if (inC(k.x, k.y)) mastBreak(b, k); else k.host = reh(k.x, k.y); }
  for (const w of b.windows) if (gone.has(w.host)) w.host = inC(w.x, w.y) ? DEAD_HOST : reh(w.x, w.y);
  for (const r of b.rails) for (const pl of r.pillars) if (gone.has(pl.host)) pl.host = inC(pl.x, pl.y) ? DEAD_HOST : reh(pl.x, pl.y);
  if (b.paint.length < 500) {                // paint on the hull is cut with it
    let np = b.paint;
    for (const C of Cs) {
      const nx = [];
      for (const pn of np) {
        const g = polyCentroid(pn.pts), parts = convexPartsNC(pn.pts).map((c) => ({ pts: c.pts, inner: c.inner }));
        if (!parts.some((q) => satGap(q.pts, C) < -0.5)) { if (gone.has(pn.host)) pn.host = reh(g[0], g[1]); nx.push(pn); continue; }
        for (const q of carvePolys(parts, C, 6)) { const gg = polyCentroid(q.pts); nx.push(Object.assign({}, pn, { pts: q.pts, inner: q.inner, fresh: q.fresh, host: reh(gg[0], gg[1]) })); }
      }
      np = nx;
    }
    b.paint = np;
  }
  if (b.idz) cutInterior(b, Cs);
  if (b.leaks) leakFromCut(b, Cs[0]);
  if (fresh.length) markSeams(b, fresh);
  b.links = null; b.linkCheck = true; b.rigDirty = true; b.bpCache = {};
  const f = hullFrac(b);
  if (!b.sunk && !b.debris && (f < (b.team === 0 ? 0.2 : 0.35) || !b.blocks.some((k) => k.alive))) sinkBody(b);
  return removed;
}
function woodChips(removed, hx, hy, dx, dy, vl, depth, heavy, fast) {      // the wood that was cut out of the hull IS the splinters: it breaks into fragments that fly (or drop) out of the hole
  S.spl = S.spl || [];
  const grain = Math.atan2(dy, dx), nx = -dy, ny = dx;
  for (const R of removed) {
    const tw = R.mat === "oak" ? timberOf(R.wood) : null, fxw = tw ? tw.fx : NO_FX, sm = tw ? tw.sm : 0.8;          // each timber splinters its own way (splinter_modifier + special attributes)
    const col = tw ? tw.col : (MATS[R.mat] || MATS.oak).col, area = Math.abs(polyArea(R.pts)), cf = (0.25 + sm) / 1.05 * (fxw.compress ? 0.5 : 1) * (fxw.shatter ? 2.2 : 1) * (fxw.strings ? 1.6 : 1);
    const target = (10 + 80 * heavy) * (fxw.shatter ? 0.45 : fxw.strings ? 0.5 : 1);
    const frags = fragmentPoly(R.pts, clamp(Math.round(area / target * clamp(fast, 0.3, 1.3) * cf), sm < 0.05 ? 0 : fxw.shatter ? 3 : fxw.strings ? 2 : 1, 18), grain, fxw.spear ? 0.12 : fxw.strings ? 0.08 : fxw.shatter ? 0.9 : 0.5);          // slower ball: fewer cuts; heavy: bigger pieces; spears and fibre strings run long along the grain, ebony shatters
    for (const f of frags) {
      if (S.spl.length >= SPL_MAX) return;
      if (cf < 1 && Math.random() > cf + 0.12) continue;                    // a wood that does not splinter sheds few chips
      const c = polyCentroid(f), along = (c[0] - hx) * dx + (c[1] - hy) * dy, off = (c[0] - hx) * nx + (c[1] - hy) * ny, sg = off >= 0 ? 1 : -1;
      const out = depth > 0 && along > depth * 0.55;           // the far side of the tunnel: the wood is pushed on, out of the exit hole
      let sp = vl * (0.1 + 0.28 * Math.random()) * (1 - 0.7 * heavy) * (fxw.shatter ? 1.5 : fxw.strings ? 0.5 : 1); if (Math.random() < 0.1 + 0.2 * heavy) sp = Math.max(sp, vl * 0.3);
      sp = Math.min(sp, 650);
      const vx = out ? dx * 0.85 + nx * sg * 0.5 * Math.random() : -dx * 0.45 + nx * sg * (0.5 + Math.random() * 0.7), vy = out ? dy * 0.85 + ny * sg * 0.5 * Math.random() : -dy * 0.45 + ny * sg * (0.5 + Math.random() * 0.7);
      const vm = Math.hypot(vx, vy) || 1;
      S.spl.push({ poly: f.map((q) => [q[0] - c[0], q[1] - c[1]]), x: c[0], y: c[1], vx: vx / vm * sp, vy: vy / vm * sp - 30, rot: 0, w: (Math.random() - 0.5) * (10 - 7 * heavy), t: 0, life: 1.1 + Math.random() * 1.2, col: col.join(";"), edge: col.map((v) => Math.round(Math.min(255, v * 1.45))).join(";"), delay: Math.max(0, along) / Math.max(200, vl) });
    }
  }
}
function lumpsAround(cx, cy, rx, ry, ang, n) {       // small overlapping bites on the rim of a hole: the outline stops being one smooth convex shape and becomes bumpy and irregular (concave)
  const out = [], c = Math.cos(ang), s = Math.sin(ang);
  for (let i = 0; i < n; i++) {
    const t = Math.random() * 6.2832, k = 0.7 + Math.random() * 0.55, lr = Math.max(2.2, Math.min(rx, ry) * (0.14 + 0.3 * Math.random() * Math.random() * 1.6));
    const x = Math.cos(t) * rx * k, y = Math.sin(t) * ry * k;
    out.push(jaggedBlob(cx + x * c - y * s, cy + x * s + y * c, lr * (1 + 0.5 * Math.random()), lr, Math.random() * 6.2832, 5 + ((Math.random() * 3) | 0), 0.32));
  }
  return out;
}
function raggedShapes(cx, cy, rx, ry, ang, nl) { return [jaggedBlob(cx, cy, rx, ry, ang, 14, 0.16)].concat(lumpsAround(cx, cy, rx, ry, ang, nl)); }
function punch(b, hit, ball, vbx, vby, dmg) {       // dmg = the force of the hit. The ball tears a flared, ragged dent into the hull and, if it has force left, a tunnel to the other side; the wood it removes flies as splinters
  const bl = hit.bl; if (!bl || !bl.alive) return;
  const bore = ball.r || 8, vl = Math.hypot(vbx, vby) || 1, dx = vbx / vl, dy = vby / vl, ang = Math.atan2(dy, dx);
  const heavy = clamp(dmg / 120 + (bore - 8) / 12, 0, 1);                 // a heavy ball bends the wood more and breaks it into big pieces
  const fast = clamp(vl / 1000, 0.15, 1.5);                               // the slower it goes, the fewer splinters it makes
  const tough = clamp(bl.maxHp / Math.max(1, bl.area / 1000 * (bl.mat === "oak" ? MATS.oak.hp : MATS[bl.mat].hp)), 0.5, 60), fxb = woodFx(bl);           // strong (armoured) wood is dented less
  const nxr = -dy, nyr = dx;                                              // how much hull there is across the shot: a ball against a thin frigate hull is huge, against a galleon's wall it is small
  let chord = 0; for (const sg of [1, -1]) for (let t = sg > 0 ? 0 : 3; t <= 420; t += 3) { const L = localOf(b, hit.px + nxr * t * sg, hit.py + nyr * t * sg); if (!b.blocks.some((x) => x.alive && pointInPolyAny(x.pts, L[0], L[1]))) break; chord += 3; }
  chord = Math.max(chord, 16) * (b.thick || 1);                         // thick planking: the ball is small against it
  const xd = dmg / 60, big = 0.12 * clamp(xd, 0, 2.5) + 0.4 * Math.sqrt(Math.max(0, xd - 2.5)), rE0 = bore * (0.72 + Math.min(big, 2.2)) * (1 + 0.15 * heavy) / Math.sqrt(tough) * (fxb.compress ? 0.85 : 1);            // the very big shot (Basilisk, Jaivana, Rodman) keep opening a bigger hole above the old cap
  let rE = rE0 * (0.7 + 3.0 * clamp(2 * rE0 / chord - 0.1, 0, 0.9));
  if (2 * rE > 0.7 * chord) rE = Math.max(rE, chord * 0.62);            // a ball as big as the hull is deep takes the whole cross-section: the ship breaks in half
  let budget = dmg / 12 * 10 / tough / (fxb.crush || 1), S0 = null, inside = false, through = false, depth = 0;
  for (let t = 0; t <= 260; t += 2) {
    const q = [hit.px + dx * t, hit.py + dy * t], L = localOf(b, q[0], q[1]);
    const m = b.blocks.find((x) => x.alive && pointInPolyAny(x.pts, L[0], L[1]));
    if (m) { inside = true; S0 = q; depth = t; budget -= 2 * (RESIST[m.mat] || 1); if (budget <= 0) break; }
    else if (inside) { through = true; break; }
    else if (t > 8) break;
  }
  const E = [hit.px + dx * rE * 0.3, hit.py + dy * rE * 0.3];
  let C = jaggedBlob(E[0], E[1], rE * 1.0, rE * 0.85, ang, 14, 0.12), T2 = null, rS2 = 0;
  if (S0 && depth > rE * 0.8) {
    const rS = through ? rE * 1.05 : Math.max(bore * 0.4, rE * 0.4), T = through ? [S0[0] + dx * 3, S0[1] + dy * 3] : S0;
    C = convexHull(C.concat(jaggedBlob(T[0], T[1], rS * 1.1, rS, ang, 14, 0.18))); T2 = T; rS2 = rS;
  }
  const shapes = [C], cc = polyCentroid(C), nL = b.blocks.length < 150 ? clamp(Math.round((5 + rE / 4) / Math.sqrt(Math.max(1, tough)) * (fxb.crack || 1)), 3, 13) : 3;
  for (const L of lumpsAround(E[0], E[1], rE * 1.0, rE * 0.85, ang, nL)) shapes.push(L);
  if (T2) {                                                                // the tunnel walls are rough too: bites along the bore and round its far end
    for (const L of lumpsAround(T2[0], T2[1], rS2 * 1.1, rS2, ang, Math.ceil(nL * 0.6))) shapes.push(L);
    const nT = Math.ceil(nL * 0.5), px = -dy, py = dx;
    for (let i = 0; i < nT; i++) { const t = Math.random(), sg = Math.random() < 0.5 ? -1 : 1, lr = Math.max(2.2, rS2 * (0.18 + 0.28 * Math.random()));
      shapes.push(jaggedBlob(E[0] + (T2[0] - E[0]) * t + px * sg * rS2 * (0.75 + 0.35 * Math.random()), E[1] + (T2[1] - E[1]) * t + py * sg * rS2 * (0.75 + 0.35 * Math.random()), lr * 1.3, lr, Math.random() * 6.2832, 6, 0.3)); }
  }
  const nLump = shapes.length;
  if (b.blocks.length < 200) {                                           // ragged rim: narrow slits radiating from the hole leave long teeth of wood standing (they break off by themselves when thin)
    const nN = clamp(Math.round((1 + rE / 10) * (through ? 1.3 : 1) * (1 - 0.4 * heavy) / Math.sqrt(tough) * (fxb.crack || 1)), 0, 4);
    for (let i = 0; i < nN; i++) {
      const a = Math.random() * 6.2832, ux = Math.cos(a), uy = Math.sin(a);
      let best = C[0], bd = -1e9; for (const q of C) { const d = (q[0] - cc[0]) * ux + (q[1] - cc[1]) * uy; if (d > bd) { bd = d; best = q; } }
      const L = rE * (0.2 + 0.4 * Math.random()), w = rE * (0.05 + 0.05 * Math.random()), px = -uy, py = ux;
      shapes.push([[best[0] - ux * 0.2 * rE + px * w, best[1] - uy * 0.2 * rE + py * w], [best[0] + ux * L, best[1] + uy * L], [best[0] - ux * 0.2 * rE - px * w, best[1] - uy * 0.2 * rE - py * w]]);
    }
  }
  const removed = carveHull(b, shapes, nLump);
  woodChips(removed, hit.px, hit.py, dx, dy, vl, depth, heavy, fast);
}
