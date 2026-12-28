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
    m.put("bh", (double) Math.round(L * 0.04)); m.put("bulk", true); m.put("sprit", true); m.put("sang", 24.0); m.put("slen", (double) Math.round(L * 0.2)); m.put("sT", 8.0); m.put("sheel", (double) Math.round(L * 0.05)); return m;
  }
  static double[] bounds(Map<String, Object> d) { double a = 1e9, c = -1e9; for (Object o : L(d.get("blocks"))) for (double[] q : pts(O(o).get("pts"))) { a = Math.min(a, q[0]); c = Math.max(c, q[0]); } return new double[] { a, c }; }
  /** a tapered strip along a quadratic curve a -> c -> e, as a polygon */
  static List<Object> strip(double[] a, double[] c, double[] e, double w0, double w1) {
    int N = 14; double[][] L = new double[N + 1][], R = new double[N + 1][];
    for (int i = 0; i <= N; i++) { double t = i / (double) N, u = 1 - t; double x = u * u * a[0] + 2 * u * t * c[0] + t * t * e[0], y = u * u * a[1] + 2 * u * t * c[1] + t * t * e[1]; double dx = 2 * u * (c[0] - a[0]) + 2 * t * (e[0] - c[0]), dy = 2 * u * (c[1] - a[1]) + 2 * t * (e[1] - c[1]); double k = Math.hypot(dx, dy); if (k < 1e-9) k = 1; double nx = -dy / k, ny = dx / k, w = (w0 + (w1 - w0) * t) / 2; L[i] = new double[] { x + nx * w, y + ny * w }; R[i] = new double[] { x - nx * w, y - ny * w }; }
    List<Object> out = new ArrayList<>(); for (int i = 0; i <= N; i++) out.add(pt2(L[i])); for (int i = N; i >= 0; i--) out.add(pt2(R[i])); return out;
  }
  static List<Object> pt2(double[] q) { List<Object> l = new ArrayList<>(); l.add((double) Math.round(q[0] * 10) / 10.0); l.add((double) Math.round(q[1] * 10) / 10.0); return l; }
  static Map<String, Object> block(List<Object> pts, String part, double[] tint) {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("pts", pts); m.put("mat", "oak"); m.put("st", true); m.put("gen", TAG); m.put("gp", part); if (tint != null) { List<Object> t = new ArrayList<>(); for (double v : tint) t.add(v); m.put("tint", t); } return m;
  }
  public static double[] tip(Map<String, Object> d) { Map<String, Object> q = p(d); double s = sgn(d); return new double[] { n(q, "ax", 0) + s * n(q, "len", 100), n(q, "ay", 0) - n(q, "rise", 30) }; }
  public static double[] spritTip(Map<String, Object> d) { Map<String, Object> q = p(d); double s = sgn(d), a = Math.toRadians(n(q, "sang", 26)); double[] h = spritHeel(d); return new double[] { h[0] + s * Math.cos(a) * n(q, "slen", 200), h[1] - Math.sin(a) * n(q, "slen", 200) }; }
  public static double[] spritHeel(Map<String, Object> d) { Map<String, Object> q = p(d); double s = sgn(d); return new double[] { n(q, "ax", 0) - s * n(q, "sheel", 50), n(q, "ay", 0) - n(q, "bh", 36) * 0.55 }; }
  /** remove the generated blocks and make them again from d["beak"]; the blocks are kept at the end of the list */
  public static void build(Map<String, Object> d) {
    List<Object> bl = L(d, "blocks", true); bl.removeIf(o -> TAG.equals(O(o).get("gen"))); if (!has(d)) return;
    Map<String, Object> q = p(d); double s = sgn(d), ax = n(q, "ax", 0), ay = n(q, "ay", 0), len = Math.max(20, n(q, "len", 100)), rise = n(q, "rise", 30), bh = Math.max(10, n(q, "bh", 36)), curve = n(q, "curve", 0.5);
    double[] T = tip(d); double sx = stemX(d, s, ay + n(q, "kneeDrop", 90)); if (Double.isNaN(sx)) sx = ax - s * 30;
    double[] wood = { 120, 84, 52 }, dark = { 92, 62, 38 };
    // knee of the head (the cutwater): from the stem low down, forward and up to the figurehead point
    double[] B = { sx - s * 3, ay + n(q, "kneeDrop", 90) }, C = { B[0] + s * (T[0] - B[0]) * s * (0.5 + 0.3 * curve), B[1] + (T[1] - B[1]) * (0.5 - 0.4 * curve) };
    bl.add(block(strip(B, C, T, n(q, "kneeT", 14), n(q, "kneeT", 14) * 0.55), "knee", wood));
    // head rails: from the beakhead bulkhead forward and up to the knee near the tip, the lowest first
    int R = (int) Math.max(0, Math.min(3, n(q, "rails", 2))); double rt = Math.max(2, n(q, "railT", 5));
    for (int k = 0; k < R; k++) { double f = R == 1 ? 0.5 : k / (R - 1.0); double ry = ay - bh * (0.15 + 0.85 * (1 - f)); double rsx = stemX(d, s, ry); double[] a = { (Double.isNaN(rsx) ? ax : rsx) - s * 6, ry }, e = { T[0] - s * (6 + 10 * (R - 1 - k)), T[1] + 6 + 12 * (R - 1 - k) * 0 + (R - 1 - k) * 5 }; double[] c = { a[0] + s * len * 0.6, a[1] + (e[1] - a[1]) * (0.15 + 0.5 * (1 - curve)) }; bl.add(block(strip(a, c, e, rt * 1.3, rt), "rail" + k, dark)); }
    // the beakhead bulkhead: the vertical face where the head meets the forecastle
    if (b(q, "bulk")) { List<Object> bp = new ArrayList<>(); double y0 = ay - bh, y1 = ay + n(q, "kneeDrop", 90) * 0.4, x0 = stemX(d, s, y0), x1 = stemX(d, s, y1); if (Double.isNaN(x0)) x0 = ax; if (Double.isNaN(x1)) x1 = ax; bp.add(pt2(new double[] { x0 - s * 6, y0 })); bp.add(pt2(new double[] { x0 + s * 4, y0 + 2 })); bp.add(pt2(new double[] { x1 + s * 4, y1 })); bp.add(pt2(new double[] { x1 - s * 6, y1 })); bl.add(block(bp, "bulk", wood)); }
    // the bowsprit: a round spar, thick at the heel, tapering to the tip, rising at its steeve angle
    if (b(q, "sprit")) { double[] h = spritHeel(d), e = spritTip(d), m = { (h[0] + e[0]) / 2, (h[1] + e[1]) / 2 }; double sT = Math.max(2, n(q, "sT", 8)); bl.add(block(strip(h, m, e, sT, sT * 0.45), "sprit", new double[] { 138, 98, 60 })); }
  }
  public static void make(Map<String, Object> d) { d.put("beak", defaults(d, sgn(d))); build(d); }
  public static void remove(Map<String, Object> d) { d.remove("beak"); build(d); }
}
