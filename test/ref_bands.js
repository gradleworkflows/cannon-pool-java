const load = require('./refjs.js');
const L = load(['bandPolys', 'bandTAt', 'bandYAt', 'splineAt', 'bandCurved']);
const fs = require('fs');
const d = JSON.parse(fs.readFileSync('/home/claude/cannon_pool/tools/test_fortress2.json', 'utf8'));
const ship = d.ships ? d.ships[0].design : d;
const synth = [
  { y: 450, t: 30, c: 1, x0: -300, x1: 300, cv: 20 },
  { y: 470, t: 20, c: 2, x0: -300, x1: 300, cv: 10, cf: -25 },
  { y: 440, t: 14, c: 3, x0: -200, x1: 400, tv: 12, tf: 20, rt: 4 },
  { y: 430, t: 16, c: 4, x0: -300, x1: 300, pts: [[-200, 0], [0, 25], [150, -10]], tp: [[-100, 6], [100, -4]] },
  { y: 460, t: 24, c: 5, x0: -300, x1: 300, zz: true, zl: 20, zh: 10, ea: -150, eb: 220 },
  { y: 420, t: 18, c: 6, ea: -250, eb: 250, cv: 8, x0: -400, x1: 400 },
  { y: 500, t: 40, c: 0 },
  { y: 480, t: 10, c: 8, trim: 0, rt: -10, x0: -100, x1: 100 },
];
const cases = [{ blocks: ship.blocks, bands: ship.bands }, { blocks: ship.blocks, bands: synth }];
const out = cases.map((c) => ({ polys: L.bandPolys(c.blocks, c.bands).map((q) => ({ bi: q.bi, blk: q.blk, pts: q.pts, edges: q.edges || null })), probes: c.bands.map((bd) => [-250, -10, 0, 33, 180, 399].map((x) => [L.bandTAt(bd, x), L.bandYAt(bd, x)])) }));
fs.writeFileSync('/home/claude/jv/test/ref_bands.json', JSON.stringify({ synth, out }));
console.log(out.map((o) => o.polys.length));
