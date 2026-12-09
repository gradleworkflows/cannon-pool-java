package cp.draw;

import cp.*;
import cp.Data.Cannon;
import java.util.*;
import static cp.Geo.clamp;

/** fx.js: muzzle fire, smoke and dust as a live particle system (visual only: it has its own random numbers, never the game's) */
public final class Fx {
  static final double q = 0.7; static final int cap = 1100, hard = 2600, maxShots = 400; static final double h = 1.0 / 48, budget = 900;
  public static int live = 0; public static final ArrayList<Shot> shots = new ArrayList<>(); static ArrayList<Double> recent = new ArrayList<>();
  static final Random R = new Random(12345); public static double SZMAX = 14;

  static double[] hex(String s) { s = s.replace("#", ""); if (s.length() == 3) { String t = ""; for (char c : s.toCharArray()) t += "" + c + c; s = t; } return new double[] { Integer.parseInt(s.substring(0, 2), 16), Integer.parseInt(s.substring(2, 4), 16), Integer.parseInt(s.substring(4, 6), 16) }; }
  /** colour stops: {t, r, g, b} */
  static double[][] stops(String... cs) { double[][] r = new double[cs.length][]; for (int i = 0; i < cs.length; i++) { double[] c = hex(cs[i]); r[i] = new double[] { cs.length == 1 ? 0 : (double) i / Math.max(1, cs.length - 1), c[0], c[1], c[2] }; } return r; }
  static double[][] stopsT(Object... ts) { double[][] r = new double[ts.length / 2][]; for (int i = 0; i < r.length; i++) { double[] c = hex((String) ts[i * 2 + 1]); r[i] = new double[] { ((Number) ts[i * 2]).doubleValue(), c[0], c[1], c[2] }; } return r; }
  /** curve points {t, v} */
  static double[][] curve(double... v) { if (v.length == 1) return new double[][] { { 0, v[0] } }; double[][] r = new double[v.length][]; for (int i = 0; i < v.length; i++) r[i] = new double[] { (double) i / (v.length - 1), v[i] }; return r; }
  static double eval(double[][] pts, double t) {
    if (pts.length == 1 || t <= pts[0][0]) return pts[0][1];
    for (int i = 1; i < pts.length; i++) if (t <= pts[i][0]) { double[] a = pts[i - 1], b = pts[i]; double k = b[0] == a[0] ? 0 : (t - a[0]) / (b[0] - a[0]); return a[1] + (b[1] - a[1]) * k; }
    return pts[pts.length - 1][1];
  }
  static double[] color(double[][] st, double t) {
    double[] c = { st[st.length - 1][1], st[st.length - 1][2], st[st.length - 1][3] };
    if (t <= st[0][0]) c = new double[] { st[0][1], st[0][2], st[0][3] };
    else for (int i = 1; i < st.length; i++) if (t <= st[i][0]) { double[] a = st[i - 1], b = st[i]; double k = b[0] == a[0] ? 0 : (t - a[0]) / (b[0] - a[0]); c = new double[] { a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k }; break; }
    return new double[] { Math.round(c[0]), Math.round(c[1]), Math.round(c[2]) };
  }
  static double rr(double[] v, double d) { return v == null ? d : v.length > 1 ? v[0] + (v[1] - v[0]) * R.nextDouble() : v[0]; }

  static final double[][] FIRE = stopsT(0, "#ffffff", 0.2, "#ffe27a", 0.55, "#ff7a1a", 1, "#8a2410"), FIRE_DIRTY = stopsT(0, "#fff0b8", 0.25, "#ff9a2a", 0.6, "#c2411a", 1, "#3a1a10");
  static final String[] SMOKE_GREY = { "#d8d2c8", "#8a847c", "#4a4642" }, SMOKE_DARK = { "#9a948c", "#58534e", "#2a2826" }, SMOKE_BROWN = { "#cfc4b0", "#7a7062", "#403a34" }, DUST = { "#d6c39a", "#9a8560", "#6a5a40" };

  /** one emitter */
  static final class Em {
    double[] pos = { 0, 0 }; boolean dropY; String area; double[] areaSize; double radius; boolean edgeOnly, radial; double[][] bursts; double[] angle, speed = { 0 }, life = { 1 }, gravity; double drag, wobble, wobbleFreq = 4;
    String shape = "circle"; double soft; double[][] size = curve(4), alpha = curve(1), col = stops("#ffffff"); boolean additive; int layer; double rate, start = 0, end = Double.NaN; double[] rel; int bi; double acc;
    Em copy() { Em e = new Em(); e.pos = pos.clone(); e.dropY = dropY; e.area = area; e.areaSize = areaSize; e.radius = radius; e.edgeOnly = edgeOnly; e.radial = radial; e.bursts = bursts; e.angle = angle; e.speed = speed; e.life = life; e.gravity = gravity; e.drag = drag; e.wobble = wobble; e.wobbleFreq = wobbleFreq; e.shape = shape; e.soft = soft; e.size = size; e.alpha = alpha; e.col = col; e.additive = additive; e.layer = layer; e.rate = rate; e.start = start; e.end = end; e.rel = rel; return e; }
  }
  static Em dust(double x, double[] area, int n, double t, double[] ang, double[] speed, double[] size, double[] life) {
    Em e = new Em(); e.pos = new double[] { x, 0 }; e.dropY = true; e.area = "rect"; e.areaSize = area; e.bursts = new double[][] { { t, n } }; e.angle = ang; e.speed = speed; e.life = life; e.gravity = new double[] { 0, -3 }; e.drag = 2.2; e.soft = 0.8; e.size = curve(size); e.col = stops(DUST); e.alpha = curve(0.7, 0.4, 0); e.layer = 1; return e;
  }
  /** a gun template: numeric values by name, plus colours and extra emitters */
  static final class G { final HashMap<String, double[]> n = new HashMap<>(); String[] smokeColor; double[][] fireColor; List<Em> extra = new ArrayList<>(); double d(String k) { return n.get(k)[0]; } double[] a(String k) { return n.get(k); } boolean has(String k) { return n.containsKey(k); } }
  static G g(Object... kv) { G g = new G(); for (int i = 0; i < kv.length; i += 2) { Object v = kv[i + 1]; g.n.put((String) kv[i], v instanceof double[] ? (double[]) v : new double[] { ((Number) v).doubleValue() }); } return g; }
  static double[] v(double... x) { return x; }
  static final G CARRONADE, BOMBARD, RODMAN, MALLET;
  static {
    CARRONADE = g("ext", 33, "dur", 1.2, "flash_n", 3, "flash_size", v(11, 5), "flash_life", 0.1, "fire_n", 110, "fire_spread", 34, "fire_speed", v(70, 150), "fire_life", v(0.14, 0.32), "fire_size", v(7, 4, 1.5), "spark_n", 14, "spark_speed", v(50, 110), "spark_gravity", 90, "smoke_n", 36, "smoke_spread", 44, "smoke_speed", v(30, 85), "smoke_life", v(0.7, 1.1), "smoke_rise", 10, "smoke_size", v(4, 9, 13), "smoke_alpha", v(0.8, 0.55, 0), "wisp_end", 0.5, "wisp_rate", 50, "ember_n", 6);
    CARRONADE.smokeColor = SMOKE_GREY;
    BOMBARD = g("ext", 40, "dur", 1.6, "flash_n", 3, "flash_size", v(13, 6), "flash_life", 0.12, "fire_n", 90, "fire_spread", 40, "fire_speed", v(45, 110), "fire_life", v(0.2, 0.45), "fire_size", v(9, 6, 2), "spark_n", 40, "spark_speed", v(30, 100), "spark_gravity", 70, "smoke_n", 50, "smoke_spread", 50, "smoke_speed", v(25, 75), "smoke_life", v(1.0, 1.5), "smoke_rise", 8, "smoke_size", v(6, 12, 17), "smoke_alpha", v(0.85, 0.65, 0), "wisp_end", 0.8, "wisp_rate", 45, "ember_n", 10);
    BOMBARD.smokeColor = SMOKE_BROWN; BOMBARD.fireColor = FIRE_DIRTY;
    { Em e = new Em(); e.pos = new double[] { 3, 0 }; e.bursts = new double[][] { { 0, 18 } }; e.rel = new double[] { -40, 40 }; e.speed = v(40, 110); e.life = v(0.4, 0.9); e.gravity = new double[] { 0, 120 }; e.drag = 0.6; e.shape = "square"; e.size = curve(1.4, 0.8); e.col = stops("#8a7a66", "#5a4e40"); e.alpha = curve(1, 1, 0.6); e.layer = 3; BOMBARD.extra.add(e); }
    RODMAN = g("ext", 78, "dur", 1.9, "flash_n", 5, "flash_size", v(26, 10), "flash_life", 0.14, "fire_n", 260, "fire_spread", 26, "fire_speed", v(140, 320), "fire_life", v(0.22, 0.55), "fire_size", v(11, 7, 2.5), "spark_n", 50, "spark_speed", v(100, 240), "spark_gravity", 100, "smoke_n", 70, "smoke_spread", 45, "smoke_speed", v(60, 170), "smoke_life", v(1.0, 1.6), "smoke_rise", 10, "smoke_size", v(8, 16, 22), "smoke_alpha", v(0.8, 0.55, 0), "smoke_radius", 5, "wisp_end", 0.7, "wisp_rate", 60, "ember_n", 14);
    RODMAN.smokeColor = SMOKE_DARK;
    { Em e = new Em(); e.pos = new double[] { 3, 0 }; e.area = "circle"; e.radius = 4; e.edgeOnly = true; e.radial = true; e.bursts = new double[][] { { 0.01, 60 } }; e.angle = v(0, 0); e.speed = v(150, 190); e.life = v(0.2, 0.3); e.drag = 5; e.soft = 0.8; e.size = curve(3, 5, 6); e.col = stops("#ffffff", "#e8e4dc"); e.alpha = curve(0.45, 0.3, 0); e.layer = 6; RODMAN.extra.add(e); }
    RODMAN.extra.add(dust(26, v(60, 3), 46, 0.02, v(-170, -10), v(15, 70), v(5, 10, 15), v(0.9, 1.5)));
    MALLET = g("ext", 89, "dur", 2.1, "flash_n", 5, "flash_size", v(22, 9), "flash_life", 0.14, "fire_n", 260, "fire_spread", 18, "fire_speed", v(170, 360), "fire_life", v(0.3, 0.75), "fire_size", v(10, 6, 2), "spark_n", 40, "spark_speed", v(60, 200), "spark_gravity", 110, "smoke_n", 64, "smoke_spread", 26, "smoke_speed", v(60, 170), "smoke_life", v(1.2, 1.9), "smoke_rise", 12, "smoke_size", v(7, 14, 20), "smoke_alpha", v(0.8, 0.55, 0), "smoke_radius", 5, "wisp_end", 0.9, "wisp_rate", 60, "ember_n", 12);
    MALLET.smokeColor = SMOKE_DARK;
    MALLET.extra.add(dust(0, v(10, 2), 34, 0.02, v(-12, 12), v(50, 120), v(5, 10, 14), v(0.9, 1.4))); MALLET.extra.add(dust(0, v(10, 2), 34, 0.02, v(168, 192), v(50, 120), v(5, 10, 14), v(0.9, 1.4)));
  }
  static double[] lerpA(double[] a, double[] b, double t) { if (a.length != b.length) return t < 0.5 ? a : b; double[] r = new double[a.length]; for (int i = 0; i < r.length; i++) r[i] = a[i] + (b[i] - a[i]) * t; return r; }
  /** the template for a gun type: its own, a mix of the carronade and the Rodman by size, or the Mallet for steep guns */
  static G gun(Cannon ct) {
    if (ct.blastName != null) { switch (ct.blastName) { case "carronade": return CARRONADE; case "bombard": return BOMBARD; case "rodman": return RODMAN; case "mallet": return MALLET; default: break; } }
    if (ct.emin >= 50 && ct.shell != null) return MALLET;
    double t = clamp((ct.len * 0.7 + ct.wid * 2 - 30) / 190, 0, 1); G a = CARRONADE, b = RODMAN, r = new G();
    for (String k : b.n.keySet()) { double[] av = a.n.get(k), bv = b.n.get(k); if (av == null) { if (t >= 0.5) r.n.put(k, bv); } else r.n.put(k, lerpA(av, bv, t)); }
    r.smokeColor = t < 0.5 ? a.smokeColor : b.smokeColor; r.fireColor = null; r.extra = t < 0.5 ? a.extra : b.extra; return r;
  }
  static double[] sub(double[] a, double[] b) { return a; }

  /** a live shot: the template turned to the barrel */
  public static final class Shot { double x, y, sx, sc, t, acc, dur, ang; double kn, ks, kbig; int live; ArrayList<P>[] lay; ArrayList<Em> em; }
  static final class P { double x, y, vx, vy, age, life, ph; Em e; }
  static ArrayList<Em> build(G g, double d, double drop, double sc, double kn) {
    ArrayList<Em> E = new ArrayList<>();
    java.util.function.Function<Double, double[][]> bu = null;
    Em e;
    e = new Em(); e.bursts = new double[][] { { 0, nn(g.d("flash_n"), kn) } }; e.angle = v(d - 20, d + 20); e.speed = v(0, 20); e.life = v(0.07, g.d("flash_life")); e.soft = 0.9; e.size = curve(g.a("flash_size")); e.col = stops("#ffffff", "#ffe27a"); e.alpha = curve(0.9, 0.7, 0); e.additive = true; e.layer = 5; E.add(e);
    e = new Em(); e.bursts = new double[][] { { 0, nn(g.d("fire_n"), kn) } }; e.angle = v(d - g.d("fire_spread"), d + g.d("fire_spread")); e.speed = g.a("fire_speed"); e.life = g.a("fire_life"); e.drag = 3; e.soft = 0.9; e.size = curve(g.a("fire_size")); e.col = g.fireColor != null ? g.fireColor : FIRE; e.alpha = curve(0.8, 0.75, 0); e.layer = 4; E.add(e);
    e = new Em(); e.bursts = new double[][] { { 0, nn(g.d("spark_n"), kn) } }; e.angle = v(d - 45, d + 45); e.speed = g.a("spark_speed"); e.life = v(0.3, 0.8); e.gravity = new double[] { 0, g.d("spark_gravity") }; e.drag = 1.2; e.size = curve(0.9, 0.4); e.col = stops("#ffffff", "#ffd84a", "#ff7a1a"); e.alpha = curve(1, 1, 0); e.layer = 3; E.add(e);
    e = new Em(); e.area = "circle"; e.radius = g.has("smoke_radius") ? g.d("smoke_radius") : 3; e.bursts = new double[][] { { 0.02, nn(g.d("smoke_n"), kn) } }; e.angle = v(d - g.d("smoke_spread"), d + g.d("smoke_spread")); e.speed = g.a("smoke_speed"); e.life = g.a("smoke_life"); e.gravity = new double[] { 0, -g.d("smoke_rise") }; e.drag = 2.2; e.soft = 0.9; e.size = curve(g.a("smoke_size")); e.col = stops(g.smokeColor); e.alpha = curve(g.a("smoke_alpha")); e.layer = 1; E.add(e);
    e = new Em(); e.area = "circle"; e.radius = 2; e.start = 0.06; e.end = g.d("wisp_end"); e.rate = g.d("wisp_rate") * q * kn; e.angle = v(-90, 10); e.speed = v(4, 18); e.life = v(0.5, 1.0); e.gravity = new double[] { 0, -14 }; e.drag = 1.0; e.wobble = 20; e.soft = 1.0; e.size = curve(2, 5, 7); e.col = stops(g.smokeColor[0], g.smokeColor[1]); e.alpha = curve(0.5, 0.35, 0); e.layer = 0; E.add(e);
    e = new Em(); e.bursts = new double[][] { { 0.03, nn(g.d("ember_n"), kn) } }; e.angle = v(-80, 40); e.speed = v(10, 35); e.life = v(0.5, 1.1); e.gravity = new double[] { 0, -12 }; e.drag = 0.8; e.wobble = 25; e.wobbleFreq = 8; e.size = curve(0.7); e.col = stops("#ffd84a", "#ff5a1a"); e.alpha = curve(1, 1, 0); e.layer = 2; E.add(e);
    for (Em x : g.extra) {
      Em c = x.copy(); if (x.dropY) c.pos = new double[] { x.pos[0], drop / sc };
      if (x.rel != null) c.angle = v(d + x.rel[0], d + x.rel[1]);
      c.bursts = new double[x.bursts.length][]; for (int i = 0; i < c.bursts.length; i++) c.bursts[i] = new double[] { x.bursts[i][0], nn(x.bursts[i][1], kn) }; E.add(c);
    }
    for (Em x : E) { x.bi = 0; x.acc = 0; if (x.bursts != null) Arrays.sort(x.bursts, (a, b) -> Double.compare(a[0], b[0])); }
    return E;
  }
  static double nn(double c, double kn) { return Math.max(1, Math.round(c * q * kn)); }
  static void make(Shot sh, Em e) {
    if (live >= (e.layer <= 1 ? cap : hard)) return;
    double px = e.pos[0], py = e.pos[1];
    if ("circle".equals(e.area)) { double a = R.nextDouble() * 6.2832, r = e.edgeOnly ? e.radius : e.radius * Math.sqrt(R.nextDouble()); px += Math.cos(a) * r; py += Math.sin(a) * r; }
    else if ("rect".equals(e.area)) { px += (R.nextDouble() - 0.5) * e.areaSize[0]; py += (R.nextDouble() - 0.5) * e.areaSize[1]; }
    double a = rr(e.angle, 0) * Math.PI / 180;
    if (e.radial && (px - e.pos[0] != 0 || py - e.pos[1] != 0)) a = Math.atan2(py - e.pos[1], px - e.pos[0]);
    double sp = rr(e.speed, 0) * sh.ks, life = Math.max(1e-3, rr(e.life, 1));
    P p = new P(); p.x = px; p.y = py; p.vx = Math.cos(a) * sp; p.vy = Math.sin(a) * sp; p.life = life; p.e = e; p.ph = R.nextDouble() * 6.2832;
    sh.lay[e.layer].add(p); sh.live++; live++;
  }
  // ------------------------------------------------------------------ fire on a burning ship: a flame that keeps burning (body, white core, tongues, smoke, embers and a warm glow)
  static final double[][] FLAME_COL = stopsT(0, "#fff0b0", 0.2, "#ffc040", 0.45, "#ff7a18", 0.75, "#c8300e", 1, "#4a140a"), CORE_COL = stopsT(0, "#fffbe8", 0.5, "#ffe070", 1, "#ff9a20"), EMBER_COL = stopsT(0, "#fff0a0", 0.5, "#ff9a2a", 1, "#c8280e"), GLOW_COL = stopsT(0, "#ff9a3a", 1, "#c8400e");
  static final String[] BURN_SMOKE = { "#6a645e", "#3e3a36", "#1e1c1a" };
  static final double[] TIERS = { 0.5, 0.8, 1.15, 1.6 };
  static Shot BURN; static Em[][] BEM; static double[][] BACC = new double[4][8];
  static Em bem(double sz, double[] rect, double[] ang, double[] speed, double[] life, double[] grav, double drag, double wob, double wf, double soft, double[][] size, double[][] col, double[][] alpha, boolean add, int layer) {
    Em e = new Em(); e.area = "rect"; e.areaSize = rect; e.angle = ang; e.speed = speed; e.life = life; e.gravity = grav; e.drag = drag; e.wobble = wob; e.wobbleFreq = wf; e.soft = soft; e.size = size; e.col = col; e.alpha = alpha; e.additive = add; e.layer = layer; return e;
  }
  static void burnInit() {
    BEM = new Em[4][];
    for (int t = 0; t < 4; t++) { double k = TIERS[t];
      BEM[t] = new Em[] {
        bem(k, v(20 * k, 3), v(-106, -74), v(26 * k, 66 * k), v(0.5, 1.0), v(0, -70 * k), 0.8, 46, 6.5, 0.9, curve(3 * k, 14 * k, 17 * k, 4 * k), FLAME_COL, curve(0, 0.42, 0.42, 0), true, 3),     // the body of the flame
        bem(k, v(10 * k, 2), v(-98, -82), v(18 * k, 46 * k), v(0.3, 0.6), v(0, -50 * k), 0.9, 24, 8, 0.9, curve(3 * k, 6.5 * k, 0), CORE_COL, curve(0.5, 0.4, 0), true, 3),                       // the white hot core
        bem(k, v(8 * k, 2), v(-100, -80), v(100 * k, 170 * k), v(0.35, 0.65), v(0, -40), 1.7, 30, 7, 0.9, curve(6 * k, 8 * k, 0), FLAME_COL, curve(0.55, 0.4, 0), true, 3),                         // a tongue licking up
        bem(k, v(14 * k, 3), v(-112, -68), v(20 * k, 44 * k), v(2.0, 3.8), v(0, -20), 0.5, 20, 2.2, 1.0, curve(11 * k, 27 * k, 46 * k), stops(BURN_SMOKE), curve(0, 0.5, 0.34, 0), false, 1),     // dark smoke, behind
        bem(k, v(14 * k, 2), v(-130, -50), v(40 * k, 110 * k), v(1.2, 2.6), v(0, -10), 0.5, 55, 8, 0.8, curve(1.8, 1.3, 0), EMBER_COL, curve(1, 0.9, 0), true, 4),                                  // embers and sparks
        bem(k, v(22 * k, 3), v(-110, -70), v(2, 6), v(0.5, 0.9), null, 1.0, 0, 1, 1.0, curve(56 * k, 80 * k, 38 * k), GLOW_COL, curve(0, 0.15, 0), true, 0) };                                       // the warm light round it
    }
  }
  static final double[][] BRATE = { { 80, 24, 7, 13, 9, 5 } };
  /** one burning place of a ship for this frame: (x, y) is its centre (game px), size 0.3 .. 1.6, dt the time it covers */
  public static void burn(double x, double y, double size, double dt) {
    if (BEM == null) burnInit();
    if (BURN == null || !shots.contains(BURN)) { BURN = new Shot(); BURN.sx = 1; BURN.sc = 1; BURN.kn = 1; BURN.ks = 1; BURN.kbig = 1; BURN.dur = 1e9; BURN.lay = new ArrayList[7]; for (int i = 0; i < 7; i++) BURN.lay[i] = new ArrayList<>(); BURN.em = new ArrayList<>(); shots.add(BURN); }
    double lod = clamp(1.25 - live / 2000.0, 0.2, 1); int t = size < 0.65 ? 0 : size < 0.97 ? 1 : size < 1.38 ? 2 : 3; Em[] E = BEM[t]; double[] rate = BRATE[0], acc = BACC[t];
    for (int i = 0; i < E.length; i++) {
      acc[i] += rate[i] * dt * lod * (0.75 + 0.5 * R.nextDouble());
      while (acc[i] >= 1) { acc[i] -= 1; E[i].pos = new double[] { x, y - (i == 3 ? 6 * size : 0) }; make(BURN, E[i]); }
    }
  }
  static double blastL(Cannon ct) { return clamp(30 + 1.4 * ct.len + 1.5 * ct.wid, 40, 330); }
  /** a muzzle blast: x, y = the muzzle (game px), ang = the barrel angle (rad), drop = how far the deck is below the muzzle */
  @SuppressWarnings("unchecked")
  public static void spawn(double x, double y, double ang, Cannon ct, double drop, double now) {
    G g = gun(ct); boolean flip = Math.cos(ang) < 0; double ar = flip ? Math.atan2(Math.sin(ang), -Math.cos(ang)) : ang;
    recent.removeIf(t -> now - t >= 0.5); recent.add(now);
    double n0 = g.d("fire_n") + g.d("smoke_n") + g.d("spark_n") + g.d("flash_n") + g.d("ember_n") + g.d("wisp_rate") * 0.6 + 30, lod = clamp(budget / (recent.size() * n0 * q), 0.12, 1);
    double sc = clamp(blastL(ct) / g.d("ext"), 0.3, 8), kn = (0.85 + R.nextDouble() * 0.3) * lod, ks = 0.9 + R.nextDouble() * 0.2, kbig = Math.min(1.7, Math.pow(1 / lod, 0.3));
    if (shots.size() >= maxShots) shots.remove(0);
    Shot s = new Shot(); s.x = x; s.y = y; s.sx = flip ? -1 : 1; s.sc = sc; s.dur = g.d("dur"); s.ang = ang; s.kn = kn; s.ks = ks; s.kbig = kbig; s.lay = new ArrayList[7]; for (int i = 0; i < 7; i++) s.lay[i] = new ArrayList<>();
    s.em = build(g, ar * 180 / Math.PI, drop, sc, kn); shots.add(s);
  }

  // ------------------------------------------------------------------ cannonball splashes (a procedural port of make_splash_variants.py)
  static final String[] WATER_C = { "#ffffff", "#cfeeff", "#8cc8ee" }, DROP_C = { "#ffffff", "#aedcf7" }, MIST_C = { "#ffffff", "#dcefff" }, POWDER_C = { "#d8d2c8", "#8a847c" };
  static double[] sc2(double[] a, double k) { double[] r = new double[a.length]; for (int i = 0; i < a.length; i++) r[i] = a[i] * k; return r; }
  static double jit(double lo, double hi) { return lo + (hi - lo) * R.nextDouble(); }
  static Em wem(double px, double py, double w, double h, double t, double n, double[] ang, double[] spd, double[] life, double grav, double drag, double soft, double[] size, String[] cols, double[] alpha, int layer) {
    Em e = new Em(); e.pos = new double[] { px, py }; e.area = "rect"; e.areaSize = new double[] { w, h }; e.bursts = new double[][] { { t, Math.max(1, Math.round(n)) } }; e.angle = ang; e.speed = spd; e.life = life;
    if (grav != 0) e.gravity = new double[] { 0, grav }; e.drag = drag; e.soft = soft; e.size = curve(size); e.col = stops(cols); e.alpha = curve(alpha); e.layer = layer; return e;
  }
  /** a cannonball hitting the sea at (x, y) with velocity (vx, vy), ball radius r (game px, already includes the gun's .cal); kind 0 = solid shot, 1 = chain/bar shot, 2 = explosive (blastR = its blast radius).
   *  The size follows the ball's size, the height and the number of drops follow its speed, the lean follows the angle of entry, and every splash is a little different. */
  @SuppressWarnings("unchecked")
  public static void splash(double x, double y, double vx, double vy, double r, int kind, double blastR) {
    double sp = Math.hypot(vx, vy); if (sp < 40) return;
    double vn = clamp(sp / 1000, 0.18, 2.0), sz = clamp(r / 11, 0.45, SZMAX);
    if (kind == 2) sz = Math.max(sz, clamp(blastR / 70, 0.8, 3.5));
    boolean skip = Math.abs(vy) / sp < 0.3 && sp > 300;
    double lean = Math.signum(vx) * clamp(Math.toDegrees(Math.atan2(Math.abs(vx), Math.max(1, Math.abs(vy)))) * 0.55, 0, skip ? 52 : 40), d = -90 + lean;
    double graze = Math.abs(vy) / sp, up = 0.5 + 0.5 * graze;   // 1 = straight down: tall column; grazing: low, long spray instead
    double lod = clamp(1.2 - live / 2200.0, 0.25, 1), vf = 0.55 + 0.5 * Math.min(vn, 1.6), cn = lod * (0.45 + 0.6 * Math.min(vn, 1.6)) * Math.pow(Math.min(sz, 5), 0.8);
    double sc = 2.2 * Math.pow(sz, 0.9), g = 190 * jit(0.9, 1.1);
    double colN = 60 * cn * jit(0.8, 1.25), colSp = Math.max(4, 5.5 * jit(0.85, 1.25) + (1 - Math.min(vn, 1)) * 5), W = 3 * jit(0.8, 1.3);
    double[] cs = { 42 * vf * jit(0.9, 1.1), 144 * vf * jit(0.9, 1.1) }, colSize = { 2.3, 2.6, 0.9 }, colLife = { 0.55, 0.85 };
    double crownN = 26 * cn * jit(0.8, 1.25), dropN = 34 * cn * jit(0.8, 1.3), mistN = 14 * cn * jit(0.8, 1.3), foamN = 14 * cn * jit(0.8, 1.25), ripN = 6 * cn, bubN = 10 * cn * jit(0.7, 1.3);
    double backN = 12 * cn * jit(0.8, 1.3), backT = jit(0.28, 0.42); boolean back = R.nextDouble() < 0.75;
    double mistA = 0.32, mistS = 1; double[] mistCol = null;
    if (kind == 1) { colN *= 0.5; colSp *= 2.2; colSize = sc2(colSize, 0.75); W *= 2.2; crownN *= 1.5; dropN *= 2; foamN *= 1.3; backN *= 0.4; }
    if (kind == 2) { colN *= 2.4; cs = sc2(cs, 1.5); colSize = sc2(colSize, 1.5); W *= 1.8; crownN *= 2; mistN *= 3.5; mistA = 0.45; mistS = 1.6; foamN *= 1.8; backN *= 2.5; backT += 0.15; bubN *= 3; back = true; colLife = new double[] { 0.7, 1.1 }; }
    double[] fs = sc2(new double[] { 14, 40 }, vf);
    cs = sc2(cs, up); colN *= 0.6 + 0.4 * graze; foamN *= 1.4 - 0.4 * graze; fs = sc2(fs, 1.5 - 0.5 * graze);
    if (skip) { cs = sc2(cs, 1.1); colN *= 0.75; backN *= 0.3; bubN *= 0.4; }
    ArrayList<Em> E = new ArrayList<>();
    E.add(wem(0, 0, W, 1, 0, colN, v(d - colSp, d + colSp), cs, colLife, g, 0.6, 0.8, colSize, WATER_C, v(0.9, 0.85, 0), 3));
    E.add(wem(0, 0, W * 1.5, 1, 0, crownN, v(d - 62, d + 62), sc2(v(30, 80), vf), v(0.4, 0.7), g, 0.4, 0.8, v(2, 1.4, 0.8), WATER_C, v(0.9, 0.8, 0), 2));
    E.add(wem(0, 0, W, 1, 0, dropN, v(d - 70, d + 70), sc2(v(40, 130), vf), v(0.5, 1.1), g * 1.2, 0.3, 1.0, v(1.3, 0.7), DROP_C, v(1, 1, 0.6), 4));
    E.add(wem(0, 0, W * 1.4, 2, 0.03, mistN, v(d - 40, d + 40), v(8, 30), v(0.6, 1.0), -6, 1.8, 0.9, sc2(v(3.2, 6.4, 8), mistS), MIST_C, v(mistA, mistA * 0.7, 0), 1));
    E.add(wem(0, 0, W, 2, 0.04, foamN, v(-10, 6), fs, v(0.7, 1.1), 0, 1.6, 0.8, v(2.2, 3, 1.5), MIST_C, v(0.85, 0.6, 0), 5));
    E.add(wem(0, 0, W, 2, 0.04, foamN, v(174, 190), fs, v(0.7, 1.1), 0, 1.6, 0.8, v(2.2, 3, 1.5), MIST_C, v(0.85, 0.6, 0), 5));
    for (int sd = 0; sd < 2; sd++) { Em e = wem(0, 0, 2, 1, 0.02, ripN, sd == 0 ? v(-2, 2) : v(178, 182), sc2(v(26, 44), vf), v(0.8, 1.3), 0, 1.3, 0.8, v(1.2, 0.9), MIST_C, v(0.7, 0.4, 0), 0); e.bursts = new double[][] { { 0.02, Math.max(1, Math.round(ripN)) }, { 0.22, Math.max(1, Math.round(ripN)) } }; E.add(e); }
    if (back) E.add(wem(0, 0, W * 0.6, 1, backT, backN, v(d - 25, d + 25), v(cs[0] * 0.45, cs[1] * 0.5), colLife, g, 0.6, 0.8, sc2(colSize, 0.7), WATER_C, v(0.8, 0.7, 0), 3));
    E.add(wem(0, 3, W * 1.2, 4, 0.03, bubN, v(-110, -70), v(8, 28), v(0.35, 0.7), 0, 1.2, 0.8, v(1.2, 0.8), new String[] { "#e6f6ff", "#8cc8ee" }, v(0.7, 0.6, 0), 2));
    int jets = R.nextInt(4); if (kind == 2) jets += 2;
    for (int i = 0; i < jets; i++) E.add(wem(0, 0, 2, 1, jit(0, 0.05), 3 + R.nextInt(7) * cn, v(d + jit(-45, 45) - 3, d + jit(-45, 45) + 3), v(cs[1] * 0.75, cs[1] * 1.25), colLife, g, 0.6, 0.8, v(1.3, 1.0, 0.5), WATER_C, v(0.9, 0.8, 0), 3));
    if (kind == 1) { E.add(wem(0, 0, 2, 1, 0.01, 22 * cn, v(d - 100, d - 40), sc2(v(30, 90), vf), v(0.4, 0.8), g, 0.5, 1.0, v(1.4, 0.8), DROP_C, v(0.9, 0.8, 0), 4)); E.add(wem(0, 0, 2, 1, 0.01, 22 * cn, v(d + 40, d + 100), sc2(v(30, 90), vf), v(0.4, 0.8), g, 0.5, 1.0, v(1.4, 0.8), DROP_C, v(0.9, 0.8, 0), 4)); }
    if (kind == 2) E.add(wem(0, 0, W * 1.5, 2, 0.05, 18 * cn, v(d - 40, d + 40), v(10, 50), v(0.8, 1.3), -10, 1.5, 0.9, v(5, 11, 14), POWDER_C, v(0.4, 0.3, 0), 1));
    if (skip) { double dirx = Math.signum(vx) == 0 ? 1 : Math.signum(vx), len = 55 * Math.min(vn, 1.5); E.add(wem(dirx * len / 2, 0, len, 1, 0.05, 26 * cn, v(-100, -80), v(8, 28), v(0.4, 0.8), 40, 1.0, 0.8, v(2, 1.2), MIST_C, v(0.8, 0.6, 0), 4)); }
    for (Em e : E) { e.bi = 0; e.acc = 0; Arrays.sort(e.bursts, (a, b) -> Double.compare(a[0], b[0])); }
    if (shots.size() >= maxShots) shots.remove(0);
    Shot s = new Shot(); s.x = x; s.y = y; s.sx = 1; s.sc = sc; s.dur = 2; s.kn = 1; s.ks = jit(0.95, 1.05); s.kbig = 1; s.lay = new ArrayList[7]; for (int i = 0; i < 7; i++) s.lay[i] = new ArrayList<>(); s.em = E; shots.add(s);
  }
  /** a one-off emitter shot: the emitters are given already built */
  @SuppressWarnings("unchecked")
  static void shotOf(double x, double y, double sc, double dur, ArrayList<Em> E) {
    for (Em e : E) { e.bi = 0; e.acc = 0; if (e.bursts != null) Arrays.sort(e.bursts, (a, b) -> Double.compare(a[0], b[0])); }
    if (shots.size() >= maxShots) shots.remove(0);
    Shot s = new Shot(); s.x = x; s.y = y; s.sx = 1; s.sc = sc; s.dur = dur; s.kn = 1; s.ks = 1; s.kbig = 1; s.lay = new ArrayList[7]; for (int i = 0; i < 7; i++) s.lay[i] = new ArrayList<>(); s.em = E; shots.add(s);
  }
  /** white water where a body ploughs through the surface: a patch of foam that drifts along the sea (size 0.3 .. 6, vx = the way it is moving) */
  public static void foam(double x, double y, double size, double vx) {
    double lod = clamp(1.2 - live / 2200.0, 0.25, 1), n = Math.max(1, Math.round((3 + 6 * Math.min(size, 3)) * lod)), w = 6 + 14 * size, dir = vx >= 0 ? 0 : 180;
    ArrayList<Em> E = new ArrayList<>();
    E.add(wem(0, 0, w, 3, 0, n, v(dir - 14, dir + 14), v(2, 14 + Math.min(40, Math.abs(vx) * 0.12)), v(0.9, 2.0), 0, 1.2, 0.8, v(2.2 + 2 * size, 3.5 + 3 * size, 1.5), MIST_C, v(0.75, 0.55, 0), 5));
    E.add(wem(0, 0, w * 0.7, 2, 0.02, Math.max(1, n / 2), v(-100, -80), v(4, 18), v(0.5, 1.0), 0, 1.5, 0.9, v(2 + size, 4 + 2 * size, 2), MIST_C, v(0.35, 0.2, 0), 1));
    shotOf(x, y, 1, 2.4, E);
  }
  /** a cloud in the water or a puff on it (blood, ink, silt): col as "#rrggbb" */
  public static void puff(double x, double y, double size, String col) {
    ArrayList<Em> E = new ArrayList<>(); String[] c = { col, col };
    E.add(wem(0, 0, 4 * size, 3 * size, 0, Math.max(2, 6 * Math.min(size, 3)), v(0, 360), v(1, 8), v(1.5, 3.5), 0, 1.0, 1.0, v(5 * size, 11 * size, 14 * size), c, v(0.45, 0.35, 0), 1));
    shotOf(x, y, 1, 3.6, E);
  }
  /** the blow of a whale: a jet of mist and drops, h = how high it goes (px) */
  public static void spout(double x, double y, double h) {
    double k = clamp(h / 120, 0.4, 5), up = 60 + 1.2 * h, lod = clamp(1.2 - live / 2200.0, 0.3, 1);
    ArrayList<Em> E = new ArrayList<>();
    E.add(wem(0, 0, 3 * k, 1, 0, 26 * lod * Math.min(k, 2.5), v(-96, -84), v(up * 0.8, up * 1.15), v(0.7, 1.2), 190, 0.5, 0.8, v(2.4 * k, 3 * k, 1), WATER_C, v(0.9, 0.7, 0), 3));
    E.add(wem(0, 0, 6 * k, 1, 0.1, 18 * lod * Math.min(k, 2.5), v(-100, -80), v(up * 0.35, up * 0.7), v(0.9, 1.6), 20, 1.6, 1.0, v(5 * k, 9 * k, 12 * k), MIST_C, v(0.4, 0.3, 0), 1));
    E.add(wem(0, 0, 4 * k, 1, 0.15, 12 * lod * Math.min(k, 2.5), v(-125, -55), v(up * 0.3, up * 0.6), v(0.6, 1.1), 260, 0.3, 1.0, v(1.6 * k, 0.8 * k), DROP_C, v(1, 1, 0.6), 4));
    shotOf(x, y, 1, 2.2, E);
  }
  static void stepShot(Shot sh, double hh) {
    double t = sh.t;
    for (Em e : sh.em) {
      if (e.bursts != null) while (e.bi < e.bursts.length && e.bursts[e.bi][0] <= t + hh) { if (e.bursts[e.bi][0] >= t - 1e-9) for (int i = 0; i < (int) e.bursts[e.bi][1]; i++) make(sh, e); e.bi++; }
      if (e.rate > 0 && t >= e.start && (Double.isNaN(e.end) || t < e.end)) { e.acc += e.rate * hh; while (e.acc >= 1) { e.acc -= 1; make(sh, e); } }
    }
    for (ArrayList<P> L : sh.lay) {
      int w = 0;
      for (int i = 0; i < L.size(); i++) {
        P p = L.get(i); Em e = p.e;
        if (e.gravity != null) { p.vx += e.gravity[0] * hh; p.vy += e.gravity[1] * hh; }
        if (e.drag != 0) { double k = Math.max(0, 1 - e.drag * hh); p.vx *= k; p.vy *= k; }
        if (e.wobble != 0) p.vx += Math.sin(p.age * e.wobbleFreq + p.ph) * e.wobble * hh;
        p.x += p.vx * hh; p.y += p.vy * hh; p.age += hh;
        if (p.age < p.life) L.set(w++, p);
      }
      while (L.size() > w) L.remove(L.size() - 1);
    }
    int n = 0; for (ArrayList<P> L : sh.lay) n += L.size(); sh.live = n; sh.t += hh;
  }
  public static void step(double dt) {
    if (shots.isEmpty()) { live = 0; return; }
    int n = 0; for (Shot s : shots) n += s.live; live = n;
    for (Shot sh : shots) { sh.acc += Math.min(dt, 0.1); int c = 0; while (sh.acc >= h && c++ < 5) { stepShot(sh, h); sh.acc -= h; } }
    shots.removeIf(sh -> !(sh.live > 0 || sh.t < sh.dur * 0.1 + 0.2));
  }
  static String softKey(double soft) { return soft == 0.8 ? "s8" : soft == 0.9 ? "s9" : soft == 1 ? "s10" : "s9"; }
  /** the particles into two painters: normal paint and added light */
  public static void draw(Painter norm, Painter add) {
    for (int L = 0; L < 7; L++) for (Shot sh : shots) {
      ArrayList<P> lay = sh.lay[L]; double sc = sh.sc, szc = sc * sh.kbig;
      for (int i = 0; i < lay.size(); i++) {
        P p = lay.get(i); Em e = p.e; double k = p.age / p.life; if (k >= 1) continue;
        double size = eval(e.size, k) * szc, al = eval(e.alpha, k); if (size <= 0.2 || al <= 0) continue;
        String key = "square".equals(e.shape) ? "sq" : e.soft != 0 ? softKey(e.soft) : "hc"; Art.Tex T = Art.tex("fx:" + key); if (T == null) continue;
        double x = sh.x + sh.sx * p.x * sc, y = sh.y + p.y * sc, r = size / 2, s = size / T.w; double[] c = color(e.col, k);
        (e.additive ? add : norm).tex(new double[][] { { x - r, y - r }, { x + r, y - r }, { x + r, y + r }, { x - r, y + r } }, "fx:" + key, c[0], c[1], c[2], Math.round(Math.min(1, al) * 255), new double[] { s, 0, 0, s, x - r, y - r });
      }
    }
  }
}
