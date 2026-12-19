package cp;

/** The shape of a flag's cloth in the wind: a point (u along the fly 0..1, v down the hoist 0..1) of the cloth in the ship's own coordinates.
 *  The cloth streams away from the pole along the apparent wind: in a gale straight out and rippling fast, in a breeze lower and slower, in a calm it hangs down the pole.
 *  A wave runs down its length (the top and the bottom edge a little out of step), the fly end sags with its weight and shortens as the wave takes up cloth. */
public final class FlagCloth {
  public final double ax, ay, W, H, s, d, th, amp, om, droop, t;
  final long seed; double rb, rx, ry;
  /** the top of the mast the halyard runs from */
  public double hx, hy;
  /** (ax, ay) is the top corner of the hoist side; W the length of the fly, H the height of the hoist; app the apparent wind (signed) */
  public FlagCloth(double ax, double ay, double W, double H, double app, double t, long seed) {
    this.ax = ax; this.ay = ay; this.W = W; this.H = H; this.t = t; this.seed = seed;
    double a = Math.abs(app); s = Math.max(0.05, Math.min(1, a / 0.25)); d = app >= 0 ? 1 : -1;
    th = 0; amp = H * (0.05 + 0.2 * s); om = 2.2 + 11 * s; droop = 0;
  }
  public void rotate(double cx, double cy, double ang) { rx = cx; ry = cy; rb = ang; }
  /** the phase of the wave at (u, v) */
  public double phase(double u, double v) { return 2 * Math.PI * (1.1 * u) - om * t + 1.2 * v + (seed % 628) / 100.0; }
  /** the hoist edge is bent on at two points (the toggles at its top and bottom corners) and stays on the mast, upright, whatever the wind does. The wind only decides what the rest of the cloth does:
   *  in a gale it streams straight out, rippling; in a breeze it flies a little lower; with none the cloth gathers in pleats and hangs against the mast, the fly end sagging below the lower toggle. */
  public double[] at(double u, double v) {
    double k = 0.16 + 0.84 * Math.pow(s, 0.7), ph = phase(u, v);
    double w = amp * Math.pow(u, 1.1) * (0.8 + 0.2 * Math.sin(v * 3 + 1)) * Math.sin(ph);
    double fl = 0.09 * s * u * Math.sin(ph * 0.5) * W;                       // the wave takes up cloth: the fly end draws in a little
    double pleat = (1 - s) * (1 - s) * 0.07 * W * u * Math.sin(ph * 1.3 + 2);   // slack cloth folds toward and away from the viewer, which shows as it bunching
    double sag = Math.pow(1 - s, 1.6) * 0.65 * H * Math.pow(u, 1.4);
    double x = ax + d * (u * W * k - fl + pleat), y = ay + v * H + w + sag;
    if (rb != 0) { double dx = x - rx, dy = y - ry, c = Math.cos(rb), sn = Math.sin(rb); x = rx + dx * c - dy * sn; y = ry + dx * sn + dy * c; }
    return new double[] { x, y };
  }
  /** a darker or lighter tone for a fold of the cloth: the wave turns it toward or away from the light */
  public double shade(double u, double v) { return 1 + (0.06 + 0.10 * s) * Math.cos(phase(u, v)) * Math.min(1, 0.3 + u * 1.5); }
  /** the (u, v) of the cloth nearest a point (by sampling): for where a ball went through */
  public double[] uvOf(double x, double y) {
    double bu = 0, bv = 0, bd = 1e18; int nu = 24, nv = 8;
    for (int i = 0; i <= nu; i++) for (int j = 0; j <= nv; j++) { double[] p = at(i / (double) nu, j / (double) nv); double d = (p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y); if (d < bd) { bd = d; bu = i / (double) nu; bv = j / (double) nv; } }
    return new double[] { bu, bv };
  }
  /** the cloth's outline (for hit tests and the like) */
  public double[][] outline() {
    java.util.ArrayList<double[]> o = new java.util.ArrayList<>(); int n = 8;
    for (int i = 0; i <= n; i++) o.add(at(i / (double) n, 0)); for (int i = 1; i <= 3; i++) o.add(at(1, i / 3.0)); for (int i = n - 1; i >= 0; i--) o.add(at(i / (double) n, 1)); for (int i = 2; i >= 1; i--) o.add(at(0, i / 3.0));
    return o.toArray(new double[0][]);
  }
}
