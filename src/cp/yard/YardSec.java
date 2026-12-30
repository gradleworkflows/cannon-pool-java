package cp.yard;

import static cp.yard.Js.*;
import cp.*;
import cp.app.Ui;
import java.util.*;

/** The layers editor of the shipyard: the ship as a stack of cross-sections (stations) from the bow to the stern, like the layers of an image editor.
 *  You edit one layer at a time (its cross-section: drag the points of the profile, or type exact numbers); the layer behind it (and, if you want, the one in front)
 *  shows through with a transparency you set; any layer can be hidden; the last layers at the stern can be marked as the CASTLE (the hanging structures).
 *  Below the cross-section a side strip shows where every layer lies along the hull; click it to pick a layer, drag a line to move it.
 *  Data: d["stations"] = [ { x, castle?, hid?, prof: [[y, half-breadth], ...] } ] (see Stations). Phase 1: the hull shape of the layers. The interior (decks, walls in x, y and z, doors) comes next. */
public final class YardSec {
  final Yard y; public boolean on;
  public int sel = 0; int selPt = -1; double ghostA = 0.35; boolean showBehind = true, showFront = false, showDecks = true; int nGen = 7, nCastle = 2; boolean sure;
  String drag, before; boolean dirty; double zoomK = 1, msgT; String msg = ""; final HashMap<String, String> txt = new HashMap<>();
  static final double LX = 14, LW = 252, RX = 1000, RW = 266, CX = 278, CY = 56, CW = 710, CH = 410, SX = 278, SY = 476, SW = 710, SH = 228, PY = 52, PH = 656;
  static final double[] BG = { 12, 26, 48 }, CYAN = { 110, 210, 255 }, ORANGE = { 255, 170, 80 }, YEL = { 255, 230, 90 }, WOOD = { 150, 108, 74 };

  YardSec(Yard y) { this.y = y; }
  public void enter() {
    on = true; sure = false; selPt = -1; drag = null; Yui.focusId = null;
    if (!Stations.has(y)) { y.pushUndo(y.snap()); Stations.generate(y, nGen, nCastle); y.refresh(true); say("Made " + nGen + " layers from the hull (Undo brings the old shape back)."); }
    sel = Math.max(0, Math.min(sel, order().size() - 1));
  }
  /** a quick check of the editing actions (used by the tests): add, move, delete, undo */
  public String selfTest() {
    StringBuilder b = new StringBuilder(); List<Map<String, Object>> o = order(); int n0 = o.size(); sel = 1; addLayer(o); o = order(); b.append("add ").append(n0).append("->").append(o.size());
    setX(o, n(o.get(sel), "x", 0) + 3); b.append(" moved x=").append(fmt(n(order().get(sel), "x", 0))); deleteLayer(order()); b.append(" del->").append(order().size());
    y.undo(); y.undo(); b.append(" undo2->").append(order().size()); selPt = 2; List<Map<String, Object>> o3 = order(); sel = 0; int p0 = prof(o3.get(0)).size(); deletePoint(o3.get(0)); b.append(" points ").append(p0).append("->").append(prof(order().get(0)).size()); return b.toString();
  }
  void say(String m) { msg = m; msgT = 6; }

  // ------------------------------------------------------------------ the data
  /** the layers from the bow to the stern */
  List<Map<String, Object>> order() {
    List<Map<String, Object>> r = new ArrayList<>(); List<Object> l = Stations.list(y); if (l != null) for (Object o : l) r.add(O(o));
    final boolean bowHigh = y.td.fwdSign() > 0; r.sort((a, b) -> bowHigh ? Double.compare(n(b, "x", 0), n(a, "x", 0)) : Double.compare(n(a, "x", 0), n(b, "x", 0))); return r;
  }
  static List<Object> prof(Map<String, Object> m) { return L(m.get("prof")); }
  static boolean flag(Map<String, Object> m, String k) { return Boolean.TRUE.equals(m.get(k)); }
  /** a station as the plain array Stations works with: x, castle, y0, hw0, ... */
  static double[] arr(Map<String, Object> m) { List<Object> p = prof(m); double[] a = new double[2 + 2 * p.size()]; a[0] = n(m, "x", 0); a[1] = flag(m, "castle") ? 1 : 0; for (int i = 0; i < p.size(); i++) { double[] q = pt(p.get(i)); a[2 + 2 * i] = q[0]; a[3 + 2 * i] = q[1]; } return a; }

  // ------------------------------------------------------------------ the view of the cross-section
  double vmin, vmax, hmax, sc, cx0, cy0;
  void layout(List<Map<String, Object>> o) {
    vmin = 1e9; vmax = -1e9; hmax = 10; for (Map<String, Object> m : o) for (Object p : prof(m)) { double[] q = pt(p); vmin = Math.min(vmin, q[0]); vmax = Math.max(vmax, q[0]); hmax = Math.max(hmax, q[1]); }
    if (vmin >= vmax) { vmin = 0; vmax = 100; }
    sc = Math.min((CW - 70) / (2 * hmax), (CH - 80) / (vmax - vmin)) * zoomK; cx0 = CX + CW / 2; cy0 = CY + 36 - vmin * sc + (CH - 80 - (vmax - vmin) * sc) / 2;
  }
  double sx(double u) { return cx0 + u * sc; }
  double sy(double v) { return cy0 + v * sc; }
  double wu(double px) { return (px - cx0) / sc; }
  double wv(double py) { return (py - cy0) / sc; }

  // ------------------------------------------------------------------ input
  public void update(double dt) {
    YIn in = y.in; if (msgT > 0) msgT -= dt; in.textFocus = Yui.focusId != null && Yui.focusId.startsWith("lay");
    List<Map<String, Object>> o = order(); if (o.size() < 2) { on = false; return; } sel = Math.max(0, Math.min(sel, o.size() - 1)); layout(o);
    if (in.key((char) 27)) { if (selPt >= 0) selPt = -1; else on = false; return; }
    if (in.key('[')) { sel = Math.max(0, sel - 1); selPt = -1; } if (in.key(']')) { sel = Math.min(o.size() - 1, sel + 1); selPt = -1; }
    if ((in.key((char) 46) || in.key((char) 8) || in.key((char) 127)) && selPt >= 0) deletePoint(o.get(sel));
    if ((in.ctrl && in.key('Z')) || in.key('U')) { y.undo(); sel = Math.min(sel, Math.max(0, order().size() - 1)); selPt = -1; return; }
    if (Ui.in(in.mx, in.my, CX, CY, CW, CH) && in.wheel != 0) { zoomK = Math.max(0.4, Math.min(4, zoomK * Math.pow(1.0015, -in.wheel))); in.wheel = 0; layout(o); }
    Map<String, Object> m = o.get(sel); List<Object> P = prof(m);
    if (in.pressed && !in.rpressed) {
      if (Ui.in(in.mx, in.my, CX, CY, CW, CH) && !flag(m, "locked")) pressCanvas(m, P);
      else if (Ui.in(in.mx, in.my, SX, SY, SW, SH)) pressStrip(o);
    }
    if (in.rpressed && Ui.in(in.mx, in.my, CX, CY, CW, CH) && selPt >= 0) deletePoint(m);
    if (drag != null) {
      if (!in.down) { release(); return; }
      if (drag.equals("pt") && selPt >= 0 && selPt < P.size()) {
        double u = Math.round(Math.abs(wu(in.mx))), v = Math.round(wv(in.my)); double lo = selPt > 0 ? pt(P.get(selPt - 1))[0] + 1 : -1e9, hi = selPt < P.size() - 1 ? pt(P.get(selPt + 1))[0] - 1 : 1e9;
        v = Math.max(lo, Math.min(hi, v)); u = Math.max(0, u); P.set(selPt, pt(v, u)); dirty = true;
      } else if (drag.equals("sx")) {
        double[] bx = stripBox(o); double x = Math.round(bx[0] + (in.mx - SX - 20) / (SW - 40) * (bx[1] - bx[0]));
        double lo = -1e9, hi = 1e9; for (Map<String, Object> q : o) if (q != m) { double qx = n(q, "x", 0); if (qx <= n(m, "x", 0)) lo = Math.max(lo, qx + 1); else hi = Math.min(hi, qx - 1); }
        m.put("x", Math.max(lo, Math.min(hi, x))); dirty = true;
      }
    }
  }
  void release() { if (dirty) { y.pushUndo(before); y.refresh(true); } drag = null; dirty = false; before = null; }
  void startDrag(String k) { drag = k; before = y.snap(); dirty = false; }
  void pressCanvas(Map<String, Object> m, List<Object> P) {
    YIn in = y.in; int best = -1; double bd = 11;
    for (int i = 0; i < P.size(); i++) { double[] q = pt(P.get(i)); for (int s = -1; s <= 1; s += 2) { double d = Math.hypot(in.mx - sx(s * q[1]), in.my - sy(q[0])); if (d < bd) { bd = d; best = i; } } }
    if (best >= 0) { selPt = best; startDrag("pt"); return; }
    // a click on the outline adds a point there
    int seg = -1; double sd = 8; double[] bq = null;
    for (int i = 0; i + 1 < P.size(); i++) { double[] a = pt(P.get(i)), b = pt(P.get(i + 1)); for (int s = -1; s <= 1; s += 2) { double d = distSeg(in.mx, in.my, sx(s * a[1]), sy(a[0]), sx(s * b[1]), sy(b[0])); if (d < sd) { sd = d; seg = i; bq = new double[] { Math.round(wv(in.my)), Math.round(Math.abs(wu(in.mx))) }; } } }
    if (seg >= 0 && P.size() < 14) { double[] a = pt(P.get(seg)), b = pt(P.get(seg + 1)); if (bq[0] > a[0] && bq[0] < b[0]) { before = y.snap(); P.add(seg + 1, pt(bq[0], bq[1])); selPt = seg + 1; drag = "pt"; dirty = true; return; } }
    selPt = -1;
  }
  static double distSeg(double px, double py, double ax, double ay, double bx, double by) { double dx = bx - ax, dy = by - ay, l = dx * dx + dy * dy, t = l < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / l)); return Math.hypot(px - (ax + t * dx), py - (ay + t * dy)); }
  void deletePoint(Map<String, Object> m) { List<Object> P = prof(m); if (selPt < 0 || selPt >= P.size()) return; if (P.size() <= 3) { say("A layer needs at least 3 points."); return; } y.pushUndo(y.snap()); P.remove(selPt); selPt = -1; y.refresh(true); }
  /** the x range the side strip shows */
  double[] stripBox(List<Map<String, Object>> o) { double a = 1e9, b = -1e9; for (Map<String, Object> q : o) { a = Math.min(a, n(q, "x", 0)); b = Math.max(b, n(q, "x", 0)); } double pad = Math.max(20, (b - a) * 0.04); return new double[] { a - pad, b + pad }; }
  void pressStrip(List<Map<String, Object>> o) {
    YIn in = y.in; double[] bx = stripBox(o); int best = -1; double bd = 12;
    for (int i = 0; i < o.size(); i++) { double px = SX + 20 + (n(o.get(i), "x", 0) - bx[0]) / (bx[1] - bx[0]) * (SW - 40); double d = Math.abs(in.mx - px); if (d < bd) { bd = d; best = i; } }
    if (best >= 0) { sel = best; selPt = -1; startDrag("sx"); }
  }

  // ------------------------------------------------------------------ actions
  void addLayer(List<Map<String, Object>> o) {
    Map<String, Object> a = o.get(sel); Map<String, Object> b = sel + 1 < o.size() ? o.get(sel + 1) : (sel > 0 ? o.get(sel - 1) : null); if (b == null) return;
    double xa = n(a, "x", 0), xb = n(b, "x", 0), nx = Math.round((xa + xb) / 2); if (Math.abs(xa - xb) < 2) { say("No room between these two layers."); return; }
    double[] A = arr(a), B = arr(b); Map<String, Object> nm = new LinkedHashMap<>(); nm.put("x", nx); if (flag(a, "castle") && flag(b, "castle")) nm.put("castle", Boolean.TRUE);
    List<Object> np = new ArrayList<>(); for (Object p : prof(a)) { double[] q = pt(p); np.add(pt(q[0], Math.round((Stations.halfOf(A, q[0]) + Stations.halfOf(B, q[0])) / 2))); } nm.put("prof", np);
    y.pushUndo(y.snap()); Stations.list(y).add(nm); y.refresh(true); List<Map<String, Object>> o2 = order(); sel = o2.indexOf(nm); selPt = -1; say("Layer added at x = " + (long) nx);
  }
  void deleteLayer(List<Map<String, Object>> o) { if (o.size() <= 2) { say("A ship needs at least 2 layers."); return; } y.pushUndo(y.snap()); Stations.list(y).remove(o.get(sel)); y.refresh(true); sel = Math.max(0, Math.min(sel, o.size() - 2)); selPt = -1; }
  void setX(List<Map<String, Object>> o, double nx) {
    Map<String, Object> m = o.get(sel); double lo = -1e9, hi = 1e9; for (Map<String, Object> q : o) if (q != m) { double qx = n(q, "x", 0); if (qx <= n(m, "x", 0)) lo = Math.max(lo, qx + 1); else hi = Math.min(hi, qx - 1); }
    nx = Math.round(Math.max(lo, Math.min(hi, nx))); if (nx == n(m, "x", 0)) return; y.pushUndo(y.snap()); m.put("x", nx); y.refresh(true);
  }
  static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v); }
  /** a labelled number to type: returns the new value when it was committed, else NaN */
  double numRow(Yui r, String id, String label, double cur) {
    String fid = "lay_" + id; r.head(label); if (!Yui.focusIs(fid)) txt.put(fid, fmt(cur)); String t = r.field(fid, txt.getOrDefault(fid, fmt(cur)), 8); txt.put(fid, t);
    if (r.fieldEnded) { try { return Double.parseDouble(t.trim().replace(',', '.')); } catch (NumberFormatException e) { say("Type a number"); } } return Double.NaN;
  }

  // ------------------------------------------------------------------ drawing
  public void draw(Ui ui) {
    YIn in = y.in; List<Map<String, Object>> o = order(); if (o.size() < 2) return; sel = Math.max(0, Math.min(sel, o.size() - 1)); layout(o);
    ui.rect(0, 0, 1280, 720, new double[] { 18, 52, 84 }, 255); ui.rect(0, 0, 1280, 720, BG, 200);
    ui.heading(14, 6, 22, "CROSS SECTIONS", Yui.TITLE, false);
    ui.text(14, 40, 12, "Hull sections, bow to stern (body plan).", new double[] { 200, 186, 150 }, false);
    CutTabs.draw(y, ui, 1);
    if (btn(ui, 1120, 12, 144, 32, "BACK TO SHIPYARD", Yui.GREEN, 12)) { on = false; return; }
    drawCanvas(ui, o); drawStrip(ui, o);
    Yui.flat = true; Yui l = new Yui(ui), r = new Yui(ui); leftPanel(l, o); rightPanel(r, o); Yui.flat = false;
    if (msgT > 0) ui.text(640, 704, 14, msg, new double[] { 255, 224, 150 }, true);
    Yui.drawMenu(ui, in);
  }
  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, false, hot, hot && in.down); double fs = Ui.fitSize(label, size, w - 14); ui.text(x + w / 2, y0 + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && in.pressed;
  }
  /** the screen polygon of a layer's cross-section (both sides) */
  double[][] poly(Map<String, Object> m) {
    List<Object> P = prof(m); int k = P.size(); double[][] r = new double[2 * k][]; for (int i = 0; i < k; i++) { double[] q = pt(P.get(i)); r[i] = new double[] { sx(q[1]), sy(q[0]) }; r[2 * k - 1 - i] = new double[] { sx(-q[1]), sy(q[0]) }; } return r;
  }
  void outline(Ui ui, double[][] p, double w, double[] c, double a) { for (int i = 0; i < p.length; i++) { double[] u = p[i], v = p[(i + 1) % p.length]; if (i == p.length / 2 - 1) continue; ui.line(u[0], u[1], v[0], v[1], w, c, a); } }
  void drawCanvas(Ui ui, List<Map<String, Object>> o) {
    YIn in = y.in; ui.panel(CX - 6, CY - 4, CW + 12, CH + 8, 238); ui.rect(CX, CY, CW, CH, new double[] { 8, 20, 40 }, 255);
    for (double g = Math.ceil(-hmax * 1.3 / 20) * 20; g <= hmax * 1.3; g += 20) { double px = sx(g); if (px > CX && px < CX + CW) ui.rect(px, CY, 1, CH, new double[] { 60, 110, 170 }, g % 100 == 0 ? 70 : 28); }
    for (double g = Math.floor(vmin / 20) * 20 - 40; g <= vmax + 60; g += 20) { double py = sy(g); if (py > CY && py < CY + CH) ui.rect(CX, py, CW, 1, new double[] { 60, 110, 170 }, g % 100 == 0 ? 70 : 28); }
    for (double yy = CY; yy < CY + CH; yy += 12) ui.rect(cx0 - 0.5, yy, 1, 6, CYAN, 120);
    Map<String, Object> m = o.get(sel); double[][] behind = null, front = null;
    if (showBehind && sel + 1 < o.size() && !flag(o.get(sel + 1), "hid")) { double[][] p = poly(o.get(sel + 1)); ui.rects.fill(p, CYAN[0], CYAN[1], CYAN[2], ghostA * 150); behind = p; }
    if (showFront && sel > 0 && !flag(o.get(sel - 1), "hid")) { double[][] p = poly(o.get(sel - 1)); ui.rects.fill(p, ORANGE[0], ORANGE[1], ORANGE[2], ghostA * 150); front = p; }
    double[][] p = poly(m); ui.rects.fill(p, WOOD[0], WOOD[1], WOOD[2], flag(m, "hid") ? 70 : 150); outline(ui, p, 2.5, flag(m, "castle") ? ORANGE : new double[] { 235, 215, 170 }, 255);
    if (behind != null) outline(ui, behind, 2.2, CYAN, 110 + 145 * ghostA); if (front != null) outline(ui, front, 2.2, ORANGE, 110 + 145 * ghostA);
    if (CutHelp.other) CutHelp.planInset(ui, y, CX + 10, CY + CH - 106, 220, 90, n(m, "x", 0));
    CutHelp.crossMarks(ui, y, n(m, "x", 0), u -> sx(u), v -> sy(v));
    if (CutHelp.tips) { String[] T = { "TIPS", "Drag a square: move a point.", "Click the outline: add a point.", "[ and ]: next / previous layer.", "Wheel: zoom." }; for (int i = 0; i < T.length; i++) ui.text(CX + CW - 200, CY + CH - 100 + i * 15, i == 0 ? 11 : 10.5, T[i], i == 0 ? Yui.HEAD : new double[] { 170, 190, 215 }, false); }
    if (showDecks && CutHelp.decks) { double[] A = arr(m); double x = A[0]; for (Design.Deck D : y.td.decks) { if (x < Math.min(D.x0, D.x1) || x > Math.max(D.x0, D.x1)) continue; double yy = Interior.dkC(D, x), hw = Stations.halfOf(A, yy); if (hw <= 0) continue;
      ui.line(sx(-hw), sy(yy), sx(hw), sy(yy), 2, new double[] { 200, 230, 255 }, 190); ui.text(sx(hw) + 4, sy(yy) - 12, 10, "deck", new double[] { 200, 230, 255 }, false); } }
    List<Object> P = prof(m); for (int i = 0; i < P.size(); i++) { double[] q = pt(P.get(i)); for (int s = -1; s <= 1; s += 2) { double px = sx(s * q[1]), py = sy(q[0]); boolean on = i == selPt, hot = Math.hypot(in.mx - px, in.my - py) < 11; ui.rect(px - 4.5, py - 4.5, 9, 9, on ? YEL : (hot ? new double[] { 255, 255, 255 } : new double[] { 30, 40, 60 }), 255); ui.rect(px - 3, py - 3, 6, 6, on ? new double[] { 255, 120, 40 } : (s > 0 ? new double[] { 120, 220, 255 } : new double[] { 120, 160, 200 }), 255); } }
    { double[] A2 = arr(m); double hw = 0, ymin = 1e9, ymax = -1e9, yw = 0; for (Object pp : prof(m)) { double[] q = pt(pp); if (q[1] > hw) { hw = q[1]; yw = q[0]; } ymin = Math.min(ymin, q[0]); ymax = Math.max(ymax, q[0]); }
      double PXM = Data.PX_PER_M; double[] RC = { 190, 215, 240 }; if (hw > 0) { double py = sy(yw) - 16; ui.line(sx(-hw), py, sx(hw), py, 1.5, RC, 220); ui.line(sx(-hw), py - 6, sx(-hw), py + 6, 1.5, RC, 220); ui.line(sx(hw), py - 6, sx(hw), py + 6, 1.5, RC, 220); ui.text(sx(0), py - 16, 12, String.format(Locale.ROOT, "width of this cut: %.1f m", 2 * hw / PXM), RC, true);
        double vx = sx(hw) + 26; ui.line(vx, sy(ymin), vx, sy(ymax), 1.5, RC, 220); ui.line(vx - 6, sy(ymin), vx + 6, sy(ymin), 1.5, RC, 220); ui.line(vx - 6, sy(ymax), vx + 6, sy(ymax), 1.5, RC, 220); ui.text(vx + 8, (sy(ymin) + sy(ymax)) / 2 - 6, 11, String.format(Locale.ROOT, "%.1f m", (ymax - ymin) / PXM), RC, false); } }
    ui.text(CX + 10, CY + 8, 13, "LAYER " + (sel + 1) + " of " + o.size() + "   x = " + fmt(n(m, "x", 0)) + (flag(m, "castle") ? "   CASTLE" : "") + (flag(m, "hid") ? "   (hidden)" : ""), Yui.HEAD, false);
    ui.text(CX + CW - 300, CY + 8, 11, "wheel zoom | [ ] layer", new double[] { 170, 190, 215 }, false);
    ui.text(CX + CW / 2, CY + CH - 16, 11, "behind (towards the stern) = cyan, in front (towards the bow) = orange", new double[] { 150, 170, 200 }, true);
  }
  void drawStrip(Ui ui, List<Map<String, Object>> o) {
    ui.panel(SX - 6, SY - 4, SW + 12, SH + 8, 238); ui.rect(SX, SY, SW, SH, new double[] { 8, 20, 40 }, 255);
    ui.text(SX + 10, SY + 6, 12, "SIDE VIEW: every layer along the hull. Click one to pick it, drag a line to move it.", Yui.HEAD, false);
    double[] bx = stripBox(o); double top = 1e9, bot = -1e9; for (Map<String, Object> q : o) for (Object p : prof(q)) { double v = pt(p)[0]; top = Math.min(top, v); bot = Math.max(bot, v); }
    double ss = Math.min((SW - 40) / (bx[1] - bx[0]), (SH - 120) / Math.max(1, bot - top)); double ox = SX + 20, oy = SY + 66 - top * ss + ((SH - 120) - (bot - top) * ss) / 2;
    List<Map<String, Object>> a = new ArrayList<>(o); a.sort((u, v) -> Double.compare(n(u, "x", 0), n(v, "x", 0)));
    int k = a.size(); double[][] sil = new double[2 * k][]; for (int i = 0; i < k; i++) { List<Object> P = prof(a.get(i)); double px = ox + (n(a.get(i), "x", 0) - bx[0]) * ss; sil[i] = new double[] { px, oy + pt(P.get(0))[0] * ss }; sil[2 * k - 1 - i] = new double[] { px, oy + pt(P.get(P.size() - 1))[0] * ss }; }
    if (CutHelp.side) { final double fox = ox, foy = oy, fss = ss, fb0 = bx[0]; SideRef.silhouette(ui, y, v -> fox + (v - fb0) * fss, v -> foy + v * fss); }
    for (int i = 0; i < k; i++) { Map<String, Object> q = a.get(i); List<Object> P = prof(q); double px = ox + (n(q, "x", 0) - bx[0]) * ss, y0 = oy + pt(P.get(0))[0] * ss, y1 = oy + pt(P.get(P.size() - 1))[0] * ss; boolean s = q == o.get(sel), c = flag(q, "castle"), h = flag(q, "hid");
      double[] col = s ? YEL : (c ? ORANGE : CYAN); ui.line(px, y0, px, y1, s ? 3 : 1.5, col, h ? 70 : 230); ui.rect(px - 3, y0 - 3, 6, 6, col, h ? 90 : 255); ui.text(px, y1 + 6, 10, "L" + (o.indexOf(q) + 1), col, true); }
    { double xmin = n(a.get(0), "x", 0), xmax = n(a.get(k - 1), "x", 0), PXM = Data.PX_PER_M, ry = SY + 38; double[] RC = { 190, 215, 240 };      // the guide line: how long the side view is, in metres
      double px0 = ox + (xmin - bx[0]) * ss, px1 = ox + (xmax - bx[0]) * ss; ui.line(px0, ry, px1, ry, 1.5, RC, 200); ui.line(px0, ry - 6, px0, ry + 6, 1.5, RC, 220); ui.line(px1, ry - 6, px1, ry + 6, 1.5, RC, 220);
      for (double t = 0; t * PXM <= xmax - xmin + 1e-6; t += 5) { double px = ox + (xmin + t * PXM - bx[0]) * ss; boolean big = t % 10 == 0; ui.line(px, ry, px, ry + (big ? 6 : 3), 1, RC, 200); if (big && t > 0 && (xmax - xmin) / PXM - t > 3) ui.text(px, ry + 7, 9, (long) t + " m", RC, true); }
      ui.text((px0 + px1) / 2, ry - 15, 11, String.format(Locale.ROOT, "hull length %.1f m", (xmax - xmin) / PXM), RC, true);
      double sxp = ox + (n(o.get(sel), "x", 0) - bx[0]) * ss; ui.rect(sxp - 3, ry - 3, 6, 6, YEL, 255); ui.text(SX + SW - 12 - 215, SY + 23, 11, String.format(Locale.ROOT, "this cut: %.1f m from the left end", (n(o.get(sel), "x", 0) - xmin) / PXM), YEL, false); }
    boolean sternLeft = y.td.fwdSign() > 0; ui.text(SX + 10, SY + SH - 18, 11, sternLeft ? "<- STERN" : "BOW ->", new double[] { 170, 190, 215 }, false); ui.text(SX + SW - 70, SY + SH - 18, 11, sternLeft ? "BOW ->" : "<- STERN", new double[] { 170, 190, 215 }, false);
    ui.text(SX + SW / 2 - 110, SY + SH - 18, 11, "orange = castle", ORANGE, true);
  }
  void leftPanel(Yui l, List<Map<String, Object>> o) {
    YIn in = y.in; l.begin(in, LX, PY, LW, PH); l.title("LAYERS (bow to stern)");
    for (int i = 0; i < o.size(); i++) { Map<String, Object> m = o.get(i); String s = (flag(m, "hid") ? "[hidden] " : "") + "L" + (i + 1) + "   x " + fmt(n(m, "x", 0)) + (flag(m, "castle") ? "   CASTLE" : ""); if (l.btn(s, flag(m, "castle") ? new double[] { 140, 86, 30 } : Yui.BTN, i == sel)) { sel = i; selPt = -1; } }
    l.sep(); int g = l.grid(new String[] { "ADD LAYER", "DELETE LAYER" }, 2, -1); if (g == 0) addLayer(o); if (g == 1) deleteLayer(o);
    l.hint("ADD puts a new layer between this one and the next one towards the stern."); l.sep();
    l.head("GHOSTS (see through)"); ghostA = l.slider("lay_ghost", "see-through", ghostA, 0.05, 1.0, 0.05, "%.2f");
    g = l.grid(new String[] { showBehind ? "behind: ON" : "behind: off", showFront ? "front: ON" : "front: off", showDecks ? "decks: ON" : "decks: off" }, 3, -1); if (g == 0) showBehind = !showBehind; if (g == 1) showFront = !showFront; if (g == 2) showDecks = !showDecks;
    CutHelp.panel(l, "top view");
    l.sep(); l.head("MAKE LAYERS FROM THE HULL"); l.hint("Replaces all layers with an even set made from the hull as it is now (Undo brings them back).");
    double v = numRow(l, "ngen", "how many layers (2-" + Stations.MAX + ")", nGen); if (!Double.isNaN(v)) nGen = (int) Math.max(2, Math.min(Stations.MAX, v));
    v = numRow(l, "ncas", "how many are castle (stern end)", nCastle); if (!Double.isNaN(v)) nCastle = (int) Math.max(0, Math.min(nGen - 1, v));
    if (l.btn(sure ? "Sure? Click again" : "MAKE " + nGen + " BODY PLAN", sure ? Yui.RED : Yui.BTN, false)) { if (!sure) sure = true; else { y.pushUndo(y.snap()); Stations.generate(y, nGen, nCastle); y.refresh(true); sel = 0; selPt = -1; sure = false; say("Made " + nGen + " layers."); } }
    l.end();
  }
  void rightPanel(Yui r, List<Map<String, Object>> o) {
    YIn in = y.in; Map<String, Object> m = o.get(sel); List<Object> P = prof(m); r.begin(in, RX, PY, RW, PH); r.title("LAYER " + (sel + 1) + " of " + o.size());
    int g = r.grid(new String[] { "< PREV", "NEXT >" }, 2, -1); if (g == 0) { sel = Math.max(0, sel - 1); selPt = -1; } if (g == 1) { sel = Math.min(o.size() - 1, sel + 1); selPt = -1; }
    double v = numRow(r, "x", "position along the hull (x)", n(m, "x", 0)); if (!Double.isNaN(v)) setX(o, v);
    g = r.grid(new String[] { "-10", "-1", "+1", "+10" }, 4, -1); if (g >= 0) setX(o, n(m, "x", 0) + new double[] { -10, -1, 1, 10 }[g]);
    r.sep(); if (r.btn(flag(m, "castle") ? "CASTLE: ON (click to turn off)" : "CASTLE: off (click to make this a castle layer)", flag(m, "castle") ? new double[] { 140, 86, 30 } : Yui.BTN, flag(m, "castle"))) { y.pushUndo(y.snap()); if (flag(m, "castle")) m.remove("castle"); else m.put("castle", Boolean.TRUE); y.refresh(true); }
    if (r.btn(flag(m, "hid") ? "SHOW this layer" : "HIDE this layer", Yui.BTN, flag(m, "hid"))) { if (flag(m, "hid")) m.remove("hid"); else m.put("hid", Boolean.TRUE); }
    r.hint("A hidden layer is not drawn as a ghost; it still counts for the hull.");
    r.sep(); r.head("PROFILE (y, half-width)"); r.hint("Drag the squares in the picture, or type exact numbers here.");
    for (int i = 0; i < P.size(); i++) { double[] q = pt(P.get(i)); if (i == selPt) r.label("-> point " + (i + 1) + " (selected)", Yui.HEAD); double a = numRow(r, "py" + sel + "_" + i, "#" + (i + 1) + "  y", q[0]), b = numRow(r, "ph" + sel + "_" + i, "#" + (i + 1) + "  half-width", q[1]);
      if (!Double.isNaN(a) || !Double.isNaN(b)) { double lo = i > 0 ? pt(P.get(i - 1))[0] + 1 : -1e9, hi = i < P.size() - 1 ? pt(P.get(i + 1))[0] - 1 : 1e9; y.pushUndo(y.snap()); P.set(i, pt(Double.isNaN(a) ? q[0] : Math.max(lo, Math.min(hi, a)), Double.isNaN(b) ? q[1] : Math.max(0, b))); y.refresh(true); selPt = i; } }
    r.end();
  }
}
