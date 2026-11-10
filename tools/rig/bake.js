// Bakes the cut-out rig into transparent PNG frames: node bake.js [outDir]  (needs playwright). Then crop + write res/art/captain/rig and captain.json (see README 'Captain rig').
const { chromium } = require('playwright'); const fs = require('fs'); const OUT = process.argv[2] || '/tmp/bake';
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1200, height: 1000 } }); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto('file://'+require('path').resolve(__dirname,'rig_bench.html')+''); await p.waitForTimeout(500);
  const res = {};
  for (const [m, n] of [['walk', 38], ['run', 21]]) res[m] = await p.evaluate(([m, n]) => window.bakeCycle(m, n), [m, n]);
  fs.mkdirSync(OUT, { recursive: true });
  for (const m in res) res[m].forEach((f, i) => fs.writeFileSync(`${OUT}/${m}_${String(i).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64')));
  fs.writeFileSync(''+(process.argv[2]||'/tmp/bake')+'/meta.json', JSON.stringify(Object.fromEntries(Object.entries(res).map(([m, a]) => [m, a.map(f => ({ hx: f.hx, hy: f.hy, ph: f.ph }))]))));
  console.log(errs.join('\n') || 'no errors', res.walk.length, res.run.length); await b.close();
})();
