package cp.draw;

import cp.*;
import cp.Data.*;
import java.util.*;
import static cp.Geo.clamp;

/** gfx.js: the shapes of the game (blocks, bands, guns, ropes, windows ...) put onto a Painter. Colours are {r,g,b}. tf (may be null) maps the shape's points to the painter's space. */
public final class Gfx {
  public interface Tf { double[] at(double x, double y); }
  static final double RAD = Math.PI / 180;
  public static double GA = 255;                           // opacity of the gun drawing
  public static final double[] WHITE = { 255, 255, 255 };
  public static final double[][] BAND_COLS = { { 34, 34, 38 }, { 214, 170, 62 }, { 232, 228, 214 }, { 172, 44, 40 }, { 48, 84, 150 }, { 52, 120, 70 }, { 214, 120, 40 }, { 128, 132, 140 }, { 236, 196, 70 }, { 100, 56, 130 } };
  public static final double[] POLE = { 104, 72, 42 }, YARD = { 84, 58, 34 }, SAIL = { 238, 230, 208 }, FOLD = { 176, 168, 142 }, FLAG = { 196, 44, 44 }, HOLE = { 58, 46, 36 };

  public static double[] c(double r, double g, double b) { return new double[] { r, g, b }; }
  public static double[] rgb(double[] c, double k) { return new double[] { Math.round(clamp(c[0] * k, 0, 255)), Math.round(clamp(c[1] * k, 0, 255)), Math.round(clamp(c[2] * k, 0, 255)) }; }
  public static double[] pt(Tf tf, double x, double y) { return tf != null ? tf.at(x, y) : new double[] { x, y }; }
  public static double[][] map(Tf tf, double[][] P) { if (tf == null) return P; double[][] r = new double[P.length][]; for (int i = 0; i < P.length; i++) r[i] = tf.at(P[i][0], P[i][1]); return r; }
  static double h(double x, double y) { return Math.abs(Math.sin(x * 12.9898 + y * 78.233) * 43758.5453) % 1; }

  /** a polygon of the structural material w (a timber or a metal) in its seamless tile: the grain runs along ang (radians, in the ship's own frame), one tile pixel is sc units; shade darkens or lightens it (1 = as is). Without the tile it is a flat colour. */
  public static void tpoly(Painter dr, double[][] P, int w, double[] flat, double shade, double alpha, Tf tf, double ang, double sc) {
    if (Art.tex("stex:" + w) == null || tf == null) { poly(dr, P, rgb(flat, shade), alpha, tf); return; }
    sc *= 128.0 / Math.max(1, Art.tex("stex:" + w).w);              // the tiles are 256 px now: keep the size of the picture on the ship
    double c = Math.cos(ang) * sc, sn = Math.sin(ang) * sc, ox = P[0][0], oy = P[0][1];
    double[] o = tf.at(ox, oy), u = tf.at(ox + c, oy + sn), v = tf.at(ox - sn, oy + c);
    double k = clamp(255 * shade, 0, 255); dr.tex(map(tf, P), "stex:" + w, k, k, k, alpha, new double[] { u[0] - o[0], u[1] - o[1], v[0] - o[0], v[1] - o[1], o[0], o[1] });
  }
  public static void poly(Painter dr, double[][] P, double[] col, double alpha, Tf tf) { dr.fill(map(tf, P), col[0], col[1], col[2], alpha); }
  /** every wooden or iron edge and bar is drawn with the real picture, not a flat colour (set false to compare) */
  public static boolean texLines = true;
  static boolean edgeTex(Painter dr, double x1, double y1, double x2, double y2, double th, double[] col, Tf tf) {
    double mx = Math.max(col[0], Math.max(col[1], col[2])), mn = Math.min(col[0], Math.min(col[1], col[2]));
    boolean wood = mx < 175 && col[0] > col[2] + 12 && col[0] >= col[1] && mx > 20, iron = mx < 170 && mx - mn < 22 && mx > 25;
    if (!wood && !iron) return false;
    double dx = x2 - x1, dy = y2 - y1, l = Jx.hypot(dx, dy); if (l < 0.05) return false;
    if (iron) return GfxCloth.band(dr, "metal", (x1 + x2) / 2, (y1 + y2) / 2, -dy / l, dx / l, th, l + 0.5, tf, 255);
    double nx = -dy / l * th / 2, ny = dx / l * th / 2;
    return GfxCloth.sparFill(dr, new double[][] { { x1 + nx, y1 + ny }, { x2 + nx, y2 + ny }, { x2 - nx, y2 - ny }, { x1 - nx, y1 - ny } }, "mast", col, tf, x1, y1, 1, 0, 255);
  }
  public static void line(Painter dr, double x1, double y1, double x2, double y2, double th, double[] col, double alpha, Tf tf) {
    if (texLines && alpha >= 250 && th >= 0.7 && edgeTex(dr, x1, y1, x2, y2, th, col, tf)) return;
    if (tf != null) { double[] a = tf.at(x1, y1), b = tf.at(x2, y2); double[] o0 = tf.at(0, 0), u0 = tf.at(1, 0); double k = Jx.hypot(u0[0] - o0[0], u0[1] - o0[1]); x1 = a[0]; y1 = a[1]; x2 = b[0]; y2 = b[1]; th *= k; }
    double dx = x2 - x1, dy = y2 - y1, l = Jx.hypot(dx, dy); if (l == 0) l = 1; double nx = (-dy / l) * th / 2, ny = (dx / l) * th / 2;
    poly(dr, new double[][] { { x1 + nx, y1 + ny }, { x2 + nx, y2 + ny }, { x2 - nx, y2 - ny }, { x1 - nx, y1 - ny } }, col, alpha, null);
  }
  public static double[][] ribbonPoly(double[][] P, double th) {
    int n = P.length; double[][] r = new double[2 * n][];
    for (int i = 0; i < n; i++) {
      double[] p0 = P[Math.max(0, i - 1)], p1 = P[Math.min(n - 1, i + 1)]; double dx = p1[0] - p0[0], dy = p1[1] - p0[1], l = Jx.hypot(dx, dy); if (l == 0) l = 1; double nx = -dy / l * th / 2, ny = dx / l * th / 2;
      r[i] = new double[] { P[i][0] + nx, P[i][1] + ny }; r[2 * n - 1 - i] = new double[] { P[i][0] - nx, P[i][1] - ny };
    }
    return r;
  }
  public static void ribbon(Painter dr, double[][] P, double th, double[] col, double alpha, Tf tf) { if (P.length < 2) return; poly(dr, ribbonPoly(P, th), col, alpha, tf); }
  public static void ribbonLoop(Painter dr, double[][] P, double th, double[] col, double alpha, Tf tf) {
    int n = P.length; if (n < 3) return;
    ArrayList<Integer> cor = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      double[] a = P[(i + n - 1) % n], b = P[i], c = P[(i + 1) % n]; double z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]), d = (b[0] - a[0]) * (c[0] - b[0]) + (b[1] - a[1]) * (c[1] - b[1]);
      if (Math.abs(Math.atan2(z, d)) > 0.7) cor.add(i);
    }
    if (cor.size() < 2) { cor.clear(); cor.add(0); cor.add(n >> 1); }
    for (int k = 0; k < cor.size(); k++) {
      int a = cor.get(k), b = cor.get((k + 1) % cor.size()); ArrayList<double[]> ln = new ArrayList<>();
      for (int i = a; ; i = (i + 1) % n) { ln.add(P[i]); if (i == b && ln.size() > 1) break; if (ln.size() > n + 1) break; }
      if (ln.size() >= 2) ribbon(dr, ln.toArray(new double[0][]), th, col, alpha, tf);
    }
  }
  public static void circle(Painter dr, double x, double y, double r, double[] col, double alpha, Tf tf, int n) {
    int k = n > 0 ? n : 14; double[][] pts = new double[k][];
    for (int i = 0; i < k; i++) pts[i] = new double[] { x + Math.cos(((double) i / k) * 2 * Math.PI) * r, y + Math.sin(((double) i / k) * 2 * Math.PI) * r };
    poly(dr, pts, col, alpha, tf);
  }

  // ---------- wood
  public static double[] texMatrix(Tf tf) { double[] o = tf.at(0, 0), u = tf.at(1, 0), v = tf.at(0, 1); return new double[] { u[0] - o[0], u[1] - o[1], v[0] - o[0], v[1] - o[1], o[0], o[1] }; }
  public static final double[] IDM = { 1, 0, 0, 1, 0, 0 };
  static double[] tintOf(double[] t) { return t != null ? t : WHITE; }
  public static double[] woodAvg(int i, double[] tint) { if (i >= Art.METAL_TEX) return Timbers.structOf(i - Art.METAL_TEX).col; double[] w = Art.WOOD.size() > (i >= 100 ? i - 100 : i) ? Art.wood(i).avg : new double[] { 140, 100, 60 }, t = tintOf(tint); return new double[] { w[0] * t[0] / 255, w[1] * t[1] / 255, w[2] * t[2] / 255 }; }
  static String woodKey(int i) { return i >= Art.METAL_TEX ? "stex:" + (i - Art.METAL_TEX) : "wood:" + (i >= 100 ? i - 100 : i); }
  /** false if the picture is not there */
  public static boolean texPoly(Painter dr, double[][] P, int tex, double[] tint, double k, double alpha, double[] m, Tf tf) {
    if (Art.tex(woodKey(tex)) == null) return false;
    if (Art.woodVert(tex) && m != null) m = new double[] { m[2], m[3], m[0], m[1], m[4], m[5] };
    double[] c = tintOf(tint);
    dr.tex(map(tf, P), woodKey(tex), Math.round(clamp(c[0] * k, 0, 255)), Math.round(clamp(c[1] * k, 0, 255)), Math.round(clamp(c[2] * k, 0, 255)), alpha, m);
    return true;
  }
  /** hull planks (strakes) follow the hull: the plank rows run between the sheer line and the keel line and so curve with them and come together toward the bow and stern, as on a real ship (off: straight planks) */
  /** how big the planks are against the picture of the wood (1 = as drawn; smaller = more, thinner planks) */
  public static double PLANK = Double.parseDouble(System.getProperty("cp.plankscale", "0.42"));
  static double[] scaleM(double[] m) { return m == null ? null : new double[] { m[0] * PLANK, m[1] * PLANK, m[2] * PLANK, m[3] * PLANK, m[4], m[5] }; }
  public static boolean STRAKES = !"false".equals(System.getProperty("cp.strakes"));
  /** one triangle with its picture (tu, tv in picture pixels at each corner) laid on exactly */
  static void plankTri(Painter dr, String key, long r, long g, long b, double alpha, double[] m, Tf tf, double[] P0, double[] P1, double[] P2, double u0, double v0, double u1, double v1, double u2, double v2) {
    double a11 = u1 - u0, a12 = u2 - u0, a21 = v1 - v0, a22 = v2 - v0, det = a11 * a22 - a12 * a21; if (Math.abs(det) < 1e-9) return;
    double ia = a22 / det, ib = -a21 / det, ic = -a12 / det, id = a11 / det;      // picture -> triangle coordinates (s, t)
    double e1x = P1[0] - P0[0], e1y = P1[1] - P0[1], e2x = P2[0] - P0[0], e2y = P2[1] - P0[1];
    double Lux = e1x * ia + e2x * ib, Luy = e1y * ia + e2y * ib, Lvx = e1x * ic + e2x * id, Lvy = e1y * ic + e2y * id;     // picture -> world, per picture axis
    double ox = P0[0] - Lux * u0 - Lvx * v0, oy = P0[1] - Luy * u0 - Lvy * v0;
    double[] mm = { m[0] * Lux + m[2] * Luy, m[1] * Lux + m[3] * Luy, m[0] * Lvx + m[2] * Lvy, m[1] * Lvx + m[3] * Lvy, m[0] * ox + m[2] * oy + m[4], m[1] * ox + m[3] * oy + m[5] };
    dr.tex(map(tf, new double[][] { P0, P1, P2 }), key, r, g, b, alpha, mm);
  }
  /** the hull's roundness: light along the upper part, darker toward the keel (the surface turns down), darker toward the bow and stern (it turns away) */
  /** the light picture of the hull being drawn (set by whoever draws a hull; null = a plain gradient) */
  public static HullLight LIT;
  public static boolean SHADE = !"false".equals(System.getProperty("cp.hullshade"));
  static double lerpAt(double[] X, double[] V, int n, double x) { if (x <= X[0]) return V[0]; for (int j = 0; j + 1 < n; j++) if (x <= X[j + 1]) { double d = X[j + 1] - X[j]; return d < 1e-9 ? V[j] : V[j] + (V[j + 1] - V[j]) * (x - X[j]) / d; } return V[n - 1]; }
  /** the piece of the hull between x = xa..xb and the fractions fa..fb of the way from the sheer line down to the keel line */
  static double[][] hullStrip(double[] X, double[] T, double[] B, int n, double xa, double xb, double fa, double fb) {
    java.util.ArrayList<double[]> top = new java.util.ArrayList<>(), bot = new java.util.ArrayList<>(); java.util.ArrayList<Double> xs = new java.util.ArrayList<>(); xs.add(xa); for (int j = 0; j < n; j++) if (X[j] > xa + 1e-6 && X[j] < xb - 1e-6) xs.add(X[j]); xs.add(xb);
    for (double x : xs) { double t = lerpAt(X, T, n, x), b = lerpAt(X, B, n, x); top.add(new double[] { x, t + (b - t) * fa }); bot.add(new double[] { x, t + (b - t) * fb }); }
    java.util.Collections.reverse(bot); top.addAll(bot); return top.toArray(new double[0][]);
  }
  static void hullShade(Painter dr, double[] X0, double[] T0, double[] B0, int n0, double[][] P, double alpha, Tf tf, double[] M1) {
    // few columns are enough for the shading: the hull's corners and one every ~28 px (keeps the pieces cheap to fill)
    java.util.TreeSet<Double> cs = new java.util.TreeSet<>(); for (double[] q : P) cs.add(q[0]); double xa0 = X0[0], xb0 = X0[n0 - 1]; for (double x = xa0 + 28; x < xb0 - 14; x += 28) cs.add(x);
    int n = cs.size(); double[] X = new double[n], T = new double[n], B = new double[n]; int ci = 0; for (double x : cs) { X[ci] = x; T[ci] = lerpAt(X0, T0, n0, x); B[ci] = lerpAt(X0, B0, n0, x); ci++; }
    double x0 = X[0], x1 = X[n - 1], w = x1 - x0; if (!shadeTex()) return;
    for (int j = 0; j + 1 < n; j++) { double dx = X[j + 1] - X[j]; if (dx < 1e-6) continue;           // the picture of the light going down the hull, one pair of triangles per column
      double[] TL = { X[j], T[j] }, TR = { X[j + 1], T[j + 1] }, BL = { X[j], B[j] }, BR = { X[j + 1], B[j + 1] };
      plankTri(dr, "hull:shade", 255, 255, 255, alpha, M1, tf, TL, TR, BL, 0, 0, 4, 0, 0, 64);
      plankTri(dr, "hull:shade", 255, 255, 255, alpha, M1, tf, BR, BL, TR, 4, 64, 0, 64, 4, 0); }
    double cap = Math.min(0.22 * w, 90); if (cap < 8) return;       // the ends: the hull turns away
    for (int e = 0; e < 2; e++) { double xa = e == 0 ? x0 : x1 - cap, xb = e == 0 ? x0 + cap : x1; double[][] q = hullStrip(X, T, B, n, xa, xb, 0, 1);
      double sg = e == 0 ? 1 : -1, ox = e == 0 ? x0 : x1, sc = cap / 64 * sg;
      double[] mm = { M1[0] * sc, M1[1] * sc, M1[2], M1[3], M1[0] * ox + M1[4], M1[1] * ox + M1[5] };
      dr.tex(map(tf, q), "hull:cap", 255, 255, 255, alpha, mm); }
  }
  static boolean shadeTex() {
    if (Art.tex("hull:shade") != null) return true;
    try {
      java.awt.image.BufferedImage v = new java.awt.image.BufferedImage(4, 64, 2), c = new java.awt.image.BufferedImage(64, 4, 2);
      for (int y = 0; y < 64; y++) { double f = (y + 0.5) / 64, d = 0.70 * Math.pow(Math.max(0, (f - 0.18) / 0.82), 1.25), h = f < 0.40 ? 0.14 * Math.sin(Math.PI * f / 0.40) : 0, a = h + d * (1 - h);
        double wl = a > 1e-6 ? h / a : 0; int r = (int) Math.round(255 * wl + 6 * (1 - wl)), g = (int) Math.round(238 * wl + 8 * (1 - wl)), b = (int) Math.round(205 * wl + 16 * (1 - wl)), al = (int) Math.round(255 * a);
        for (int x = 0; x < 4; x++) v.setRGB(x, y, al << 24 | r << 16 | g << 8 | b); }
      for (int x = 0; x < 64; x++) { double u = (x + 0.5) / 64, d = 0.46 * (1 - u) * (1 - u); int al = (int) Math.round(255 * d); for (int y = 0; y < 4; y++) c.setRGB(x, y, al << 24 | 6 << 16 | 8 << 8 | 16); }
      java.io.ByteArrayOutputStream o1 = new java.io.ByteArrayOutputStream(), o2 = new java.io.ByteArrayOutputStream(); javax.imageio.ImageIO.write(v, "png", o1); javax.imageio.ImageIO.write(c, "png", o2);
      Art.dynamic("hull:shade", o1.toByteArray(), 4, 64); Art.dynamic("hull:cap", o2.toByteArray(), 64, 4); return true;
    } catch (Exception e) { return false; }
  }
  public static boolean plankPoly(Painter dr, double[][] P, int tex, double[] tint, double k, double alpha, double[] m, Tf tf) {
    if (!STRAKES || m == null || P.length < 4 || tex >= Art.METAL_TEX || Art.woodVert(tex) || Art.tex(woodKey(tex)) == null) return false;
    double x0 = 1e18, x1 = -1e18; for (double[] p : P) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); }
    double wdt = x1 - x0; if (wdt < 50) return false;
    java.util.TreeSet<Double> xs = new java.util.TreeSet<>(); for (double[] p : P) xs.add(p[0]); double step = Math.max(8, wdt / 90); for (double x = x0 + step; x < x1 - step * 0.5; x += step) xs.add(x);
    int n = xs.size(); double[] X = new double[n], T = new double[n], B = new double[n]; int i = 0;
    for (double x : xs) { X[i] = x; double lo = 1e18, hi = -1e18; boolean any = false;
      for (int e = 0; e < P.length; e++) { double[] a = P[e], b = P[(e + 1) % P.length];
        if (a[0] == b[0]) { if (Math.abs(a[0] - x) < 1e-9) { lo = Math.min(lo, Math.min(a[1], b[1])); hi = Math.max(hi, Math.max(a[1], b[1])); any = true; } continue; }
        if ((x < Math.min(a[0], b[0]) - 1e-9) || (x > Math.max(a[0], b[0]) + 1e-9)) continue; double y = a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0]); lo = Math.min(lo, y); hi = Math.max(hi, y); any = true; }
      if (!any) return false; T[i] = lo; B[i] = hi; i++; }
    double area = 0, sa = 0; for (int e = 0; e < P.length; e++) { double[] a = P[e], b = P[(e + 1) % P.length]; area += a[0] * b[1] - b[0] * a[1]; } area = Math.abs(area) / 2;
    for (int j = 0; j + 1 < n; j++) sa += (X[j + 1] - X[j]) * ((B[j] - T[j]) + (B[j + 1] - T[j + 1])) / 2;
    if (area < 1 || Math.abs(sa - area) > 0.04 * area) return false;       // a hollow or ragged piece: plain planks
    double hn = sa / wdt; if (hn < 12) return false;
    double[] c = tintOf(tint); String key = woodKey(tex); long r = Math.round(clamp(c[0] * k, 0, 255)), g = Math.round(clamp(c[1] * k, 0, 255)), bl = Math.round(clamp(c[2] * k, 0, 255));
    for (int j = 0; j + 1 < n; j++) {
      double dx = X[j + 1] - X[j]; if (dx < 1e-6) continue;
      double[] TL = { X[j], T[j] }, TR = { X[j + 1], T[j + 1] }, BL = { X[j], B[j] }, BR = { X[j + 1], B[j + 1] };
      plankTri(dr, key, r, g, bl, alpha, m, tf, TL, TR, BL, X[j] / PLANK, 0, X[j + 1] / PLANK, 0, X[j] / PLANK, hn / PLANK);        // every plank triangle has the picture laid on it exactly: no steps where the hull rises fast
      plankTri(dr, key, r, g, bl, alpha, m, tf, BR, BL, TR, X[j + 1] / PLANK, hn / PLANK, X[j] / PLANK, hn / PLANK, X[j + 1] / PLANK, 0);
    }
    if (SHADE) { HullLight hl = LIT; if (hl != null && Art.tex(hl.key) != null) { double st = hl.step; double[] mm = { m[0] * st, m[1] * st, m[2] * st, m[3] * st, m[0] * hl.x0 + m[2] * hl.y0 + m[4], m[1] * hl.x0 + m[3] * hl.y0 + m[5] }; dr.tex(map(tf, P), hl.key, 255, 255, 255, alpha, mm); } else hullShade(dr, X, T, B, n, P, alpha, tf, m); }
    return true;
  }
  /** how a block looks: tex (-1 = flat), cl (sail picture or -1), tint, m (texture matrix), inner/fresh edge flags */
  public static final class Look { public int tex = -1, cl = -1; public double[] tint, m; public boolean[] inner, fresh; }

  public static void freshBands(Painter dr, double[][] P, Look look, double[] base, double k, double a, Tf tf) {
    boolean[] fr = look != null ? look.fresh : null, inner = look != null ? look.inner : null; if (fr == null) return;
    double cx = 0, cy = 0; for (double[] p : P) { cx += p[0]; cy += p[1]; } cx /= P.length; cy /= P.length;
    double[] raw = { Math.min(255, base[0] * 0.3 + 178), Math.min(255, base[1] * 0.3 + 152), Math.min(255, base[2] * 0.3 + 108) };
    for (int i = 0; i < P.length; i++) {
      if (!fr[i] || (inner != null && inner[i])) continue;
      double[] A = P[i], B = P[(i + 1) % P.length]; double dx = B[0] - A[0], dy = B[1] - A[1], L = Jx.hypot(dx, dy); if (L < 2) continue;
      double nx = -dy / L, ny = dx / L; if (nx * (cx - (A[0] + B[0]) / 2) + ny * (cy - (A[1] + B[1]) / 2) < 0) { nx = -nx; ny = -ny; }
      int n = (int) clamp(Math.ceil(L / 6), 2, 12); double[][] out = new double[n + 1][], inn = new double[n + 1][], wide = new double[n + 1][];
      for (int j = 0; j <= n; j++) {
        double t = (double) j / n, x = A[0] + dx * t, y = A[1] + dy * t, hh = h(x, y);
        double w = (j == 0 || j == n) ? 1.2 : 3 + 6 * hh, w2 = w * 1.7 + 3;
        out[j] = new double[] { x, y }; inn[j] = new double[] { x + nx * w, y + ny * w }; wide[j] = new double[] { x + nx * w2, y + ny * w2 };
      }
      poly(dr, cat(out, rev(wide)), rgb(raw, k * 0.85), Math.round(a * 0.5), tf);
      poly(dr, cat(out, rev(inn)), rgb(raw, Math.max(0.9, k * 1.1)), a, tf);
    }
  }
  static double[][] rev(double[][] a) { double[][] r = new double[a.length][]; for (int i = 0; i < a.length; i++) r[i] = a[a.length - 1 - i]; return r; }
  static double[][] cat(double[][] a, double[][] b) { double[][] r = Arrays.copyOf(a, a.length + b.length); System.arraycopy(b, 0, r, a.length, b.length); return r; }

  /** the fort's texture for a material, or null */
  static String fortTile(String mat) { if (mat == null) return null; switch (mat) { case "stone": return "fort:stone"; case "bedrock": return "fort:rock"; case "tile": return "fort:roof"; case "gate": return "fort:gate"; case "floor": return "fort:floor"; case "turf": return "fort:turf"; case "darkstone": return "fort:dark"; default: return null; } }
  /** one column of an island's ground, drawn like the harbour terrain: the ground shader's sand, earth, rock and stone layers, and the grass fringe on the gentle top */
  /** set while a fort is drawn: the smoothed ground height the layers mix by */
  public static java.util.function.DoubleUnaryOperator GROUND_SHADE;
  static void groundColumn(Batch2 dr, double[][] P, Tf tf) {
    double[][] Q = map(tf, P); double ha = -P[0][1], hb = -P[1][1], sc = tf != null ? Math.abs(texMatrix(tf)[0]) : 1, camX = P[0][0] * sc - Q[0][0], camY = P[0][1] * sc - Q[0][1], slope = Math.abs(hb - ha) / Math.max(1e-6, P[1][0] - P[0][0]);
    double haS = GROUND_SHADE != null ? GROUND_SHADE.applyAsDouble(P[0][0]) : ha, hbS = GROUND_SHADE != null ? GROUND_SHADE.applyAsDouble(P[1][0]) : hb;
    dr.ground(Q[0][0], Q[0][1], Q[1][0], Q[1][1], ha, hb, haS, hbS, Q[2][1], camX, camY, sc);
    if (slope <= 1.0 && ha >= 28 && hb >= 28) grassFringe(dr, Q[0][0], Q[0][1], Q[1][0], Q[1][1], P[0][0], sc);
  }
  /** the grass blades along one column of ground surface from screen (xa, ya) to (xb, yb), turned with the slope; wx is the world x of the first end (so the blades tile), sc the scale. Used by the fort and the harbour islands alike */
  public static void grassFringe(Batch2 dr, double xa, double ya, double xb, double yb, double wx, double sc) {
    if (Art.tex("fort:grassfringe") == null) return;
    double dx = xb - xa, dy = yb - ya, L = Math.max(1e-6, Math.hypot(dx, dy)), tx = dx / L, ty = dy / L, nx = ty, ny = -tx, up = 40 * sc, cut = 3 * sc, dn = 6 * sc;       // the quad starts 3 px below the picture's edge so filtering never wraps to its opaque bottom row
    double[][] G = { { xa + nx * (up - cut), ya + ny * (up - cut) }, { xb + nx * (up - cut), yb + ny * (up - cut) }, { xb - nx * dn, yb - ny * dn }, { xa - nx * dn, ya - ny * dn } };
    dr.tex(G, "fort:grassfringe", 255, 255, 255, 255, new double[] { sc * tx, sc * ty, -sc * nx, -sc * ny, xa + nx * up - sc * tx * wx, ya + ny * up - sc * ty * wx });
  }
  static double fortScale(String k) { switch (k) { case "fort:stone": case "fort:dark": return 0.42; case "fort:roof": return 0.45; case "fort:gate": case "fort:floor": return 0.55; case "fort:turf": return 0.7; default: return 1.2; } }
  public static void block(Painter dr, double[][] P, String mat, double hpf, Tf tf, double alpha, Look look) {
    if ("void".equals(mat)) return;                               // the empty inside of a fort tower
    boolean[] inner = look != null ? look.inner : null;
    double k = 0.45 + 0.55 * clamp(hpf, 0, 1), a = alpha, th = 1.8;
    if (look != null && look.cl >= 0 && look.m != null && GfxCloth.sailPoly(dr, P, look.cl, look.tint, k, a, look.m, tf)) {
      for (int i = 0; i < P.length; i++) { if (inner != null && inner[i]) continue; double[] q = P[(i + 1) % P.length]; line(dr, P[i][0], P[i][1], q[0], q[1], 0.9, rgb(FOLD, k * 0.85), a, tf); }
      return;
    }
    if ("bedrock".equals(mat) && P.length == 4 && dr instanceof Batch2 && Art.tex("port:S_ground_dirt") != null) { groundColumn((Batch2) dr, P, tf); return; }
    String fk = fortTile(mat);
    if (fk != null && (look == null || look.tex < 0) && Art.tex(fk) != null) {                                   // the fort's own stone, rock, roof, gate and turf pictures: one picture pixel is one world pixel
      double[] m = look != null && look.m != null ? look.m : tf != null ? texMatrix(tf) : new double[] { 1, 0, 0, 1, 0, 0 };
      double sc = fortScale(fk); m = new double[] { m[0] * sc, m[1] * sc, m[2] * sc, m[3] * sc, m[4], m[5] };      // the pictures are drawn smaller than their pixels: bricks of a fort are small
      dr.tex(map(tf, P), fk, Math.round(255 * k), Math.round(255 * k), Math.round(255 * k), alpha, m);
      double[] ec = rgb(Data.MATS.get(mat).col, k * 0.42);
      for (int i = 0; i < P.length; i++) { if (inner != null && inner[i]) continue; double[] q = P[(i + 1) % P.length]; line(dr, P[i][0], P[i][1], q[0], q[1], 1.2, ec, a, tf); }
      return;
    }
    int tex = look != null && look.tex >= 0 && look.m != null ? look.tex : -1;
    if (tex >= 0 && (plankPoly(dr, P, tex, look.tint, k, a, look.m, tf) || texPoly(dr, P, tex, look.tint, k, a, STRAKES ? scaleM(look.m) : look.m, tf))) {
      double[] base = woodAvg(tex, look.tint);
      freshBands(dr, P, look, base, k, a, tf);
      for (int i = 0; i < P.length; i++) { if (inner != null && inner[i]) continue; double[] q = P[(i + 1) % P.length]; boolean fr = look.fresh != null && look.fresh[i]; line(dr, P[i][0], P[i][1], q[0], q[1], fr ? th * 1.25 : th, fr ? rgb(base, 1.55) : rgb(base, k * 0.45), a, tf); }
      return;
    }
    double[] base = tex >= 0 ? woodAvg(tex, look.tint) : look != null && look.tint != null ? look.tint : Data.MATS.get(mat).col;
    poly(dr, P, rgb(base, k), a, tf);
    double gx = 0, gy = 0; for (double[] p : P) { gx += p[0]; gy += p[1]; } gx /= P.length; gy /= P.length;
    boolean anyInner = false; if (inner != null) for (boolean v : inner) anyInner |= v;
    if (!anyInner) { double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = new double[] { gx + (P[i][0] - gx) * 0.8, gy + (P[i][1] - gy) * 0.8 }; poly(dr, Q, rgb(base, k * 1.18), Math.round(a * 0.55), tf); }
    freshBands(dr, P, look, base, k, a, tf);
    for (int i = 0; i < P.length; i++) { if (inner != null && inner[i]) continue; double[] q = P[(i + 1) % P.length]; boolean fr = look != null && look.fresh != null && look.fresh[i]; line(dr, P[i][0], P[i][1], q[0], q[1], fr ? th * 1.25 : th, fr ? rgb(base, 1.55) : rgb(base, k * 0.5), a, tf); }
  }

  // ---------- pictures
  /** a gun picture: the picture point (px,py) goes to (x,y); the barrel points along (dx,dy); mirror flips it left-right; s = world px per picture px */
  public static boolean sprite(Painter dr, String key, double x, double y, double dx, double dy, boolean mirror, double s, Tf tf, double alpha, double[] tint) {
    Art.Can A = Art.can(key); if (A == null) return false;
    double m = mirror ? -1 : 1, el = Jx.hypot(A.mx - A.px, A.my - A.py), ex = m * (A.mx - A.px) / el, ey = (A.my - A.py) / el;
    double th = Math.atan2(dy, dx) - Math.atan2(ey, ex) + Math.toRadians(A.lvl) * m, c = Math.cos(th), sn = Math.sin(th);      // lvl: the picture's own floor is not quite level, turned out here
    double ix = m * c, iy = m * sn, jx = -sn, jy = c;
    x += (ix * A.ofx + jx * (A.lvdy + A.ofy)) * s; y += (iy * A.ofx + jy * (A.lvdy + A.ofy)) * s;      // ofx, ofy: a part drawn off its place in the picture is moved by these picture pixels
          // lvdy: the picture's lowest point sits a little above the deck: moved down this many picture pixels
    double[] P0 = pt(tf, x, y), Pi = pt(tf, x + ix * s, y + iy * s), Pj = pt(tf, x + jx * s, y + jy * s);
    double ax = Pi[0] - P0[0], ay = Pi[1] - P0[1], bx = Pj[0] - P0[0], by = Pj[1] - P0[1];
    double tx = P0[0] - ax * A.px - bx * A.py, ty = P0[1] - ay * A.px - by * A.py;
    double[] col = tint != null ? new double[] { Math.round(tint[0]), Math.round(tint[1]), Math.round(tint[2]) } : WHITE;
    double[][] Q = { { tx, ty }, { tx + ax * A.w, ty + ay * A.w }, { tx + ax * A.w + bx * A.h, ty + ay * A.w + by * A.h }, { tx + bx * A.h, ty + by * A.h } };
    dr.tex(Q, "can:" + key, col[0], col[1], col[2], alpha, new double[] { ax, ay, bx, by, tx, ty });
    return true;
  }
  /** where the picture's visible mouth is once the picture is placed like sprite() does: {mouth x, mouth y, bore axis dx, dy} in world coordinates; null when the picture has no mouth data */
  public static double[] spriteMouth(String key, double x, double y, double dx, double dy, boolean mirror, double s) {
    Art.Can A = Art.can(key); if (A == null || Double.isNaN(A.vmx)) return null;
    double m = mirror ? -1 : 1, el = Jx.hypot(A.mx - A.px, A.my - A.py), ex = m * (A.mx - A.px) / el, ey = (A.my - A.py) / el;
    double th = Math.atan2(dy, dx) - Math.atan2(ey, ex), c = Math.cos(th), sn = Math.sin(th), ix = m * c, iy = m * sn, jx = -sn, jy = c;
    double u = A.vmx - A.px, v = A.vmy - A.py, ax = A.vax, ay = A.vay, n = Jx.hypot(ax, ay);
    return new double[] { x + (ix * u + jx * v) * s, y + (iy * u + jy * v) * s, (ix * ax + jx * ay) / n, (iy * ax + jy * ay) / n };
  }
  /** a side gun's picture: trunnion (pu) on the port centre (bx,by), muzzle at length L along (dx,dy), thickness at the trunnion = wid */
  /** the gun picture's outline is cut into triangles once per shape (the corners only move by an affine map from frame to frame, which keeps a triangulation valid) */
  static final java.util.HashMap<String, Object[]> GUNTRI = new java.util.HashMap<>(); static final java.util.HashMap<String, String> CANKEY = new java.util.HashMap<>();
  static String canKey(String key) { String s = CANKEY.get(key); if (s == null) { s = "can:" + key; CANKEY.put(key, s); } return s; }
  static int[] gunTri(String key, double[] sig, ArrayList<double[]> poly) {
    Object[] e = GUNTRI.get(key); if (e != null && java.util.Arrays.equals((double[]) e[0], sig)) return (int[]) e[1];
    // the outline is a rectangle with a rounded bump on its left side; its corners keep their order for every length and width of the gun, so the triangles of one canonical copy fit all of them
    double w = sig[0], h = sig[1], cy = sig[2], hb = sig[3], ue = w * 0.4, dp = w * 0.1; ArrayList<double[]> q = new ArrayList<>(); q.add(new double[] { w, 0 }); q.add(new double[] { w, h }); q.add(new double[] { ue, h }); q.add(new double[] { ue, cy + hb });
    for (int k = 0; k <= 12; k++) { double a = Math.PI / 2 - Math.PI * k / 12; q.add(new double[] { ue - dp * Math.cos(a), cy + hb * Math.sin(a) }); } q.add(new double[] { ue, 0 });
    int m = q.size(); float[] f = new float[m * 2]; for (int i = 0; i < m; i++) { f[i * 2] = (float) q.get(i)[0]; f[i * 2 + 1] = (float) q.get(i)[1]; }
    com.badlogic.gdx.utils.ShortArray sa = new com.badlogic.gdx.math.EarClippingTriangulator().computeTriangles(f, 0, m * 2); int[] t = new int[sa.size]; for (int i = 0; i < t.length; i++) t[i] = sa.items[i];
    GUNTRI.put(key, new Object[] { sig, t }); return t;
  }
  public static double LNOM;   // the nominal barrel length of the gun being drawn (set by GfxShip.cannon, used once)
  public static boolean gunArt(Painter dr, String key, double bx, double by, double dx, double dy, double L, double wid, Tf tf, double alpha, double[] tint) { return gunArt(dr, key, bx, by, dx, dy, L, wid, tf, alpha, tint, false); }
  /** full: the whole picture of the barrel, breech and all (L = its whole length, the trunnion at (bx,by) with 40% of the barrel behind it); otherwise only the part from the pivot out, with a rounded end where the hull hides the rest */
  public static boolean gunArt(Painter dr, String key, double bx, double by, double dx, double dy, double L, double wid, Tf tf, double alpha, double[] tint, boolean full) {
    Art.Can A = Art.can(key); if (A == null || !(A.pu > 0)) return false;
    double side = dx >= 0 ? 1 : -1, nx = -dy * side, ny = dx * side, sa = Math.max(0.01, L) / (A.w - A.pu), sp = wid / A.th;
    if (!full && LNOM > 0) { double sg = Math.sqrt(LNOM / (A.w - A.pu) * sp); sa = sg; sp = sg; double sh = L - (A.w - A.pu) * sg; bx += dx * sh; by += dy * sh; }      // raised guns slide back into the port instead of being squashed: the picture keeps its proportions, the muzzle stays where it was
    LNOM = 0;
    if (full) { double sg = Math.sqrt(Math.max(0.01, L) / A.w * (wid / A.th)); sa = sg; sp = sg; double Lw = A.w * sg; bx = bx - dx * 0.4 * Lw + dx * A.pu * sa; by = by - dy * 0.4 * Lw + dy * A.pu * sa; }      // the whole barrel keeps the proportions of its picture: length and width of the game gun are split evenly, so it is never squashed
    double[] P0 = pt(tf, bx, by), Pi = pt(tf, bx + dx * sa, by + dy * sa), Pj = pt(tf, bx + nx * sp, by + ny * sp);
    double ax = Pi[0] - P0[0], ay = Pi[1] - P0[1], cx = Pj[0] - P0[0], cy = Pj[1] - P0[1];
    double tx = P0[0] - ax * A.pu - cx * A.cy, ty = P0[1] - ay * A.pu - cy * A.cy;
    double dp = Math.min(0.5 * wid / sa, A.pu), u0 = Math.max(0, A.pu - dp - 1 / sa);
    double[] col = tint != null ? new double[] { Math.round(tint[0]), Math.round(tint[1]), Math.round(tint[2]) } : WHITE;
    double hb = 0.62 * A.th, ue = u0 + dp;
    if (full) { double[][] R = new double[4][]; double[][] cr = { { 0, 0 }, { A.w, 0 }, { A.w, A.h }, { 0, A.h } }; for (int k = 0; k < 4; k++) R[k] = new double[] { tx + ax * cr[k][0] + cx * cr[k][1], ty + ay * cr[k][0] + cy * cr[k][1] }; dr.texTri(R, new int[] { 0, 1, 2, 0, 2, 3 }, canKey(key), col[0], col[1], col[2], alpha, new double[] { ax, ay, cx, cy, tx, ty }); return true; }
    ArrayList<double[]> poly = new ArrayList<>(); poly.add(new double[] { A.w, 0 }); poly.add(new double[] { A.w, A.h }); poly.add(new double[] { ue, A.h }); poly.add(new double[] { ue, A.cy + hb });
    for (int k = 0; k <= 12; k++) { double a = Math.PI / 2 - Math.PI * k / 12; poly.add(new double[] { ue - dp * Math.cos(a), A.cy + hb * Math.sin(a) }); }
    poly.add(new double[] { ue, 0 });
    double[][] Q = new double[poly.size()][]; for (int k = 0; k < Q.length; k++) { double u = poly.get(k)[0], v = poly.get(k)[1]; Q[k] = new double[] { tx + ax * u + cx * v, ty + ay * u + cy * v }; }
    double[] sig = { A.w, A.h, A.cy, hb }; int[] tri = gunTri(key, sig, poly); double[] mt = { ax, ay, cx, cy, tx, ty };
    if (CLIP != null && CLIPPL != null) {      // the breech is inside the port: behind the port's front edge only the part inside the opening shows
      double[][] op = new double[CLIP.length][]; for (int k = 0; k < op.length; k++) op[k] = pt(tf, CLIP[k][0], CLIP[k][1]);
      double[] pp = pt(tf, CLIPPL[0], CLIPPL[1]), pq = pt(tf, CLIPPL[0] + CLIPPL[2], CLIPPL[1] + CLIPPL[3]); double ux = pq[0] - pp[0], uy = pq[1] - pp[1];
      double[] lim = new double[(CLIPSH != null ? CLIPSH.length : 0)], org = new double[2];
      for (int k = 0; k < lim.length; k++) { double[] pe = pt(tf, CLIPO[0] + CLIPO[2] * CLIPSH[k], CLIPO[1] + CLIPO[3] * CLIPSH[k]); lim[k] = (pe[0] - pp[0]) * ux + (pe[1] - pp[1]) * uy; }
      double top = lim.length > 0 ? lim[lim.length - 1] : 0; int[] fr = new int[tri.length]; int nf = 0;
      for (int t = 0; t < tri.length; t += 3) {            // most triangles of a barrel lie wholly in front of the port: they are drawn as they are, only the few near the port are cut
        double[][] T = { Q[tri[t]], Q[tri[t + 1]], Q[tri[t + 2]] }; double mn = 1e18;
        for (double[] p : T) mn = Math.min(mn, (p[0] - pp[0]) * ux + (p[1] - pp[1]) * uy);
        if (mn >= Math.max(0, top)) { fr[nf++] = tri[t]; fr[nf++] = tri[t + 1]; fr[nf++] = tri[t + 2]; continue; }
        double[][] f = clipHalf(T, pp[0], pp[1], ux, uy, true), b = clipConvex(clipHalf(T, pp[0], pp[1], ux, uy, false), op);
        if (f.length >= 3) dr.tex(f, canKey(key), col[0], col[1], col[2], alpha, mt);
        if (b.length >= 3) dr.tex(b, canKey(key), col[0], col[1], col[2], alpha, mt);
      }
      if (nf > 0) dr.texTri(Q, java.util.Arrays.copyOf(fr, nf), canKey(key), col[0], col[1], col[2], alpha, mt);
      for (int k = 0; k < lim.length; k++) {                // the shade is the picture itself drawn dark, so it only ever falls on the barrel
        double[] pe = pt(tf, CLIPO[0] + CLIPO[2] * CLIPSH[k], CLIPO[1] + CLIPO[3] * CLIPSH[k]);
        for (int t = 0; t < tri.length; t += 3) { double[][] T = { Q[tri[t]], Q[tri[t + 1]], Q[tri[t + 2]] }; double mn = 1e18; for (double[] p : T) mn = Math.min(mn, (p[0] - pp[0]) * ux + (p[1] - pp[1]) * uy); if (mn >= lim[k]) continue;
          double[][] pc = clipConvex(clipHalf(T, pe[0], pe[1], ux, uy, false), op); if (pc.length >= 3) dr.tex(pc, canKey(key), 12, 10, 10, alpha * 0.34, mt); }
      }
      return true;
    }
    dr.texTri(Q, tri, canKey(key), col[0], col[1], col[2], alpha, mt);
    return true;
  }
  /** the opening of the port (drawing space, convex) and the plane across the barrel where it leaves it: set by cannon() around a sprite gun */
  public static double[][] CLIP; public static double[] CLIPPL, CLIPSH, CLIPO;
  /** the part of S on one side of the line through (px,py) with normal (ux,uy) */
  public static double[][] clipHalf(double[][] S, double px, double py, double ux, double uy, boolean ahead) {
    int n = S.length, m = 0; double sg = ahead ? 1 : -1; double[][] o = new double[2 * n][];
    for (int i = 0; i < n; i++) { double[] a = S[i], b = S[(i + 1) % n]; double da = sg * ((a[0] - px) * ux + (a[1] - py) * uy), db = sg * ((b[0] - px) * ux + (b[1] - py) * uy);
      if (da >= 0) o[m++] = a; if ((da >= 0) != (db >= 0)) { double f = da / (da - db); o[m++] = new double[] { a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f }; } }
    return m == o.length ? o : java.util.Arrays.copyOf(o, m);
  }
  /** S cut to the convex polygon C */
  public static double[][] clipConvex(double[][] S, double[][] C) {
    double ar = 0; for (int i = 0; i < C.length; i++) { double[] a = C[i], b = C[(i + 1) % C.length]; ar += a[0] * b[1] - b[0] * a[1]; } double sg = ar >= 0 ? 1 : -1;
    double[][] cur = S;
    for (int i = 0; i < C.length && cur.length >= 3; i++) { double[] a = C[i], b = C[(i + 1) % C.length]; double ux = -(b[1] - a[1]) * sg, uy = (b[0] - a[0]) * sg; cur = clipHalf(cur, a[0], a[1], ux, uy, true); }
    return cur;
  }
  public static void ring(Painter dr, double x, double y, double size, Tf tf, double k) {
    Art.Can A = Art.can("ring");
    if (A != null && sprite(dr, "ring", x, y, 0, 1, false, size / A.w, tf, 255, new double[] { 255 * k, 255 * k, 255 * k })) return;
    circle(dr, x, y + size * 0.5, size * 0.42, rgb(c(70, 58, 50), k), 255, tf, 10);
  }
  /** a rope drawn with the rope picture; th thick, tint = colour multiplier, ph = texture phase 0..1 */
  public static boolean rope(Painter dr, double x1, double y1, double x2, double y2, double th, double[] tint, double alpha, Tf tf, double ph) {
    if (Art.tex("rope") == null) return false;
    if (tf != null) { double[] a = tf.at(x1, y1), b = tf.at(x2, y2), o = tf.at(0, 0), u = tf.at(1, 0); th *= Jx.hypot(u[0] - o[0], u[1] - o[1]); x1 = a[0]; y1 = a[1]; x2 = b[0]; y2 = b[1]; }
    double dx = x2 - x1, dy = y2 - y1, l = Jx.hypot(dx, dy); if (l < 0.01) return true;
    double ux = dx / l, uy = dy / l, nx = -uy, ny = ux, sc = th / Art.ropeH, off = ph * Art.ropeW * sc;
    double[] c = tint != null ? tint : WHITE;
    dr.tex(new double[][] { { x1 + nx * th / 2, y1 + ny * th / 2 }, { x2 + nx * th / 2, y2 + ny * th / 2 }, { x2 - nx * th / 2, y2 - ny * th / 2 }, { x1 - nx * th / 2, y1 - ny * th / 2 } },
      "rope", Math.round(clamp(c[0], 0, 255)), Math.round(clamp(c[1], 0, 255)), Math.round(clamp(c[2], 0, 255)), alpha, new double[] { ux * sc, uy * sc, nx * sc, ny * sc, x1 - nx * th / 2 - ux * off, y1 - ny * th / 2 - uy * off });
    return true;
  }
}
