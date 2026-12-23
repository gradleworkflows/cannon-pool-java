package cp.draw;
import cp.*;
/** wounds drawn on the fencer, without blood. Each one is fixed to a bone of the body (head, torso, an upper arm or forearm, a thigh or shin) and so moves with it: a cut is a thin dark gap with a frayed pale edge in the cloth, a stab a tiny dark hole, a blow a faint bruise. They are small: a few pixels */
public final class Wounds {
  /** the bones as pairs of skeleton points (0 head, 1 neck, 2 pelvis, 3-4 near elbow, hand, 5-6 far, 7-8 near knee, ankle, 9-10 far) and the capsule radius of each (px at 43 px crew) */
  public static final int[][] BONE = { { 0, 0 }, { 1, 2 }, { 1, 3 }, { 3, 4 }, { 1, 5 }, { 5, 6 }, { 2, 7 }, { 7, 8 }, { 2, 9 }, { 9, 10 } };
  public static final double[] RAD = { 4.0, 4.6, 2.3, 2.0, 2.3, 2.0, 3.1, 2.5, 3.1, 2.5 };
  /** pts: the 11 skeleton points in the space of W (figure space) */
  public static void draw(Painter dr, double[] W, Crew c, double[][] pts, double alpha) {
    if (c.wounds.isEmpty() || pts == null) return; double s = Nav.CREW_PX / 43.0;
    for (double[] w : c.wounds) {
      int kd = (int) w[0], b = (int) w[1]; if (b == 4 || b == 5 || b == 8 || b == 9) continue;        // on the far side of the body: hidden by it
      double[] A = pts[BONE[b][0]], B = pts[BONE[b][1]]; double bx = B[0] - A[0], by = B[1] - A[1], L = Math.hypot(bx, by), nx = L < 1e-6 ? 0 : -by / L, ny = L < 1e-6 ? 0 : bx / L;
      double x = A[0] + bx * w[2] + nx * w[3], y = A[1] + by * w[2] + ny * w[3], a = Math.atan2(by, bx) + w[4], sev = w[5];
      if (kd == 2) { double r = (1.3 + 1.2 * sev) * s; poly(dr, W, x, y, r, 0.8, 0, 14, 105, 80, 118, alpha * (0.28 + 0.2 * sev)); poly(dr, W, x, y, r * 0.55, 0.8, 0, 14, 80, 60, 100, alpha * 0.3); continue; }
      if (kd == 1) { double r = (0.5 + 0.3 * sev) * s; poly(dr, W, x, y, r * 1.7, 1, 0, 10, 200, 190, 170, alpha * 0.25); poly(dr, W, x, y, r, 1, 0, 10, 28, 20, 20, alpha * 0.9); continue; }
      double len = (0.9 + 1.3 * sev) * s, wd = (0.18 + 0.12 * sev) * s;
      poly(dr, W, x, y, len * 1.1, wd * 2.4 / (len * 1.1), a, 10, 222, 212, 190, alpha * 0.4);      // the frayed, lighter edge
      poly(dr, W, x, y, len, wd / len, a, 10, 36, 24, 24, alpha * 0.9);                                // the gap
    }
  }
  /** an ellipse of half-length r and half-width r*wr, turned by a */
  static void poly(Painter dr, double[] W, double x, double y, double r, double wr, double a, int n, double cr, double cg, double cb, double al) {
    double[][] q = new double[n][]; double ca = Math.cos(a), sa = Math.sin(a);
    for (int i = 0; i < n; i++) { double t = 2 * Math.PI * i / n, lx = Math.cos(t) * r, ly = Math.sin(t) * r * wr; q[i] = CrewRig.ap(W, x + lx * ca - ly * sa, y + lx * sa + ly * ca); }
    dr.fill(q, cr, cg, cb, al);
  }
}
