// Turns gallery files (the shipyard's saved ships) into what the Java game loads: res/ships.json
//   node tools/export_ships.js out.json gallery1.json [gallery2.json ...]
// Each ship: its design made sea-ready by the game's own pruneDesign / pruneInterior (the Java side does not port those), the mirrored copy for an enemy,
// the balustrades the game builds from it (railsBuild), and the ammunition it starts with. Also the endless mode's enemies for waves 1..9.
const fs = require('fs');
const SRC = require('path').join(__dirname, 'js') + '/';
const FILES = ['woods', 'parts', 'core', 'timbers', 'interior', 'struct', 'water', 'gfx', 'fx', 'sails', 'body', 'inside', 'break', 'gallery', 'run'];
const src = FILES.map((f) => fs.readFileSync(SRC + f + '.js', 'utf8')).join('\n');
const dummy = () => new Proxy({}, { get: (t, k) => (k in t ? t[k] : (...a) => (k === 'getBehavior' ? null : undefined)), set: (t, k, v) => { t[k] = v; return true; } });
const scene = { createObject: () => dummy(), getGame: () => ({ getInputManager: () => ({ isKeyPressed: () => false }) }), getLayer: () => ({ getCameraX: () => 640, getCameraWidth: () => 1280 }) };
const L = new Function('runtimeScene', 'document', 'localStorage', 'const MODE="test";\n' + src + '\nreturn {pruneDesign, cloneDesign, pruneInterior, designProblems, mirrorDesign, enemyDesign, railsBuild, ammoLoadout, ammoCapacity, validDesign: typeof validDesign === "undefined" ? null : validDesign};')(scene, {}, { getItem() { return null; }, setItem() {} });
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined || (typeof v === 'number' && !isFinite(v)) ? null : v)));
const seaD = (d0) => { let d = L.pruneDesign(JSON.parse(JSON.stringify(d0))); if (d.decks || d.beams) { d = L.cloneDesign(d); L.pruneInterior(d); } d._broken = !!L.designProblems(d).disconnected; d.railsBuilt = L.railsBuild(d); return d; };
const [out, ...files] = process.argv.slice(2); const res = { ships: [], enemies: [] };
for (const f of files) for (const s of JSON.parse(fs.readFileSync(f)).ships) {
  const raw = JSON.parse(JSON.stringify(s.design));
  res.ships.push({ name: s.name || 'ship', design: clean(seaD(raw)), mirror: clean(seaD(L.mirrorDesign(JSON.parse(JSON.stringify(raw))))), inv: L.ammoLoadout(raw), invCap: L.ammoCapacity(raw).total });
}
for (let w = 1; w <= 9; w++) res.enemies.push(clean(seaD(L.mirrorDesign(L.enemyDesign(w)))));
fs.writeFileSync(out, JSON.stringify(res)); console.log(res.ships.length, 'ships,', res.enemies.length, 'enemies ->', out, (fs.statSync(out).size / 1e6).toFixed(1) + ' MB');
