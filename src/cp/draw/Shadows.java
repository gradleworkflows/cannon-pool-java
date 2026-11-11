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
  static final class Hull { int sig; double[][] p; }
  static final WeakHashMap<Body, Hull> HULLS = new WeakHashMap<>();
  static SkyState cached; static double cachedHour = -99;

  /** the convex hull of the ship's outline in ship-local coordinates, rebuilt only when the outline changed */
  static double[][] hull(Body b) {
    int sig = b.silVer * 31 + b.outline.size(); Hull h = HULLS.get(b); if (h != null && h.sig == sig) return h.p;
    ArrayList<double[]> pts = new ArrayList<>(); for (double[][] e : b.outline) { pts.add(e[0]); pts.add(e[1]); } h = new Hull(); h.sig = sig; h.p = convex(pts); HULLS.put(b, h); return h.p;
  }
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
  /** adds the shadows of the ships to out (world coordinates); hour = the time of day */
  public static void ships(Batch2 out, List<Body> bodies, double hour, double seaY, double camX, double viewW) {
    if (!ON) return; if (Math.abs(hour - cachedHour) > 0.02 || cached == null) { cached = SkyState.at(hour); cachedHour = hour; } SkyState s = cached;
    boolean sun = s.sunV > 0.05; double str = sun ? s.sunV : s.moonV * 0.45; if (str < 0.03) return;
    double lx = (sun ? s.sunX : s.moonX), le = (sun ? s.sunE : s.moonE);
    double dx = 0.5 - lx, dy = Math.max(0.22, le * 1.1 + 0.12); double ex = Math.max(-MAXX, Math.min(MAXX, dx / dy * DEPTH)), ey = DEPTH;     // the sweep vector
    double alpha = (sun ? 135 : 95) * str;
    for (Body b : bodies) {
      if (b.sunk || b.debris || b.outline == null || b.outline.isEmpty()) continue; if (Math.abs(b.x - camX) > viewW / 2 + 500) continue;
      double[][] h = hull(b); if (h.length < 3) continue;
      double[][] w = new double[h.length * 2][]; int m = 0; for (double[] p : h) w[m++] = b.worldOf(p[0], p[1]); for (double[] p : h) { double[] q = b.worldOf(p[0], p[1]); w[m++] = new double[] { q[0] + ex, q[1] + ey }; }
      double[][] cv = convex(Arrays.asList(w)); if (cv.length < 3) continue; double[][] c = clipBelow(cv, seaY + 3); if (c.length >= 3) out.fill(c, 2, 8, 20, alpha);
    }
  }
}
