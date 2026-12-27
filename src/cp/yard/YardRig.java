package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import com.badlogic.gdx.utils.JsonReader;
import java.util.*;
import java.util.function.*;

/** Rigging in the shipyard: masts, bowsprit rigs, independent sails, the sail shape editor, ropes and their tension (js: sails.js 707-890, dock.js 77-280, 431-497). */
public abstract class YardRig extends YardPanel {
  public static final double MAST_MIN = 50, CORNER_TOL = Rig.CORNER_TOL, TN_OFF = 16, TN_MAX = Rig.TN_MAX, XT_WF = Rig.XT_WF, ROPE_T = Sails.ROPE_T, LOAD_K = Sails.LOAD_K;
  public static final int CUST_MAX = 12, CUST_MIN = 3, XT_MAX = 3;
  public static final String[] RIG_LIST = { "square", "lateen", "gaff", "sprit", "jib", "staysail", "jibsail", "sprittop" };
  public static final String[] CUST_LIST = { "trap", "gaff", "tri", "stay", "strip", "lateen", "lug", "rect", "junk" };
  public static final String[] SEDIT_NAMES = { "OFF", "MOVE", "ADD", "DELETE", "SPARS", "RING" };

  public static String rigName(String r) {
    switch (r) {
      case "square": return "Square rig"; case "lateen": return "Lateen"; case "gaff": return "Gaff sail"; case "sprit": return "Bowsprit (no sail)"; case "staysail": return "Staysail (ropes only)";
      case "jibsail": return "Jib (rope to mast + bowsprit)"; case "sprittop": return "Sprit topsail (mast on the bowsprit)"; case "jib": return "Bowsprit + gaff sail"; default: return r;
    }
  }
  public static String custName(String k) {
    switch (k) {
      case "trap": return "Square sail (roach)"; case "gaff": return "Four-sided gaff"; case "tri": return "Triangle (Bermudan)"; case "stay": return "Staysail triangle"; case "strip": return "Ringtail strip";
      case "lateen": return "Lateen triangle"; case "lug": return "Lug sail"; case "rect": return "Rectangle"; default: return "Junk (Chinese, battened)";
    }
  }
  /** what a preset is made of: its corners clockwise from the top left (u across, -1..1, w down, 0..1), the edge bulges (+ outward, - hollow: the roach), the spars (corner numbers or free points),
   *  where the mast stands across it (mu) and how wide it is as a share of the mast's height (the width the corners' 2 units stand for) */
  static final class Pre { final double mu, wt; final double[][] v; final double[] k; final double[][][] sp; Pre(double mu, double wt, double[][] v, double[] k, double[][][] sp) { this.mu = mu; this.wt = wt; this.v = v; this.k = k; this.sp = sp; } }
  static double[][] P(double... a) { double[][] r = new double[a.length / 2][]; for (int i = 0; i < r.length; i++) r[i] = new double[] { a[2 * i], a[2 * i + 1] }; return r; }
  static final java.util.HashMap<String, Pre> PRE = new java.util.HashMap<>();
  static {
    // 1. the square sail: a trapezoid wider than it is tall, narrower at the head yard than at the foot, the foot arched up (the roach); the yard runs well past the head corners (the yardarms)
    PRE.put("trap", new Pre(0, 1.05, P(-0.78, 0, 0.78, 0, 1, 1, -1, 1), new double[] { 0, 0.012, -0.05, 0.012 }, new double[][][] { { { -1.0, 0 }, { 1.0, 0 } } }));
    // 2. the four-sided gaff sail: a straight front edge on the mast, the gaff behind the mast (its jaws at the mast, rising about 40 degrees), the boom running past the clew, a roached leech
    PRE.put("gaff", new Pre(1, 0.62, P(-0.46, 0, 1, 0.3, 1, 1, -1, 1), new double[] { 0, 0, 0, 0.05 }, new double[][][] { { { 1.0, 0.31 }, { -0.58, -0.03 } }, { { 1.0, 1.0 }, { -1.2, 1.0 } } }));
    // 3. the triangle (Bermudan / leg-of-mutton): the front edge up the mast, the boom running past the clew, a convex leech
    PRE.put("tri", new Pre(1, 0.55, P(1, 0, 1, 1, -1, 1), new double[] { 0, 0, 0.05 }, new double[][][] { { { 1.0, 1.0 }, { -1.2, 1.0 } } }));
    // 3b. the staysail: no boom, no spar: the front edge is clipped to the stay (it slopes down forward), the foot is loose and rises towards the mast
    PRE.put("stay", new Pre(-1, 0.55, P(-1, 0, 1, 1, -1, 0.86), new double[] { -0.02, 0.0, 0 }, null));
    // 4. the ringtail: a tall narrow strip; it belongs beside the outer edge of a spanker (see the note in the panel), its head and foot on extensions of the gaff and the boom
    PRE.put("strip", new Pre(1, 0.18, P(-1, 0, 1, 0, 1, 1, -0.9, 1), new double[] { 0, 0, 0, 0 }, new double[][][] { { { 1.1, 0 }, { -1.15, -0.02 } }, { { 1.1, 1.0 }, { -1.05, 1.0 } } }));
    // 5. the lateen: the yard crosses the mast about a third of the way up from its lower (fore) end; the sail hangs loose-footed (no boom, the foot sags up) between the tack forward and the clew aft; the leech slants inward under the peak
    PRE.put("lateen", new Pre(0, 0.95, P(-0.95, 0, 0.55, 1, -0.72, 0.97), new double[] { 0, -0.05, 0.03 }, new double[][][] { { { 0.64, 1.06 }, { -1.08, -0.1 } } }));
    // 6. the lug: a steep yard (about 35 degrees) crossing the mast off-centre, about a fifth of the cloth forward of the mast with the luff hanging free and the tack down ahead of it, no boom, a hollow foot
    PRE.put("lug", new Pre(0.2, 0.7, P(-1, 0, 0.5, 0.42, 0.46, 1, -0.9, 1), new double[] { 0, 0, -0.04, 0.04 }, new double[][][] { { { 0.64, 0.46 }, { -1.1, -0.04 } } }));
    // the junk: a lug-style trapezoid, the head yard angled up towards the stern, the leech curved out like a fan, the battens fanning, the mast about 15% back from the front edge
    { double[][][] sp = new double[6][][]; for (int i = 0; i < 6; i++) { double t = i / 5.0; sp[i] = new double[][] { { 1.0, 0.14 + 0.86 * t * (i == 5 ? 0 : 1) + (i == 5 ? 0.86 : 0) }, { -1.1, i == 5 ? 1.0 : t } }; }
      sp[0] = new double[][] { { 1.0, 0.14 }, { -1.1, 0 } }; PRE.put("junk", new Pre(0.7, 0.7, P(-1.05, 0, 0.95, 0.14, 0.95, 1, -1.1, 1), new double[] { 0, 0.01, -0.02, 0.07 }, sp)); }
    PRE.put("rect", new Pre(0, 0.6, P(-1, 0, 1, 0, 1, 1, -1, 1), new double[] { -0.03, 0.02, 0.02, 0 }, null));
  }
  /** where the mast stands across a sail's frame, and how wide that frame is as a share of the mast's height (see Sails.sailFrame) */
  static double frameMastU(String rig) { return rig.equals("lateen") ? 0.22 : rig.equals("gaff") ? 1 : 0; }
  static double frameW(String rig) { return rig.equals("lateen") ? 0.95 : rig.equals("gaff") ? 0.62 : 0.6; }
  /** a preset sail shape as a fresh tree, as the given rig frames it */
  public static Map<String, Object> custPreset(String k, String rig) { return O(Js.parse(custPresetJson(k, rig))); }
  public static String custPresetJson(String k, String rig) {
    Pre p = PRE.get(k); if (p == null) p = PRE.get("rect");
    double sc = p.wt / frameW(rig), mr = frameMastU(rig); StringBuilder sb = new StringBuilder("{\"v\":[");
    for (int i = 0; i < p.v.length; i++) sb.append(i > 0 ? "," : "").append('[').append(num(mr + (p.v[i][0] - p.mu) * sc)).append(',').append(num(p.v[i][1])).append(']');
    sb.append("],\"k\":["); for (int i = 0; i < p.k.length; i++) sb.append(i > 0 ? "," : "").append(num(p.k[i] == 0 ? 0.004 : p.k[i])); sb.append(']');
    if (p.sp != null) { sb.append(",\"sp\":["); for (int i = 0; i < p.sp.length; i++) { double[][] e = p.sp[i]; sb.append(i > 0 ? "," : "").append("[[").append(num(mr + (e[0][0] - p.mu) * sc)).append(',').append(num(e[0][1])).append("],[").append(num(mr + (e[1][0] - p.mu) * sc)).append(',').append(num(e[1][1])).append("]]"); } sb.append(']'); }
    return sb.append('}').toString();
  }
  static String num(double d) { return String.format(java.util.Locale.ROOT, "%.4f", d); }

  // ---- which tool owns which rig
  static final String[] R_MAST = { "square", "lateen", "gaff" }, R_SPRIT = { "sprit", "jib", "sprittop" }, R_AIR = { "staysail", "jibsail" };
  public static String[] rigsOf(String tool) { return tool.equals("mast") ? R_MAST : tool.equals("sprit") ? R_SPRIT : tool.equals("air") ? R_AIR : null; }
  @Override public boolean isRigTool(String t) { return rigsOf(t) != null; }
  static boolean in(String[] a, String s) { for (String x : a) if (x.equals(s)) return true; return false; }
  public boolean catOk(Map<String, Object> k, String t) { return k != null && rigsOf(t) != null && in(rigsOf(t), s(k, "rig", "square")); }
  public String groupOf(Map<String, Object> k) { String r = s(k, "rig", "square"); return in(R_MAST, r) ? "mast" : in(R_SPRIT, r) ? "sprit" : "air"; }
  public String newRig = "square", newSpec = "sprit", newAir = "staysail", ropeType = "line"; public boolean ropeDraw = false; public double ratW = 12;
  public String newOf(String t) { String v = t.equals("mast") ? newRig : t.equals("sprit") ? newSpec : newAir; return in(rigsOf(t), v) ? v : rigsOf(t)[0]; }

  static boolean ropeSailR(String r) { return r.equals("staysail") || r.equals("jibsail"); }
  static boolean fixedR(String r) { return r.equals("sprit") || r.equals("staysail") || r.equals("jibsail") || r.equals("sprittop") || r.equals("jib"); }
  static boolean sparR(String r) { return r.equals("sprit") || r.equals("jib"); }
  static boolean specialR(String r) { return !(r.equals("square") || r.equals("lateen") || r.equals("gaff")); }
  static String rg(Map<String, Object> k) { return s(k, "rig", "square"); }
  static boolean isRopeSail(Map<String, Object> k) { return ropeSailR(rg(k)); }
  static boolean isFixed(Map<String, Object> k) { return fixedR(rg(k)); }
  static boolean isSpar(Map<String, Object> k) { return sparR(rg(k)); }
  static boolean mastOk(Map<String, Object> k) { return !isRopeSail(k) && !isFixed(k); }

  // ---- tree access
  public final List<Object> masts() { return L(d, "masts", true); }
  public final Map<String, Object> mast(int i) { return item("masts", i); }
  public static Mast tm(Map<String, Object> k) { return Mast.from(new JsonReader().parse(Js.str(k))); }
  Sails.Shape shp(Map<String, Object> k) { return Sails.mastShape(tm(k), 1, 0, null, false); }
  double[] tip(Map<String, Object> k) { return Sails.mastTip(tm(k), 1); }
  public static double mastMaxH(Map<String, Object> k) { return Math.max(MAST_MIN, Math.floor((n(k, "y", 0) + limY) / 5) * 5); }
  public static double pw(Map<String, Object> k) { double v = n(k, "pw", 0); return v != 0 ? v : 7; }
  Rig.RopeInfo ri() { return Rig.ropeInfo(td.blocks, td.masts, td.ropes, 1); }
  Rig.RopeInfo riFresh() { sync(); return ri(); }
  static double[] rEnd(Map<String, Object> r, int e) { return Js.pt(r.get(e == 0 ? "a" : "b")); }
  static void setEnd(Map<String, Object> r, int e, double x, double y) { r.put(e == 0 ? "a" : "b", Js.pt(x, y)); }
  static double[] rnd(double[] p) { return new double[] { Math.round(p[0]), Math.round(p[1]) }; }
  static boolean same(List<double[][]> a, List<double[][]> b) { return a.size() == b.size() && Arrays.deepEquals(a.toArray(), b.toArray()); }
  static boolean tiedMast(Rig.Cls c, int mi) { return (c.t.equals("pole") || c.t.equals("sail")) && c.mi == mi; }

  /** rope ends tied to a mast (pole or sail): {ropeIndex, 0=a / 1=b} */
  public ArrayList<double[]> mastEnds(int mi) {
    ArrayList<double[]> ends = new ArrayList<>(); if (mast(mi) == null) return ends; Rig.RopeInfo info = riFresh();
    for (int i = 0; i < info.ropes.size(); i++) { Rig.IRope o = info.ropes.get(i); if (tiedMast(o.ca, mi)) ends.add(new double[] { i, 0 }); if (tiedMast(o.cb, mi)) ends.add(new double[] { i, 1 }); }
    return ends;
  }
  public void clearMastRopes(int mi) {
    Rig.RopeInfo info = riFresh(); List<Object> ropes = list("ropes"), keep = new ArrayList<>();
    for (int i = 0; i < ropes.size(); i++) { Rig.IRope o = i < info.ropes.size() ? info.ropes.get(i) : null; if (o != null && (tiedMast(o.ca, mi) || tiedMast(o.cb, mi))) continue; keep.add(ropes.get(i)); }
    d.put("ropes", keep);
  }
  public void dropMast(int mi) { clearMastRopes(mi); masts().remove(mi); }

  // ---- moving and resizing a mast carries the rope ends tied to it
  public void moveMast(int i, double x, double y, ArrayList<double[]> ends0) {
    Map<String, Object> k = mast(i); ArrayList<double[]> ends = ends0 != null ? ends0 : mastEnds(i); double dx = x - n(k, "x", 0), dy = y - n(k, "y", 0);
    for (double[] e : ends) { Map<String, Object> r = item("ropes", (int) e[0]); if (r == null) continue; double[] p = rEnd(r, (int) e[1]); setEnd(r, (int) e[1], p[0] + dx, p[1] + dy); }
    k.put("x", x); k.put("y", y);
  }
  public void setMastH(int i, double h, ArrayList<double[]> ends0) {
    Map<String, Object> k = mast(i); h = clamp(Math.round(h), MAST_MIN, mastMaxH(k)); double h0 = n(k, "h", 100); if (h == h0) return;
    ArrayList<double[]> ends = ends0 != null ? ends0 : mastEnds(i); double r = h / h0, kx = n(k, "x", 0), ky = n(k, "y", 0);
    for (double[] e : ends) { Map<String, Object> rp = item("ropes", (int) e[0]); if (rp == null) continue; double[] p = rEnd(rp, (int) e[1]); setEnd(rp, (int) e[1], Math.round(kx + (p[0] - kx) * r), Math.round(ky + (p[1] - ky) * r)); }
    k.put("h", h);
  }

  /** change a mast / sail without wrecking the lines around it: only rope ends tied to THIS sail's canvas move */
  public void retargetSails(int mi, Consumer<Map<String, Object>> mutate) {
    Map<String, Object> k0 = mast(mi); List<Object> ropes = list("ropes"); Rig.RopeInfo info = riFresh(); Sails.Shape old = shp(k0);
    ArrayList<Object[]> owned = new ArrayList<>();
    for (int ri = 0; ri < ropes.size() && ri < info.ropes.size(); ri++) for (int e = 0; e < 2; e++) { Rig.Cls cl = e == 0 ? info.ropes.get(ri).ca : info.ropes.get(ri).cb; if (cl.t.equals("sail") && cl.mi == mi) owned.add(new Object[] { ri, e, rEnd(O(ropes.get(ri)), e) }); }
    mutate.accept(k0);
    Sails.Shape nw = shp(mast(mi)); ArrayList<double[]> all = new ArrayList<>();           // {x, y, sailIndex, cornerIndex}
    for (int si = 0; si < nw.corners.size(); si++) for (int ci = 0; ci < nw.corners.get(si).length; ci++) all.add(new double[] { nw.corners.get(si)[ci][0], nw.corners.get(si)[ci][1], si, ci });
    HashSet<Integer> drop = new HashSet<>();
    for (Object[] o : owned) {
      int ri = (Integer) o[0], e = (Integer) o[1]; double[] p = (double[]) o[2];
      if (all.isEmpty()) { drop.add(ri); continue; }
      int fs = -1, fc = -1; for (int si = 0; si < old.corners.size(); si++) for (int ci = 0; ci < old.corners.get(si).length; ci++) { double[] q = old.corners.get(si)[ci]; if (Math.hypot(q[0] - p[0], q[1] - p[1]) <= CORNER_TOL + 2) { fs = si; fc = ci; } }
      double[] best = null; double bd = 1e9;
      for (double[] c : all) { double dd = Math.hypot(c[0] - p[0], c[1] - p[1]) - (fs == (int) c[2] && fc == (int) c[3] ? 1e6 : 0); if (dd < bd) { bd = dd; best = c; } }
      setEnd(O(ropes.get(ri)), e, Math.round(best[0]), Math.round(best[1]));
    }
    ArrayList<Object> keep = new ArrayList<>(); HashSet<String> seen = new HashSet<>();
    for (int ri = 0; ri < ropes.size(); ri++) {
      if (drop.contains(ri)) continue; Map<String, Object> r = O(ropes.get(ri)); double[] a = rEnd(r, 0), b = rEnd(r, 1); if (Math.hypot(a[0] - b[0], a[1] - b[1]) <= 8) continue;
      String as = a[0] + "," + a[1], bs = b[0] + "," + b[1], key = as.compareTo(bs) < 0 ? as + "|" + bs : bs + "|" + as; if (!seen.add(key)) continue; keep.add(r);
    }
    d.put("ropes", keep);
  }

  // ---- rope helpers
  Map<String, Object> newRope(double[] a, double[] b) { LinkedHashMap<String, Object> r = new LinkedHashMap<>(); r.put("a", Js.pt(a[0], a[1])); r.put("b", Js.pt(b[0], b[1])); return r; }
  void addR(double[] a, double[] b) { if (a != null && b != null && list("ropes").size() < MAX_ROPES && Math.hypot(a[0] - b[0], a[1] - b[1]) > 12) list("ropes").add(newRope(a, b)); }
  double[] anchor(double x0, double dir, double s0) { for (double s = s0; s >= 10; s -= 6) { double x = Math.round(x0 + dir * s); double[] t = topAt(x); if (t != null) return new double[] { x, Math.round(t[0]) }; } return null; }
  static double rgFor(double area) { double Fl = LOAD_K * (area / 1000) * 1.2; return clamp(Math.ceil(Math.sqrt(1.2 * Fl / (0.5 * ROPE_T)) * 4) / 4, 1, 6); }

  /** nearest bowsprit to a point */
  public static final class Near { public int j; public double[] r; }
  public Near sparNear(double x, double y, int skip) {
    Near best = null;
    for (int j = 0; j < masts().size(); j++) { Map<String, Object> m2 = mast(j); if (j == skip || !isSpar(m2)) continue; double[] r = distSeg(x, y, new double[] { n(m2, "x", 0), n(m2, "y", 0) }, tip(m2)); if (best == null || r[0] < best.r[0]) { best = new Near(); best.j = j; best.r = r; } }
    return best;
  }
  void clearByCorners(Map<String, Object> k) {
    ArrayList<double[]> cs = new ArrayList<>(); for (double[][] c : shp(k).corners) for (double[] p : c) cs.add(p);
    ArrayList<Object> keep = new ArrayList<>();
    for (Object o : list("ropes")) { Map<String, Object> r = O(o); double[] a = rEnd(r, 0), b = rEnd(r, 1); boolean on = false; for (double[] p : cs) if (Math.hypot(p[0] - a[0], p[1] - a[1]) <= 2.5 || Math.hypot(p[0] - b[0], p[1] - b[1]) <= 2.5) on = true; if (!on) keep.add(o); }
    d.put("ropes", keep);
  }
  void autoRigJib(int mi) {
    Map<String, Object> k = mast(mi); Sails.Shape sh = shp(k); double[] tk = sh.corners.get(0)[0], cl = sh.corners.get(0)[1];
    int bm = -1; double bx = -1e9;
    for (int j = 0; j < masts().size(); j++) { Map<String, Object> m2 = mast(j); if (j != mi && !isFixed(m2) && n(m2, "x", 0) > bx) { bx = n(m2, "x", 0); bm = j; } }
    if (bm >= 0) { Map<String, Object> m2 = mast(bm); m2.put("rg", Math.max(n(m2, "rg", 1), rgFor(Sails.sailArea(tm(m2)) + Sails.sailArea(tm(k))))); }
    int sp = -1; double sd = 1e9;
    for (int j = 0; j < masts().size(); j++) { Map<String, Object> m2 = mast(j); if (j != mi && (rg(m2).equals("sprit") || rg(m2).equals("jib"))) { double[] r = distSeg(tk[0], tk[1], new double[] { n(m2, "x", 0), n(m2, "y", 0) }, tip(m2)); if (r[0] < sd) { sd = r[0]; sp = j; } } }
    double[][] pts = { tk, cl }; double[] sgns = { 1, -1 };
    for (int q = 0; q < 2; q++) {
      double[] pt = pts[q]; double sgn = sgns[q]; double[] p0 = rnd(pt);
      if (sp >= 0) {
        Map<String, Object> m2 = mast(sp); double[] tp = tip(m2); double mh = n(m2, "h", 100), mx = n(m2, "x", 0), my = n(m2, "y", 0), ax0 = (tp[0] - mx) / mh, ax1 = (tp[1] - my) / mh, s0 = (pt[0] - mx) * ax0 + (pt[1] - my) * ax1;
        for (double sg : new double[] { sgn, -sgn }) {
          double s2 = clamp(s0 + sg * 18, 14, mh - 4); double[] qq = { Math.round(mx + ax0 * s2), Math.round(my + ax1 * s2) };
          if (Math.hypot(qq[0] - p0[0], qq[1] - p0[1]) > 12) { addR(p0, qq); break; }
        }
      } else for (double s2 = 40; s2 >= 10; s2 -= 6) { double x = Math.round(pt[0] + s2 * sgn); double[] t = topAt(x); if (t != null) { addR(p0, new double[] { x, Math.round(t[0]) }); break; } }
    }
  }
  /** stays fore and aft, and a rope on every lower sail corner */
  public void autoRig(int mi) {
    Map<String, Object> k = mast(mi); if (k == null) return; list("ropes"); String rig = rg(k);
    if (isRopeSail(k)) clearByCorners(k); else { clearMastRopes(mi); if (rig.equals("sprittop")) clearByCorners(k); }
    sync();
    if (rig.equals("sprittop")) {
      Sails.Shape sh = shp(k); Near sp = sparNear(n(k, "x", 0), n(k, "y", 0), mi);
      if (sp != null) {
        Map<String, Object> m2 = mast(sp.j); double[] tp = tip(m2); double mh = n(m2, "h", 100), mx = n(m2, "x", 0), my = n(m2, "y", 0), ax0 = (tp[0] - mx) / mh, ax1 = (tp[1] - my) / mh, s0 = (n(k, "x", 0) - mx) * ax0 + (n(k, "y", 0) - my) * ax1;
        double[][] cs0 = sh.corners.isEmpty() ? new double[0][] : sh.corners.get(0);
        for (int ci = 0; ci < cs0.length; ci++) {
          double sg = ci == 0 ? -1 : 1; double[] p0 = rnd(cs0[ci]);
          for (double g : new double[] { sg, -sg }) { double s2 = clamp(s0 + g * 22, 10, mh - 2); double[] q = { Math.round(mx + ax0 * s2), Math.round(my + ax1 * s2) }; if (Math.hypot(q[0] - p0[0], q[1] - p0[1]) > 12 && list("ropes").size() < MAX_ROPES) { list("ropes").add(newRope(p0, q)); break; } }
        }
      }
      return;
    }
    if (rig.equals("jibsail")) { autoRigJib(mi); return; }
    if (rig.equals("staysail")) {
      Sails.Shape sh = shp(k); double[] tk = sh.corners.get(0)[0], cl = sh.corners.get(0)[1], hd = tip(k); int bm = -1; double bd = 1e9;
      for (int j = 0; j < masts().size(); j++) { Map<String, Object> m2 = mast(j); if (j != mi && !isFixed(m2) && Math.abs(n(m2, "x", 0) - hd[0]) < bd) { bd = Math.abs(n(m2, "x", 0) - hd[0]); bm = j; } }
      double[][] pts = { tk, cl }; double[] dirs = { 1, -1 };
      for (int q = 0; q < 2; q++) {
        double[] p0 = rnd(pts[q]), pt = pts[q]; boolean done = false;
        for (double dd : new double[] { dirs[q], -dirs[q] }) { for (double s2 = 40; s2 >= 10 && !done; s2 -= 6) { double x = Math.round(pt[0] + dd * s2); double[] t = topAt(x); if (t != null && Math.hypot(x - p0[0], t[0] - p0[1]) > 12) { addR(p0, new double[] { x, Math.round(t[0]) }); done = true; } } if (done) break; }
      }
      if (bm >= 0) { Map<String, Object> m2 = mast(bm); m2.put("rg", Math.max(n(m2, "rg", 1), rgFor(Sails.sailArea(tm(m2)) + Sails.sailArea(tm(k))))); }
      return;
    }
    double kx = n(k, "x", 0), ky = n(k, "y", 0), kh = n(k, "h", 100);
    double s0 = clamp(kh * 0.45, 30, 400); int pairs = (int) clamp(Math.round(kh / 70), 2, 5);
    for (int j = 0; j < (isFixed(k) ? 0 : pairs); j++) {
      double fr = pairs == 1 ? 0.85 : 0.9 - (0.45 * j) / (pairs - 1), sc = 0.55 + 0.45 * (fr - 0.45) / 0.45;
      for (int dir : new int[] { -1, 1 }) addR(new double[] { kx, Math.round(ky - kh * fr) }, anchor(kx, dir, s0 * sc));
    }
    k.put("rg", rgFor(Sails.sailArea(tm(k))));
    Sails.Shape sh = shp(k); ArrayList<double[][]> cs = new ArrayList<>();
    for (double[][] c : sh.corners) { double[][] r = new double[c.length][]; for (int i = 0; i < c.length; i++) r[i] = rnd(c[i]); cs.add(r); }
    cs.sort((p, q) -> Double.compare(Math.max(p[0][1], p[1][1]), Math.max(q[0][1], q[1][1])));
    for (int nn = 0; nn < cs.size(); nn++) {
      boolean lowest = nn == cs.size() - 1; double[][] c = cs.get(nn);
      for (int ci = 0; ci < c.length; ci++) {
        double[] pt = c[ci];
        if (!lowest) { addR(pt, cs.get(nn + 1)[ci]); continue; }
        double dir = pt[0] >= kx ? 1 : -1; double[] h = null; for (double o = 8; o <= 60 && h == null; o += 8) { h = anchor(pt[0], dir, o); if (h == null) h = anchor(pt[0], -dir, o); }
        addR(pt, h);
      }
    }
  }

  /** moving or changing a crosstree takes the ropes tied to it along */
  public interface XtMut { IntUnaryOperator run(Map<String, Object> k); }
  public void xtEdit(int mi, XtMut mutate) {
    Map<String, Object> k = mast(mi); if (k == null) return; sync(); double kx = n(k, "x", 0);
    ArrayList<Rig.XtPt> old = Rig.xtPts(tm(k)); ArrayList<double[]> recs = new ArrayList<>();           // {ropeIndex, end, xtIndex, u, y}
    List<Object> ropes = list("ropes");
    for (int ri = 0; ri < ropes.size(); ri++) for (int e = 0; e < 2; e++) {
      double[] p = rEnd(O(ropes.get(ri)), e); if (Math.abs(p[0] - kx) <= pw(k) / 2 + 1) continue;
      for (int j = 0; j < old.size(); j++) if (distSeg(p[0], p[1], new double[] { old.get(j).x0, old.get(j).y }, new double[] { old.get(j).x1, old.get(j).y })[0] <= 7) { recs.add(new double[] { ri, e, j, (p[0] - kx) / old.get(j).w, old.get(j).y }); break; }
    }
    IntUnaryOperator map = mutate.run(k); if (map == null) map = j -> j;
    sync(); ArrayList<Rig.XtPt> nw = Rig.xtPts(tm(k));
    for (double[] q : recs) { int nj = map.applyAsInt((int) q[2]); Rig.XtPt x = nj >= 0 && nj < nw.size() ? nw.get(nj) : null; Map<String, Object> r = O(ropes.get((int) q[0]));
      if (x != null) setEnd(r, (int) q[1], Math.round(kx + clamp(q[3], -1.05, 1.05) * x.w), Math.round(x.y)); else setEnd(r, (int) q[1], Math.round(kx), Math.round(q[4])); }
  }
  /** shrouds (and a ratline ladder up each side) from the crosstrees, or from the mast head if it has none */
  public int autoShrouds(int mi) {
    Map<String, Object> k = mast(mi); if (k == null || isFixed(k) || isRopeSail(k)) return 0; list("ropes");
    Rig.RopeInfo info = riFresh(); List<Object> ropes = list("ropes"), keep = new ArrayList<>();
    for (int i = 0; i < ropes.size(); i++) { Map<String, Object> r = O(ropes.get(i)); String t = s(r, "t", ""); boolean mine = (t.equals("shroud") || t.equals("rat")) && i < info.ropes.size() && info.ropes.get(i).mm.contains(mi); if (!mine) keep.add(r); }
    d.put("ropes", keep); final List<Object> rl = keep;
    double kx = n(k, "x", 0), ky = n(k, "y", 0), kh = n(k, "h", 100);
    ArrayList<Rig.XtPt> xs = new ArrayList<>(); for (Rig.XtPt x : Rig.xtPts(tm(k))) if (!x.nest) xs.add(x); xs.sort((p, q) -> Double.compare(q.y, p.y));
    HashSet<String> seen = new HashSet<>(); for (Object o : rl) { Map<String, Object> r = O(o); seen.add(Arrays.toString(rEnd(r, 0)) + "|" + Arrays.toString(rEnd(r, 1))); }
    Rig.XtPt low; if (!xs.isEmpty()) low = xs.get(0); else { low = new Rig.XtPt(); low.y = ky - kh * 0.78; low.x0 = kx; low.x1 = kx; low.w = 0; }
    double s0 = clamp(kh * 0.45, 30, 400); int[] cnt = { 0 };
    BiFunction<double[], double[], Map<String, Object>> add = (a, b) -> {
      String key = Arrays.toString(a) + "|" + Arrays.toString(b); if (seen.contains(key) || rl.size() >= MAX_ROPES || Math.hypot(a[0] - b[0], a[1] - b[1]) < 14) return null;
      seen.add(key); Map<String, Object> r = newRope(a, b); r.put("t", "shroud"); rl.add(r); cnt[0]++; return r; };
    Function<Object[], double[]> end = a -> { Rig.XtPt x = (Rig.XtPt) a[0]; int dir = (Integer) a[1]; return new double[] { Math.round(dir < 0 ? x.x0 : x.x1), Math.round(x.y) }; };
    for (int dir : new int[] { -1, 1 }) {
      ArrayList<Map<String, Object>> side = new ArrayList<>();
      for (double sc : new double[] { 0.55, 0.8, 1.05 }) for (double s = s0 * sc; s >= 10; s -= 6) { double x = Math.round(kx + dir * s); double[] t = topAt(x); if (t != null) { Map<String, Object> r = add.apply(end.apply(new Object[] { low, dir }), new double[] { x, Math.round(t[0]) }); if (r != null) side.add(r); break; } }
      for (int j = 1; j < xs.size(); j++) add.apply(end.apply(new Object[] { xs.get(j), dir }), end.apply(new Object[] { xs.get(j - 1), dir }));
      if (side.size() >= 2 && rl.size() < MAX_ROPES) {      // the ratlines are tied across the shrouds: the ladder is centred between the outer ones and is as wide as they are apart at the deck; they all meet at the crosstrees, so it narrows to nothing there
        Map<String, Object> f0 = side.get(0), f1 = side.get(side.size() - 1); double[] h0 = rEnd(f0, 0), h1 = rEnd(f0, 1), g1 = rEnd(f1, 1), hd = rEnd(f1, 0);
        double fx = Math.round((h1[0] + g1[0]) / 2), wd = Math.abs(h1[0] - g1[0]); double[] tt = topAt(fx); double fy = tt != null ? Math.round(tt[0]) : Math.round((h1[1] + g1[1]) / 2);
        Map<String, Object> r = newRope(h0, new double[] { fx, fy }); r.put("t", "rat"); r.put("w", Math.max(8, wd)); r.put("ts", 1.0); rl.add(r);
      } else if (!side.isEmpty() && rl.size() < MAX_ROPES) { Map<String, Object> mid = side.get(0); Map<String, Object> r = newRope(rEnd(mid, 0), rEnd(mid, 1)); r.put("t", "rat"); r.put("w", 12.0); rl.add(r); }
    }
    return cnt[0];
  }
  public void autoRigAll() {
    d.put("ropes", new ArrayList<Object>());
    for (int i = 0; i < masts().size(); i++) if (!isRopeSail(mast(i))) autoRig(i);
    for (int i = 0; i < masts().size(); i++) if (isRopeSail(mast(i))) autoRig(i);
  }

  // ---- changing one sail
  static void fillArr(Map<String, Object> k, String key, int si, Object def, int nsails) {
    int n = Math.max(nsails, si + 1); List<Object> l = L(k.get(key)); if (l == null) { l = new ArrayList<>(); k.put(key, l); }
    for (int j = 0; j < n; j++) { if (j >= l.size()) l.add(def); else if (l.get(j) == null && def != null) l.set(j, def); }
  }
  void fill(Map<String, Object> k, String key, int si, Object def) { fillArr(k, key, si, def, Sails.nSails(tm(k))); }
  static void setAt(Map<String, Object> k, String key, int si, Object v) { L(k.get(key)).set(si, v); }
  /** edit a copy of the mast; rope ends tied to the sail's corners follow. false = nothing visibly changed (a limit was hit) */
  public boolean reshapeSail(int mi, int si, Consumer<Map<String, Object>> mut, Function<double[], double[]> fb) {
    Map<String, Object> k = mast(mi); ArrayList<double[]> ends = mastEnds(mi); Rig.RopeInfo info = riFresh(); Sails.Shape old = shp(k);
    Map<String, Object> k2 = O(Js.clone(k)); mut.accept(k2); Sails.Shape nw = shp(k2);
    if (same(old.corners, nw.corners) && same(old.sails, nw.sails)) return false;
    boolean fixed = isFixed(k);
    for (double[] en : ends) {
      int ri = (int) en[0], e = (int) en[1]; Map<String, Object> r = item("ropes", ri); if (r == null || ri >= info.ropes.size()) continue; double[] p = rEnd(r, e); Rig.Cls cl = e == 0 ? info.ropes.get(ri).ca : info.ropes.get(ri).cb; double[] to = null;
      double[][] ov = old.vertsAt.get(si), nv = nw.vertsAt.get(si);
      if (ov != null && nv != null && ov.length > 0 && ov.length == nv.length) { double bd = CORNER_TOL + 2; for (int vi = 0; vi < ov.length; vi++) { double dd = Math.hypot(ov[vi][0] - p[0], ov[vi][1] - p[1]); if (dd <= bd) { bd = dd; to = new double[] { nv[vi][0], nv[vi][1] }; } } }
      if (to == null && si < old.corners.size()) { double[][] oc = old.corners.get(si); for (int ci = 0; ci < oc.length; ci++) if (Math.hypot(oc[ci][0] - p[0], oc[ci][1] - p[1]) <= CORNER_TOL + 2 && si < nw.corners.size() && ci < nw.corners.get(si).length) to = new double[] { nw.corners.get(si)[ci][0], nw.corners.get(si)[ci][1] }; }
      if (to == null && cl.t.equals("sail") && !fixed && fb != null) {
        int bj = -1; double bd = 1e9; for (int j = 0; j < old.sails.size(); j++) for (double[] q : old.sails.get(j)) { double dd = Math.hypot(q[0] - p[0], q[1] - p[1]); if (dd < bd) { bd = dd; bj = j; } }
        if (bj == si) to = fb.apply(p);
      }
      if (to != null) setEnd(r, e, Math.round(to[0]), Math.round(to[1]));
    }
    masts().set(mi, k2); return true;
  }
  public boolean setSailWide(int mi, int si, double w) {
    Mast t = tm(mast(mi)); double w0 = Sails.sailWide(t, si); boolean cu = Sails.hasCust(t, si); w = clamp(Math.round(w * 20) / 20.0, cu ? 0.2 : 0.4, cu ? 6 : 2); if (w == w0) return false; final double fw = w; double kx = t.x;
    return reshapeSail(mi, si, q -> { fill(q, "sx", si, 1.0); setAt(q, "sx", si, fw); }, p -> new double[] { kx + (p[0] - kx) * fw / w0, p[1] });
  }
  public boolean setSailH(int mi, int si, double v) {
    Mast t = tm(mast(mi)); final double fv = clamp(Math.round(v * 20) / 20.0, 0.3, Sails.hasCust(t, si) ? 8 : 2.5);
    return reshapeSail(mi, si, q -> { fill(q, "sv", si, 1.0); setAt(q, "sv", si, fv); }, null);
  }
  public boolean setSailOff(int mi, int si, double v) {
    Mast t = tm(mast(mi)); double Lm = Sails.hasCust(t, si) ? 3 : 0.8; final double fv = clamp(Math.round(v * 10000) / 10000.0, -Lm, Lm);
    return reshapeSail(mi, si, q -> { fill(q, "so", si, 0.0); setAt(q, "so", si, fv); }, null);
  }
  /** give one sail a polygon shape (null = the rig's own shape) */
  public void custSet(int mi, int si, Map<String, Object> cs) {
    Consumer<Map<String, Object>> mut = q -> {
      List<Object> l = L(q.get("cs")); if (l == null) { l = new ArrayList<>(); q.put("cs", l); } while (l.size() <= si) l.add(null);
      l.set(si, cs == null ? null : Js.clone(cs)); boolean any = false; for (Object o : l) if (o != null) any = true; if (!any) q.remove("cs"); };
    if (!reshapeSail(mi, si, mut, null)) mut.accept(mast(mi));
  }
  public boolean custFolded(Map<String, Object> k, int si) {
    Mast t = tm(k); if (t.cs == null || si >= t.cs.length || t.cs[si] == null) return false; Mast.Cust cs = t.cs[si]; Sails.Frame fr = Sails.sailFrame(t, si, 1); if (fr == null) return false;
    ArrayList<double[]> poly = new ArrayList<>(); for (int j = 0; j < cs.v.length; j++) { double[][] e = Sails.custEdge(cs, fr, 1, j, 8); for (int q = 0; q < e.length - 1; q++) poly.add(e[q]); }
    return !foldProblem(poly.toArray(new double[0][])).isEmpty();
  }
  public String canAddRig(String rig) {
    boolean sp = specialR(rig); int cnt = 0; for (Object o : masts()) if (specialR(rg(O(o))) == sp) cnt++;
    return cnt >= (sp ? MAX_SPECIAL : MAX_MASTS) ? (sp ? "Special sail limit reached (" + MAX_SPECIAL + ")" : "Mast limit reached (" + MAX_MASTS + ")") : null;
  }

  // ---- masts follow the deck
  @Override public void reseatMasts() {
    List<Object> ms = masts(), keep = new ArrayList<>();
    for (Object o : ms) { Map<String, Object> k = O(o); if (isRopeSail(k)) { keep.add(o); continue; }
      if (rg(k).equals("sprittop")) { Near sb = sparNear(n(k, "x", 0), n(k, "y", 0), -1); if (sb != null && sb.r[0] < 60) keep.add(o); } else if (topAt(n(k, "x", 0)) != null) keep.add(o); }
    if (keep.size() != ms.size()) d.put("masts", keep);
    for (int i = 0; i < masts().size(); i++) {
      Map<String, Object> k = mast(i); if (isRopeSail(k)) continue;
      if (rg(k).equals("sprittop")) { Near sb = sparNear(n(k, "x", 0), n(k, "y", 0), i); if (sb != null && sb.r[0] > 0.5) moveMast(i, Math.round(sb.r[1]), Math.round(sb.r[2]), null); continue; }
      double[] t = topAt(n(k, "x", 0)); if (t != null && t[0] != n(k, "y", 0)) moveMast(i, n(k, "x", 0), t[0], null);
      if (n(k, "h", 0) > mastMaxH(k)) setMastH(i, mastMaxH(k), null);
    }
    if (selMast >= masts().size()) selMast = -1;
  }
  @Override public void onToolSet(String k) {
    if (isRigTool(k)) { if (!catOk(mast(selMast), k)) selMast = -1; selSail = 0; sedit = 0; }
    super.onToolSet(k);
  }

  // ---- duplicate
  public String dupMast() {
    Map<String, Object> m = mast(selMast); if (m == null) return "Select a mast or sail first (Masts / Bowsprit / Independent sails tool)";
    String base = snap(); ArrayList<double[]> offs = new ArrayList<>(); boolean flt = isRopeSail(m) || rg(m).equals("sprittop");
    if (flt) { for (double o = 20; o <= 400; o += 10) { offs.add(new double[] { 0, -o }); offs.add(new double[] { 0, o }); offs.add(new double[] { o, 0 }); offs.add(new double[] { -o, 0 }); } }
    else for (double o = 24; o <= 700; o += 6) { offs.add(new double[] { o, 0 }); offs.add(new double[] { -o, 0 }); }
    int bad0 = badness(d); String mastS = Js.str(m);
    for (double[] of : offs) {
      d = O(Js.parse(base)); sync(); Map<String, Object> c = O(Js.parse(mastS)); c.put("x", n(c, "x", 0) + of[0]);
      if (flt) c.put("y", n(c, "y", 0) + of[1]); else { double[] t = topAt(n(c, "x", 0)); if (t == null) continue; c.put("y", t[0]); }
      boolean sp = specialR(rg(c)), cap = false; int cnt = 0; for (Object o : masts()) if (specialR(rg(O(o))) == sp) cnt++; if (cnt >= (sp ? MAX_SPECIAL : MAX_MASTS)) cap = true;
      if (cap) break;
      if (!flt) { boolean close = false; for (Object o : masts()) { Map<String, Object> q = O(o); if (!isRopeSail(q) && !rg(q).equals("sprittop") && Math.abs(n(q, "x", 0) - n(c, "x", 0)) < 20) close = true; } if (close) continue; }
      if (rg(c).equals("sprittop")) { Near sb = sparNear(n(c, "x", 0), n(c, "y", 0), -1); if (sb == null || sb.r[0] > 60) continue; }
      masts().add(c); sync(); if (badness(d) > bad0) continue;
      selMast = masts().size() - 1; selSail = 0; return "";
    }
    d = O(Js.parse(base)); sync(); return "No room for another copy (or the mast / sail limit is reached)";
  }
}
