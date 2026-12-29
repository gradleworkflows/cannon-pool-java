package cp;

import java.util.*;

/** Polygon geometry: a line-by-line port of the geometry section of core.js. A polygon is double[n][2]. */
public final class Geo {
  private Geo() {}

  public static double clamp(double v, double a, double b) { return Math.max(a, Math.min(b, v)); }
  public static double sign(double v) { return v > 0 ? 1 : v < 0 ? -1 : v; }          // JS Math.sign (keeps 0 and NaN)

  public static double polyArea(double[][] p) {
    double a = 0;
    for (int i = 0; i < p.length; i++) { double[] q = p[(i + 1) % p.length]; a += p[i][0] * q[1] - q[0] * p[i][1]; }
    return a / 2;
  }

  public static double[] polyCentroid(double[][] p) {
    double a = 0, cx = 0, cy = 0;
    for (int i = 0; i < p.length; i++) {
      double[] q = p[(i + 1) % p.length]; double c = p[i][0] * q[1] - q[0] * p[i][1];
      a += c; cx += (p[i][0] + q[0]) * c; cy += (p[i][1] + q[1]) * c;
    }
    if (Math.abs(a) < 1e-6) return new double[] { p[0][0], p[0][1] };
    return new double[] { cx / (3 * a), cy / (3 * a) };
  }

  /** integral of (x^2+y^2) dA about the coordinate origin */
  public static double polyInertiaO(double[][] p) {
    double s = 0;
    for (int i = 0; i < p.length; i++) {
      double[] q = p[(i + 1) % p.length]; double c = p[i][0] * q[1] - q[0] * p[i][1];
      s += c * (p[i][0] * p[i][0] + p[i][0] * q[0] + q[0] * q[0] + p[i][1] * p[i][1] + p[i][1] * q[1] + q[1] * q[1]);
    }
    return Math.abs(s / 12);
  }

  public static double[][] reversed(double[][] p) { double[][] r = new double[p.length][]; for (int i = 0; i < p.length; i++) r[i] = p[p.length - 1 - i]; return r; }
  public static double[][] normalizePoly(double[][] p) { return polyArea(p) < 0 ? reversed(p) : p; }
  public static double[][] copy(double[][] p) { double[][] r = new double[p.length][]; for (int i = 0; i < p.length; i++) r[i] = new double[] { p[i][0], p[i][1] }; return r; }

  public static boolean isConvex(double[][] p) {
    if (p.length < 3) return false;
    double sg = sign(polyArea(p)); if (sg == 0) return false;
    for (int i = 0; i < p.length; i++) {
      double[] a = p[i], b = p[(i + 1) % p.length], c = p[(i + 2) % p.length];
      double cr = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]);
      if (cr * sg < -1e-6) return false;
    }
    return true;
  }

  // ---- folded blocks ----
  private static double orient(double[] p, double[] q, double[] r) { return (q[0] - p[0]) * (r[1] - p[1]) - (q[1] - p[1]) * (r[0] - p[0]); }
  public static boolean segsCross(double[] a, double[] b, double[] c, double[] d) {
    double d1 = orient(a, b, c), d2 = orient(a, b, d), d3 = orient(c, d, a), d4 = orient(c, d, b);
    return d1 * d2 < 0 && d3 * d4 < 0;
  }
  /** "" when fine, otherwise what is wrong with the block */
  public static String foldProblem(double[][] p) {
    int n = p.length;
    for (int i = 0; i < n; i++) for (int j = i + 2; j < n; j++) {
      if (i == 0 && j == n - 1) continue;
      if (segsCross(p[i], p[(i + 1) % n], p[j], p[(j + 1) % n])) return "its edges cross each other (twisted)";
    }
    for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) if (Jx.hypot(p[i][0] - p[j][0], p[i][1] - p[j][1]) < 1) return "two corners sit on top of each other";
    return "";
  }

  // ---- convex hull (monotone chain) ----
  public static double[][] convexHull(double[][] pts) {
    double[][] p = pts.clone();
    Arrays.sort(p, (a, b) -> { double d = a[0] - b[0]; if (d != 0) return d < 0 ? -1 : 1; double e = a[1] - b[1]; return e < 0 ? -1 : e > 0 ? 1 : 0; });
    if (p.length < 3) return p;
    ArrayList<double[]> lo = new ArrayList<>(), up = new ArrayList<>();
    for (double[] q : p) { while (lo.size() >= 2 && cr(lo.get(lo.size() - 2), lo.get(lo.size() - 1), q) <= 0) lo.remove(lo.size() - 1); lo.add(q); }
    for (int i = p.length - 1; i >= 0; i--) { double[] q = p[i]; while (up.size() >= 2 && cr(up.get(up.size() - 2), up.get(up.size() - 1), q) <= 0) up.remove(up.size() - 1); up.add(q); }
    lo.remove(lo.size() - 1); up.remove(up.size() - 1);
    lo.addAll(up);
    return lo.toArray(new double[0][]);
  }
  private static double cr(double[] o, double[] a, double[] b) { return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]); }

  // ---- concave blocks: cut into convex parts (ear clipping + Hertel-Mehlhorn merging) ----
  public static final class Part { public final double[][] pts; public final boolean[] inner; public Part(double[][] pts, boolean[] inner) { this.pts = pts; this.inner = inner; } }
  private static final HashMap<String, List<Part>> CP = new HashMap<>();

  /** the convex parts of a polygon without the cache (a sail's outline changes every frame: building the cache key as text would cost more than the cut) */
  public static List<Part> convexPartsNC(double[][] pts0) { return convexParts0(pts0); }
  public static List<Part> convexParts(double[][] pts0) {
    String key = Arrays.deepToString(pts0);
    List<Part> hit = CP.get(key); if (hit != null) return hit;
    List<Part> out = convexParts0(pts0); if (CP.size() > 400) CP.clear(); CP.put(key, out); return out;
  }
  static List<Part> convexParts0(double[][] pts0) {
    double[][] P = normalizePoly(copy(pts0));
    int n = P.length;
    List<Part> out;
    if (isConvex(P)) { out = new ArrayList<>(); out.add(new Part(P, new boolean[P.length])); }
    else {
      ArrayList<Integer> idx = new ArrayList<>();
      for (int i = 0; i < n; i++) idx.add(i);
      ArrayList<int[]> tris = new ArrayList<>();
      int guard = 0;
      while (idx.size() > 3 && guard++ < 200) {
        boolean cut = false;
        for (int k = 0; k < idx.size(); k++) {
          int a = idx.get((k + idx.size() - 1) % idx.size()), b = idx.get(k), c = idx.get((k + 1) % idx.size());
          if (cross3(P, a, b, c) <= 1e-9) continue;
          boolean clear = true;
          for (int q : idx) if (q != a && q != b && q != c && inTri(P, a, b, c, q)) { clear = false; break; }
          if (!clear) continue;
          tris.add(new int[] { a, b, c }); idx.remove(k); cut = true; break;
        }
        if (!cut) break;
      }
      if (idx.size() == 3) tris.add(new int[] { idx.get(0), idx.get(1), idx.get(2) });
      if (idx.size() > 3 || tris.isEmpty()) out = convexHullParts(P);
      else {
        ArrayList<ArrayList<Integer>> polys = new ArrayList<>();
        for (int[] t : tris) polys.add(new ArrayList<>(Arrays.asList(t[0], t[1], t[2])));
        boolean merged = true;
        while (merged) {
          merged = false;
          outer:
          for (int i = 0; i < polys.size(); i++) for (int j = i + 1; j < polys.size(); j++) {
            ArrayList<Integer> A = polys.get(i), B = polys.get(j);
            for (int x = 0; x < A.size(); x++) {
              int a = A.get(x), b = A.get((x + 1) % A.size()), y = B.indexOf(b);
              if (y < 0 || B.get((y + 1) % B.size()) != a) continue;
              ArrayList<Integer> Ar = new ArrayList<>(A.subList(x + 1, A.size())); Ar.addAll(A.subList(0, x + 1));
              ArrayList<Integer> Br = new ArrayList<>(B.subList(y + 1, B.size())); Br.addAll(B.subList(0, y + 1));
              ArrayList<Integer> M = new ArrayList<>(Ar); M.addAll(Br.subList(1, Br.size() - 1));
              double[][] mp = new double[M.size()][]; for (int q = 0; q < M.size(); q++) mp[q] = P[M.get(q)];
              if (isConvex(mp)) { polys.remove(j); polys.set(i, M); merged = true; break outer; }
            }
          }
        }
        out = new ArrayList<>();
        for (ArrayList<Integer> poly : polys) {
          double[][] pp = new double[poly.size()][]; boolean[] inner = new boolean[poly.size()];
          for (int i = 0; i < poly.size(); i++) { pp[i] = P[poly.get(i)]; inner[i] = poly.get((i + 1) % poly.size()) != (poly.get(i) + 1) % n; }
          out.add(new Part(pp, inner));
        }
      }
    }
    return out;
  }
  private static double cross3(double[][] P, int a, int b, int c) { return (P[b][0] - P[a][0]) * (P[c][1] - P[a][1]) - (P[b][1] - P[a][1]) * (P[c][0] - P[a][0]); }
  private static boolean inTri(double[][] P, int a, int b, int c, int q) {
    double x = P[q][0], y = P[q][1];
    return cr2(P, a, b, x, y) >= -1e-9 && cr2(P, b, c, x, y) >= -1e-9 && cr2(P, c, a, x, y) >= -1e-9;
  }
  private static double cr2(double[][] P, int a, int b, double x, double y) { return (P[b][0] - P[a][0]) * (y - P[a][1]) - (P[b][1] - P[a][1]) * (x - P[a][0]); }
  public static List<Part> convexHullParts(double[][] P) { double[][] h = convexHull(P); ArrayList<Part> o = new ArrayList<>(); o.add(new Part(h, new boolean[h.length])); return o; }

  // ---- point / span tests ----
  /** ray casting, works for non-convex outlines */
  public static boolean pointInPolyAny(double[][] P, double x, double y) {
    boolean inside = false;
    for (int i = 0, j = P.length - 1; i < P.length; j = i++) {
      if ((P[i][1] > y) != (P[j][1] > y) && x < ((P[j][0] - P[i][0]) * (y - P[i][1])) / (P[j][1] - P[i][1]) + P[i][0]) inside = !inside;
    }
    return inside;
  }
  /** convex, area > 0; pad > 0 grows the polygon */
  public static boolean pointInPoly(double[][] p, double x, double y, double pad) {
    for (int i = 0; i < p.length; i++) {
      double[] a = p[i], b = p[(i + 1) % p.length];
      double ex = b[0] - a[0], ey = b[1] - a[1], l = Jx.hypot(ex, ey); if (l == 0) l = 1;
      if ((ex * (y - a[1]) - ey * (x - a[0])) / l < -pad) return false;
    }
    return true;
  }
  /** vertical extent {top, bottom} of a convex polygon at x, or null */
  /** vSpan without the allocation: the first n points of p, the result in out[0..1]; false when the line misses the polygon (same arithmetic as vSpan) */
  public static boolean vSpan(double[][] p, int n, double x, double[] out) {
    double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
    for (int i = 0; i < n; i++) {
      double[] a = p[i], b = p[(i + 1) % n];
      if ((a[0] - x) * (b[0] - x) > 0) continue;
      if (a[0] == b[0]) { lo = Math.min(lo, Math.min(a[1], b[1])); hi = Math.max(hi, Math.max(a[1], b[1])); continue; }
      double y = a[1] + ((b[1] - a[1]) * (x - a[0])) / (b[0] - a[0]);
      lo = Math.min(lo, y); hi = Math.max(hi, y);
    }
    if (lo == Double.POSITIVE_INFINITY) return false; out[0] = lo; out[1] = hi; return true;
  }
  public static double[] vSpan(double[][] p, double x) {
    double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
    for (int i = 0; i < p.length; i++) {
      double[] a = p[i], b = p[(i + 1) % p.length];
      if ((a[0] - x) * (b[0] - x) > 0) continue;
      if (a[0] == b[0]) { lo = Math.min(lo, Math.min(a[1], b[1])); hi = Math.max(hi, Math.max(a[1], b[1])); continue; }
      double y = a[1] + ((b[1] - a[1]) * (x - a[0])) / (b[0] - a[0]);
      lo = Math.min(lo, y); hi = Math.max(hi, y);
    }
    return lo == Double.POSITIVE_INFINITY ? null : new double[] { lo, hi };
  }

  /** separation between two convex polygons along their edge normals: > 0 = gap, < 0 = overlap depth */
  public static double satGap(double[][] A, double[][] B) {
    double best = -1e9;
    for (int pass = 0; pass < 2; pass++) {
      double[][] P = pass == 0 ? A : B, Q = pass == 0 ? B : A;
      double sg = sign(polyArea(P)); if (sg == 0) sg = 1;
      for (int i = 0; i < P.length; i++) {
        double[] a = P[i], b = P[(i + 1) % P.length];
        double nx = (b[1] - a[1]) * sg, ny = -(b[0] - a[0]) * sg, l = Jx.hypot(nx, ny); if (l == 0) l = 1; nx /= l; ny /= l;
        double mn = 1e9; for (double[] q : Q) mn = Math.min(mn, (q[0] - a[0]) * nx + (q[1] - a[1]) * ny);
        best = Math.max(best, mn);
      }
    }
    return best;
  }

  /** circle vs convex polygon: null, or {d, nx, ny, px, py} (n points from the polygon toward the circle centre) */
  public static double[] circlePoly(double cx, double cy, double r, double[][] P) {
    double bd = 1e9, bx = 0, by = 0, inD = -1e9; boolean inside = true; double[] inN = null;
    double sg = sign(polyArea(P)); if (sg == 0) sg = 1;
    for (int i = 0; i < P.length; i++) {
      double[] a = P[i], b = P[(i + 1) % P.length];
      double ex = b[0] - a[0], ey = b[1] - a[1], l2 = ex * ex + ey * ey; if (l2 == 0) l2 = 1;
      double t = clamp(((cx - a[0]) * ex + (cy - a[1]) * ey) / l2, 0, 1), qx = a[0] + ex * t, qy = a[1] + ey * t, d = Jx.hypot(cx - qx, cy - qy);
      if (d < bd) { bd = d; bx = qx; by = qy; }
      double l = Math.sqrt(l2), sd = ((cy - a[1]) * ex - (cx - a[0]) * ey) * sg / l;
      if (sd < 0) inside = false;
      if (-sd > inD) { inD = -sd; inN = new double[] { (ey * sg) / l, (-ex * sg) / l }; }
    }
    if (inside) return new double[] { 0, inN[0], inN[1], cx, cy };
    if (bd > r) return null;
    double dd = bd == 0 ? 1 : bd;
    return new double[] { bd, (cx - bx) / dd, (cy - by) / dd, bx, by };
  }

  /** nearest point of segment a-b to (px,py): {d, x, y} */
  public static double[] distSeg(double px, double py, double[] a, double[] b) {
    double ex = b[0] - a[0], ey = b[1] - a[1], l2 = ex * ex + ey * ey; if (l2 == 0) l2 = 1;
    double t = clamp(((px - a[0]) * ex + (py - a[1]) * ey) / l2, 0, 1), qx = a[0] + ex * t, qy = a[1] + ey * t;
    return new double[] { Jx.hypot(px - qx, py - qy), qx, qy };
  }
  /** inside the polygon or within tol px of its outline */
  public static boolean ptNearPoly(double[][] P, double x, double y, double tol) {
    if (pointInPolyAny(P, x, y)) return true;
    for (int i = 0; i < P.length; i++) if (distSeg(x, y, P[i], P[(i + 1) % P.length])[0] <= tol) return true;
    return false;
  }

  /** the parts of a polygon that lie on the ship: its intersection with the union of the hull polygons (any shapes, concave too); each piece as a polygon. The area outside the hull is dropped. */
  public static java.awt.geom.Area unionArea(java.util.List<double[][]> hull) { java.awt.geom.Area h = new java.awt.geom.Area(); for (double[][] hp : hull) if (hp != null && hp.length >= 3) h.add(new java.awt.geom.Area(path(hp))); return h; }
  public static java.util.List<double[][]> clipToUnion(double[][] poly, java.util.List<double[][]> hull) {
    if (poly == null || poly.length < 3 || hull == null || hull.isEmpty()) return new java.util.ArrayList<>(); return clipToArea(poly, unionArea(hull));
  }
  /** same as clipToUnion with the union of the hull already built (building it is the expensive part) */
  public static java.util.List<double[][]> clipToArea(double[][] poly, java.awt.geom.Area h) {
    java.util.List<double[][]> out = new java.util.ArrayList<>(); if (poly == null || poly.length < 3) return out;
    java.awt.geom.Area a = new java.awt.geom.Area(path(poly));
    a.intersect((java.awt.geom.Area) h.clone()); java.util.List<double[]> cur = new java.util.ArrayList<>(); double[] c = new double[6];
    for (java.awt.geom.PathIterator it = a.getPathIterator(null, 0.25); !it.isDone(); it.next()) { int t = it.currentSegment(c);
      if (t == java.awt.geom.PathIterator.SEG_MOVETO) { cur = new java.util.ArrayList<>(); cur.add(new double[] { c[0], c[1] }); } else if (t == java.awt.geom.PathIterator.SEG_LINETO) cur.add(new double[] { c[0], c[1] });
      else if (t == java.awt.geom.PathIterator.SEG_CLOSE) { if (cur.size() >= 3) { double[][] pg = cur.toArray(new double[0][]); if (Math.abs(polyArea(pg)) >= 1) out.add(pg); } cur = new java.util.ArrayList<>(); } }
    return out;
  }
  /** the parts of a polygon that lie outside the hull (the hull is cut out of it) */
  public static java.util.List<double[][]> clipOutside(double[][] poly, java.util.List<double[][]> hull) {
    java.util.List<double[][]> out = new java.util.ArrayList<>(); if (poly == null || poly.length < 3) return out;
    java.awt.geom.Area a = new java.awt.geom.Area(path(poly)); if (hull != null) for (double[][] hp : hull) if (hp != null && hp.length >= 3) a.subtract(new java.awt.geom.Area(path(hp)));
    java.util.List<double[]> cur = new java.util.ArrayList<>(); double[] c = new double[6];
    for (java.awt.geom.PathIterator it = a.getPathIterator(null, 0.25); !it.isDone(); it.next()) { int t = it.currentSegment(c);
      if (t == java.awt.geom.PathIterator.SEG_MOVETO) { cur = new java.util.ArrayList<>(); cur.add(new double[] { c[0], c[1] }); } else if (t == java.awt.geom.PathIterator.SEG_LINETO) cur.add(new double[] { c[0], c[1] });
      else if (t == java.awt.geom.PathIterator.SEG_CLOSE) { if (cur.size() >= 3) { double[][] pg = cur.toArray(new double[0][]); if (Math.abs(polyArea(pg)) >= 1) out.add(pg); } cur = new java.util.ArrayList<>(); } }
    return out;
  }
  static java.awt.geom.Path2D.Double path(double[][] p) { java.awt.geom.Path2D.Double q = new java.awt.geom.Path2D.Double(); q.moveTo(p[0][0], p[0][1]); for (int i = 1; i < p.length; i++) q.lineTo(p[i][0], p[i][1]); q.closePath(); return q; }
  /** how much of a polygon's area lies outside the hull (0 = fully on it) */
  public static double outsideArea(double[][] poly, java.util.List<double[][]> hull) { double tot = Math.abs(polyArea(poly)), in = 0; for (double[][] q : clipToUnion(poly, hull)) in += Math.abs(polyArea(q)); return Math.max(0, tot - in); }
}
