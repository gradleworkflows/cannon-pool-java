package cp.audio;

import java.util.*;

/** Every sound of the game is made here from noise, sines and filters (no sample files): short one-shots and seamless loops, mono, 44.1 kHz, peak <= 1.
 *  Deterministic: the same seed gives the same samples, so the tests can check them. */
public final class Synth {
  private Synth() {}
  public static final int SR = 44100;
  /** xorshift white noise in -1..1 */
  static final class Nz { long s; Nz(long seed) { s = seed * 0x9E3779B97F4A7C15L + 0x1234567L; if (s == 0) s = 1; } double next() { s ^= s << 13; s ^= s >>> 7; s ^= s << 17; return (s >>> 11) * (2.0 / (1L << 53)) - 1; } }
  static int N(double sec) { return (int) Math.round(sec * SR); }
  /** one-pole low pass */
  static float[] lp(float[] x, double fc) { double a = 1 - Math.exp(-2 * Math.PI * fc / SR), y = 0; float[] o = new float[x.length]; for (int i = 0; i < x.length; i++) { y += a * (x[i] - y); o[i] = (float) y; } return o; }
  static float[] hp(float[] x, double fc) { float[] l = lp(x, fc); float[] o = new float[x.length]; for (int i = 0; i < x.length; i++) o[i] = x[i] - l[i]; return o; }
  static float[] band(float[] x, double lo, double hi) { return lp(hp(x, lo), hi); }
  /** a low pass whose cutoff glides from f0 to f1 over the buffer (swings, booms, creaks) */
  static float[] lpSweep(float[] x, double f0, double f1) { double y = 0; float[] o = new float[x.length]; for (int i = 0; i < x.length; i++) { double f = f0 + (f1 - f0) * i / (double) x.length, a = 1 - Math.exp(-2 * Math.PI * f / SR); y += a * (x[i] - y); o[i] = (float) y; } return o; }
  static float[] noise(int n, long seed) { Nz z = new Nz(seed); float[] o = new float[n]; for (int i = 0; i < n; i++) o[i] = (float) z.next(); return o; }
  static float[] mix(float[]... a) { int n = 0; for (float[] x : a) n = Math.max(n, x.length); float[] o = new float[n]; for (float[] x : a) for (int i = 0; i < x.length; i++) o[i] += x[i]; return o; }
  static void mulEnv(float[] x, double att, double dec) { int n = x.length; for (int i = 0; i < n; i++) { double t = i / (double) SR; x[i] *= (float) (Math.min(1, t / Math.max(1e-4, att)) * Math.exp(-t / dec)); } }
  static void gain(float[] x, double g) { for (int i = 0; i < x.length; i++) x[i] *= (float) g; }
  static float[] norm(float[] x, double peak) { double m = 1e-9; for (float v : x) m = Math.max(m, Math.abs(v)); gain(x, peak / m); return x; }
  /** a loop that joins its own end to its start: the last `fade` seconds are cross-faded into the first */
  static float[] seamless(float[] x, double fade) { int f = N(fade), n = x.length - f; float[] o = new float[n]; for (int i = 0; i < n; i++) o[i] = x[i]; for (int i = 0; i < f; i++) { double t = i / (double) f; o[i] = (float) (x[i] * Math.sin(t * Math.PI / 2) + x[n + i] * Math.cos(t * Math.PI / 2)); } return o; }
  static float[] sine(int n, double f0, double f1, double ph) { float[] o = new float[n]; double p = ph; for (int i = 0; i < n; i++) { double f = f0 + (f1 - f0) * i / (double) n; p += 2 * Math.PI * f / SR; o[i] = (float) Math.sin(p); } return o; }

  public static Map<String, float[]> bank() {
    Map<String, float[]> b = new LinkedHashMap<>();
    // ---- ambience (loops)
    { int n = N(14); float[] w = lp(noise(n, 1), 520), sw = new float[n]; for (int i = 0; i < n; i++) { double t = i / (double) SR; double swell = 0.5 + 0.5 * Math.sin(2 * Math.PI * t / 7.0 + 1) * Math.sin(2 * Math.PI * t / 4.67); sw[i] = (float) (w[i] * (0.25 + 0.75 * swell * swell)); }
      float[] hiss = hp(lp(noise(n, 2), 3200), 900); for (int i = 0; i < n; i++) { double t = i / (double) SR, crest = Math.max(0, Math.sin(2 * Math.PI * t / 7.0 + 1.9)); sw[i] += (float) (hiss[i] * 0.25 * crest * crest); }       // the crest breaking: a hiss on top of the swell
      b.put("waves", norm(seamless(sw, 2), 0.9)); }
    { int n = N(12); float[] w = lp(noise(n, 3), 380), o = new float[n]; for (int i = 0; i < n; i++) { double t = i / (double) SR; o[i] = (float) (w[i] * (0.4 + 0.6 * (0.5 + 0.5 * Math.sin(2 * Math.PI * t / 5.1) * Math.sin(2 * Math.PI * t / 3.3 + 2)))); } b.put("wind", norm(seamless(o, 2), 0.8)); }
    { int n = N(10); float[] r = hp(lp(noise(n, 4), 9000), 1800); float[] d = lp(noise(n, 5), 300); b.put("rain", norm(seamless(mix(r, d), 2), 0.8)); }
    { int n = N(12); float[] o = new float[n]; Nz z = new Nz(6); float[] a = band(noise(n, 7), 300, 900), c = band(noise(n, 8), 1100, 2600); double ph = 0; for (int i = 0; i < n; i++) { double t = i / (double) SR; ph += (4.2 + 1.3 * Math.sin(t * 0.7)) / SR; double syl = Math.max(0, Math.sin(2 * Math.PI * ph)) * (0.6 + 0.4 * Math.sin(t * 1.9)); o[i] = (float) ((a[i] * 1.0 + c[i] * 0.45) * syl * syl); } b.put("murmur", norm(seamless(o, 2), 0.7)); }
    // ---- steps
    for (int v = 0; v < 3; v++) { float[] c = band(noise(N(0.09), 10 + v), 1200 + 200 * v, 4200); mulEnv(c, 0.001, 0.016); float[] t = sine(N(0.09), 120 - 10 * v, 70, 0); mulEnv(t, 0.001, 0.025); gain(t, 0.55); b.put("step_cobble" + v, norm(mix(c, t), 0.8)); }
    for (int v = 0; v < 3; v++) { float[] c = lp(noise(N(0.14), 20 + v), 1500 + 300 * v); mulEnv(c, 0.006, 0.04); float[] t = sine(N(0.14), 90, 55, 0); mulEnv(t, 0.003, 0.04); gain(t, 0.4); b.put("step_dirt" + v, norm(mix(c, t), 0.7)); }
    for (int v = 0; v < 2; v++) { float[] k = sine(N(0.18), 190 - 25 * v, 120, 0); mulEnv(k, 0.001, 0.05); float[] c = band(noise(N(0.18), 30 + v), 400, 2500); mulEnv(c, 0.001, 0.03); gain(c, 0.6); b.put("step_wood" + v, norm(mix(k, c), 0.8)); }
    // ---- water
    for (int v = 0; v < 3; v++) { int n = N(0.5); float[] s = band(noise(n, 40 + v), 500, 3800); mulEnv(s, 0.004, 0.09); float[] bub = new float[n]; Nz z = new Nz(50 + v); for (int k = 0; k < 5; k++) { int at = N(0.01 + 0.07 * (z.next() * 0.5 + 0.5) + 0.02 * k); double f0 = 500 + 700 * (z.next() * 0.5 + 0.5); float[] bs = sine(N(0.07), f0, f0 * 1.6, 0); mulEnv(bs, 0.002, 0.02); for (int i = 0; i < bs.length && at + i < n; i++) bub[at + i] += bs[i] * 0.3f; } b.put("step_splash" + v, norm(mix(s, bub), 0.75)); }
    { int n = N(1.2); float[] s = lpSweep(noise(n, 60), 5200, 700); mulEnv(s, 0.004, 0.22); float[] th = sine(N(0.4), 110, 50, 0); mulEnv(th, 0.003, 0.09); gain(th, 0.5); float[] bub = new float[n]; Nz z = new Nz(61); for (int k = 0; k < 12; k++) { int at = N(0.05 + 0.6 * (z.next() * 0.5 + 0.5) + 0.05 * k); double f0 = 300 + 800 * (z.next() * 0.5 + 0.5); float[] bs = sine(N(0.09), f0, f0 * 1.5, 0); mulEnv(bs, 0.002, 0.03); for (int i = 0; i < bs.length && at + i < n; i++) bub[at + i] += bs[i] * 0.18f; } b.put("splash_big", norm(mix(s, th, bub), 0.85)); }
    // ---- steel and flesh
    { int n = N(0.32); float[] s = noise(n, 70); float[] hi = lpSweep(hp(s, 700), 900, 4200); for (int i = 0; i < n; i++) { double t = i / (double) n; hi[i] *= (float) Math.sin(Math.PI * Math.pow(t, 0.7)); } b.put("swing", norm(hi, 0.7)); }
    { int n = N(0.9); float[] o = new float[n]; double[] f = { 1180, 1770, 2430, 3310, 4450 }, g = { 1, 0.7, 0.5, 0.35, 0.25 }, d = { 0.32, 0.22, 0.16, 0.11, 0.08 }; for (int k = 0; k < f.length; k++) { float[] s = sine(n, f[k], f[k] * 0.998, k); mulEnv(s, 0.0008, d[k]); gain(s, g[k]); for (int i = 0; i < n; i++) o[i] += s[i]; } float[] c = hp(noise(N(0.05), 71), 2500); mulEnv(c, 0.0005, 0.008); b.put("clash", norm(mix(o, c), 0.8)); }
    { float[] a = lp(noise(N(0.22), 72), 700); mulEnv(a, 0.002, 0.05); float[] t = sine(N(0.22), 95, 48, 0); mulEnv(t, 0.002, 0.07); b.put("hit", norm(mix(a, t), 0.85)); }
    { float[] a = lp(noise(N(0.3), 73), 420); mulEnv(a, 0.004, 0.09); float[] t = sine(N(0.3), 70, 38, 0); mulEnv(t, 0.002, 0.1); b.put("thud", norm(mix(a, t), 0.85)); }
    // ---- doors
    { int n = N(1.1); float[] o = new float[n]; double p = 0; float[] nz = noise(n, 80); for (int i = 0; i < n; i++) { double t = i / (double) n, f = 110 + 55 * Math.sin(Math.PI * t) + 9 * Math.sin(t * 60); p += f / SR; double saw = 2 * (p - Math.floor(p + 0.5)); o[i] = (float) (saw * Math.sin(Math.PI * t) * (0.7 + 0.3 * nz[i])); } float[] f1 = band(o, 300, 1700); b.put("door_open", norm(mix(f1, band(o, 120, 300)), 0.6)); }
    { int n = N(0.45); float[] t = sine(n, 95, 52, 0); mulEnv(t, 0.002, 0.08); float[] c = lp(noise(n, 81), 1800); mulEnv(c, 0.001, 0.025); b.put("door_close", norm(mix(t, c), 0.85)); }
    // ---- birds
    for (int v = 0; v < 2; v++) { int n = N(0.95); float[] o = new float[n]; double p = 0; for (int i = 0; i < n; i++) { double t = i / (double) SR, seg = t < 0.32 ? t / 0.32 : t < 0.5 ? 1.2 : (t - 0.5) / 0.45, f = (v == 0 ? 2100 : 1800) * (t < 0.32 ? 0.85 + 0.35 * seg : t < 0.5 ? 0.0 : 1.05 - 0.35 * seg) + 60 * Math.sin(t * 38); if (t >= 0.32 && t < 0.5) { o[i] = 0; continue; } p += f / SR; double env = Math.sin(Math.PI * (t < 0.32 ? t / 0.32 : (t - 0.5) / 0.45)); o[i] = (float) ((Math.sin(2 * Math.PI * p) + 0.35 * Math.sin(4 * Math.PI * p)) * env * env); } b.put("gull" + v, norm(o, 0.5)); }
    // ---- guns and ships
    { int n = N(2.4); float[] s = lpSweep(noise(n, 90), 1800, 90); mulEnv(s, 0.002, 0.55); float[] t = sine(N(1.2), 62, 28, 0); mulEnv(t, 0.002, 0.26); gain(t, 0.9); float[] c = hp(noise(N(0.12), 91), 1500); mulEnv(c, 0.0005, 0.02); float[] tail = lp(noise(n, 92), 240); mulEnv(tail, 0.1, 0.9); gain(tail, 0.35); b.put("boom", norm(mix(s, t, c, tail), 0.95)); }
    { int n = N(2.2); float[] s = lpSweep(noise(n, 93), 420, 70); mulEnv(s, 0.03, 0.8); float[] t = sine(N(1.4), 48, 26, 0); mulEnv(t, 0.02, 0.35); b.put("boom_far", norm(mix(s, t), 0.8)); }
    { int n = N(0.6); float[] c = band(noise(n, 94), 300, 2500); mulEnv(c, 0.001, 0.07); float[] t = sine(n, 140, 60, 0); mulEnv(t, 0.001, 0.07); float[] sp = hp(noise(n, 95), 3000); mulEnv(sp, 0.002, 0.03); gain(sp, 0.5); b.put("crack", norm(mix(c, t, sp), 0.85)); }
    { float[] c = band(noise(N(0.05), 96), 1500, 5000); mulEnv(c, 0.0005, 0.01); float[] t = sine(N(0.05), 900, 600, 0); mulEnv(t, 0.0005, 0.01); gain(t, 0.3); b.put("click", norm(mix(c, t), 0.5)); }
    SynthShip.into(b);
    return b;
  }
}
