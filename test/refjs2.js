// like refjs.js, but also loads break.js and run.js and gives them a scene that can make dummy objects
const fs = require('fs');
const SRC = '/home/claude/cannon_pool/src/';
module.exports = function load(names, files) {
  files = files || ['woods', 'parts', 'core', 'timbers', 'interior', 'struct', 'water', 'gfx', 'fx', 'sails', 'body', 'inside', 'break', 'gallery', 'run'];
  let src = files.map((f) => fs.readFileSync(SRC + f + '.js', 'utf8')).join('\n');
  if (process.env.PATCH_FROM) { if (src.indexOf(process.env.PATCH_FROM) < 0) throw new Error('patch not found'); src = src.replace(process.env.PATCH_FROM, process.env.PATCH_TO); }
  const dummy = () => { const o = new Proxy({}, { get: (t, k) => (k in t ? t[k] : (...a) => (k === 'getBehavior' ? null : undefined)), set: (t, k, v) => { t[k] = v; return true; } }); return o; };
  const scene = { createObject: () => dummy(), getGame: () => ({ getInputManager: () => ({ isKeyPressed: () => false }) }), getLayer: () => ({ getCameraX: () => 640, getCameraWidth: () => 1280 }) };
  const fn = new Function('runtimeScene', 'document', 'localStorage', 'const MODE="test";\n' + src + '\nreturn {' + names.join(',') + '};');
  return fn(scene, {}, { getItem() { return null; }, setItem() {} });
};
