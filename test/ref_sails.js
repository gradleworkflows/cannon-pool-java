const load = require('./refjs.js');
const L = load(['mastShape', 'sailAreas', 'sailArea', 'sailPowerArea', 'sailWeighted', 'mastMass', 'mastCost', 'mastHp', 'mastTip', 'mastCom', 'jibGeom', 'sailFrame', 'CUST_PRESETS', 'isFixed', 'isRopeSail']);
const fs = require('fs');
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined ? null : v)));
const fort = JSON.parse(fs.readFileSync('/home/claude/cannon_pool/tools/test_fortress2.json')).ships[0].design;
const masts = fort.masts.map((k) => JSON.parse(JSON.stringify(k)));
const base = { x: 100, y: 300, h: 300, tiers: 2, pw: 9, sw: 1.3 };
for (const rig of ['square', 'lateen', 'gaff', 'sprit', 'jib', 'staysail', 'jibsail', 'sprittop']) {
  masts.push(Object.assign({}, base, { rig }));
  masts.push(Object.assign({}, base, { rig, tiers: 3, sx: [1.2, 0.8, 1.1], sv: [0.9, 1.3, 0.7], so: [0.05, -0.04, 0.1], ss: [1, 2, 1.5], ys: [1, 1.8, 1.2], flip: true, wood: 5 }));
}
for (const nm of ['trap', 'rect', 'tri', 'gaff', 'junk']) for (const rig of ['square', 'lateen', 'gaff']) masts.push(Object.assign({}, base, { rig, tiers: 2, cs: [L.CUST_PRESETS[nm], L.CUST_PRESETS[nm]], rg: 3, sv: [1.1, 0.8], so: [0, 0.1] }));
const out = { cases: [] };
const winds = [null, { dir: 1, speed: 0.8 }, { dir: -1, speed: 1.2 }, { dir: 1, speed: 0 }];
masts.forEach((k0, mi) => {
  const k = JSON.parse(JSON.stringify(k0));
  out.cases.push({ k: clean(k), mi, areas: clean(L.sailAreas(k)), area: L.sailArea(k), pa: L.sailPowerArea(k), sw: L.sailWeighted(k), mass: L.mastMass(k), cost: L.mastCost(k), hp: L.mastHp(k), tip: L.mastTip(k, 1), tipm: L.mastTip(k, -1), com: L.mastCom(k, -1), fr: clean([0, 1, 2].map((i) => L.sailFrame(k, i, -1))), shapes: [] });
  const cs = out.cases[out.cases.length - 1];
  let ci = 0;
  for (const f of [1, -1]) for (const w of winds) for (const furled of [false, true]) {
    const kk = Object.assign({}, k);
    ci++; if (ci % 5 === 1) kk.slackS = [0.5, 0.2, 0.9]; if (ci % 7 === 2) kk.phi = 0.3; if (ci % 6 === 3) kk.sailGone = true;
    if (ci % 4 === 0) { const sh0 = L.mastShape(k, f, 0, null, false); const c0 = (sh0.corners[0] || [[0, 0]])[0]; kk.pulls = [[c0[0], c0[1], c0[0] + 40, c0[1] - 30, 12, 0], [c0[0], c0[1], c0[0] + 20, c0[1] + 30, 8, 1], [c0[0] + 1, c0[1] + 2, c0[0], c0[1] - 80, -9, 1]]; }
    const t = 0.37 * ci;
    const sh = L.mastShape(kk, f, t, w, furled);
    cs.shapes.push({ f, t, w, furled, slackS: kk.slackS || null, phi: kk.phi || 0, gone: !!kk.sailGone, pulls: kk.pulls || null, sh: clean(sh) });
  }
});
fs.writeFileSync('/home/claude/jv/test/ref_sails.json', JSON.stringify(out));
console.log(out.cases.length, out.cases.reduce((a, c) => a + c.shapes.length, 0));
