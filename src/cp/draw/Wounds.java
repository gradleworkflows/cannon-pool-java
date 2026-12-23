package cp.draw;
import cp.*;
/** wounds drawn on the fencer, without blood: a cut is a torn gash in the cloth (dark gap, frayed pale edge), a stab a small dark hole, a blow a bruise */
final class Wounds {
  static void draw(Painter dr, double[] W, Crew c, double alpha) {
    if (c.wounds.isEmpty() || c.ragdolling()) return; double P = Nav.CREW_PX;
    for (double[] w : c.wounds) {
      int kd = (int) w[0]; double x = w[1], y = w[2], a = w[3], s = w[4];
      if (kd == 2) { double r = (0.035 + 0.03 * s) * P; poly(dr, W, x, y, r, 0.8, 0, 0, 14, 105, 80, 118, alpha * (0.30 + 0.2 * s)); poly(dr, W, x, y, r * 0.55, 0.8, 0, 0, 14, 80, 60, 100, alpha * 0.35); continue; }
      if (kd == 1) { double r = (0.011 + 0.007 * s) * P; poly(dr, W, x, y, r * 1.5, 1, 0, 0, 12, 200, 190, 170, alpha * 0.18); poly(dr, W, x, y, r, 1, 0, 0, 12, 28, 20, 20, alpha * 0.95); continue; }
      double len = (0.05 + 0.07 * s) * P, wd = 0.008 * P * (0.6 + s);
      poly(dr, W, x, y, len * 1.12, wd * 2.2 / len, a, 1, 12, 222, 212, 190, alpha * 0.35);      // the frayed, lighter edge (the shirt under the cloth)
      poly(dr, W, x, y, len, wd / len, a, 1, 12, 36, 24, 24, alpha * 0.95);                      // the gap
    }
  }
  /** a lens (an ellipse when k is 0): half-length r, half-width r*wr, turned by a */
  static void poly(Painter dr, double[] W, double x, double y, double r, double wr, double a, int unused, int n, double cr, double cg, double cb, double al) {
    double[][] q = new double[n][]; double ca = Math.cos(a), sa = Math.sin(a);
    for (int i = 0; i < n; i++) { double t = 2 * Math.PI * i / n, lx = Math.cos(t) * r, ly = Math.sin(t) * r * wr; q[i] = CrewRig.ap(W, x + lx * ca - ly * sa, y + lx * sa + ly * ca); }
    dr.fill(q, cr, cg, cb, al);
  }
}
