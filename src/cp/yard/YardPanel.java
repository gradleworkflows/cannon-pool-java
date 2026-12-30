package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import cp.draw.Art;
import cp.draw.Gfx;
import cp.draw.GfxShip;
import cp.app.Ui;
import java.util.*;

/** The left-hand tool and option panel of the shipyard (js: dock.js dockUi). Immediate mode: it is rebuilt every frame from the state. */
public abstract class YardPanel extends YardDraw {
  public static final int WOOD_N = 11, GOLD0 = 33, WOOD_VERT = 100, MAX_POST_EH = 80, MAX_DECO = 100, MAX_BANDS = 6, MAX_GSEG = 20;
  public static final double TRIM_MIN_T = 6, TRIM_MAX_T = 64, TRIM_MAX_ROT = 75, DECO_MIN_T = 3, ZZ_L = 16, ZZ_H = 8;
  public static final String[] KIND_NAMES = { "SIDE BAND (gun ports)", "DECORATION plain (thin)", "DECORATION ZIGZAG", "GUN SEGMENT (invisible, red outline)", "GOLDEN TRIM (straight, turns as a whole)" };
  public static final String[] LAYOUTS = { "random cuts", "evenly cut", "continuing (no end joints)", "PLANKLESS (one smooth gold sheet)" };
  public static final double[][] HEXES = hexRows("#a0703c", "#5a3c22", "#e8dcc0", "#8a2f26", "#c9a24a", "#2f4f7a", "#2f6a46", "#202020");
  static double[][] hexRows(String... h) { double[][] r = new double[h.length][]; for (int i = 0; i < h.length; i++) r[i] = hexRgb(h[i]); return r; }
  public static double[] hexRgb(String h) { int v = Integer.parseInt(h.substring(1), 16); return new double[] { (v >> 16) & 255, (v >> 8) & 255, v & 255 }; }
  public static String normHex(String s) {
    s = s == null ? "" : s.trim().toLowerCase(); if (!s.startsWith("#")) s = "#" + s; if (s.matches("#[0-9a-f]{3}")) s = "#" + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2) + s.charAt(3) + s.charAt(3);
    return s.matches("#[0-9a-f]{6}") ? s : null;
  }
  public static String hex2(double[] c) { return String.format("#%02x%02x%02x", (int) Math.round(c[0]), (int) Math.round(c[1]), (int) Math.round(c[2])); }

  // ---- wood texture numbers (woods.js)
  public static int[] texSplit(int i) { boolean v = i >= WOOD_VERT; int p = v ? i - WOOD_VERT : i; return p >= GOLD0 ? new int[] { WOOD_N, p - GOLD0, v ? 1 : 0 } : new int[] { p % WOOD_N, p / WOOD_N, v ? 1 : 0 }; }
  public static int texJoin(int base, int lay, boolean vert) { return (base >= WOOD_N ? GOLD0 + lay : base + lay * WOOD_N) + (vert ? WOOD_VERT : 0); }
  public static double[] timberTint(int i, int tex) {
    Timbers.Timber t = Timbers.timberOf(i); if (t == null) return null;
    int wi = tex < 0 ? MATS.get("oak").tex : tex; double[] base = MATS.get("oak").col;
    try { if (!Art.WOOD.isEmpty()) base = Art.wood(wi).avg; } catch (RuntimeException e) { /* no art loaded */ }
    double[] r = new double[3]; for (int k = 0; k < 3; k++) r[k] = Math.round(clamp(t.col[k] / Math.max(40, base[k]) * 255, 0, 255)); return r;
  }
  static String timberInfo(Timbers.Timber t) {
    return t == null ? "" : t.name + " (" + t.bot + ")\n" + Math.round(t.kg) + " kg/m3, Janka " + Math.round(t.janka) + " N, splinters " + t.sm + "\nstrength x" + String.format("%.2f", t.hp / MATS.get("oak").hp) + ", weight x" + String.format("%.2f", t.dens / MATS.get("oak").dens) + "\n" + t.note;
  }

  public Yui yui;
  public boolean newSure; public String rdefHex = null;
  public interface Op { void run(Map<String, Object> t, Map<String, Object> d); }

  // ---- the texture target of the Look panel: selected paint block / band / block
  Map<String, Object> lookTarget(boolean[] isBand) {
    if (tool.equals("paint")) { Map<String, Object> p = item("paint", psel); if (p != null) { isBand[0] = true; return p; } return null; }
    if (tool.equals("bands") && item("bands", band) != null) { isBand[0] = true; return item("bands", band); }
    Map<String, Object> b = blk(sel); if (b != null) { isBand[0] = false; return b; }
    return null;
  }
  int texOf(Map<String, Object> o, boolean band) {
    if (band) return o.get("tex") == null ? -1 : (int) n(o, "tex");
    if (o.get("tex") != null) return (int) n(o, "tex"); Data.Mat m = MATS.get(s(o, "mat", "oak")); return m != null && m.tex != Integer.MIN_VALUE ? m.tex : -1;
  }
  void cycleTex(int dir) {
    boolean[] ib = { false }; Map<String, Object> t = lookTarget(ib); if (t == null) { flash("Select a block (Edit / Structures tool), a band or a paint block first"); return; }
    int cur = texOf(t, ib[0]), n = WOOD_N + 1, base = cur >= 0 ? texSplit(cur)[0] : -1, lay = cur >= 0 ? texSplit(cur)[1] : 0; boolean vert = cur >= 0 && texSplit(cur)[2] == 1;
    pushUndo(snap()); int nx = base + dir; if (nx >= n) nx = -1; if (nx < -1) nx = n - 1;
    t.put("tex", (double) (nx >= 0 ? texJoin(nx, lay, vert) : -1)); refresh(true);
  }
  void cycleLayout() {
    boolean[] ib = { false }; Map<String, Object> t = lookTarget(ib); if (t == null) { flash("Select a block (Edit / Structures tool), a band or a paint block first"); return; }
    int cur = texOf(t, ib[0]); if (cur < 0) { flash("Pick a wood texture first (Wood texture: next)"); return; }
    pushUndo(snap()); int[] sp = texSplit(cur); int lay = (sp[1] + 1) % (sp[0] == WOOD_N ? 4 : 3); t.put("tex", (double) texJoin(sp[0], lay, sp[2] == 1)); flash("Plank layout: " + LAYOUTS[lay]); refresh(true);
  }
  void cycleDir() {
    boolean[] ib = { false }; Map<String, Object> t = lookTarget(ib); if (t == null) { flash("Select a block (Edit / Structures tool), a band or a paint block first"); return; }
    int cur = texOf(t, ib[0]); if (cur < 0) { flash("Pick a wood texture first (Wood texture: next)"); return; }
    int[] sp = texSplit(cur); pushUndo(snap()); t.put("tex", (double) texJoin(sp[0], sp[1], sp[2] != 1)); flash(sp[2] == 1 ? "Planks run sideways (horizontal)" : "Planks stand up (vertical)"); refresh(true);
  }

  // ---- generic "do this to the selected X" wrappers
  void withBand(Op fn) { Map<String, Object> bd = item("bands", band); if (bd == null) { flash("Select a band first (Side bands tool)"); return; } pushUndo(snap()); fn.run(bd, d); refresh(true); }
  void withWin(Op fn) { Map<String, Object> w = item("windows", win); if (w == null) { flash("Select a window first (Windows tool)"); return; } pushUndo(snap()); fn.run(w, d); refresh(true); }
  void withRail(Op fn) {
    Map<String, Object> r = item("rails", rsel); if (r != null) pushUndo(snap()); Map<String, Object> t = r != null ? r : rdef; fn.run(t, d);
    if (r != null) { for (String k : new String[] { "h", "sp", "eh", "eh2", "mode", "col" }) { if (r.get(k) == null) rdef.remove(k); else rdef.put(k, r.get(k)); } refresh(true); }
  }
  void withBatt(java.util.function.Consumer<Map<String, Object>> fn) {
    Map<String, Object> r = item("batts", bsel); if (r == null) { flash("Select a battery first (click it)"); return; }
    String before = snap(); fn.accept(r);
    if (!battLegal(bsel)) { d = O(Js.parse(before)); flash("No room: it would leave the ship or overlap another battery"); return; }
    d = O(Js.parse(before)); undoPush(before); fn.accept(item("batts", bsel)); refresh(true);
  }
  void undoPush(String s) { pushUndo(s); }

  // ---- bands
  public static boolean isTrim(Map<String, Object> bd) { return bd.get("trim") != null; }
  static int bandKind(Map<String, Object> bd) { return Js.b(bd, "gs") ? 3 : Js.b(bd, "zz") ? 2 : isTrim(bd) ? 4 : bd.get("dc") != null ? 1 : 0; }
  boolean setBandKind(Map<String, Object> bd, int k) {
    List<Object> bands = list("bands"); int self = bands.indexOf(bd);
    if (k == bandKind(bd)) return true;
    if ((k == 1 || k == 2 || k == 4)) for (Object o : list("mounts")) if (O(o).get("band") != null && (int) n(O(o), "band") == self) { flash("Remove the guns from this band first (decoration bands hold none)"); return false; }
    int dec = 0, side = 0, gs = 0; for (Object o : bands) { Map<String, Object> q = O(o); if (q.get("dc") != null) dec++; if (q.get("dc") == null && !Js.b(q, "gs")) side++; if (Js.b(q, "gs")) gs++; }
    if ((k == 1 || k == 2 || k == 4) && bd.get("dc") == null && dec >= MAX_DECO) { flash("Decoration band limit reached (" + MAX_DECO + ")"); return false; }
    if (k == 0 && side >= MAX_BANDS) { flash("Side band limit reached (" + MAX_BANDS + ")"); return false; }
    if (k == 3 && gs >= MAX_GSEG) { flash("Gun segment limit reached (" + MAX_GSEG + ")"); return false; }
    if (k != 4) { bd.remove("trim"); bd.remove("rt"); }
    if (k == 0 || k == 3) { bd.remove("dc"); bd.remove("zz"); bd.remove("zl"); bd.remove("zh"); bd.put("t", Math.max(8, n(bd, "t", 8))); }
    if (k == 4) { bd.remove("gs"); bd.remove("zz"); bd.remove("zl"); bd.remove("zh"); for (String q : new String[] { "cv", "cf", "pts", "tv", "tf", "tp", "tex", "x0", "x1" }) bd.remove(q); bd.put("dc", 1.0); bd.put("trim", (double) btrim); bd.put("t", clamp(n(bd, "t", 8), TRIM_MIN_T, TRIM_MAX_T)); }
    else if (k == 0) bd.remove("gs");
    else if (k == 3) { bd.put("gs", 1.0); bd.remove("ea"); bd.remove("eb"); ensureBandExtents(bd); if (!(n(bd, "x1", 0) > n(bd, "x0", 0))) { bd.remove("gs"); flash("The band must cross the hull to become a gun segment"); return false; } }
    else { bd.remove("gs"); bd.put("dc", 1.0); if (k == 2) { bd.put("zz", 1.0); if (bd.get("zl") == null) bd.put("zl", ZZ_L); if (bd.get("zh") == null) bd.put("zh", ZZ_H); } else bd.remove("zz"); }
    return true;
  }
  double bandYAt(Map<String, Object> bd, double x) {
    if (bd.get("par") == null) { Band b = Design.parse("{\"blocks\":[],\"mounts\":[],\"bands\":[" + Js.str(bd) + "]}").bands.get(0); return Bands.yAt(b, x); }
    List<Object> all = list("bands"); int at = -1; for (int i = 0; i < all.size(); i++) if (all.get(i) == bd) at = i;
    Design dd = Design.parse("{\"blocks\":[],\"mounts\":[],\"bands\":" + Js.str(all) + "}"); return at >= 0 && at < dd.bands.size() ? Bands.yAt(dd.bands.get(at), x) : n(bd, "y", 0);
  }
  double[] bandSpan(Map<String, Object> bd) {
    double[] s = n(bd, "x1", Double.NaN) > n(bd, "x0", Double.NaN) ? new double[] { n(bd, "x0"), n(bd, "x1") } : hullSpan(n(bd, "y", 0)); if (s == null) return null;
    if (bd.get("ea") == null && bd.get("eb") == null) return s;
    return new double[] { bd.get("ea") != null ? Math.max(s[0], n(bd, "ea")) : s[0], bd.get("eb") != null ? Math.min(s[1], n(bd, "eb")) : s[1] };
  }
  void turnTrim(Map<String, Object> bd, double dv) {
    double[] sp = bandSpan(bd); if (sp == null) sp = hullSpan(n(bd, "y", 0)); double px = sp != null ? (sp[0] + sp[1]) / 2 : 0, py = bandYAt(bd, px);
    double r = clamp(Math.round((n(bd, "rt", 0) + dv) * 10) / 10.0, -TRIM_MAX_ROT, TRIM_MAX_ROT); if (r != 0) bd.put("rt", r); else bd.remove("rt");
    bd.put("y", Math.round((py - (r != 0 ? Math.tan(r * RAD) * px : 0)) * 10) / 10.0);
  }
  boolean isTrimSel(Map<String, Object> bd) { if (!isTrim(bd)) { flash("Set 'This band' to GOLDEN TRIM first (the kind button above)"); return false; } return true; }

  // ---- windows
  void windowRow() {
    Map<String, Object> w = item("windows", win); if (w == null) { flash("Click a window first (Windows tool)"); return; }
    double[] sp = hullSpan(n(w, "y")); if (sp == null) { flash("No hull at that height"); return; }
    pushUndo(snap()); double step = Math.round(n(w, "w") * 1.7); ArrayList<Object> adds = new ArrayList<>(); List<Object> ws = list("windows");
    for (int dir : new int[] { 1, -1 }) for (double x = n(w, "x") + dir * step; x > sp[0] + n(w, "w") / 2 + 3 && x < sp[1] - n(w, "w") / 2 - 3; x += dir * step) {
      if (ws.size() + adds.size() >= MAX_WINDOWS) break;
      boolean clash = false; final double xx = x; for (Object o : ws) if (Math.abs(n(O(o), "x") - xx) < step * 0.8 && Math.abs(n(O(o), "y") - n(w, "y")) < n(w, "h")) clash = true; if (clash) continue;
      boolean on = false; for (int i = 0; i < count("blocks"); i++) if (pointInPolyAny(pts(i), x, n(w, "y"))) on = true;
      if (on) { LinkedHashMap<String, Object> a = new LinkedHashMap<>(); a.put("x", (double) Math.round(x)); a.put("y", n(w, "y")); a.put("w", n(w, "w")); a.put("h", n(w, "h")); a.put("s", n(w, "s")); a.put("fl", Js.b(w, "fl")); adds.add(a); }
    }
    ws.addAll(adds); refresh(true); if (adds.isEmpty()) flash("No room for more windows in that row");
  }

  // ---- the panel
  static final double[] ORANGE = { 184, 121, 31 };
  boolean tb(String label, String t) { return yui.btn(label, Yui.BTN, tool.equals(t)); }
  public void leftPanel(Yui y, double x, double yy, double w, double h) {
    this.yui = y; y.begin(in, x, yy, w, h);
    y.title("SHIPYARD");
    hostButtons(y);
    y.sep();
    toolList(y);
    y.sep(); toolPanel(y);
    y.end();
  }
  /** the right column's tool options (the main screen: the tools themselves are on the shelf) */
  public void propsPanel(Yui y, double x, double yy, double w, double h) { this.yui = y; y.begin(in, x, yy, w, h); y.head("PROPERTIES"); toolPanel(y); y.end(); }
  /** the top buttons (Undo / Fit / Duplicate / Flip / Multi / Gallery / New / Float test): the host adds its own */
  public abstract void hostButtons(Yui y);

  void toolList(Yui y) {
    String[][] groups = {
      { "VIEW", "view", "VIEW MODE (hide shipyard-only guides)" },
      { "HULL", "edit", "Edit / stretch", "addv", "+ Vertex (click edge)", "delv", "- Vertex (click point)", "struct", "Structures (click near hull)", "batt", "Batteries (ammo stores)" },
      { "SELECTION", "multi", "Select multiple (drag a box)" },
      { "DECORATION", "paint", "Paint blocks (no weight)", "rail", "Balustrade (drag on a deck)" },
      { "FITTINGS", "mount", "Cannons (deck or band)", "bands", "Side bands (click hull)", "win", "Windows (click hull)", "anchor", "Anchors (click hull)", "bell", "Bells (click above a deck)", "sea", "Boats & cranes (click a deck)", "ends", "Bow / stern markers (2 purple dots)" },
      { "RIGGING", "mast", "Masts (click deck)", "sprit", "Bowsprit rigs (click deck / bowsprit)", "air", "Independent sails (click anywhere)", "rope", "Ropes (click, click)" } };
    for (String[] g : groups) {
      boolean any = false; for (int i = 1; i < g.length; i += 2) if (toolAvailable(g[i])) any = true; if (!any) continue;
      y.head(g[0]);
      for (int i = 1; i < g.length; i += 2) {
        String t = g[i];
        if (!toolAvailable(t)) continue;
        if (y.btn(g[i + 1], t.equals("view") ? new double[] { 90, 74, 138 } : Yui.BTN, tool.equals(t))) setTool(t);
      }
    }
  }
  public boolean toolAvailable(String t) { return true; }
  /** the materials a block can be made of: a ship's four, or the fort's stone, tile, planks and iron */
  String[] matList() { return fort != null ? YardFort.MATS : MAT_LIST; }

  void matButtons(Yui y, boolean forSel) {
    Map<String, Object> b = blk(sel); String cur = b != null ? s(b, "mat", mat) : mat;
    for (String k : matList()) if (y.btn(MATS.get(k).name + (fort == null && MATS.get(k).dens > 1 ? " (sinks!)" : ""), Yui.BTN, k.equals(cur))) setMaterial(k);
  }
  void timberPick(Yui y, String title, String id) {
    y.head(title);
    ArrayList<String> items = new ArrayList<>(); items.add("(plain material)");
    for (Timbers.Timber t : Timbers.STRUCT_MATS) items.add(t.name + "  [" + t.use + "]" + (t.iron ? " (sinks!)" : "") + (YardProfile.cur.matWhy(t.i) != null ? "  (not here)" : ""));
    Map<String, Object> b = blk(sel); int cur = b == null || b.get("wood") == null ? 0 : (int) n(b, "wood") + 1;
    int pick = y.dropdown(id, items.toArray(new String[0]), cur);
    if (pick > -2) blockWood(pick - 1);
    if (cur > 0) y.hint(timberInfo(Timbers.structOf(cur - 1)), Yui.HINT, 11);
  }
  void blockWood(int i) {
    Map<String, Object> bl = blk(sel); if (bl == null) { flash("Select a block first"); return; }
    if (i >= 0) { String why = YardProfile.cur.matWhy(i); if (why != null) { flash(Timbers.structOf(i).name + ": " + why); return; } }
    pushUndo(snap()); if (i < 0) bl.remove("wood"); else if (Timbers.isMetal(i)) { bl.put("mat", "iron"); bl.put("wood", (double) i); bl.remove("tint"); } else { bl.put("mat", "oak"); bl.put("wood", (double) i); double[] tt = timberTint(i, bl.get("tex") == null ? -1 : (int) n(bl, "tex")); if (tt != null) bl.put("tint", Js.tint(tt)); }
    refresh(true);
  }

  public double thickEdit = Double.NaN; String thSnap, tintSnap;
  String sunSnap;
  /** the sun and the shading strength of the hull (sliders; they only change how the hull is lit, not its shape) */
  void sun(Yui y) {
    y.head("SUN AND SHADING");
    String[] ks = { "lightAz", "lightEl", "lightStr" }; String[] nm = { "Sun direction (deg)", "Sun height (deg)", "Shading strength" }; double[] def = { 9, 51, 1 }, lo = { -180, 10, 0 }, hi = { 180, 88, 3 }, st = { 1, 1, 0.05 }; String[] fm = { "%.0f", "%.0f", "%.2f" };
    for (int i = 0; i < 3; i++) { double cur = n(d, ks[i], def[i]); double v = y.slider("sun" + i, nm[i], cur, lo[i], hi[i], st[i], fm[i]);
      if (y.sliderStarted) sunSnap = snap(); if (y.sliderChanged) { d.put(ks[i], v); }
      if (y.sliderEnded && sunSnap != null) { String sn = snap(); d.put(ks[i], v); pushUndo(sunSnap); sunSnap = null; noGate = true; refresh(true); } }
    y.hint("Higher sun = flatter, lighter hull. Strength 0 = no shading, 1 = normal, 2-3 = strong. The shading follows the cuts and the height of the hull.");
  }
  void thickness(Yui y) {
    y.head("HULL THICKNESS (whole ship)");
    double cur = n(d, "thick", 1); if (!(cur >= 0.5 && cur <= 2.5)) cur = 1;
    double tmx = YardProfile.cur.hullThickMax(); double v = Math.min(tmx, y.slider("thick", null, Math.round(cur * 10), 5, 25, 1, "%.0f") / 10);
    if (tmx < 2.5) y.hint(String.format(Locale.ROOT, "The shipwrights here can plank a hull up to x%.1f thick%s", tmx, YardProfile.cur.wrightTitle.isEmpty() ? "" : " (" + YardProfile.cur.wrightTitle + ")"));
    if (y.sliderStarted) thSnap = snap();
    if (y.sliderChanged) { d.put("thick", v); }
    if (y.sliderEnded && thSnap != null) { String sn = snap(); d.put("thick", v); pushUndo(thSnap.equals(sn) ? thSnap : thSnap); thSnap = null; noGate = true; refresh(true); }
    y.label("thickness " + String.format("%.1f", v) + "x", Yui.TITLE);
    double ws = n(d, "wallShape", 0.4); if (!(ws >= 0 && ws <= 1)) ws = 0.4; double wv = y.slider("wallShape", null, Math.round(ws * 100), 0, 100, 1, "%.0f") / 100;
    if (y.sliderStarted && thSnap == null) thSnap = snap();
    if (y.sliderChanged) { d.put("wallShape", wv); }
    if (y.sliderEnded && thSnap != null) { String sn = snap(); d.put("wallShape", wv); pushUndo(thSnap); thSnap = null; noGate = true; refresh(true); }
    y.label("solid wood fill at the keel " + Math.round(wv * 100) + "%", Yui.TITLE);
    y.hint("The cutaway shows the hull as a solid wood wall inside its outline. The thickness slider above sets how thick it is; this one makes it thicker toward the keel (0 = the same all the way down).");
    sun(y);
    y.hint("Thicker planking: stronger hull (smaller holes, shots go through less), but heavier and dearer, so the ship rides lower. Thin hulls are light but a big ball can break them in half.");
  }

  // ---- draw depth (z): a number on every part; higher = drawn later = in front
  String depthTxt = "", depthFor = "";
  void depthRow(Yui y, Map<String, Object> t, int def, String what) {
    y.head("DRAW DEPTH z (higher = in front)");
    if (t == null) { y.hint("Select a " + what + " first."); return; }
    int cur = t.get("d") != null ? (int) n(t, "d") : def; String key = what + System.identityHashCode(t);
    if (!Yui.focusIs("depth_z") || !key.equals(depthFor)) { depthTxt = String.valueOf(cur); depthFor = key; }
    depthTxt = y.field("depth_z", depthTxt, 5);
    if (y.fieldEnded) { try { setDepth(t, Integer.parseInt(depthTxt.trim())); } catch (NumberFormatException e) { flash("Type a whole number, like 5 or -2"); } }
    int g = y.grid(new String[] { "- 1", "+ 1", "Default (" + def + ")" }, 3, -1);
    if (g == 0) setDepth(t, cur - 1); if (g == 1) setDepth(t, cur + 1);
    if (g == 2) { pushUndo(snap()); t.remove("d"); if (what.equals("paint block")) t.remove("z"); refresh(true); depthFor = ""; }
    y.hint("Defaults: hull and structures 0, bands 0, paint -1 (behind) or 1 (front), balustrades 3, windows 4. Same number: hull, bands, paint, balustrades, windows in that order. Cannons and masts stay on top.");
  }
  public void depthRowTest(Map<String, Object> t, int v) { setDepth(t, v); }
  void setDepth(Map<String, Object> t, int v) { v = Math.max(-99, Math.min(99, v)); pushUndo(snap()); t.put("d", (double) v); refresh(true); depthFor = ""; }
  void lookPanel(Yui y) {
    boolean[] ib = { false }; Map<String, Object> t = lookTarget(ib);
    if (t == null) { y.hint("Select something (a block, a band or a paint block) to see its look: wood, colour, draw depth."); return; }
    y.title("Look (selected block / band / paint)");
    depthRow(y, t, tool.equals("paint") ? (t != null && n(t, "z", 1) == 0 ? -1 : 1) : 0, tool.equals("paint") ? "paint block" : tool.equals("bands") ? "band" : "block");
    if (y.btn("Wood texture: next")) cycleTex(1); if (y.btn("Wood texture: previous")) cycleTex(-1);
    if (y.btn("Plank layout: random / evenly cut / continuing")) cycleLayout(); if (y.btn("Plank direction: horizontal / vertical")) cycleDir();
    double[] tint = t != null && t.get("tint") != null ? Js.pt3(t.get("tint")) : null;
    y.swatch(tint, tint != null ? "tint " + hex2(tint) : "tint: none (natural)");
    double[] cur = tint != null ? tint.clone() : new double[] { 255, 255, 255 }; String[] nm = { "R", "G", "B" };
    for (int c = 0; c < 3; c++) {
      double nv = y.slider("tint" + c, nm[c], cur[c], 0, 255, 1, "%.0f");
      if (t != null && y.sliderStarted) tintSnap = snap();
      if (t != null && y.sliderChanged) { cur[c] = nv; t.put("tint", Js.tint(cur)); }
      if (t != null && y.sliderEnded && tintSnap != null) { Object keep = t.get("tint"); String after = snap(); pushUndo(tintSnap); tintSnap = null; refresh(true); }
    }
    if (y.btn("Reset tint")) { if (t == null) { flash("Select a block or a band first"); } else { pushUndo(snap()); t.remove("tint"); refresh(true); } }
  }

  /** the panel of the active tool */
  void toolPanel(Yui y) {
    boolean multiBar = (multiOn || tool.equals("multi")) && !tool.equals("view") && multiSelCount() > 0;
    if (multiBar) { multiPanel(y); return; }
    if (multiOn && !tool.equals("multi") && !tool.equals("view")) { y.title("Multi-select is ON"); y.hint("Mouse selects / moves groups in this tool too. Drag a box or click things to select them, then change their settings here: the change goes to every selected thing of that kind. Press M or the button to go back to normal editing."); multiButtons(y); return; }
    toolBody(y);
  }
  /** how many things the multi-selection holds (the multi-select code is in YardMulti) */
  int multiSelCount() { return 0; }
  void multiPanel(Yui y) {}
  void toolBody(Yui y) {
    switch (tool) {
      case "measure": { y.title("Measure"); y.hint("Click two points on the ship. The ruler shows metres (and cm). Click again to start a new one."); y.sep();
        if (mA != null && mB != null) { double dx = mB[0] - mA[0], dy = mB[1] - mA[1], m = Math.sqrt(dx * dx + dy * dy) / Data.PX_PER_M;
          y.label(String.format("Length: %.2f m  (%.0f cm)", m, m * 100), Yui.TITLE); y.label(String.format("Across: %.2f m   Up/down: %.2f m", Math.abs(dx) / Data.PX_PER_M, Math.abs(dy) / Data.PX_PER_M), Yui.WHITE); }
        else y.label(mA == null ? "Pick the first point." : "Pick the second point.", Yui.WHITE);
        if (mA != null && y.btn("Clear ruler")) { mA = null; mB = null; } break; }
      case "checks": checksPanel(y); break;
      case "slices": slicesPanel(y); break;
      case "view": y.title("View mode"); y.hint("Shows the ship the way it looks at sea: the grid, waterline, gun-segment outlines, battery outlines, selections and handles are all hidden. Nothing is edited in this mode (pan and zoom still work). Pick any other tool to go back to editing."); break;
      case "edit": case "addv": case "delv": layersPanel(y); hullPanel(y); y.sep(); lookPanel(y); break;
      case "struct": structPanel(y); y.sep(); lookPanel(y); break;
      case "paint": paintPanel(y); y.sep(); lookPanel(y); break;
      case "batt": battPanel(y); break;
      case "rail": railPanel(y); break;
      case "beak": beakPanel(y); break;
      case "mount": gunPanel(y); break;
      case "fort": fortHook(y, 0); break;
      case "part": fortHook(y, 1); break;
      case "ends": y.title("Bow and stern"); y.hint("Place the two purple dots: first the BOW, then the STERN (one at each end of the ship). Guns face the bow by default, and in the sandbox the bow points at the enemy. Click a dot to move it, Ctrl+click removes it."); y.label("Bow: " + (d.get("bow") != null ? "set" : "not set") + "   Stern: " + (d.get("stern") != null ? "set" : "not set"), Yui.WHITE); if (y.btn("Clear both markers", Yui.RED, false)) { pushUndo(snap()); d.remove("bow"); d.remove("stern"); refresh(true); }
        y.sep(); endPanel(y); break;
      case "bands": if (item("bands", band) == null) bandIntro(y); else { bandPanel(y); y.sep(); lookPanel(y); } break;
      case "win": winPanel(y); break;
      case "anchor": anchorPanel(y); break;
      case "bell": bellPanel(y); break;
      case "sea": seaPanel(y); break;
      case "multi": y.title("Select multiple"); y.hint("Drag a box on empty water/air to select everything whose anchor is inside it (blocks, cannons, windows, balustrades, paint, masts, ropes).\nShift+click / Shift+box adds. Drag any selected item to move the whole group, spacing kept. D duplicates the group, Del removes it.\nA move stops where it would overlap or leave something floating."); multiButtons(y); break;
      default: rigPanel(y);
    }
  }
  public void multiButtons(Yui y) {}
  public void rigPanel(Yui y) { y.title("Rigging"); y.hint("This tool is not available yet in this build."); }

  /** every cut (each deck plan, each hull slice, your own cuts) as a layer, like an image editor: the one picked is worked on, the rest fade, the one above shows faint over it. They sit under the bow and stern views */
  void layersPanel(Yui y) {
    if (!SHOW_END_VIEWS || fort != null) return; List<Plans.Sl> sl = Plans.slices(this); if (sl.isEmpty()) return;
    y.head("LAYERS (the cuts)");
    for (Plans.Sl s : sl) { boolean on = Plans.ACTIVE == s.box; if (y.btn(s.name + "  (y " + Math.round(s.y) + ")", Yui.BTN, on)) { if (on) Plans.ACTIVE = -1; else Plans.focus(this, s); } }
    if (Plans.ACTIVE >= 0 && y.btn("Show all layers alike")) Plans.ACTIVE = -1;
    y.hint("Pick a layer to work on: the others fade and the layer above shows faint over it. Clicking a plan box picks it too.");
  }
  void hullPanel(Yui y) {
    y.title("Hull blocks");
    y.hint("Edit: drag white dots to reshape, orange squares to stretch, the middle to move.\n+ / - Vertex: click an edge / a corner.");
    y.head("ADD BLOCK");
    String[] ks = (fort != null ? YardFort.PRESETS : PRESETS).keySet().toArray(new String[0]); int g = y.grid(ks, 2, -1); if (g >= 0) addPreset(ks[g]);
    if (blk(sel) == null) { if (fort == null) thickness(y); y.hint("Click a block to see its own settings (material, timber, look)."); return; }
    y.head("MATERIAL (of the selected block)"); matButtons(y, true);
    timberPick(y, "TIMBER (selected block)", "tmb_hull");
    if (y.btn("Delete block (Del)", Yui.RED, false)) deleteSelected();
  }
  void structPanel(Yui y) {
    y.title("Structures");
    y.hint("Pick a shape, then click near the hull: it is placed against it (touching, never inside), as close to the click as it fits. It has weight like any hull block. Click a structure to select it; the Edit tool reshapes it.");
    String[] ks = STRUCTS.keySet().toArray(new String[0]); int on = Arrays.asList(ks).indexOf(spreset); int g = y.grid(ks, 2, on); if (g >= 0) { spreset = ks[g]; setTool("struct"); }
    if (blk(sel) == null) { y.head("MATERIAL (new structures)"); matButtons(y, true); y.hint("Click a structure to see its own settings."); return; }
    y.head("MATERIAL (new structure / selected)"); matButtons(y, true);
    timberPick(y, "TIMBER (selected structure)", "tmb_struct");
    if (y.btn("Edit this structure (Edit tool)")) { if (sel < 0) flash("Click a structure first"); else setTool("edit"); }
    if (y.btn("Delete structure (Del)", Yui.RED, false)) deleteSelected();
  }
  void withPaint(Op fn) { Map<String, Object> p = item("paint", psel); if (p == null) { flash("Click a paint block first"); return; } pushUndo(snap()); fn.run(p, d); refresh(true); }
  void paintPanel(Yui y) {
    y.title("Paint blocks");
    y.hint("Weightless decoration, drawn over the hull AND over structures. Paint blocks can be stacked on each other (Raise / Lower sets the order). Click empty space to add one (it copies the look of the selected one); Shift+click adds a new one right on top of existing ones. Drag white dots / orange squares / the middle like a hull block, but it may overlap anything. It follows the ship and disappears with the block it sits on.");
    String[] pm = { "Edit", "+ Vertex", "- Vertex" }; String[] pk = { "edit", "addv", "delv" }; int g = y.grid(pm, 3, Arrays.asList(pk).indexOf(pmode)); if (g >= 0) pmode = pk[g];
    y.head("NEW SHAPE"); String[] sk = PAINT_SHAPES.keySet().toArray(new String[0]); g = y.grid(sk, 2, Arrays.asList(sk).indexOf(ppreset)); if (g >= 0) ppreset = sk[g];
    if (y.btn("Next click makes a WATERLINE: " + (pwl ? "ON" : "off"), Yui.BTN, pwl)) pwl = !pwl;
    y.hint("WATERLINE: a click on the hull draws a line across it at that height and paints EVERYTHING below the line down to the keel (a copper or white bottom). Drag the line's vertices to follow a curved or stepped waterline, and use + Vertex to add more points on it. Pick a plain colour or a texture below like for any paint block.");
    if (item("paint", psel) == null && !(band >= 0 && band < td.bands.size())) { y.hint("Click a paint block to see its settings (layer, stack, colour, follow a band)."); return; }
    y.head("PAINT THAT FOLLOWS A SIDE BAND");
    y.hint("Colours the hull from a side band's edge up (or down) to the edge of the hull, bending with the band, so a painted stripe never overlaps the gun-port band. Select a side band in the Side bands tool first. Thickness 'to the hull edge' is only limited by the ship.");
    if (band >= 0 && band < td.bands.size()) {
      for (int sd = -1; sd <= 1; sd += 2) if (y.btn(sd < 0 ? "New paint ABOVE band " + band : "New paint BELOW band " + band, Yui.BLUE2, false)) {
        if (count("paint") >= MAX_PAINT) { flash("Paint block limit reached (" + MAX_PAINT + ")"); } else { pushUndo(snap()); Map<String, Object> pv = item("paint", psel); LinkedHashMap<String, Object> nb = new LinkedHashMap<>();
          nb.put("pts", ptsList(new double[][] { { 0, 0 }, { 1, 0 }, { 1, 1 } })); nb.put("mat", pv != null && pv.get("mat") != null ? pv.get("mat") : mat); nb.put("tex", pv != null && pv.get("tex") != null ? pv.get("tex") : (Object) (-1.0)); nb.put("z", 1.0);
          nb.put("fb", (double) band); nb.put("fs", (double) sd); if (pv != null && pv.get("tint") != null) nb.put("tint", Js.clone(pv.get("tint"))); list("paint").add(nb); psel = list("paint").size() - 1; refresh(true); } }
    } else y.hint("(no side band selected)");
    { Map<String, Object> q = item("paint", psel);
      if (q != null && q.get("fb") != null) {
        y.label("Follows band " + (int) n(q, "fb", 0) + ", " + (n(q, "fs", -1) > 0 ? "BELOW it" : "ABOVE it") + "; gap " + String.format("%.0f", n(q, "fo", 0)) + "; " + (n(q, "fh", 0) > 0 ? "thickness " + (int) n(q, "fh", 0) : "to the hull edge"), Yui.WHITE);
        if (y.btn("Other side of the band")) withPaint((r, dd) -> r.put("fs", n(r, "fs", -1) > 0 ? -1.0 : 1.0));
        if (y.btn("Gap from the band: wider")) withPaint((r, dd) -> r.put("fo", Math.min(60, n(r, "fo", 0) + 1)));
        if (y.btn("Gap from the band: narrower")) withPaint((r, dd) -> r.put("fo", Math.max(-30, n(r, "fo", 0) - 1)));
        if (y.btn("Thicker (stripe)")) withPaint((r, dd) -> r.put("fh", Math.min(400, (n(r, "fh", 0) <= 0 ? 4 : n(r, "fh", 0) + 2))));
        if (y.btn("Thinner")) withPaint((r, dd) -> { double h = n(r, "fh", 0) - 2; if (h < 2) r.remove("fh"); else r.put("fh", h); });
        if (y.btn("Fill all the way to the hull edge")) withPaint((r, dd) -> r.remove("fh"));
        if (y.btn("Let go (make it an ordinary paint block)")) { final double[][] cur = psel < td.paint.size() ? Geo.copy(td.paint.get(psel).pts) : null; withPaint((r, dd) -> { r.remove("fb"); r.remove("fs"); r.remove("fo"); r.remove("fh"); if (cur != null) r.put("pts", ptsList(cur)); }); }
      } }
    y.head("SELECTED PAINT BLOCK");
    Map<String, Object> p = item("paint", psel);
    if (y.btn(p != null && n(p, "z", 1) == 0 ? "Layer: BEHIND the hull (click to flip)" : "Layer: in front of the hull (click to flip)")) withPaint((q, dd) -> { q.put("z", n(q, "z", 1) == 0 ? 1.0 : 0.0); q.remove("d"); });
    if (y.btn("Duplicate (slightly offset)")) duplicateSelected();
    if (y.btn("Stack: raise one step")) withPaint((q, dd) -> { List<Object> l = list("paint"); int i = psel; if (i < l.size() - 1) { l.remove(i); l.add(i + 1, q); psel = i + 1; } });
    if (y.btn("Stack: lower one step")) withPaint((q, dd) -> { List<Object> l = list("paint"); int i = psel; if (i > 0) { l.remove(i); l.add(i - 1, q); psel = i - 1; } });
    y.head("PLAIN COLOUR (when no wood texture)");
    String pmat = p != null ? s(p, "mat", "oak") : mat;
    for (String k : matList()) if (y.btn(MATS.get(k).name, Yui.BTN, k.equals(pmat))) { mat = k; if (p != null) { pushUndo(snap()); p.put("mat", k); refresh(true); } }
    if (y.btn("Delete paint block (Del)", Yui.RED, false)) deleteSelected();
  }
  /** what the bands tool shows while no band is selected: only what a NEW band needs */
  void bandIntro(Yui y) {
    y.title("Side + decoration bands");
    y.hint("Click the hull to put a new band. Click a band to select it: its settings (colour, gun ports, trim, curve, ends...) appear here only then.");
    y.head("NEW BAND");
    if (y.btn("New bands: " + KIND_NAMES[bkind])) bkind = (bkind + 1) % 5;
  }
  void battPanel(Yui y) {
    y.title("Batteries (ammo stores)");
    y.hint("Click inside the hull (or a structure) to put a battery. Drag its sides or corners to extend it, drag the inside to move it, Ctrl+click or Delete removes it.\nThe yellow outline is only visible here in the shipyard. The bigger the batteries (and the structures: sterncastle, galleries...), the more ammunition the ship carries.");
    if (item("batts", bsel) == null) { y.hint("Click a battery to resize or remove it."); return; }
    String[] l = { "Battery wider (+10)", "Battery narrower (-10)", "Battery taller (+10)", "Battery shorter (-10)" }; int g = y.grid(l, 2, -1);
    if (g == 0) withBatt(r -> { r.put("x1", n(r, "x1") + 10); if (n(r, "x1") - n(r, "x0") > BATT_MAXSZ) r.put("x1", n(r, "x0") + BATT_MAXSZ); });
    if (g == 1) withBatt(r -> r.put("x1", Math.max(n(r, "x0") + BATT_MINSZ, n(r, "x1") - 10)));
    if (g == 2) withBatt(r -> { r.put("y0", n(r, "y0") - 10); if (n(r, "y1") - n(r, "y0") > BATT_MAXSZ) r.put("y0", n(r, "y1") - BATT_MAXSZ); });
    if (g == 3) withBatt(r -> r.put("y0", Math.min(n(r, "y1") - BATT_MINSZ, n(r, "y0") + 10)));
    if (y.btn("Remove battery", Yui.RED, false)) { if (bsel < 0 || item("batts", bsel) == null) flash("Select a battery first (click it)"); else { pushUndo(snap()); list("batts").remove(bsel); bsel = -1; refresh(true); } }
  }
  public int endSel;           // 0 bow, 1 stern
  /** the bow / stern views: cross-section controls */
  void endPanel(Yui y) {
    y.head("END VIEWS (cross-section)"); y.hint("Open the BOW or STERN view (buttons below the zoom row). Drag the white hull points to shape the cross-section, click the outline to add a point, Ctrl+click a point to remove it. Drag a mast or a deck cannon sideways to set its depth (z). Shift = free (no grid snap).");
    int sg = y.grid(new String[] { "Edit BOW", "Edit STERN" }, 2, endSel); if (sg >= 0) endSel = sg; boolean st = endSel == 1; boolean has = hullBox() != null;
    if (!has) { y.label("Draw a hull in the side view first.", Yui.WHITE); return; }
    boolean asym = endAsym(st);
    if (y.btn(asym ? "Two sides: LOPSIDED (click for mirrored)" : "Two sides: MIRRORED (click to split)", asym ? Yui.BLUE2 : Yui.GREEN, false)) { pushUndo(snap()); setEndSym(st, asym); refresh(true); }
    int g = y.grid(new String[] { "Wider +10%", "Narrower -10%", "Reset this end", "Copy to other end" }, 2, -1);
    if (g == 0) { pushUndo(snap()); scaleEnd(st, 1.1); refresh(true); } if (g == 1) { pushUndo(snap()); scaleEnd(st, 0.9); refresh(true); }
    if (g == 2) { pushUndo(snap()); resetEnd(st); refresh(true); } if (g == 3) { pushUndo(snap()); copyEnd(st); refresh(true); }
    y.head("SHAPE ALONG THE SHIP");
    y.hint("The end view is lofted from your side hull: the white points set the widest section, these set how it narrows toward the ends.");
    double bt = sectNum("bowTip", 0.12), stp = sectNum("sternTip", 0.85), fn = sectNum("fine", 0.32);
    double nb = y.slider("etb", "Bow tip width", bt, 0.02, 1, 0.01, "%.2f"), ns = y.slider("ets", "Stern tip width", stp, 0.02, 1, 0.01, "%.2f"), nf = y.slider("etf", "Taper length", fn, 0.1, 0.8, 0.01, "%.2f");
    if (nb != bt || ns != stp || nf != fn) { if (y.sliderStarted) pushUndo(snap()); setSectNum("bowTip", nb); setSectNum("sternTip", ns); setSectNum("fine", nf); } if (y.sliderEnded) refresh(true);
    y.head("PLAN VIEWS (decks)");
    { int need = Plans.needed(this), cnt = Plans.extraCount(this); double hpx = Plans.heightPx(this); StringBuilder zs = new StringBuilder(); int zi = 0;
      for (double[] rg : Plans.regions(this)) { zi++; int k = Plans.need(rg); zs.append("\n").append(rg[3] == 0 ? "Hold" : rg[3] == 1 ? "Between decks" : rg[3] == 3 ? "Castle storey" : rg[3] == 4 ? "Above the castle floors" : "Above the weather deck").append(" ").append(Math.round((rg[1] - rg[0]) / Data.PX_PER_M * 10) / 10.0).append(" m (up to ").append(Math.round(rg[2] / Data.PX_PER_M * 10) / 10.0).append(" m): ").append(k == 0 ? "ok" : k + " cutouts needed"); }
      y.hint("Every deck has a top-down plan under the bow and stern views: drag its points to shape the deck, click the outline to add one, Ctrl+click removes one. Where the hull is taller than its decks account for, you must cut it with empty-hull slices (at least 2 for each such stretch)." + zs);
      if (y.btn(Plans.custom(this) ? "CUSTOM CUTS: ON (drag the green lines)" : "CUSTOM CUTS: off", Plans.custom(this) ? Yui.GREEN : Yui.BLUE2, false)) { pushUndo(snap()); d.put("planCustom", Boolean.valueOf(!Plans.custom(this))); refresh(true); }
      if (Plans.custom(this)) { y.hint("Add as many cuts as you need, for example to model a sterncastle in more detail. Each cut shows as a bright green line across the hull in the side view: drag it up or down to place it, Ctrl+click removes it. Its plan appears under the end views."); if (y.btn("+ Add a cut line", Yui.BLUE2, false)) Plans.addCut(this); y.label("Your cuts: " + count("cuts"), Yui.WHITE); }
      if (need > 0) { y.label("Empty-hull slices: " + cnt + "  (at least " + need + ")", Yui.WHITE); int pg = y.grid(new String[] { "- fewer", "+ more" }, 2, -1); if (pg >= 0) { pushUndo(snap()); d.put("planAdd", Double.valueOf(Math.max(0, Math.min(Plans.MAX_EXTRA - need, Plans.extraAdd(this) + (pg == 1 ? 1 : -1))))); refresh(true); } } }
    y.head("FACE");
    y.hint("Castles (cyan dots) and balustrades (green dots) show end-on: drag a dot to set their width across the beam, Ctrl+click it to go back to automatic. With the Cannons tool selected, click the end face to place a bow / stern chaser. Pink rectangles are paint on the face (drag, drag a corner, Ctrl+click removes).");
    if (y.btn("Add face paint (" + mat + ")", Yui.BLUE2, false)) { double[] bb = hullBox(); double hh = endHalf(st, false, bb[2] + (bb[3] - bb[2]) * 0.4) * 0.6, yc = bb[2] + (bb[3] - bb[2]) * 0.4; pushUndo(snap()); LinkedHashMap<String, Object> q = new LinkedHashMap<>(); q.put("e", st ? 1.0 : 0.0); q.put("x0", Math.round(-hh)); q.put("x1", Math.round(hh)); q.put("y0", Math.round(yc - 12)); q.put("y1", Math.round(yc + 12)); q.put("mat", mat); list("endPaint").add(q); refresh(true); }
    if (y.btn("Widths back to automatic", Yui.BLUE2, false)) { pushUndo(snap()); for (String k : new String[] { "blocks", "rails" }) for (int i = 0; i < count(k); i++) { Map<String, Object> m = item(k, i); if (m != null) m.remove("zw"); } refresh(true); }
    List<Object> r = endProfile(st, false, false); double[] bx = hullBox(); double top = r.isEmpty() ? 0 : Js.pt(r.get(0))[1]; double wmax = 0; for (Object o : r) wmax = Math.max(wmax, Js.pt(o)[0]);
    y.label((st ? "Stern" : "Bow") + ": beam " + Math.round(wmax * 2) + ", " + r.size() + " points" + (bx != null ? ", hull height " + Math.round(bx[3] - bx[2]) : ""), Yui.WHITE);
  }
  // ---- the beakhead builder
  String[] bkLab = { "bow x", "bow y" };
  double[] bkRow(Yui y, String id, String[] lab, double[] val) {
    String[] ids = new String[lab.length], tx = new String[lab.length]; for (int i = 0; i < lab.length; i++) { ids[i] = "bk_" + id + i; if (!Yui.focusIs(ids[i])) numTxt.put(ids[i], IntGui.f(val[i])); tx[i] = numTxt.get(ids[i]); }
    String[] r = y.fields(ids, lab, tx, 8); for (int i = 0; i < r.length; i++) numTxt.put(ids[i], r[i]);
    if (y.fieldEnded && y.fieldIdx >= 0) { try { return new double[] { y.fieldIdx, Double.parseDouble(r[y.fieldIdx].trim().replace(',', '.')) }; } catch (NumberFormatException e) { flash("Type a number"); } } return null;
  }
  static final int[] BK_TEX = { -2, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 33, 36 };
  void bkPut(Runnable r) { String before = snap(); r.run(); Beak.build(d); pushUndo(before); refresh(true); }
  /** the look of one group of beakhead parts: texture (cycle) and paint colour (R, G, B sliders), or back to the era default */
  void bkLook(Yui y, String g, String title) {
    Map<String, Object> q = Beak.p(d); y.head(title); int cur = q.get("t_" + g) != null ? (int) n(q, "t_" + g) : -2; int ix = 0; for (int i = 0; i < BK_TEX.length; i++) if (BK_TEX[i] == cur) ix = i;
    String nm = cur == -2 ? "era default" : cur < cp.draw.Art.WOOD.size() ? cp.draw.Art.wood(cur).name : "?";
    int k = y.grid(new String[] { "< texture", "texture >", "era default" }, 3, -1); y.label("Texture: " + nm, Yui.HINT);
    if (k == 0 || k == 1) { int nx = BK_TEX[(ix + (k == 0 ? BK_TEX.length - 1 : 1)) % BK_TEX.length]; bkPut(() -> { if (nx == -2) q.remove("t_" + g); else q.put("t_" + g, (double) nx); }); }
    if (k == 2) bkPut(() -> { q.remove("t_" + g); q.remove("c_" + g); });
    double[] c0 = q.get("c_" + g) != null ? Beak.pts1(q.get("c_" + g)) : null; double[] cur3 = c0 != null && c0.length >= 3 ? c0.clone() : new double[] { 255, 255, 255 };
    y.swatch(c0 != null && c0.length >= 3 ? c0 : null, c0 != null && c0.length >= 3 ? "paint colour" : "paint colour: none (natural texture)");
    String[] cn = { "R", "G", "B" };
    for (int c = 0; c < 3; c++) { double nv = y.slider("bkc_" + g + c, cn[c], cur3[c], 0, 255, 1, "%.0f");
      if (y.sliderStarted) bkSnap = snap();
      if (y.sliderChanged) { cur3[c] = nv; java.util.List<Object> t = new java.util.ArrayList<>(); for (double v : cur3) t.add((double) Math.round(v)); q.put("c_" + g, t); Beak.build(d); infoKey = ""; }
      if (y.sliderEnded && bkSnap != null) { pushUndo(bkSnap); bkSnap = null; refresh(true); } }
    int sw = y.swatches(HEXES, 4, -1); if (sw >= 0) { double[] cc = hexRgb(new String[] { "#a0703c", "#5a3c22", "#e8dcc0", "#8a2f26", "#c9a24a", "#2f4f7a", "#2f6a46", "#202020" }[sw]); bkPut(() -> { java.util.List<Object> t = new java.util.ArrayList<>(); for (double v : cc) t.add(v); q.put("c_" + g, t); }); }
  }
  String bkSnap = null, railSnap = null;
  void bkSet(String key, double v) { String before = snap(); Beak.p(d).put(key, v); Beak.build(d); pushUndo(before); refresh(true); }
  void beakPanel(Yui y) {
    y.title("Beakhead");
    if (!Beak.has(d)) {
      y.hint("The beakhead: the knee of the head, the head rails, the bulkhead and the round bowsprit, built from a few numbers.");
      for (int k = 0; k < 3; k++) if (y.btn("BUILD: " + Beak.STYLES[k], Yui.GREEN, false)) { String before = snap(); Beak.make(d); Beak.style(d, k); pushUndo(before); refresh(true); }
      return; }
    y.head("PAINT OF THE ERA"); for (int k = 0; k < 3; k++) if (y.btn(Beak.SCHEMES[k], Yui.BTN, (int) n(Beak.p(d), "scheme") == k)) bkSet("scheme", k);
    bkLook(y, "body", "BODY (wedge, posts, band)"); bkLook(y, "gilt", "GILDED (balusters, rails)"); bkLook(y, "spar", "BOWSPRIT");
    y.head("HISTORICAL STYLE"); for (int k = 0; k < 3; k++) if (y.btn(Beak.STYLES[k], Yui.BTN, (int) n(Beak.p(d), "style") == k && Beak.p(d).containsKey("style"))) { String before = snap(); Beak.style(d, k); pushUndo(before); refresh(true); }
    Map<String, Object> q = Beak.p(d); y.hint("Drag the three rings on the ship, or type numbers. Everything rebuilds at once.", Yui.HINT, 10.5);
    y.head("WHERE IT JOINS THE BOW"); double[] r = bkRow(y, "a", new String[] { "x", "y" }, new double[] { n(q, "ax"), n(q, "ay") }); if (r != null) bkSet(r[0] == 0 ? "ax" : "ay", Math.round(r[1]));
    if (y.btn("Move to the front of the hull")) { String before = snap(); double s = Beak.sgn(d); double[] bw = Beak.bowPoint(d, s); q.put("ax", bw[0]); q.put("ay", bw[1]); Beak.build(d); pushUndo(before); refresh(true); }
    y.head("THE HEAD"); r = bkRow(y, "b", new String[] { "length", "rise" }, new double[] { n(q, "len"), n(q, "rise") }); if (r != null) bkSet(r[0] == 0 ? "len" : "rise", Math.round(r[1]));
    r = bkRow(y, "c", new String[] { "knee thick", "knee drop" }, new double[] { n(q, "kneeT"), n(q, "kneeDrop") }); if (r != null) bkSet(r[0] == 0 ? "kneeT" : "kneeDrop", Math.round(r[1]));
    double cv = y.slider("bk_curve", "curve", n(q, "curve", 0.5), 0, 1, 0.05, "%.2f"); if (y.sliderStarted) numTxt.put("bk_before", snap()); if (y.sliderChanged) { q.put("curve", cv); Beak.build(d); infoKey = ""; } if (y.sliderEnded) { String b = numTxt.get("bk_before"); if (b != null && !b.equals(snap())) pushUndo(b); refresh(true); }
    y.head("HEAD RAILS"); int g = y.grid(new String[] { "- rail", "+ rail" }, 2, -1); if (g == 0) bkSet("rails", Math.max(0, n(q, "rails", 2) - 1)); if (g == 1) bkSet("rails", Math.min(3, n(q, "rails", 2) + 1));
    y.label((int) n(q, "rails", 2) + " rails", Yui.HEAD); r = bkRow(y, "d", new String[] { "rail thick", "bulkhead h" }, new double[] { n(q, "railT"), n(q, "bh") }); if (r != null) bkSet(r[0] == 0 ? "railT" : "bh", Math.round(r[1]));
    g = y.grid(new String[] { "- timber", "+ timber" }, 2, -1); if (g == 0) bkSet("timbers", Math.max(0, n(q, "timbers", 4) - 1)); if (g == 1) bkSet("timbers", Math.min(8, n(q, "timbers", 4) + 1)); y.label((int) n(q, "timbers", 4) + " head timbers", Yui.HEAD);
    String[][] tg = { { "bulk", "Bulkhead" }, { "cheeks", "Cheeks" }, { "grate", "Grating" }, { "seat", "Figure seat" } };
    for (int i = 0; i < tg.length; i += 2) { int gg = y.grid(new String[] { tg[i][1] + (b(q, tg[i][0]) ? ": ON" : ": off"), tg[i + 1][1] + (b(q, tg[i + 1][0]) ? ": ON" : ": off") }, 2, -1); if (gg >= 0) { String key = tg[i + gg][0]; String before = snap(); q.put(key, !b(q, key)); Beak.build(d); pushUndo(before); refresh(true); } }
    y.head("BOWSPRIT"); if (y.btn(b(q, "sprit") ? "Bowsprit: ON" : "Bowsprit: off", Yui.BTN, b(q, "sprit"))) { String before = snap(); q.put("sprit", !b(q, "sprit")); Beak.build(d); pushUndo(before); refresh(true); }
    if (b(q, "sprit")) { r = bkRow(y, "e", new String[] { "angle", "length" }, new double[] { n(q, "sang"), n(q, "slen") }); if (r != null) bkSet(r[0] == 0 ? "sang" : "slen", Math.round(Math.max(r[0] == 0 ? 5 : 40, Math.min(r[0] == 0 ? 60 : 2000, r[1]))));
      r = bkRow(y, "f", new String[] { "thick", "heel back" }, new double[] { n(q, "sT"), n(q, "sheel") }); if (r != null) bkSet(r[0] == 0 ? "sT" : "sheel", Math.round(r[1])); }
    y.sep(); if (y.btn("Remove the beakhead", Yui.RED, false)) { String before = snap(); Beak.remove(d); pushUndo(before); refresh(true); }
  }
  void railPanel(Yui y) {
    y.title("Balustrades");
    y.hint("Click a deck or sterncastle top and drag along it: pillars stand on the surface. Drag a rail's end ring to resize, drag its body to move, Ctrl+click removes, Shift+click adds to a multi-selection. No weight.");
    Map<String, Object> r = item("rails", rsel); Map<String, Object> t = r != null ? r : rdef; int mode = (int) n(t, "mode", 0);
    if (r == null) { y.hint("Click a balustrade to see its style, colour and draw depth."); return; }
    y.head("STYLE (selected rail)");
    String[] mn = { "Mode: BOTH END POSTS TALLER", "Mode: ALL PILLARS THE SAME", "Mode: ONLY THE STERN POST TALLER", "Mode: ONLY THE BOW POST TALLER" };
    if (y.btn(mn[mode])) withRail((q, dd) -> { int m = (int) n(q, "mode", 0); q.put("mode", (double) (m == 0 ? 2 : m == 2 ? 3 : m == 3 ? 1 : 0)); });
    String[] l = { "Pillars shorter", "Pillars taller", "Tighter spacing", "Wider spacing", "Stern post shorter", "Stern post taller" }; int g = y.grid(l, 2, -1);
    if (g == 0) withRail((q, dd) -> q.put("h", clamp(n(q, "h", 14) - 2, 6, 60))); if (g == 1) withRail((q, dd) -> q.put("h", clamp(n(q, "h", 14) + 2, 6, 60)));
    if (g == 2) withRail((q, dd) -> q.put("sp", clamp(n(q, "sp", 9) - 1, 4, 40))); if (g == 3) withRail((q, dd) -> q.put("sp", clamp(n(q, "sp", 9) + 1, 4, 40)));
    if (g == 4) withRail((q, dd) -> q.put("eh", clamp(n(q, "eh", 10) - 2, 0, MAX_POST_EH))); if (g == 5) withRail((q, dd) -> q.put("eh", clamp(n(q, "eh", 10) + 2, 0, MAX_POST_EH)));
    if (y.btn(Js.b(t, "lk0") ? "Stern post: LINKED to higher balustrade (click to unlink)" : "Stern post: link to higher balustrade")) toggleLink(true);
    if (y.btn(Js.b(t, "lk1") ? "Bow post: LINKED to higher balustrade (click to unlink)" : "Bow post: link to higher balustrade")) toggleLink(false);
    g = y.grid(new String[] { "Bow post shorter", "Bow post taller" }, 2, -1);
    if (g == 0) withRail((q, dd) -> q.put("eh2", clamp((q.get("eh2") != null ? n(q, "eh2") : n(q, "eh", 10)) - 2, 0, MAX_POST_EH)));
    if (g == 1) withRail((q, dd) -> q.put("eh2", clamp((q.get("eh2") != null ? n(q, "eh2") : n(q, "eh", 10)) + 2, 0, MAX_POST_EH)));
    y.head("COLOUR"); String col = s(t, "col", "#a0703c"); double[] rc = hexRgb(col); y.swatch(rc, null); String[] rn = { "R", "G", "B" };
    for (int c = 0; c < 3; c++) { double nv = y.slider("railc" + c, rn[c], rc[c], 0, 255, 1, "%.0f");
      if (y.sliderStarted) railSnap = snap();
      if (y.sliderChanged) { double[] z = rc.clone(); z[c] = nv; t.put("col", hex2(z)); }
      if (y.sliderEnded && railSnap != null) { pushUndo(railSnap); railSnap = null; refresh(true); } }
    int sw = y.swatches(HEXES, 4, -1); if (sw >= 0) applyHex(new String[] { "#a0703c", "#5a3c22", "#e8dcc0", "#8a2f26", "#c9a24a", "#2f4f7a", "#2f6a46", "#202020" }[sw]);
    depthRow(y, t, 3, "balustrade");
    if (y.btn("Delete balustrade (Del)", Yui.RED, false)) deleteSelected();
  }
  void applyHex(String hx) { String c = normHex(hx); if (c == null) { flash("Use a hex colour like #a0703c"); return; } rdefHex = c; withRail((q, dd) -> q.put("col", c)); }
  void toggleLink(boolean stern) {
    Map<String, Object> r = item("rails", rsel); if (r == null) { flash("Select a balustrade first (Balustrade tool)"); return; }
    pushUndo(snap()); String k = stern ? "lk0" : "lk1"; boolean on = !Js.b(r, k); if (on) r.put(k, true); else r.remove(k); refresh(true);
    List<Object> rb = Sea.railsBuild(d); boolean linked = false; if (rsel < rb.size()) for (Object p : L(O(rb.get(rsel)).get("pillars"))) if (O(p).get("link") != null) linked = true;
    if (on && !linked) flash("No higher balustrade ends within 40 px of that post: place the lower one's end just before the step, the upper one's end at the step");
    else flash(on ? "Post linked to the higher balustrade (it grows to meet it)" : "Link removed");
  }
  // ---- a row of cannons along a side band
  boolean bandOk(Band bd, double x) { return (!bd.gs || (x >= bd.x0 && x <= bd.x1)) && (!Jx.def(bd.ea) || x >= bd.ea) && (!Jx.def(bd.eb) || x <= bd.eb); }
  /** repeat the selected cannon type along the selected band: every `rowStep` px, skipping any place that is outside the hull or breaks the rules (overlaps) */
  public void fillBand(boolean replace) {
    Map<String, Object> sb = item("bands", band); if (sb == null || band < 0 || band >= td.bands.size()) { flash("Pick a side band first (the < > buttons, or the Side bands tool)"); return; }
    Band bd = td.bands.get(band); if (Jx.tr(bd.dc)) { flash("That is a decoration band: pick a side band or a gun segment"); return; }
    Cannon t = CANNONS[gun]; if (t == null) return; if (t.sideSet && !t.side) { flash(t.name + " is too big for a gun port: it goes on the deck"); return; }
    double[] sp = bandSpan(sb); if (sp == null) { flash("That band is not inside the hull"); return; }
    String snap = snap(); List<Object> M = list("mounts"); int removed = 0;
    if (replace) for (int i = M.size() - 1; i >= 0; i--) { Map<String, Object> m = O(M.get(i)); if (m.get("band") != null && (int) n(m, "band") == band) { M.remove(i); removed++; } }
    { String gw = YardProfile.cur.gunWhy(gun); if (gw != null) { flash(gw); return; } }
    double half = portSize(t) / 2, step = rowStep(t); int placed = 0, out = 0, rule = 0;
    for (double x = sp[0] + half; x <= sp[1] - half + 1e-6; x += step) {
      double xx = Math.round(x * 2) / 2.0, yy = Bands.yAt(bd, xx);
      if (!inHull(xx, yy) || !inHull(xx - half, Bands.yAt(bd, xx - half)) || !inHull(xx + half, Bands.yAt(bd, xx + half)) || !bandOk(bd, xx)) { out++; continue; }
      if (M.size() >= MAX_MOUNTS) { flash("Cannon limit reached (" + MAX_MOUNTS + ")"); break; }
      LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", xx); nm.put("y", yy); nm.put("type", (double) gun); nm.put("band", (double) band);
      if (!mountCheck(nm).isEmpty()) { rule++; continue; }
      M.add(nm); placed++;
    }
    if (placed == 0 && removed == 0) { d = O(Js.parse(snap)); flash("No cannon fits on this band (" + out + " places outside the hull, " + rule + " blocked by other cannons)"); return; }
    pushUndo(snap); refresh(true); flash(placed + " x " + t.name + " placed along the band" + (out > 0 ? ", " + out + " outside the hull skipped" : "") + (rule > 0 ? ", " + rule + " blocked by others" : "") + (removed > 0 ? " (" + removed + " old ones replaced)" : ""));
  }
  public void clearBand() {
    if (band < 0) { flash("Pick a side band first"); return; } String snap = snap(); List<Object> M = list("mounts"); int c = 0;
    for (int i = M.size() - 1; i >= 0; i--) { Map<String, Object> m = O(M.get(i)); if (m.get("band") != null && (int) n(m, "band") == band) { M.remove(i); c++; } }
    if (c == 0) { flash("No cannons on this band"); return; } pushUndo(snap); selMount = -1; refresh(true); flash(c + " cannon(s) removed from the band");
  }
  /** the panel: which band, how far apart, and the buttons that fill it */
  void rowPanel(Yui y) {
    y.head("REPEAT ALONG A SIDE BAND");
    y.hint("Pick a side band (or gun segment), choose the distance, and fill it with the cannon type chosen above. Places outside the hull and places that would overlap are skipped.");
    ArrayList<Integer> bl = new ArrayList<>(); for (int i = 0; i < td.bands.size(); i++) if (!Jx.tr(td.bands.get(i).dc)) bl.add(i);
    int pos = bl.indexOf(band); y.label(bl.isEmpty() ? "No side bands yet (add one with the Side bands tool)" : pos < 0 ? "Band: none picked (" + bl.size() + " side bands)" : "Band " + (pos + 1) + " of " + bl.size() + (td.bands.get(band).gs ? " (gun segment)" : ""), Yui.TITLE);
    int g = y.grid(new String[] { "< Previous band", "Next band >" }, 2, -1);
    if (!bl.isEmpty() && g >= 0) { int np = pos < 0 ? (g == 1 ? 0 : bl.size() - 1) : (pos + (g == 1 ? 1 : bl.size() - 1)) % bl.size(); band = bl.get(np); infoKey = ""; }
    Cannon t = CANNONS[gun]; double min = t == null ? 0 : portSize(t) + 2;
    y.label(String.format(Locale.ROOT, "Distance between cannons: %.0f px (centre to centre; tightest %.0f)", min + rowGap, min), Yui.TITLE);
    double nv = y.slider("rowgap", null, rowGap, 0, 80, 1, "+%.0f"); if (y.sliderChanged) rowGap = nv;
    g = y.grid(new String[] { "-1", "+1", "-5", "+5", "Tightest" }, 5, -1); if (g == 0) rowGap = Math.max(0, rowGap - 1); if (g == 1) rowGap = Math.min(200, rowGap + 1); if (g == 2) rowGap = Math.max(0, rowGap - 5); if (g == 3) rowGap = Math.min(200, rowGap + 5); if (g == 4) rowGap = 0;
    if (y.btn("FILL THE BAND with " + (t == null ? "?" : t.name), Yui.GREEN, false)) fillBand(false);
    if (y.btn("Replace this band's cannons with a new row", Yui.BLUE2, false)) fillBand(true);
    if (y.btn("Remove all cannons of this band", Yui.RED, false)) clearBand();
  }

  void gunPanel(Yui y) {
    y.title("Cannons");
    y.hint("Click the deck or a band to place the selected type. Click a cannon to select / drag it. Ctrl+click removes. Shift+click adds more things to the selection.");
    y.head("NEW CANNON TYPE");
    y.label("Chosen: " + (CANNONS[gun] != null ? CANNONS[gun].name : "-"), Yui.WHITE);
    if (y.btn("OPEN THE GUN WIKI (choose a gun)", new double[] { 150, 62, 30 }, false)) wikiOn = true;
    if (y.btn("OPEN THE WEAPON WIKI (muskets, pistols, rifles)", new double[] { 150, 62, 30 }, false)) weaponWikiOn = true;
    rowPanel(y); y.sep();
    if (item("mounts", selMount) == null) { y.hint("Click a cannon to see its own settings (type, which way it faces, port tilt)."); return; }
    y.head("SELECTED CANNON");
    if (fort != null) { if (y.btn("New and selected guns face: " + (fortDir > 0 ? "RIGHT >" : "< LEFT"))) { fortDir = -fortDir; Map<String, Object> m = item("mounts", selMount); if (m != null) { pushUndo(snap()); m.put("dir", fortDir); refresh(true); } } }
    if (y.btn("Selected cannon: next type")) {
      Map<String, Object> m = item("mounts", selMount); if (m == null) flash("Click a cannon first (Cannons tool)");
      else { int nt = ((int) n(m, "type") + 1) % CANNONS.length; while (CANNONS[nt] == null || (m.get("band") != null && !bandGunOk(m, nt)) || YardProfile.cur.gunWhy(nt) != null) nt = (nt + 1) % CANNONS.length; pushUndo(snap()); m.put("type", (double) nt); refresh(true); }
    }
    { Map<String, Object> m = item("mounts", selMount);
      if (m != null && m.get("band") != null) { boolean on = !Boolean.FALSE.equals(m.get("tilt")); if (y.btn("Ports of ALL guns on this band follow its slope: " + (on ? "ON" : "OFF (level)"), Yui.BTN, on)) { pushUndo(snap()); double bn = n(m, "band"); for (Object o : list("mounts")) { Map<String, Object> q = O(o); if (q != null && q.get("band") != null && n(q, "band") == bn) q.put("tilt", !on); } refresh(true); } } }
    { Map<String, Object> m = item("mounts", selMount); if (m != null) { boolean rev = n(m, "dir", 1) < 0; if (y.btn("Faces: " + (rev ? "the STERN (reversed)" : "the BOW (default)"), Yui.BTN, rev)) { pushUndo(snap()); m.put("dir", rev ? 1.0 : -1.0); refresh(true); } } }
    { Map<String, Object> m = item("mounts", selMount);
      if (m != null && m.get("band") == null && fort == null) { int rl = (int) n(m, "rail", 0); String[] rn = { "none (plain deck gun)", "OPEN BULWARK NOTCH (always open)", "SWIVEL-GUN SOCKET (always open)" };
        if (y.btn("Top rail fitting: " + rn[rl % 3] + " (next)", Yui.BTN, rl != 0)) { int nr = (rl + 1) % 3; String why = railWhy(m, nr); if (why != null) { flash(why); nr = 0; } pushUndo(snap()); if (nr == 0) m.remove("rail"); else m.put("rail", (double) nr); refresh(true); }
        y.hint("Notches and sockets sit on the top rail (bulwark) of an upper weather deck. They have no lid: they are always open. The swivel socket takes only small guns."); } }
    if (y.btn("Delete selected cannon (Del)", Yui.RED, false)) deleteCannon();
  }
  /** why a gun can not get this rail fitting (null = it can): only on the top weather deck, swivel sockets only for small guns */
  String railWhy(Map<String, Object> m, int kind) {
    if (kind == 0) return null; Data.Cannon t = CANNONS[(int) n(m, "type")]; if (kind == 2 && t.len > 60) return "A swivel socket holds only a small gun (barrel up to 60 cm). Choose a smaller gun or use the notch.";
    double x = n(m, "x"), y = n(m, "y"); double top = Double.MAX_VALUE; for (Object o : list("decks")) { Map<String, Object> dk = O(o); double x0 = n(dk, "x0", -1e9), x1 = n(dk, "x1", 1e9); if (x >= x0 && x <= x1) top = Math.min(top, n(dk, "y")); }
    if (top != Double.MAX_VALUE && Math.abs(y - top) > 40) return "Rail fittings go on the top rail of the UPPER weather deck. This gun stands on a lower deck."; return null; }
  /** does any cannon stand in this band's ports? (such a band can not get an oar / cable / ballast / loophole lid) */
  boolean hasMountOnBand(Map<String, Object> bd) { int bi = list("bands").indexOf(bd); if (bi < 0) return false; for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == bi) return true; } return false; }
  /** can this gun type sit in the port of this side-band mount? broadside guns only, no wiki giants: the port must fit the gun and the barrel must not be longer than a ship's side allows */
  public boolean bandGunOk(Map<String, Object> m, int nt) {
    Data.Cannon t = CANNONS[nt]; if (t == null || !t.side || t.len > 130) return false;
    int bi = (int) n(m, "band"); if (bi < 0 || bi >= td.bands.size()) return true;
    double bt = Bands.tAt(td.bands.get(bi), n(m, "x")); return Data.portSize(t) <= bt - 2 + 0.01 || Data.portSize(t) <= Data.portSize(CANNONS[(int) n(m, "type")]);
  }
  /** a labelled number: type it (Enter / click away) or use the - / + buttons */
  void numRow(Yui y, String id, String label, Map<String, Object> t, String key, double def, double step, double lo, double hi) {
    y.head(label); double cur = t.get(key) != null ? n(t, key) : def; String fid = "num_" + id;
    if (!Yui.focusIs(fid)) numTxt.put(fid, fmtNum(cur));
    String txt = y.field(fid, numTxt.getOrDefault(fid, fmtNum(cur)), 7); numTxt.put(fid, txt);
    if (y.fieldEnded) { try { setNum(t, key, Double.parseDouble(txt.trim().replace(',', '.')), lo, hi); } catch (NumberFormatException e) { flash("Type a number"); } }
    int g = y.grid(new String[] { "- " + fmtNum(step), "+ " + fmtNum(step) }, 2, -1); if (g == 0) setNum(t, key, cur - step, lo, hi); if (g == 1) setNum(t, key, cur + step, lo, hi);
  }
  static String fmtNum(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v); }
  void setNum(Map<String, Object> t, String key, double v, double lo, double hi) { pushUndo(snap()); t.put(key, Math.max(lo, Math.min(hi, Math.round(v * 10) / 10.0))); refresh(true); }
  void stripPanel(Yui y) {
    y.hint("Drag on the hull to lay out a row of windows. Drag the white dots to turn or bend it (use Add bend point for a curve); drag the line to move it. Windows whose middle is off the hull are skipped.");
    Map<String, Object> t = item("wstrips", wstrip); y.head("SELECTED STRIP");
    if (t == null) { y.hint("Click a strip's line to select it, or drag on the hull to make a new one."); return; }
    int count = 0; if (td != null) { double[][] P = Js.pts(t.get("pts")); double len = 0; for (int k = 0; k + 1 < P.length; k++) len += Math.hypot(P[k + 1][0] - P[k][0], P[k + 1][1] - P[k][1]); y.hint(String.format(Locale.ROOT, "%.0f px long, %d points", len, P.length)); }
    numRow(y, "sw", "EACH WINDOW: WIDTH", t, "w", 14, 1, 2, 80);
    numRow(y, "sh", "EACH WINDOW: HEIGHT", t, "h", 18, 1, 2, 120);
    numRow(y, "sg", "SPACE BETWEEN WINDOWS", t, "gap", 4, 1, 0, 200);
    int ns = Math.max(1, Art.WIN.size()); int g = y.grid(new String[] { "Style: previous", "Style: next" }, 2, -1);
    if (g >= 0) withStrip((q) -> q.put("s", (double) (((int) n(q, "s", 0) + (g == 0 ? -1 : 1) + ns) % ns)));
    if (y.btn(Js.b(t, "fl") ? "Mirrored (click to flip)" : "Flip windows (mirror)")) withStrip((q) -> q.put("fl", !Js.b(q, "fl")));
    boolean turn = t.get("turn") == null || Js.b(t, "turn");
    if (y.btn(turn ? "Windows turn with the line: ON" : "Windows turn with the line: OFF (upright)", Yui.BTN, turn)) withStrip((q) -> q.put("turn", !(q.get("turn") == null || Js.b(q, "turn"))));
    if (y.btn("Add bend point")) withStrip((q) -> { double[][] P = Js.pts(q.get("pts")); if (P.length >= 8) { flash("A strip can have up to 8 points"); return; } double[][] N = new double[P.length + 1][]; System.arraycopy(P, 0, N, 0, P.length); double[] a = P[P.length - 2], b = P[P.length - 1]; N[P.length - 1] = new double[] { Math.round((a[0] + b[0]) / 2), Math.round((a[1] + b[1]) / 2 - 10) }; N[P.length] = b; q.put("pts", Js.ptsList(N)); });
    if (y.btn("Remove last bend point")) withStrip((q) -> { double[][] P = Js.pts(q.get("pts")); if (P.length <= 2) { flash("A strip needs at least 2 points"); return; } double[][] N = new double[P.length - 1][]; System.arraycopy(P, 0, N, 0, P.length - 2); N[P.length - 2] = P[P.length - 1]; q.put("pts", Js.ptsList(N)); });
    depthRow(y, t, 4, "window strip");
    if (y.btn("Duplicate strip (a bit lower)")) { if (count("wstrips") >= MAX_WSTRIPS) flash("Window strip limit reached (" + MAX_WSTRIPS + ")"); else { pushUndo(snap()); Map<String, Object> c = O(Js.clone(t)); double[][] P = Js.pts(c.get("pts")); for (double[] q : P) q[1] += Math.max(8, n(t, "h") + 4); c.put("pts", Js.ptsList(P)); list("wstrips").add(c); wstrip = count("wstrips") - 1; refresh(true); } }
    if (y.btn("Delete strip (Del)", Yui.RED, false)) deleteStrip();
  }
  interface StripOp { void run(Map<String, Object> q); }
  void withStrip(StripOp fn) { Map<String, Object> t = item("wstrips", wstrip); if (t == null) { flash("Select a strip first"); return; } pushUndo(snap()); fn.run(t); refresh(true); }
  void seaPanel(Yui y) {
    y.title("Boats & cranes"); y.hint("Click a deck to stand the chosen piece on the highest deck there (up to " + Interior.MAX_CRANES + " cranes and " + Interior.MAX_BOATS + " boats). A crane swings a boat out over the side and hoists what it brings; a boat is stowed beside a crane, within its reach. In battle the captain sends a boat for a floating barrel or crate: the crane must lift its weight and the boat must carry it. Made by a smith, kept in the stores. Del removes the picked piece.");
    String[] l = new String[Smiths.SEA.length]; for (int i = 0; i < l.length; i++) { Object[] r = Smiths.SEA[i]; l[i] = (Smiths.isCrane(i) ? "Crane: " : "Boat: ") + r[0] + "  " + (Smiths.isCrane(i) ? "lifts " + (int) (double) (Double) r[5] + " kg, reach " + (int) (double) (Double) r[4] : "carries " + (int) (double) (Double) r[5] + " kg, " + (int) (double) (Double) r[6] + " rowers") + "   (stores: " + (seaInStore(i) >= 99 ? "any" : String.valueOf(seaInStore(i))) + ")"; }
    int g = y.grid(l, 1, seaType); if (g >= 0) { seaType = g; Map<String, Object> b = seaItem(seaSel); if (b != null && (seaSel < 100) == Smiths.isCrane(g) && seaPlaced(g, seaSel) < seaInStore(g)) { pushUndo(snap()); b.put("type", (double) g); refresh(true); } }
    Map<String, Object> sb = seaItem(seaSel); if (sb != null) { sync(); String why = Interior.seaWhy(td, n(sb, "x"), (int) n(sb, "type"), seaSel); y.hint(why == null ? "This piece stands where it can work." : "This piece cannot work here: " + why); }
    y.hint("Cranes: " + count("cranes") + " of " + Interior.MAX_CRANES + "   Boats: " + count("boats") + " of " + Interior.MAX_BOATS);
  }
  void bellPanel(Yui y) {
    y.title("Bells"); y.hint("Click in the air above a deck to hang the chosen bell there (up to " + MAX_BELLS + "), click a bell to pick it, Del removes it. A bell is made by a smith and kept in the stores. Its rope is pulled by a sailor standing on the deck beneath: the bell's lower rim must hang no more than " + (int) Interior.BELL_REACH + " above that deck (a sailor reaches that high), and there must be room to stand. The quartermaster rings it each half hour of the watch, and at the alarm.");
    String[] l = new String[Smiths.BELLS.length]; for (int i = 0; i < l.length; i++) l[i] = Smiths.BELLS[i][0] + "   (stores: " + (bellsInStore(i) >= 99 ? "any" : String.valueOf(bellsInStore(i))) + ")"; int g = y.grid(l, 1, belType); if (g >= 0) { belType = g; Map<String, Object> b = item("bells", belSel); if (b != null && bellsPlaced(g, belSel) < bellsInStore(g)) { pushUndo(snap()); b.put("type", (double) g); refresh(true); } }
    Map<String, Object> sb = item("bells", belSel); if (sb != null) { sync(); String why = Interior.bellWhy(td, n(sb, "x"), n(sb, "y"), (int) n(sb, "type")); y.hint(why == null ? "This bell hangs where a sailor can reach it." : "This bell cannot be rung: " + why); }
    y.hint("Bells on the ship: " + count("bells") + " of " + MAX_BELLS);
  }
  void anchorPanel(Yui y) {
    y.title("Anchors"); y.hint("Click the hull to hang an anchor at the hawse (up to " + MAX_ANCHORS + "), click an anchor to pick it. In the sea press the anchor key to let it go: its weight, flukes and cable decide how much weather it holds and how deep a bottom it reaches.");
    String[] l = new String[Anchors.ALL.length]; for (int i = 0; i < l.length; i++) l[i] = Anchors.ALL[i].name + (YardProfile.cur.anchorWhy(i) != null ? "  (not here)" : "");
    int g = y.grid(l, 1, ancType); if (g >= 0 && g != ancType) { String why = YardProfile.cur.anchorWhy(g); if (why != null) flash(Anchors.ALL[g].name + ": " + why); else { ancType = g; Map<String, Object> a = item("anchors", ancSel); if (a != null) { String w2 = YardProfile.cur.anchorWhy(g, n(a, "size", 1)); if (w2 != null) flash("At this size: " + w2); else { pushUndo(snap()); a.put("type", (double) g); refresh(true); } } } }
    Map<String, Object> sa = item("anchors", ancSel); double sz = sa != null ? n(sa, "size", 1) : ancSize;
    int sg = y.grid(new String[] { "Smaller (-0.1)", "Bigger (+0.1)" }, 2, -1);
    if (sg >= 0) { double ns = Anchors.clampSize(sz + (sg == 0 ? -0.1 : 0.1)); if (ns != sz) { String why = sg == 1 ? YardProfile.cur.anchorWhy(ancType, ns) : null; if (why != null) flash("Too big for this yard: " + why); else { ancSize = ns; if (sa != null) { pushUndo(snap()); sa.put("size", ns); refresh(true); } sz = ns; } } }
    Anchors.Type t = Anchors.of(ancType); y.hint(String.format(Locale.ROOT, "%s  x%.1f\n%.0f kg of iron (it goes with the cube of the size), %.1f m long, costs %.0f\nholds %.1f, %.0f m of cable (a bottom %.0f m down)\n%.0f hands to forge and heave it\n%s", t.name, sz, t.kgAt(sz), t.lenM * sz, t.costAt(sz), t.capacityAt(sz), t.cableM, t.cableM * 0.8, t.handsAt(sz), t.note));
    y.hint("The smiths here forge anchors up to x" + String.format(Locale.ROOT, "%.1f", YardProfile.cur.anchorSizeMax()) + (YardProfile.cur.smith.isEmpty() ? "" : " (" + YardProfile.cur.smith + ")"));
    y.hint("Anchors on the ship: " + count("anchors") + " of " + MAX_ANCHORS + "   (total " + totalAnchorKg() + " kg)");
  }
  int totalAnchorKg() { int s = 0; for (int i = 0; i < count("anchors"); i++) s += (int) Anchors.of((int) n(item("anchors", i), "type")).kgAt(n(item("anchors", i), "size", 1)); return s; }
  void winPanel(Yui y) {
    y.title("Windows");
    int wm = y.grid(new String[] { "Single windows", "Window strips" }, 2, wmode); if (wm >= 0 && wm != wmode) { wmode = wm; win = -1; wstrip = -1; }
    if (wmode == 1) { stripPanel(y); return; } y.hint("Click the hull to put a window (new ones copy the last one). Drag to move.");
    if (item("windows", win) == null) { y.hint("Click a window to see its style, size, turn and depth."); return; }
    int ns = Math.max(1, Art.WIN.size());
    String[] l = { "Window style: previous", "Window style: next (" + ns + " pictures)", "Window narrower", "Window wider", "Window shorter", "Window taller" }; int g = y.grid(l, 2, -1);
    if (g == 0 || g == 1) { final int gw = g; withWin((w, dd) -> { int s = ((int) n(w, "s", 0) + g0(gw) + ns) % ns; w.put("s", (double) s); if (!Art.WIN.isEmpty()) { Art.Win a = Art.WIN.get(s); w.put("h", clamp(Math.round(n(w, "w") * a.h / a.w), 6, 90)); } }); }
    if (g == 2) withWin((w, dd) -> w.put("w", Math.max(6, n(w, "w") - 2))); if (g == 3) withWin((w, dd) -> w.put("w", Math.min(60, n(w, "w") + 2)));
    if (g == 4) withWin((w, dd) -> w.put("h", Math.max(6, n(w, "h") - 2))); if (g == 5) withWin((w, dd) -> w.put("h", Math.min(90, n(w, "h") + 2)));
    if (y.btn("Turn window left 5 deg")) withWin((w, dd) -> w.put("a", Math.max(-180, n(w, "a", 0) - 5)));
    if (y.btn("Turn window right 5 deg")) withWin((w, dd) -> w.put("a", Math.min(180, n(w, "a", 0) + 5)));
    if (y.btn("Flip window (mirror)")) withWin((w, dd) -> w.put("fl", !Js.b(w, "fl")));
    if (y.btn("Make a row of this window across the hull")) windowRow();
    depthRow(y, item("windows", win), 4, "window");
    if (y.btn("Remove window", Yui.RED, false)) deleteWindow();
  }
  static int g0(int g) { return g == 0 ? -1 : 1; }

  /** SHIP CHECKS: everything that is wrong with the ship, in one list */
  public String infoText(boolean[] ok) { return ""; }
  void checksPanel(Yui y) {
    y.title("Ship checks"); sync();
    ArrayList<String> why = new ArrayList<>(); List<Integer> bad = Poke.bad(td, why); int n = 0;
    y.hint("One list of what is wrong. Nothing here changes the ship."); y.sep();
    boolean[] ok = { true }; String info = infoText(ok);
    if (!ok[0]) n++; y.label(ok[0] ? "Ship report (notes):" : "Ship report:", Yui.TITLE); y.hint(info, ok[0] ? new double[] { 174, 240, 184 } : new double[] { 255, 176, 160 }, 11);
    for (int i = 0; i < bad.size(); i++) { y.label("Gun " + (bad.get(i) + 1) + " goes through " + why.get(i), new double[] { 255, 176, 160 }); n++; }
    int dummy = 0; for (Design.Mount m : td.mounts) if (m.band >= 0 && m.band < td.bands.size() && td.bands.get(m.band).lid >= 5 && td.bands.get(m.band).lid <= 8) dummy++;
    if (dummy > 0) { y.label(dummy + " gun(s) in a port that cannot fire", new double[] { 255, 176, 160 }); n++; }
    int ob = 0; for (Design.Mount m : td.mounts) if (m.x < -2000 || m.x > 2000) ob++;
    if (ob > 0) { y.label(ob + " gun(s) far away from the ship", new double[] { 255, 176, 160 }); n++; }
    if (n == 0) y.label("All good: no problems found.", new double[] { 174, 240, 184 });
    y.sep(); y.label("Guns: " + td.mounts.size() + "   Bands: " + td.bands.size() + "   Blocks: " + td.blocks.size(), Yui.WHITE);
    if (!bad.isEmpty() && y.btn("Select first bad gun")) { selMount = bad.get(0); setTool("mount"); }
  }
  /** SLICES: every deck plan, hull slice and cut of the ship as a layer list, with the side view as the reference */
  void slicesPanel(Yui y) {
    y.title("Slices"); sync(); List<Plans.Sl> sl = Plans.slices(this);
    y.hint("A slice is a top-down cut of the ship. Pick one: the side view shows its line (yellow) and the plan opens under the end views with a small side view over it."); y.sep();
    if (sl.isEmpty()) { y.hint("No slices yet: build the hull first."); return; }
    if (Plans.ACTIVE >= sl.size()) Plans.ACTIVE = -1;
    for (Plans.Sl s : sl) { boolean on = Plans.ACTIVE == s.box, hid = Plans.HID.contains(Plans.key(s));
      if (y.btn((hid ? "[hidden] " : "") + s.name + "  (y " + Math.round(s.y) + ")", s.deck ? new double[] { 120, 94, 42 } : Yui.BTN, on)) { if (on) Plans.ACTIVE = -1; else { Plans.HID.remove(Plans.key(s)); Plans.focus(this, s); } } }
    Plans.Sl a = null; for (Plans.Sl s : sl) if (s.box == Plans.ACTIVE) a = s;
    y.sep();
    if (a != null) {
      y.head("THIS SLICE: " + a.name);
      String k = Plans.key(a); int g = y.grid(new String[] { Plans.HID.contains(k) ? "Show" : "Hide", "Reset outline", "Previous", "Next" }, 2, -1);
      if (g == 0) { if (!Plans.HID.remove(k)) Plans.HID.add(k); }
      if (g == 1) { if (a.holder != null && a.holder.get("plan") != null) { pushUndo(snap()); a.holder.remove("plan"); refresh(true); } else flash("This slice has no edited outline"); }
      if (g == 2 || g == 3) { int to = Math.max(0, Math.min(sl.size() - 1, a.box + (g == 3 ? 1 : -1))); Plans.focus(this, sl.get(to)); }
      if (a.custom) { int h = y.grid(new String[] { "Up 4", "Down 4", "Delete cut" }, 3, -1);
        if (h == 0 || h == 1) { pushUndo(snap()); a.holder.put("y", Double.valueOf(a.y + (h == 0 ? -4 : 4))); refresh(true); }
        if (h == 2) { pushUndo(snap()); list("cuts").remove(a.idx); Plans.ACTIVE = -1; refresh(true); } }
      else y.hint(a.deck ? "A deck: move it in the cutaway (Structure mode)." : "A required hull slice: it keeps its height. Add your own cuts below.");
      y.sep(); }
    if (y.btn("+ Add a cut (tallest gap)", Yui.BLUE2, false)) { if (sl.size() >= 24) flash("Slice limit reached"); else { Plans.addCut(this); Plans.ACTIVE = -1; } }
    int g2 = y.grid(new String[] { "Show all", "Back to side view" }, 2, -1);
    if (g2 == 0) { Plans.HID.clear(); Plans.ACTIVE = -1; }
    if (g2 == 1) fitView();
    y.hint("Click a yellow/green line in the side view to pick that slice. Drag a custom cut's line to move it; Ctrl+click it deletes it. Drag the points in the plan to shape it.");
  }
  int bandTab;
  void bandPanel(Yui y) {
    y.title("Side + decoration bands");
    y.hint("Click a band, pick a tab.");
    Map<String, Object> bd = item("bands", band);
    if (bd != null) { int wr = (int) n(bd, "wrap", 3); String[] wn = { "wraps: no end", "wraps: BOW", "wraps: STERN", "wraps: BOW + STERN" }; if (y.btn("Band " + wn[wr & 3])) { pushUndo(snap()); bd.put("wrap", Double.valueOf((wr + 1) & 3)); refresh(true); } }
    y.sep(); int g = -1; final int nc = Gfx.BAND_COLS.length; { int tb = y.grid(new String[] { "Colour", "Ports", "Details", "Trim", "Shape" }, 3, bandTab); if (tb >= 0) bandTab = tb; } y.sep();
    if (bandTab == 0) {
    y.head("KIND");
    if (y.btn("New bands: " + KIND_NAMES[bkind])) bkind = (bkind + 1) % 5;
    if (y.btn("This band: " + (bd != null ? KIND_NAMES[bandKind(bd)] : "..."))) {
      if (bd == null) flash("Select a band first");
      else { String snap = snap(); int cur = bandKind(bd); boolean done = false;
        for (int s = 1; s < 5 && !done; s++) { if (setBandKind(bd, (cur + s) % 5)) done = true; else { d = O(Js.parse(snap)); bd = item("bands", band); } }
        if (done) { String after = snap(); d = O(Js.parse(snap)); pushUndo(snap); d = O(Js.parse(after)); refresh(true); } }
    }
    g = y.grid(new String[] { "Teeth longer", "Teeth shorter", "Teeth taller", "Teeth lower" }, 2, -1);
    if (g >= 0) { final int gz = g; withBand((b, dd) -> { if (!Js.b(b, "zz")) { flash("Only zigzag bands have tooth settings: set 'This band' to ZIGZAG"); return; }
      if (gz == 0) b.put("zl", Math.min(120, n(b, "zl", ZZ_L) + 2)); if (gz == 1) b.put("zl", Math.max(4, n(b, "zl", ZZ_L) - 2)); if (gz == 2) b.put("zh", Math.min(60, n(b, "zh", ZZ_H) + 1)); if (gz == 3) b.put("zh", Math.max(1, n(b, "zh", ZZ_H) - 1)); }); }
    g = y.grid(new String[] { "Band thicker", "Band thinner", "< Band colour", "Band colour >" }, 2, -1);

    if (g == 0) withBand((b, dd) -> { boolean tr = isTrim(b), dc = b.get("dc") != null; b.put("t", Math.min(tr ? TRIM_MAX_T : dc ? 40 : 64, n(b, "t") + (tr ? 2 : dc ? 1 : 4))); });
    if (g == 1) withBand((b, dd) -> { boolean tr = isTrim(b), dc = b.get("dc") != null; b.put("t", Math.max(tr ? TRIM_MIN_T : dc ? DECO_MIN_T : 8, n(b, "t") - (tr ? 2 : dc ? 1 : 4))); });
    if (g == 2 || g == 3) { bcol = (bcol + (g == 2 ? nc - 1 : 1)) % nc; if (bd != null) { pushUndo(snap()); bd.put("c", (double) bcol); refresh(true); } }
    double[] cc = Gfx.BAND_COLS[Math.min(nc - 1, bd != null ? (int) n(bd, "c") : bcol)]; y.swatch(cc, "colour " + ((bd != null ? (int) n(bd, "c") : bcol) + 1) + " / " + nc);
      y.hint("GUN SEGMENT = a short invisible band for special guns (e.g. near the sterncastle): red outline in the shipyard only; guns on it are always visible. Bend / taper it like any band.\nClick the hull to add a coloured strip. Side bands have gun ports; decoration bands (up to " + MAX_DECO + ") are thinner and hold no guns. Click a band to select / drag it.");
    }

    if (bandTab == 1) {
    y.head("GUN PORTS OF THIS BAND");
    String[] pn = { "square", "round", "arched", "wide with soft corners" }; int pk0 = bd != null ? (int) n(bd, "pk", 0) & 3 : 0, pf0 = bd != null && bd.get("pf") != null ? (int) n(bd, "pf") : -1;
    g = y.grid(new String[] { "Port shape: " + pn[pk0] + " (next)", "Port shape: previous", "Port frame colour: next", "Port frame colour: previous", "Port frame: same as the band", "Port frame wider / thinner" }, 2, -1);
    if (g >= 0) { final int gg = g, nc2 = nc; withBand((b, dd) -> {
      int k = (int) n(b, "pk", 0) & 3, f = b.get("pf") != null ? (int) n(b, "pf") : -1;
      if (gg == 0 || gg == 1) { k = (k + (gg == 0 ? 1 : 3)) & 3; if (k == 0) b.remove("pk"); else b.put("pk", (double) k); }
      if (gg == 2 || gg == 3) { f = f < 0 ? (gg == 2 ? 0 : nc2 - 1) : f + (gg == 2 ? 1 : -1); if (f < 0 || f >= nc2) b.remove("pf"); else b.put("pf", (double) f); }
      if (gg == 4) b.remove("pf");
      if (gg == 5) { double w = n(b, "pw", 2) + 1; if (w > 5) w = 1; b.put("pw", w); } }); }
    { int ld0 = bd != null ? (int) n(bd, "lid", 0) : 0; String[] ln = GfxShip.LIDS;
      g = y.grid(new String[] { "Port lid: " + ln[ld0 % ln.length] + " (next)", "Port lid: previous", "Preview: guns " + (GfxShip.STOW ? "STOWED (pulled in)" : "RUN OUT") }, 1, -1);
      if (g == 2) GfxShip.STOW = !GfxShip.STOW;
      if (g == 0 || g == 1) { final int gg = g; final boolean hasGun = bd != null && hasMountOnBand(bd); withBand((b, dd) -> { int k = ((int) n(b, "lid", 0) + (gg == 0 ? 1 : ln.length - 1)) % ln.length; while (hasGun && k >= 5 && k <= 8) k = (k + (gg == 0 ? 1 : ln.length - 1)) % ln.length; if (k == 0) b.remove("lid"); else b.put("lid", (double) k); }); }
      y.hint("Lidded ports: the lid is shut while the guns are pulled in (not fight time) and open for a fight. A dummy port is always shut: a painted fake, no gun behind it, to look more dangerous than the ship is."); }
    String[] fs = { "plain colour", "GOLDEN TRIM", "WOODEN PLANKS" }; int ps0 = bd != null ? (int) n(bd, "pst", 0) % 3 : 0, nw = Math.max(1, Art.WOOD.size());
    g = y.grid(new String[] { "Port frame made of: " + fs[ps0] + " (next)", "Port frame made of: previous", "Frame wood: next", "Frame wood: previous" }, 2, -1);
    if (g >= 0) { final int gg = g, nw2 = nw; withBand((b, dd) -> {
      int st = (int) n(b, "pst", 0) % 3, w = (int) n(b, "pwd", 0);
      if (gg < 2) { st = (st + (gg == 0 ? 1 : 2)) % 3; if (st == 0) b.remove("pst"); else b.put("pst", (double) st); }
      else { if (st != 2) { st = 2; b.put("pst", 2.0); } w = (w + (gg == 2 ? 1 : nw2 - 1)) % nw2; b.put("pwd", (double) w); } }); }
    if (pf0 >= 0) y.swatch(Gfx.BAND_COLS[Math.min(nc - 1, pf0)], "port frame colour " + (pf0 + 1) + " / " + nc);
    y.head("GUN SEGMENT LENGTH (drag the round ends, or use these)");
    g = y.grid(new String[] { "Stern end: longer (+10)", "Stern end: shorter (-10)", "Bow end: longer (+10)", "Bow end: shorter (-10)" }, 2, -1);
    if (g >= 0) { final int gg = g; withBand((b, dd) -> {
      if (!Js.b(b, "gs")) { flash("Only gun segments have ends to stretch: set 'This band' to GUN SEGMENT"); return; }
      double lo = 1e9, hi = -1e9; for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == band) { lo = Math.min(lo, n(m, "x") - 6); hi = Math.max(hi, n(m, "x") + 6); } }
      if (gg < 2) { double dv = gg == 0 ? -10 : 10; b.put("x0", (double) Math.round(clamp(n(b, "x0") + dv, -limX, Math.min(n(b, "x1") - 20, lo)))); }
      else { double dv = gg == 2 ? 10 : -10; b.put("x1", (double) Math.round(clamp(n(b, "x1") + dv, Math.max(n(b, "x0") + 20, hi), limX))); } }); }
    }

    if (bandTab == 2) {
    y.head("SIDE DETAILS (hung along this band)");
    String[] vn = { "none", "VERTICAL RIBS", "CHANNELS + CHAIN PLATES", "ENTRY LADDERS" }; int vt0 = bd != null ? (int) n(bd, "vt", 0) & 3 : 0;
    y.hint("Ribs: upright timbers (put them between the ports). Channels: the ledges the shrouds are spread on, with chain plates and deadeyes. Ladders: rails with rungs. They follow the band's curve. When the band has guns, ribs and channels sit exactly in the gaps between them (Step wider = every 2nd or 3rd gap; Start moves where the pattern begins; a ladder goes to the gap nearest its start). Without guns: Step = distance between them (a ladder with step 1 is a single one).");
    g = y.grid(new String[] { "Details: " + vn[vt0] + " (next)", "Details: previous", "Step between: wider", "Step between: narrower", "Taller", "Shorter", "Wider", "Narrower", "Start further toward the bow (+5)", "Start further toward the stern (-5)" }, 2, -1);
    if (g >= 0) { final int gg = g; withBand((b, dd) -> {
      int v = (int) n(b, "vt", 0) & 3;
      if (gg < 2) { v = (v + (gg == 0 ? 1 : 3)) & 3; if (v == 0) { b.remove("vt"); } else { b.put("vt", (double) v); if (b.get("vs") == null) b.put("vs", v == 3 ? 1.0 : 40.0); } }
      else if (v == 0) { flash("Choose a detail kind first"); }
      else if (gg == 2 || gg == 3) b.put("vs", Math.max(1, Math.min(300, n(b, "vs", 40) + (gg == 2 ? 5 : -5))));
      else if (gg == 4 || gg == 5) b.put("vh", Math.max(4, Math.min(120, n(b, "vh", 30) + (gg == 4 ? 4 : -4))));
      else if (gg == 6 || gg == 7) b.put("vw", Math.max(1, Math.min(20, n(b, "vw", 3) + (gg == 6 ? 1 : -1))));
      else b.put("vp", n(b, "vp", 0) + (gg == 8 ? 5 : -5)); }); }
    if (y.btn("In each gap between guns: " + (bd != null ? Math.max(1, Math.min(4, (int) n(bd, "vn", 1))) : 1) + " (click for more)")) withBand((b, dd) -> { int v = Math.max(1, Math.min(4, (int) n(b, "vn", 1))) % 4 + 1; if (v == 1) b.remove("vn"); else b.put("vn", (double) v); });
    { String[] vf = { "plain colour", "GOLDEN TRIM", "WOOD" }; int vs0 = bd != null ? (int) n(bd, "vst", 0) % 3 : 0, vc0 = bd != null && bd.get("vc") != null ? (int) n(bd, "vc") : -1, nw3 = Math.max(1, Art.WOOD.size()), nc3 = Gfx.BAND_COLS.length;
      g = y.grid(new String[] { "Details made of: " + vf[vs0] + " (next)", "Details made of: previous", "Details colour: next", "Details colour: previous", "Details colour: same as the band", "Details wood: next", "Details wood: previous", "Details tint: lighter", "Details tint: darker" }, 2, -1);
      if (g >= 0) { final int gg = g, nw4 = nw3, nc4 = nc3; withBand((b, dd) -> {
        int st = (int) n(b, "vst", 0) % 3, c = b.get("vc") != null ? (int) n(b, "vc") : -1, w = (int) n(b, "vwd", 0);
        if (gg < 2) { st = (st + (gg == 0 ? 1 : 2)) % 3; if (st == 0) b.remove("vst"); else b.put("vst", (double) st); }
        else if (gg == 2 || gg == 3) { c = c < 0 ? (gg == 2 ? 0 : nc4 - 1) : c + (gg == 2 ? 1 : -1); if (c < 0 || c >= nc4) b.remove("vc"); else b.put("vc", (double) c); if (st != 0 && st != 1) { } }
        else if (gg == 4) b.remove("vc");
        else if (gg == 5 || gg == 6) { b.put("vst", 2.0); w = (w + (gg == 5 ? 1 : nw4 - 1)) % nw4; b.put("vwd", (double) w); }
        else { double k = n(b, "vk", 1) + (gg == 7 ? 0.1 : -0.1); k = Math.max(0.4, Math.min(1.8, Math.round(k * 10) / 10.0)); if (k == 1) b.remove("vk"); else b.put("vk", k); } }); }
      if (vc0 >= 0) y.swatch(Gfx.BAND_COLS[Math.min(nc3 - 1, vc0)], "details colour " + (vc0 + 1) + " / " + nc3);
    }
    if (bd != null && (int) n(bd, "vt", 0) == 3) {
      String[] ln = { "rope ladder", "wooden cleats", "carved ladder", "broad stairway with handrails" }; int l0 = (int) n(bd, "vl", 0) & 3;
      int lg = y.grid(new String[] { "Ladder type: " + ln[l0] + " (next)", "Ladder type: previous", "Steps closer together", "Steps further apart" }, 2, -1);
      if (lg >= 0) { final int gg = lg; withBand((b, dd) -> { if (gg < 2) { int v = ((int) n(b, "vl", 0) + (gg == 0 ? 1 : 3)) & 3; if (v == 0) b.remove("vl"); else b.put("vl", (double) v); } else { double[] lim = Bands.stepRange((int) n(b, "vl", 0) & 3); double want = n(b, "vr", 6) + (gg == 3 ? 0.5 : -0.5), r = Math.max(lim[0], Math.min(lim[1], want)); if (r != want) flash(want > r ? "That is as far apart as a sailor can reach (" + String.format("%.1f", lim[1]) + ")" : "Closer than this and a foot does not fit between the steps (" + String.format("%.1f", lim[0]) + ")"); if (r == 6) b.remove("vr"); else b.put("vr", r); } }); }
      { double[] lim = Bands.stepRange(l0); y.label("Gap between steps: " + String.format("%.1f", Bands.stepGap(td.bands.get(band))) + "  (a sailor manages " + String.format("%.1f", lim[0]) + " to " + String.format("%.1f", lim[1]) + ")", Yui.WHITE); }
      y.hint("Size: use Taller / Shorter and Wider / Narrower above (a big ladder: tall and wide, or a broad stairway).");
    }
    y.hint("Drag a rib, channel or ladder with the mouse (Bands tool, this band selected) to slide it along the band.");
    if (y.btn("Put the moved details back where they were")) withBand((b, dd) -> b.remove("vo"));
    if (y.btn("Put the details BETWEEN this band's guns (set step and start)")) withBand((b, dd) -> {
      ArrayList<Double> xs = new ArrayList<>(); for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == band) xs.add(n(m, "x")); } Collections.sort(xs);
      if (xs.size() < 2) { flash("This band needs at least two guns"); return; }
      double sp = (xs.get(xs.size() - 1) - xs.get(0)) / (xs.size() - 1); sync(); double lo = Bands.polys(td.blocks, td.bands).stream().filter(q -> q.bi == band).flatMapToDouble(q -> java.util.Arrays.stream(q.pts).mapToDouble(p -> p[0])).min().orElse(xs.get(0));
      b.put("vs", (double) Math.round(sp)); double first = xs.get(0) + sp / 2; first = first - Math.floor((first - lo) / sp) * sp; b.put("vp", (double) Math.round(first - lo)); });
    }
    if (bandTab == 3) {
    y.head("SUB-BANDS (stripes that follow this band's curve)");
    y.hint("A sub-band hugs the selected band: it copies its curve and its thickness changes, so you never have to align a stripe by hand. Make one above or below, then give it its own colour, thickness and gap. A sub-band can have sub-bands (stacked stripes, like on a ship of the line). Dragging a sub-band slides it away from or onto its parent.");
    g = y.grid(new String[] { "Add sub-band ABOVE", "Add sub-band BELOW", "Gap to parent: wider", "Gap to parent: narrower" }, 2, -1);
    if (g == 0 || g == 1) addSub(g == 0 ? -1 : 1);
    if (g == 2 || g == 3) { final int gg = g; withBand((b, dd) -> { if (b.get("par") == null) { flash("Only sub-bands have a gap: add one first"); return; } b.put("pg", Math.max(0, Math.min(80, n(b, "pg", 0) + (gg == 2 ? 1 : -1)))); }); }
    if (y.btn("Sub-band: other side of its parent")) withBand((b, dd) -> { if (b.get("par") == null) flash("Only sub-bands can change side"); else b.put("ps", n(b, "ps", 1) < 0 ? 1.0 : -1.0); });
    if (y.btn("Sub-band: let go (keep it where it is, stop following)")) withBand((b, dd) -> { if (b.get("par") == null) { flash("Not a sub-band"); return; } sync(); b.put("y", Bands.yAt(td.bands.get(band), 0)); b.remove("par"); b.remove("ps"); b.remove("pg"); });
    y.head("GOLDEN TRIM (kind: GOLDEN TRIM)");
    y.hint("A straight decoration band wearing one of the golden trim pictures. It is not curved: it TURNS as a whole (rotate), about the middle of the part that shows. Thickness = the height of the picture. Colour tint darkens / tints the gold.");
    int nt = Math.max(1, Art.TRIM.size());
    String tn = "Trim picture: next" + (bd != null && isTrim(bd) && !Art.TRIM.isEmpty() ? " (now: " + Art.TRIM.get((int) n(bd, "trim")).name + ")" : "");
    g = y.grid(new String[] { tn, "Trim picture: previous", "Rotate -5 deg (bow up)", "Rotate +5 deg (bow down)", "Rotate -1 deg", "Rotate +1 deg" }, 2, -1);
    if (g >= 0) { final int gg = g; withBand((b, dd) -> { if (!isTrimSel(b)) return;
      if (gg < 2) { int v = (int) n(b, "trim"); for (int q = 0; q < nt; q++) { v = (v + (gg == 0 ? 1 : -1) + nt) % nt; if (YardProfile.cur.trimWhy(Art.TRIM.get(v).name) == null) break; } b.put("trim", (double) v); btrim = v; }
      else turnTrim(b, new double[] { -5, 5, -1, 1 }[gg - 2]); }); }
    if (y.btn("Straight (0 deg)")) withBand((b, dd) -> { if (isTrimSel(b)) turnTrim(b, -n(b, "rt", 0)); });
    }

    if (bandTab == 4) {
    y.head("END LINES (the band stops there instead of running along the whole hull; drag the round handles, or use these)");
    String ea = bd != null && bd.get("ea") != null ? "ON (x " + (int) n(bd, "ea") + ", click: remove)" : "OFF (click: add)", eb = bd != null && bd.get("eb") != null ? "ON (x " + (int) n(bd, "eb") + ", click: remove)" : "OFF (click: add)";
    g = y.grid(new String[] { "Stern end line: " + ea, "Bow end line: " + eb, "Stern line: toward the stern (-10)", "Stern line: toward the bow (+10)", "Bow line: toward the stern (-10)", "Bow line: toward the bow (+10)" }, 2, -1);
    if (g == 0 || g == 1) { final int e = g; withBand((b, dd) -> endLine(b, e)); }
    if (g >= 2) { final int e = (g - 2) / 2, dv = ((g - 2) % 2 == 0) ? -10 : 10; withBand((b, dd) -> endMove(b, e, dv)); }

    y.head("CURVE (whole band)");
    g = y.grid(new String[] { "Ends UP (smile)", "Ends DOWN (frown)", "Bow end UP", "Bow end DOWN" }, 2, -1);
    if (g >= 0) { final int gg = g; withBand((b, dd) -> curveBy(b, gg < 2 ? (gg == 0 ? -4 : 4) : (gg == 2 ? -4 : 4), gg >= 2)); }
    if (y.btn("Flatten (no curve, no points)")) withBand((b, dd) -> { b.remove("cv"); b.remove("cf"); b.remove("pts"); if (b.get("tv") == null && b.get("tf") == null) { b.remove("x0"); b.remove("x1"); } bpoint = -1; });
    y.head("SINGLE-POINT EDIT");
    if (y.btn("Single-point edit: " + (bpt ? "ON" : "OFF"), Yui.BTN, bpt)) { bpt = !bpt; bpoint = -1; if (bpt) btp = false; }
    y.hint("ON: click the band to add a point, drag a point to bend the line there (thickness stays the same), Shift+click a point removes it.");
    y.head("THICKNESS ALONG THE BAND");
    g = y.grid(new String[] { "Ends THICKER", "Ends THINNER", "Bow end THICKER", "Bow end THINNER" }, 2, -1);
    if (g >= 0) { final int gg = g; withBand((b, dd) -> thickBy(b, gg % 2 == 0 ? 2 : -2, gg >= 2)); }
    if (y.btn("Thickness points: " + (btp ? "ON" : "OFF"), Yui.BTN, btp)) { btp = !btp; tpoint = -1; if (btp) bpt = false; }
    y.hint("ON: click the band to add a thickness point, drag its handle (on the top edge) up / down to make the band thicker / thinner there, Shift+click removes. Ends THICKER/THINNER taper the whole band (stern end / bow end).");
    if (y.btn("Uniform thickness (reset taper + points)")) withBand((b, dd) -> { b.remove("tv"); b.remove("tf"); b.remove("tp"); tpoint = -1; });
    if (y.btn("Delete band (and its guns)", Yui.RED, false)) withBand((b, dd) -> { dropBand(band); band = -1; });
    }
  }
  void addSub(int side) {
    Map<String, Object> p = item("bands", band); if (p == null) { flash("Select a band first, then add a sub-band to it"); return; }
    if (isTrim(p) || Js.b(p, "gs")) { flash("A golden trim or gun segment can not have sub-bands"); return; }
    int nd = 0; for (Object o : list("bands")) if (Js.b(O(o), "dc")) nd++; if (nd >= MAX_DECO) { flash("Decoration band limit reached (" + MAX_DECO + ")"); return; }
    pushUndo(snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("y", n(p, "y", 0)); nb.put("t", 5.0); nb.put("c", (double) ((int) n(p, "c", 0) + 1) % Gfx.BAND_COLS.length); nb.put("dc", 1.0); nb.put("par", (double) band); nb.put("ps", (double) side); nb.put("pg", 1.0);
    list("bands").add(nb); band = list("bands").size() - 1; refresh(true);
  }
  void endLine(Map<String, Object> bd, int e) {
    if (Js.b(bd, "gs")) { flash("A gun segment has its own ends (see above)"); return; }
    String k = e == 1 ? "eb" : "ea"; if (bd.get(k) != null) { bd.remove(k); return; }
    double[] sp = hullSpan(bandYAt(bd, 0)); if (sp == null) sp = hullSpan(n(bd, "y", 0)); if (sp == null) { flash("The band must cross the hull"); return; }
    double w = sp[1] - sp[0]; double x = e == 1 ? sp[1] - w * 0.2 : sp[0] + w * 0.2; double lo = 1e9, hi = -1e9; boolean any = false;
    for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == band) { any = true; lo = Math.min(lo, n(m, "x")); hi = Math.max(hi, n(m, "x")); } }
    if (any) x = e == 1 ? Math.max(x, hi + 6) : Math.min(x, lo - 6);
    Object oth = e == 1 ? bd.get("ea") : bd.get("eb"); if (oth != null) { double o = n(oth, 0); if (e == 1 ? x < o + 20 : x > o - 20) x = e == 1 ? o + 20 : o - 20; }
    bd.put(k, (double) Math.round(x));
  }
  void endMove(Map<String, Object> bd, int e, double dv) {
    String k = e == 1 ? "eb" : "ea"; if (Js.b(bd, "gs")) { flash("A gun segment has its own ends (see above)"); return; } if (bd.get(k) == null) { flash("Switch the " + (e == 1 ? "bow" : "stern") + " end line ON first"); return; }
    double lo = 1e9, hi = -1e9; for (Object o : list("mounts")) { Map<String, Object> m = O(o); if (m.get("band") != null && (int) n(m, "band") == band) { lo = Math.min(lo, n(m, "x") - 6); hi = Math.max(hi, n(m, "x") + 6); } }
    if (e == 0) bd.put("ea", (double) Math.round(clamp(n(bd, "ea") + dv, -limX, Math.min(bd.get("eb") != null ? n(bd, "eb") - 20 : limX, lo))));
    else bd.put("eb", (double) Math.round(clamp(n(bd, "eb") + dv, Math.max(bd.get("ea") != null ? n(bd, "ea") + 20 : -limX, hi), limX)));
  }
  void curveBy(Map<String, Object> bd, double dv, boolean bowOnly) {
    if (isTrim(bd)) { flash("A golden trim is not curved: turn it with the ROTATE buttons instead"); return; }
    ensureBandExtents(bd); if (!(n(bd, "x1", 0) > n(bd, "x0", 0))) { flash("The band must cross the hull to be curved"); return; }
    if (bowOnly) bd.put("cf", clamp(Math.round((bd.get("cf") != null ? n(bd, "cf") : n(bd, "cv", 0)) + dv), -120, 120));
    else { bd.put("cv", clamp(Math.round(n(bd, "cv", 0) + dv), -120, 120)); if (bd.get("cf") != null) bd.put("cf", clamp(Math.round(n(bd, "cf") + dv), -120, 120)); }
    if (bd.get("cf") != null && n(bd, "cf") == n(bd, "cv", 0)) bd.remove("cf");
    if (bd.get("cv") != null && n(bd, "cv") == 0 && bd.get("cf") == null) bd.remove("cv");
  }
  void thickBy(Map<String, Object> bd, double dv, boolean bowOnly) {
    if (isTrim(bd)) { flash("A golden trim keeps one thickness: use Band thicker / thinner"); return; }
    ensureBandExtents(bd); if (!(n(bd, "x1", 0) > n(bd, "x0", 0))) { flash("The band must cross the hull to be tapered"); return; }
    if (bowOnly) bd.put("tf", clamp(Math.round((bd.get("tf") != null ? n(bd, "tf") : n(bd, "tv", 0)) + dv), -100, 140));
    else { bd.put("tv", clamp(Math.round(n(bd, "tv", 0) + dv), -100, 140)); if (bd.get("tf") != null) bd.put("tf", clamp(Math.round(n(bd, "tf") + dv), -100, 140)); }
  }
  public void duplicateSelected() {}
}
