const load = require('./refjs.js');
const L = load(['CANNONS', 'MATS', 'AMMO_ITEMS', 'AMMO_META', 'ballFlight', 'dragK0', 'dragFor', 'dragSolve', 'clampAim', 'portSize', 'bandBarrel', 'fwdOnly']);
const fs = require('fs');
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined ? null : v)));
const out = { cannons: clean(L.CANNONS.map((c) => ({ name: c.name, dr: c.dr, mass: c.mass, hp: c.hp, len: c.len, wid: c.wid, dmg: c.dmg, spd: c.spd, reload: c.reload, cost: c.cost, cal: c.cal, space: c.space, decks: c.decks, rec: c.rec, emin: c.emin, emax: c.emax, ph: c.ph, trail: c.trail, sk: c.sk, side: c.side, fwd: c.fwd, art: c.art, art0: c.art0, art2: c.art2, art3: c.art3, look: c.look, sideArt: c.sideArt, shell: c.shell ? c.shell.name : null, blast: typeof c.blast === 'string' ? c.blast : null }))),
  ammo: clean(L.AMMO_ITEMS.map((a) => ({ name: a.name, obj: a.obj, spd: a.spd, dmg: a.dmg, hull: a.hull, can: a.can, reload: a.reload, mast: a.mast, rope: a.rope, blast: a.blast || null, fire: a.fire || null }))),
  mats: clean(Object.entries(L.MATS).map(([k, m]) => ({ k, name: m.name, dens: m.dens, hp: m.hp, cost: m.cost, col: m.col, tex: m.tex }))),
  flight: [[0, 1000, 0.7, 0, true], [0.0003, 1500, 0.5, 0, true], [0.0005, 1200, 0.3, 900, false], [0.001, 2000, 0.9, 700, false]].map((a) => clean(L.ballFlight(...a))),
  dk0: [0.2, 0.432, 0.7, 0.864].map((r) => L.dragK0(r)),
  dfor: L.CANNONS.map((c) => clean(L.dragFor(c, null))).concat(L.CANNONS.map((c) => clean(L.dragFor(c, L.AMMO_ITEMS[7])))),
  solve: [], clamp: []
};
for (const ci of [1, 4, 6, 9, 11]) for (const [dx, up] of [[400, 0], [900, -60], [1500, 100], [2500, -200], [4000, 0]]) {
  const c = L.CANNONS[ci], d = L.dragFor(c, null), vmax = c.spd * L.AMMO_ITEMS[0].spd * 1800 * d.boost, e0 = c.emin === undefined ? 5 : c.emin, e1 = c.emax === undefined ? 90 : c.emax;
  out.solve.push({ ci, dx, up, k: d.k, vmax, e0, e1, r: clean(L.dragSolve(d.k, vmax, e0, e1, dx, up)) });
}
for (const ci of [1, 4, 6, 9, 11]) for (const a of [-5, -30, -60, -89, -120, -150, -175, 10, 190]) out.clamp.push({ ci, a, r: L.clampAim(a, L.CANNONS[ci]), port: L.portSize(L.CANNONS[ci]), bb: L.bandBarrel(L.CANNONS[ci], a), fwd: [L.fwdOnly(L.CANNONS[ci], true), L.fwdOnly(L.CANNONS[ci], undefined)] });
fs.writeFileSync('/home/claude/jv/test/ref_data.json', JSON.stringify(out));
console.log('solve cases', out.solve.length, 'non-null', out.solve.filter((s) => s.r).length);
