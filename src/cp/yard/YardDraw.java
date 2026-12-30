package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import cp.app.Ui;
import cp.draw.*;
import java.util.*;

/** Draws the blueprint: grid, the ship the way it will look, and every guide and handle of the active tool (js: dock.js drawDock). */
public abstract class YardDraw extends YardTools {
  public Ui ui;
  static final double[] C_WHITE = { 255, 255, 255 }, C_YEL = { 255, 230, 90 }, C_RED = { 255, 90, 70 }, C_CYAN = { 90, 230, 255 }, C_ORA = { 255, 150, 40 }, C_DARK = { 30, 30, 30 }, C_GRN = { 120, 255, 200 }, C_REDL = { 255, 60, 60 }, C_GOLD = { 255, 210, 40 };
  public boolean viewMode() { return tool.equals("view"); }
  protected Gfx.Tf tf() { return (x, y) -> new double[] { ox + x * zoom, oy + y * zoom }; }

  void ln(double x1, double y1, double x2, double y2, double th, double[] col, double a, Gfx.Tf t) { Gfx.line(ui.rects, x1, y1, x2, y2, th, col, a, t); }
  void ring(double sx, double sy, double r, double[] col, double a) { Gfx.circle(ui.rects, sx, sy, r, col, a, null, 10); }
  void dot(double[] q, double r, double[] col) { ring(q[0], q[1], r + 1.5, C_DARK, 255); ring(q[0], q[1], r, col, 255); }
  void outline(double[][] P, double th, double[] col, double a, Gfx.Tf t) { for (int i = 0; i < P.length; i++) { double[] q = P[(i + 1) % P.length]; ln(P[i][0], P[i][1], q[0], q[1], th, col, a, t); } }
  void box(double[] q, double r, double[] col) { Gfx.poly(ui.rects, new double[][] { { q[0] - r, q[1] - r }, { q[0] + r, q[1] - r }, { q[0] + r, q[1] + r }, { q[0] - r, q[1] + r } }, col, 255, null); }

  /** a design as the lists the hull drawing wants */
  List<Body.Blk> expandedBlocks() {
    ArrayList<Body.Blk> r = new ArrayList<>();
    for (Body.ExpPart e : Body.expand(td.blocks)) { Body.Blk b = new Body.Blk(); b.pts = e.pts; b.mat = e.mat; b.wood = e.wood; b.tex = e.tex; b.cl = e.cl; b.tint = e.tint; b.inner = e.inner; b.src = e.src; b.d = e.d; b.alive = true; b.hp = b.maxHp = 1; r.add(b); }
    return r;
  }
  /** a cheap signature of everything the paint clipping depends on: the hull blocks' points and the paint blocks (so the costly clip runs only after an edit, not every frame) */
  long paintSig() {
    long h = 1469598103934665603L;
    for (Block bl : td.blocks) { h = h * 31 + bl.pts.length; for (double[] p : bl.pts) { h = h * 1099511628211L + Double.doubleToLongBits(p[0]); h = h * 1099511628211L + Double.doubleToLongBits(p[1]); } }
    for (Design.Paint p : td.paint) { h = h * 31 + p.pts.length + 7 * p.z + 13 * p.d + (p.mat == null ? 0 : p.mat.hashCode()) + 17 * p.tex + (p.tint == null ? 0 : java.util.Arrays.hashCode(p.tint)); for (double[] q : p.pts) { h = h * 1099511628211L + Double.doubleToLongBits(q[0]); h = h * 1099511628211L + Double.doubleToLongBits(q[1]); } }
    return h * 31 + (cutaway ? 1 : 0);
  }
  long prSig = Long.MIN_VALUE, poSig = Long.MIN_VALUE; List<Body.PaintRt> prCache; List<Integer> poCache;
  List<Body.PaintRt> paintRt() { long sg = paintSig(); if (prCache != null && sg == prSig) return prCache; prSig = sg; return prCache = paintRt0(); }
  List<Body.PaintRt> paintRt0() { ArrayList<Body.PaintRt> r = new ArrayList<>(); List<double[][]> hp = new ArrayList<>(); for (Block bl : td.blocks) hp.add(bl.pts); for (Design.Paint p : td.paint) if (!p.ins) for (double[][] pc : (p.free ? (cutaway ? new ArrayList<double[][]>() : java.util.Collections.singletonList(p.pts)) : Geo.clipToUnion(p.pts, Design.hullFor(p, hp, td.blocks)))) { Body.PaintRt q = new Body.PaintRt(); q.free = p.free; q.pts = pc; q.mat = p.mat; q.tex = p.tex; q.tint = p.tint; q.z = p.z; q.d = p.d; r.add(q); } return r; }
  /** the paint blocks that stick out past the hull */
  public List<Integer> paintOut() { long sg = paintSig(); if (poCache != null && sg == poSig) return poCache; poSig = sg; return poCache = paintOut0(); }
  List<Integer> paintOut0() { List<double[][]> hp = new ArrayList<>(); for (Block bl : td.blocks) hp.add(bl.pts); List<Integer> r = new ArrayList<>(); for (int i = 0; i < td.paint.size(); i++) { if (td.paint.get(i).wl || td.paint.get(i).fb >= 0 || td.paint.get(i).free) continue; double[][] pp = td.paint.get(i).pts; double out = Geo.outsideArea(pp, hp); if (out > Math.max(60, 0.12 * Math.abs(Geo.polyArea(pp)))) r.add(i); } return r; }
  List<Body.WinRt> winRt() { ArrayList<Body.WinRt> r = new ArrayList<>(); for (Design.Win w : td.windows) { Body.WinRt q = new Body.WinRt(); q.x = w.x; q.y = w.y; q.w = w.w; q.h = w.h; q.s = w.s; q.fl = w.fl; q.d = w.d; q.a = w.a; r.add(q); } return r; }

  /** a piece of the picture that depends on the design, the zoom and the pan only: cut once, then pasted until one of them changes */
  final java.util.HashMap<String, Object[]> segCache = new java.util.HashMap<>();
  @SuppressWarnings("unchecked") void cachedDraw(String name, Runnable draw) {
    Batch2 dr = ui.rects; long key = Double.doubleToLongBits(ox) * 31 + Double.doubleToLongBits(oy); key = key * 31 + Double.doubleToLongBits(zoom); key = key * 31 + (viewMode() ? 1 : 0) + (fort != null ? 2 : 0) + (drag == null ? 4 : 0) + (cutaway ? 8 : 0);
    Object[] e = segCache.get(name);
    if (e != null && e[0] == cKey && (Long) e[1] == key) { dr.cut(); dr.paste((Batch2.Seg) e[2]); dr.cut(); for (Ui.Text t : (java.util.List<Ui.Text>) e[3]) { Ui.Text c = new Ui.Text(); c.x = t.x; c.y = t.y; c.size = t.size; c.s = t.s; c.col = t.col; c.center = t.center; ui.texts.add(c); } return; }
    dr.cut(); int n0 = dr.n, t0 = ui.texts.size(); draw.run(); dr.cut(); java.util.ArrayList<Ui.Text> tx = new java.util.ArrayList<>(); for (int i = t0; i < ui.texts.size(); i++) { Ui.Text t = ui.texts.get(i); Ui.Text c = new Ui.Text(); c.x = t.x; c.y = t.y; c.size = t.size; c.s = t.s; c.col = t.col; c.center = t.center; tx.add(c); }
    segCache.put(name, new Object[] { cKey, key, dr.capture(n0), tx });
  }
  /** the cutaway side view: hull see-through, the inside of the ship drawn, masts down to the keel */
  public boolean cutaway;
  public static int HIT, MISS; Batch2 decorBatch; String decorSrc; long decorKey; static final double[] IDENT = { 1, 0, 0, 1, 0, 0 };
  public void drawBlueprint(Ui ui) {
    this.ui = ui;
    Gfx.Tf tf = tf(); Batch2 dr = ui.rects; boolean V = viewMode(); derive();
    if (!V) {
      double gs = 20; while (gs * zoom < 24) gs *= (gs == 20 ? 2.5 : 2);
      double[] a = dinv(0, 0), b2 = dinv(1280, 720); double xa = Math.max(-limX, Math.ceil(a[0] / gs) * gs), xb = Math.min(limX, b2[0]), ya = Math.max(-limY, Math.ceil(a[1] / gs) * gs), yb = Math.min(limY, b2[1]), major = gs * 5;
      for (double x = xa; x <= xb; x += gs) ln(x, Math.max(-limY, a[1]), x, Math.min(limY, b2[1]), 1, C_WHITE, Math.abs(x % major) < 0.01 ? 40 : 18, tf);
      for (double y = ya; y <= yb; y += gs) ln(Math.max(-limX, a[0]), y, Math.min(limX, b2[0]), y, 1, C_WHITE, Math.abs(y % major) < 0.01 ? 40 : 18, tf);
      double[] lim = { 255, 120, 90 }; ln(-limX, -limY, limX, -limY, 2, lim, 90, tf); ln(-limX, limY, limX, limY, 2, lim, 90, tf); ln(-limX, -limY, -limX, limY, 2, lim, 90, tf); ln(limX, -limY, limX, limY, 2, lim, 90, tf);
    }
    drawWaterPlane(tf);
    if (!V && fort == null) { if (SHOW_END_VIEWS) { cachedDraw("endvol", () -> drawEndVolumes(tf)); } drawEndMarkers(); }
    double[] tm = Gfx.texMatrix(tf); GfxShip.Layers L = new GfxShip.Layers();
    // the hull and its decoration are cut again only when the design, the zoom, the pan or the mode changes (it took most of the frame, every frame, while nothing moved)
    long dk = Double.doubleToLongBits(ox) * 31 + Double.doubleToLongBits(oy); dk = dk * 31 + Double.doubleToLongBits(zoom); dk = dk * 31 + (V ? 1 : 0) + (fort != null ? 2 : 0) + (drag == null ? 4 : 0) + (cutaway ? 8 : 0);
    if (cutaway && fort == null) cachedDraw("cutin", () -> GfxCut.inside(ui.rects, td, tf));
    final double ha = cutaway && fort == null ? GfxCut.HULL_A : 255;
    if (decorBatch != null && decorSrc == cKey && decorKey == dk) { HIT++; dr.pasteXf(decorBatch, IDENT); }
    else {
      MISS++; final Batch2 dd = new Batch2();
      GfxShip.addDecor(L, dd, paintRt(), td.rails, winRt(), expandedBlocks(), td.bands, tf, zoom, ha, tm);
      for (Block bl : td.blocks) L.add(GfxShip.dBlock(bl.d), GfxShip.K_BLOCK, () -> { Gfx.Look lk = new Gfx.Look(); lk.tex = blockTexOf(bl); lk.tint = bl.tint; lk.m = tm; Gfx.block(dd, bl.pts, bl.mat, 1, tf, ha, lk); });
      Gfx.LIT = drag == null && fort == null ? litFor(td) : null; GfxShip.CUT = cutaway && fort == null; try { L.run(); } finally { Gfx.LIT = null; GfxShip.CUT = false; }
      decorBatch = dd; decorSrc = cKey; decorKey = dk; dr.pasteXf(dd, IDENT);
    }
    if (cutaway && fort == null) cachedDraw("cutwall", () -> GfxCut.wall(ui.rects, td, tf));       // the cut edge of the hull: a solid wood wall inside the outline (thickness = the hull thickness slider, shape = the keel fill slider)
    if (fort != null) fortInterior(tf); if (!V && fort == null && SHOW_END_VIEWS && (tool.equals("edit") || tool.equals("addv") || tool.equals("delv") || tool.equals("multi"))) Plans.drawLines(this, tf);
    if (!V && fort == null) for (int pi : paintOut()) { double[][] pp = td.paint.get(pi).pts; for (int i = 0; i < pp.length; i++) { double[] q = pp[(i + 1) % pp.length]; ln(pp[i][0], pp[i][1], q[0], q[1], 1.6, new double[] { 255, 70, 60 }, 220, tf); } }
    Sea.Att att = V || fort != null ? null : cAtt;
    if (!V) {
      if (att != null) for (int i = 0; i < td.paint.size(); i++) if (!att.paint[i]) outline(td.paint.get(i).pts, 2.2, C_REDL, 255, tf);
      if (att != null) for (int i = 0; i < td.rails.size(); i++) if (i < att.rails.length && !att.rails[i]) { Map<String, Object> r = item("rails", i); ln(n(r, "x0"), -4, n(r, "x1"), -4, 2, C_REDL, 255, tf); }
      int bi = 0; if (att != null) for (Object o : list("batts")) { Map<String, Object> r = O(o); if (!(bi < cBattIn.length ? cBattIn[bi++] : Dsg.battInside(d, r))) { double x0 = n(r, "x0"), y0 = n(r, "y0"), x1 = n(r, "x1"), y1 = n(r, "y1"); outline(new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }, 2.2, C_REDL, 255, tf); } }
      for (int i = 0; i < td.bands.size(); i++) {                  // end lines of the selected band
        Band bd = td.bands.get(i); if (bd.gs || !bd.hasEnds() || i != band || !tool.equals("bands")) continue;
        for (double x : new double[] { bd.ea, bd.eb }) { if (!Jx.def(x)) continue; double yc = Bands.yAt(bd, x), h = Dsg.bandHalfAt(bd, x) + 6; ln(x, yc - h, x, yc + h, 2, new double[] { 90, 220, 255 }, 255, tf); dot(dtf(x, yc), 5, new double[] { 90, 220, 255 }); }
      }
      for (int i = 0; i < td.bands.size(); i++) {                  // gun segments: invisible at sea, red outline here
        Band bd = td.bands.get(i); if (!bd.gs || !(bd.x1 > bd.x0)) continue; boolean sl = i == band && tool.equals("bands"); double[] col = sl ? new double[] { 255, 110, 90 } : new double[] { 230, 40, 40 }; double th = sl ? 2.5 : 1.8; double[] px = null;
        for (double x = bd.x0; x <= bd.x1 + 0.01; x += 4) { double xx = Math.min(x, bd.x1), yc = Bands.yAt(bd, xx), h = Dsg.bandHalfAt(bd, xx); if (px != null) { ln(px[0], px[1], xx, yc - h, th, col, 255, tf); ln(px[0], px[2], xx, yc + h, th, col, 255, tf); } px = new double[] { xx, yc - h, yc + h }; if (xx >= bd.x1) break; }
        for (double x : new double[] { bd.x0, bd.x1 }) { double yc = Bands.yAt(bd, x), h = Dsg.bandHalfAt(bd, x); ln(x, yc - h, x, yc + h, th, col, 255, tf); }
        if (sl) for (double x : new double[] { bd.x0, bd.x1 }) dot(dtf(x, Bands.yAt(bd, x)), 5, col);
      }
      for (int i = 0; i < count("batts"); i++) {
        if (!tool.equals("batt") && !tool.equals("edit") && !tool.equals("multi")) break;      // the ammo-store boxes only show while you work on them
        Map<String, Object> r = item("batts", i); double[] a = dtf(n(r, "x0"), n(r, "y0")), b = dtf(n(r, "x1"), n(r, "y1")); boolean sl = i == bsel && tool.equals("batt"); double th = sl ? 3 : 2; double[] col = sl ? new double[] { 255, 240, 90 } : C_GOLD;
        ln(a[0], a[1], b[0], a[1], th, col, 255, null); ln(b[0], a[1], b[0], b[1], th, col, 255, null); ln(b[0], b[1], a[0], b[1], th, col, 255, null); ln(a[0], b[1], a[0], a[1], th, col, 255, null);
        if (sl) for (double[] q : new double[][] { { a[0], a[1] }, { b[0], a[1] }, { b[0], b[1] }, { a[0], b[1] }, { (a[0] + b[0]) / 2, a[1] }, { (a[0] + b[0]) / 2, b[1] }, { a[0], (a[1] + b[1]) / 2 }, { b[0], (a[1] + b[1]) / 2 } }) ring(q[0], q[1], 4, col, 255);
      }
      if (tool.equals("beak")) { double[][] hs = beakHandles(); double[] hc = { 255, 230, 120 }; for (int i = 0; i < hs.length; i++) { if (i == 2 && !b(Beak.p(d), "sprit")) continue; double[] q = dtf(hs[i][0], hs[i][1]); dot(q, 7, hc); ui.text(q[0] + 10, q[1] - 16, 11, new String[] { "bow joint", "head tip", "bowsprit tip" }[i], hc, false); } }
      if (tool.equals("rail")) for (int i = 0; i < count("rails"); i++) { Map<String, Object> r = item("rails", i); for (double x : new double[] { n(r, "x0"), n(r, "x1") }) { double[] t = topAt(x); if (t == null) continue; double[] q = dtf(x, t[0] - n(r, "h")); ring(q[0], q[1], 8.5, C_DARK, 255); ring(q[0], q[1], 5.5, i == rsel ? C_YEL : C_WHITE, 255); } }
    }
    for (int i = 0; i < count("anchors"); i++) {                           // the anchors hang at their hawse, ring up, shank down along the hull
      Map<String, Object> a = item("anchors", i); int ty = (int) n(a, "type"); double ax = n(a, "x"), ay = n(a, "y"), asz = n(a, "size", 1); boolean sl = tool.equals("anchor") && i == ancSel;
      double[] r0 = dtf(ax, ay), r1 = dtf(ax + 1, ay); double sc = Math.hypot(r1[0] - r0[0], r1[1] - r0[1]);
      if (sl) { double[] c0 = dtf(ax, ay + 0.45 * Anchors.of(ty).px() * asz); ring(c0[0], c0[1], Anchors.of(ty).px() * asz * sc * 0.62, new double[] { 255, 214, 90 }, 70); }
      AnchorDraw.draw(ui.rects, r0[0], r0[1], 0, ty, 255, 1, sc * asz);
    }
    if (tool.equals("bell") && td != null) {                                  // with the bell tool the floors show, and above each the green band a hand can reach: a bell's rim must hang inside it
      java.util.ArrayList<double[][]> bands = new java.util.ArrayList<>();
      for (Design.Deck D : td.decks) { double[][] S = Interior.dkStrip(D, D.x0, D.x1, 8); int m = S.length / 2; double[][] P = new double[S.length][]; for (int i = 0; i < S.length; i++) P[i] = dtf(S[i][0], S[i][1]); ui.rects.fill(P, 214, 170, 100, 150);
        double[][] B = new double[2 * m][]; for (int i = 0; i < m; i++) { B[i] = dtf(S[i][0], S[i][1]); B[2 * m - 1 - i] = dtf(S[i][0], S[i][1] - Interior.BELL_REACH); } bands.add(B); }
      double x0 = 1e9, x1 = -1e9; for (Block bl : td.blocks) for (double[] q : bl.pts) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); }
      java.util.ArrayList<double[]> fl = new java.util.ArrayList<>(); for (double x = x0; x <= x1; x += 8) { double f = Nav.floorY(td, x); if (!Double.isNaN(f)) fl.add(new double[] { x, f }); else if (fl.size() > 1) { fl.add(null); } }
      java.util.ArrayList<double[]> run = new java.util.ArrayList<>(); for (double[] q : fl) { if (q != null) run.add(q); if (q == null || q == fl.get(fl.size() - 1)) { if (run.size() > 1) { int m = run.size(); double[][] B = new double[2 * m][]; for (int i = 0; i < m; i++) { B[i] = dtf(run.get(i)[0], run.get(i)[1]); B[2 * m - 1 - i] = dtf(run.get(i)[0], run.get(i)[1] - Interior.BELL_REACH); } bands.add(B); } run.clear(); } }
      for (double[][] B : bands) ui.rects.fill(B, 110, 230, 140, 46);
    }
    for (int i = 0; i < count("bells"); i++) {                              // the bells hang where they were placed; the picked one shows whether a hand can reach its rope
      Map<String, Object> bm = item("bells", i); Design.Bell bl = new Design.Bell(); bl.x = n(bm, "x"); bl.y = n(bm, "y"); bl.type = (int) n(bm, "type"); boolean sl = tool.equals("bell") && i == belSel;
      if (sl) { String why = td == null ? null : Interior.bellWhy(td, bl.x, bl.y, bl.type); double[] c = dtf(bl.x, bl.y); double[] c1 = dtf(bl.x + 1, bl.y); double sc = Math.hypot(c1[0] - c[0], c1[1] - c[1]), h = (Double) Smiths.BELLS[bl.type][3]; ring(c[0], c[1], (h * 0.75 + 4) * sc, why == null ? new double[] { 120, 230, 140 } : new double[] { 240, 90, 70 }, 90); }
      double rt = (System.currentTimeMillis() - bellRingAt) / 1000.0; double sw = sl && rt < 4.5 ? 0.5 * Math.exp(-rt * 0.8) * Math.sin(rt * 7.5) : 0;
      cp.draw.BellDraw.draw(ui.rects, (px, py) -> dtf(px, py), bl, 255, sw, 1);
    }
    if (tool.equals("bell") && drag == null && in.mx > Yard.LX + Yard.LW && in.mx < Yard.RX) {                // a ghost shows where a click would hang the chosen bell
      double[] lp0 = dinv(in.mx, in.my); double[] f = bellFit(lp0[0], lp0[1], belType);
      if (f != null && td != null) { Design.Bell gb = new Design.Bell(); gb.x = f[0]; gb.y = f[1]; gb.type = belType; cp.draw.BellDraw.draw(ui.rects, (px, py) -> dtf(px, py), gb, 130, 0, 1); double[] c = dtf(f[0], f[1]); ring(c[0], c[1], 14, new double[] { 120, 255, 150 }, 200); }
      else if (td != null) { ui.text(in.mx + 14, in.my + 10, 11, "no place here: hang it above a deck", new double[] { 255, 176, 160 }, false); } }
    for (int k = 0; k < 2; k++) { String ln = k == 0 ? "cranes" : "boats"; for (int i = 0; i < count(ln); i++) {   // the sea gear stands where it was placed (the crane shown unfolded so it can be seen)
      Map<String, Object> gm = item(ln, i); Design.Gear g = new Design.Gear(); g.x = n(gm, "x"); g.y = n(gm, "y"); g.type = (int) n(gm, "type"); boolean sl = tool.equals("sea") && seaSel == k * 100 + i;
      if (sl) { String why = td == null ? null : Interior.seaWhy(td, g.x, g.type, seaSel); double[] c = dtf(g.x, g.y - 8), c1 = dtf(g.x + 1, g.y - 8); double sc = Math.hypot(c1[0] - c[0], c1[1] - c[1]); ring(c[0], c[1], 22 * sc, why == null ? new double[] { 120, 230, 140 } : new double[] { 240, 90, 70 }, 90); }
      cp.draw.SeaGearDraw.draw(ui.rects, (px, py) -> dtf(px, py), g, 255, k == 0 ? (tool.equals("sea") ? 1 : 0) : 0, 1); } }
    if (tool.equals("win") && wmode == 1) for (int i = 0; i < count("wstrips"); i++) {
      double[][] P = Js.pts(item("wstrips", i).get("pts")); boolean sl = i == wstrip; double[] col = sl ? C_YEL : new double[] { 120, 220, 255 };
      for (int k = 0; k + 1 < P.length; k++) ln(P[k][0], P[k][1], P[k + 1][0], P[k + 1][1], sl ? 2.2 : 1.4, col, sl ? 255 : 170, tf);
      if (sl) for (double[] q : P) dot(dtf(q[0], q[1]), 5, C_WHITE);
    }
    if (tool.equals("win") && wmode == 0 && item("windows", win) != null) { Design.Win w = td.windows.get(win); double[][] P = GfxShip.windowPoly(w.x, w.y, w.w, w.h, (int) w.s, 4); double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = tf.at(P[i][0], P[i][1]); outline(Q, 1.6, new double[] { 255, 210, 90 }, 255, null); }
    if (tool.equals("bands") && band >= 0 && band < td.bands.size()) drawBandGuides();
    if (!rigHide || isRigTool(tool) || tool.equals("rope")) cachedDraw("rig", () -> drawRigging(tf));
    GfxShip.CUT = cutaway && fort == null;
    try {
    for (int pass = 1; pass <= 2; pass++) for (Design.Mount m : td.mounts) {
      Band bd = m.band != Design.NOBAND && m.band >= 0 && m.band < td.bands.size() ? td.bands.get(m.band) : null;
      if (bd == null && m.ch != 0 && Data.CANNONS[m.type] != null) { double[] gp = { 0, -1, dockAim(m.type, null), 0 }; if (m.dir < 0) gp[2] = 180 - gp[2]; GfxShip.cannon(dr, m.x, m.y, gp[2], m.type, 0, tf, zoom, 0, -1, new GfxShip.Bnd(Data.portSize(Data.CANNONS[m.type]) + 4, Gfx.BAND_COLS[0], pass)); continue; }   // a chaser sits in a hidden band at the hull's end: same port and barrel as a side gun
      if (bd != null || pass == 1) { boolean cutBand = GfxShip.CUT && bd != null; double[] gp = cutBand ? YardInt.restPose(td, m, bd) : gunPose(td, m, bd); boolean sc = GfxShip.CUT, sn = GfxShip.NOFRAME; if (cutBand) { GfxShip.CUT = false; GfxShip.NOFRAME = true; }      // seen from inside: the whole gun stands in the open, as in the inside layers
        try { GfxShip.FULL = cutBand && pass == 2; GfxShip.RAIL = m.rail; GfxShip.cannon(dr, m.x, m.y + gp[3], gp[2], m.type, 0, tf, zoom, gp[0], gp[1], bd != null ? new GfxShip.Bnd(bd, Bands.tAt(bd, m.x), pass) : null); } finally { GfxShip.CUT = sc; GfxShip.NOFRAME = sn; } }
    }
    if (GfxShip.CUT && Carriage.has("truck")) for (Design.Mount m : td.mounts) {          // the carriages of the broadside guns, seen from inside
      Band bd = m.band != Design.NOBAND && m.band >= 0 && m.band < td.bands.size() ? td.bands.get(m.band) : null; Data.Cannon ct = Data.CANNONS[m.type]; if (bd == null || ct == null || ct.sideArt == null) continue;
      double[] gp = YardInt.restPose(td, m, bd); Carriage.drawGun(dr, ct, ct.len * 0.5, ct.wid, m.x, m.y + gp[3], Math.cos(Math.toRadians(gp[2])) >= 0 ? 1 : -1, 0, -1, tf, 255, null); }
    } finally { GfxShip.CUT = false; GfxShip.FULL = false; }
    if (V) return;
    if (sel >= 0 && blk(sel) != null) {
      double[][] P = pts(sel); outline(P, 3, blocked > 0 ? C_RED : C_YEL, 255, tf);
      if (tool.equals("edit")) { for (double[] h : stretchHandles(P)) box(dtf(h[2], h[3]), 5, C_ORA); for (double[] p : P) dot(dtf(p[0], p[1]), 4.5, C_WHITE); }
    }
    if (tool.equals("paint") && item("paint", psel) != null) {
      double[][] P = ppts(psel); outline(P, 3, blocked > 0 ? C_RED : C_GRN, 255, tf);
      if (pmode.equals("edit")) { for (double[] h : stretchHandles(P)) box(dtf(h[2], h[3]), 5, C_ORA); for (double[] p : P) dot(dtf(p[0], p[1]), 4.5, C_WHITE); }
      else for (double[] p : P) ring(dtf(p[0], p[1])[0], dtf(p[0], p[1])[1], 5, C_GRN, 255);
    }
    drawRigOverlay(tf);
    if (tool.equals("delv") || tool.equals("addv")) for (int i = 0; i < count("blocks"); i++) for (double[] p : pts(i)) { double[] q = dtf(p[0], p[1]); ring(q[0], q[1], 4, tool.equals("delv") ? new double[] { 255, 90, 90 } : new double[] { 120, 220, 255 }, 220); }
    if (tool.equals("mount")) for (Design.Mount m : td.mounts) { double[] q = dtf(m.x, m.y); ring(q[0], q[1], 5, C_YEL, 255); }
    if (tool.equals("mount") && selMount >= 0 && selMount < td.mounts.size()) { Design.Mount m = td.mounts.get(selMount); double[] q = dtf(m.x, m.band != Design.NOBAND ? m.y : m.y - 8); ring(q[0], q[1], 14 * zoom + 4, C_YEL, 70); }
    if (tool.equals("mount")) drawPortGuides();
    if (isMulti()) drawMulti(tf);
    if (tool.equals("measure") && mA != null) {
      double[] a = dtf(mA[0], mA[1]), b = mB != null ? dtf(mB[0], mB[1]) : new double[] { in.mx, in.my };
      ui.line(a[0], a[1], b[0], b[1], 2, C_YEL, 255); ring(a[0], a[1], 4, C_YEL, 255); ring(b[0], b[1], 4, C_YEL, 255);
      double[] w = mB != null ? mB : dinv(in.mx, in.my); double dx = w[0] - mA[0], dy = w[1] - mA[1], m = Math.sqrt(dx * dx + dy * dy) / Data.PX_PER_M;
      ui.text((a[0] + b[0]) / 2, (a[1] + b[1]) / 2 - 16, 13, String.format("%.2f m", m), Yui.WHITE, true);
    }
  }
  /** a ship as it looks (no editor guides) into any Ui, for the gallery */
  public void shipPicture(Ui u, Design t, Gfx.Tf tf, double z) {
    Batch2 dr = u.rects; double[] tm = Gfx.texMatrix(tf);
    List<Body.PaintRt> pr = new ArrayList<>(); for (Design.Paint p : t.paint) { Body.PaintRt q = new Body.PaintRt(); q.free = p.free; q.pts = p.pts; q.mat = p.mat; q.tex = p.tex; q.tint = p.tint; q.z = p.z; q.d = p.d; pr.add(q); }
    GfxShip.Layers L = new GfxShip.Layers();
    List<Body.Blk> bandBlocks = null; if (!t.bands.isEmpty()) { ArrayList<Body.Blk> bs = new ArrayList<>(); for (Body.ExpPart e : Body.expand(t.blocks)) { Body.Blk b = new Body.Blk(); b.pts = e.pts; b.mat = e.mat; b.wood = e.wood; b.tex = e.tex; b.cl = e.cl; b.tint = e.tint; b.inner = e.inner; b.src = e.src; b.d = e.d; b.alive = true; b.hp = b.maxHp = 1; bs.add(b); } bandBlocks = bs; }
    List<Body.WinRt> wr = new ArrayList<>(); for (Design.Win w : t.windows) { Body.WinRt q = new Body.WinRt(); q.x = w.x; q.y = w.y; q.w = w.w; q.h = w.h; q.s = w.s; q.fl = w.fl; q.d = w.d; q.a = w.a; wr.add(q); }
    GfxShip.addDecor(L, dr, pr, t.rails, wr, bandBlocks, t.bands, tf, z, 255, tm);
    for (Block bl : t.blocks) L.add(GfxShip.dBlock(bl.d), GfxShip.K_BLOCK, () -> { Gfx.Look lk = new Gfx.Look(); lk.tex = blockTexOf(bl); lk.tint = bl.tint; lk.m = tm; Gfx.block(dr, bl.pts, bl.mat, 1, tf, 255, lk); });
    Gfx.LIT = drag == null ? litFor(t) : null; try { L.run(); } finally { Gfx.LIT = null; }
    if (!t.masts.isEmpty() || !t.ropes.isEmpty()) {
      Rig.RopeInfo ri = Rig.ropeInfo(t.blocks, t.masts, t.ropes, 1);
      for (int i = 0; i < t.masts.size(); i++) { Mast k = t.masts.get(i).copy(); k.slackS = ri.masts.get(i).slackS; k.pulls = ri.masts.get(i).pulls; if (k.hin > 0 && !cutaway) GfxMast.HULL = hullOutline(t); try { GfxMast.SUP = GfxMast.supports(t.masts, 1); GfxMast.BEL = t.belays; GfxMast.mast(dr, k, 1, tf, 0.0, new Sails.Wind(1, 0.75), cutaway, 0, null); } finally { GfxMast.SUP = null; GfxMast.BEL = null; GfxMast.HULL = null; } }
    }
    for (Design.Mount m : t.mounts) { Band bd = m.band != Design.NOBAND && m.band >= 0 && m.band < t.bands.size() ? t.bands.get(m.band) : null; double[] gp = gunPose(t, m, bd); GfxShip.cannon(dr, m.x, m.y + gp[3], gp[2], m.type, 0, tf, z, gp[0], gp[1], bd != null ? new GfxShip.Bnd(bd, Bands.tAt(bd, m.x), 1) : null); }
  }

  /** the bow and stern build volumes sit under the side volume (each half as wide, as tall): the ship's depth (z) across the beam, the height (y) shared with the side view */
  /** the bow / stern views (editable: hull cross-section points, mast and gun depth) */
  public static boolean SHOW_END_VIEWS = true;
  public static final double END_GAP = 60, OFF_Y = 2 * limY + END_GAP;
  public static double endCx(boolean stern) { return stern ? limX / 2 : -limX / 2; }
  /** the highest point of the ship seen end-on: {z, y}; null without hull or masts */
  public double[] topPoint(boolean stern) {
    double best = 1e18, bz = 0; for (Block b : td.blocks) for (double[] p : b.pts) if (p[1] < best) { best = p[1]; bz = 0; }
    for (Mast m : td.masts) { double t = m.y - m.h; if (t < best) { best = t; bz = m.z; } }
    return best > 1e17 ? null : new double[] { bz, best };
  }
  /** the two purple dots: the bow and the stern */
  void drawEndMarkers() {
    String[] ks = { "bow", "stern" }; for (int i = 0; i < 2; i++) { if (!(d.get(ks[i]) instanceof List)) continue; List<Object> pt = L(d.get(ks[i])); if (pt.size() < 2) continue; double[] q = dtf(n(pt.get(0), 0), n(pt.get(1), 0));
      double[] pur = { 170, 70, 230 }; ring(q[0], q[1], 11, C_DARK, 255); ring(q[0], q[1], 9, pur, 255); ui.text(q[0], q[1] - 26, 12, i == 0 ? "BOW" : "STERN", new double[] { 225, 180, 255 }, true); }
  }
  /** the layers of the ship seen end-on: each one is a slice across the beam (z), the same on both sides of the centre; the thickness of each in metres and its kind (wall / base / sterncastle) */
  void drawEndLayers(Gfx.Tf tf, double cx, double T, double B) {
    if (!Lay.has(d)) return; List<Integer> ord = Lay.order(d); List<Double> zs = new ArrayList<>(); List<Integer> idx = new ArrayList<>();
    for (int i : ord) { double z = Math.abs(Lay.z(d, i)); boolean dup = false; for (double q : zs) if (Math.abs(q - z) < 0.5) dup = true; if (!dup) { zs.add(z); idx.add(i); } }
    int n = zs.size(); int act = Lay.active(d);
    for (int k = 0; k < n; k++) { int li = idx.get(k); double z = zs.get(k), lo = k == 0 ? 0 : (zs.get(k - 1) + z) / 2, hi = k == n - 1 ? z + (z - lo) : (z + zs.get(k + 1)) / 2; String role = Lay.role(d, li); boolean cast = role.equals(Lay.CASTLE), wall = role.equals(Lay.WALL), on = li == act || Math.abs(Lay.z(d, li)) == Math.abs(Lay.z(d, act));
      double[] col = wall ? new double[] { 255, 170, 90 } : cast ? new double[] { 200, 120, 255 } : new double[] { 110, 220, 255 };
      for (int sd = -1; sd <= 1; sd += 2) { if (sd > 0 && k == 0) continue; double a = sd * lo, b = sd * hi; if (on) Gfx.poly(ui.rects, new double[][] { { cx + Math.min(a, b), T }, { cx + Math.max(a, b), T }, { cx + Math.max(a, b), B }, { cx + Math.min(a, b), B } }, col, 28, tf);
        ln(cx + sd * z, T, cx + sd * z, B, wall ? 2 : 1, col, wall ? 190 : 110, tf); }
      double[] q = dtf(cx + z, T + 38); String nm = wall ? "WALL" : cast ? "CASTLE" : "BASE"; double thick = (hi - lo) * (k == 0 ? 2 : 1) / Data.PX_PER_M; ui.text(q[0], q[1], 10, nm + String.format(java.util.Locale.ROOT, " %.1f m", thick), col, true);
    }
  }
  void drawEndVolumes(Gfx.Tf tf) {
    double[] red = { 255, 120, 90 }; double x0 = 1e18, x1 = -1e18, top = 1e18, bot = -1e18;
    for (Block b : td.blocks) for (double[] p : b.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); top = Math.min(top, p[1]); bot = Math.max(bot, p[1]); }
    double len = x1 > x0 ? x1 - x0 : 0;
    for (int e = 0; e < 2; e++) {
      boolean st = e == 1; double cx = endCx(st), L = cx - limX / 2, R = cx + limX / 2, T = OFF_Y - limY, B = OFF_Y + limY;
      ln(L, T, R, T, 4, red, 220, tf); ln(L, B, R, B, 4, red, 220, tf); ln(L, T, L, B, 4, red, 220, tf); ln(R, T, R, B, 4, red, 220, tf);
      for (double y = T; y < B; y += 24) ln(cx, y, cx, Math.min(B, y + 12), 1, C_CYAN, 70, tf);        // the symmetry line
      ln(L, OFF_Y, R, OFF_Y, 1, new double[] { 90, 170, 255 }, 120, tf);                               // the waterline, shared with the side view
      drawEndLayers(tf, cx, T, B);
      double[] lab = dtf(L + 14, T + 20); ui.text(lab[0], lab[1], 14, st ? "STERN VIEW (from behind)" : "BOW VIEW (from the front)", new double[] { 255, 200, 170 }, false);
      if (len > 0) {                                                                                   // the hull cross-section, end-on (editable: drag its points)
        List<Object> pr = endProfile(st, false, false), pl = endProfile(st, true, false); int nr = pr.size(), nl = pl.size(); double[][] hp = new double[nr + nl][]; int k = 0;
        for (int i = 0; i < nr; i++) { double[] q = Js.pt(pr.get(i)); hp[k++] = new double[] { cx + q[0], q[1] + OFF_Y }; }
        for (int i = nl - 1; i >= 0; i--) { double[] q = Js.pt(pl.get(i)); hp[k++] = new double[] { cx - q[0], q[1] + OFF_Y }; }
        double[] tmE = Gfx.texMatrix(tf); outline(hp, 1.2, new double[] { 255, 235, 170 }, 150, tf);   // the widest (midship) section: what the white points edit
        drawEndFace(tf, st, cx, tmE);
        for (int sd = 0; sd < 2; sd++) { List<Object> l = sd == 0 ? pr : pl; for (int i = 0; i < l.size(); i++) { double[] q = Js.pt(l.get(i)); double[] c = dtf(cx + (sd == 0 ? q[0] : -q[0]), q[1] + OFF_Y); boolean ends = i == 0 || i == l.size() - 1; ring(c[0], c[1], ends ? 6 : 5, ends ? new double[] { 255, 220, 120 } : new double[] { 255, 255, 255 }, 255); } }
        for (Design.Mount m : td.mounts) if (m.band != Design.NOBAND) for (int sd = -1; sd <= 1; sd += 2) { double hb = endHalf(st, sd < 0, m.y); Gfx.circle(ui.rects, cx + sd * hb, m.y + OFF_Y, 7, new double[] { 40, 40, 40 }, 255, tf, 10); }
      }
      for (Design.Mount m : td.mounts) if ((m.band == Design.NOBAND || m.band < 0) && m.ch == 0) { double[] q = dtf(cx + m.z, m.y + OFF_Y); Gfx.circle(ui.rects, cx + m.z, m.y + OFF_Y, 7, new double[] { 40, 40, 40 }, 255, tf, 10); ring(q[0], q[1], 8, new double[] { 255, 200, 120 }, 255); }   // deck guns: drag across the beam
      for (Mast m : td.masts) {
        double mx = cx + m.z, w = Math.max(3, m.pw); Gfx.poly(ui.rects, new double[][] { { mx - w / 2, m.y + OFF_Y }, { mx + w / 2, m.y + OFF_Y }, { mx + w / 2, m.y - m.h + OFF_Y }, { mx - w / 2, m.y - m.h + OFF_Y } }, new double[] { 150, 110, 70 }, 255, tf);
        int nt = Math.max(1, m.tiers); for (int i = 0; i < nt; i++) { double yy = m.y - m.h * (0.9 - 0.7 * i / nt) + OFF_Y; ln(mx - m.h * 0.18, yy, mx + m.h * 0.18, yy, 3, new double[] { 235, 230, 210 }, 255, tf); }   // yards, sails edge-on
      }
      double[] tp = topPoint(st); if (tp != null) { double[] q = dtf(cx + tp[0], tp[1] + OFF_Y); ln(L, tp[1] + OFF_Y, R, tp[1] + OFF_Y, 1, red, 70, tf); ring(q[0], q[1], 6, new double[] { 255, 40, 40 }, 255); }
    }
  }

  /** what the ship's end shows besides its hull section: bands wrapped round, structures (castles), balustrades, face paint and chasers */
  void drawEndFace(Gfx.Tf tf, boolean st, double cx, double[] tm) {
    double[] bx = hullBox(); if (bx == null) return; Batch2 dr = ui.rects; int bit = st ? 2 : 1;
    final double fwd = td.fwdSign(), sg = st ? -1 : 1;                  // the viewer's end is nearest: draw the far things first
    List<Object[]> items = new ArrayList<>();                                   // {depth key (small = far), Runnable}
    Block hb0 = null; for (Block bl : td.blocks) if (!bl.st) { hb0 = bl; break; } if (hb0 == null) hb0 = td.blocks.get(0); final Block hbl = hb0;
    double[][] stn = hullStations(); List<Object> pr = endProfile(st, false, false), pl = endProfile(st, true, false); double py0 = Js.pt(pr.get(0))[1], pyN = Js.pt(pr.get(pr.size() - 1))[1];
    for (int si = 0; si < stn.length; si++) { final double[] s0 = stn[si]; double sb = bx[1] > bx[0] ? (fwd > 0 ? (bx[1] - s0[0]) : (s0[0] - bx[0])) / (bx[1] - bx[0]) : 0; final double tp = taperAt(sb);
      final double near = Math.max(0, Math.min(1, (st ? 1 - sb : sb)));                  // 0 at the viewer's end, 1 at the far end
      final double[][] poly = new double[pr.size() + pl.size()][]; int k = 0;
      for (int i = 0; i < pr.size(); i++) { double[] q = Js.pt(pr.get(i)); double yy = pyN > py0 ? s0[1] + (q[1] - py0) / (pyN - py0) * (s0[2] - s0[1]) : s0[1]; poly[k++] = new double[] { cx + q[0] * tp, yy + OFF_Y }; }
      for (int i = pl.size() - 1; i >= 0; i--) { double[] q = Js.pt(pl.get(i)); double yy = pyN > py0 ? s0[1] + (q[1] - py0) / (pyN - py0) * (s0[2] - s0[1]) : s0[1]; poly[k++] = new double[] { cx - q[0] * tp, yy + OFF_Y }; }
      final boolean nearest = (st ? si == (fwd > 0 ? 0 : stn.length - 1) : si == (fwd > 0 ? stn.length - 1 : 0));
      items.add(new Object[] { Double.valueOf(fwd * s0[0] * (st ? -1 : 1)), (Runnable) () -> { Gfx.Look lk = new Gfx.Look(); lk.tex = blockTexOf(hbl); lk.tint = hbl.tint; lk.m = tm; Gfx.block(dr, poly, hbl.mat, 1, tf, 255, lk);
        Gfx.poly(dr, poly, new double[] { 8, 12, 22 }, (int) (110 * Math.min(1, near * 1.2)), tf); outline(poly, nearest ? 2 : 1, nearest ? new double[] { 245, 215, 150 } : new double[] { 20, 14, 8 }, nearest ? 230 : 90, tf); } });
    }
    for (int i = 0; i < td.blocks.size(); i++) if (td.blocks.get(i).st) { final int bi = i; final Block bl = td.blocks.get(i); double lo = 1e18, hi = -1e18, mx = 0; for (double[] p : bl.pts) { lo = Math.min(lo, p[1]); hi = Math.max(hi, p[1]); mx += p[0]; } mx /= bl.pts.length; final double lo2 = lo, hi2 = hi; final double w = blockZw(i, st);
      items.add(new Object[] { Double.valueOf(fwd * mx * (st ? -1 : 1)), (Runnable) () -> { double[][] rc = { { cx - w, lo2 + OFF_Y }, { cx + w, lo2 + OFF_Y }, { cx + w, hi2 + OFF_Y }, { cx - w, hi2 + OFF_Y } };
        Gfx.Look lk = new Gfx.Look(); lk.tex = blockTexOf(bl); lk.tint = bl.tint; lk.m = tm; Gfx.block(dr, rc, bl.mat, 1, tf, 255, lk); outline(rc, 1.5, new double[] { 235, 200, 140 }, 220, tf); } });
    }
    for (int i = 0; i < td.rails.size(); i++) { Map<String, Object> r = item("rails", i); final double xa = n(r, "x0"), xb = n(r, "x1"); double[] t = topAt((xa + xb) / 2); if (t == null) continue;
      final double w = railZw(i, st), yt = t[0] - n(r, "h") + OFF_Y, yb = t[0] + OFF_Y; final double[] rgb = td.rails.get(i).rgb; final double lenH = bx[1] - bx[0];
      double nearX = (fwd > 0) != st ? Math.max(xa, xb) : Math.min(xa, xb), farX = (fwd > 0) != st ? Math.min(xa, xb) : Math.max(xa, xb), endX0 = (fwd > 0) != st ? bx[1] : bx[0];
      double ft = t[0]; { double[][] sn = hullStations(); double[] s0 = null; for (double[] q : sn) if (s0 == null || Math.abs(q[0] - (xa + xb) / 2) < Math.abs(s0[0] - (xa + xb) / 2)) s0 = q; if (s0 != null && Math.abs(s0[1] - ft) < 14) ft = s0[1]; }   // the foot rests on the hull's top edge there
      final double hh = n(r, "h") + 4, gap = 14; final double yd = ft + 4 + OFF_Y;                                         // and sinks 4 px into it so it never hangs in the air
      items.add(new Object[] { Double.valueOf(fwd * ((xa + xb) / 2) * (st ? -1 : 1) + 0.5), (Runnable) () -> { for (int sd = -1; sd <= 1; sd += 2) GfxShip.railPostEnd(dr, tf, cx + sd * w, yd, hh, rgb, zoom, 255); } });     // along the sides: the end post, the rail runs away from you
      if (Math.abs(nearX - endX0) < lenH * 0.08)                                                                                                                                                     // across the end only when the rail reaches the end of the ship
        items.add(new Object[] { Double.valueOf(fwd * nearX * (st ? -1 : 1) + 0.6), (Runnable) () -> GfxShip.railFront(dr, tf, cx - w, cx + w, yd, hh, gap, rgb, zoom, 255) });
    }
    items.sort((p1, p2) -> Double.compare((Double) p1[0], (Double) p2[0])); for (Object[] it : items) ((Runnable) it[1]).run();
    for (int bi = 0; bi < td.bands.size(); bi++) { Band bd = td.bands.get(bi); if (bd.gs || (bd.wrap & bit) == 0) continue; double xe = endX(st, bd.y); if (Double.isNaN(xe)) xe = (td.fwdSign() > 0) != st ? bx[1] : bx[0];
      double yc = Bands.yAt(bd, xe), th = Math.max(3, Bands.tAt(bd, xe)), y0 = yc - th / 2, y1 = yc + th / 2; if (y1 < bx[2] || y0 > bx[3]) continue; y0 = Math.max(y0, bx[2]); y1 = Math.min(y1, bx[3]);
      double tpe = taperAt(st ? 1 : 0), w0 = endHalf(st, false, y0) * tpe, w1 = endHalf(st, false, y1) * tpe, l0 = endHalf(st, true, y0) * tpe, l1 = endHalf(st, true, y1) * tpe; double[] col = Gfx.BAND_COLS[Math.max(0, Math.min(Gfx.BAND_COLS.length - 1, bd.c))];
      Gfx.poly(dr, new double[][] { { cx - l0, y0 + OFF_Y }, { cx + w0, y0 + OFF_Y }, { cx + w1, y1 + OFF_Y }, { cx - l1, y1 + OFF_Y } }, col, 235, tf); }
    for (Design.EPaint e : td.endPaint) if (e.e == (st ? 1 : 0)) { double[][] rc = { { cx + e.x0, e.y0 + OFF_Y }, { cx + e.x1, e.y0 + OFF_Y }, { cx + e.x1, e.y1 + OFF_Y }, { cx + e.x0, e.y1 + OFF_Y } };
      Gfx.Look lk = new Gfx.Look(); lk.tex = -1; lk.tint = e.tint; lk.m = tm; Gfx.block(dr, rc, e.mat, 1, tf, 255, lk); }
    for (Design.Mount m : td.mounts) if (m.ch == (st ? 2 : 1)) { Cannon cn = CANNONS[m.type]; double rad = cn == null ? 8 : Math.max(5, Math.min(22, cn.wid * 0.45)); double zc = cx + m.z, yy = m.y + OFF_Y - rad;
      Gfx.circle(dr, zc, yy, rad + 3, new double[] { 70, 55, 40 }, 255, tf, 18); Gfx.circle(dr, zc, yy, rad, new double[] { 62, 64, 70 }, 255, tf, 18); Gfx.circle(dr, zc, yy, rad * 0.55, new double[] { 14, 14, 16 }, 255, tf, 14);
      double[] q = dtf(zc, yy); ring(q[0], q[1], Math.max(8, rad * zoom + 4), new double[] { 255, 200, 120 }, 255); }
    for (double[] h : endHandles(st)) { double[] q = dtf(cx + h[3], h[4] + OFF_Y); ring(q[0], q[1], 5, h[0] == 0 ? new double[] { 120, 220, 255 } : new double[] { 190, 255, 150 }, 255); }
    for (Design.EPaint e : td.endPaint) if (e.e == (st ? 1 : 0)) for (double[] c : new double[][] { { e.x0, e.y0 }, { e.x1, e.y0 }, { e.x1, e.y1 }, { e.x0, e.y1 } }) { double[] q = dtf(cx + c[0], c[1] + OFF_Y); ring(q[0], q[1], 4, new double[] { 255, 150, 220 }, 255); }
  }
  public void drawWaterPlane(Gfx.Tf tf) {}
  public void fortInterior(Gfx.Tf tf) {}
  public void drawRigging(Gfx.Tf tf) {
    Rig.RopeInfo ri = td.ropes.isEmpty() && td.masts.isEmpty() ? null : Rig.ropeInfo(td.blocks, td.masts, td.ropes, 1);
    for (int i = 0; i < td.masts.size(); i++) { Mast k = td.masts.get(i).copy(); k.slackS = ri.masts.get(i).slackS; k.pulls = ri.masts.get(i).pulls; if (k.hin > 0 && !cutaway) GfxMast.HULL = hullOutline(td); try { GfxMast.SUP = GfxMast.supports(td.masts, 1); GfxMast.BEL = td.belays; GfxMast.mast(ui.rects, k, 1, tf, 0.0, new Sails.Wind(1, 0.75), cutaway, 0, null); } finally { GfxMast.SUP = null; GfxMast.BEL = null; GfxMast.HULL = null; } }
    if (tool.equals("rope")) for (int bi = 0; bi < td.belays.size(); bi++) { double[] b = td.belays.get(bi), q = tf.at(b[0], b[1]); ring(q[0], q[1], bi == belaySel ? 9 : 6, bi == belaySel ? new double[] { 255, 230, 120 } : new double[] { 120, 220, 255 }, 255); ring(q[0], q[1], 2, new double[] { 120, 220, 255 }, 255); }      // the belay points, shown while the Ropes tool is on
    double[][] ratM = null; int[] ratAt = new int[td.ropes.size()]; java.util.Arrays.fill(ratAt, -1); {
      java.util.ArrayList<double[]> rp0 = new java.util.ArrayList<>(), rq0 = new java.util.ArrayList<>(); java.util.ArrayList<Double> rw0 = new java.util.ArrayList<>();
      for (int i = 0; ri != null && i < td.ropes.size(); i++) { Design.Rope r = td.ropes.get(i); if (!"rat".equals(r.t)) continue; Rig.IRope o = ri.ropes.get(i); ratAt[i] = rp0.size();
        rp0.add(tf.at(r.a[0] + o.da[0], r.a[1] + o.da[1])); rq0.add(tf.at(r.b[0] + o.db[0], r.b[1] + o.db[1])); rw0.add((Jx.tr(r.w) ? r.w : 12.0) * zoom); }
      if (!rp0.isEmpty()) { double[] wv = new double[rw0.size()]; for (int i = 0; i < wv.length; i++) wv[i] = rw0.get(i); ratM = GfxMast.ratMerge(rp0.toArray(new double[0][]), rq0.toArray(new double[0][]), wv, 1, 0); }
    }
    for (int i = 0; i < td.ropes.size(); i++) {
      Design.Rope r = td.ropes.get(i); Rig.IRope o = ri.ropes.get(i); double[] p = tf.at(r.a[0] + o.da[0], r.a[1] + o.da[1]), q = tf.at(r.b[0] + o.db[0], r.b[1] + o.db[1]);
      double rgx = 1; for (int m : o.mm) rgx = Math.max(rgx, Jx.tr(td.masts.get(m).rg) ? td.masts.get(m).rg : 1); boolean sh = "shroud".equals(r.t); double tr = sh ? 0.72 : 1;
      if ("rat".equals(r.t)) { double[] mq = ratM != null && ratAt[i] >= 0 ? ratM[ratAt[i]] : null; if (ratM != null && mq == null) { ring(p[0], p[1], 2.5, new double[] { 205, 170, 105 }, 255); ring(q[0], q[1], 2.5, new double[] { 205, 170, 105 }, 255); continue; } double[] lp = mq != null ? new double[] { mq[0], mq[1] } : p, lq = mq != null ? new double[] { mq[2], mq[3] } : q; GfxMast.ladder(ui.rects, lp, lq, mq != null ? mq[4] : (Jx.tr(r.w) ? r.w : 12) * zoom, 255, Math.max(1, zoom * 0.8), 1, 0, r.ts, r.gc, r.gr, r.fe != 1); ring(p[0], p[1], 2.5, new double[] { 205, 170, 105 }, 255); ring(q[0], q[1], 2.5, new double[] { 205, 170, 105 }, 255); continue; }
      if (sh) { double t1 = Math.max(1, zoom * 0.8); GfxMast.rp(ui.rects, p[0], p[1], q[0], q[1], t1, GfxMast.SH_T, 255, (i * 0.37) % 1); GfxMast.shroudFit(ui.rects, p, q, r.cn, 255, t1, 1, 0, o.ca != null && "hull".equals(o.ca.t), o.cb != null && "hull".equals(o.cb.t), r.fe == 0 || r.fe == 2, true); if (r.fe >= 3) GfxMast.endFit(ui.rects, p, q, r.fe, 255, t1, 1, 0, o.ca != null && "hull".equals(o.ca.t), o.cb != null && "hull".equals(o.cb.t)); ring(p[0], p[1], 2.5, new double[] { 205, 170, 105 }, 255); ring(q[0], q[1], 2.5, new double[] { 205, 170, 105 }, 255); continue; }      // a shroud looks like every column of the ratline grid
      double[] tint = "stay".equals(o.kind) ? new double[] { 255, 255, 255 } : "sheet".equals(o.kind) ? new double[] { 200, 225, 255 } : new double[] { 140, 140, 140 };
      if (!Gfx.rope(ui.rects, p[0], p[1], q[0], q[1], (2.2 + 0.8 * rgx), new double[] { tint[0] * tr, tint[1] * tr, tint[2] * tr }, 255, null, (i * 0.37) % 1))
        ln(p[0], p[1], q[0], q[1], (1.2 + 0.5 * rgx) * (sh ? 1.2 : 1), "stay".equals(o.kind) ? new double[] { 205, 170, 105 } : "sheet".equals(o.kind) ? new double[] { 235, 235, 205 } : new double[] { 150, 150, 150 }, 255, null);
      if (r.fe >= 3) GfxMast.endFit(ui.rects, p, q, r.fe, 255, Math.max(1, zoom * 0.8), 1, 0, o.ca != null && "hull".equals(o.ca.t), o.cb != null && "hull".equals(o.cb.t));
      if (r.fe == 2) GfxMast.shroudFit(ui.rects, p, q, 1, 255, Math.max(1, zoom * 0.8), 1, 0, o.ca != null && "hull".equals(o.ca.t), o.cb != null && "hull".equals(o.cb.t), true, false);
      ring(p[0], p[1], 2.5, new double[] { 205, 170, 105 }, 255); ring(q[0], q[1], 2.5, new double[] { 205, 170, 105 }, 255);
    }
  }
  /** rig-tool overlays (the rigging part fills this in) */
  public void drawRigOverlay(Gfx.Tf tf) {}
  public void drawMulti(Gfx.Tf tf) {}

  static int blockTexOf(Block bl) { if (bl.tex != Integer.MIN_VALUE) return bl.tex; Data.Mat m = MATS.get(bl.mat); return m != null && m.tex != Integer.MIN_VALUE ? m.tex : -1; }
  /** how a gun stands in the yard: the carriage turns with the slope of the floor under it, and the barrel keeps to its stops measured from that footing. {upx, upy, aim} */
  public static double[] gunPose(Design d, Design.Mount m, Band bd) {
    double aim = dockAim(m.type, bd);
    if (bd != null && m.tilt) { double tx = 20, ty = Bands.yAt(bd, m.x + 10) - Bands.yAt(bd, m.x - 10), l = Math.hypot(tx, ty); if (l > 1e-9) return new double[] { ty / l, -tx / l, aim, 0 }; }       // a port in a side band leans with the band (the button in the cannon settings turns this off), as it does at sea
    if (bd != null || d == null || Data.CANNONS[m.type] == null) return new double[] { 0, -1, aim, 0 };
    double[] fp = Nav.footPose(d, m.x, m.y, Math.max(12, Data.CANNONS[m.type].len * 0.4)); double sl = fp[0], l = Math.hypot(1, sl), deg = Math.toDegrees(Math.atan(sl));
    return new double[] { sl / l, -1 / l, Data.clampAimRel(aim + deg, Data.CANNONS[m.type], deg), fp[1] };
  }
  public static double dockAim(int type, Band bd) {
    if (bd != null) return -20; Cannon c = CANNONS[type]; if (c == null) return -45; String art = c.art == null ? "" : c.art;
    return Data.clampAim(art.equals("culverin") || art.equals("rodman") ? -12 : art.equals("mallet") ? -45 : Jx.def(c.emin) && c.emin == c.emax ? -c.emin : c.emax >= 40 && c.emin < 45 ? -Data.restAim(c) : -55, c);      // never steeper than the gun can elevate
  }
  void drawBandGuides() {
    Gfx.Tf tf = tf(); Band bd = td.bands.get(band); double lo = 1e9, hi = -1e9; for (Block bl : td.blocks) for (double[] p : bl.pts) { lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); }
    for (int sg = -1; sg <= 1; sg += 2) for (double x = lo; x < hi; x += 4) { double y0 = Bands.yAt(bd, x) + sg * Dsg.bandHalfAt(bd, x), y1 = Bands.yAt(bd, x + 4) + sg * Dsg.bandHalfAt(bd, x + 4); if (inHull(x + 2, (y0 + y1) / 2)) ln(x, y0, x + 4, y1, 2.5, C_YEL, 255, tf); }
    Map<String, Object> sb = item("bands", band);
    if (btp) {
      for (double x = lo; x < hi; x += 6) if (inHull(x + 3, Bands.yAt(bd, x + 3))) ln(x, Bands.yAt(bd, x), x + 6, Bands.yAt(bd, x + 6), 1.2, C_WHITE, 150, tf);
      List<Object> tp = L(sb.get("tp")); if (tp != null) for (int i = 0; i < tp.size(); i++) { double[] q = Js.pt(tp.get(i)); double[] c = dtf(q[0], Bands.yAt(bd, q[0]) - Bands.tAt(bd, q[0]) / 2), c2 = dtf(q[0], Bands.yAt(bd, q[0]) + Bands.tAt(bd, q[0]) / 2); ln(c[0], c[1], c2[0], c2[1], 1.5, new double[] { 255, 120, 200 }, 200, null); dot(c, i == tpoint ? 5.5 : 4, i == tpoint ? C_YEL : new double[] { 255, 120, 200 }); }
    }
    if (bpt) {
      for (double x = lo; x < hi; x += 6) if (inHull(x + 3, Bands.yAt(bd, x + 3))) ln(x, Bands.yAt(bd, x), x + 6, Bands.yAt(bd, x + 6), 1.2, C_WHITE, 150, tf);
      List<Object> pl = L(sb.get("pts")); if (pl != null) for (int i = 0; i < pl.size(); i++) { double[] q = Js.pt(pl.get(i)); double[] c = dtf(q[0], Bands.yAt(bd, q[0])); dot(c, i == bpoint ? 5.5 : 4, i == bpoint ? C_YEL : new double[] { 120, 255, 200 }); }
    }
  }
  void drawPortGuides() {
    Gfx.Tf tf = tf(); double lo = 1e9, hi = -1e9; for (Block bl : td.blocks) for (double[] p : bl.pts) { lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); }
    for (Band bd : td.bands) { if (Jx.tr(bd.dc)) continue;
      for (double x = lo; x < hi; x += 6) { double ym = Bands.yAt(bd, x + 3); if (!inHull(x + 3, ym)) continue; if (bd.gs && (x + 3 < bd.x0 || x + 3 > bd.x1)) continue; if ((Jx.def(bd.ea) && x + 3 < bd.ea) || (Jx.def(bd.eb) && x + 3 > bd.eb)) continue; ln(x, Bands.yAt(bd, x), x + 6, Bands.yAt(bd, x + 6), 1.2, new double[] { 255, 230, 90 }, 150, tf); }
    }
  }
  /** the hull's pieces as polygons (what a bowsprit's heel must stay hidden behind) */
  static List<double[][]> hullOutline(Design d) { ArrayList<double[][]> r = new ArrayList<>(); for (Body.ExpPart bl : Body.expand(d.blocks)) r.add(Geo.normalizePoly(Geo.copy(bl.pts))); return r; }
  Design litD; HullLight litH;
  /** the light picture of this design's hull (worked out again only when the design object changes) */
  HullLight litFor(Design d) { if (d != litD) { litD = d; litH = HullLight.of(d); } return litH; }
}
