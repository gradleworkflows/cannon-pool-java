package cp;

/** The shape of a flag's cloth in the wind: a point (u along the fly 0..1, v down the hoist 0..1) of the cloth in the ship's own coordinates.
 *  The cloth streams away from the pole along the apparent wind: in a gale straight out and rippling fast, in a breeze lower and slower, in a calm it hangs down the pole.
 *  A wave runs down its length (the top and the bottom edge a little out of step), the fly end sags with its weight and shortens as the wave takes up cloth. */
public final class FlagCloth {
  public final double ax, ay, W, H, s, d, th, amp, om, droop, t; public final FlagSim sim; public double scale = 1;
  final long seed; double rb, rx, ry;
  /** the top of the mast the halyard runs from */
  public double hx, hy;
  /** (ax, ay) is the top corner of the hoist side; W the length of the fly, H the height of the hoist; app the apparent wind (signed) */
  public FlagCloth(double ax, double ay, double W, double H, double app, double t, long seed) {
    this.ax = ax; this.ay = ay; this.W = W; this.H = H; this.t = t; this.seed = seed; sim = null;
    double a = Math.abs(app); s = Math.max(0.05, Math.min(1, a / 0.25)); d = app >= 0 ? 1 : -1;
    th = 0; amp = H * (0.05 + 0.2 * s); om = 2.2 + 11 * s; droop = 0;
  }
  /** the cloth of a flag that is simulated: (ax, ay) is where its top toggle is when the flag is fully hoisted */
  public FlagCloth(FlagSim sim, double ax, double ay, double t) { this(sim, ax, ay, t, 1); }
  /** scale: how many times the sim's own size the flag is drawn (a viewer looking close) */
  public FlagCloth(FlagSim sim, double ax, double ay, double t, double scale) { this.sim = sim; this.scale = scale; this.ax = ax; this.ay = ay; W = sim.W * scale; H = sim.H * scale; this.t = t; seed = 0; s = 1; d = sim.dirS; th = 0; amp = 0; om = 0; droop = 0; }
  public void rotate(double cx, double cy, double ang) { rx = cx; ry = cy; rb = ang; }
  /** the phase of the wave at (u, v) */
  public double phase(double u, double v) { return 2 * Math.PI * (1.1 * u) - om * t + 1.2 * v + (seed % 628) / 100.0; }
  /** the hoist edge is bent on at two points (the toggles at its top and bottom corners) and stays on the mast, upright, whatever the wind does. The wind only decides what the rest of the cloth does:
   *  in a gale it streams straight out, rippling; in a breeze it flies a little lower; with none the cloth gathers in pleats and hangs against the mast, the fly end sagging below the lower toggle. */
  public double[] at(double u, double v) {
    if (sim != null) { double[] o = new double[2]; sim.at(u, v, o); double x = ax + o[0] * scale, y = ay + o[1] * scale; if (rb != 0) { double dx = x - rx, dy = y - ry, c = Math.cos(rb), sn = Math.sin(rb); x = rx + dx * c - dy * sn; y = ry + dx * sn + dy * c; } return new double[] { x, y }; }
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
  public double shade(double u, double v) { if (sim != null) return 1 + 0.5 * (sim.facing(u, v) - 0.82); return 1 + (0.06 + 0.10 * s) * Math.cos(phase(u, v)) * Math.min(1, 0.3 + u * 1.5); }
  /** the (u, v) of the cloth nearest a point (by sampling): for where a ball went through */
  public double[] uvOf(double x, double y) {
    double bu = 0, bv = 0, bd = 1e18; int nu = 24, nv = 8;
    for (int i = 0; i <= nu; i++) for (int j = 0; j <= nv; j++) { double[] p = at(i / (double) nu, j / (double) nv); double d = (p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y); if (d < bd) { bd = d; bu = i / (double) nu; bv = j / (double) nv; } }
    return new double[] { bu, bv };
  }
  /** the pieces of cloth still there, as rectangles in (u, v): one for a whole flag, a run per row for a torn one */
  public java.util.List<double[][]> regions() {
    java.util.ArrayList<double[][]> r = new java.util.ArrayList<>(); if (sim == null || sim.dead == 0) { r.add(new double[][] { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } }); return r; }
    int nu = sim.nu, nv = sim.nv;
    for (int j = 0; j < nv - 1; j++) { int i = 0; while (i < nu - 1) { if (!sim.cellAlive(i, j)) { i++; continue; } int k = i; while (k < nu - 1 && sim.cellAlive(k, j)) k++;
      double u0 = i / (double) (nu - 1), u1 = k / (double) (nu - 1), v0 = j / (double) (nv - 1), v1 = (j + 1) / (double) (nv - 1); r.add(new double[][] { { u0, v0 }, { u1, v0 }, { u1, v1 }, { u0, v1 } }); i = k; } }
    return r;
  }
  public boolean anyDead() { return sim != null && sim.dead > 0; }
  public boolean aliveAt(double u, double v) { return sim == null || sim.aliveAt(u, v); }
  /** the cloth's outline (for hit tests and the like) */
  public double[][] outline() {
    java.util.ArrayList<double[]> o = new java.util.ArrayList<>(); int n = 8;
    for (int i = 0; i <= n; i++) o.add(at(i / (double) n, 0)); for (int i = 1; i <= 3; i++) o.add(at(1, i / 3.0)); for (int i = n - 1; i >= 0; i--) o.add(at(i / (double) n, 1)); for (int i = 2; i >= 1; i--) o.add(at(0, i / 3.0));
    return o.toArray(new double[0][]);
  }
}
