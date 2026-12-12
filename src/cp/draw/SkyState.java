package cp.draw;

/** The sky and light for an hour of the day (0..24), blended smoothly between a few look-keyframes. No libGDX needed. */
public final class SkyState {
  public static final String[] NAMES = { "Day", "Evening", "Morning", "Night", "Midnight" };
  public static final double[] PRESET_HOUR = { 12, 18, 7, 21.5, 0 };     // Settings' five fixed times
  public float[] zen = new float[3], mid = new float[3], hor = new float[3], sunC = new float[3], moonC = new float[] { 0.86f, 0.90f, 1f }, cLit = new float[3], cSh = new float[3], light = new float[3];
  public float stars, glow, cover;
  public float sunX, sunE, sunV, moonX, moonE, moonV, moonF, moonIll;      // moonF: the lunar cycle 0..1 (0 new, 0.5 full); moonIll: how much of the disc is lit 0..1                     // x = fraction across the screen, e = height above the horizon in screen heights, v = how visible (0..1)

  // keyframe: hour, zenith, mid, horizon, sun colour, cloud lit, cloud shadow, light on ships and sea, stars, glow, cloud cover
  static final double[][] K = {
    { 0,    0.004, 0.008, 0.03,   0.012, 0.025, 0.08,  0.04, 0.07, 0.15,   0.78, 0.84, 1.0,   0.25, 0.30, 0.46,  0.03, 0.045, 0.10,  0.30, 0.36, 0.62,  1.00, 0.45, 0.38 },
    { 5,    0.025, 0.05, 0.17,    0.06, 0.11, 0.28,    0.17, 0.25, 0.44,   0.86, 0.90, 1.0,   0.50, 0.58, 0.78,  0.10, 0.13, 0.25,  0.52, 0.60, 0.85,  0.75, 0.70, 0.42 },
    { 6,    0.12, 0.16, 0.42,     0.55, 0.40, 0.55,    1.0, 0.55, 0.35,    1.0, 0.70, 0.40,   1.0, 0.65, 0.50,   0.30, 0.25, 0.45,  0.85, 0.70, 0.65,  0.25, 1.20, 0.50 },
    { 7,    0.22, 0.42, 0.78,     0.60, 0.68, 0.88,    1.0, 0.80, 0.66,    1.0, 0.86, 0.62,   1.0, 0.88, 0.80,   0.52, 0.52, 0.70,  1.0, 0.92, 0.82,   0.00, 1.00, 0.45 },
    { 9.5,  0.13, 0.36, 0.80,     0.34, 0.60, 0.92,    0.70, 0.86, 0.97,   1.0, 0.97, 0.85,   1.0, 1.0, 1.0,     0.62, 0.70, 0.82,  1.0, 1.0, 1.0,      0.00, 0.50, 0.50 },
    { 16,   0.13, 0.36, 0.80,     0.34, 0.60, 0.92,    0.70, 0.86, 0.97,   1.0, 0.97, 0.85,   1.0, 1.0, 1.0,     0.62, 0.70, 0.82,  1.0, 1.0, 1.0,      0.00, 0.50, 0.50 },
    { 18,   0.10, 0.14, 0.38,     0.60, 0.33, 0.45,    1.0, 0.58, 0.24,    1.0, 0.62, 0.28,   1.0, 0.66, 0.42,   0.34, 0.24, 0.42,  1.0, 0.80, 0.66,   0.12, 1.40, 0.55 },
    { 19.2, 0.06, 0.08, 0.26,     0.35, 0.20, 0.40,    0.80, 0.35, 0.22,   1.0, 0.50, 0.25,   0.80, 0.45, 0.40,   0.20, 0.16, 0.30,  0.70, 0.55, 0.60,  0.40, 0.90, 0.50 },
    { 20,   0.025, 0.05, 0.17,    0.06, 0.11, 0.28,    0.17, 0.25, 0.44,   0.86, 0.90, 1.0,   0.50, 0.58, 0.78,  0.10, 0.13, 0.25,  0.52, 0.60, 0.85,  0.75, 0.70, 0.42 },
    { 24,   0.004, 0.008, 0.03,   0.012, 0.025, 0.08,  0.04, 0.07, 0.15,   0.78, 0.84, 1.0,   0.25, 0.30, 0.46,  0.03, 0.045, 0.10,  0.30, 0.36, 0.62,  1.00, 0.45, 0.38 } };

  /** the same sky under a storm: dark is 0..0.8 (the cloud's darkness), flash 0..1 a lightning strike. Grey, dim, with the sun and the moon lost in it. */
  public SkyState storm(double dark, double flash) {
    if (dark <= 0.001 && flash <= 0.001) return this; SkyState s = new SkyState(); float d = (float) Math.min(0.9, dark), f = (float) flash;
    for (int i = 0; i < 3; i++) {
      float zl = (zen[i] + mid[i] + hor[i]) / 3f; float grey = 0.10f + 0.34f * zl; float tint = i == 2 ? 1.18f : i == 1 ? 1.0f : 0.92f; float g = grey * tint * (1 - 0.45f * d);
      s.zen[i] = zen[i] + (g * 0.55f - zen[i]) * d; s.mid[i] = mid[i] + (g * 0.85f - mid[i]) * d; s.hor[i] = hor[i] + (g * 1.15f + 0.05f - hor[i]) * d;
      s.sunC[i] = sunC[i] * (1 - 0.7f * d); s.moonC[i] = moonC[i] * (1 - 0.7f * d); s.cLit[i] = cLit[i] + (g * 1.3f - cLit[i]) * d; s.cSh[i] = cSh[i] * (1 - 0.35f * d) + (g * 0.45f - cSh[i] * 0.2f) * d * 0.5f;
      s.light[i] = light[i] * (1 - 0.5f * d) + 0.0f;
      s.zen[i] += f * 0.30f; s.mid[i] += f * 0.38f; s.hor[i] += f * 0.45f; s.cLit[i] += f * 0.35f; s.light[i] += f * 0.45f; }
    s.stars = stars * (1 - d); s.glow = glow * (1 - 0.8f * d); s.cover = cover + (1 - cover) * d;
    s.sunX = sunX; s.sunE = sunE; s.sunV = sunV * (1 - 0.75f * d); s.moonX = moonX; s.moonE = moonE; s.moonV = moonV * (1 - 0.75f * d); s.moonF = moonF; s.moonIll = moonIll; return s;
  }
  static float sm(double t) { t = Math.max(0, Math.min(1, t)); return (float) (t * t * (3 - 2 * t)); }
  static void put(float[] o, double[] a, double[] b, int at, float f) { for (int i = 0; i < o.length; i++) o[i] = (float) (a[at + i] + (b[at + i] - a[at + i]) * f); }

  /** hours of daylight now (the season and the latitude set it: long summer days, short winter ones); the sky's 6:00..19:00 daytime is stretched or squeezed to fit */
  public static double daylight = 13;
  static double warp(double hour) {
    double d = Math.max(3, Math.min(21, daylight)); if (Math.abs(d - 13) < 0.01) return hour;
    double t = hour - (12.5 - d / 2); while (t < 0) t += 24; while (t >= 24) t -= 24;
    return (t < d ? 6 + 13 * t / d : 19 + 11 * (t - d) / (24 - d)) % 24;
  }
  public static SkyState at(double hour) {
    hour = warp(((hour % 24) + 24) % 24); SkyState s = new SkyState(); int i = 0; while (i < K.length - 2 && hour >= K[i + 1][0]) i++;
    double[] a = K[i], b = K[i + 1]; float f = sm((hour - a[0]) / (b[0] - a[0]));
    put(s.zen, a, b, 1, f); put(s.mid, a, b, 4, f); put(s.hor, a, b, 7, f); put(s.sunC, a, b, 10, f); put(s.cLit, a, b, 13, f); put(s.cSh, a, b, 16, f); put(s.light, a, b, 19, f);
    s.stars = (float) (a[22] + (b[22] - a[22]) * f); s.glow = (float) (a[23] + (b[23] - a[23]) * f); s.cover = (float) (a[24] + (b[24] - a[24]) * f);
    // the sun crosses from the left (06:00) to the right (19:00), the moon from 19:00 to 06:00. Each path goes on a little below the horizon, so they fade out/in instead of popping.
    double hs = hour; boolean sunUp = hs >= 4.7 && hs <= 20.3;
    s.sunX = (float) (0.10 + 0.80 * (hs - 6) / 13); s.sunE = (float) (Math.sin(Math.PI * (hs - 6) / 13) * 0.56); s.sunV = sm((s.sunE + 0.05) / 0.09);
    if (!sunUp) { s.sunE = -1; s.sunV = 0; s.sunX = 0.5f; }
    double T = cp.Roster.R != null ? cp.Waves.moonTransit(cp.Roster.R.day) : 0.5, A = 6.2, r = ((hour - T + 36) % 24) - 12;       // hours from the moon's crossing: it is up for about 12.4 h around it, at its highest when the tide is
    s.moonX = (float) (0.10 + 0.80 * (r + A) / (2 * A)); s.moonE = (float) (Math.sin(Math.PI * (r + A) / (2 * A)) * 0.50); s.moonV = sm((s.moonE + 0.05) / 0.09) * (1 - 0.6f * s.sunV);
    s.moonF = (float) (cp.Roster.R != null ? (cp.Roster.R.day % cp.Waves.SYNODIC) / cp.Waves.SYNODIC : 0.5); s.moonIll = (float) ((1 - Math.cos(2 * Math.PI * s.moonF)) / 2);
    if (Math.abs(r) > A + 0.4) { s.moonE = -1; s.moonV = 0; s.moonX = 0.5f; }
    return s;
  }
}
