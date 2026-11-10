// ================= BODY: ships as rigid bodies made of polygon blocks, buoyancy by submerged area =================
// Everything is in px, seconds, kg (kg per m^2 in this 2D world; 100 px = 1 m). y points down, angle in radians.
function makeBody(design, team) {
  design = pruneDesign(design);
  if (design.decks || design.beams) { design = cloneDesign(design); pruneInterior(design); }                                 // whatever hangs in the air (paint, masts, rails, ropes) falls off before the voyage
  const broken = designProblems(design).disconnected;           // hull pieces that do not touch: the ship cannot hold together
  const b = {
    team, blocks: [], cannons: [], x: 0, y: 0, ang: 0, vx: 0, vy: 0, w: 0, cx: 0, cy: 0, M: 1, I: 1,
    sunk: false, sinkT: 0, under: 0, lift: 1, age: 0, maxHp: 0, debris: false, dead: false, ai: { cd: 0, hold: 600 },
    facing: team === 1 ? -1 : 1, masts: [], bands: JSON.parse(JSON.stringify(design.bands || [])), windows: [],
  };
  b.thick = hullThick(design);
  let yLo = 1e9, yHi = -1e9; for (const bl of design.blocks) for (const p of bl.pts) { yLo = Math.min(yLo, p[1]); yHi = Math.max(yHi, p[1]); }
  const dryLine = yLo + 0.55 * (yHi - yLo);                                  // above this the planks stay dry: Beech rots and Mangrove warps out of the water
  for (const bl of expandBlocks(design.blocks)) {
    const pts = normalizePoly(bl.pts.map((p) => [p[0], p[1]])), area = Math.abs(polyArea(pts)), g = polyCentroid(pts);
    const fxw = woodFx(bl), dry = fxw.wetOnly && g[1] + 0 < dryLine - 0 ? fxw.wetOnly : 1;
    const hp = broken ? 1 : (area / 1000) * matOf(bl).hp * hullThick(design) * dry;                    // thicker planking = stronger hull
    b.blocks.push({ pts, mat: bl.mat, wood: bl.wood, tex: bl.tex, cl: bl.cl, tint: bl.tint, inner: bl.inner, src: bl.src, area, gx: g[0], gy: g[1], io: polyInertiaO(pts), hp, maxHp: hp, alive: true });
    b.maxHp += hp;
  }
  for (const m of design.mounts) {
    const t = CANNONS[m.type];
    b.cannons.push({ mx: m.x, my: m.y, type: m.type, band: m.band, host: hostBlock(b.blocks, m.x, m.y), hp: t.hp, maxHp: t.hp, cd: 0, aim: team === 0 ? -45 : -135, alive: true });
  }
  b.batts = (design.batts || []).map((r) => ({ x0: r.x0, y0: r.y0, x1: r.x1, y1: r.y1, dmg: 0, hole: false, hp: Math.max(30, battArea(r) / 20) }));      // ammo stores: they only matter at sea (hits, leaks)
  b.battT = 0;
  b.paint = (design.paint || []).map((p) => { const g = polyCentroid(p.pts); return { pts: p.pts.map((q) => [q[0], q[1]]), mat: p.mat || "oak", tex: p.tex === undefined ? -1 : p.tex, tint: p.tint, z: p.z === 0 ? 0 : 1, host: hostBlock(b.blocks, g[0], g[1]) }; });      // decoration only: no mass, no hits
  b.rails = railsBuild(design).map((r) => { r.pillars.forEach((p) => { p.host = hostBlock(b.blocks, p.x, p.y); }); return r; });      // decoration only: a pillar goes with the block it stands on
  for (const w of design.windows || []) b.windows.push({ x: w.x, y: w.y, w: w.w, h: w.h, s: w.s, fl: !!w.fl, host: hostBlock(b.blocks, w.x, w.y) });
  for (const k of design.masts || []) {
    b.masts.push(Object.assign(JSON.parse(JSON.stringify(k)), { x: k.x, y: k.y, h: k.h, rig: k.rig, tiers: k.tiers || 1, alive: true, hp: mastHp(k), maxHp: mastHp(k), pw: k.pw || 7, sw: k.sw || 1, ss: k.ss ? k.ss.slice() : undefined, sx: k.sx ? k.sx.slice() : undefined, flip: !!k.flip, ys: k.ys ? k.ys.slice() : undefined, sv: k.sv ? k.sv.slice() : undefined, so: k.so ? k.so.slice() : undefined, rg: k.rg || 1, phi: 0, om: 0, rust: 1 + 0.3 * Math.sin(k.x * 12.9898 + k.h * 78.233), tear: 0, holes: [], host: hostBlock(b.blocks, k.x, k.y) }));
  }
  const info = ropeInfo({ blocks: design.blocks, masts: design.masts || [], ropes: design.ropes || [] }, b.facing);
  const endOf = (pt, c, dd) => (c.t === "hull" ? { h: true, x: pt[0], y: pt[1] } : c.t === "pole" || c.t === "sail" ? { t: c.t, mi: c.mi, ox: pt[0] + dd[0] - design.masts[c.mi].x, oy: pt[1] + dd[1] - design.masts[c.mi].y } : { h: true, x: pt[0], y: pt[1] });      // (an end on paint rides with the hull)
  b.ropes = info.ropes.map((r) => ({ a: r.a, b: r.b, t: r.t, w: r.w, kind: r.kind, hb: r.hb, mm: r.mm, corners: r.corners, ea: endOf(r.a, r.ca, r.da), eb: endOf(r.b, r.cb, r.db), L0: Math.max(1, Math.hypot(r.b[0] + r.db[0] - r.a[0] - r.da[0], r.b[1] + r.db[1] - r.a[1] - r.da[1])), T: 0, alive: true }));
  b.masts.forEach((k, i) => { k.pulls = info.masts[i].pulls; k.sails = info.masts[i].sails.map((sa) => ({ c: sa.c, att: sa.c.map(() => false), area: sa.area })); });
  rigRecompute(b);
  computeProps(b, true);
  b.rad = 50;                                                    // bounding radius around the centre of mass (broad-phase for hits)
  for (const bl of b.blocks) for (const p of bl.pts) b.rad = Math.max(b.rad, Math.hypot(p[0] - b.cx, p[1] - b.cy));
  for (const k of b.masts) { const tp = mastTip(k, b.facing); b.rad = Math.max(b.rad, Math.hypot(tp[0] - b.cx, tp[1] - b.cy), Math.hypot(k.x - b.cx, k.y - b.cy) + (isFixed(k) ? k.h * 0.4 : 0)); }
  initInside(b, design);
  return b;
}
const worldOf = (b, lx, ly) => {
  const dx = lx - b.cx, dy = ly - b.cy, c = Math.cos(b.ang), s = Math.sin(b.ang);
  return [b.x + dx * c - dy * s, b.y + dx * s + dy * c];
};
function placeBody(b, ox, oy) {         // put the design origin at (ox, oy)
  const c = Math.cos(b.ang), s = Math.sin(b.ang);
  b.x = ox + b.cx * c - b.cy * s; b.y = oy + b.cx * s + b.cy * c;
}
function computeProps(b, init) {
  const ox = init ? 0 : worldOf(b, 0, 0)[0], oy = init ? 0 : worldOf(b, 0, 0)[1];
  let M = 0, sx = 0, sy = 0;
  const parts = [];
  for (const bl of b.blocks) {
    if (!bl.alive) continue;
    const f = 1 - clamp(bl.hp / bl.maxHp, 0, 1), d = matOf(bl).dens * thickMass(b.thick || 1);
    const dens = d + f * BUOY.FLOOD * Math.max(0, RHO - d);           // damaged blocks take on water
    const m = bl.area * A2M * dens;
    parts.push([m, bl.gx, bl.gy, bl]); M += m; sx += m * bl.gx; sy += m * bl.gy;
  }
  for (const c of b.cannons) if (c.alive) { const m = CANNONS[c.type].mass; parts.push([m, c.mx, c.my - 9, null]); M += m; sx += m * c.mx; sy += m * (c.my - 9); }
  if (b.water > 0) { parts.push([b.water, b.wx, b.wy, null]); M += b.water; sx += b.water * b.wx; sy += b.water * b.wy; }
  for (const k of b.masts) if (k.alive) { const m = mastMass(k); { const cm = mastCom(k, b.facing); parts.push([m, cm[0], cm[1], null]); M += m; sx += m * cm[0]; sy += m * cm[1]; } }
  M = Math.max(M, 0.05);
  const cx = sx / M, cy = sy / M;
  let I = -M * (cx * cx + cy * cy);                         // inertia about the origin, moved to the centre of mass
  for (const [m, x, y, bl] of parts) I += bl ? (m / bl.area) * bl.io : m * (x * x + y * y);
  b.M = M; b.I = Math.max(I, 1); b.cx = cx; b.cy = cy; b.dirty = false;
  if (!init) { const c = Math.cos(b.ang), s = Math.sin(b.ang); b.x = ox + cx * c - cy * s; b.y = oy + cx * s + cy * c; }
}
function applyImpulse(b, ix, iy, wx, wy) {
  b.vx += ix / b.M; b.vy += iy / b.M;
  b.w += ((wx - b.x) * iy - (wy - b.y) * ix) / b.I;
}
function bodyLiveBlocks(b) { return b.blocks.filter((k) => k.alive); }
function worldPts(b, bl) { return bl.pts.map((p) => worldOf(b, p[0], p[1])); }
function cannonPos(b, c) { return worldOf(b, c.mx, c.band !== undefined ? c.my : c.my - (CANNONS[c.type].ph || 9)); }
function bodyTop(b) {                   // highest hull point (world y) and the matching surface height
  let top = 1e9, sy = 0;
  for (const bl of b.blocks) if (bl.alive) for (const p of worldPts(b, bl)) if (p[1] < top) { top = p[1]; sy = p[0]; }
  return { top, x: sy };
}
// one physics step: gravity + buoyancy from the real submerged area (vertical strips) + water drag + optional thrust
function stepBody(b, dt, surf, thrust, extra) {
  if (b.dirty) computeProps(b, false);
  const M = b.M, c = Math.cos(b.ang), s = Math.sin(b.ang);
  let Fx = thrust || 0, Fy = M * PXG, T = 0;
  for (const bl of b.blocks) {
    if (!bl.alive) continue;
    const P = bl.pts.map((p) => { const dx = p[0] - b.cx, dy = p[1] - b.cy; return [b.x + dx * c - dy * s, b.y + dx * s + dy * c]; });
    let mn = 1e9, mx = -1e9, lo = 1e9; for (const p of P) { if (p[0] < mn) mn = p[0]; if (p[0] > mx) mx = p[0]; if (p[1] < lo) lo = p[1]; }
    if (lo > surf(mn) + 400 && lo > SEA + 700) continue;      // far below: nothing to compute (and nothing to gain)
    const n = clamp(Math.ceil((mx - mn) / BUOY.STRIP), 1, 40), sw = (mx - mn) / n;
    for (let j = 0; j < n; j++) {
      const xc = mn + (j + 0.5) * sw, sp = vSpan(P, xc);
      if (!sp) continue;
      const top = Math.max(sp[0], surf(xc));
      if (sp[1] <= top) continue;
      const h = sp[1] - top, mw = h * sw * A2M * RHO, py = (top + sp[1]) / 2;
      const rx = xc - b.x, ry = py - b.y;
      const vpx = b.vx - b.w * ry, vpy = b.vy + b.w * rx;
      const fx = -(BUOY.KH + BUOY.KHQ * Math.abs(vpx)) * mw * vpx, fy = -mw * PXG * b.lift - BUOY.KV * mw * vpy;
      Fx += fx; Fy += fy; T += rx * fy - ry * fx * HEEL_ARM;   // sideways water drag gets the same shortened lever as the sails
    }
  }
  if (extra) for (const f of extra) { Fx += f[0]; Fy += f[1]; T += (f[2] - b.x) * f[1] - (f[3] - b.y) * f[0]; }   // sail forces act at the sails (their y is already scaled by HEEL_ARM)
  T -= BUOY.WDAMP * b.I * b.w;
  b.vx += (Fx / M) * dt; b.vy += (Fy / M) * dt; b.w += (T / b.I) * dt;
  b.vx = clamp(b.vx, -2500, 2500); b.vy = clamp(b.vy, -2500, 2500); b.w = clamp(b.w, -12, 12);
  b.x += b.vx * dt; b.y += b.vy * dt; b.ang += b.w * dt;
}
function stepBodySub(b, dt, surf, thrust, extra) {
  const n = Math.max(1, Math.min(4, Math.ceil(dt / (1 / 100))));
  for (let i = 0; i < n; i++) stepBody(b, dt / n, surf, thrust, extra);
}

// ---------- design analysis: float a copy of the ship in calm water and look at where it settles ----------
const AN_CACHE = new Map();            // the last few answers, by design: undo, redo and plain refreshes cost nothing
function analyzeDesign(d) {
  const k = JSON.stringify(d), hit = AN_CACHE.get(k);
  if (hit) { AN_CACHE.delete(k); AN_CACHE.set(k, hit); return hit; }
  const r = analyzeRaw(d); AN_CACHE.set(k, r); if (AN_CACHE.size > 12) AN_CACHE.delete(AN_CACHE.keys().next().value);
  return r;
}
function analyzeRaw(d) {
  const st = designStats(d), pr = designProblems(d);
  const res = { cost: st.cost, mass: st.dry, disp: st.disp, reserve: st.disp - st.dry, problems: pr, floats: false, fully: false, capsized: false, tilt: 0, freeboard: 0, draft: 0, body: null };
  if (!d.blocks.length) return res;
  const b = makeBody(d, 0);
  let mnY = 1e9, mxY = -1e9; for (const bl of b.blocks) for (const p of bl.pts) { mnY = Math.min(mnY, p[1]); mxY = Math.max(mxY, p[1]); }
  b.ang = 1.5 * rad;                                      // a tiny list, so an unstable design shows that it tips
  placeBody(b, 0, SEA - 0.5 * (mxY + mnY) - 10);
  for (let i = 0, still = 0; i < 420; i++) {            // stop as soon as it has come to rest: the rest of the loop would only repeat itself
    stepBodySub(b, 1 / 60, calmY, 0);
    still = i > 120 && Math.abs(b.vx) + Math.abs(b.vy) < 0.05 && Math.abs(b.w) < 0.0005 ? still + 1 : 0;
    if (still >= 12) break;
  }
  let top = 1e9, bot = -1e9;
  for (const bl of b.blocks) for (const p of worldPts(b, bl)) { top = Math.min(top, p[1]); bot = Math.max(bot, p[1]); }
  let tilt = (b.ang / rad) % 360; if (tilt > 180) tilt -= 360; if (tilt < -180) tilt += 360;
  res.tilt = tilt; res.freeboard = SEA - top; res.draft = bot - SEA; res.fully = top >= SEA - 0.5;
  res.capsized = Math.abs(tilt) > 90;
  res.floats = !res.fully && !res.capsized && Math.abs(b.vy) < 40;
  res.body = { x: b.x, y: b.y, ang: b.ang, cx: b.cx, cy: b.cy };
  res.unrigged = []; res.slack = []; res.rigLoad = b.masts.map(() => 0);
  if (b.masts.length) {                                   // stress test: a strong gust from each side, ship held in calm water
    for (const dir of [1, -1]) {
      for (let i = 0; i < 100; i++) {
        rigStep(b, 1 / 60, { dir, speed: 1.15 }, false, (bb, k) => { k.alive = false; });
        b.masts.forEach((k, j) => { res.rigLoad[j] = Math.max(res.rigLoad[j], k.rigLoad || 0); });
      }
      for (const k of b.masts) if (k.alive) { k.phi = 0; k.om = 0; }
    }
    b.masts.forEach((k, i) => { if (!k.alive) { res.unrigged.push(i); b.dirty = true; res.rigLoad[i] = 1; } else if (k.sailF < 0.999) res.slack.push([i, k.sailF]); });
    res.snapped = b.masts.map(() => 0); res.ropeN = b.masts.map(() => 0);
    for (const r of b.ropes) if (r.t !== "rat") b.masts.forEach((k, i) => { if (r.mm.indexOf(i) >= 0) { res.ropeN[i]++; if (!r.alive) { res.snapped[i]++; res.rigLoad[i] = 1; } } });
  }
  res.needRg = {};
  if (res.unrigged.length) {                              // find the thinnest rigging that would hold, so the hint can say so
    const steps = [1, 1.5, 2, 3, 4, 6];
    for (const g of steps) {
      const d2 = JSON.parse(JSON.stringify(d)); let any = false;
      for (const i of res.unrigged) if (g > (d2.masts[i].rg || 1)) { d2.masts[i].rg = g; any = true; }
      if (!any) continue;
      const b2 = makeBody(d2, 0); placeBody(b2, 0, SEA - 30); b2.ang = 0;
      for (const dir of [1, -1]) {
        for (let i = 0; i < 100; i++) rigStep(b2, 1 / 60, { dir, speed: 1.15 }, false, (bb, k) => { k.alive = false; });
        for (const k of b2.masts) if (k.alive) { k.phi = 0; k.om = 0; }
      }
      const still = res.unrigged.filter((i) => !b2.masts[i].alive);
      for (const i of res.unrigged) if (!(i in res.needRg) && still.indexOf(i) < 0) res.needRg[i] = g;
      if (!still.length) break;
    }
  }
  res.sailArea = 0; for (const k of b.masts) if (k.alive) res.sailArea += sailArea(k);
  res.heel = 0;                                           // how far full sail in a strong wind heels it over
  if (b.masts.some((k) => k.alive) && res.floats) {
    const wnd = { dir: 1, speed: 1.1 }; let mx = 0;
    let last = -1, flat = 0;
    for (let i = 0; i < 720 && mx < 90; i++) {
      stepBodySub(b, 1 / 60, calmY, OARS, sailForces(b, 1, wnd, false));
      let tt = (b.ang / rad) % 360; if (tt > 180) tt -= 360; if (tt < -180) tt += 360; mx = Math.max(mx, Math.abs(tt));
      if (mx - last < 0.02) flat++; else flat = 0;            // the heel has stopped growing: it will not get worse
      last = mx; if (i > 180 && flat > 90) break;
    }
    res.heel = mx; if (mx > 55) res.capsizesUnderSail = true;
  }
  return res;
}
