package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import java.util.*;
import java.util.function.Function;

/** The shipyard's state and the parts every tool shares: the design tree, undo, the view, legality of blocks, the hull tools (js: dock.js). */
public abstract class YardBase {
  public static int MAX_BLOCKS = 40, MAX_VERTS = 100, MAX_MOUNTS = 700, MAX_PAINT = 3000, MAX_WSTRIPS = 12, MAX_ROPES = 200, MAX_WINDOWS = 40, MAX_RAILS = 16, MAX_BANDS = 6, MAX_DECO = 100, MAX_GSEG = 20, MAX_MASTS = 10, MAX_SPECIAL = 12, MAX_BATTS = 12;
  /** the fort yard has no ship limits: a fort is as big as the island, so the counts are lifted and the build volume is one and a half times the sandbox yard (4200 x 2100 each way) while it is open (and put back when it closes) */
  public static void fortLimits(boolean on) {
    if (on) { MAX_BLOCKS = 4000; MAX_VERTS = 600; MAX_MOUNTS = 400; MAX_PAINT = 8000; MAX_WINDOWS = 400; MAX_RAILS = 400; MAX_DECO = 400; MAX_WSTRIPS = 60; limX = LIM_X * 1.5; limY = LIM_Y * 1.5; Interior.MAX_DECKS = 2000; Interior.MAX_BEAMS = 4000; Interior.MAX_WALLS = 400; Nav.MAX_BEDS = 600; Nav.MAX_STAIRS = 200; }
    else { MAX_BLOCKS = 40; MAX_VERTS = 100; MAX_MOUNTS = 700; MAX_PAINT = 3000; MAX_WSTRIPS = 12; MAX_ROPES = 200; MAX_WINDOWS = 40; MAX_RAILS = 16; MAX_BANDS = 6; MAX_DECO = 100; MAX_GSEG = 20; MAX_MASTS = 10; MAX_SPECIAL = 12; MAX_BATTS = 12; limX = LIM_X; limY = LIM_Y; Interior.MAX_DECKS = 100; Interior.MAX_BEAMS = 800; Interior.MAX_WALLS = 60; Nav.MAX_BEDS = 120; Nav.MAX_STAIRS = 24; }
  }
  /** set while the fort yard is open: the island and the rules of a fort (null for a ship) */
  public Fort fort;
  public final boolean isFort() { return fort != null; }
  public String fortSnap;
  /** hooks the fort yard fills in (Yard): the island panel, the parts panel, placing a part, a preset block in the middle of the view */
  public void fortHook(Yui y, int k) {}
  public void fortPlace(double x) {}
  public boolean fortFitsIsland() { return true; }
  public void fortAdd(String name) {}
  public static final double LIM_X = 2800, LIM_Y = 1400;      // the sandbox yard: the biggest build volume there is
  /** the build volume of the yard that is open now (YardProfile): the whole of LIM at a great port, less at a small one */
  public static double limX = LIM_X, limY = LIM_Y;
  public static final double GRID = 1, DZ_MIN = 0.1, DZ_MAX = 5.0, BATT_MINSZ = 12, BATT_MAXSZ = 500, BATT_PX = Dsg.BATT_PX;

  public static final LinkedHashMap<String, double[][]> STRUCTS = new LinkedHashMap<>(), PAINT_SHAPES = new LinkedHashMap<>(), PRESETS = new LinkedHashMap<>();
  static void put(Map<String, double[][]> m, String k, double... v) { double[][] p = new double[v.length / 2][]; for (int i = 0; i < p.length; i++) p[i] = new double[] { v[2 * i], v[2 * i + 1] }; m.put(k, p); }
  static {
    put(STRUCTS, "Sterncastle", -40, 0, 40, 0, 40, -50, -40, -50); put(STRUCTS, "Poop deck", -60, 0, 60, 0, 60, -22, -60, -22); put(STRUCTS, "Stern gallery", -16, 0, 16, 0, 40, -26, -40, -26);
    put(STRUCTS, "Quarter gallery", -14, 0, 14, 0, 22, -12, 22, -26, 10, -34, -10, -34, -22, -26, -22, -12); put(STRUCTS, "Balcony", -34, 0, 34, 0, 34, -9, -34, -9);
    put(STRUCTS, "Forecastle", -34, 0, 40, 0, 34, -26, -34, -26); put(STRUCTS, "Round tower", -20, 0, 20, 0, 24, -30, 14, -44, -14, -44, -24, -30);
    put(PAINT_SHAPES, "Panel", -30, -15, 30, -15, 30, 15, -30, 15); put(PAINT_SHAPES, "Strip", -45, -5, 45, -5, 45, 5, -45, 5); put(PAINT_SHAPES, "Square", -15, -15, 15, -15, 15, 15, -15, 15);
    put(PAINT_SHAPES, "Arch", -16, 14, -16, -4, -11, -11, -4, -15, 4, -15, 11, -11, 16, -4, 16, 14); put(PAINT_SHAPES, "Trapezoid", -30, 12, 30, 12, 20, -12, -20, -12);
    put(PAINT_SHAPES, "Circle", 14, 0, 12.9, 5.4, 9.9, 9.9, 5.4, 12.9, 0, 14, -5.4, 12.9, -9.9, 9.9, -12.9, 5.4, -14, 0, -12.9, -5.4, -9.9, -9.9, -5.4, -12.9, 0, -14, 5.4, -12.9, 9.9, -9.9, 12.9, -5.4);
    put(PAINT_SHAPES, "Triangle", -20, 14, 20, 14, 0, -16);
    put(PRESETS, "Hull", -80, -20, 80, -20, 62, 22, -62, 22); put(PRESETS, "Box", -40, -20, 40, -20, 40, 20, -40, 20); put(PRESETS, "Round", 70, -20, 60.6, 0, 35, 14.6, 0, 20, -35, 14.6, -60.6, 0, -70, -20);
    put(PRESETS, "Wedge", -40, 20, 40, 20, 40, -20); put(PRESETS, "Bow", -60, 24, -60, -18, 50, -34, 70, -10); put(PRESETS, "Deck", -60, -5, 60, -5, 60, 5, -60, 5);
    put(PRESETS, "Keel", -70, -8, 70, -8, 50, 12, -50, 12); put(PRESETS, "Cabin", -28, -20, 28, -20, 22, 20, -22, 20);
  }

  /** a mouse drag in progress */
  public static final class Drag {
    public String type; public int idx = -1, k, e, hx, hy; public String snap, orig; public double[][] pts0; public double[] bb, g; public boolean moved, paint, fresh; public double sx, x0, y0, px0, th0, ax, x1, gx;
    public ArrayList<double[]> ends; public double[] ends0;
    public Object extra;
  }

  // ---- the document and the state D
  public Map<String, Object> d = Dsg.blankDesign();
  public Design td;                                    // typed copy of d, refreshed by sync()
  public String tool = "edit"; public double zoom = 1, ox = 640, oy = 450;
  public int wmode, wstrip = -1; public final HashMap<String, String> numTxt = new HashMap<>();
  public boolean weaponWikiOn; // the weapon wiki (YardWeaponWiki) is open
  public boolean sailWikiOn;   // the sail wiki (YardSailWiki) is open
  public boolean wikiOn;       // the gun wiki (YardWiki) is open
  public int ancSel = -1, ancType = 1; public double ancSize = 1; public static final int MAX_ANCHORS = 4;
  public long bellRingAt = -100000; public int belSel = -1, belType = 1; public static final int MAX_BELLS = 4;
  public int seaSel = -1, seaType = 1;             // the sea gear tool: seaSel < 100 is a crane (index), >= 100 a boat (index - 100)
  public Map<String, Object> seaItem(int s) { return s < 0 ? null : s < 100 ? item("cranes", s) : item("boats", s - 100); }
  /** the paint tool makes a WATERLINE block: a line across the hull with everything below it painted */
  public boolean pwl;
  public boolean rigHide = false, ropeBelay = false; public int belaySel = -1;
  public int sel = -1, psel = -1, bsel = -1, rsel = -1, band = -1, bpoint = -1, tpoint = -1, win = -1, selMount = -1, selMast = -1, selSail = 0, ropeSel = -1, gun = 0, bcol = 0, bkind = 0, btrim = 0, sedit = 0, sedge = 0, spsel = -1, sparA = -1;
  public String mat = "oak", spreset = "Sterncastle", ppreset = "Panel", pmode = "edit";
  public boolean bpt, btp, multiOn, uiHover;
  public Drag drag; public final ArrayList<String> undo = new ArrayList<>(); public int undoN, seenN; public boolean noGate;
  public double flash; public String flashMsg = ""; public double blocked;
  public YIn in = new YIn();

  public final void flash(String m) { flash = 1.4; flashMsg = m; }
  public final double snap5(double v) { return Math.round(v / GRID) * GRID; }
  public final double[] dtf(double x, double y) { return new double[] { ox + x * zoom, oy + y * zoom }; }
  public final double[] dinv(double sx, double sy) { return new double[] { (sx - ox) / zoom, (sy - oy) / zoom }; }

  // ---- tree access
  public final List<Object> blocks() { return L(Lay.keyed(d, "blocks") ? Lay.activeItems(d) : d, "blocks", true); }
  public final Map<String, Object> blk(int i) { List<Object> l = blocks(); return i >= 0 && i < l.size() ? O(l.get(i)) : null; }
  public final double[][] pts(int i) { Map<String, Object> b = blk(i); return b == null ? null : Js.pts(b.get("pts")); }
  public final List<Object> list(String k) { return L(Lay.keyed(d, k) ? Lay.activeItems(d) : d, k, true); }
  public final Map<String, Object> item(String k, int i) { List<Object> l = L((Lay.keyed(d, k) ? Lay.activeItems(d) : d).get(k)); return l != null && i >= 0 && i < l.size() ? O(l.get(i)) : null; }
  public final int count(String k) { List<Object> l = L((Lay.keyed(d, k) ? Lay.activeItems(d) : d).get(k)); return l == null ? 0 : l.size(); }
  public final String snap() { return Js.str(d); }
  /** cannons whose type is gone (a forge design that was deleted, a save made with forged guns) are taken off the ship */
  final void purgeMounts() {
    List<Object> M = L(d.get("mounts")); if (M == null) return; int gone = 0;
    for (int i = M.size() - 1; i >= 0; i--) { Map<String, Object> m = O(M.get(i)); double ty = m == null ? -1 : n(m, "type", -1); if (m != null && ty == Data.OLD_BASILISK) { ty = Data.POCKET_PISTOL; m.put("type", ty); } if (m == null || !(ty >= 0 && ty < Data.CANNONS.length) || Data.CANNONS[(int) ty] == null) { M.remove(i); gone++; } }
    if (gone > 0) { selMount = -1; flash(gone + " cannon(s) of a gun that no longer exists were removed from the ship"); }
  }
  public final void sync() { purgeMounts(); d.put("railsBuilt", Sea.railsBuild(d)); try { td = Design.parse(Js.str(Lay.activeView(d))); } finally { d.remove("railsBuilt"); } syncAt = frameNo; snapAt = -1; }
  /** per-frame caches: the drawing asks for the parsed design and its text many times a frame; they are worked out once, and again after any sync() */
  public long frameNo, syncAt = -1, snapAt = -1; String snapC;
  public final void syncOnce() { if (syncAt != frameNo || td == null) sync(); }
  public final String snapOnce() { if (snapAt != frameNo || snapC == null) { snapC = Js.str(d); snapAt = frameNo; } return snapC; }
  /** things worked out from the design alone, once per change instead of once per frame (sync, what hangs in the air, which batteries stick out) */
  protected String cKey; protected Sea.Att cAtt; protected boolean[] cBattIn = new boolean[0];
  protected final boolean derive() {
    String k = snapOnce(); if (cKey != null && cKey.equals(k)) return false;
    sync(); cAtt = Sea.attachInfo(d); java.util.List<Object> bl = list("batts"); cBattIn = new boolean[bl.size()]; for (int i = 0; i < cBattIn.length; i++) cBattIn[i] = Dsg.battInside(d, O(bl.get(i)));
    cKey = snapOnce(); return true;
  }
  public final void restore(String s) { d = O(Js.parse(s)); }

  public final void pushUndo(String snap) { undoN++; undo.add(snap); if (undo.size() > 40) undo.remove(0); }

  /** replaces the document (a loaded or new ship) */
  public void setDesign(Map<String, Object> nd) {
    settleDrag(); d = nd; if (d.get("decks") == null) d.put("decks", new ArrayList<Object>()); if (d.get("beams") == null) d.put("beams", new ArrayList<Object>()); if (d.get("walls") == null) d.put("walls", new ArrayList<Object>());
    noGate = true; sel = psel = -1; band = -1; win = -1; wstrip = -1; selMount = -1; selMast = -1; ropeSel = -1; bsel = -1; rsel = -1; drag = null; resetMulti(); refresh(false); fitView();
  }

  // ---- legality of blocks
  public static double partsGap(double[][] A, double[][] B) {
    double best = 1e9; for (Part a : convexParts(A)) for (Part b : convexParts(B)) best = Math.min(best, satGap(a.pts, b.pts)); return best;
  }
  public boolean okBlock(int idx, double[][] pts, boolean paint, boolean st) {
    if (pts.length < 3 || pts.length > MAX_VERTS || Math.abs(polyArea(pts)) < 40 || !foldProblem(pts).isEmpty()) return false;
    for (double[] p : pts) if (Math.abs(p[0]) > limX || Math.abs(p[1]) > limY) return false;
    for (int i = 0; i < pts.length; i++) { double[] q = pts[(i + 1) % pts.length]; if (Math.hypot(q[0] - pts[i][0], q[1] - pts[i][1]) < 4) return false; }
    Map<String, Object> me = idx >= 0 ? blk(idx) : null; boolean mine = st || (me != null && b(me, "st"));
    if (!paint && !mine && fort == null) for (int i = 0; i < count("blocks"); i++) if (i != idx && !b(blk(i), "st") && partsGap(pts, pts(i)) < -3) return false;
    return true;
  }
  public boolean okBlock(int idx, double[][] pts) { return okBlock(idx, pts, false, false); }

  public final double[] hullSpan(double y) { return Interior.hullSpanAtY(td.blocks, y); }
  public final boolean inHull(double x, double y) { for (Block bl : td.blocks) if (pointInPolyAny(bl.pts, x, y)) return true; return false; }
  public final double[] topAt(double x) { return Interior.topAt(td, x); }

  public void ensureBandExtents(Map<String, Object> bd) {
    if (!(n(bd, "x1") > n(bd, "x0"))) { sync(); double[] sp = hullSpan(n(bd, "y")); if (sp != null) { bd.put("x0", (double) Math.round(sp[0])); bd.put("x1", (double) Math.round(sp[1])); } }
  }

  // ---- keeping everything consistent after an edit
  /** hooks the later parts fill in: masts follow the deck, ports slide along their bands */
  public void reseatMasts() {}
  /** a drag is going on: the guns are not judged until the button is let go */
  protected boolean busyDragging() { return drag != null; }
  public final void reseatMounts() {
    if (Lay.onOther(d) && Lay.hasOwn(d, Lay.active(d))) { sync(); return; }       // a sterncastle layer has its own structures: the ship's guns and windows stand on the main hull, do not judge them against this layer
    if (fort != null) { sync(); if (selMount >= count("mounts")) selMount = -1; return; }       // a fort's guns stand where they were put (on a floor, a wall top, a roof)
    List<Object> bands = list("bands"); sync();
    List<Object> ws = list("windows"); ArrayList<Object> keepW = new ArrayList<>(); for (Object o : ws) { Map<String, Object> w = O(o); if (inHull(n(w, "x"), n(w, "y"))) keepW.add(o); } d.put("windows", keepW);
    if (win >= keepW.size()) win = -1;
    ArrayList<Object> keepM = new ArrayList<>(); sync();
    for (Object o : list("mounts")) {
      Map<String, Object> m = O(o); Data.Cannon cn = CANNONS[(int) n(m, "type")];
      if (m.get("band") != null) {
        int bi = (int) n(m, "band"); if (bi < 0 || bi >= td.bands.size()) continue; Band bd = td.bands.get(bi);
        double[] sp = hullSpan(Bands.yAt(bd, n(m, "x"))); if (sp == null) continue;
        double h = portSize(cn) / 2; if (sp[1] - sp[0] > 2 * h) m.put("x", clamp(n(m, "x"), sp[0] + h, sp[1] - h)); else continue;
        if (Jx.def(bd.ea) && n(m, "x") < bd.ea) m.put("x", bd.ea); if (Jx.def(bd.eb) && n(m, "x") > bd.eb) m.put("x", bd.eb);
        m.put("y", Bands.yAt(bd, n(m, "x"))); keepM.add(o);
      } else { double[] t = topAt(n(m, "x")); if (t == null) continue; m.put("y", t[0]); keepM.add(o); }
    }
    d.put("mounts", keepM);
    if (band >= count("bands")) band = -1; if (selMount >= keepM.size()) selMount = -1;
    sync(); if (fort == null && !busyDragging()) { ArrayList<String> why = new ArrayList<>(); List<Integer> bad = Poke.bad(td, why);       // a gun can not stand through a roof or a deck: it is taken off
      if (!bad.isEmpty() && td.mounts.size() == keepM.size()) { for (int i = bad.size() - 1; i >= 0; i--) keepM.remove((int) bad.get(i)); d.put("mounts", keepM); selMount = -1; sync(); flash("You can't put a cannon through " + why.get(0) + ": the cannon was deleted. Place it where the barrel is in the open or in its port."); } }
    reseatMasts();
  }
  public static double portSize(Data.Cannon c) { return c.wid + 8; }

  public int badness(Map<String, Object> dd) { Sea.Att a = Sea.attachInfo(dd); int no = 0; for (boolean v : a.paint) if (!v) no++; for (boolean v : a.rails) if (!v) no++; for (boolean v : a.ropes) if (!v) no++; return (Sea.disconnected(dd) ? 100 : 0) + no; }

  public void refresh(boolean saveIt) {
    reseatMounts(); if (!Lay.onOther(d)) Sea.syncBandDecks(d);
    boolean pushed = undoN != seenN, skip = noGate; seenN = undoN; noGate = false;
    if (saveIt && pushed && !skip && !undo.isEmpty() && fort == null) {            // an edit may not leave anything floating that was not floating before: it is taken back
      Map<String, Object> before = O(Js.parse(undo.get(undo.size() - 1)));
      if (before != null && badness(d) > badness(before)) {
        Sea.Att a = Sea.attachInfo(d); boolean anyRope = false; for (boolean v : a.ropes) if (!v) anyRope = true;
        flash(Sea.disconnected(d) && !Sea.disconnected(before) ? "Not allowed: hull pieces must touch each other" : anyRope ? "Not allowed: a rope would end in empty air" : "Not allowed: paint (and balustrades) must touch something");
        d = before; undo.remove(undo.size() - 1); reseatMounts(); sel = Math.min(sel, count("blocks") - 1); psel = Math.min(psel, count("paint") - 1);
      }
    }
    sync(); onRefreshed(saveIt);
  }
  /** after every refresh (the application saves / re-analyses here) */
  public void onRefreshed(boolean saveIt) {}

  public final void undo() {
    settleDrag(); if (undo.isEmpty()) { flash("Nothing to undo"); return; }
    restore(undo.remove(undo.size() - 1)); noGate = true; sel = -1; psel = -1; resetMulti(); refresh(true);
  }
  public void resetMulti() {}

  // ---- view
  public final void zoomAt(double f, double sx, double sy) { double[] lp = dinv(sx, sy); zoom = clamp(zoom * f, DZ_MIN, DZ_MAX); ox = sx - lp[0] * zoom; oy = sy - lp[1] * zoom; }
  public void fitView() {
    double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9;
    for (double[][] P : allBlockPts()) for (double[] p : P) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
    if (!rigHide || tool.equals("mast") || tool.equals("sprit") || tool.equals("air") || tool.equals("rope")) for (Mast k : td.masts) { double[] tp = Sails.mastTip(k, 1); for (double[] p : new double[][] { { k.x, k.y }, tp }) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); } }
    if (fort != null && fortFitsIsland()) { x0 = Math.min(x0, -fort.islandW / 2 + 100); x1 = Math.max(x1, fort.islandW / 2 - 100); y0 = Math.min(y0, -fort.islandH - 150); y1 = Math.max(y1, 120); }
    if (x0 > x1) { x0 = -150; x1 = 150; y0 = -60; y1 = 60; }
    double aw = Yard.RX - Yard.LX - Yard.LW - 80; zoom = clamp(Math.min(aw / Math.max(60, x1 - x0), 460 / Math.max(60, y1 - y0)), DZ_MIN, 1.6); ox = Yard.areaCx() - ((x0 + x1) / 2) * zoom; oy = 380 - ((y0 + y1) / 2) * zoom;
  }
  List<double[][]> allBlockPts() { ArrayList<double[][]> r = new ArrayList<>(); for (Block bl : td.blocks) r.add(bl.pts); return r; }

  // ---- hull helpers
  public double[] snapToVerts(int idx, double x, double y, double range, Function<double[], Boolean> skip) {
    double bx = x, by = y, bd = range;
    for (int i = 0; i < count("blocks"); i++) { if (i == idx) continue; for (double[] p : pts(i)) { if (skip != null && skip.apply(p)) continue; double k = Math.hypot(p[0] - x, p[1] - y); if (k < bd) { bd = k; bx = p[0]; by = p[1]; } } }
    return new double[] { bx, by, bd < range ? 1 : 0 };
  }
  public static double[] bbox(double[][] pts) { double a = 1e9, b = 1e9, c = -1e9, e = -1e9; for (double[] p : pts) { a = Math.min(a, p[0]); b = Math.min(b, p[1]); c = Math.max(c, p[0]); e = Math.max(e, p[1]); } return new double[] { a, b, c, e }; }
  /** 8 handles around the block's bounding box: {hx, hy, x, y} */
  /** the smallest spread the 8 stretch handles keep (about 36 screen pixels, set every frame): a very small or thin block gets its handles pushed out to the sides, so they never sit on its corner points or inside it, where a grab would move the block instead of resizing it */
  public static double HMIN = 0;
  public static List<double[]> stretchHandles(double[][] pts) {
    double[] b = bbox(pts); ArrayList<double[]> out = new ArrayList<>(); double[] v = b.clone();
    if (v[2] - v[0] < HMIN) { double c = (v[0] + v[2]) / 2; v[0] = c - HMIN / 2; v[2] = c + HMIN / 2; }
    if (v[3] - v[1] < HMIN) { double c = (v[1] + v[3]) / 2; v[1] = c - HMIN / 2; v[3] = c + HMIN / 2; }
    for (int hx = -1; hx <= 1; hx++) for (int hy = -1; hy <= 1; hy++) { if (hx == 0 && hy == 0) continue; out.add(new double[] { hx, hy, hx < 0 ? v[0] : hx > 0 ? v[2] : (v[0] + v[2]) / 2, hy < 0 ? v[1] : hy > 0 ? v[3] : (v[1] + v[3]) / 2 }); }
    return out;
  }
  /** how far a stretch handle sits from the true bounding-box edge it moves (0 for any normal block): the grab keeps this offset, so the block does not jump */
  public static double[] handleOff(double[][] pts, double[] h) { double[] b = bbox(pts); double ex = h[0] < 0 ? b[0] : h[0] > 0 ? b[2] : (b[0] + b[2]) / 2, ey = h[1] < 0 ? b[1] : h[1] > 0 ? b[3] : (b[1] + b[3]) / 2; return new double[] { h[2] - ex, h[3] - ey }; }
  public void addPreset(String name) {
    if (fort != null) { fortAdd(name); return; }
    if (count("blocks") >= MAX_BLOCKS) { flash("Block limit reached (" + MAX_BLOCKS + ")"); return; }
    double[][] base = Geo.copy(PRESETS.get(name)); double[][] best = null; double bestScore = 1e9, bx0 = 0, bx1 = 0, by0 = 0, by1 = 0;
    for (int i = 0; i < count("blocks"); i++) for (double[] q : pts(i)) { bx0 = Math.min(bx0, q[0]); bx1 = Math.max(bx1, q[0]); by0 = Math.min(by0, q[1]); by1 = Math.max(by1, q[1]); }
    double sx = Math.max(10, Math.ceil((bx1 - bx0 + 300) / 10 / 70) * 10), sy = Math.max(10, Math.ceil((by1 - by0 + 200) / 10 / 40) * 10);
    for (double x = bx0 - 150; x <= bx1 + 150; x += sx) for (double y = by0 - 100; y <= by1 + 100; y += sy) {
      double[][] p = new double[base.length][]; for (int i = 0; i < p.length; i++) p[i] = new double[] { base[i][0] + x, base[i][1] + y }; p = normalizePoly(p);
      if (!okBlock(-1, p)) continue;
      boolean touches = count("blocks") == 0; for (int i = 0; i < count("blocks"); i++) if (partsGap(p, pts(i)) <= 3) touches = true;
      if (!touches) continue;
      double sc = Math.hypot(x - (bx0 + bx1) / 2 * 0, y); if (sc < bestScore) { bestScore = sc; best = p; }
    }
    if (best == null) { flash("No room next to the ship for that block"); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("pts", ptsList(best)); nb.put("mat", mat); blocks().add(nb); sel = count("blocks") - 1; refresh(true);
  }
  public void setMaterial(String m) {
    mat = m;
    if (sel >= 0 && blk(sel) != null) { pushUndo(snap()); Map<String, Object> bl = blk(sel); bl.put("mat", m); if (bl.get("wood") != null) { bl.remove("wood"); bl.remove("tint"); } refresh(true); }
  }

  public void deleteSelected() {
    settleDrag();
    if (isMulti()) { msDelete(); return; }
    if (tool.equals("mount") && selMount >= 0) { deleteCannon(); return; }
    if (tool.equals("bands") && band >= 0 && item("bands", band) != null) { pushUndo(snap()); dropBand(band); band = -1; refresh(true); return; }
    if (tool.equals("rope") && ropeBelay) { if (belaySel >= 0 && belaySel < list("belays").size()) { pushUndo(snap()); list("belays").remove(belaySel); belaySel = -1; refresh(true); } else flash("Click a belay point first"); return; }
    if (tool.equals("rope")) { if (ropeSel >= 0 && item("ropes", ropeSel) != null) { pushUndo(snap()); list("ropes").remove(ropeSel); ropeSel = -1; refresh(true); } else flash("Click a rope first (its middle) to select it"); return; }
    if (delMast()) return;
    if (tool.equals("anchor")) { deleteAnchor(); return; }
    if (tool.equals("bell")) { deleteBell(); return; }
    if (tool.equals("sea")) { deleteSea(); return; }
    if (tool.equals("win")) { if (wmode == 1) deleteStrip(); else deleteWindow(); return; }
    if (tool.equals("batt")) { if (bsel >= 0 && item("batts", bsel) != null) { pushUndo(snap()); list("batts").remove(bsel); bsel = -1; refresh(true); } return; }
    if (tool.equals("rail")) { if (rsel >= 0 && item("rails", rsel) != null) { pushUndo(snap()); list("rails").remove(rsel); rsel = -1; refresh(true); } return; }
    if (tool.equals("paint")) { if (psel >= 0 && item("paint", psel) != null) { pushUndo(snap()); list("paint").remove(psel); psel = -1; refresh(true); } return; }
    if (sel < 0) return;
    pushUndo(snap()); blocks().remove(sel); for (Object po : list("paint")) { Map<String, Object> pm = O(po); if (pm.get("hb") != null) { int hb = (int) n(pm, "hb"); if (hb == sel) pm.remove("hb"); else if (hb > sel) pm.put("hb", (double) (hb - 1)); } }       // a waterline paint keeps its own hull block
    sel = -1; refresh(true);
  }
  public void deleteCannon() { if (item("mounts", selMount) == null) { flash("Click a cannon first (Cannons tool), then delete it"); return; } pushUndo(snap()); list("mounts").remove(selMount); selMount = -1; refresh(true); }
  public void deleteStrip() { if (item("wstrips", wstrip) == null) { flash("Click a window strip first, then delete it"); return; } pushUndo(snap()); list("wstrips").remove(wstrip); wstrip = -1; refresh(true); }
  public void deleteSea() { if (seaItem(seaSel) == null) { flash("Click a crane or a boat first (Boats & cranes tool), then delete it"); return; } pushUndo(snap()); (seaSel < 100 ? list("cranes") : list("boats")).remove(seaSel < 100 ? seaSel : seaSel - 100); seaSel = -1; refresh(true); }
  public void deleteBell() { if (item("bells", belSel) == null) { flash("Click a bell first (Bells tool), then delete it"); return; } pushUndo(snap()); list("bells").remove(belSel); belSel = -1; refresh(true); }
  public void deleteAnchor() { if (item("anchors", ancSel) == null) { flash("Click an anchor first (Anchors tool), then delete it"); return; } pushUndo(snap()); list("anchors").remove(ancSel); ancSel = -1; refresh(true); }
  public void deleteWindow() { if (item("windows", win) == null) { flash("Click a window first (Windows tool), then delete it"); return; } pushUndo(snap()); list("windows").remove(win); win = -1; refresh(true); }
  /** remove a band and the guns in its ports (core.js dropBand) */
  public void dropBand(int i) {
    for (int j = list("bands").size() - 1; j > i; j--) { Map<String, Object> k = O(list("bands").get(j)); if (k.get("par") != null && (int) n(k, "par") == i) dropBand(j); }
    list("bands").remove(i); for (Object o : list("bands")) { Map<String, Object> k = O(o); if (k.get("par") != null && n(k, "par") > i) k.put("par", n(k, "par") - 1); } ArrayList<Object> keep = new ArrayList<>();
    for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == i) continue; if (m.get("band") != null && n(m, "band") > i) m.put("band", n(m, "band") - 1); keep.add(o); }
    d.put("mounts", keep);
  }

  // ---- shared hooks the other tool groups implement
  public abstract boolean isMulti();
  public abstract boolean delMast();
  public abstract void copySelected();
  public abstract void pasteAtMouse(double mx, double my);
  public abstract void msDelete();
  public void settleDrag() { if (drag != null) { try { onRelease(); } catch (RuntimeException e) { /* a broken drag must never survive */ } } drag = null; }
  public abstract void onRelease();

  // ---- polygon fitting used by drags
  public static final class Fit { public double u; public double[][] pts; }
  public Fit fitToward(int idx, Function<Double, double[][]> make, boolean paint) {
    for (double u = 1; u >= -1e-9; u -= 0.05) { double[][] p = normalizePoly(make.apply(Math.max(0, u))); if (okBlock(idx, p, paint, false)) { Fit f = new Fit(); f.u = Math.max(0, u); f.pts = p; return f; } }
    return null;
  }
}
