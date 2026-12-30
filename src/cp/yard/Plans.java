package cp.yard;

import static cp.yard.Js.*;
import cp.*;
import cp.draw.*;
import java.util.*;

/** The plan views (the half-breadth plan of a lines drawing): one top-down outline for every deck, and, when the hull is too tall for its decks, extra "empty hull" slices that shape the hull between them. Drawn under the bow and stern views, in line with the side view (same x). */
public final class Plans {
  private Plans() {}
  public static final double DECK_M = 2.3, HOLD_M = 3.0, MAX_EXTRA = 12;
  /** one plan slice: a deck (its outline lives in the deck) or an extra hull slice */
  public static final class Sl { public String name; public double y, x0, x1; public Map<String, Object> holder; public boolean deck, custom; public int idx; public int box; }

  /** the layer being worked on (a plan box number), or -1 = all drawn alike: like the layers of an image editor, the others fade and the one above shows faint over the active one */
  public static int ACTIVE = -1;
  /** slices the player hid (this session only, a view setting) */
  public static final Set<String> HID = new HashSet<>();
  public static String key(Sl s) { return (s.deck ? "d" : s.custom ? "c" : "h") + s.idx; }
  static double fade(Sl s) { return ACTIVE < 0 || s.box == ACTIVE ? 1 : 0.28; }
  /** the plan boxes sit under the bow and stern views: bring one into the middle of the screen */
  public static void focus(YardTools y, Sl s) { ACTIVE = s.box; y.oy = 360 - (boxCy(s.box)) * y.zoom; }
  /** half the height of a plan box (the z extent either side of the centreline) and the drawn gap */
  public static double ph() { return YardBase.limY / 3; }
  public static double top() { return YardDraw.OFF_Y + YardBase.LIM_Y + YardDraw.END_GAP + 140; }
  public static double boxCy(int i) { return top() + ph() + i * (2 * ph() + 190); }

  /** the vertical zones of the hull: {top y, bottom y, allowed height px, kind (0 hold, 1 between decks, 2 above the top deck)}, from the top down */
  public static List<double[]> regions(YardTools y) {
    List<double[]> r = new ArrayList<>(); double lo = 1e18, hi = -1e18; for (cp.Block b : y.td.blocks) for (double[] p : b.pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); } if (hi <= lo) return r;
    List<Double> ds = new ArrayList<>(); for (Design.Deck k : y.td.decks) ds.add(k.y); Collections.sort(ds); double pm = Data.PX_PER_M;
    double beam = 0; for (int e = 0; e < 2; e++) for (Object o : y.endProfile(e == 1, false, false)) beam = Math.max(beam, 2 * Js.pt(o)[0]);
    double hold = Math.max(3.0, Math.min(7.0, 0.5 * beam / pm)) * pm;                        // the depth of the hold is about 0.4 to 0.5 of the beam, the upper figure is allowed in real ships
    if (ds.isEmpty()) { r.add(new double[] { lo, hi, hold, 0 }); return r; }
    double[] bb = y.hullBox(); double wy = 1e18; for (Design.Deck k : y.td.decks) if (k.full || (k.x1 - k.x0) >= 0.55 * (bb[1] - bb[0])) wy = Math.min(wy, k.y);       // the weather deck: the highest deck that runs the length of the hull (the top of the hull body); decks above it belong to the castles
    boolean hasW = wy < 1e17; r.add(new double[] { lo, ds.get(0), 3.0 * pm, hasW && ds.get(0) < wy - 1 ? 4 : 2 });
    for (int i = 0; i + 1 < ds.size(); i++) r.add(new double[] { ds.get(i), ds.get(i + 1), 2.6 * pm, hasW && ds.get(i + 1) <= wy + 1 && ds.get(i) < wy - 1 ? 3 : 1 });
    r.add(new double[] { ds.get(ds.size() - 1), hi, hold, 0 }); return r;
  }
  /** slices a zone needs: none if it is no taller than a real ship allows there, else at least 2 (the cutouts at its two ends of void), more the taller it is */
  public static int need(double[] rg) { double h = rg[1] - rg[0]; return h <= rg[2] ? 0 : (int) Math.max(2, Math.ceil(h / (DECK_M * Data.PX_PER_M)) - 1); }
  public static int needed(YardTools y) { int t = 0; for (double[] rg : regions(y)) t += need(rg); return (int) Math.min(MAX_EXTRA, t); }
  public static double heightPx(YardTools y) { double lo = 1e18, hi = -1e18; for (cp.Block b : y.td.blocks) for (double[] p : b.pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); } return hi > lo ? hi - lo : 0; }
  /** the player's extra slices on top of the required ones */
  public static int extraAdd(YardTools y) { if (needed(y) == 0) return 0; Object o = y.d.get("planAdd"); return o instanceof Number ? (int) Math.max(0, Math.min(MAX_EXTRA - needed(y), ((Number) o).intValue())) : 0; }
  public static int extraCount(YardTools y) { return needed(y) + extraAdd(y); }
  /** where the slices go: the required ones spread evenly inside each zone that needs them, then the extra ones in the middle of the tallest remaining gaps */
  static List<Double> sliceYs(YardTools y) {
    List<Double> ys = new ArrayList<>(); List<double[]> rgs = regions(y); for (double[] rg : rgs) { int k = need(rg); for (int j = 0; j < k; j++) ys.add(Math.round(rg[0] + (rg[1] - rg[0]) * (j + 1) / (k + 1)) * 1.0); }
    int add = extraAdd(y); List<Double> lv = new ArrayList<>(); for (double[] rg : rgs) { lv.add(rg[0]); lv.add(rg[1]); } lv.addAll(ys); Collections.sort(lv);
    for (int k = 0; k < add; k++) { int bi = 0; double bg = -1; for (int i = 0; i + 1 < lv.size(); i++) if (lv.get(i + 1) - lv.get(i) > bg) { bg = lv.get(i + 1) - lv.get(i); bi = i; } double my = (lv.get(bi) + lv.get(bi + 1)) / 2; lv.add(bi + 1, my); ys.add(Math.round(my) * 1.0); }
    Collections.sort(ys); return ys;
  }

  public static List<Sl> slices(YardTools y) {
    List<Sl> r = new ArrayList<>(); List<Object> D = y.list("decks"); List<double[]> ds = new ArrayList<>();
    for (int i = 0; i < D.size(); i++) { Map<String, Object> m = O(D.get(i)); ds.add(new double[] { n(m, "y", 0), i }); }
    ds.sort((a, b) -> Double.compare(a[0], b[0]));                                     // the highest deck first, like the drawings
    double[] bx = y.hullBox(); if (bx == null) return r;
    for (double[] e : ds) { Map<String, Object> m = O(D.get((int) e[1])); Sl s = new Sl(); s.deck = true; s.idx = (int) e[1]; s.y = e[0]; s.holder = m; s.x0 = n(m, "x0", bx[0]); s.x1 = n(m, "x1", bx[1]); s.name = "DECK " + (ds.size() - r.size()); r.add(s); }
    List<Double> ys = sliceYs(y); List<Object> H = y.d.get("hullSlices") instanceof List ? y.list("hullSlices") : new ArrayList<>();
    for (int k = 0; k < ys.size(); k++) { Sl s = new Sl(); s.deck = false; s.idx = k; s.y = ys.get(k); s.name = "HULL SLICE " + (k + 1); double[] xr = hullSpan(y, s.y); s.x0 = xr[0]; s.x1 = xr[1];
      for (Object o : H) { Map<String, Object> m = O(o); if (Math.abs(n(m, "y", 1e9) - s.y) < 9) s.holder = m; } r.add(s); }
    List<Object> CU = y.d.get("cuts") instanceof List ? y.list("cuts") : new ArrayList<>();
    for (int k = 0; k < CU.size(); k++) { Map<String, Object> m = O(CU.get(k)); Sl s = new Sl(); s.deck = false; s.custom = true; s.idx = k; s.y = n(m, "y", 0); s.holder = m; s.name = "CUSTOM CUT " + (k + 1); double[] xr = hullSpan(y, s.y); s.x0 = xr[0]; s.x1 = xr[1]; r.add(s); }
    r.sort((a, b) -> Double.compare(a.y, b.y)); for (int i = 0; i < r.size(); i++) r.get(i).box = i; return r;
  }
  static double[] heightRange(YardTools y) { double lo = 1e18, hi = -1e18; for (cp.Block b : y.td.blocks) for (double[] p : b.pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); } return hi > lo ? new double[] { lo, hi } : new double[] { 0, 100 }; }
  /** the x extent of the hull (structures left out) at height y */
  static double[] hullSpan(YardTools y, double yy) { double[] bx = y.hullBox(); double lo = 1e18, hi = -1e18; for (double x = bx[0]; x <= bx[1]; x += 4) { boolean in = false; for (cp.Block b : y.td.blocks) if (!b.st && Geo.pointInPolyAny(b.pts, x, yy)) { in = true; break; } if (in) { lo = Math.min(lo, x); hi = Math.max(hi, x); } } return hi > lo ? new double[] { lo, hi } : new double[] { bx[0], bx[1] }; }

  /** the stored outline {x, half-breadth} stern to bow, or the default worked out from the side hull and the end sections */
  public static List<Object> plan(YardTools y, Sl s) {
    Object o = s.holder == null ? null : s.holder.get("plan"); if (o instanceof List && ((List<?>) o).size() >= 3) return Js.L(o);
    List<Object> l = new ArrayList<>(); double[] bx = y.hullBox(); double len = bx[1] - bx[0], hbMid = Math.max(6, y.beamHalf(s.y, false)); int N = 9;
    for (int i = 0; i < N; i++) { double x = s.x0 + (s.x1 - s.x0) * i / (N - 1), sb = y.td.fwdSign() > 0 ? (bx[1] - x) / len : (x - bx[0]) / len; l.add(Js.pt(Math.round(x), Math.round(Math.max(3, hbMid * y.taperAt(Math.max(0, Math.min(1, sb))))))); }
    return l;
  }
  /** make the outline of a slice stored (so it can be edited) and return it */
  public static List<Object> ensure(YardTools y, Sl s) {
    Object o = s.holder == null ? null : s.holder.get("plan"); if (o instanceof List && ((List<?>) o).size() >= 3) return Js.L(o);
    List<Object> l = plan(y, s); if (s.holder == null) { Map<String, Object> m = new LinkedHashMap<>(); m.put("y", Double.valueOf(s.y)); y.list("hullSlices").add(m); s.holder = m; } s.holder.put("plan", l); return l;
  }

  // ---- drawing
  public static void draw(YardDraw y, Gfx.Tf tf) {
    List<Sl> sls = slices(y); double[] bx = y.hullBox(); if (bx == null) return; double[] red = { 255, 120, 90 }; cp.Block hb0 = null; for (cp.Block b : y.td.blocks) if (!b.st) { hb0 = b; break; } if (hb0 == null) return;
    double[] tm = Gfx.texMatrix(tf);
    if (ACTIVE >= sls.size()) ACTIVE = -1;
    for (Sl s : sls) { if (HID.contains(key(s))) continue; double cy = boxCy(s.box), L = -YardBase.limX, R = YardBase.limX, T = cy - ph(), B = cy + ph(); double f = fade(s); int a220 = (int) (220 * f), a240 = (int) (240 * f), a255 = (int) (255 * f);
      y.ln(L, T, R, T, 4, red, a220, tf); y.ln(L, B, R, B, 4, red, a220, tf); y.ln(L, T, L, B, 4, red, a220, tf); y.ln(R, T, R, B, 4, red, a220, tf);
      for (double x = L; x < R; x += 40) y.ln(x, cy, Math.min(R, x + 20), cy, 1, Yui_CYAN, (int) (70 * f), tf);                       // the centreline
      double[] lab = y.dtf(L + 14, T + 20); y.ui.text(lab[0], lab[1], 14, "PLAN: " + s.name + (s.deck ? "  (deck at " + Math.round(s.y) + ")" : (s.custom ? "  (your cut at " : "  (empty hull at ") + Math.round(s.y) + ")") + (s.deck || s.holder != null ? "" : "  - default shape, drag to edit"), new double[] { 255 * (0.45 + 0.55 * f), 200 * (0.45 + 0.55 * f), 170 * (0.45 + 0.55 * f) }, false);
      { double[] hy = heightRange(y); double sT = T - 160, sB = T - 40, sc = (sB - sT) / Math.max(1, hy[1] - hy[0]); int sa = (int) (200 * f);        // the side view in miniature, above the box: same x, and the cut at its height
        for (cp.Block b : y.td.blocks) { double[][] q = new double[b.pts.length][]; for (int i = 0; i < q.length; i++) q[i] = new double[] { b.pts[i][0], sT + (b.pts[i][1] - hy[0]) * sc }; y.outline(q, 2.2, b.st ? new double[] { 200, 170, 120 } : new double[] { 235, 245, 255 }, Math.min(255, sa + 55), tf); }
        double my = sT + (s.y - hy[0]) * sc; y.ln(bx[0] - 30, my, bx[1] + 30, my, 2.5, new double[] { 255, 235, 80 }, a255, tf); double[] ml = y.dtf(bx[1] + 34, my); y.ui.text(ml[0], ml[1] - 6, 11, s.name, new double[] { 255, 235, 80 }, false);
        double[] sl0 = y.dtf(bx[0], sB); y.ui.text(sl0[0], sl0[1] + 4, 11, "SIDE VIEW: the yellow line is where this slice cuts", new double[] { 200, 215, 235 }, false); }
      List<Object> p = plan(y, s); int N = p.size(); double[][] poly = new double[2 * N][]; for (int i = 0; i < N; i++) { double[] q = Js.pt(p.get(i)); poly[i] = new double[] { q[0], cy - q[1] }; poly[2 * N - 1 - i] = new double[] { q[0], cy + q[1] }; }
      Gfx.Look lk = new Gfx.Look(); lk.tex = YardDraw.blockTexOf(hb0); lk.tint = hb0.tint; lk.m = tm; Gfx.block(y.ui.rects, poly, hb0.mat, 1, tf, a255, lk); y.outline(poly, 2, new double[] { 245, 215, 150 }, a240, tf);
      { double PXM = Data.PX_PER_M, ry = B - 18; double[] RC = { 190, 215, 240 }; int ra = (int) (210 * f); double hw = 0; for (Object po : p) hw = Math.max(hw, Js.pt(po)[1]);        // the guide lines: how long the side view is, and how wide this cut is, in metres
        y.ln(bx[0], ry, bx[1], ry, 1.5, RC, ra, tf); y.ln(bx[0], ry - 8, bx[0], ry + 8, 1.5, RC, ra, tf); y.ln(bx[1], ry - 8, bx[1], ry + 8, 1.5, RC, ra, tf);
        for (double t = 0; t * PXM <= bx[1] - bx[0] + 1e-6; t += 5) { double px = bx[0] + t * PXM; boolean big = t % 10 == 0; y.ln(px, ry, px, ry + (big ? 8 : 4), 1, RC, ra, tf); if (big && t > 0 && (bx[1] - bx[0]) / PXM - t > 3) { double[] sp = y.dtf(px, ry); y.ui.text(sp[0], sp[1] + 12, 10, (long) t + " m", RC, true); } }
        double[] hl = y.dtf((bx[0] + bx[1]) / 2, ry); y.ui.text(hl[0], hl[1] - 16, 11, String.format(java.util.Locale.ROOT, "hull length %.1f m", (bx[1] - bx[0]) / PXM), RC, true);
        if (hw > 0) { double vx = bx[0] - 40; y.ln(vx, cy - hw, vx, cy + hw, 1.5, RC, ra, tf); y.ln(vx - 7, cy - hw, vx + 7, cy - hw, 1.5, RC, ra, tf); y.ln(vx - 7, cy + hw, vx + 7, cy + hw, 1.5, RC, ra, tf); double[] bl = y.dtf(vx, cy); y.ui.text(bl[0] - 14, bl[1] - 6, 11, String.format(java.util.Locale.ROOT, "beam %.1f m", 2 * hw / PXM), RC, true); } }
      if (ACTIVE >= 0 && s.box == ACTIVE + 1) { /* the layer above the active one shows faint over it: see below */ }
      if (f >= 1) for (Design.Mount m : y.td.mounts) if (m.band == Design.NOBAND && m.ch == 0 && m.y <= s.y + 4 && m.y > s.y - 80) { double[] q = y.dtf(m.x, cy + m.z); y.ring(q[0], q[1], 5, new double[] { 255, 200, 120 }, 255); }     // the guns of this deck
      if (f >= 1) for (int i = 0; i < N; i++) { double[] q = Js.pt(p.get(i)); for (int sd = -1; sd <= 1; sd += 2) { double[] c = y.dtf(q[0], cy + sd * q[1]); y.ring(c[0], c[1], 5, i == 0 || i == N - 1 ? new double[] { 255, 220, 120 } : new double[] { 255, 255, 255 }, 255); } }
      if (ACTIVE >= 0 && s.box == ACTIVE && ACTIVE > 0) for (Sl up : sls) if (up.box == ACTIVE - 1) {            // the layer above, faint, over this one (like onion skin): align the deck under it
        List<Object> pu = plan(y, up); int M = pu.size(); double[][] pl2 = new double[2 * M][]; for (int i = 0; i < M; i++) { double[] q = Js.pt(pu.get(i)); pl2[i] = new double[] { q[0], cy - q[1] }; pl2[2 * M - 1 - i] = new double[] { q[0], cy + q[1] }; }
        y.outline(pl2, 2, new double[] { 120, 200, 255 }, 190, tf); }
    }
  }
  static final double[] Yui_CYAN = { 120, 220, 255 };

  // ---- editing
  /** press anywhere in the plan area: drag a point, click the outline to add one, Ctrl+click a point to remove it */
  public static boolean press(YardTools y, double[] lp) {
    List<Sl> sls = slices(y); double tol = 12 / y.zoom;
    for (Sl s : sls) { if (HID.contains(key(s))) continue; double cy = boxCy(s.box); if (Math.abs(lp[1] - cy) > ph() + 40) continue; if (!y.in.ctrl) ACTIVE = s.box; List<Object> p = plan(y, s); int bi = -1; double bd = tol;
      for (int i = 0; i < p.size(); i++) { double[] q = Js.pt(p.get(i)); for (int sd = -1; sd <= 1; sd += 2) { double d = Math.hypot(lp[0] - q[0], lp[1] - (cy + sd * q[1])); if (d < bd) { bd = d; bi = i; } } }
      if (bi >= 0) { if (y.in.ctrl) { if (p.size() > 4 && bi > 0 && bi < p.size() - 1) { y.pushUndo(y.snap()); ensure(y, s).remove(bi); y.refresh(true); } else y.flash("The two ends stay, and at least four points remain"); return true; }
        YardBase.Drag dr = new YardBase.Drag(); dr.type = "plan"; dr.k = s.box; dr.idx = bi; dr.snap = y.snap(); dr.orig = dr.snap; dr.gx = s.y; y.drag = dr; return true; }
      if (!y.in.ctrl) for (int i = 0; i + 1 < p.size(); i++) { double[] a = Js.pt(p.get(i)), b = Js.pt(p.get(i + 1)); if (lp[0] <= a[0] + 6 || lp[0] >= b[0] - 6) continue; double u = (lp[0] - a[0]) / Math.max(1, b[0] - a[0]), hh = a[1] + (b[1] - a[1]) * u;
        if (Math.abs(Math.abs(lp[1] - cy) - hh) < tol) { String sn = y.snap(); List<Object> st = ensure(y, s); st.add(i + 1, Js.pt(Math.round(lp[0]), Math.round(hh))); YardBase.Drag dr = new YardBase.Drag(); dr.type = "plan"; dr.k = s.box; dr.idx = i + 1; dr.snap = sn; dr.orig = sn; dr.gx = s.y; y.drag = dr; return true; } }
    }
    if (lp[1] > top() - 60) { y.flash("PLAN views: drag an outline point to shape the deck; click the outline to add a point (Ctrl+click removes)"); return true; }
    return false;
  }
  public static void drag(YardTools y, YardBase.Drag dr, double[] lp) {
    List<Sl> sls = slices(y); if (dr.k < 0 || dr.k >= sls.size()) { y.drag = null; return; } Sl s = sls.get(dr.k); List<Object> p = ensure(y, s); if (dr.idx >= p.size()) return; double cy = boxCy(s.box);
    List<Object> q = Js.L(p.get(dr.idx)); double x = y.in.shift ? lp[0] : y.snap5(lp[0]), hb = Math.abs(y.in.shift ? lp[1] - cy : y.snap5(lp[1] - cy));
    double lo = dr.idx > 0 ? Js.pt(p.get(dr.idx - 1))[0] + 2 : -YardBase.limX, hi = dr.idx + 1 < p.size() ? Js.pt(p.get(dr.idx + 1))[0] - 2 : YardBase.limX; x = Math.max(lo, Math.min(hi, x)); hb = Math.max(2, Math.min(ph() - 4, hb));
    q.set(0, (Object) Double.valueOf(x)); q.set(1, (Object) Double.valueOf(hb)); y.infoKey = "";
  }

  // ---- the green cut lines in the side view, and your own cuts
  public static boolean custom(YardTools y) { return Boolean.TRUE.equals(y.d.get("planCustom")); }
  /** bright green lines across the hull in the side view: where each empty-hull slice cuts it */
  public static void drawLines(YardDraw y, Gfx.Tf tf) {
    double[] green = { 60, 255, 90 };
    boolean sl = "slices".equals(y.tool);
    double lastLy = -1e9; for (Sl s : slices(y)) { if (s.deck && !sl) continue; if (sl && HID.contains(key(s))) continue;
      if (sl) { boolean act = s.box == ACTIVE; double[] xr = hullSpan(y, s.y); double[] col = act ? new double[] { 255, 235, 80 } : s.deck ? new double[] { 255, 190, 110 } : green; y.ln(xr[0] - 14, s.y, xr[1] + 14, s.y, act ? 4 : 1.8, col, act ? 255 : 170, tf);
        double[] b = y.dtf(xr[1] + 14, s.y); y.ring(b[0], b[1], act ? 6 : 4, col, 255); boolean crowd = !act && Math.abs(b[1] - lastLy) < 13; if (!act) lastLy = b[1];
        String sh = s.deck ? "D" + s.name.substring(5) : s.custom ? "C" + (s.idx + 1) : "S" + (s.idx + 1); y.ui.text(b[0] + 8, b[1] - 8, act ? 13 : 10, act ? "> " + s.name : crowd ? "" : sh, col, false); continue; } double[] xr = hullSpan(y, s.y); y.ln(xr[0] - 14, s.y, xr[1] + 14, s.y, s.custom ? 3 : 2.2, green, 255, tf);
      double[] a = y.dtf(xr[0] - 14, s.y), b = y.dtf(xr[1] + 14, s.y); y.ring(a[0], a[1], 4, green, 255); y.ring(b[0], b[1], 4, green, 255); boolean crowd = Math.abs(b[1] - lastLy) < 15; lastLy = b[1]; y.ui.text(b[0] + 8, b[1] - 8, 11, (s.custom ? (crowd ? "C" : "CUT ") : (crowd ? "S" : "SLICE ")) + (s.idx + 1), green, false); }
  }
  /** add a cut line in the middle of the tallest stretch of hull between the decks, cuts and the hull's ends */
  public static void addCut(YardTools y) {
    double[] bx = y.hullBox(); if (bx == null) return; List<Double> lv = new ArrayList<>(); double lo = 1e18, hi = -1e18; for (cp.Block b : y.td.blocks) for (double[] p : b.pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); } lv.add(lo); lv.add(hi);
    for (Sl s : slices(y)) lv.add(s.y); Collections.sort(lv); int bi = 0; double bg = -1; for (int i = 0; i + 1 < lv.size(); i++) if (lv.get(i + 1) - lv.get(i) > bg) { bg = lv.get(i + 1) - lv.get(i); bi = i; }
    Map<String, Object> m = new LinkedHashMap<>(); m.put("y", Double.valueOf(Math.round((lv.get(bi) + lv.get(bi + 1)) / 2))); y.pushUndo(y.snap()); y.d.put("planCustom", Boolean.TRUE); y.list("cuts").add(m); y.refresh(true);
  }
  /** custom-cut mode: press a green line to drag it up or down (Ctrl+click removes it) */
  public static boolean cutPress(YardTools y, double[] lp) {
    boolean sl = "slices".equals(y.tool); if (!sl && (!custom(y) || !"ends".equals(y.tool))) return false; double tol = 9 / y.zoom;
    for (Sl s : slices(y)) { if (sl && !HID.contains(key(s)) && !s.custom) { double[] xr = hullSpan(y, s.y); if (lp[0] >= xr[0] - 24 && lp[0] <= xr[1] + 24 && Math.abs(lp[1] - s.y) <= tol) { ACTIVE = s.box; return true; } }
      if (!s.custom) continue; double[] xr = hullSpan(y, s.y); if (lp[0] < xr[0] - 24 || lp[0] > xr[1] + 24 || Math.abs(lp[1] - s.y) > tol) continue;
      if (sl) ACTIVE = y.in.ctrl ? -1 : s.box;
      if (y.in.ctrl) { y.pushUndo(y.snap()); y.list("cuts").remove(s.idx); y.refresh(true); return true; }
      YardBase.Drag dr = new YardBase.Drag(); dr.type = "cut"; dr.idx = s.idx; dr.snap = y.snap(); dr.orig = dr.snap; y.drag = dr; return true; }
    return false;
  }
  public static void cutDrag(YardTools y, YardBase.Drag dr, double[] lp) {
    Map<String, Object> m = y.item("cuts", dr.idx); if (m == null) { y.drag = null; return; } double lo = 1e18, hi = -1e18; for (cp.Block b : y.td.blocks) for (double[] p : b.pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); }
    m.put("y", Double.valueOf(Math.max(lo + 4, Math.min(hi - 4, y.in.shift ? lp[1] : y.snap5(lp[1]))))); y.infoKey = "";
    if ("slices".equals(y.tool)) { y.sync(); for (Sl s : slices(y)) if (s.custom && s.idx == dr.idx) ACTIVE = s.box; }
  }
}
