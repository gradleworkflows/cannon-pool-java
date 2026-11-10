const load = require('./refjs.js');
const L = load(['S', 'stepWater', 'splash', 'surfaceY', 'COL_W'], ['woods', 'parts', 'core', 'timbers', 'interior', 'struct', 'water']);
const out = { snaps: [] }; let s = 99; const rnd = () => { s = (s * 1664525 + 1013904223) >>> 0; return s / 4294967296; };
const S = L.S; S.t = 0;
for (let f = 0; f < 720; f++) {
  const dt = f % 97 < 20 ? 1 / 30 : 1 / 60; S.t += dt;
  if (f % 23 === 0) { const x = (rnd() - 0.5) * 1800, v = 2 + rnd() * 6, r = 1 + Math.floor(rnd() * 5); L.splash(x, v, r); out.snaps.push({ sp: [f, x, v, r] }); }
  L.stepWater(dt, Math.floor((-900) / L.COL_W), Math.floor(900 / L.COL_W));
  if (f % 60 === 59) { const ys = []; for (let x = -1000; x <= 1000; x += 100) ys.push(L.surfaceY(x)); out.snaps.push({ f, t: S.t, ys }); }
}
require('fs').writeFileSync('/home/claude/jv/test/ref_water.json', JSON.stringify(out)); console.log(out.snaps.length);
