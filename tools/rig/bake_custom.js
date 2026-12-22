// usage: node bake_custom.js anims.json outdir   -- bakes every animation of an export from the Animator for the captain and all crew characters
const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const [src, out] = process.argv.slice(2); const txt = fs.readFileSync(src, 'utf8');
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1200, height: 1000 } });
  await p.goto('file://' + require('path').resolve(__dirname, 'rig_bench.html')); await p.waitForTimeout(500);
  await p.evaluate(() => { window.BW = 600; }); await p.evaluate(t => importLib(t), txt); const names = await p.evaluate(() => LIBRARY().map(a => a.name));
  const ids = await p.evaluate(() => Object.keys(CHARS));
  for (const id of [null, ...ids]) { const BS = id ? 0.5 : 1, dir = `${out}/${id || 'cap'}`; fs.mkdirSync(dir, { recursive: true }); if (id) await p.evaluate(id => new Promise(r => window.loadChar(id, r)), id); const meta = {};
    for (let i = 0; i < names.length; i++) { const r = await p.evaluate(([i, bs]) => window.bakeAnim(i, bs), [i, BS]); const nm = names[i].replace(/[^A-Za-z0-9]+/g, '_'); meta[nm] = r.map(f => ({ hx: f.hx, hy: f.hy, wang: f.wang, t: f.t }));
      r.forEach((f, k) => fs.writeFileSync(`${dir}/${nm}_${String(k).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64'))); }
    fs.writeFileSync(`${dir}/meta.json`, JSON.stringify(meta)); console.log(id || 'cap', 'done'); }
  await b.close();
})();
