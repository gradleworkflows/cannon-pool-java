package cp;

import java.util.*;

/** Open stretches in the outer wall of a structure (castle parts): where the planking is left out so the inside shows (later: doors, a way for the crew in, a drop to the sea). */
public final class Openings {
  /** depth of the wall that is left out: the hull rim of the editor */
  public static final double WALL = 6;
  /** the strip of wall of block `P`'s edge `e` from t0 to t1, `depth` deep into the block (null when the edge does not exist) */
  public static double[][] strip(double[][] P, int e, double t0, double t1, double depth) {
    if (P == null || e < 0 || e >= P.length) return null; double[] p = P[e], q = P[(e + 1) % P.length]; double dx = q[0] - p[0], dy = q[1] - p[1], l = Math.hypot(dx, dy); if (l < 0.01) return null;
    double ar = 0; for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; ar += a[0] * b[1] - b[0] * a[1]; } double sg = ar > 0 ? 1 : -1;
    double nx = -dy / l * sg * depth, ny = dx / l * sg * depth;
    double[] a = { p[0] + dx * t0, p[1] + dy * t0 }, b = { p[0] + dx * t1, p[1] + dy * t1 };
    return new double[][] { a, b, { b[0] + nx, b[1] + ny }, { a[0] + nx, a[1] + ny } };
  }
  /** the border of the structure is erased where an opening is (true), or the planking is cut out as well (false) */
  public static final boolean ERASE_BORDER = true;
  /** every open stretch of the design as a segment {x0, y0, x1, y1} (any block, structure or hull; the neighbour that shares the line is opened too) */
  public static ArrayList<double[]> segs(java.util.List<Block> blocks) {
    ArrayList<double[]> r = new ArrayList<>(); if (!ERASE_BORDER) return r;
    for (Block bl : blocks) { if (bl.open == null) continue; double[][] P = bl.pts; for (double[] o : bl.open) { int e = (int) o[0]; if (e < 0 || e >= P.length) continue; double[] p = P[e], q = P[(e + 1) % P.length]; r.add(new double[] { p[0] + (q[0] - p[0]) * o[1], p[1] + (q[1] - p[1]) * o[1], p[0] + (q[0] - p[0]) * o[2], p[1] + (q[1] - p[1]) * o[2] }); } }
    return r;
  }
  /** the stretches where two different hull pieces touch along a shared line: the border between them is no outline either (the pieces keep their own material), so beds, walls and furniture may stand across the seam */
  public static ArrayList<double[]> seams(java.util.List<Block> blocks) {
    ArrayList<double[]> r = new ArrayList<>(); int n = blocks.size(); double[][] bb = new double[n][4];
    for (int i = 0; i < n; i++) { double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (double[] p : blocks.get(i).pts) { x0 = Math.min(x0, p[0]); y0 = Math.min(y0, p[1]); x1 = Math.max(x1, p[0]); y1 = Math.max(y1, p[1]); } bb[i] = new double[] { x0 - 1, y0 - 1, x1 + 1, y1 + 1 }; }
    for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
      if (bb[i][2] < bb[j][0] || bb[j][2] < bb[i][0] || bb[i][3] < bb[j][1] || bb[j][3] < bb[i][1]) continue;
      double[][] A = blocks.get(i).pts, B = blocks.get(j).pts;
      for (int e = 0; e < A.length; e++) { double[] p = A[e], q = A[(e + 1) % A.length]; double dx = q[0] - p[0], dy = q[1] - p[1], l2 = dx * dx + dy * dy; if (l2 < 1) continue; double l = Math.sqrt(l2);
        for (int f = 0; f < B.length; f++) { double[] u = B[f], v = B[(f + 1) % B.length];
          double du = Math.abs((u[0] - p[0]) * dy - (u[1] - p[1]) * dx) / l, dv = Math.abs((v[0] - p[0]) * dy - (v[1] - p[1]) * dx) / l; if (du > 0.6 || dv > 0.6) continue;
          double tu = ((u[0] - p[0]) * dx + (u[1] - p[1]) * dy) / l2, tv = ((v[0] - p[0]) * dx + (v[1] - p[1]) * dy) / l2, t0 = Math.max(0, Math.min(tu, tv)), t1 = Math.min(1, Math.max(tu, tv));
          if ((t1 - t0) * l > 1.5) r.add(new double[] { p[0] + dx * t0, p[1] + dy * t0, p[0] + dx * t1, p[1] + dy * t1 }); } }
    }
    return r;
  }
  static boolean onSeg(double x, double y, double[] s) { return onSeg(x, y, s[0], s[1], s[2], s[3]); }
  /** same result as Geo.distSeg(...)[0] < 0.6 (identical arithmetic), but without allocating, and a point that is clearly outside the segment's box is rejected before any maths (this runs thousands of times when a hull breaks) */
  static boolean onSeg(double x, double y, double ax, double ay, double bx, double by) {
    if (x < Math.min(ax, bx) - 0.7 || x > Math.max(ax, bx) + 0.7 || y < Math.min(ay, by) - 0.7 || y > Math.max(ay, by) + 0.7) return false;
    double ex = bx - ax, ey = by - ay, l2 = ex * ex + ey * ey; if (l2 == 0) l2 = 1;
    double t = Geo.clamp(((x - ax) * ex + (y - ay) * ey) / l2, 0, 1), qx = ax + ex * t, qy = ay + ey * t;
    return Jx.hypot(x - qx, y - qy) < 0.6;
  }
  /** the polygon of a block with an extra point wherever an opening starts or ends on one of its edges */
  public static double[][] split(Block bl, ArrayList<double[]> segs) {
    if (segs == null || segs.isEmpty()) return bl.pts;
    double[][] P = bl.pts; ArrayList<double[]> out = new ArrayList<>(); boolean any = false;
    for (int i = 0; i < P.length; i++) {
      out.add(P[i]); double[] p = P[i], q = P[(i + 1) % P.length]; double dx = q[0] - p[0], dy = q[1] - p[1], l2 = dx * dx + dy * dy; if (l2 < 1e-9) continue; ArrayList<Double> ts = new ArrayList<>();
      for (double[] s : segs) for (int k = 0; k < 2; k++) { double x = s[2 * k], y = s[2 * k + 1]; if (!onSeg(x, y, p[0], p[1], q[0], q[1])) continue; double t = ((x - p[0]) * dx + (y - p[1]) * dy) / l2; if (t > 0.002 && t < 0.998) ts.add(t); }
      Collections.sort(ts); double last = -1; for (double t : ts) { if (t - last < 0.002) continue; last = t; out.add(new double[] { p[0] + dx * t, p[1] + dy * t }); any = true; }
    }
    return any ? out.toArray(new double[0][]) : P;
  }
  /** after the block was cut into convex parts (the cut itself is done on the plain polygon: collinear extra points confuse it): an extra point goes onto the part edges wherever an opening starts or ends,
   *  and the edges that lie on an opening are no outline any more (no border, no rim). Returns the parts to use. */
  public static java.util.List<Geo.Part> apply(java.util.List<Geo.Part> parts, ArrayList<double[]> segs) {
    if (segs == null || segs.isEmpty()) return parts; ArrayList<Geo.Part> res = new ArrayList<>();
    for (Geo.Part c : parts) {
      ArrayList<double[]> np = new ArrayList<>(); ArrayList<Boolean> ni = new ArrayList<>(); int n = c.pts.length;
      for (int i = 0; i < n; i++) {
        double[] p = c.pts[i], q = c.pts[(i + 1) % n]; boolean in = c.inner != null && i < c.inner.length && c.inner[i]; double dx = q[0] - p[0], dy = q[1] - p[1], l2 = dx * dx + dy * dy; ArrayList<Double> ts = new ArrayList<>();
        if (l2 > 1e-9 && !in) for (double[] s : segs) for (int k = 0; k < 2; k++) { double x = s[2 * k], y = s[2 * k + 1]; if (!onSeg(x, y, p[0], p[1], q[0], q[1])) continue; double t = ((x - p[0]) * dx + (y - p[1]) * dy) / l2; if (t > 0.002 && t < 0.998) ts.add(t); }
        Collections.sort(ts); ArrayList<double[]> chain = new ArrayList<>(); chain.add(p); double last = -1; for (double t : ts) { if (t - last < 0.002) continue; last = t; chain.add(new double[] { p[0] + dx * t, p[1] + dy * t }); } chain.add(q);
        for (int k = 0; k + 1 < chain.size(); k++) { double[] a = chain.get(k), b = chain.get(k + 1); boolean open = in; if (!open) for (double[] s : segs) if (onSeg(a[0], a[1], s) && onSeg(b[0], b[1], s) && onSeg((a[0] + b[0]) / 2, (a[1] + b[1]) / 2, s)) { open = true; break; } np.add(a); ni.add(open); }
      }
      boolean[] inn = new boolean[ni.size()]; for (int i = 0; i < inn.length; i++) inn[i] = ni.get(i); res.add(new Geo.Part(np.toArray(new double[0][]), inn));
    }
    return res;
  }
  /** cut the openings of the design out of a new body (before anything has happened to it); the interior (decks, beams) is left alone */
  public static void carve(Body b, Design d) {
    if (ERASE_BORDER) return;
    ArrayList<double[][]> shapes = new ArrayList<>(); double depth = WALL * d.hullThick();
    for (Block bl : d.blocks) { if (bl.open == null) continue; for (double[] o : bl.open) { double[][] s = strip(bl.pts, (int) o[0], o[1], o[2], depth); if (s != null) { double[][] w = new double[4][]; for (int i = 0; i < 4; i++) w[i] = b.worldOf(s[i][0], s[i][1]); shapes.add(w); } } }
    if (shapes.isEmpty()) return;
    Design idz = b.idz; ArrayList<Body.Leak> leaks = b.leaks; b.idz = null; b.leaks = null;
    try { Break.carveHull(b, shapes, 0); } finally { b.idz = idz; b.leaks = leaks; b.sunk = false; }
  }
}
