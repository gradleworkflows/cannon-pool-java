// ================= RUN: a battle with the ship built in the dock =================
const THRUST = 140, IMPACT = 0.55;
function hullFrac(b) { let h = 0; for (const bl of b.blocks) if (bl.alive) h += bl.hp; return b.maxHp > 0 ? h / b.maxHp : 0; }
function fullyUnder(b) {                  // every hull corner is below the water surface
  let any = false;
  for (const bl of b.blocks) if (bl.alive) for (const p of worldPts(b, bl)) { any = true; if (p[1] < surfaceY(p[0])) return false; }
  return any;
}
function fx(x, y, scale, life, color) {
  const o = runtimeScene.createObject("Boom");
  o.setPosition(x, y); o.setZOrder(60);
  if (color) o.setColor(color);
  S.fx.push({ obj: o, t: 0, life, scale });
}
// ---- a fleet battle (SHIP vs SHIP with allies / several enemies): two lines of ships, your team on the left facing right, the enemy team on the right. Each list runs from the FRONT (nearest the middle) to the rear.
function hullExt(d) { let x0 = 1e9, x1 = -1e9; for (const bl of d.blocks) for (const pt of bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); } return [x0, x1]; }
function fleetPlan(fl, mid, gap) {            // where every ship's origin goes; the player's ship stays at x = 400. mid = the open water between the two front ships, gap = the open water between neighbours in a line
  const out = []; let cur = -mid / 2;
  for (const e of fl.a) { const [x0, x1] = hullExt(e.design); out.push({ e, team: 0, d: e.design, ox: cur - x1, x0, x1 }); cur = cur - x1 + x0 - gap; }
  cur = mid / 2;
  for (const e of fl.b) { const d = mirrorDesign(e.design), [x0, x1] = hullExt(d); out.push({ e, team: 1, d, ox: cur - x0, x0, x1 }); cur = cur - x0 + x1 + gap; }
  const you = out.find((o) => o.e.you) || out.find((o) => o.team === 0), sh = 400 - you.ox;
  for (const o of out) o.ox += sh;
  return out;
}
function spawnFleet(p, vs) {
  const plan = fleetPlan(vs.fleet, vs.mid === undefined ? 1200 : vs.mid, vs.gap === undefined ? 150 : vs.gap);
  S.vsFoes = []; S.vsAllies = [];
  let lo = 1e9, hi = -1e9;
  for (const o of plan) {
    lo = Math.min(lo, o.ox + o.x0); hi = Math.max(hi, o.ox + o.x1);
    if (o.e.you) { p.label = o.e.name; continue; }
    const b = makeBody(cloneDesign(o.d), o.team);
    let low = -1e9; for (const bl of b.blocks) for (const pt of bl.pts) low = Math.max(low, pt[1]);
    placeBody(b, o.ox, SEA - 22 - low);
    b.ai.hold = aiHold(b); b.label = o.e.name;
    for (const c of b.cannons) c.cd = 2 + Math.random() * 3;
    if (o.team === 0) { b.ally = true; S.vsAllies.push(b); } else S.vsFoes.push(b);
    S.bodies.push(b);
  }
  vs.span = hi - lo;
  S.vsEnemy = S.vsFoes[0] || null;
}
function aiTarget(b) {                        // the nearest living ship of the other team
  let best = null, bd = 1e12;
  for (const o of S.bodies) { if (o.team === b.team || o.debris || o.sunk || o.dead) continue; const d = Math.abs(o.x - b.x); if (d < bd) { bd = d; best = o; } }
  return best;
}
function hullHalf(b) { if (b.hw === undefined) { let x0 = 1e9, x1 = -1e9; for (const bl of b.blocks) for (const pt of bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); } b.hw = Math.max(20, (x1 - x0) / 2); } return b.hw; }
function aiSpace(b, th) {                     // ships of one team do not sail through each other: a ship stops short of the friend in front of it
  const s = Math.sign(th); if (!s) return th;
  for (const o of S.bodies) {
    if (o === b || o.team !== b.team || o.debris || o.sunk || o.dead) continue;
    const d = (o.x - b.x) * s; if (d <= 0) continue;
    const gap = d - hullHalf(b) - hullHalf(o);
    if (gap < 15) return -s * THRUST * 0.25; if (gap < 90) return 0;
  }
  return th;
}
function aiHold(e) {            // how far from the player this ship likes to stay. More than two guns: a real shooting distance (a good part of what the guns reach), never alongside. Fewer: it closes in
  const g = e.cannons.filter((c) => c.alive);
  if (g.length <= 2) return 520 + Math.random() * 220;
  const reach = g.map((c) => { const v = Math.min(2600, 1800 * CANNONS[c.type].spd); return v * v / PXG; }).sort((a, b) => a - b), mid = reach[Math.floor(reach.length / 2)];
  let x0 = 1e9, x1 = -1e9; for (const bl of e.blocks) for (const pt of bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); }
  return Math.max(clamp(0.5 * mid, 800, 1300), 1.1 * (x1 - x0)) + Math.random() * 150;            // never so far that you cannot answer, never so near that it is alongside
}
function spawnEnemy() {
  const p = S.player;
  const d = S.vs ? mirrorDesign(S.vs.enemy) : mirrorDesign(enemyDesign(S.wave));
  const e = makeBody(d, 1);
  let low = -1e9; for (const bl of e.blocks) for (const pt of bl.pts) low = Math.max(low, pt[1]);
  placeBody(e, S.vs ? p.x + (S.vs.dist || 1600) : p.x + 1000 + 300 / Math.max(0.3, S.cam ? S.cam.z : 1) + Math.random() * 250, SEA - 22 - low);
  e.ai.hold = aiHold(e);
  for (const c of e.cannons) c.cd = 2 + Math.random() * 3;
  S.bodies.push(e);
}
const MAX_BALLS = 800;
const ROPE_CUT_P = 0.2;                 // chance that a ball touching a rope actually severs it
function fire(b, c, ammoIdx, speed, aimDeg) {
  if (S.balls.length >= MAX_BALLS) { c.cd = 1; return; }                // a huge broadside never swamps the physics engine
  const ct = CANNONS[c.type], am = ct.shell || AMMO_ITEMS[ammoIdx], pv = cannonPos(b, c), ar = aimDeg * rad, ml = c.band !== undefined ? bandBarrel(ct, aimDeg) : ct.len;
  if (b.player) {                                                         // the player's magazine is limited; enemies never run dry
    const ii = AMMO_ITEMS.indexOf(am);
    if (!(S.inv[ii] > 0)) { c.cd = 0.3; if (!S.noAmmoT || S.t - S.noAmmoT > 1.5) { S.noAmmoT = S.t; say("Out of " + am.name + "! Pick another ammo (keys 1-9, 0 or the ammo bar)"); } return; }
    S.inv[ii]--; S.hbDirty = true;
  }
  const oname = (ct.objs && ct.objs[ammoIdx]) || am.obj, look = BALL_LOOK[oname] || { k: 1, r: 0 };            // some guns throw their own picture of the same shot (swivel: small balls, carronade: four chained balls)
  const ball = runtimeScene.createObject(oname);
  ball.setPosition(pv[0] + Math.cos(ar) * (ml + 6), pv[1] + Math.sin(ar) * (ml + 6));
  ball.setZOrder(50);
  const r0 = look.r || ball.getWidth() / 2; ball.setScale((ct.cal || 1) * look.k);
  const ph = ball.getBehavior("Physics2"), vx = Math.cos(ar) * speed, vy = Math.sin(ar) * speed;
  ph.setLinearVelocityX(vx); ph.setLinearVelocityY(vy);
  const dg = dragFor(ct, am);
  let ix = -vx / dg.boost * ph.getMass() * 0.1 * (ct.rec || 1) / VMUL, iy = -vy / dg.boost * ph.getMass() * 0.1 * (ct.rec || 1) / VMUL;    // recoil: gentle, and never more than a small shove however light the ship
  const dvm = Math.hypot(ix, iy) / b.M, dvCap = 2.5 * (ct.rec || 1); if (dvm > dvCap) { ix *= dvCap / dvm; iy *= dvCap / dvm; }
  applyImpulse(b, ix, iy, pv[0], pv[1]);
  S.balls.push({ obj: ball, team: b.team, ammo: am, dmul: ct.dmg * DMG_MUL, age: 0, hit: false, last: speed, r: r0 * (ct.cal || 1), k: dg.k, spin: look.spin ? look.spin * (Math.random() < 0.5 ? -1 : 1) : barrelSpin(aimDeg), a0: Math.random() * 360 });
  c.cd = am.reload * ct.reload;
  recoilCheck(b, c);
  fxSpawn(pv[0] + Math.cos(ar) * (ml + 2), pv[1] + Math.sin(ar) * (ml + 2), ar, ct, (ct.ph || 14) + ml * Math.max(0, -Math.sin(ar)));
}
// how long the power bar takes to fill: a light gun is quick (a swivel 0.8 s, a culverin 1.1 s), a heavy gun is slow and deliberate (the 20-inch Rodman about 6 s, Mallet's mortar 5.4 s). The bar follows only the guns that will fire (switched on and ready): a Rodman firing alone gives the slow bar even if light guns are on the ship but off or reloading. With several kinds shooting together it is the average of those guns, weighted by their mass.
const chargeSecs = (ct) => clamp(1.1 * Math.pow(ct.mass / 0.025, 0.5), 0.8, 8);
function chargeTime(guns) { let w = 0, t = 0; for (const c of guns) { const ct = CANNONS[c.type]; w += ct.mass; t += ct.mass * chargeSecs(ct); } return w ? t / w : 1.1; }
// the muzzle blast is a live particle shot (src/fx.js): blastSize says how long it should reach, fxSpawn turns it to the barrel
function blastSize(ct) { return { L: clamp(30 + 1.4 * ct.len + 1.5 * ct.wid, 40, 330), T: clamp(14 + 2.4 * ct.wid, 20, 150) }; }
function sinkBody(b) {
  if (b.sunk) return;
  b.sunk = true; b.lift = BUOY.SUNK_LIFT;
  splash(b.x, 8, 4);
  if (b.team === 1) {
    if (S.vs) say("Enemy sunk!");
    else { S.score++; S.wave = 1 + Math.floor(S.score / 3);
    const gold = 40 + 10 * S.wave; SH.gold += gold; S.earned += gold; saveShared();
    say("Enemy sunk!  +" + gold + " gold"); }
  } else if (b.ally) say("Ally sunk!");
  else if (!S.over) endRun("sunk");
}
// something broke off a ship: it becomes wreckage in the water (with a little kick from the ship's motion)
function spawnDebris(b, blocks, c, life, kick) {
  blocks = blocks.filter((k) => k.pts.length >= 3 && Math.abs(polyArea(k.pts)) > 25);
  if (!blocks.length) return null;
  const deb = makeBody({ blocks: blocks.map((k) => ({ pts: normalizePoly(k.pts), mat: k.mat, wood: k.wood, tex: k.tex, cl: k.cl, tint: k.tint })), mounts: [] }, b.team);
  for (const bl of deb.blocks) { const k = blocks[bl.src]; if (k && k.pic && !k.pic.used) { bl.pic = k.pic; k.pic.used = true; } }          // a piece with a picture (crosstrees, crow's nest) is drawn with it
  placeBody(deb, 0, 0);                                   // the pieces are already in world coordinates
  deb.debris = true; deb.life = life || 10; deb.maxHp = 1;
  const k = kick === undefined ? 1 : kick;
  deb.vx = b.vx - b.w * (c[1] - b.y) + (Math.random() - 0.5) * 120 * k; deb.vy = b.vy + b.w * (c[0] - b.x) - (60 + Math.random() * 60) * k;
  deb.w = (Math.random() - 0.5) * 3 * k;
  if (blocks.some((k) => k.torn && k.torn.length)) for (const bl of deb.blocks) {          // the torn side of a wreck piece shows raw wood too
    const k = blocks[bl.src] || blocks[0], W = worldPts(deb, bl); if (!k) continue; if (k.grp !== undefined) bl.grp = k.grp; if (!k.torn) continue;
    const fr = W.map((p, i) => k.torn.some((s) => edgeAlong(p, W[(i + 1) % W.length], s)));
    if (fr.some(Boolean)) bl.fresh = fr;
  }
  if (blocks.some((k) => k.grp !== undefined)) markSeams(deb, deb.blocks);
  S.bodies.push(deb);
  return deb;
}
function cutRopes(b, pred, pt) {          // ropes tied to something that is gone are destroyed with it
  let n = 0;
  for (const rp of b.ropes || []) if (rp.alive && pred(rp)) { rp.alive = false; n++; }
  if (n) { b.rigDirty = true; if (pt) fx(pt[0], pt[1], 0.3, 0.2, "230;210;160"); }
}
const BIG_BLOCK = 900;
function erodeBlock(b, bl, at) {          // a big hull block whose strength is used up does not drop off whole: a ragged bite of it breaks away where it was hit, the rest stays (weakened)
  const r = clamp(Math.sqrt(bl.area) * 0.2, 14, 36), a = Math.random() * 6.2832;
  bl.hp = bl.maxHp * 0.4;
  const shp = raggedShapes(at[0], at[1], r * 1.15, r * 0.9, a, 6), removed = carveHull(b, shp, shp.length);
  if (!removed.length) { bl.hp = 0; return false; }
  woodChips(removed, at[0], at[1], 0, -1, 320, 0, 0.15, 0.7);
  fx(at[0], at[1], 0.7, 0.3, "255;170;70");
  return true;
}
function destroyBlock(b, bl, at) {
  if (at && bl.area > BIG_BLOCK && b.blocks.length < 250 && !b.debris && erodeBlock(b, bl, at)) return;
  const torn = tornSegs(b, [bl]); markFresh(b, [bl]);
  bl.alive = false; b.dirty = true; b.rigDirty = true; b.linkCheck = true; silDrop(b, [bl]); paintCut(b, [bl.pts], [bl]);
  const pts = worldPts(b, bl), c = polyCentroid(pts);
  fx(c[0], c[1], 0.9, 0.35, "255;170;70");
  spawnDebris(b, [{ pts, mat: bl.mat, wood: bl.wood, tex: blockTex(bl), tint: bl.tint, torn, grp: seamKey(bl) }], c, 10);
  for (const k of b.masts) if (k.alive && k.host === bl) mastBreak(b, k);
  for (const cn of b.cannons) if (cn.alive && cn.host === bl) cannonBreak(b, cn);
}
function clothPieces(b, k, sails, L) {      // the torn-off cloth keeps its holes: the convex pieces of each sail with the holes cut out
  const out = [];
  sails.forEach((sp, si) => {
    let pcs = [convexHull(sp.map(L))];
    for (const hl of k.holes || []) {
      if ((hl[4] === undefined ? 0 : hl[4]) !== si || pcs.length > 60) continue;
      const h = sailHolePoly(sp, hl).map(L), nx = [];
      for (const q of pcs) { if (satGap(q, h) >= -0.2) nx.push(q); else for (const r of convexDiff(q, h)) if (Math.abs(polyArea(r)) > 0.6) nx.push(r); }
      pcs = nx;
    }
    for (const q of pcs) out.push({ pts: q, mat: "cloth", cl: sailTexIdx(k, si), tint: k.sct && k.sct[si] ? k.sct[si] : undefined });
  });
  return out;
}
// the crosstrees and the crow's nest of a mast as wreck pieces: each carries its own picture (pic), placed and turned as it stood on the leaning mast
function mastFitPieces(k, L) {
  const out = [], rot = k.phi || 0, c = Math.cos(rot), sn = Math.sin(rot), R = (x, y) => [k.x + (x - k.x) * c - (y - k.y) * sn, k.y + (x - k.x) * sn + (y - k.y) * c];
  const mtb = mastTimber(k), YARD = mtb ? mtb.col.map((v) => v * 0.62) : SAIL_PAL.yard;
  for (const x of xtPts(k)) {
    const key = x.nest ? "nest" : "top", A = CANNON_ART[key], wpx = x.nest ? Math.max(2 * x.w, (k.pw || 7) * 5) : 2 * x.w, s = A ? wpx / A.w : 1;
    const hh = A ? (A.h - A.py) * s : Math.max(11, x.w * 0.9), up = A ? A.py * s : Math.max(11, x.w * 0.9), hw = A ? (A.w - A.px) * s : x.w, lw = A ? A.px * s : x.w;
    const p0 = R(k.x, x.y), W0 = L(p0), W1 = L([p0[0] - sn, p0[1] + c]), dl = Math.hypot(W1[0] - W0[0], W1[1] - W0[1]) || 1;
    const pts = [[-lw, -up], [hw, -up], [hw, hh], [-lw, hh]].map((q) => L(R(k.x + q[0], x.y + q[1])));
    out.push({ pts, mat: "wreck", tint: YARD, pic: A ? { key, x: W0[0], y: W0[1], dx: (W1[0] - W0[0]) / dl, dy: (W1[1] - W0[1]) / dl, s } : null });
  }
  return out;
}
function mastBreak(b, k) {                // a mast goes over the side with its sails; every rope tied to it is destroyed
  if (!k.alive) return;
  k.alive = false; b.dirty = true;
  const L = (p) => worldOf(b, p[0], p[1]);
  const sh = mastShape(k, b.facing, S.t, S.wind, false), pieces = isRopeSail(k) ? [] : [{ pts: sh.pole.map(L), mat: "wreck" }];
  if (!isRopeSail(k) && !isFixed(k)) for (const q of mastFitPieces(k, L)) pieces.push(q);          // the crosstrees and the crow's nest go over the side with the mast
  if (!k.sailGone) for (const q of clothPieces(b, k, sh.sails, L)) pieces.push(q);
  const c = L(mastCom(k, b.facing));
  fx(c[0], c[1], 0.8, 0.3, "255;190;90");
  const idx = b.masts.indexOf(k);
  cutRopes(b, (rp) => rp.mm.indexOf(idx) >= 0, c);
  const deb = spawnDebris(b, pieces, c, 16);
  if (deb) { deb.vx += (k.phi || 0) * 80; deb.w += (k.phi || 0) * 1.2; }
  splash(c[0], 4, 3);
  if (b.player) say(Math.abs(k.phi || 0) > PHI_BREAK ? "The mast has toppled!" : "Mast shot away!");
}
function sailBreak(b, k) {                // the canvas is shredded and drops away; ropes tied to the sail are destroyed
  if (!k.alive || k.sailGone) return;
  const L = (p) => worldOf(b, p[0], p[1]);
  const sh = mastShape(k, b.facing, S.t, S.wind, false), pieces = clothPieces(b, k, sh.sails, L);
  k.sailGone = true; b.dirty = true;
  const idx = b.masts.indexOf(k), c = L(mastCom(k, b.facing));
  fx(c[0], c[1], 0.7, 0.3, "240;235;220");
  cutRopes(b, (rp) => (rp.ea && rp.ea.t === "sail" && rp.ea.mi === idx) || (rp.eb && rp.eb.t === "sail" && rp.eb.mi === idx), c);
  spawnDebris(b, pieces, c, 12, 0.5);
  if (b.player) say("The sails are shot to ribbons!");
}
function cannonBreak(b, cn) {             // gun and carriage fall overboard
  if (!cn.alive) return;
  cn.alive = false; b.dirty = true;
  const t0 = CANNONS[cn.type], t = cn.band !== undefined ? Object.assign({}, t0, { len: bandBarrel(t0, cn.aim) }) : t0, p = cannonPos(b, cn), a = cn.aim * rad, dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx, w = t.wid / 2;
  fx(p[0], p[1], 0.9, 0.3, "255;160;60");
  spawnDebris(b, [{ pts: [[p[0] - dx * 7 + nx * w, p[1] - dy * 7 + ny * w], [p[0] + dx * t.len + nx * (w - 1), p[1] + dy * t.len + ny * (w - 1)], [p[0] + dx * t.len - nx * (w - 1), p[1] + dy * t.len - ny * (w - 1)], [p[0] - dx * 7 - nx * w, p[1] - dy * 7 - ny * w]], mat: "metal" }], p, 14);
}

// ================= DAMAGE: thin necks, two-layer holes, splinters =================
// (hull breaking, holes and splinters live in break.js)
function hitBlock(b, bl, dmg, at) {
  bl.hp -= dmg * (woodFx(bl).shock || 1); b.dirty = true;
  if (b.hang) for (const h of b.hang) if (h.blocks.indexOf(bl) >= 0) h.t = Math.min(h.t, 0.08);      // a piece hanging by a thread breaks off when it is hit
  if (bl.hp <= 0) {
    if (!at && bl.area > BIG_BLOCK) { const P = worldPts(b, bl), g = polyCentroid(P), V = P[Math.floor(Math.random() * P.length)]; at = [V[0] + (g[0] - V[0]) * 0.25, V[1] + (g[1] - V[1]) * 0.25]; }      // no impact point (fire, blast): it crumbles from the outside
    destroyBlock(b, bl, at);
  }
  const f = hullFrac(b);
  if (!b.sunk && !b.debris && (f < (b.team === 0 ? 0.2 : 0.35) || !b.blocks.some((k) => k.alive))) sinkBody(b);
}
function hitMast(b, k, dmg) {
  k.hp -= dmg;
  if (k.hp <= 0) mastBreak(b, k);
}
function hitCannon(b, c, dmg) {
  c.hp -= dmg;
  if (c.hp <= 0) cannonBreak(b, c);
}
// ---- fire (carcass shells): a lodged shell burns its target for a while, damage over time, spreading to neighbours ----
function fireCentre(b, f) {
  if (f.kind === "block") { let x = 0, y = 0; const w = worldPts(b, f.ref); for (const q of w) { x += q[0]; y += q[1]; } return [x / w.length, y / w.length]; }
  if (f.kind === "mast") return worldOf(b, f.ref.x, f.ref.y - f.ref.h * 0.4);
  return cannonPos(b, f.ref);
}
function ignite(b, kind, ref, spec) {
  b.fires = b.fires || [];
  const old = b.fires.find((f) => f.ref === ref);
  if (old) { old.t = Math.min(old.t, old.life * 0.3); return; }                 // hit again: the blaze flares up
  if (b.fires.length >= 16) return;
  b.fires.push({ kind, ref, spec, t: 0, life: spec.life, sp: Math.random() * spec.every, acc: 0 });
}
function fireAlive(f) { return f.ref.alive !== false; }
function updateFires(b, dt) {
  if (!b.fires || !b.fires.length) return;
  if (b.debris || b.sunk) { b.fires = []; return; }
  const keep = [], snap = b.fires.slice();
  for (const f of snap) {
    if (!fireAlive(f)) continue;
    const c = fireCentre(b, f);
    if (c[1] > surfaceY(c[0]) + 4) { fx(c[0], surfaceY(c[0]), 0.5, 0.5, "200;210;220"); continue; }      // the sea puts it out
    f.t += dt;
    const dmg = f.ref.maxHp * f.spec.frac / f.life * dt;
    if (f.kind === "block") hitBlock(b, f.ref, dmg * (woodFx(f.ref).flam || 1)); else if (f.kind === "mast") hitMast(b, f.ref, dmg * 1.2); else hitCannon(b, f.ref, dmg);
    if (!fireAlive(f)) continue;
    f.acc += dt;
    if (f.acc > 0.22 && S.fx.length < 260) { f.acc = 0; fx(c[0] + (Math.random() - 0.5) * 24, c[1] - 6 - Math.random() * 14, 0.3 + Math.random() * 0.25, 0.5, Math.random() < 0.5 ? "255;140;40" : "255;200;70"); }
    f.sp += dt;
    if (f.sp >= f.spec.every) {
      f.sp = 0;
      if (f.t < f.life * 0.75) for (const bl of b.blocks) {
        if (!bl.alive || bl === f.ref || b.fires.some((g) => g.ref === bl) || Math.random() > 0.35) continue;
        const w = worldPts(b, bl); let x = 0, y = 0; for (const q of w) { x += q[0]; y += q[1]; }
        if (Math.hypot(x / w.length - c[0], y / w.length - c[1]) < f.spec.spread) { ignite(b, "block", bl, f.spec); break; }
      }
    }
    if (f.t < f.life) keep.push(f);
  }
  b.fires = b.fires.filter((g) => keep.includes(g) || !snap.includes(g));
}
function explode(x, y, am) {
  fx(x, y, am.blast.r / 55, 0.4, "255;170;60");
  if (Math.abs(y - surfaceY(x)) < 140) splash(x, 9, 5);
  const R = am.blast.r + 60;
  for (const b of S.bodies) {
    if (b.debris || b.sunk) continue;
    const dx = b.x - x, dy = b.y - y, l = Math.max(1, Math.hypot(dx, dy));
    if (l > R + 250) continue;
    for (const bl of b.blocks) {
      if (!bl.alive) continue;
      const g = worldOf(b, bl.gx, bl.gy), d = Math.hypot(g[0] - x, g[1] - y);
      if (d < R) hitBlock(b, bl, am.blast.dmg * (1 - d / R));
    }
    for (const c of b.cannons) {
      if (!c.alive) continue;
      const pv = cannonPos(b, c), d = Math.hypot(pv[0] - x, pv[1] - y);
      if (d < R) hitCannon(b, c, am.blast.dmg * 1.4 * (1 - d / R));
    }
    const fall = 1 - clamp(l / (R + 250), 0, 1);
    applyImpulse(b, (dx / l) * am.blast.push * 50 * fall, ((dy / l) * am.blast.push - 0.4) * 50 * fall, x, y);
  }
}
// ball vs a ship: cannons first, then hull blocks. Returns true when something was hit.
function ballHitsBody(ball, b) {
  const bx = ball.sx !== undefined ? ball.sx : ball.obj.getCenterXInScene(), by = ball.sy !== undefined ? ball.sy : ball.obj.getCenterYInScene(), r = ball.r;
  const reach = (b.rad || 200) + 90;
  if (Math.abs(b.x - bx) > reach || Math.abs(b.y - by) > reach + 80) return false;
  // a ball passing through a rope cuts it: stays lost = the mast comes down, sheets lost = the sail goes slack
  if (b.ropes && b.ropes.length) {
    for (const rp of b.ropes) {
      if (!rp.alive) continue;
      const ends = ropeLocalPts(b, rp), p = worldOf(b, ends[0][0], ends[0][1]), q = worldOf(b, ends[1][0], ends[1][1]);
      if (distSeg(bx, by, p, q).d < r + 1.5) {
        const seen = ball.ropeRoll || (ball.ropeRoll = new Set());           // a ball rolls the dice once per rope: hitting a thin line is mostly a miss
        if (seen.has(rp)) continue;
        seen.add(rp);
        if (Math.random() < ROPE_CUT_P * (ball.ammo.rope || 1)) { rp.alive = false; b.rigDirty = true; fx(bx, by, 0.25, 0.2, "230;210;160"); }
      }
    }
  }
  // the ball passing through a sail tears it (no collision, just holes and less drive)
  if (b.masts.length) {
    const cl = Math.cos(b.ang), sl = Math.sin(b.ang), dx = bx - b.x, dy = by - b.y;
    const lx = dx * cl + dy * sl + b.cx, ly = -dx * sl + dy * cl + b.cy;
    for (const k of b.masts) {
      if (!k.alive || (ball.torn && ball.torn.has(k))) continue;
      if (!isFixed(k) && (Math.abs(lx - k.x) > k.h * 2.2 || ly > k.y || ly < k.y - k.h - 20)) continue;
      if (isFixed(k) && Math.abs(lx - k.x) > k.h * 2.2) continue;
      const sls = mastShape(k, b.facing, S.t, S.wind, false).sails;
      for (let si = 0; si < sls.length; si++) {
        const sp = sls[si];
        if (pointInPolyAny(sp, lx, ly)) {
          (ball.torn = ball.torn || new Set()).add(k); k.tear = Math.min(1, k.tear + 0.12 * clamp(ball.r / 8, 0.6, 2) / sailThick(k, si)); if (k.tear >= 1) sailBreak(b, k);
          if (k.holes.length < 14) { const bb = bbOf(sp), uu = (lx - bb[0]) / Math.max(1, bb[2] - bb[0]), vv = (ly - bb[1]) / Math.max(1, bb[3] - bb[1]); k.holes.push([uu, vv, ball.r * 0.95, Math.random(), si]); }      // one layer: a hole as wide as the ball, with strips of cloth hanging at its edge
          break;
        }
      }
    }
  }
  let hit = null;
  for (const c of b.cannons) {
    if (!c.alive) continue;
    const pv = cannonPos(b, c), d = Math.hypot(bx - pv[0], by - pv[1]);
    if (d < r + Math.max(15, CANNONS[c.type].wid * 0.5 + 6)) { hit = { kind: "cannon", c, nx: (bx - pv[0]) / (d || 1), ny: (by - pv[1]) / (d || 1), px: pv[0], py: pv[1] }; break; }
  }
  if (!hit) for (const k of b.masts) {
    if (!k.alive || isRopeSail(k)) continue;
    const q = normalizePoly(mastShape(k, b.facing, 0, null, true).pole.map((p) => worldOf(b, p[0], p[1])));
    const r2 = circlePoly(bx, by, r, q);
    if (r2) { hit = { kind: "mast", k, nx: r2.nx, ny: r2.ny, px: r2.px, py: r2.py }; break; }
  }
  if (!hit) for (const bl of b.blocks) {
    if (!bl.alive) continue;
    const r2 = circlePoly(bx, by, r, worldPts(b, bl));
    if (r2) { hit = { kind: "block", bl, nx: r2.nx, ny: r2.ny, px: r2.px, py: r2.py }; break; }
  }
  if (!hit) return false;
  ball.hit = true;
  const ph = ball.obj.getBehavior("Physics2"), mb = ph.getMass(), am = ball.ammo;
  const vbx = ph.getLinearVelocityX(), vby = ph.getLinearVelocityY();
  const vrx = vbx - (b.vx - b.w * (hit.py - b.y)), vry = vby - (b.vy + b.w * (hit.px - b.x)), vn = vrx * hit.nx + vry * hit.ny;
  const scale = clamp(ball.last / 650, 0.25, 2.6) * (ball.team === 1 ? 0.75 : 1);
  if (vn < 0) {
    const rx = hit.px - b.x, ry = hit.py - b.y, rn = rx * hit.ny - ry * hit.nx;
    const j = (-(1 + 0.3) * vn) / (1 / mb + 1 / b.M + (rn * rn) / b.I);
    ph.setLinearVelocityX(vbx + (j * hit.nx) / mb); ph.setLinearVelocityY(vby + (j * hit.ny) / mb);
    applyImpulse(b, -j * hit.nx * IMPACT, -j * hit.ny * IMPACT, hit.px, hit.py);
  }
  if (hit.kind === "block" && b.player && ball.team !== b.team) batteryHit(b, hit.px, hit.py, am.dmg * scale * am.hull * ball.dmul);
  if (am.blast) { explode(hit.px, hit.py, am); if (hit.kind === "block") carveHull(b, raggedShapes(hit.px, hit.py, am.blast.r * 0.28 / Math.sqrt(clamp(hit.bl.maxHp / Math.max(1, hit.bl.area / 1000 * MATS[hit.bl.mat].hp), 0.5, 60)), am.blast.r * 0.22 / Math.sqrt(clamp(hit.bl.maxHp / Math.max(1, hit.bl.area / 1000 * MATS[hit.bl.mat].hp), 0.5, 60)), 0, 9)); ball.dead = true; return true; }
  if (am.fire) {                          // incendiary: the shell lodges, a little impact damage, then it burns
    const sc = scale;
    if (hit.kind === "cannon") { hitCannon(b, hit.c, am.dmg * sc * am.can * ball.dmul); if (hit.c.alive) ignite(b, "cannon", hit.c, am.fire); }
    else if (hit.kind === "mast") { hitMast(b, hit.k, am.dmg * sc * ball.dmul); if (hit.k.alive) ignite(b, "mast", hit.k, am.fire); }
    else { hitBlock(b, hit.bl, am.dmg * sc * am.hull * ball.dmul, [hit.px, hit.py]); let lg = hit.bl.alive ? hit.bl : null; if (!lg) { const L = localOf(b, hit.px, hit.py); let bd = 1e18; for (const x of b.blocks) if (x.alive) { const d = Math.hypot(x.gx - L[0], x.gy - L[1]); if (d < bd) { bd = d; lg = x; } } } if (lg && lg.alive) ignite(b, "block", lg, am.fire); }
    fx(hit.px, hit.py, 0.8, 0.35, "255;150;50"); ball.dead = true; return true;
  }
  if (hit.kind === "cannon") hitCannon(b, hit.c, am.dmg * scale * am.can * ball.dmul);
  else if (hit.kind === "mast") hitMast(b, hit.k, am.dmg * scale * 1.2 * (am.mast || 1) * ball.dmul);
  else { const dm = am.dmg * scale * am.hull * ball.dmul; hitBlock(b, hit.bl, dm, [hit.px, hit.py]); punch(b, hit, ball, vbx, vby, dm); }
  fx(hit.px, hit.py, 0.4, 0.2, "255;230;170");
  return true;
}
// ---- enemy tactics: it knows its own guns (how far each throws, how hard, how often) and the player's, and plays the range
const aiVmax = (c) => { const ct = CANNONS[c.type], am = ct.shell || AMMO_ITEMS[0]; return Math.min(VCAP, am.spd * ct.spd * VMUL * dragFor(ct, am).boost * 1000); };            // the fastest it can throw a shot (the player's full charge)
const _aiReach = new Map();
function aiGunReach(c) {                  // how far this gun throws on the level, at the best elevation it is allowed (the same for every gun of a kind: worked out once)
  let r = _aiReach.get(c.type); if (r === undefined) { r = aiGunReach0(c); _aiReach.set(c.type, r); } return r;
}
function aiGunReach0(c) {
  const ct = CANNONS[c.type], v = aiVmax(c), e = Math.min(45, ct.emax === undefined ? 90 : ct.emax), e0 = Math.max(ct.emin === undefined ? 5 : ct.emin, 5), ee = Math.max(e, e0);
  const kd = dragFor(ct, ct.shell || AMMO_ITEMS[0]).k; if (kd > 0) { const f = ballFlight(kd, v, ee * rad, 0, true); return f ? f.x : 0; }
  return v * v * Math.sin(2 * ee * rad) / PXG;
}
function aiGunWeight(c) { const ct = CANNONS[c.type], am = ct.shell || AMMO_ITEMS[0]; return ct.dmg * (1 + 8 * ct.mass) * (ct.cal || 1) / Math.max(0.3, am.reload * ct.reload); }       // damage over time of one gun
function aiThink(e, p) {                   // every half second: which of my guns work at which range, and where do I want to stand
  const A = e.ai, mine = e.cannons.filter((c) => c.alive).map((c) => ({ c, r: aiGunReach(c) * 0.92, w: aiGunWeight(c) })).sort((a, b) => b.r - a.r);
  A.guns = mine; A.n = mine.length;
  if (A.n <= 2) { if (!A.base) A.base = A.hold; A.hold = A.base; return; }            // a ship with one or two guns brawls: it closes in
  const theirs = p.cannons.filter((c) => c.alive).map((c) => ({ r: aiGunReach(c) * 0.92, w: aiGunWeight(c) }));
  let x0 = 1e9, x1 = -1e9; for (const bl of e.blocks) for (const pt of bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); }
  const minD = Math.max(700, 1.1 * (x1 - x0)), maxD = Math.min(16000, Math.max(minD + 100, mine[0].r)), stp = Math.max(100, (maxD - minD) / 70);
  let best = -1e9, cands = [];
  for (let d = minD; d <= maxD; d += stp) {            // the range where my guns in reach outweigh the player's guns in reach
    let s = 0; for (const g of mine) if (d <= g.r) s += g.w; for (const g of theirs) if (d <= g.r) s -= 0.9 * g.w;
    cands.push([d, s]); if (s > best) best = s;
  }
  const thr = best - Math.abs(best) * 0.04 - 1e-6, ok = cands.filter((q) => q[1] >= thr);
  const T = clamp(0.45 * mine[0].r, minD, 12000); ok.sort((m, n) => Math.abs(m[0] - T) - Math.abs(n[0] - T));
  A.hold = ok[0][0] + (A.jit === undefined ? (A.jit = Math.random() * 120) : A.jit);            // equally good: a sensible fighting range, not the far edge of the map
  A.sigmaBase = A.sigmaBase || 5;
}
// firing solutions: the same gun at about the same distance and height gets the same answer, so it is looked up (distance / height rounded to 12 px: far less than the aiming error) instead of searched again; a search that finds nothing is remembered too. Only one NEW search is made per frame, so a ship about to fire never freezes the game: the others wait a frame.
const _aiSol = new Map(), AI_WAIT = { wait: true };
function aiSolve(c, kd, vmax, e0, e1, ddx, up) {
  const qd = Math.max(10, Math.round(ddx / 12) * 12), qu = Math.round(up / 12) * 12, key = CANNONS[c.type].name + "|" + qd + "|" + qu;
  if (_aiSol.has(key)) return _aiSol.get(key);
  if (S.aiBudget <= 0) return AI_WAIT;
  S.aiBudget--; const r = dragSolve(kd, vmax, e0, e1, qd, qu);
  if (_aiSol.size > 5000) _aiSol.clear();
  _aiSol.set(key, r); return r;
}
function aiAim(b, c, p, sigmaDeg) {
  const ct = CANNONS[c.type], vmax = aiVmax(c), pv = cannonPos(b, c), g = PXG, dir = Math.sign(p.x - pv[0]) || -1, e0 = ct.emin === undefined ? 5 : ct.emin, e1 = ct.emax === undefined ? 90 : ct.emax;
  if (fwdOnly(ct, c.band) && dir !== b.facing) return null;          // the target is behind a gun that cannot turn
  let tx = p.x, ty = p.y, res = null;
  for (let pass = 0; pass < 2; pass++) {            // second pass leads the target by the flight time of the first
    const ddx = Math.max(10, Math.abs(tx - pv[0])), up = pv[1] - ty;
    res = null;
    const kd = dragFor(ct, ct.shell || AMMO_ITEMS[0]).k;
    if (kd > 0) { res = aiSolve(c, kd, vmax, e0, e1, ddx, up); if (res === AI_WAIT) return AI_WAIT; }
    else if (e0 === e1) {                       // a gun with one fixed angle: only the speed can be chosen
      const th = e0 * rad, den = 2 * Math.cos(th) ** 2 * (ddx * Math.tan(th) - up);
      if (den <= 0) return null;
      const v = Math.sqrt(g * ddx * ddx / den); if (v > vmax) return null;
      res = { ang: th, v: Math.max(v, 100), t: ddx / (v * Math.cos(th)) };
    }
    for (let v = 500; v <= vmax && !res && kd <= 0; v += 60) {
      const disc = v * v * v * v - g * (g * ddx * ddx + 2 * up * v * v);
      if (disc < 0) continue;
      for (const sg of [-1, 1]) {            // the flat arc first, then the high one (a mortar can only throw high)
        const ang = Math.atan((v * v + sg * Math.sqrt(disc)) / (g * ddx)), e = ang / rad;
        if (e >= e0 && e <= e1) { res = { ang, v, t: ddx / (v * Math.cos(ang)) }; break; }
      }
    }
    if (!res) return null;
    tx = p.x + p.vx * res.t * 0.8; ty = p.y + p.vy * res.t * 0.8;
  }
  const err = (Math.random() + Math.random() - 1) * (sigmaDeg || 3) * rad * Math.sqrt(Math.abs(p.x - pv[0]) / 1000);          // ranging in: the error shrinks with every shot
  if (e0 === e1) return { aim: Math.atan2(-Math.sin(res.ang), dir * Math.cos(res.ang)) / rad, v: Math.min(vmax, res.v * (1 + err * 2)), ang: res.ang };          // the error goes into the powder instead
  let ang = clamp(res.ang + err, Math.max(e0, 1) * rad, Math.min(e1, 89) * rad);
  return { aim: Math.atan2(-Math.sin(ang), dir * Math.cos(ang)) / rad, v: res.v, ang };
}
function endRun(why) {
  if (S.over) return;
  S.over = true; S.result = why; S.overT = 0;
  if (!S.vs) { SH.best = Math.max(SH.best, S.score); SH.runs++; saveShared(); }
}
function showOverlay() {
  const box = mkEl("div", "position:fixed;left:50%;top:30%;transform:translate(-50%,0);width:430px;padding:18px 22px;background:rgba(10,24,40,0.86);" +
    "border:2px solid #7fb4e6;border-radius:8px;color:#fff;font:15px/1.4 monospace;z-index:10000", null, document.body);
  box.id = "cp-ui";
  const fail = S.result === "nofloat", won = S.result === "won";
  mkEl("div", "font-size:22px;font-weight:bold;margin-bottom:8px;color:" + (fail ? "#ff9a8a" : "#ffd27a"), fail ? "NOT SEAWORTHY" : won ? "VICTORY!" : "YOUR SHIP SANK", box);
  if (S.vs) {
    mkEl("div", "margin-bottom:12px;white-space:pre-wrap", (won ? "'" + S.vs.enemyName + "' went down." : fail ? "Your ship was underwater before the enemy came near." : "'" + S.vs.mineName + "' went down.") + "\n" + S.vs.mineName + "  vs  " + S.vs.enemyName, box);
    mkBtn(box, "Rematch", () => gotoScene("Main"));
    mkBtn(box, "Lobby", () => gotoScene("Lobby"));
    return;
  }
  mkEl("div", "margin-bottom:12px;white-space:pre-wrap",
    fail ? "Your ship was completely underwater before any enemy came near. The run is void (no score, no gold).\nGo back to the shipyard: use lighter blocks (cork/oak) or make the hull bigger."
      : "Ships sunk: " + S.score + "   Gold earned: " + S.earned + "\nBest: " + SH.best + "   Gold in bank: " + SH.gold, box);
  mkBtn(box, "Try again (same ship)", () => gotoScene("Main"));
  mkBtn(box, "Shipyard (edit the ship)", () => gotoScene("Dock"));
  mkBtn(box, "Lobby", () => gotoScene("Lobby"));
}
// ---- ammunition: batteries get holed by enemy shot and leak pieces into the sea; the ammo bar shows and selects what is left ----
function batteryHit(b, wx, wy, dmg) {
  if (!b.batts || !b.batts.length) return;
  const dx = wx - b.x, dy = wy - b.y, c = Math.cos(b.ang), sn = Math.sin(b.ang), lx = dx * c + dy * sn + b.cx, ly = -dx * sn + dy * c + b.cy;
  for (const bt of b.batts) {
    if (lx < bt.x0 - 4 || lx > bt.x1 + 4 || ly < bt.y0 - 4 || ly > bt.y1 + 4) continue;
    bt.dmg += dmg;
    if (!bt.hole && Math.random() < HOLE_P) { bt.hole = true; say("A battery was holed! Ammunition may be lost overboard"); fx(wx, wy, 0.5, 0.3, "255;200;90"); }
  }
}
function pickLoss(frac) {               // low damage: mostly the cheap small shot; heavy damage: anything, the expensive pieces too
  let tot = 0; const w = AMMO_ITEMS.map((a, i) => { const v = S.inv[i] > 0 ? Math.pow(1 / AMMO_META[i].val, 1 - frac) : 0; tot += v; return v; });
  if (tot <= 0) return -1;
  let r = Math.random() * tot; for (let i = 0; i < w.length; i++) { r -= w[i]; if (r <= 0) return i; }
  return w.findIndex((v) => v > 0);
}
function leakTick(b) {                  // every LEAK_EVERY seconds each holed battery may lose a piece; more damage = likelier, and bigger pieces
  for (const bt of b.batts || []) {
    if (!bt.hole) continue;
    const frac = Math.min(1, bt.dmg / bt.hp);
    if (Math.random() >= clamp(LEAK_BASE + 0.6 * frac, 0, 1)) continue;
    const i = pickLoss(frac); if (i < 0) continue;
    S.inv[i]--; S.hbDirty = true; say("Lost overboard: " + AMMO_ITEMS[i].name);
    const side = (bt.x0 + bt.x1) / 2 < b.cx ? bt.x0 : bt.x1, w = worldOf(b, side, bt.y1), o = runtimeScene.createObject(AMMO_ITEMS[i].obj);
    o.setScale((BALL_LOOK[AMMO_ITEMS[i].obj] || { k: 1 }).k); o.setPosition(w[0], w[1]); o.setZOrder(48);
    const ph = o.getBehavior("Physics2"); if (ph) { ph.setLinearVelocityX((side === bt.x0 ? -1 : 1) * 70 * (b.facing || 1)); ph.setLinearVelocityY(-30); }
    S.lost.push({ obj: o, t: 0, tw: 0, splashed: false });
  }
}
function updateLost(dt) {
  for (const l of S.lost) {
    l.t += dt; const o = l.obj, y = o.getCenterYInScene(), ph = o.getBehavior("Physics2");
    if (y > SEA - 6) {                  // in the water it sinks slowly and fades
      if (!l.splashed) { l.splashed = true; splash(o.getCenterXInScene(), 3, 2); }
      l.tw += dt; if (ph) { ph.setLinearVelocityY(Math.min(ph.getLinearVelocityY(), 110)); ph.setLinearVelocityX(ph.getLinearVelocityX() * 0.9); }
      if (o.setOpacity) o.setOpacity(Math.max(0, 255 * (1 - l.tw / 2.2)));
    }
    if (l.tw > 2.2 || l.t > 9) { o.deleteFromScene(); l.done = true; }
  }
  S.lost = S.lost.filter((l) => !l.done);
}
function buildAmmoBar() {
  for (const id of ["cp-ammo", "cp-ammobtn", "cp-exit"]) { const e = document.getElementById(id); if (e) e.remove(); }
  const ex = mkEl("button", "position:fixed;right:6px;top:6px;padding:4px 12px;font:12px monospace;color:#fff;background:rgba(80,30,24,0.85);border:1px solid #e69a7f;border-radius:4px;cursor:pointer;z-index:9998", "EXIT", document.body);          // leave the battle: tap twice so a stray touch cannot end the run
  ex.id = "cp-exit"; let armed = 0;
  ex.addEventListener("mouseenter", () => { S.uiHover = true; }); ex.addEventListener("mouseleave", () => { S.uiHover = false; }); ex.addEventListener("touchstart", () => { S.uiHover = true; }); ex.addEventListener("touchend", () => { S.uiHover = false; });
  ex.addEventListener("click", () => {
    if (!armed) { armed = 1; ex.textContent = "EXIT? tap again"; setTimeout(() => { armed = 0; ex.textContent = "EXIT"; }, 2500); return; }
    if (!S.over && !S.vs) { SH.best = Math.max(SH.best, S.score); saveShared(); }
    S.uiHover = false; gotoScene("Lobby");
  });
  const enter = () => { S.uiHover = true; }, leave = () => { S.uiHover = false; };
  const btn = mkEl("button", "position:fixed;left:50%;bottom:4px;transform:translateX(-50%);padding:3px 14px;font:12px monospace;color:#fff;background:rgba(20,50,80,0.85);border:1px solid #7fb4e6;border-radius:4px;cursor:pointer;z-index:9998", "AMMO ▲", document.body);
  btn.id = "cp-ammobtn";
  const bar = mkEl("div", "position:fixed;left:50%;bottom:30px;transform:translateX(-50%);display:none;gap:4px;padding:5px;background:rgba(10,24,40,0.82);border:2px solid #7fb4e6;border-radius:6px;z-index:9998;user-select:none", null, document.body);
  bar.id = "cp-ammo"; S.ammoBar = bar; S.ammoBtn = btn; S.slots = [];
  for (const el of [btn, bar]) { el.addEventListener("mouseenter", enter); el.addEventListener("mouseleave", leave); el.addEventListener("touchstart", enter); el.addEventListener("touchend", leave); el.addEventListener("touchcancel", leave); }
  btn.addEventListener("click", () => { S.hbOpen = !S.hbOpen; S.hbDirty = true; });
  bar.addEventListener("wheel", (e) => { if (e.preventDefault) e.preventDefault(); if (e.stopPropagation) e.stopPropagation(); S.ammo = (S.ammo + (e.deltaY > 0 ? 1 : -1) + AMMO_ITEMS.length) % AMMO_ITEMS.length; S.hbDirty = true; });
  AMMO_ITEMS.forEach((a, i) => {
    const m = AMMO_META[i], slot = mkEl("div", "width:58px;padding:3px 2px;text-align:center;font:11px monospace;color:#fff;border:2px solid #44627f;border-radius:4px;cursor:pointer;background:rgba(40,60,80,0.8)", null, bar);
    const dot = mkEl("div", "width:16px;height:16px;margin:0 auto 2px;border-radius:50%;background:" + m.col, null, slot), lbl = mkEl("div", "", m.ab, slot), cnt = mkEl("div", "font-weight:bold", "0", slot);
    slot.addEventListener("click", () => { S.ammo = i; S.hbDirty = true; });
    S.slots.push({ slot, dot, cnt });
  });
  refreshAmmoBar();
}
// ---- gun switches (right edge): one toggle per kind of gun in the ship; an OFF kind holds its fire when the others shoot
function buildGunPanel() {
  const old = document.getElementById("cp-guns"); if (old) old.remove();
  S.gunOff = {}; S.gunRows = [];
  const types = []; for (const c of S.player.cannons) if (types.indexOf(c.type) < 0) types.push(c.type);
  const panel = mkEl("div", "position:fixed;right:8px;top:34%;display:flex;flex-direction:column;gap:4px;padding:6px;background:rgba(10,24,40,0.78);border:2px solid #7fb4e6;border-radius:6px;z-index:9998;user-select:none;font:11px monospace;color:#fff;max-width:170px", null, document.body);
  panel.id = "cp-guns"; S.gunPanel = panel;
  const enter = () => { S.uiHover = true; }, leave = () => { S.uiHover = false; };
  for (const ev of ["mouseenter", "touchstart"]) panel.addEventListener(ev, enter); for (const ev of ["mouseleave", "touchend", "touchcancel"]) panel.addEventListener(ev, leave);
  mkEl("div", "text-align:center;color:#ffd27a", "GUNS  (click = on/off)", panel);
  const all = mkEl("div", "text-align:center;padding:2px;border:1px solid #44627f;border-radius:4px;cursor:pointer;background:rgba(40,60,80,0.8)", "ALL ON / OFF", panel);
  all.addEventListener("click", () => { const anyOn = types.some((t) => !S.gunOff[t]); for (const t of types) S.gunOff[t] = anyOn; refreshGunPanel(); });
  for (const t of types) {
    const row = mkEl("div", "padding:3px 5px;border:2px solid #44627f;border-radius:4px;cursor:pointer;background:rgba(40,60,80,0.8)", "", panel);
    row.addEventListener("click", () => { S.gunOff[t] = !S.gunOff[t]; refreshGunPanel(); });
    S.gunRows.push({ t, row });
  }
  refreshGunPanel();
}
function refreshGunPanel() {
  if (!S.gunRows) return;
  for (const o of S.gunRows) {
    const all = S.player.cannons.filter((c) => c.type === o.t), alive = all.filter((c) => c.alive).length, ready = all.filter((c) => c.alive && c.cd <= 0).length, off = !!S.gunOff[o.t];
    o.row.textContent = (off ? "OFF  " : "ON   ") + CANNONS[o.t].name + "  " + alive + "/" + all.length + (off || !alive ? "" : "  ready " + ready);
    o.row.style.borderColor = off ? "#8a3a2f" : alive ? "#3f9a5c" : "#44627f"; o.row.style.opacity = alive ? "1" : "0.45"; o.row.style.background = off ? "rgba(90,40,36,0.85)" : "rgba(30,70,50,0.85)";
  }
}
function refreshAmmoBar() {
  S.hbDirty = false; if (!S.ammoBar) return;
  S.ammoBar.style.display = S.hbOpen ? "flex" : "none"; S.ammoBtn.textContent = S.hbOpen ? "AMMO ▼" : "AMMO ▲";
  const used = S.inv.reduce((t, n, i) => t + n * AMMO_META[i].size, 0);
  S.slots.forEach((o, i) => { o.cnt.textContent = String(S.inv[i]); o.slot.style.borderColor = i === S.ammo ? "#ffd27a" : "#44627f"; o.slot.style.opacity = S.inv[i] > 0 ? "1" : "0.45"; });
  S.ammoBtn.title = "Magazine " + Math.round(used) + " / " + S.invCap + " units";
}
function runInit() {
  S.score = 0; S.wave = 1; S.spawnT = 6; S.ammo = 0; S.charge = 0; S.charging = false; S.over = false; S.result = null;
  S.grace = true; S.underT = 0; S.earned = 0; S.overT = 0;
  makeLayers();
  S.vs = game.__cpVs && game.__cpVs.on ? game.__cpVs : null;
  const fl = S.vs && S.vs.fleet, pEnt = fl ? (fl.a.find((e) => e.you) || fl.a[0]) : null;
  const pDes = fl ? pEnt.design : S.vs ? S.vs.mine : SH.design;
  const p = makeBody(cloneDesign(pDes), 0);
  let low = -1e9; for (const bl of p.blocks) for (const pt of bl.pts) low = Math.max(low, pt[1]);
  placeBody(p, 400, SEA - 16 - low);
  p.player = true; S.player = p; S.bodies.push(p);
  let hud = document.getElementById("cp-hud");
  if (!hud) {
    hud = mkEl("div", "position:fixed;top:8px;left:10px;color:#fff;font:15px/1.35 monospace;text-shadow:0 1px 3px #000,0 0 6px #000;pointer-events:none;white-space:pre;z-index:9999", null, document.body);
    hud.id = "cp-hud";
  }
  S.hud = hud;
  S.inv = ammoLoadout(pDes); S.invCap = ammoCapacity(pDes).total; S.lost = []; S.hbOpen = false; S.hbDirty = true; S.uiHover = false; p.battT = 0;
  buildAmmoBar(); buildGunPanel();
  S.vsFoes = null; S.vsAllies = null;
  if (S.vs && fl) { spawnFleet(p, S.vs); S.cam = { ox: 0, oy: 0, z: clamp(1000 / (S.vs.span + 500), CAM_ZMIN, 1), mx: 0, my: 0, drag: false }; S.spawnT = 0; S.msg = "FLEET BATTLE:  " + (1 + S.vsAllies.length) + " against " + S.vsFoes.length; S.msgT = 4; }
  else if (S.vs) { S.cam = { ox: 0, oy: 0, z: clamp(1000 / ((S.vs.dist || 1600) + 500), CAM_ZMIN, 1), mx: 0, my: 0, drag: false }; S.spawnT = 0; spawnEnemy(); S.vsEnemy = S.bodies[S.bodies.length - 1]; S.vsEnemy.x += 0; S.msg = "SHIP vs SHIP:  " + S.vs.mineName + "  against  " + S.vs.enemyName; S.msgT = 4; }
}
// camera: pinned to the ship, plus a free offset (pan) and a zoom of its own
const CAM_ZMIN = 0.025, CAM_ZMAX = 2.5;
function updateCamera(dt, p) {
  const c = S.cam || (S.cam = { ox: 0, oy: 0, z: 1, mx: 0, my: 0, drag: false });
  const wheel = input.getMouseWheelDelta ? input.getMouseWheelDelta() : 0;
  const baseYof = (z) => SEA - 200 / z;                             // keeps the waterline at the same place on screen
  const zoomAt = (f, sx, sy) => {                                    // zoom by f keeping the world point under screen point (sx, sy) where it is (the screen centre is 640, 360 of the 1280 x 720 view)
    const z0 = c.z, z1 = clamp(z0 * f, CAM_ZMIN, CAM_ZMAX); if (z1 === z0) return;
    const wx = p.x + 120 + c.ox + (sx - 640) / z0, wy = baseYof(z0) + c.oy + (sy - 360) / z0;
    c.z = z1; c.ox = wx - (sx - 640) / z1 - (p.x + 120); c.oy = wy - (sy - 360) / z1 - baseYof(z1);
  };
  const zx = input.getCursorX(), zy = input.getCursorY();
  if (wheel && !S.uiHover) zoomAt(Math.pow(1.0015, wheel), zx, zy);          // the wheel (and a two-finger pinch) zooms toward the cursor, so you can zoom right onto the opponent
  if (input.isKeyPressed(69)) zoomAt(Math.pow(1.9, dt), 640, 360);          // E in (about the screen centre)
  if (input.isKeyPressed(81)) zoomAt(1 / Math.pow(1.9, dt), 640, 360);      // Q out
  c.z = clamp(c.z, CAM_ZMIN, CAM_ZMAX);
  const sp = 700 * dt / c.z;
  if (input.isKeyPressed(74)) c.ox -= sp; if (input.isKeyPressed(76)) c.ox += sp;   // J L
  if (input.isKeyPressed(73)) c.oy -= sp; if (input.isKeyPressed(75)) c.oy += sp;   // I K
  const cx = input.getCursorX(), cy = input.getCursorY(), mid = input.isMouseButtonPressed(2);
  if (mid && c.drag) { c.ox -= (cx - c.mx) / c.z; c.oy -= (cy - c.my) / c.z; }
  c.drag = mid; c.mx = cx; c.my = cy;
  if (keyEdge(67)) { c.ox = 0; c.oy = 0; c.z = 1; say("Camera recentred"); }
  c.ox = clamp(c.ox, -6000, 6000);
  const viewH = 720 / c.z;
  const baseY = baseYof(c.z);
  c.oy = clamp(c.oy, -6000, WATER_BOTTOM - 600 - viewH / 2 - baseY);   // never reach the bottom of the sea
  layer.setCameraZoom(c.z, 0);
  layer.setCameraX(p.x + 120 + c.ox, 0);
  layer.setCameraY(baseY + c.oy, 0);
}
function vsHud(bar) {                          // one line per other ship of a fleet battle: allies first, then the enemy
  const nm = (b, d) => String(b.label || d).slice(0, 12).padEnd(12);
  const line = (b, tag) => { const dead = b.sunk || b.dead, f = dead ? 0 : hullFrac(b); return tag + " " + nm(b, tag) + " " + bar(f, 12) + " " + (dead ? "SUNK" : Math.round(100 * f) + "%  guns " + b.cannons.filter((c) => c.alive).length) + "\n"; };
  return (S.vsAllies || []).map((b) => line(b, "ALLY ")).join("") + (S.vsFoes || []).map((b) => line(b, "ENEMY")).join("");
}
function runUpdate(dt) {
  const p = S.player;
  if (S.msgT > 0) S.msgT -= dt;
  const camX = layer.getCameraX(0);
  simWater(dt); drawWater();

  // --- wind: slowly changes strength, and now and then swings round (fades out, flips, fades in) ---
  const W = S.wind;
  W.t += dt;
  if (W.fade) { W.speed -= dt * 0.3; if (W.speed <= 0.05) { W.dir = -W.dir; W.fade = false; W.t = 0; W.next = 45 + Math.random() * 45; say("The wind has turned!"); } }
  else { if (W.t > W.next) W.fade = true; W.speed = Math.min(W.base + 0.15 * Math.sin(S.t * 0.2), W.speed + dt * 0.3); }

  // --- player input ---
  let thr = 0, dirIn = 0, extra = null;
  if (!S.over) {
    if (input.isKeyPressed(65) || input.isKeyPressed(37)) dirIn -= 1;
    if (input.isKeyPressed(68) || input.isKeyPressed(39)) dirIn += 1;
    thr = OARS * dirIn;                       // oars / helm
    if (keyEdge(70)) { S.furled = !S.furled; say(S.furled ? "Sails furled" : "Sails set"); }
    for (let k = 0; k < AMMO_ITEMS.length; k++) if (input.isKeyPressed(k < 9 ? 49 + k : 48) && S.ammo !== k) { S.ammo = k; S.hbDirty = true; }
    const mp = layer.convertCoords(input.getCursorX(), input.getCursorY(), 0, [0, 0]);
    for (const c of p.cannons) {
      if (!c.alive) continue;
      const pv = cannonPos(p, c);
      let a = Math.atan2(mp[1] - pv[1], mp[0] - pv[0]) / rad;
      if (a > -5 && a <= 90) a = -5;
      if (a > 90 || a < -175) a = -175;
      if (fwdOnly(CANNONS[c.type], c.band) && (Math.cos(a * rad) >= 0) !== (p.facing > 0)) a = p.facing > 0 ? -89 : -91;          // it cannot turn round: the mouse behind the ship only lifts it
      c.aim = clampAim(a, CANNONS[c.type]);
    }
    const down = input.isMouseButtonPressed(0) && !(S.uiHover && !S.charging);        // a click on the ammo bar never fires
    const armed = p.cannons.filter((c) => c.alive && !S.gunOff[c.type]);            // only guns that are switched on count: with none on there is nothing to charge
    if (down && armed.length) { S.charging = true; S.chargeT = chargeTime(armed.filter((c) => c.cd <= 0).length ? armed.filter((c) => c.cd <= 0) : armed); S.charge = Math.min(1, S.charge + dt / S.chargeT); }
    else if (down) { S.charging = false; S.charge = 0; if (!S.offT || S.t - S.offT > 2) { S.offT = S.t; say(p.cannons.some((c) => c.alive) ? "All guns are switched OFF (panel on the right)" : "No guns left"); } }
    else if (S.charging) {
      S.charging = false;
      const am = AMMO_ITEMS[S.ammo];
      for (const c of p.cannons) if (c.alive && c.cd <= 0 && !S.gunOff[c.type]) fire(p, c, S.ammo, (CANNONS[c.type].shell || am).spd * CANNONS[c.type].spd * VMUL * dragFor(CANNONS[c.type], CANNONS[c.type].shell || am).boost * (300 + 700 * S.charge), c.aim + (Math.random() - 0.5) * 2);
      S.charge = 0;
    }
  }

  // --- batteries: leaks, balls overboard, the ammo bar ---
  p.battT += dt; if (p.battT >= LEAK_EVERY) { p.battT -= LEAK_EVERY; leakTick(p); }
  updateLost(dt); if (S.hbDirty) refreshAmmoBar();
  S.gpT = (S.gpT || 0) - dt; if (S.gpT <= 0) { S.gpT = 0.2; refreshGunPanel(); }

  // --- spawn enemies ---
  S.spawnT -= dt;
  const alive = S.bodies.filter((b) => b.team === 1 && !b.sunk && !b.debris).length;
  if (!S.vs && !S.over && S.spawnT <= 0 && alive < Math.min(4, 1 + S.wave)) { spawnEnemy(); S.spawnT = Math.max(5, 12 - S.wave); }

  if (S.vs && !S.over && S.vsFoes) { if (S.vsFoes.every((f) => f.sunk || f.dead)) endRun("won"); }
  else if (S.vs && !S.over && S.vsEnemy && (S.vsEnemy.sunk || S.vsEnemy.dead)) endRun("won");

  // --- the new rule: completely underwater before any enemy is near = not seaworthy ---
  if (S.grace && !S.over) {
    if (S.vs || S.balls.some((q) => q.team === 1) || S.bodies.some((b) => b.team === 1 && !b.debris && !b.sunk && Math.abs(b.x - p.x) < 1500)) S.grace = false;
    else if (S.t > 1.0 && fullyUnder(p)) { S.underT += dt; if (S.underT > 1.2) endRun("nofloat"); }
    else S.underT = 0;
  }

  // --- bodies ---
  S.aiBudget = 1;                    // new firing solutions the enemy may work out this frame
  for (const b of S.bodies) {
    b.age += dt;
    let th = b === p ? thr : 0;
    const tg = !b.player && !b.debris && !b.sunk && !S.over && (b.team === 1 || b.ally) ? (S.vsFoes ? aiTarget(b) : p) : null;
    if (tg) {
      const dx = tg.x - b.x, band = b.cannons.filter((c) => c.alive).length > 2 ? Math.max(90, 0.04 * b.ai.hold) : 0;
      let want = Math.abs(dx) - b.ai.hold; want = Math.abs(want) < band ? 0 : want - Math.sign(want) * band;       // a gunship holds its range and does not hunt back and forth
      th = clamp(want * 1.2, -THRUST, THRUST) * Math.sign(dx);
      if (S.vsFoes) th = aiSpace(b, th);
      const A = b.ai; A.t = (A.t || 0) - dt; if (A.t <= 0) { A.t = 0.5; aiThink(b, tg); }
      A.gap = (A.gap || 0) - dt;
      for (const c of b.cannons) if (c.alive) c.cd -= dt;
      const dist = Math.abs(dx);
      for (const gi of (A.guns && A.n > 2 ? A.guns : b.cannons.filter((c) => c.alive).map((c) => ({ c, r: aiGunReach(c) * 0.92 })))) {            // longest-reaching gun first: it opens the fight, the others join as the range closes
        const c = gi.c;
        if (!c.alive || c.cd > 0 || A.gap > 0 || dist > gi.r) continue;
        const sol = aiAim(b, c, tg, A.sigma === undefined ? (A.sigma = 5) : A.sigma);
        if (!sol || sol === AI_WAIT) continue;
        c.aim = sol.aim;
        fire(b, c, 0, sol.v, sol.aim);
        c.cd = (4.5 + Math.random() * 2.5) * CANNONS[c.type].reload;
        A.sigma = Math.max(0.8, A.sigma * 0.85);            // each shot gives it the range
        if (A.n > 2) A.gap = 0.3 + Math.random() * 0.3;            // a ripple, so the splash of one shows where the next should land
      }
    }
    if (b.player) for (const c of b.cannons) c.cd -= dt;
    if (!b.debris && !b.sunk) updateInside(b, dt);
    if (!b.debris && !b.sunk) { if (b.linkCheck) { b.linkCheck = false; integrity(b); } hangStep(b, dt); }
    if (!b.debris && !b.sunk) rigStep(b, dt, W, S.furled, (bb, kk) => hitMast(bb, kk, 1e9), (bb, rp, pt) => { fx(pt[0], pt[1], 0.3, 0.2, "230;210;160"); if (bb.player) say("A stay snapped!"); });
    if (!b.debris && !b.sunk && !b.rigDirty) for (const k of b.masts) {          // a rope-hung sail with a corner no longer tied has nothing to hold it up: it falls
      if (k.alive && isRopeSail(k) && k.sails && k.sails.some((sl) => sl.att && sl.att.some((v) => !v))) { mastBreak(b, k); if (b.player) say("A sail lost its rope and fell!"); }
    }
    stepBodySub(b, dt, surfaceY, b.sunk ? 0 : th, b === p && !b.sunk && !S.over ? sailForces(b, dirIn, W, S.furled) : null);
    if (b.debris) { b.life -= dt; if (b.life <= 0) b.dead = true; }
    else if (!b.sunk && !S.grace && fullyUnder(b)) { b.under += dt; if (b.under > 2) sinkBody(b); }
    else if (!fullyUnder(b)) b.under = 0;
    if (b.sunk) { b.sinkT += dt; if (b.sinkT > 6 && b !== p) b.dead = true; }
  }
  S.bodies = S.bodies.filter((b) => !b.dead);
  for (const b of S.bodies) updateFires(b, dt);

  // --- projectiles ---
  for (const ball of S.balls) {
    ball.age += dt;
    const ph = ball.obj.getBehavior("Physics2"), bx = ball.obj.getCenterXInScene(), by = ball.obj.getCenterYInScene();
    const speedNow = Math.hypot(ph.getLinearVelocityX(), ph.getLinearVelocityY());
    if (!ball.hit) {                       // no grace period: a ball fired at a ship alongside hits it at once. Swept along the path so a fast ball cannot skip through a hull
      const x0 = ball.px === undefined ? bx : ball.px, y0 = ball.py === undefined ? by : ball.py;
      const ns = Math.max(1, Math.min(14, Math.ceil(Math.hypot(bx - x0, by - y0) / Math.max(6, ball.r))));
      done: for (let q = 1; q <= ns; q++) {
        ball.sx = x0 + (bx - x0) * q / ns; ball.sy = y0 + (by - y0) * q / ns;
        for (const b of S.bodies) {
          if (b.team === ball.team || b.debris || b.sunk) continue;
          if (ballHitsBody(ball, b)) break done;
        }
      }
      ball.sx = ball.sy = undefined;
    }
    if (ball.ammo.fire && !ball.hit && S.fx.length < 260 && (ball.trailT = (ball.trailT || 0) + dt) > 0.05) { ball.trailT = 0; fx(bx, by, 0.3, 0.35, "255;130;30"); }
    ball.px = bx; ball.py = by;
    if (ball.spin && !ball.hit) ball.obj.setAngle((ball.a0 || 0) + ball.age * ball.spin);
    if (!ball.hit && ball.k > 0 && speedNow > 1) { const f = 1 / (1 + ball.k * speedNow * dt); ph.setLinearVelocityX(ph.getLinearVelocityX() * f); ph.setLinearVelocityY(ph.getLinearVelocityY() * f); }          // air drag
    ball.last = Math.max(speedNow, 0);
    const wy = surfaceY(bx);
    if (by > wy + 8 && !ball.splashed) {
      ball.splashed = true;
      splash(bx, clamp((speedNow / 60) * 0.45, 2, 6), 2);
      fx(bx, wy, 0.35, 0.3, "170;210;255");
      if (ball.ammo.blast && !ball.hit) { explode(bx, wy, ball.ammo); ball.dead = true; }
    }
    if (by > wy + 70 || ball.age > (S.vs ? 22 : 9) || (ball.hit && ball.age > 4) || Math.abs(bx - p.x) > 3000 + 1500 / S.cam.z + (S.vs ? 1.6 * (S.vs.span || S.vs.dist) : 0) + 4000) ball.dead = true;
    if (ball.dead) ball.obj.deleteFromScene();
  }
  S.balls = S.balls.filter((b) => !b.dead);

  // --- effects ---
  for (const e of S.fx) {
    e.t += dt;
    const k = e.t / e.life;
    e.obj.setScale(e.scale * (0.4 + k));
    e.obj.setOpacity(255 * Math.max(0, 1 - k));
    if (e.t >= e.life) { e.obj.deleteFromScene(); e.done = true; }
  }
  S.fx = S.fx.filter((e) => !e.done);
  updateSplinters(dt);

  // --- camera + drawing ---
  updateCamera(dt, p);
  { const vz = S.cam ? S.cam.z : 1, vcx = layer.getCameraX(0), vcy = layer.getCameraY(0), vw = (layer.getCameraWidth ? layer.getCameraWidth(0) : 1280 / vz) || 1280 / vz, vh = (layer.getCameraHeight ? layer.getCameraHeight(0) : 720 / vz) || 720 / vz;
    setView(vcx, vcy, vw, vh, vz);
    for (const b of S.bodies) { if (Math.abs(b.x - vcx) > vw / 2 + (b.rad || 300) + 200 || Math.abs(b.y - vcy) > vh / 2 + (b.rad || 300) + 200) continue; drawBody(S.gfx, b, b.debris ? Math.round(255 * clamp(b.life / 3, 0.2, 1)) : 255); } }          // a ship far outside the view is not drawn at all
  drawSplinters(S.gfx);
  fxStep(dt); fxDraw(S.gfx, S.gfxA);

  // --- HUD / result ---
  const bar = (v, n) => "#".repeat(Math.round(clamp(v, 0, 1) * n)).padEnd(n, ".");
  const guns = p.cannons.filter((c) => c.alive).length;
  S.hud.textContent =
    "HULL  " + bar(hullFrac(p), 20) + "  " + Math.round(hullFrac(p) * 100) + "%   guns: " + guns + (p.cannons.some((c) => c.alive && S.gunOff[c.type]) ? " (" + p.cannons.filter((c) => c.alive && !S.gunOff[c.type]).length + " on)" : "") + "\n" +
    (p.leaks && p.leaks.length ? "WATER " + bar(p.water / Math.max(0.01, p.wres), 20) + "  " + Math.round(100 * p.water / Math.max(0.01, p.wres)) + "%   leaks: " + p.leaks.length + (p.wetLeaks ? " (" + p.wetLeaks + " under water!)" : "") + "\n" : "") +
    "POWER " + bar(S.charge, 20) + (S.charging && S.chargeT ? " " + S.chargeT.toFixed(1) + "s" : "") + "   firing now: " + p.cannons.filter((c) => c.alive && !S.gunOff[c.type] && c.cd <= 0).length + " ready of " + p.cannons.filter((c) => c.alive && !S.gunOff[c.type]).length + " on\n" +
    "AMMO  [" + (S.ammo + 1) + ":" + AMMO_ITEMS[S.ammo].name + "] x" + S.inv[S.ammo] + "   (keys 1-9 and 0, or the ammo bar below)\n" +
    (S.vsFoes ? vsHud(bar) : S.vs ? "ENEMY " + bar(S.vsEnemy ? hullFrac(S.vsEnemy) : 0, 20) + "  " + Math.round(100 * (S.vsEnemy ? hullFrac(S.vsEnemy) : 0)) + "%   guns: " + (S.vsEnemy ? S.vsEnemy.cannons.filter((c) => c.alive).length : 0) + "\n" : "SCORE " + S.score + "   WAVE " + S.wave + "   GOLD " + SH.gold + "\n") +
    "WIND  " + (W.dir > 0 ? ">>>" : "<<<") + " " + W.speed.toFixed(1) + (W.fade ? " (shifting)" : "") + "   sails: " + (S.furled ? "FURLED" : "set") + "  masts: " + p.masts.filter((k) => k.alive).length + "\n" +
    (typeof window !== "undefined" && window.CPHost && window.CPHost.touchUi ? "hold a finger = charge, lift = fire (aim at your finger)  two fingers = pan / pinch zoom" : "A/D sail (square sails need a following wind)  F furl  wheel/Q/E zoom  IJKL or middle-drag pan  C recentre  hold mouse = charge, release = fire") +
    (S.grace && !S.over ? "\nSea trial: your ship must stay afloat until the enemy arrives..." : "") +
    (S.msgT > 0 ? "\n" + S.msg : "");
  if (S.over) {
    S.overT += dt;
    if (S.overT > (S.result === "nofloat" ? 0.3 : 1.2) && !S.overlay) { S.overlay = true; showOverlay(); }
    if (input.isKeyPressed(82)) gotoScene("Main");
  }
}
