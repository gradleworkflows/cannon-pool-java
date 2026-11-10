const { chromium } = require('playwright'); const fs = require('fs'); const OUT = process.argv[2] || '/tmp/bake2';
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1200, height: 1000 } }); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto('file://'+require('path').resolve(__dirname,'rig_bench.html')+''); await p.waitForTimeout(500);
  fs.mkdirSync(OUT, { recursive: true }); const meta = {};
  for (const n of ['idle', 'guard', 'block', 'hit', 'climb', 'hang', 'air', 'overhead', 'slash', 'thrust', 'backhand', 'rising', 'pommel']) {
    const r = await p.evaluate(n => window.bakeAction(n), n); meta[n] = r.map(f => ({ hx: f.hx, hy: f.hy, wang: f.wang }));
    r.forEach((f, i) => fs.writeFileSync(`${OUT}/${n}_${String(i).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64')));
  }
  fs.writeFileSync('/tmp/bake2/meta.json', JSON.stringify(meta)); console.log(errs.join('\n') || 'no errors', Object.entries(meta).map(([k, v]) => k + ':' + v.length).join(' ')); await b.close();
})();
