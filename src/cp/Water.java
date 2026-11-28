package cp;

import java.util.*;
import static cp.Data.*;

/** water.js (simulation part): the spring-column sea surface. Drawing lives elsewhere. */
public final class Water {
  public double t;                                  // clock (the waves travel with it)
  final HashMap<Integer, double[]> wd = new HashMap<>();   // column index -> [displacement px (down +), velocity px/frame]

  public double waveK = 1;                          // the storm's wave height factor (1 = the calm sea)
  // ---- the waves travel with the wind: each train has a phase that is carried along, so a wind that turns turns the sea smoothly (the swell lags the chop: for a while the sea is confused)
  public final double[] ph = new double[9];
  public double dirChop = 1, dirSwell = 1, seaSm = 1, rogueOff;
  public Water() { for (int i = 0; i < ph.length; i++) ph[i] = Rng.random() * 3000; rogueOff = Rng.random() * 80; }
  /** one step of the sea's own clock: windDir +1 blows to the right, windSpeed ~0.8 in a fresh breeze */
  public void advance(double dt, double windDir, double windSpeed) {
    dirChop += (windDir - dirChop) * Math.min(1, dt / 6); dirSwell += (windDir - dirSwell) * Math.min(1, dt / 35);
    double ws = 0.6 + 0.4 * Math.min(1.5, windSpeed / 0.8); seaSm += (Math.max(0.65, Math.min(1.4, 0.7 + 0.35 * windSpeed)) - seaSm) * Math.min(1, dt / 20);
    ph[0] += 60 * dirSwell * ws * dt; ph[1] += 100 * dirChop * ws * dt; ph[2] += 95 * dirSwell * ws * dt; ph[3] -= 70 * dirSwell * dt; ph[4] += 160 * dirChop * ws * dt; ph[5] += 130 * dirSwell * dt; ph[6] += 28 * dirSwell * dt; ph[7] += 150 * dirChop * ws * dt; ph[8] -= 95 * dirChop * dt; }
  static double sn(double x, double ph, double len) { return Math.sin(((x - ph) * 2 * Math.PI) / len); }
  public double baseWave(double x) {
    double y = SEA + WAVES[0][0] * waveK * sn(x, ph[0], WAVES[0][1]) + WAVES[1][0] * waveK * sn(x, ph[1], WAVES[1][1]);
    if (waveK > 1.1) { double e = waveK - 1.1; y += e * 7 * sn(x, ph[6], 1100) + Math.min(e, 1.5) * 4.5 * sn(x, ph[7], 210) + Math.min(e, 1.5) * 2.5 * sn(x, ph[8], 130); }     // a long swell and a short chop in a storm
    if (waveK > 1.3) y += storm(x);
    return y; }
  /** the open-ocean part of a heavy storm: long swells as tall as a hull, a cross sea, steep chop and rogue waves that rise out of the group */
  public double storm(double x) {
    double e = Math.min((waveK - 1.3) / 1.5, 1.4);                // 0 at the edge of a storm, .9 in the worst weather chart level, up to 1.4 on the roughness slider
    double a = e * (0.65 + 0.35 * e) * seaSm;
    double sw = sn(x, ph[2], 2300) ;
    double y = a * 150 * Math.sin(((x - ph[2]) * 2 * Math.PI) / 2300 + 0.9 * Math.sin(t * 0.07)) + a * 85 * sn(x, ph[3], 1450) + a * 45 * sn(x, ph[4], 760);
    y -= a * 22 * Math.max(0, sw);
    if (e > 0.5) { double g = Math.min(1.3, (e - 0.5) / 0.5);
      double per = 24000, u = ((x - ph[5]) % per + per) % per - per / 2, env = Math.pow(Math.max(0, Math.sin((t + rogueOff) * 2 * Math.PI / 80)), 2);
      y -= g * env * 230 * Math.exp(-(u * u) / (2 * 520.0 * 520.0)) - g * env * 90 * Math.exp(-((u - 900) * (u - 900)) / (2 * 380.0 * 380.0)); }   // the crest, with a hole in front of it (in front = the way it travels)
    return y; }
  // a per-frame cache of the wave sum on a 4 px lattice (the aim lines ask for thousands of heights a frame; the waves are smooth, so a linear blend is exact to a few hundredths of a pixel)
  final double[] fv = new double[8192]; final long[] fk = new long[8192]; double fT = Double.NaN;
  double node(long k) { int s = (int) (k & 8191); if (fk[s] != k) { fk[s] = k; fv[s] = baseWave(k * 4.0); } return fv[s]; }
  public double baseWaveFast(double x) { if (fT != t) { Arrays.fill(fk, Long.MIN_VALUE); fT = t; } double u = x / 4; long k = (long) Math.floor(u); double f = u - k; return node(k) * (1 - f) + node(k + 1) * f; }
  /** surfaceY for drawing aids (aim lines): not for the physics */
  public double surfaceYFast(double x) { double kf = x / COL_W - 0.5; int i = (int) Math.floor(kf); double f = kf - i; return baseWaveFast(x) + dispFast(i) * (1 - f) + dispFast(i + 1) * f; }
  // the displacement read for drawing aids: cached until the columns are touched again (every writer goes through colAt)
  final double[] dvf = new double[4096]; final int[] dkf = new int[4096]; int cver, dver = -1;
  double dispFast(int k) { if (dver != cver) { Arrays.fill(dkf, Integer.MIN_VALUE); dver = cver; } int s = k & 4095; if (dkf[s] != k) { dkf[s] = k; dvf[s] = dispAt(k); } return dvf[s]; }
  double[] colAt(int k) { cver++; double[] c = wd.get(k); if (c == null) { c = new double[2]; wd.put(k, c); } return c; }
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
