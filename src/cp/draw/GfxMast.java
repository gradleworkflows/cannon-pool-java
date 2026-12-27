package cp.draw;

import cp.*;
import java.util.*;
import static cp.Geo.clamp;
import static cp.draw.Gfx.*;

/** sails.js: masts, yards, rigging fittings and the sails themselves */
public final class GfxMast {
  /** a spar (yard / gaff / boom): the wood picture along it, rope bindings near both ends and an iron cap with a ring on both ends */
  public static void yard(Painter dr, Mast m, double[] y, double[] YARD, Tf tf) {
    double th = y[4] * Sails.yardThick(m, y.length > 5 ? (int) y[5] : 0), L = Jx.hypot(y[2] - y[0], y[3] - y[1]);
    if (L < 4) return;
    double ux = (y[2] - y[0]) / L, uy = (y[3] - y[1]) / L, nx = -uy * th / 2, ny = ux * th / 2;
    double[][] quad = { { y[0] + nx, y[1] + ny }, { y[2] + nx, y[3] + ny }, { y[2] - nx, y[3] - ny }, { y[0] - nx, y[1] - ny } };
    if (!GfxCloth.sparFill(dr, quad, "yard", YARD, tf, y[0], y[1], ux, uy, 255)) { line(dr, y[0], y[1], y[2], y[3], th, rgb(YARD, 1), 255, tf); return; }
    if (L < 22 || th < 2) return;
    boolean far = Math.abs(y[2] - m.x) >= Math.abs(y[0] - m.x); double[][] ends = far ? new double[][] { { y[2], y[3], -1 }, { y[0], y[1], 1 } } : new double[][] { { y[0], y[1], 1 }, { y[2], y[3], -1 } };
    for (double[] e : ends) {
      double ex = e[0], ey = e[1], dir = e[2], bl = Math.max(2.2, th * 0.9);
      for (double off : new double[] { 3.4, 3.4 + bl * 1.1 }) { double s = off * th * 0.6 + bl / 2 - 0.5; GfxCloth.band(dr, "rope", ex + ux * dir * s, ey + uy * dir * s, -uy, ux, th * 1.18, bl, tf, 255); }
      GfxCloth.band(dr, "metal", ex + ux * dir * th * 0.55, ey + uy * dir * th * 0.55, -uy, ux, th * 1.3, th * 1.1, tf, 255); Gfx.ring(dr, ex, ey, Math.max(4.5, th * 1.8), tf, 1);
    }
  }
  /** fittings on the mast pole: m.sty 1 = rope bindings, 2 = iron bands, 3 = both alternating */
  /** a tall mast is built in pieces: the thick lower mast, the topmast above it and the topgallant mast above that. Each piece below a crosstree is a little thicker (a sleeve over the pole), and at every joint sits a cap with its bolts and the fid that carries the piece above */
  static void sections(Painter dr, Mast m, Tf tf, double[] YARD) {
    ArrayList<Rig.XtPt> js = new ArrayList<>(); for (Rig.XtPt x : Rig.xtPts(m)) js.add(x); if (js.isEmpty()) return; js.sort((a, b) -> Double.compare(b.y, a.y));       // lowest joint first
    double pw = m.pw != 0 ? m.pw : 7; double[] wood = rgb(YARD, 1.12), dark = rgb(YARD, 0.62), hi = rgb(YARD, 1.5);
    double yPrev = m.y;
    for (int i = 0; i <= js.size(); i++) {
      boolean last = i == js.size(); double yTop = last ? m.y - m.h : js.get(i).y; double yLo = yPrev; if (Math.abs(yLo - yTop) < 4) { yPrev = yTop; continue; }
      if (!last) {
        double fT = (m.y - yTop) / m.h, fL = (m.y - yLo) / m.h, wT = pw * (1 - 0.53 * fT), wL = pw * (1 - 0.53 * fL), grow = 1.0 + 0.95 * (js.size() - i) / js.size();       // thicker the lower the piece
        double houndLen = Math.min(yLo - yTop, 0.16 * m.h);       // the thick part is the hounded lower length of the piece, below the cap
        double[][] sl = { { m.x - wL * grow / 2, yLo }, { m.x + wL * grow / 2, yLo }, { m.x + (wT * grow + 0.4 * wT) / 2, yTop + 4 }, { m.x - (wT * grow + 0.4 * wT) / 2, yTop + 4 } };
        if (!GfxCloth.sparFill(dr, sl, "mast", wood, tf, m.x, m.y, 1, 0, 255)) poly(dr, sl, wood, 255, tf);
        line(dr, sl[0][0], sl[0][1], sl[3][0], sl[3][1], 1.2, dark, 255, tf); line(dr, sl[1][0], sl[1][1], sl[2][0], sl[2][1], 1.2, dark, 255, tf);
        double cw = wT * grow * 0.5 + wT * 0.55;       // the cap at the head of this piece
        poly(dr, new double[][] { { m.x - cw, yTop + 4 }, { m.x + cw, yTop + 4 }, { m.x + cw, yTop - 3 }, { m.x - cw, yTop - 3 } }, dark, 255, tf);
        line(dr, m.x - cw, yTop - 3, m.x + cw, yTop - 3, 1.4, hi, 255, tf); line(dr, m.x - cw, yTop + 4, m.x + cw, yTop + 4, 1.0, rgb(YARD, 0.4), 255, tf);
        for (int sg = -1; sg <= 1; sg += 2) { circle(dr, m.x + sg * cw * 0.7, yTop + 0.5, 1.0, hi, 255, tf, 6); }
        double fid = Math.min(14, yLo - yTop); line(dr, m.x + wT * 0.35, yTop + 4, m.x + wT * 0.35, yTop + 4 + fid * 0.8, 1.6, rgb(YARD, 0.8), 255, tf);       // the fid / hound that holds the piece above: seen alongside the pole
      }
      yPrev = yTop;
    }
  }
  static void mastFittings(Painter dr, Mast m, Tf tf) {
    int n = Math.max(2, (int) Math.round(m.h / 52)); double pwid = m.pw != 0 ? m.pw : 7;
    for (int i = 0; i < n; i++) {
      double f = 0.1 + 0.8 * (n == 1 ? 0.5 : (double) i / (n - 1)), w = pwid * (1 - 0.53 * f) * 1.14; String key = m.sty == 1 ? "rope" : m.sty == 2 ? "metal" : (i % 2 != 0 ? "metal" : "rope");
      double h = Math.max(2.4, w * (key.equals("rope") ? 0.62 : 0.5));
      GfxCloth.band(dr, key, m.x, m.y - m.h * f, 1, 0, w, h, tf, 255);
    }
  }
  /** bands, crosstrees and the crow's nest: drawn BEFORE the sails */
  static void fittings(Painter dr, Mast m, Tf tf0, double[] YARD) {
    Tf tf = tf0;
    if (m.phi != 0) { final double c = Math.cos(m.phi), sn = Math.sin(m.phi), bx = m.x, by = m.y; tf = (x, y) -> { double X = x - bx, Y = y - by, rx = bx + X * c - Y * sn, ry = by + X * sn + Y * c; return tf0 != null ? tf0.at(rx, ry) : new double[] { rx, ry }; }; }
    if (!Sails.isRopeSail(m) && !Sails.isFixed(m) && m.sty != 0) mastFittings(dr, m, tf);
    if (!Sails.isRopeSail(m) && !Sails.isFixed(m) && !m.rig.equals("sprittop")) sections(dr, m, tf, YARD);
    for (Rig.XtPt x : Rig.xtPts(m)) {
      double pwh = (m.pw != 0 ? m.pw : 7) / 2;
      if (x.nest) { Art.Can A = Art.can("nest"); if (A != null && Gfx.sprite(dr, "nest", m.x, x.y, 0, 1, false, Math.max(2 * x.w, (m.pw != 0 ? m.pw : 7) * 5) / A.w, tf, 255, null)) continue; }
      else { Art.Can A = Art.can("top"); if (A != null && Gfx.sprite(dr, "top", m.x, x.y, 0, 1, false, (2 * x.w) / A.w, tf, 255, null)) continue; }
      if (!x.nest) {
        line(dr, x.x0, x.y, x.x1, x.y, 3.6, rgb(YARD, 1), 255, tf);
        for (int sg = -1; sg <= 1; sg += 2) line(dr, m.x + sg * pwh, x.y + Math.min(16, x.w * 0.9), m.x + sg * x.w * 0.9, x.y + 1, 1.8, rgb(YARD, 0.85), 255, tf);
        for (int sg = -1; sg <= 1; sg += 2) circle(dr, m.x + sg * x.w, x.y, 2.2, rgb(YARD, 1.3), 255, tf, 8);
      } else {
        double hh = Math.max(11, x.w * 0.9), bw = x.w * 0.78;
        poly(dr, new double[][] { { m.x - bw, x.y }, { m.x + bw, x.y }, { m.x + x.w, x.y - hh }, { m.x - x.w, x.y - hh } }, rgb(YARD, 1.05), 255, tf);
        for (int q = -2; q <= 2; q++) line(dr, m.x + q * bw / 2.4, x.y, m.x + q * x.w / 2.4, x.y - hh, 0.8, rgb(YARD, 0.6), 255, tf);
        line(dr, m.x - x.w, x.y - hh, m.x + x.w, x.y - hh, 2.2, rgb(YARD, 1.35), 255, tf);
        line(dr, m.x - bw, x.y - hh * 0.5, m.x + bw * 1.1, x.y - hh * 0.5, 1.2, rgb(YARD, 0.55), 255, tf);
        line(dr, m.x - bw, x.y, m.x + bw, x.y, 2.4, rgb(YARD, 0.7), 255, tf);
      }
    }
  }
  /** a cloth outline that is not convex (the scalloped foot of a half-furled sail) cut into thin vertical slabs, each of them near enough to convex to be filled alone */
  static ArrayList<double[][]> slabs(double[][] s) {
    double x0 = 1e18, x1 = -1e18; for (double[] q : s) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); }
    ArrayList<double[][]> out = new ArrayList<>(); int n = Math.max(1, (int) Math.ceil((x1 - x0) / 8));
    for (int i = 0; i < n; i++) { double a = x0 + (x1 - x0) * i / n, b = x0 + (x1 - x0) * (i + 1) / n + 0.6; double[][] c = clipX(clipX(s, a, true), b, false); if (c.length >= 3) out.add(c); }
    return out;
  }
  static double[][] clipX(double[][] P, double x, boolean keepRight) {
    ArrayList<double[]> o = new ArrayList<>(); for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; boolean ia = keepRight ? a[0] >= x : a[0] <= x, ib = keepRight ? b[0] >= x : b[0] <= x;
      if (ia) o.add(a); if (ia != ib) { double t = (x - a[0]) / (b[0] - a[0]); o.add(new double[] { x, a[1] + (b[1] - a[1]) * t }); } }
    return o.toArray(new double[0][]);
  }
  static boolean convexPoly(double[][] s) {
    int sg = 0;
    for (int i = 0; i < s.length; i++) { double[] a = s[i], b = s[(i + 1) % s.length], c = s[(i + 2) % s.length]; double z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]); if (Math.abs(z) < 1e-6) continue; int g = z > 0 ? 1 : -1; if (sg == 0) sg = g; else if (g != sg) return false; }
    return true;
  }
  static double[][] copy2(double[][] p) { double[][] r = new double[p.length][]; for (int i = 0; i < p.length; i++) r[i] = new double[] { p[i][0], p[i][1] }; return r; }

  /** when set, every sail outline (ship-local) drawn is added here (shadows use it) */
  public static ArrayList<double[][]> SAILS;
  /** the hull's outline pieces (ship-local), set by the caller while it draws masts: a bowsprit's heel inside the hull is not drawn */
  public static List<double[][]> HULL;
  /** draw one mast; tf maps ship-local -> output coordinates */
  /** the rolled-up cloth along a yard b = {x0, y0, x1, y1, thickness, furl}: lumpy, with a gasket (tie) every few paces; the roll swells as more cloth is gathered into it */
  /** which way the furl curls: false = up and over the front of the cloth, true = back towards the mast (the other way) */
  public static boolean CURL_BACK = Boolean.getBoolean("cp.curlback");
  /** a rope drawn with the real rope texture along a chain of points, the strands running on without a break from one piece to the next; a thin dark shadow lies under it */
  static void ropeRun(Painter dr, double[][] p, double th, Tf tf) {
    double ph = 0;
    for (int i = 0; i + 1 < p.length; i++) { double l = Jx.hypot(p[i + 1][0] - p[i][0], p[i + 1][1] - p[i][1]); if (l < 0.01) continue;
      line(dr, p[i][0] + 1.2, p[i][1] + 0.6, p[i + 1][0] + 1.2, p[i + 1][1] + 0.6, th * 0.9, c(20, 14, 8), 70, tf);
      if (!Gfx.rope(dr, p[i][0], p[i][1], p[i + 1][0], p[i + 1][1], th, null, 255, tf, ph)) line(dr, p[i][0], p[i][1], p[i + 1][0], p[i + 1][1], th * 0.8, c(196, 160, 98), 255, tf);
      ph += l * Art.ropeH / (Art.ropeW * th); }
  }
  /** a rope hanging between two points: it sags under its own weight by sag (more when slack) */
  static double[][] hang(double x0, double y0, double x1, double y1, double sag, int n) { double[][] r = new double[n + 1][]; for (int j = 0; j <= n; j++) { double f = (double) j / n; double sg = sag * 4 * f * (1 - f); r[j] = new double[] { x0 + (x1 - x0) * f + GX * sg, y0 + (y1 - y0) * f + GY * sg }; } return r; }
  static boolean CLEW_ROPES;
  /** the spars of the ship (each mast and the bowsprit as a segment {x0,y0,x1,y1}, ship-local): where a line from a yard can be belayed besides the deck; set by whoever draws the masts, null = just the deck at the foot of the mast */
  public static List<double[]> SUP;
  /** the belay points the designer set (bitts, cleats): the furling lines of the sails end on the nearest one below their yard, else they find the spar or the deck themselves */
  public static List<double[]> BEL;
  static double[] belay(double x, double y0) {
    double[] best = null, bd = null; double bs = 1e18; if (BEL == null) return null;
    for (double[] b : BEL) { if (b[1] < y0 - 2) continue; double sc = Math.hypot(b[0] - x, (b[1] - y0) * 0.35); if (sc < bs) { bs = sc; best = b; } }
    return best;
  }
  static void bitt(Painter dr, double x, double y, Tf tf) {
    double[][] P = { { x - 4, y }, { x - 4, y - 7 }, { x + 4, y - 7 }, { x + 4, y } }; double[] a = tf.at(x - 4, y), b = tf.at(x - 4, y - 7), c2 = tf.at(x + 4, y - 7), d2 = tf.at(x + 4, y), e = tf.at(x - 6, y - 7), f = tf.at(x + 6, y - 7);
    ropeRun(dr, new double[][] { { x - 4, y }, { x - 4, y - 7 } }, 2.4, tf); ropeRun(dr, new double[][] { { x + 4, y }, { x + 4, y - 7 } }, 2.4, tf); ropeRun(dr, new double[][] { { x - 6, y - 6 }, { x + 6, y - 6 } }, 2.0, tf);
  }
  public static List<double[]> supports(List<Mast> ms, double f) {
    ArrayList<double[]> o = new ArrayList<>(); for (Mast k : ms) { if (k == null || !k.alive || Sails.isRopeSail(k)) continue; double[] t = Sails.mastTip(k, f); o.add(new double[] { k.x, k.y, t[0], t[1] }); } return o;
  }
  /** the y where a line coming down at x from y0 really ends: on the first spar or hull surface under it, else dflt (the foot of the mast). A line never ends in the air beside a bowsprit. */
  static double supY(double x, double y0, double dflt) {
    double best = Double.MAX_VALUE;
    if (SUP != null) for (double[] sg : SUP) { double xa = sg[0], ya = sg[1], xb = sg[2], yb = sg[3]; if (Math.abs(xb - xa) < 1.5) continue; double lo = Math.min(xa, xb), hi = Math.max(xa, xb); if (x < lo - 4 || x > hi + 4) continue; double yy = ya + (yb - ya) * clamp((x - xa) / (xb - xa), 0, 1); if (yy >= y0 - 1 && yy < best) best = yy; }
    if (HULL != null) for (double[][] h : HULL) for (int i = 0; i < h.length; i++) { double[] a = h[i], b = h[(i + 1) % h.length]; if ((a[0] - x) * (b[0] - x) > 0 || a[0] == b[0]) continue; double yy = a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0]); if (yy >= y0 - 1 && yy < best) best = yy; }
    if (best == Double.MAX_VALUE && SUP != null) { double bd = 120; for (double[] sg : SUP) { double xa = sg[0], ya = sg[1], xb = sg[2], yb = sg[3]; if (Math.abs(xb - xa) < 1.5) continue; double lo = Math.min(xa, xb), hi = Math.max(xa, xb); if (x < lo - 45 || x > hi + 45) continue; double yy = ya + (yb - ya) * clamp((x - xa) / (xb - xa), 0, 1); if (y0 - yy < bd) { bd = y0 - yy; best = yy; } } }       // a sail hanging under a spar (the sprit sails): its lines go up to the spar
    return best == Double.MAX_VALUE ? dflt : best;
  }
  /** on a bowsprit the lines of its sails do not drop to a deck: from where they meet the spar they are led in along it (a little above it) to the bow, where they are belayed */
  static void toBow(Painter dr, Mast m, double x, double y, double th, Tf tf) {
    if (!Sails.leans(m)) return; double[] t = Sails.mastTip(m, 1); double dx = t[0] - m.x, dy = t[1] - m.y, L = Math.hypot(dx, dy); if (L < 1) return;
    double u = clamp(((x - m.x) * dx + (y - m.y) * dy) / (L * L), 0, 1), px = m.x + dx * u, py = m.y + dy * u; if (Math.hypot(x - px, y - py) > 30 || u < 0.2) return;
    double ex = m.x + dx * 0.1, ey = m.y + dy * 0.1, nx = dy / L, ny = -dx / L; if (ny > 0) { nx = -nx; ny = -ny; }
    ropeRun(dr, hang(x, y, ex + nx * 5, ey + ny * 5, Math.min(8, u * L * 0.03), 16), th, tf);
    { double[] dp = tf.at(ex + nx * 5, ey + ny * 5); disc(dr, dp[0], dp[1], 2.2, c(40, 30, 22), 255); }      // belayed on a bitt at the bow
  }
  /** the footrope (horse) under a yard on a bowsprit: a rope slung under the yard on short stirrups, where the sailors stand to roll the sail onto it */
  static void footrope(Painter dr, double yl, double yr, double yy, Tf tf) {
    double hl = (yr - yl) / 2; if (hl < 12) return; double dd = Math.min(16, 5 + 0.1 * hl), x0 = yl + 0.04 * hl, x1 = yr - 0.04 * hl;
    ropeRun(dr, hang(x0, yy + dd, x1, yy + dd, dd * 0.35, 18), 1.6, tf);
    int n = Math.max(3, (int) (hl / 18)); for (int k = 0; k <= n; k++) { double x = x0 + (x1 - x0) * k / n, sg = 4 * (k / (double) n) * (1 - k / (double) n) * dd * 0.35; ropeRun(dr, new double[][] { { x, yy + 1 }, { x, yy + dd + sg } }, 1.0, tf); }
    ropeRun(dr, new double[][] { { x0, yy + dd }, { x0 - 3, yy + 2 } }, 1.2, tf); ropeRun(dr, new double[][] { { x1, yy + dd }, { x1 + 3, yy + 2 } }, 1.2, tf);
  }
  /** the ropes of the lower corners, as they really work: while the sail is set the sheets hold the clews taut and out, the clewlines hang slack; when it is furled the clewlines haul the clews up to the yard and the sheets hang slack */
  static void sailRopes(Painter dr, Mast m, Sails.Shape sh, double fk, Tf tf) {
    double tens = 1 - clamp(fk / 0.12, 0, 1); tens = tens * tens * (3 - 2 * tens);       // 1 = sheets taut (sail set), 0 = slack
    for (int i = 0; i < sh.clews.size(); i++) { double[] cl = sh.clews.get(i); if (cl == null) continue;
      double[] yd = null; int ny = 0; for (double[] y : sh.yards) if ((int) y[5] == i) { yd = y; ny++; } if (yd == null || ny != 1 || Math.abs(yd[3] - yd[1]) > 0.08 * Math.abs(yd[2] - yd[0]) + 1) continue;
      double yl = Math.min(yd[0], yd[2]), yr = Math.max(yd[0], yd[2]), yy = yd[1], hl = (yr - yl) / 2, xm = (yl + yr) / 2;
      double below = m.y, bxl = cl[0] - 0.1 * hl, bxr = cl[2] + 0.1 * hl; for (double[] o : sh.yards) { double oy = (o[1] + o[3]) / 2; if (oy > yy + 20 && oy < below && Math.abs(o[3] - o[1]) < 0.08 * Math.abs(o[2] - o[0]) + 1) { below = oy; bxl = Math.min(o[0], o[2]); bxr = Math.max(o[0], o[2]); } }
      for (int e = 0; e < 2; e++) { double sgn = e == 0 ? -1 : 1, cx = e == 0 ? cl[0] : cl[2], cy = e == 0 ? cl[1] : cl[3], tx = e == 0 ? bxl : bxr, ty = Math.max(cy + 14, below < m.y - 1 ? below : supY(e == 0 ? bxl : bxr, cy + 14, m.y));
        double len = Math.hypot(tx - cx, ty - cy);       // the sheet: from the clew down and out to the yard below (or the deck): straight when the sail is set
        ropeRun(dr, hang(cx, cy, tx, ty, len * (0.01 + 0.025 * (1 - tens)), 14), 2.2, tf);
        if (below < m.y - 1) { double xc = (bxl + bxr) / 2, hw = (bxr - bxl) / 2, mx2 = xc + sgn * 0.1 * hw, dxx = xm + sgn * (16 + 0.14 * hl);       // a topsail sheet goes through the block at the end of the yard below, in along that yard, and down to the deck by the mast
          ropeRun(dr, hang(tx, ty + 2, mx2, ty + 4, 1.5, 10), 2.0, tf); ropeRun(dr, hang(mx2, ty + 4, dxx, supY(dxx, ty + 8, m.y), 3, 14), 2.0, tf); }
        double bx = e == 0 ? yl + 0.3 * hl : yr - 0.3 * hl, by = yy + 3, cl2 = Math.hypot(bx - cx, by - cy);       // the clewline: from the clew up to its block on the yard: slack while the sail is set, hauled taut as it is furled
        ropeRun(dr, hang(cx, cy, bx, by, cl2 * (0.02 + 0.16 * tens), 12), 1.7, tf);
        double lx = e == 0 ? cl[4] : cl[6], ly = e == 0 ? cl[5] : cl[7];       // the leechline: from the middle of the side edge up to a block at the yardarm and down to the deck: it hauls the side of the sail up to the yard when furling
        double lbx = e == 0 ? yl + 0.07 * hl : yr - 0.07 * hl, ll = Math.hypot(lbx - lx, yy + 3 - ly);
        ropeRun(dr, hang(lx, ly, lbx, yy + 3, ll * (0.02 + 0.12 * tens), 10), 1.5, tf);
        { double lx2 = xm + sgn * (12 + 0.12 * hl), ly2 = Math.max(yy + 15, supY(lx2, yy + 15, m.y)); double[] bp = belay(lx2, yy + 15); if (bp != null) { lx2 = bp[0]; ly2 = bp[1]; } ropeRun(dr, hang(lbx, yy + 3, lx2, ly2, 3, 14), 1.5, tf); if (bp != null) bitt(dr, bp[0], bp[1], tf); else toBow(dr, m, lx2, ly2, 1.5, tf); }
        double fx = xm + sgn * (6 + 0.1 * hl), fy = Math.max(by + 12, supY(fx, by + 12, m.y)); double[] bp2 = belay(fx, by + 12); if (bp2 != null) { fx = bp2[0]; fy = bp2[1]; }       // and on down from the block to the deck by the mast
        ropeRun(dr, hang(bx, by, fx, fy, Math.min(10, (fy - by) * 0.03 + 2), 14), 1.7, tf); if (bp2 != null) bitt(dr, fx, fy, tf); else toBow(dr, m, fx, fy, 1.7, tf); } }
  }
  /** how thick the roll is at a place along the spar: the sqrt of how much cloth hangs there (a triangle has none at its point), 1 for a plain sail */
  static double pmul(double[] b, double u) {
    if (b.length < 18) return 1; double x = clamp(u, 0, 1) * 9.999; int k = (int) x; double f = x - k, a = b[8 + k], c = b[8 + Math.min(9, k + 1)], v = a + (c - a) * f;
    return clamp(Math.sqrt(Math.max(v, 0)), 0.38, 1.7);
  }
  /** which way is down, in the ship's own coordinates (the mast is cut in ship-local space and then turned with the ship): hanging ropes, loose edges and gasket tails hang this way, so on a heeled ship they still hang straight down in the world */
  public static double GX = 0, GY = 1;
  public static void gravity(double gx, double gy) { double l = Math.hypot(gx, gy); if (l < 1e-9) { GX = 0; GY = 1; } else { GX = gx / l; GY = gy / l; } }
  static double FT = 0, FW = 0.3;       // time and wind of the mast being drawn: a furled sail still swings
  static void furlRoll(Painter dr, Mast m, double[] b, double[] sail, double k0, Tf tf) { furlRoll(dr, m, b, sail, k0, tf, m.y); }
  /** the cloth gathered on a yard: between half and fully furled the bundle at the yard hands its cloth over, little by little, to the roll that is wound up from the foot of the sail */
  static void furlRoll(Painter dr, Mast m, double[] b, double[] sail, double k0, Tf tf, double below) {
    double fk0 = b.length > 5 ? b[5] : 1, s0 = clamp((fk0 - 0.5) / 0.5, 0, 1), sh1 = clamp(s0 / 0.5, 0, 1), sm = sh1 * sh1 * (3 - 2 * sh1), Dh = b.length > 7 ? b[7] : 0; if (Sails.ONE_BUNDLE || Math.abs(b[3] - b[1]) > 0.15 * Jx.hypot(b[2] - b[0], b[3] - b[1])) sm = 0;       // one band of cloth only: the bundle at the yard gives way to the roll at the foot while the loops flatten
    if (sm < 0.999) furlRoll1(dr, m, b, sail, k0, tf, below, 1 - sm, 0, sm < 0.5);
    if (sm > 0.02) furlRoll1(dr, m, b, sail, k0, tf, below, sm, Dh * (1 - s0) * (0.65 + 0.35 * sm), sm >= 0.5);
  }
  static void furlRoll1(Painter dr, Mast m, double[] b, double[] sail, double k0, Tf tf, double below, double scale, double depth, boolean ropes) {
    double dx = b[2] - b[0], dy = b[3] - b[1], L = Jx.hypot(dx, dy); if (L < 2) return; double ux = dx / L, uy = dy / L, nx = -uy, ny = ux, fk = b.length > 5 ? b[5] : 1;
    double fin = clamp((fk - 0.9) / 0.1, 0, 1); fin = fin * fin * (3 - 2 * fin); double th = 1 + Math.min(30, Math.max(5, 0.13 * b[4])) * fk * scale * (1 - 0.38 * fin), gap = Math.max(14, th * 3.0);       // half-thickness of the roll; the gaskets (ties) are a gap apart and the cloth swells between them
    double sm0 = clamp((fk - 0.5) / 0.5, 0, 1), sm = sm0 * sm0 * (3 - 2 * sm0);
    final double cen = Math.max(depth + th * (0.95 - 0.75 * (1 - sm0)), th * 0.95 + 1.5);
    final double sw0 = th * (0.06 + 0.22 * FW) * fk;       // the loose cloth swings a little with wind and the roll of the ship
    int N = Math.max(6, (int) (L / 5)); double[][] top = new double[N + 1][], bot = new double[N + 1][];
    for (int i = 0; i <= N; i++) {
      double u = (double) i / N, tl = th * pmul(b, u), cenl = Math.max(depth + tl * (0.95 - 0.75 * (1 - sm0)), tl * 0.95 + 1.5), ends = Math.min(1, Math.min(u, 1 - u) * L / (tl * (3.2 + 3.8 * fin))), lump = 1 + 0.05 * Math.sin(u * L * 0.11 + tl), r = tl * (0.34 + 0.66 * Math.pow(Math.sin(ends * Math.PI / 2), 0.8)) * lump * (1 + 0.3 * Math.sin(Math.PI * ((u * L / gap) % 1.0))), cx = b[0] + dx * u + nx * cenl, cy = b[1] + dy * u + ny * cenl;       // a tight sausage lying on the yard, blunt at the ends, as wide as the yard
      r = tl * 0.95 + 4 + (r - tl * 0.95 - 4) * Math.pow(ends, 0.6) ; r = Math.max(r, tl * 0.95 + 4); double rt = tl * 0.95 + 1.5, sg = 0;       // the ends of the bundle sag a little under their weight
      double ruf = tl * 0.3 * Math.pow(Math.abs(Math.sin(Math.PI * u * L / (tl * 1.15) + 2.2 * Math.sin(u * L * 0.05))), 0.8) * (0.6 + 0.4 * Math.sin(u * L * 0.09 + tl));       // the loose lower edge hangs in ruffles, as in the photos
      double hg = 0 * tl * Math.abs(uy) * (1 + 0.15 * FW * Math.sin(FT * 1.1 + u * 3)), hs = hg * (0.6 + 0.4 * Math.sin(Math.PI * u));       // on a slanted spar the roll hangs from its ties: gravity lets it drop below the spar, more in the middle
      double dgB = hs + ruf * (1 + 0.3 * fin * Math.sin(FT * 1.9 + u * L * 0.06)) + sg + th * 0.2 * Math.sin(Math.PI * ((u * L / gap) % 1.0)) * Math.abs(ux), dgT = sg * 0.5 + hs, swx = sw0 * (0.3 + 0.7 * Math.sin(Math.PI * ((u * L / gap) % 1.0))) * Math.sin(FT * 1.3 + u * L * 0.04);
      top[i] = new double[] { cx - nx * rt + GX * dgT, cy - ny * rt + GY * dgT }; bot[i] = new double[] { cx + nx * r + GY * swx + GX * dgB, cy + ny * r - GX * swx + GY * dgB };       // gravity: the loose lower edge hangs straight down (in the world) whatever the angle of the spar or of the ship, and the cloth sags between the ties
    }
    double[][] P = new double[2 * (N + 1)][]; for (int i = 0; i <= N; i++) { P[i] = top[i]; P[2 * N + 1 - i] = bot[i]; }
    int si = b.length > 6 ? (int) b[6] : -1; double[] stint = si >= 0 && m.sct != null && si < m.sct.length && m.sct[si] != null && m.sct[si].length >= 3 ? m.sct[si] : null;       // the roll is cut from the sail's own cloth: its texture, its tint
    double[] sflat = stint != null ? new double[] { sail[0] * stint[0] / 255, sail[1] * stint[1] / 255, sail[2] * stint[2] / 255 } : sail, base = rgb(sflat, 0.9 * k0);
    if (si < 0 || !GfxCloth.clothBands(dr, P, java.util.Collections.singletonList(P), Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k0, tf, 255, m.y, stint)) poly(dr, P, base, 255, tf);
    { int nt = 0; for (int j = 0; j < nt; j++) { double hh = Math.sin((j + 1) * 78.233 + th) * 43758.5453; hh -= Math.floor(hh); double u = 0.08 + 0.84 * (j + 0.3 + 0.4 * hh) / nt, ln = th * (0.35 + 0.7 * hh) * fk, wd = th * (0.9 + 0.5 * hh); int i0 = (int) (u * N); i0 = Math.max(1, Math.min(N - 1, i0));       // loose cloth that was not tucked in: it hangs out from under the bundle
        double[] a0 = bot[i0 - 1], a1 = bot[i0 + 1], mid = { (a0[0] + a1[0]) / 2 + nx * ln, (a0[1] + a1[1]) / 2 + ny * ln + 1 }; double[][] tail = { { mid[0] - ux * wd, a0[1] - 2 }, { mid[0] - ux * wd * 0.8, mid[1] - ln * 0.35 }, { mid[0] - ux * wd * 0.35 + ux * 2 * (hh - 0.5), mid[1] }, { mid[0] + ux * wd * 0.3 + ux * 2 * (hh - 0.5), mid[1] }, { mid[0] + ux * wd * 0.85, mid[1] - ln * 0.3 }, { mid[0] + ux * wd, a1[1] - 2 } };
        if (si < 0 || !GfxCloth.clothBands(dr, tail, java.util.Collections.singletonList(tail), Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k0 * 0.8, tf, 255, m.y, stint)) poly(dr, tail, rgb(sflat, 0.75 * k0), 255, tf); } }
    double[][] bands = new double[16][]; for (int j = 0; j < 16; j++) { double f0 = j / 16.0, f1 = (j + 1) / 16.0, fm = (f0 + f1) / 2; bands[j] = fm < 0.3 ? new double[] { f0, f1, 255, 250, 235, 60 * (1 - fm / 0.3) } : fm > 0.5 ? new double[] { f0, f1, 14, 9, 6, 125 * Math.pow((fm - 0.5) / 0.5, 1.4) } : new double[] { f0, f1, 0, 0, 0, 0 }; }       // light from above: the roll is lit on top and fades to dark round the underside
    for (double[] bd : bands) for (int i = 0; i < N; i++) { double[] t0 = top[i], b0 = bot[i], t1 = top[i + 1], b1 = bot[i + 1]; if (Math.hypot(b0[0] - t0[0], b0[1] - t0[1]) < 4 || Math.hypot(b1[0] - t1[0], b1[1] - t1[1]) < 4) continue;       // no shading bands where the cloth is a thread: they would float in the air
      double[][] q = { { t0[0] + (b0[0] - t0[0]) * bd[0], t0[1] + (b0[1] - t0[1]) * bd[0] }, { t1[0] + (b1[0] - t1[0]) * bd[0], t1[1] + (b1[1] - t1[1]) * bd[0] }, { t1[0] + (b1[0] - t1[0]) * bd[1], t1[1] + (b1[1] - t1[1]) * bd[1] }, { t0[0] + (b0[0] - t0[0]) * bd[1], t0[1] + (b0[1] - t0[1]) * bd[1] } };
      if (bd[5] > 0.5) poly(dr, q, c(bd[2], bd[3], bd[4]), bd[5], tf); }
    for (int e2 = 0; e2 < 0; e2++) { int i0 = e2 == 0 ? 0 : N - 2, i1 = e2 == 0 ? 2 : N; for (int i = i0; i < i1; i++) { double[] t0 = top[i], b0 = bot[i], t1 = top[i + 1], b1 = bot[i + 1]; poly(dr, new double[][] { t0, t1, b1, b0 }, c(12, 8, 5), 55, tf); } }       // the ends are pressed in, so they are in shade
    for (int j = 0; j < 5; j++) { double f = 0.18 + 0.15 * j, ph = j * 2.3 + th; f = 0.06 + (((f - 1.6 * sm * (fk - 0.5)) % 0.88) + 0.88) % 0.88; int i = 0;       // long soft wrinkles run along the bundle, broken here and there
      while (i < N - 1) { int len = 3 + (int) (4 * (0.5 + 0.5 * Math.sin(ph + i * 0.7))); int e3 = Math.min(N - 1, i + len); boolean on = Math.sin(ph * 3 + i * 0.37) > -0.25;
        if (on) for (int q = i; q < e3; q++) { double fa = f + 0.04 * Math.sin(q * 0.8 + ph), fb = f + 0.04 * Math.sin((q + 1) * 0.8 + ph); double[] t0 = top[q], b0 = bot[q], t1 = top[q + 1], b1 = bot[q + 1];
          double x0 = t0[0] + (b0[0] - t0[0]) * fa, y0 = t0[1] + (b0[1] - t0[1]) * fa, x1 = t1[0] + (b1[0] - t1[0]) * fb, y1 = t1[1] + (b1[1] - t1[1]) * fb; line(dr, x0, y0, x1, y1, 1.5, c(14, 9, 6), 80, tf); line(dr, x0, y0 + 1.3, x1, y1 + 1.3, 0.9, c(255, 250, 235), 38, tf); }
        i = e3 + 1 + (int) (2 * (0.5 + 0.5 * Math.sin(ph + i))); } }
    for (int e2 = 0; e2 < 0; e2++) { int i0 = e2 == 0 ? 0 : N, i1 = e2 == 0 ? 1 : N - 1; double sgn = e2 == 0 ? -1 : 1; double[] bb = bot[i0], bn = bot[i1];       // the corner of the sail (the earing) is left hanging at the end of the bundle, and a tie is put close to the end
      double[][] cn = { { bn[0], bn[1] - 1 }, { bb[0] + sgn * ux * th * 0.5 + nx * th * 0.1, bb[1] + sgn * uy * th * 0.5 + th * 0.5 }, { bb[0] + sgn * ux * th * 0.1 + nx * th * 0.2, bb[1] + th * 1.0 }, { bb[0] - sgn * ux * th * 0.5, bb[1] + th * 0.45 } };
      if (si < 0 || !GfxCloth.clothBands(dr, cn, java.util.Collections.singletonList(cn), Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k0 * 0.8, tf, 255, m.y, stint)) poly(dr, cn, rgb(sflat, 0.75 * k0), 255, tf);
      double ex = b[0] + dx * (e2 == 0 ? 0.075 : 0.925) - nx * th * -0.95, ey = b[1] + dy * (e2 == 0 ? 0.075 : 0.925) - ny * th * -0.95, er = th * 0.9;
      line(dr, ex - 2 - nx * er, ey - ny * er, ex - 2 + nx * er, ey + ny * er, 4, c(12, 8, 5), 50, tf); line(dr, ex - nx * er, ey - ny * er, ex + nx * er, ey + ny * er, 2.4, c(80, 60, 38), 255, tf); }
    for (double d = gap; d < L - 3; d += gap) { double u0 = d / L * N; int iq = Math.max(0, Math.min(N - 1, (int) u0)); double fq = u0 - iq; double[] tq = top[iq], tq1 = top[iq + 1], bq = bot[iq], bq1 = bot[iq + 1];       // a tie always runs from the yard to the lower edge of the bundle, wherever that edge is
      double tx = tq[0] + (tq1[0] - tq[0]) * fq, ty = tq[1] + (tq1[1] - tq[1]) * fq, bx = bq[0] + (bq1[0] - bq[0]) * fq, by = bq[1] + (bq1[1] - bq[1]) * fq;
      line(dr, tx - 3, ty, bx - 3, by, 5, c(12, 8, 5), 45, tf); line(dr, tx + 3, ty, bx + 3, by, 4, c(12, 8, 5), 30, tf);
      ropeRun(dr, new double[][] { { tx, ty }, { (tx + bx) / 2 + 0.8, (ty + by) / 2 }, { bx, by } }, 2.6, tf);
      { double ph = d * 0.37, ang = (0.12 + 0.35 * FW) * Math.sin(FT * 2.1 + ph), ln = 8 + 4 * Math.sin(ph * 3);       // the loose end of each gasket hangs straight down and swings
        double[][] tail = new double[5][]; for (int j = 0; j < 5; j++) { double v = j / 4.0, a = ang * v * v; double sd = Math.sin(a) * ln * v, dn = 1 + Math.cos(a) * ln * v; tail[j] = new double[] { bx + GY * sd + GX * dn, by - GX * sd + GY * dn }; } ropeRun(dr, tail, 1.6, tf); } }
    if (ropes && !CLEW_ROPES) for (int e2 = 0; e2 < 2; e2++) { double sgn = e2 == 0 ? -1 : 1;       // when the sail is furled its corners (clews) are hauled right up to the yardarms
      double[] ya = e2 == 0 ? new double[] { b[0] + nx * cen * 0.9, b[1] + ny * cen * 0.9 } : new double[] { b[2] + nx * cen * 0.9, b[3] + ny * cen * 0.9 };
      double xm = (b[0] + b[2]) / 2, hl = L / 2;
      double sy = Math.max(ya[1] + 12, below), sx = ya[0] - sgn * 0.1 * hl;       // the sheet hangs slack from the clew down to the yard below (or the deck for a course)
      double[][] sheet = hang(ya[0] - sgn * 2, ya[1] + 3, sx, sy, Math.min(14, (sy - ya[1]) * 0.07 + 3), 12);
      ropeRun(dr, sheet, 2.2, tf);
      double cx0 = ya[0] - sgn * 0.3 * hl, cy0 = ya[1] + 3, fx = xm + sgn * (6 + 0.1 * hl), fy = Math.max(cy0 + 12, m.y);       // the clewline: from its block on the yard, down in front of the sail to the deck by the mast
      double[][] clew = hang(cx0, cy0, fx, fy, Math.min(10, (fy - cy0) * 0.03 + 2), 14);
      ropeRun(dr, clew, 1.8, tf); }
    for (double d = -1; d < -2; d += gap) { double r = th * 1.08, cx = b[0] + ux * d - nx * th * -0.95, cy = b[1] + uy * d - ny * th * -0.95;
      line(dr, cx - 3 - nx * r, cy - ny * r, cx - 3 + nx * r, cy + ny * r, 5, c(12, 8, 5), 45, tf); line(dr, cx + 3 - nx * r, cy - ny * r, cx + 3 + nx * r, cy + ny * r, 4, c(12, 8, 5), 30, tf);       // the cloth is pinched in by the tie: shade either side of it
      line(dr, cx - nx * r, cy - ny * r, cx + nx * r, cy + ny * r, 2.4, c(80, 60, 38), 255, tf); line(dr, cx - 1 - nx * r, cy - ny * r, cx - 1 + nx * r, cy + ny * r, 0.8, c(150, 118, 72), 200, tf); }
  }
  public static void mast(Painter dr, Mast m, double facing, Tf tf, double t, Sails.Wind wind, boolean furled, double tear, List<double[]> holes) { mast(dr, m, facing, tf, t, wind, furled ? 1.0 : 0.0, tear, holes); }
  public static void mast(Painter dr, Mast m, double facing, Tf tf, double t, Sails.Wind wind, double furl, double tear, List<double[]> holes) {
    FT = t; FW = wind != null ? Math.min(1.2, wind.speed) : 0.3;
    final boolean furled = furl > 0.02; Sails.Shape sh = Sails.mastShape(m, facing, t, wind, furl); double k0 = 1 - 0.35 * clamp(tear, 0, 1);
    Timbers.Timber mtb = m.wood != Integer.MIN_VALUE ? Timbers.timberOf(m.wood) : null;
    double[] POLEc = mtb != null ? rgbMul(mtb.col, 0.72) : Gfx.POLE, YARDc = mtb != null ? rgbMul(mtb.col, 0.62) : Gfx.YARD;
    final Sails.Shape shF = sh; final double[] POLEf = POLEc, YARDf = YARDc;
    Runnable poleAndNest = () -> {
    if (Sails.isRopeSail(m)) { double[] tp = Sails.mastTip(m, facing); if (!Gfx.rope(dr, m.x, m.y, tp[0], tp[1], 3, null, 255, tf, 0.3)) line(dr, m.x, m.y, tp[0], tp[1], 1.8, c(205, 170, 105), 255, tf); }
    else if (m.hin > 0 && HULL != null && !HULL.isEmpty()) {       // a bowsprit whose heel is inside the hull: only what shows outside the hull is drawn
      ArrayList<double[][]> pcs = new ArrayList<>(); pcs.add(shF.pole);
      for (double[][] h : HULL) for (Geo.Part hp : Geo.convexPartsNC(copy2(h))) { ArrayList<double[][]> nx = new ArrayList<>(); for (double[][] q : pcs) { if (Geo.satGap(q, hp.pts) >= -0.2) nx.add(q); else for (double[][] r : Cut.convexDiff(q, hp.pts)) if (Math.abs(Geo.polyArea(r)) > 0.3) nx.add(r); } pcs = nx; }
      for (double[][] q : pcs) if (!GfxCloth.sparFill(dr, q, "mast", POLEf, tf, m.x, m.y, 1, 0, 255)) poly(dr, q, rgb(POLEf, 1), 255, tf);
    }
    else if (!GfxCloth.sparFill(dr, shF.pole, "mast", POLEf, tf, m.x, m.y, 1, 0, 255)) poly(dr, shF.pole, rgb(POLEf, 1), 255, tf);
    if (!Sails.isRopeSail(m) && !(m.hin > 0 && HULL != null && !HULL.isEmpty())) ribbonLoop(dr, shF.pole, 1.4, rgb(POLEf, 0.55), 255, tf);
    fittings(dr, m, tf, YARDf);
    };
    if (m.ml == 0) poleAndNest.run();      // behind the sails (a sail looks forward and hides its mast and nest), unless the mast is set in front of them
    Sails.Shape restSh = null;
    if (wind != null) restSh = restShape(m, facing);
    final Sails.Shape rest = restSh; boolean[] flat = { false };
    final double kk = k0; double lean = Sails.leans(m) || Sails.isRopeSail(m) || m.rig.equals("sprittop") ? 0 : m.phi;
    sailLoop:
    for (int si = 0; si < sh.sails.size(); si++) {
      double[][] s = sh.sails.get(si); final int fsi = si; if (s == null || s.length < 3) continue;       // a sail shot away on its own: its place is empty
      final double k = m.stear != null && si < m.stear.length ? 1 - 0.35 * clamp(m.stear[si], 0, 1) : k0; if (SAILS != null && s != null && s.length >= 3) SAILS.add(s);
      double[] stint = m.sct != null && (m.rig.equals("junk") ? 0 : si) < m.sct.length && m.sct[m.rig.equals("junk") ? 0 : si] != null && m.sct[m.rig.equals("junk") ? 0 : si].length >= 3 ? m.sct[m.rig.equals("junk") ? 0 : si] : null;
      double[] sflat = stint != null ? new double[] { SAIL[0] * stint[0] / 255, SAIL[1] * stint[1] / 255, SAIL[2] * stint[2] / 255 } : SAIL;
      ArrayList<double[][]> hs = new ArrayList<>();
      if (holes != null) for (double[] hl : holes) if ((hl.length > 4 ? (int) hl[4] : 0) == si) hs.add(Combat.sailHolePoly(s, hl));
      List<double[][]> wp;
      if (!hs.isEmpty()) {
        ArrayList<double[][]> pcs = new ArrayList<>(); for (Geo.Part c : Geo.convexPartsNC(copy2(s))) pcs.add(c.pts);
        for (double[][] h : hs) { ArrayList<double[][]> nx = new ArrayList<>(); for (double[][] q : pcs) { if (Geo.satGap(q, h) >= -0.2) nx.add(q); else for (double[][] r : Cut.convexDiff(q, h)) if (Math.abs(Geo.polyArea(r)) > 0.3) nx.add(r); } pcs = nx; }
        wp = pcs;
        double[][] rs = rest != null ? rest.sails.get(si) : sh.sails.get(si); if (si < sh.rdense.size() && sh.rdense.get(si) != null && sh.rdense.get(si).length == s.length) rs = sh.rdense.get(si);
        boolean ok = rs != null && rs.length == s.length && GfxCloth.clothMesh(dr, s, rs, pcs, Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k, tf, 255, m.x, m.y, stint, lean);
        if (!ok && !GfxCloth.clothBands(dr, s, pcs, Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k, tf, 255, m.y, stint)) { flat[0] = true; for (double[][] q : pcs) poly(dr, q, rgb(sflat, k), 255, tf); }
      } else {
        if (convexPoly(s)) { wp = new ArrayList<>(); ((ArrayList<double[][]>) wp).add(s); }
        else {
          ArrayList<double[][]> w2 = new ArrayList<>();
          for (Geo.Part c : Geo.convexPartsNC(copy2(s))) { double cx = 0, cy = 0; for (double[] q : c.pts) { cx += q[0]; cy += q[1]; } cx /= c.pts.length; cy /= c.pts.length; double[][] o = new double[c.pts.length][]; for (int i = 0; i < o.length; i++) { double dx = c.pts[i][0] - cx, dy = c.pts[i][1] - cy, l = Jx.hypot(dx, dy); if (l == 0) l = 1; o[i] = new double[] { c.pts[i][0] + dx / l * 0.5, c.pts[i][1] + dy / l * 0.5 }; } w2.add(o); }
          { ArrayList<double[][]> sl = slabs(s); if (!sl.isEmpty()) w2 = sl; } wp = w2;
        }
        List<double[][]> pieces = wp.isEmpty() ? Collections.singletonList(s) : wp;
        double[][] rs = rest != null ? rest.sails.get(si) : sh.sails.get(si); if (si < sh.rdense.size() && sh.rdense.get(si) != null && sh.rdense.get(si).length == s.length) rs = sh.rdense.get(si);
        boolean ok = rs != null && rs.length == s.length && GfxCloth.clothMesh(dr, s, rs, pieces, Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k, tf, 255, m.x, m.y, stint, lean);
        if (!ok && !GfxCloth.clothBands(dr, s, pieces, Combat.sailTexIdx(m, m.rig.equals("junk") ? 0 : si), k, tf, 255, m.y, stint)) { flat[0] = true; for (double[][] q : pieces) poly(dr, q, rgb(sflat, k), 255, tf); }
      }
      { double[][] rs0 = rest != null && si < rest.sails.size() ? rest.sails.get(si) : null; SailLight.shade(dr, s, rs0, wp == null || wp.isEmpty() ? Collections.singletonList(s) : wp, tf, t, wind, furled); }
      double wh = m.swh != null && si < m.swh.length ? m.swh[si] : 0; if (wh > 0) for (double[][] q : wp) poly(dr, q, rgb(c(255, 255, 255), k), Math.round(255 * 0.85 * wh), tf);
      double tr = m.stear != null && si < m.stear.length ? m.stear[si] : 0; int lb = m.ccut != null && si < m.ccut.length ? m.ccut[si] : 0;
      boolean stud = si >= Sails.nBase(m); double ew = 0.5 + 0.8 * Sails.sailThick(m, si) + (stud ? 1.0 : 0), ek = stud ? 0.5 : 0.8;       // a studding sail has a heavier, darker edge (its boltrope): it reads as its own piece of cloth
      if (furl >= 0.98) { }       // fully furled: the roll covers the cloth, no straight edge line is drawn under it
      else if (hs.isEmpty() && tr < 0.12 && lb == 0) { if (SailTrim.ON && !Sails.isRopeSail(m) && !stud) SailTrim.border(dr, s, k, tf); else ribbonLoop(dr, s, ew, rgb(FOLD, ek), 255, tf); }
      else edgeWithHoles(dr, s, hs, ew, rgb(FOLD, ek), tf, tr, lb, si < sh.corners.size() ? sh.corners.get(si) : null, si);
    }
    if (m.ml != 0) poleAndNest.run();
    double[] foldCol = new double[3]; for (int i = 0; i < 3; i++) foldCol[i] = FOLD[i] * 0.588 + SAIL[i] * k0 * 0.412;
    if (flat[0]) for (double[][] ln : sh.folds) ribbon(dr, ln, 1.2, rgb(foldCol, 1), 255, tf);
    else if (furl < 0.98) for (double[][] ln : sh.folds) {       // the heavy folds of cloth hanging from the lines: a dark crease with the light catching the swell beside it
      for (int i = 0; i + 1 < ln.length; i++) { double[] p0 = ln[i], p1 = ln[i + 1], dk = {18, 12, 8}; line(dr, p0[0] + 3, p0[1], p1[0] + 3, p1[1], 7, dk, 40, tf); line(dr, p0[0], p0[1], p1[0], p1[1], 2.6, dk, 90, tf); line(dr, p0[0] - 3, p0[1], p1[0] - 3, p1[1], 2.4, c(255, 250, 235), 45, tf); }
    }
    for (double[][] ln : sh.seams) ribbon(dr, ln, 1.3, rgb(FOLD, 0.55), 255, tf);
    CLEW_ROPES = !sh.clews.isEmpty(); if (CLEW_ROPES) sailRopes(dr, m, sh, furl, tf);
    for (double[] b : sh.bundles) { double by0 = (b[1] + b[3]) / 2, bl = m.y; for (double[] o : sh.bundles) { double oy = (o[1] + o[3]) / 2; if (oy > by0 + 20 && oy < bl) bl = oy; } furlRoll(dr, m, b, SAIL, k0, tf, bl); }       // the cloth gathered on its yard: built here, never a ready-made picture, so it grows as the sail is drawn up
    if (Sails.leans(m)) for (double[] y : sh.yards) if (Math.abs(y[3] - y[1]) < 0.08 * Math.abs(y[2] - y[0]) + 1) footrope(dr, Math.min(y[0], y[2]), Math.max(y[0], y[2]), (y[1] + y[3]) / 2, tf);       // the sailors' footropes under the yards of a bowsprit, drawn over the rolled sail
    if (furl < 0.98) for (double[][] ln : sh.lines) ropeRun(dr, ln, 2.0, tf);       // the buntlines, seen running down to the cusps of cloth they pull up
    for (double[] y : sh.yards) yard(dr, m, y, YARDc, tf);
    for (double[] bt : sh.battens) { double L = Jx.hypot(bt[2] - bt[0], bt[3] - bt[1]); if (L < 3) continue; double ux = (bt[2] - bt[0]) / L, uy = (bt[3] - bt[1]) / L, nx = -uy * bt[4] / 2, ny = ux * bt[4] / 2;       // a batten: a plain bamboo-like stick running right across the sail
      double[][] quad = { { bt[0] + nx, bt[1] + ny }, { bt[2] + nx, bt[3] + ny }, { bt[2] - nx, bt[3] - ny }, { bt[0] - nx, bt[1] - ny } }; if (!GfxCloth.sparFill(dr, quad, "yard", YARDc, tf, bt[0], bt[1], ux, uy, 255)) line(dr, bt[0], bt[1], bt[2], bt[3], bt[4], rgb(YARDc, 1), 255, tf); }
    if (SailTrim.ON && !furled && !Sails.isRopeSail(m)) for (double[] y : sh.yards) { int yi = (int) y[5]; if (yi >= 0 && yi < sh.sails.size() && !Sails.goneAt(m, yi)) SailTrim.rig(dr, sh.sails.get(yi), y, k0, tf); }
    for (double[] r : sh.rings) Gfx.ring(dr, r[0], r[1] - 1, 7, tf, 1);
    if (m.rig.equals("sprittop")) {
      double py = m.y - m.h * 0.2, w = m.h * 0.2, X0 = m.x - w, X1 = m.x + w;
      poly(dr, new double[][] { { X0, py }, { X1, py }, { X1 - 2, py + 5 }, { X0 + 2, py + 5 } }, rgb(YARDc, 1), 255, tf);
      line(dr, X0, py - 7, X1, py - 7, 1, rgb(YARDc, 1), 255, tf);
      for (int q = 0; q <= 6; q++) { double x = X0 + (2 * w * q) / 6; line(dr, x, py - 7, x, py, 0.8, rgb(YARDc, 1), 255, tf); }
    }
    if (holes != null) for (int si = 0; si < sh.sails.size(); si++) {      // torn cloth rims: the sail's own colour, a little lighter, frayed; not where another hole already took the cloth away
      double[][] s = sh.sails.get(si); if (s == null || s.length < 3) continue; final double k = m.stear != null && si < m.stear.length ? 1 - 0.35 * clamp(m.stear[si], 0, 1) : k0; ArrayList<double[][]> hp = new ArrayList<>(); ArrayList<double[]> hd = new ArrayList<>();
      for (double[] hl : holes) if ((hl.length > 4 ? (int) hl[4] : 0) == si) { hp.add(Combat.sailHolePoly(s, hl)); hd.add(hl); }
      double[] st = m.sct != null && (m.rig.equals("junk") ? 0 : si) < m.sct.length && m.sct[m.rig.equals("junk") ? 0 : si] != null && m.sct[m.rig.equals("junk") ? 0 : si].length >= 3 ? m.sct[m.rig.equals("junk") ? 0 : si] : null;
      double[] base = st != null ? new double[] { SAIL[0] * st[0] / 255, SAIL[1] * st[1] / 255, SAIL[2] * st[2] / 255 } : SAIL;
      for (int hi = 0; hi < hp.size(); hi++) {
        double[][] h = hp.get(hi); double[] hl = hd.get(hi); int n = h.length; double r = hl[2] != 0 ? hl[2] : 4, sd = hl[3] != 0 ? hl[3] : 0.5, cx = 0, cy = 0; for (double[] q : h) { cx += q[0]; cy += q[1]; } cx /= n; cy /= n;
        double[][] out = new double[n][], tip = new double[n][]; double[] wd = new double[n];
        for (int i = 0; i < n; i++) { double dx = h[i][0] - cx, dy = h[i][1] - cy, l = Math.max(1e-6, Jx.hypot(dx, dy)); out[i] = new double[] { dx / l, dy / l }; wd[i] = r * (0.1 + 0.3 * Math.abs(Math.sin(sd * 91 + i * 4.7))); }
        for (int i = 0; i < n; i++) { double w0 = wd[i]; double f = 1; while (f > 0.2 && !Geo.pointInPolyAny(s, h[i][0] + out[i][0] * w0 * f, h[i][1] + out[i][1] * w0 * f)) f *= 0.5; wd[i] = f > 0.2 ? w0 * f : 0; }   // the torn rim is cloth: it stays on the sail (a hole at a corner or an edge does not drag the outline out to wrap around it)
        for (int i = 0; i < n; i++) {
          int j = (i + 1) % n; double mx = (h[i][0] + h[j][0]) / 2, my = (h[i][1] + h[j][1]) / 2; boolean inside = false;
          for (int hj = 0; hj < hp.size() && !inside; hj++) if (hj != hi && Geo.pointInPolyAny(hp.get(hj), mx, my)) inside = true;
          if (inside || !Geo.pointInPolyAny(s, mx, my)) continue;
          double tone = 0.88 + 0.1 * Math.sin(sd * 33 + i * 2.9);
          poly(dr, new double[][] { h[i], h[j], { h[j][0] + out[j][0] * wd[j], h[j][1] + out[j][1] * wd[j] }, { h[i][0] + out[i][0] * wd[i], h[i][1] + out[i][1] * wd[i] } }, rgb(base, k * tone), 255, tf);
          if (Math.sin(sd * 57 + i * 3.1) > 0.15 && Geo.pointInPolyAny(s, h[i][0] + out[i][0] * (wd[i] + r * 0.4), h[i][1] + out[i][1] * (wd[i] + r * 0.4) + r * 0.3)) {       // a loose thread of cloth hanging from the rim
            double L = r * (0.35 + 0.6 * Math.abs(Math.sin(sd * 13 + i))), tx = h[i][0] + out[i][0] * (wd[i] + L * 0.6), ty = h[i][1] + out[i][1] * (wd[i] + L * 0.6) + L * 0.6;
            line(dr, h[i][0] + out[i][0] * wd[i] * 0.6, h[i][1] + out[i][1] * wd[i] * 0.6, tx, ty, Math.max(0.5, r * 0.07), rgb(base, k * 0.9), 255, tf);
          }
        }
      }
    }
    if (sh.cloth != null) FlagArt.draw(dr, sh.cloth, m.fl, tf);
  }
  /** a power's colours on the flag's own cloth: the shape (waved by the wind) is the base, the mark goes on it by the flag's own corners */
  static void flagOf(Painter dr, double[][] F, int fl, Gfx.Tf tf) {
    double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (double[] q : F) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); }
    double w = x1 - x0, h = y1 - y0; double[] base = rgb(Factions.BASE[fl], 1), mk = rgb(Factions.MARK[fl], 1); poly(dr, F, base, 255, tf);
    final double fx = x0, fy = y0, fw = w, fh = h; java.util.function.BiFunction<Double, Double, double[]> P = (u, v) -> new double[] { fx + u * fw, fy + v * fh };
    java.util.function.Consumer<double[][]> R = c -> poly(dr, c, mk, 255, tf);
    switch (fl) {
      case Factions.OSTRA: { double[][] o = new double[8][]; for (int i = 0; i < 8; i++) o[i] = P.apply(0.5 + 0.2 * Math.cos(i * Math.PI / 4), 0.5 + 0.26 * Math.sin(i * Math.PI / 4)); R.accept(o);
        for (int i = 0; i < 4; i++) { double an = i * Math.PI / 2 + Math.PI / 4; line(dr, P.apply(0.5 + 0.24 * Math.cos(an), 0.5 + 0.31 * Math.sin(an))[0], P.apply(0.5 + 0.24 * Math.cos(an), 0.5 + 0.31 * Math.sin(an))[1], P.apply(0.5 + 0.4 * Math.cos(an), 0.5 + 0.44 * Math.sin(an))[0], P.apply(0.5 + 0.4 * Math.cos(an), 0.5 + 0.44 * Math.sin(an))[1], Math.max(0.5, h * 0.07), mk, 255, tf); } break; }
      case Factions.VARN: R.accept(new double[][] { P.apply(0.24, 0.08), P.apply(0.38, 0.08), P.apply(0.38, 0.92), P.apply(0.24, 0.92) }); R.accept(new double[][] { P.apply(0.05, 0.42), P.apply(0.95, 0.42), P.apply(0.95, 0.58), P.apply(0.05, 0.58) }); break;
      case Factions.QADAR: { double[][] o = new double[8][], c = new double[8][]; for (int i = 0; i < 8; i++) { o[i] = P.apply(0.45 + 0.24 * Math.cos(i * Math.PI / 4), 0.5 + 0.32 * Math.sin(i * Math.PI / 4)); c[i] = P.apply(0.53 + 0.2 * Math.cos(i * Math.PI / 4), 0.5 + 0.27 * Math.sin(i * Math.PI / 4)); } R.accept(o); poly(dr, c, base, 255, tf);
        R.accept(new double[][] { P.apply(0.78, 0.36), P.apply(0.83, 0.5), P.apply(0.78, 0.64), P.apply(0.73, 0.5) }); break; }
      case Factions.HESHI: for (int i = 0; i < 3; i++) { double v0 = 0.16 + i * 0.27; poly(dr, new double[][] { P.apply(0.03, v0), P.apply(0.97, v0), P.apply(0.97, v0 + 0.12), P.apply(0.03, v0 + 0.12) }, mk, 255, tf); } break;
      case Factions.PIRATES: R.accept(new double[][] { P.apply(0.38, 0.22), P.apply(0.62, 0.22), P.apply(0.66, 0.5), P.apply(0.34, 0.5) }); line(dr, P.apply(0.2, 0.6)[0], P.apply(0.2, 0.6)[1], P.apply(0.8, 0.9)[0], P.apply(0.8, 0.9)[1], Math.max(0.5, h * 0.08), mk, 255, tf); line(dr, P.apply(0.8, 0.6)[0], P.apply(0.8, 0.6)[1], P.apply(0.2, 0.9)[0], P.apply(0.2, 0.9)[1], Math.max(0.5, h * 0.08), mk, 255, tf); break;
      case Factions.VOODOO: { double[][] o = new double[8][]; for (int i = 0; i < 8; i++) o[i] = P.apply(0.5 + 0.26 * Math.cos(i * Math.PI / 4), 0.5 + 0.34 * Math.sin(i * Math.PI / 4)); R.accept(o); break; }
      default: R.accept(new double[][] { P.apply(0.05, 0.4), P.apply(0.95, 0.4), P.apply(0.95, 0.6), P.apply(0.05, 0.6) });
    }
  }
  /** the sail's shape in still air: it changes only when the mast itself does (a new rig, a cut, a tear), so it is kept between frames */
  static final class RestEnt { double[] sc; Object[] refs; Sails.Shape shape; }
  static final java.util.WeakHashMap<Mast, RestEnt> REST = new java.util.WeakHashMap<>();
  static Sails.Shape restShape(Mast m, double facing) {
    double[] sc = { m.x, m.y, m.h, m.z, m.pw, m.sw, m.flip ? 1 : 0, m.rg, m.phi, m.om, m.rust, m.ang, m.hin, m.cutH, m.tear, m.tiers, m.sailGone ? 1 : 0, m.sty, m.wood, facing };
    Object[] refs = { m.rig, m.sgone, m.ss, m.ys, m.sx, m.sv, m.so, m.swh, m.stx, m.cs, m.xt, m.sct };
    RestEnt e = REST.get(m);
    if (e != null && java.util.Arrays.equals(e.sc, sc) && e.refs.length == refs.length) { boolean same = true; for (int i = 0; i < refs.length; i++) if (e.refs[i] != refs[i] && !(i == 0 && refs[0].equals(e.refs[0]))) { same = false; break; } if (same) return e.shape; }
    Mast mc = m.copy(); mc.pulls = null; mc.slackS = null; mc.ccut = null; mc.ybr = null; e = new RestEnt(); e.sc = sc; e.refs = refs; e.shape = Sails.mastShape(mc, facing, 0, null, false); REST.put(m, e); return e.shape;
  }
  /** the sail's edge line (the rope sewn along the edge of the cloth), broken: it is not drawn across a hole, nor near a corner that was torn loose, and a sail worn thin has its edge rope parted here and there */
  static void edgeWithHoles(Painter dr, double[][] s, List<double[][]> holes, double th, double[] col, Tf tf, double tear, int loose, double[][] corners, int seed) {
    ArrayList<double[]> run = new ArrayList<>(); int n = s.length, k = 0;
    double x0 = 1e18, x1 = -1e18, y0 = 1e18, y1 = -1e18; for (double[] p : s) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); } double near = 0.2 * Math.max(x1 - x0, y1 - y0), gap = Math.max(0, Math.min(0.75, (tear - 0.1) * 0.9));
    for (int i = 0; i < n; i++) {
      double[] a = s[i], b = s[(i + 1) % n]; int steps = Math.max(1, (int) Math.ceil(Jx.hypot(b[0] - a[0], b[1] - a[1]) / 5));
      for (int q = 0; q <= steps; q++) {
        if (q == steps && i < n - 1) break;            // the next edge starts with this point
        double x = a[0] + (b[0] - a[0]) * q / steps, y = a[1] + (b[1] - a[1]) * q / steps; boolean in = false; for (double[][] h : holes) if (Geo.pointInPolyAny(h, x, y)) { in = true; break; }
        if (!in && corners != null) for (int j = 0; j < corners.length && !in; j++) if ((loose >> j & 1) != 0 && Jx.hypot(corners[j][0] - x, corners[j][1] - y) < near) in = true;
        if (!in && gap > 0) { double h = Math.abs(Math.sin((k / 3) * 12.9898 + seed * 78.233 + 1.7) * 43758.5453); in = (h - Math.floor(h)) < gap; }
        k++;
        if (in) { if (run.size() > 1) ribbon(dr, run.toArray(new double[0][]), th, col, 255, tf); run.clear(); } else run.add(new double[] { x, y });
      }
    }
    if (run.size() > 1) ribbon(dr, run.toArray(new double[0][]), th, col, 255, tf);
  }
  static double[] rgbMul(double[] c, double k) { return new double[] { c[0] * k, c[1] * k, c[2] * k }; }

  static void disc(Painter dr, double x, double y, double r, double[] col, double alpha) { int N = r > 4 ? 16 : 9; double[][] P = new double[N][]; for (int i = 0; i < N; i++) P[i] = new double[] { x + r * Math.cos(i * 2 * Math.PI / N), y + r * Math.sin(i * 2 * Math.PI / N) }; poly(dr, P, col, alpha, null); }
  /** one thickness for every rope of the rigging (shrouds, ratlines, lanyards) */
  static final double RTH = 2.6, RTL = 1.6;
  public static boolean fine(double t1) { return t1 * (GfxCloth.VIEW.on ? GfxCloth.VIEW.z : 1) >= 0.9; }
  /** a rope piece: with the rope picture and a soft shadow when near, a plain line when far */
  public static void rp(Painter dr, double x1, double y1, double x2, double y2, double t1, double[] tint, double alpha, double ph) {
    boolean q = fine(t1);
    if (q) line(dr, x1 + 1.1 * t1, y1 + 1.4 * t1, x2 + 1.1 * t1, y2 + 1.4 * t1, RTL * t1 * 1.2, c(0, 0, 0), alpha * 0.30, null);
    if (!(q && Gfx.rope(dr, x1, y1, x2, y2, RTH * t1, tint, alpha, null, ph))) line(dr, x1, y1, x2, y2, RTL * t1, rgbMul(tint, 0.62), alpha, null);
  }
  /** a round wooden part (a deadeye): drop shadow, rim, the wood, a highlight on the lit side (up and to the left) */
  static void woodDisc(Painter dr, double x, double y, double r, double ux, double uy, double hx, double hy, double[] col, double alpha) {
    if (r > 2.2) { disc(dr, x + 0.14 * r * (ux * -1 + hx), y + 0.2 * r * (uy * -1 + hy) + 0.16 * r, r * 1.04, c(0, 0, 0), alpha * 0.30); }
    disc(dr, x, y, r * 1.0, rgbMul(col, 0.55), alpha);
    int N = r > 4 ? 16 : 9; double[][] P = new double[N][]; for (int i = 0; i < N; i++) P[i] = new double[] { x + r * 0.9 * Math.cos(i * 2 * Math.PI / N), y + r * 0.9 * Math.sin(i * 2 * Math.PI / N) };
    if (!(r > 4 && Gfx.texPoly(dr, P, Timbers.OAK, new double[] { col[0] * 1.15, col[1] * 1.15, col[2] * 1.15 }, 1, alpha, new double[] { 0.55, 0, 0, 0.55, x - r, y - r }, null))) poly(dr, P, col, alpha, null);
    if (r > 2.2) { disc(dr, x - hx * 0.28 * r + ux * 0.3 * r, y - hy * 0.28 * r + uy * 0.3 * r, r * 0.5, rgbMul(col, 1.35), alpha * 0.45); }
  }
  public static boolean ALLCOLS;      // test only: draw the outer and middle columns too
  public static final double[] LAN_T = { 168, 142, 108 }, SH_T = { 150, 128, 104 }, RAT_T = { 196, 166, 120 };
  static final double[] DEAD = { 150, 118, 78 }, TAR = { 34, 28, 24 };
  /** the hardware at the foot of a shroud, as on the plans: the shroud ends in a strop round a deadeye (with its three holes), a second, larger deadeye sits on the channel below it, three strands of lanyard are laced between them, and the chain plate goes down the side of the ship. (fx, fy) = where the shroud ends; hx, hy = the ship's horizontal, ux, uy = its up; r = the deadeye radius */
  static void deadeyes(Painter dr, double fx, double fy, double hx, double hy, double ux, double uy, double r, double alpha, double t1) {
    double x1 = fx - ux * 1.5 * r, y1 = fy - uy * 1.5 * r, R2 = r * 1.12, x2 = x1 - ux * 4.4 * r, y2 = y1 - uy * 4.4 * r;
    double[] lan = c(TAR[0] + 40, TAR[1] + 32, TAR[2] + 24);
    line(dr, x2, y2, x2 - ux * 5.5 * r, y2 - uy * 5.5 * r, Math.max(1.0 * t1, 0.34 * r), c(86, 86, 92), alpha, null);                                          // the chain plate
    disc(dr, x2 - ux * 5.5 * r, y2 - uy * 5.5 * r, 0.5 * r, c(86, 86, 92), alpha);
    woodDisc(dr, x1, y1, r, ux, uy, hx, hy, DEAD, alpha); woodDisc(dr, x2, y2, R2, ux, uy, hx, hy, new double[] { DEAD[0] - 10, DEAD[1] - 8, DEAD[2] - 6 }, alpha);
    // three holes in each deadeye, in a triangle: the upper one points its apex down, the lower one up; the lanyard is rove through them (down through a hole of the upper deadeye, up through the one below it)
    double[] ua = { -Math.PI / 2, Math.PI / 6, 5 * Math.PI / 6 }, la = { Math.PI / 2, -Math.PI / 6, -5 * Math.PI / 6 };
    double[][] hu = new double[3][], hl = new double[3][];
    for (int k = 0; k < 3; k++) {
      hu[k] = new double[] { x1 + (hx * Math.cos(ua[k]) + ux * Math.sin(ua[k])) * r * 0.5, y1 + (hy * Math.cos(ua[k]) + uy * Math.sin(ua[k])) * r * 0.5 };
      hl[k] = new double[] { x2 + (hx * Math.cos(la[k]) + ux * Math.sin(la[k])) * R2 * 0.5, y2 + (hy * Math.cos(la[k]) + uy * Math.sin(la[k])) * R2 * 0.5 };
      disc(dr, hu[k][0], hu[k][1], 0.24 * r, c(36, 27, 20), alpha); disc(dr, hl[k][0], hl[k][1], 0.24 * R2, c(36, 27, 20), alpha); }
    for (int k = 0; k < 3; k++) { rp(dr, hu[k][0], hu[k][1], hl[k][0], hl[k][1], Math.min(t1, 0.26 * r), LAN_T, alpha, k * 0.31); disc(dr, hu[k][0], hu[k][1], 0.13 * r, rgbMul(LAN_T, 0.6), alpha); disc(dr, hl[k][0], hl[k][1], 0.13 * r, rgbMul(LAN_T, 0.6), alpha); }
    double[][] ring = new double[2 * 13][]; for (int i = 0; i <= 12; i++) { double an = Math.PI * 2 * i / 12; ring[i] = new double[] { x1 + r * 1.25 * Math.cos(an) * hx + r * 1.25 * Math.sin(an) * ux, y1 + r * 1.25 * Math.cos(an) * hy + r * 1.25 * Math.sin(an) * uy }; }
    for (int i = 0; i < 12; i++) line(dr, ring[i][0], ring[i][1], ring[i + 1][0], ring[i + 1][1], Math.max(1.0 * t1, 0.22 * r), c(TAR[0] + 20, TAR[1] + 16, TAR[2] + 12), alpha, null);   // the strop round the upper deadeye
  }
  /** a shroud rope's own fittings: further shrouds laid beside it when it is a pair (or more), the deadeyes and chain plate at its foot, the seizing at its head. cn = shrouds in this rope */
  public static void shroudFit(Painter dr, double[] p, double[] q, int cn, double alpha, double t1, double hx, double hy, boolean hp, boolean hq, boolean hw, boolean seize) {
    double hl = Jx.hypot(hx, hy); if (hl < 1e-9) { hx = 1; hy = 0; hl = 1; } hx /= hl; hy /= hl; double ux = hy, uy = -hx;
    if ((p[0] - q[0]) * ux + (p[1] - q[1]) * uy > 0) { double[] t = p; p = q; q = t; boolean tb = hp; hp = hq; hq = tb; }
    double L = Jx.hypot(q[0] - p[0], q[1] - p[1]); if (L < 14) return; if (!GfxCloth.inView(Math.min(p[0], q[0]) - 20, Math.min(p[1], q[1]) - 20, Math.max(p[0], q[0]) + 20, Math.max(p[1], q[1]) + 20)) return;
    boolean far = GfxCloth.VIEW.on && GfxCloth.VIEW.z < 0.8; double sp = 3.4 * t1;
    for (int k = 1; k < Math.max(1, cn); k++) { double off = sp * (k % 2 == 1 ? (k + 1) / 2 : -(k / 2)); rp(dr, p[0] + hx * off, p[1] + hy * off, q[0], q[1], t1, SH_T, alpha, k * 0.23); }
    if (far) return;
    if (hp && hw) {      // deadeyes and lanyards, only where the foot is on the hull
    double r = 5.5 * t1; deadeyes(dr, p[0], p[1], hx, hy, ux, uy, r, alpha, t1);
    for (int k = 1; k < Math.max(1, cn); k++) { double off = sp * (k % 2 == 1 ? (k + 1) / 2 : -(k / 2)); deadeyes(dr, p[0] + hx * off, p[1] + hy * off, hx, hy, ux, uy, r, alpha, t1); }
    }
    if (!seize) return;
    double dx = (q[0] - p[0]) / L, dy = (q[1] - p[1]) / L, sx = q[0] - dx * 7 * t1, sy = q[1] - dy * 7 * t1;
    line(dr, sx - hx * 2.2 * t1, sy - hy * 2.2 * t1, sx + hx * 2.2 * t1, sy + hy * 2.2 * t1, 1.6 * t1, c(TAR[0], TAR[1], TAR[2]), alpha, null);
  }
  /** a polygon of wrought iron, with the metal picture when there is one */
  static void iron(Painter dr, double[][] P, double alpha, double x, double y, double k) {
    if (Art.tex("metal:wrought") != null) dr.tex(P, "metal:wrought", 255 * k, 255 * k, 255 * k, alpha, new double[] { 0.45, 0, 0, 0.45, x, y }); else poly(dr, P, c(96 * k, 98 * k, 106 * k), alpha, null);
  }
  /** a ring of iron round (cx, cy): radius r, band width w, from 16 textured quads, with a shadow */
  static void ironRing(Painter dr, double cx, double cy, double r, double w, double alpha, double t1) {
    int N = 16; for (int i = 0; i < N; i++) { double a0 = 2 * Math.PI * i / N, a1 = 2 * Math.PI * (i + 1) / N;
      double[][] Q = { { cx + Math.cos(a0) * (r + w / 2), cy + Math.sin(a0) * (r + w / 2) }, { cx + Math.cos(a1) * (r + w / 2), cy + Math.sin(a1) * (r + w / 2) }, { cx + Math.cos(a1) * (r - w / 2), cy + Math.sin(a1) * (r - w / 2) }, { cx + Math.cos(a0) * (r - w / 2), cy + Math.sin(a0) * (r - w / 2) } };
      double[][] S = new double[4][]; for (int k = 0; k < 4; k++) S[k] = new double[] { Q[k][0] + 0.9 * t1, Q[k][1] + 1.2 * t1 }; poly(dr, S, c(0, 0, 0), alpha * 0.28, null);
      iron(dr, Q, alpha, cx - r, cy - r, i % 2 == 0 ? 1.0 : 0.82); }
  }
  /** the other ways to finish a rope where it meets the hull (3 eye splice on a thimble, 4 block, 5 tackle, 6 belaying pin, 7 bowline on a ring bolt). The end on the hull (the lower one if both are) gets it; hx, hy = the ship's horizontal. */
  public static void endFit(Painter dr, double[] p, double[] q, int type, double alpha, double t1, double hx, double hy, boolean hp, boolean hq) {
    double hl = Jx.hypot(hx, hy); if (hl < 1e-9) { hx = 1; hy = 0; hl = 1; } hx /= hl; hy /= hl; double ux = hy, uy = -hx;
    if ((p[0] - q[0]) * ux + (p[1] - q[1]) * uy > 0) { double[] t = p; p = q; q = t; boolean tb = hp; hp = hq; hq = tb; }
    if (!hp || !fine(t1)) return; double L = Jx.hypot(q[0] - p[0], q[1] - p[1]); if (L < 14 * t1) return;
    if (!GfxCloth.inView(p[0] - 40 * t1, p[1] - 40 * t1, p[0] + 40 * t1, p[1] + 40 * t1)) return;
    double dx = (q[0] - p[0]) / L, dy = (q[1] - p[1]) / L, nx = -dy, ny = dx, ex = p[0], ey = p[1];     // d = along the rope away from the hull, n = across it
    double[] iron = c(96, 98, 106), serv = c(TAR[0] + 14, TAR[1] + 10, TAR[2] + 6), wood = { 128, 98, 66 };
    switch (type) {
      case 3: {      // an eye spliced round a thimble, the splice served over with spunyarn
        double r = 3.3 * t1, cx = ex + dx * r * 1.1, cy = ey + dy * r * 1.1;
        ironRing(dr, ex, ey, 1.5 * t1, 0.9 * t1, alpha, t1);                                                                  // the ring bolt in the hull
        ironRing(dr, cx, cy, r, 1.7 * t1, alpha, t1);                                                                                 // the thimble
        rp(dr, cx + dx * r, cy + dy * r, cx + dx * (r + 3.5 * t1), cy + dy * (r + 3.5 * t1), t1, SH_T, alpha, 0.3);
        double s0 = r * 2.0, s1 = s0 + 9 * t1; if (!Gfx.rope(dr, ex + dx * s0, ey + dy * s0, ex + dx * s1, ey + dy * s1, 3.6 * t1, new double[] { 96, 80, 66 }, alpha, null, 0.5)) line(dr, ex + dx * s0, ey + dy * s0, ex + dx * s1, ey + dy * s1, 3.4 * t1, serv, alpha, null);      // the served splice
        for (double u = s0 + 0.5 * t1, ii = 0; u < s1; u += 0.9 * t1, ii++) line(dr, ex + dx * u - nx * 1.8 * t1 - dx * 0.3 * t1 * (ii % 2), ey + dy * u - ny * 1.8 * t1 - dy * 0.3 * t1 * (ii % 2), ex + dx * u + nx * 1.8 * t1 + dx * 0.3 * t1 * (ii % 2), ey + dy * u + ny * 1.8 * t1 + dy * 0.3 * t1 * (ii % 2), 0.55 * t1, ii % 2 == 0 ? c(TAR[0] + 68, TAR[1] + 54, TAR[2] + 38) : c(TAR[0] + 20, TAR[1] + 14, TAR[2] + 8), alpha, null);
        break; }
      case 4: case 5: { double d2 = 30 * t1, c1 = 6.5 * t1, g = 2.4 * t1;
        if (type == 5) for (int k = -1; k <= 1; k += 2) rp(dr, ex + dx * c1 + nx * k * g, ey + dy * c1 + ny * k * g, ex + dx * d2 + nx * k * g, ey + dy * d2 + ny * k * g, t1, LAN_T, alpha, k * 0.3);      // the falls first, so they pass behind both blocks, sheave to sheave
        block(dr, ex, ey, dx, dy, nx, ny, t1, alpha, wood, iron, true);      // a single block seized to the hull
        if (type == 5) block(dr, ex + dx * d2, ey + dy * d2, dx, dy, nx, ny, t1, alpha, wood, iron, false);      // the second block: a tackle
        break; }
      case 6: {      // a belaying pin in a pin rail: the line in a figure of eight round the pin, the rest coiled and hung on it
        double rl = 15 * t1; double[][] R = { { ex - hx * rl / 2 - ux * 1.2 * t1, ey - hy * rl / 2 - uy * 1.2 * t1 }, { ex + hx * rl / 2 - ux * 1.2 * t1, ey + hy * rl / 2 - uy * 1.2 * t1 }, { ex + hx * rl / 2 + ux * 1.2 * t1, ey + hy * rl / 2 + uy * 1.2 * t1 }, { ex - hx * rl / 2 + ux * 1.2 * t1, ey - hy * rl / 2 + uy * 1.2 * t1 } };
        line(dr, R[0][0] + 1.0 * t1, R[0][1] + 1.6 * t1, R[1][0] + 1.0 * t1, R[1][1] + 1.6 * t1, 2.6 * t1, c(0, 0, 0), alpha * 0.28, null);
        if (!Gfx.texPoly(dr, R, Timbers.OAK, new double[] { 150, 120, 90 }, 1, alpha, new double[] { 0.5, 0, 0, 0.5, R[0][0], R[0][1] }, null)) poly(dr, R, c(120, 92, 62), alpha, null);
        for (int k = -1; k <= 1; k++) { double px = ex + hx * k * 5 * t1, py = ey + hy * k * 5 * t1; boolean on = k == 0;       // the pins: the middle one is in use
          double[][] Pn = { { px - hx * 0.8 * t1 - ux * 3.5 * t1, py - hy * 0.8 * t1 - uy * 3.5 * t1 }, { px + hx * 0.8 * t1 - ux * 3.5 * t1, py + hy * 0.8 * t1 - uy * 3.5 * t1 }, { px + hx * 0.8 * t1 + ux * 2.0 * t1, py + hy * 0.8 * t1 + uy * 2.0 * t1 }, { px + hx * 1.5 * t1 + ux * 3.6 * t1, py + hy * 1.5 * t1 + uy * 3.6 * t1 }, { px + hx * 1.4 * t1 + ux * 5.4 * t1, py + hy * 1.4 * t1 + uy * 5.4 * t1 }, { px + ux * 6.4 * t1, py + uy * 6.4 * t1 }, { px - hx * 1.4 * t1 + ux * 5.4 * t1, py - hy * 1.4 * t1 + uy * 5.4 * t1 }, { px - hx * 1.5 * t1 + ux * 3.6 * t1, py - hy * 1.5 * t1 + uy * 3.6 * t1 }, { px - hx * 0.8 * t1 + ux * 2.0 * t1, py - hy * 0.8 * t1 + uy * 2.0 * t1 } };
          if (!Gfx.texPoly(dr, Pn, Timbers.OAK, new double[] { 190, 150, 105 }, 1, alpha, new double[] { 0.4, 0, 0, 0.4, px, py }, null)) poly(dr, Pn, c(150, 118, 80), alpha, null);       // a turned pin, with its shoulder and head
          if (on) { for (int e = 0; e < 2; e++) { double sg = e == 0 ? 1 : -1, y0 = 1.5 + e * 2.2; rp(dr, px - hx * 2.6 * t1 * sg + ux * y0 * t1, py - hy * 2.6 * t1 * sg + uy * y0 * t1, px + hx * 2.6 * t1 * sg + ux * (y0 + 1.6) * t1, py + hy * 2.6 * t1 * sg + uy * (y0 + 1.6) * t1, t1, RAT_T, alpha, e * 0.4); }
            double cx = px + hx * 0.8 * t1 - ux * 6.5 * t1, cy = py + hy * 0.8 * t1 - uy * 6.5 * t1;      // the coil hanging below the pin
            for (int ring = 0; ring < 3; ring++) { double rr = (3.6 - ring * 1.15) * t1; double[] pv = null; for (int i = 0; i <= 12; i++) { double an = 2 * Math.PI * i / 12, x = cx + Math.cos(an) * rr * 0.8 * hx + Math.sin(an) * rr * ux * 1.15, y = cy + Math.cos(an) * rr * 0.8 * hy + Math.sin(an) * rr * uy * 1.15; if (pv != null) rp(dr, pv[0], pv[1], x, y, t1 * 0.7, RAT_T, alpha, (ring * 0.3 + i * 0.07) % 1); pv = new double[] { x, y }; } } } }
        break; }
      case 7: {      // a bowline round a ring bolt: the loop does not slip under a load, and the tail is tucked
        double r = 3.0 * t1, cx = ex + dx * r * 1.4, cy = ey + dy * r * 1.4; ironRing(dr, ex, ey, 1.4 * t1, 0.9 * t1, alpha, t1);
        double[] pv = null; for (int i = 0; i <= 14; i++) { double an = 2 * Math.PI * i / 14, x = cx + (Math.cos(an) * nx + Math.sin(an) * dx) * r, y = cy + (Math.cos(an) * ny + Math.sin(an) * dy) * r; if (pv != null) rp(dr, pv[0], pv[1], x, y, t1 * 0.8, SH_T, alpha, i * 0.2); pv = new double[] { x, y }; }
        disc(dr, cx + dx * r, cy + dy * r, 1.9 * t1, c(TAR[0] + 40, TAR[1] + 30, TAR[2] + 20), alpha); line(dr, cx + dx * r, cy + dy * r, cx + dx * r + nx * 3.4 * t1, cy + dy * r + ny * 3.4 * t1, 1.1 * t1, SH_T, alpha, null);
        break; }
    }
  }
  /** a wooden block hanging from its strop at (x, y): a rounded body with the sheave visible, a pin, shadow and highlight. strop = the seizing to the hull (true) or the hook of a travelling block (false) */
  static void block(Painter dr, double x, double y, double dx, double dy, double nx, double ny, double t1, double alpha, double[] wood, double[] iron, boolean strop) {
    double L = 12 * t1, W = 7 * t1, cx = x + dx * (strop ? 6.5 * t1 : 0), cy = y + dy * (strop ? 6.5 * t1 : 0);
    double[][] B = new double[10][]; for (int i = 0; i < 10; i++) { double an = i * 2 * Math.PI / 10, a = Math.cos(an), b = Math.sin(an); B[i] = new double[] { cx + dx * a * L / 2 + nx * b * W / 2, cy + dy * a * L / 2 + ny * b * W / 2 }; }
    if (strop) rp(dr, x, y, cx - dx * L / 2, cy - dy * L / 2, t1, LAN_T, alpha, 0.2);
    double[][] S = new double[10][]; for (int i = 0; i < 10; i++) S[i] = new double[] { B[i][0] + 1.1 * t1, B[i][1] + 1.5 * t1 }; poly(dr, S, c(0, 0, 0), alpha * 0.30, null);
    if (!Gfx.texPoly(dr, B, Timbers.OAK, new double[] { wood[0] * 1.1, wood[1] * 1.1, wood[2] * 1.1 }, 1, alpha, new double[] { 0.55, 0, 0, 0.55, cx - L / 2, cy - W / 2 }, null)) poly(dr, B, wood, alpha, null);
    for (int sd = -1; sd <= 1; sd += 2) { double ax = cx + dx * sd * L * 0.28, ay = cy + dy * sd * L * 0.28; double[][] Bd = { { ax + nx * W * 0.5 - dx * 0.7 * t1, ay + ny * W * 0.5 - dy * 0.7 * t1 }, { ax + nx * W * 0.5 + dx * 0.7 * t1, ay + ny * W * 0.5 + dy * 0.7 * t1 }, { ax - nx * W * 0.5 + dx * 0.7 * t1, ay - ny * W * 0.5 + dy * 0.7 * t1 }, { ax - nx * W * 0.5 - dx * 0.7 * t1, ay - ny * W * 0.5 - dy * 0.7 * t1 } }; iron(dr, Bd, alpha * 0.85, ax, ay, 0.9); }      // the iron straps
    disc(dr, cx, cy, 2.7 * t1, c(50, 36, 24), alpha); disc(dr, cx, cy, 2.1 * t1, c(wood[0] * 1.2, wood[1] * 1.2, wood[2] * 1.2), alpha); disc(dr, cx, cy, 1.0 * t1, c(40, 30, 22), alpha); ironRing(dr, cx, cy, 0.9 * t1, 0.7 * t1, alpha, t1);          // the sheave in its cheek, and its pin
    double[] pv = null; for (int i = 0; i <= 10; i++) { double[] v = B[i % 10]; if (pv != null) line(dr, pv[0], pv[1], v[0], v[1], 0.55 * t1, c(wood[0] * 0.55, wood[1] * 0.55, wood[2] * 0.55), alpha, null); pv = v; }
    if (!strop) { double hxx = cx - dx * L / 2; line(dr, hxx, cy - dy * L / 2, hxx - dx * 3 * t1, cy - dy * L / 2 - dy * 3 * t1, 1.1 * t1, iron, alpha, null); }
  }
  /** Ratline ropes drawn one by one pile up as thin ladders; a real set of shrouds is ONE wide ladder from its channel to the masthead. This merges the ropes that end at the same masthead (and start at the same height): result[i] = null (drawn by another rope) or { foot x, foot y, top x, top y, width }. hx,hy is the along-the-ship direction. */
  public static double[][] ratMerge(double[][] P, double[][] Q, double[] W, double hx, double hy) {
    int n = P.length; double[][] out = new double[n][]; boolean[] used = new boolean[n]; double hl = Jx.hypot(hx, hy); if (hl < 1e-9) { hx = 1; hy = 0; hl = 1; } hx /= hl; hy /= hl; double ux = hy, uy = -hx;
    double[][] F = new double[n][], T = new double[n][];
    for (int i = 0; i < n; i++) { boolean sw = (P[i][0] - Q[i][0]) * ux + (P[i][1] - Q[i][1]) * uy > 0; F[i] = sw ? Q[i] : P[i]; T[i] = sw ? P[i] : Q[i]; }
    for (int i = 0; i < n; i++) { if (used[i]) continue; used[i] = true; double L = Jx.hypot(T[i][0] - F[i][0], T[i][1] - F[i][1]), fx = F[i][0], fy = F[i][1], lo = fx * hx + fy * hy, hi = lo, w = W[i]; int c = 1;
      for (int j = i + 1; j < n; j++) { if (used[j]) continue;
        if (Jx.hypot(T[j][0] - T[i][0], T[j][1] - T[i][1]) > 0.03 * L + 4 || Math.abs((F[j][0] - F[i][0]) * ux + (F[j][1] - F[i][1]) * uy) > 0.06 * L + 4) continue;
        used[j] = true; double a = F[j][0] * hx + F[j][1] * hy; lo = Math.min(lo, a); hi = Math.max(hi, a); fx += F[j][0]; fy += F[j][1]; c++; w = Math.max(w, W[j]); }
      double mx = fx / c, my = fy / c, mid = (lo + hi) / 2, cur = mx * hx + my * hy; mx += hx * (mid - cur); my += hy * (mid - cur);     // the foot is centred on the spread of the feet
      out[i] = new double[] { mx, my, T[i][0], T[i][1], Math.max(w, hi - lo + w * 0.6) }; }
    return out;
  }
  /** a ratline grid from p (the foot) to q: columns of shrouds (gc of them, 0 = by the width) and a ratline across them every gr (0 = the usual step, never more than a sailor can reach), level with the ship, a clove hitch where each crosses a shroud, a little sag between. The foremost shroud is left bare. ts = tied across real shrouds (the auto shrouds): the outer columns and the middle one are those ropes, drawn on their own; the grid narrows to nothing at the head where they meet, and at the foot there are deadeyes on a channel. Otherwise (a ladder placed by hand) it draws all its own columns. hx, hy = the ship's own horizontal in output coordinates */
  public static void ladder(Painter dr, double[] p, double[] q, double w, double alpha, double th) { ladder(dr, p, q, w, alpha, th, 1, 0, false, 0, 0); }
  public static void ladder(Painter dr, double[] p, double[] q, double w, double alpha, double th, double hx, double hy, boolean ts, int gc, double gr) { ladder(dr, p, q, w, alpha, th, hx, hy, ts, gc, gr, true); }
  public static void ladder(Painter dr, double[] p, double[] q, double w, double alpha, double th, double hx, double hy, boolean ts, int gc, double gr, boolean hw) {
    ts = true;       // every ratline is a true set of shrouds: channel plank, deadeyes, tied ratlines, narrowing to the top (old ships saved without the flag look the same)
    double hl = Jx.hypot(hx, hy); if (hl < 1e-9) { hx = 1; hy = 0; hl = 1; } hx /= hl; hy /= hl; double ux = hy, uy = -hx;
    if ((p[0] - q[0]) * ux + (p[1] - q[1]) * uy > 0) { double[] t = p; p = q; q = t; }
    double L = Jx.hypot(q[0] - p[0], q[1] - p[1]); if (L < 4) return;
    if (!GfxCloth.inView(Math.min(p[0], q[0]) - w, Math.min(p[1], q[1]) - w - 20, Math.max(p[0], q[0]) + w, Math.max(p[1], q[1]) + w + 20)) return;
    w = Math.max(w, 0.15 * L);       // real shrouds spread a good part of their height along the hull: wide on the channel, narrow at the top
    double dx = (q[0] - p[0]) / L, dy = (q[1] - p[1]) / L, t1 = th != 0 ? th : 1, TAPER = 0.78;       // the shrouds all meet at the masthead (the crosstrees), so the ladder narrows to nothing there, whatever the kind
    int n = gc > 0 ? Math.max(2, Math.min(16, gc)) : ts ? (int) Math.max(3, Math.min(13, Math.round(w / t1 / 20) + 1)) : 2; if (ts && n % 2 == 0) n++;
    double[] lim = Bands.stepRange(0); double rs = Math.max(lim[0], Math.min(lim[1], gr > 0 ? gr : 9.5)), step = Math.max(rs * t1, L / 90); boolean tiny = GfxCloth.VIEW.on && step * GfxCloth.VIEW.z < 2.2;
    double[] tar = c(TAR[0], TAR[1], TAR[2]), rat = c(128, 102, 70), knot = c(58, 44, 30), side = c(78, 58, 40);
    if (tiny) { if (!ts) { double nx = hx * w / 2, ny = hy * w / 2, ex = hx * w * (1 - TAPER) / 2, ey = hy * w * (1 - TAPER) / 2; poly(dr, new double[][] { { p[0] + nx, p[1] + ny }, { q[0] + ex, q[1] + ey }, { q[0] - ex, q[1] - ey }, { p[0] - nx, p[1] - ny } }, c(150, 122, 84), Math.round(alpha * 0.55), null); } return; }
    for (int k = 0; k < n; k++) { if (ts && !ALLCOLS && (k == 0 || k == n - 1 || k == (n - 1) / 2)) continue; double f = (double) k / (n - 1) - 0.5;
      rp(dr, p[0] + hx * w * f, p[1] + hy * w * f, q[0] + hx * w * (1 - TAPER) * f, q[1] + hy * w * (1 - TAPER) * f, t1, SH_T, alpha, k * 0.37); }
    boolean knots = !GfxCloth.VIEW.on || GfxCloth.VIEW.z >= 1.2;
    double rD = Math.min(5.5 * t1, w / Math.max(1, n - 1) * 0.42), s0 = ts ? step * 1.6 : step * 0.8;      // the first ratline clears the deadeyes
    for (double s = s0; s < L - step * 0.5; s += step) {
      double tt = s / L, wt = w * (1 - TAPER * tt); if (wt < 2.5 * t1) break; double cx = p[0] + dx * s, cy = p[1] + dy * s, sag = 0.07 * wt / Math.max(1, n - 1); double[] last = null;
      for (int k = 0; k < n; k++) {
        double f = (double) k / (n - 1) - 0.5, x = cx + hx * wt * f, y = cy + hy * wt * f; if (k == 0 && n > 2) { last = new double[] { x, y }; continue; }
        if (last != null) { double[] pv = last; for (int sg = 1; sg <= 2; sg++) { double u = sg / 2.0, bx = last[0] + (x - last[0]) * u, by = last[1] + (y - last[1]) * u, dp = 4 * u * (1 - u) * sag, nx2 = bx - ux * dp, ny2 = by - uy * dp; rp(dr, pv[0], pv[1], nx2, ny2, t1, RAT_T, alpha, (k * 0.19 + s * 0.013) % 1); pv = new double[] { nx2, ny2 }; } }
        if (knots) { disc(dr, x + 0.5 * t1, y + 0.7 * t1, 1.5 * t1, c(0, 0, 0), alpha * 0.28); disc(dr, x, y, 1.5 * t1, ts ? knot : c(100, 78, 54), alpha); disc(dr, x - 0.35 * t1, y - 0.35 * t1, 0.6 * t1, c(120, 96, 66), alpha * 0.7); }
        last = new double[] { x, y };
      }
    }
    if (hw) {      // the top: a small platform across the masthead where the shrouds end, with a cap on the mast
      double wtp = w * (1 - TAPER) + 5 * t1, bw2 = 2.6 * t1, ax2 = q[0] - hx * wtp / 2, ay2 = q[1] - hy * wtp / 2, bx2 = q[0] + hx * wtp / 2, by2 = q[1] + hy * wtp / 2, nx3 = ux * bw2 / 2, ny3 = uy * bw2 / 2;
      line(dr, ax2 + t1, ay2 + 2 * t1, bx2 + t1, by2 + 2 * t1, bw2, c(0, 0, 0), alpha * 0.3, null);
      poly(dr, new double[][] { { ax2 + nx3, ay2 + ny3 }, { bx2 + nx3, by2 + ny3 }, { bx2 - nx3, by2 - ny3 }, { ax2 - nx3, ay2 - ny3 } }, c(96, 70, 44), alpha, null);
      line(dr, ax2 + nx3 * 0.8, ay2 + ny3 * 0.8, bx2 + nx3 * 0.8, by2 + ny3 * 0.8, Math.max(0.5 * t1, bw2 * 0.14), c(150, 120, 84), alpha * 0.8, null);
      for (int e = -1; e <= 1; e += 2) { double fx = q[0] + hx * e * wtp * 0.5, fy = q[1] + hy * e * wtp * 0.5; rp(dr, fx, fy, fx + hx * e * 3 * t1 - dx * 1 * t1, fy + hy * e * 3 * t1 - dy * 1 * t1, t1, SH_T, alpha, 0.3 * e); }      // the ends of the shrouds are seized to the top
    }
    if (ts && hw) {
      double r = rD, ex = hx * w * 0.5 + hx * 6 * t1, ey = hy * w * 0.5 + hy * 6 * t1, yb = 1.5 * r + 4.4 * r + 1.15 * r;      // the channel: a board along the lower deadeyes
      { double bw = Math.max(2.4 * t1, 0.6 * r), ax = p[0] - ex - ux * yb, ay = p[1] - ey - uy * yb, bx = p[0] + ex - ux * yb, by = p[1] + ey - uy * yb, nx = ux * bw / 2, ny = uy * bw / 2;
        if (fine(t1)) line(dr, ax + 1.0 * t1, ay + 2.2 * t1 - uy * bw * 0.3, bx + 1.0 * t1, by + 2.2 * t1 - uy * bw * 0.3, bw, c(0, 0, 0), alpha * 0.32, null);      // its shadow on the side of the hull
        double[][] B = { { ax + nx, ay + ny }, { bx + nx, by + ny }, { bx - nx, by - ny }, { ax - nx, ay - ny } };
        if (!(fine(t1) && Gfx.texPoly(dr, B, Timbers.OAK, new double[] { 120, 100, 84 }, 1, alpha, new double[] { 0.5, 0, 0, 0.5, ax, ay }, null))) poly(dr, B, c(52, 38, 28), alpha, null);
        line(dr, ax + nx * 0.9, ay + ny * 0.9, bx + nx * 0.9, by + ny * 0.9, Math.max(0.5 * t1, bw * 0.12), c(150, 120, 84), alpha * 0.8, null); }
      for (int k = 1; k < n - 1; k++) { if (k == (n - 1) / 2 && !ALLCOLS) continue; double f = (double) k / (n - 1) - 0.5; deadeyes(dr, p[0] + hx * w * f, p[1] + hy * w * f, hx, hy, ux, uy, r, alpha, t1); }
      if (ALLCOLS) { double[] fe = { -0.5, 0.5 }; for (double f : fe) deadeyes(dr, p[0] + hx * w * f, p[1] + hy * w * f, hx, hy, ux, uy, r, alpha, t1); }
    }
  }
}
