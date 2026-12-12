package cp.audio;

import java.util.*;
import static cp.audio.Synth.*;

/** The sounds of a ship being broken. Wood is not a bell: it has no clean pitch. A break is noise, not tones: sharp clicks of fibres letting go, dull knocks of the body, in clusters,
 *  with a creak made of stick-slip pulses through a few sharp resonances. Nothing here uses a fixed harmonic series, which is what made the first version sound like a xylophone. */
final class SynthShip {
  private SynthShip() {}
  static double u(Nz z) { return z.next() * 0.5 + 0.5; }
  /** one grain: a burst of noise, low-passed at cut Hz, decaying with time constant tau seconds */
  static void grain(float[] o, int at, double amp, double cut, double tau, Nz z) {
    if (at < 0 || at >= o.length) return; int n = Math.min(o.length - at, N(tau * 5 + 0.001)); double a = 1 - Math.exp(-2 * Math.PI * cut / SR), y = 0, y2 = 0;
    for (int i = 0; i < n; i++) { double t = i / (double) SR; y += a * (z.next() - y); y2 += a * (y - y2); double e = Math.min(1, i / 12.0) * Math.exp(-t / tau); o[at + i] += (float) ((y * 0.6 + y2 * 0.4 * 2) * amp * e * 2.2); }
  }
  /** a single break of size s (0 splinter .. 1 beam): a bright click, a dull knock of the body, and fibre pops trailing after */
  static void snap(float[] o, int at, double amp, double s, Nz z) {
    grain(o, at, amp, 5200 - 3200 * s, 0.0012 + 0.001 * s, z);
    grain(o, at + 4, amp * 0.9, 1500 - 1000 * s, 0.006 + 0.03 * s, z);
    grain(o, at + 6, amp * 0.8 * s, 260 - 80 * s, 0.03 + 0.08 * s, z);
    int pops = 2 + (int) (6 * s); for (int k = 0; k < pops; k++) { double t = 0.004 + 0.05 * Math.pow(u(z), 1.5) * (1 + 2 * s); grain(o, at + N(t), amp * (0.15 + 0.4 * u(z)) * (1 - t * 3), 1800 + 3000 * u(z) - 1500 * s, 0.001 + 0.003 * u(z), z); }
  }
  /** wood being torn: grains in clusters (a fibre bundle going is several clicks together), density following the shape p (<1 front-loaded, >1 building) */
  static void crunch(float[] o, double t0, double t1, int clusters, double amp, double dark, double p, long seed) {
    Nz z = new Nz(seed); for (int k = 0; k < clusters; k++) {
      double t = t0 + (t1 - t0) * Math.pow(u(z), p), big = Math.pow(u(z), 2.5), a = amp * (0.1 + 0.9 * big); int m = 2 + (int) (u(z) * 5);
      for (int j = 0; j < m; j++) { double tt = t + j * 0.0015 * (0.5 + u(z)); grain(o, N(tt), a * (1 - j / (double) (m + 1)), (1200 + 3800 * u(z)) * dark, 0.0008 + 0.004 * u(z) + 0.012 * big, z); }
      if (big > 0.55) grain(o, N(t) + 8, a * 0.7, 380 * dark, 0.015 + 0.03 * big, z);
    }
  }
  /** second-order band-pass: a sharp resonance */
  static float[] reso(float[] x, double f, double q) {
    double w = 2 * Math.PI * f / SR, al = Math.sin(w) / (2 * q), a0 = 1 + al, a1 = -2 * Math.cos(w) / a0, a2 = (1 - al) / a0, b0 = al / a0; float[] o = new float[x.length]; double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
    for (int i = 0; i < x.length; i++) { double xi = x[i], y = b0 * (xi - x2) - a1 * y1 - a2 * y2; x2 = x1; x1 = xi; y2 = y1; y1 = y; o[i] = (float) y; } return o;
  }
  /** the creak of straining timber: stick-slip pulses (rate f0->f1 Hz, jittering) rung through sharp resonances, with the grip letting go and catching again */
  static float[] creak(int n, double f0, double f1, double fr, long seed) {
    Nz z = new Nz(seed); float[] raw = new float[n]; double ph = 0, jit = 0, gate = 1, gt = 0; int hold = 0;
    for (int i = 0; i < n; i++) {
      double t = i / (double) n; jit += (z.next() * 0.0008 - jit * 0.0004); if (hold-- <= 0) { gt = u(z) < 0.2 ? 0.05 : 0.6 + 0.4 * u(z); hold = N(0.03 + 0.18 * u(z)); } gate += (gt - gate) * 0.002;
      double f = (f0 + (f1 - f0) * t) * (1 + jit * 30); ph += f / SR; if (ph >= 1) { ph -= 1; raw[i] = (float) (gate * (0.5 + 0.5 * u(z))); }
    }
    float[] a = reso(raw, fr, 16), b = reso(raw, fr * 1.7, 13), c = reso(raw, fr * 2.9, 11), o = new float[n]; float[] h = hp(noise(n, seed + 99), 1500);
    for (int i = 0; i < n; i++) o[i] = a[i] + 0.7f * b[i] + 0.4f * c[i] + 0.002f * h[i] * (float) gate;
    return o;
  }
  /** a heavy dull impact with no pitch: a low-passed noise body that dies fast, a click on top, and loose bits rattling afterwards */
  static float[] knock(double sec, double cut, double tau, double rattle, long seed) {
    int n = N(sec); float[] o = new float[n]; Nz z = new Nz(seed); grain(o, 0, 1.0, cut, tau, z); grain(o, 0, 0.7, cut * 3, tau * 0.25, z); grain(o, 0, 0.5, cut * 8, 0.0015, z);
    int r = (int) (rattle * 14); for (int k = 0; k < r; k++) { double t = 0.03 + (sec * 0.7) * Math.pow(u(z), 1.4); grain(o, N(t), 0.25 * rattle * Math.exp(-t * 3) * (0.3 + u(z)), 500 + 1800 * u(z), 0.002 + 0.01 * u(z), z); }
    return o;
  }
  static float[] env(float[] x, double[][] pts) { for (int i = 0; i < x.length; i++) { double t = i / (double) SR, g = 0; for (int k = 0; k + 1 < pts.length; k++) if (t >= pts[k][0] && t <= pts[k + 1][0]) g = pts[k][1] + (pts[k + 1][1] - pts[k][1]) * (t - pts[k][0]) / Math.max(1e-9, pts[k + 1][0] - pts[k][0]); x[i] *= (float) g; } return x; }

  /** canvas tearing: fibres letting go as a fast, irregular zipper of low noise bursts (rate r0->r1 Hz), a few heavy tears, and a dull flutter of the cloth under it */
  static float[] canvas(int n, double r0, double r1, double heavy, long seed) {
    Nz z = new Nz(seed); float[] o = new float[n]; double ph = 0; for (int i = 0; i < n; i++) { double t = i / (double) n; ph += (r0 + (r1 - r0) * t) * (1 + 0.35 * z.next()) / SR;
      if (ph >= 1) { ph -= 1; double a = Math.pow(u(z), 2.2) * (0.3 + heavy * 0.7) + 0.08; double e = Math.sin(Math.PI * Math.min(1, t * 1.15)) ; grain(o, i, a * (0.4 + 0.6 * e), 700 + 1500 * u(z), 0.0015 + 0.004 * u(z), z); } }
    float[] fl = lp(noise(n, seed + 7), 220); float[] low = lp(o, 600); for (int i = 0; i < n; i++) { double t = i / (double) n; double e = Math.sin(Math.PI * Math.min(1, t * 1.15)); o[i] = o[i] * 0.8f + low[i] * 0.6f + fl[i] * (float) (e * (0.5 + 0.5 * Math.sin(i / (double) SR * 2 * Math.PI * 8)) * 0.6); }
    return band(o, 120, 3200);
  }

  /** a gun / explosion: a saturated blast, a heavy noise rumble underneath (no tone, so no drum), a spray of debris crackle, and many echoes rolling back, thinning and darkening */
  static float[] gun(double sec, double dark, double rumble, double echo, long seed) {
    int n = N(sec); float[] o = new float[n]; Nz z = new Nz(seed);
    for (int k = 0; k < 3; k++) grain(o, k * 20, 1.0, 5200 * dark, 0.03 + 0.02 * k, z);
    grain(o, 0, 1.2, 900 * dark, 0.09, z); grain(o, 0, 0.8, 10000 * dark, 0.002, z);
    float[] rb = lp(noise(n, seed + 3), 150); mulEnv(rb, 0.006, 0.25 * (0.5 + rumble)); float[] rm = lp(noise(n, seed + 4), 520 * dark); mulEnv(rm, 0.01, 0.35 * (0.5 + rumble));
    for (int i = 0; i < n; i++) o[i] += (float) (rb[i] * 5.0 * rumble + rm[i] * 1.6 * rumble);
    int deb = (int) (50 * rumble); for (int k = 0; k < deb; k++) { double t = 0.04 + 0.6 * Math.pow(u(z), 1.5) * sec / 1.8; grain(o, N(t), 0.22 * Math.exp(-t * 2.2) * (0.3 + u(z)), 600 + 2500 * u(z), 0.002 + 0.01 * u(z), z); }
    float[] body = new float[n]; System.arraycopy(o, 0, body, 0, Math.min(n, N(0.4))); body = lp(body, 700);
    for (int k = 0; k < 28; k++) { double d = 0.06 + 1.0 * Math.pow(u(z), 1.1) * (sec / 1.8), a = echo * 0.55 * Math.exp(-d * 1.9) * (0.4 + 0.6 * u(z)); int at = N(d); float[] sm = lp(body, 600 - 300 * Math.min(1, d)); for (int i = 0; i < sm.length && at + i < n; i++) o[at + i] += sm[i] * (float) a; }
    for (int i = 0; i < n; i++) o[i] = (float) Math.tanh(o[i] * 1.8);
    return o;
  }
  /** steel meeting steel: a bright noise click, a dull thunk of the blades, and a crowd of high, short, non-harmonic rings (so it is a shing, never a note) */
  static float[] clang(double base, double ring, long seed) {
    int n = N(0.45); float[] o = new float[n]; Nz z = new Nz(seed); grain(o, 0, 1.0, 9000, 0.006, z); grain(o, 0, 0.7, 3500, 0.02 * ring, z); grain(o, 0, 0.5, 700, 0.012, z);
    for (int k = 0; k < 16; k++) { double f = (2300 + 7000 * Math.pow(u(z), 0.8)) * base / 1050.0; double dk = (0.012 + 0.07 * u(z)) * ring * (f < 5000 ? 1.3 : 0.8); float[] m = sine(n, f, f, u(z) * 6); mulEnv(m, 0.0003, dk); float a = (float) (0.06 + 0.12 * u(z)); for (int i = 0; i < n; i++) o[i] += m[i] * a; }
    float[] sc = band(noise(N(0.1), seed + 5), 3000, 9000); mulEnv(sc, 0.003, 0.025); for (int i = 0; i < sc.length; i++) o[N(0.01) + i] += sc[i] * 0.4f;
    return o;
  }

  /** water taking something: a bright rush of noise that darkens, a dull displaced-water whump, a second wash as it falls back, and sparse droplet ticks. No tones, so no bubbles. size 0..1 */
  static float[] splash(double sec, double size, long seed) {
    int n = N(sec); Nz z = new Nz(seed); float[] o = new float[n];
    float[] rush = lpSweep(hp(noise(n, seed + 1), 600), 7000 - 3500 * size, 900); float[] sh = lp(noise(n, seed + 2), 30);
    for (int i = 0; i < n; i++) { double t = i / (double) SR; double e = Math.min(1, t / (0.003 + 0.012 * (1 - size))) * Math.exp(-t / (0.09 + 0.26 * size)); double m = 0.7 + 0.6 * sh[i] * 8; o[i] += (float) (rush[i] * e * Math.max(0.2, m) * 1.4); }
    float[] wh = lp(noise(n, seed + 3), 240 - 90 * size); for (int i = 0; i < n; i++) { double t = i / (double) SR; o[i] += (float) (wh[i] * Math.min(1, t / 0.01) * Math.exp(-t / (0.06 + 0.25 * size)) * (size < 0.3 ? 0.15 : 1.5 + 3 * size)); }
    { float[] gu = lpSweep(band(noise(n, seed + 6), 250, 3000), 2200 - 900 * size, 350); for (int i = 0; i < n; i++) { double t = i / (double) SR; o[i] += (float) (gu[i] * Math.min(1, t / 0.008) * Math.exp(-t / (0.05 + 0.1 * size)) * 1.6); } }
    if (size > 0.25) { float[] back = lpSweep(hp(noise(n, seed + 4), 500), 4500, 700); double t0 = 0.25 + 0.5 * size; for (int i = 0; i < n; i++) { double t = i / (double) SR - t0; if (t > 0) o[i] += (float) (back[i] * Math.min(1, t / 0.08) * Math.exp(-t / (0.12 + 0.25 * size)) * (0.35 + 0.25 * size)); } }
    int drops = (int) (5 + 40 * size); for (int k = 0; k < drops; k++) { double t = 0.04 + (sec * 0.8) * Math.pow(u(z), 1.4); grain(o, N(t), 0.12 * Math.exp(-t * 1.3) * (0.4 + u(z)), 3500 + 3500 * u(z), 0.0007 + 0.0015 * u(z), z); }
    return o;
  }

  /** one gull call mixed into o at time t0: a raspy, harmonic-rich cry whose pitch climbs steeply then falls ("kee-yow"), roughened by a fast amplitude flutter and a little breath noise */
  static void gullCall(float[] o, double t0, double dur, double base, double rise, double amp, Nz z) {
    int at = N(t0), n = N(dur); double ph = 0, jit = 0, fl = z.next() * 6;
    for (int i = 0; i < n && at + i < o.length; i++) {
      double u = i / (double) n; jit += (z.next() * 0.02 - jit * 0.004);
      double f = base * (0.8 + rise * Math.sin(Math.PI * Math.pow(u, 0.55)) - 0.28 * u) * (1 + 0.06 * jit * 10); ph += 2 * Math.PI * f / SR;
      double v = 0; for (int h = 1; h <= 22; h++) { double fh = f * h, w = Math.exp(-Math.pow((fh - 1900) / 1700, 2)); if (fh > 8000) break; v += Math.sin(ph * h) * w / Math.pow(h, 0.55); }
      double rough = 1 - 0.55 * (0.5 + 0.5 * Math.sin(i * 2 * Math.PI * 48 / SR + fl)), env = Math.min(1, i / (0.025 * SR)) * Math.min(1, (n - i) / (0.06 * SR)) * (0.75 + 0.25 * Math.sin(Math.PI * u));
      o[at + i] += (float) ((v * 0.28 + z.next() * 0.3) * rough * env * amp);
    }
  }

  /** a real recording shipped in res/audio (8-bit mu-law WAV, any rate), decoded and resampled to 44.1 kHz; null if it is not there */
  static float[] recording(String name, double peak) {
    try (java.io.InputStream in = SynthShip.class.getResourceAsStream("/audio/" + name)) {
      if (in == null) return null; byte[] d = in.readAllBytes(); java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(d).order(java.nio.ByteOrder.LITTLE_ENDIAN); int p = 12, rate = 16000, tag = 7; float[] x = null;
      while (p + 8 <= d.length) { String id = new String(d, p, 4); int sz = bb.getInt(p + 4);
        if (id.equals("fmt ")) { tag = bb.getShort(p + 8); rate = bb.getInt(p + 12); }
        else if (id.equals("data")) { sz = Math.min(sz, d.length - p - 8); x = new float[sz]; for (int i = 0; i < sz; i++) { int u8 = ~d[p + 8 + i] & 0xFF, sg = u8 & 0x80, ex = (u8 >> 4) & 7, mt = u8 & 15; int v = ((mt << 3) + 0x84 << ex) - 0x84; x[i] = (sg != 0 ? -v : v) / 32768f; } if (tag == 1) { x = new float[sz / 2]; for (int i = 0; i < x.length; i++) x[i] = bb.getShort(p + 8 + 2 * i) / 32768f; } break; }
        p += 8 + sz + (sz & 1); }
      if (x == null) return null; int m = (int) (x.length * (double) SR / rate); float[] o = new float[m]; for (int i = 0; i < m; i++) { double q = i * (double) rate / SR; int k = (int) q; double f = q - k; float a = x[Math.min(k, x.length - 1)], c = x[Math.min(k + 1, x.length - 1)]; o[i] = (float) (a + (c - a) * f); }
      return norm(o, peak);
    } catch (Exception e) { return null; }
  }

  /** a cast bell struck at sample `at`: the partials of a bell are not harmonic (hum, prime, minor third, fifth, nominal, ...) and each pair is slightly detuned so it shimmers; the clapper adds a short click */
  static void bell(float[] o, int at, double f0, double amp, Nz z) {
    double[] r = { 0.5, 1, 1.19, 1.5, 2.0, 2.52, 2.98, 4.15, 5.4 }, g = { 0.45, 1, 0.75, 0.45, 0.55, 0.3, 0.22, 0.14, 0.08 }, d = { 2.2, 1.7, 1.2, 0.9, 0.75, 0.45, 0.3, 0.2, 0.12 };
    for (int k = 0; k < r.length; k++) for (int w = 0; w < 2; w++) { double f = f0 * r[k] * (w == 0 ? 0.9985 : 1.0015); int n = Math.min(o.length - at, N(d[k] * 4.5)); if (n <= 0) continue; double ph = z.next() * 3;
      for (int i = 0; i < n; i++) { double t = i / (double) SR; o[at + i] += (float) (Math.sin(ph + 2 * Math.PI * f * t) * g[k] * 0.5 * amp * Math.min(1, t / 0.0006) * Math.exp(-t / d[k])); } }
    grain(o, at, amp * 0.5, 4500, 0.004, z); grain(o, at, amp * 0.3, 1200, 0.015, z);
  }

  /** a cracked, burnt bell: the same non-harmonic partials but each pair pulled well apart (it beats and rattles), short ringing, a dull buzz from the split */
  static void cracked(float[] o, int at, double f0, double amp, Nz z) {
    double[] r = { 0.5, 1, 1.19, 1.5, 2.0, 2.52, 2.98, 4.15 }, g = { 0.5, 1, 0.7, 0.4, 0.45, 0.25, 0.18, 0.1 }, d = { 0.9, 0.7, 0.5, 0.4, 0.3, 0.2, 0.14, 0.09 };
    for (int k = 0; k < r.length; k++) for (int w = 0; w < 2; w++) { double f = f0 * r[k] * (w == 0 ? 0.972 : 1.021); int n = Math.min(o.length - at, N(d[k] * 4.5)); if (n <= 0) continue; double ph = z.next() * 3;
      for (int i = 0; i < n; i++) { double t = i / (double) SR; o[at + i] += (float) (Math.sin(ph + 2 * Math.PI * f * t) * g[k] * 0.5 * amp * Math.min(1, t / 0.0008) * Math.exp(-t / d[k])); } }
    grain(o, at, amp * 0.45, 2600, 0.006, z); grain(o, at, amp * 0.35, 700, 0.05, z);
  }

  /** a run of strikes: times in seconds, each with an amplitude, on a bell of fundamental f0 */
  static float[] bellSeq(double f0, double[] times, double[] amps, double tail, long seed) {
    double last = 0; for (double t : times) last = Math.max(last, t); float[] o = new float[N(last + tail)]; Nz z = new Nz(seed);
    for (int i = 0; i < times.length; i++) bell(o, N(times[i]), f0 * (1 + 0.004 * z.next()), amps[i], z); return o;
  }
  static double[] seq(int n, double t0, double dt) { double[] a = new double[n]; for (int i = 0; i < n; i++) a[i] = t0 + dt * i; return a; }
  static double[] flat(int n, double a) { double[] r = new double[n]; java.util.Arrays.fill(r, a); return r; }

  static void into(Map<String, float[]> b) {
    // ---- guns, steel
    b.put("boom", norm(gun(2.6, 1.0, 1.0, 1.0, 600), 0.95)); b.put("boom_far", norm(gun(2.6, 0.4, 0.8, 1.3, 601), 0.75));
    { float[] o = gun(0.8, 1.0, 0.25, 0.5, 602); b.put("crack", norm(o, 0.85)); }
    for (int v = 0; v < 3; v++) b.put("clash" + v, norm(clang(1050 + 260 * v, 1.0 + 0.3 * v, 610 + v), 0.6)); b.remove("clash");
    { int n = N(0.22); float[] a = band(noise(n, 70), 450, 1700); for (int i = 0; i < n; i++) { double t = i / (double) n; a[i] *= (float) Math.pow(Math.sin(Math.PI * t), 2); } b.put("swing", norm(a, 0.16)); }
    // ---- single breaks of three sizes: a splinter, a plank, a beam
    for (int v = 0; v < 3; v++) { float[] o = new float[N(0.5)]; snap(o, 8, 1, 0.1 + 0.05 * v, new Nz(300 + v)); b.put("wood_snap_s" + v, norm(o, 0.8)); }
    for (int v = 0; v < 3; v++) { float[] o = new float[N(0.8)]; Nz z = new Nz(310 + v); snap(o, 8, 1, 0.45 + 0.1 * v, z); snap(o, N(0.02 + 0.02 * v), 0.4, 0.25, z); b.put("wood_snap_m" + v, norm(o, 0.9)); }
    for (int v = 0; v < 2; v++) { float[] o = new float[N(1.3)]; Nz z = new Nz(320 + v); snap(o, 8, 1, 0.95, z); snap(o, N(0.025), 0.5, 0.6, z); crunch(o, 0.03, 0.35, 16, 0.3, 0.8, 0.8, 330 + v); b.put("wood_snap_l" + v, norm(o, 0.95)); }
    // ---- a timber ripping apart: clustered fibre cracks, building then thinning, no tone
    for (int v = 0; v < 3; v++) { int n = N(1.5); float[] o = new float[n]; Nz z = new Nz(340 + v); snap(o, 10, 0.8, 0.6, z); crunch(o, 0.02, 1.0 + 0.1 * v, 55 + 15 * v, 0.55, 1.0 - 0.15 * v, 1.0, 345 + v); float[] c = creak(n, 90 + 15 * v, 140, 700 + 120 * v, 350 + v); env(c, new double[][] { { 0, 0 }, { 0.05, 0.25 }, { 0.6, 0.35 }, { 1.4, 0 } }); for (int i = 0; i < n; i++) o[i] += c[i] * 0.5f; b.put("wood_rip" + v, norm(o, 0.9)); }
    for (int v = 0; v < 2; v++) { int n = N(2.4); float[] o = new float[n]; Nz z = new Nz(370 + v); snap(o, 20, 1, 1.0, z); crunch(o, 0.03, 1.5, 120, 0.6, 0.85, 1.3, 380 + v); crunch(o, 1.2, 2.2, 30, 0.25, 0.7, 0.7, 385 + v); float[] k = knock(0.6, 180, 0.1, 0, 386 + v); for (int i = 0; i < k.length; i++) o[i + 300] += k[i] * 0.5f; b.put("wood_tear_big" + v, norm(o, 0.95)); }
    // ---- a creak under load (a mast taking the wind, a hull working)
    for (int v = 0; v < 3; v++) { int n = N(2.0); float[] g = creak(n, 75 + 25 * v, v == 1 ? 170 : 105, 640 + 190 * v, 410 + v); env(g, new double[][] { { 0, 0 }, { 0.4, 0.7 }, { 1.2, 1 }, { 2.0, 0 } }); b.put("wood_groan" + v, norm(g, 0.6)); }
    // ---- dull wooden impacts, no pitch sweep: a beam or a wreck landing, the hull taking a ram
    for (int v = 0; v < 3; v++) { float[] o = knock(1.0, 240 + 90 * v, 0.045 + 0.02 * v, 0.7 + 0.2 * v, 440 + v); b.put("wood_thud" + v, norm(o, 0.9)); }
    for (int v = 0; v < 2; v++) { float[] o = knock(1.8, 150 + 40 * v, 0.12 + 0.03 * v, 1.0, 450 + v); Nz z = new Nz(455 + v); crunch(o, 0.01, 0.5, 30, 0.3, 0.6, 0.6, 456 + v); b.put("hull_slam" + v, norm(o, 1.0)); }
    // ---- a mast going: a loud crack, the heel tearing with growing fibre noise and a creak, then the timber coming down
    { int n = N(3.2); float[] o = new float[n]; Nz z = new Nz(480); snap(o, 30, 1, 1.0, z); snap(o, N(0.04), 0.7, 0.8, z); crunch(o, 0.05, 1.7, 200, 0.55, 0.9, 0.75, 481);
      float[] c = creak(n, 70, 150, 760, 482); env(c, new double[][] { { 0, 0 }, { 0.1, 0.5 }, { 1.2, 0.6 }, { 1.9, 0 } }); for (int i = 0; i < n; i++) o[i] += c[i] * 0.6f;
      crunch(o, 1.7, 2.7, 70, 0.4, 0.75, 0.6, 483); float[] k = knock(1.2, 170, 0.14, 1.0, 484); for (int i = 0; i < k.length && i + N(1.85) < n; i++) o[i + N(1.85)] += k[i] * 1.1f;
      b.put("mast_break", norm(o, 1.0)); }
        // ---- cloth: heavy canvas, not foil: a low rasping zipper of fibres (nothing above a few kHz), a dull body of tension under it, and soft whumps
    for (int v = 0; v < 2; v++) b.put("sail_rip" + v, norm(canvas(N(0.9), 85 + 15 * v, 100 + 20 * v, 0.6, 500 + v), 0.8));
    b.put("sail_tear", norm(canvas(N(1.8), 55, 120, 1.0, 520), 0.85));
    { int n = N(0.7); float[] w = lp(noise(n, 530), 330); mulEnv(w, 0.004, 0.09); float[] fl = band(noise(n, 531), 250, 1100); mulEnv(fl, 0.002, 0.03); Nz z = new Nz(532); float[] o = new float[n]; for (int i = 0; i < n; i++) o[i] = w[i] * 1.2f + fl[i] * 0.8f; grain(o, 0, 0.5, 900, 0.012, z); b.put("sail_snap", norm(o, 0.8)); }
    // ---- rope: a strand-by-strand parting under load, then the line whipping back: no pitch at all
    for (int v = 0; v < 2; v++) { int n = N(0.9); float[] o = new float[n]; Nz z = new Nz(540 + v);
      grain(o, 4, 1.0, 6500, 0.0007, z); grain(o, 6, 0.9, 1400 - 300 * v, 0.02 + 0.01 * v, z); grain(o, 6, 0.5, 260, 0.05, z);
      int st = 7 + 4 * v; for (int k = 0; k < st; k++) { double t = 0.004 + 0.06 * Math.pow(u(z), 1.4); grain(o, N(t), 0.35 * (1 - t * 8), 2500 + 2500 * u(z), 0.0008 + 0.002 * u(z), z); }
      float[] wh = band(noise(n, 560 + v), 400, 1800); for (int i = 0; i < n; i++) { double t = i / (double) SR - 0.03; if (t > 0) wh[i] *= (float) (Math.min(1, t / 0.02) * Math.exp(-t / 0.07) * 0.25); else wh[i] = 0; o[i] += wh[i]; }
      b.put("rope_snap" + v, norm(o, 0.85)); }
    // ---- water: things going in
    for (int v = 0; v < 3; v++) { int n = N(0.6); float[] s = band(noise(n, 550 + v), 400, 3000); mulEnv(s, 0.003, 0.07); float[] bub = new float[n]; Nz z = new Nz(560 + v); for (int k = 0; k < 4; k++) { int at = N(0.01 + 0.15 * (z.next() * 0.5 + 0.5)); double f0 = 600 + 900 * (z.next() * 0.5 + 0.5); float[] bs = sine(N(0.06), f0, f0 * 1.7, 0); mulEnv(bs, 0.001, 0.015); for (int i = 0; i < bs.length && at + i < n; i++) bub[at + i] += bs[i] * 0.25f; } b.put("splash_small" + v, norm(mix(s, bub), 0.7)); }
    { int n = N(2.6); float[] s = lpSweep(noise(n, 570), 3800, 300); mulEnv(s, 0.01, 0.5); float[] th = sine(N(0.8), 70, 32, 0); mulEnv(th, 0.006, 0.18); float[] sh = hp(noise(n, 571), 2500); mulEnv(sh, 0.004, 0.15); gain(sh, 0.4); float[] o = new float[n]; for (int i = 0; i < n; i++) o[i] = s[i] + (i < th.length ? th[i] * 0.9f : 0) + sh[i]; float[] bub = new float[n]; Nz z = new Nz(572); for (int k = 0; k < 28; k++) { int at = N(0.05 + 1.4 * Math.pow(z.next() * 0.5 + 0.5, 1.5)); double f0 = 250 + 700 * (z.next() * 0.5 + 0.5); float[] bs = sine(N(0.1), f0, f0 * 1.4, 0); mulEnv(bs, 0.002, 0.03); for (int i = 0; i < bs.length && at + i < n; i++) bub[at + i] += bs[i] * 0.2f; } b.put("splash_huge", norm(mix(o, bub), 0.9)); }
    // ---- water, rebuilt (overrides the earlier bubble versions)
    for (int v = 0; v < 3; v++) { b.put("splash_small" + v, norm(splash(0.6, 0.12 + 0.08 * v, 700 + v), 0.7)); b.put("step_splash" + v, norm(splash(0.4, 0.04 + 0.03 * v, 720 + v), 0.5)); }
    b.put("splash_big", norm(splash(1.3, 0.55, 740), 0.85)); b.put("splash_huge", norm(splash(2.6, 1.0, 741), 0.95));
    // ---- gulls: a "kee-yow, kee-yow" and a laughing "ha-ha-ha-ha"
    { int n = N(1.6); float[] o = new float[n]; Nz z = new Nz(800); double[] bs = { 720, 680, 620 }; for (int k = 0; k < 3; k++) gullCall(o, 0.02 + 0.55 * k, 0.45 - 0.03 * k, bs[k], 0.45, 1 - 0.18 * k, z); b.put("gull0", norm(lp(o, 5500), 0.5)); }
    { int n = N(1.5); float[] o = new float[n]; Nz z = new Nz(801); for (int k = 0; k < 6; k++) gullCall(o, 0.02 + 0.19 * k, 0.16, 640 - 25 * k, 0.35, 1 - 0.1 * k, z); gullCall(o, 1.2, 0.4, 560, 0.45, 0.6, z); b.put("gull1", norm(lp(o, 5500), 0.5)); }
    // real gull recordings, when shipped, replace the synthesised ones
    for (int k = 0; k < 4; k++) { float[] g = recording("gull" + k + ".wav", 0.5); if (g != null) b.put("gull" + k, g); }
    // ---- bell: single strikes, and the boarding alarm (a rapid, uneven clanging)
    for (int v = 0; v < 2; v++) { float[] o = new float[N(3.5)]; bell(o, 10, 640 + 90 * v, 1, new Nz(900 + v)); b.put("bell_strike" + v, norm(o, 0.8)); }
    for (int v = 0; v < 2; v++) { float[] o = new float[N(2.4)]; cracked(o, 10, 470 - 60 * v, 1, new Nz(930 + v)); b.put("bell_voodoo" + v, norm(o, 0.8)); }
    { float[] o = new float[N(4.2)]; Nz z = new Nz(910); double t = 0.02; for (int k = 0; k < 12; k++) { bell(o, N(t), 700, 0.7 + 0.3 * u(z), z); t += 0.2 + 0.03 * z.next(); } b.put("bell_boarding", norm(o, 0.85)); }
    // ---- the ship's bell by use: watch strikes in pairs, fog, alarm + where, someone arriving, funeral, new year
    for (int n = 1; n <= 8; n++) { double[] t = new double[n]; for (int k = 0; k < n; k++) t[k] = 0.02 + 1.35 * (k / 2) + 0.42 * (k % 2); b.put("bell_watch" + n, norm(bellSeq(660, t, flat(n, 0.9), 3.0, 920 + n), 0.8)); }
    b.put("bell_fog", norm(bellSeq(520, seq(9, 0.02, 0.55), flat(9, 0.9), 3.0, 930), 0.85));
    for (int w = 1; w <= 3; w++) { double[] t = new double[28 + w], a = new double[28 + w]; for (int k = 0; k < 28; k++) { t[k] = 0.02 + 0.115 * k; a[k] = 0.7 + 0.3 * (k % 2); } for (int k = 0; k < w; k++) { t[28 + k] = 3.9 + 0.9 * k; a[28 + k] = 1; } b.put("bell_alarm_" + (w == 1 ? "fore" : w == 2 ? "mid" : "aft"), norm(bellSeq(720, t, a, 3.0, 940 + w), 0.9)); }
    b.put("bell_arrive", norm(bellSeq(700, seq(4, 0.02, 0.5), flat(4, 0.9), 2.5, 950), 0.8));
    b.put("bell_funeral", norm(bellSeq(480, seq(8, 0.02, 1.7), flat(8, 0.8), 3.5, 951), 0.8));
    b.put("bell_newyear", norm(bellSeq(680, seq(16, 0.02, 0.42), flat(16, 0.9), 3.0, 952), 0.85));
  }
}
