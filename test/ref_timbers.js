const load = require('./refjs.js');
const L = load(['TIMBERS', 'STRUCT_MATS', 'matOf', 'woodFx', 'mastWoodHp', 'mastWoodMass', 'structOf', 'TIMBER_OAK']);
const fs = require('fs');
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined ? null : v)));
const out = { oak: L.TIMBER_OAK, n: L.STRUCT_MATS.length,
  t: L.STRUCT_MATS.map((t) => ({ i: t.i, name: t.name, h: t.h, dens: t.dens, hp: t.hp, cost: t.cost, kg: t.kg, fx: t.fx, col: t.col })),
  mat: [], fx: [], mh: [], mm: [], so: [] };
for (const mat of ['oak', 'iron', 'stone', 'steel']) for (const w of [undefined, -1, 0, 3, 10, 22, 23, 99]) {
  if (!require('./refjs.js').MATS_OK && false) continue;
  try { const r = L.matOf({ mat, wood: w }); out.mat.push({ mat, w: w === undefined ? null : w, r: clean({ name: r.name, dens: r.dens, hp: r.hp, cost: r.cost, col: r.col, tex: r.tex, tim: !!r.timber }) }); } catch (e) { }
}
for (const w of [-1, 0, 5, 17, 22, 23]) { out.fx.push({ w, r: clean(L.woodFx({ mat: 'oak', wood: w })) }); out.fx.push({ w, o: 1, r: clean(L.woodFx({ mat: 'x', wood: w })) }); out.mh.push({ w, r: L.mastWoodHp({ wood: w }) }); out.mm.push({ w, r: L.mastWoodMass({ wood: w }) }); out.so.push({ w, i: L.structOf(w).i }); }
fs.writeFileSync('/home/claude/jv/test/ref_timbers.json', JSON.stringify(out));
console.log(out.n, out.mat.length);
