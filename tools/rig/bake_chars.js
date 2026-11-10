const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1200, height: 1000 } }); const errs = [];
  p.on('pageerror', e => errs.push(e.message));
  await p.goto('file:///tmp/claude-0/-home-claude/d2f376ff-5dfa-5860-97ee-f60fff388a81/scratchpad/cut_bench.html'); await p.waitForTimeout(500);
  const BS = 0.5, ids = await p.evaluate(() => Object.keys(CHARS)); const acts = ['idle', 'guard', 'block', 'hit', 'climb', 'hang', 'air', 'overhead', 'slash', 'thrust', 'backhand', 'rising', 'pommel'];
  for (const id of ids) {
    await p.evaluate(id => new Promise(r => window.loadChar(id, r)), id); const dir = `/tmp/bakeC/${id}`; fs.mkdirSync(dir, { recursive: true }); const meta = {};
    for (const [m, n] of [['walk', 38], ['run', 21]]) { const r = await p.evaluate(([m, n, bs]) => window.bakeCycle(m, n, bs), [m, n, BS]); meta[m] = r.map(f => ({ hx: f.hx, hy: f.hy, wang: 60 })); r.forEach((f, i) => fs.writeFileSync(`${dir}/${m}_${String(i).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64'))); }
    for (const a of acts) { const r = await p.evaluate(([a, bs]) => window.bakeAction(a, bs), [a, BS]); meta[a] = r.map(f => ({ hx: f.hx, hy: f.hy, wang: f.wang })); r.forEach((f, i) => fs.writeFileSync(`${dir}/${a}_${String(i).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64'))); }
    fs.writeFileSync(`${dir}/meta.json`, JSON.stringify(meta)); console.log(id, 'done');
  }
  console.log(errs.join('\n') || 'no errors'); await b.close();
})();
