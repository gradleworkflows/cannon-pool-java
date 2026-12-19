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
  static double[][] ell(double cx, double cy, double rx, double ry) { int n = 20; double[][] o = new double[n][]; for (int i = 0; i < n; i++) o[i] = new double[] { cx + rx * Math.cos(i * 2 * Math.PI / n), cy + ry * Math.sin(i * 2 * Math.PI / n) }; return o; }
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
      case Factions.OSTRA: {       // the sunny kingdom: a golden sun with sixteen rays on azure, a gold line above and below
        l.add(new Sh(rect(0, 0.05, AR, 0.10), 1)); l.add(new Sh(rect(0, 0.90, AR, 0.95), 1));
        l.add(new Sh(star(0.75, 0.5, 0.40, 0.21, 16, -Math.PI / 2), 1)); l.add(new Sh(ell(0.75, 0.5, 0.17, 0.17), 0)); l.add(new Sh(ell(0.75, 0.5, 0.12, 0.12), 1)); break; }
      case Factions.VARN: {        // the clans: the white Nordic cross edged black on red, a longship in the sky of the cross
        l.add(new Sh(rect(0.37, 0, 0.67, 1), 2)); l.add(new Sh(rect(0, 0.37, AR, 0.63), 2)); l.add(new Sh(rect(0.41, 0, 0.63, 1), 1)); l.add(new Sh(rect(0, 0.41, AR, 0.59), 1));
        l.add(new Sh(new double[][] { { 0.80, 0.25 }, { 1.42, 0.25 }, { 1.34, 0.335 }, { 0.90, 0.335 } }, 1));      // the hull, its prow curling up at the bow
        l.add(new Sh(new double[][] { { 0.80, 0.25 }, { 0.76, 0.12 }, { 0.80, 0.10 }, { 0.84, 0.18 }, { 0.88, 0.25 } }, 1));
        l.add(new Sh(new double[][] { { 0.96, 0.06 }, { 1.30, 0.06 }, { 1.26, 0.235 }, { 1.00, 0.235 } }, 1));         // the square sail with two red stripes
        l.add(new Sh(rect(1.045, 0.06, 1.085, 0.235), 0)); l.add(new Sh(rect(1.175, 0.06, 1.215, 0.235), 0)); l.add(new Sh(rect(1.12, 0.03, 1.14, 0.25), 2));
        l.add(new Sh(star(0.2, 0.78, 0.1, 0.045, 4, Math.PI / 4), 1)); l.add(new Sh(star(1.1, 0.78, 0.1, 0.045, 4, Math.PI / 4), 1)); break; }
      case Factions.QADAR: {       // the desert coast: a gold crescent and an eight-point star on green, gold bars at the hoist and the fly
        l.add(new Sh(rect(0.06, 0, 0.10, 1), 1)); l.add(new Sh(rect(1.40, 0, 1.44, 1), 1));
        double[][] out = arc(0.68, 0.5, 0.31, Math.toRadians(55), Math.toRadians(305), 18), in = arc(0.76, 0.5, 0.25, Math.toRadians(305), Math.toRadians(55), 18);
        // the inner arc is the same circle moved to the fly: run it back from end to start
        double[][] inn = new double[18][]; for (int i = 0; i < 18; i++) inn[i] = arc(0.76, 0.5, 0.25, Math.toRadians(300), Math.toRadians(60), 18)[i];
        l.add(new Sh(join(out, inn), 1)); l.add(new Sh(star(1.02, 0.5, 0.14, 0.055, 8, Math.PI / 8), 1)); l.add(new Sh(ell(1.02, 0.5, 0.04, 0.04), 2)); break; }
      case Factions.HESHI: {       // the atoll sailors: the sea in white waves, the navigator's star and a crab-claw sail
        for (int i = 0; i < 3; i++) l.add(new Sh(wavy(0.66 + 0.13 * i, 0.03, 0.055, 2.5), 1));
        l.add(new Sh(star(0.38, 0.30, 0.24, 0.07, 8, Math.PI / 8), 1)); l.add(new Sh(ell(0.38, 0.30, 0.05, 0.05), 2));
        l.add(new Sh(new double[][] { { 1.18, 0.52 }, { 1.06, 0.20 }, { 1.12, 0.08 }, { 1.24, 0.30 }, { 1.30, 0.04 }, { 1.44, 0.10 }, { 1.42, 0.52 } }, 1)); l.add(new Sh(new double[][] { { 1.0, 0.535 }, { 1.48, 0.535 }, { 1.40, 0.62 }, { 1.08, 0.62 } }, 2)); break; }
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
  static final int ROWS = 8;
  /** per-row length of the cloth that is left: the tear takes ragged strips off the fly end */
  static double rowLen(Flag f, int r) { double h = ((f.seed * 31 + r * 17) % 997) / 997.0; return 1 - f.tear * (0.12 + 0.8 * h); }
  /** the flag: the field and its marks on the waving cloth, the shot holes, and the halyard when it is not at the top */
  public static void draw(Painter dr, FlagCloth c, Flag f, Gfx.Tf tf) {
    if (c == null || f == null || !f.shows()) return;
    if (c.hy < c.ay - 1.5 || c.hy > c.ay + 1.5) { double[] a = { c.hx, c.hy }, b = { c.ax, c.ay }; Gfx.poly(dr, new double[][] { { a[0] - 0.35, a[1] }, { a[0] + 0.35, a[1] }, { b[0] + 0.35, b[1] }, { b[0] - 0.35, b[1] } }, new double[] { 120, 100, 70 }, 255, tf); }
    int col = f.col; List<Sh> shapes = f.ensign ? ensign(col) : pennant(col); double ar = f.ensign ? AR : PAR;
    double[][] pal = { Factions.BASE[col], Factions.MARK[col], Factions.ACC[col] };
    ArrayList<double[][]> regions = new ArrayList<>();
    if (f.tear > 0.02) { for (int r = 0; r < ROWS; r++) { double L = rowLen(f, r); if (L <= 0.05) continue; regions.add(new double[][] { { 0, r / (double) ROWS }, { L, r / (double) ROWS }, { L, (r + 1) / (double) ROWS + 0.004 }, { 0, (r + 1) / (double) ROWS + 0.004 } }); } }
    else regions.add(new double[][] { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } });
    double[][] taper = f.ensign ? null : new double[][] { { 0, 0 }, { 1, 0.43 }, { 1, 0.57 }, { 0, 1 } };
    for (Sh s : shapes) {
      double[][] uv = new double[s.p.length][]; for (int i = 0; i < uv.length; i++) uv[i] = new double[] { s.p[i][0] / ar, f.ensign ? s.p[i][1] : s.p[i][1] };
      for (double[][] reg : regions) {
        double[][] q = clip(uv, reg); if (q != null && taper != null) q = clip(q, taper); if (q == null) continue;
        q = subdivide(q, 0.09); double[][] P = new double[q.length][]; double cu = 0, cv = 0; for (int i = 0; i < q.length; i++) { P[i] = c.at(q[i][0], q[i][1]); cu += q[i][0]; cv += q[i][1]; } cu /= q.length; cv /= q.length;
        double sh = c.shade(cu, cv); double[] base = pal[s.c]; double[] rgb = { Math.min(255, base[0] * sh), Math.min(255, base[1] * sh), Math.min(255, base[2] * sh) };
        Gfx.poly(dr, P, rgb, 255, tf);
      }
    }
    for (double[] h : f.holes) { double r = h[2] * 0.5, hu = h[0], hv = h[1]; if (hu > rowLen(f, Math.min(ROWS - 1, (int) (hv * ROWS)))) continue; int n = 8; double[][] P = new double[n][]; for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / n, rr = r * (0.7 + 0.5 * (((i * 7 + (int) (h[0] * 100)) % 5) / 5.0)); P[i] = c.at(hu + rr / (f.ensign ? ar : ar) * Math.cos(a) * 0.9, hv + rr * Math.sin(a)); }
      Gfx.poly(dr, P, new double[] { 30, 24, 20 }, 235, tf); }
  }
}
