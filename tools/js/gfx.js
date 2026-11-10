// ================= GFX: drawing blocks, cannons and helpers with the Shape painter =================
const rgb = (c, k) => Math.round(clamp(c[0] * k, 0, 255)) + ";" + Math.round(clamp(c[1] * k, 0, 255)) + ";" + Math.round(clamp(c[2] * k, 0, 255));
function gPoly(dr, P, col, alpha, tf) {
  dr.setFillColor(col); dr.setFillOpacity(alpha);
  let q = tf ? tf(P[0][0], P[0][1]) : P[0];
  dr.beginFillPath(q[0], q[1]);
  for (let i = 1; i < P.length; i++) { q = tf ? tf(P[i][0], P[i][1]) : P[i]; dr.drawPathLineTo(q[0], q[1]); }
  dr.closePath(); dr.endFillPath();
}
function gLine(dr, x1, y1, x2, y2, th, col, alpha, tf) {
  if (tf) { const a = tf(x1, y1), b = tf(x2, y2), k = tf(1, 0)[0] - tf(0, 0)[0]; x1 = a[0]; y1 = a[1]; x2 = b[0]; y2 = b[1]; th *= k; }
  const dx = x2 - x1, dy = y2 - y1, l = Math.hypot(dx, dy) || 1, nx = (-dy / l) * th / 2, ny = (dx / l) * th / 2;
  gPoly(dr, [[x1 + nx, y1 + ny], [x2 + nx, y2 + ny], [x2 - nx, y2 - ny], [x1 - nx, y1 - ny]], col, alpha);
}
function gRibbon(dr, P, th, col, alpha, tf) {                // a polyline with thickness as ONE filled shape
  const n = P.length; if (n < 2) return;
  const up = [], dn = [];
  for (let i = 0; i < n; i++) {
    const p0 = P[Math.max(0, i - 1)], p1 = P[Math.min(n - 1, i + 1)], dx = p1[0] - p0[0], dy = p1[1] - p0[1], l = Math.hypot(dx, dy) || 1, nx = -dy / l * th / 2, ny = dx / l * th / 2;
    up.push([P[i][0] + nx, P[i][1] + ny]); dn.push([P[i][0] - nx, P[i][1] - ny]);
  }
  gPoly(dr, up.concat(dn.reverse()), col, alpha, tf);
}
function gRibbonLoop(dr, P, th, col, alpha, tf) {                // the edge of a closed shape as a few ribbons, cut at its sharp corners. (One ribbon around the whole loop is a self-touching polygon: the renderer filled its inside with the edge colour, the flat grey patches on triangular sails)
  const n = P.length; if (n < 3) return;
  const cor = [];
  for (let i = 0; i < n; i++) { const a = P[(i + n - 1) % n], b = P[i], c = P[(i + 1) % n], z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]), d = (b[0] - a[0]) * (c[0] - b[0]) + (b[1] - a[1]) * (c[1] - b[1]); if (Math.abs(Math.atan2(z, d)) > 0.7) cor.push(i); }
  if (cor.length < 2) { cor.length = 0; cor.push(0, n >> 1); }
  for (let k = 0; k < cor.length; k++) {
    const a = cor[k], b = cor[(k + 1) % cor.length], ln = [];
    for (let i = a; ; i = (i + 1) % n) { ln.push(P[i]); if (i === b && ln.length > 1) break; if (ln.length > n + 1) break; }
    if (ln.length >= 2) gRibbon(dr, ln, th, col, alpha, tf);
  }
}
function gCircle(dr, x, y, r, col, alpha, tf, n) {
  const pts = [], k = n || 14;
  for (let i = 0; i < k; i++) pts.push([x + Math.cos((i / k) * 2 * Math.PI) * r, y + Math.sin((i / k) * 2 * Math.PI) * r]);
  gPoly(dr, pts, col, alpha, tf);
}
// ---------- wood textures: a PIXI texture fill on the painter's Graphics, tiled at its own size (never stretched) and carried along with the ship.
// If the renderer cannot do it (or the image is still loading) everything falls back to the flat average colour.
const TEXS = { cache: [], dead: false };
function mip(t) {                              // a picture drawn far smaller than it is gets mipmaps (smooth instead of grainy); only for power-of-two sizes, which every graphics card accepts
  try { const bt = t.baseTexture, ok = (n) => n > 0 && (n & (n - 1)) === 0; if (bt && PIXI.MIPMAP_MODES && ok(bt.width) && ok(bt.height)) bt.mipmap = PIXI.MIPMAP_MODES.ON; } catch (e) { /* plain */ }
}
function woodTex(i) {
  if (i >= WOOD_VERT) i -= WOOD_VERT;                                  // standing planks use the same picture (it is turned in gTexPoly)
  if (TEXS.dead || typeof PIXI === "undefined" || !WOODS[i]) return null;
  let t = TEXS.cache[i];
  if (!t) {
    try { t = PIXI.Texture.from(WOODS[i].uri); mip(t); if (t.baseTexture && PIXI.WRAP_MODES) t.baseTexture.wrapMode = PIXI.WRAP_MODES.REPEAT; } catch (e) { TEXS.dead = true; return null; }
    TEXS.cache[i] = t;
  }
  return t;
}
const texMatrix = (tf) => { const o = tf(0, 0), u = tf(1, 0), v = tf(0, 1); return [u[0] - o[0], u[1] - o[1], v[0] - o[0], v[1] - o[1], o[0], o[1]]; };   // texture pixels -> screen, from a ship-local point map
const tintOf = (tint) => (tint ? tint : [255, 255, 255]);
const woodAvg = (i, tint) => { const w = woodRec(i) ? woodRec(i).avg : [140, 100, 60], t = tintOf(tint); return [w[0] * t[0] / 255, w[1] * t[1] / 255, w[2] * t[2] / 255]; };
function gTexPoly(dr, P, tex, tint, k, alpha, m, tf) {            // P in local/world points (tf maps them if given); m = texture matrix; returns false if it could not draw
  const g = dr.getRendererObject && dr.getRendererObject(), t = woodTex(tex);
  if (woodVert(tex) && m) m = [m[2], m[3], m[0], m[1], m[4], m[5]];        // planks standing up: the picture's rows and columns swap places
  if (!g || !t || !g.beginTextureFill || (t.baseTexture && !t.baseTexture.valid)) return false;
  const c = tintOf(tint), col = (Math.round(clamp(c[0] * k, 0, 255)) << 16) | (Math.round(clamp(c[1] * k, 0, 255)) << 8) | Math.round(clamp(c[2] * k, 0, 255));
  try {
    g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: new PIXI.Matrix(m[0], m[1], m[2], m[3], m[4], m[5]) });
    let q = tf ? tf(P[0][0], P[0][1]) : P[0];
    g.moveTo(q[0], q[1]);
    for (let i = 1; i < P.length; i++) { q = tf ? tf(P[i][0], P[i][1]) : P[i]; g.lineTo(q[0], q[1]); }
    g.closePath(); g.endFill();
  } catch (e) { TEXS.dead = true; return false; }
  return true;
}
// freshly broken edges: the varnish is ripped away and pale raw wood shows along the break, in a ragged strip that eats a little way into the plank
function freshBands(dr, P, look, base, k, a, tf) {
  const fr = look && look.fresh, inner = look && look.inner; if (!fr) return;
  let cx = 0, cy = 0; for (const p of P) { cx += p[0]; cy += p[1]; } cx /= P.length; cy /= P.length;
  const raw = [Math.min(255, base[0] * 0.3 + 178), Math.min(255, base[1] * 0.3 + 152), Math.min(255, base[2] * 0.3 + 108)];
  for (let i = 0; i < P.length; i++) {
    if (!fr[i] || (inner && inner[i])) continue;
    const A = P[i], B = P[(i + 1) % P.length], dx = B[0] - A[0], dy = B[1] - A[1], L = Math.hypot(dx, dy); if (L < 2) continue;
    let nx = -dy / L, ny = dx / L; if (nx * (cx - (A[0] + B[0]) / 2) + ny * (cy - (A[1] + B[1]) / 2) < 0) { nx = -nx; ny = -ny; }
    const n = clamp(Math.ceil(L / 6), 2, 12), out = [], inn = [], wide = [];
    for (let j = 0; j <= n; j++) {
      const t = j / n, x = A[0] + dx * t, y = A[1] + dy * t, h = Math.abs(Math.sin(x * 12.9898 + y * 78.233) * 43758.5453) % 1;
      const w = (j === 0 || j === n) ? 1.2 : 3 + 6 * h, w2 = w * 1.7 + 3;
      out.push([x, y]); inn.push([x + nx * w, y + ny * w]); wide.push([x + nx * w2, y + ny * w2]);
    }
    gPoly(dr, out.concat(wide.slice().reverse()), rgb(raw, k * 0.85), Math.round(a * 0.5), tf);          // soft halo: the stain of the torn varnish
    gPoly(dr, out.concat(inn.slice().reverse()), rgb(raw, Math.max(0.9, k * 1.1)), a, tf);                                // the bright torn strip
  }
}
// one block: wood texture (or flat material colour) darkened by damage, dark outline. look = { tex, tint, m } from blockLook()
const blockLook = (bl, tf) => ({ tex: blockTex(bl), tint: bl.tint, m: tf ? texMatrix(tf) : null });
function gBlock(dr, P, mat, hpf, tf, alpha, look) {
  const inner = look && look.inner;                                   // edges that are only cut lines between the convex parts of one block: no outline there
  const k = 0.45 + 0.55 * clamp(hpf, 0, 1), a = alpha === undefined ? 255 : alpha, th = 1.8;
  if (look && look.cl >= 0 && look.m && gSailPoly(dr, P, look.cl, look.tint, k, a, look.m, tf)) {          // torn-off sailcloth: its own picture and colour
    for (let i = 0; i < P.length; i++) { if (inner && inner[i]) continue; const q = P[(i + 1) % P.length]; gLine(dr, P[i][0], P[i][1], q[0], q[1], 0.9, rgb(SAIL_PAL.fold, k * 0.85), a, tf); }
    return;
  }
  const tex = look && look.tex >= 0 && look.m ? look.tex : -1;
  if (tex >= 0 && gTexPoly(dr, P, tex, look.tint, k, a, look.m, tf)) {
    const base = woodAvg(tex, look.tint);
    freshBands(dr, P, look, base, k, a, tf);
    for (let i = 0; i < P.length; i++) { if (inner && inner[i]) continue; const q = P[(i + 1) % P.length], fr = look.fresh && look.fresh[i]; gLine(dr, P[i][0], P[i][1], q[0], q[1], fr ? th * 1.25 : th, fr ? rgb(base, 1.55) : rgb(base, k * 0.45), a, tf); }
    return;
  }
  const base = tex >= 0 ? woodAvg(tex, look.tint) : look && look.tint ? look.tint : MATS[mat].col;
  gPoly(dr, P, rgb(base, k), a, tf);
  let gx = 0, gy = 0; for (const p of P) { gx += p[0]; gy += p[1]; } gx /= P.length; gy /= P.length;
  if (!inner || !inner.some((v) => v)) gPoly(dr, P.map((p) => [gx + (p[0] - gx) * 0.8, gy + (p[1] - gy) * 0.8]), rgb(base, k * 1.18), Math.round(a * 0.55), tf);
  freshBands(dr, P, look, base, k, a, tf);
  for (let i = 0; i < P.length; i++) { if (inner && inner[i]) continue; const q = P[(i + 1) % P.length], fr = look && look.fresh && look.fresh[i]; gLine(dr, P[i][0], P[i][1], q[0], q[1], fr ? th * 1.25 : th, fr ? rgb(base, 1.55) : rgb(base, k * 0.5), a, tf); }
}
const dockAim = (type, bd) => bd ? -20 : CANNONS[type].art === "culverin" || CANNONS[type].art === "rodman" ? -12 : CANNONS[type].art === "mallet" ? -45 : CANNONS[type].emin !== undefined && CANNONS[type].emin === CANNONS[type].emax ? -CANNONS[type].emin : -55;          // how a gun is shown in the shipyard
let GA = 255;                           // opacity of the gun drawing (the interior editor shows guns see-through)
function gCannon(dr, bx, by, aimDeg, type, team, tf, z, upx, upy, bnd) {
  // (bx,by) = mount base on the deck, pivot sits 9 px "up" along the ship's up direction (upx,upy)
  // bnd = { t: band thickness, col: band colour } when the gun looks out of a gun port in a side band; then (bx,by) is the port centre
  const t = CANNONS[type], zz = z || 1, a = aimDeg * rad, dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx;
  const barrel = team === 0 ? [74, 78, 88] : [100, 58, 58], wood = [120, 84, 48];
  const sx = -upy, sy = upx;                                  // across the deck
  if (bnd) {
    const hs = Math.min(portSize(t), bnd.t - 2) / 2;                       // half the port square
    const sq = (h, k) => [[bx + sx * h + upx * h, by + sy * h + upy * h], [bx - sx * h + upx * h, by - sy * h + upy * h], [bx - sx * h - upx * h, by - sy * h - upy * h], [bx + sx * h - upx * h, by + sy * h - upy * h]];
    if (bnd.pass !== 2) { gPoly(dr, sq(hs + 2), rgb(bnd.col, 0.45), GA, tf); gPoly(dr, sq(hs), "24;20;18", GA, tf); }          // the frame and the hole
    if (bnd.pass === 1) return;                                            // (a broadside draws every port first and every barrel after, so no barrel ever slips under a neighbour's port)
    const L = bandBarrel(t, aimDeg), w = t.wid / 2, side = dx >= 0 ? 1 : -1;
    const artOk = t.sideArt && gGunArt(dr, t.sideArt, bx, by, dx, dy, L, t.wid * (t.sk || 1), tf, GA, team === 1 ? [255, 205, 195] : null);          // the gun's own picture, stretched to this gun's length and thickness
    if (!artOk) gPoly(dr, [[bx - dx * 3 + nx * w, by - dy * 3 + ny * w], [bx + dx * L + nx * (w - 1), by + dy * L + ny * (w - 1)], [bx + dx * L - nx * (w - 1), by + dy * L - ny * (w - 1)], [bx - dx * 3 - nx * w, by - dy * 3 - ny * w]], rgb(barrel, 1), GA, tf);
    if (!artOk) gLine(dr, bx + dx * (L - 3), by + dy * (L - 3), bx + dx * L, by + dy * L, t.wid + 2, rgb(barrel, 1.4), GA, tf);
    gCircle(dr, bx - side * 0, by, 1.5, "50;50;54", GA, tf, 6);
    return;
  }
  const ph0 = t.ph || 9, px = bx + upx * ph0, py = by + upy * ph0;
  if (t.art && CANNON_ART[t.art]) {                                     // deck guns have their own pictures
    const A = CANNON_ART[t.art], s = t.len / Math.hypot(A.mx - A.px, A.my - A.py), nat = t.art === "mallet" || t.art === "rodman" ? -1 : 1;           // nat = the way the picture's barrel points
    const tn = team === 1 ? [255, 205, 195] : null, mr = (dx >= 0 ? 1 : -1) !== nat;
    const gr = dr.getRendererObject && dr.getRendererObject();
    if ([t.art0, t.art, t.art2, t.art3].map((k) => !k || (!PARTS.dead && texReady(gr, canTex(k)))).every(Boolean)) {          // (map, not every: ask for every picture at once so they all start loading)
          // all the pieces are loaded (else the drawn gun below stands in for a frame or two)
      const mm = mr ? -1 : 1, el0 = Math.hypot(A.mx - A.px, A.my - A.py), lx = mm * (A.mx - A.px) / el0, ly = (A.my - A.py) / el0;          // the carriage pieces never turn with the aim: they stay in the picture's own pose on the deck (only the barrel moves)
      if (t.art0) gSprite(dr, t.art0, px, py, lx, ly, mr, s, tf, GA, tn);   // the back support goes BEHIND the barrel
      const wx = A.bx === undefined ? px : px + mm * s * (A.px - A.bx), wy = A.bx === undefined ? py : py + s * (A.py - A.by);          // the barrel turns about its own pivot (the Mallet's wheel), which sits at this point of the still carriage
      if (gSprite(dr, t.art, wx, wy, dx, dy, mr, s, tf, GA, tn)) {
        if (t.art2) gSprite(dr, t.art2, px, py, lx, ly, mr, s, tf, GA, tn);          // the barrel first, the carriage / stone bed over it
        if (t.art3) gSprite(dr, t.art3, px, py, lx, ly, mr, s, tf, GA, tn);   // the trunnion cap on top of everything
        return;
      }
    }
  }
  if (!t.look) gPoly(dr, [[bx + sx * (8 + t.wid * 0.3), by + sy * (8 + t.wid * 0.3)], [px + sx * (6 + t.wid * 0.25), py + sy * (6 + t.wid * 0.25)], [px - sx * (6 + t.wid * 0.25), py - sy * (6 + t.wid * 0.25)], [bx - sx * (8 + t.wid * 0.3), by - sy * (8 + t.wid * 0.3)]], rgb(wood, 1), GA, tf);
  if (t.look) {
    const hw = t.wid / 2;                                                           // the great guns of history, each with its own silhouette: profile = [distance along the barrel, half width]
    const prof = t.look === "rodman" ? [[-12, 0.55], [-8, 0.9], [0, 1], [t.len * 0.42, 0.9], [t.len * 0.7, 0.66], [t.len * 0.93, 0.6], [t.len, 0.74]]          // the bottle shape of Rodman's casting
      : t.look === "jaivana" ? [[-8, 0.8], [0, 1], [t.len * 0.5, 0.86], [t.len * 0.9, 0.78], [t.len, 0.98]]                                                   // a very long barrel with a flared muzzle
        : [[-4, 0.62], [2, 0.8], [t.len * 0.4, 0.92], [t.len * 0.8, 1], [t.len, 1.04]];                                                                        // Mallet's mortar: short, fat, a wide mouth
    const side1 = prof.map(([u, f]) => [px + dx * u + nx * hw * f, py + dy * u + ny * hw * f]), side2 = prof.map(([u, f]) => [px + dx * u - nx * hw * f, py + dy * u - ny * hw * f]).reverse();
    const cw = t.look === "mallet" ? 1.5 : 1;
    const tdir = dx >= 0 ? -1 : 1;                                       // the trail / chassis rail points away from the muzzle
    if (t.look === "mallet") { const L = t.len * 0.7; gPoly(dr, [[bx - sx * L * 0.62, by - sy * L * 0.62], [bx + sx * L * 0.62, by + sy * L * 0.62], [bx + sx * L * 0.5 + upx * (ph0 - 4), by + sy * L * 0.5 + upy * (ph0 - 4)], [bx - sx * L * 0.5 + upx * (ph0 - 4), by - sy * L * 0.5 + upy * (ph0 - 4)]], rgb([70, 72, 80], 1), GA, tf); }      // the sloped cast-iron bed
    if (t.look === "jaivana") {
      gPoly(dr, [[bx + sx * tdir * 4 + upx * 2, by + sy * tdir * 4 + upy * 2], [bx + sx * tdir * (t.trail + 30), by + sy * tdir * (t.trail + 30)], [bx + sx * tdir * (t.trail + 30) + upx * 6, by + sy * tdir * (t.trail + 30) + upy * 6], [bx + sx * tdir * 4 + upx * 14, by + sy * tdir * 4 + upy * 14]], rgb(wood, 0.85), GA, tf);          // the wooden trail
      const wx = bx + upx * 37, wy = by + upy * 37; gCircle(dr, wx, wy, 37, rgb(wood, 0.8), GA, tf, 28); gCircle(dr, wx, wy, 31, rgb(wood, 0.55), GA, tf, 28); gCircle(dr, wx, wy, 6, rgb(barrel, 1.1), GA, tf, 10);
      for (let k = 0; k < 8; k++) { const a2 = k * Math.PI / 4; gLine(dr, wx, wy, wx + Math.cos(a2) * 33, wy + Math.sin(a2) * 33, 2.2, rgb(wood, 1.15), GA, tf); }      // spokes
    }
    if (t.look === "rodman") {
      gPoly(dr, [[bx + sx * tdir * (t.trail + 40), by + sy * tdir * (t.trail + 40)], [bx - sx * tdir * 40, by - sy * tdir * 40], [bx - sx * tdir * 40 + upx * 7, by - sy * tdir * 40 + upy * 7], [bx + sx * tdir * (t.trail + 40) + upx * 7, by + sy * tdir * (t.trail + 40) + upy * 7]], rgb([60, 62, 70], 1), GA, tf);          // the chassis rail
      gPoly(dr, [[bx + sx * 62, by + sy * 62], [bx - sx * 62, by - sy * 62], [px - sx * 22, py - sy * 22], [px + sx * 22, py + sy * 22]], rgb([78, 80, 90], 1), GA, tf);                  // the barbette carriage
      for (let k = 1; k < 4; k++) { const f = k / 4; gLine(dr, bx + (px - bx) * f - sx * (62 - 40 * f), by + (py - by) * f - sy * (62 - 40 * f), bx + (px - bx) * f + sx * (62 - 40 * f), by + (py - by) * f + sy * (62 - 40 * f), 1.5, rgb([50, 52, 60], 1), GA, tf); }
    }
    gPoly(dr, side1.concat(side2), rgb(barrel, 1), GA, tf);
    for (const [u, f] of prof.slice(1, -1)) gLine(dr, px + dx * u + nx * hw * f, py + dy * u + ny * hw * f, px + dx * u - nx * hw * f, py + dy * u - ny * hw * f, 1.6, rgb(barrel, 0.55), GA, tf);          // the reinforcing rings
    gLine(dr, px + dx * (t.len - 4), py + dy * (t.len - 4), px + dx * t.len, py + dy * t.len, t.wid * prof[prof.length - 1][1] + 1, rgb(barrel, 1.45), GA, tf);
    const br = hw * prof[prof.length - 1][1] * (1 - Math.abs(dx)) * 0.85; if (br > 0.8) gCircle(dr, px + dx * t.len, py + dy * t.len, br, "18;16;16", GA, tf, 10);
    gCircle(dr, px, py, 5.5 + t.wid * 0.22 * cw, rgb(wood, 0.8), GA, tf, 10); gCircle(dr, px, py, 2.5, "50;50;54", GA, tf, 8);
    return;
  }
  const w = t.wid / 2, back = -7, fwd = t.len;
  gPoly(dr, [[px + dx * back + nx * w, py + dy * back + ny * w], [px + dx * fwd + nx * (w - 1), py + dy * fwd + ny * (w - 1)],
    [px + dx * fwd - nx * (w - 1), py + dy * fwd - ny * (w - 1)], [px + dx * back - nx * w, py + dy * back - ny * w]], rgb(barrel, 1), GA, tf);
  gLine(dr, px + dx * (fwd - 3) + nx * 0, py + dy * (fwd - 3), px + dx * fwd, py + dy * fwd, t.wid + 2, rgb(barrel, 1.4), GA, tf);
  gCircle(dr, px, py, 5.5 + t.wid * 0.3, rgb(wood, 0.8), GA, tf, 10);
  gCircle(dr, px, py, 2, "50;50;54", GA, tf, 8);
}
// side bands: coloured strips cut to the shape of the hull blocks. tf maps ship-local points to the screen/world.
function drawBands(dr, blocks, bands, tf, z, alpha, m, cache) {          // m = texture matrix of the ship (so a wood band continues the planks of the hull)
  const a = alpha === undefined ? 255 : alpha;
  for (const q of bandPolysCached(blocks, bands, cache)) {
    const bd = bands[q.bi]; if (bd.gs) continue;                      // gun segments are invisible (shipyard guide only)
    const P = tf ? q.pts.map((p) => tf(p[0], p[1])) : q.pts;
    if (isTrim(bd)) { if (!gTrimPoly(dr, P, bd, tf, a)) gPoly(dr, P, rgb(bd.tint || [200, 150, 40], 1), a, null); continue; }          // golden trim: the picture is its own outline
    const tex = bd.tex !== undefined && bd.tex >= 0 && m ? bd.tex : -1;
    let col = BAND_COLS[bd.c].col;
    if (tex >= 0) { if (!gTexPoly(dr, P, tex, bd.tint, 1, a, m, null)) gPoly(dr, P, rgb(woodAvg(tex, bd.tint), 1), a, null); col = woodAvg(tex, bd.tint); }
    else { if (bd.tint) col = bd.tint; gPoly(dr, P, rgb(col, 1), a, null); }
    const ec = rgb(col, 0.45);
    const th = 1.4 * (z || 1);
    for (const run of bandEdgeRuns(q, bd)) {          // thin dark edges: a curved edge is ONE ribbon (its outline worked out once, in ship coordinates), not hundreds of little lines
      if (run.length === 2) { const a0 = tf ? tf(run[0][0], run[0][1]) : run[0], b0 = tf ? tf(run[1][0], run[1][1]) : run[1]; gLine(dr, a0[0], a0[1], b0[0], b0[1], th, ec, a, null); continue; }
      if (run.rib === undefined || run.ribTh !== th) { run.ribTh = th; run.rib = ribbonPoly(run, th); }
      gPoly(dr, run.rib, ec, a, tf);
    }
  }
}
function ribbonPoly(P, th) {                    // the outline of a polyline with thickness (what gRibbon draws), as a point list
  const n = P.length, up = [], dn = [];
  for (let i = 0; i < n; i++) {
    const p0 = P[Math.max(0, i - 1)], p1 = P[Math.min(n - 1, i + 1)], dx = p1[0] - p0[0], dy = p1[1] - p0[1], l = Math.hypot(dx, dy) || 1, nx = -dy / l * th / 2, ny = dx / l * th / 2;
    up.push([P[i][0] + nx, P[i][1] + ny]); dn.push([P[i][0] - nx, P[i][1] - ny]);
  }
  return up.concat(dn.reverse());
}
function simplifyRun(P, tol) {                  // Douglas-Peucker: points that lie within tol of the line between their neighbours add nothing
  if (P.length < 3) return P;
  const keep = new Uint8Array(P.length); keep[0] = keep[P.length - 1] = 1;
  const st = [[0, P.length - 1]];
  while (st.length) {
    const [a, b] = st.pop(); let md = 0, mi = -1; const ax = P[a][0], ay = P[a][1], dx = P[b][0] - ax, dy = P[b][1] - ay, l = Math.hypot(dx, dy) || 1e-9;
    for (let i = a + 1; i < b; i++) { const d = Math.abs((P[i][0] - ax) * dy - (P[i][1] - ay) * dx) / l; if (d > md) { md = d; mi = i; } }
    if (md > tol && mi > 0) { keep[mi] = 1; st.push([a, mi], [mi, b]); }
  }
  return P.filter((_, i) => keep[i]);
}
function bandEdgeRuns(q, bd) {                  // the dark edge lines of one band piece, joined into runs of consecutive points (worked out once, remembered on the cached piece)
  if (q.runs) return q.runs;
  const segs = [];
  if (q.edges) for (const e of q.edges) segs.push([[e[0], e[1]], [e[2], e[3]]]);
  else {
    const y0 = bd.y - bd.t / 2, y1 = bd.y + bd.t / 2;
    for (let i = 0; i < q.pts.length; i++) {
      const u = q.pts[i], v = q.pts[(i + 1) % q.pts.length];
      if ((Math.abs(u[1] - y0) < 0.01 && Math.abs(v[1] - y0) < 0.01) || (Math.abs(u[1] - y1) < 0.01 && Math.abs(v[1] - y1) < 0.01) || (bd.ea !== undefined && Math.abs(u[0] - bd.ea) < 0.01 && Math.abs(v[0] - bd.ea) < 0.01) || (bd.eb !== undefined && Math.abs(u[0] - bd.eb) < 0.01 && Math.abs(v[0] - bd.eb) < 0.01)) segs.push([u, v]);
    }
  }
  const key = (p) => Math.round(p[0] * 20) + "," + Math.round(p[1] * 20), at = new Map(), used = new Uint8Array(segs.length), runs = [];          // join the segments end to end, in whatever order they come
  segs.forEach((sg, i) => { for (const e of [0, 1]) { const k = key(sg[e]); (at.get(k) || at.set(k, []).get(k)).push([i, e]); } });
  const next = (p, from) => { const L = at.get(key(p)); if (L) for (const [i, e] of L) if (!used[i] && i !== from) return [i, e]; return null; };
  for (let i0 = 0; i0 < segs.length; i0++) {
    if (used[i0]) continue;
    used[i0] = 1; const run = [segs[i0][0], segs[i0][1]];
    for (let g = next(run[run.length - 1], -1); g; g = next(run[run.length - 1], -1)) { used[g[0]] = 1; run.push(segs[g[0]][1 - g[1]]); }          // on from the end
    for (let g = next(run[0], -1); g; g = next(run[0], -1)) { used[g[0]] = 1; run.unshift(segs[g[0]][1 - g[1]]); }          // and back from the start
    let st = 0;                                    // cut the run at sharp corners (a ribbon bends smoothly; a 90 degree corner would be notched)
    for (let k = 1; k < run.length - 1; k++) {
      const a0 = run[k - 1], b0 = run[k], c0 = run[k + 1], zz = (b0[0] - a0[0]) * (c0[1] - b0[1]) - (b0[1] - a0[1]) * (c0[0] - b0[0]), dd = (b0[0] - a0[0]) * (c0[0] - b0[0]) + (b0[1] - a0[1]) * (c0[1] - b0[1]);
      if (Math.abs(Math.atan2(zz, dd)) > 0.6) { runs.push(run.slice(st, k + 1)); st = k; }
    }
    runs.push(run.slice(st));
  }
  return (q.runs = runs.map((r) => simplifyRun(r, 0.1)));
}
// ---------- rope + window pictures (textures/parts): PIXI textures drawn through the painter's Graphics, like the woods. Flat fallbacks if that is not possible.
const PARTS = { rope: null, wins: [], dead: false };
function partTex(uri, repeat) {
  if (PARTS.dead || typeof PIXI === "undefined") return null;
  try { const t = PIXI.Texture.from(uri); mip(t); if (repeat && t.baseTexture && PIXI.WRAP_MODES) t.baseTexture.wrapMode = repeat === 2 && PIXI.WRAP_MODES.MIRRORED_REPEAT !== undefined ? PIXI.WRAP_MODES.MIRRORED_REPEAT : PIXI.WRAP_MODES.REPEAT; return t; } catch (e) { PARTS.dead = true; return null; }
}
const trimTexP = (i) => (PARTS.trim = PARTS.trim || [])[i] || (PARTS.trim[i] = partTex(TRIM_ART[i].uri, 2));          // trims tile mirrored along the band, so a join is never visible
// a golden trim band: the picture laid along the strip (bd.rt = its angle), its height = the band's thickness bd.t; P = the clipped polygon in drawing space, tf maps strip-local points to it. false if it could not.
function gTrimPoly(dr, P, bd, tf, alpha) {
  const A = TRIM_ART[bd.trim], g = dr.getRendererObject && dr.getRendererObject(), t = PARTS.dead || !A ? null : trimTexP(bd.trim);
  if (!texReady(g, t) || P.length < 3) return false;
  const ph = (bd.rt || 0) * rad, ux = Math.cos(ph), uy = Math.sin(ph), vx = -uy, vy = ux, s = bd.t / A.h, mp = (x, y) => (tf ? tf(x, y) : [x, y]);
  const ox = -vx * bd.t / 2, oy = bd.y - vy * bd.t / 2, O = mp(ox, oy), X = mp(ox + ux, oy + uy), Y = mp(ox + vx, oy + vy), c = bd.tint || [255, 255, 255];
  try {
    g.beginTextureFill({ texture: t, color: (Math.round(c[0]) << 16) | (Math.round(c[1]) << 8) | Math.round(c[2]), alpha: alpha / 255, matrix: new PIXI.Matrix((X[0] - O[0]) * s, (X[1] - O[1]) * s, (Y[0] - O[0]) * s, (Y[1] - O[1]) * s, O[0], O[1]) });
    g.moveTo(P[0][0], P[0][1]); for (let i = 1; i < P.length; i++) g.lineTo(P[i][0], P[i][1]);
    g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
const ropeTex = () => (PARTS.rope = PARTS.rope || partTex(ROPE_TEX.uri, true));
const winSpec = (s) => WINDOW_TEX[((s | 0) % WINDOW_TEX.length + WINDOW_TEX.length) % WINDOW_TEX.length];
function winTex(s) { const i = ((s | 0) % WINDOW_TEX.length + WINDOW_TEX.length) % WINDOW_TEX.length; return PARTS.wins[i] || (PARTS.wins[i] = partTex(WINDOW_TEX[i].uri, false)); }
const canTex = (k) => (PARTS.can = PARTS.can || {})[k] || (PARTS.can[k] = partTex(CANNON_ART[k].uri, false));
const sailTexP = (i) => (PARTS.sail = PARTS.sail || [])[i] || (PARTS.sail[i] = partTex(SAIL_TEX[i].uri, true));
// a sail's cloth: the polygon filled with a sail picture (tiled, anchored at (ox,oy) so it travels with the ship). kk darkens it (torn sails). false if it could not.
function gCloth(dr, pts, ti, kk, tf, alpha, ox, oy) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = SAIL_TEX[ti], t = PARTS.dead || !A ? null : sailTexP(ti);
  if (!texReady(g, t) || pts.length < 3) return false;
  const O = tf ? tf(ox, oy) : [ox, oy], X = tf ? tf(ox + 1, oy) : [ox + 1, oy], Y = tf ? tf(ox, oy + 1) : [ox, oy + 1], s = A.sc;
  const v = Math.round(clamp(kk, 0, 1) * 255), P = tf ? pts.map((q) => tf(q[0], q[1])) : pts;
  try {
    g.beginTextureFill({ texture: t, color: (v << 16) | (v << 8) | v, alpha: alpha / 255, matrix: new PIXI.Matrix((X[0] - O[0]) * s, (X[1] - O[1]) * s, (Y[0] - O[0]) * s, (Y[1] - O[1]) * s, O[0], O[1]) });
    g.moveTo(P[0][0], P[0][1]); for (let i = 1; i < P.length; i++) g.lineTo(P[i][0], P[i][1]);
    g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
const sparTexP = (k) => (PARTS.spar = PARTS.spar || {})[k] || (PARTS.spar[k] = partTex(SPAR_ART[k].uri, k === "mast" || k === "yard"));
// mast / yard wood: a grey wood picture tinted to the timber colour (col = the colour wanted), grain along (ux,uy), tiled from the anchor (ox,oy). pts in the same space as tf's input. false if it could not.
function gSparFill(dr, pts, key, col, tf, ox, oy, ux, uy, alpha) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = SPAR_ART[key], t = PARTS.dead || !A ? null : sparTexP(key);
  if (!texReady(g, t) || pts.length < 3) return false;
  const mp = (x, y) => (tf ? tf(x, y) : [x, y]), O = mp(ox, oy), X = mp(ox + ux, oy + uy), Y = mp(ox - uy, oy + ux), s = A.sc, P = pts.map((q) => mp(q[0], q[1]));
  const cc = (v) => Math.round(clamp(v * 255 / A.mean, 0, 255));
  try {
    g.beginTextureFill({ texture: t, color: (cc(col[0]) << 16) | (cc(col[1]) << 8) | cc(col[2]), alpha: (alpha === undefined ? 255 : alpha) / 255, matrix: new PIXI.Matrix((X[0] - O[0]) * s, (X[1] - O[1]) * s, (Y[0] - O[0]) * s, (Y[1] - O[1]) * s, O[0], O[1]) });
    g.moveTo(P[0][0], P[0][1]); for (let i = 1; i < P.length; i++) g.lineTo(P[i][0], P[i][1]);
    g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
// a band picture (rope binding / iron band) laid across a spar: centre (cx,cy), (ax,ay) = unit vector across the spar, w across, h along. false if not possible.
function gBand(dr, key, cx, cy, ax, ay, w, h, tf, alpha) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = SPAR_ART[key], t = PARTS.dead || !A ? null : sparTexP(key);
  if (!texReady(g, t)) return false;
  const vx = -ay, vy = ax, mp = (x, y) => (tf ? tf(x, y) : [x, y]);
  const o = [cx - ax * w / 2 - vx * h / 2, cy - ay * w / 2 - vy * h / 2], O = mp(o[0], o[1]), X = mp(o[0] + ax * w, o[1] + ay * w), Y = mp(o[0] + vx * h, o[1] + vy * h), Z = mp(o[0] + ax * w + vx * h, o[1] + ay * w + vy * h);
  try {
    g.beginTextureFill({ texture: t, color: 0xffffff, alpha: (alpha === undefined ? 255 : alpha) / 255, matrix: new PIXI.Matrix((X[0] - O[0]) / A.w, (X[1] - O[1]) / A.w, (Y[0] - O[0]) / A.h, (Y[1] - O[1]) / A.h, O[0], O[1]) });
    g.moveTo(O[0], O[1]); g.lineTo(X[0], X[1]); g.lineTo(Z[0], Z[1]); g.lineTo(Y[0], Y[1]); g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
// where the cloth's two sides are at height y: [left, right] (the outer intersections of a horizontal line with the outline)
function scanRange(P, y) {
  let lo = 1e18, hi = -1e18;
  for (let i = 0; i < P.length; i++) { const a = P[i], b = P[(i + 1) % P.length]; if ((a[1] - y) * (b[1] - y) <= 0 && a[1] !== b[1]) { const x = a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]); if (x < lo) lo = x; if (x > hi) hi = x; } }
  return hi >= lo ? [lo, hi] : null;
}
function clipBand(P, y0, y1) {            // the part of a polygon between two heights (Sutherland-Hodgman, two half-planes)
  const cut = (poly, keep) => { const out = []; for (let i = 0; i < poly.length; i++) { const a = poly[i], b = poly[(i + 1) % poly.length], ka = keep(a), kb = keep(b); if (ka) out.push(a); if (ka !== kb) { const t = (ka ? 1 : 0); const yy = keep.y, f = (yy - a[1]) / (b[1] - a[1]); out.push([a[0] + (b[0] - a[0]) * f, yy]); } } return out; };
  const k0 = (p) => p[1] >= y0; k0.y = y0; const k1 = (p) => p[1] <= y1; k1.y = y1;
  const r = cut(cut(P, k0), k1); return r.length >= 3 ? r : null;
}
// the matrix that carries picture pixels (tx,ty) onto the screen so that three picture points land exactly on three screen points (an affine map is fixed by three points)
function triMatrix(T, S) {
  const d1x = T[1][0] - T[0][0], d1y = T[1][1] - T[0][1], d2x = T[2][0] - T[0][0], d2y = T[2][1] - T[0][1], det = d1x * d2y - d1y * d2x; if (Math.abs(det) < 1e-9) return null;
  const p1x = S[1][0] - S[0][0], p1y = S[1][1] - S[0][1], p2x = S[2][0] - S[0][0], p2y = S[2][1] - S[0][1];
  const a = (p1x * d2y - p2x * d1y) / det, c = (p2x * d1x - p1x * d2x) / det, b = (p1y * d2y - p2y * d1y) / det, d = (p2y * d1x - p1y * d2x) / det;
  return new PIXI.Matrix(a, b, c, d, S[0][0] - a * T[0][0] - c * T[0][1], S[0][1] - b * T[0][0] - d * T[0][1]);
}
// a sail's cloth with its picture WARPED WITH THE SAIL as one continuous surface: every point of the sail gets picture coordinates from where it sits across the sail's width (centre line and width at that height), and the cloth is drawn as thin triangles whose picture mapping is exact at their corners. Neighbouring triangles share corners, so the picture is continuous across them (no cut lines, however the sail billows or curls); the triangles only overlap a little so no hairline shows between them. Row spacing is chosen by the maths: rows are as far apart as one straight triangle can follow the curve within 0.6 px.
// outline = the whole sail, pieces = the parts to fill (the outline itself, or what is left round holes), my = the mast foot (the picture's vertical anchor)
function gClothBands(dr, outline, pieces, ti, kk, tf, alpha, my, tint) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = SAIL_TEX[ti], t = PARTS.dead || !A ? null : sailTexP(ti);
  if (!texReady(g, t) || outline.length < 3) return false;
  let ymin = 1e18, ymax = -1e18, wref = 1; for (const q of outline) { ymin = Math.min(ymin, q[1]); ymax = Math.max(ymax, q[1]); }
  if (ymax - ymin < 1) return false;
  const NS = clamp(Math.ceil((ymax - ymin) / 1.5), 2, 260), fh = (ymax - ymin) / NS, fine = [];
  for (let i = 0; i <= NS; i++) { const r = scanRange(outline, clamp(ymin + i * fh, ymin + 0.01, ymax - 0.01)); fine.push(r ? { y: ymin + i * fh, xc: (r[0] + r[1]) / 2, w: Math.max(r[1] - r[0], 0.5) } : null); if (r) wref = Math.max(wref, r[1] - r[0]); }
  const firstOk = fine.find((q) => q); if (!firstOk) return false;
  for (let i = 0; i <= NS; i++) if (!fine[i]) fine[i] = fine[i - 1] || firstOk;
  const s = A.sc, vert = (e, sd) => { const wp = Math.max(e.w, 0.25 * wref), H = e.w * 0.6 + 5; return { p: [e.xc + sd * H, e.y], u: [sd * H / wp * wref / s, (e.y - my) / s] }; };
  // how far (world px) the two-triangle picture mapping of rows j..k is from the exact one at the sail's edges and centre line in between
  const quadErr = (j, k) => {
    const e0 = fine[j], e1 = fine[k], V = [vert(e0, -1), vert(e0, 1), vert(e1, 1), vert(e1, -1)];
    const T1 = triMatrix([V[0], V[1], V[2]].map((q) => q.p), [V[0], V[1], V[2]].map((q) => q.u)), T2 = triMatrix([V[0], V[2], V[3]].map((q) => q.p), [V[0], V[2], V[3]].map((q) => q.u));
    if (!T1 || !T2) return 1e9;
    let worst = 0;
    for (let i = j; i <= k; i++) {
      const e = fine[i], wp = Math.max(e.w, 0.25 * wref);
      for (const f of [-0.5, 0, 0.5]) {
        const x = e.xc + f * e.w, y = e.y, cr = (V[2].p[0] - V[0].p[0]) * (y - V[0].p[1]) - (V[2].p[1] - V[0].p[1]) * (x - V[0].p[0]), T = cr <= 0 ? T1 : T2;
        const uAff = T.a * x + T.c * y + T.tx, uTrue = f * e.w / wp * wref / s;
        worst = Math.max(worst, Math.abs(uAff - uTrue) * (wp / wref) * s);
      }
    }
    return worst;
  };
  const rows = [0];
  for (let j = 0; j < NS;) {
    let k = j + 1;
    for (; k < NS; k++) if (quadErr(j, k + 1) > 0.7) break;
    rows.push(k); j = k;
  }
  const mp = (x, y) => (tf ? tf(x, y) : [x, y]), c = tint || [255, 255, 255], kc = clamp(kk, 0, 1);
  const col = (Math.round(clamp(c[0] * kc, 0, 255)) << 16) | (Math.round(clamp(c[1] * kc, 0, 255)) << 8) | Math.round(clamp(c[2] * kc, 0, 255));
  try {
    for (let r = 0; r + 1 < rows.length; r++) {
      const e0 = fine[rows[r]], e1 = fine[rows[r + 1]], V = [vert(e0, -1), vert(e0, 1), vert(e1, 1), vert(e1, -1)];
      for (const ix of [[0, 1, 2], [0, 2, 3]]) {
        const tv = ix.map((i) => V[i]), W = tv.map((q) => q.p), M = triMatrix(tv.map((q) => q.u), W.map((q) => mp(q[0], q[1]))); if (!M) continue;
        const cx = (W[0][0] + W[1][0] + W[2][0]) / 3, cy = (W[0][1] + W[1][1] + W[2][1]) / 3;
        const big = W.map((q) => { const dx = q[0] - cx, dy = q[1] - cy, l = Math.hypot(dx, dy) || 1; return [q[0] + dx / l * 0.9, q[1] + dy / l * 0.9]; });
        for (const pc of pieces) {
          const cp = clipConvex(pc, big); if (!cp || cp.length < 3) continue;
          g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: M });
          const P = cp.map((q) => mp(q[0], q[1])); g.moveTo(P[0][0], P[0][1]); for (let i = 1; i < P.length; i++) g.lineTo(P[i][0], P[i][1]); g.closePath(); g.endFill();
        }
      }
    }
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
// The cloth picture bent by the billow itself. The sail has a REST shape (no wind) and the shape it has now; every point of the rest cloth carries its own picture point (the weave never changes scale on its own) and is moved by the displacement of the sail's edge (smoothly blended inwards), so the weave and the seams curve exactly as far as the cloth does. The cloth is a grid of small triangles whose picture mapping is exact at the corners and shared with the neighbours (continuous, no cut lines); each triangle is clipped to the real pieces of the cloth (the outline, or what is left round holes).
// sail / rest = the current and the rest outline (same number of points, same order); ox, oy = the mast foot, where the picture is anchored to the ship
const VIEW = { on: false, x0: 0, x1: 0, y0: 0, y1: 0, z: 1 };          // the part of the world on screen (set every frame in a battle): drawing skips what lies wholly outside it
function setView(cx, cy, w, h, z) { VIEW.on = true; VIEW.z = z; VIEW.x0 = cx - w / 2 - 40; VIEW.x1 = cx + w / 2 + 40; VIEW.y0 = cy - h / 2 - 40; VIEW.y1 = cy + h / 2 + 40; }
const inView = (x0, y0, x1, y1) => !VIEW.on || (x1 >= VIEW.x0 && x0 <= VIEW.x1 && y1 >= VIEW.y0 && y0 <= VIEW.y1);
function insideConvex(poly, tri) {              // are all three corners of tri inside the convex polygon (either winding)?
  const n = poly.length;
  for (const v of tri) {
    let pos = false, neg = false;
    for (let i = 0; i < n; i++) { const a = poly[i], b = poly[(i + 1) % n], c = (b[0] - a[0]) * (v[1] - a[1]) - (b[1] - a[1]) * (v[0] - a[0]); if (c > 1e-6) pos = true; else if (c < -1e-6) neg = true; if (pos && neg) return false; }
  }
  return true;
}
function gClothMesh(dr, sail, rest, pieces, ti, kk, tf, alpha, ox, oy, tint, rot) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = SAIL_TEX[ti], t = PARTS.dead || !A ? null : sailTexP(ti);
  if (!texReady(g, t) || sail.length < 3 || rest.length !== sail.length) return false;
  const n = sail.length, sc = A.sc, mp = (x, y) => (tf ? tf(x, y) : [x, y]), c = tint || [255, 255, 255], kc = clamp(kk, 0, 1);
  const col = (Math.round(clamp(c[0] * kc, 0, 255)) << 16) | (Math.round(clamp(c[1] * kc, 0, 255)) << 8) | Math.round(clamp(c[2] * kc, 0, 255));
  const D = rest.map((r, i) => [sail[i][0] - r[0], sail[i][1] - r[1]]); let maxD = 0; for (const d of D) maxD = Math.max(maxD, Math.abs(d[0]), Math.abs(d[1]));
  const rc = Math.cos(rot || 0), rs = Math.sin(rot || 0), T = (x, y) => { const dx = x - ox, dy = y - oy; return [(dx * rc + dy * rs) / sc, (-dx * rs + dy * rc) / sc]; };          // the picture is turned WITH the sail (a leaning mast / bowsprit), so its threads and seams follow the cloth
  try {
    if (maxD < 0.05) {                            // no billow: the picture lies flat, one fill per piece
      const O = mp(ox, oy), X = mp(ox + sc * rc, oy + sc * rs), Y = mp(ox - sc * rs, oy + sc * rc), M = new PIXI.Matrix(X[0] - O[0], X[1] - O[1], Y[0] - O[0], Y[1] - O[1], O[0], O[1]);
      for (const pc of pieces) { g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: M }); const P = pc.map((q) => mp(q[0], q[1])); g.moveTo(P[0][0], P[0][1]); for (let i = 1; i < P.length; i++) g.lineTo(P[i][0], P[i][1]); g.closePath(); g.endFill(); }
      return true;
    }
    let x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (const r of rest) { x0 = Math.min(x0, r[0]); x1 = Math.max(x1, r[0]); y0 = Math.min(y0, r[1]); y1 = Math.max(y1, r[1]); }
    const size = Math.max(x1 - x0, y1 - y0, 1), zc = VIEW.z, mg = Math.min(60, maxD * 1.15 + 2);          // the mesh reaches past the rest shape: a pulled corner or a strong billow moves the cloth outside it, and that cloth still needs its picture
    const cell = clamp(0.7 * size / Math.sqrt(zc * maxD + 0.05), 12, Math.max(22, size));          // as fine as the billow needs, no finer: the picture stays within a third of a screen pixel of the exact warp
    x0 -= mg; x1 += mg; y0 -= mg; y1 += mg;
    const nx = Math.max(1, Math.ceil((x1 - x0) / cell)), ny = Math.max(1, Math.ceil((y1 - y0) / cell)), gx = (x1 - x0) / nx, gy = (y1 - y0) / ny;
    let bx0 = 1e9, bx1 = -1e9, by0 = 1e9, by1 = -1e9; for (const pc of pieces) for (const q of pc) { bx0 = Math.min(bx0, q[0]); bx1 = Math.max(bx1, q[0]); by0 = Math.min(by0, q[1]); by1 = Math.max(by1, q[1]); }
    const pbox = pieces.map((pc) => { let a = 1e9, b = 1e9, c = -1e9, d = -1e9; for (const q of pc) { a = Math.min(a, q[0]); c = Math.max(c, q[0]); b = Math.min(b, q[1]); d = Math.max(d, q[1]); } return [a - 1, b - 1, c + 1, d + 1]; });
    const gw = nx + 1, N = gw * (ny + 1), QX = new Float64Array(N), QY = new Float64Array(N), TU = new Float64Array(N), TV = new Float64Array(N), SX = new Float64Array(N), SY = new Float64Array(N);
    for (let j = 0; j <= ny; j++) for (let i = 0; i <= nx; i++) {            // the grid: where each point of the rest cloth is now, its picture point, and where that lands on screen (once per point, not once per triangle)
      const px = x0 + i * gx, py = y0 + j * gy, k = j * gw + i;
      let sw = 0, dx = 0, dy = 0; for (let m = 0; m < n; m++) { const ex = px - rest[m][0], ey = py - rest[m][1], w = 1 / (ex * ex + ey * ey + 1); sw += w; dx += w * D[m][0]; dy += w * D[m][1]; }
      QX[k] = px + dx / sw; QY[k] = py + dy / sw;
      const ux = px - ox, uy = py - oy; TU[k] = (ux * rc + uy * rs) / sc; TV[k] = (-ux * rs + uy * rc) / sc;
      const sp = mp(QX[k], QY[k]); SX[k] = sp[0]; SY[k] = sp[1];
    }
    const tri = (i0, i1, i2) => {
      const q0x = QX[i0], q1x = QX[i1], q2x = QX[i2], q0y = QY[i0], q1y = QY[i1], q2y = QY[i2];
      if (Math.max(q0x, q1x, q2x) < bx0 || Math.min(q0x, q1x, q2x) > bx1 || Math.max(q0y, q1y, q2y) < by0 || Math.min(q0y, q1y, q2y) > by1) return;          // wholly outside the cloth
      if (VIEW.on && (Math.max(SX[i0], SX[i1], SX[i2]) < VIEW.x0 || Math.min(SX[i0], SX[i1], SX[i2]) > VIEW.x1 || Math.max(SY[i0], SY[i1], SY[i2]) < VIEW.y0 || Math.min(SY[i0], SY[i1], SY[i2]) > VIEW.y1)) return;          // off the screen
      const d1x = TU[i1] - TU[i0], d1y = TV[i1] - TV[i0], d2x = TU[i2] - TU[i0], d2y = TV[i2] - TV[i0], det = d1x * d2y - d1y * d2x; if (Math.abs(det) < 1e-9) return;
      const p1x = SX[i1] - SX[i0], p1y = SY[i1] - SY[i0], p2x = SX[i2] - SX[i0], p2y = SY[i2] - SY[i0];
      const ma = (p1x * d2y - p2x * d1y) / det, mc = (p2x * d1x - p1x * d2x) / det, mb = (p1y * d2y - p2y * d1y) / det, md = (p2y * d1x - p1y * d2x) / det;
      const M = new PIXI.Matrix(ma, mb, mc, md, SX[i0] - ma * TU[i0] - mc * TV[i0], SY[i0] - mb * TU[i0] - md * TV[i0]);
      const cx = (q0x + q1x + q2x) / 3, cy = (q0y + q1y + q2y) / 3, big = [[q0x, q0y], [q1x, q1y], [q2x, q2y]];
      for (const v of big) { const ex = v[0] - cx, ey = v[1] - cy, l = Math.hypot(ex, ey) || 1; v[0] += ex / l * 0.9; v[1] += ey / l * 0.9; }
      const tx0 = Math.min(big[0][0], big[1][0], big[2][0]), tx1 = Math.max(big[0][0], big[1][0], big[2][0]), ty0 = Math.min(big[0][1], big[1][1], big[2][1]), ty1 = Math.max(big[0][1], big[1][1], big[2][1]);
      for (let pi = 0; pi < pieces.length; pi++) {
        const pb = pbox[pi]; if (tx1 < pb[0] || tx0 > pb[2] || ty1 < pb[1] || ty0 > pb[3]) continue;
        const cp = insideConvex(pieces[pi], big) ? big : clipConvex(pieces[pi], big); if (!cp || cp.length < 3) continue;          // wholly inside the piece: nothing to cut
        g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: M });
        const P = cp.map((q) => mp(q[0], q[1])); g.moveTo(P[0][0], P[0][1]); for (let k = 1; k < P.length; k++) g.lineTo(P[k][0], P[k][1]); g.closePath(); g.endFill();
      }
    };
    for (let j = 0; j < ny; j++) for (let i = 0; i < nx; i++) { const a = j * gw + i, b = a + 1, c = a + gw + 1, d = a + gw; tri(a, b, c); tri(a, c, d); }
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
// a piece of torn-off cloth (flying wreckage): the sail's own picture and colour, in the wreck's own coordinates
function gSailPoly(dr, P, ti, tint, k, alpha, m, tf) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = SAIL_TEX[ti], t = PARTS.dead || !A ? null : sailTexP(ti);
  if (!texReady(g, t) || !m) return false;
  const c = tint || [255, 255, 255], kc = clamp(k, 0, 1), col = (Math.round(clamp(c[0] * kc, 0, 255)) << 16) | (Math.round(clamp(c[1] * kc, 0, 255)) << 8) | Math.round(clamp(c[2] * kc, 0, 255));
  try {
    g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: new PIXI.Matrix(m[0] * A.sc, m[1] * A.sc, m[2] * A.sc, m[3] * A.sc, m[4], m[5]) });
    const Q = P.map((q) => (tf ? tf(q[0], q[1]) : q)); g.moveTo(Q[0][0], Q[0][1]); for (let i = 1; i < Q.length; i++) g.lineTo(Q[i][0], Q[i][1]); g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
const preloadParts = () => { Object.keys(SPAR_ART).forEach(sparTexP); SAIL_TEX.forEach((_, i) => sailTexP(i)); ropeTex(); Object.keys(FX_ART).forEach(fxTex); WINDOW_TEX.forEach((w, i) => winTex(i)); Object.keys(CANNON_ART).forEach(canTex); };          // start loading the pictures early, so the first frames are not flat
const texReady = (g, t) => g && t && g.beginTextureFill && !(t.baseTexture && !t.baseTexture.valid);
// a gun picture: the picture point (px,py) goes to (x,y); the barrel (picture direction pivot->muzzle) points along (dx,dy); mirror flips the picture left-right; s = world px per picture px. tf as for ropes. false if not possible.
function gRing(dr, x, y, size, tf, k) {            // an iron ring hanging down from (x, y): the picture cut out of the gaff end hardware, or a drawn circle if the picture is not there
  const A = CANNON_ART.ring, kk = k === undefined ? 1 : k;
  if (A && gSprite(dr, "ring", x, y, 0, 1, false, size / A.w, tf, 255, [255 * kk, 255 * kk, 255 * kk])) return;
  gCircle(dr, x, y + size * 0.5, size * 0.42, rgb([70, 58, 50], kk), 255, tf, 10);
}
// a side gun's picture: the trunnion (pu) sits on the port centre (bx,by), the muzzle at length L along (dx,dy); the picture is stretched along the barrel by L / (muzzle part) and across it so the thickness at the trunnion = wid. Drawn upright (never upside down) whichever way it points.
function gGunArt(dr, key, bx, by, dx, dy, L, wid, tf, alpha, tint) {
  const g = dr.getRendererObject && dr.getRendererObject(), A = CANNON_ART[key]; if (!A || !A.pu) return false;
  const t = PARTS.dead ? null : canTex(key); if (!texReady(g, t)) return false;
  const side = dx >= 0 ? 1 : -1, nx = -dy * side, ny = dx * side, sa = Math.max(0.01, L) / (A.w - A.pu), sp = wid / A.th;
  const P0 = tf ? tf(bx, by) : [bx, by], Pi = tf ? tf(bx + dx * sa, by + dy * sa) : [bx + dx * sa, by + dy * sa], Pj = tf ? tf(bx + nx * sp, by + ny * sp) : [bx + nx * sp, by + ny * sp];
  const ax = Pi[0] - P0[0], ay = Pi[1] - P0[1], cx = Pj[0] - P0[0], cy = Pj[1] - P0[1];
  const tx = P0[0] - ax * A.pu - cx * A.cy, ty = P0[1] - ay * A.pu - cy * A.cy, q = (u, v) => [tx + ax * u + cx * v, ty + ay * u + cy * v];
  const dp = Math.min(0.5 * wid / sa, A.pu), u0 = Math.max(0, A.pu - dp - 1 / sa), col = tint ? (Math.round(tint[0]) << 16) | (Math.round(tint[1]) << 8) | Math.round(tint[2]) : 0xffffff;
  try {
    g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: new PIXI.Matrix(ax, ay, cx, cy, tx, ty) });
    const hb = 0.62 * A.th, ue = u0 + dp, poly = [[A.w, 0], [A.w, A.h], [ue, A.h], [ue, A.cy + hb]];            // the back of the barrel is cut round (a half ellipse behind the trunnion), not with a straight edge
    for (let k = 0; k <= 12; k++) { const a = Math.PI / 2 - Math.PI * k / 12; poly.push([ue - dp * Math.cos(a), A.cy + hb * Math.sin(a)]); }
    poly.push([ue, 0]);
    const q0 = q(poly[0][0], poly[0][1]); g.moveTo(q0[0], q0[1]); for (let k = 1; k < poly.length; k++) { const qq = q(poly[k][0], poly[k][1]); g.lineTo(qq[0], qq[1]); } g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
function gSprite(dr, key, x, y, dx, dy, mirror, s, tf, alpha, tint) {
  const g = dr.getRendererObject && dr.getRendererObject(), t = PARTS.dead ? null : canTex(key), A = CANNON_ART[key];
  if (!texReady(g, t)) return false;
  const m = mirror ? -1 : 1, el = Math.hypot(A.mx - A.px, A.my - A.py), ex = m * (A.mx - A.px) / el, ey = (A.my - A.py) / el;
  const th = Math.atan2(dy, dx) - Math.atan2(ey, ex), c = Math.cos(th), sn = Math.sin(th);
  const ix = m * c, iy = m * sn, jx = -sn, jy = c;                 // where the picture's right and down go
  const P0 = tf ? tf(x, y) : [x, y], Pi = tf ? tf(x + ix * s, y + iy * s) : [x + ix * s, y + iy * s], Pj = tf ? tf(x + jx * s, y + jy * s) : [x + jx * s, y + jy * s];
  const ax = Pi[0] - P0[0], ay = Pi[1] - P0[1], bx = Pj[0] - P0[0], by = Pj[1] - P0[1];
  const tx = P0[0] - ax * A.px - bx * A.py, ty = P0[1] - ay * A.px - by * A.py, q = (u, v) => [tx + ax * u + bx * v, ty + ay * u + by * v];
  const col = tint ? (Math.round(tint[0]) << 16) | (Math.round(tint[1]) << 8) | Math.round(tint[2]) : 0xffffff;
  try {
    g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: new PIXI.Matrix(ax, ay, bx, by, tx, ty) });
    const c0 = q(0, 0), c1 = q(A.w, 0), c2 = q(A.w, A.h), c3 = q(0, A.h);
    g.moveTo(c0[0], c0[1]); g.lineTo(c1[0], c1[1]); g.lineTo(c2[0], c2[1]); g.lineTo(c3[0], c3[1]); g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
// a rope drawn with the rope picture: from (x1,y1) to (x2,y2) (screen/world points, or ship-local with tf), th thick, tint = [r,g,b] multiplier, ph = texture phase 0..1. Returns false if it could not.
function gRope(dr, x1, y1, x2, y2, th, tint, alpha, tf, ph) {
  const g = dr.getRendererObject && dr.getRendererObject(), t = ropeTex();
  if (!texReady(g, t)) return false;
  if (tf) { const a = tf(x1, y1), b = tf(x2, y2), o = tf(0, 0), u = tf(1, 0); th *= Math.hypot(u[0] - o[0], u[1] - o[1]); x1 = a[0]; y1 = a[1]; x2 = b[0]; y2 = b[1]; }
  const dx = x2 - x1, dy = y2 - y1, l = Math.hypot(dx, dy); if (l < 0.01) return true;
  const ux = dx / l, uy = dy / l, nx = -uy, ny = ux, sc = th / ROPE_TEX.h, off = (ph || 0) * ROPE_TEX.w * sc;
  const c = tint || [255, 255, 255], col = (Math.round(clamp(c[0], 0, 255)) << 16) | (Math.round(clamp(c[1], 0, 255)) << 8) | Math.round(clamp(c[2], 0, 255));
  try {
    g.beginTextureFill({ texture: t, color: col, alpha: alpha / 255, matrix: new PIXI.Matrix(ux * sc, uy * sc, nx * sc, ny * sc, x1 - nx * th / 2 - ux * off, y1 - ny * th / 2 - uy * off) });
    g.moveTo(x1 + nx * th / 2, y1 + ny * th / 2); g.lineTo(x2 + nx * th / 2, y2 + ny * th / 2); g.lineTo(x2 - nx * th / 2, y2 - ny * th / 2); g.lineTo(x1 - nx * th / 2, y1 - ny * th / 2);
    g.closePath(); g.endFill();
  } catch (e) { PARTS.dead = true; return false; }
  return true;
}
// windows (sterncastle / gallery): 12 pictures from the window sheet. w.s = which one, w.fl = mirrored. tf maps ship-local -> screen/world.
const isArchWin = (s) => s >= 0 && s % 4 === 1;
function windowPoly(w, grow) {
  const hw = w.w / 2 + grow, hh = w.h / 2 + grow, x = w.x, y = w.y, P = [];
  if (isArchWin(w.s | 0)) { P.push([x - hw, y + hh], [x + hw, y + hh]); const sy = y - hh + hw; for (let i = 0; i <= 10; i++) { const a = (i / 10) * Math.PI; P.push([x + Math.cos(a) * hw, sy - Math.sin(a) * hw]); } return P; }
  return [[x - hw, y - hh], [x + hw, y - hh], [x + hw, y + hh], [x - hw, y + hh]];
}
function drawWindows(dr, wins, tf, z, alpha, alive) {
  const a = alpha === undefined ? 255 : alpha, g = dr.getRendererObject && dr.getRendererObject(), T = tf || ((x, y) => [x, y]);
  (wins || []).forEach((w, i) => {
    if (alive && !alive(w, i)) return;
    const tex = winTex(w.s), sp = winSpec(w.s);
    if (texReady(g, tex)) {
      const ox = w.fl ? w.x + w.w / 2 : w.x - w.w / 2, ex = (w.fl ? -1 : 1) * w.w / sp.w, oy = w.y - w.h / 2, ey = w.h / sp.h;
      const o = T(ox, oy), eu = T(ox + ex, oy), ev = T(ox, oy + ey), q = windowPoly({ x: w.x, y: w.y, w: w.w, h: w.h, s: -1 }, 0).map((p) => T(p[0], p[1]));
      try {
        g.beginTextureFill({ texture: tex, color: 0xffffff, alpha: a / 255, matrix: new PIXI.Matrix(eu[0] - o[0], eu[1] - o[1], ev[0] - o[0], ev[1] - o[1], o[0], o[1]) });
        g.moveTo(q[0][0], q[0][1]); for (let k = 1; k < q.length; k++) g.lineTo(q[k][0], q[k][1]); g.closePath(); g.endFill();
        return;
      } catch (e) { PARTS.dead = true; }
    }
    // flat fallback: frame, glass, warm light, bars
    gPoly(dr, windowPoly(w, 1.8), "58;38;22", a, tf);
    gPoly(dr, windowPoly(w, 0), "38;56;84", a, tf);
    gPoly(dr, windowPoly({ x: w.x, y: w.y + w.h * 0.18, w: w.w * 0.9, h: w.h * 0.6, s: 0 }, 0), "236;196;104", Math.round(a * 0.42), tf);
    const L = (x1, y1, x2, y2, th) => gLine(dr, x1, y1, x2, y2, th * (z || 1), "58;38;22", a, tf);
    L(w.x, w.y - w.h / 2, w.x, w.y + w.h / 2, 1.3); L(w.x - w.w / 2, w.y + w.h * 0.05, w.x + w.w / 2, w.y + w.h * 0.05, 1.3);
  });
}
// paint blocks: decoration only. layer 0 = behind the hull, 1 = in front. toW maps design points to the screen/world (battle), tf is the dock transform
function drawPaint(dr, list, layer, alpha, tf, m, toW, alive) {
  for (const p of list || []) {
    if ((p.z === 0 ? 0 : 1) !== layer || (alive && !alive(p))) continue;
    const P = toW ? p.pts.map((q) => toW(q[0], q[1])) : p.pts;
    gBlock(dr, P, p.mat || "oak", 1, tf, alpha, { tex: p.tex === undefined ? -1 : p.tex, tint: p.tint, m, inner: p.inner, fresh: p.fresh });
  }
}
// balustrades: rails = railsBuild() output. tf maps design points to the screen/world, z = line-width scale (zoom), alive(p) tells if a pillar still stands
function drawRails(dr, rails, tf, z, a, alive) {
  z = z || 1;
  const T = (x, y) => (tf ? tf(x, y) : [x, y]);
  for (const r of rails || []) {
    const base = hexRgb(r.col), col = base.join(";"), dk = rgb(base, 0.5), lt = rgb(base, 1.2);
    const ps = r.pillars.filter((p) => !alive || alive(p));
    for (let i = 0; i + 1 < ps.length; i++) {
      const p = ps[i], q = ps[i + 1]; if (q.j !== p.j + 1) continue;
      for (const [off, th] of [[r.h - 1.2, 2.4], [3.5, 1.8]]) {
        const u = T(p.x, p.y - off), v = T(q.x, q.y - off);
        gLine(dr, u[0], u[1], v[0], v[1], (th + 1.2) * z, dk, a, null); gLine(dr, u[0], u[1], v[0], v[1], th * z, col, a, null);
      }
    }
    for (const p of ps) {
      if (p.link) for (const [off, th] of [[p.link.h - 1.2, 2.4], [3.5, 1.8]]) {       // the tall post is tied into the higher balustrade
        const u = T(p.x, p.link.y - off), v = T(p.link.x, p.link.y - off);
        gLine(dr, u[0], u[1], v[0], v[1], (th + 1.2) * z, dk, a, null); gLine(dr, u[0], u[1], v[0], v[1], th * z, col, a, null);
      }
      if (p.end) {                               // end post: a stem and a finial (an SVG polygon, swappable later)
        const top = p.y - p.h + 6.2;
        gPoly(dr, [[p.x - 3.9, p.y], [p.x - 3.9, top], [p.x + 3.9, top], [p.x + 3.9, p.y]], dk, a, tf);
        gPoly(dr, [[p.x - 3, p.y - 0.8], [p.x - 3, top], [p.x + 3, top], [p.x + 3, p.y - 0.8]], col, a, tf);
        gPoly(dr, [[p.x - 3.4, p.y], [p.x - 3.4, p.y - 3.2], [p.x + 3.4, p.y - 3.2], [p.x + 3.4, p.y]], lt, a, tf);
        gPoly(dr, POST_FINIAL_SVG.map((q) => [p.x + q[0] * 1.2, top + q[1] * 1.2]), dk, a, tf);
        gPoly(dr, POST_FINIAL_SVG.map((q) => [p.x + q[0], top + q[1]]), lt, a, tf);
      } else {
        gPoly(dr, BALUSTER_SVG.map((q) => [p.x + q[0] * 5.6, p.y + q[1] * (p.h + 1.2)]), dk, a, tf);
        gPoly(dr, BALUSTER_SVG.map((q) => [p.x + q[0] * 4.4, p.y + q[1] * p.h]), col, a, tf);
      }
    }
  }
}
// a whole ship in the world
function drawBody(dr, b, alpha) {
  const a = alpha === undefined ? 255 : alpha;
  const tmx = texMatrix((x, y) => worldOf(b, x, y));
  const paintAlive = (p) => !p.host || p.host.alive;
  if (b.paint && b.paint.length) drawPaint(dr, b.paint, 0, a, null, tmx, (x, y) => worldOf(b, x, y), paintAlive);
  if (b.voids && b.voids.length) drawInnards(dr, b, (x, y) => worldOf(b, x, y), a);
  for (const bl of b.blocks) if (bl.alive) {
    if (bl.pic && gSprite(dr, bl.pic.key, bl.pic.x, bl.pic.y, bl.pic.dx, bl.pic.dy, false, bl.pic.s, (x, y) => worldOf(b, x, y), a, null)) continue;          // wreckage with a picture (crosstrees, crow's nest)
    gBlock(dr, worldPts(b, bl), bl.mat, bl.hp / bl.maxHp, null, a, { tex: blockTex(bl), cl: bl.cl, tint: bl.tint, m: tmx, inner: bl.inner, fresh: bl.fresh });
  }
  const c = Math.cos(b.ang), s = Math.sin(b.ang), tfm = (x, y) => worldOf(b, x, y);
  if (b.bands && b.bands.length) drawBands(dr, b.blocks, b.bands, tfm, 1, a, tmx, b.bpCache || (b.bpCache = {}));
  if (b.paint && b.paint.length) drawPaint(dr, b.paint, 1, a, null, tmx, tfm, paintAlive);
  if (b.rails && b.rails.length) drawRails(dr, b.rails, tfm, 1, a, (p) => !p.host || p.host.alive);
  if (b.windows && b.windows.length) drawWindows(dr, b.windows, tfm, 1, a, (w) => !w.host || w.host.alive);
  for (const k of b.masts) if (k.alive) drawMast(dr, k, b.facing, tfm, S.t, S.wind, !!S.furled && b.player, k.tear, k.holes);
  for (const r of b.ropes || []) {
    if (!r.alive) continue;
    if ((r.ea && !r.ea.h && !b.masts[r.ea.mi].alive) || (r.eb && !r.eb.h && !b.masts[r.eb.mi].alive)) continue;
    const e = ropeLocalPts(b, r), p = tfm(e[0][0], e[0][1]), q = tfm(e[1][0], e[1][1]);
    if (!inView(Math.min(p[0], q[0]) - 20, Math.min(p[1], q[1]) - 20, Math.max(p[0], q[0]) + 20, Math.max(p[1], q[1]) + 20)) continue;          // off the screen
    if (r.t === "rat") { drawLadder(dr, p, q, r.w || 12, a, 1); continue; }          // a ratline ladder: side lines with rungs
    const g = ropeGauge(b, r), f = clamp((r.T || 0) / (ROPE_T * g * g), 0, 1);   // goes red as it nears breaking
    const sh = r.t === "shroud", tar = sh ? 0.72 : 1;                  // a shroud is tarred: darker and a little thicker
    if (!gRope(dr, p[0], p[1], q[0], q[1], (2.0 + 0.8 * g) * (sh ? 1.2 : 1), [255 * tar, Math.round((255 - 150 * f) * tar), Math.round((255 - 170 * f) * tar)], a, null, ((b.ropes.indexOf(r) * 0.37) % 1)))
      gLine(dr, p[0], p[1], q[0], q[1], (1.2 + 0.5 * g) * (sh ? 1.2 : 1), Math.round((168 + 80 * f) * tar) + ";" + Math.round((140 - 90 * f) * tar) + ";" + Math.round((96 - 56 * f) * tar), a, null);
  }
  const sideG = [];
  for (const cn of b.cannons) {
    if (!cn.alive) continue;
    const base = worldOf(b, cn.mx, cn.my); if (!inView(base[0] - 260, base[1] - 260, base[0] + 260, base[1] + 260)) continue;          // off the screen
    const bnd = cn.band !== undefined && b.bands[cn.band] ? { t: bandTAt(b.bands[cn.band], cn.mx), col: BAND_COLS[b.bands[cn.band].c].col } : null;
    if (bnd) { sideG.push([cn, base, bnd]); gCannon(dr, base[0], base[1], cn.aim, cn.type, b.team, null, 1, s, -c, Object.assign({ pass: 1 }, bnd)); continue; }
    gCannon(dr, base[0], base[1], cn.aim, cn.type, b.team, null, 1, s, -c, null);   // local "up" (0,-1) rotated by the ship's angle
  }
  for (const [cn, base, bnd] of sideG) gCannon(dr, base[0], base[1], cn.aim, cn.type, b.team, null, 1, s, -c, Object.assign({ pass: 2 }, bnd));          // the barrels over every port frame
}

function drawSplinters(dr) {
  for (const q of S.spl || []) {
    if (q.delay > 0) continue;
    const c = Math.cos(q.rot), s = Math.sin(q.rot), al = Math.round(255 * clamp(1 - q.t / q.life + 0.2, 0, 1));
    if (q.poly) {
      const P = q.poly.map((p) => [q.x + p[0] * c - p[1] * s, q.y + p[0] * s + p[1] * c]);
      gPoly(dr, P, q.col, al, null);
      for (let i = 0; i < P.length; i++) { const r = P[(i + 1) % P.length]; gLine(dr, P[i][0], P[i][1], r[0], r[1], 1, q.edge, al, null); }
      continue;
    }
    const hw = q.sz / 2, hl = q.len / 2;
    gPoly(dr, [[q.x - c * hl - s * hw, q.y - s * hl + c * hw], [q.x + c * hl - s * hw * 0.3, q.y + s * hl + c * hw * 0.3], [q.x + c * hl + s * hw * 0.3, q.y + s * hl - c * hw * 0.3], [q.x - c * hl + s * hw, q.y - s * hl - c * hw]], q.col, al, null);
  }
}
