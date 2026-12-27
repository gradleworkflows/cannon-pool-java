package cp.yard;

import static cp.yard.Js.*;
import cp.*;
import java.util.*;

/** The stations (the body plan of a lines drawing): cross-sections of the ship at chosen places along its length. Each station is { x, castle, prof: [[y, half-breadth], ...] } (top to bottom, the ship is the same on both sides). The last stations at the stern can be marked as the CASTLE: the hanging structure of the sterncastle is then one shape of its own and not extra blocks laid over the hull. With no stations stored the shipyard keeps lofting the hull from the end view and the taper curve, as before. */
public final class Stations {
  private Stations() {}
  public static final int MAX = 24, PROF = 6;
  public static List<Object> list(YardBase y) { return y.d.get("stations") instanceof List ? Js.L(y.d.get("stations")) : null; }
  public static boolean has(YardBase y) { List<Object> l = list(y); return l != null && l.size() >= 2; }
  /** the stations sorted by x as plain arrays: { x, castle(0/1), then the profile y0,hw0,y1,hw1,... } */
  public static List<double[]> read(YardBase y) {
    List<double[]> r = new ArrayList<>(); List<Object> l = list(y); if (l == null) return r;
    for (Object o : l) { Map<String, Object> m = O(o); List<Object> p = m.get("prof") instanceof List ? Js.L(m.get("prof")) : new ArrayList<>(); if (p.size() < 2) continue;
      double[] a = new double[2 + 2 * p.size()]; a[0] = n(m, "x", 0); a[1] = Boolean.TRUE.equals(m.get("castle")) || n(m, "castle", 0) > 0 ? 1 : 0; for (int i = 0; i < p.size(); i++) { double[] q = Js.pt(p.get(i)); a[2 + 2 * i] = q[0]; a[3 + 2 * i] = q[1]; } r.add(a); }
    r.sort((u, v) -> Double.compare(u[0], v[0])); return r;
  }
  /** half-breadth of one station's section at height yy (the profile is held at its ends above and below) */
  static double halfOf(double[] s, double yy) {
    int np = (s.length - 2) / 2; if (np == 0) return 0; double y0 = s[2], y1 = s[2 + 2 * (np - 1)]; boolean up = y0 <= y1;       // top to bottom = y growing
    for (int i = 0; i + 1 < np; i++) { double ya = s[2 + 2 * i], yb = s[2 + 2 * (i + 1)], ha = s[3 + 2 * i], hb = s[3 + 2 * (i + 1)]; double lo = Math.min(ya, yb), hi = Math.max(ya, yb); if (yy >= lo && yy <= hi) return hi - lo < 1e-9 ? ha : ha + (hb - ha) * (yy - ya) / (yb - ya); }
    return yy < Math.min(y0, y1) ? (up ? s[3] : s[3 + 2 * (np - 1)]) : (up ? s[3 + 2 * (np - 1)] : s[3]);
  }
  /** half the beam at (x, yy) from the stations, linear between the two nearest; the last (castle) stations only count where the hull stations end */
  public static double halfAt(List<double[]> st, double x, double yy) {
    if (st.isEmpty()) return 0; if (x <= st.get(0)[0]) return halfOf(st.get(0), yy); if (x >= st.get(st.size() - 1)[0]) return halfOf(st.get(st.size() - 1), yy);
    for (int i = 0; i + 1 < st.size(); i++) { double[] a = st.get(i), b = st.get(i + 1); if (x >= a[0] && x <= b[0]) { double t = b[0] - a[0] < 1e-9 ? 0 : (x - a[0]) / (b[0] - a[0]); double ha = halfOf(a, yy), hb = halfOf(b, yy); return ha + (hb - ha) * t; } }
    return halfOf(st.get(st.size() - 1), yy);
  }
  /** make n stations evenly along the hull from what the shipyard has now (the end view times the taper); the last `castle` of them (toward the stern) are marked as the castle. Returns the list stored in the design. */
  public static List<Object> generate(YardTools y, int n, int castle) {
    n = Math.max(2, Math.min(MAX, n)); castle = Math.max(0, Math.min(n - 1, castle)); double[] bx = y.hullBox(); List<Object> out = new ArrayList<>(); if (bx == null) return out;
    double[][] hs = y.hullStations(); boolean sternLeft = y.td.fwdSign() > 0;
    for (int i = 0; i < n; i++) { double x = Math.round(bx[0] + (bx[1] - bx[0]) * i / (n - 1.0));
      double[] q = hs.length == 0 ? new double[] { x, bx[2], bx[3] } : nearest(hs, x); double top = q[1], bot = q[2]; int fromStern = sternLeft ? i : n - 1 - i;
      Map<String, Object> m = new LinkedHashMap<>(); m.put("x", x); if (fromStern < castle) m.put("castle", Boolean.TRUE);
      List<Object> p = new ArrayList<>(); for (int k = 0; k < PROF; k++) { double yy = top + (bot - top) * k / (PROF - 1.0); p.add(Js.pt(Math.round(yy), Math.round(y.stationHalf(false, x, yy)))); }
      m.put("prof", p); out.add(m); }
    y.d.put("stations", out); return out;
  }
  static double[] nearest(double[][] hs, double x) { double[] s0 = hs[0]; for (double[] q : hs) if (Math.abs(q[0] - x) < Math.abs(s0[0] - x)) s0 = q; return s0; }
}
