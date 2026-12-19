import cp.*;
/** the flag as cloth: hangs in calm, streams in wind, stays bent on at its toggles, holds in a gale, rips where it was hit, loses a toggle, blows away. FlagPhysT */
public class FlagPhysT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static void run(FlagSim s, double app, double secs, double[] t) { int n = (int) (secs / 0.011); for (int i = 0; i < n; i++) { t[0] += 0.011; s.step(0.011, app, 0, t[0]); } }
  static double[] tip(FlagSim s) { double[] o = new double[2]; s.at(1, 0.5, o); return o; }
  public static void main(String[] a) {
    double W = 22.5, H = 15; double[] t = { 0 };
    for (double app : new double[] { 0, 0.05, 0.12, 0.3, 0.6, 1.0, 1.2 }) { FlagSim s = new FlagSim(W, H, true, 1); t[0] = 0; double sx = 0, sy = 0; int n = 0, N = (int) (8 / 0.011);
      for (int i = 0; i < N; i++) { t[0] += 0.011; s.step(0.011, app, 0, t[0]); if (i > N / 2 && i % 20 == 0) { double[] o = tip(s); sx += o[0]; sy += o[1]; n++; } }
      System.out.printf("app %.2f: fly edge at x %.1f y %.1f (of W %.1f, H %.1f)  load %.0f max %.0f stretch %.3f dead %d pins %b/%b worst edge %d (of h %d, nu %d)%n", app, sx / n, sy / n, W, H, s.load, s.loadMax, s.maxStretch, s.dead, s.topPin, s.botPin, s.worst, (s.nu - 1) * s.nv, s.nu); }
    FlagSim s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, 0, 8, t); double[] o = tip(s);
    ck("calm: the cloth hangs against the mast, the fly edge close in (x " + (int) o[0] + ")", o[0] < 0.45 * W); ck("calm: and sags below the top toggle (y " + (int) o[1] + ")", o[1] > 0.5 * H);
    s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, 0.6, 8, t); o = tip(s); ck("wind 0.6: streams out (x " + (int) o[0] + ")", o[0] > 0.8 * W); ck("wind 0.6: roughly level (y " + (int) o[1] + ")", Math.abs(o[1] - H / 2) < 0.45 * H);
    double[] p0 = new double[2]; s.at(0, 0, p0); double[] p1 = new double[2]; s.at(0, 1, p1); ck("the hoist edge stays on the mast, upright, whatever the wind", Math.abs(p0[0]) < 1e-6 && Math.abs(p1[0]) < 1e-6 && Math.abs(p1[1] - p0[1] - H * FlagSim.TOGGLE) < 1e-6);
    s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, 1.2, 40, t); ck("a sound flag holds through forty seconds of gale, fraying a little at most (dead " + s.dead + ")", s.dead <= 4 && s.topPin && s.botPin);
    s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, 0.6, 3, t); s.hit(0.5, 0.5, 0.12); ck("a ball cuts threads: a hole (dead cells " + s.dead + ")", s.dead >= 1 && s.dead < 20);
    int d0 = s.dead; run(s, 1.2, 25, t); System.out.println("  hole after 25 s of gale: " + d0 + " -> " + s.dead + " (ripped edges " + s.ripped + ")"); ck("the hole rips on in the gale", s.dead > d0);
    FlagSim q = new FlagSim(W, H, true, 1); t[0] = 0; run(q, 0.3, 3, t); q.hit(0.5, 0.5, 0.12); d0 = q.dead; run(q, 0.15, 25, t); ck("in a light breeze the same hole stays as it was (" + d0 + " -> " + q.dead + ")", q.dead <= d0 + 2);
    s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, 0.6, 3, t); s.hit(0.02, 0.02, 0.1); ck("a ball at the top toggle: it lets go, the flag still hangs from the bottom one", !s.topPin && s.botPin); run(s, 0.6, 3, t); s.at(0, 1, p1); ck("it swings from the bottom toggle (bottom still on the mast)", Math.abs(p1[0]) < 1e-6);
    s.hit(0.02, 0.98, 0.1); ck("the other toggle goes too", !s.botPin && !s.onMast()); double[] b0 = tip(s); run(s, 0.6, 3, t); double[] b1 = tip(s); ck("a flag with both toggles gone blows off and falls (" + (int) b0[0] + "," + (int) b0[1] + " -> " + (int) b1[0] + "," + (int) b1[1] + ")", b1[0] > b0[0] + 20 || b1[1] > b0[1] + 20);
    s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, 0.6, 3, t); s.blowAway(); run(s, 0.6, 2, t); ck("blown away at once", !s.onMast() && s.freeT > 1);
    s = new FlagSim(W, H, true, 1); t[0] = 0; s.topD = 0.9; run(s, 1.2, 10, t); System.out.println("  toggle weakened 90%, gale: top pin " + s.topPin); ck("a toggle that was hit hard gives way in the gale", !s.topPin);
    s = new FlagSim(W, H, true, 1); t[0] = 0; run(s, -0.6, 6, t); o = tip(s); ck("wind the other way: it streams to the left (x " + (int) o[0] + ")", o[0] < -0.8 * W);
    FlagSim pn = new FlagSim(4.2 * 5, 4.2, false, 1); t[0] = 0; run(pn, 0.6, 8, t); o = new double[2]; pn.at(1, 0.5, o); ck("a pennant streams too (x " + (int) o[0] + ")", o[0] > 0.8 * 21);
    System.out.println(fails == 0 ? "fails 0" : "fails " + fails); System.exit(fails == 0 ? 0 : 1);
  }
}
