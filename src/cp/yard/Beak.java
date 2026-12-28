package cp.yard;

import static cp.yard.Js.*;
import java.util.*;

/** The beakhead builder. d["beak"] holds a few numbers; build() turns them into ordinary structure blocks (the knee of the head, the head rails,
 *  the beakhead bulkhead and the round bowsprit), tagged "gen":"beak" so that changing a number rebuilds them in place. */
public final class Beak {
  private Beak() {}
  public static final String TAG = "beak";
  public static boolean has(Map<String, Object> d) { return d.get("beak") instanceof Map; }
  public static Map<String, Object> p(Map<String, Object> d) { return O(d.get("beak")); }
  public static double sgn(Map<String, Object> d) { Object b = d.get("bow"), st = d.get("stern"); return b instanceof List && st instanceof List && pt(b)[0] < pt(st)[0] ? -1 : 1; }
  /** the hull's front-most point (bow) and the direction the bow points (+1 = towards +x) */
  public static double[] bowPoint(Map<String, Object> d, double s) {
    double[] best = null; for (Object o : L(d.get("blocks"))) { Map<String, Object> m = O(o); if (b(m, "st") || TAG.equals(m.get("gen"))) continue; for (double[] q : pts(m.get("pts"))) if (best == null || q[0] * s > best[0] * s) best = q; }
    return best == null ? new double[] { 0, 0 } : best;
  }
  /** the x of the hull's front edge at height y (the stem), or NaN */
  public static double stemX(Map<String, Object> d, double s, double yy) {
    double best = Double.NaN;
    for (Object o : L(d.get("blocks"))) { Map<String, Object> m = O(o); if (b(m, "st") || TAG.equals(m.get("gen"))) continue; double[][] P = pts(m.get("pts"));
      for (int i = 0; i < P.length; i++) { double[] a = P[i], c = P[(i + 1) % P.length]; if ((a[1] - yy) * (c[1] - yy) > 0 || a[1] == c[1]) continue; double t = (yy - a[1]) / (c[1] - a[1]), x = a[0] + (c[0] - a[0]) * t; if (Double.isNaN(best) || x * s > best * s) best = x; } }
    return best;
  }
  public static Map<String, Object> defaults(Map<String, Object> d, double s) {
    double[] bw = bowPoint(d, s); double[] bb = bounds(d); double L = Math.max(200, bb[1] - bb[0]); Map<String, Object> m = new LinkedHashMap<>();
    m.put("ax", bw[0]); m.put("ay", bw[1]); m.put("len", (double) Math.round(L * 0.12)); m.put("rise", (double) Math.round(L * 0.045)); m.put("curve", 0.5); m.put("rails", 2.0); m.put("railT", 7.0); m.put("kneeT", 16.0); m.put("kneeDrop", (double) Math.round(L * 0.07));
    m.put("bh", (double) Math.round(L * 0.04)); m.put("bulk", true); m.put("cheeks", true); m.put("grate", true); m.put("seat", true); m.put("timbers", 4.0); m.put("sprit", false); m.put("sang", 24.0); m.put("slen", (double) Math.round(L * 0.2)); m.put("sT", 8.0); m.put("sheel", (double) Math.round(L * 0.05)); return m;
  }
  public static final String[] STYLES = { "Long galleon 1500-1600s", "Short and enclosed 1700s", "Round / clipper bow 1800s" };
  /** set the numbers for one historical style, keeping the bow joint where it is */
  public static void style(Map<String, Object> d, int k) {
    if (!has(d)) { make(d); }
    Map<String, Object> q = p(d), m = defaults(d, sgn(d)); double L = Math.max(200, bounds(d)[1] - bounds(d)[0]);
    for (String key : new String[] { "ax", "ay", "scheme" }) if (q.get(key) != null) m.put(key, q.get(key));
    if (k == 0) { m.put("len", (double) Math.round(L * 0.13)); m.put("rise", (double) Math.round(L * 0.012)); m.put("curve", 0.12); m.put("kneeDrop", (double) Math.round(L * 0.075)); m.put("kneeT", 6.0); m.put("fill", true); m.put("frame", true); m.put("posts", 6.0); m.put("bal", 10.0); m.put("tipT", (double) Math.round(L * 0.016)); m.put("railT", (double) Math.round(L * 0.005)); m.put("cheeks", false); m.put("timbers", 0.0); m.put("grate", false); m.put("bh", (double) Math.round(L * 0.03)); m.put("sang", 20.0); m.put("slen", (double) Math.round(L * 0.24)); m.put("sheel", (double) Math.round(L * 0.06)); }
    if (k == 1) { m.put("horn", true); m.put("len", (double) Math.round(L * 0.09)); m.put("rise", (double) Math.round(L * 0.05)); m.put("curve", 0.3); m.put("sag", 0.55); m.put("rails", 3.0); m.put("timbers", 3.0); m.put("kneeDrop", (double) Math.round(L * 0.08)); m.put("bh", (double) Math.round(L * 0.03)); m.put("sang", 31.0); m.put("slen", (double) Math.round(L * 0.3)); m.put("sheel", (double) Math.round(L * 0.03)); m.put("railT", (double) Math.round(L * 0.007)); m.put("sT", (double) Math.round(L * 0.012)); }
    if (k == 2) { m.put("len", (double) Math.round(L * 0.1)); m.put("rise", (double) Math.round(L * 0.012)); m.put("curve", 0.05); m.put("rails", 0.0); m.put("timbers", 0.0); m.put("cheeks", false); m.put("grate", false); m.put("bulk", false); m.put("seat", false); m.put("kneeDrop", (double) Math.round(L * 0.08)); m.put("kneeT", 9.0); m.put("sang", 9.0); m.put("slen", (double) Math.round(L * 0.22)); m.put("sheel", (double) Math.round(L * 0.03)); m.put("sT", 7.0); m.put("fill", true); m.put("bh", (double) Math.round(L * 0.05)); }
    m.put("style", (double) k); d.put("beak", m); build(d);
  }
  static double[] bounds(Map<String, Object> d) { double a = 1e9, c = -1e9; for (Object o : L(d.get("blocks"))) for (double[] q : pts(O(o).get("pts"))) { a = Math.min(a, q[0]); c = Math.max(c, q[0]); } return new double[] { a, c }; }
  /** a tapered strip along a quadratic curve a -> c -> e, as a polygon */
  static List<Object> strip(double[] a, double[] c, double[] e, double w0, double w1) {
    int N = 14; double[][] L = new double[N + 1][], R = new double[N + 1][];
    for (int i = 0; i <= N; i++) { double t = i / (double) N, u = 1 - t; double x = u * u * a[0] + 2 * u * t * c[0] + t * t * e[0], y = u * u * a[1] + 2 * u * t * c[1] + t * t * e[1]; double dx = 2 * u * (c[0] - a[0]) + 2 * t * (e[0] - c[0]), dy = 2 * u * (c[1] - a[1]) + 2 * t * (e[1] - c[1]); double k = Math.hypot(dx, dy); if (k < 1e-9) k = 1; double nx = -dy / k, ny = dx / k, w = (w0 + (w1 - w0) * t) / 2; L[i] = new double[] { x + nx * w, y + ny * w }; R[i] = new double[] { x - nx * w, y - ny * w }; }
    List<Object> out = new ArrayList<>(); for (int i = 0; i <= N; i++) out.add(pt2(L[i])); for (int i = N; i >= 0; i--) out.add(pt2(R[i])); return out;
  }
  static List<Object> pt2(double[] q) { List<Object> l = new ArrayList<>(); l.add((double) Math.round(q[0] * 10) / 10.0); l.add((double) Math.round(q[1] * 10) / 10.0); return l; }
  public static final String[] SCHEMES = { "Natural wood + gold", "Blue + gold (French royal)", "Red + gold (Spanish / English)" };
  static int scheme = 0; static Map<String, Object> cur = null;
  static double[] pts1(Object o) { List<Object> l = L(o); double[] r = new double[l == null ? 0 : l.size()]; for (int i = 0; i < r.length; i++) r[i] = ((Number) l.get(i)).doubleValue(); return r; }
  /** the look of one part in the era's way: gilded carving and rails (gold texture), the body painted or left as wood (plank textures with a paint tint) */
  static Map<String, Object> block(List<Object> pts, String part, double[] tint) {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("pts", pts); m.put("mat", "oak"); m.put("z", 1.0); m.put("free", true); if (part.startsWith("in_")) m.put("ins", true); m.put("gen", TAG); m.put("gp", part);
    boolean gilt = part.startsWith("rail") || part.startsWith("bal") || part.equals("handrail") || part.equals("seat") || part.equals("grate");
    double tx; double[] tn = null;
    if (gilt) tx = 36;
    else if (part.equals("sprit")) tx = 10;
    else if (scheme == 0) tx = part.equals("knee") || part.startsWith("post") || part.startsWith("cheek") ? 6 : 7;
    else { tx = 3; tn = scheme == 1 ? new double[] { 70, 105, 175 } : new double[] { 178, 62, 46 }; if (part.startsWith("post") || part.equals("knee")) tn = new double[] { tn[0] * 0.8, tn[1] * 0.8, tn[2] * 0.8 }; }
    String grp = gilt ? "gilt" : part.equals("sprit") ? "spar" : "body"; Map<String, Object> qq = cur; if (qq != null) { if (qq.get("t_" + grp) != null) tx = n(qq, "t_" + grp); if (qq.get("c_" + grp) != null) { double[] c = pts1(qq.get("c_" + grp)); if (c.length >= 3) tn = c; else tn = null; } }
    m.put("tex", tx); if (tn != null) { List<Object> t = new ArrayList<>(); for (double v : tn) t.add(v); m.put("tint", t); }
    return m;
  }
  /** the stem timber: in a real ship the structure of the head goes into the hull. It follows the front of the hull from the deck down to the keel; seen only in the cutaway */
  static void inner(Map<String, Object> d, List<Object> pl) {
    Map<String, Object> q = p(d); double s = sgn(d), ay = n(q, "ay", 0), ax = n(q, "ax", 0), u = Math.max(200, bounds(d)[1] - bounds(d)[0]) / 70, bh = Math.max(10, n(q, "bh", 36));
    double y0 = ay - bh * 1.2, y1 = ay; for (double yy = ay; yy < ay + 3000; yy += 6) { if (Double.isNaN(stemX(d, s, yy))) break; y1 = yy; }
    if (y1 - y0 < 30) return; int N = 24; List<Object> pg = new ArrayList<>();
    for (int i = 0; i <= N; i++) { double yy = y0 + (y1 - y0) * i / N, x = stemX(d, s, yy); if (Double.isNaN(x)) x = ax; pg.add(pt2(new double[] { x - s * u * 0.5, yy })); }
    for (int i = N; i >= 0; i--) { double yy = y0 + (y1 - y0) * i / N, x = stemX(d, s, yy); if (Double.isNaN(x)) x = ax; pg.add(pt2(new double[] { x - s * u * 1.9, yy })); }
    pl.add(block(pg, "in_stem", new double[] { 80, 54, 32 }));
  }
  public static double[] tip(Map<String, Object> d) { Map<String, Object> q = p(d); double s = sgn(d); return new double[] { n(q, "ax", 0) + s * n(q, "len", 100), n(q, "ay", 0) - n(q, "rise", 30) }; }
  public static double[] spritTip(Map<String, Object> d) { Map<String, Object> q = p(d); double s = sgn(d), a = Math.toRadians(n(q, "sang", 26)); double[] h = spritHeel(d); return new double[] { h[0] + s * Math.cos(a) * n(q, "slen", 200), h[1] - Math.sin(a) * n(q, "slen", 200) }; }
  public static double[] spritHeel(Map<String, Object> d) { Map<String, Object> q = p(d); double s = sgn(d); return new double[] { n(q, "ax", 0) - s * n(q, "sheel", 50), n(q, "ay", 0) - n(q, "bh", 36) * 0.55 }; }
  static double[] bez(double[] a, double[] c, double[] e, double t) { double u = 1 - t; return new double[] { u * u * a[0] + 2 * u * t * c[0] + t * t * e[0], u * u * a[1] + 2 * u * t * c[1] + t * t * e[1] }; }
  static double hullX(Map<String, Object> d, double s, double yy, double fallback) { double x = stemX(d, s, yy); return Double.isNaN(x) ? fallback : x; }
  /** remove the generated blocks and make them again from d["beak"]. The parts follow the real anatomy of a beakhead (side view):
   *  the knee of the head (cutwater) rising to the figure seat; two cheeks (knees between the hull and the knee of the head, the hawse holes between them);
   *  head timbers standing on the upper cheek; head rails lying across the timbers; the head grating on top; the beakhead bulkhead closing the forecastle; the bowsprit above. */
  public static void build(Map<String, Object> d) {
    scheme = (int) n(p(d), "scheme", 0); cur = has(d) ? p(d) : null; List<Object> bl = L(d, "blocks", true); bl.removeIf(o -> TAG.equals(O(o).get("gen"))); List<Object> pl = L(d, "paint", true); pl.removeIf(o -> TAG.equals(O(o).get("gen"))); if (!has(d)) return;
    Map<String, Object> q = p(d); inner(d, pl);
    double s = sgn(d), ax = n(q, "ax", 0), ay = n(q, "ay", 0), len = Math.max(20, n(q, "len", 100)), bh = Math.max(10, n(q, "bh", 36)), curve = n(q, "curve", 0.5), kd = Math.max(20, n(q, "kneeDrop", 90)), kt = Math.max(4, n(q, "kneeT", 14));
    double[] T = tip(d); double[] wood = { 120, 84, 52 }, dark = { 92, 62, 38 }, gold = { 214, 170, 78 };
    // the knee of the head: from the stem low down, sweeping forward and up to the figure seat
    double[] B = { hullX(d, s, ay + kd, ax - s * 30) - s * 3, ay + kd }; double[] C = { B[0] + (T[0] - B[0]) * (0.5 + 0.3 * curve), B[1] + (T[1] - B[1]) * (0.5 - 0.4 * curve) };
    if (b(q, "horn")) { // the short enclosed head of the 1700s (Santisima Trinidad): a flared cutwater plate, three sweeping rails, wide upright boards, a scroll on top
      double u2 = Math.max(200, bounds(d)[1] - bounds(d)[0]) / 70, sag = n(q, "sag", 0.3); double[] Th = { ax + s * len * 0.85, T[1] }, Ch = { ax + s * len * 1.0, B[1] + (T[1] - B[1]) * 0.55 }; double[] R0 = { hullX(d, s, ay - bh * 0.2, ax) - s * 24, ay - bh * 0.2 };
      double[] Cu = { R0[0] + (Th[0] - R0[0]) * 0.55, R0[1] + (Th[1] - R0[1]) * 0.55 + Math.abs(Th[0] - R0[0]) * sag * 0.5 };
      // the knee of the head is not a plate: it is many curved bars side by side, from the upper edge (rail side) to the outer cutwater, all meeting at the scroll
      int nbar = (int) Math.max(2, Math.min(10, n(q, "bars", 5)));
      for (int i = 0; i < nbar; i++) { double f = i == nbar - 1 ? 1 : 0.7 * i / Math.max(1, nbar - 2.0); double[] P0 = { R0[0] + (B[0] - R0[0]) * f, R0[1] + (B[1] - R0[1]) * f }, Cf = { Cu[0] + (Ch[0] - Cu[0]) * f, Cu[1] + (Ch[1] - Cu[1]) * f };
        if (i == nbar - 1) { pl.add(block(strip(B, Ch, Th, u2 * 2.2, u2 * 1.2), "knee", dark)); continue; }
        double[] E = bez(B, Ch, Th, 0.55 + 0.4 * i / Math.max(1, nbar - 2.0)); pl.add(block(strip(P0, Cf, E, u2 * 0.7, u2 * 0.55), "bar" + i, wood)); }
      int nr = (int) Math.max(1, Math.min(4, n(q, "rails", 3))); double rt3 = Math.max(2, n(q, "railT", u2 * 0.5)); double[][] ra = new double[nr][], re = new double[nr][], rc = new double[nr][];
      for (int k = 0; k < nr; k++) { double f = nr == 1 ? 0 : k / (nr - 1.0); double[] a = { hullX(d, s, ay - bh + k * bh * 1.1, ax) - s * 6, ay - bh * 1.1 + k * bh * 1.0 }; double[] e = bez(R0, Cu, Th, 0.95 - 0.2 * k); e[1] -= u2 * 0.25; ra[k] = a; re[k] = e;
        double[] c = { (a[0] + e[0]) / 2, (a[1] + e[1]) / 2 + Math.abs(e[0] - a[0]) * sag * 0.45 }; rc[k] = c; pl.add(block(strip(a, c, e, rt3 * 1.3, rt3 * 0.8), "rail" + k, gold)); }
      int nt = (int) Math.max(0, Math.min(6, n(q, "timbers", 3)));
      for (int i = 0; i < nt; i++) { double t = 0.12 + 0.62 * (i + 0.5) / nt; double[] top = bez(ra[0], rc[0], re[0], t), bt = bez(ra[nr - 1], rc[nr - 1], re[nr - 1], t); bt[1] += u2 * 0.5; { double[] sh = spritHeel(d), st = spritTip(d); double fx = (top[0] - sh[0]) / (st[0] - sh[0]); if (fx > 0 && fx < 1) top[1] = sh[1] + (st[1] - sh[1]) * fx + n(q, "sT", 8) * 0.3; else top[1] -= u2 * 0.3; }
        double[] mid = { top[0], (top[1] + bt[1]) / 2 }; pl.add(block(strip(top, mid, new double[] { top[0], bt[1] }, u2 * 1.1, u2 * 1.1), "timber" + i, wood)); }
      // the rails go on along the hull side as gilded wales, tapering and curling at the end
      double wl = n(q, "wale", Math.max(200, bounds(d)[1] - bounds(d)[0]) * 0.13);
      for (int k = 0; k < nr; k++) { double[] a = ra[k], e = { a[0] - s * wl, a[1] + wl * (0.07 + 0.01 * k) }, c = { (a[0] + e[0]) / 2, a[1] + wl * 0.01 }; pl.add(block(strip(a, c, e, rt3 * 1.2, rt3 * 0.6), "wale" + k, gold)); }
      // a stem cap: the hull face between the top and the foot of the head is covered, so the knee starts out of the hull without a step
      { List<Object> sc = new ArrayList<>(); int N = 8; for (int i = 0; i <= N; i++) { double yy = R0[1] + (B[1] - R0[1]) * i / N; sc.add(pt2(new double[] { hullX(d, s, yy, ax) + s * u2 * 0.35, yy })); } for (int i = N; i >= 0; i--) { double yy = R0[1] + (B[1] - R0[1]) * i / N; sc.add(pt2(new double[] { hullX(d, s, yy, ax) - s * u2 * 0.7, yy })); } pl.add(block(sc, "cap", dark)); }
      List<Object> cp = new ArrayList<>(); for (int i = 0; i < 12; i++) { double an = i * Math.PI / 6; cp.add(pt2(new double[] { Th[0] + Math.cos(an) * u2 * 0.55, Th[1] - u2 * 0.6 + Math.sin(an) * u2 * 0.55 })); } pl.add(block(cp, "seat", gold));
      if (b(q, "sprit")) { double[] h = spritHeel(d), e = spritTip(d), m = { (h[0] + e[0]) / 2, (h[1] + e[1]) / 2 }; double sT = Math.max(2, n(q, "sT", 8)); pl.add(block(strip(h, m, e, sT, sT * 0.45), "sprit", new double[] { 138, 98, 60 })); }
      return;
    }
    boolean fillOn = b(q, "fill"), frameOn = b(q, "frame"); double tipT = n(q, "tipT", 0), ftop = n(q, "ftop", 0.6);
    double u = Math.max(200, bounds(d)[1] - bounds(d)[0]) / 70, bandT = n(q, "bandT", u * 1.2), gap = n(q, "gap", u * 1.6), wo = frameOn ? bandT / 2 + gap : 0;
    if (fillOn) { List<Object> fp = new ArrayList<>(); double yt = frameOn ? ay + wo : ay - bh * ftop, bw = Math.max(0, tipT); double[] Tt = { T[0], T[1] + wo }, Tb = { T[0], T[1] + wo + bw }; fp.add(pt2(new double[] { hullX(d, s, yt, ax) - s * (frameOn ? 24 : 6), yt })); fp.add(pt2(Tt)); fp.add(pt2(Tb)); for (int i = 1; i <= 8; i++) fp.add(pt2(bez(Tb, C, B, i / 8.0))); fp.add(pt2(new double[] { B[0] - s * 6, B[1] })); pl.add(block(fp, "fill", wood)); }
    if (!frameOn) pl.add(block(strip(B, C, T, kt, kt * 0.5), "knee", dark));
    // the cheeks: two knees fitted against the hull and the knee of the head (the hawse holes come out between them)
    if (b(q, "cheeks")) for (int k = 0; k < 2; k++) {
      double cy = ay + kd * (k == 0 ? 0.35 : 0.65), tk = k == 0 ? 0.62 : 0.4; double[] e = bez(B, C, T, tk), a = { hullX(d, s, cy, ax - s * 20) - s * 4, cy }, m = { (a[0] + e[0]) / 2, (a[1] + e[1]) / 2 + 9 };
      pl.add(block(strip(a, m, e, kt * 0.62, kt * 0.5), "cheek" + k, wood)); }
    // the head rails, from the beakhead bulkhead forward to the figure seat; the head timbers stand between the upper cheek and the main rail
    int R = (int) Math.max(0, Math.min(3, n(q, "rails", 2))); if (frameOn) R = 0; double rt = Math.max(2, n(q, "railT", 5)); double[][] mainRail = null;
    if (frameOn) { // an open frame like La Couronne: wedge below, posts, a thick platform band, turned balusters and a handrail on top
      double hb = n(q, "hb", u * 2.1), rt2 = Math.max(2, n(q, "railT", u * 0.35)); double[] pa = { hullX(d, s, ay, ax) - s * 24, ay }, pe = { T[0] - s * 3, T[1] }, pm = { (pa[0] + pe[0]) / 2, (pa[1] + pe[1]) / 2 };
      int np = (int) Math.max(0, Math.min(10, n(q, "posts", 6))), nb2 = (int) Math.max(0, Math.min(14, n(q, "bal", 10)));
      for (int i = 0; i < np; i++) { double t = (i + 0.6) / (np + 0.2); double[] bx = { pa[0] + (pe[0] - pa[0]) * t, pa[1] + (pe[1] - pa[1]) * t }; double[] lo = { bx[0], bx[1] + bandT / 2 }, hi = { bx[0], bx[1] + wo + 1 }; pl.add(block(strip(lo, new double[] { bx[0], (lo[1] + hi[1]) / 2 }, hi, u * 0.7, u * 0.7), "post" + i, dark)); }
      pl.add(block(strip(pa, pm, pe, bandT, bandT * 0.8), "band", dark));
      double[] ha = { pa[0], pa[1] - hb }, he = { pe[0], pe[1] - hb }, hm = { pm[0], pm[1] - hb }; pl.add(block(strip(ha, hm, he, rt2, rt2 * 0.8), "handrail", gold));
      for (int i = 0; i < nb2; i++) { double t = (i + 0.5) / nb2; double[] lo = { pa[0] + (pe[0] - pa[0]) * t, pa[1] + (pe[1] - pa[1]) * t - bandT / 2 }, hi = { lo[0], lo[1] - hb + rt2 / 2 - bandT / 2 + 0 }; hi[1] = ha[1] + (he[1] - ha[1]) * t + rt2 / 2; double w = u * 0.95; List<Object> vp = new ArrayList<>(); double[] pr = { 0.45, 0.8, 0.4, 0.85, 0.45 };
        for (int k = 0; k < 5; k++) vp.add(pt2(new double[] { lo[0] - w * pr[k] / 2 * 1, lo[1] + (hi[1] - lo[1]) * k / 4.0 })); for (int k = 4; k >= 0; k--) vp.add(pt2(new double[] { lo[0] + w * pr[k] / 2, lo[1] + (hi[1] - lo[1]) * k / 4.0 })); pl.add(block(vp, "bal" + i, gold)); }
    }
    double hb = n(q, "hb", 0); int nb = (int) Math.max(0, Math.min(10, n(q, "bal", 0)));
    if (fillOn && hb > 0 && R > 0) { // a balustrade on the platform: rails follow the platform top, balusters stand between them
      double yt = ay - bh * ftop; double[] pa = { hullX(d, s, yt, ax) - s * 6, yt }, pe = { T[0] - s * 3, T[1] }; double[][] lines = new double[R][];
      for (int k = 0; k < R; k++) { double f = R == 1 ? 0 : k / (R - 1.0), o = hb * (1 - f); double[] a = { pa[0], pa[1] - o }, e = { pe[0], pe[1] - o }, c = { (a[0] + e[0]) / 2, (a[1] + e[1]) / 2 }; if (k == 0) mainRail = new double[][] { a, c, e }; pl.add(block(strip(a, c, e, rt * (k == 0 ? 1.4 : 1.0), rt * (k == 0 ? 1.0 : 0.8)), "rail" + k, gold)); lines[k] = new double[] { a[0], a[1], e[0], e[1] }; }
      if (R >= 2) for (int i = 1; i <= nb; i++) { double t = i / (nb + 1.0); double[] lo = { lines[R - 1][0] + (lines[R - 1][2] - lines[R - 1][0]) * t, lines[R - 1][1] + (lines[R - 1][3] - lines[R - 1][1]) * t }, hi = { lines[0][0] + (lines[0][2] - lines[0][0]) * t, lines[0][1] + (lines[0][3] - lines[0][1]) * t }, mid = { (lo[0] + hi[0]) / 2, (lo[1] + hi[1]) / 2 };
        pl.add(block(strip(lo, mid, hi, rt * 0.7, rt * 0.7), "bal" + i, gold)); }
    } else
    for (int k = 0; k < R; k++) {
      double f = R == 1 ? 0 : k / (R - 1.0), ry = ay - bh * (1 - 0.7 * f); double[] a = { hullX(d, s, ry, ax) - s * 6, ry }, e = { T[0] - s * (4 + 10 * f), T[1] + 4 + 14 * f * 0 + 10 * f };
      double[] c = { a[0] + s * len * 0.55, a[1] + (e[1] - a[1]) * (0.1 + 0.55 * (1 - curve)) }; if (k == 0) mainRail = new double[][] { a, c, e };
      pl.add(block(strip(a, c, e, rt * 1.3, rt), "rail" + k, gold)); }
    int nt = (int) Math.max(0, Math.min(8, n(q, "timbers", 4)));
    if (R > 0 && mainRail != null && nt > 0 && !fillOn) {
      double[] cu = null; double cyy = ay + kd * 0.35; double[] ua = { hullX(d, s, cyy, ax - s * 20) - s * 4, cyy }, ue = bez(B, C, T, 0.62), um = { (ua[0] + ue[0]) / 2, (ua[1] + ue[1]) / 2 + 9 };
      for (int i = 1; i <= nt; i++) { double t = i / (nt + 1.0); double[] bot = bez(ua, um, ue, Math.min(1, t * 0.95 + 0.05)), top = bez(mainRail[0], mainRail[1], mainRail[2], t * 0.95 + 0.04); double[] mid = { (bot[0] + top[0]) / 2 + s * 4, (bot[1] + top[1]) / 2 };
        pl.add(block(strip(bot, mid, top, rt * 0.8, rt * 0.6), "timber" + i, wood)); } }
    // the head grating: the working platform on top of the head, a thin deck under the main rail
    if (b(q, "grate") && R > 0 && mainRail != null && !fillOn) { double[] a = { mainRail[0][0], mainRail[0][1] + rt * 1.6 }, c = { mainRail[1][0], mainRail[1][1] + rt * 1.6 }, e = { mainRail[2][0] - s * 4, mainRail[2][1] + rt * 1.6 }; pl.add(block(strip(a, c, e, 4, 3), "grate", wood)); }
    // the beakhead bulkhead: the vertical face where the head meets the forecastle
    if (b(q, "bulk")) { List<Object> bp = new ArrayList<>(); double y0 = ay - bh, y1 = ay + kd * 0.35, x0 = hullX(d, s, y0, ax), x1 = hullX(d, s, y1, ax); bp.add(pt2(new double[] { x0 - s * 6, y0 })); bp.add(pt2(new double[] { x0 + s * 5, y0 + 2 })); bp.add(pt2(new double[] { x1 + s * 5, y1 })); bp.add(pt2(new double[] { x1 - s * 6, y1 })); pl.add(block(bp, "bulk", wood)); }
    // the figure seat: the small bracket at the tip where a figurehead sits
    if (b(q, "seat")) { double[] t0 = T; List<Object> sp = new ArrayList<>(); sp.add(pt2(new double[] { t0[0] - s * 10, t0[1] - 5 })); sp.add(pt2(new double[] { t0[0] + s * 6, t0[1] - 7 })); sp.add(pt2(new double[] { t0[0] + s * 6, t0[1] + 7 })); sp.add(pt2(new double[] { t0[0] - s * 10, t0[1] + 9 })); pl.add(block(sp, "seat", gold)); }
    // the bowsprit: a round spar, thick at the heel, tapering to the tip, rising at its steeve angle
    if (b(q, "sprit")) { double[] h = spritHeel(d), e = spritTip(d), m = { (h[0] + e[0]) / 2, (h[1] + e[1]) / 2 }; double sT = Math.max(2, n(q, "sT", 8)); pl.add(block(strip(h, m, e, sT, sT * 0.45), "sprit", new double[] { 138, 98, 60 })); }
  }
  public static void make(Map<String, Object> d) { d.put("beak", defaults(d, sgn(d))); build(d); }
  public static void remove(Map<String, Object> d) { d.remove("beak"); build(d); }
}
