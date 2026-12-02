package cp.draw;

import cp.*;
import java.util.*;

/** an iceberg: the faceted white ice above the water, and the pale blue mass under it that shows through the sea (the toe, the cracks) */
final class BergDraw {
  private BergDraw() { }
  static double hash(double seed, int i) { double v = Math.sin(seed * 12.9898 + i * 78.233) * 43758.5453; return v - Math.floor(v); }
  /** Sutherland-Hodgman against the horizontal line y: keeps the part below it (y greater) or above it */
  static double[][] clip(double[][] P, double y, boolean below) {
    ArrayList<double[]> o = new ArrayList<>(); int n = P.length;
    for (int i = 0; i < n; i++) { double[] a = P[i], b = P[(i + 1) % n]; boolean ia = below ? a[1] >= y : a[1] <= y, ib = below ? b[1] >= y : b[1] <= y;
      if (ia) o.add(a); if (ia != ib) { double u = (y - a[1]) / (b[1] - a[1]); o.add(new double[] { a[0] + (b[0] - a[0]) * u, y }); } }
    return o.toArray(new double[0][]);
  }
  /** the same cut against the real, wavy surface: the cut edge follows the waves, so the ice and the sea meet without a seam */
  static double[][] clipWavy(double[][] P, java.util.function.DoubleUnaryOperator sy, boolean below) {
    ArrayList<double[]> o = new ArrayList<>(); ArrayList<Boolean> cut = new ArrayList<>(); int n = P.length;
    for (int i = 0; i < n; i++) { double[] a = P[i], b = P[(i + 1) % n]; double da = a[1] - sy.applyAsDouble(a[0]), db = b[1] - sy.applyAsDouble(b[0]); boolean ia = below ? da >= 0 : da <= 0, ib = below ? db >= 0 : db <= 0;
      if (ia) { o.add(a); cut.add(false); } if (ia != ib) { double u = da / (da - db), x = a[0] + (b[0] - a[0]) * u; o.add(new double[] { x, sy.applyAsDouble(x) }); cut.add(true); } }
    ArrayList<double[]> r = new ArrayList<>(); int m = o.size();
    for (int i = 0; i < m; i++) { double[] a = o.get(i), b = o.get((i + 1) % m); r.add(a);
      if (cut.get(i) && cut.get((i + 1) % m)) { double dx = b[0] - a[0]; int k = (int) (Math.abs(dx) / 10); for (int j = 1; j < k; j++) { double x = a[0] + dx * j / k; r.add(new double[] { x, sy.applyAsDouble(x) }); } } }
    return r.toArray(new double[0][]);
  }
  static double[] centroid(double[][] P) { double x = 0, y = 0; for (double[] q : P) { x += q[0]; y += q[1]; } return new double[] { x / P.length, y / P.length }; }
  static double area(double[][] P) { double a = 0; for (int i = 0; i < P.length; i++) { double[] p = P[i], q = P[(i + 1) % P.length]; a += p[0] * q[1] - q[0] * p[1]; } return a / 2; }
  static double[][] shrink(double[][] P, double[] c, double k) { double[][] o = new double[P.length][]; for (int i = 0; i < o.length; i++) o[i] = new double[] { c[0] + (P[i][0] - c[0]) * k, c[1] + (P[i][1] - c[1]) * k }; return o; }
  static double mx(double v, double dk) { return v * (1 - 0.62 * dk); }
  static void line(Batch2 t, double x0, double y0, double x1, double y1, double w, double r, double g, double b, double a) {
    double dx = x1 - x0, dy = y1 - y0, l = Math.max(1e-6, Math.hypot(dx, dy)), nx = -dy / l * w / 2, ny = dx / l * w / 2; t.fill(new double[][] { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } }, r, g, b, a);
  }
  static void draw(Batch2 top, Batch2 water, World.Berg b, double surf, java.util.function.DoubleUnaryOperator sy, double dk) {
    if (b.wp == null || b.wp.length < 3) return; double sc = Math.max(0.3, b.scale);
    double[][] under = clipWavy(b.wp, sy, true), above = clipWavy(b.wp, sy, false);
    // ---- the hidden part: pale glass-blue, lighter near the surface and deeper blue lower; the layers fake a gradient
    double cr = Math.cos(b.rot), sr = Math.sin(b.rot), kk = 0.75; double[] M = { kk * cr, kk * sr, -kk * sr, kk * cr, b.x, b.py };
    if (under.length >= 3) { double[] c = centroid(under); double dmax = Math.max(20, b.d * sc * 0.95); int m = under.length;
      double[] av = new double[m]; for (int i = 0; i < m; i++) av[i] = Math.max(10, 235 * Math.pow(Math.max(0, 1 - (under[i][1] - surf) / dmax), 1.3));
      if (Batch2.ICE_SHADER) { double[] mv = new double[m]; for (int i = 0; i < m; i++) mv[i] = Math.max(0, Math.min(1, (under[i][1] - sy.applyAsDouble(under[i][0])) / dmax)); water.ice(under, b.x, b.py, cr, sr, b.seed, mx(255, dk), mx(255, dk), mx(255, dk), 255, mv); }
      else water.texFade(under, "port:ice_b", mx(190, dk), mx(235, dk), mx(255, dk), av, M);
      if (b.hp < 0.8) for (int k = 0; k < 3; k++) { double u = 0.25 + 0.25 * k + 0.1 * hash(b.seed, 300 + k), x = c[0] + (u - 0.5) * (b.w * sc), y0 = surf, y1 = surf + (0.4 + 0.5 * hash(b.seed, 310 + k)) * Math.max(10, b.d * sc * 0.8); line(water, x, y0, x + (hash(b.seed, 320 + k) - 0.5) * 30, y1, 1.6, mx(30, dk), mx(90, dk), mx(150, dk), 150 * (1 - b.hp)); }
    }
    // ---- the visible part: white, cut into facets that catch the light by their slope
    if (above.length >= 3) { double[] c = centroid(above); double sgn = Math.signum(area(above)); int m = above.length; double lx = -0.45, ly = -0.9;
      if (Batch2.ICE_SHADER) { double[] mv = new double[m]; double ht = Math.max(10, b.h * sc * 1.1); for (int i = 0; i < m; i++) mv[i] = 2 + Math.max(0, Math.min(1, (sy.applyAsDouble(above[i][0]) - above[i][1]) / ht)); top.ice(above, b.x, b.py, cr, sr, b.seed, mx(255, dk), mx(255, dk), mx(255, dk), 255, mv); }
      else { top.tex(above, "port:ice_a", mx(255, dk), mx(255, dk), mx(255, dk), 255, M);
      for (int i = 0; i < m; i++) { double[] p = above[i], q = above[(i + 1) % m]; if (Math.abs(p[1] - surf) < 0.5 && Math.abs(q[1] - surf) < 0.5) continue;
        double dx = q[0] - p[0], dy = q[1] - p[1], l = Math.max(1e-6, Math.hypot(dx, dy)), nx = dy / l * sgn, ny = -dx / l * sgn, lit = nx * lx + ny * ly, h = hash(b.seed, 100 + i) * 0.2 - 0.1;
        double k = Math.max(0, Math.min(1, 0.5 + 1.0 * lit + h)); double[][] T = { p, q, c };
        if (k < 0.55) top.fill(T, mx(70, dk), mx(120, dk), mx(180, dk), (0.55 - k) * 215); else top.fill(T, 255, 255, 255, (k - 0.55) * 120); } }
      // the ice is darker and bluer toward the water, where the sea has soaked it
      if (!Batch2.ICE_SHADER) { int na = above.length; double[] av = new double[na]; for (int i = 0; i < na; i++) av[i] = Math.max(0, Math.min(150, (above[i][1] - (surf - b.h * sc * 0.55)) / Math.max(1, b.h * sc * 0.55) * 150)); top.fanSoft(above, mx(70, dk), mx(140, dk), mx(200, dk), 0, av); }
      // sparkle on the lit edges
      if (!Batch2.ICE_SHADER) for (int i = 0; i < m; i += 2) { double[] p = above[i]; if (p[1] > surf - 3) continue; double h = hash(b.seed, 400 + i); if (h < 0.55) continue; double a = 170 * (0.5 + 0.5 * Math.sin(b.t * 2.3 + i * 1.7 + b.seed)); top.fill(new double[][] { { p[0] - 1.6, p[1] }, { p[0], p[1] - 1.6 }, { p[0] + 1.6, p[1] }, { p[0], p[1] + 1.6 } }, 255, 255, 255, Math.max(0, a)); }
      // cracks and meltwater streaks on the face
      if (b.hp < 0.8) for (int k = 0; k < 3; k++) { double x = c[0] + (hash(b.seed, 330 + k) - 0.5) * b.w * sc, y1 = surf - 4; line(top, x, y1 - (0.3 + 0.5 * hash(b.seed, 340 + k)) * b.h * sc * 0.8, x + (hash(b.seed, 350 + k) - 0.5) * 14, y1, 1.5, mx(60, dk), mx(110, dk), mx(160, dk), 170 * (1 - b.hp)); }
      // the wash at the waterline and the cold mist that lies on the sea around it
      double x0 = 1e9, x1 = -1e9; for (double[] q : above) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); }
      top.fill(new double[][] { { x0 - 2, surf - 2 }, { x1 + 2, surf - 2 }, { x1 + 4, surf + 5 }, { x0 - 4, surf + 5 } }, mx(190, dk), mx(232, dk), mx(246, dk), 130);
      int N = 14; double[][] E = new double[N][]; double[] av = new double[N]; double cxm = (x0 + x1) / 2, rx = (x1 - x0) * 0.75 + 30, ry = 8 + 16 * Math.min(1, (x1 - x0) / 300); for (int i = 0; i < N; i++) { double a = 2 * Math.PI * i / N; E[i] = new double[] { cxm + Math.cos(a) * rx, surf - 4 + Math.sin(a) * ry }; av[i] = 0; }
      top.fanSoft(E, mx(225, dk), mx(238, dk), mx(250, dk), 46, av);
    }
  }
}
