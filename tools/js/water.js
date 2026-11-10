// ================= WATER: spring-column surface + smooth drawing =================
const S = {
  mode: MODE, t: 0, bodies: [], balls: [], fx: [], waterF: null, waterB: null, gfx: null, ui: null,
  prevKeys: {}, prevMouse: false, msg: "", msgT: 0, dom: null, furled: false,
  wind: { dir: 1, speed: 0.75, base: 0.8, t: 0, next: 50, fade: false },   // dir = which way it blows (+1 = toward the right)
};
runtimeScene.__cp = S;

const baseWave = (x) => {
  let y = SEA;
  for (const [a, len, sp] of WAVES) y += a * Math.sin(((x + sp * S.t) * 2 * Math.PI) / len);
  return y;
};
const wd = new Map();             // column index -> [displacement px (down +), velocity px/frame]
const colAt = (k) => { let c = wd.get(k); if (!c) { c = [0, 0]; wd.set(k, c); } return c; };
const dispAt = (k) => { const c = wd.get(k); return c ? c[0] : 0; };
const surfaceY = (x) => {
  const kf = x / COL_W - 0.5, i = Math.floor(kf), f = kf - i;
  return baseWave(x) + dispAt(i) * (1 - f) + dispAt(i + 1) * f;
};
const calmY = () => SEA;
function splash(x, v, r) {                 // small, steep ripples: narrow and weak, so the sea does not wobble like jelly
  v *= SPLASH_V; r = Math.max(1, Math.round(r * SPLASH_R));
  const k = Math.floor(x / COL_W);
  for (let j = -r; j <= r; j++) colAt(k + j)[1] += v * (1 - Math.abs(j) / (r + 1));
}
function stepWater(dt, lo, hi) {
  const steps = Math.max(1, Math.min(4, Math.round(dt * 60)));
  const n = hi - lo + 1, cols = new Array(n), dl = new Float32Array(n), dr = new Float32Array(n);
  for (let i = 0; i < n; i++) cols[i] = colAt(lo + i);
  for (let s = 0; s < steps; s++) {
    for (let i = 0; i < n; i++) { const c = cols[i]; c[1] += -W_TENS * c[0] - W_DAMP * c[1]; c[0] += c[1]; }
    for (let pass = 0; pass < 2; pass++) {
      for (let i = 0; i < n; i++) {
        dl[i] = i > 0 ? W_SPREAD * (cols[i][0] - cols[i - 1][0]) : 0;
        dr[i] = i < n - 1 ? W_SPREAD * (cols[i][0] - cols[i + 1][0]) : 0;
      }
      for (let i = 0; i < n; i++) {
        if (i > 0) { cols[i - 1][1] += dl[i]; cols[i - 1][0] += dl[i]; }
        if (i < n - 1) { cols[i + 1][1] += dr[i]; cols[i + 1][0] += dr[i]; }
      }
    }
    for (const c of cols) c[0] = Math.max(-W_MAXD, Math.min(W_MAXD, c[0]));
  }
  if (wd.size > n + 240) for (const k of Array.from(wd.keys())) if (k < lo - 60 || k > hi + 60) wd.delete(k);
}
function fillBelow(dr, xs, ys, dy, color, alpha) {
  const n = xs.length, bottom = WATER_BOTTOM;
  dr.setFillColor(color);
  dr.setFillOpacity(alpha);
  dr.beginFillPath(xs[0], bottom);
  for (let i = 0; i < n; i++) dr.drawPathLineTo(xs[i], ys[i] + dy);
  dr.drawPathLineTo(xs[n - 1], bottom);
  dr.closePath();
  dr.endFillPath();
}
function fillBand(dr, xs, ys, th, color, alpha) {
  const n = xs.length;
  dr.setFillColor(color);
  dr.setFillOpacity(alpha);
  dr.beginFillPath(xs[0], ys[0]);
  for (let i = 0; i < n; i++) dr.drawPathLineTo(xs[i], ys[i]);
  for (let i = n - 1; i >= 0; i--) dr.drawPathLineTo(xs[i], ys[i] + th);
  dr.closePath();
  dr.endFillPath();
}

// ---------- water shader: a real WebGL filter on the two water sheets (PIXI.Filter), like the glassy, lit sea of Floating Sandbox ----------
// It sees the water as drawn (colour + alpha) and adds, per pixel and in WORLD coordinates (so it holds still when you zoom / pan):
//   caustics (moving web of light, strongest near the surface), slanting light shafts, a fine moving ripple texture,
//   all kept gentle: the crisp surface lines are drawn as geometry (see drawWater), in the style of a three-plane ocean.
const WATER_FRAG = `
precision highp float;
varying vec2 vTextureCoord;
uniform sampler2D uSampler;
uniform vec4 uArea;      // visible world rectangle covered by the filter (x, y, w, h)
uniform float uTime, uSea, uQ, uBack, uHas;
uniform sampler2D uTex;   // the ocean picture (textures/parts/water_tex_src.png), tiled in world space
float h21(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vn(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y); }
float ridge(vec2 p) { return 1.0 - abs(2.0 * vn(p) - 1.0); }
void main() {
  vec4 c = texture2D(uSampler, vTextureCoord);
  if (c.a < 0.004) { gl_FragColor = c; return; }
  vec2 w = uArea.xy + vTextureCoord * uArea.zw, px = 1.0 / uArea.zw;
  float t = uTime, depth = max(0.0, w.y - uSea);
  // distance (world px) below the local water surface: look straight up until the water stops
  float ds = 60.0;
  for (int i = 1; i <= 30; i++) {
    float yy = vTextureCoord.y - float(i) * 2.0 * px.y;
    if (yy < 0.0) break;
    if (texture2D(uSampler, vec2(vTextureCoord.x, yy)).a < 0.02) { ds = float(i) * 2.0 - 1.0; break; }
  }
  vec3 add = vec3(0.0);
  float near = exp(-depth / 240.0);
  float tx = 0.0;
  if (uHas > 0.5) {
    // the ocean picture: two copies at different scales drifting in different directions, so no repeat is ever visible
    vec3 t1 = texture2D(uTex, w / 1100.0 + vec2(t * 0.010, t * 0.003)).rgb;
    vec3 t2 = texture2D(uTex, w / vec2(1700.0, 1450.0) + vec2(0.37 - t * 0.006, 0.61)).rgb;
    vec3 tc = mix(t1, t2, 0.4);
    float lum = dot(tc, vec3(0.299, 0.587, 0.114)), st = exp(-depth / 650.0) * (1.0 - 0.45 * uBack);
    c.rgb *= 1.0 + (lum - 0.30) * 2.4 * st;                                       // light and dark facets of the swell
    c.rgb += (tc - vec3(lum)) * 0.35 * st * c.a;                                  // a little of its green-teal colour
    add += vec3(0.85, 0.95, 1.0) * smoothstep(0.50, 0.85, lum) * 0.55 * st;       // white glints
  }
  // fine ripple texture (all depths, fades with depth)
  float rp = vn(w * vec2(0.045, 0.09) + vec2(t * 0.35, t * 0.12)) * 0.6 + vn(w * vec2(0.11, 0.2) - vec2(t * 0.5, 0.0)) * 0.4;
  add += (rp - 0.5) * 0.035 * exp(-depth / 600.0) * vec3(0.6, 0.85, 1.0);
  if (uQ > 1.5) {
    // caustics: two ridged-noise layers sliding over each other make a bright web
    vec2 q = w * vec2(0.02, 0.026);
    float ca = ridge(q + vec2(t * 0.06, t * 0.035)) * ridge(q * 1.7 - vec2(t * 0.045, -t * 0.05) + 7.3);
    ca = pow(ca, 3.2);
    add += vec3(0.55, 0.9, 1.0) * ca * 0.32 * near * smoothstep(3.0, 30.0, ds) * (1.0 - 0.6 * uBack);
    // slanting light shafts
    float sh = vn(vec2(w.x * 0.0042 + w.y * 0.0016, t * 0.04)) * vn(vec2(w.x * 0.011 + w.y * 0.0045 + 3.0, -t * 0.03));
    add += vec3(0.35, 0.65, 0.85) * pow(sh * 1.9, 2.4) * 0.12 * exp(-depth / 420.0) * smoothstep(2.0, 40.0, ds);
  }
  c.rgb += add * c.a * (1.0 - 0.35 * uBack);
  gl_FragColor = c;
}`;
function waterFx() {                                   // (re)aim the shader every frame; any failure simply leaves the flat water
  if (typeof PIXI === "undefined" || !PIXI.Filter || S.wfxDead) return;
  const gF = S.waterF && S.waterF.getRendererObject && S.waterF.getRendererObject(), gB = S.waterB && S.waterB.getRendererObject && S.waterB.getRendererObject();
  if (!gF || !gB) return;
  try {
    const q = waterQuality();
    if (!S.wfx) S.wfx = [0, 1].map((back) => { const f = new PIXI.Filter(undefined, WATER_FRAG, { uArea: [0, 0, 1, 1], uTime: 0, uSea: SEA, uQ: 2, uBack: back, uHas: 0, uTex: waterTexture() }); f.padding = 0; return f; });
    const cx = layer.getCameraX(0), cy = layer.getCameraY ? layer.getCameraY(0) : SEA, w = layer.getCameraWidth(0), h = layer.getCameraHeight ? layer.getCameraHeight(0) : w * 0.5625, z = layer.getCameraZoom ? layer.getCameraZoom(0) : 1;   // filterArea is in SCREEN pixels; uArea is the same view in world units
    S.wfx.forEach((f, i) => { const u = f.uniforms; u.uArea = [cx - w / 2, cy - h / 2, w, h]; u.uTime = S.t; u.uSea = SEA; u.uQ = q; const wt = waterTexture(); u.uTex = wt || PIXI.Texture.WHITE; u.uHas = wt && wt.baseTexture && wt.baseTexture.valid ? 1 : 0; });
    [gB, gF].forEach((g, i) => { g.filterArea = new PIXI.Rectangle(0, 0, w * z, h * z); g.filters = q > 0 ? [S.wfx[i]] : null; });
  } catch (e) { S.wfxDead = true; try { gF.filters = null; gB.filters = null; } catch (e2) { /* ignore */ } }
}
function waterTexture() {                           // the ocean picture as a repeating PIXI texture (null until it can be made)
  if (S.wtex !== undefined) return S.wtex;
  try {
    const t = PIXI.Texture.from(WATER_TEX.uri);
    if (t.baseTexture && PIXI.WRAP_MODES) t.baseTexture.wrapMode = PIXI.WRAP_MODES.REPEAT;
    S.wtex = t;
  } catch (e) { S.wtex = null; }
  return S.wtex;
}
const WQ_NAMES = ["Off (flat)", "Low", "High"];
function waterQuality() { const sh = shared(); return sh.waterQ === undefined ? 2 : sh.waterQ; }
function waterKey() {                                  // G cycles the water quality: High -> Low -> Off
  const typing = typeof GAL !== "undefined" && GAL.open;
  if (keyEdge(71) && !typing) { const sh = shared(); sh.waterQ = (waterQuality() + 2) % 3; saveShared(); say("Water: " + WQ_NAMES[sh.waterQ] + "  (G to change)"); }
}
// a border line of constant screen width (basal, in world px) that thickens with the slope, like an anti-aliased ocean surface line
function fillBorder(dr, xs, ys, basal, color, alpha) {
  const n = xs.length, up = new Array(n), dn = new Array(n);
  for (let i = 0; i < n; i++) {
    const i0 = Math.max(0, i - 1), i1 = Math.min(n - 1, i + 1), sl = Math.abs(ys[i1] - ys[i0]) / Math.max(1e-6, xs[i1] - xs[i0]);
    const h = (basal + sl * basal * 1.2) / 2; up[i] = ys[i] - h; dn[i] = ys[i] + h;
  }
  dr.setFillColor(color); dr.setFillOpacity(alpha);
  dr.beginFillPath(xs[0], up[0]);
  for (let i = 0; i < n; i++) dr.drawPathLineTo(xs[i], up[i]);
  for (let i = n - 1; i >= 0; i--) dr.drawPathLineTo(xs[i], dn[i]);
  dr.closePath(); dr.endFillPath();
}
function drawWater() {
  const halfW = layer.getCameraWidth(0) / 2 + 60, camX = layer.getCameraX(0);
  const st = COL_W * Math.max(1, Math.round(0.5 / layer.getCameraZoom(0)));      // fewer points when zoomed far out
  const x0 = Math.floor((camX - halfW) / st) * st, n = Math.ceil((2 * halfW) / st) + 2;
  const xs = new Array(n), ys = new Array(n), yb = new Array(n), ym = new Array(n);
  for (let i = 0; i < n; i++) {
    const x = x0 + i * st;
    xs[i] = x; ys[i] = surfaceY(x);
    yb[i] = baseWave(x * 0.7 + 400) - 16 + 4 * Math.sin(x * 0.017 + S.t * 0.9);
    ym[i] = baseWave(x * 0.85 + 180) - 8 + 3 * Math.sin(x * 0.023 - S.t * 0.7 + 1.3);
  }
  const B = S.waterB, F = S.waterF;
  const wpp = 1.5 / Math.max(0.05, layer.getCameraZoom(0));        // border lines are 1.5 screen pixels wide whatever the zoom
  fillBelow(B, xs, yb, 0, "128;196;238", 130);                     // back plane (far swell)
  fillBorder(B, xs, yb, wpp, "255;255;255", 150);
  fillBelow(B, xs, ym, 0, "70;150;222", 110);                      // middle plane
  fillBorder(B, xs, ym, wpp, "255;255;255", 190);
  fillBelow(F, xs, ys, 0, "62;146;220", 205);
  fillBelow(F, xs, ys, 60, "26;84;152", 120);
  fillBelow(F, xs, ys, 170, "10;44;100", 130);
  fillBelow(F, xs, ys, 450, "6;30;78", 120);                 // the deep keeps getting darker...
  fillBelow(F, xs, ys, 1100, "4;20;56", 140);
  fillBelow(F, xs, ys, 2600, "2;12;38", 170);
  fillBelow(F, xs, ys, 5200, "1;6;22", 200);
  fillBorder(F, xs, ys, wpp, "255;255;255", 255);                  // front plane: the crisp surface line
  waterKey(); waterFx();
}
function simWater(dt) {
  const camX = layer.getCameraX(0);
  const simHalf = layer.getCameraWidth(0) / 2 + 700;
  stepWater(dt, Math.floor((camX - simHalf) / COL_W), Math.floor((camX + simHalf) / COL_W));
}

// ---------- small shared helpers ----------
const keyEdge = (code) => { const down = input.isKeyPressed(code), was = !!S.prevKeys[code]; S.prevKeys[code] = down; return down && !was; };
const say = (m) => { S.msg = m; S.msgT = 2.5; };
function removeDom() { for (const id of ["cp-hud", "cp-ui", "cp-gallery", "cp-ammo", "cp-ammobtn", "cp-guns", "cp-exit"]) { const e = document.getElementById(id); if (e) e.remove(); } }
function mkEl(tag, css, text, parent) {
  const e = document.createElement(tag);
  if (css) e.style.cssText = css;
  if (text !== undefined && text !== null) e.textContent = text;
  if (parent) parent.appendChild(e);
  return e;
}
const BTN_CSS = "display:block;width:100%;margin:3px 0;padding:6px 8px;font:13px monospace;color:#fff;background:#2b5f8f;border:1px solid #7fb4e6;border-radius:4px;cursor:pointer;text-align:left";
function mkBtn(parent, label, onclick, css) {
  const b = mkEl("button", BTN_CSS + (css || ""), label, parent);
  b.addEventListener("click", onclick);
  return b;
}
// Button clicks happen between frames, and GDevelop discards scene-change requests made outside a frame,
// so a click only records the target; S.update (inside the frame) performs the change.
function gotoScene(name) { S.pendingGoto = name; }
function doPendingGoto() {
  if (!S.pendingGoto) return false;
  const name = S.pendingGoto; S.pendingGoto = null;
  if (S.cleanup) S.cleanup();
  removeDom(); runtimeScene.__cp = null;
  runtimeScene.requestChange(gdjs.SceneChangeRequest.REPLACE_SCENE, name);
  return true;
}
function makeLayers() {
  S.waterB = runtimeScene.createObject("WaterBack"); S.waterB.setZOrder(5);
  S.gfx = runtimeScene.createObject("ShipGfx"); S.gfx.setZOrder(10);
  S.gfxA = runtimeScene.createObject("FxGfx"); S.gfxA.setZOrder(11);          // the fire is drawn here: added light, not paint
  try { S.gfxA.getRendererObject().blendMode = PIXI.BLEND_MODES.ADD; } catch (e) { /* normal blending then */ }
  S.waterF = runtimeScene.createObject("WaterFront"); S.waterF.setZOrder(100);
  S.ui = runtimeScene.createObject("UiGfx"); S.ui.setZOrder(200);
  for (const w of [S.waterB, S.waterF, S.gfx, S.gfxA, S.ui]) { w.setOutlineSize(0); w.setPosition(0, 0); }
}
