package cp.draw;
import cp.*;
/** wounds drawn on the fencer, without blood. Each one is fixed to a bone of the body (head, torso, an upper arm or forearm, a thigh or shin) and so moves with it: a cut is a thin dark gap with a frayed pale edge in the cloth, a stab a tiny dark hole, a blow a faint bruise. They are small: a few pixels */
public final class Wounds {
  /** the bones as pairs of skeleton points (0 head, 1 neck, 2 pelvis, 3-4 near elbow, hand, 5-6 far, 7-8 near knee, ankle, 9-10 far) and the capsule radius of each (px at 43 px crew) */
  public static final int[][] BONE = { { 0, 0 }, { 1, 2 }, { 1, 3 }, { 3, 4 }, { 1, 5 }, { 5, 6 }, { 2, 7 }, { 7, 8 }, { 2, 9 }, { 9, 10 } };
  public static final double[] RAD = { 4.0, 4.6, 2.3, 2.0, 2.3, 2.0, 3.1, 2.5, 3.1, 2.5 };
  /** pts: the 11 skeleton points in the space of W (figure space). Every mark is cut off at the outline of the bone it sits on, so nothing hangs out past the body */
  public static void draw(Painter dr, double[] W, Crew c, double[][] pts, double alpha) { draw(dr, W, c, pts, alpha, 1023); }
  /** only the wounds on the bones in the mask (bit b = bone b): the body drawn layer by layer calls this after each part, so what lies in front (an arm over the chest) covers them */
  public static void draw(Painter dr, double[] W, Crew c, double[][] pts, double alpha, int mask) {
    if (c.wounds.isEmpty() || pts == null || pts.length < 11) return; double s = Nav.CREW_PX / 43.0;
    for (double[] w : c.wounds) {
      int kd = (int) w[0], b = (int) w[1]; if (b < 0 || b >= BONE.length || (mask >> b & 1) == 0 || w.length < 6) continue;
      double[] A = pts[BONE[b][0]], B = pts[BONE[b][1]]; double bx = B[0] - A[0], by = B[1] - A[1], L = Math.hypot(bx, by), nx = L < 1e-6 ? 0 : -by / L, ny = L < 1e-6 ? 0 : bx / L;
      double x = A[0] + bx * w[2] + nx * w[3], y = A[1] + by * w[2] + ny * w[3], a = Math.atan2(by, bx) + w[4], sev = w[5];
      double[][] clip = capsule(A, B, RAD[b] * s * 0.92);
      if (kd == 2) {            // a bruise: three soft layers, darker at the heart
        double r = (1.5 + 1.3 * sev) * s;
        put(dr, W, clip, lens(x, y, r * 1.5, r * 1.1, a, 0, 16), 96, 66, 112, alpha * 0.12); put(dr, W, clip, lens(x, y, r * 1.1, r * 0.8, a, 0, 16), 90, 58, 108, alpha * 0.17); put(dr, W, clip, lens(x, y, r * 0.6, r * 0.42, a, 0, 14), 70, 44, 92, alpha * 0.22); continue; }
      if (kd == 1) {            // a stab: a clean small puncture in a shadow
        double r = (0.55 + 0.3 * sev) * s;
        put(dr, W, clip, lens(x, y, r * 2.4, r * 2.0, a, 0, 14), 18, 12, 12, alpha * 0.20); put(dr, W, clip, lens(x, y, r * 1.35, r * 1.15, a, 0, 14), 26, 18, 18, alpha * 0.5); put(dr, W, clip, lens(x, y, r, r * 0.85, a, 0, 12), 10, 6, 6, alpha * 0.95); continue; }
      double len = (1.2 + 1.6 * sev) * s, wd = (0.22 + 0.12 * sev) * s, bend = 0.5 * (w[5] - 0.5), sd = w[2] * 37 + w[3];       // a cut: a thin ragged slit, a soft shadow round it, a faint pale torn lip on one side and a few loose threads at the ends
      double ca = Math.cos(a), sa = Math.sin(a);
      put(dr, W, clip, lens(x, y, len * 1.25, wd * 3.2, a, bend, 20, sd, 0.15), 30, 20, 18, alpha * 0.20);
      put(dr, W, clip, lens(x - sa * wd * 0.7, y + ca * wd * 0.7, len * 1.0, wd * 1.3, a, bend, 20, sd + 1, 0.3), 170, 158, 138, alpha * 0.26);
      put(dr, W, clip, lens(x, y, len, wd, a, bend, 20, sd, 0.35), 24, 15, 13, alpha * 0.95);
      for (int e = -1; e <= 1; e += 2) for (int k = 0; k < 2; k++) { double ta = a + (k == 0 ? 0.55 : -0.45) * e, tl = len * (0.25 + 0.1 * k); double ex = x + ca * len * 0.92 * e, ey = y + sa * len * 0.92 * e; put(dr, W, clip, lens(ex + Math.cos(ta) * tl * e, ey + Math.sin(ta) * tl * e, tl, wd * 0.28, ta, 0, 8, 0, 0), 190, 178, 155, alpha * 0.30); }
    }
  }
  /** a pointed ellipse in figure space: half-length len, half-width wid, turned by a and bowed by bend (as a fraction of the length) */
  static double[][] lens(double cx, double cy, double len, double wid, double a, double bend, int n) { return lens(cx, cy, len, wid, a, bend, n, 0, 0); }
  static double[][] lens(double cx, double cy, double len, double wid, double a, double bend, int n, double seed, double rough) {
    double[][] q = new double[2 * n][]; double ca = Math.cos(a), sa = Math.sin(a);
    for (int i = 0; i < n; i++) for (int sd = 0; sd < 2; sd++) {
      double u = -1 + 2.0 * i / (n - 1), prof = Math.pow(Math.max(0, 1 - u * u), 0.75), lx = u * len, ly = (sd == 0 ? -1 : 1) * wid * prof * (1 + rough * Math.sin(u * 9 + seed * 2.3 + sd * 1.7)) + bend * len * 0.3 * (1 - u * u);
      q[sd == 0 ? i : 2 * n - 1 - i] = new double[] { cx + lx * ca - ly * sa, cy + lx * sa + ly * ca }; }
    return q;
  }
  /** the outline of a bone: a stadium of radius r round the segment AB */
  static double[][] capsule(double[] A, double[] B, double r) {
    int n = 8; double a = Math.atan2(B[1] - A[1], B[0] - A[0]); double[][] q = new double[2 * n + 2][];
    for (int i = 0; i <= n; i++) { double t = a - Math.PI / 2 + Math.PI * i / n; q[i] = new double[] { B[0] + Math.cos(t) * r, B[1] + Math.sin(t) * r }; }
    for (int i = 0; i <= n; i++) { double t = a + Math.PI / 2 + Math.PI * i / n; q[n + 1 + i] = new double[] { A[0] + Math.cos(t) * r, A[1] + Math.sin(t) * r }; }
    return q;
  }
  /** cuts the shape off at the (convex) outline, and draws what is left */
  static void put(Painter dr, double[] W, double[][] clip, double[][] shape, double cr, double cg, double cb, double al) {
    double ar = 0; for (int i = 0; i < clip.length; i++) { double[] p = clip[i], q = clip[(i + 1) % clip.length]; ar += p[0] * q[1] - q[0] * p[1]; } double sg = ar >= 0 ? 1 : -1;
    java.util.ArrayList<double[]> out = new java.util.ArrayList<>(java.util.Arrays.asList(shape));
    for (int i = 0; i < clip.length && !out.isEmpty(); i++) {
      double[] p = clip[i], q = clip[(i + 1) % clip.length]; double ex = q[0] - p[0], ey = q[1] - p[1]; java.util.ArrayList<double[]> in = out; out = new java.util.ArrayList<>();
      for (int k = 0; k < in.size(); k++) { double[] u = in.get(k), v = in.get((k + 1) % in.size());
        double du = sg * (ex * (u[1] - p[1]) - ey * (u[0] - p[0])), dv = sg * (ex * (v[1] - p[1]) - ey * (v[0] - p[0]));
        if (du >= 0) out.add(u); if ((du >= 0) != (dv >= 0)) { double f = du / (du - dv); out.add(new double[] { u[0] + (v[0] - u[0]) * f, u[1] + (v[1] - u[1]) * f }); } }
    }
    if (out.size() < 3) return; double[][] q = new double[out.size()][]; for (int i = 0; i < q.length; i++) q[i] = CrewRig.ap(W, out.get(i)[0], out.get(i)[1]);
    dr.fill(q, cr, cg, cb, al);
  }
}
