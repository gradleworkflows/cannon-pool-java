package cp;

import java.util.*;
import static cp.Data.*;

/** water.js (simulation part): the spring-column sea surface. Drawing lives elsewhere. */
public final class Water {
  public double t;                                  // clock (the waves travel with it)
  final HashMap<Integer, double[]> wd = new HashMap<>();   // column index -> [displacement px (down +), velocity px/frame]

  public double baseWave(double x) { double y = SEA; for (double[] w : WAVES) y += w[0] * Math.sin(((x + w[2] * t) * 2 * Math.PI) / w[1]); return y; }
  double[] colAt(int k) { double[] c = wd.get(k); if (c == null) { c = new double[2]; wd.put(k, c); } return c; }
  double dispAt(int k) { double[] c = wd.get(k); return c != null ? c[0] : 0; }
  public double surfaceY(double x) { double kf = x / COL_W - 0.5; int i = (int) Math.floor(kf); double f = kf - i; return baseWave(x) + dispAt(i) * (1 - f) + dispAt(i + 1) * f; }
  public void splash(double x, double v, double r) {
    v *= SPLASH_V; int rr = (int) Math.max(1, Math.round(r * SPLASH_R)); int k = (int) Math.floor(x / COL_W);
    for (int j = -rr; j <= rr; j++) colAt(k + j)[1] += v * (1 - Math.abs(j) / (double) (rr + 1));
  }
  public void step(double dt, int lo, int hi) {
    int steps = (int) Math.max(1, Math.min(4, Math.round(dt * 60)));
    int n = hi - lo + 1; double[][] cols = new double[n][]; float[] dl = new float[n], dr = new float[n];
    for (int i = 0; i < n; i++) cols[i] = colAt(lo + i);
    for (int s = 0; s < steps; s++) {
      for (int i = 0; i < n; i++) { double[] c = cols[i]; c[1] += -W_TENS * c[0] - W_DAMP * c[1]; c[0] += c[1]; }
      for (int pass = 0; pass < 2; pass++) {
        for (int i = 0; i < n; i++) { dl[i] = i > 0 ? (float) (W_SPREAD * (cols[i][0] - cols[i - 1][0])) : 0; dr[i] = i < n - 1 ? (float) (W_SPREAD * (cols[i][0] - cols[i + 1][0])) : 0; }
        for (int i = 0; i < n; i++) {
          if (i > 0) { cols[i - 1][1] += dl[i]; cols[i - 1][0] += dl[i]; }
          if (i < n - 1) { cols[i + 1][1] += dr[i]; cols[i + 1][0] += dr[i]; }
        }
      }
      for (double[] c : cols) c[0] = Math.max(-W_MAXD, Math.min(W_MAXD, c[0]));
    }
    if (wd.size() > n + 240) wd.keySet().removeIf(k -> k < lo - 60 || k > hi + 60);
  }
}
