package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import cp.draw.Art;
import java.util.*;

/** The mouse tools of the shipyard that work on the hull and its fittings (js: dock.js onPress / onDrag / onRelease). */
public abstract class YardTools extends YardBase {
  public static final String[] TOOL_NAMES = { "view", "edit", "addv", "delv", "struct", "batt", "multi", "paint", "rail", "beak", "mount", "bands", "win", "anchor", "bell", "sea", "mast", "sprit", "air", "rope", "ends", "checks", "measure" };
  public final LinkedHashMap<String, Object> rdef = new LinkedHashMap<>();
  { rdef.put("h", 14.0); rdef.put("sp", 9.0); rdef.put("eh", 10.0); rdef.put("mode", 0.0); rdef.put("col", "#a0703c"); }
  public String infoKey = "";
  /** the MEASURE ruler: two points in design units (26 px = 1 m) */
  public double[] mA, mB;

  public void setTool(String k) {
    settleDrag(); tool = k; rope = null; infoKey = "";
    if (k.equals("view")) { multiOn = false; resetMulti(); sel = -1; psel = -1; band = -1; bsel = -1; }
    if (!k.equals("multi") && !multiOn) resetMulti();
    onToolSet(k);
  }
  public void onToolSet(String k) {}
  public double[] rope;                   // a rope being drawn: its first end (rig part)

  // ---- hooks of the other tool groups (multi-select and rigging) ----
  public boolean multiPress(double[] lp, double mx) { return false; }
  public void multiDrag(Drag dr, double[] lp) {}
  public void multiRelease(Drag dr) {}
  public void msSeedHook() {}
  public boolean rigPress(double[] lp, double mx) { return false; }
  public boolean rigDrag(Drag dr, double[] lp, double mx) { return false; }
  public boolean ropePress(double[] lp) { return false; }
  public boolean isRigTool(String t) { return t.equals("mast") || t.equals("sprit") || t.equals("air"); }
  public void rigReleased(Drag dr) {}
  public boolean rigDragType(String t) { return false; }
  public void onTool_enterMulti(double[] lp) {}

  /** the two purple dots: the bow and the stern. Click empty space for the next free dot (bow first), click a dot to move it (Ctrl+click removes it) */
  void endsPress(double[] lp) {
    double R = 14 / zoom; String[] ks = { "bow", "stern" }; int hit = -1; for (int i = 0; i < 2; i++) { List<Object> pt = d.get(ks[i]) instanceof List ? L(d.get(ks[i])) : null; if (pt != null && pt.size() >= 2 && Math.hypot(n(pt.get(0), 0) - lp[0], n(pt.get(1), 0) - lp[1]) < R) hit = i; }
    pushUndo(snap());
    if (hit >= 0 && in.ctrl) { d.remove(ks[hit]); flash(ks[hit].toUpperCase() + " marker removed"); refresh(true); return; }
    int k = hit >= 0 ? hit : d.get("bow") == null ? 0 : d.get("stern") == null ? 1 : -1;
    if (k < 0) { double[] b = ptOf("bow"), s2 = ptOf("stern"); k = Math.hypot(b[0] - lp[0], b[1] - lp[1]) <= Math.hypot(s2[0] - lp[0], s2[1] - lp[1]) ? 0 : 1; }
    d.put(ks[k], new ArrayList<Object>(Arrays.asList((Object) Double.valueOf(Math.round(lp[0])), (Object) Double.valueOf(Math.round(lp[1]))))); flash((k == 0 ? "BOW" : "STERN") + " marker set" + (d.get("bow") != null && d.get("stern") != null ? "" : ": now place the " + (k == 0 ? "stern" : "bow"))); refresh(true);
  }
  double[] ptOf(String k) { List<Object> pt = L(d.get(k)); return new double[] { n(pt.get(0), 0), n(pt.get(1), 0) }; }
  // ---- press
  /** half the beam at height y (a default shape from the side hull: the deck line is widest, the keel narrow) */
  double halfBeam(double y, double top, double bot, double len) { double u = bot > top ? Math.max(0, Math.min(1, (y - top) / (bot - top))) : 0; return len * 0.09 * (1 - 0.65 * u * u); }
  /** {x0, x1, top, bot} of the side hull, or null */
  public double[] hullBox() {
    double x0 = 1e18, x1 = -1e18, top = 1e18, bot = -1e18; for (int i = 0; i < count("blocks"); i++) for (double[] p : pts(i)) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); top = Math.min(top, p[1]); bot = Math.max(bot, p[1]); }
    return x1 > x0 ? new double[] { x0, x1, top, bot } : null;
  }
  /** the widest half-beam of the hull (the outermost a depth layer can be) */
  public double maxHalfBeam() { double[] bx = hullBox(); if (bx == null) return 60; double m = 0; for (int i = 0; i <= 20; i++) for (int j = 0; j <= 12; j++) m = Math.max(m, stationHalf(false, bx[0] + (bx[1] - bx[0]) * i / 20, bx[2] + (bx[3] - bx[2]) * j / 12)); return m; }
  public static final String[] END_KEYS = { "bow", "stern" };
  Map<String, Object> sectMap(boolean make) { Map<String, Object> m = O(d.get("sect")); if (m == null && make) { m = new LinkedHashMap<>(); d.put("sect", m); } return m; }
  /** does this end keep its two sides apart (a ship lopsided on purpose)? */
  public boolean endAsym(boolean st) { Map<String, Object> m = sectMap(false); return m != null && m.get(END_KEYS[st ? 1 : 0] + "L") instanceof List; }
  /** the stored cross-section of one end, one side: list of {hb, y} top to bottom; the default (five points from the side hull) when none is stored */
  public List<Object> endProfile(boolean st, boolean left, boolean make) {
    Map<String, Object> m = sectMap(false); String k = END_KEYS[st ? 1 : 0] + (left && endAsym(st) ? "L" : "");
    List<Object> l = m == null ? null : L(m.get(k)); if (l != null && l.size() >= 2) return l;
    double[] bx = hullBox(); l = new ArrayList<>(); if (bx != null) for (int i = 0; i <= 6; i++) { double u = i / 6.0, y = bx[2] + (bx[3] - bx[2]) * u, f = u < 0.3 ? 0.8 + 0.2 * (u / 0.3) : 1 - 0.65 * Math.pow((u - 0.3) / 0.7, 2); l.add(Js.pt(Math.round((bx[1] - bx[0]) * 0.09 * f), Math.round(y))); }      // tumblehome: widest a third of the way down, the upper works fall inward (a high-charged galleon, La Couronne)
    if (make && bx != null) sectMap(true).put(k, l); return l;
  }
  /** half the beam of one end at height y (interpolated along the profile) */
  public double endHalf(boolean st, boolean left, double y) {
    List<Object> l = endProfile(st, left, false); if (l == null || l.isEmpty()) return limX / 4; double[] a = Js.pt(l.get(0));
    if (y <= a[1]) return a[0]; for (int i = 1; i < l.size(); i++) { double[] b = Js.pt(l.get(i)); if (y <= b[1]) return b[1] > a[1] ? a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) : b[0]; a = b; } return a[0];
  }
  /** half the beam at height y, for something stood across the beam in an end view */
  double beamHalf(double y, boolean st) { return hullBox() == null ? limX / 4 : Math.max(8, Math.min(endHalf(st, false, y), endHalf(st, true, y))); }
  double beamHalf(double y) { return Math.max(beamHalf(y, false), beamHalf(y, true)); }
  /** make the left side its own list (asymmetric) or fold it back onto the right */
  public void setEndSym(boolean st, boolean sym) {
    Map<String, Object> m = sectMap(true); String k = END_KEYS[st ? 1 : 0]; List<Object> r = endProfile(st, false, true);
    if (sym) m.remove(k + "L"); else { ArrayList<Object> c = new ArrayList<>(); for (Object o : r) c.add(Js.pt(Js.pt(o)[0], Js.pt(o)[1])); m.put(k + "L", c); }
  }
  public void scaleEnd(boolean st, double f) { for (boolean lf : new boolean[] { false, true }) { List<Object> l = endProfile(st, lf, true); for (Object o : l) { List<Object> q = L(o); q.set(0, (Object) Double.valueOf(Math.round(Js.n(q.get(0), 0) * f))); } } }
  public void resetEnd(boolean st) { Map<String, Object> m = sectMap(false); if (m == null) return; m.remove(END_KEYS[st ? 1 : 0]); m.remove(END_KEYS[st ? 1 : 0] + "L"); if (m.isEmpty()) d.remove("sect"); }
  public void copyEnd(boolean fromStern) {
    Map<String, Object> m = sectMap(true); String f = END_KEYS[fromStern ? 1 : 0], t = END_KEYS[fromStern ? 0 : 1]; endProfile(fromStern, false, true); if (endAsym(fromStern)) endProfile(fromStern, true, true);
    for (String sfx : new String[] { "", "L" }) { Object o = m.get(f + sfx); if (o == null) m.remove(t + sfx); else m.put(t + sfx, L(Js.parse(Js.str(o)))); }
  }
  /** the hit point on an end's outline: {side(0 right, 1 left), index} within tol of the press, or null */
  int[] endPointAt(double[] lp, boolean st, double tol) {
    double cx = YardDraw.endCx(st), best = tol; int[] r = null;
    for (int sd = 0; sd < 2; sd++) { List<Object> l = endProfile(st, sd == 1, false); if (l == null) continue; for (int i = 0; i < l.size(); i++) { double[] q = Js.pt(l.get(i)); double dd = Math.hypot(lp[0] - (cx + (sd == 0 ? q[0] : -q[0])), lp[1] - q[1] - YardDraw.OFF_Y); if (dd < best) { best = dd; r = new int[] { sd, i }; } } }
    return r;
  }
  /** a press on the outline between two points (not on a point): insert a new one there; returns {side, index} */
  int[] endInsertAt(double[] lp, boolean st, double tol) {
    double cx = YardDraw.endCx(st), best = tol; int[] r = null; double nx = 0, ny = 0;
    for (int sd = 0; sd < 2; sd++) { List<Object> l = endProfile(st, sd == 1, false); if (l == null) continue;
      for (int i = 0; i + 1 < l.size(); i++) { double[] a = Js.pt(l.get(i)), b = Js.pt(l.get(i + 1)); double sg = sd == 0 ? 1 : -1, ax = cx + sg * a[0], ay = a[1] + YardDraw.OFF_Y, bx = cx + sg * b[0], by = b[1] + YardDraw.OFF_Y, vx = bx - ax, vy = by - ay, L2 = vx * vx + vy * vy; if (L2 < 1) continue;
        double u = Math.max(0, Math.min(1, ((lp[0] - ax) * vx + (lp[1] - ay) * vy) / L2)), px = ax + vx * u, py = ay + vy * u, dd = Math.hypot(lp[0] - px, lp[1] - py); if (dd < best && u > 0.08 && u < 0.92) { best = dd; r = new int[] { sd, i + 1 }; nx = Math.abs(px - cx); ny = py - YardDraw.OFF_Y; } } }
    if (r == null) return null; List<Object> l = endProfile(st, r[0] == 1, true); l.add(r[1], Js.pt(Math.round(nx), Math.round(ny))); return r;
  }
  // ---- the lofted hull: the end view is built from stations along the side hull, narrowing toward the ends
  public double sectNum(String k, double def) { Map<String, Object> m = sectMap(false); return m != null && m.get(k) instanceof Number ? ((Number) m.get(k)).doubleValue() : def; }
  public void setSectNum(String k, double v) { sectMap(true).put(k, Double.valueOf(v)); }
  /** the beam at a station as a fraction of the widest section: sb = distance from the bow end, 0..1 of the length */
  public double taperAt(double sb) {
    double tb = sectNum("bowTip", 0.12), ts = sectNum("sternTip", 0.85), fine = Math.max(0.05, sectNum("fine", 0.32)); double a = Math.max(0, Math.min(1, sb / fine)), b = Math.max(0, Math.min(1, (1 - sb) / (fine * 0.8)));
    return (tb + (1 - tb) * a * a * (3 - 2 * a)) * (ts + (1 - ts) * b * b * (3 - 2 * b));
  }
  protected double[][] stCache; protected String stKey;
  /** {x, top y, bottom y} of the hull (structures left out) at evenly spaced stations, from the stern-most to the bow-most in x order */
  public double[][] hullStations() {
    String k = cKey == null ? "" : cKey; if (stCache != null && k.equals(stKey)) return stCache; double[] bx = hullBox(); if (bx == null) return new double[0][];
    int N = 28; List<double[]> r = new ArrayList<>(); List<Block> hb = new ArrayList<>(); for (Block b : td.blocks) if (!b.st) hb.add(b);
    for (int i = 0; i <= N; i++) { double x = bx[0] + (bx[1] - bx[0]) * i / N, xx = i == 0 ? x + 1 : i == N ? x - 1 : x, lo = 1e18, hi = -1e18;
      for (double y = bx[2]; y <= bx[3]; y += 3) { boolean in2 = false; for (Block b : hb) if (Geo.pointInPolyAny(b.pts, xx, y)) { in2 = true; break; } if (in2) { lo = Math.min(lo, y); hi = Math.max(hi, y); } }
      if (hi > lo) r.add(new double[] { x, lo, hi }); }
    stCache = r.toArray(new double[0][]); stKey = k; return stCache;
  }
  // ---- the end views: structures, rails, face paint, chasers
  /** top y of the main hull (the non-structure blocks) */
  double hullTopY() { double t = 1e18; for (Block b : td.blocks) if (!b.st) for (double[] p : b.pts) t = Math.min(t, p[1]); return t > 1e17 ? hullBox() == null ? 0 : hullBox()[2] : t; }
  /** half-width across the beam of structure block i as seen from one end: its own "zw", else 92% of the hull section where it sits */
  public double blockZw(int i, boolean st) {
    Map<String, Object> b = item("blocks", i); if (b != null && n(b, "zw", 0) > 0) return n(b, "zw", 0); if (i >= td.blocks.size()) return 20;
    if (Stations.has(this)) { double xm = 0, yb2 = -1e18; for (double[] p : td.blocks.get(i).pts) { xm += p[0] / td.blocks.get(i).pts.length; yb2 = Math.max(yb2, p[1]); } return Math.max(10, Math.round(Stations.halfAt(Stations.read(this), xm, yb2 - 4) * 0.92)); }
    double yb = -1e18; for (double[] p : td.blocks.get(i).pts) yb = Math.max(yb, p[1]); double[] bx = hullBox(); double y = bx == null ? yb : Math.max(bx[2], Math.min(bx[3], yb)); return Math.max(10, Math.round(endHalf(st, false, y) * 0.92));
  }
  /** taper at a given x: 0 = bow end .. 1 = stern end */
  double taperX(double x) { double[] bx = hullBox(); if (bx == null) return 1; double sb = (td.fwdSign() > 0 ? bx[1] - x : x - bx[0]) / (bx[1] - bx[0]); return taperAt(Math.max(0, Math.min(1, sb))); }
  /** half the beam of the lofted hull at (x, y) as seen from one end: the real edge a rail on that deck stands on */
  public double stationHalf(boolean st, double x, double y) {
    if (Stations.has(this)) return Stations.halfAt(Stations.read(this), x, y);      // real sections along the ship, when the designer has made them
    double[][] stn = hullStations(); if (stn.length == 0) return 20; double[] s0 = stn[0]; for (double[] q : stn) if (Math.abs(q[0] - x) < Math.abs(s0[0] - x)) s0 = q;
    List<Object> pr = endProfile(st, false, false); double py0 = Js.pt(pr.get(0))[1], pyN = Js.pt(pr.get(pr.size() - 1))[1]; double f = s0[2] > s0[1] ? Math.max(0, Math.min(1, (y - s0[1]) / (s0[2] - s0[1]))) : 0;
    return endHalf(st, false, py0 + f * (pyN - py0)) * taperX(s0[0]);
  }
  /** the width of what a rail on top of the deck at x stands on, from one end */
  public double railZwPub(int i, boolean st) { return railZw(i, st); }
  double railZw(int i, boolean st) {
    Map<String, Object> r = item("rails", i); if (r != null && n(r, "zw", 0) > 0) return n(r, "zw", 0); double xm = (n(r, "x0") + n(r, "x1")) / 2; double[] t = topAt(xm); if (t == null) return 20;
    for (int b = 0; b < td.blocks.size(); b++) if (td.blocks.get(b).st && Geo.pointInPolyAny(td.blocks.get(b).pts, xm, t[0] + 2)) return blockZw(b, st);
    return Math.max(6, stationHalf(st, xm, t[0] + 1) - 3);
  }
  /** the drag handles of the end view: {kind (0 block, 1 rail), index, side (+1/-1), z, y} */
  public List<double[]> endHandles(boolean st) {
    List<double[]> r = new ArrayList<>();
    for (int i = 0; i < td.blocks.size(); i++) if (td.blocks.get(i).st) { double lo = 1e18, hi = -1e18; for (double[] p : td.blocks.get(i).pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); } double w = blockZw(i, st); for (int sd = -1; sd <= 1; sd += 2) r.add(new double[] { 0, i, sd, sd * w, (lo + hi) / 2 }); }
    for (int i = 0; i < td.rails.size(); i++) { Map<String, Object> rl = item("rails", i); double[] t = topAt((n(rl, "x0") + n(rl, "x1")) / 2); if (t == null) continue; double w = railZw(i, st); for (int sd = -1; sd <= 1; sd += 2) r.add(new double[] { 1, i, sd, sd * w, t[0] - n(rl, "h") }); }
    return r;
  }
  /** the end-most x of the hull at height y (toward the bow for st false), or NaN */
  double endX(boolean st, double y) {
    double[] bx = hullBox(); if (bx == null) return Double.NaN; boolean right = (td.fwdSign() > 0) != st; for (double x = right ? bx[1] : bx[0]; right ? x >= bx[0] : x <= bx[1]; x += right ? -2 : 2) if (inHull(x, y)) return x; return Double.NaN;
  }
  /** press on an end-view handle, an end-paint rectangle or (mount tool) free space inside the section: returns true when taken */
  boolean endExtras(double[] lp, boolean est, double tol) {
    double cx = YardDraw.endCx(est);
    for (double[] h : endHandles(est)) if (Math.hypot(lp[0] - cx - h[3], lp[1] - h[4] - YardDraw.OFF_Y) < tol) {
      if (in.ctrl) { Map<String, Object> m = item(h[0] == 0 ? "blocks" : "rails", (int) h[1]); if (m != null) { pushUndo(snap()); m.remove("zw"); refresh(true); } return true; }
      Drag dr = new Drag(); dr.type = "endw"; dr.k = (int) h[0]; dr.idx = (int) h[1]; dr.e = est ? 1 : 0; dr.snap = snap(); dr.orig = dr.snap; dr.gx = cx; drag = dr; return true; }
    List<Object> P = list("endPaint");
    for (int i = P.size() - 1; i >= 0; i--) { Map<String, Object> q = O(P.get(i)); if ((int) n(q, "e", 0) != (est ? 1 : 0)) continue; double x0 = cx + n(q, "x0"), x1 = cx + n(q, "x1"), y0 = n(q, "y0") + YardDraw.OFF_Y, y1 = n(q, "y1") + YardDraw.OFF_Y; int corner = -1;
      double[][] cs = { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; for (int c = 0; c < 4; c++) if (Math.hypot(lp[0] - cs[c][0], lp[1] - cs[c][1]) < tol) corner = c;
      if (corner < 0 && !(lp[0] >= x0 && lp[0] <= x1 && lp[1] >= y0 && lp[1] <= y1)) continue;
      if (in.ctrl) { pushUndo(snap()); P.remove(i); refresh(true); return true; }
      Drag dr = new Drag(); dr.type = "endp"; dr.idx = i; dr.k = corner + 1; dr.e = est ? 1 : 0; dr.snap = snap(); dr.orig = dr.snap; dr.gx = cx; dr.g = new double[] { lp[0], lp[1] }; dr.extra = Js.clone(q); drag = dr; return true; }
    if (tool.equals("mount") && hullBox() != null) {
      double y = snap5(lp[1] - YardDraw.OFF_Y), z = snap5(lp[0] - cx); double hb = beamHalf(y, est); double[] bx = hullBox();
      if (y >= bx[2] - 400 && y <= bx[3] && Math.abs(z) <= Math.max(hb, 30)) {
        double ex = endX(est, y); if (Double.isNaN(ex)) { double[] tp = topAt(td.fwdSign() > 0 != est ? bx[1] - 4 : bx[0] + 4); if (tp == null) { flash("Click on the ship's end face to place a chaser"); return true; } ex = td.fwdSign() > 0 != est ? bx[1] : bx[0]; y = tp[0]; }
        List<Object> M = list("mounts"); if (M.size() >= MAX_MOUNTS) { flash("Cannon limit reached (" + MAX_MOUNTS + ")"); return true; }
        LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", Double.valueOf(ex)); nm.put("y", Double.valueOf(y)); nm.put("z", Double.valueOf(Math.abs(z) < 4 ? 0 : z)); nm.put("type", (double) gun); nm.put("ch", est ? 2.0 : 1.0); nm.put("dir", (td.fwdSign() > 0 != est) ? 1.0 : -1.0);
        pushUndo(snap()); M.add(nm); selMount = M.size() - 1; refresh(true); flash((est ? "Stern" : "Bow") + " chaser placed: drag it across the face to set its depth"); return true; }
    }
    return false;
  }
  /** BOW / STERN views: drag a mast or a deck gun sideways across the beam (its z). Returns true when the press was taken. */
  boolean endPress(double[] lp) {
    if (lp[1] > YardDraw.OFF_Y + YardBase.LIM_Y + 20) return false;       // the plan cuts are their own screen now
    if (lp[1] < YardDraw.OFF_Y - limY - 4) return false;
    boolean est = lp[0] > 0; double cx = YardDraw.endCx(est), tol = 12 / zoom; int hk = -1, hi = -1; double bd = 1e18;
    if (hullBox() != null) {                                                       // the hull outline: drag a point, click the outline to add one, Ctrl+click a point to remove it
      int[] hp = endPointAt(lp, est, tol * 0.9);
      if (hp != null && in.ctrl) { List<Object> l = endProfile(est, hp[0] == 1, true); if (l.size() > 3 && hp[1] > 0 && hp[1] < l.size() - 1) { pushUndo(snap()); l.remove(hp[1]); refresh(true); } else flash("The deck line and the keel stay, and at least three points remain"); return true; }
      if (hp == null && endExtras(lp, est, tol)) return true;
      if (hp == null && !in.ctrl) { boolean onObj = false; for (int i = 0; i < count("masts") && !onObj; i++) { Map<String, Object> k = item("masts", i); if (k != null && Math.abs(lp[0] - cx - n(k, "z", 0)) < Math.max(tol, n(k, "pw", 6)) && lp[1] > n(k, "y", 0) + YardDraw.OFF_Y - n(k, "h", 0) - tol && lp[1] < n(k, "y", 0) + YardDraw.OFF_Y + tol) onObj = true; }
        for (int i = 0; i < count("mounts") && !onObj; i++) { Map<String, Object> k = item("mounts", i); if (k != null && !(k.get("band") != null && n(k, "band", -1) >= 0) && Math.hypot(lp[0] - cx - n(k, "z", 0), lp[1] - n(k, "y", 0) - YardDraw.OFF_Y) < tol * 1.2) onObj = true; }
        if (!onObj) { String sn = snap(); hp = endInsertAt(lp, est, tol * 0.8); if (hp != null) { Drag dr = new Drag(); dr.type = "endh"; dr.idx = hp[1]; dr.e = hp[0]; dr.k = est ? 1 : 0; dr.snap = sn; dr.orig = sn; dr.gx = cx; drag = dr; endDrag(dr, lp); return true; } } }
      if (hp != null) { Drag dr = new Drag(); dr.type = "endh"; dr.idx = hp[1]; dr.e = hp[0]; dr.k = est ? 1 : 0; dr.snap = snap(); dr.orig = dr.snap; dr.gx = cx; drag = dr; return true; }
    }
    for (int i = 0; i < count("masts"); i++) { Map<String, Object> k = item("masts", i); if (k == null) continue; double mx = cx + n(k, "z", 0), y0 = n(k, "y", 0) + YardDraw.OFF_Y, y1 = y0 - n(k, "h", 0), dx = Math.abs(lp[0] - mx);
      if (dx < Math.max(tol, n(k, "pw", 6)) && lp[1] > y1 - tol && lp[1] < y0 + tol && dx < bd) { bd = dx; hk = 0; hi = i; } }
    for (int i = 0; i < count("mounts"); i++) { Map<String, Object> k = item("mounts", i); if (k == null || k.get("band") != null && n(k, "band", -1) >= 0) continue; double dd = Math.hypot(lp[0] - cx - n(k, "z", 0), lp[1] - n(k, "y", 0) - YardDraw.OFF_Y);
      if (dd < tol * 1.2 && dd < bd) { bd = dd; hk = 1; hi = i; } }
    if (hk < 0) { flash("BOW / STERN view: drag a hull point to shape the cross-section, click the outline to add a point (Ctrl+click removes one), drag a mast or a deck cannon across the beam"); return true; }
    Drag dr = new Drag(); dr.type = "endz"; dr.idx = hi; dr.k = hk; dr.snap = snap(); dr.orig = dr.snap; dr.gx = cx; drag = dr; return true;
  }
  void endDrag(Drag dr, double[] lp) {
    if (dr.type.equals("endw")) {  Map<String, Object> m = item(dr.k == 0 ? "blocks" : "rails", dr.idx); if (m == null) { drag = null; return; } m.put("zw", Double.valueOf(Math.max(6, Math.min(limX / 2, in.shift ? Math.abs(lp[0] - dr.gx) : snap5(Math.abs(lp[0] - dr.gx)))))); infoKey = ""; return; }
    if (dr.type.equals("endp")) { Map<String, Object> q = item("endPaint", dr.idx), o = O(dr.extra); if (q == null || o == null) { drag = null; return; } double dx = lp[0] - dr.g[0], dy = lp[1] - dr.g[1]; if (!in.shift) { dx = snap5(dx); dy = snap5(dy); }
      double x0 = n(o, "x0"), x1 = n(o, "x1"), y0 = n(o, "y0"), y1 = n(o, "y1");
      switch (dr.k) { case 0: x0 += dx; x1 += dx; y0 += dy; y1 += dy; break; case 1: x0 += dx; y0 += dy; break; case 2: x1 += dx; y0 += dy; break; case 3: x1 += dx; y1 += dy; break; default: x0 += dx; y1 += dy; }
      q.put("x0", Math.min(x0, x1 - 4)); q.put("x1", Math.max(x1, x0 + 4)); q.put("y0", Math.min(y0, y1 - 4)); q.put("y1", Math.max(y1, y0 + 4)); infoKey = ""; return; }
    if (dr.type.equals("endh")) {
      boolean st = dr.k == 1, lf = dr.e == 1; List<Object> l = endProfile(st, lf, true); if (l == null || dr.idx >= l.size()) { drag = null; return; } double[] bx = hullBox(); if (bx == null) return;
      double hb = Math.max(0, Math.min(limX / 2, Math.abs(in.shift ? lp[0] - dr.gx : snap5(lp[0] - dr.gx)))), y = lp[1] - YardDraw.OFF_Y; y = in.shift ? y : snap5(y);
      boolean ends = dr.idx == 0 || dr.idx == l.size() - 1; List<Object> q = L(l.get(dr.idx));
      if (ends) y = Js.pt(q)[1]; else { double lo = Js.pt(l.get(dr.idx - 1))[1] + 2, hi2 = Js.pt(l.get(dr.idx + 1))[1] - 2; y = Math.max(lo, Math.min(hi2, y)); }
      q.set(0, (Object) Double.valueOf(hb)); q.set(1, (Object) Double.valueOf(y)); infoKey = ""; return;
    }
    Map<String, Object> k = item(dr.k == 0 ? "masts" : "mounts", dr.idx); if (k == null) { drag = null; return; }
    double lim = Math.min(limX / 2, beamHalf(n(k, "y", 0), dr.gx > 0)); double z = Math.max(-lim, Math.min(lim, in.shift ? lp[0] - dr.gx : snap5(lp[0] - dr.gx)));
    if (Math.abs(z) < 4) z = 0; k.put("z", Double.valueOf(z)); infoKey = "";
  }
  public void onPress(double mx, double my) {
    { sync(); if (!isMulti() && Plans.cutPress(this, dinv(mx, my))) return; if (!isMulti() && endPress(dinv(mx, my))) return; }
    if (tool.equals("view") || tool.equals("checks")) return;
    if (tool.equals("measure")) { double[] q = dinv(mx, my); if (mA == null || mB != null) { mA = q; mB = null; } else mB = q; return; }
    if (tool.equals("fort")) return;
    if (tool.equals("part")) { double[] q = dinv(mx, my); fortPlace(q[0]); return; }
    sync(); double[] lp = dinv(mx, my); double R = 10 / zoom;
    if (!isMulti() && in.shift && !in.ctrl && !tool.equals("rope") && !(tool.equals("bands") && (bpt || btp))) { msSeedHook(); flash("Multi-select ON: Shift+click adds / removes, drag moves the group, D duplicates, M leaves"); }
    if (isMulti()) { multiPress(lp, mx); return; }
    if (isRigTool(tool)) { rigPress(lp, mx); return; }
    if (tool.equals("rope")) { ropePress(lp); return; }
    if (tool.equals("ends")) { endsPress(lp); return; }
    if (tool.equals("win")) { windowPress(lp, mx); return; }
    if (tool.equals("anchor")) { anchorPress(lp); return; }
    if (tool.equals("bell")) { bellPress(lp); return; }
    if (tool.equals("sea")) { seaPress(lp); return; }
    if (tool.equals("bands")) { bandPress(lp); return; }
    if (tool.equals("mount")) { mountPress(lp, mx); return; }
    if (tool.equals("paint")) { paintPress(lp); return; }
    if (tool.equals("rail")) { railPress(lp); return; }
    if (tool.equals("beak")) { beakPress(lp); return; }
    if (tool.equals("batt")) { battPress(lp); return; }
    if (tool.equals("struct")) { structPress(lp); return; }
    if (tool.equals("addv")) {
      int bi = -1, bk = -1; double bd = 1e9, bx = 0, by = 0;
      for (int i = 0; i < count("blocks"); i++) { double[][] P = pts(i); for (int k = 0; k < P.length; k++) { double[] r = distSeg(lp[0], lp[1], P[k], P[(k + 1) % P.length]); if (r[0] < R * 1.2 && r[0] < bd) { bd = r[0]; bi = i; bk = k; bx = r[1]; by = r[2]; } } }
      if (bi < 0) return;
      List<Object> pl = L(blk(bi).get("pts")); if (pl.size() >= MAX_VERTS) { flash("Vertex limit reached (" + MAX_VERTS + ")"); return; }
      pushUndo(snap()); pl.add(bk + 1, Js.pt(snap5(bx), snap5(by)));
      if (!okBlock(bi, pts(bi))) { pl.remove(bk + 1); undo.remove(undo.size() - 1); flash("Too close to a corner"); return; }
      sel = bi; refresh(true); return;
    }
    if (tool.equals("delv")) {
      for (int i = 0; i < count("blocks"); i++) { double[][] P = pts(i); for (int k = 0; k < P.length; k++) {
        double[] p = P[k];
        if (Math.hypot(lp[0] - p[0], lp[1] - p[1]) < R * 1.2) {
          if (P.length <= 3) { flash("A block needs at least 3 vertices"); return; }
          pushUndo(snap()); List<Object> pl = L(blk(i).get("pts")); Object rm = pl.remove(k);
          if (!okBlock(i, pts(i))) { pl.add(k, rm); undo.remove(undo.size() - 1); flash("That would make the block too small"); return; }
          sel = i; refresh(true); return;
        } } }
      return;
    }
    // edit tool: vertex handle (any block, selected one first) -> stretch handle of the selected block -> block body
    double RV = 13 / zoom; int bi = -1, bk = -1; double bdd = 1e9;
    for (int i = 0; i < count("blocks"); i++) { double[][] P = pts(i); for (int k = 0; k < P.length; k++) { double dd = Math.hypot(lp[0] - P[k][0], lp[1] - P[k][1]) - (i == sel ? 4 / zoom : 0); if (dd < RV && dd < bdd) { bdd = dd; bi = i; bk = k; } } }
    if (bi >= 0) { sel = bi; Drag dr = new Drag(); dr.type = "v"; dr.idx = bi; dr.k = bk; dr.orig = snap(); dr.pts0 = Geo.copy(pts(bi)); drag = dr; infoKey = ""; return; }
    if (sel >= 0 && blk(sel) != null) {
      double[][] P = pts(sel);
      for (double[] h : stretchHandles(P)) if (Math.hypot(lp[0] - h[2], lp[1] - h[3]) < RV) { Drag dr = new Drag(); dr.type = "s"; dr.idx = sel; dr.hx = (int) h[0]; dr.hy = (int) h[1]; dr.bb = bbox(P); { double[] of = handleOff(P, h); dr.x0 = of[0]; dr.y0 = of[1]; } dr.orig = snap(); dr.pts0 = Geo.copy(P); drag = dr; return; }
    }
    int hit = -1; for (int i = 0; i < count("blocks"); i++) if (pointInPolyAny(pts(i), lp[0], lp[1])) hit = i;
    sel = hit; if (hit >= 0) { Drag dr = new Drag(); dr.type = "m"; dr.idx = hit; dr.g = lp; dr.orig = snap(); dr.pts0 = Geo.copy(pts(hit)); drag = dr; } infoKey = "";
  }

  // ---- structures
  public double[][] placeStruct(String name, double[] lp) {
    double[][] base = STRUCTS.get(name); if (base == null) return null;
    double[][][] best = { null }; double[] bo = { 0, 0 }; double[] bd = { 1e9 };
    class T { void at(double ox, double oy) {
        double[][] p = new double[base.length][]; for (int i = 0; i < p.length; i++) p[i] = new double[] { base[i][0] + ox, base[i][1] + oy }; p = normalizePoly(p);
        if (!okBlock(-1, p, false, true)) return; boolean touch = false; for (int i = 0; i < count("blocks"); i++) if (partsGap(p, pts(i)) <= 3) { touch = true; break; } if (!touch) return;
        double sc = Math.hypot(ox - lp[0], oy - lp[1]); if (sc < bd[0]) { bd[0] = sc; best[0] = p; bo[0] = ox; bo[1] = oy; } } }
    T t = new T(); int cx = (int) Math.round(lp[0]), cy = (int) Math.round(lp[1]);
    for (int ox = cx - 120; ox <= cx + 120; ox += 8) for (int oy = cy - 120; oy <= cy + 120; oy += 8) t.at(ox, oy);
    if (best[0] == null) return null;
    double bx = bo[0], by = bo[1]; for (double ox = bx - 7; ox <= bx + 7; ox++) for (double oy = by - 7; oy <= by + 7; oy++) t.at(ox, oy);
    return best[0];
  }
  public void structPress(double[] lp) {
    int hit = -1; for (int i = 0; i < count("blocks"); i++) if (b(blk(i), "st") && pointInPolyAny(pts(i), lp[0], lp[1])) hit = i;
    if (hit >= 0) { sel = hit; infoKey = ""; return; }
    if (count("blocks") >= MAX_BLOCKS) { flash("Block limit reached (" + MAX_BLOCKS + ")"); return; }
    if (count("blocks") == 0) { flash("Build a hull first"); return; }
    double[][] p = placeStruct(spreset, lp); if (p == null) { flash("No room for that structure near the click: click closer to the hull"); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("pts", ptsList(normalizePoly(p))); nb.put("mat", mat); nb.put("st", true); blocks().add(nb); sel = count("blocks") - 1; refresh(true);
  }

  // ---- balustrades
  int[] railHit(double[] lp) {                 // {index, end}
    double R = 12 / zoom; int best = -1, end = -1; List<Object> rs = list("rails");
    for (int i = 0; i < rs.size(); i++) { Map<String, Object> r = O(rs.get(i)); for (int e = 0; e < 2; e++) { double x = n(r, e == 0 ? "x0" : "x1"); double[] t = topAt(x); if (t != null && Math.hypot(lp[0] - x, lp[1] - (t[0] - n(r, "h"))) < R) { best = i; end = e; } } }
    if (best >= 0) return new int[] { best, end };
    for (int i = 0; i < rs.size(); i++) { Map<String, Object> r = O(rs.get(i)); if (lp[0] >= n(r, "x0") - 3 && lp[0] <= n(r, "x1") + 3) { double[] t = topAt(lp[0]); if (t != null && lp[1] <= t[0] + 5 && lp[1] >= t[0] - n(r, "h") - n(r, "eh") - 5) best = i; } }
    return new int[] { best, -1 };
  }
  /** the beakhead builder's handles: 0 where it joins the bow, 1 the tip of the head, 2 the tip of the bowsprit */
  public double[][] beakHandles() { if (!Beak.has(d)) return new double[0][]; Map<String, Object> q = Beak.p(d); return new double[][] { { n(q, "ax"), n(q, "ay") }, Beak.tip(d), Beak.spritTip(d) }; }
  public void beakPress(double[] lp) {
    double[][] hs = beakHandles(); int hit = -1; double bd = 14 / zoom; for (int i = 0; i < hs.length; i++) { if (i == 2 && !b(Beak.p(d), "sprit")) continue; double k = Math.hypot(hs[i][0] - lp[0], hs[i][1] - lp[1]); if (k < bd) { bd = k; hit = i; } }
    if (hit < 0) { flash(Beak.has(d) ? "Drag a ring: the bow joint, the tip of the head or the tip of the bowsprit" : "Press BUILD A BEAKHEAD on the right"); return; }
    Drag dr = new Drag(); dr.type = "bkh"; dr.e = hit; dr.snap = snap(); drag = dr;
  }
  public void beakDrag(Drag dr, double[] lp) {
    Map<String, Object> q = Beak.p(d); if (q == null) { drag = null; return; } double s = Beak.sgn(d), x = snap5(lp[0]), yy = snap5(lp[1]);
    if (dr.e == 0) { q.put("ax", x); q.put("ay", yy); }
    else if (dr.e == 1) { q.put("len", Math.max(20, s * (x - n(q, "ax")))); q.put("rise", n(q, "ay") - yy); }
    else { double[] h = Beak.spritHeel(d); double dx = s * (lp[0] - h[0]), dy = h[1] - lp[1]; q.put("sang", Math.round(Math.max(5, Math.min(60, Math.toDegrees(Math.atan2(dy, Math.max(1, dx)))))) * 1.0); q.put("slen", Math.max(40, Math.round(Math.hypot(dx, dy)))); }
    Beak.build(d); infoKey = "";
  }
  public void railPress(double[] lp) {
    int[] h = railHit(lp);
    if (h[0] >= 0) {
      if (in.ctrl) { pushUndo(snap()); list("rails").remove(h[0]); rsel = -1; refresh(true); return; }
      Map<String, Object> r = item("rails", h[0]); rsel = h[0]; infoKey = ""; Drag dr = new Drag(); dr.idx = h[0]; dr.snap = snap();
      if (h[1] >= 0) { dr.type = "rend"; dr.e = h[1]; } else { dr.type = "rmove"; dr.gx = lp[0]; dr.x0 = n(r, "x0"); dr.x1 = n(r, "x1"); } drag = dr; return;
    }
    if (count("rails") >= MAX_RAILS) { flash("Balustrade limit reached (" + MAX_RAILS + ")"); return; }
    double x = clamp(snap5(lp[0]), -limX, limX); double[] t = topAt(x);
    if (t == null || Math.abs(lp[1] - t[0]) > 70) { flash("Click on top of the hull or a sterncastle to start a balustrade, then drag"); return; }
    String sn = snap(); LinkedHashMap<String, Object> nr = new LinkedHashMap<>(rdef); nr.put("x0", x); nr.put("x1", x + 10); list("rails").add(nr); rsel = count("rails") - 1; infoKey = "";
    Drag dr = new Drag(); dr.type = "rend"; dr.idx = rsel; dr.e = 1; dr.snap = sn; dr.fresh = true; dr.ax = x; drag = dr;
  }

  // ---- batteries
  public boolean battLegal(int i) {
    Map<String, Object> r = item("batts", i); if (r == null) return true; double cx = (n(r, "x0") + n(r, "x1")) / 2, cy = (n(r, "y0") + n(r, "y1")) / 2;
    if (!inHull(cx, cy)) return false; if (!Dsg.battInside(d, r)) return false; return battsOk();
  }
  boolean battsOk() {
    List<Object> a = list("batts"); if (a.size() > MAX_BATTS) return false;
    for (Object o : a) { Map<String, Object> r = O(o); double w = n(r, "x1") - n(r, "x0"), h = n(r, "y1") - n(r, "y0"); if (w < BATT_MINSZ || h < BATT_MINSZ || w > BATT_MAXSZ || h > BATT_MAXSZ) return false; }
    for (int i = 0; i < a.size(); i++) for (int j = i + 1; j < a.size(); j++) { Map<String, Object> p = O(a.get(i)), q = O(a.get(j)); if (n(p, "x0") < n(q, "x1") - 0.5 && n(q, "x0") < n(p, "x1") - 0.5 && n(p, "y0") < n(q, "y1") - 0.5 && n(q, "y0") < n(p, "y1") - 0.5) return false; }
    return true;
  }
  Object[] battHit(double[] lp) {               // {index, edges bitmask or null}  edges: 1=x0 2=x1 4=y0 8=y1
    double R = 9 / zoom; List<Object> B = list("batts"); ArrayList<Integer> order = new ArrayList<>(); for (int i = 0; i < B.size(); i++) order.add(i);
    order.sort((a, b2) -> Boolean.compare(b2 == bsel, a == bsel));
    for (int i : order) {
      Map<String, Object> r = O(B.get(i)); double x0 = n(r, "x0"), x1 = n(r, "x1"), y0 = n(r, "y0"), y1 = n(r, "y1");
      boolean nx0 = Math.abs(lp[0] - x0) < R, nx1 = Math.abs(lp[0] - x1) < R, ny0 = Math.abs(lp[1] - y0) < R, ny1 = Math.abs(lp[1] - y1) < R, inX = lp[0] > x0 - R && lp[0] < x1 + R, inY = lp[1] > y0 - R && lp[1] < y1 + R;
      if (inX && inY && (nx0 || nx1 || ny0 || ny1)) { int e = (nx0 ? 1 : nx1 ? 2 : 0) | (ny0 ? 4 : ny1 ? 8 : 0); return new Object[] { i, e }; }
    }
    for (int i : order) { Map<String, Object> r = O(B.get(i)); if (lp[0] > n(r, "x0") && lp[0] < n(r, "x1") && lp[1] > n(r, "y0") && lp[1] < n(r, "y1")) return new Object[] { i, 0 }; }
    return null;
  }
  public void battPress(double[] lp) {
    Object[] h = battHit(lp); String sn = snap();
    if (h != null) {
      int i = (Integer) h[0], e = (Integer) h[1];
      if (in.ctrl) { pushUndo(sn); list("batts").remove(i); bsel = -1; refresh(true); return; }
      Map<String, Object> r = item("batts", i); bsel = i; infoKey = ""; Drag dr = new Drag(); dr.idx = i; dr.snap = sn;
      if (e != 0) { dr.type = "bres"; dr.k = e; dr.sx = (e & 1) != 0 ? n(r, "x0") - lp[0] : (e & 2) != 0 ? n(r, "x1") - lp[0] : 0; dr.x0 = (e & 4) != 0 ? n(r, "y0") - lp[1] : (e & 8) != 0 ? n(r, "y1") - lp[1] : 0; }
      else { dr.type = "bmov"; dr.gx = lp[0]; dr.x1 = lp[1]; dr.extra = Js.clone(r); } drag = dr; return;
    }
    if (count("batts") >= MAX_BATTS) { flash("Battery limit reached (" + MAX_BATTS + ")"); return; }
    double x = snap5(lp[0]), y = snap5(lp[1]); if (!inHull(x, y)) { flash("Click inside the hull (or a structure) to place a battery"); return; }
    boolean placed = false; double ox = 20, oy = 12;
    for (double[] s : new double[][] { { 20, 12 }, { 14, 9 }, { BATT_MINSZ / 2, BATT_MINSZ / 2 } }) {
      LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("x0", x - s[0]); nb.put("y0", y - s[1]); nb.put("x1", x + s[0]); nb.put("y1", y + s[1]); list("batts").add(nb);
      if (battLegal(count("batts") - 1)) { placed = true; ox = s[0]; oy = s[1]; break; } list("batts").remove(count("batts") - 1);
    }
    if (!placed) { flash("A battery must fit completely inside the hull or a structure (and not overlap another battery)"); return; }
    bsel = count("batts") - 1; infoKey = ""; Drag dr = new Drag(); dr.type = "bres"; dr.idx = bsel; dr.k = 2 | 8; dr.snap = sn; dr.sx = ox; dr.x0 = oy; drag = dr;
  }
  void battDrag(Drag dr, double[] lp) {
    Map<String, Object> r = item("batts", dr.idx); if (r == null) return;
    if (dr.type.equals("bmov")) { Map<String, Object> r0 = O(dr.extra); double dx = snap5(lp[0] - dr.gx), dy = snap5(lp[1] - dr.x1); r.put("x0", n(r0, "x0") + dx); r.put("x1", n(r0, "x1") + dx); r.put("y0", n(r0, "y0") + dy); r.put("y1", n(r0, "y1") + dy); return; }
    int e = dr.k; double X = snap5(lp[0] + dr.sx), Y = snap5(lp[1] + dr.x0);
    if ((e & 1) != 0) r.put("x0", Math.min(X, n(r, "x1") - BATT_MINSZ)); if ((e & 2) != 0) r.put("x1", Math.max(X, n(r, "x0") + BATT_MINSZ));
    if ((e & 4) != 0) r.put("y0", Math.min(Y, n(r, "y1") - BATT_MINSZ)); if ((e & 8) != 0) r.put("y1", Math.max(Y, n(r, "y0") + BATT_MINSZ));
    if (n(r, "x1") - n(r, "x0") > BATT_MAXSZ) { if ((e & 1) != 0) r.put("x0", n(r, "x1") - BATT_MAXSZ); else r.put("x1", n(r, "x0") + BATT_MAXSZ); }
    if (n(r, "y1") - n(r, "y0") > BATT_MAXSZ) { if ((e & 4) != 0) r.put("y0", n(r, "y1") - BATT_MAXSZ); else r.put("y1", n(r, "y0") + BATT_MAXSZ); }
  }
  void battRelease(Drag dr) {
    if (!battLegal(dr.idx)) { Map<String, Object> o = O(Js.parse(dr.snap)); d.put("batts", o.get("batts") == null ? new ArrayList<Object>() : o.get("batts")); flash("Not there: a battery must be completely inside the hull or a structure and cannot overlap another battery"); refresh(true); return; }
    if (!snap().equals(dr.snap)) { pushUndo(dr.snap); refresh(true); }
  }

  // ---- paint blocks
  static double paintRank(Map<String, Object> b, int i) { return (n(b, "z", 1) == 0 && b.get("z") != null ? 0 : 1000000) + i; }
  boolean paintCovered(int i, double x, double y) { List<Object> P = list("paint"); double r = paintRank(O(P.get(i)), i); for (int j = 0; j < P.size(); j++) if (j != i && paintRank(O(P.get(j)), j) > r && pointInPolyAny(Js.pts(O(P.get(j)).get("pts")), x, y)) return true; return false; }
  double[][] ppts(int i) { Map<String, Object> p = item("paint", i); if (p != null && p.get("fb") != null && td != null && i < td.paint.size()) return td.paint.get(i).pts; return p == null ? null : Js.pts(p.get("pts")); }
  public void paintPress(double[] lp) {
    List<Object> P = list("paint"); double R = 10 / zoom, RV = 13 / zoom;
    if (pmode.equals("addv")) {
      int bi = -1, bk = -1; double bd = 1e9, bx = 0, by = 0;
      for (int i = 0; i < P.size(); i++) { double[][] Q = ppts(i); for (int k = 0; k < Q.length; k++) { double[] r = distSeg(lp[0], lp[1], Q[k], Q[(k + 1) % Q.length]); if (r[0] < R * 1.2 && r[0] < bd && !paintCovered(i, r[1], r[2])) { bd = r[0]; bi = i; bk = k; bx = r[1]; by = r[2]; } } }
      if (bi < 0) return; List<Object> pl = L(O(P.get(bi)).get("pts")); if (pl.size() >= MAX_VERTS) { flash("Vertex limit reached (" + MAX_VERTS + ")"); return; }
      pushUndo(snap()); pl.add(bk + 1, Js.pt(snap5(bx), snap5(by)));
      if (!okBlock(-1, ppts(bi), true, false)) { pl.remove(bk + 1); undo.remove(undo.size() - 1); flash("Too close to a corner"); return; } psel = bi; refresh(true); return;
    }
    if (pmode.equals("delv")) {
      for (int i = 0; i < P.size(); i++) { double[][] Q = ppts(i); for (int k = 0; k < Q.length; k++) { double[] p = Q[k];
        if (Math.hypot(lp[0] - p[0], lp[1] - p[1]) < R * 1.2 && !paintCovered(i, p[0], p[1])) {
          if (Q.length <= 3) { flash("A block needs at least 3 vertices"); return; }
          pushUndo(snap()); List<Object> pl = L(O(P.get(i)).get("pts")); Object rm = pl.remove(k);
          if (!okBlock(-1, ppts(i), true, false)) { pl.add(k, rm); undo.remove(undo.size() - 1); flash("That would make the block too small"); return; } psel = i; refresh(true); return;
        } } }
      return;
    }
    int bi = -1, bk = -1; double bdd = 1e9;
    for (int i = 0; i < P.size(); i++) { double[][] Q = ppts(i); for (int k = 0; k < Q.length; k++) { double dd = Math.hypot(lp[0] - Q[k][0], lp[1] - Q[k][1]) - (i == psel ? 4 / zoom : 0); if (dd < RV && dd < bdd && !paintCovered(i, Q[k][0], Q[k][1])) { bdd = dd; bi = i; bk = k; } } }
    if (bi >= 0) { psel = bi; Drag dr = new Drag(); dr.paint = true; dr.type = "v"; dr.idx = bi; dr.k = bk; dr.orig = snap(); dr.pts0 = Geo.copy(ppts(bi)); drag = dr; infoKey = ""; return; }
    if (psel >= 0 && item("paint", psel) != null) {
      double[][] Q = ppts(psel);
      for (double[] h : stretchHandles(Q)) if (Math.hypot(lp[0] - h[2], lp[1] - h[3]) < RV) { Drag dr = new Drag(); dr.paint = true; dr.type = "s"; dr.idx = psel; dr.hx = (int) h[0]; dr.hy = (int) h[1]; dr.bb = bbox(Q); { double[] of = handleOff(Q, h); dr.x0 = of[0]; dr.y0 = of[1]; } dr.orig = snap(); dr.pts0 = Geo.copy(Q); drag = dr; return; }
    }
    int hit = -1;
    for (int i = 0; i < P.size(); i++) { Map<String, Object> bl = O(P.get(i)); if (pointInPolyAny(ppts(i), lp[0], lp[1]) && (hit < 0 || (zOf(bl) == 0 ? 0 : 1) >= (zOf(item("paint", hit)) == 0 ? 0 : 1))) hit = i; }
    if (hit >= 0 && !in.ctrl) { psel = hit; Drag dr = new Drag(); dr.paint = true; dr.type = "m"; dr.idx = hit; dr.g = lp; dr.orig = snap(); dr.pts0 = Geo.copy(ppts(hit)); drag = dr; infoKey = ""; return; }
    if (P.size() >= MAX_PAINT) { flash("Paint block limit reached (" + MAX_PAINT + ")"); return; }
    double[][] sh = PAINT_SHAPES.get(ppreset); if (sh == null) sh = PAINT_SHAPES.get("Panel");
    if (pwl) {
      double[] sp = hullSpan(lp[1]); if (sp == null) { flash("Click on the hull: the waterline is drawn across it at that height"); return; }
      double yb = -1e9; for (Block bl : td.blocks) for (double[] q : bl.pts) yb = Math.max(yb, q[1]); double wy = snap5(lp[1]), xa = Math.max(-limX + 2, Math.floor(sp[0]) - 40), xb = Math.min(limX - 2, Math.ceil(sp[1]) + 40); yb = Math.min(limY - 2, Math.max(yb + 30, wy + 60));
      double[][] wp = { { xa, wy }, { Math.round((xa + xb) / 2), wy }, { xb, wy }, { xb, yb }, { xa, yb } };
      if (P.size() >= MAX_PAINT) { flash("Paint block limit reached (" + MAX_PAINT + ")"); return; }
      if (!okBlock(-1, wp, true, false)) { flash("Cannot put a waterline there"); return; }
      Map<String, Object> pv = item("paint", psel); pushUndo(snap()); LinkedHashMap<String, Object> wb = new LinkedHashMap<>(); wb.put("pts", ptsList(wp)); wb.put("mat", pv != null && pv.get("mat") != null ? pv.get("mat") : mat);
      wb.put("tex", pv != null && pv.get("tex") != null ? pv.get("tex") : (Object) (-1.0)); wb.put("z", 1.0); wb.put("wl", 1.0); { int hbi = -1; double ba = -1; for (int bi2 = 0; bi2 < td.blocks.size(); bi2++) { double[][] bp = td.blocks.get(bi2).pts; if (bp != null && pointInPolyAny(bp, lp[0], lp[1]) && Math.abs(polyArea(bp)) > ba) { ba = Math.abs(polyArea(bp)); hbi = bi2; } } if (hbi >= 0) wb.put("hb", (double) hbi); } if (pv != null && pv.get("tint") != null) wb.put("tint", Js.clone(pv.get("tint")));
      P.add(wb); psel = P.size() - 1; pwl = false; refresh(true); return;
    }
    double[][] pts = new double[sh.length][]; for (int i = 0; i < pts.length; i++) pts[i] = new double[] { Math.round(sh[i][0] + lp[0]), Math.round(sh[i][1] + lp[1]) }; pts = normalizePoly(pts);
    Map<String, Object> prev = item("paint", psel);
    if (!okBlock(-1, pts, true, false)) { flash("Cannot put a paint block there"); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("pts", ptsList(pts)); nb.put("mat", prev != null && prev.get("mat") != null ? prev.get("mat") : mat);
    nb.put("tex", prev != null && prev.get("tex") != null ? prev.get("tex") : (Object) (-1.0)); nb.put("z", prev != null && prev.get("z") != null && n(prev, "z") == 0 ? 0.0 : 1.0);
    if (prev != null && prev.get("tint") != null) nb.put("tint", Js.clone(prev.get("tint")));
    P.add(nb); psel = P.size() - 1; refresh(true);
  }
  static double zOf(Map<String, Object> p) { return p.get("z") != null && n(p, "z") == 0 ? 0 : 1; }

  // ---- windows
  /** window strips: rows of windows along a line you drag out; drag the white dots to bend or turn it */
  public void stripPress(double[] lp, double mx) {
    List<Object> S = list("wstrips"); double tol = 9 / Math.max(0.2, zoom);
    Map<String, Object> cur = item("wstrips", wstrip);
    if (cur != null) { double[][] P = pts(Js.pts(cur.get("pts"))); for (int k = 0; k < P.length; k++) if (Math.hypot(lp[0] - P[k][0], lp[1] - P[k][1]) <= tol) { Drag dr = new Drag(); dr.type = "wsp"; dr.idx = wstrip; dr.k = k; dr.snap = snap(); dr.sx = mx; drag = dr; infoKey = ""; return; } }
    for (int i = S.size() - 1; i >= 0; i--) { double[][] P = Js.pts(O(S.get(i)).get("pts")); for (int k = 0; k + 1 < P.length; k++) if (segDist(lp[0], lp[1], P[k], P[k + 1]) <= tol) { wstrip = i; Drag dr = new Drag(); dr.type = "wsm"; dr.idx = i; dr.g = lp; dr.pts0 = Geo.copy(P); dr.snap = snap(); dr.sx = mx; drag = dr; infoKey = ""; return; } }
    if (S.size() >= MAX_WSTRIPS) { flash("Window strip limit reached (" + MAX_WSTRIPS + ")"); return; }
    if (!inHull(lp[0], lp[1])) { wstrip = -1; infoKey = ""; flash("Click on the hull and drag to lay out a strip of windows"); return; }
    Map<String, Object> last = cur != null ? cur : null; double w = last != null ? n(last, "w") : 14, hgt = last != null ? n(last, "h") : Math.round(14 * Art.WIN.get(0).h / Art.WIN.get(0).w), gap = last != null ? n(last, "gap") : 4, s = last != null ? n(last, "s") : 0;
    pushUndo(snap()); LinkedHashMap<String, Object> nw = new LinkedHashMap<>(); double x = Math.round(lp[0]), y = Math.round(lp[1]);
    nw.put("pts", Js.ptsList(new double[][] { { x, y }, { x + 90, y } })); nw.put("w", w); nw.put("h", hgt); nw.put("gap", gap); nw.put("s", s); nw.put("fl", last != null && b(last, "fl")); nw.put("turn", true);
    S.add(nw); wstrip = S.size() - 1; Drag dr = new Drag(); dr.type = "wsp"; dr.idx = wstrip; dr.k = 1; dr.snap = snap(); dr.sx = mx; dr.fresh = true; drag = dr; infoKey = ""; refresh(true);
  }
  static double segDist(double px, double py, double[] a, double[] b) { double dx = b[0] - a[0], dy = b[1] - a[1], l2 = dx * dx + dy * dy, t = l2 <= 0 ? 0 : Math.max(0, Math.min(1, ((px - a[0]) * dx + (py - a[1]) * dy) / l2)); return Math.hypot(px - (a[0] + t * dx), py - (a[1] + t * dy)); }
  static double[][] pts(double[][] p) { return p; }
  public void windowPress(double[] lp, double mx) {
    if (wmode == 1) { stripPress(lp, mx); return; }
    boolean in0 = inHull(lp[0], lp[1]); int hit = -1; double bd = 1e9; List<Object> W = list("windows");
    for (int i = 0; i < W.size(); i++) { Map<String, Object> w = O(W.get(i)); double dd = Math.hypot(lp[0] - n(w, "x"), lp[1] - n(w, "y")); if (dd <= Math.max(n(w, "w"), n(w, "h")) / 2 + 3 && dd < bd) { bd = dd; hit = i; } }
    if (hit >= 0) { win = hit; Drag dr = new Drag(); dr.type = "win"; dr.idx = hit; dr.snap = snap(); dr.sx = mx; drag = dr; infoKey = ""; return; }
    if (!in0) { win = -1; infoKey = ""; flash("Click on the hull to add a window"); return; }
    if (W.size() >= MAX_WINDOWS) { flash("Window limit reached (" + MAX_WINDOWS + ")"); return; }
    pushUndo(snap()); Map<String, Object> last = item("windows", win); double lw, lh, ls; boolean lf = false;
    if (last != null) { lw = n(last, "w"); lh = n(last, "h"); ls = n(last, "s"); lf = b(last, "fl"); } else { lw = 18; lh = Math.round(18 * Art.WIN.get(0).h / Art.WIN.get(0).w); ls = 0; }
    LinkedHashMap<String, Object> nw = new LinkedHashMap<>(); nw.put("x", (double) Math.round(lp[0])); nw.put("y", (double) Math.round(lp[1])); nw.put("w", lw); nw.put("h", lh); nw.put("s", ls); nw.put("fl", lf); W.add(nw); win = W.size() - 1; refresh(true);
  }

  // ---- sea gear: cranes and boats
  public static int seaInStore(int type) { return cp.Roster.R == null || cp.Shop.INFINITE ? 99 : cp.Roster.R.stock("gear:" + type); }
  int seaPlaced(int type, int except) { int n = 0; for (int k = 0; k < 2; k++) { String ln = k == 0 ? "cranes" : "boats"; for (int i = 0; i < count(ln); i++) if (k * 100 + i != except && (int) n(item(ln, i), "type") == type) n++; } return n; }
  /** click a crane or a boat to pick it; click over a deck to stand the chosen piece on the highest deck there (Interior.seaWhy) */
  public void seaPress(double[] lp) {
    int hit = -1; double bd = 1e9;
    for (int k = 0; k < 2; k++) { String ln = k == 0 ? "cranes" : "boats"; for (int i = 0; i < count(ln); i++) { Map<String, Object> g = item(ln, i); double d = Math.hypot(n(g, "x") - lp[0], n(g, "y") - 8 - lp[1]); if (d < 10 && d < bd) { bd = d; hit = k * 100 + i; } } }
    if (hit >= 0) { seaSel = hit; seaType = (int) n(seaItem(hit), "type"); infoKey = ""; return; }
    boolean crane = Smiths.isCrane(seaType); String ln = crane ? "cranes" : "boats";
    if (count(ln) >= (crane ? Interior.MAX_CRANES : Interior.MAX_BOATS)) { flash((crane ? "Crane" : "Boat") + " limit reached (" + (crane ? Interior.MAX_CRANES : Interior.MAX_BOATS) + ")"); return; }
    if (seaPlaced(seaType, -1) >= seaInStore(seaType)) { flash("There is no " + Smiths.SEA[seaType][0] + " in the ship's stores: have a smith make one (SMITH, tab SEA GEAR)."); return; }
    sync(); String why = Interior.seaWhy(td, lp[0], seaType, -1); if (why != null) { flash(why); return; }
    double f = Interior.seaFloor(td, lp[0]); pushUndo(snap()); LinkedHashMap<String, Object> ng = new LinkedHashMap<>(); ng.put("x", (double) Math.round(lp[0])); ng.put("y", (double) Math.round(f)); ng.put("type", (double) seaType); list(ln).add(ng); seaSel = (crane ? 0 : 100) + list(ln).size() - 1; refresh(true);
  }
  // ---- bells
  /** how many bells of a kind the stores hold (made by a smith): a yard with no game behind it holds as many as you like */
  public static int bellsInStore(int type) { return cp.Roster.R == null || cp.Shop.INFINITE && type < Smiths.VOODOO_FROM ? 99 : cp.Roster.R.stock("bell:" + type); }
  int bellsPlaced(int type, int except) { int n = 0; for (int i = 0; i < count("bells"); i++) if (i != except && (int) n(item("bells", i), "type") == type) n++; return n; }
  /** click a bell to pick it; click on a deck's air to hang the chosen bell there (its body centred on the click): it must be within reach of a hand from the deck below (Interior.bellWhy) */
  /** the nearest place to (x, y) where a bell of this kind hangs well (straight up or down from the click), or null */
  public double[] bellFit(double x, double y, int type) {
    if (td == null) return null;
    for (double dy = 0; dy <= 150; dy += 3) for (int sg = -1; sg <= 1; sg += 2) { if (dy == 0 && sg == 1) continue; double yy = y + sg * dy; if (Interior.bellWhy(td, x, yy, type) == null) return new double[] { Math.round(x), Math.round(yy) }; }
    return null;
  }
  public void bellPress(double[] lp) {
    List<Object> B = list("bells"); int hit = -1; double bd = 1e9;
    for (int i = 0; i < B.size(); i++) { Map<String, Object> b = item("bells", i); double h = (Double) Smiths.BELLS[(int) n(b, "type")][3], d = Math.hypot(n(b, "x") - lp[0], n(b, "y") + 8 - lp[1]); if (d < h / 2 + 12 && d < bd) { bd = d; hit = i; } }
    if (hit >= 0) { belSel = hit; belType = (int) n(item("bells", hit), "type"); infoKey = ""; Drag dr = new Drag(); dr.type = "bell"; dr.idx = hit; dr.snap = snap(); dr.orig = dr.snap; drag = dr; return; }
    if (B.size() >= MAX_BELLS) { flash("Bell limit reached (" + MAX_BELLS + ")"); return; }
    if (bellsPlaced(belType, -1) >= bellsInStore(belType)) { flash("There is no " + Smiths.BELLS[belType][0] + " in the ship's stores: " + (belType >= Smiths.VOODOO_FROM ? "only a raid on a voodoo ship wins one." : "have a smith cast one (SMITH, tab BELLS)."));  return; }
    sync(); double[] fit = bellFit(lp[0], lp[1], belType); if (fit == null) { flash(Interior.bellWhy(td, lp[0], lp[1], belType)); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("x", fit[0]); nb.put("y", fit[1]); nb.put("type", (double) belType); B.add(nb); belSel = B.size() - 1; refresh(true);
  }

  // ---- anchors
  /** click an anchor to pick it; click the hull to hang a new one there (at the hawse: near the bow or the stern) */
  public void anchorPress(double[] lp) {
    List<Object> A = list("anchors"); int hit = -1; double bd = 1e9; for (int i = 0; i < A.size(); i++) { Map<String, Object> a = item("anchors", i); double sz = n(a, "size", 1), d = Math.hypot(n(a, "x") - lp[0], n(a, "y") + 0.45 * Anchors.of((int) n(a, "type")).px() * sz - lp[1]); if (d < Anchors.of((int) n(a, "type")).px() * sz * 0.6 + 8 && d < bd) { bd = d; hit = i; } }
    if (hit >= 0) { ancSel = hit; ancType = (int) n(item("anchors", hit), "type"); ancSize = n(item("anchors", hit), "size", 1); infoKey = ""; return; }
    if (!inHull(lp[0], lp[1])) { ancSel = -1; infoKey = ""; flash("Click on the hull to hang an anchor at its hawse (bow or stern)"); return; }
    if (A.size() >= MAX_ANCHORS) { flash("Anchor limit reached (" + MAX_ANCHORS + ")"); return; }
    String why = YardProfile.cur.anchorWhy(ancType, ancSize); if (why != null) { flash(Anchors.of(ancType).name + ": " + why); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> na = new LinkedHashMap<>(); na.put("x", (double) Math.round(lp[0])); na.put("y", (double) Math.round(lp[1])); na.put("type", (double) ancType); na.put("size", ancSize); A.add(na); ancSel = A.size() - 1; refresh(true);
  }

  // ---- cannons
  public void mountPress(double[] lp, double mx) {
    List<Object> M = list("mounts"); list("bands");
    for (int i = 0; i < M.size(); i++) {
      Map<String, Object> m = O(M.get(i)); Cannon cn = CANNONS[(int) n(m, "type")];
      if (!Lay.onActive(d, n(m, "z", 0))) continue;
      boolean hitM = m.get("band") != null ? Math.hypot(lp[0] - n(m, "x"), lp[1] - n(m, "y")) < portSize(cn) / 2 + 4 : Math.hypot(lp[0] - n(m, "x"), lp[1] - (n(m, "y") - 8)) < 16;
      if (hitM) {
        selMount = i; infoKey = "";
        if (in.ctrl) { pushUndo(snap()); M.remove(i); selMount = -1; refresh(true); return; }
        Drag dr = new Drag(); dr.type = "mount"; dr.idx = i; dr.snap = snap(); dr.sx = mx; drag = dr; return;
      }
    }
    mountPlace(lp);
  }
  /** put a new gun of the chosen type at the click: on a side band (a port) or on top of the hull; on the layer being edited */
  public void mountPlace(double[] lp) {
    List<Object> M = list("mounts"); list("bands"); double lz = Lay.activeZ(d);
    boolean inH = inHull(lp[0], lp[1]); int inBand = -1;
    for (int i = 0; i < td.bands.size(); i++) { Band bd = td.bands.get(i); if (Jx.tr(bd.dc)) continue; if (inH && (!bd.gs || (lp[0] >= bd.x0 && lp[0] <= bd.x1)) && (!Jx.def(bd.ea) || lp[0] >= bd.ea) && (!Jx.def(bd.eb) || lp[0] <= bd.eb) && Math.abs(lp[1] - Bands.yAt(bd, lp[0])) <= Bands.tAt(bd, lp[0]) / 2) inBand = i; }
    { String gw = YardProfile.cur.gunWhy(gun); if (gw != null) { flash(gw); return; } }
    if (inBand >= 0) {
      if (M.size() >= MAX_MOUNTS) { flash("Cannon limit reached (" + MAX_MOUNTS + ")"); return; }
      { int ld = td.bands.get(inBand).lid; if (ld >= 5 && ld <= 8) { flash("This port is for " + (ld == 5 ? "oars" : ld == 6 ? "ropes and cables" : ld == 7 ? "cargo and ballast (it stays shut)" : "muskets") + ", not for cannons. Change the port lid first."); return; } }
      if (CANNONS[gun].sideSet && !CANNONS[gun].side) { flash(CANNONS[gun].name + " is too big for a gun port: click the deck"); return; }
      double x = snap5(lp[0]); LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", x); nm.put("y", Bands.yAt(td.bands.get(inBand), x)); nm.put("type", (double) gun); nm.put("band", (double) inBand); if (lz != 0) nm.put("z", lz);
      String why = mountCheck(nm); if (!why.isEmpty()) { flash(why); return; }
      pushUndo(snap()); M.add(nm); refresh(true); return;
    }
    if (fort != null) {                                                     // a fort's gun stands on any floor, wall top, roof or the ground: where it was clicked, drawn to the nearest surface
      if (M.size() >= MAX_MOUNTS) { flash("Cannon limit reached (" + MAX_MOUNTS + ")"); return; }
      LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", snap5(lp[0])); nm.put("y", fortStandY(snap5(lp[0]), lp[1])); nm.put("z", 0.0); nm.put("type", (double) gun); nm.put("dir", fortDir); pushUndo(snap()); M.add(nm); selMount = M.size() - 1; refresh(true); return;
    }
    double[] t = topAt(lp[0]);
    if (t == null || Math.abs(lp[1] - t[0]) > 60) { flash("Click on top of the hull to place a cannon"); return; }
    if (M.size() >= MAX_MOUNTS) { flash("Cannon limit reached (" + MAX_MOUNTS + ")"); return; }
    LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", snap5(lp[0])); nm.put("y", t[0]); nm.put("type", (double) gun); if (lz != 0) nm.put("z", lz);
    String why = mountCheck(nm); if (!why.isEmpty()) { flash(why); return; }
    pushUndo(snap()); M.add(nm); refresh(true);
  }
  /** the way new fort guns face: 1 shoots right, -1 left */
  public double fortDir = 1;
  /** the surface a fort gun clicked at (x, y) stands on: a deck, the top of whatever is there, or the ground, whichever is nearest and within 70 px; else the click itself */
  public double fortStandY(double x, double y) {
    double best = Math.round(y), bd = 70; sync();
    double[] t = topAt(x); if (t != null && Math.abs(t[0] - y) < bd) { bd = Math.abs(t[0] - y); best = t[0]; }
    if (fort != null) { double gy = -fort.height(x); if (Math.abs(gy - y) < bd) { bd = Math.abs(gy - y); best = gy; } }
    for (Design.Deck k : td.decks) if (x >= k.x0 && x <= k.x1 && Math.abs(k.y - y) < bd) { bd = Math.abs(k.y - y); best = k.y; }
    return Math.round(best);
  }
  public double rowGap = 0;       // px added between two ports (0 = as close as the rules allow)
  public double rowStep(Cannon t) { return portSize(t) + 2 + rowGap; }

  /** mountProblem of the design with one more mount */
  public String mountCheck(Map<String, Object> extra) {
    if (fort != null) return "";
    LinkedHashMap<String, Object> t = new LinkedHashMap<>(); t.put("blocks", d.get("blocks")); t.put("bands", list("bands")); ArrayList<Object> ms = new ArrayList<>(list("mounts")); if (extra != null) ms.add(extra); t.put("mounts", ms);
    String all = Dsg.mountProblem(t); if (extra == null || all.isEmpty()) return all;
    t.put("mounts", new ArrayList<Object>(list("mounts"))); String before = Dsg.mountProblem(t);   // a problem the ship already had is not the new gun's fault
    return all.equals(before) ? "" : all;
  }

  // ---- bands
  /** the x range a band covers on the hull (where its details are laid out) */
  double[] detailRange(int bi) {
    sync(); double lo = 1e18, hi = -1e18; for (Bands.Poly q : Bands.polys(td.blocks, td.bands)) if (q.bi == bi) for (double[] p : q.pts) { lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); }
    return lo > hi ? null : new double[] { lo, hi };
  }
  public void bandPress(double[] lp) {
    List<Object> B = list("bands"); boolean inH = inHull(lp[0], lp[1]); int hit = -1; double hbest = 1e9;
    for (int i = 0; i < B.size(); i++) { Band bd = td.bands.get(i); double hf = Dsg.bandHalfAt(bd, lp[0]); if (inH && Math.abs(lp[1] - Bands.yAt(bd, lp[0])) <= hf + 2 && hf < hbest) { hbest = hf; hit = i; } }
    Map<String, Object> sb = item("bands", band);
    if (sb != null && n(sb, "vt", 0) > 0 && !bpt && !btp && band >= 0 && band < td.bands.size()) {     // grab a rib / channel / ladder of the selected band to slide it along the band
      Band tb = td.bands.get(band); double[] xr = detailRange(band);
      if (xr != null) { double[] bx = Bands.detailXs(tb, xr); int bestI = -1; double bestD = 1e9;
        for (int i = 0; i < bx.length; i++) { double px = bx[i] + (tb.vo != null && i < tb.vo.length ? tb.vo[i] : 0), py = Bands.yAt(tb, px), dx = Math.abs(lp[0] - px), dy = Math.abs(lp[1] - py); double hw = Math.max(5, tb.vt == 2 ? tb.vw * 3 : tb.vt == 3 ? tb.vw * 1.2 : tb.vw / 2) + 5 / zoom, hh = Math.max(tb.vh / 2, 6);
          if (dx <= hw && dy <= hh && dx < bestD) { bestD = dx; bestI = i; } }
        if (bestI >= 0) { Drag dr = new Drag(); dr.type = "vdet"; dr.idx = band; dr.k = bestI; dr.snap = snap(); dr.x0 = lp[0]; dr.px0 = (tb.vo != null && bestI < tb.vo.length ? tb.vo[bestI] : 0); drag = dr; infoKey = ""; return; } }
    }
    if ((bpt || btp) && sb != null && sb.get("trim") != null) { bpt = btp = false; infoKey = ""; flash("A golden trim is not curved or tapered: rotate it instead"); }
    if (bpt && sb != null) {
      List<Object> pl = L(sb.get("pts")); if (pl == null) pl = new ArrayList<>(); int near = -1; Band tb = td.bands.get(band);
      for (int i = 0; i < pl.size(); i++) { double[] q = Js.pt(pl.get(i)); if (Math.hypot(lp[0] - q[0], lp[1] - Bands.yAt(tb, q[0])) < 11 / zoom) near = i; }
      if (near >= 0 && in.shift) { pushUndo(snap()); pl.remove(near); if (pl.size() < 2) sb.remove("pts"); reseatMounts(); bpoint = -1; refresh(true); return; }
      if (near >= 0) { bpoint = near; Drag dr = new Drag(); dr.type = "bpt"; dr.idx = band; dr.k = near; dr.snap = snap(); drag = dr; infoKey = ""; return; }
      if (Math.abs(lp[1] - Bands.yAt(tb, lp[0])) <= n(sb, "t") / 2 + 4) {
        if (pl.size() >= 40) { flash("Control point limit reached (40)"); return; }
        pushUndo(snap()); ensureBandExtents(sb);
        if (L(sb.get("pts")) == null || L(sb.get("pts")).isEmpty()) { sync(); double[] sp = hullSpan(n(sb, "y")); if (sp == null) sp = new double[] { n(sb, "x0"), n(sb, "x1") }; ArrayList<Object> np = new ArrayList<>(); np.add(Js.pt(Math.round(sp[0]), 0)); np.add(Js.pt(Math.round(sp[1]), 0)); sb.put("pts", np); }
        pl = L(sb.get("pts")); double x = Math.round(lp[0]), dy = Math.round(Bands.splineAt(Js.pts(pl), x)); int at = -1; for (int i = 0; i < pl.size(); i++) if (Js.pt(pl.get(i))[0] > x) { at = i; break; } if (at < 0) at = pl.size();
        if ((at > 0 && x - Js.pt(pl.get(at - 1))[0] < 4) || (at < pl.size() && Js.pt(pl.get(at))[0] - x < 4)) { undo.remove(undo.size() - 1); flash("Too close to another point"); return; }
        pl.add(at, Js.pt(x, dy)); bpoint = at; Drag dr = new Drag(); dr.type = "bpt"; dr.idx = band; dr.k = at; dr.snap = snap(); drag = dr; refresh(true); return;
      }
    }
    if (btp && sb != null) {
      List<Object> tp = L(sb.get("tp")); if (tp == null) tp = new ArrayList<>(); int near = -1; Band tb = td.bands.get(band);
      for (int i = 0; i < tp.size(); i++) { double[] q = Js.pt(tp.get(i)); if (Math.hypot(lp[0] - q[0], lp[1] - (Bands.yAt(tb, q[0]) - Bands.tAt(tb, q[0]) / 2)) < 11 / zoom) near = i; }
      if (near >= 0 && in.shift) { pushUndo(snap()); tp.remove(near); if (tp.size() < 2) sb.remove("tp"); tpoint = -1; refresh(true); return; }
      if (near >= 0) { tpoint = near; Drag dr = new Drag(); dr.type = "tpt"; dr.idx = band; dr.k = near; dr.snap = snap(); dr.x0 = lp[0]; dr.y0 = lp[1]; dr.px0 = Js.pt(tp.get(near))[0]; dr.th0 = Bands.tAt(tb, dr.px0); drag = dr; infoKey = ""; return; }
      if (Math.abs(lp[1] - Bands.yAt(tb, lp[0])) <= Dsg.bandHalfAt(tb, lp[0]) + 4) {
        if (tp.size() >= 40) { flash("Thickness point limit reached (40)"); return; }
        pushUndo(snap()); ensureBandExtents(sb);
        if (L(sb.get("tp")) == null || L(sb.get("tp")).isEmpty()) { sync(); double[] sp = hullSpan(n(sb, "y")); if (sp == null) sp = new double[] { n(sb, "x0"), n(sb, "x1") }; ArrayList<Object> np = new ArrayList<>(); np.add(Js.pt(Math.round(sp[0]), 0)); np.add(Js.pt(Math.round(sp[1]), 0)); sb.put("tp", np); }
        tp = L(sb.get("tp")); double x = Math.round(lp[0]), dt = Math.round(Bands.splineAt(Js.pts(tp), x)); int at = -1; for (int i = 0; i < tp.size(); i++) if (Js.pt(tp.get(i))[0] > x) { at = i; break; } if (at < 0) at = tp.size();
        if ((at > 0 && x - Js.pt(tp.get(at - 1))[0] < 4) || (at < tp.size() && Js.pt(tp.get(at))[0] - x < 4)) { undo.remove(undo.size() - 1); flash("Too close to another point"); return; }
        tp.add(at, Js.pt(x, dt)); tpoint = at; Drag dr = new Drag(); dr.type = "tpt"; dr.idx = band; dr.k = at; dr.snap = snap(); dr.x0 = lp[0]; dr.y0 = lp[1]; dr.px0 = x; dr.th0 = Bands.tAt(td.bands.get(band), x); drag = dr; refresh(true); return;
      }
    }
    if (sb != null && !b(sb, "gs") && (sb.get("ea") != null || sb.get("eb") != null) && !bpt && !btp) for (int e = 0; e < 2; e++) {
      Object xo = sb.get(e == 1 ? "eb" : "ea"); if (xo == null) continue; double x = n(xo, 0);
      if (Math.hypot(lp[0] - x, lp[1] - Bands.yAt(td.bands.get(band), x)) < 13 / zoom) { Drag dr = new Drag(); dr.type = "bend2"; dr.idx = band; dr.e = e; dr.snap = snap(); drag = dr; infoKey = ""; return; }
    }
    if (sb != null && b(sb, "gs") && !bpt && !btp) for (int e = 0; e < 2; e++) {
      double x = n(sb, e == 1 ? "x1" : "x0"), y = Bands.yAt(td.bands.get(band), x);
      if (Math.hypot(lp[0] - x, lp[1] - y) < 13 / zoom) { Drag dr = new Drag(); dr.type = "bend"; dr.idx = band; dr.e = e; dr.snap = snap(); drag = dr; infoKey = ""; return; }
    }
    if (hit >= 0) { band = hit; bcol = (int) n(item("bands", hit), "c", 0); bpoint = -1; tpoint = -1; Drag dr = new Drag(); dr.type = "band"; dr.idx = hit; dr.snap = snap(); drag = dr; infoKey = ""; return; }
    if (!inH) { band = -1; infoKey = ""; flash("Click on the hull to add a band"); return; }
    int nSide = 0, nDeco = 0, nGs = 0; for (Object o : B) { Map<String, Object> k = O(o); if (b(k, "gs")) nGs++; else if (b(k, "dc")) nDeco++; else nSide++; if (b(k, "dc") && b(k, "gs")) nDeco++; }
    nSide = 0; nDeco = 0; nGs = 0; for (Object o : B) { Map<String, Object> k = O(o); if (b(k, "dc")) nDeco++; if (!b(k, "dc") && !b(k, "gs")) nSide++; if (b(k, "gs")) nGs++; }
    if (bkind == 4 && YardProfile.cur.trimWhy(Art.TRIM.get(btrim).name) != null) { flash(YardProfile.cur.trimWhy(Art.TRIM.get(btrim).name)); return; }
    if (bkind == 3 && nGs >= MAX_GSEG) { flash("Gun segment limit reached (" + MAX_GSEG + ")"); return; }
    if (bkind == 0 && nSide >= MAX_BANDS) { flash("Side band limit reached (" + MAX_BANDS + "). Switch 'New bands' to a decoration type for more"); return; }
    if (((bkind > 0 && bkind < 3) || bkind == 4) && nDeco >= MAX_DECO) { flash("Decoration band limit reached (" + MAX_DECO + ")"); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); double yy = Math.round(lp[1]);
    if (bkind == 3) {
      double[] sp = hullSpan(lp[1]); if (sp == null) sp = new double[] { lp[0] - 50, lp[0] + 50 }; double cx = Math.round(lp[0]); double x0 = Math.max(Math.round(sp[0]), cx - 50), x1 = Math.min(Math.round(sp[1]), cx + 50);
      if (x1 - x0 < 30) { x0 = Math.round(sp[0]); x1 = Math.round(sp[1]); } nb.put("y", yy); nb.put("t", 24.0); nb.put("c", (double) bcol); nb.put("gs", 1.0); nb.put("x0", x0); nb.put("x1", x1);
    } else if (bkind == 4) { nb.put("y", yy); nb.put("t", clamp(Math.round(Art.TRIM.get(btrim).h), 6, 64)); nb.put("c", (double) bcol); nb.put("dc", 1.0); nb.put("trim", (double) btrim); }
    else if (bkind == 0) { nb.put("y", yy); nb.put("t", 24.0); nb.put("c", (double) bcol); }
    else if (bkind == 1) { nb.put("y", yy); nb.put("t", 6.0); nb.put("c", (double) bcol); nb.put("dc", 1.0); }
    else { nb.put("y", yy); nb.put("t", 4.0); nb.put("c", (double) bcol); nb.put("dc", 1.0); nb.put("zz", 1.0); nb.put("zl", 16.0); nb.put("zh", 8.0); }
    B.add(nb); band = B.size() - 1; refresh(true);
  }

  // ---- dragging
  public void onDrag(double mx, double my) {
    Drag dr = drag; double[] lp = dinv(mx, my); sync();
    if (dr.type.equals("bell")) { Map<String, Object> bm = item("bells", dr.idx); if (bm == null) { drag = null; return; } double[] f = bellFit(lp[0], lp[1], (int) n(bm, "type")); if (f != null) { bm.put("x", f[0]); bm.put("y", f[1]); infoKey = ""; } return; }
    if (dr.type.equals("plan")) { Plans.drag(this, dr, lp); return; }
    if (dr.type.equals("cut")) { Plans.cutDrag(this, dr, lp); return; }
    if (dr.type.equals("endz") || dr.type.equals("endh") || dr.type.equals("endw") || dr.type.equals("endp")) { endDrag(dr, lp); return; }
    if (dr.type.equals("mmove") || dr.type.equals("mbox")) { multiDrag(dr, lp); return; }
    if (rigDrag(dr, lp, mx)) return;
    if (dr.type.equals("bres") || dr.type.equals("bmov")) { battDrag(dr, lp); return; }
    if (dr.type.equals("mount")) {
      if (!dr.moved && Math.abs(mx - dr.sx) > 6) dr.moved = true;
      if (dr.moved) {
        Map<String, Object> m = item("mounts", dr.idx); if (m == null) { drag = null; return; }
        if (m.get("band") != null && item("bands", (int) n(m, "band")) != null) {
          Band bd = td.bands.get((int) n(m, "band")); double[] sp = hullSpan(n(m, "y")); double h = portSize(CANNONS[(int) n(m, "type")]) / 2;
          if (sp != null) { double nx = clamp(snap5(lp[0]), sp[0] + h, sp[1] - h); m.put("x", nx); m.put("y", Bands.yAt(bd, nx)); }
        } else if (fort != null) { m.put("x", clamp(snap5(lp[0]), -limX, limX)); m.put("y", fortStandY(n(m, "x"), lp[1] + 8)); }
        else { double nx = clamp(snap5(lp[0]), -limX, limX); if (topAt(nx) != null) { m.put("x", nx); reseatMounts(); } }
      }
      return;
    }
    if (dr.type.equals("wsp") || dr.type.equals("wsm")) {
      Map<String, Object> st = item("wstrips", dr.idx); if (st == null) return; double[][] P = Js.pts(st.get("pts"));
      if (dr.type.equals("wsp")) { if (!dr.moved && Math.abs(mx - dr.sx) > 3) dr.moved = true; P[dr.k] = new double[] { Math.round(lp[0]), Math.round(lp[1]) }; }
      else { double dx = Math.round(lp[0] - dr.g[0]), dy = Math.round(lp[1] - dr.g[1]); for (int k = 0; k < P.length; k++) P[k] = new double[] { dr.pts0[k][0] + dx, dr.pts0[k][1] + dy }; }
      st.put("pts", Js.ptsList(P)); refresh(false); return;
    }
    if (dr.type.equals("win")) {
      if (!dr.moved && Math.abs(mx - dr.sx) > 4) dr.moved = true; Map<String, Object> w = item("windows", dr.idx);
      if (dr.moved && w != null) { double nx = Math.round(lp[0]), ny = Math.round(lp[1]); if (inHull(nx, ny)) { w.put("x", nx); w.put("y", ny); } }
      return;
    }
    if (dr.type.equals("bend2")) {
      Map<String, Object> bd = item("bands", dr.idx); if (bd == null || b(bd, "gs")) return; double lo = 1e9, hi = -1e9;
      for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == dr.idx) { lo = Math.min(lo, n(m, "x") - 6); hi = Math.max(hi, n(m, "x") + 6); } }
      if (dr.e == 0) bd.put("ea", (double) Math.round(clamp(lp[0], -limX, Math.min(bd.get("eb") != null ? n(bd, "eb") - 20 : limX, lo)))); else bd.put("eb", (double) Math.round(clamp(lp[0], Math.max(bd.get("ea") != null ? n(bd, "ea") + 20 : -limX, hi), limX)));
      return;
    }
    if (dr.type.equals("bend")) {
      Map<String, Object> bd = item("bands", dr.idx); if (bd == null || !b(bd, "gs")) return; double lo = 1e9, hi = -1e9;
      for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == dr.idx) { lo = Math.min(lo, n(m, "x") - 6); hi = Math.max(hi, n(m, "x") + 6); } }
      if (dr.e == 0) bd.put("x0", (double) Math.round(clamp(lp[0], -limX, Math.min(n(bd, "x1") - 20, lo)))); else bd.put("x1", (double) Math.round(clamp(lp[0], Math.max(n(bd, "x0") + 20, hi), limX)));
      return;
    }
    if (dr.type.equals("band")) {
      Map<String, Object> bd = item("bands", dr.idx); if (bd == null) return;
      if (bd.get("par") != null) { sync(); Band tb = td.bands.get(dr.idx), pb = tb.parent; if (pb == null) return; double off = lp[1] - Bands.yAt(pb, lp[0]), half = Bands.tAt(pb, lp[0]) / 2 + Bands.tAt(tb, lp[0]) / 2, ng = Math.max(0, Math.min(80, Math.round(Math.abs(off) - half))); double ns = off < 0 ? -1 : 1; if (ng != n(bd, "pg", 0) || ns != n(bd, "ps", 1)) { dr.moved = true; bd.put("pg", ng); bd.put("ps", ns); } return; }
      double ny = Math.round(lp[1] - (Bands.yAt(td.bands.get(dr.idx), lp[0]) - n(bd, "y")));
      if (ny != n(bd, "y")) { dr.moved = true; bd.put("y", ny); sync(); Band tb = td.bands.get(dr.idx); for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == dr.idx) m.put("y", Bands.yAt(tb, n(m, "x"))); } }
      return;
    }
    if (dr.type.equals("vdet")) {
      Map<String, Object> bd = item("bands", dr.idx); if (bd == null) return; List<Object> vo = L(bd.get("vo")); if (vo == null) { vo = new ArrayList<>(); bd.put("vo", vo); }
      while (vo.size() <= dr.k) vo.add(0.0); vo.set(dr.k, (double) Math.round(clamp(dr.px0 + (lp[0] - dr.x0), -300, 300))); dr.moved = true; sync(); return;
    }
    if (dr.type.equals("tpt")) {
      Map<String, Object> bd = item("bands", dr.idx); List<Object> tp = bd == null ? null : L(bd.get("tp")); if (tp == null || dr.k >= tp.size()) return; List<Object> q = L(tp.get(dr.k));
      double lo = dr.k > 0 ? Js.pt(tp.get(dr.k - 1))[0] + 3 : -limX, hi2 = dr.k < tp.size() - 1 ? Js.pt(tp.get(dr.k + 1))[0] - 3 : limX;
      double qx = Math.round(clamp(dr.px0 + (lp[0] - dr.x0), lo, hi2)); q.set(0, qx);
      double th = clamp(dr.th0 + 2 * (dr.y0 - lp[1]), 1, 140); q.set(1, (double) Math.round(clamp(th - n(bd, "t") - Bands.tPar(td.bands.get(dr.idx), qx), -200, 200)));
      return;
    }
    if (dr.type.equals("bpt")) {
      Map<String, Object> bd = item("bands", dr.idx); List<Object> pl = bd == null ? null : L(bd.get("pts")); if (pl == null || dr.k >= pl.size()) return; List<Object> q = L(pl.get(dr.k));
      double lo = dr.k > 0 ? Js.pt(pl.get(dr.k - 1))[0] + 3 : -limX, hi = dr.k < pl.size() - 1 ? Js.pt(pl.get(dr.k + 1))[0] - 3 : limX;
      double qx = Math.round(clamp(lp[0], lo, hi)); q.set(0, qx); q.set(1, (double) Math.round(clamp(lp[1] - n(bd, "y") - Bands.parab(td.bands.get(dr.idx), qx), -300, 300)));
      sync(); Band tb = td.bands.get(dr.idx); for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == dr.idx) m.put("y", Bands.yAt(tb, n(m, "x"))); }
      return;
    }
    if (dr.type.equals("bkh")) { beakDrag(dr, lp); return; }
    if (dr.type.equals("rend") || dr.type.equals("rmove")) {
      Map<String, Object> r = item("rails", dr.idx); if (r == null) { drag = null; return; }
      if (dr.type.equals("rmove")) { double dx = snap5(lp[0] - dr.gx), w = dr.x1 - dr.x0, nx = clamp(dr.x0 + dx, -limX, limX - w); r.put("x0", nx); r.put("x1", nx + w); }
      else { double x = clamp(snap5(lp[0]), -limX, limX);
        if (dr.fresh) { r.put("x0", Math.min(dr.ax, x)); r.put("x1", Math.max(Math.max(dr.ax, x), n(r, "x0") + 10)); } else if (dr.e == 0) r.put("x0", Math.min(x, n(r, "x1") - 10)); else r.put("x1", Math.max(x, n(r, "x0") + 10)); }
      infoKey = ""; return;
    }
    boolean PA = dr.paint; Map<String, Object> bl = PA ? item("paint", dr.idx) : blk(dr.idx); boolean free = in.shift;
    if (bl == null) { drag = null; return; }
    if (PA && bl.get("fb") != null) { drag = null; flash("This paint follows a side band: move the band, or use the paint panel to let it go"); return; }
    Fit res = null;
    if (dr.type.equals("v")) {
      double[] p0 = dr.pts0[dr.k]; double x = lp[0], y = lp[1];
      if (!free) { double[] sn = snapToVerts(PA ? -1 : dr.idx, x, y, 6 / zoom, p -> Math.hypot(p[0] - p0[0], p[1] - p0[1]) < 1.5); if (sn[2] != 0) { x = sn[0]; y = sn[1]; } else { x = snap5(x); y = snap5(y); } }
      final double fx = x, fy = y;
      res = fitToward(dr.idx, u -> { double[][] r = Geo.copy(dr.pts0); r[dr.k] = new double[] { p0[0] + (fx - p0[0]) * u, p0[1] + (fy - p0[1]) * u }; return r; }, PA);
    } else if (dr.type.equals("s")) {
      double[] b = dr.bb; double sx = 1, sy = 1, ax = 0, ay = 0; double gx = free ? lp[0] - dr.x0 : snap5(lp[0] - dr.x0), gy = free ? lp[1] - dr.y0 : snap5(lp[1] - dr.y0);
      if (dr.hx != 0) { ax = dr.hx > 0 ? b[0] : b[2]; double hx = dr.hx > 0 ? b[2] : b[0]; sx = (gx - ax) / (hx - ax); }
      if (dr.hy != 0) { ay = dr.hy > 0 ? b[1] : b[3]; double hy = dr.hy > 0 ? b[3] : b[1]; sy = (gy - ay) / (hy - ay); }
      if (!Double.isFinite(sx) || sx < 0.15) sx = 0.15; if (!Double.isFinite(sy) || sy < 0.15) sy = 0.15;
      final double fax = ax, fay = ay, fsx = sx, fsy = sy;
      res = fitToward(dr.idx, u -> { double[][] r = Geo.copy(dr.pts0); for (double[] p : r) { if (dr.hx != 0) p[0] = fax + (p[0] - fax) * (1 + (fsx - 1) * u); if (dr.hy != 0) p[1] = fay + (p[1] - fay) * (1 + (fsy - 1) * u); } return r; }, PA);
    } else if (dr.type.equals("m")) {
      double dx = free ? lp[0] - dr.g[0] : snap5(lp[0] - dr.g[0]), dy = free ? lp[1] - dr.g[1] : snap5(lp[1] - dr.g[1]);
      if (!free) {
        double best = 6 / zoom;
        for (double[] p : dr.pts0) { double[] sn = snapToVerts(PA ? -1 : dr.idx, p[0] + dx, p[1] + dy, best, q -> Math.hypot(q[0] - p[0], q[1] - p[1]) < 1.5); if (sn[2] != 0) { best = Math.hypot(sn[0] - (p[0] + dx), sn[1] - (p[1] + dy)); dx = sn[0] - p[0]; dy = sn[1] - p[1]; } }
      }
      double bestMove = -1;
      for (double[] t : new double[][] { { dx, dy }, { dx, 0 }, { 0, dy } }) {
        final double tx = t[0], ty = t[1]; Fit r = fitToward(dr.idx, u -> { double[][] q = Geo.copy(dr.pts0); for (double[] p : q) { p[0] += tx * u; p[1] += ty * u; } return q; }, PA);
        if (r != null && Math.hypot(tx, ty) * r.u > bestMove) { bestMove = Math.hypot(tx, ty) * r.u; res = r; }
      }
    }
    if (res != null) { bl.put("pts", ptsList(res.pts)); blocked = res.u < 0.999 ? 0.25 : 0; } else blocked = 0.25;
    sync();
  }

  @Override public void onRelease() {
    Drag dr = drag; if (dr == null) return; drag = null; sync();
    if (dr.type.equals("endz") || dr.type.equals("endh") || dr.type.equals("endw") || dr.type.equals("endp") || dr.type.equals("plan") || dr.type.equals("cut")) { if (!snap().equals(dr.snap)) { pushUndo(dr.snap); refresh(true); } return; }
    if (dr.type.equals("mmove") || dr.type.equals("mbox")) { multiRelease(dr); return; }
    if (dr.type.equals("bres") || dr.type.equals("bmov")) { battRelease(dr); return; }
    if (rigDragType(dr.type)) rigReleased(dr);
    if (dr.type.equals("mastH") || dr.type.equals("mastX") || dr.type.equals("svx") || dr.type.equals("sed") || dr.type.equals("spd") || dr.type.equals("band") || dr.type.equals("bend") || dr.type.equals("bend2") || dr.type.equals("rten") || dr.type.equals("bpt") || dr.type.equals("tpt") || dr.type.equals("vdet") || dr.type.equals("rend") || dr.type.equals("rmove")) {
      if (dr.fresh) { Map<String, Object> r = item("rails", dr.idx); if (r != null && n(r, "x1") - n(r, "x0") < 30) r.put("x1", Math.min(limX, n(r, "x0") + 60)); }
      if (!snap().equals(dr.snap)) { pushUndo(dr.snap); refresh(true); } return;
    }
    if (dr.type.equals("bkh")) { if (!snap().equals(dr.snap)) { pushUndo(dr.snap); refresh(true); } return; }
    if (dr.type.equals("mount")) { if (dr.moved) pushUndo(dr.snap); refresh(true); return; }
    if (dr.type.equals("wsp") || dr.type.equals("wsm")) { Map<String, Object> st = item("wstrips", dr.idx); if (st != null && dr.fresh && !dr.moved) { double[][] P = Js.pts(st.get("pts")); P[1] = new double[] { P[0][0] + 90, P[0][1] }; st.put("pts", Js.ptsList(P)); } if (!snap().equals(dr.snap)) { pushUndo(dr.snap); } refresh(true); return; }
    if (dr.type.equals("win")) { if (!snap().equals(dr.snap)) { pushUndo(dr.snap); refresh(true); } return; }
    if (!snap().equals(dr.orig)) { pushUndo(dr.orig); refresh(true); }
  }
}
