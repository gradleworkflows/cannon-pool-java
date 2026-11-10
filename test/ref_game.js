// runs the game's own runUpdate headless (drawing / camera / DOM stubbed, shots given the plain gravity physics the Java port uses) for a scripted battle
const fs = require('fs');
const SRC = '/home/claude/cannon_pool/src/';
const FILES = ['woods', 'parts', 'core', 'timbers', 'interior', 'struct', 'water', 'gfx', 'fx', 'sails', 'body', 'inside', 'break', 'gallery', 'run'];
const designs = [];
for (const f of ['test_fortress2.json', 'test_ships.json']) for (const s of JSON.parse(fs.readFileSync('/home/claude/cannon_pool/tools/' + f)).ships) designs.push(s.design);
const [PA, PB] = (process.env.PAIR || '0,1').split(',').map(Number); const SNAP = +process.env.SNAP || 30, NF = +process.env.FRAMES || 3600, DIST = +process.env.DIST || 1000, SEED = +process.env.SEED || 777;
let cnt = 0;
function mulberry32(a) { return function () { cnt++; let t = a += 0x6D2B79F5; t = Math.imul(t ^ (t >>> 15), t | 1); t ^= t + Math.imul(t ^ (t >>> 7), t | 61); return ((t ^ (t >>> 14)) >>> 0) / 4294967296; }; }
Math.random = mulberry32(SEED);
const DENS = { BallRound: 12, BallSmall: 12, BallHeavy: 16, BallChain: 8, BallChain4: 8, BallBar: 10, BallBarrel: 5, BallShell: 16, BallRodman: 22, BallJaivana: 20, BallMallet: 24 };
const objs = []; let LOOK = null;
const mkObj = (name) => {
  const o = { name, x: 0, y: 0, scale: 1, deleted: false, ph: null,
    setPosition(x, y) { this.x = x; this.y = y; }, setZOrder() {}, setColor() {}, setScale(s) { this.scale = s; }, getWidth() { return 40; }, getCenterXInScene() { return this.x; }, getCenterYInScene() { return this.y; }, setOpacity() {}, setAngle() {}, deleteFromScene() { this.deleted = true; },
    getBehavior(n) { return n === 'Physics2' ? this.ph : null; } };
  if (name.startsWith('Ball')) { o.ph = { vx: 0, vy: 0, getMass: () => { const l = LOOK[name], r = l.r * (o.scale / l.k); return DENS[name] * Math.PI * (r / 100) * (r / 100); }, getLinearVelocityX() { return this.vx; }, getLinearVelocityY() { return this.vy; }, setLinearVelocityX(v) { this.vx = v; }, setLinearVelocityY(v) { this.vy = v; } }; objs.push(o); }
  return o;
};
const input = { keys: {}, down: false, isKeyPressed(c) { return !!this.keys[c]; }, isMouseButtonPressed(b) { return b === 0 && this.down; }, getCursorX: () => 0, getCursorY: () => 0, getMouseWheelDelta: () => 0 };
const layer = { __x: 520, getCameraX() { return this.__x; }, getCameraY() { return 0; }, getCameraWidth() { return 1280 / (S.cam ? S.cam.z : 1); }, getCameraHeight() { return 720; }, setCameraZoom() {}, setCameraX() {}, setCameraY() {}, aim: [0, 0], convertCoords() { return this.aim; } };
const scene = { createObject: mkObj, getGame: () => game, getLayer: () => layer };
let mineRaw = JSON.parse(JSON.stringify(designs[PA])), enemyRaw = JSON.parse(JSON.stringify(designs[PB]));
const ENDLESS = !!process.env.ENDLESS;
const game = { getInputManager: () => input, __cpVs: ENDLESS ? { on: false } : { on: true, mine: mineRaw, enemy: enemyRaw, dist: DIST, mineName: 'A', enemyName: 'B' } };
const SH = { design: mineRaw, gold: 0, best: 0, runs: 0 };
let src = FILES.map((f) => fs.readFileSync(SRC + f + '.js', 'utf8')).join('\n');
const stubs = `
function drawWater(){} function drawBody(){} function drawSplinters(){} function fxStep(){} function fxSpawn(){} function fxDraw(){} function setView(){} function makeLayers(){} function buildAmmoBar(){} function buildGunPanel(){}
function refreshAmmoBar(){} function refreshGunPanel(){} function showOverlay(){} function gotoScene(){} function saveShared(){} function mkEl(){ return { style:{}, addEventListener(){}, appendChild(){}, remove(){} }; }
function updateCamera(dt, p){ if (!S.cam) S.cam = { z: 1 }; layer.__x = p.x + 120; }
`;
const body = 'const MODE="test";\n' + src + '\n' + stubs + '\nreturn {S, enemyDesign, runInit, runUpdate, pruneDesign, cloneDesign, pruneInterior, designProblems, mirrorDesign, hullFrac, AMMO_ITEMS, BALL_LOOK, SEA, surfaceY};';
const fakeDoc = { getElementById: () => null, createElement: () => ({ style: {}, addEventListener() {}, appendChild() {} }), body: { appendChild() {} } };
const L = new Function('runtimeScene', 'document', 'localStorage', 'SH', 'window', body)(scene, fakeDoc, { getItem() { return null; }, setItem() {} }, SH, undefined);
LOOK = L.BALL_LOOK;
const S = L.S;
const seaD = (d0) => { let d = L.pruneDesign(d0); if (d.decks || d.beams) { d = L.cloneDesign(d); L.pruneInterior(d); } d._broken = !!L.designProblems(d).disconnected; return d; };
const clean = (o) => JSON.parse(JSON.stringify(o, (k, v) => (v === undefined || (typeof v === 'number' && !isFinite(v)) ? null : v)));
const out = { snap: SNAP, PA, PB, DIST, SEED, frames: NF, mine: clean(seaD(JSON.parse(JSON.stringify(mineRaw)))), enemy: clean(seaD(L.mirrorDesign(JSON.parse(JSON.stringify(enemyRaw))))), script: [], snaps: [] };
L.runInit(); S.gunOff = {};
out.endless = ENDLESS; if (ENDLESS) { out.enemies = []; for (let w = 1; w <= 9; w++) out.enemies.push(clean(seaD(L.mirrorDesign(L.enemyDesign(w))))); }
out.inv = S.inv.slice(); out.invCap = S.invCap; out.init = { nb: S.bodies.length, camz: S.cam ? S.cam.z : 1 };
const p = S.player;
const sumBody = (b) => ({ x: b.x, y: b.y, ang: b.ang, vx: b.vx, vy: b.vy, w: b.w, frac: L.hullFrac(b), alive: b.blocks.filter((k) => k.alive).length, nb: b.blocks.length, sunk: !!b.sunk, debris: !!b.debris, dead: !!b.dead, life: b.life || 0, water: b.water || 0, hold: b.ai ? b.ai.hold : 0,
  guns: b.cannons.map((c) => [c.alive ? 1 : 0, c.cd, c.aim, c.hp]), masts: b.masts.map((k) => [k.alive ? 1 : 0, k.phi, k.tear]), leaks: b.leaks ? b.leaks.length : 0 });
let prevFurl = false;
for (let f = 0; f < NF; f++) {
  // the scripted player
  const en = S.vsEnemy || S.bodies.find((b) => b.team === 1 && !b.debris && !b.sunk); const tx = en ? en.x + (f % 7 - 3) * 6 : p.x + 800, ty = en ? en.y - 30 - (f % 200) * 0.3 : p.y;
  const cyc = f % 260, down = cyc >= 20 && cyc < 20 + 40 + (Math.floor(f / 260) % 4) * 25, dirIn = Math.floor(f / 300) % 3 === 0 ? 1 : Math.floor(f / 300) % 3 === 1 ? 0 : -1, furl = f >= 600 && f < 700, ammoKey = f % 260 === 0 ? Math.floor(f / 260) % 10 : -1;
  const furlEdge = furl && !prevFurl; prevFurl = furl;
  input.keys = {}; if (dirIn > 0) input.keys[68] = true; if (dirIn < 0) input.keys[65] = true; if (furl) input.keys[70] = true; if (ammoKey >= 0) input.keys[ammoKey < 9 ? 49 + ammoKey : 48] = true;
  input.down = down; layer.aim = [tx, ty];
  out.script.push([dirIn, furlEdge ? 1 : 0, down ? 1 : 0, ammoKey, tx, ty]);
  // physics of the shots (before the frame's events)
  const dt = Math.min(1 / 60, 0.05); for (const o of objs) if (!o.deleted) { o.ph.vy += 980 * dt; o.x += o.ph.vx * dt; o.y += o.ph.vy * dt; }
  S.t += dt; L.runUpdate(dt);
  if (f % SNAP === SNAP - 1 || f < 3) out.snaps.push(clean({ f, t: S.t, rng: cnt, wind: [S.wind.dir, S.wind.speed, S.wind.t, S.wind.next, S.wind.fade], score: S.score, over: S.over, result: S.result, inv: S.inv, charge: S.charge, charging: S.charging, ammo: S.ammo, furled: S.furled, nbod: S.bodies.length, nballs: S.balls.length, nfx: S.fx.length, nspl: (S.spl || []).length, nlost: S.lost.length, underT: S.underT, grace: S.grace,
    balls: S.balls.slice(0, 6).map((b) => [b.obj.x, b.obj.y, b.obj.ph.vx, b.obj.ph.vy, b.hit ? 1 : 0, b.age]), ballsum: S.balls.reduce((s, b) => s + b.obj.x + b.obj.y, 0), p: sumBody(p), e: en && en === S.vsEnemy ? sumBody(en) : null, deb: S.bodies.filter((b) => b !== p && b !== S.vsEnemy).slice(0, 12).map((b) => [b.x, b.y, b.vx, b.vy, b.blocks.length]), debsum: S.bodies.filter((b) => b !== p && b !== S.vsEnemy).reduce((s, b) => s + b.x + b.y, 0), sy: [L.surfaceY(p.x - 200), L.surfaceY(p.x), L.surfaceY(p.x + 600)], msg: S.msg }));
}
fs.writeFileSync('/home/claude/jv/test/ref_game_' + PA + '_' + PB + (ENDLESS ? '_endless' : '') + '.json', JSON.stringify(out)); console.log('frames', NF, 'snaps', out.snaps.length, 'rng', cnt, 'bodies', S.bodies.length, 'over', S.over, S.result);
