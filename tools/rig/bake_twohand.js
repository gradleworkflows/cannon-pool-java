const { chromium } = require('playwright'); const fs = require('fs');
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: 1200, height: 1000 } }); const errs = []; p.on('pageerror', e => errs.push(e.message));
  await p.goto('file:///tmp/claude-0/-home-claude/d2f376ff-5dfa-5860-97ee-f60fff388a81/scratchpad/cut_bench.html'); await p.waitForTimeout(500);
  const ids = await p.evaluate(() => Object.keys(CHARS)); const A = ['idle', 'guard', 'guardO', 'block', 'hit', 'air', 'slash', 'rising', 'thrust'];
  for (const id of [null, ...ids]) {
    const BS = id ? 0.5 : 1, dir = id ? `/tmp/bakeH/${id}` : '/tmp/bakeH/cap'; fs.mkdirSync(dir, { recursive: true }); const meta = {};
    if (id) await p.evaluate(id => new Promise(r => window.loadChar(id, r)), id);
    for (const [m, n] of [['walk', 38], ['run', 21]]) { const r = await p.evaluate(([m, n, bs]) => window.bakeCycle(m, n, bs, true), [m, n, BS]); meta[m] = r.map(f => ({ hx: f.hx, hy: f.hy, wang: f.wang })); r.forEach((f, i) => fs.writeFileSync(`${dir}/${m}_${String(i).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64'))); }
    for (const a of A) { const r = await p.evaluate(([a, bs]) => window.bakeAction(a, bs, true), [a, BS]); meta[a] = r.map(f => ({ hx: f.hx, hy: f.hy, wang: f.wang })); r.forEach((f, i) => fs.writeFileSync(`${dir}/${a}_${String(i).padStart(2, '0')}.png`, Buffer.from(f.png.split(',')[1], 'base64'))); }
    fs.writeFileSync(`${dir}/meta.json`, JSON.stringify(meta)); console.log(id || 'cap', 'done');
  }
  console.log(errs.join('\n') || 'no errors'); await b.close();
})();
