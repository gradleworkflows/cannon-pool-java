// loads the game's JavaScript (the same way tools/phys_test.js does) and exposes whatever names are asked for
const fs = require('fs');
const SRC = '/home/claude/cannon_pool/src/';
module.exports = function load(names, files) {
  files = files || ['woods', 'parts', 'core', 'timbers', 'interior', 'struct', 'water', 'gfx', 'fx', 'sails', 'body', 'inside', 'gallery'];
  const src = files.map((f) => fs.readFileSync(SRC + f + '.js', 'utf8')).join('\n');
  const scene = { getGame: () => ({ getInputManager: () => ({ isKeyPressed: () => false }) }), getLayer: () => ({ getCameraX: () => 640, getCameraWidth: () => 1280 }) };
  const fn = new Function('runtimeScene', 'document', 'localStorage', 'const MODE="test";\n' + src + '\nreturn {' + names.join(',') + '};');
  return fn(scene, {}, { getItem() { return null; }, setItem() {} });
};
