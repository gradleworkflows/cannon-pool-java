package cp;

import java.util.*;
import static cp.Geo.clamp;

/** sails.js: masts, rigs and sails from maths (shapes, areas, masses). Ropes and the rig simulation live in Rig.java. */
public final class Sails {
  private Sails() {}
  public static final class Rigd { final double down, up; final boolean fixed; Rigd(double d, double u, boolean f) { down = d; up = u; fixed = f; } }
  public static final HashMap<String, Rigd> RIGS = new HashMap<>();
  static { RIGS.put("square", new Rigd(1.00, 0.12, false)); RIGS.put("lateen", new Rigd(0.75, 0.55, false)); RIGS.put("gaff", new Rigd(0.80, 0.45, false)); RIGS.put("sprit", new Rigd(0, 0, true));
    RIGS.put("staysail", new Rigd(0.85, 0.65, true)); RIGS.put("jibsail", new Rigd(0.80, 0.70, true)); RIGS.put("sprittop", new Rigd(1.0, 0.12, true)); RIGS.put("jib", new Rigd(0.90, 0.60, true)); RIGS.put("junk", new Rigd(0.85, 0.50, false)); }
  public static final double BOW_LEAN = 1.2, JIB_SQ = 0.45;
  public static final double HULL_SUB = 0.1, CORNER_LOSS = 0.25, ROPE_T = 500, ROPE_EA = 14000, ROPE_C = 0.5, LOAD_K = 20, RUST_S = 1.0, PHI_BREAK = 1.15, SAIL_K = 50, SAIL_EXP = 0.6, HEEL_ARM = 0.4, OARS = 40;
  public static final double MAST_MIN = 50;

  public static boolean isRopeSail(Mast m) { return m.rig.equals("staysail") || m.rig.equals("jibsail"); }
  public static boolean isSpar(Mast m) { return m.rig.equals("sprit") || m.rig.equals("jib"); }
  public static boolean leans(Mast m) { return isSpar(m); }
  public static boolean isFixed(Mast m) { Rigd r = RIGS.get(m.rig); return r != null && r.fixed; }
  static boolean got(double[] a, int i) { return a != null && i < a.length && !Double.isNaN(a[i]); }
  public static double sailThick(Mast m, int i) { return got(m.ss, i) ? m.ss[i] : (m.sw != 0 ? m.sw : 1); }
  public static double yardThick(Mast m, int i) { return got(m.ys, i) ? m.ys[i] : 1; }
  public static double sailWide(Mast m, int i) { return got(m.sx, i) ? m.sx[i] : 1; }
  public static double sailH(Mast m, int i) { return got(m.sv, i) ? m.sv[i] : 1; }
  public static double sailOff(Mast m, int i) { return got(m.so, i) ? m.so[i] : 0; }
  public static boolean hasCust(Mast m, int i) { return m != null && m.cs != null && i < m.cs.length && m.cs[i] != null && m.cs[i].v != null && !isFixed(m); }

  public static final class Jib { public double[] T, C, H; }
  public static Jib jibGeom(Mast m, double f) {
    f = f != 0 ? f : 1; double Lb = 0.42 * m.h * sailWide(m, 0), a = Math.PI / 2 - BOW_LEAN, ph = 0.32;
    double[] T = { m.x, m.y }, C = { m.x - Math.cos(a) * f * Lb, m.y + Math.sin(a) * Lb }, M = { (T[0] + C[0]) / 2, (T[1] + C[1]) / 2 };
    double hh = m.h * sailH(m, 0); Jib j = new Jib(); j.T = T; j.C = C; j.H = new double[] { M[0] - Math.sin(ph) * f * hh, M[1] - Math.cos(ph) * hh }; return j;
  }
  public static double[] mastTip(Mast m, double f) {
    if (m.rig.equals("jibsail")) return jibGeom(m, f).H;
    double ff = f != 0 ? f : 1;
    if (m.rig.equals("staysail")) return new double[] { m.x - ff * 0.38 * m.h * sailH(m, 0), m.y - m.h * sailH(m, 0) };
    return leans(m) ? new double[] { m.x + Math.sin(BOW_LEAN + m.ang) * m.h * ff + 0, m.y - Math.cos(BOW_LEAN + m.ang) * m.h } : new double[] { m.x, m.y - m.h };
  }
  public static double[] mastCom(Mast m, double f) { double[] t = mastTip(m, f); return new double[] { m.x + (t[0] - m.x) * 0.55, m.y + (t[1] - m.y) * 0.55 }; }
  public static double[] mastDir(Mast m, double f) { double[] t = mastTip(m, f); return new double[] { (t[0] - m.x) / m.h, (t[1] - m.y) / m.h }; }
  public static boolean isSpecial(Mast m) { return !(m.rig.equals("square") || m.rig.equals("lateen") || m.rig.equals("gaff")); }

  /** vertical placement of one sail on its mast: natural extent [a, b] scaled by its height and slid, never off the mast */
  public interface UMap { double at(double u); }
  public static UMap vmap(Mast m, int i, double a, double b, boolean top) {
    if (hasCust(m, i)) { double Hc = clamp(sailH(m, i), 0.25, 8), oc = sailOff(m, i);
      if (top) { double t2 = b + oc; return (u) -> t2 - (b - u) * Hc; } double a2 = a + oc; return (u) -> a2 + (u - a) * Hc; }
    double len0 = b - a, Hf = clamp(sailH(m, i), 0.25, Math.min(3, 0.95 / len0)), len = len0 * Hf, off = sailOff(m, i);
    if (top) { double t2 = clamp(b + off, 0.04 + len, 1); return (u) -> t2 - (b - u) * Hf; }
    double a2 = clamp(a + off, 0.04, 1 - len); return (u) -> a2 + (u - a) * Hf;
  }
  public static final class Frame { public double cx, ytop, W, H; }
  public static Frame sailFrame(Mast m, int i, double f) {
    f = f != 0 ? f : 1; double h = m.h, bx = m.x, by = m.y; Frame fr = new Frame();
    int[] sd = studAt(m, i); if (sd != null) { Frame b = sailFrame(m, sd[0], f); fr.W = b.W * 0.5 * sailWide(m, i); double[] th = tierHalf(m, sd[0], f); fr.cx = b.cx + f * sd[1] * (th[1] + fr.W / 2 + 0.02 * b.W); fr.ytop = b.ytop; fr.H = b.H * 0.95 * clamp(sailH(m, i), 0.25, 3); return fr; }
    if (m.rig.equals("square") || m.rig.equals("sprittop")) {
      int n = m.rig.equals("sprittop") ? 1 : (int) clamp(m.tiers, 1, 3); double band = (h * 0.8) / n, topU = 0.9 - (i * band) / h, botU = topU - (band * 0.9) / h; UMap U = vmap(m, i, botU, topU, true);
      fr.cx = bx; fr.ytop = by - h * U.at(topU); fr.W = h * 0.6 * (0.72 + 0.28 * (n > 1 ? (double) i / (n - 1) : 1)) * sailWide(m, i); fr.H = h * (U.at(topU) - U.at(botU)); return fr; }
    if (m.rig.equals("lateen")) { double L = h * 0.95 * sailWide(m, 0); UMap U = vmap(m, 0, 0.2, 0.98, false); fr.cx = bx - f * 0.11 * L; fr.ytop = by - h * U.at(0.98); fr.W = L; fr.H = h * (U.at(0.98) - U.at(0.2)); return fr; }
    if (m.rig.equals("gaff")) { double Lg = h * 0.62 * sailWide(m, 0); UMap U = vmap(m, 0, 0.2, 0.86, false); fr.cx = bx - f * Lg * 0.5; fr.ytop = by - h * U.at(0.86); fr.W = Lg; fr.H = h * (U.at(0.86) - U.at(0.2)); return fr; }
    return null;
  }
  public static double[] custW(Frame fr, double f, double[] p) { return new double[] { fr.cx + f * p[0] * fr.W / 2, fr.ytop + p[1] * fr.H }; }
  public static double[] custEnd(Mast.Cust cs, Frame fr, double f, Object e) {
    if (e instanceof Integer) { int k = (Integer) e; return k < cs.v.length ? custW(fr, f, cs.v[k]) : null; }
    if (e instanceof double[]) return custW(fr, f, (double[]) e); return null;
  }
  public static double[][] custEdge(Mast.Cust cs, Frame fr, double f, int j, int n) {
    int nv = cs.v.length; double[][] wv = new double[nv][]; for (int q = 0; q < nv; q++) wv[q] = custW(fr, f, cs.v[q]);
    double[] a = wv[j], b = wv[(j + 1) % nv]; double k = cs.k != null && j < cs.k.length ? cs.k[j] : 0; if (Double.isNaN(k)) k = 0;
    double ar = 0; for (int q = 0; q < nv; q++) { double[] p1 = wv[q], p2 = wv[(q + 1) % nv]; ar += p1[0] * p2[1] - p2[0] * p1[1]; }
    double dx = b[0] - a[0], dy = b[1] - a[1], L = Jx.hypot(dx, dy); if (L == 0) L = 1; double sg = ar > 0 ? 1 : -1;
    double[] c = { (a[0] + b[0]) / 2 + sg * dy / L * 2 * k * L, (a[1] + b[1]) / 2 - sg * dx / L * 2 * k * L };
    return k != 0 ? bez2(a, c, b, n) : new double[][] { a, b };
  }
  /** the tiers' own sails; studding (side) sails come after them in the sail numbering */
  public static int nBase(Mast m) { return m.rig.equals("sprittop") ? 1 : m.rig.equals("square") ? (int) clamp(m.tiers, 1, 3) : m.rig.equals("sprit") ? 0 : 1; }
  public static int studBits(Mast m, int t) { return m.stud != null && t >= 0 && t < m.stud.length && m.rig.equals("square") ? m.stud[t] & 3 : 0; }
  public static int studCount(Mast m) { if (m.stud == null || !m.rig.equals("square")) return 0; int n = 0, nb = nBase(m); for (int t = 0; t < nb; t++) n += Integer.bitCount(studBits(m, t)); return n; }
  public static int nSails(Mast m) { return nBase(m) + studCount(m); }
  /** {tier, side} of a studding sail (side +1 = fore, -1 = aft), or null for a tier's own sail */
  public static int[] studAt(Mast m, int i) {
    int nb = nBase(m); if (i < nb) return null; int k = i - nb;
    for (int t = 0; t < nb; t++) for (int bit = 1; bit <= 2; bit++) if ((studBits(m, t) & bit) != 0) { if (k-- == 0) return new int[] { t, bit == 1 ? 1 : -1 }; }
    return null;
  }
  /** half the width of a tier's sail at its head and at its foot, in world units (the studding sail hangs against that edge) */
  public static double[] tierHalf(Mast m, int t, double f) {
    Frame b = sailFrame(m, t, f); double w2 = b.W / 2; if (!hasCust(m, t)) return new double[] { w2, w2 };
    double[][] v = m.cs[t].v; double[] r = new double[2];
    for (int q = 0; q < 2; q++) { double vq = q == 0 ? 0.04 : 0.96, best = 0;
      for (int j = 0; j < v.length; j++) { double[] a = v[j], c = v[(j + 1) % v.length]; if ((a[1] - vq) * (c[1] - vq) <= 0 && a[1] != c[1]) { double u = a[0] + (c[0] - a[0]) * (vq - a[1]) / (c[1] - a[1]); best = Math.max(best, Math.abs(u)); } }
      r[q] = (best > 0 ? best : 1) * w2; }
    return r;
  }
  /** a studding sail's shape: its inner edge lies along the edge of the tier's sail (so it follows a tier that is narrower at the head), its head is narrower than its foot */
  static Mast.Cust studFit(Mast m, int i, int[] sd, double f) {
    Mast.Cust c = studCust(); Frame fr = sailFrame(m, i, f); double[] th = tierHalf(m, sd[0], f); double Ws = fr.W, ov = -0.02 * sailFrame(m, sd[0], f).W;
    double uIt = -1 - 2 * (th[1] - th[0]) / Math.max(1, Ws);
    if (sd[1] > 0) c.v = new double[][] { { uIt, 0 }, { 0.72, 0 }, { 1, 1 }, { -1, 1 } };
    else c.v = new double[][] { { -0.72, 0 }, { -uIt, 0 }, { 1, 1 }, { -1, 1 } };
    double cxr = th[1] + Ws / 2 - ov, ye = (0.53 * sailFrame(m, sd[0], f).W - cxr) / Math.max(1, Ws / 2);      // the head spar carries on from the tier's own yard-arm, so the sail hangs from the yard
    c.sp = new ArrayList<>(); if (sd[1] > 0) c.sp.add(new Object[] { new double[] { ye, 0 }, new double[] { 0.95, 0 } }); else c.sp.add(new Object[] { new double[] { -0.95, 0 }, new double[] { -ye, 0 } });
    return c;
  }
  /** a studding sail's shape: a trapezoid, narrow at its yard, wide at its foot, hung from a boom */
  public static Mast.Cust studCust() {
    Mast.Cust c = new Mast.Cust(); c.v = new double[][] { { -0.8, 0 }, { 0.8, 0 }, { 1, 1 }, { -1, 1 } }; c.k = new double[] { 0, 0.012, -0.05, 0.012 };
    c.sp = new ArrayList<>(); c.sp.add(new Object[] { new double[] { -1.0, 0 }, new double[] { 1.0, 0 } }); return c;
  }
  /** every studding sail has its shape (the sheets and booms of a studding sail are part of it: nothing to tie) */
  public static void ensureStud(Mast m) {
    int n = nSails(m), nb = nBase(m); if (n <= nb) return;
    if (m.cs == null || m.cs.length < n) { Mast.Cust[] a = new Mast.Cust[n]; if (m.cs != null) System.arraycopy(m.cs, 0, a, 0, m.cs.length); m.cs = a; }
    for (int i = nb; i < n; i++) if (m.cs[i] == null) m.cs[i] = studCust();
    { double[][] a = new double[n][]; if (m.sct != null) System.arraycopy(m.sct, 0, a, 0, Math.min(n, m.sct.length));
      for (int i = nb; i < n; i++) { int[] sd = studAt(m, i); if (sd == null || a[i] != null) continue; double[] t0 = sd[0] < n && sd[0] < (m.sct == null ? 0 : m.sct.length) && m.sct[sd[0]] != null ? m.sct[sd[0]] : new double[] { 255, 255, 255 };
        a[i] = new double[] { Math.round(t0[0] * 0.86), Math.round(t0[1] * 0.86), Math.round(t0[2] * 0.86) }; }       // a shade darker than the sail it stands beside, with a thin gap, so the two read as separate sails
      m.sct = a; }
    if (false) { double[][] a = new double[n][]; System.arraycopy(m.sct, 0, a, 0, Math.min(n, m.sct.length)); for (int i = nb; i < n; i++) if (a[i] == null) { int[] sd = studAt(m, i); if (sd != null && sd[0] < m.sct.length) a[i] = m.sct[sd[0]]; } m.sct = a; }
    if (m.swh != null) { double[] a = new double[n]; System.arraycopy(m.swh, 0, a, 0, Math.min(n, m.swh.length)); for (int i = nb; i < n; i++) { int[] sd = studAt(m, i); if (sd != null && sd[0] < m.swh.length) a[i] = m.swh[sd[0]]; } m.swh = a; }
    if (m.stx != null) { double[] a = new double[n]; System.arraycopy(m.stx, 0, a, 0, Math.min(n, m.stx.length)); for (int i = nb; i < n; i++) { int[] sd = studAt(m, i); if (sd != null && sd[0] < m.stx.length) a[i] = m.stx[sd[0]]; } m.stx = a; }
  }
  public static double[][] bez2(double[] a, double[] c, double[] b, int n) {
    double[][] out = new double[n + 1][]; for (int i = 0; i <= n; i++) { double t = (double) i / n, u = 1 - t; out[i] = new double[] { u * u * a[0] + 2 * u * t * c[0] + t * t * b[0], u * u * a[1] + 2 * u * t * c[1] + t * t * b[1] }; } return out;
  }

  public static final class Wind { public double dir, speed, gust = 0.5; public Wind(double d, double s) { dir = d; speed = s; } }
  public static final class Shape {
    public double[][] pole; public ArrayList<double[][]> sails = new ArrayList<>(), folds = new ArrayList<>(), seams = new ArrayList<>(); public ArrayList<double[]> battens = new ArrayList<>(), yards = new ArrayList<>(), bundles = new ArrayList<>(), rings = new ArrayList<>();
    /** buntlines of a half-furled sail: the ropes that haul the foot up to the yard */ public ArrayList<double[][]> lines = new ArrayList<>(), feet = new ArrayList<>(), rdense = new ArrayList<>(); /** the lower corners (clews) of each sail: {left x, left y, right x, right y}, or null */ public ArrayList<double[]> clews = new ArrayList<>(); public double[][] flag; public FlagCloth cloth; public ArrayList<double[][]> corners = new ArrayList<>(), verts = new ArrayList<>(); public TreeMap<Integer, double[][]> vertsAt = new TreeMap<>();
  }
  static double[] mid(double[] p, double[] q) { return new double[] { (p[0] + q[0]) / 2, (p[1] + q[1]) / 2 }; }
  static double[][] cat(double[][]... parts) { ArrayList<double[]> r = new ArrayList<>(); boolean first = true; for (double[][] p : parts) { for (int i = first ? 0 : 1; i < p.length; i++) r.add(p[i]); first = false; } return r.toArray(new double[0][]); }

  /** the whole mast as polygons / lines. wind may be null; t = clock (flutter) */
  public static Shape mastShape(Mast m, double facing, double t, Wind wind, boolean furled) { Shape s = new ShapeMaker(m, facing, t, wind, furled).make(); s.clews.clear(); for (double[][] p : s.sails) s.clews.add(clewsOf(p, null, 0)); return s; }
  /** the two lower corners of a sail: the lowest point of its left half and of its right half, moved along with the cloth when it is gathered */
  static double[] clewsOf(double[][] p, double[] b, double fk) { if (p == null || p.length < 3) return null; double mx = 0; for (double[] q : p) mx += q[0]; mx /= p.length; double[] l = null, r = null; for (double[] q : p) { if (q[0] < mx) { if (l == null || q[1] > l[1]) l = q; } else if (r == null || q[1] > r[1]) r = q; } if (l == null || r == null) return null; double[] lt = null, rt = null; for (double[] q : p) { if (q[0] < mx) { if (lt == null || q[1] < lt[1]) lt = q; } else if (rt == null || q[1] < rt[1]) rt = q; }       // the middle of each side edge (the leech): where the leechline and the bowline are made fast
    double[] lm = { (l[0] + lt[0]) / 2, (l[1] + lt[1]) / 2 }, rm = { (r[0] + rt[0]) / 2, (r[1] + rt[1]) / 2 };
    if (b != null) { l = gatherPt(l, b, fk); r = gatherPt(r, b, fk); lm = gatherPt(lm, b, fk); rm = gatherPt(rm, b, fk); } return new double[] { l[0], l[1], r[0], r[1], lm[0], lm[1], rm[0], rm[1] }; }
  /** furl = how far the sails are gathered up, 0 (set) .. 1 (furled): the cloth is drawn up to the yard in scallops while the bundle on the yard grows, so furling can be animated */
  public static Shape mastShape(Mast m, double facing, double t, Wind wind, double furl) {
    if (m.rig.equals("junk")) { JUNK_FK = clamp(furl, 0, 1); try { return mastShape(m, facing, t, wind, false); } finally { JUNK_FK = 0; } }
    if (furl <= 0.004) return mastShape(m, facing, t, wind, false);
    Shape s = mastShape(m, facing, t, wind, false), fb = mastShape(m, facing, t, wind, true); gather(s, fb, Math.min(furl, 1));
    if (furl < 0.996) return s;
    fb.clews.clear(); for (double[] y : fb.yards) { int i = (int) y[5]; if (i < 0 || i > 64) continue; while (fb.clews.size() <= i) fb.clews.add(null); double xl = Math.min(y[0], y[2]), xr = Math.max(y[0], y[2]), yy = y[1] + 4; fb.clews.set(i, new double[] { xl, yy, xr, yy, xl, yy, xr, yy }); }       // furled: the corners are at the yardarms
    return fb;
  }
  static double JUNK_FK = 0;       // how far the junk sail being made is folded down (a junk sail is not rolled: its battens drop onto each other)
  public static boolean ONE_BUNDLE = true;       // real life: the foot is hauled up to the yard and one bundle is made there (false = the old second roll wound up from the foot)
  static double GWF = 1;       // the width of the cloth as a part of the yard it hangs from
  static double GMD;       // how far the cloth of the sail being gathered hangs below its yard
  static double[] gatherPt(double[] p, double[] b, double fk) {
    double dx = b[2] - b[0], dy = b[3] - b[1], L2 = Math.max(1e-6, dx * dx + dy * dy), L = Math.sqrt(L2), tu = ((p[0] - b[0]) * dx + (p[1] - b[1]) * dy) / L2, tt = clamp(tu, 0, 1);
    double px = p[0] - (b[0] + tu * dx), py = p[1] - (b[1] + tu * dy);       // how far the point hangs below the yard line
    double lat = (tu - 0.5) * L, hb = L / 2, al = Math.abs(lat); if (al > hb) al = hb + (al - hb) * Math.pow(Math.max(0, 1 - fk / 0.3), 1.5);       // the cloth is bunched in as it is drawn up: it cannot stay wider than the yard it hangs from
    double t2 = 0.5 + Math.signum(lat) * al / L, k = (1 - fk) * (1 - 0.55 * Math.min(1, fk * 3) + 0.55 * Math.min(1, fk * 3) * Math.abs(Math.sin(tt * Math.PI * 6)));       // the cloth is held up at each rope (the cusps, evenly spaced like the rope holes in the sail) and hangs in an arc between them
    double dep = Math.hypot(px, py) * k, capD0 = 0.30 * L * Math.min(1, (1 - fk) * 2.2), wc = clamp(fk / 0.45, 0, 1), capD = capD0 + (Math.max(GMD * 1.3, capD0) - capD0) * (1 - wc * wc * (3 - 2 * wc));       // a sail still hanging open is as long as it is; the limit on the loops comes in only as it is gathered       // the loops of a half-furled sail are as deep as the spacing of the ropes allows, never as long as a tall sail is high
    double edge = Math.min(1, Math.abs(tt - 0.5) * 2), lift = 1 - 0.55 * edge * edge * Math.sin(Math.min(1, fk * 2) * Math.PI / 2);       // the leechlines haul the sides up first: the cloth at the ends hangs shorter
    double ws = wc * wc * (3 - 2 * wc), dd = capD > 1e-6 ? lift * ((1 - ws) * dep + ws * capD * Math.tanh(dep / capD)) : 0, hp = Math.hypot(px, py), kk;
    double s2o = 0;
    { double s1 = clamp((fk - 0.5) / 0.5, 0, 1), s2 = clamp(s1 / 0.5, 0, 1), Dh = 0.3 * L * Math.tanh(0.5 * GMD / (0.3 * L)), ddB = GMD > 1e-6 ? Math.min(1, hp / GMD) * Dh * (1 - s1) : 0;       // from half furled on, the foot is rolled up from the bottom: the cloth hangs straight and flat, its foot rising to the yard
      s2 = s2 * s2 * (3 - 2 * s2); if (ONE_BUNDLE || Math.abs(dy) > 0.15 * L) s2 = 0;       // a sail on a slanted spar (lateen, gaff) is not wound up from a level foot: it is gathered along its spar
      dd = dd * (1 - s2) + ddB * s2; kk = hp > 1e-6 ? dd / hp : k; s2o = s2; }
    double fs = clamp(fk / 0.35, 0, 1), slump = Math.signum(lat) * dd * 0.35 * edge * fs * fs * (3 - 2 * fs) * (1 - s2o), pull = 1 - 0.14 * Math.sin(Math.min(1, fk * 2) * Math.PI / 2) * (1 - fk) * (1 - s2o);       // once the foot is wound up from the bottom the cloth is as wide as the roll: nothing sticks out       // with no sheet to hold it out, the side cloth falls in toward the mast
    t2 = 0.5 + (t2 - 0.5) * pull * (1 + s2o * (1 / GWF - 1));       // wound up from the foot, the cloth is as wide as the roll (the yard)
    return new double[] { b[0] + t2 * dx + px * kk - (dx / L) * slump, b[1] + t2 * dy + py * kk - (dy / L) * slump };
  }
  static void gather(Shape s, Shape fb, double fk) {
    int bi = 0; ArrayList<double[]> nbs = new ArrayList<>(); s.folds.clear(); s.lines.clear(); s.feet.clear(); s.rdense.clear(); s.clews.clear();
    for (int i = 0; i < s.sails.size(); i++) {
      double[][] p = s.sails.get(i); if (p.length == 0) continue; if (bi >= fb.bundles.size()) break; double[] b = fb.bundles.get(bi++);
      double md = 0, dx = b[2] - b[0], dy = b[3] - b[1], L2 = Math.max(1e-6, dx * dx + dy * dy); for (double[] q : p) { double tt = clamp(((q[0] - b[0]) * dx + (q[1] - b[1]) * dy) / L2, 0, 1); md = Math.max(md, Math.hypot(q[0] - b[0] - tt * dx, q[1] - b[1] - tt * dy)); }       // how much cloth there is to gather: it sets how fat the roll gets
      { double tlo = 1e9, thi = -1e9; for (double[] q : p) { double tt = ((q[0] - b[0]) * dx + (q[1] - b[1]) * dy) / L2; tlo = Math.min(tlo, tt); thi = Math.max(thi, tt); } GWF = clamp(thi - tlo, 0.3, 1); }
      GMD = md; while (s.clews.size() < i) s.clews.add(null); if (s.clews.size() == i) s.clews.add(clewsOf(p, b, fk)); else s.clews.set(i, clewsOf(p, b, fk)); { double LL = Math.sqrt(L2); double[] nb = new double[18]; nb[0] = b[0]; nb[1] = b[1]; nb[2] = b[2]; nb[3] = b[3]; nb[4] = md; nb[5] = fk; nb[6] = i; nb[7] = 0.3 * LL * Math.tanh(0.5 * md / (0.3 * LL));
        double[] dep = new double[10]; for (int q = 0; q < p.length; q++) { double[] a0 = p[q], a1 = p[(q + 1) % p.length]; int ns = Math.max(1, (int) (Math.hypot(a1[0] - a0[0], a1[1] - a0[1]) / 3)); for (int k = 0; k < ns; k++) { double ox = a0[0] + (a1[0] - a0[0]) * k / ns, oy = a0[1] + (a1[1] - a0[1]) * k / ns, tu = ((ox - b[0]) * dx + (oy - b[1]) * dy) / L2; int bin = (int) clamp(tu * 10, 0, 9.999); dep[bin] = Math.max(dep[bin], Math.hypot(ox - b[0] - tu * dx, oy - b[1] - tu * dy)); } }
        double sm9 = 0; int cn = 0; for (double v : dep) if (v > 0) { sm9 += v; cn++; } double mean = cn > 0 ? sm9 / cn : 1; for (int q = 0; q < 10; q++) nb[8 + q] = mean > 1e-6 ? dep[q] / mean : 1; nbs.add(nb); }       // how much cloth hangs from each tenth of the spar: the roll is fat where there is much cloth       // [6] = the number of the sail this roll is made of: it takes that sail's own cloth
      double[][] pr = new double[p.length][]; for (int q = 0; q < p.length; q++) pr[q] = gatherPt(p[q], b, fk);
      ArrayList<double[]> dn = new ArrayList<>(); for (int q = 0; q < p.length; q++) { double[] a0 = p[q], a1 = p[(q + 1) % p.length]; int ns = Math.max(1, (int) (Math.hypot(a1[0] - a0[0], a1[1] - a0[1]) / 5)); for (int k = 0; k < ns; k++) dn.add(gatherPt(new double[] { a0[0] + (a1[0] - a0[0]) * k / ns, a0[1] + (a1[1] - a0[1]) * k / ns }, b, fk)); }       // finer cut, so the foot can be drawn up in scallops
      { ArrayList<double[]> rd = new ArrayList<>(); for (int q = 0; q < p.length; q++) { double[] a0 = p[q], a1 = p[(q + 1) % p.length]; int ns = Math.max(1, (int) (Math.hypot(a1[0] - a0[0], a1[1] - a0[1]) / 5)); for (int k = 0; k < ns; k++) rd.add(new double[] { a0[0] + (a1[0] - a0[0]) * k / ns, a0[1] + (a1[1] - a0[1]) * k / ns }); }       // the same cut of the open sail: the cloth's texture stays on its threads as it is gathered
        while (s.rdense.size() < i) s.rdense.add(null); s.rdense.add(rd.toArray(new double[0][])); }
      double[][] r = pr; s.sails.set(i, dn.toArray(new double[0][]));
      ArrayList<double[]> foot = new ArrayList<>(); for (int q = 0; q < p.length; q++) { double[] a0 = p[q], a1 = p[(q + 1) % p.length]; int ns = Math.max(1, (int) (Math.hypot(a1[0] - a0[0], a1[1] - a0[1]) / 4)); for (int k = 0; k < ns; k++) { double[] o = { a0[0] + (a1[0] - a0[0]) * k / ns, a0[1] + (a1[1] - a0[1]) * k / ns }; double tu = ((o[0] - b[0]) * dx + (o[1] - b[1]) * dy) / L2, dd = Math.abs((o[0] - b[0]) * dy - (o[1] - b[1]) * dx) / Math.sqrt(L2); if (dd > 0.8 * md) foot.add(new double[] { o[0], o[1], tu }); } }
      { double[][] fp = new double[foot.size()][]; for (int q = 0; q < fp.length; q++) fp[q] = gatherPt(new double[] { foot.get(q)[0], foot.get(q)[1] }, b, fk); s.feet.add(fp); }       // the gathered foot of this sail, for the curl of cloth that rolls up along it
      for (int k = 0; k <= 6; k++) {       // a buntline at each crest of the festoons: it hauls the foot up to the yard, and the cloth curls round it
        double[] best = null; for (double[] f : foot) if (best == null || Math.abs(f[2] - k / 6.0) < Math.abs(best[2] - k / 6.0)) best = f; if (best == null) continue;
        double[] z = gatherPt(new double[] { best[0], best[1] }, b, fk), a = { z[0], b[1] + (z[0] - b[0]) * dy / (dx == 0 ? 1e-6 : dx) + 2 };
        double[][] ln = new double[6][]; for (int j = 0; j < 6; j++) { double v = j / 5.0; ln[j] = new double[] { a[0] + (z[0] - a[0]) * v + Math.sin(v * Math.PI) * 2.5 * (k % 2 == 0 ? 1 : -1), a[1] + (z[1] - a[1]) * v }; } s.folds.add(ln);
        double[][] bl = new double[10][]; bl[0] = new double[] { z[0], a[1] }; bl[1] = z; for (int j = 0; j < 8; j++) { double an = Math.PI / 2 + j * 0.9; bl[2 + j] = new double[] { z[0] + Math.cos(an) * 3.2, z[1] + 2.5 + Math.sin(an) * 3.2 }; } s.lines.add(bl);
      }
      if (i < s.corners.size()) { double[][] c = s.corners.get(i); double[][] nc = new double[c.length][]; for (int q = 0; q < c.length; q++) nc[q] = gatherPt(c[q], b, fk); s.corners.set(i, nc); }
    }
    s.seams.clear(); s.bundles.addAll(nbs);
    fb.bundles.clear(); for (double[] b : nbs) { double[] nb = b.clone(); nb[5] = 1; fb.bundles.add(nb); }
  }

  static final class ShapeMaker {
    final Mast m; final double f, bx, by, h, dir, sp, pw, t, gu; final boolean furled; double sl = 0, bm = 1, foldK = 1; final Shape out = new Shape();
    ShapeMaker(Mast m, double facing, double t, Wind wind, boolean furled) {
      this.m = m; this.f = facing != 0 ? facing : 1; this.t = t; this.furled = furled; bx = m.x; by = m.y; h = m.h; dir = wind != null ? wind.dir : 0; sp = wind != null ? clamp(wind.speed, 0, 1.2) : 0; gu = wind != null ? clamp(wind.gust, 0, 1) : 0.5; if (wind != null) foldK = (0.08 + 0.92 * Math.min(1, sp / 0.9)) / (0.3 + 0.7 * sp); /* the lines that show how the sail is curved follow the wind: nearly straight in a calm, curving the harder it blows, up to a gale's belly */  pw = (m.pw != 0 ? m.pw : 7) / 2;
    }
    double X(double fwd) { return bx + fwd * f; }
    void setS(int n) { sl = m.slackS != null && n < m.slackS.length && m.slackS[n] != 0 ? m.slackS[n] : 0; bm = 1 - 0.45 * sl; }
    /** this sail, not the whole mast's cloth, is gone: its place in the list stays (the holes and tints go by sail number) but holds no cloth */
    /** a corner that lost its sheet or tack: nothing holds it, the wind blows it back (downwind) and it flogs; with no wind it just falls. Both corners gone and the sail streams from its yard like a flag */
    /** wind getting under loose cloth: it is pushed up slowly, then drops back fast, over and over; the wave travels along the cloth (ph), faster and harder with the wind, and gusts make it heave. 0 = hanging, 1 = fully lifted */
    double lift(double ph, double power) {
      double w = 2.2 + 6.5 * Math.min(1, sp) + 1.5 * gu, c = (t * w + ph) / (2 * Math.PI), u = c - Math.floor(c), r = 0.68;
      double v = u < r ? u / r : 1 - (u - r) / (1 - r); v = v * v * (3 - 2 * v);
      double a = Math.min(1, sp * 1.25) * (0.35 + 0.9 * gu) * power; return Math.min(1.15, v * a);
    }
    double[][] droop(int si, double[][] pts) {
      if (m.ccut == null || si >= m.ccut.length || m.ccut[si] == 0 || pts.length < 3 || si >= out.corners.size()) return pts;
      double x0 = 1e18, x1 = -1e18, y0 = 1e18, y1 = -1e18; for (double[] p : pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
      double W = x1 - x0, H = y1 - y0, cx = (x0 + x1) / 2, sig = 0.34 * Math.hypot(W, H), s1 = 0.25 + 0.75 * Math.min(1, sp); double[][] cs = out.corners.get(si);
      for (int j = 0; j < cs.length; j++) if ((m.ccut[si] >> j & 1) != 0) { double[] P = cs[j]; double lee = dir != 0 ? Math.signum(dir) : Math.signum(cx - P[0]); if (lee == 0) lee = 1; boolean windward = dir != 0 && Math.signum(P[0] - cx) == -lee; double reach = dir == 0 ? 0.2 : windward ? 0.62 : 0.26;       // the corner on the side the wind comes from is whipped right across the sail; the other is already downwind and only streams out
        for (double[] p : pts) { double d2 = (p[0] - P[0]) * (p[0] - P[0]) + (p[1] - P[1]) * (p[1] - P[1]), vt = Math.max(0, Math.min(1, (p[1] - y0) / Math.max(1, H))), w = Math.exp(-d2 / (2 * sig * sig)) * vt * vt;
          double lf = lift(p[0] * 0.045 + j * 2.1 + si, windward ? 1 : 0.7), fl = Math.sin(t * 6.1 + p[0] * 0.05 + j * 2) * 0.03 * H * s1 * w;
          p[0] += lee * (reach + 0.12 * lf) * W * s1 * w; p[1] += H * (0.34 - 0.16 * s1 - 0.3 * lf) * w + fl; } }
      return pts;
    }
    /** the sail whose yard broke: it falls with it and hangs, bunched, from the ropes still tied at its lower corners (the head comes down to a little above the foot) */
    void collapse(double[][] pts, int foldsFrom, double ytop, double Hs) {
      double top = ytop + 0.6 * Hs;
      double wx0 = 1e18, wx1 = -1e18; for (double[] p : pts) { wx0 = Math.min(wx0, p[0]); wx1 = Math.max(wx1, p[0]); } final double bw = wx1 - wx0, s1 = 0.25 + 0.75 * Math.min(1, sp), lee = dir != 0 ? Math.signum(dir) : 0;      // the wind blows the fallen cloth out downwind from its lower corners: the stronger, the further, and none in a calm
      java.util.function.Consumer<double[]> fall = p -> { double v = Math.max(0, Math.min(1, (p[1] - ytop) / Math.max(1, Hs))); p[1] = top - lift(p[0] * 0.05 + (p[1] - ytop) * 0.02, 1) * 0.3 * Hs * (1 - v) + (p[1] - ytop) * 0.4 + Math.sin(p[0] * 0.09 + t * 2.4) * 0.03 * Hs * (1 - v) * (0.4 + s1); p[0] += Math.sin(p[1] * 0.07 + t * 2.0) * 0.02 * Hs * (1 - v) * (0.4 + s1) + lee * 0.3 * bw * sp * (1 - v) * (1 - v); };
      for (double[] p : pts) fall.accept(p); for (int k = foldsFrom; k < out.folds.size(); k++) for (double[] p : out.folds.get(k)) fall.accept(p);
    }
    boolean pgone(int i) { return !m.sailGone && goneAt(m, i); }
    double flutter(double ph, double amp) { return amp * (1 + 1.6 * sl) * Math.sin(t * 2.7 + ph); }
    double[] yard(double a, double b, double c, double d, double th, int i) { return new double[] { a, b, c, d, th, i }; }

    /** the lower boom of a studding sail: from its outer foot corner to the yard-arm of the tier below it, or (the lowest tier) to the ship's side */
    void studBoom(int i, int nb) {
      int[] sd = studAt(m, i); if (sd == null) return; Frame fr = sailFrame(m, i, f); Mast.Cust cs = studFit(m, i, sd, f); double[] oc = custW(fr, f, cs.v[sd[1] > 0 ? 2 : 3]);
      double[] from; if (sd[0] + 1 < nb) { Frame b2 = sailFrame(m, sd[0] + 1, f); from = new double[] { b2.cx + f * sd[1] * 0.53 * b2.W, b2.ytop }; } else { Frame b = sailFrame(m, sd[0], f); from = new double[] { b.cx + f * sd[1] * 0.2 * b.W, by - 4 }; }
      out.yards.add(yard(from[0], from[1], oc[0], oc[1], 3.6, i));
    }
    void customSail(int i) {
      Mast.Cust cs = m.cs[i]; { int[] sd = studAt(m, i); if (sd != null) cs = studFit(m, i, sd, f); } Frame fr = sailFrame(m, i, f); double W = fr.W, Hs = fr.H;
      if (m.pulls != null && m.pulls.size() > 0) {
        double[][] w0 = new double[cs.v.length][]; for (int q = 0; q < w0.length; q++) w0[q] = custW(fr, f, cs.v[q]); Mast.Cust cs2 = null;
        for (double[] pl : m.pulls) {
          double mag = pl[4]; if (mag == 0 || Double.isNaN(mag)) continue;
          int bj = -1; double bd = 2.5; for (int j = 0; j < w0.length; j++) { double dd = Jx.hypot(w0[j][0] - pl[0], w0[j][1] - pl[1]); if (dd < bd) { bd = dd; bj = j; } }
          if (bj < 0) continue;
          double L = Jx.hypot(pl[2] - pl[0], pl[3] - pl[1]); if (L == 0) L = 1;
          if (cs2 == null) cs2 = cs.copy();
          double wd = W / 2; if (wd == 0) wd = 1; double hd = Hs; if (hd == 0) hd = 1;
          cs2.v[bj][0] += f * (pl[2] - pl[0]) / L * mag / wd; cs2.v[bj][1] += (pl[3] - pl[1]) / L * mag / hd;
        }
        if (cs2 != null) cs = cs2;
      }
      final Mast.Cust csf = cs; int nv = cs.v.length; double[][] wv = new double[nv][]; for (int q = 0; q < nv; q++) wv[q] = custW(fr, f, cs.v[q]);
      double wmin = 1e300; for (double[] p : cs.v) wmin = Math.min(wmin, p[1]);
      double u0 = 1e300, u1 = -1e300; for (double[] p : cs.v) if (p[1] <= wmin + 0.04) { u0 = Math.min(u0, p[0]); u1 = Math.max(u1, p[0]); }
      if (u1 - u0 < 0.3) { double c = (u0 + u1) / 2; u0 = c - 0.15; u1 = c + 0.15; }
      double yy = fr.ytop + wmin * Hs;
      final int yf = out.yards.size();
      if (cs.sp != null) { for (Object[] ab : cs.sp) { double[] p = custEnd(cs, fr, f, ab[0]), q = custEnd(cs, fr, f, ab[1]); if (p != null && q != null && Jx.hypot(q[0] - p[0], q[1] - p[1]) > 1) out.yards.add(yard(p[0], p[1], q[0], q[1], 2.8, i)); } }
      else out.yards.add(yard(fr.cx + f * u0 * W / 2, yy, fr.cx + f * u1 * W / 2, yy, 2.6, i));
      final boolean yb = ybrAt(m, i) && !m.sailGone; double yTop = 1e18, yBot = -1e18, xl = 1e18, xr = -1e18; for (double[] q : wv) { yTop = Math.min(yTop, q[1]); yBot = Math.max(yBot, q[1]); }
      if (yb) { for (double[] q : wv) if (q[1] <= yTop + 0.12 * (yBot - yTop)) { xl = Math.min(xl, q[0]); xr = Math.max(xr, q[0]); }
        while (out.yards.size() > yf) out.yards.remove(out.yards.size() - 1); double yH = yTop + 0.6 * (yBot - yTop) - 3, sag = (xr - xl) * 0.1;       // the broken yard hangs in two halves from the head of the fallen sail
        double sw = dir != 0 ? Math.signum(dir) * 0.3 * (xr - xl) * Math.min(1, sp) : 0; out.yards.add(yard(xl + sw, yH, xl + (xr - xl) * 0.47 + sw, yH + sag, 2.6, i)); out.yards.add(yard(xl + (xr - xl) * 0.57 + sw, yH + sag * 0.8, xr + sw, yH, 2.6, i)); }
      // the two lowest corners (largest w), left-to-right (stable sort like JS)
      Integer[] idx = new Integer[nv]; for (int q = 0; q < nv; q++) idx[q] = q; final double[][] cv = cs.v;
      Arrays.sort(idx, (a, b) -> Double.compare(cv[b][1], cv[a][1]));
      ArrayList<double[]> low = new ArrayList<>(); for (int q = 0; q < Math.min(2, nv); q++) low.add(wv[idx[q]]);
      low.sort((a, b) -> Double.compare(a[0], b[0]));
      out.corners.add(low.size() > 1 ? new double[][] { low.get(0), low.get(1) } : new double[][] { low.get(0), low.get(0) });
      out.verts.add(wv); out.vertsAt.put(i, wv);
      if (cs.rg != null) for (int j : cs.rg) if (j >= 0 && j < wv.length) out.rings.add(wv[j]);
      setS(i);
      if (m.sailGone) return;
      if (pgone(i)) { out.sails.add(new double[0][]); return; }
      if (furled) {
        double[] bs = null; if (cs.sp != null) for (Object[] ab : cs.sp) { double[] p = custEnd(cs, fr, f, ab[0]), q = custEnd(cs, fr, f, ab[1]); if (p == null || q == null) continue; double ln = Jx.hypot(q[0] - p[0], q[1] - p[1]); if (ln > 1 && (bs == null || ln > Jx.hypot(bs[2] - bs[0], bs[3] - bs[1]))) bs = p[0] <= q[0] ? new double[] { p[0], p[1], q[0], q[1] } : new double[] { q[0], q[1], p[0], p[1] }; }       // a sail on a slanted spar (lateen, gaff) is rolled up along that spar, not along a level line
        if (bs != null) out.bundles.add(new double[] { bs[0], bs[1] + 2.5, bs[2], bs[3] + 2.5, 5 }); else out.bundles.add(new double[] { fr.cx + f * u0 * W / 2, yy + 2.5, fr.cx + f * u1 * W / 2, yy + 2.5, 5 }); return; }
      final double bulge = bm * dir * 0.22 * W * (0.3 + 0.7 * sp) * (1 + flutter(i * 1.7, 0.08));
      final double fW = W, fHs = Hs;
      java.util.function.BiFunction<Double, Double, double[]> wind = (x, y) -> {
        double dm = 1e9; for (double[] q : wv) dm = Math.min(dm, Jx.hypot(q[0] - x, q[1] - y));
        double tt = Math.min(1, dm / 18), g = tt * tt * (3 - 2 * tt);
        double dn = (f * fW / 2); if (dn == 0) dn = 1; double u = (x - fr.cx) / dn; double hn = fHs == 0 ? 1 : fHs; double w = clamp((y - fr.ytop) / hn, 0, 1);
        return new double[] { x + g * bulge * (1 - Math.min(1, u * u)) * Math.sin(Math.PI * w) * 0.6, y + g * flutter(i + u * 4, 1.6) * w };
      };
      ArrayList<double[]> raw = new ArrayList<>();
      for (int j = 0; j < nv; j++) { double[][] e = custEdge(csf, fr, f, j, 8); for (int q = 0; q < e.length - 1; q++) raw.add(e[q]); }
      double[][] pts = new double[raw.size()][]; for (int q = 0; q < pts.length; q++) pts[q] = wind.apply(raw.get(q)[0], raw.get(q)[1]);
      final int fk0 = out.folds.size(); out.sails.add(droop(i, pts));
      for (double u : new double[] { -0.5, 0, 0.5 }) {
        double x = fr.cx + f * u * W / 2; ArrayList<Double> ys = new ArrayList<>();
        for (int q = 0; q < raw.size(); q++) { double[] a = raw.get(q), b = raw.get((q + 1) % raw.size()); if ((a[0] - x) * (b[0] - x) < 0) ys.add(a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0])); }
        Collections.sort(ys);
        for (int q = 0; q + 1 < ys.size(); q += 2) {
          double y0 = ys.get(q) + 2, y1 = ys.get(q + 1) - 2; if (y1 - y0 < 12) continue;
          double[][] ln = new double[7][]; for (int k = 0; k <= 6; k++) ln[k] = wind.apply(x, y0 + (y1 - y0) * k / 6); out.folds.add(ln);
        }
      }
      { int[] sdq = studAt(m, i); if (sdq != null) {         // a studding sail is its own piece of cloth: a seam along the edge it hangs against and a hem at its foot, so the cut shows
        double ui = csf.v[sdq[1] > 0 ? 0 : 1][0], sg = sdq[1] > 0 ? 1 : -1, ub = sdq[1] > 0 ? -1 : 1; ArrayList<double[]> sm = new ArrayList<>(), hm = new ArrayList<>();
        for (int k = 0; k <= 8; k++) { double v = 0.03 + 0.94 * k / 8, uu = ui + (ub - ui) * v + sg * 0.16; sm.add(wind.apply(fr.cx + f * uu * W / 2, fr.ytop + v * Hs)); }
        for (int k = 0; k <= 8; k++) { double uu = -0.9 + 1.8 * k / 8; hm.add(wind.apply(fr.cx + f * uu * W / 2, fr.ytop + 0.93 * Hs)); }
        out.seams.add(sm.toArray(new double[0][])); out.seams.add(hm.toArray(new double[0][])); } }
      if (yb) collapse(out.sails.get(out.sails.size() - 1), fk0, yTop, yBot - yTop);
    }

    double[][] squarePanel(double ax, double Wy, double ytop, double Hs, double bulge, int si, boolean jib) {
      final double fax = ax;
      java.util.function.BiFunction<Double, Double, double[]> P = (u, v) -> new double[] { fax + u * (Wy / 2) * (1 - 0.14 * Math.sin(Math.PI * v)) + bulge * (1 - u * u) * Math.sin(Math.PI * v) * 0.6,
        ytop + v * Hs * (1 + 0.14 * (1 - u * u) * v) + flutter(jib ? u * 4 : si + u * 4, 1.6) * v };
      int N = 8; ArrayList<double[]> pts = new ArrayList<>();
      for (int k = 0; k <= N; k++) pts.add(P.apply(-1 + (2.0 * k) / N, 0.0));
      for (int k = 1; k <= N; k++) pts.add(P.apply(1.0, (double) k / N));
      for (int k = 1; k <= N; k++) pts.add(P.apply(1 - (2.0 * k) / N, 1.0));
      for (int k = N - 1; k >= 1; k--) pts.add(P.apply(-1.0, (double) k / N));
      out.sails.add(droop(si, pts.toArray(new double[0][])));
      for (double u : new double[] { -0.5, 0, 0.5 }) { double[][] ln = new double[7][]; for (int k = 0; k <= 6; k++) ln[k] = P.apply(u, k / 6.0); out.folds.add(ln); }
      return out.sails.get(out.sails.size() - 1);
    }

    void pullAll(List<double[][]> sails) {
      if (m.pulls == null || m.pulls.isEmpty()) return;
      for (double[][] spl : sails) for (double[] pl : m.pulls) {
        double sx = pl[0], sy = pl[1], hx = pl[2], hy = pl[3], mag = pl[4]; boolean cust = pl.length > 5 && pl[5] != 0;
        if (mag == 0 || cust) continue;
        int bi = -1; double bd = 1e9;
        for (int i = 0; i < spl.length; i++) { double d2 = Jx.hypot(spl[i][0] - sx, spl[i][1] - sy); if (d2 < bd) { bd = d2; bi = i; } }
        if (bd > 22) continue;
        double L2 = Jx.hypot(hx - sx, hy - sy); if (L2 == 0) L2 = 1; double mv = mag, ux = (hx - sx) / L2, uy = (hy - sy) / L2;
        for (int di = -4; di <= 4; di++) { int j = ((bi + di) % spl.length + spl.length) % spl.length; double w = 1 - Math.abs(di) / 5.0; spl[j] = new double[] { spl[j][0] + ux * mv * w, spl[j][1] + uy * mv * w }; }
      }
    }

    /** a Chinese junk sail: a full-length batten every so often, the mast a third of the way back from the front edge, the back edge swelling (the roach). Furled, the battens drop onto each other and the cloth folds between them like a fan */
    void junk() {
      if (m.sailGone) return;
      int N = 8; double W = h * 0.55 * sailWide(m, 0), xf = X(0.3 * W), ytop = by - h * 0.93, ybot = by - h * 0.16, H = ybot - ytop, s0 = H / (N - 1), fk = furled ? 1 : JUNK_FK, sg = s0 * (1 - fk) + 4.6 * fk;
      double[][] bt = new double[N][];
      for (int j = 0; j < N; j++) { double t0 = (double) j / (N - 1), y = ybot - (N - 1 - j) * sg, rch = 0.16 * W * Math.sin(Math.PI * (0.12 + 0.76 * t0)), xb = X(-0.7 * W - rch) + f * 0.0, sw = (1 - fk) * 0.05 * W * sp * Math.sin(Math.PI * t0) * Math.sin(t * 1.3 + j);
        bt[j] = new double[] { xf, y, xb + f * sw, y, j == 0 || j == N - 1 ? 3.4 : 2.6 }; out.battens.add(bt[j]); }
      for (int j = 0; j < N - 1; j++) { double[] a = bt[j], b = bt[j + 1]; double bul = (1 - fk) * 0.05 * W * (0.3 + 0.7 * sp);       // the cloth between two battens bellies out a little in the wind
        out.sails.add(new double[][] { { a[0], a[1] }, { (a[0] + a[2]) / 2, a[1] }, { a[2], a[1] }, { (a[2] + b[2]) / 2 - f * bul, (a[1] + b[1]) / 2 }, { b[2], b[1] }, { (b[0] + b[2]) / 2, b[1] }, { b[0], b[1] }, { b[0], (a[1] + b[1]) / 2 } }); }
      out.corners.add(new double[][] { { bt[N - 1][0], bt[N - 1][1] }, { bt[N - 1][2], bt[N - 1][3] } });
    }
    Shape make() {
      out.pole = new double[][] { { bx - pw, by }, { bx + pw, by }, { bx + pw * 0.47, by - h }, { bx - pw * 0.47, by - h } };
      if (isRopeSail(m)) { double[] tp = mastTip(m, f); double dx = tp[0] - bx, dy = tp[1] - by, L0 = Jx.hypot(dx, dy); if (L0 == 0) L0 = 1; double nx = -dy / L0 * 3, ny = dx / L0 * 3;
        out.pole = new double[][] { { bx + nx, by + ny }, { bx - nx, by - ny }, { tp[0] - nx, tp[1] - ny }, { tp[0] + nx, tp[1] + ny } }; }
      if (m.cutH > 0 && m.cutH < h && !isRopeSail(m) && !isFixed(m)) { double t0 = m.cutH / h, hw = pw + (pw * 0.47 - pw) * t0; out.pole = new double[][] { { bx - pw, by }, { bx + pw, by }, { bx + hw, by - m.cutH }, { bx - hw, by - m.cutH } }; }      // a mast shot through: only the stump is left
      if (m.hin > 0 && isSpar(m) && m.cutH <= 0) out.pole = new double[][] { { bx - pw, by + m.hin }, { bx + pw, by + m.hin }, { bx + pw * 0.47, by - h }, { bx - pw * 0.47, by - h } };       // the heel of a bowsprit runs on inside the hull (it is hidden by the hull when drawn)
      String rig = m.rig;
      if (rig.equals("square") || rig.equals("sprittop")) {
        int n = rig.equals("sprittop") ? 1 : (int) clamp(m.tiers, 1, 3); double band = (h * 0.8) / n;
        for (int i = 0; i < n; i++) {
          if (hasCust(m, i)) { customSail(i); continue; }
          double topU = 0.9 - (i * band) / h, botU = topU - (band * 0.9) / h; UMap U = vmap(m, i, botU, topU, true); double ytop = by - h * U.at(topU), Hs = h * (U.at(topU) - U.at(botU)), Wy = h * 0.6 * (0.72 + 0.28 * (n > 1 ? (double) i / (n - 1) : 1)) * sailWide(m, i);
          boolean yb = ybrAt(m, i) && !m.sailGone;
          if (yb) { double yH = ytop + 0.6 * Hs - 3, sag = Wy * 0.1;       // the broken yard hangs in two halves from the head of the fallen sail
            double sw = dir != 0 ? Math.signum(dir) * 0.3 * Wy * Math.min(1, sp) : 0; out.yards.add(yard(bx - Wy * 0.53 + sw, yH, bx - Wy * 0.03 + sw, yH + sag, 2.6, i)); out.yards.add(yard(bx + Wy * 0.07 + sw, yH + sag * 0.8, bx + Wy * 0.53 + sw, yH, 2.6, i)); }
          else out.yards.add(yard(bx - Wy * 0.53, ytop, bx + Wy * 0.53, ytop, 2.6, i));
          out.corners.add(new double[][] { { bx - Wy / 2 * (1 - 0.14 * 0), ytop + Hs }, { bx + Wy / 2, ytop + Hs } });
          setS(i);
          if (m.sailGone) continue;
          if (pgone(i)) { out.sails.add(new double[0][]); continue; }
          if (furled) { out.bundles.add(new double[] { bx - Wy * 0.5, ytop + 2.5, bx + Wy * 0.5, ytop + 2.5, 5 }); continue; }
          double bulge = bm * dir * 0.22 * Wy * (0.3 + 0.7 * sp) * (1 + flutter(i * 1.7, 0.08));
          int fk = out.folds.size(); double[][] sp0 = squarePanel(bx, Wy, ytop, Hs, bulge, i, false); if (yb) collapse(sp0, fk, ytop, Hs);
        }
        if (rig.equals("square")) for (int i = n; i < nSails(m); i++) if (hasCust(m, i)) { customSail(i); studBoom(i, n); }       // the studding sails, each with the boom its foot is sheeted to
      } else if ((rig.equals("lateen") || rig.equals("gaff")) && hasCust(m, 0)) {
        customSail(0);
      } else if (rig.equals("lateen")) {
        double L = h * 0.95 * sailWide(m, 0); UMap U = vmap(m, 0, 0.2, 0.98, false);
        double[] tack = { X(0.40 * L), by - h * U.at(0.2) }, peak = { X(-0.18 * L), by - h * U.at(0.98) }, clew = { X(-0.62 * L), by - h * U.at(0.22) };
        out.yards.add(yard(tack[0], tack[1], peak[0], peak[1], 3, 0));
        out.corners.add(new double[][] { tack, clew }); setS(0);
        if (m.sailGone) { } else if (furled) out.bundles.add(new double[] { tack[0], tack[1], peak[0], peak[1], 6 });
        else {
          double bw = bm * dir * 0.16 * L * (0.3 + 0.7 * sp) * (1 + flutter(0.5, 0.1));
          double[][] luff = bez2(tack, new double[] { mid(tack, peak)[0] + bw * 0.35, mid(tack, peak)[1] }, peak, 8);
          double[][] leech = bez2(peak, new double[] { mid(peak, clew)[0] + bw, mid(peak, clew)[1] + flutter(1, 2) }, clew, 10);
          double[][] foot = bez2(clew, new double[] { mid(clew, tack)[0] + bw * 0.4, mid(clew, tack)[1] + 0.1 * L + flutter(2, 2) }, tack, 10);
          out.sails.add(droop(0, cat(luff, leech, foot)));
          for (double s : new double[] { 0.3, 0.55, 0.8 }) { double[] a = luff[(int) Math.round(s * 8)], b = foot[(int) Math.round((1 - s) * 10)]; out.folds.add(bez2(a, new double[] { (a[0] + b[0]) / 2 + bw * foldK * 0.5, (a[1] + b[1]) / 2 }, b, 6)); }
        }
      } else if (rig.equals("junk")) {
        junk();
      } else if (rig.equals("gaff")) {
        double Lg = h * 0.62 * sailWide(m, 0); UMap U = vmap(m, 0, 0.2, 0.86, false);
        double[] M1 = { bx, by - h * U.at(0.2) }, B = { X(-Lg), by - h * U.at(0.2) }, G = { X(-Lg * 0.72), by - h * U.at(0.86) }, M2 = { bx, by - h * U.at(0.7) };
        out.yards.add(yard(M1[0], M1[1], B[0], B[1], 3.2, 0)); out.yards.add(yard(M2[0], M2[1], G[0], G[1], 2.6, 0));
        out.corners.add(new double[][] { M1, B }); setS(0);
        if (m.sailGone) { } else if (furled) out.bundles.add(new double[] { M1[0], M1[1] - 4, B[0], B[1] - 4, 5 });
        else {
          double bw = bm * dir * 0.18 * Lg * (0.3 + 0.7 * sp) * (1 + flutter(0.9, 0.1));
          double[][] foot = bez2(M1, new double[] { mid(M1, B)[0] + bw * 0.3, mid(M1, B)[1] + 0.07 * Lg + flutter(0, 1.5) }, B, 10);
          double[][] leech = bez2(B, new double[] { mid(B, G)[0] + bw, mid(B, G)[1] + flutter(1.3, 2) }, G, 10);
          double[][] head = bez2(G, new double[] { mid(G, M2)[0] + bw * 0.3, mid(G, M2)[1] - 3 }, M2, 8);
          out.sails.add(droop(0, cat(foot, leech, head)));
          for (double s : new double[] { 0.3, 0.6 }) { double[] a = foot[(int) Math.round(s * 10)], b = head[(int) Math.round((1 - s) * 8)]; out.folds.add(bez2(a, new double[] { (a[0] + b[0]) / 2 + bw * foldK * 0.6, (a[1] + b[1]) / 2 }, b, 6)); }
        }
      }
      pullAll(out.sails);
      if (!isFixed(m)) {
        Flag F = m.fl; double app = Math.abs(F.app) > 1e-6 ? F.app : (dir != 0 ? dir : 1) * Math.max(0.05, sp);
        double FH = F.ensign ? 15 : 4.2, FW = F.ensign ? FH * FlagArt0.AR : FH * FlagArt0.PAR;
        double topFull = by - h - FH + 2, topNow = topFull + (1 - clamp(F.hoist, 0, 1)) * (h - 12 + FH);
        FlagCloth cl = F.sim != null ? new FlagCloth(F.sim, bx, topFull, t) : new FlagCloth(bx, topNow, FW, FH, app, t, F.seed); cl.hx = bx; cl.hy = topFull; out.cloth = cl; out.flag = cl.outline();
      }
      double rotA = m.phi + (leans(m) ? (BOW_LEAN + m.ang) * f : 0);       // a bowsprit: its angle is mirrored with the ship
      if (rotA != 0) {
        final double c = Math.cos(rotA), sn = Math.sin(rotA);
        java.util.function.UnaryOperator<double[]> R = (p) -> new double[] { bx + (p[0] - bx) * c - (p[1] - by) * sn, by + (p[0] - bx) * sn + (p[1] - by) * c };
        out.pole = rot(out.pole, R); if (out.cloth != null) { out.cloth.rotate(bx, by, rotA); out.flag = out.cloth.outline(); double[] hh = R.apply(new double[] { out.cloth.hx, out.cloth.hy }); out.cloth.hx = hh[0]; out.cloth.hy = hh[1]; }
        for (int i = 0; i < out.sails.size(); i++) out.sails.set(i, rot(out.sails.get(i), R)); for (int i = 0; i < out.folds.size(); i++) out.folds.set(i, rot(out.folds.get(i), R));
        for (int i = 0; i < out.yards.size(); i++) { double[] y = out.yards.get(i); double[] p = R.apply(new double[] { y[0], y[1] }), q = R.apply(new double[] { y[2], y[3] }); out.yards.set(i, new double[] { p[0], p[1], q[0], q[1], y[4], y[5] }); }
        for (int i = 0; i < out.bundles.size(); i++) { double[] y = out.bundles.get(i); double[] p = R.apply(new double[] { y[0], y[1] }), q = R.apply(new double[] { y[2], y[3] }); out.bundles.set(i, new double[] { p[0], p[1], q[0], q[1], y[4] }); }
        for (int i = 0; i < out.rings.size(); i++) out.rings.set(i, R.apply(out.rings.get(i)));
        for (int i = 0; i < out.corners.size(); i++) out.corners.set(i, rot(out.corners.get(i), R)); for (int i = 0; i < out.verts.size(); i++) out.verts.set(i, rot(out.verts.get(i), R));
        for (Map.Entry<Integer, double[][]> e : out.vertsAt.entrySet()) e.setValue(rot(e.getValue(), R));
      }
      if (rig.equals("jib")) {
        double ps = clamp(0.8 + sailOff(m, 0), 0.2, 1), ax = bx + Math.sin(BOW_LEAN + m.ang) * f * h * ps, ay = by - Math.cos(BOW_LEAN + m.ang) * h * ps;
        double Wy = h * 0.6 * sailWide(m, 0) * JIB_SQ, Hs = h * 0.46 * sailH(m, 0), ytop = ay;
        out.yards.add(yard(ax - Wy * 0.53, ytop, ax + Wy * 0.53, ytop, 2.6, 0));
        out.corners.add(new double[][] { { ax - Wy / 2, ytop + Hs }, { ax + Wy / 2, ytop + Hs } });
        setS(0);
        if (m.sailGone) { } else if (furled) out.bundles.add(new double[] { ax - Wy * 0.5, ytop + 2.5, ax + Wy * 0.5, ytop + 2.5, 5 });
        else {
          double bulge = bm * dir * 0.22 * Wy * (0.3 + 0.7 * sp) * (1 + flutter(0.4, 0.08));
          double[][] pts = squarePanel(ax, Wy, ytop, Hs, bulge, 0, true);
          pullAll(Arrays.asList(new double[][][] { pts }));
        }
      }
      if (rig.equals("staysail")) {
        double[] Hd = mastTip(m, f), T = { bx, by };
        double vx = -0.38 * h * sailH(m, 0), vy = -h * sailH(m, 0), vl = Jx.hypot(vx, vy), sgn = m.flip ? -1 : 1;
        double dd = vl * 0.8 * sailWide(m, 0); double[] C = { (Hd[0] + T[0]) / 2 + (vy / vl) * f * dd * sgn, (Hd[1] + T[1]) / 2 + (-vx / vl) * dd * sgn };
        out.corners.add(new double[][] { T, C }); setS(0);
        if (m.sailGone) { } else if (furled) out.bundles.add(new double[] { T[0], T[1], Hd[0], Hd[1], 6 });
        else {
          double bw = bm * dir * 0.12 * h * (0.3 + 0.7 * sp) * (1 + flutter(0.5, 0.1));
          double[][] luff = bez2(T, mid(T, Hd), Hd, 8);
          double[][] leech = bez2(Hd, new double[] { mid(Hd, C)[0] + bw, mid(Hd, C)[1] + flutter(1, 2) }, C, 10);
          double[][] foot = bez2(C, new double[] { mid(C, T)[0] + bw * 0.3, mid(C, T)[1] + 0.06 * h + flutter(2, 2) }, T, 10);
          double[][] pts = droop(0, cat(luff, leech, foot)); out.sails.add(pts); pullAll(Arrays.asList(new double[][][] { pts }));
          for (double q : new double[] { 0.3, 0.55, 0.8 }) { double[] a = luff[(int) Math.round(q * 8)], b = foot[(int) Math.round((1 - q) * 10)]; out.folds.add(bez2(a, new double[] { (a[0] + b[0]) / 2 + bw * foldK * 0.4, (a[1] + b[1]) / 2 }, b, 6)); }
        }
      }
      if (rig.equals("jibsail")) {
        Jib J = jibGeom(m, f); double[] T = J.T, C = J.C, H = J.H;
        out.corners.add(new double[][] { T, C }); setS(0);
        if (m.sailGone) { } else if (furled) out.bundles.add(new double[] { T[0], T[1], H[0], H[1], 6 });
        else {
          double bw = bm * dir * 0.1 * m.h * (0.3 + 0.7 * sp) * (1 + flutter(0.5, 0.1));
          double[][] luff = bez2(T, new double[] { mid(T, H)[0] + bw * 0.3, mid(T, H)[1] }, H, 8);
          double[][] leech = bez2(H, new double[] { mid(H, C)[0] + bw, mid(H, C)[1] + flutter(1, 2) }, C, 10);
          double[][] foot = bez2(C, new double[] { mid(C, T)[0], mid(C, T)[1] + 0.03 * m.h + flutter(2, 1.5) }, T, 6);
          double[][] pts = droop(0, cat(luff, leech, foot)); out.sails.add(pts); pullAll(Arrays.asList(new double[][][] { pts }));
          for (double q : new double[] { 0.3, 0.55, 0.8 }) { double[] a = luff[(int) Math.round(q * 8)], b = leech[(int) Math.round((1 - q) * 10)]; out.folds.add(bez2(a, new double[] { (a[0] + b[0]) / 2 + bw * foldK * 0.3, (a[1] + b[1]) / 2 }, b, 6)); }
        }
      }
      if (m.cutH > 0 && m.cutH < h && !isRopeSail(m) && !isFixed(m)) {       // nothing of the cut-off top stays: the yards and the pennant above the cut are gone
        double rotB = m.phi + (leans(m) ? (BOW_LEAN + m.ang) * f : 0), ax = Math.sin(rotB), ay = -Math.cos(rotB);
        out.yards.removeIf(y -> Math.min((y[0] - bx) * ax + (y[1] - by) * ay, (y[2] - bx) * ax + (y[3] - by) * ay) > m.cutH - 0.5); out.flag = null; out.cloth = null;
      }
      return out;
    }
    static double[][] rot(double[][] l, java.util.function.UnaryOperator<double[]> R) { double[][] r = new double[l.length][]; for (int i = 0; i < l.length; i++) r[i] = R.apply(l[i]); return r; }
  }

  public static final class SailArea { public double a, cov; }
  static final HashMap<Key, SailArea[]> saCache = new HashMap<>();
  /** what the sail areas depend on, as two 64-bit hashes (the old text key cost more than the maths it saved: it was built for every mast every frame) */
  static final class Key { final long a, b; Key(long a, long b) { this.a = a; this.b = b; } @Override public int hashCode() { return (int) (a ^ (a >>> 32) ^ b * 31); } @Override public boolean equals(Object o) { return o instanceof Key && ((Key) o).a == a && ((Key) o).b == b; } }
  private static long mx(long h, long v) { h ^= v + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2); h *= 0xBF58476D1CE4E5B9L; return h ^ (h >>> 31); }
  private static long md(long h, double d) { return mx(h, Double.doubleToLongBits(d)); }
  private static long ma(long h, double[] v) { if (v == null) return mx(h, -1); h = mx(h, v.length); for (double d : v) h = md(h, d); return h; }
  static Key key(Mast m) {
    long a = 17, b = 0x1234567L; a = mx(a, m.rig == null ? 0 : m.rig.hashCode()); b = mx(b, m.rig == null ? 0 : m.rig.length()); a = md(a, m.h); b = md(b, m.h * 1.0001); a = mx(a, m.tiers); b = mx(b, m.tiers * 7L + 1);
    a = ma(a, m.sx); b = ma(b, m.sx); a = ma(a, m.sv); b = ma(b, m.sv);
    if (m.cs != null) for (Mast.Cust c : m.cs) { if (c == null) { a = mx(a, 5); b = mx(b, 9); continue; }
      if (c.v != null) for (double[] r : c.v) { a = ma(a, r); b = ma(b, r); } a = ma(a, c.k); b = ma(b, c.k);
      if (c.sp != null) for (Object[] ab : c.sp) for (Object e : ab) { long q = e instanceof double[] ? ma(3, (double[]) e) : e == null ? 0 : e.hashCode(); a = mx(a, q); b = mx(b, q * 3 + 1); }
      a = mx(a, 11); b = mx(b, 13); }
    return new Key(a, b);
  }
  /** per sail: px^2 of canvas and the "yard weight" (spar length x base thickness), from the maths at zero wind */
  public static SailArea[] sailAreas(Mast m) {
    Key k = key(m); SailArea[] r = saCache.get(k); if (r != null) return r;
    Mast f = m.copy(); f.x = 0; f.y = 0; f.phi = 0; f.pulls = null; f.slackS = null; f.sailGone = false; f.sgone = null; f.ccut = null; f.ybr = null; f.so = null; f.ss = null; f.ys = null; f.flip = false; f.pw = 7;
    Shape sh = mastShape(f, 1, 0, null, false); double fwd = m.rig.equals("jib") ? 1 / JIB_SQ : 1;
    r = new SailArea[sh.sails.size()]; for (int i = 0; i < r.length; i++) { r[i] = new SailArea(); r[i].a = Math.abs(Geo.polyArea(sh.sails.get(i))) * fwd; }
    for (double[] y : sh.yards) { int i = (int) y[5]; if (i < r.length) r[i].cov += Jx.hypot(y[2] - y[0], y[3] - y[1]) * y[4] * fwd; }
    saCache.put(k, r); return r;
  }
  public static double sailArea(Mast m) { double t = 0; if (m != null) for (SailArea o : sailAreas(m)) t += o.a; return t; }
  public static double yardFactor(SailArea o, double ys) { return clamp(1 - 2 * o.cov * (ys - 1) / Math.max(1, o.a), 0.2, 1.2); }
  public static double clothFactor(double ss) { return 1 / (1 + 0.25 * (ss - 1)); }
  /** the damage of each sail of the mast (0 = whole, 1 = shot to ribbons), made when first needed */
  public static double[] tearOf(Mast m, int n) { if (m.stear == null || m.stear.length != n) m.stear = m.stear == null ? new double[n] : java.util.Arrays.copyOf(m.stear, n); return m.stear; }
  /** the mast's own tear figure (shown as the cloth's darkening, kept for saved designs) follows the sails that are left */
  public static void syncTear(Mast m) { if (m.stear == null) return; double t = 0; int n = 0; for (int i = 0; i < m.stear.length; i++) if (!goneAt(m, i)) { t += m.stear[i]; n++; } m.tear = n > 0 ? t / n : 0; }
  /** the yard of sail i is broken: the sail has come down and hangs from its lower corners */
  public static boolean ybrAt(Mast m, int i) { return m.ybr != null && i >= 0 && i < m.ybr.length && m.ybr[i]; }
  /** what a spar takes before it breaks (hit points): a yard is a thinner stick than the mast it crosses */
  public static double yardHp(Mast m, int i) { double t = yardThick(m, i); return Math.max(12, 0.2 * mastHp(m) * t * t); }
  /** how much of a lost corner's damage the wind makes felt: in a light air the loose cloth still holds some wind, in a strong one it flogs and gives nothing */
  public static double looseMult(double speed) { return 0.45 + 0.55 * clamp(speed / 0.8, 0, 1); }
  /** the drive factor of the mast's corners at this wind (the stored figure is for a strong wind) */
  public static double sailFAt(Mast m, double speed) { double f = Double.isNaN(m.sailF) ? 1 : m.sailF; return 1 - (1 - f) * looseMult(speed); }
  /** sail i of this mast was shot away on its own */
  public static boolean goneAt(Mast m, int i) { return m.sgone != null && i >= 0 && i < m.sgone.length && m.sgone[i]; }
  /** the share of sail si's cloth that its holes have taken away (the holes widen with time where wind or fire work on them) */
  public static double openFrac(Mast m, int si) {
    if (m == null || m.holes == null || m.holes.isEmpty()) return 0; SailArea[] a = sailAreas(m); if (si < 0 || si >= a.length) return 0; double t = 0, now = World.S != null ? World.S.t : 0;
    for (double[] hl : m.holes) { if ((hl.length > 4 ? (int) hl[4] : 0) != si) continue; double r = hl[2] != 0 ? hl[2] : 4, ax = hl.length > 7 ? hl[5] : 1, ay = hl.length > 7 ? hl[7] : 1, gm = 1; if (hl.length > 10 && hl[9] > 0) gm = Math.min(hl[10], 1 + hl[9] * Math.max(0, now - hl[8])); t += Math.PI * r * r * ax * ay * 0.81 * gm * gm; }
    return t / Math.max(1, a[si].a);
  }
  /** the drive a sail keeps: the cloth is not there where the holes are, the ragged edges spill a little more wind, and a sail worn thin flogs */
  public static double keep(Mast m, int si) { if (ybrAt(m, si)) return 0.08; double w = m.stear != null && si < m.stear.length ? clamp(m.stear[si], 0, 1) : 0; return (1 - clamp(1.3 * openFrac(m, si), 0, 0.97)) * (1 - 0.5 * w * w); }   // the open cloth, and the fraying and flogging of what is left around the holes (up to half at the end)
  /** the canvas of the mast that still draws (px^2): sails shot away give nothing, holes take their share */
  public static double sailLive(Mast m) { if (m == null || m.sailGone) return 0; double t = 0; SailArea[] a = sailAreas(m); for (int i = 0; i < a.length; i++) if (!goneAt(m, i)) t += a[i].a * keep(m, i); return t; }
  public static double sailPowerArea(Mast m) { if (m == null) return 0; double t = 0; SailArea[] a = sailAreas(m); for (int i = 0; i < a.length; i++) if (!goneAt(m, i)) t += a[i].a * yardFactor(a[i], yardThick(m, i)) * clothFactor(sailThick(m, i)) * keep(m, i); return t; }
  public static double sailWeighted(Mast m) { double t = 0; SailArea[] a = sailAreas(m); for (int i = 0; i < a.length; i++) t += a[i].a * sailThick(m, i); return t; }
  public static double mastMass(Mast m) {
    double cov = 0; SailArea[] a = sailAreas(m); for (int i = 0; i < a.length; i++) cov += a[i].cov * (yardThick(m, i) - 1);
    return (isRopeSail(m) ? 0 : m.h * (m.pw != 0 ? m.pw : 7) * 0.735 * Data.A2M * 0.3 * Timbers.mastWoodMass(m.wood)) + (m.sailGone ? 0 : sailWeighted(m) * Data.A2M * 0.03 + cov * Data.A2M * 0.3);
  }
  public static double mastCost(Mast m) { return Math.floor(30 + m.h * 0.5 + (sailWeighted(m) / 1000) * 8 + (m.pw != 0 ? m.pw : 7) * m.h * 0.01 + 0.5); }
  public static double mastHp(Mast m) { return (30 + m.h * 0.45) * Math.pow((m.pw != 0 ? m.pw : 7) / 7, 1.5) * Timbers.mastWoodHp(m.wood); }
}
