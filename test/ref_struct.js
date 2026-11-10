const load = require('./refjs.js');
const L = load(['gunSupport', 'gunShot', 'structProbe', 'stressMap', 'structOfDesign', 'hullEdges', 'hullColumn', 'hullCapAt', 'floorCap', 'interiorStats', 'gunDeck', 'designAims', 'gunForce', 'topAt', 'hullSpanAtY', 'CANNONS']);
const fs = require('fs');
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined || (typeof v === 'number' && !isFinite(v)) ? null : v)));
const designs = [];
for (const f of ['test_fortress2.json', 'test_ships.json']) for (const s of JSON.parse(fs.readFileSync('/home/claude/cannon_pool/tools/' + f)).ships) designs.push(s.design);
const out = { designs: [], res: [] };
const variants = [];
for (const d of designs) {
  variants.push(d);
  const a = JSON.parse(JSON.stringify(d)); a.beams = a.beams.filter((b, i) => i % 3); a.decks.forEach((D, i) => { D.wear = 0.1 * i; }); a.thick = 1.4; variants.push(a);
  const b = JSON.parse(JSON.stringify(d)); b.decks = b.decks.slice(1); b.beams = b.beams.slice(0, 12); variants.push(b);
}
variants.forEach((d, vi) => {
  out.designs.push(d);
  const r = { vi, sup: [], shot: [], probe: [], stats: L.interiorStats(d), cols: [], caps: [], tops: [], spans: [], stress: null };
  d.mounts.forEach((m, i) => {
    const s = L.gunSupport(d, i); r.sup.push(clean({ kind: s.kind, deck: s.deck, cap: s.cap, weight: s.weight, recoil: s.recoil, load: s.load, ratio: s.ratio, staticRatio: s.staticRatio, weak: s.weak ? { k: s.weak.k, i: s.weak.i, mem: s.weak.mem, gun: s.weak.gun } : null }));
    if (i % 3 === 0) for (const a of [-30, -100, -60]) { const t = L.gunShot(d, i, a); r.shot.push(clean({ i, a, kind: t.kind, ratio: t.ratio, weak: t.weak ? { k: t.weak.k, i: t.weak.i, mem: t.weak.mem } : null })); }
  });
  for (const [x, y] of [[0, 400], [-200, 380], [150, 350], [300, 420]]) { const p = L.structProbe(d, x, y, 1); r.probe.push(clean({ x, y, cap: p.cap, weak: p.weak ? { k: p.weak.k, i: p.weak.i } : null })); }
  for (const x of [-400, -200, 0, 150, 300, 500]) { r.cols.push(clean(L.hullColumn(d, x))); r.caps.push([L.hullCapAt(d, x, 380), L.floorCap(d, x)]); r.tops.push(clean(L.topAt(d, x))); }
  for (const y of [300, 400, 500]) r.spans.push(clean(L.hullSpanAtY(d, y)));
  const sm = L.stressMap(d); r.stress = clean({ deck: sm.deck, beam: sm.beam });
  out.res.push(r);
});
// idzRun: mutate geometry between calls
const bd = designs.find((q) => q.beams.length > 5 && q.decks.length > 0); const d0 = JSON.parse(JSON.stringify(bd)); d0.idzRun = true; const idz = [];
for (let k = 0; k < 3; k++) { if (k === 1) d0.beams.splice(2, 1); if (k === 2) d0.decks[0].x1 -= 30; idz.push(clean(d0.mounts.map((m, i) => { const s = L.gunSupport(d0, i); return [s.ratio, s.kind]; }))); }
out.idzBase = bd; out.idz = idz;
fs.writeFileSync('/home/claude/jv/test/ref_struct.json', JSON.stringify(out));
console.log(variants.length, out.res.map((r) => r.sup.length).join(','));
