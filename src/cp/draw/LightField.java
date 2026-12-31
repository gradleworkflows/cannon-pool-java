package cp.draw;

import cp.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.*;
import javax.imageio.ImageIO;

/** Sun, moon and lamp light inside a ship, with real shadows. The ship's section is rasterised into solid (hull wall, decks, beams, walls) and open cells; the sun and the moon are marched along their direction and every lamp is
 *  marched to every cell it can reach, so a deck keeps the sun off the room below it, a wall keeps a lamp's glow in its own room, and the sun comes in through a window, a hull door or the open top as a patch of light.
 *  The answer is two small pictures laid over the ship (a dark one and a warm one), smoothed by the graphics card, so the cost per frame is two quads. Built on a worker thread, cached by the ship's geometry and the sun. */
public final class LightField {
  /** off: the old room tint and glow fans */
  public static boolean ON = true, SYNC = false;
  static final double CELL = 3;
  /** set by the GL renderer once the per-pixel light shader has compiled: the field is then not drawn as two quads but sampled by the shader */
  public static boolean GL = false;
  public String dark, warm, litL, litD; public double x0, y0, w, h; public long sig;
  static final HashMap<Long, LightField> DONE = new HashMap<>(); static final ArrayDeque<Long> ORDER = new ArrayDeque<>(); static final HashSet<Long> BUSY = new HashSet<>(); static LightField last;

  static final class Lamp { double x, y, r, str; }

  /** the field for this ship and hour (null until the first one is built; then the newest finished one stays until a better one is ready) */
  public static LightField of(Design d, double hour, double strength, cp.Loose lo) {
    if (d == null || !ON) return null; double[] bx = d.hullBoxNS(); if (bx == null || bx[1] - bx[0] < 40) return null;
    SkyState sk = SkyState.at(hour); ArrayList<Lamp> lamps = lamps(d, lo); double[] key = keyOf(d, sk, strength, lamps, bx); long sig = Arrays.hashCode(key) * 31L + key.length;
    synchronized (DONE) { LightField f = DONE.get(sig); if (f != null) { last = f; return f; } if (BUSY.contains(sig)) return last; BUSY.add(sig); }
    final double[] bxf = bx; Runnable job = () -> { LightField f = null; try { f = build(d, sk, strength, lamps, bxf, sig); } catch (RuntimeException e) { System.err.println("LightField: " + e); }
      synchronized (DONE) { BUSY.remove(sig); if (f != null) { DONE.put(sig, f); ORDER.add(sig); last = f; while (ORDER.size() > 3) { LightField o = DONE.remove(ORDER.poll()); if (o != null) { Art.retire(o.dark); Art.retire(o.warm); Art.retire(o.litL); Art.retire(o.litD); } } } } };
    if (SYNC) { job.run(); synchronized (DONE) { return DONE.get(sig); } } Thread t = new Thread(job, "lightfield"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); t.start(); return last;
  }
  static ArrayList<Lamp> lamps(Design d, cp.Loose lo) {
    ArrayList<Lamp> r = new ArrayList<>(); if (d.furn == null) return r; int fi = -1;
    for (Design.Furn f0 : d.furn) { fi++; Furniture.Type t = Furniture.of(f0.t); double[] L = t == null ? null : Furniture.light(t); if (L == null) continue; boolean lz = lo != null && lo.nf == d.furn.size(); if (lz && (lo.fm[fi] == cp.Loose.GONE || lo.out[fi])) continue;
      double fx = f0.x + (lz ? lo.fx[fi] : 0), fy0 = f0.y + (lz ? lo.fy[fi] : 0); Lamp l = new Lamp(); l.x = fx; l.y = t.hang ? fy0 + t.h * L[2] : fy0 - t.h * L[2]; l.r = L[0]; l.str = L[1]; r.add(l); }
    return r;
  }
  static double[] keyOf(Design d, SkyState sk, double strength, ArrayList<Lamp> lamps, double[] bx) {
    ArrayList<Double> k = new ArrayList<>(); k.add((double) Math.round(sk.sunX * 20)); k.add((double) Math.round(sk.sunE * 20)); k.add((double) Math.round(sk.sunV * 10)); k.add((double) Math.round(sk.moonX * 20)); k.add((double) Math.round(sk.moonE * 20)); k.add((double) Math.round(sk.moonV * 10)); k.add(Math.round(strength * 10) / 10.0);
    for (double v : bx) k.add(v); for (Block b : d.blocks) for (double[] p : b.pts) { k.add(p[0]); k.add(p[1]); } k.add(d.thick);
    for (Design.Deck D : d.decks) { k.add(D.x0); k.add(D.x1); k.add(D.y); k.add(D.t); if (D.pts != null) for (double[] p : D.pts) { k.add(p[0]); k.add(p[1]); } }
    for (Design.Beam b : d.beams) { k.add(b.a[0]); k.add(b.a[1]); k.add(b.b[0]); k.add(b.b[1]); k.add(b.t); } for (Design.Wall b : d.walls) { k.add(b.a[0]); k.add(b.a[1]); k.add(b.b[0]); k.add(b.b[1]); k.add(b.t); for (double[] e : b.doors) { k.add(e[0]); k.add(e[1]); } }
    for (Design.Win w : d.windows) { k.add(w.x); k.add(w.y); k.add(w.w); k.add(w.h); } for (Design.HDoor q : d.hdoors) { k.add(q.x); k.add(q.y); }
    for (Lamp l : lamps) { k.add(Math.round(l.x / 2) * 2.0); k.add(Math.round(l.y / 2) * 2.0); k.add(l.r); k.add(l.str); }
    double[] r = new double[k.size()]; for (int i = 0; i < r.length; i++) r[i] = k.get(i); return r;
  }

  static LightField build(Design d, SkyState sk, double strength, ArrayList<Lamp> lamps, double[] bx, long sig) {
    double m = 24, X0 = bx[0] - m, Y0 = bx[2] - 30, cell = CELL; double WW = bx[1] - bx[0] + 2 * m, HH = bx[3] - bx[2] + 30 + m; while ((WW / cell) * (HH / cell) > 150000) cell *= 1.25;
    int W = (int) Math.ceil(WW / cell), H = (int) Math.ceil(HH / cell); boolean[] solid = new boolean[W * H], inside = new boolean[W * H];
    // ---- the section: hull wall, decks, beams, walls are solid; windows and hull doors are open
    double[][] span = new double[d.blocks.size()][];
    for (int i = 0; i < W; i++) { double px = X0 + (i + 0.5) * cell; for (int b = 0; b < d.blocks.size(); b++) span[b] = d.blocks.get(b).innerSpan(px);
      for (int j = 0; j < H; j++) { double py = Y0 + (j + 0.5) * cell; boolean in = false, air = false;
        for (int b = 0; b < span.length; b++) { if (Geo.pointInPolyAny(d.blocks.get(b).pts, px, py)) { in = true; if (span[b] != null && py > span[b][0] && py < span[b][1]) air = true; } }
        inside[j * W + i] = in; if (in && !air) solid[j * W + i] = true;
        if (!solid[j * W + i]) for (Design.Deck D : d.decks) if (Interior.deckAt(D, px) && Math.abs(py - Interior.dkC(D, px)) <= Interior.dkT(D, px) / 2) { solid[j * W + i] = true; break; } } }
    for (Design.Beam b : d.beams) seg(solid, W, H, X0, Y0, cell, b.a[0], b.a[1], b.b[0], b.b[1], Math.max(1.2, b.t / 2));
    for (Design.Wall wl : d.walls) for (double[] e : wl.solid()) seg(solid, W, H, X0, Y0, cell, wl.a[0] + (wl.b[0] - wl.a[0]) * e[0], wl.a[1] + (wl.b[1] - wl.a[1]) * e[0], wl.a[0] + (wl.b[0] - wl.a[0]) * e[1], wl.a[1] + (wl.b[1] - wl.a[1]) * e[1], Math.max(1.2, wl.t / 2));
    for (Design.Win wn : d.windows) rectOpen(solid, W, H, X0, Y0, cell, wn.x - wn.w / 2 - 3, wn.y - wn.h / 2, wn.x + wn.w / 2 + 3, wn.y + wn.h / 2);          // a window is a hole in the wall (3 px each side: through the whole thickness)
    for (Design.HDoor q : d.hdoors) rectOpen(solid, W, H, X0, Y0, cell, q.x - 9, q.y - Design.HDoor.H, q.x + 9, q.y);
    if (System.getProperty("lf.debug") != null) { try { BufferedImage dbg = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = j * W + i; dbg.setRGB(i, j, solid[c] ? 0xff5030 : inside[c] ? 0x3050ff : 0x203020); } ImageIO.write(dbg, "png", new java.io.File("/tmp/lf_mask.png")); System.out.println("lf mask " + W + "x" + H + " box " + X0 + "," + Y0 + " cell " + cell); } catch (Exception e) { } }
    // ---- the sun and the moon: marched along their direction
    double[] sunL = dirOf(sk.sunX, sk.sunE), moonL = dirOf(sk.moonX, sk.moonE); float[] sc = sk.sunC; double sunI = Math.min(1, sk.sunV) * 0.95, moonI = Math.min(1, sk.moonV) * 0.22 * (0.3 + 0.7 * sk.moonIll);
    float[] sunLit = new float[W * H], moonLit = new float[W * H];
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = j * W + i; if (solid[c]) continue; if (sunI > 0.01) sunLit[c] = ray(solid, W, H, i, j, sunL) ? 0f : 1f; if (moonI > 0.01) moonLit[c] = ray(solid, W, H, i, j, moonL) ? 0f : 1f; }
    float[] sunSoft = blur(sunLit, W, H, 3), sunWide = blur(sunLit, W, H, (int) Math.max(3, 22 / cell)), moonSoft = blur(moonLit, W, H, 2);
    // ---- the lamps: each marched to every cell in its reach (three sample points, so a shadow edge is soft)
    float[] lampR = new float[W * H], lampG = new float[W * H], lampB = new float[W * H];
    for (Lamp l : lamps) { double[][] off = { { 0, 0 }, { -3, -1.5 }, { 3, 1.5 } }; int i0 = (int) Math.max(0, (l.x - l.r - X0) / cell), i1 = (int) Math.min(W - 1, (l.x + l.r - X0) / cell), j0 = (int) Math.max(0, (l.y - l.r - Y0) / cell), j1 = (int) Math.min(H - 1, (l.y + l.r - Y0) / cell);
      for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) { int c = j * W + i; if (solid[c]) continue; double px = X0 + (i + 0.5) * cell, py = Y0 + (j + 0.5) * cell, dd = Math.hypot(px - l.x, py - l.y); if (dd > l.r) continue;
        double vis = 0; for (double[] o : off) vis += clear(solid, W, H, X0, Y0, cell, l.x + o[0], l.y + o[1], px, py) ? 1 : 0; vis /= off.length; if (vis <= 0) continue;
        double fall = Math.pow(1 - dd / l.r, 1.7) * l.str * 1.5 * vis; lampR[c] += (float) (fall * 1.0); lampG[c] += (float) (fall * 0.78); lampB[c] += (float) (fall * 0.48); } }
    // ---- the light of every cell, then the two pictures
    double amb = 0.07 + 0.20 * Math.min(1, sk.sunV); BufferedImage dk = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB), wm = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    float[] lum = new float[W * H], lr = new float[W * H], lg = new float[W * H], lb = new float[W * H];
    for (int c = 0; c < W * H; c++) { double sl = sunSoft[c] * sunI + 0.35 * sunWide[c] * sunI, ml = moonSoft[c] * moonI + 0.2 * moonI;
      double R = amb + sl * sc[0] + ml * 0.80 + lampR[c], G = amb + sl * sc[1] + ml * 0.86 + lampG[c], B = amb + sl * sc[2] + ml * 1.0 + lampB[c]; lr[c] = (float) R; lg[c] = (float) G; lb[c] = (float) B; lum[c] = (float) (0.3 * R + 0.59 * G + 0.11 * B); }
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = j * W + i; double L = lum[c];
      if (solid[c]) { double s = 0, n = 0; for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) { int u = i + a, v = j + b; if (u >= 0 && v >= 0 && u < W && v < H && !solid[v * W + u]) { s += lum[v * W + u]; n++; } } L = n > 0 ? s / n * 0.9 : amb * 0.8; }
      boolean out = !inside[c] && !solid[c]; if (out) L = 1.2;                                                           // outside the hull: open air
      double Lm = 1 - strength + strength * Math.min(1.25, L);                                                            // strength 0: no change; 1: the full light
      int ad = (int) Math.round(255 * Math.max(0, Math.min(0.93, 1 - Lm))); dk.setRGB(i, j, (ad << 24) | (5 << 16) | (7 << 8) | 16);
      double warmA = 0; int wr = 255, wg = 214, wb = 150; double lampL = Math.max(lampR[c], Math.max(lampG[c], lampB[c])); double sunP = (!out && !solid[c]) ? sunSoft[c] * sunI : 0;
      if (lampL > 0.05 || sunP > 0.05) { double wl = Math.min(0.42, lampL * 0.32), ws = Math.min(0.20, sunP * 0.16); warmA = Math.min(0.5, wl + ws) * Math.min(1, strength + 0.3); if (wl + ws > 0) { wr = (int) ((255 * wl + sc[0] * 255 * ws) / (wl + ws)); wg = (int) ((214 * wl + Math.min(1, sc[1] + 0.12) * 255 * ws) / (wl + ws)); wb = (int) ((150 * wl + Math.min(1, sc[2] + 0.25) * 255 * ws) / (wl + ws)); } }
      wm.setRGB(i, j, ((int) Math.round(255 * warmA) << 24) | (Math.min(255, wr) << 16) | (Math.min(255, wg) << 8) | Math.min(255, wb)); }
    LightField f = new LightField(); f.x0 = X0; f.y0 = Y0; f.w = W * cell; f.h = H * cell; f.sig = sig; f.dark = "lite:d:" + Long.toHexString(sig); f.warm = "lite:w:" + Long.toHexString(sig);
    try { ByteArrayOutputStream o = new ByteArrayOutputStream(); ImageIO.write(dk, "png", o); Art.dynamic(f.dark, o.toByteArray(), W, H); o = new ByteArrayOutputStream(); ImageIO.write(wm, "png", o); Art.dynamic(f.warm, o.toByteArray(), W, H); } catch (Exception e) { return null; }
    // ---- the per-pixel light for the GL shader: the colour multiplier (rgb / 1.25) and the way to the strongest light (rg = direction, b = how much of the light it is)
    BufferedImage mi = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB), di = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    float[] lampL = new float[W * H]; for (int c = 0; c < W * H; c++) lampL[c] = Math.max(lampR[c], Math.max(lampG[c], lampB[c])); float[] lampS = blur(lampL, W, H, 2);
    float[] mr = new float[W * H], mg = new float[W * H], mb = new float[W * H], dxs = new float[W * H], dys = new float[W * H], sts = new float[W * H];
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = j * W + i; double R = lr[c], G = lg[c], B = lb[c];
      if (solid[c]) { double sr = 0, sg = 0, sb = 0, n = 0; for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) { int u = i + a, v = j + b; if (u >= 0 && v >= 0 && u < W && v < H && !solid[v * W + u] && inside[v * W + u]) { sr += lr[v * W + u]; sg += lg[v * W + u]; sb += lb[v * W + u]; n++; } } if (n > 0) { R = sr / n; G = sg / n; B = sb / n; } else { R = G = B = amb; } }
      if (!inside[c] && !solid[c]) { R = G = B = 1.0; }
      mr[c] = (float) Math.max(0.05, 1 - strength + strength * Math.min(1.25, R)); mg[c] = (float) Math.max(0.05, 1 - strength + strength * Math.min(1.25, G)); mb[c] = (float) Math.max(0.05, 1 - strength + strength * Math.min(1.25, B));
      double gx = lampS[j * W + Math.min(W - 1, i + 1)] - lampS[j * W + Math.max(0, i - 1)], gy = lampS[Math.min(H - 1, j + 1) * W + i] - lampS[Math.max(0, j - 1) * W + i], gl = Math.hypot(gx, gy);
      double vx = sunL[0] * sunSoft[c] * sunI + moonL[0] * moonSoft[c] * moonI * 2, vy = sunL[1] * sunSoft[c] * sunI + moonL[1] * moonSoft[c] * moonI * 2; if (gl > 1e-5) { double k = Math.min(1.2, lampS[c] * 1.4) / gl; vx += gx * k; vy += gy * k; }
      double vl = Math.hypot(vx, vy); dxs[c] = (float) (vl > 1e-4 ? vx / vl : 0); dys[c] = (float) (vl > 1e-4 ? vy / vl : 0); sts[c] = (float) Math.min(1, vl); }
    {   // the hull planking is drawn a little outside the section too: out to 10 px beyond the air the light fades into daylight, so the wall has one brightness all round and no hard edge
      int D = Math.max(2, (int) Math.ceil(10 / cell)); float[] nr = mr.clone(), ng = mg.clone(), nb = mb.clone();
      for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = j * W + i; if (inside[c] || solid[c]) continue; double best = 1e9; int bc = -1;
        for (int b = -D; b <= D; b++) for (int a = -D; a <= D; a++) { int u = i + a, v = j + b; if (u < 0 || v < 0 || u >= W || v >= H) continue; int c2 = v * W + u; if (!inside[c2] || solid[c2]) continue; double dd = Math.hypot(a, b); if (dd < best) { best = dd; bc = c2; } }
        if (bc >= 0 && best <= D) { double w = 1 - best / (D + 0.5); nr[c] = (float) (mr[c] + (mr[bc] - mr[c]) * w); ng[c] = (float) (mg[c] + (mg[bc] - mg[c]) * w); nb[c] = (float) (mb[c] + (mb[bc] - mb[c]) * w); } }
      mr = nr; mg = ng; mb = nb; }
    mr = blur(mr, W, H, 2); mg = blur(mg, W, H, 2); mb = blur(mb, W, H, 2); sts = blur(sts, W, H, 1);                       // no hard seams: the hull wall, the deck edges and the outside melt into each other
    int fade = Math.max(3, (int) (14 / cell));
    for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) { int c = j * W + i; double e = Math.min(1, Math.min(Math.min(i, W - 1 - i), Math.min(j, H - 1 - j)) / (double) fade);        // at the picture's border the light comes back to plain daylight
      double R = mr[c] + (1 - mr[c]) * (1 - e), G = mg[c] + (1 - mg[c]) * (1 - e), B = mb[c] + (1 - mb[c]) * (1 - e); double st = sts[c] * e;
      mi.setRGB(i, j, (255 << 24) | ((int) Math.round(255 * Math.min(1.25, R) / 1.25) << 16) | ((int) Math.round(255 * Math.min(1.25, G) / 1.25) << 8) | (int) Math.round(255 * Math.min(1.25, B) / 1.25));
      di.setRGB(i, j, (255 << 24) | ((int) Math.round(255 * (dxs[c] * 0.5 + 0.5)) << 16) | ((int) Math.round(255 * (dys[c] * 0.5 + 0.5)) << 8) | (int) Math.round(255 * st)); }
    f.litL = "lite:l:" + Long.toHexString(sig); f.litD = "lite:v:" + Long.toHexString(sig);
    try { ByteArrayOutputStream o = new ByteArrayOutputStream(); ImageIO.write(mi, "png", o); Art.dynamic(f.litL, o.toByteArray(), W, H); o = new ByteArrayOutputStream(); ImageIO.write(di, "png", o); Art.dynamic(f.litD, o.toByteArray(), W, H); } catch (Exception e) { return null; }
    f.cell = cell; return f;
  }
  double cell = CELL;
  /** the unit vector from a point toward the sun / moon in the side view (x to the right, y down) */
  public static double[] dirOf(float x, float e) { double dx = (x - 0.5) * 2.0, dy = -(0.22 + Math.max(0, e) * 1.3), n = Math.hypot(dx, dy); return new double[] { dx / n, dy / n }; }
  static void seg(boolean[] s, int W, int H, double X0, double Y0, double cell, double ax, double ay, double bx, double by, double r) {
    double len = Math.hypot(bx - ax, by - ay); int n = (int) Math.max(1, Math.ceil(len / (cell * 0.6))); int rr = (int) Math.ceil(r / cell);
    for (int k = 0; k <= n; k++) { double t = (double) k / n, px = ax + (bx - ax) * t, py = ay + (by - ay) * t; int ci = (int) Math.floor((px - X0) / cell), cj = (int) Math.floor((py - Y0) / cell);
      for (int a = -rr; a <= rr; a++) for (int b = -rr; b <= rr; b++) { int u = ci + a, v = cj + b; if (u < 0 || v < 0 || u >= W || v >= H) continue; double cx = X0 + (u + 0.5) * cell, cy = Y0 + (v + 0.5) * cell; if (Math.hypot(cx - px, cy - py) <= Math.max(r, cell * 0.5)) s[v * W + u] = true; } }
  }
  static void rectOpen(boolean[] s, int W, int H, double X0, double Y0, double cell, double ax, double ay, double bx, double by) {
    for (int j = (int) Math.max(0, (ay - Y0) / cell); j <= (int) Math.min(H - 1, (by - Y0) / cell); j++) for (int i = (int) Math.max(0, (ax - X0) / cell); i <= (int) Math.min(W - 1, (bx - X0) / cell); i++) s[j * W + i] = false;
  }
  /** does the way from this cell toward (dx, dy) meet something solid before it leaves the picture? */
  static boolean ray(boolean[] s, int W, int H, int i, int j, double[] L) {
    double x = i + 0.5, y = j + 0.5; for (int k = 0; k < 4000; k++) { x += L[0] * 0.5; y += L[1] * 0.5; int u = (int) Math.floor(x), v = (int) Math.floor(y); if (u < 0 || v < 0 || u >= W || v >= H) return false; if (k >= 4 && s[v * W + u]) return true; } return false;       // the first 2 cells are the wall's own skin: no self-shadow teeth along a slanted hull
  }
  /** is the straight way from the lamp to the point free of solid cells? */
  static boolean clear(boolean[] s, int W, int H, double X0, double Y0, double cell, double ax, double ay, double bx, double by) {
    double len = Math.hypot(bx - ax, by - ay); int n = (int) Math.max(1, Math.ceil(len / cell)); int lu = (int) Math.floor((bx - X0) / cell), lv = (int) Math.floor((by - Y0) / cell);
    for (int k = 1; k < n; k++) { double t = (double) k / n; int u = (int) Math.floor((ax + (bx - ax) * t - X0) / cell), v = (int) Math.floor((ay + (by - ay) * t - Y0) / cell); if (u < 0 || v < 0 || u >= W || v >= H) return true; if ((u != lu || v != lv) && s[v * W + u]) return false; }
    return true;
  }
  static float[] blur(float[] a, int W, int H, int r) {
    float[] t = new float[a.length], o = new float[a.length];
    for (int j = 0; j < H; j++) { double s = 0; for (int i = -r; i <= r; i++) s += a[j * W + Math.max(0, Math.min(W - 1, i))]; for (int i = 0; i < W; i++) { t[j * W + i] = (float) (s / (2 * r + 1)); s += a[j * W + Math.min(W - 1, i + r + 1)] - a[j * W + Math.max(0, i - r)]; } }
    for (int i = 0; i < W; i++) { double s = 0; for (int j = -r; j <= r; j++) s += t[Math.max(0, Math.min(H - 1, j)) * W + i]; for (int j = 0; j < H; j++) { o[j * W + i] = (float) (s / (2 * r + 1)); s += t[Math.min(H - 1, j + r + 1) * W + i] - t[Math.max(0, j - r) * W + i]; } }
    return o;
  }

  /** from the coordinates the mesh is drawn in to this field's pictures: u = m0 x + m2 y + m4, v = m1 x + m3 y + m5 */
  public double[] uvMap(Gfx.Tf tf) {
    double[] o = tf.at(x0, y0), ex = tf.at(x0 + w, y0), ey = tf.at(x0, y0 + h); double ax = ex[0] - o[0], ay = ex[1] - o[1], bx = ey[0] - o[0], by = ey[1] - o[1], det = ax * by - ay * bx; if (Math.abs(det) < 1e-9) return null;
    double ia = by / det, ic = -bx / det, ib = -ay / det, id = ax / det;                       // inverse of [[ax, bx], [ay, by]]
    return new double[] { ia, ib, ic, id, -(ia * o[0] + ic * o[1]), -(ib * o[0] + id * o[1]) };
  }
  /** lay the field over the ship: the dark picture, then the warm one (flicker: the warm one breathes a little) */
  public void draw(Painter dr, Gfx.Tf tf, double flick) {
    double[] o = tf.at(x0, y0), eu = tf.at(x0 + cell, y0), ev = tf.at(x0, y0 + cell); double[] m = { eu[0] - o[0], eu[1] - o[1], ev[0] - o[0], ev[1] - o[1], o[0], o[1] };
    double[][] P = Gfx.map(tf, new double[][] { { x0, y0 }, { x0 + w, y0 }, { x0 + w, y0 + h }, { x0, y0 + h } });
    dr.tex(P, dark, 255, 255, 255, 255, m); dr.tex(P, warm, 255, 255, 255, 255 * flick, m);
  }
}
