package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Jx.*;

/** Band geometry: a port of the "side bands" section of core.js. */
public final class Bands {
  private Bands() {}
  static final double RAD = Math.PI / 180;
  public static final double ZZ_L = 16, ZZ_H = 8;

  /** one band cut to the shape of one block; edges = drawn outline segments {x1,y1,x2,y2} (null when the band is a plain strip) */
  public static final class Poly {
    public int bi, blk; public double[][] pts; public ArrayList<double[]> edges;
    Poly(int bi, int blk, double[][] pts, ArrayList<double[]> edges) { this.bi = bi; this.blk = blk; this.pts = pts; this.edges = edges; }
  }

  /** where the side details of a band sit (x), before any hand-made offset: in the gaps between its guns when it has guns, else at a fixed step. xr = the x range of the band on the hull */
  public static double[] detailXs(Band bd, double[] xr) {
    double st = Math.max(bd.vt == 3 ? 1 : 6, bd.vs);
    if (bd.gx != null && bd.gx.length >= 2) {
      double sp = (bd.gx[bd.gx.length - 1] - bd.gx[0]) / (bd.gx.length - 1); int stride = bd.vt == 3 ? 1 : Math.max(1, (int) Math.round(st / Math.max(1, sp))), first = ((int) Math.floor(Math.abs(bd.vp) / 5)) % stride;
      ArrayList<Double> L = new ArrayList<>(); int per = bd.vt == 3 ? 1 : bd.vn;
      for (int k = first; k + 1 < bd.gx.length; k += stride) for (int q = 1; q <= per; q++) L.add(bd.gx[k] + (bd.gx[k + 1] - bd.gx[k]) * (bd.vt == 3 ? 0.5 : q / (double) (per + 1)));
      if (bd.vt == 3) { double want = xr[0] + bd.vp, best = 1e18, bx = 0; for (double q : L) if (Math.abs(q - want) < best) { best = Math.abs(q - want); bx = q; } L.clear(); if (best < 1e17) L.add(bx); }
      double[] r = new double[L.size()]; for (int k = 0; k < r.length; k++) r[k] = L.get(k); return r;
    }
    ArrayList<Double> L = new ArrayList<>(); for (int i = 0; i < 400; i++) { double x = xr[0] + bd.vp + i * (bd.vt == 3 && bd.vs <= 1 ? 1e9 : st); if (x >= xr[1]) break; L.add(x); }
    double[] r = new double[L.size()]; for (int k = 0; k < r.length; k++) r[k] = L.get(k); return r;
  }
  /** how far apart the steps of a ladder may be, from what a sailor can do: the foot needs room on the next step (about 8.5% of his height at least) and he must be able to reach the next one (about 22% at most, a broad stairway about 16%) */
  public static double[] stepRange(int ladderType) { double H = Nav.CREW_H; return new double[] { H * 0.085, H * (ladderType == 3 ? 0.16 : 0.22) }; }
  public static double stepGap(Band bd) { double[] r = stepRange(bd.vl & 3); return Math.max(r[0], Math.min(r[1], bd.vr)); }
  public static boolean varT(Band bd) { return (( tr(bd.tv) || tr(bd.tf)) && bd.hasX()) || bd.hasTp(); }
  public static boolean curved(Band bd) { return bd.parent != null || ((tr(bd.cv) || tr(bd.cf)) && bd.hasX()) || bd.hasPts() || varT(bd) || tr(bd.rt); }

  public static double tPar(Band bd, double x) {
    if ((!tr(bd.tv) && !tr(bd.tf)) || !bd.hasX()) return 0;
    double u = clamp((x - (bd.x0 + bd.x1) / 2) / ((bd.x1 - bd.x0) / 2), -1, 1);
    double a = u > 0 && def(bd.tf) ? bd.tf : (def(bd.tv) ? bd.tv : 0);
    return a * u * u;
  }
  public static double tAt(Band bd, double x) {
    double base = bd.t + tPar(bd, x) + (bd.hasTp() ? splineAt(bd.tp, x) : 0);
    return Math.max(1, base / (tr(bd.rt) ? Math.cos(bd.rt * RAD) : 1));
  }
  public static double parab(Band bd, double x) {
    if ((!tr(bd.cv) && !tr(bd.cf)) || !bd.hasX()) return 0;
    double u = clamp((x - (bd.x0 + bd.x1) / 2) / ((bd.x1 - bd.x0) / 2), -1, 1);
    double a = u > 0 && def(bd.cf) ? bd.cf : (def(bd.cv) ? bd.cv : 0);
    return a * u * u;
  }
  /** smooth curve through control points {x, dy} (flat beyond the first / last point) */
  public static double splineAt(double[][] pts, double x) {
    int n = pts == null ? 0 : pts.length; if (n == 0) return 0;
    if (n == 1 || x <= pts[0][0]) return pts[0][1];
    if (x >= pts[n - 1][0]) return pts[n - 1][1];
    int i = 0; while (i < n - 2 && x > pts[i + 1][0]) i++;
    double x0 = pts[i][0], x1 = pts[i + 1][0], y0 = pts[i][1], y1 = pts[i + 1][1], h = (x1 - x0) == 0 ? 1e-6 : x1 - x0, t = (x - x0) / h;
    double m0 = slope(pts, n, i) * h, m1 = slope(pts, n, i + 1) * h, t2 = t * t, t3 = t2 * t;
    return (2 * t3 - 3 * t2 + 1) * y0 + (t3 - 2 * t2 + t) * m0 + (-2 * t3 + 3 * t2) * y1 + (t3 - t2) * m1;
  }
  private static double nz(double d) { return d == 0 ? 1e-6 : d; }
  private static double slope(double[][] pts, int n, int j) {
    if (j == 0) return (pts[1][1] - pts[0][1]) / nz(pts[1][0] - pts[0][0]);
    if (j == n - 1) return (pts[n - 1][1] - pts[n - 2][1]) / nz(pts[n - 1][0] - pts[n - 2][0]);
    return (pts[j + 1][1] - pts[j - 1][1]) / nz(pts[j + 1][0] - pts[j - 1][0]);
  }
  /** height of the band's centre line at x */
  public static double yAt(Band bd, double x) {
    if (bd.parent != null) return yAt(bd.parent, x) + bd.ps * (tAt(bd.parent, x) / 2 + bd.pg + tAt(bd, x) / 2) + parab(bd, x) + (bd.hasPts() ? splineAt(bd.pts, x) : 0);
    return bd.y + parab(bd, x) + (bd.hasPts() ? splineAt(bd.pts, x) : 0) + (tr(bd.rt) ? Math.tan(bd.rt * RAD) * x : 0);
  }

  private static final class Col { double x, top, bot; boolean ct, cb; Col(double x, double top, double bot, boolean ct, boolean cb) { this.x = x; this.top = top; this.bot = bot; this.ct = ct; this.cb = cb; } }

  static void polysCurved(Band bd, int bi, Block bl, int k, List<Poly> out) {
    double[][] P = bl.pts; double xa = Double.POSITIVE_INFINITY, xb = Double.NEGATIVE_INFINITY;
    for (double[] p : P) { xa = Math.min(xa, p[0]); xb = Math.max(xb, p[0]); }
    ArrayList<Double> xs = new ArrayList<>(); xs.add(xa); xs.add(xb);
    for (double[] p : P) xs.add(p[0]);
    for (double x = Math.ceil(xa / 3) * 3; x < xb; x += 3) xs.add(x);
    Collections.sort(xs);
    ArrayList<Col> run = new ArrayList<>();
    double lastX = -1e9;
    for (double x : xs) {
      if (x - lastX < 0.01) continue; lastX = x;
      double[] sp = vSpan(P, x); double yc = yAt(bd, x), th2 = tAt(bd, x) / 2, t0 = yc - th2, t1 = yc + th2;
      if (sp == null) { flush(run, bi, k, out); continue; }
      double top = Math.max(t0, sp[0]), bot = Math.min(t1, sp[1]);
      if (bot - top < 0.4) { flush(run, bi, k, out); continue; }
      run.add(new Col(x, top, bot, t0 >= sp[0], t1 <= sp[1]));
    }
    flush(run, bi, k, out);
  }
  private static void flush(ArrayList<Col> run, int bi, int k, List<Poly> out) {
    if (run.size() >= 2) {
      int n = run.size(); double[][] pts = new double[2 * n][]; ArrayList<double[]> edges = new ArrayList<>();
      for (int i = 0; i < n; i++) pts[i] = new double[] { run.get(i).x, run.get(i).top };
      for (int i = 0; i < n; i++) pts[n + i] = new double[] { run.get(n - 1 - i).x, run.get(n - 1 - i).bot };
      for (int i = 0; i + 1 < n; i++) {
        Col a = run.get(i), b = run.get(i + 1);
        if (a.ct && b.ct) edges.add(new double[] { a.x, a.top, b.x, b.top });
        if (a.cb && b.cb) edges.add(new double[] { a.x, a.bot, b.x, b.bot });
      }
      if (Math.abs(polyArea(pts)) > 4) out.add(new Poly(bi, k, pts, edges));
    }
    run.clear();
  }

  /** a polygon cut to lo <= x <= hi */
  public static double[][] clipPolyX(double[][] P, double lo, double hi) {
    double[][] out = P;
    for (int pass = 0; pass < 2; pass++) {
      double bound = pass == 0 ? lo : hi; boolean keepGE = pass == 0;
      if (Double.isNaN(bound) || Double.isInfinite(bound) || Math.abs(bound) > 1e8) continue;
      double[][] inp = out; ArrayList<double[]> o = new ArrayList<>();
      for (int i = 0; i < inp.length; i++) {
        double[] a = inp[i], b = inp[(i + 1) % inp.length]; boolean ia = keepGE ? a[0] >= bound : a[0] <= bound, ib = keepGE ? b[0] >= bound : b[0] <= bound;
        if (ia) o.add(a);
        if (ia != ib) o.add(new double[] { bound, a[1] + (b[1] - a[1]) * ((bound - a[0]) / (b[0] - a[0])) });
      }
      out = o.toArray(new double[0][]);
    }
    return out;
  }
  /** a drawn outline segment cut to lo <= x <= hi, or null */
  public static double[] clipSegX(double[] e, double lo, double hi) {
    double t0 = 0, t1 = 1, dx = e[2] - e[0];
    if (Math.abs(dx) < 1e-9) return e[0] >= lo && e[0] <= hi ? e : null;
    for (int pass = 0; pass < 2; pass++) {
      double bound = pass == 0 ? lo : hi; boolean ge = pass == 0;
      double u = (bound - e[0]) / dx; boolean inside = ge ? e[0] >= bound : e[0] <= bound, insideEnd = ge ? e[2] >= bound : e[2] <= bound;
      if (!inside && !insideEnd) return null;
      if (!inside) t0 = Math.max(t0, u); else if (!insideEnd) t1 = Math.min(t1, u);
    }
    return t0 < t1 ? new double[] { e[0] + dx * t0, e[1] + (e[3] - e[1]) * t0, e[0] + dx * t1, e[1] + (e[3] - e[1]) * t1 } : null;
  }

  public static List<Poly> polys(List<Block> blocks, List<Band> bands) { return polys(blocks, bands, null); }
  public static List<Poly> polys(List<Block> blocks, List<Band> bands, Cache cache) {
    List<Poly> out = polys0(blocks, bands, cache);
    boolean any = false; if (bands != null) for (Band b : bands) if (b.hasEnds()) { any = true; break; }
    if (!any) return out;
    ArrayList<Poly> res = new ArrayList<>();
    for (Poly q : out) {
      Band bd = q.bi < bands.size() ? bands.get(q.bi) : null; if (bd == null || !bd.hasEnds()) { res.add(q); continue; }
      double lo = !def(bd.ea) ? -1e9 : bd.ea, hi = !def(bd.eb) ? 1e9 : bd.eb; double[][] pts = clipPolyX(q.pts, lo, hi);
      if (pts.length < 3 || Math.abs(polyArea(pts)) < 1) continue;
      Poly r = new Poly(q.bi, q.blk, pts, null);
      if (q.edges != null) {
        r.edges = new ArrayList<>();
        for (double[] e : q.edges) { double[] c = clipSegX(e, lo, hi); if (c != null) r.edges.add(c); }
        for (int pass = 0; pass < 2; pass++) {
          double b = pass == 0 ? lo : hi; if (Math.abs(b) > 1e8) continue;
          ArrayList<double[]> on = new ArrayList<>(); for (double[] p : pts) if (Math.abs(p[0] - b) < 1e-6) on.add(p);
          if (on.size() >= 2) { double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY; for (double[] p : on) { mn = Math.min(mn, p[1]); mx = Math.max(mx, p[1]); } r.edges.add(new double[] { b, mn, b, mx }); }
        }
      }
      res.add(r);
    }
    return res;
  }

  /** the pieces of one band on one block (the old inner loop body) */
  static void one(Band bd, int bi, Block bl, int k, List<Poly> out) {
        if (bd.zz) { polysZig(bd, bi, bl, k, out); return; }
        if (curved(bd)) { polysCurved(bd, bi, bl, k, out); return; }
        double y0 = bd.y - bd.t / 2, y1 = bd.y + bd.t / 2;
        double[][] P = bl.pts; ArrayList<double[]> cut1 = new ArrayList<>();
        for (int i = 0; i < P.length; i++) {
          double[] a = P[i], b = P[(i + 1) % P.length]; boolean ina = a[1] >= y0, inb = b[1] >= y0;
          if (ina) cut1.add(a);
          if (ina != inb) cut1.add(new double[] { a[0] + ((b[0] - a[0]) * (y0 - a[1])) / (b[1] - a[1]), y0 });
        }
        double[][] q = null;
        if (cut1.size() >= 3) {
          ArrayList<double[]> cut2 = new ArrayList<>();
          for (int i = 0; i < cut1.size(); i++) {
            double[] a = cut1.get(i), b = cut1.get((i + 1) % cut1.size()); boolean ina = a[1] <= y1, inb = b[1] <= y1;
            if (ina) cut2.add(a);
            if (ina != inb) cut2.add(new double[] { a[0] + ((b[0] - a[0]) * (y1 - a[1])) / (b[1] - a[1]), y1 });
          }
          if (cut2.size() >= 3) { double[][] c2 = cut2.toArray(new double[0][]); if (Math.abs(polyArea(c2)) > 4) q = c2; }
        }
        if (q != null) out.add(new Poly(bi, k, q, null));
  }
  /** a cache of band pieces per block, kept by a ship's drawing: a block's pieces only change when its points do, and a damaged hull rebuilds hundreds of unchanged blocks */
  public static final class Cache { final IdentityHashMap<Band, IdentityHashMap<double[][], Ent>> m = new IdentityHashMap<>(); }
  static final class Ent { double sig; Poly[] polys; }
  static double sigOf(double[][] P) { double s = 0; for (double[] q : P) s += q[0] * 1.37 + q[1] * 2.11; return s * 31 + P.length; }
  static List<Poly> polys0(List<Block> blocks, List<Band> bands) { return polys0(blocks, bands, null); }
  static List<Poly> polys0(List<Block> blocks, List<Band> bands, Cache cache) {
    ArrayList<Poly> out = new ArrayList<>();
    if (bands == null) return out;
    for (int bi = 0; bi < bands.size(); bi++) {
      Band bd = bands.get(bi); IdentityHashMap<double[][], Ent> bm = cache == null ? null : cache.m.computeIfAbsent(bd, z -> new IdentityHashMap<>());
      for (int k = 0; k < blocks.size(); k++) {
        Block bl = blocks.get(k);
        if (!bl.alive) continue;
        if (bm == null) { one(bd, bi, bl, k, out); continue; }
        double sg = sigOf(bl.pts); Ent e = bm.get(bl.pts);
        if (e == null || e.sig != sg) { int n0 = out.size(); one(bd, bi, bl, k, out); e = new Ent(); e.sig = sg; e.polys = new Poly[out.size() - n0]; for (int j = n0; j < out.size(); j++) e.polys[j - n0] = out.get(j); if (bm.size() > 4000) bm.clear(); bm.put(bl.pts, e); }
        else for (Poly c : e.polys) out.add(new Poly(bi, k, c.pts, c.edges));
      }
    }
    return out;
  }

  /** Sutherland-Hodgman: subject polygon cut to a convex clip polygon (either winding) */
  public static double[][] clipConvex(double[][] subj, double[][] clip) {
    double sgn = polyArea(clip) >= 0 ? 1 : -1; double[][] out = subj;
    for (int i = 0; i < clip.length && out.length > 0; i++) {
      double[] a = clip[i], b = clip[(i + 1) % clip.length]; double[][] inp = out; ArrayList<double[]> o = new ArrayList<>();
      for (int j = 0; j < inp.length; j++) {
        double[] p = inp[j], q = inp[(j + 1) % inp.length];
        double sp = sgn * ((b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])), sq = sgn * ((b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]));
        if (sp >= 0) o.add(p);
        if ((sp >= 0) != (sq >= 0)) { double u = sp / (sp - sq); o.add(new double[] { p[0] + (q[0] - p[0]) * u, p[1] + (q[1] - p[1]) * u }); }
      }
      out = o.toArray(new double[0][]);
    }
    return out;
  }
  /** the part of segment a-b inside a convex polygon, or null */
  public static double[][] clipSegConvex(double[] a, double[] b, double[][] clip) {
    double sgn = polyArea(clip) >= 0 ? 1 : -1, t0 = 0, t1 = 1;
    for (int i = 0; i < clip.length; i++) {
      double[] c = clip[i], e = clip[(i + 1) % clip.length];
      double fa = sgn * ((e[0] - c[0]) * (a[1] - c[1]) - (e[1] - c[1]) * (a[0] - c[0])), fb = sgn * ((e[0] - c[0]) * (b[1] - c[1]) - (e[1] - c[1]) * (b[0] - c[0]));
      if (fa < 0 && fb < 0) return null;
      if (fa < 0 || fb < 0) { double u = fa / (fa - fb); if (fa < 0) t0 = Math.max(t0, u); else t1 = Math.min(t1, u); }
    }
    return t0 < t1 ? new double[][] { { a[0] + (b[0] - a[0]) * t0, a[1] + (b[1] - a[1]) * t0 }, { a[0] + (b[0] - a[0]) * t1, a[1] + (b[1] - a[1]) * t1 } } : null;
  }

  public static double zigY(Band bd, double x) {
    double zl = Math.max(2, tr(bd.zl) ? bd.zl : ZZ_L), zh = !def(bd.zh) ? ZZ_H : bd.zh, org = bd.hasX() ? bd.x0 : 0;
    double ph = (((x - org) % zl + zl) % zl) / zl, w = ph < 0.5 ? ph * 2 : (1 - ph) * 2;
    return yAt(bd, x) + zh * (w - 0.5);
  }
  static void polysZig(Band bd, int bi, Block bl, int k, List<Poly> out) {
    double[][] P = bl.pts; double xa = Double.POSITIVE_INFINITY, xb = Double.NEGATIVE_INFINITY;
    for (double[] p : P) { xa = Math.min(xa, p[0]); xb = Math.max(xb, p[0]); }
    double lo = Math.max(xa, bd.hasX() ? bd.x0 : -1e9), hi = Math.min(xb, bd.hasX() ? bd.x1 : 1e9); if (!(hi > lo + 0.5)) return;
    double zl = Math.max(2, tr(bd.zl) ? bd.zl : ZZ_L), half = zl / 2, org = bd.hasX() ? bd.x0 : 0;
    ArrayList<Double> xs = new ArrayList<>(); xs.add(lo);
    for (int m = (int) Math.floor((lo - org) / half) + 1; org + m * half < hi; m++) xs.add(org + m * half);
    xs.add(hi);
    for (int i = 0; i + 1 < xs.size(); i++) {
      double xp = xs.get(i), xq = xs.get(i + 1); if (xq - xp < 0.05) continue;
      double yp = zigY(bd, xp), yq = zigY(bd, xq), hp = tAt(bd, xp) / 2, hq = tAt(bd, xq) / 2;
      double[][] quad = { { xp, yp - hp }, { xq, yq - hq }, { xq, yq + hq }, { xp, yp + hp } };
      double[][] c = clipConvex(quad, P); if (c.length < 3 || Math.abs(polyArea(c)) < 0.3) continue;
      ArrayList<double[]> edges = new ArrayList<>();
      double[][] ea = clipSegConvex(new double[] { xp, yp - hp }, new double[] { xq, yq - hq }, P), eb = clipSegConvex(new double[] { xp, yp + hp }, new double[] { xq, yq + hq }, P);
      if (ea != null) edges.add(new double[] { ea[0][0], ea[0][1], ea[1][0], ea[1][1] });
      if (eb != null) edges.add(new double[] { eb[0][0], eb[0][1], eb[1][0], eb[1][1] });
      out.add(new Poly(bi, k, c, edges));
    }
  }
}
