const load = require('./refjs2.js');
const L = load(['makeBody', 'pruneDesign', 'cloneDesign', 'pruneInterior', 'designProblems', 'placeBody', 'ballHitsBody', 'integrity', 'hangStep', 'updateInside', 'updateFires', 'updateSplinters', 'AMMO_ITEMS', 'BALL_LOOK', 'S', 'SEA', 'surfaceY', 'worldPts', 'hullFrac', 'splash']);
const fs = require('fs');
let cnt = 0;
function mulberry32(a) { return function () { cnt++; let t = a += 0x6D2B79F5; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined || (typeof v === 'number' && !isFinite(v)) ? null : v)));
const designs = [];
for (const f of ['test_fortress2.json', 'test_ships.json']) for (const s of JSON.parse(fs.readFileSync('/home/claude/cannon_pool/tools/' + f)).ships) designs.push(s.design);
const seaD = (d0) => { let d = L.pruneDesign(d0); if (d.decks || d.beams) { d = L.cloneDesign(d); L.pruneInterior(d); } d._broken = !!L.designProblems(d).disconnected; return d; };
const DENS = { BallRound: 12, BallSmall: 12, BallHeavy: 16, BallChain: 8, BallChain4: 8, BallBar: 10, BallBarrel: 5, BallShell: 16, BallRodman: 22, BallJaivana: 20, BallMallet: 24 };
const DIRS = [[0.9, 0.1], [-0.95, -0.2], [0.8, 0.5], [-0.7, 0.6], [1, -0.3], [-1, 0.05], [0.6, -0.7], [0.97, 0.2]];
const SEED = 12345;
const out = { cases: [] };
const A = +process.env.A || 0, B = +process.env.B || 99;
designs.slice(A, B).forEach((d0, di0) => {
  const di = di0 + A;
  Math.random = mulberry32(SEED + di); cnt = 0;
  const S = L.S; S.bodies = []; S.spl = S.spl || []; S.spl.length = 0; S.fx = []; S.balls = []; S.t = 0;
  const sea = seaD(d0), seaCopy = JSON.parse(JSON.stringify(sea));
  const b = L.makeBody(JSON.parse(JSON.stringify(d0)), 0);
  let low = -1e9; for (const bl of b.blocks) for (const p of bl.pts) low = Math.max(low, p[1]);
  L.placeBody(b, 400, L.SEA - 16 - low); b.player = true; S.player = b; S.bodies.push(b); S.vs = true;
  const snap = (tag) => clean({ tag, rng: cnt, nbod: S.bodies.length, spl: S.spl.length, fx: S.fx.length, sy: [L.surfaceY(b.x - 150), L.surfaceY(b.x), L.surfaceY(b.x + 150)], score: S.score,
    main: { nb: b.blocks.length, alive: b.blocks.filter((k) => k.alive).length, maxHp: b.maxHp, frac: L.hullFrac(b), sunk: b.sunk, lc: !!b.linkCheck, voids: b.voids.length, voidA: b.voids.reduce((t, R) => t + Math.abs(R.reduce((s, p, i) => s + (p[0] * R[(i + 1) % R.length][1] - R[(i + 1) % R.length][0] * p[1]), 0) / 2), 0),
      blocks: b.blocks.map((k) => [k.alive ? 1 : 0, k.pts.length, k.area, k.gx, k.gy, k.hp, k.maxHp]), leaks: b.leaks.map((l) => [l.x, l.y, l.A]), water: b.water, fires: b.fires ? b.fires.map((f) => f.kind + ':' + Math.round(f.t * 100)) : [],
      hang: b.hang ? b.hang.length : 0, masts: b.masts.map((k) => [k.alive ? 1 : 0, k.tear, k.holes.length, k.hp, k.sailGone ? 1 : 0]), cannons: b.cannons.map((k) => [k.alive ? 1 : 0, k.hp]), ropes: b.ropes.filter((r) => !r.alive).length,
      idz: b.idz ? { decks: b.idz.decks.map((D) => [D.x0, D.x1, D.wear || 0]), beams: b.idz.beams.map((B2) => [B2.a[0], B2.a[1], B2.b[0], B2.b[1]]) } : null, paint: b.paint.length, vx: b.vx, vy: b.vy, w: b.w, x: b.x, y: b.y, ang: b.ang },
    deb: S.bodies.filter((k) => k !== b).map((k) => ({ nb: k.blocks.length, x: k.x, y: k.y, vx: k.vx, vy: k.vy, w: k.w, life: k.life, M: k.M, debris: !!k.debris, team: k.team })) });
  const c = { di, sea: seaCopy, snaps: [snap('init')] };
  for (let k = 0; k < 16; k++) {
    const alive = b.blocks.map((q, i) => (q.alive ? i : -1)).filter((i) => i >= 0); if (!alive.length) break;
    const tb = b.blocks[alive[(k * 7 + 3) % alive.length]], g = L.worldPts(b, tb).reduce((s, p) => [s[0] + p[0] / tb.pts.length, s[1] + p[1] / tb.pts.length], [0, 0]);
    const dd = DIRS[k % DIRS.length], dl = Math.hypot(dd[0], dd[1]), dx = dd[0] / dl, dy = dd[1] / dl, am = L.AMMO_ITEMS[k % 10], look = L.BALL_LOOK[am.obj], r = look.r, mass = DENS[am.obj] * Math.PI * (r / 100) * (r / 100), speed = 700 + 90 * (k % 5);
    const ph = { vx: dx * speed, vy: dy * speed };
    const ball = { obj: { getBehavior: () => ({ getMass: () => mass, getLinearVelocityX: () => ph.vx, getLinearVelocityY: () => ph.vy, setLinearVelocityX: (v) => { ph.vx = v; }, setLinearVelocityY: (v) => { ph.vy = v; } }) }, team: 1, ammo: am, dmul: 1.6, age: 0, hit: false, last: speed, r, k: 0 };
    if (process.env.DBGP) console.log('HIT', k, 'tb', b.blocks.indexOf(tb), am.name); let hitAt = -1; for (let t = -500; t <= 700; t += 4) { ball.sx = g[0] + dx * t; ball.sy = g[1] + dy * t; if (L.ballHitsBody(ball, b)) { hitAt = t; break; } }
    ball.sx = undefined;
    const hi = { k, ammo: am.name, hitAt, tb: b.blocks.indexOf(tb), dead: !!ball.dead, bvx: ph.vx, bvy: ph.vy };
    if (b.linkCheck) { b.linkCheck = false; L.integrity(b); }
    L.hangStep(b, 0.5); L.updateInside(b, 0.5); L.updateFires(b, 0.5); L.updateSplinters(0.016);
    const s = snap('hit' + k); s.hi = hi; c.snaps.push(s);
  }
  out.cases.push(c);
});
fs.writeFileSync('/home/claude/jv/test/ref_break' + (process.env.A ? '_' + process.env.A : '') + '.json', JSON.stringify(out));
console.log(out.cases.length, 'cases');
