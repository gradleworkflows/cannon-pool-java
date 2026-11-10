const load = require('./refjs.js');
const L = load(['polyArea', 'polyCentroid', 'polyInertiaO', 'isConvex', 'foldProblem', 'convexHull', 'convexParts', 'pointInPoly', 'pointInPolyAny', 'vSpan', 'satGap', 'circlePoly', 'normalizePoly']);
const d = JSON.parse(require('fs').readFileSync('/home/claude/cannon_pool/tools/test_fortress2.json', 'utf8'));
const ship = d.ships ? d.ships[0].design : d;
const polys = ship.blocks.map((b) => b.pts).concat(ship.paint.slice(0, 20).map((b) => b.pts));
// plus awkward shapes: an L, a comb, a bow-tie (twisted), a clockwise square, a thin sliver
polys.push([[0, 0], [100, 0], [100, 40], [40, 40], [40, 100], [0, 100]]);
polys.push([[0, 0], [90, 0], [90, 60], [70, 60], [70, 20], [50, 20], [50, 60], [30, 60], [30, 20], [20, 20], [20, 60], [0, 60]]);
polys.push([[0, 0], [10, 10], [10, 0], [0, 10]]);
polys.push([[0, 0], [0, 50], [50, 50], [50, 0]]);
polys.push([[0, 0], [200, 1], [0, 2]]);
const out = { polys, rows: [] };
const num = (v) => (Number.isNaN(v) ? 'NaN' : v === Infinity ? 'Inf' : v === -Infinity ? '-Inf' : v);
polys.forEach((p, i) => {
  const r = { area: L.polyArea(p), cen: L.polyCentroid(p), inertia: L.polyInertiaO(p), convex: L.isConvex(p), fold: L.foldProblem(p), hull: L.convexHull(p) };
  const parts = L.convexParts(p); r.parts = parts.map((q) => ({ pts: q.pts, inner: q.inner }));
  const xs = p.map((q) => q[0]), x0 = Math.min(...xs), x1 = Math.max(...xs);
  r.span = [0.1, 0.37, 0.5, 0.9].map((f) => L.vSpan(p, x0 + (x1 - x0) * f));
  const ys = p.map((q) => q[1]), y0 = Math.min(...ys), y1 = Math.max(...ys);
  r.inside = [[0.3, 0.3], [0.5, 0.5], [0.9, 0.2], [1.2, 0.5]].map(([a, b]) => [L.pointInPolyAny(p, x0 + (x1 - x0) * a, y0 + (y1 - y0) * b), L.pointInPoly(L.normalizePoly(p), x0 + (x1 - x0) * a, y0 + (y1 - y0) * b, 2)]);
  r.circle = [[0.5, 0.5, 10], [1.1, 0.5, 30], [0.5, -0.1, 8], [2, 2, 5]].map(([a, b, rr]) => L.circlePoly(x0 + (x1 - x0) * a, y0 + (y1 - y0) * b, rr, L.normalizePoly(p)));
  r.sat = polys.slice(0, 8).map((q) => L.satGap(L.convexHull(p), L.convexHull(q)));
  out.rows.push(r);
});
require('fs').writeFileSync('/home/claude/jv/test/ref_geo.json', JSON.stringify(out, (k, v) => (typeof v === 'number' && !isFinite(v) ? num(v) : v)));
console.log('polys', polys.length);
