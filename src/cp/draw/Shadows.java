package cp.draw;

import cp.*;
import java.util.*;

/** Cast shadows from the sun or the moon. The light travels in the plane of the picture, so a ship shades the sea volume below and beside it: each hull's silhouette (a convex hull of its outline, cached in ship-local coordinates)
 *  is swept along the light direction and cut at the sea line. One polygon per ship per frame, no per-edge work, so it costs next to nothing. */
public final class Shadows {
  private Shadows() {}
  public static boolean ON = true;
  /** how deep (px) the shadow reaches into the water */
  static final double DEPTH = 110, MAXX = 420;
  static final class Hull { int sig; double[][] p, low; }
  static final WeakHashMap<Body, Hull> HULLS = new WeakHashMap<>();
  static SkyState cached; static double cachedHour = -99;

  /** the convex hull of the ship's outline in ship-local coordinates, rebuilt only when the outline changed */
  static double[][] hull(Body b) {
    int sig = b.silVer * 31 + b.outline.size(); Hull h = HULLS.get(b); if (h != null && h.sig == sig) return h.p;
    ArrayList<double[]> pts = new ArrayList<>(); for (double[][] e : b.outline) { pts.add(e[0]); pts.add(e[1]); } h = new Hull(); h.sig = sig; h.p = convex(pts); h.low = lowPart(b, h.p); HULLS.put(b, h); return h.p;
  }
  /** the part of the hull below the lowest point of the deck line (the waist): the sheer at bow and stern is left out, so shade never spills onto the sky above the deck */
  static double[][] lowPart(Body b, double[][] hull) {
    double x0 = 1e18, x1 = -1e18; for (double[] p : hull) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); }
    double waist = -1e18; for (int k = 0; k < 9; k++) { double x = x0 + (x1 - x0) * (0.2 + 0.6 * k / 8), top = 1e18;
      for (double[][] e : b.outline) { double ax = e[0][0], bx = e[1][0]; if ((ax - x) * (bx - x) > 0 || ax == bx) continue; double t = (x - ax) / (bx - ax); top = Math.min(top, e[0][1] + (e[1][1] - e[0][1]) * t); }
      if (top < 1e17) waist = Math.max(waist, top); }
    if (waist < -1e17) return hull; return clipBelow(hull, waist);
  }
  static double[][] lowHull(Body b) { hull(b); return HULLS.get(b).low; }
  static double[][] convex(List<double[]> in) {
    int n = in.size(); if (n < 3) return new double[0][]; double[][] P = in.toArray(new double[0][]); Arrays.sort(P, (a, c) -> a[0] != c[0] ? Double.compare(a[0], c[0]) : Double.compare(a[1], c[1]));
    double[][] H = new double[2 * n][]; int k = 0;
    for (int i = 0; i < n; i++) { while (k >= 2 && cross(H[k - 2], H[k - 1], P[i]) <= 0) k--; H[k++] = P[i]; }
    for (int i = n - 2, t = k + 1; i >= 0; i--) { while (k >= t && cross(H[k - 2], H[k - 1], P[i]) <= 0) k--; H[k++] = P[i]; }
    return Arrays.copyOf(H, Math.max(0, k - 1));
  }
  static double cross(double[] o, double[] a, double[] b) { return (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0]); }
  /** Sutherland-Hodgman against y >= ylim (below the sea line, y grows downward) */
  static double[][] clipBelow(double[][] P, double ylim) {
    ArrayList<double[]> o = new ArrayList<>(); int n = P.length;
    for (int i = 0; i < n; i++) { double[] a = P[i], b = P[(i + 1) % n]; boolean ia = a[1] >= ylim, ib = b[1] >= ylim;
      if (ia) o.add(a); if (ia != ib) { double t = (ylim - a[1]) / (b[1] - a[1]); o.add(new double[] { a[0] + (b[0] - a[0]) * t, ylim }); } }
    return o.toArray(new double[0][]);
  }
  /** soft shadow: strongest at the sea line, fading with depth, with feathered sides */
  static void soft(Batch2 out, double[][] c, double seaY, double alpha) {
    double[] av = new double[c.length]; double fade = DEPTH + 60, cy = 0;
    for (int i = 0; i < c.length; i++) { double d = Math.max(0, c[i][1] - seaY); boolean top = d < 5; av[i] = alpha * Math.max(0.02, 1 - d / fade) * (top ? 0.9 : 0.12); cy += c[i][1]; }
    cy = Math.max(0, cy / c.length - seaY); out.fanSoft(c, 2, 8, 20, alpha * Math.max(0.1, 1 - cy / fade), av);
  }
  /** shade on a hull: full strength at the middle, fading toward the edges, so no hard straight line cuts across the planking */
  static void softFill(Batch2 out, double[][] c, double alpha) { double[] av = new double[c.length]; Arrays.fill(av, alpha * 0.25); out.fanSoft(c, 2, 8, 20, alpha, av); }
  /** adds the shadows of the ships to out (world coordinates); hour = the time of day */
  public static void ships(Batch2 out, List<Body> bodies, double hour, double seaY, double camX, double viewW) {
    if (!ON) return; if (Math.abs(hour - cachedHour) > 0.02 || cached == null) { cached = SkyState.at(hour); cachedHour = hour; } SkyState s = cached;
    boolean sun = s.sunV > 0.05; double str = sun ? s.sunV : s.moonV * 0.45; if (str < 0.03) return;
    double lx = (sun ? s.sunX : s.moonX), le = (sun ? s.sunE : s.moonE);
    double dx = 0.5 - lx, dy = Math.max(0.22, le * 1.1 + 0.12); double ex = Math.max(-MAXX, Math.min(MAXX, dx / dy * DEPTH)), ey = DEPTH;     // the sweep vector
    double alpha = (sun ? 165 : 110) * str;
    for (Body b : bodies) {
      if (b.sunk || b.debris || b.outline == null || b.outline.isEmpty()) continue; if (Math.abs(b.x - camX) > viewW / 2 + 500) continue;
      double[][] h = hull(b); if (h.length < 3) continue;
      double[][] w = new double[h.length * 2][]; int m = 0; for (double[] p : h) w[m++] = b.worldOf(p[0], p[1]); for (double[] p : h) { double[] q = b.worldOf(p[0], p[1]); w[m++] = new double[] { q[0] + ex, q[1] + ey }; }
      double[][] cv = convex(Arrays.asList(w)); if (cv.length < 3) continue; 
      double x0 = 1e18, x1 = -1e18; for (double[] q : cv) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); }
      double lim = seaY + 3; World W = World.S; if (W != null) for (int k = 0; k <= 12; k++) lim = Math.max(lim, W.surfaceYFast(x0 + (x1 - x0) * k / 12) + 2);     // the shadow starts under the lowest wave below it: in a trough it never paints the sky
      double[][] c = clipBelow(cv, lim); if (c.length >= 3) soft(out, c, lim, alpha);
    }
  }

  /** the light of the moment: {ex, ey, strength, sun?1:0} or null when it is too dark to cast anything */
  static double[] light(double hour, double len) {
    if (Math.abs(hour - cachedHour) > 0.02 || cached == null) { cached = SkyState.at(hour); cachedHour = hour; } SkyState s = cached;
    boolean sun = s.sunV > 0.05; double str = sun ? s.sunV : s.moonV * 0.45; if (str < 0.03) return null;
    double lx = sun ? s.sunX : s.moonX, le = sun ? s.sunE : s.moonE; double dx = 0.5 - lx, dy = Math.max(0.22, le * 1.1 + 0.12);
    return new double[] { Math.max(-MAXX, Math.min(MAXX, dx / dy * len)), len, str, sun ? 1 : 0 };
  }
  /** shade on the ships themselves: each sail is swept along the light and cut to the hulls it falls on (its own and the others'). Drawn after the ships. */
  public static void shade(Batch2 out, List<Body> bodies, Map<Body, ShipView> views, double hour, double camX, double viewW) {
    if (!ON) return; double[] L = light(hour, 150); if (L == null) return; double alpha = (L[3] > 0 ? 80 : 60) * L[2];
    ArrayList<Body> rc = new ArrayList<>(); ArrayList<double[][]> rh = new ArrayList<>();
    for (Body b : bodies) { if (b.sunk || b.debris || b.outline == null || b.outline.isEmpty() || Math.abs(b.x - camX) > viewW / 2 + 500) continue; double[][] h = lowHull(b); if (h == null || h.length < 3) continue;
      double[][] w = new double[h.length][]; for (int i = 0; i < h.length; i++) w[i] = b.worldOf(h[i][0], h[i][1]); rc.add(b); rh.add(w); }
    // a whole ship in the shade of another: its silhouette (hull and sails) swept along the light, cut to the other hulls
    if (rc.size() > 1) for (int i = 0; i < rc.size(); i++) { Body b = rc.get(i); ShipView v = views.get(b); ArrayList<double[]> pts = new ArrayList<>(); for (double[] p : hull(b)) pts.add(b.worldOf(p[0], p[1]));
      if (v != null) for (double[][] sl : v.sails) for (double[] p : sl) pts.add(b.worldOf(p[0], p[1]));
      int n0 = pts.size(); for (int k = 0; k < n0; k++) pts.add(new double[] { pts.get(k)[0] + L[0] * 1.6, pts.get(k)[1] + L[1] * 1.6 });
      double[][] cv = convex(pts); if (cv.length < 3) continue;
      for (int r = 0; r < rc.size(); r++) { if (r == i) continue; double[][] c = Bands.clipConvex(cv, rh.get(r)); if (c.length >= 3) softFill(out, c, alpha * 0.9); } }
    for (Body b : rc) { ShipView v = views.get(b); if (v == null) continue;
      for (double[][] sl : v.sails) {
        double[][] w = new double[sl.length * 2][]; double minX = 1e18, maxX = -1e18; int m = 0;
        for (double[] p : sl) { double[] q = b.worldOf(p[0], p[1]); w[m++] = q; minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]); }
        for (int i = 0; i < sl.length; i++) w[m++] = new double[] { w[i][0] + L[0], w[i][1] + L[1] };
        minX = Math.min(minX, minX + L[0]); maxX = Math.max(maxX, maxX + L[0]);
        double[][] cv = convex(Arrays.asList(w)); if (cv.length < 3) continue;
        for (int r = 0; r < rc.size(); r++) { Body o = rc.get(r); if (Math.abs(o.x - (minX + maxX) / 2) > o.rad + (maxX - minX) / 2 + 40) continue;
          double[][] c = Bands.clipConvex(cv, rh.get(r)); if (c.length >= 3) softFill(out, c, alpha); }
      }
    }
  }
}
