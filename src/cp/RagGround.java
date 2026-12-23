package cp;

import java.util.*;

/** What a ragdoll meets on a ship, in the ship's coordinates: the decks (a floor holds only from above), the hull planking (solid), the bulkheads, and the sea. */
final class RagGround implements RagTerrain {
  final Squad sq; final ArrayList<Body.Blk> cand = new ArrayList<>(); final ArrayList<double[]> walls = new ArrayList<>(), wnear = new ArrayList<>(); final ArrayList<Squad.Seg> snear = new ArrayList<>(); int wallN = -1; Design wd;
  RagGround(Squad sq) { this.sq = sq; }
  static final double SINK = 5;      // how far into planking a limb may go before it is pushed back (the decks stand a little inside the planks)

  /** gathers what is near this body (call before stepping it) */
  public void prep(Ragdoll rd) {
    double x0 = 1e18, x1 = -1e18, y0 = 1e18, y1 = -1e18; for (int i = 0; i < rd.x.length; i++) { x0 = Math.min(x0, rd.x[i]); x1 = Math.max(x1, rd.x[i]); y0 = Math.min(y0, rd.y[i]); y1 = Math.max(y1, rd.y[i]); }
    x0 -= 70; x1 += 70; y0 -= 70; y1 += 70; cand.clear(); Body b = sq.body;
    for (Body.Blk bl : b.blocks) { if (!bl.alive) continue; double[] c = bl.bound(); if (c[0] + c[2] < x0 || c[0] - c[2] > x1 || c[1] + c[2] < y0 || c[1] - c[2] > y1) continue; cand.add(bl); }
    snear.clear(); for (Squad.Seg g : sq.segs()) if (g.x1 >= x0 && g.x0 <= x1 && Math.max(g.y0, g.y1) >= y0 && Math.min(g.y0, g.y1) <= y1) snear.add(g);
    Design d = b.idz; if (d != null && (d != wd || d.walls.size() != wallN)) { wd = d; wallN = d.walls.size(); walls.clear();
      for (Design.Wall W : d.walls) for (double[] s : W.solid()) walls.add(new double[] { W.a[0] + (W.b[0] - W.a[0]) * s[0], W.a[1] + (W.b[1] - W.a[1]) * s[0], W.a[0] + (W.b[0] - W.a[0]) * s[1], W.a[1] + (W.b[1] - W.a[1]) * s[1], W.t / 2 }); }
    wnear.clear(); for (double[] w : walls) if (Math.max(w[0], w[2]) + w[4] >= x0 && Math.min(w[0], w[2]) - w[4] <= x1 && Math.max(w[1], w[3]) + w[4] >= y0 && Math.min(w[1], w[3]) - w[4] <= y1) wnear.add(w);
  }
  public double level(double x) { Body b = sq.body; double[] w = b.worldOf(x, 0); return (Data.SEA - w[1]) / Math.max(0.3, Math.cos(b.ang)); }
  public double depth(double x, double y) {
    double d = y - level(x); if (d <= 0) return d; Design dz = sq.body.idz; if (dz != null) { double[] col = Interior.hullColumn(dz, x); if (col != null && y > col[0] && y < col[1] + 1) return -1; }      // inside the hull the sea is not there
    return d;
  }

  public double[] push(double x, double y, double px, double py, double r) {
    double[] best = null; double bm = 0;
    for (Squad.Seg g : snear) {
      if (x < g.x0 - 2 || x > g.x1 + 2) continue; double sy = g.yAt(Math.max(g.x0, Math.min(g.x1, x)));
      if (y + r > sy && py + r <= sy + 7) { double sl = g.x1 == g.x0 ? 0 : (g.y1 - g.y0) / (g.x1 - g.x0), l = Math.hypot(1, sl), nx = sl / l, ny = -1 / l, d = (y + r - sy) / l; double[] q = { nx * d, ny * d, nx, ny }; double m = d; if (m > bm) { bm = m; best = q; } }
    }
    for (double[] w : wnear) {
      double ax = w[0], ay = w[1], bx = w[2], by = w[3], ex = bx - ax, ey = by - ay, l2 = ex * ex + ey * ey; if (l2 < 1e-9) continue; double t = Math.max(0, Math.min(1, ((x - ax) * ex + (y - ay) * ey) / l2)), cx = ax + ex * t, cy = ay + ey * t, dx = x - cx, dy = y - cy, d = Math.hypot(dx, dy), m = w[4] + r;
      if (d >= m) continue; double nx, ny; if (d < 1e-6) { double l = Math.sqrt(l2); nx = -ey / l; ny = ex / l; d = 0; } else { nx = dx / d; ny = dy / d; }
      double pen = m - d; if (pen > bm) { bm = pen; best = new double[] { nx * pen, ny * pen, nx, ny }; }
    }
    for (Body.Blk bl : cand) {
      double[][] P = bl.pts; int n = P.length; double dm = 1e18; int k = -1;
      for (int i = 0; i < n; i++) { double[] a = P[i], b = P[(i + 1) % n]; double ex = b[0] - a[0], ey = b[1] - a[1], l = Math.hypot(ex, ey); if (l == 0) continue; double s = (ex * (y - a[1]) - ey * (x - a[0])) / l; if (s < dm) { dm = s; k = i; } }
      if (k < 0 || dm + r <= SINK) continue;       // dm > 0 inside; with the radius, anything within r of the edge also counts
      if (dm < -r) continue;
      double[] a = P[k], b = P[(k + 1) % n]; double ex = b[0] - a[0], ey = b[1] - a[1], l = Math.hypot(ex, ey), nx = ey / l, ny = -ex / l, pen = dm + r - SINK;
      if (pen > bm) { bm = pen; best = new double[] { nx * pen, ny * pen, nx, ny }; }
    }
    return best;
  }
}
