package cp.yard;

import static cp.yard.Js.*;
import cp.*;
import cp.app.Ui;
import java.util.*;

/** The layers editor of the shipyard: the ship as a stack of SIDE VIEWS across its beam (z), like the layers of an image editor.
 *  Layer z = a cut through the ship, parallel to the keel, z px from the centre line: the hull is only there where it is wider than z, so the outer layers are small slices
 *  of the hull and the centre layer is the whole side view. You edit one layer at a time; the layer behind it (towards the centre) shows through with a transparency you set;
 *  any layer can be hidden. Below, a plan view (from above) shows where the layers cut the ship; click a line to pick a layer, drag it to move it.
 *  Phase 1 (this file): the layers, their hull slices, ghosts, decks and walls shown in them. Next: the interior editor merged in (walls in x, y and z, z-doors and z-openings), crew walking through the layers.
 *  Data: d["layers"] = [ { z, hid? } ] */
public final class YardLay {
  final Yard y; public boolean on;
  public int sel = 0; double ghostA = 0.35, zoomK = 1, msgT; boolean showBehind = true, showFront = false, showDecks = true, showWalls = true, sure; int nGen = 5; String msg = "", drag, before; boolean dirty;
  final HashMap<String, String> txt = new HashMap<>();
  static final double LX = 14, LW = 252, RX = 1000, RW = 266, CX = 278, CY = 56, CW = 710, CH = 372, SX = 278, SY = 436, SW = 710, SH = 268, PY = 52, PH = 656;
  static final int NX = 150, NY = 80;
  static final double[] BG = { 12, 26, 48 }, CYAN = { 110, 210, 255 }, ORANGE = { 255, 170, 80 }, YEL = { 255, 230, 90 }, WOOD = { 150, 108, 74 };

  YardLay(Yard y) { this.y = y; }
  public void enter() { on = true; sure = false; drag = null; Yui.focusId = null; if (list() == null || list().isEmpty()) generate(nGen, false); sel = Math.max(0, Math.min(sel, order().size() - 1)); }
  void say(String m) { msg = m; msgT = 6; }

  // ------------------------------------------------------------------ the layers
  List<Object> list() { return d().get("layers") instanceof List ? Js.L(d().get("layers")) : null; }
  Map<String, Object> d() { return y.d; }
  /** the layers from the outside (nearest to the viewer, widest z) to the centre */
  List<Map<String, Object>> order() { List<Map<String, Object>> r = new ArrayList<>(); List<Object> l = list(); if (l != null) for (Object o : l) r.add(O(o)); r.sort((a, b) -> Double.compare(n(b, "z", 0), n(a, "z", 0))); return r; }
  static boolean flag(Map<String, Object> m, String k) { return Boolean.TRUE.equals(m.get(k)); }
  void generate(int cnt, boolean undo) {
    cnt = Math.max(1, Math.min(24, cnt)); double hm = Math.max(10, beamMax()); if (undo) y.pushUndo(y.snap()); List<Object> out = new ArrayList<>();
    for (int i = 0; i < cnt; i++) { Map<String, Object> m = new LinkedHashMap<>(); m.put("z", cnt == 1 ? 0.0 : (double) Math.round(hm * 0.9 * (cnt - 1 - i) / (cnt - 1.0))); out.add(m); }
    d().put("layers", out); if (undo) y.refresh(true);
  }
  double beamMax() { double[] bx = y.hullBox(); if (bx == null) return 60; double m = 0; for (int i = 0; i <= 20; i++) for (int j = 0; j <= 12; j++) m = Math.max(m, y.stationHalf(false, bx[0] + (bx[1] - bx[0]) * i / 20, bx[2] + (bx[3] - bx[2]) * j / 12)); return m; }

  // ------------------------------------------------------------------ the hull as a grid of half-widths
  double[] bx; double[][] hw; double gx0, gdx, gy0, gdy;
  void grid() {
    bx = y.hullBox(); if (bx == null) { bx = new double[] { -100, 100, 0, 100 }; }
    gx0 = bx[0]; gdx = (bx[1] - bx[0]) / (NX - 1.0); gy0 = bx[2] - 4; gdy = (bx[3] - bx[2] + 8) / (NY - 1.0); hw = new double[NX][NY];
    for (int i = 0; i < NX; i++) for (int j = 0; j < NY; j++) hw[i][j] = y.stationHalf(false, gx0 + i * gdx, gy0 + j * gdy);
  }
  double hwAt(double x, double yy) { int i = (int) Math.round((x - gx0) / gdx), j = (int) Math.round((yy - gy0) / gdy); if (i < 0 || i >= NX || j < 0 || j >= NY) return 0; return hw[i][j]; }
  /** the hull cut at depth z: for each x the top and the bottom y where the hull is wider than z, as runs of polygons (world coordinates) */
  List<double[][]> slice(double z) {
    double zc = Math.max(z, 0.5); List<double[][]> runs = new ArrayList<>(); List<double[]> top = new ArrayList<>(), bot = new ArrayList<>();
    for (int i = 0; i <= NX; i++) {
      int a = -1, b = -1; if (i < NX) for (int j = 0; j < NY; j++) if (hw[i][j] >= zc) { if (a < 0) a = j; b = j; }
      if (a >= 0) { double x = gx0 + i * gdx; top.add(new double[] { x, gy0 + a * gdy }); bot.add(new double[] { x, gy0 + b * gdy }); }
      else if (!top.isEmpty() || i == NX) { if (top.size() >= 2) { double[][] p = new double[top.size() * 2][]; for (int k = 0; k < top.size(); k++) { p[k] = top.get(k); p[p.length - 1 - k] = bot.get(k); } runs.add(p); } top.clear(); bot.clear(); }
    }
    return runs;
  }

  // ------------------------------------------------------------------ the view
  double sc, ox, oy;
  void layout() { double w = Math.max(1, bx[1] - bx[0]), h = Math.max(1, bx[3] - bx[2] + 30); sc = Math.min((CW - 60) / w, (CH - 70) / h) * zoomK; ox = CX + CW / 2 - (bx[0] + bx[1]) / 2 * sc; oy = CY + 44 + (CH - 70 - h * sc) / 2 - (bx[2] - 10) * sc; }
  double sx(double x) { return ox + x * sc; }
  double sy(double v) { return oy + v * sc; }
  double[][] scr(double[][] p) { double[][] r = new double[p.length][]; for (int i = 0; i < r.length; i++) r[i] = new double[] { sx(p[i][0]), sy(p[i][1]) }; return r; }
  /** the plan strip: x as in the side view, z (across the ship) up and down from the centre line */
  double zs, zc;
  void layoutPlan(double hm) { zs = (SH - 78) / (2 * Math.max(10, hm) * 1.08); zc = SY + 38 + (SH - 78) / 2; }

  // ------------------------------------------------------------------ input
  public void update(double dt) {
    YIn in = y.in; if (msgT > 0) msgT -= dt; in.textFocus = Yui.focusId != null && Yui.focusId.startsWith("lay");
    List<Map<String, Object>> o = order(); if (o.isEmpty()) { generate(nGen, false); return; } sel = Math.max(0, Math.min(sel, o.size() - 1)); grid(); layout(); layoutPlan(beamMax());
    if (in.key((char) 27)) { on = false; return; }
    if (in.key('[')) sel = Math.max(0, sel - 1); if (in.key(']')) sel = Math.min(o.size() - 1, sel + 1);
    if ((in.ctrl && in.key('Z')) || in.key('U')) { y.undo(); sel = Math.min(sel, Math.max(0, order().size() - 1)); return; }
    if (Ui.in(in.mx, in.my, CX, CY, CW, CH) && in.wheel != 0) { zoomK = Math.max(0.5, Math.min(4, zoomK * Math.pow(1.0015, -in.wheel))); in.wheel = 0; }
    if (in.pressed && !in.rpressed && Ui.in(in.mx, in.my, SX, SY, SW, SH)) {
      int best = -1; double bd = 9; for (int i = 0; i < o.size(); i++) { double zz = n(o.get(i), "z", 0); for (int s = -1; s <= 1; s += 2) { double dd = Math.abs(in.my - (zc - s * zz * zs)); if (dd < bd) { bd = dd; best = i; } } }
      if (best >= 0) { sel = best; drag = "z"; before = y.snap(); dirty = false; }
    }
    if (drag != null) {
      if (!in.down) { if (dirty) { y.pushUndo(before); y.refresh(true); } drag = null; dirty = false; return; }
      Map<String, Object> m = o.get(sel); double z = Math.round(Math.abs(zc - in.my) / zs); double lo = 0, hi = 1e9; for (Map<String, Object> q : o) if (q != m) { double qz = n(q, "z", 0); if (qz < n(m, "z", 0)) lo = Math.max(lo, qz + 1); else hi = Math.min(hi, qz - 1); }
      m.put("z", Math.max(lo, Math.min(hi, z))); dirty = true;
    }
  }
  void setZ(List<Map<String, Object>> o, double nz) {
    Map<String, Object> m = o.get(sel); double lo = 0, hi = 1e9; for (Map<String, Object> q : o) if (q != m) { double qz = n(q, "z", 0); if (qz < n(m, "z", 0)) lo = Math.max(lo, qz + 1); else hi = Math.min(hi, qz - 1); }
    nz = Math.round(Math.max(lo, Math.min(hi, nz))); if (nz == n(m, "z", 0)) return; y.pushUndo(y.snap()); m.put("z", nz); y.refresh(true);
  }
  void addLayer(List<Map<String, Object>> o) {
    Map<String, Object> a = o.get(sel); Map<String, Object> b = sel + 1 < o.size() ? o.get(sel + 1) : null; double za = n(a, "z", 0), zb = b != null ? n(b, "z", 0) : -1;
    double nz = b != null ? Math.round((za + zb) / 2) : Math.round(za / 2); if (b != null && za - zb < 2 || b == null && za < 2) { say("No room for another layer here."); return; }
    Map<String, Object> m = new LinkedHashMap<>(); m.put("z", nz); y.pushUndo(y.snap()); list().add(m); y.refresh(true); sel = order().indexOf(m); say("Layer added at z = " + (long) nz);
  }
  void deleteLayer(List<Map<String, Object>> o) { if (o.size() <= 1) { say("A ship needs at least 1 layer."); return; } y.pushUndo(y.snap()); list().remove(o.get(sel)); y.refresh(true); sel = Math.max(0, Math.min(sel, o.size() - 2)); }
  static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v); }
  double numRow(Yui r, String id, String label, double cur) {
    String fid = "lay_" + id; r.head(label); if (!Yui.focusIs(fid)) txt.put(fid, fmt(cur)); String t = r.field(fid, txt.getOrDefault(fid, fmt(cur)), 8); txt.put(fid, t);
    if (r.fieldEnded) { try { return Double.parseDouble(t.trim().replace(',', '.')); } catch (NumberFormatException e) { say("Type a number"); } } return Double.NaN;
  }
  /** a quick check of the actions (used by the tests) */
  public String selfTest() { StringBuilder b = new StringBuilder(); grid(); List<Map<String, Object>> o = order(); int n0 = o.size(); sel = 1; addLayer(o); o = order(); b.append("add ").append(n0).append("->").append(o.size()); setZ(o, n(o.get(sel), "z", 0) + 2); b.append(" z=").append(fmt(n(order().get(sel), "z", 0))); deleteLayer(order()); b.append(" del->").append(order().size()); y.undo(); y.undo(); b.append(" undo2->").append(order().size());
    int runs = slice(0).size(), r30 = slice(30).size(); b.append(" slice0 runs=").append(runs).append(" slice30 runs=").append(r30); return b.toString(); }

  // ------------------------------------------------------------------ drawing
  public void draw(Ui ui) {
    YIn in = y.in; List<Map<String, Object>> o = order(); if (o.isEmpty()) return; sel = Math.max(0, Math.min(sel, o.size() - 1)); grid(); layout(); layoutPlan(beamMax());
    ui.rect(0, 0, 1280, 720, new double[] { 18, 52, 84 }, 255); ui.rect(0, 0, 1280, 720, BG, 200);
    ui.heading(640, 8, 24, "LAYERS", Yui.TITLE, true); ui.text(14, 34, 12, "Side views across the ship. The layer behind shows through.", new double[] { 200, 186, 150 }, false);
    if (btn(ui, 1120, 12, 144, 32, "BACK TO SHIPYARD", Yui.GREEN, 12)) { on = false; return; }
    drawCanvas(ui, o); drawPlan(ui, o);
    Yui.flat = true; Yui l = new Yui(ui), r = new Yui(ui); leftPanel(l, o); rightPanel(r, o); Yui.flat = false;
    if (msgT > 0) ui.text(640, 704, 14, msg, new double[] { 255, 224, 150 }, true); Yui.drawMenu(ui, in);
  }
  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, double size) { YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, false, hot, hot && in.down); double fs = Ui.fitSize(label, size, w - 14); ui.text(x + w / 2, y0 + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && in.pressed; }
  void fillRuns(Ui ui, List<double[][]> runs, double[] c, double a, double[] line, double la, double lw) {
    for (double[][] p : runs) { double[][] q = scr(p); ui.rects.fill(q, c[0], c[1], c[2], a); if (line != null) for (int i = 0; i < q.length; i++) { double[] u = q[i], v = q[(i + 1) % q.length]; ui.line(u[0], u[1], v[0], v[1], lw, line, la); } }
  }
  void drawCanvas(Ui ui, List<Map<String, Object>> o) {
    ui.panel(CX - 6, CY - 4, CW + 12, CH + 8, 238); ui.rect(CX, CY, CW, CH, new double[] { 8, 20, 40 }, 255);
    for (double g = Math.ceil(bx[0] / 50) * 50 - 100; g <= bx[1] + 100; g += 50) { double px = sx(g); if (px > CX && px < CX + CW) ui.rect(px, CY, 1, CH, new double[] { 60, 110, 170 }, 40); }
    for (double g = Math.floor(bx[2] / 50) * 50 - 100; g <= bx[3] + 100; g += 50) { double py = sy(g); if (py > CY && py < CY + CH) ui.rect(CX, py, CW, 1, new double[] { 60, 110, 170 }, 40); }
    Map<String, Object> m = o.get(sel); double z = n(m, "z", 0);
    List<double[][]> behind = null, front = null;
    if (showBehind && sel + 1 < o.size() && !flag(o.get(sel + 1), "hid")) { behind = slice(n(o.get(sel + 1), "z", 0)); fillRuns(ui, behind, CYAN, ghostA * 150, null, 0, 0); }
    if (showFront && sel > 0 && !flag(o.get(sel - 1), "hid")) { front = slice(n(o.get(sel - 1), "z", 0)); fillRuns(ui, front, ORANGE, ghostA * 150, null, 0, 0); }
    fillRuns(ui, slice(z), WOOD, flag(m, "hid") ? 60 : 150, new double[] { 235, 215, 170 }, 255, 2.2);
    if (behind != null) fillRuns(ui, behind, CYAN, 0, CYAN, 110 + 145 * ghostA, 2); if (front != null) fillRuns(ui, front, ORANGE, 0, ORANGE, 110 + 145 * ghostA, 2);
    double zc = Math.max(z, 0.5);
    if (showDecks) for (Design.Deck D : y.td.decks) { double xa = Math.min(D.x0, D.x1), xb = Math.max(D.x0, D.x1), px = Double.NaN, py = 0; for (double x = xa; x <= xb + 3; x += 4) { double xx = Math.min(x, xb), yy = Interior.dkC(D, xx); if (hwAt(xx, yy) >= zc) { if (!Double.isNaN(px)) ui.line(sx(px), sy(py), sx(xx), sy(yy), 2.2, new double[] { 200, 230, 255 }, 210); px = xx; py = yy; } else px = Double.NaN; } }
    if (showWalls) { for (Design.Wall W : y.td.walls) segIn(ui, W.a, W.b, zc, new double[] { 255, 200, 120 }, 2.2); for (Design.Beam B : y.td.beams) segIn(ui, B.a, B.b, zc, new double[] { 180, 140, 100 }, 1.6); }
    ui.text(CX + 10, CY + 8, 13, "LAYER " + (sel + 1) + " of " + o.size() + "   z = " + fmt(z) + (z == 0 ? "   (centre line: the whole side view)" : "") + (flag(m, "hid") ? "   (hidden)" : ""), Yui.HEAD, false);
    ui.text(CX + CW - 300, CY + 8, 11, "wheel zoom | [ ] other layer | cyan = behind", new double[] { 170, 190, 215 }, false);
    ui.text(CX + CW / 2, CY + CH - 16, 11, "bow and stern as in the shipyard; walls, decks and beams are shown where they reach this layer", new double[] { 150, 170, 200 }, true);
  }
  void segIn(Ui ui, double[] a, double[] b, double zc, double[] col, double w) {
    double px = Double.NaN, py = 0; int k = 14; for (int i = 0; i <= k; i++) { double x = a[0] + (b[0] - a[0]) * i / k, yy = a[1] + (b[1] - a[1]) * i / k; if (hwAt(x, yy) >= zc) { if (!Double.isNaN(px)) ui.line(sx(px), sy(py), sx(x), sy(yy), w, col, 220); px = x; py = yy; } else px = Double.NaN; }
  }
  void drawPlan(Ui ui, List<Map<String, Object>> o) {
    ui.panel(SX - 6, SY - 4, SW + 12, SH + 8, 238); ui.rect(SX, SY, SW, SH, new double[] { 8, 20, 40 }, 255);
    ui.text(SX + 10, SY + 6, 12, "PLAN VIEW (from above): where the layers cut the ship. Click a line to pick it, drag to move it.", Yui.HEAD, false);
    int k = NX; double[][] p = new double[2 * k][]; for (int i = 0; i < k; i++) { double w = 0; for (int j = 0; j < NY; j++) w = Math.max(w, hw[i][j]); double px = sx(gx0 + i * gdx); p[i] = new double[] { px, zc - w * zs }; p[2 * k - 1 - i] = new double[] { px, zc + w * zs }; }
    ui.rects.fill(p, WOOD[0], WOOD[1], WOOD[2], 70); ui.rect(CX, zc, CW, 1, CYAN, 90);
    for (int i = 0; i < o.size(); i++) { Map<String, Object> q = o.get(i); double zz = n(q, "z", 0); boolean s = i == sel, h = flag(q, "hid"); double[] col = s ? YEL : CYAN;
      for (int sg = -1; sg <= 1; sg += 2) { double yy = zc - sg * zz * zs; ui.line(CX + 8, yy, CX + CW - 8, yy, s ? 2.6 : 1.3, col, (h ? 60 : sg > 0 ? 230 : 110)); }
      ui.text(CX + CW - 28, zc - zz * zs - 13, 10, "L" + (i + 1) + (zz == 0 ? "" : " z" + fmt(zz)), col, true); }
    boolean sternLeft = y.td.fwdSign() > 0; ui.text(SX + 10, SY + SH - 18, 11, sternLeft ? "<- STERN" : "BOW ->", new double[] { 170, 190, 215 }, false); ui.text(SX + SW - 70, SY + SH - 18, 11, sternLeft ? "BOW ->" : "<- STERN", new double[] { 170, 190, 215 }, false);
  }
  void leftPanel(Yui l, List<Map<String, Object>> o) {
    YIn in = y.in; l.begin(in, LX, PY, LW, PH); l.title("LAYERS (outside to centre)");
    for (int i = 0; i < o.size(); i++) { Map<String, Object> m = o.get(i); double z = n(m, "z", 0); String s = (flag(m, "hid") ? "[hidden] " : "") + "L" + (i + 1) + "   z " + fmt(z) + (z == 0 ? "   (centre)" : i == 0 ? "   (outside)" : ""); if (l.btn(s, Yui.BTN, i == sel)) sel = i; }
    l.sep(); int g = l.grid(new String[] { "ADD LAYER", "DELETE LAYER" }, 2, -1); if (g == 0) addLayer(o); if (g == 1) deleteLayer(o);
    l.hint("ADD puts a layer between this one and the next one towards the centre."); l.sep();
    l.head("GHOSTS (see through)"); ghostA = l.slider("lay_ghost", "see-through", ghostA, 0.05, 1.0, 0.05, "%.2f");
    g = l.grid(new String[] { showBehind ? "behind: ON" : "behind: off", showFront ? "front: ON" : "front: off" }, 2, -1); if (g == 0) showBehind = !showBehind; if (g == 1) showFront = !showFront;
    g = l.grid(new String[] { showDecks ? "decks: ON" : "decks: off", showWalls ? "walls: ON" : "walls: off" }, 2, -1); if (g == 0) showDecks = !showDecks; if (g == 1) showWalls = !showWalls;
    l.sep(); l.head("MAKE LAYERS"); l.hint("Replaces all layers with an even set, from the outside of the hull to the centre (Undo brings them back).");
    double v = numRow(l, "ngen", "how many layers (1-24)", nGen); if (!Double.isNaN(v)) nGen = (int) Math.max(1, Math.min(24, v));
    if (l.btn(sure ? "Sure? Click again" : "MAKE " + nGen + " LAYERS", sure ? Yui.RED : Yui.BTN, false)) { if (!sure) sure = true; else { generate(nGen, true); sel = 0; sure = false; say("Made " + nGen + " layers."); } }
    l.sep(); if (l.btn("BODY PLAN (hull cross-sections)", new double[] { 40, 90, 110 }, false)) { on = false; y.sec.enter(); }
    l.hint("The body plan sets the shape of the hull; the layers are cuts through it."); l.end();
  }
  void rightPanel(Yui r, List<Map<String, Object>> o) {
    YIn in = y.in; Map<String, Object> m = o.get(sel); r.begin(in, RX, PY, RW, PH); r.title("LAYER " + (sel + 1) + " of " + o.size());
    int g = r.grid(new String[] { "< OUTER", "INNER >" }, 2, -1); if (g == 0) sel = Math.max(0, sel - 1); if (g == 1) sel = Math.min(o.size() - 1, sel + 1);
    double v = numRow(r, "z", "depth z (distance from the centre line)", n(m, "z", 0)); if (!Double.isNaN(v)) setZ(o, v);
    g = r.grid(new String[] { "-10", "-1", "+1", "+10" }, 4, -1); if (g >= 0) setZ(o, n(m, "z", 0) + new double[] { -10, -1, 1, 10 }[g]);
    r.sep(); if (r.btn(flag(m, "hid") ? "SHOW this layer" : "HIDE this layer", Yui.BTN, flag(m, "hid"))) { if (flag(m, "hid")) m.remove("hid"); else m.put("hid", Boolean.TRUE); }
    r.hint("A hidden layer is not drawn as a ghost.");
    r.sep(); r.head("THIS LAYER"); double z = Math.max(n(m, "z", 0), 0.5); double a = 1e9, b = -1e9; for (double[][] run : slice(z)) for (double[] q : run) { a = Math.min(a, q[0]); b = Math.max(b, q[0]); }
    r.label(a > b ? "the hull does not reach this far out" : "hull reaches from x " + fmt(a) + " to " + fmt(b), Yui.HEAD); r.label("length here: " + (a > b ? "-" : fmt(b - a)), Yui.HEAD);
    r.sep(); r.head("COMING NEXT"); r.hint("The interior editor moves in here: walls in x, y and z, doors and openings between layers, stairs, beds. Crew will walk through the layers."); r.end();
  }
}
