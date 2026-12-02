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
  static double[] centroid(double[][] P) { double x = 0, y = 0; for (double[] q : P) { x += q[0]; y += q[1]; } return new double[] { x / P.length, y / P.length }; }
  static double area(double[][] P) { double a = 0; for (int i = 0; i < P.length; i++) { double[] p = P[i], q = P[(i + 1) % P.length]; a += p[0] * q[1] - q[0] * p[1]; } return a / 2; }
  static double[][] shrink(double[][] P, double[] c, double k) { double[][] o = new double[P.length][]; for (int i = 0; i < o.length; i++) o[i] = new double[] { c[0] + (P[i][0] - c[0]) * k, c[1] + (P[i][1] - c[1]) * k }; return o; }
  static double mx(double v, double dk) { return v * (1 - 0.62 * dk); }
  static void line(Batch2 t, double x0, double y0, double x1, double y1, double w, double r, double g, double b, double a) {
    double dx = x1 - x0, dy = y1 - y0, l = Math.max(1e-6, Math.hypot(dx, dy)), nx = -dy / l * w / 2, ny = dx / l * w / 2; t.fill(new double[][] { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } }, r, g, b, a);
  }
  static void draw(Batch2 top, Batch2 water, World.Berg b, double surf, double dk) {
    if (b.wp == null || b.wp.length < 3) return; double sc = Math.max(0.3, b.scale);
    double[][] under = clip(b.wp, surf, true), above = clip(b.wp, surf, false);
    // ---- the hidden part: pale glass-blue, lighter near the surface and deeper blue lower; the layers fake a gradient
    if (under.length >= 3) { double[] c = centroid(under); double dmax = Math.max(20, b.d * sc * 0.95); int m = under.length;
      double[] av = new double[m]; for (int i = 0; i < m; i++) av[i] = Math.max(14, 190 * (1 - (under[i][1] - surf) / dmax));
      water.fanSoft(under, mx(150, dk), mx(214, dk), mx(238, dk), 90, av);
      double[][] in1 = shrink(under, c, 0.72); double[] av1 = new double[m]; for (int i = 0; i < m; i++) av1[i] = av[i] * 0.55; water.fanSoft(in1, mx(96, dk), mx(176, dk), mx(222, dk), 50, av1);
      double sgn = Math.signum(area(under));
      for (int i = 0; i < m; i++) { double[] p = under[i], q = under[(i + 1) % m]; if (Math.abs(p[1] - surf) < 0.5 && Math.abs(q[1] - surf) < 0.5) continue; double h = hash(b.seed, 200 + i), nx = (q[1] - p[1]) * sgn, fade = Math.max(0.15, 1 - ((p[1] + q[1]) / 2 - surf) / dmax);
        water.fill(new double[][] { p, q, c }, h < 0.5 ? mx(170, dk) : mx(50, dk), h < 0.5 ? mx(226, dk) : mx(120, dk), mx(244, dk), (22 + 34 * Math.abs(h - 0.5) + (nx < 0 ? 8 : 0)) * fade); }
      // the cracks, where it will part
      if (b.hp < 0.8) for (int k = 0; k < 3; k++) { double u = 0.25 + 0.25 * k + 0.1 * hash(b.seed, 300 + k), x = c[0] + (u - 0.5) * (b.w * sc), y0 = surf, y1 = surf + (0.4 + 0.5 * hash(b.seed, 310 + k)) * Math.max(10, b.d * sc * 0.8); line(water, x, y0, x + (hash(b.seed, 320 + k) - 0.5) * 30, y1, 1.6, mx(30, dk), mx(90, dk), mx(150, dk), 150 * (1 - b.hp)); }
    }
    // ---- the visible part: white, cut into facets that catch the light by their slope
    if (above.length >= 3) { double[] c = centroid(above); double sgn = Math.signum(area(above)); int m = above.length; double lx = -0.45, ly = -0.9;
      top.fill(above, mx(234, dk), mx(244, dk), mx(251, dk), 255);
      for (int i = 0; i < m; i++) { double[] p = above[i], q = above[(i + 1) % m]; if (Math.abs(p[1] - surf) < 0.5 && Math.abs(q[1] - surf) < 0.5) continue;
        double dx = q[0] - p[0], dy = q[1] - p[1], l = Math.max(1e-6, Math.hypot(dx, dy)), nx = dy / l * sgn, ny = -dx / l * sgn, lit = nx * lx + ny * ly, h = hash(b.seed, 100 + i) * 0.12;     // outward normal against the light
        double k = Math.max(0, Math.min(1, 0.5 + 0.5 * lit + h - 0.06)); top.fill(new double[][] { p, q, c }, mx(142 + 113 * k, dk), mx(178 + 77 * k, dk), mx(210 + 45 * k, dk), 255); }
      // the thin ridges: edges lit from the side
      for (int i = 0; i < m; i++) { double[] p = above[i], q = above[(i + 1) % m]; if (Math.abs(p[1] - surf) < 0.5 && Math.abs(q[1] - surf) < 0.5) continue; line(top, p[0], p[1], q[0], q[1], 1.2, mx(255, dk), mx(255, dk), mx(255, dk), 160); }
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
