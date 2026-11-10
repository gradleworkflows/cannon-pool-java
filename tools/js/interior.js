// ================= INTERIOR: decks and beams inside the hull, and how a gun's weight and recoil spread through them =================
// design.decks = [{ x0, x1, y, t, w, full, pts?, tp? }]   floors (y = top surface of the flat deck, t = thickness in px, w = material index of STRUCT_MATS; full = it always spans the hull, like a side band)
//   pts = [[x, dy]...] curve points that bend the centre line up / down, tp = [[x, dt]...] thickness points: exactly like the bands of the normal editor (real decks are curved: the camber, the sheer)
// design.beams = [{ a:[x,y], b:[x,y], t, w }]   posts and braces, placed like ropes (at most two lie on top of each other)
// A gun stands on a deck (band guns need a deck or beams right under them; deck guns stand on the weather deck = the top of the hull).
// What they can carry is not a formula: struct.js solves the real forces through the decks, beams and hull.
const MAX_DECKS = 16, MAX_BEAMS = 100, DECK_T0 = 8, BEAM_T0 = 10, INT_TMIN = 3, INT_TMAX = 24;
const gunWeight = (t) => t.mass * 1000;
const gunRecoil = (t) => 30 * (t.rec || 1) * t.cal * t.cal * (t.emin >= 50 ? 1.5 : 1);        // a mortar fires down into its deck: worse
const gunLoad = (t) => gunWeight(t) + gunRecoil(t);                                           // weight + one shot's recoil
const DECK_REACH = 30;                                                                      // a band gun's deck lies at most this far under its base

const intHard = (w) => structOf(w).h;
const intLoadMul = (w) => { const f = structOf(w).fx; return (f.load || 1) * (f.recoil || 1); };
const beamLen = (b) => Math.hypot(b.b[0] - b.a[0], b.b[1] - b.a[1]);
const beamTop = (b) => (b.a[1] <= b.b[1] ? b.a : b.b), beamBot = (b) => (b.a[1] <= b.b[1] ? b.b : b.a);

function hullColumn(d, x) {               // [top, bottom] of the hull at x
  let top = 1e9, bot = -1e9;
  for (const bl of d.blocks) { const sp = vSpan(bl.pts, x); if (sp) { top = Math.min(top, sp[0]); bot = Math.max(bot, sp[1]); } }
  return bot > top ? [top, bot] : null;
}
function hullWoodAt(d, x, y) {            // the block that holds the point (or the nearest hull block)
  let best = null, bd = 1e9;
  for (const bl of d.blocks) {
    if (pointInPolyAny(bl.pts, x, y)) return bl;
    let dd = 1e9; for (let i = 0; i < bl.pts.length; i++) dd = Math.min(dd, distSeg(x, y, bl.pts[i], bl.pts[(i + 1) % bl.pts.length]).d);
    if (dd < bd) { bd = dd; best = bl; }
  }
  return best;
}
function hullHard(d, x, y) {
  const bl = hullWoodAt(d, x, y); if (!bl) return 1;
  const m = matOf(bl); return m.timber ? m.timber.h : ({ cork: 0.35, oak: 1, iron: 4, ballast: 1.2 }[bl.mat] || 1);
}
const hullLoadMul = (d, x, y) => { const bl = hullWoodAt(d, x, y), f = bl ? woodFx(bl) : NO_FX; return (f.load || 1) * (f.recoil || 1); };
function nearHull(d, x, y, r) { for (const bl of d.blocks) if (ptNearPoly(bl.pts, x, y, r)) return true; return false; }
function hullCapAt(d, x, y) {             // what the hull's own wood carries under a gun standing at (x, y)
  const col = hullColumn(d, x); if (!col) return 0;
  const depth = Math.max(6, col[1] - y);
  return 120 * Math.pow(hullHard(d, x, y), 0.8) * Math.pow(clamp(depth / 55, 0.25, 3), 1.1) * Math.pow(hullThick(d), 0.8) * hullLoadMul(d, x, y);
}
function floorCap(d, x) {                 // the bottom of the ship spreads a post's load over the keel and planking
  const col = hullColumn(d, x); if (!col) return 0;
  return 110 * Math.pow(hullHard(d, x, col[1] - 6), 0.8) * Math.pow(hullThick(d), 0.8) * Math.pow(clamp((col[1] - col[0]) / 55, 0.6, 3), 0.5) * hullLoadMul(d, x, col[1] - 6);
}
const deckAt = (D, x) => x >= D.x0 - 2 && x <= D.x1 + 2;
const dkC = (D, x) => D.y + D.t / 2 + (D.pts && D.pts.length ? splineAt(D.pts, x) : 0);                    // height of the deck's centre line at x
const dkT = (D, x) => Math.max(2, D.t + (D.tp && D.tp.length ? splineAt(D.tp, x) : 0));                     // its thickness at x
const dkTop = (D, x) => dkC(D, x) - dkT(D, x) / 2;
const dkShaped = (D) => !!((D.pts && D.pts.length) || (D.tp && D.tp.length));
function dkStrip(D, x0, x1, step) {                                                                         // the deck as a polygon (top edge forward, bottom edge back)
  const xs = []; const n = Math.max(1, Math.ceil((x1 - x0) / (step || 6))); for (let i = 0; i <= n; i++) xs.push(x0 + (x1 - x0) * i / n);
  return xs.map((x) => [x, dkTop(D, x)]).concat(xs.slice().reverse().map((x) => [x, dkTop(D, x) + dkT(D, x)]));
}

function nearOutline(d, x, y, r) { for (const bl of d.blocks) for (let i = 0; i < bl.pts.length; i++) if (distSeg(x, y, bl.pts[i], bl.pts[(i + 1) % bl.pts.length]).d <= r) return true; return false; }

// the deck a band gun stands on: the nearest one just under its base
function gunDeck(d, m) {
  let best = -1, bd = 1e9;
  (d.decks || []).forEach((D, i) => { if (!deckAt(D, m.x)) return; const dy = dkTop(D, m.x) - m.y; if (dy < -4 || dy > DECK_REACH) return; if (Math.abs(dy) < bd) { bd = Math.abs(dy); best = i; } });
  return best;
}
// ---- weight and price of the interior
const deckArea = (D) => { let a = 0; const n = Math.max(1, Math.ceil((D.x1 - D.x0) / 8)); for (let i = 0; i < n; i++) a += dkT(D, D.x0 + (i + 0.5) * (D.x1 - D.x0) / n) * (D.x1 - D.x0) / n; return Math.max(0, a); }, beamArea = (B) => beamLen(B) * B.t;
function interiorStats(d) {
  let mass = 0, cost = 0;
  for (const D of d.decks || []) { const m = structOf(D.w); mass += deckArea(D) * A2M * m.dens; cost += deckArea(D) / 1000 * m.cost * 8; }
  for (const B of d.beams || []) { const m = structOf(B.w); mass += beamArea(B) * A2M * m.dens; cost += beamArea(B) / 1000 * m.cost * 8; }
  return { mass, cost };
}

// ---- validity
function interiorOk(d) {
  if (d.decks === undefined && d.beams === undefined) return true;
  if (!Array.isArray(d.decks || []) || !Array.isArray(d.beams || []) || (d.decks || []).length > MAX_DECKS || (d.beams || []).length > MAX_BEAMS) return false;
  const num = (v) => typeof v === "number" && isFinite(v) && Math.abs(v) < 5000;
  for (const D of d.decks || []) if (!D || !num(D.x0) || !num(D.x1) || !num(D.y) || !(D.x1 > D.x0) || !(D.t >= INT_TMIN && D.t <= INT_TMAX) || !structOf(D.w) || !Number.isInteger(D.w) || !dkOk(D.pts) || !dkOk(D.tp)) return false;
  for (const B of d.beams || []) if (!B || !Array.isArray(B.a) || !Array.isArray(B.b) || !num(B.a[0]) || !num(B.a[1]) || !num(B.b[0]) || !num(B.b[1]) || !(B.t >= INT_TMIN && B.t <= INT_TMAX) || !Number.isInteger(B.w) || !structOf(B.w) || beamLen(B) < 6) return false;
  return true;
}
const dkOk = (a) => a === undefined || (Array.isArray(a) && a.length <= 40 && a.every((q) => Array.isArray(q) && q.length === 2 && Number.isFinite(q[0]) && Number.isFinite(q[1]) && Math.abs(q[1]) < 400));
function syncDecks(d) {                   // a deck that spans the hull follows the hull: its ends are the hull's walls at the height of its (curved) centre line
  for (const D of d.decks || []) if (D.full) {
    let a = D.x0, b = D.x1, ok = false;
    for (let k = 0; k < 4; k++) { const sl = hullSpanAtY(d, dkC(D, a)), sr = hullSpanAtY(d, dkC(D, b)); if (!sl || !sr) break; ok = true; a = sl[0] + 1; b = sr[1] - 1; }
    if (ok && b - a > 10) { D.x0 = Math.round(a); D.x1 = Math.round(b); }
  }
  return d;
}
function deckInside(d, D, tol) {          // the whole deck lies in the hull (it may touch the outline)
  for (let x = D.x0; x <= D.x1 + 0.01; x += 8) if (!d.blocks.some((bl) => ptNearPoly(bl.pts, Math.min(x, D.x1), dkC(D, Math.min(x, D.x1)), tol === undefined ? 3 : tol))) return false;
  return true;
}
function beamInside(d, B) { return nearHull(d, B.a[0], B.a[1], 5) && nearHull(d, B.b[0], B.b[1], 5) && nearHull(d, (B.a[0] + B.b[0]) / 2, (B.a[1] + B.b[1]) / 2, 5); }
function beamOverlap(list, B, skip) {     // how many beams already lie on top of B (side by side, same direction): two may, a third may not
  const lb = beamLen(B) || 1, ux = (B.b[0] - B.a[0]) / lb, uy = (B.b[1] - B.a[1]) / lb; let n = 0;
  list.forEach((E, i) => {
    if (E === B || i === skip) return;
    const le = beamLen(E) || 1, ex = (E.b[0] - E.a[0]) / le, ey = (E.b[1] - E.a[1]) / le;
    if (Math.abs(ux * ey - uy * ex) > 0.14 || ux * ex + uy * ey === 0) return;
    const da = Math.abs((E.a[0] - B.a[0]) * uy - (E.a[1] - B.a[1]) * ux), db = Math.abs((E.b[0] - B.a[0]) * uy - (E.b[1] - B.a[1]) * ux);
    if (Math.max(da, db) > (B.t + E.t) / 2 * 0.9 + 2) return;
    const s0 = (E.a[0] - B.a[0]) * ux + (E.a[1] - B.a[1]) * uy, s1 = (E.b[0] - B.a[0]) * ux + (E.b[1] - B.a[1]) * uy, lo = Math.max(0, Math.min(s0, s1)), hi = Math.min(lb, Math.max(s0, s1));
    if (hi - lo > 0.4 * Math.min(lb, le)) n++;
  });
  return n;
}
function pruneInterior(d) {               // anything that is not inside the hull is dropped (it would hang in the air); a third beam on top of two others goes too
  syncDecks(d);
  if (d.decks) d.decks = d.decks.filter((D) => deckInside(d, D)).slice(0, MAX_DECKS);
  if (d.beams) { const keep = []; for (const B of d.beams) if (beamInside(d, B) && beamOverlap(keep, B) < 2 && keep.length < MAX_BEAMS) keep.push(B); d.beams = keep; }
  return d;
}
function mirrorInterior(m) {
  for (const D of m.decks || []) { const a = -D.x1, b = -D.x0; D.x0 = a; D.x1 = b; if (D.pts) D.pts = D.pts.map((q) => [-q[0], q[1]]).reverse(); if (D.tp) D.tp = D.tp.map((q) => [-q[0], q[1]]).reverse(); }
  for (const B of m.beams || []) { B.a[0] = -B.a[0]; B.b[0] = -B.b[0]; }
}

// ---- auto interior: decks under the band guns, then the cheapest posts and trusses that make every gun safe (the shipyard has a button for it; old ships and enemy ships get it)
const AUTO_TARGET = 0.72;
function intCopy(d) { return { blocks: d.blocks, mounts: d.mounts, bands: d.bands, thick: d.thick, decks: (d.decks || []).map((D) => JSON.parse(JSON.stringify(D))), beams: (d.beams || []).map((B) => ({ a: B.a.slice(), b: B.b.slice(), t: B.t, w: B.w })) }; }
function addFullDeck(d, y, t, w) {
  const ex = (d.decks || []).find((D) => Math.abs(D.y - y) < 6); if (ex) return ex;
  if ((d.decks || []).length >= MAX_DECKS || !hullSpanAtY(d, y + t / 2)) return null;
  const D = { x0: 0, x1: 10, y, t, w, full: true }; d.decks.push(D); syncDecks(d); return D;
}
function autoCandidates(d, mi, s) {
  const m = d.mounts[mi], x = Math.round(m.x), col = hullColumn(d, x), out = [];
  if (!col) return out;
  const tp = topAt(d, x), dk = s.deck >= 0 ? d.decks[s.deck] : null, top = dk ? dk.y + dk.t / 2 : (tp ? tp.y : m.y) + 4, bot = col[1] - 3, LO = TIMBER_OAK, LIVE = TIMBERS.findIndex((q) => q.name === "American Live Oak"), IRON = IRON_STRUCT.i;
  const beam = (x1, y1, x2, y2, t, w) => ({ a: [x1, y1], b: [x2, y2], t, w });
  const floorAt = (xx) => { const c = hullColumn(d, xx); return c ? c[1] - 3 : bot; };
  if (!dk && s.kind === "weather") { const ty = tp ? tp.y : m.y; out.push((e) => { addFullDeck(e, Math.round(ty + 14), 10, LO); }); }
  if (dk && dk.t < 16) out.push((e) => { const D = e.decks[s.deck]; D.t = Math.min(16, D.t + 4); syncDecks(e); });
  if (dk && dk.w === LO) out.push((e) => { e.decks[s.deck].w = LIVE; });
  if (bot - top < 16) return out;
  const sp = clamp((bot - top) * 0.55, 18, 46);
  for (const off of [0, 16, -16]) out.push((e) => e.beams.push(beam(x + off, top, x + off, floorAt(x + off), 10, LO)));                 // a post straight down to the keel
  out.push((e) => e.beams.push(beam(x, top, x, bot, 12, IRON)));
  out.push((e) => { e.beams.push(beam(x, top, x - sp, floorAt(x - sp), 10, LO)); e.beams.push(beam(x, top, x + sp, floorAt(x + sp), 10, LO)); });          // an A-frame: two diagonals meeting under the gun, spreading the load over two places on the keel
  out.push((e) => { e.beams.push(beam(x, top, x - sp, floorAt(x - sp), 12, IRON)); e.beams.push(beam(x, top, x + sp, floorAt(x + sp), 12, IRON)); });
  return out;
}
function intValid(e) { return pruneCount(e) && (e.beams || []).length <= MAX_BEAMS; }
function pruneCount(e) { const keep = []; for (const B of e.beams) { if (!beamInside(e, B) || beamOverlap(keep, B) >= 2) return false; keep.push(B); } return true; }
function autoInterior(d, keep) {
  if (!keep) { d.decks = []; d.beams = []; } else { d.decks = d.decks || []; d.beams = d.beams || []; }
  syncDecks(d);
  const ord = (d.mounts || []).map((_, i) => i).sort((a, b) => gunLoad(CANNONS[d.mounts[b].type]) - gunLoad(CANNONS[d.mounts[a].type]));
  for (const i of ord) {
    const m = d.mounts[i];
    if (m.band !== undefined && gunDeck(d, m) < 0) addFullDeck(d, Math.round(m.y + 12), DECK_T0, TIMBER_OAK);
    for (let it = 0; it < 8; it++) {
      const s = gunSupport(d, i); if (s.kind === "none" || s.ratio <= AUTO_TARGET) break;
      let best = null, bs = 0;
      for (const c of autoCandidates(d, i, s)) {
        const e = intCopy(d); c(e); if (!intValid(e)) continue;
        const gain = s.ratio - gunSupport(e, i).ratio; if (gain < 0.01) continue;
        const score = gain / (0.5 + Math.max(0, interiorStats(e).cost - interiorStats(d).cost));
        if (score > bs) { bs = score; best = e; }
      }
      if (!best) break;
      d.decks = best.decks; d.beams = best.beams;
    }
  }
  pruneInterior(d);
  return d;
}

function ensureInterior(d) {              // an old design gets an empty interior (nothing is built for you)
  if (d) { if (d.decks === undefined) d.decks = []; if (d.beams === undefined) d.beams = []; }
  return d;
}
