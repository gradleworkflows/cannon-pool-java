package cp.draw;

import cp.*;
import java.util.*;

/** The flags of the powers, drawn on a cloth that waves ({@link FlagCloth}). A design is a list of shapes in "heights" (the flag is 1.5 high units wide and 1 unit high; a streamer 5 wide), each in one of three colours of its power:
 *  0 the field, 1 the mark, 2 the third colour. Each shape is cut up along the cloth (and by the tears) and bent with it, so the marks wave with the flag. */
public final class FlagArt {
  private FlagArt() {}
  public static final double AR = 1.5, PAR = 5;
  static final class Sh { final double[][] p; final int c; Sh(double[][] p, int c) { this.p = p; this.c = c; } }

  // ------------------------------------------------------------------ shape helpers
  static double[][] rect(double x0, double y0, double x1, double y1) { return new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; }
  static double[][] ell(double cx, double cy, double rx, double ry) { int n = 32; double[][] o = new double[n][]; for (int i = 0; i < n; i++) o[i] = new double[] { cx + rx * Math.cos(i * 2 * Math.PI / n), cy + ry * Math.sin(i * 2 * Math.PI / n) }; return o; }
  static double[][] star(double cx, double cy, double r1, double r0, int n, double rot) { double[][] o = new double[2 * n][]; for (int i = 0; i < 2 * n; i++) { double r = i % 2 == 0 ? r1 : r0, a = rot + i * Math.PI / n; o[i] = new double[] { cx + r * Math.cos(a), cy + r * Math.sin(a) }; } return o; }
  /** a stroke of the given width through points */
  static double[][] stroke(double w, double... xy) {
    int n = xy.length / 2; double[][] L = new double[n][], R = new double[n][];
    for (int i = 0; i < n; i++) { double x0 = xy[2 * Math.max(0, i - 1)], y0 = xy[2 * Math.max(0, i - 1) + 1], x1 = xy[2 * Math.min(n - 1, i + 1)], y1 = xy[2 * Math.min(n - 1, i + 1) + 1]; double dx = x1 - x0, dy = y1 - y0, l = Math.max(1e-9, Math.hypot(dx, dy)); double nx = -dy / l * w / 2, ny = dx / l * w / 2; L[i] = new double[] { xy[2 * i] + nx, xy[2 * i + 1] + ny }; R[i] = new double[] { xy[2 * i] - nx, xy[2 * i + 1] - ny }; }
    double[][] o = new double[2 * n][]; for (int i = 0; i < n; i++) { o[i] = L[i]; o[2 * n - 1 - i] = R[i]; } return o;
  }
  static double[] curve(double x0, double y0, double x1, double y1, double amp, double cyc, int n) { double[] o = new double[2 * n]; for (int i = 0; i < n; i++) { double u = i / (double) (n - 1); o[2 * i] = x0 + (x1 - x0) * u; o[2 * i + 1] = y0 + (y1 - y0) * u + amp * Math.sin(u * cyc * 2 * Math.PI); } return o; }
  static double[][] wavy(double y, double amp, double th, double cyc) { int n = 16; double[] c = curve(0.0, y, AR, y, amp, cyc, n); return stroke(th, c); }
  static double[][] arc(double cx, double cy, double r, double a0, double a1, int n) { double[][] o = new double[n][]; for (int i = 0; i < n; i++) { double a = a0 + (a1 - a0) * i / (n - 1); o[i] = new double[] { cx + r * Math.cos(a), cy + r * Math.sin(a) }; } return o; }
  static double[] arcXY(double cx, double cy, double r, double d0, double d1, int n) { double[] o = new double[2 * n]; for (int i = 0; i < n; i++) { double a = Math.toRadians(d0 + (d1 - d0) * i / (n - 1)); o[2 * i] = cx + r * Math.cos(a); o[2 * i + 1] = cy + r * Math.sin(a); } return o; }
  static double[][] join(double[][]... p) { ArrayList<double[]> o = new ArrayList<>(); for (double[][] q : p) o.addAll(Arrays.asList(q)); return o.toArray(new double[0][]); }
  static double[][] rev(double[][] p) { double[][] o = new double[p.length][]; for (int i = 0; i < p.length; i++) o[i] = p[p.length - 1 - i]; return o; }
  static double[][] seg(double x0, double y0, double x1, double y1, double w) { return stroke(w, x0, y0, x1, y1); }

  // ------------------------------------------------------------------ the designs
  static final HashMap<Integer, List<Sh>> ENS = new HashMap<>(), PEN = new HashMap<>();
  public static List<Sh> ensign(int f) { return ENS.computeIfAbsent(f, FlagArt::makeEnsign); }
  static List<Sh> pennant(int f) { return PEN.computeIfAbsent(f, k -> { ArrayList<Sh> l = new ArrayList<>(); l.add(new Sh(rect(0, 0, PAR, 1), 0)); if (k != Flag.WHITE) l.add(new Sh(rect(0, 0.34, PAR, 0.66), 1)); if (k == Factions.PIRATES) l.add(new Sh(ell(0.9, 0.5, 0.2, 0.2), 1)); return l; }); }
  static List<Sh> makeEnsign(int f) {
    ArrayList<Sh> l = new ArrayList<>(); l.add(new Sh(rect(0, 0, AR, 1), 0));
    switch (f) {
      case Factions.OSTRA: {       // the kingdom: a gold crown over an anchor (the navy), in laurels, on azure with a gold frame
        l.add(new Sh(rect(0.06, 0.06, AR - 0.06, 0.085), 1)); l.add(new Sh(rect(0.06, 0.915, AR - 0.06, 0.94), 1)); l.add(new Sh(rect(0.06, 0.06, 0.085, 0.94), 1)); l.add(new Sh(rect(AR - 0.085, 0.06, AR - 0.06, 0.94), 1));
        for (int sd = -1; sd <= 1; sd += 2) { double a0 = sd < 0 ? 105 : 75, a1 = sd < 0 ? 255 : -75; int n = 12; double[] xy = new double[2 * n];
          for (int k = 0; k < n; k++) { double a = Math.toRadians(a0 + (a1 - a0) * k / (n - 1)); xy[2 * k] = 0.75 + 0.36 * Math.cos(a); xy[2 * k + 1] = 0.52 + 0.36 * Math.sin(a); }
          l.add(new Sh(stroke(0.014, xy), 1));
          for (int k = 1; k < n; k++) { double a = Math.toRadians(a0 + (a1 - a0) * k / (n - 1)), lx = 0.75 + 0.36 * Math.cos(a), ly = 0.52 + 0.36 * Math.sin(a), tx = Math.cos(a + Math.PI / 2 * (a1 > a0 ? 1 : -1)), ty = Math.sin(a + Math.PI / 2 * (a1 > a0 ? 1 : -1));
            l.add(new Sh(new double[][] { { lx, ly }, { lx + 0.05 * Math.cos(a) + 0.03 * tx, ly + 0.05 * Math.sin(a) + 0.03 * ty }, { lx + 0.07 * Math.cos(a) + 0.07 * tx, ly + 0.07 * Math.sin(a) + 0.07 * ty }, { lx + 0.02 * Math.cos(a) + 0.05 * tx, ly + 0.02 * Math.sin(a) + 0.05 * ty } }, 1));
            l.add(new Sh(new double[][] { { lx, ly }, { lx - 0.05 * Math.cos(a) + 0.03 * tx, ly - 0.05 * Math.sin(a) + 0.03 * ty }, { lx - 0.07 * Math.cos(a) + 0.07 * tx, ly - 0.07 * Math.sin(a) + 0.07 * ty }, { lx - 0.02 * Math.cos(a) + 0.05 * tx, ly - 0.02 * Math.sin(a) + 0.05 * ty } }, 1)); } }
        l.add(new Sh(new double[][] { { 0.62, 0.27 }, { 0.60, 0.11 }, { 0.67, 0.19 }, { 0.71, 0.08 }, { 0.75, 0.18 }, { 0.79, 0.08 }, { 0.83, 0.19 }, { 0.90, 0.11 }, { 0.88, 0.27 } }, 1));
        l.add(new Sh(rect(0.62, 0.27, 0.88, 0.33), 1)); for (double cx : new double[] { 0.60, 0.71, 0.79, 0.90 }) l.add(new Sh(ell(cx, cx == 0.60 || cx == 0.90 ? 0.10 : 0.07, 0.022, 0.022), 2));
        for (double cx : new double[] { 0.675, 0.75, 0.825 }) l.add(new Sh(ell(cx, 0.30, 0.017, 0.017), 0));
        l.add(new Sh(stroke(0.03, 0.75, 0.43, 0.75, 0.86), 1)); l.add(new Sh(rect(0.66, 0.485, 0.84, 0.515), 1)); l.add(new Sh(ell(0.75, 0.40, 0.04, 0.04), 1)); l.add(new Sh(ell(0.75, 0.40, 0.022, 0.022), 0));
        l.add(new Sh(stroke(0.035, arcXY(0.75, 0.62, 0.19, 15, 165, 12)), 1)); l.add(new Sh(new double[][] { { 0.54, 0.62 }, { 0.60, 0.69 }, { 0.5, 0.74 } }, 1)); l.add(new Sh(new double[][] { { 0.96, 0.62 }, { 0.90, 0.69 }, { 1.0, 0.74 } }, 1)); break; }
      case Factions.VARN: {        // the clans: a red field edged with white wolf-teeth, the valknut (three interlocked triangles) between two round shields
        for (int k = 0; k < 10; k++) { double x = k * 0.15; l.add(new Sh(new double[][] { { x, 0 }, { x + 0.15, 0 }, { x + 0.075, 0.12 } }, 1)); l.add(new Sh(new double[][] { { x + 0.04, 0 }, { x + 0.11, 0 }, { x + 0.075, 0.06 } }, 2));
          l.add(new Sh(new double[][] { { x, 1 }, { x + 0.15, 1 }, { x + 0.075, 0.88 } }, 1)); l.add(new Sh(new double[][] { { x + 0.04, 1 }, { x + 0.11, 1 }, { x + 0.075, 0.94 } }, 2)); }
        double[][] tc = { { 0.75, 0.42 }, { 0.62, 0.64 }, { 0.88, 0.64 } };
        for (int pass = 0; pass < 2; pass++) for (double[] c : tc) { double r = 0.21; double[][] v = new double[3][]; for (int k = 0; k < 3; k++) { double a = -Math.PI / 2 + k * 2 * Math.PI / 3; v[k] = new double[] { c[0] + r * Math.cos(a), c[1] + r * Math.sin(a) }; }
          for (int k = 0; k < 3; k++) l.add(new Sh(seg(v[k][0], v[k][1], v[(k + 1) % 3][0], v[(k + 1) % 3][1], pass == 0 ? 0.075 : 0.042), pass == 0 ? 2 : 1)); }
        for (double cx : new double[] { 0.22, 1.28 }) { l.add(new Sh(ell(cx, 0.5, 0.115, 0.115), 2)); l.add(new Sh(ell(cx, 0.5, 0.10, 0.10), 1)); l.add(new Sh(ell(cx, 0.5, 0.07, 0.07), 0)); l.add(new Sh(ell(cx, 0.5, 0.035, 0.035), 1));
          for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4; l.add(new Sh(seg(cx + 0.04 * Math.cos(a), 0.5 + 0.04 * Math.sin(a), cx + 0.075 * Math.cos(a), 0.5 + 0.075 * Math.sin(a), 0.014), 1)); } } break; }
      case Factions.QADAR: {       // the desert coast: an astrolabe, the eight-point star of the two squares inside a ring of degrees, on green with a gold lozenge frieze
        for (int k = 0; k < 12; k++) { double x = 0.07 + 0.126 * k; l.add(new Sh(new double[][] { { x, 0.035 }, { x + 0.035, 0.07 }, { x, 0.105 }, { x - 0.035, 0.07 } }, 1)); l.add(new Sh(new double[][] { { x, 0.895 }, { x + 0.035, 0.93 }, { x, 0.965 }, { x - 0.035, 0.93 } }, 1)); }
        l.add(new Sh(rect(0, 0.125, AR, 0.137), 1)); l.add(new Sh(rect(0, 0.863, AR, 0.875), 1));
        for (int k = 0; k < 48; k++) { double a = k * Math.PI / 24, r0 = 0.335, r1 = k % 4 == 0 ? 0.395 : 0.365; l.add(new Sh(seg(0.75 + r0 * Math.cos(a), 0.5 + r0 * Math.sin(a), 0.75 + r1 * Math.cos(a), 0.5 + r1 * Math.sin(a), 0.012), 1)); }
        l.add(new Sh(stroke(0.014, arcXY(0.75, 0.5, 0.325, 0, 360, 36)), 1));
        for (int pass = 0; pass < 2; pass++) { double h = pass == 0 ? 0.225 : 0.185; int col = pass == 0 ? 1 : 0; for (int q = 0; q < 2; q++) { double rot = q * Math.PI / 4; double[][] sq = new double[4][]; for (int k = 0; k < 4; k++) { double a = rot + Math.PI / 4 + k * Math.PI / 2; sq[k] = new double[] { 0.75 + h * Math.sqrt(2) * Math.cos(a), 0.5 + h * Math.sqrt(2) * Math.sin(a) }; } l.add(new Sh(sq, col)); } }
        for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4; l.add(new Sh(seg(0.75, 0.5, 0.75 + 0.2 * Math.cos(a), 0.5 + 0.2 * Math.sin(a), 0.014), 1)); }
        l.add(new Sh(ell(0.75, 0.5, 0.075, 0.075), 1)); l.add(new Sh(ell(0.75, 0.5, 0.055, 0.055), 0)); l.add(new Sh(ell(0.75, 0.5, 0.022, 0.022), 1));
        for (double cx : new double[] { 0.24, 1.26 }) { l.add(new Sh(star(cx, 0.5, 0.09, 0.04, 8, Math.PI / 8), 1)); l.add(new Sh(ell(cx, 0.5, 0.025, 0.025), 0)); } break; }
      case Factions.HESHI: {       // the atoll sailors: the sea in white waves, the navigator's star and a crab-claw sail
        for (int i = 0; i < 3; i++) l.add(new Sh(wavy(0.66 + 0.13 * i, 0.03, 0.055, 2.5), 1));
        l.add(new Sh(star(0.38, 0.30, 0.24, 0.07, 8, Math.PI / 8), 1)); l.add(new Sh(ell(0.38, 0.30, 0.05, 0.05), 2));
        l.add(new Sh(new double[][] { { 1.18, 0.52 }, { 1.06, 0.20 }, { 1.12, 0.08 }, { 1.24, 0.30 }, { 1.30, 0.04 }, { 1.44, 0.10 }, { 1.42, 0.52 } }, 1)); for (double[] k : new double[][] { { 0.80, 0.14 }, { 0.92, 0.30 }, { 0.70, 0.34 }, { 1.0, 0.12 } }) l.add(new Sh(star(k[0], k[1], 0.04, 0.012, 4, 0), 1));
        l.add(new Sh(new double[][] { { 1.0, 0.535 }, { 1.48, 0.535 }, { 1.40, 0.62 }, { 1.08, 0.62 } }, 2)); break; }
      case Factions.PIRATES: {     // the Free Brotherhood: a white skull over crossed cutlasses on black, a red edge
        l.add(new Sh(rect(0, 0, AR, 0.035), 2)); l.add(new Sh(rect(0, 0.965, AR, 1), 2));
        l.add(new Sh(seg(0.42, 0.58, 1.08, 0.92, 0.075), 1)); l.add(new Sh(seg(0.42, 0.92, 1.08, 0.58, 0.075), 1));
        for (double[] k : new double[][] { { 0.42, 0.58 }, { 1.08, 0.92 }, { 0.42, 0.92 }, { 1.08, 0.58 } }) l.add(new Sh(ell(k[0], k[1], 0.06, 0.06), 1));
        l.add(new Sh(ell(0.75, 0.33, 0.19, 0.17), 1)); l.add(new Sh(rect(0.64, 0.44, 0.86, 0.58), 1));
        l.add(new Sh(ell(0.675, 0.33, 0.05, 0.055), 0)); l.add(new Sh(ell(0.825, 0.33, 0.05, 0.055), 0)); l.add(new Sh(new double[][] { { 0.75, 0.39 }, { 0.71, 0.46 }, { 0.79, 0.46 } }, 0));
        for (int i = 0; i < 4; i++) l.add(new Sh(rect(0.675 + 0.05 * i, 0.50, 0.685 + 0.05 * i, 0.58), 0)); break; }
      case Factions.VOODOO: {      // the Oldwaters: a green vevé on purple: the post, the beam, the rings and two serpents, the eye in the middle
        l.add(new Sh(rect(0, 0, AR, 0.04), 2)); l.add(new Sh(rect(0, 0.96, AR, 1), 2)); l.add(new Sh(rect(0, 0, 0.04, 1), 2)); l.add(new Sh(rect(AR - 0.04, 0, AR, 1), 2));
        l.add(new Sh(rect(0.735, 0.2, 0.765, 0.8), 1)); l.add(new Sh(rect(0.30, 0.485, 1.20, 0.515), 1));
        for (double[] k : new double[][] { { 0.75, 0.15 }, { 0.75, 0.85 }, { 0.28, 0.5 }, { 1.22, 0.5 } }) { l.add(new Sh(ell(k[0], k[1], 0.075, 0.075), 1)); l.add(new Sh(ell(k[0], k[1], 0.045, 0.045), 0)); }
        l.add(new Sh(stroke(0.035, curve(0.42, 0.26, 1.08, 0.74, 0.07, 1.0, 14)), 1)); l.add(new Sh(stroke(0.035, curve(0.42, 0.74, 1.08, 0.26, -0.07, 1.0, 14)), 1));
        l.add(new Sh(ell(0.75, 0.5, 0.11, 0.07), 2)); l.add(new Sh(ell(0.75, 0.5, 0.045, 0.045), 1)); break; }
      case Factions.MERCHANT: {    // the guilds: the balance on a white band across the gold
        l.add(new Sh(rect(0, 0.30, AR, 0.70), 1)); l.add(new Sh(rect(0, 0.30, AR, 0.32), 2)); l.add(new Sh(rect(0, 0.68, AR, 0.70), 2));
        l.add(new Sh(rect(0.742, 0.37, 0.758, 0.62), 2)); l.add(new Sh(rect(0.66, 0.61, 0.84, 0.64), 2)); l.add(new Sh(rect(0.50, 0.40, 1.0, 0.425), 2)); l.add(new Sh(ell(0.75, 0.395, 0.03, 0.03), 2));
        for (double cx : new double[] { 0.54, 0.96 }) { l.add(new Sh(join(arc(cx, 0.49, 0.085, 0, Math.PI, 10)), 2)); l.add(new Sh(seg(cx - 0.06, 0.425, cx - 0.085, 0.49, 0.01), 2)); l.add(new Sh(seg(cx + 0.06, 0.425, cx + 0.085, 0.49, 0.01), 2)); }
        l.add(new Sh(star(0.2, 0.5, 0.09, 0.04, 8, Math.PI / 8), 2)); l.add(new Sh(star(1.3, 0.5, 0.09, 0.04, 8, Math.PI / 8), 2)); break; }
      case Flag.WHITE: default: break;
    }
    if (f != Flag.WHITE) { l.add(new Sh(rect(0, 0, 0.045, 1), 3)); l.add(new Sh(ell(0.022, 0.1, 0.014, 0.014), 4)); l.add(new Sh(ell(0.022, 0.9, 0.014, 0.014), 4)); }
    return l;
  }

  // ------------------------------------------------------------------ clipping and drawing
  /** the polygon cut by a convex region (Sutherland-Hodgman), both in cloth coordinates */
  static double[][] clip(double[][] subj, double[][] region) {
    ArrayList<double[]> out = new ArrayList<>(Arrays.asList(subj)); int n = region.length; double area = 0; for (int i = 0; i < n; i++) { double[] a = region[i], b = region[(i + 1) % n]; area += a[0] * b[1] - b[0] * a[1]; } double sg = area >= 0 ? 1 : -1;
    for (int i = 0; i < n && !out.isEmpty(); i++) {
      double[] a = region[i], b = region[(i + 1) % n]; ArrayList<double[]> in = out; out = new ArrayList<>(); int m = in.size();
      for (int j = 0; j < m; j++) { double[] p = in.get(j), q = in.get((j + 1) % m); double sp = sg * ((b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])), sq = sg * ((b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]));
        if (sp >= 0) { out.add(p); if (sq < 0) out.add(cross(p, q, sp, sq)); } else if (sq >= 0) out.add(cross(p, q, sp, sq)); }
    }
    return out.size() < 3 ? null : out.toArray(new double[0][]);
  }
  static double[] cross(double[] p, double[] q, double sp, double sq) { double t = sp / (sp - sq); return new double[] { p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t }; }
  /** edges cut into steps no longer than `step` (cloth coordinates) so the polygon bends with the wave */
  static double[][] subdivide(double[][] p, double step) {
    ArrayList<double[]> o = new ArrayList<>(); int n = p.length; for (int i = 0; i < n; i++) { double[] a = p[i], b = p[(i + 1) % n]; int k = Math.max(1, (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) / step)); for (int j = 0; j < k; j++) o.add(new double[] { a[0] + (b[0] - a[0]) * j / k, a[1] + (b[1] - a[1]) * j / k }); }
    return o.toArray(new double[0][]);
  }
  static final int ROWS = 20;
  /** per-row length of the cloth that is left: the tear takes ragged strips off the fly end */
  static double hsh(Flag f, int r) { return ((Math.abs(f.seed * 31 + r * 7919L) * 2654435761L) % 997) / 997.0; }
  static double rowLen(Flag f, int r) { double h = 0.5 * hsh(f, r / 2) + 0.3 * hsh(f, r / 2 + 40) + 0.2 * hsh(f, r + 90); return 1 - f.tear * (0.1 + 0.85 * h); }
  /** pixels per model unit the cloth is shown at (set by a viewer that knows; 0 = the ship view's zoom) */
  public static double PX = 0;
  /** the flag: the field and its marks on the waving cloth, the shot holes, and the halyard when it is not at the top */
  public static void draw(Painter dr, FlagCloth c, Flag f, Gfx.Tf tf) {
    if (c == null || f == null || !f.shows()) return;
    { double[] tp = c.at(0, 0); if (tp[1] > c.hy + 1.5) { double[] a = { c.hx, c.hy }; Gfx.poly(dr, new double[][] { { a[0] - 0.35, a[1] }, { a[0] + 0.35, a[1] }, { tp[0] + 0.35, tp[1] }, { tp[0] - 0.35, tp[1] } }, new double[] { 120, 100, 70 }, 255, tf); } }
    int col = f.col; List<Sh> shapes = f.ensign ? ensign(col) : pennant(col); double ar = f.ensign ? AR : PAR;
    double[] bs = Factions.BASE[col]; double[][] pal = { bs, Factions.MARK[col], Factions.ACC[col], { bs[0] * 0.7, bs[1] * 0.7, bs[2] * 0.7 }, { 40, 34, 28 } };
    ArrayList<double[][]> regions = new ArrayList<>(c.regions());


    double lod = c.H * (PX > 0 ? PX : Math.max(0.5, GfxCloth.VIEW.z));
    double[][] taper = f.ensign ? null : new double[][] { { 0, 0 }, { 1, 0.43 }, { 1, 0.57 }, { 0, 1 } };
    for (Sh s : shapes) {
      double[][] uv = new double[s.p.length][]; for (int i = 0; i < uv.length; i++) uv[i] = new double[] { s.p[i][0] / ar, f.ensign ? s.p[i][1] : s.p[i][1] };
      for (double[][] reg : regions) {
        double[][] q = clip(uv, reg); if (q != null && taper != null) q = clip(q, taper); if (q == null) continue;
        q = subdivide(q, lod >= 40 ? 0.03 : 0.06); double[][] P = new double[q.length][]; double cu = 0, cv = 0; for (int i = 0; i < q.length; i++) { P[i] = c.at(q[i][0], q[i][1]); cu += q[i][0]; cv += q[i][1]; } cu /= q.length; cv /= q.length;
        double sh = c.shade(cu, cv); double[] base = pal[s.c]; double[] rgb = { Math.min(255, base[0] * sh), Math.min(255, base[1] * sh), Math.min(255, base[2] * sh) };
        if (s.c != 0 && s.c < 3) {        // sewn on: the mark stands a little off the cloth and throws a soft shadow down the hang of it
          double[][] sd = new double[uv.length][]; for (int i = 0; i < uv.length; i++) sd[i] = new double[] { uv[i][0] + 0.004, uv[i][1] + 0.011 };
          double[][] qs = clip(sd, reg); if (qs != null) { if (taper != null) qs = clip(qs, taper); if (qs != null) { qs = subdivide(qs, 0.06); double[][] PS = new double[qs.length][]; for (int i = 0; i < qs.length; i++) PS[i] = c.at(qs[i][0], qs[i][1]); Gfx.poly(dr, PS, new double[] { 10, 8, 6 }, 70, tf); } }
        }
        Gfx.poly(dr, P, rgb, 255, tf);
        if (s.c != 0 && s.c < 3 && lod >= 40) stitch(dr, P, rgb, tf);
      }
    }
    finish(dr, c, f, tf, pal, lod, ar);


  }

  /** a dotted line of stitches just inside a sewn-on mark's edge */
  static void stitch(Painter dr, double[][] P, double[] rgb, Gfx.Tf tf) {
    double[] dk = { rgb[0] * 0.55, rgb[1] * 0.55, rgb[2] * 0.55 }; int n = P.length;
    for (int i = 0; i < n; i++) { double[] a = P[i], b = P[(i + 1) % n]; double dx = b[0] - a[0], dy = b[1] - a[1], len = Math.hypot(dx, dy); if (len < 2.2) continue; dx /= len; dy /= len;
      for (double t = 0.8; t + 1.0 < len; t += 2.6) { double x = a[0] + dx * t, y = a[1] + dy * t; Gfx.poly(dr, new double[][] { { x - dy * 0.22, y + dx * 0.22 }, { x + dx * 1.2 - dy * 0.22, y + dy * 1.2 + dx * 0.22 }, { x + dx * 1.2 + dy * 0.22, y + dy * 1.2 - dx * 0.22 }, { x + dy * 0.22, y - dx * 0.22 } }, dk, 120, tf); } }
  }
  /** a band of the cloth between two curves of it: u0..u1 at v0..v1 (as many steps as asked) */
  static double[][] band(FlagCloth c, double u0, double u1, double v0, double v1, int n, boolean along) {
    double[][] o = new double[2 * (n + 1)][];
    for (int i = 0; i <= n; i++) { double t = i / (double) n; o[i] = along ? c.at(u0 + (u1 - u0) * t, v0) : c.at(u0, v0 + (v1 - v0) * t); o[2 * n + 1 - i] = along ? c.at(u0 + (u1 - u0) * t, v1) : c.at(u1, v0 + (v1 - v0) * t); }
    return o;
  }
  /** what makes it cloth and not a drawing: the folds lit and in shadow, the slubs of the thread, the weave when it is large enough to see, the hem and its stitching, and the loose threads of the fly */
  /** a piece of the finishing, dropped if it reaches across a tear (its corners would be on different bits of the cloth) */
  static void fpoly(Painter dr, FlagCloth c, double[][] P, double[] rgb, int a, Gfx.Tf tf) {
    double x0 = 1e18, x1 = -1e18, y0 = 1e18, y1 = -1e18; for (double[] q : P) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); }
    if (c.anyDead() && Math.max(x1 - x0, y1 - y0) > 1.35 * Math.max(c.W, c.H) * 0.6 + 6) return; Gfx.poly(dr, P, rgb, a, tf);
  }
  static void finish(Painter dr, FlagCloth c, Flag f, Gfx.Tf tf, double[][] pal, double lod, double ar) {
    int nu = (int) Math.max(16, Math.min(80, lod * ar * 0.5)), nv = lod >= 40 ? 12 : 6; double du = 1.0 / nu, dv = 1.0 / nv;
    for (int j = 0; j < nv; j++) { int row = Math.min(ROWS - 1, (int) ((j + 0.5) * dv * ROWS)); double L = 1;
      for (int i = 0; i < nu; i++) { double u0 = i * du, u1 = Math.min(L, u0 + du * 1.15); if (u0 >= L) break;
        double um = (u0 + u1) / 2, vm = (j + 0.5) * dv; double ue = Math.max(u0 + 1e-4, u1 - 1e-4); if (!c.aliveAt(um, vm) || !c.aliveAt(u0 + 1e-4, j * dv + 1e-4) || !c.aliveAt(ue, j * dv + 1e-4) || !c.aliveAt(u0 + 1e-4, (j + 1) * dv - 1e-4) || !c.aliveAt(ue, (j + 1) * dv - 1e-4)) continue; double t = c.shade(um, vm) - 1;            // + facing the light, - turned from it
        double slub = (hsh(f, i * 31 + j * 7) - 0.5) * 0.018; double a = Math.abs(t) * 1.7 + Math.abs(slub);
        double up = t + slub; if (a < 0.01) continue; double[] col = up > 0 ? new double[] { 255, 250, 235 } : new double[] { 20, 16, 30 };
        double va = j * dv, vb = (j + 1) * dv + 0.004; if (!f.ensign) { va = Math.max(va, 0.43 * u1); vb = Math.min(vb, 1 - 0.43 * u1); if (vb <= va + 0.003) continue; }
        fpoly(dr, c, band(c, u0, u1, va, vb, 2, true), col, (int) Math.min(85, a * 255 * (up > 0 ? 0.7 : 0.9)), tf); } }
    if (!f.ensign) return;
    for (double[][] r : c.regions()) { double u0 = r[0][0], u1 = r[1][0]; boolean top = r[0][1] < 1e-9, bot = r[2][1] > 1 - 1e-9; int n = Math.max(2, (int) (12 * (u1 - u0)));
      if (top) fpoly(dr, c, band(c, u0, u1, 0, 0.018, n, true), new double[] { 255, 250, 235 }, 40, tf);                 // the top edge catches the light
      if (bot) fpoly(dr, c, band(c, u0, u1, 0.982, 1, n, true), new double[] { 10, 8, 14 }, 60, tf);                    // and the bottom edge turns from it
      if (lod >= 30) {
        if (top) fpoly(dr, c, band(c, u0, u1, 0.022, 0.03, n, true), new double[] { 10, 8, 14 }, 36, tf); if (bot) fpoly(dr, c, band(c, u0, u1, 0.97, 0.978, n, true), new double[] { 10, 8, 14 }, 36, tf);       // the hem seams
        for (int k = 0; k < 2; k++) { if (k == 0 ? !top : !bot) continue; double v = k == 0 ? 0.026 : 0.974; for (double u = Math.max(0.03, u0); u < Math.min(0.97, u1); u += 0.022) fpoly(dr, c, band(c, u, u + 0.011, v - 0.003, v + 0.003, 1, true), new double[] { 235, 225, 200 }, 110, tf); }
      }
    }
    if (lod >= 40 && !c.anyDead()) {      // the weave: warp and weft threads, a little lighter and darker in turn
      int n = (int) Math.max(8, Math.min(70, lod / 2.0));
      for (int k = 1; k < n; k++) { double v = k / (double) n, d = 0.28 / n; if (f.tear > 0.02) { int row = Math.min(ROWS - 1, (int) (v * ROWS)); double L = rowLen(f, row); fpoly(dr, c, band(c, 0, L, v, v + d, 12, true), new double[] { 0, 0, 0 }, k % 2 == 0 ? 22 : 12, tf); } else fpoly(dr, c, band(c, 0, 1, v, v + d, 12, true), new double[] { 0, 0, 0 }, k % 2 == 0 ? 22 : 12, tf); }
      int m = (int) (n * ar);
      for (int k = 1; k < m; k++) { double u = k / (double) m, d = 0.28 / m; double v1 = 1; if (f.tear > 0.02 && u > rowLen(f, 0)) { } fpoly(dr, c, band(c, u, u + d, 0, v1, 8, false), new double[] { 255, 255, 255 }, k % 2 == 0 ? 14 : 7, tf); }
    }
    if (lod >= 28 && !c.anyDead()) {      // loose threads at the fly (and along a tear)
      int nr = (int) Math.min(60, lod / 1.6); double[] fc = { pal[0][0] * 0.85, pal[0][1] * 0.85, pal[0][2] * 0.85 };
      for (int k = 0; k < nr; k++) { double v = (k + 0.5) / nr; int row = Math.min(ROWS - 1, (int) (v * ROWS)); double L = f.tear > 0.02 ? rowLen(f, row) : 1; double len = 0.012 + 0.03 * hsh(f, k + 200), wob = (hsh(f, k + 300) - 0.5) * 0.02;
        fpoly(dr, c, new double[][] { c.at(L - 0.004, v - 0.004), c.at(L + len, v + wob), c.at(L - 0.004, v + 0.004) }, fc, 200, tf); }
    }
  }
}
