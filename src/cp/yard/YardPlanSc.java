package cp.yard;

import static cp.yard.Js.*;
import cp.*;
import cp.app.Ui;
import java.util.*;

/** The PLAN CUTS screen: the third cut system of the ship (the other two are the SIDE layers and the CROSS sections).
 *  A plan cut is a top-down slice of the hull: one for every deck, the required empty-hull slices, and your own cuts.
 *  You edit one at a time (drag the outline points, or type numbers); the side view below shows where it cuts. Data and rules are in {@link Plans}. */
public final class YardPlanSc {
  final Yard y; public boolean on;
  int sel = 0, selPt = -1; double zoomK = 1, msgT; String msg = "", drag, before; boolean dirty; boolean ghost = true, rulers = true; final HashMap<String, String> txt = new HashMap<>();
  static final double LX = 14, LW = 252, RX = 1000, RW = 266, CX = 278, CY = 56, CW = 710, CH = 410, SX = 278, SY = 476, SW = 710, SH = 228, PY = 52, PH = 656;
  static final double[] BG = { 12, 26, 48 }, CYAN = { 110, 210, 255 }, ORANGE = { 255, 170, 80 }, YEL = { 255, 230, 90 }, WOOD = { 150, 108, 74 };

  YardPlanSc(Yard y) { this.y = y; }
  public void enter() { on = true; selPt = -1; drag = null; Yui.focusId = null; y.sync(); }
  void say(String m) { msg = m; msgT = 6; }
  List<Plans.Sl> sl() { y.sync(); return Plans.slices(y); }

  // ---- view: x along the hull (left to right as in the side view), half-breadth up and down
  double bx0, bx1, hbMax, sc, cx0, cy0;
  void layout() {
    double[] bx = y.hullBox(); if (bx == null) bx = new double[] { -100, 100, 0, 100 }; bx0 = bx[0] - 30; bx1 = bx[1] + 30; hbMax = 30;
    for (Plans.Sl s : Plans.slices(y)) for (Object p : Plans.plan(y, s)) hbMax = Math.max(hbMax, Js.pt(p)[1]);
    sc = Math.min((CW - 30) / (bx1 - bx0), (CH - 70) / (2 * hbMax * 1.15)) * zoomK; cx0 = CX + CW / 2 - (bx0 + bx1) / 2 * sc; cy0 = CY + CH / 2 + 8;
  }
  double sx(double x) { return cx0 + x * sc; }
  double sy(double v) { return cy0 + v * sc; }
  double wx(double px) { return (px - cx0) / sc; }
  double wv(double py) { return (py - cy0) / sc; }
  double[] hy() { return Plans.heightRange(y); }
  double stripSc() { double[] h = hy(); return Math.min((SW - 40) / (bx1 - bx0), (SH - 90) / Math.max(1, h[1] - h[0])); }
  double stx(double x) { return SX + 20 + (x - bx0) * stripSc(); }
  double sty(double v) { return SY + 60 + (v - hy()[0]) * stripSc(); }

  // ---- input
  public void update(double dt) {
    YIn in = y.in; if (msgT > 0) msgT -= dt; in.textFocus = Yui.focusId != null && Yui.focusId.startsWith("pl_");
    List<Plans.Sl> L = sl(); if (L.isEmpty()) { on = false; return; } sel = Math.max(0, Math.min(sel, L.size() - 1)); layout();
    if (in.key((char) 27)) { if (selPt >= 0) selPt = -1; else on = false; return; }
    if (in.key('[')) { sel = Math.max(0, sel - 1); selPt = -1; } if (in.key(']')) { sel = Math.min(L.size() - 1, sel + 1); selPt = -1; }
    if ((in.key((char) 46) || in.key((char) 8) || in.key((char) 127)) && selPt >= 0) deletePoint(L.get(sel));
    if ((in.ctrl && in.key('Z')) || in.key('U')) { y.undo(); selPt = -1; return; }
    if (Ui.in(in.mx, in.my, CX, CY, CW, CH) && in.wheel != 0) { zoomK = Math.max(0.4, Math.min(4, zoomK * Math.pow(1.0015, -in.wheel))); in.wheel = 0; layout(); }
    Plans.Sl s = L.get(sel);
    if (in.pressed && !in.rpressed) { if (Ui.in(in.mx, in.my, CX, CY, CW, CH)) pressCanvas(s); else if (Ui.in(in.mx, in.my, SX, SY, SW, SH)) pressStrip(L); }
    if (in.rpressed && Ui.in(in.mx, in.my, CX, CY, CW, CH) && selPt >= 0) deletePoint(s);
    if (drag != null) {
      if (!in.down) { release(); return; }
      List<Object> p = Plans.ensure(y, s);
      if (drag.equals("pt") && selPt >= 0 && selPt < p.size()) {
        double x = in.shift ? wx(in.mx) : y.snap5(wx(in.mx)), hb = Math.abs(in.shift ? wv(in.my) : y.snap5(wv(in.my)));
        double lo = selPt > 0 ? Js.pt(p.get(selPt - 1))[0] + 2 : -1e9, hi = selPt + 1 < p.size() ? Js.pt(p.get(selPt + 1))[0] - 2 : 1e9; x = Math.max(lo, Math.min(hi, x)); hb = Math.max(2, Math.min(Plans.ph() - 4, hb));
        List<Object> q = Js.L(p.get(selPt)); q.set(0, (Object) Double.valueOf(x)); q.set(1, (Object) Double.valueOf(hb)); dirty = true;
      } else if (drag.equals("cut") && s.custom) {
        double[] h = hy(); double v = h[0] + (in.my - sty(h[0])) / stripSc(); s.holder.put("y", Double.valueOf(Math.max(h[0] + 4, Math.min(h[1] - 4, in.shift ? v : y.snap5(v))))); dirty = true;
      }
    }
  }
  void release() { if (dirty) { y.pushUndo(before); y.refresh(true); if (drag != null && drag.equals("cut")) reselectCustom(); } drag = null; dirty = false; before = null; }
  void reselectCustom() { }
  void startDrag(String k) { drag = k; before = y.snap(); dirty = false; }
  void pressCanvas(Plans.Sl s) {
    YIn in = y.in; List<Object> p = Plans.plan(y, s); int best = -1; double bd = 11;
    for (int i = 0; i < p.size(); i++) { double[] q = Js.pt(p.get(i)); for (int sd = -1; sd <= 1; sd += 2) { double d = Math.hypot(in.mx - sx(q[0]), in.my - sy(sd * q[1])); if (d < bd) { bd = d; best = i; } } }
    if (best >= 0) { selPt = best; Plans.ensure(y, s); startDrag("pt"); return; }
    for (int i = 0; i + 1 < p.size(); i++) { double[] a = Js.pt(p.get(i)), b = Js.pt(p.get(i + 1)); double X = wx(in.mx); if (X <= a[0] + 4 || X >= b[0] - 4) continue; double u = (X - a[0]) / Math.max(1, b[0] - a[0]), hh = a[1] + (b[1] - a[1]) * u;
      for (int sd = -1; sd <= 1; sd += 2) if (Math.abs(in.my - sy(sd * hh)) < 8 && p.size() < 24) { startDrag("pt"); List<Object> st = Plans.ensure(y, s); st.add(i + 1, Js.pt(Math.round(X), Math.round(hh))); selPt = i + 1; dirty = true; return; } }
    selPt = -1;
  }
  void deletePoint(Plans.Sl s) { List<Object> p = Plans.plan(y, s); if (selPt <= 0 || selPt >= p.size() - 1) { say("The two ends stay."); return; } if (p.size() <= 4) { say("At least four points remain."); return; } y.pushUndo(y.snap()); Plans.ensure(y, s).remove(selPt); selPt = -1; y.refresh(true); }
  void pressStrip(List<Plans.Sl> L) {
    YIn in = y.in; int best = -1; double bd = 9; for (int i = 0; i < L.size(); i++) { Plans.Sl s = L.get(i); if (Plans.HID.contains(Plans.key(s))) continue; double d = Math.abs(in.my - sty(s.y)); if (d < bd && in.mx > stx(s.x0) - 30 && in.mx < stx(s.x1) + 30) { bd = d; best = i; } }
    if (best >= 0) { sel = best; selPt = -1; if (L.get(best).custom) startDrag("cut"); }
  }

  // ---- drawing
  public void draw(Ui ui) {
    YIn in = y.in; List<Plans.Sl> L = sl(); if (L.isEmpty()) return; sel = Math.max(0, Math.min(sel, L.size() - 1)); layout();
    ui.rect(0, 0, 1280, 720, new double[] { 18, 52, 84 }, 255); ui.rect(0, 0, 1280, 720, BG, 200);
    ui.heading(14, 6, 22, "PLAN CUTS", Yui.TITLE, false);
    ui.text(14, 40, 12, "Top-down cuts: every deck and hull slice.", new double[] { 200, 186, 150 }, false);
    CutTabs.draw(y, ui, 2);
    if (btn(ui, 1120, 12, 144, 32, "BACK TO SHIPYARD", Yui.GREEN, 12)) { on = false; return; }
    drawCanvas(ui, L); drawStrip(ui, L);
    Yui.flat = true; Yui l = new Yui(ui), r = new Yui(ui); leftPanel(l, L); rightPanel(r, L); Yui.flat = false;
    if (msgT > 0) ui.text(640, 704, 14, msg, new double[] { 255, 224, 150 }, true);
    Yui.drawMenu(ui, in);
  }
  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, false, hot, hot && in.down); double fs = Ui.fitSize(label, size, w - 14); ui.text(x + w / 2, y0 + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && in.pressed;
  }
  double[][] poly(Plans.Sl s) { List<Object> p = Plans.plan(y, s); int n = p.size(); double[][] r = new double[2 * n][]; for (int i = 0; i < n; i++) { double[] q = Js.pt(p.get(i)); r[i] = new double[] { sx(q[0]), sy(-q[1]) }; r[2 * n - 1 - i] = new double[] { sx(q[0]), sy(q[1]) }; } return r; }
  void outline(Ui ui, double[][] p, double w, double[] c, double a) { for (int i = 0; i < p.length; i++) { double[] u = p[i], v = p[(i + 1) % p.length]; ui.line(u[0], u[1], v[0], v[1], w, c, a); } }
  void drawCanvas(Ui ui, List<Plans.Sl> L) {
    YIn in = y.in; Plans.Sl s = L.get(sel); ui.panel(CX - 6, CY - 4, CW + 12, CH + 8, 238); ui.rect(CX, CY, CW, CH, new double[] { 8, 20, 40 }, 255);
    for (double g = Math.ceil(bx0 / 20) * 20; g <= bx1; g += 20) { double px = sx(g); if (px > CX && px < CX + CW) ui.rect(px, CY, 1, CH, new double[] { 60, 110, 170 }, g % 100 == 0 ? 70 : 28); }
    for (double g = -Math.ceil(hbMax / 20) * 20 - 20; g <= hbMax + 40; g += 20) { double py = sy(g); if (py > CY && py < CY + CH) ui.rect(CX, py, CW, 1, new double[] { 60, 110, 170 }, g % 100 == 0 ? 70 : 28); }
    for (double xx = CX; xx < CX + CW; xx += 12) ui.rect(xx, cy0 - 0.5, 6, 1, CYAN, 120);
    if (ghost && sel > 0) { double[][] up = poly(L.get(sel - 1)); ui.rects.fill(up, CYAN[0], CYAN[1], CYAN[2], 40); outline(ui, up, 2, CYAN, 150); }
    if (ghost && sel + 1 < L.size()) { double[][] dn = poly(L.get(sel + 1)); outline(ui, dn, 2, ORANGE, 120); }
    if (CutHelp.decks) for (Plans.Sl o : L) if (o.deck && o != s && !Plans.HID.contains(Plans.key(o))) outline(ui, poly(o), 1.2, new double[] { 255, 190, 110 }, 90);
    double[][] p = poly(s); ui.rects.fill(p, WOOD[0], WOOD[1], WOOD[2], 150); outline(ui, p, 2.5, new double[] { 235, 215, 170 }, 255);
    if (CutHelp.guns) for (Design.Mount m : y.td.mounts) if (m.band == Design.NOBAND && m.y <= s.y + 4 && m.y > s.y - 80) { double px = sx(m.x), py = sy(m.z); ui.line(px - 6, py, px + 6, py, 2, new double[] { 255, 200, 120 }, 255); ui.line(px, py - 6, px, py + 6, 2, new double[] { 255, 200, 120 }, 255); }
    if (CutHelp.masts) for (Mast m : y.td.masts) { double px = sx(m.x), py = sy(m.z); ui.line(px - 6, py - 6, px + 6, py + 6, 2, new double[] { 190, 255, 160 }, 255); ui.line(px - 6, py + 6, px + 6, py - 6, 2, new double[] { 190, 255, 160 }, 255); ui.text(px + 8, py - 6, 10, "mast", new double[] { 190, 255, 160 }, false); }
    List<Object> P = Plans.plan(y, s); for (int i = 0; i < P.size(); i++) { double[] q = Js.pt(P.get(i)); for (int sd = -1; sd <= 1; sd += 2) { double px = sx(q[0]), py = sy(sd * q[1]); boolean on = i == selPt, hot = Math.hypot(in.mx - px, in.my - py) < 11; ui.rect(px - 4.5, py - 4.5, 9, 9, on ? YEL : (hot ? new double[] { 255, 255, 255 } : new double[] { 235, 235, 235 }), 255); } }
    if (rulers) { double PXM = Data.PX_PER_M; double[] RC = { 190, 215, 240 }; double[] bx = y.hullBox(); if (bx != null) { double ry = CY + CH - 22; ui.line(sx(bx[0]), ry, sx(bx[1]), ry, 1.5, RC, 200); for (double t = 0; t * PXM <= bx[1] - bx[0] + 1e-6; t += 5) { double px = sx(bx[0] + t * PXM); ui.line(px, ry, px, ry + (t % 10 == 0 ? 7 : 3), 1, RC, 200); if (t % 10 == 0 && t > 0) ui.text(px, ry + 8, 9, (long) t + " m", RC, true); }
        double hw = 0; for (Object po : P) hw = Math.max(hw, Js.pt(po)[1]); ui.text(sx((bx[0] + bx[1]) / 2), ry - 16, 11, String.format(Locale.ROOT, "hull %.1f m   this cut: beam %.1f m", (bx[1] - bx[0]) / PXM, 2 * hw / PXM), RC, true); } }
    ui.text(CX + 10, CY + 8, 13, s.name + "   y = " + Math.round(s.y) + (s.deck ? "   (a deck)" : s.custom ? "   (your cut)" : "   (required hull slice)"), Yui.HEAD, false);
    ui.text(CX + CW - 300, CY + 8, 11, "wheel zoom | click outline: add | Del: remove | [ ] cut", new double[] { 170, 190, 215 }, false);
    ui.text(CX + 10, CY + 28, 11, "cyan = the cut above, orange = the cut below", new double[] { 150, 170, 200 }, false);
    if (CutHelp.tips) { String[] T = { "TIPS", "Drag a square: move a point.", "Click the outline: add a point.", "Del or right-click: remove it.", "Hold Shift: no snapping.", "The two end points stay at the ends." }; for (int i = 0; i < T.length; i++) ui.text(CX + 10, CY + CH - 128 + i * 15, i == 0 ? 11 : 10.5, T[i], i == 0 ? Yui.HEAD : new double[] { 170, 190, 215 }, false); }
    if (CutHelp.other) { double mxw = Ui.in(in.mx, in.my, CX, CY, CW, CH) ? wx(in.mx) : (selPt >= 0 && selPt < P.size() ? Js.pt(P.get(selPt))[0] : (bx0 + bx1) / 2); double lx = sx(mxw); ui.line(lx, CY + 40, lx, CY + CH - 70, 1.2, CutHelp.CYAN, 140);
      CutHelp.crossInset(ui, y, CX + CW - 188, CY + CH - 156, 176, 130, mxw, s.y); }
  }
  void drawStrip(Ui ui, List<Plans.Sl> L) {
    ui.panel(SX - 6, SY - 4, SW + 12, SH + 8, 238); ui.rect(SX, SY, SW, SH, new double[] { 8, 20, 40 }, 255);
    ui.text(SX + 10, SY + 6, 12, "SIDE VIEW: every cut is a line. Click one to pick it. Drag your own cuts up or down.", Yui.HEAD, false);
    if (CutHelp.side) SideRef.silhouette(ui, y, this::stx, this::sty);
    else for (cp.Block b : y.td.blocks) { double[][] q = new double[b.pts.length][]; for (int i = 0; i < q.length; i++) q[i] = new double[] { stx(b.pts[i][0]), sty(b.pts[i][1]) }; outline(ui, q, 1, new double[] { 150, 170, 200 }, 120); }
    if (CutHelp.guns) for (Design.Mount m : y.td.mounts) ui.rect(stx(m.x) - 2, sty(m.y) - 2, 4, 4, new double[] { 255, 200, 120 }, 255);
    if (CutHelp.masts) for (Mast m : y.td.masts) { ui.line(stx(m.x), Math.min(SY + SH - 4, sty(m.y)), stx(m.x), Math.max(SY + 22, sty(m.y - m.h)), 1.5, new double[] { 190, 255, 160 }, 230); }
    for (int i = 0; i < L.size(); i++) { Plans.Sl s = L.get(i); if (Plans.HID.contains(Plans.key(s))) continue; boolean a = i == sel; double[] col = a ? YEL : s.deck ? ORANGE : new double[] { 60, 255, 90 };
      double ly = sty(s.y); ui.line(stx(s.x0) - 14, ly, stx(s.x1) + 14, ly, a ? 3.5 : 1.5, col, a ? 255 : 170); ui.rect(stx(s.x1) + 14 - 3, ly - 3, 6, 6, col, 255);
      if (a) ui.text(stx(s.x1) + 22, ly - 7, 12, s.name, col, false); else ui.text(stx(s.x0) - 20, ly - 6, 9, s.deck ? "D" + s.name.substring(5) : s.custom ? "C" + (s.idx + 1) : "S" + (s.idx + 1), col, true); }
    boolean sternLeft = y.td.fwdSign() > 0; ui.text(SX + 10, SY + SH - 18, 11, sternLeft ? "<- STERN" : "BOW ->", new double[] { 170, 190, 215 }, false); ui.text(SX + SW - 70, SY + SH - 18, 11, sternLeft ? "BOW ->" : "<- STERN", new double[] { 170, 190, 215 }, false);
    ui.text(SX + SW / 2, SY + SH - 18, 11, "orange = deck   green = hull slice", new double[] { 170, 190, 215 }, true);
  }
  void leftPanel(Yui l, List<Plans.Sl> L) {
    YIn in = y.in; l.begin(in, LX, PY, LW, PH); l.title("PLAN CUTS (top to bottom)");
    for (int i = 0; i < L.size(); i++) { Plans.Sl s = L.get(i); boolean hid = Plans.HID.contains(Plans.key(s)); if (l.btn((hid ? "[hidden] " : "") + s.name + "   y " + Math.round(s.y), s.deck ? new double[] { 140, 86, 30 } : Yui.BTN, i == sel)) { sel = i; selPt = -1; } }
    l.sep(); int g = l.grid(new String[] { "ADD CUT", "DELETE CUT" }, 2, -1); if (g == 0) { if (L.size() >= 24) say("Cut limit reached"); else { Plans.addCut(y); y.sync(); List<Plans.Sl> n2 = Plans.slices(y); for (int i = 0; i < n2.size(); i++) if (n2.get(i).custom) sel = i; selPt = -1; say("Cut added in the tallest gap."); } }
    if (g == 1) { if (L.get(sel).custom) { y.pushUndo(y.snap()); y.list("cuts").remove(L.get(sel).idx); y.refresh(true); sel = Math.max(0, sel - 1); selPt = -1; } else say("Only your own cuts can be deleted."); }
    l.hint("ADD puts a cut in the tallest stretch of hull. Decks come from the cutaway; required hull slices keep their height.");
    { int need = Plans.needed(y), cnt = Plans.extraCount(y); if (need > 0) { l.sep(); l.label("Empty-hull slices: " + cnt + "  (at least " + need + ")", Yui.WHITE);
        int pg = l.grid(new String[] { "- fewer", "+ more" }, 2, -1); if (pg >= 0) { y.pushUndo(y.snap()); y.d.put("planAdd", Double.valueOf(Math.max(0, Math.min(Plans.MAX_EXTRA - need, Plans.extraAdd(y) + (pg == 1 ? 1 : -1))))); y.refresh(true); } } }
    l.sep(); l.head("SHOW");
    g = l.grid(new String[] { ghost ? "neighbours: ON" : "neighbours: off", rulers ? "rulers: ON" : "rulers: off", "show all", "hide all but this" }, 2, -1);
    if (g == 0) ghost = !ghost; if (g == 1) rulers = !rulers; if (g == 2) Plans.HID.clear(); if (g == 3) { for (int i = 0; i < L.size(); i++) if (i != sel) Plans.HID.add(Plans.key(L.get(i))); }
    CutHelp.panel(l, "cross section");
    l.end();
  }
  double numRow(Yui r, String id, String label, double cur) {
    String fid = "pl_" + id; r.head(label); if (!Yui.focusIs(fid)) txt.put(fid, YardSec.fmt(cur)); String t = r.field(fid, txt.getOrDefault(fid, YardSec.fmt(cur)), 8); txt.put(fid, t);
    if (r.fieldEnded) { try { return Double.parseDouble(t.trim().replace(',', '.')); } catch (NumberFormatException e) { say("Type a number"); } } return Double.NaN;
  }
  void rightPanel(Yui r, List<Plans.Sl> L) {
    YIn in = y.in; Plans.Sl s = L.get(sel); List<Object> P = Plans.plan(y, s); r.begin(in, RX, PY, RW, PH); r.title("CUT " + (sel + 1) + " of " + L.size());
    int g = r.grid(new String[] { "< PREV", "NEXT >" }, 2, -1); if (g == 0) { sel = Math.max(0, sel - 1); selPt = -1; } if (g == 1) { sel = Math.min(L.size() - 1, sel + 1); selPt = -1; }
    r.label(s.name, Yui.HEAD); r.label(s.deck ? "A deck (move it in the cutaway)" : s.custom ? "Your own cut" : "Required hull slice (fixed height)", Yui.WHITE);
    if (s.custom) { double v = numRow(r, "y", "height of the cut (y)", s.y); if (!Double.isNaN(v)) { y.pushUndo(y.snap()); s.holder.put("y", Double.valueOf(v)); y.refresh(true); }
      g = r.grid(new String[] { "Up 4", "Down 4" }, 2, -1); if (g >= 0) { y.pushUndo(y.snap()); s.holder.put("y", Double.valueOf(s.y + (g == 0 ? -4 : 4))); y.refresh(true); } }
    r.sep(); String k = Plans.key(s); if (r.btn(Plans.HID.contains(k) ? "SHOW this cut" : "HIDE this cut", Yui.BTN, Plans.HID.contains(k))) { if (!Plans.HID.remove(k)) Plans.HID.add(k); }
    if (r.btn("Reset outline to automatic", Yui.BTN, false)) { if (s.holder != null && s.holder.get("plan") != null) { y.pushUndo(y.snap()); s.holder.remove("plan"); y.refresh(true); selPt = -1; } else say("This cut has no edited outline."); }
    r.sep(); r.head("OUTLINE (x, half-width)"); r.hint("Drag the squares in the picture, or type exact numbers here. The two end points keep their place at the ends.");
    for (int i = 0; i < P.size(); i++) { double[] q = Js.pt(P.get(i)); if (i == selPt) r.label("-> point " + (i + 1) + " (selected)", Yui.HEAD); double a = numRow(r, "px" + sel + "_" + i, "#" + (i + 1) + "  x", q[0]), b = numRow(r, "ph" + sel + "_" + i, "#" + (i + 1) + "  half-width", q[1]);
      if (!Double.isNaN(a) || !Double.isNaN(b)) { List<Object> E = Plans.ensure(y, s); double lo = i > 0 ? Js.pt(E.get(i - 1))[0] + 2 : -1e9, hi = i + 1 < E.size() ? Js.pt(E.get(i + 1))[0] - 2 : 1e9; y.pushUndo(y.snap()); E.set(i, Js.pt(Double.isNaN(a) ? q[0] : Math.max(lo, Math.min(hi, a)), Double.isNaN(b) ? q[1] : Math.max(2, Math.min(Plans.ph() - 4, b)))); y.refresh(true); selPt = i; } }
    r.end();
  }
}
