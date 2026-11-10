const load = require('./refjs.js');
const L = load(['makeBody', 'pruneDesign', 'cloneDesign', 'pruneInterior', 'designProblems', 'stepBodySub', 'rigStep', 'sailForces', 'placeBody', 'worldPts', 'SEA', 'computeProps']);
const fs = require('fs');
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined || (typeof v === 'number' && !isFinite(v)) ? null : v)));
const designs = [];
for (const f of ['test_fortress2.json', 'test_ships.json']) for (const s of JSON.parse(fs.readFileSync('/home/claude/cannon_pool/tools/' + f)).ships) designs.push(s.design);
const seaD = (d0) => { let d = L.pruneDesign(d0); if (d.decks || d.beams) { d = L.cloneDesign(d); L.pruneInterior(d); } d._broken = !!L.designProblems(d).disconnected; return d; };
const out = { cases: [] };
designs.slice(+process.env.A||0, +process.env.B||99).forEach((d0, di0) => { const di = di0 + (+process.env.A||0);
  for (const team of [0, 1]) {
    const sea = seaD(d0), seaCopy = JSON.parse(JSON.stringify(sea));
    const b = L.makeBody(JSON.parse(JSON.stringify(d0)), team);
    let low = -1e9; for (const bl of b.blocks) for (const p of bl.pts) low = Math.max(low, p[1]);
    L.placeBody(b, 400, L.SEA - 16 - low);
    const props = () => ({ M: b.M, I: b.I, cx: b.cx, cy: b.cy, x: b.x, y: b.y, ang: b.ang, vx: b.vx, vy: b.vy, w: b.w, water: b.water || 0 });
    const c = { di, team, sea: seaCopy, init: clean({ M: b.M, I: b.I, cx: b.cx, cy: b.cy, maxHp: b.maxHp, rad: b.rad, wres: b.wres, wx: b.wx, wy: b.wy, nblocks: b.blocks.length, nout: b.outline.length,
      blocks: b.blocks.map((k) => ({ n: k.pts.length, area: k.area, gx: k.gx, gy: k.gy, io: k.io, hp: k.hp, src: k.src, pts: k.pts })),
      cannons: b.cannons.map((k) => ({ host: b.blocks.indexOf(k.host), aim: k.aim, hp: k.hp })),
      masts: b.masts.map((k) => ({ hp: k.hp, rust: k.rust, host: b.blocks.indexOf(k.host), sailF: k.sailF, slackS: k.slackS, pulls: k.pulls, sails: k.sails })),
      ropes: b.ropes.map((r) => ({ kind: r.kind, hb: r.hb, mm: r.mm, corners: r.corners, ea: r.ea, eb: r.eb, L0: r.L0, alive: r.alive })), idz: !!b.idz }), traj: [], sx0: b.x, sy0: b.y, ang0: b.ang };
    const wind = { dir: 1, speed: 0.9 };
    for (let i = 0; i < 360; i++) {
      const t = i / 60, surf = (x) => L.SEA + 8 * Math.sin(x * 0.01 + t) + 3 * Math.sin(x * 0.027 - t * 1.3);
      const w = i === 150 ? { dir: -1, speed: 1.1 } : wind; if (i === 150) { wind.dir = -1; wind.speed = 1.1; }
      L.rigStep(b, 1 / 60, wind, false, (bb, k) => { k.alive = false; bb.dirty = true; }, () => {});
      const dir = i < 180 ? 1 : -1;
      L.stepBodySub(b, 1 / 60, surf, team === 0 ? 40 * dir : 0, team === 0 ? L.sailForces(b, dir, wind, false) : null);
      if (i % 30 === 29) c.traj.push(clean({ i, p: props(), masts: b.masts.map((k) => ({ phi: k.phi, om: k.om, alive: k.alive })), ropes: b.ropes.map((r) => [r.alive, r.T]) }));
    }
    out.cases.push(c);
  }
});
fs.writeFileSync('/home/claude/jv/test/ref_body.json', JSON.stringify(out));
console.log(out.cases.length);
