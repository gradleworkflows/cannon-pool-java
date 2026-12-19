package cp.draw;

import cp.*;
import java.util.*;
import static cp.draw.Gfx.*;

/** Where a rope is made fast to a sail, done as it was done: at a corner (the clew or the earing) the rope is spliced round a thimble set in the big cringle and seized to its own part;
 *  along an edge (a bowline, a leechline) it ends in a bridle, a rope's end split into legs that go to separate cringles, so the pull spreads along the bolt-rope and does not tear the canvas at one point. */
public final class SailEnds {
  private SailEnds() {}
  static final double[] TAR = { 56, 40, 28 }, IRON = { 74, 76, 80 }, ROPE = { 214, 186, 140 };
  static double[] near(double[] p, double[] a, double[] b) { double dx = b[0] - a[0], dy = b[1] - a[1], l2 = dx * dx + dy * dy, t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / l2)); double x = a[0] + dx * t, y = a[1] + dy * t; return new double[] { x, y, Math.hypot(p[0] - x, p[1] - y), dx, dy }; }
  /** P: the rope's end on the sail (ship coordinates), Q: its other end, g: its gauge; draws in world coordinates through tfm */
  public static void fit(Painter dr, Tf tfm, List<double[][]> sails, double[] P, double[] Q, double g, double alpha) {
    double best = 1e9; double[] nb = null; double[][] poly = null; int bi = -1;
    for (double[][] s : sails) { if (s == null || s.length < 3) continue; for (int i = 0; i < s.length; i++) { double[] n = near(P, s[i], s[(i + 1) % s.length]); if (n[2] < best) { best = n[2]; nb = n; poly = s; bi = i; } } }
    if (nb == null || best > 4.5) return;
    int n = poly.length; double cornerD = 1e9; double[] cv = null;
    for (int i = 0; i < n; i++) { double[] p0 = poly[(i + n - 1) % n], c = poly[i], q = poly[(i + 1) % n]; double a1 = Math.atan2(c[1] - p0[1], c[0] - p0[0]), a2 = Math.atan2(q[1] - c[1], q[0] - c[0]), d = Math.abs(Math.atan2(Math.sin(a2 - a1), Math.cos(a2 - a1)));
      double dd = Math.hypot(c[0] - P[0], c[1] - P[1]); if (d > 0.6 && dd < cornerD) { cornerD = dd; cv = c; } }
    double dqx = Q[0] - P[0], dqy = Q[1] - P[1], dql = Math.hypot(dqx, dqy); if (dql < 6) return; dqx /= dql; dqy /= dql;
    double th = 1.6 + 0.55 * g;
    if (cv != null && cornerD < 4.5) {       // a clew or an earing: the rope is spliced round a thimble in the big cringle, and seized
      double[] c = tfm.at(cv[0], cv[1]), e = tfm.at(cv[0] + dqx, cv[1] + dqy); double ux = e[0] - c[0], uy = e[1] - c[1], l = Math.hypot(ux, uy); if (l < 1e-9) return; ux /= l; uy /= l; double nx = -uy, ny = ux, R = 2.2 + 0.4 * g;
      for (int i = 0; i < 14; i++) { double a0 = i * 2 * Math.PI / 14, a1 = (i + 1.2) * 2 * Math.PI / 14; line(dr, c[0] + ux * R * 0.4 + R * Math.cos(a0) * 0.9, c[1] + uy * R * 0.4 + R * Math.sin(a0) * 0.9, c[0] + ux * R * 0.4 + R * Math.cos(a1) * 0.9, c[1] + uy * R * 0.4 + R * Math.sin(a1) * 0.9, 0.9, IRON, alpha, null); }      // the thimble
      for (int k = 0; k < 3; k++) { double t = R * 1.25 + k * 1.15; line(dr, c[0] + ux * t - nx * th * 0.7, c[1] + uy * t - ny * th * 0.7, c[0] + ux * t + nx * th * 0.7, c[1] + uy * t + ny * th * 0.7, 0.9, TAR, alpha, null); }       // the seizing: turns of small stuff round the two parts of the splice
      return;
    }
    double ex = nb[3], ey = nb[4], el = Math.hypot(ex, ey); if (el < 1e-9) return; ex /= el; ey /= el; double s0 = Math.max(5, 3.2 + 1.4 * g), bl = s0 * 1.15;       // an edge: the bridle
    double[] J = { P[0] + dqx * bl, P[1] + dqy * bl };
    for (int sgn = -1; sgn <= 1; sgn += 2) { double[] E = { P[0] + ex * s0 * sgn, P[1] + ey * s0 * sgn }; double[] ew = tfm.at(E[0], E[1]), jw = tfm.at(J[0], J[1]);
      if (!Gfx.rope(dr, ew[0], ew[1], jw[0], jw[1], th * 0.62, c(255, 244, 220), alpha, null, 0.37)) line(dr, ew[0], ew[1], jw[0], jw[1], th * 0.5, c(190, 160, 112), alpha, null);
      for (int i = 0; i < 10; i++) { double a0 = i * 2 * Math.PI / 10, a1 = (i + 1.2) * 2 * Math.PI / 10, r = 1.35; line(dr, ew[0] + r * Math.cos(a0), ew[1] + r * Math.sin(a0), ew[0] + r * Math.cos(a1), ew[1] + r * Math.sin(a1), 0.6, ROPE, alpha, null); } }
    double[] jw = tfm.at(J[0], J[1]); circle(dr, jw[0], jw[1], 1.0 + 0.2 * g, TAR, alpha, null, 8);       // where the legs meet the rope: a seizing, or a splice
  }
}
