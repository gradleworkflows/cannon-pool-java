// ================= INSIDE (at sea): recoil, falling guns, broken decks and beams, leaks and flooding =================
// The design's interior (decks, beams) lives in b.idz in ship-local coordinates; pieces that are shot away or broken are removed from it,
// and every gun asks interior.js (gunSupport) whether it is still held. Holes in the hull that reach through the planking leak when they are under water.

const LEAK_MAX = 24, VOID_MAX = 160, PLANK_PX = 12;
const LEAK_K = 1.0e-6;                               // a hole of radius 20 px, 40 px under the surface, fills 80% of the ship's reserve in about two minutes
function initInside(b, design) {
  b.voids = []; b.leaks = []; b.water = 0; b.wAcc = 0; b.leakT = 0; b.wetLeaks = 0;
  let A = 0, yLo = 1e9, yHi = -1e9, sx = 0;
  for (const bl of b.blocks) { A += bl.area; sx += bl.gx * bl.area; for (const p of bl.pts) { yLo = Math.min(yLo, p[1]); yHi = Math.max(yHi, p[1]); } }
  b.wx = A > 0 ? sx / A : 0; b.wy = yLo + 0.72 * (yHi - yLo);
  b.wres = Math.max(0.06 * A * A2M * RHO, A * A2M * RHO - b.M);            // the reserve buoyancy: the water that makes the ship neutral
  b.sil = design.blocks; b.outline = hullEdges(design.blocks).map((e) => [e.p, e.q]);          // the skin of the hull
  if ((design.mounts && design.mounts.length) || (design.decks && design.decks.length) || (design.beams && design.beams.length)) {
    b.idz = { idzRun: true, blocks: design.blocks, mounts: design.mounts || [], thick: design.thick, bands: design.bands || [],
      decks: (design.decks || []).map((D) => JSON.parse(JSON.stringify(D))), beams: (design.beams || []).map((B) => ({ a: B.a.slice(), b: B.b.slice(), t: B.t, w: B.w })) };
    b.intDirty = true;
  }
}
const outlineDist = (b, x, y) => { let d = 1e9; for (const e of b.outline) { const r = distSeg(x, y, e[0], e[1]).d; if (r < d) d = r; } return d; };

// ---- guns that are not held fall; a gun whose support is overloaded by one shot breaks the weakest part of it, the load goes elsewhere, and if that does not hold either the gun falls
function checkGuns(b) {
  const z = b.idz; if (!z) return;
  b.cannons.forEach((cn, i) => {
    if (!cn.alive) return;
    const s = gunSupport(z, i);
    if (s.kind === "none" || s.staticRatio > 1) cannonFall(b, cn, "unsupported");
  });
}
function wearPart(z, w, amt) {
  if (!w) return;
  if (w.k === "beam" && z.beams[w.i]) z.beams[w.i].wear = Math.min(0.85, (z.beams[w.i].wear || 0) + amt);
  else if (w.k === "deck" && z.decks[w.i]) z.decks[w.i].wear = Math.min(0.85, (z.decks[w.i].wear || 0) + amt);
}
function breakPart(b, s) {                          // the weakest part of the structure gives way; returns false when what gave way is the hull itself under the gun
  const z = b.idz, w = s.weak, M = s.M; if (!w) return false;
  const at = (n) => worldOf(b, M.nodes[n].x, M.nodes[n].y);
  if (w.k === "beam" && z.beams[w.i]) { const m = M.mem[w.mem], p = m ? at(m.n0) : worldOf(b, z.beams[w.i].a[0], z.beams[w.i].a[1]); z.beams.splice(w.i, 1); fx(p[0], p[1], 0.6, 0.25, "210;170;110"); if (b.player) say("A beam under the guns snapped!"); return true; }
  if (w.k === "deck" && z.decks[w.i]) {
    const m = M.mem[w.mem], D = z.decks[w.i]; if (!m) return false;
    const xa = Math.min(M.nodes[m.n0].x, M.nodes[m.n1].x) - 3, xb = Math.max(M.nodes[m.n0].x, M.nodes[m.n1].x) + 3, p = at(m.n0);
    const nd = [];
    if (xa - D.x0 >= 8) nd.push(Object.assign({}, D, { x1: xa, full: false }));
    if (D.x1 - xb >= 8) nd.push(Object.assign({}, D, { x0: xb, full: false }));
    z.decks.splice(w.i, 1, ...nd); fx(p[0], p[1], 0.7, 0.25, "210;170;110"); if (b.player) say("A deck cracked under the recoil!"); return true;
  }
  if ((w.k === "floor" || w.k === "wall") && w.i >= 0) {                  // a support is pushed through the hull: whatever stood on that spot is torn loose
    let ch = false;
    const nx = M.nodes[w.i], p = at(w.i);
    for (const m of M.mem) if ((m.n0 === w.i || m.n1 === w.i) && m.k === "beam") { const B = z.beams[m.src]; if (B) { B.dead = true; ch = true; } }
    z.beams = z.beams.filter((B) => !B.dead);
    for (const m of M.mem) if ((m.n0 === w.i || m.n1 === w.i) && m.k === "deck") { const D = z.decks[m.src]; if (D) { if (Math.abs(D.x0 - nx.x) < Math.abs(D.x1 - nx.x)) D.x0 += 14; else D.x1 -= 14; D.full = false; ch = true; } }
    z.decks = z.decks.filter((D) => D.x1 - D.x0 >= 8);
    if (ch) { fx(p[0], p[1], 0.7, 0.25, "210;170;110"); if (b.player) say("The hull gave way under a support!"); }
    return ch;
  }
  return false;
}
function recoilCheck(b, cn) {
  const z = b.idz; if (!z) return;
  const i = b.cannons.indexOf(cn); if (i < 0 || !cn.alive) return;
  for (let it = 0; it < 6; it++) {
    const s = gunShot(z, i, cn.aim);
    if (s.kind === "none") break;
    if (s.ratio <= 1) {
      if (s.ratio > 0.8) { wearPart(z, s.weak, (s.ratio - 0.8) * 0.12); if (b.player && s.ratio > 0.92 && (!b.groanT || S.t - b.groanT > 6)) { b.groanT = S.t; say("The supports groan under the recoil of the " + CANNONS[cn.type].name.toLowerCase() + "!"); } }
      if (it > 0) b.intDirty = true;
      return;
    }
    if (!breakPart(b, s)) break;
    b.intDirty = true;
  }
  cannonFall(b, cn, "recoil");
}
function cannonFall(b, cn, why) {
  if (!cn.alive) return;
  const t = CANNONS[cn.type], z = b.idz, W = gunWeight(t), x = cn.mx, y0 = cn.my;
  cn.alive = false; b.dirty = true;
  const base = worldOf(b, x, y0);
  fx(base[0], base[1], 0.9, 0.3, "255;200;120");
  const idx = z ? z.decks.map((D, i) => i).filter((i) => deckAt(z.decks[i], x) && dkTop(z.decks[i], x) > y0 - 5).sort((a, c) => dkTop(z.decks[a], x) - dkTop(z.decks[c], x)) : [];
  const caps = idx.map((i) => structProbe(z, x, dkC(z.decks[i], x), 1).cap);          // what each deck (with everything under it) takes at that spot
  const hw0 = Math.max(9, t.wid * 0.9 + Math.sqrt(W) * 0.3);
  let mult = 1, fall = 0, lastY = y0, cuts = [], stopped = false, hw = hw0;
  if (z && cn.band === undefined) {                                     // a gun on the open deck goes through the planking first
    const bl = cn.host; hw = hw0;
    for (const sh of raggedShapes(base[0], base[1], hw0 * 0.9, hw0 * 0.7, Math.PI / 2, 4)) carveHull(b, sh);
  }
  idx.forEach((i, k) => {
    if (stopped) return;
    const D = z.decks[i]; fall += Math.max(0, dkTop(D, x) - lastY);
    const imp = W * (1 + fall / 25) * mult, forced = k === 0 && why === "recoil" && cn.band !== undefined && false;
    if (forced || imp > caps[k]) {
      const wide = hw0 * clamp(Math.sqrt(imp / Math.max(1, caps[k])), 1, 2.2);
      cuts.push([i, x - wide, x + wide]); hw = Math.max(hw, wide);
      const p = worldOf(b, x, dkTop(D, x)); fx(p[0], p[1], 0.6, 0.25, "200;160;100");
      mult *= 0.72; fall = 0; lastY = dkTop(D, x) + dkT(D, x);
    } else { stopped = true; const p = worldOf(b, x, dkTop(D, x)); fx(p[0], p[1], 0.4, 0.2, "200;160;100"); }
  });
  if (z && cuts.length) {
    const nd = [];
    z.decks.forEach((D, i) => {
      const c = cuts.find((q) => q[0] === i);
      if (!c) { nd.push(D); return; }
      if (c[1] - D.x0 >= 8) nd.push(Object.assign({}, D, { x1: Math.min(D.x1, c[1]), full: false }));
      if (D.x1 - c[2] >= 8) nd.push(Object.assign({}, D, { x0: Math.max(D.x0, c[2]), full: false }));
    });
    z.decks = nd;
  }
  let bottom = null;
  if (!stopped && z) {
    const col = hullColumn(z, x);
    if (col) {
      const plank = PLANK_PX * (b.thick || 1), by = col[1], p = worldOf(b, x, by - Math.min(plank * 1.1, 22)), imp = W * (1 + fall / 25) * mult;
      bottom = p;
      const bl = hostBlock(b.blocks.filter((k) => k.alive), x, by - 3) || b.blocks.find((k) => k.alive && pointInPolyAny(k.pts, x, by - 3));
      if (bl) punch(b, { bl, px: p[0], py: p[1] }, { r: clamp(5 + Math.sqrt(W) * 0.5, 8, 34) }, 0, 520, clamp(imp * 0.35, 30, 520));
      if (b.player) say("The " + t.name.toLowerCase() + " crashed through the ship's bottom!");
    }
  } else if (b.player) say(cuts.length ? "The " + t.name.toLowerCase() + " broke through " + cuts.length + (cuts.length > 1 ? " decks!" : " deck!") : "The " + t.name.toLowerCase() + " fell from its mounting!");
  if (z) {                                                               // the posts under the falling gun go with it
    const reach = hw + 4;
    z.beams = z.beams.filter((B) => { const tp = beamTop(B); return !(Math.abs(tp[0] - x) < reach && beamBot(B)[1] > y0 && Math.abs(B.b[0] - x) < reach); });
  }
  const dbg = bottom || base, dx = Math.cos(cn.aim * rad), dy = Math.sin(cn.aim * rad), w = t.wid / 2;
  spawnDebris(b, [{ pts: [[dbg[0] - 6, dbg[1] - w], [dbg[0] + t.len * 0.8, dbg[1] - w + 1], [dbg[0] + t.len * 0.8, dbg[1] + w - 1], [dbg[0] - 6, dbg[1] + w]], mat: "metal" }], dbg, 14, 0.3);
  if (z) b.intDirty = true;
}

// ---- what a hole does to the interior: decks and beams that lie inside the cut are gone ----
function cutInterior(b, Cs) {
  const z = b.idz; if (!z || (!z.decks.length && !z.beams.length)) return;
  const inC = (x, y) => Cs.some((C) => pointInPolyAny(C, x, y));
  let ch = false;
  const nd = [];
  for (const D of z.decks) {
    const runs = []; let cur = null;
    for (let x = D.x0; x <= D.x1 + 2.9; x += 3) {
      const xx = Math.min(x, D.x1), cut = inC(xx, dkC(D, xx)) || inC(xx, dkTop(D, xx) + 1);
      if (!cut) { if (!cur) { cur = [xx, xx]; runs.push(cur); } else cur[1] = xx; } else cur = null;
    }
    if (runs.length === 1 && runs[0][0] <= D.x0 + 0.1 && runs[0][1] >= D.x1 - 0.1) { nd.push(D); continue; }
    ch = true;
    for (const r of runs) if (r[1] - r[0] >= 8) nd.push(Object.assign({}, D, { x0: r[0], x1: r[1], full: false }));
  }
  const nb = z.beams.filter((B) => {
    const n = Math.max(3, Math.ceil(beamLen(B) / 4));
    for (let i = 0; i <= n; i++) if (inC(B.a[0] + (B.b[0] - B.a[0]) * i / n, B.a[1] + (B.b[1] - B.a[1]) * i / n)) { ch = true; return false; }
    return true;
  });
  if (ch) { z.decks = nd; z.beams = nb; b.intDirty = true; }
}

// ---- leaks ----
function addLeak(b, wx, wy, r) {
  const L = localOf(b, wx, wy), A = Math.PI * r * r;
  for (const l of b.leaks) if (Math.hypot(l.x - L[0], l.y - L[1]) < Math.max(l.r, r) * 0.9) { l.A = Math.min(3500, l.A + A * 0.6); l.r = Math.sqrt(l.A / Math.PI); return; }
  if (b.leaks.length >= LEAK_MAX) return;
  b.leaks.push({ x: L[0], y: L[1], A, r });
}
function leakFromCut(b, C) {               // C = local polygon of the main cut: if it reaches deeper than the planking, it is a hole through the skin
  if (!b.outline || !b.outline.length || C.length < 3) return;
  const A = Math.abs(polyArea(C)); if (A < 90) return;
  const T = PLANK_PX * (b.thick || 1);
  let depth = 0, near = null, nd = 1e9;
  for (const v of C) {
    const d = outlineDist(b, v[0], v[1]);
    if (d < nd) { nd = d; near = v; }
    if (d > depth && b.sil.some((bl) => pointInPolyAny(bl.pts, v[0], v[1]))) depth = d;
  }
  if (depth < T || !near) return;
  const w = worldOf(b, near[0], near[1]);
  addLeak(b, w[0], w[1], clamp(Math.sqrt(A / Math.PI) * 0.75, 3, 26));
}
function updateInside(b, dt) {
  if (b.intDirty) { b.intDirty = false; checkGuns(b); }
  if (!b.leaks || !b.leaks.length) return;
  b.leakT += dt;
  if (b.leakT > 1.5) {                                                   // a hole whose wood has broken away with a piece of the ship no longer counts
    b.leakT = 0;
    b.leaks = b.leaks.filter((l) => b.blocks.some((bl) => bl.alive && ptNearPoly(bl.pts, l.x, l.y, 40)));
  }
  let inflow = 0, wet = 0;
  for (const l of b.leaks) {
    const P = worldOf(b, l.x, l.y), d = P[1] - surfaceY(P[0]);
    if (d <= 0) continue;
    wet++; inflow += LEAK_K * 314 * Math.pow(l.A / 314, 0.8) * Math.sqrt(d + 6);
    if (Math.random() < dt * 2) fx(P[0], P[1], 0.15, 0.12, "190;225;245");
  }
  b.wetLeaks = wet;
  if (inflow > 0) {
    const dw = b.wres * inflow * dt;
    b.water = Math.min(b.wres * 1.25, b.water + dw); b.wAcc += dw;
    if (b.wAcc > 0.004 * b.wres) { b.wAcc = 0; b.dirty = true; }
    if (!b.sunk && !b.debris && b.water > b.wres * 1.1) sinkBody(b);
  }
}

// ---- drawing: what lies behind the planking shows through the holes ----
// The silhouette = where the hull was, MINUS every piece that is gone for good (broken off, destroyed). Holes shot into the planking stay inside it (that is what shows the inside);
// but nothing is drawn where the hull has gone, so no dark patch or deck is ever left floating in the air.
function silParts(b) { return b.silParts || (b.silParts = expandBlocks(b.sil || [])); }
function silDrop(b, blocks) {
  if (!b.sil) return;                                                   // wreckage bodies have no inside
  let parts = silParts(b);
  for (const bl of blocks) {
    const C = bl.pts, nx = [];
    for (const pt of parts) {
      if (satGap(pt.pts, C) >= -0.5) { nx.push(pt); continue; }
      for (const q of carvePolys([{ pts: pt.pts, inner: pt.inner }], C, 6)) nx.push(Object.assign({}, pt, { pts: q.pts, inner: q.inner }));
    }
    parts = nx;
  }
  b.silParts = parts; b.silVer = (b.silVer || 0) + 1; b.innerKey = null;
  if (b.idz) cutInterior(b, blocks.map((bl) => bl.pts));                    // decks and beams that stood in the lost piece go with it
}
const bboxOf = (P) => { let x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (const p of P) { if (p[0] < x0) x0 = p[0]; if (p[0] > x1) x1 = p[0]; if (p[1] < y0) y0 = p[1]; if (p[1] > y1) y1 = p[1]; } return [x0, y0, x1, y1]; };
function innerPolys(b) {                                                    // the dark patches seen through holes, worked out again only when a hole / the silhouette / the standing hull changed
  const parts = silParts(b), key = (b.voidVer || 0) + "|" + b.voids.length + "|" + (b.silVer || 0) + "|" + b.blocks.length + "|" + b.blocks.reduce((n, bl) => n + (bl.alive ? 1 : 0), 0);
  if (b.innerKey === key && b.inner) return b.inner;
  const st = b.blocks.filter((bl) => bl.alive).map((bl) => ({ P: bl.pts, bb: bboxOf(bl.pts) }));
  b.voids = b.voids.filter((R) => { const q = bboxOf(R); return st.some((s) => s.bb[0] < q[2] + 5 && s.bb[2] > q[0] - 5 && s.bb[1] < q[3] + 5 && s.bb[3] > q[1] - 5 && satGap(R, s.P) < 5); });          // a hole that touches no standing hull any more is gone with it
  const out = [];
  for (const R of b.voids) for (const pt of parts) {
    const C = clipConvex(R, pt.pts); if (C.length < 3 || Math.abs(polyArea(C)) < 1) continue;
    const q = bboxOf(C); if (!st.some((s) => s.bb[0] < q[2] + 12 && s.bb[2] > q[0] - 12 && s.bb[1] < q[3] + 12 && s.bb[3] > q[1] - 12 && satGap(C, s.P) < 12)) continue;          // a bit of a hole with no standing hull within 12 px is not drawn
    out.push({ C, c: polyCentroid(C) });
  }
  b.inner = out; b.innerKey = (b.voidVer || 0) + "|" + b.voids.length + "|" + (b.silVer || 0) + "|" + b.blocks.length + "|" + st.length;
  return out;
}
function drawInnards(dr, b, tf, a) {
  if (!b.voids || !b.voids.length) return;
  // a hole shows the inside of the ship: warm shadowed planking, darker toward the middle (never flat black), and only where the hull really was
  const LAY = [[1, "96;70;46"], [0.78, "78;56;38"], [0.55, "60;43;30"]];
  for (const { C, c } of innerPolys(b)) for (const [k, col] of LAY) gPoly(dr, k === 1 ? C : C.map((p) => [c[0] + (p[0] - c[0]) * k, c[1] + (p[1] - c[1]) * k]), col, a, tf);
  if (b.voids.length) drawInterior(dr, b.idz ? b.idz.decks : [], b.idz ? b.idz.beams : [], tf, a, silParts(b));
}
function drawInterior(dr, decks, beams, tf, a, parts, hot) {            // parts = the convex pieces of the hull: a deck is cut to the shape of the hull, like a side band. hot = { deck: [], beam: [] } stress 0..1+ to colour
  const sc = (u) => (u === undefined ? null : u < 0.5 ? "70;190;110" : u < 0.8 ? "230;200;70" : u < 1 ? "245;140;50" : "240;60;50");
  (beams || []).forEach((B, bi) => {            // one shape per beam (a stress line only in the heat view): this runs for a hundred beams every frame
    const m = structOf(B.w), l = beamLen(B); if (l < 1) return;
    const dx = (B.b[0] - B.a[0]) / l, dy = (B.b[1] - B.a[1]) / l, nx = -dy * B.t / 2, ny = dx * B.t / 2, hc = hot ? sc(hot.beam[bi]) : null;
    gPoly(dr, [[B.a[0] + nx, B.a[1] + ny], [B.b[0] + nx, B.b[1] + ny], [B.b[0] - nx, B.b[1] - ny], [B.a[0] - nx, B.a[1] - ny]], rgb(m.col, 0.85), a, tf);
    if (hc) gLine(dr, B.a[0], B.a[1], B.b[0], B.b[1], Math.max(2, B.t * 0.3), hc, Math.round(a * 0.8), tf);
  });
  (decks || []).forEach((D, di) => {
    const m = structOf(D.w), hc = hot ? sc(hot.deck[di]) : null, strip = dkStrip(D, D.x0, D.x1, dkShaped(D) ? 9 : 400);
    if (parts && parts.length) { for (const pt of parts) { const R = clipConvex(strip, pt.pts); if (R.length >= 3 && Math.abs(polyArea(R)) > 1) gPoly(dr, R, rgb(m.col, 0.95), a, tf); } } else gPoly(dr, strip, rgb(m.col, 0.95), a, tf);
    const n = strip.length / 2, top = strip.slice(0, n), bot = strip.slice(n).reverse();
    gRibbon(dr, top.map((p) => [p[0], p[1] + 0.5]), 1.4, rgb(m.col, 1.35), a, tf);            // each edge is a single ribbon, not a quad per segment
    gRibbon(dr, bot, 1.2, hc || rgb(m.col, 0.45), a, tf);
    if (hc) gRibbon(dr, top.map((p, i) => [p[0], (p[1] + bot[i][1]) / 2]), 2, hc, Math.round(a * 0.7), tf);
  });
}
