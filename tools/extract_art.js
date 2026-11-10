// pulls every picture out of the game's parts.js / woods.js (they carry them as data: URIs) into res/art/, and writes res/art/index.json with their numbers
const fs = require('fs');
const SRC = '/home/claude/cannon_pool/src/';
const src = fs.readFileSync(SRC + 'parts.js', 'utf8') + '\n' + fs.readFileSync(SRC + 'woods.js', 'utf8');
const o = new Function(src + ';return {CANNON_ART,SAIL_TEX,SPAR_ART,FX_ART,TRIM_ART,WOODS,WINDOW_TEX,WATER_TEX,ROPE_TEX,WOOD_N,GOLD0,WOOD_VERT};')();
const outDir = '/home/claude/jv/res/art/'; const index = {};
function save(name, uri) {
  const m = /^data:image\/(png|jpeg|jpg);base64,(.*)$/.exec(uri); if (!m) throw new Error('not a picture: ' + name + ' ' + String(uri).slice(0, 40));
  const file = name + (m[1] === 'png' ? '.png' : '.jpg'); fs.writeFileSync(outDir + file, Buffer.from(m[2], 'base64')); return file;
}
const strip = (rec, name) => { const r = Object.assign({}, rec); const f = save(name, r.uri); delete r.uri; r.file = f; return r; };
for (const set of ['CANNON_ART', 'SPAR_ART', 'FX_ART']) { index[set] = {}; for (const k of Object.keys(o[set])) index[set][k] = strip(o[set][k], set + '_' + k); }
for (const set of ['SAIL_TEX', 'TRIM_ART', 'WOODS']) index[set] = o[set].map((r, i) => strip(r, set + '_' + i));
for (const set of ['WINDOW_TEX', 'WATER_TEX', 'ROPE_TEX']) {
  const v = o[set];
  if (typeof v === 'string') index[set] = { file: save(set, v) };
  else if (Array.isArray(v)) index[set] = v.map((r, i) => (typeof r === 'string' ? { file: save(set + '_' + i, r) } : strip(r, set + '_' + i)));
  else if (v && v.uri) index[set] = strip(v, set);
  else { index[set] = {}; for (const k of Object.keys(v)) index[set][k] = typeof v[k] === 'string' ? { file: save(set + '_' + k, v[k]) } : strip(v[k], set + '_' + k); }
}
index.WOOD_N = o.WOOD_N; index.GOLD0 = o.GOLD0; index.WOOD_VERT = o.WOOD_VERT;
fs.writeFileSync(outDir + 'index.json', JSON.stringify(index));
console.log(fs.readdirSync(outDir).length, 'files');
