package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import cp.app.Ui;
import cp.draw.*;
import java.util.*;

/** The shipyard screen: the blueprint, the left tool panel, the right info panel, the ship gallery, and the mouse / keyboard loop (js: dock.js dockUpdate, dockInfo, gallery.js). */
public class Yard extends YardMulti {
  /** what the application provides: files and leaving the yard */
  public interface Host {
    void saveGallery(String json);                       // the gallery changed
    void saveCurrent(String json);                       // the ship being edited changed
    void sail(Map<String, Object> design);               // SET SAIL
    void exit();                                         // back to the menu
    int importShips(Gallery into);                       // read the JS save and the drop folder into the gallery; returns how many are new
    default int importPaths(Gallery into, String[] paths) { return 0; }   // read ship files from anywhere (chosen or dropped on the window)
    default void chooseImport() {}                                       // open a file chooser; the picked files show up in takeImports()
    default String exportText(String fileName, String text) { return null; }  // write a shared file (forge designs); returns where
    default int importGuns() { return 0; }                               // read forge design files from the guns folder; returns how many designs are new
    default String[] decalFiles() { return new String[0]; }                  // pictures in the decals folder (.svg, .png, .jpg ...)
    default String decalText(String file) { return null; }                    // the text of an svg file
    default int[] decalPixels(String file) { return null; }                   // an image file as {w, h, argb...}
    default String decalFolder() { return null; }                             // where those files go
    default String[] takeImports() { return null; }                      // files chosen or dropped since the last call
    default String exportGallery(Gallery g) { return null; }             // write the whole gallery to a file; returns where
    default int cannonStock(int slot) { return 0; }          // cast guns of a type in the warehouse
    default void takeCannons(int slot, int n) {}               // take them out (to melt them)
    default void saveFort(String json) {}                 // the fort being edited changed
    default void fortDone() {}                             // leave the fort yard for the enemy picker
    Map<String, Object> starter();                       // the ship to begin with when nothing was saved
  }
  public Host host;
  public final YardFort ft = new YardFort(this); final YardInt ig = new YardInt(this); final YardForge fg = new YardForge(this); public final YardSec sec = new YardSec(this); public final YardPlanSc pl = new YardPlanSc(this); public final YardWiki wk = new YardWiki(this); public final YardSailWiki sw = new YardSailWiki(this); public final YardWeaponWiki ww = new YardWeaponWiki(this);
  Nav navC; String navCK;
  /** the crew quarters of the design being edited (cached until the design changes) */
  public Nav quarters() { String k = Js.str(d); if (navC == null || !k.equals(navCK)) { navCK = k; navC = new Nav(td); } return navC; }
  public void interiorOn() { ig.enter(); }
  public void testSelect(String k, int i, String tool) { ig.selK = k; ig.selI = i; ig.tool = tool; }
  public void forgeOn() { fg.enter(); }
  public boolean forgeIsOn() { return fg.on; }
  public boolean interiorIsOn() { return ig.on; }
  public void interiorTool(String t) { ig.tool = t; ig.pend = null; }
  public String interiorSel() { return ig.selK == null ? "" : ig.selK + ig.selI; }
  public boolean canSailNow() { boolean[] ok = { true }; infoText(ok); return canSail; }
  public Gallery gal = new Gallery();
  public boolean galOpen; public String galName = "", galMsg = ""; double galScroll; final Set<String> sure = new HashSet<>();
  final Yui left = new Yui(null), right = new Yui(null);
  Ui lastUi; boolean prevDown; double[] panAt; boolean starterAsk;
  /** sensitivity and shortcut letters from the settings */
  public static double ZOOMK = 1, PANK = 1; public static char K_FIT = 'H', K_MULTI = 'M', K_UNDO = 'U', K_DUP = 'D';
  public static double LX = 8, PY = 8, PH = 704;
  /** the main shipyard screen: a header bar with workspace tabs, a left tool shelf, a right properties column and a status bar (the interior editor keeps its two carved panels) */
  public static final double HDR = 34, SBAR = 24, SHELF_W = 176;
  static double mainRW = 292, intLW = 176, intRW = 284; static Boolean laidInterior;
  void layout() {
    boolean I = ig.on; if (laidInterior == null || laidInterior != I) { if (laidInterior != null) { if (laidInterior) { intLW = LW; intRW = RW; } else mainRW = RW; } laidInterior = I;
      if (I) { IntGui.place(); LW = intLW; RW = intRW; } else { LX = 6; PY = HDR + 4; PH = 720 - PY - SBAR - 4; LW = SHELF_W; RW = mainRW; } RX = 1280 - 8 - RW; }
  }
  /** the side panels can be pulled wider or narrower by their inner edge (like the panels of a modelling program); the drawing area in between follows */
  public static double LW = 232, RW = 252, RX = 1280 - 8 - RW;
  public static final double PMIN = 190, PMAX = 520, MAIN_MIN = 380;
  public static double areaCx() { return (LX + LW + RX) / 2; }
  int pdrag;

  public Yard(Host host) { this.host = host; setDesign(host != null && host.starter() != null ? host.starter() : Dsg.blankDesign()); }
  @Override public void onRefreshed(boolean saveIt) { if (fort != null) { ft.readCfg(); if (saveIt && host != null) host.saveFort(ft.json()); return; } if (saveIt && host != null) host.saveCurrent(snap()); }
  // ---- the fort yard: the same yard with a fort's rules (no float test, no rigging, any size, parts that need not touch), the island behind the structure and the template parts
  public void enterFort(Fort f) {
    fort = f; YardBase.fortLimits(true); setDesign(O(Js.parse(Js.str(f.bodyMap())))); ft.writeCfg(); undo.clear(); tool = "edit"; ws = "STRUCTURE"; mat = "stone"; refresh(false); fitView();
  }
  public void leaveFort() { if (fort != null) { fort = null; YardBase.fortLimits(false); } }
  @Override public void fortHook(Yui y, int k) { if (k == 0) ft.islandPanel(y); else ft.partPanel(y); }
  @Override public boolean fortFitsIsland() { return !ig.on; }
  @Override public void fortPlace(double x) { ft.place(x); }
  @Override public void fortAdd(String name) { ft.addPreset(name); }
  @Override public void fortInterior(Gfx.Tf tf) { ft.drawInterior(tf); }
  @Override public void drawWaterPlane(Gfx.Tf tf) { if (fort != null) ft.drawGround(tf); }

  // ---- multi-select and rigging are filled in by later stages

  // ---- duplicate (dock.js dup*)
  @Override public void duplicateSelected() {
    if (galOpen) return; settleDrag(); String snap = snap(); String msg;
    if (isMulti()) { msg = msDuplicate(); if (!msg.isEmpty()) { d = O(Js.parse(snap)); sync(); flash(msg); return; } String after = snap(); d = O(Js.parse(snap)); pushUndo(snap); d = O(Js.parse(after)); refresh(true); flash("Duplicated group"); return; }
    switch (tool) {
      case "paint": msg = dupPaint(); break; case "bands": msg = dupBand(); break; case "rail": msg = dupRail(); break; case "win": msg = dupWindow(); break; case "mount": msg = dupCannon(); break; case "mast": case "sprit": case "air": msg = dupMast(); break;
      case "edit": case "struct": case "addv": case "delv": msg = dupBlock(); break;
      default: msg = "Duplicate works on blocks, bands, windows, cannons, balustrades and paint blocks: pick one of those tools and select something";
    }
    if (!msg.isEmpty()) { d = O(Js.parse(snap)); flash(msg); return; }
    String after = snap(); d = O(Js.parse(snap)); pushUndo(snap); d = O(Js.parse(after)); int un = undo.size(); refresh(true); if (undo.size() >= un) flash("Duplicated");
  }
  String dupBlock() {
    Map<String, Object> bl = blk(sel); if (bl == null) return "Select a block first (Edit / Structures tool)"; if (count("blocks") >= MAX_BLOCKS) return "Block limit reached (" + MAX_BLOCKS + ")";
    if (fort != null) { double[][] sp = pts(sel); double w = 0, x0 = 1e9; for (double[] q : sp) { x0 = Math.min(x0, q[0]); w = Math.max(w, q[0]); } double dx = Math.max(12, Math.round(w - x0) + 2); double[][] np = new double[sp.length][]; for (int i = 0; i < np.length; i++) np[i] = new double[] { sp[i][0] + dx, sp[i][1] }; Map<String, Object> c = O(Js.clone(bl)); c.put("pts", Js.ptsList(np)); blocks().add(c); sel = count("blocks") - 1; return ""; }
    ArrayList<double[]> offs = new ArrayList<>(); for (int ox = -160; ox <= 160; ox += 8) for (int oy = -120; oy <= 120; oy += 8) offs.add(new double[] { ox, oy });
    offs.sort((p, q) -> Double.compare(Math.hypot(p[0], p[1]), Math.hypot(q[0], q[1])));
    double[][] src = pts(sel);
    for (double[] o : offs) {
      if (o[0] == 0 && o[1] == 0) continue; double[][] p = new double[src.length][]; for (int i = 0; i < p.length; i++) p[i] = new double[] { src[i][0] + o[0], src[i][1] + o[1] }; p = normalizePoly(p);
      if (!okBlock(-1, p, false, Js.b(bl, "st"))) continue;
      boolean touch = false, over = false; for (int i = 0; i < count("blocks"); i++) { double g = partsGap(p, pts(i)); if (g <= 3) touch = true; if (g < -3) over = true; }
      if (!touch || over) continue;
      Map<String, Object> c = O(Js.clone(bl)); c.put("pts", Js.ptsList(p)); blocks().add(c); sel = count("blocks") - 1; return "";
    }
    return "No room next to the ship for another copy of that block";
  }
  String dupBand() {
    Map<String, Object> bd = item("bands", band); if (bd == null) return "Select a band first (Bands tool)";
    int dc = 0, gs = 0, sd = 0; for (Object o : list("bands")) { Map<String, Object> q = O(o); if (q.get("dc") != null) dc++; else if (Js.b(q, "gs")) gs++; else sd++; }
    boolean isDc = bd.get("dc") != null, isGs = Js.b(bd, "gs");
    if (isDc ? dc >= MAX_DECO : isGs ? gs >= MAX_GSEG : sd >= MAX_BANDS) return "Band limit reached (" + (isDc ? MAX_DECO : isGs ? MAX_GSEG : MAX_BANDS) + ")";
    sync(); double half = Dsg.bandHalfAt(td.bands.get(band), 0), st = isDc ? Math.ceil(half * 2) + 2 : n(bd, "t") + 4;
    for (double dy : new double[] { st, -st, 2 * st, -2 * st }) {
      boolean clash = false; for (Object o : list("bands")) if (Math.abs(n(O(o), "y") - (n(bd, "y") + dy)) < (isDc ? 1 : 4)) clash = true;
      if (hullSpan(n(bd, "y") + dy) == null || clash) continue;
      Map<String, Object> c = O(Js.clone(bd)); c.put("y", n(bd, "y") + dy); list("bands").add(c); band = count("bands") - 1; return "";
    }
    return "No hull room for another band";
  }
  String dupRail() {
    Map<String, Object> r = item("rails", rsel); if (r == null) return "Select a balustrade first (Balustrade tool)"; if (count("rails") >= MAX_RAILS) return "Balustrade limit reached (" + MAX_RAILS + ")";
    double len = n(r, "x1") - n(r, "x0");
    for (double dx : new double[] { len + 6, -(len + 6), 10 }) { if (Math.abs(n(r, "x0") + dx) > limX || Math.abs(n(r, "x1") + dx) > limX) continue; Map<String, Object> c = O(Js.clone(r)); c.put("x0", n(r, "x0") + dx); c.put("x1", n(r, "x1") + dx); list("rails").add(c); rsel = count("rails") - 1; return ""; }
    return "No room for another balustrade";
  }
  String dupWindow() {
    Map<String, Object> w = item("windows", win); if (w == null) return "Select a window first (Windows tool)"; if (count("windows") >= MAX_WINDOWS) return "Window limit reached (" + MAX_WINDOWS + ")";
    double step = Math.round(n(w, "w") * 1.7);
    for (int k = 1; k <= 4; k++) for (int dir : new int[] { 1, -1 }) {
      double x = Math.round(n(w, "x") + dir * step * k); boolean clash = false; for (Object o : list("windows")) if (Math.abs(n(O(o), "x") - x) < step * 0.8 && Math.abs(n(O(o), "y") - n(w, "y")) < n(w, "h")) clash = true;
      boolean on = false; for (int i = 0; i < count("blocks"); i++) if (pointInPolyAny(pts(i), x, n(w, "y"))) on = true;
      if (clash || !on) continue; Map<String, Object> c = O(Js.clone(w)); c.put("x", x); list("windows").add(c); win = count("windows") - 1; return "";
    }
    return "No room beside that window";
  }
  String dupCannon() {
    Map<String, Object> m = item("mounts", selMount); if (m == null) return "Select a cannon first (Cannons tool)"; if (count("mounts") >= MAX_MOUNTS) return "Cannon limit reached (" + MAX_MOUNTS + ")";
    sync(); Band bd = m.get("band") != null ? td.bands.get((int) n(m, "band")) : null;
    for (int k = 1; k <= 60; k++) for (int dir : new int[] { 1, -1 }) {
      double x = n(m, "x") + dir * 5 * k, y; if (bd != null) y = Bands.yAt(bd, x); else { double[] t = topAt(x); if (t == null) continue; y = t[0]; }
      if (bd != null && !inHull(x, y)) continue;
      LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", x); nm.put("y", y); nm.put("type", n(m, "type")); if (m.get("band") != null) nm.put("band", m.get("band"));
      if (!mountCheck(nm).isEmpty()) continue;
      list("mounts").add(nm); selMount = count("mounts") - 1; return "";
    }
    return "No room beside that cannon";
  }
  String dupPaint() {
    Map<String, Object> p = item("paint", psel); if (p == null) return "Select a paint block first (Paint tool)"; if (count("paint") >= MAX_PAINT) return "Paint block limit reached (" + MAX_PAINT + ")";
    Map<String, Object> c = O(Js.clone(p)); double[][] P = ppts(psel); for (double[] q : P) { q[0] += 8; q[1] += 8; } c.put("pts", Js.ptsList(P)); list("paint").add(c); psel = count("paint") - 1; return "";
  }

  // ---- copy / paste (Ctrl+C copies the selected piece, Ctrl+V puts a copy where the mouse is)
  @Override public boolean delMast() { if (!isRigTool(tool)) return false; if (mast(selMast) != null) { pushUndo(snap()); dropMast(selMast); selMast = -1; refresh(true); } else flash("Click a mast or sail first, then delete it"); return true; }
  String clipKind; String clipJson;
  @Override public void copySelected() {
    if (galOpen || ig.on) return; settleDrag();
    if (isMulti()) { flash("Copy works on one piece at a time (use D to duplicate a group)"); return; }
    String k = null; Object it = null;
    if (isRigTool(tool) && mast(selMast) != null) { k = "masts"; it = mast(selMast); }
    else if (tool.equals("mount") && item("mounts", selMount) != null) { k = "mounts"; it = item("mounts", selMount); }
    else if (tool.equals("bands") && item("bands", band) != null) { k = "bands"; it = item("bands", band); }
    else if (tool.equals("rail") && item("rails", rsel) != null) { k = "rails"; it = item("rails", rsel); }
    else if (tool.equals("win") && item("windows", win) != null) { k = "windows"; it = item("windows", win); }
    else if (tool.equals("paint") && item("paint", psel) != null) { k = "paint"; it = item("paint", psel); }
    else if (blk(sel) != null) { k = "blocks"; it = blk(sel); }
    if (k == null) { flash("Select something first, then Ctrl+C"); return; }
    clipKind = k; clipJson = Js.str(it); flash("Copied (Ctrl+V pastes it at the mouse)");
  }
  @Override public void pasteAtMouse(double mx, double my) {
    if (galOpen || ig.on) return; settleDrag(); if (clipKind == null) { flash("Nothing copied yet (Ctrl+C)"); return; }
    sync(); double[] at = dinv(mx, my); Map<String, Object> c = O(Js.parse(clipJson)); String snap = snap(); String bad = null;
    switch (clipKind) {
      case "blocks": {
        if (count("blocks") >= MAX_BLOCKS) { bad = "Block limit reached (" + MAX_BLOCKS + ")"; break; }
        double[][] src = Js.pts(c.get("pts")); double cx = 0, cy = 0; for (double[] q : src) { cx += q[0]; cy += q[1]; } cx /= src.length; cy /= src.length; boolean ok = false;
        ArrayList<double[]> offs = new ArrayList<>(); for (int ox = -200; ox <= 200; ox += 6) for (int oy = -150; oy <= 150; oy += 6) offs.add(new double[] { ox, oy }); offs.sort((p, q) -> Double.compare(Math.hypot(p[0], p[1]), Math.hypot(q[0], q[1])));
        for (double[] o : offs) { double[][] P = new double[src.length][]; for (int i = 0; i < P.length; i++) P[i] = new double[] { src[i][0] - cx + at[0] + o[0], src[i][1] - cy + at[1] + o[1] }; P = normalizePoly(P); if (!okBlock(-1, P, false, Js.b(c, "st"))) continue;
          boolean touch = false, over = false; for (int i = 0; i < count("blocks"); i++) { double g = partsGap(P, pts(i)); if (g <= 3) touch = true; if (g < -3) over = true; } if (!touch || over) continue;
          c.put("pts", Js.ptsList(P)); blocks().add(c); sel = count("blocks") - 1; ok = true; break; }
        if (!ok) bad = "No room for that block here: it must touch the hull without overlapping it (move the mouse next to the ship)"; break; }
      case "mounts": {
        if (count("mounts") >= MAX_MOUNTS) { bad = "Cannon limit reached (" + MAX_MOUNTS + ")"; break; }
        Band bd = c.get("band") != null && (int) n(c, "band") < td.bands.size() ? td.bands.get((int) n(c, "band")) : null; double y; boolean ok = false;
        for (int k = 0; k <= 60 && !ok; k++) for (int dir : new int[] { 1, -1 }) { double x = at[0] + dir * 5 * k; if (bd != null) y = Bands.yAt(bd, x); else { double[] t = topAt(x); if (t == null) continue; y = t[0]; } if (bd != null && !inHull(x, y)) continue;
          LinkedHashMap<String, Object> nm = new LinkedHashMap<>(); nm.put("x", x); nm.put("y", y); nm.put("type", n(c, "type")); if (c.get("band") != null) nm.put("band", c.get("band")); if (!mountCheck(nm).isEmpty()) continue; list("mounts").add(nm); selMount = count("mounts") - 1; ok = true; break; }
        if (!ok) bad = "No spot for a cannon near the mouse (put it over a deck or a gun band)"; break; }
      case "masts": {
        boolean flt = isRopeSail(c) || rg(c).equals("sprittop"); c.put("x", at[0]); if (flt) c.put("y", at[1]); else { double[] t = topAt(at[0]); if (t == null) { bad = "A mast needs a deck under the mouse"; break; } c.put("y", t[0]); }
        masts().add(c); selMast = masts().size() - 1; break; }
      case "bands": { if (hullSpan(at[1]) == null) { bad = "No hull at that height for a band"; break; } c.put("y", Math.round(at[1])); list("bands").add(c); band = count("bands") - 1; break; }
      case "rails": { double len = n(c, "x1") - n(c, "x0"), x0 = at[0] - len / 2; if (Math.abs(x0) > limX || Math.abs(x0 + len) > limX) { bad = "Too far out for a balustrade"; break; } c.put("x0", x0); c.put("x1", x0 + len); list("rails").add(c); rsel = count("rails") - 1; break; }
      case "windows": { boolean on = false; for (int i = 0; i < count("blocks"); i++) if (pointInPolyAny(pts(i), at[0], at[1])) on = true; if (!on) { bad = "A window needs hull under the mouse"; break; } c.put("x", Math.round(at[0])); c.put("y", Math.round(at[1])); list("windows").add(c); win = count("windows") - 1; break; }
      case "paint": { double[][] P = Js.pts(c.get("pts")); double cx = 0, cy = 0; for (double[] q : P) { cx += q[0]; cy += q[1]; } cx /= P.length; cy /= P.length; for (double[] q : P) { q[0] += at[0] - cx; q[1] += at[1] - cy; } c.put("pts", Js.ptsList(P)); list("paint").add(c); psel = count("paint") - 1; break; }
      default: bad = "Cannot paste that";
    }
    if (bad != null) { d = O(Js.parse(snap)); sync(); flash(bad); return; }
    String after = snap(); d = O(Js.parse(snap)); pushUndo(snap); d = O(Js.parse(after)); refresh(true); flash("Pasted");
  }

  // ---- host buttons of the left panel
  @Override public void hostButtons(Yui y) {
    y.head("FLIP / MULTI");
    if (y.btn("FLIP left-right (hull / structure / paint / bands)", Yui.BLUE2, false)) flipSelected("h");
    if (y.btn("FLIP up-down", Yui.BLUE2, false)) flipSelected("v");
    int sg = y.grid(new String[] { "Size -10%", "Size +10%", "Size x0.5", "Size x1.5" }, 2, -1); if (sg == 0) scaleSelected(0.9); if (sg == 1) scaleSelected(1.1); if (sg == 2) scaleSelected(0.5); if (sg == 3) scaleSelected(2);
    if (y.btn(multiOn ? "MULTI-SELECT ON (M)" : "MULTI-SELECT off (M)", multiOn ? Yui.GREEN : Yui.BLUE2, false)) toggleMulti();
    if (y.btn(rigHide ? "RIGGING hidden (click to show)" : "RIGGING shown (click to hide)", rigHide ? Yui.BLUE2 : Yui.GREEN, false)) { rigHide = !rigHide; flash(rigHide ? "Masts, sails and ropes are hidden while you edit the hull (the Rigging tools show them again)" : "Masts, sails and ropes shown"); }
    if (y.btn("CUTAWAY (decks, beams, crew quarters)", new double[] { 138, 90, 26 }, false)) ig.enter();
    if (y.btn("LAYERS (side views across the ship)", new double[] { 40, 110, 130 }, false)) ig.enter();
    if (y.btn("BODY PLAN (hull cross-sections)", new double[] { 40, 90, 110 }, false)) { settleDrag(); sec.enter(); }
    if (y.btn("ARTILLERY FORGE (design and cast cannons)", new double[] { 150, 62, 30 }, false)) fg.enter();
    int g = y.grid(new String[] { "Undo (Ctrl+Z / " + K_UNDO + ")", "Fit ship (" + K_FIT + ")", "Zoom +", "Zoom -" }, 2, -1);
    if (g == 0) undo(); if (g == 1) fitView(); if (g == 2) zoomAt(1.3, areaCx(), 380); if (g == 3) zoomAt(1 / 1.3, areaCx(), 380);
    int vg = y.grid(new String[] { "SIDE view", "BOW view", "STERN view", "PLANS" }, 4, -1);
    if (vg >= 0) { double cxw = vg == 0 ? 0 : vg == 3 ? 0 : endCx(vg == 2), cyw = vg == 0 ? 0 : vg == 3 ? Plans.boxCy(0) + Plans.ph() : OFF_Y; zoom = vg == 0 ? 0.12 : vg == 3 ? 0.11 : 0.22; ox = areaCx() - cxw * zoom; oy = 380 - cyw * zoom; }
    if (y.btn("DUPLICATE selected (D)", Yui.GREEN, false)) duplicateSelected();
    if (y.btn("SHIP GALLERY (save / load)", Yui.GREEN, false)) { settleDrag(); galOpen = true; galMsg = ""; sure.clear(); }
    if (y.btn(newSure ? "Not in gallery! Click again" : "NEW SHIP (clean hull)", new double[] { 122, 90, 47 }, false)) {
      boolean saved = false; String cur = snap(); for (Dsg.Ship s : gal.ships) if (Js.str(s.design).equals(cur)) saved = true;
      if (!saved && !newSure) { newSure = true; newSureAt = System.currentTimeMillis(); }
      else { newSure = false; loadShip(Dsg.blankDesign(), "New ship: clean hull. The old one is in Undo (U), or in the gallery if you saved it"); }
    }
    if (newSure && System.currentTimeMillis() - newSureAt > 4000) newSure = false;
  }
  long newSureAt;
  void loadShip(Map<String, Object> nd, String msg) {
    settleDrag(); pushUndo(snap()); String keep = undo.get(undo.size() - 1); setDesign(nd); undo.add(0, keep); if (undo.size() > 40) undo.remove(0);
    ArrayList<String> u = new ArrayList<>(undo); undo.clear(); undo.addAll(u); refresh(true); fitView(); if (msg != null) flash(msg);
  }

  // ---- the info panel (js: dockInfo; the float analysis arrives with the float-test stage)
  public String infoText(boolean[] ok) {
    if (fort != null) return ft.info(ok);
    // everything below that depends only on the design is worked out once per change, not once per frame
    if (derive() || icPr == null) { icPr = Dsg.problems(d, td); icAc = Dsg.ammoCapacity(d);
      icHang = 0; for (boolean v : cAtt.paint) if (!v) icHang++; for (boolean v : cAtt.rails) if (!v) icHang++; for (boolean v : cAtt.ropes) if (!v) icHang++;
      icNb = 0; for (boolean v : cBattIn) if (!v) icNb++; icMp = Dsg.mountProblem(d); }
    if (cKey != null && !cKey.equals(icBuryKey)) { icBuryKey = cKey;
      StringBuilder bu = new StringBuilder(); int nbu = 0;      // structure blocks that lie (almost) inside the hull or another block: they add nothing but weight and clutter in the cutaway
      for (int i = 0; i < td.blocks.size(); i++) { Block bi = td.blocks.get(i); if (!bi.st || bi.pts == null || bi.pts.length < 3) continue; double[] bb = bbox(bi.pts); int in = 0, tot = 0;
        for (int gx = 0; gx < 14; gx++) for (int gy = 0; gy < 14; gy++) { double x = bb[0] + (gx + 0.5) / 14 * (bb[2] - bb[0]), y = bb[1] + (gy + 0.5) / 14 * (bb[3] - bb[1]); if (!Geo.pointInPolyAny(bi.pts, x, y)) continue; tot++;
          for (int j = 0; j < td.blocks.size(); j++) { if (j == i || td.blocks.get(j).pts == null) continue; if (j > i && td.blocks.get(j).st) continue; if (Geo.pointInPolyAny(td.blocks.get(j).pts, x, y)) { in++; break; } } }
        if (tot > 20 && in > 0.85 * tot) { nbu++; if (nbu <= 3) bu.append("block ").append(i + 1).append(" (").append(Math.round(100.0 * in / tot)).append("% inside)  "); } }
      int nw = 0; StringBuilder wl = new StringBuilder();       // furniture, beds and stairs standing inside the solid wood wall of the hull: they must be moved in
      for (int i = 0; i < td.furn.size(); i++) { Design.Furn f = td.furn.get(i); Furniture.Type ft = Furniture.of(f.t); if (ft == null || ft.hang) continue; if (!td.inFree(f.x - ft.w * 0.4, f.y - 3) || !td.inFree(f.x + ft.w * 0.4, f.y - 3)) { nw++; if (wl.length() < 60) wl.append("furniture ").append(i + 1).append("  "); } }
      for (int i = 0; i < td.beds.size(); i++) { Design.Bed bd = td.beds.get(i); if (!td.inFree(bd.x, bd.y - 3)) { nw++; if (wl.length() < 60) wl.append("bed ").append(i + 1).append("  "); } }
      for (int i = 0; i < td.stairs.size(); i++) { Design.Stair st = td.stairs.get(i); if (!td.inFree(st.x0, st.y0 - 2) || !td.inFree(st.x1, st.y1 - 2)) { nw++; if (wl.length() < 60) wl.append("stair ").append(i + 1).append("  "); } }
      String wallNote = nw == 0 ? "" : "NOTE: " + nw + " item(s) stand inside the solid hull wall: " + wl + "- move them in, or make the wall thinner (the hull thickness slider).\n";
      icBury = wallNote + (nbu == 0 ? "" : "NOTE: " + nbu + " structure block(s) lie almost fully inside the hull or another block: " + bu + "- they only add weight and a mess of outlines in the cutaway. Delete them, or redraw them as paint (decoration).\n"); }

    StringBuilder sb = new StringBuilder(); Dsg.Problems pr = icPr; int[] ac = icAc;
    sb.append("Blocks ").append(count("blocks")).append("/").append(MAX_BLOCKS).append("   Cannons ").append(count("mounts")).append("/").append(MAX_MOUNTS).append('\n');
    int nm = 0, ns = 0; for (Mast k : td.masts) if (!(k.rig.equals("square") || k.rig.equals("lateen") || k.rig.equals("gaff"))) ns++; else nm++;
    if (!td.masts.isEmpty()) sb.append("Masts ").append(nm).append("/").append(MAX_MASTS).append("   Special sails ").append(ns).append("/").append(MAX_SPECIAL).append(count("windows") > 0 ? "   Windows " + count("windows") + "/" + MAX_WINDOWS : "").append('\n');
    else if (count("windows") > 0) sb.append("Windows ").append(count("windows")).append("/").append(MAX_WINDOWS).append('\n');
    int hang = icHang, nb = icNb;
    if (hang > 0) sb.append("WARNING: ").append(hang).append(" part(s) hang in the air (red) and fall off at sea.\n");
    { int po = paintOut().size(); if (po > 0) sb.append("WARNING: ").append(po).append(" paint block(s) stick out of the hull (red outline): the overhang is cut off. You can keep going.\n"); }
    if (icBury != null && !icBury.isEmpty()) sb.append(icBury);
    if (nb > 0) sb.append("WARNING: ").append(nb).append(" battery(ies) stick out of the hull (red): they hold nothing.\n");
    sb.append("Ammo space ").append(ac[3]).append("  (batteries ").append(ac[0]).append(", structures ").append(ac[1]).append(", base ").append(ac[2]).append(")\n\n");
    Analysis.Result an = analysis(); boolean fresh = anKey != null && anKey.equals(anNow); String al = anLine(); if (!al.isEmpty()) sb.append(al).append('\n');
    if (an != null) { sb.append("Cost ").append(an.cost).append(" gold\nMass ").append(String.format(Locale.ROOT, "%.2f", an.mass)).append("   Max buoyancy ").append(String.format(Locale.ROOT, "%.2f", an.disp)).append('\n'); }
    sb.append('\n');
    String status; ok[0] = true; boolean floatOk = false;
    if (pr.empty) { status = "Add a block to start"; ok[0] = false; }
    else if (pr.disconnected) { status = "DISCONNECTED: blocks must touch"; ok[0] = false; }
    else if (pr.overlap) { status = "OVERLAPPING blocks"; ok[0] = false; }
    else if (pr.folded) { status = "TWISTED " + pr.foldWhy + "\nUntwist it before sailing."; ok[0] = false; }
    else if (an == null) { status = "Testing the ship in calm water..."; ok[0] = false; }
    else if (an.fully) { status = "SINKS: completely underwater!\nIn a run this loses instantly."; ok[0] = false; }
    else if (an.capsized) { status = "CAPSIZES (too top-heavy)"; ok[0] = false; }
    else if (!an.floats) { status = "Unstable / still sinking"; ok[0] = false; }
    else if (an.capsizesUnderSail) { status = "TOO MUCH SAIL: capsizes under full sail\n(less sail area, or add ballast/beam)"; ok[0] = false; }
    else { status = "SEAWORTHY"; floatOk = true; }
    sb.append(fresh || an == null ? "" : "OLD RESULT (re-testing "+Math.round(anProg * 100)+"%): ").append(status).append('\n');
    if (an != null && !pr.empty && !pr.disconnected && !pr.overlap) sb.append(String.format(Locale.ROOT, "Freeboard %.0f px  draft %.0f px  list %.1f deg\n", an.freeboard, an.draft, an.tilt));
    if (an != null && an.floats && !td.masts.isEmpty()) sb.append("Sail area ").append(Math.round(an.sailArea / 100) / 10.0).append("k px2   heel under sail ").append(String.format(Locale.ROOT, "%.0f", an.heel)).append(" deg\n");
    if (an != null && an.floats && an.heel > 35 && !an.capsizesUnderSail) sb.append("Heels heavily under full sail\n");
    if (an != null && an.floats && td.masts.isEmpty()) sb.append("No masts: oars only (slow)\n");
    if (an != null && an.floats && an.freeboard < 14) sb.append("Warning: nearly awash, waves may swamp it\n");
    if (an != null) for (int i : an.unrigged) {
      int sn = i < an.snapped.length ? an.snapped[i] : 0, tot = i < an.ropeN.length ? an.ropeN[i] : 0; Double need = an.needRg.get(i);
      sb.append("Mast ").append(i + 1).append(" TOPPLES in a strong gust!\n ").append(sn > 0 ? sn + " of " + tot + " ropes snap under the load, one after another, so more ropes alone do not help. " + (need != null ? "Select this mast and set Rigging to x" + (need == Math.rint(need) ? String.valueOf((int) (double) need) : String.valueOf(need)) + " or more." : "Even the thickest rigging will not hold it: shorten the mast or the sails, or use more tiers of ropes on both sides.") : "(more/higher stays on both sides, thicker rigging)").append('\n');
    }
    if (an != null) for (int i = 0; i < an.rigLoad.length; i++) if (an.rigLoad[i] >= 0.6 && an.rigLoad[i] < 1) sb.append("Mast ").append(i + 1).append(": rigging at ").append(Math.round(an.rigLoad[i] * 100)).append("% of breaking load\n");
    if (an != null) for (double[] sl : an.slack) sb.append("Mast ").append((int) sl[0] + 1).append(": sails not tied at every lower corner, ").append(Math.round(sl[1] * 100)).append("% power\n");
    if (count("mounts") == 0) sb.append("No cannons yet: use the Cannons tool\n");
    Nav qn = quarters(); String qp = pr.empty ? "" : qn.problem(); sb.append("Crew ").append(qn.crewCount()).append(" (").append(td.beds.size()).append(" bunk beds, ").append(td.stairs.size()).append(" stairs)\n");
    if (!qp.isEmpty()) sb.append("CREW QUARTERS: ").append(qp).append(" (Interior mode)\n");
    sb.append("\n").append(toolInfo());
    String mp = icMp; if (!mp.isEmpty()) sb.append("\nGUNS: ").append(mp);
    canSail = floatOk && fresh && mp.isEmpty() && !pr.empty && !pr.disconnected && !pr.overlap && !pr.folded && count("mounts") > 0 && qp.isEmpty();
    return sb.toString();
  }
  String icKey; Dsg.Problems icPr; int[] icAc; int icHang, icNb; String icMp, icBury = "", icBuryKey;
  public boolean canSail;
  // ---- the float test: runs on a worker thread so dragging never stalls; the result belongs to the design text it was made from
  public static boolean SYNC_ANALYSIS = false;
  Analysis.Result anRes; String anKey, anNow, anBusy; volatile Analysis.Result anDone; volatile String anDoneKey;
  volatile int anTicket; volatile double anProg; volatile String anPhase = ""; long anStart; String anLast = "";
  static final java.util.concurrent.ExecutorService POOL = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "float-test"); t.setDaemon(true); return t; });
  /** The float test runs on a worker. A newer edit cancels the running test (it checks every few steps) and replaces anything still waiting, so the tests never pile up behind each other. */
  Analysis.Result analysis() {
    String key = Js.str(d); anNow = key;
    if (anDone != null) { anRes = anDone; anKey = anDoneKey; anDone = null; anBusy = null; anLast = anRes == null ? "" : "last test took " + String.format(Locale.ROOT, "%.1f", anRes.totalMs / 1000.0) + " s"; }
    if (key.equals(anKey) || key.equals(anBusy) || td.blocks.isEmpty() || (drag != null && System.nanoTime() - anStart < 350e6)) return anRes;   // while dragging, a fresh test starts at most every 0.35 s (the running one is cancelled)
    final Design copy; try { copy = Design.parse(Js.str(d)); } catch (RuntimeException e) { return anRes; }
    if (SYNC_ANALYSIS) { anRes = Analysis.analyze(copy, true); anKey = key; return anRes; }
    final int tk = ++anTicket; anBusy = key; anProg = 0; anPhase = "waiting"; anStart = System.nanoTime();
    POOL.execute(() -> {
      if (tk != anTicket) return;                                                   // a newer edit already replaced this one
      Analysis.Result r; try { r = Analysis.analyze(copy, true, new Analysis.Ctl() { public boolean cancelled() { return tk != anTicket; } public void progress(double f, String ph) { if (tk == anTicket) { anProg = f; anPhase = ph; } } }); } catch (RuntimeException e) { r = null; }
      if (tk != anTicket) return;                                                   // cancelled: nothing to publish
      anDoneKey = r != null ? key : null; anDone = r != null ? r : anRes; });
    return anRes;
  }
  /** one line that always says what the float test is doing: running (with a bar and the elapsed time), waiting for the drag to end, or done */
  String anLine() {
    boolean busy = anBusy != null && !anBusy.equals(anKey);
    if (busy) { int n = (int) Math.round(anProg * 12); StringBuilder b = new StringBuilder("["); for (int i = 0; i < 12; i++) b.append(i < n ? '#' : '.'); double el = (System.nanoTime() - anStart) / 1e9; String sp = "|/-\\".substring((int) (el * 6) % 4, (int) (el * 6) % 4 + 1);
      return "Float test " + sp + " " + b + "] " + Math.round(anProg * 100) + "%  " + anPhase + "  " + String.format(Locale.ROOT, "%.1f", el) + " s"; }
    if (anKey != null && anKey.equals(anNow) && anRes != null) return "Float test: up to date (" + anLast.replace("last test took ", "took ") + ")";
    return "";
  }
  String toolInfo() {
    StringBuilder sb = new StringBuilder(); Map<String, Object> b = blk(sel);
    switch (tool) {
      case "edit": {
        if (b != null) { int ti = b.get("tex") != null ? (int) n(b, "tex") : MATS.get(s(b, "mat", "oak")).tex; sb.append("Look: ").append(ti >= 0 && !Art.WOOD.isEmpty() ? Art.wood(ti).name + (Art.woodVert(ti) ? ", planks standing" : "") + (texSplit(ti)[0] == WOOD_N ? "" : " wood") : "flat colour").append(b.get("tint") != null ? ", tinted" : "").append('\n'); }
        sb.append(b != null ? "Block " + (sel + 1) + ": " + MATS.get(s(b, "mat", "oak")).name + ", " + pts(sel).length + " vertices, " + Math.round(Math.abs(polyArea(pts(sel))) / 100) / 10.0 + "k px2\nDrag a white dot = reshape.\nDrag an orange square = stretch.\nDrag the middle = move." : "Click a block to select it."); break; }
      case "struct": sb.append(b != null && Js.b(b, "st") ? "Structure " + (sel + 1) + ": " + MATS.get(s(b, "mat", "oak")).name + ", " + pts(sel).length + " vertices, weighs like hull.\nUse 'Edit this structure' to reshape it." : "Structures: " + spreset + " selected.\nClick near the hull to hang one there (touching, not overlapping).\nClick a structure to select it."); break;
      case "batt": { int[] c = Dsg.ammoCapacity(d); Map<String, Object> r = item("batts", bsel);
        sb.append("Ammo capacity: ").append(c[3]).append(" units  (batteries ").append(c[0]).append(", structures ").append(c[1]).append(", racks ").append(c[2]).append(")\nBatteries ").append(count("batts")).append("/").append(MAX_BATTS);
        if (r != null) sb.append("\nSelected: ").append((int) (n(r, "x1") - n(r, "x0"))).append(" x ").append((int) (n(r, "y1") - n(r, "y0"))).append(" px = ").append(Math.round((n(r, "x1") - n(r, "x0")) * (n(r, "y1") - n(r, "y0")) / BATT_PX)).append(" units");
        sb.append("\nSpace per piece (units): "); for (int i = 0; i < Data.AMMO_ITEMS.length; i++) sb.append(i == 0 ? "" : ", ").append(Shop.AMMO_NAMES_PUB[i].toLowerCase()).append(' ').append(Data.AMMO_META[i][0]);
        if (r != null) { double m2 = (n(r, "x1") - n(r, "x0")) * (n(r, "y1") - n(r, "y0")) / (Data.PX_PER_M * Data.PX_PER_M); sb.append("\nThis battery is ").append(String.format(Locale.ROOT, "%.1f", m2)).append(" m2; if filled with one kind alone: round ").append(Data.packCount(0, m2)).append(", heavy ").append(Data.packCount(1, m2)).append(", mortar ").append(Data.packCount(4, m2)).append(", mallet ").append(Data.packCount(9, m2)); } break; }
      case "rail": { Map<String, Object> r = item("rails", rsel); sb.append("Balustrades ").append(count("rails")).append("/").append(MAX_RAILS).append(" (no weight)\n");
        if (r != null) sb.append("Selected: ").append((int) (n(r, "x1") - n(r, "x0"))).append(" px long, pillars ").append((int) n(r, "h")).append(" px, every ").append((int) n(r, "sp")).append(" px, ").append(s(r, "col", ""));
        else sb.append("Click a deck / castle top and drag along it.\nNew ones copy the last style used."); break; }
      case "paint": { Map<String, Object> p = item("paint", psel); sb.append("Paint blocks ").append(count("paint")).append("/").append(MAX_PAINT).append(" (no weight)\n");
        if (p != null) sb.append("Selected: ").append(p.get("tex") != null && n(p, "tex") >= 0 && !Art.WOOD.isEmpty() ? Art.wood((int) n(p, "tex")).name + " wood" : MATS.get(s(p, "mat", "oak")).name + " colour").append(p.get("tint") != null ? ", tinted" : "").append(", ").append(pts(psel) == null ? 0 : ppts(psel).length).append(" vertices, ").append(n(p, "z", 1) == 0 ? "behind" : "in front of").append(" the hull.\n");
        sb.append(pmode.equals("addv") ? "Click an edge to add a vertex." : pmode.equals("delv") ? "Click a vertex to remove it." : "Click empty space = new " + ppreset + " (Shift+click: on top of others). Drag dots / squares / the middle."); break; }
      case "addv": sb.append("Click a block edge to add a vertex."); break;
      case "delv": sb.append("Click a vertex to remove it."); break;
      case "win": { Map<String, Object> w = item("windows", win);
        sb.append(w != null ? "Window " + (win + 1) + ": " + (cp.draw.WinArt.isNew((int) n(w, "s")) ? cp.draw.WinArt.name((int) n(w, "s") - cp.draw.WinArt.FIRST) : Art.WIN.isEmpty() ? "" : Art.WIN.get(Math.max(0, Math.min(Art.WIN.size() - 1, (int) n(w, "s")))).name) + (Js.b(w, "fl") ? " (mirrored)" : "") + ", " + (int) n(w, "w") + " x " + (int) n(w, "h") + " px\nDrag it to move. Buttons change size / style.\n'Make a row' copies it across the hull (a stern gallery).\nIt is lost with the block it sits on." : "Click the hull to put a window (sterncastle, gallery, cabin).\nA new window copies the size and style of the last one.\nWindows are decoration: they add no weight and do not weaken the hull."); break; }
      case "bands": { Map<String, Object> bd = item("bands", band);
        if (bd == null) sb.append("Click the hull to add a band; click a band to select it, drag to move it.");
        else { int k = bandKind(bd); sb.append("Band ").append(band + 1).append(" [").append(KIND_NAMES[k]).append("]: ").append(isTrim(bd) && !Art.TRIM.isEmpty() ? Art.TRIM.get((int) n(bd, "trim")).name : bd.get("tex") != null && n(bd, "tex") >= 0 && !Art.WOOD.isEmpty() ? Art.wood((int) n(bd, "tex")).name + " wood" : "colour " + ((int) n(bd, "c") + 1)).append(bd.get("tint") != null ? " (tinted)" : "").append(", ").append((int) n(bd, "t")).append(" px thick");
          if (n(bd, "cv", 0) != 0 || bd.get("cf") != null) sb.append(", curve stern ").append((int) n(bd, "cv", 0)).append(" / bow ").append((int) (bd.get("cf") != null ? n(bd, "cf") : n(bd, "cv", 0)));
          sb.append("\nDrag the band up / down to move it; Ctrl+click removes it."); }
        break; }
      case "mount": { Data.Cannon g = CANNONS[gun];
        sb.append("Click deck: new ").append(g.name).append(".\nMass ").append(g.mass).append("  hp ").append(g.hp).append("  power x").append(g.dmg).append("  shot x").append(g.cal).append("  speed x").append(g.spd).append("  reload x").append(g.reload).append("\nElevation ").append((int) g.eMin()).append("-").append((int) g.eMax()).append(" deg").append(g.decks > 1 ? "  needs " + (int) g.decks + " decks of hull" : "")
          .append("\nClick on a side band: gun port (not mortar/basilisk, band thick enough)\nClick a cannon: select it; Del or the button removes it."); break; }
      default: sb.append(rigInfo()); break;
    }
    return sb.toString();
  }

  // ---- one frame
  /** step the editor with this frame's input */
  public void update(double dt) {
    frameNo++;
    HMIN = 36 / Math.max(0.05, zoom);
    layout();
    if (flash > 0) flash -= dt; if (blocked > 0) blocked -= dt;
    if (host != null) { String[] got = host.takeImports(); if (got != null && got.length > 0) { Forge.imported = 0; int added = host.importPaths(gal, got); if (Forge.imported > 0) flash("Imported " + Forge.imported + " gun design(s) into the artillery forge"); thumbs.clear(); galOpen = true; galMsg = added > 0 ? "Imported " + added + " new or newer ship(s) from " + got.length + " file(s)" : "Nothing new in the " + got.length + " file(s) (already in the gallery, or not ship files)"; } }
    in.textFocus = Yui.focusId != null;
    if (fg.on) { fg.update(dt); return; }
    if (!ig.on && Lay.onOther(d)) Lay.setActive(d, Lay.center(d));       // only the cutaway editor looks at another layer
    if (sec.on) { sec.update(dt); return; }
    if (pl.on) { pl.update(dt); return; }
    if (wikiOn) { wk.enter(); wk.update(dt); return; }
    if (sailWikiOn) { sw.enter(); sw.update(dt); return; }
    if (weaponWikiOn) { ww.enter(); ww.update(dt); return; }
    if (pdrag == 0 && in.pressed && !galOpen && Yui.menu == null && !ig.on) { if (Ui.in(in.mx, in.my, RX - 8, PY, 10, PH)) { pdrag = 2; in.pressed = false; } }
    if (pdrag != 0) {
      if (!in.down) pdrag = 0;
      else { double c0 = areaCx();
        if (pdrag == 1) LW = Math.max(PMIN, Math.min(Math.min(PMAX, RX - LX - MAIN_MIN), in.mx - LX + 3)); else { RW = Math.max(PMIN, Math.min(Math.min(PMAX, 1272 - LX - LW - MAIN_MIN), 1272 - in.mx + 3)); RX = 1272 - RW; }
        ox += areaCx() - c0; }
      uiHover = true; return;
    }
    boolean overUi = Ui.in(in.mx, in.my, 0, 0, 1280, PY) || Ui.in(in.mx, in.my, 0, 720 - SBAR - 4, 1280, SBAR + 4) || Ui.in(in.mx, in.my, LX, PY, LW + 8, PH) || Ui.in(in.mx, in.my, RX - 8, PY, RW + 8, PH) || Ui.in(in.mx, in.my, RX, PY, RW, PH) || Yui.menuHit(in.mx, in.my); uiHover = overUi || galOpen;
    if (galOpen) { drag = null; Yui.menu = null; return; }
    if (ctxAuto && Yui.menu == null) { ctxAuto = false; multiOn = false; ms = new MS(); infoKey = ""; }
    boolean swallow = false;
    if (Yui.menu != null && in.pressed && !overUi) { Yui.menu = null; swallow = true; }
    boolean I = ig.on, H = I && ig.hullTool();          // H: the interior editor's hull tool uses the normal hull handlers
    if (in.rpressed && !overUi && !I) { settleDrag(); openContext(); swallow = true; }
    if (in.wheel != 0 && !uiHover) zoomAt(Math.pow(1.0015, in.wheel * ZOOMK), in.mx, in.my);
    boolean panning = in.mid || (in.space && in.down);
    if (panning && panAt != null) { ox += in.mx - panAt[0]; oy += in.my - panAt[1]; } panAt = panning ? new double[] { in.mx, in.my } : null;
    double ps = 600 * PANK * dt; if (!in.textFocus) { if (in.left) ox += ps; if (in.right) ox -= ps; if (in.up) oy += ps; if (in.downKey) oy -= ps; }
    if (I) ig.tick(dt);
    if (in.key(K_FIT)) fitView();
    boolean mdown = in.down && !panning;
    if (mdown && !prevDown && !uiHover && !swallow) { pressAt = new double[] { in.mx, in.my }; dragLive = false; if (I && !H) ig.press(in.mx, in.my); else onPress(in.mx, in.my); }
    else if (mdown && (I && !H ? ig.dr != null : drag != null)) {
      if (!dragLive && pressAt != null && Math.hypot(in.mx - pressAt[0], in.my - pressAt[1]) >= DRAG_DEAD) dragLive = true;       // the hand shakes a pixel or two when it clicks: that must not move anything
      if (dragLive || pressAt == null) { if (I && !H) ig.drag(in.mx, in.my); else onDrag(in.mx, in.my); } }
    else if (!mdown && (I && !H ? ig.dr != null : drag != null)) { if (I && !H) ig.release(); else onRelease(); }
    prevDown = mdown;
    if (in.key((char) 46) || in.key((char) 8)) { if (I && !H) ig.delete(); else deleteSelected(); }
    if (!I && in.key(K_MULTI)) toggleMulti();
    if (in.ctrl && in.key('C')) { if (I && !H) ig.copy(); else copySelected(); } else if (in.ctrl && in.key('V')) { if (I && !H) ig.paste(dinv(in.mx, in.my)); else pasteAtMouse(in.mx, in.my); } else if ((in.ctrl && in.key('Z')) || in.key(K_UNDO)) undo();
    if (!I && !in.ctrl && in.key(K_DUP)) duplicateSelected(); if (I && !H && !in.ctrl && in.key(K_DUP)) ig.dup();
    if (I && in.key('F')) ig.flipKey();
    if (I && ig.tool.equals("room") && in.key((char) 13)) ig.closeRoom(td);
    if (in.key((char) 27)) { if (I && !H) ig.cancel(); else { sel = -1; psel = -1; rope = null; ropeSel = -1; } infoKey = ""; }
  }

  /** draw everything into ui (blueprint, panels, gallery) */
  public void draw(Ui ui) {
    lastUi = ui; layout();
    if (fg.on) { fg.draw(ui); return; }
    if (sec.on) { sec.draw(ui); return; }
    if (pl.on) { pl.draw(ui); return; }
    if (wikiOn) { wk.enter(); wk.draw(ui); return; }
    if (sailWikiOn) { sw.enter(); sw.draw(ui); return; }
    if (weaponWikiOn) { ww.enter(); ww.draw(ui); return; }
    GfxShip.NOFRAME = false;
    if (ig.on) {
      ig.draw(ui); ig.gui.draw(ui);
      Yui.drawMenu(ui, in); ig.pick(); return;
    }
    ui.rect(0, 0, 1280, 720, fort != null ? new double[] { 52, 96, 140 } : new double[] { 18, 52, 84 }, 255);
    drawBlueprint(ui);
    if (viewMode()) { ui.text(640, HDR + 12, 14, "VIEW MODE: pick any tool on the left to edit", new double[] { 255, 230, 140 }, true); }
    Yui l = new Yui(ui), r = new Yui(ui); boolean pr = in.pressed; double wh = in.wheel;
    if (galOpen) { in.pressed = pr; in.wheel = wh; drawGallery(ui); return; }
    double propH = Math.round(PH * 0.78); Yui.flat = true;
    drawShelf(ui);
    leftYui = l; l.scroll = leftScroll; propsPanel(l, RX, PY, RW, propH); leftScroll = l.scroll;
    rightPanel(r, RX, PY + propH + 6, RW, PH - propH - 6);
    Yui.flat = false;
    { double gx = RX - 5; boolean hot = Ui.in(in.mx, in.my, RX - 8, PY, 10, PH) || pdrag == 2; double[] c = hot ? Ui.BRASS_HI : Ui.RULE; ui.rect(gx - 1, PY + PH / 2 - 30, 5, 60, new double[] { 20, 12, 6 }, 230); ui.rect(gx, PY + PH / 2 - 28, 3, 56, c, hot ? 255 : 200); }
    drawHeader(ui); drawStatus(ui);
    Yui.drawMenu(ui, in);
    if ("ctx".equals(Yui.pickId)) { String k = Yui.pickKey; Yui.pickId = null; Yui.pickKey = null; contextPick(k); }
  }

  // ---- the right-click menu: what fits the thing under the cursor and the current selection
  static final String[][] CTX_TOOLS = {
    { "HULL", "edit", "Edit / stretch", "addv", "+ Vertex", "delv", "- Vertex", "struct", "Structures", "batt", "Batteries" },
    { "DECORATION & FITTINGS", "paint", "Paint blocks", "rail", "Balustrade", "mount", "Cannons", "bands", "Side bands", "win", "Windows", "anchor", "Anchors", "bell", "Bells", "sea", "Boats & cranes" },
    { "RIGGING", "mast", "Masts", "sprit", "Bowsprit rigs", "air", "Independent sails", "rope", "Ropes" } };
  void openContext() {
    sync(); double[] lp = dinv(in.mx, in.my); Object[] hit = msHit(lp, null);
    if (hit != null) {                                           // like Blender: right-click picks what is under the cursor (unless it is already in the selection)
      boolean already = ms.count() > 0 && msHit(lp, ms) != null;
      if (!already) { ms = new MS(); ms.g((String) hit[0]).add((Integer) hit[1]); }
      if (!multiOn && !tool.equals("multi")) { multiOn = true; ctxAuto = true; }       // only for this menu: it is switched off again when the menu closes
      infoKey = "";
    }
    Yui.Menu m = new Yui.Menu(); m.id = "ctx"; m.w = 232; int sc = ms.count();
    m.head(sc > 0 && isMulti() ? "SELECTION (" + sc + " item" + (sc == 1 ? "" : "s") + ")" : "SELECTION");
    m.item("multi", "Select multiple  (M)", isMulti());
    if (isMulti()) { m.item("all", "Select all", false); m.item("none", "Clear selection", false, sc > 0); }
    m.head("EDIT");
    m.item("dup", "Duplicate  (D)", false);
    m.item("del", "Delete  (Del)", false);
    m.item("scaleup", "Size +10% (selection)", false); m.item("scaledn", "Size -10% (selection)", false); m.item("fliph", "Flip left-right", false); m.item("flipv", "Flip up-down", false);
    m.item("undo", "Undo  (" + K_UNDO + ")", false, !undo.isEmpty()); m.item("fit", "Fit ship  (" + K_FIT + ")", false);
    if (fort != null) { m.head("TOOLS"); for (String[] g : WS_FORT) for (int i = 1; i < g.length; i += 2) m.item("tool:" + g[i], g[i + 1], tool.equals(g[i])); Yui.openMenu(m, in.mx + 4, in.my + 4); return; }
    for (String[] g : CTX_TOOLS) { m.head(g[0]); for (int i = 1; i < g.length; i += 2) m.item("tool:" + g[i], g[i + 1], tool.equals(g[i])); }
    m.head("VIEW"); m.item("tool:view", "View mode (hide guides)", tool.equals("view"));
    Yui.openMenu(m, in.mx + 4, in.my + 4);
  }
  boolean ctxAuto; double[] pressAt; boolean dragLive; static final double DRAG_DEAD = 5;       // a click that moves less than this many pixels is a click, not a drag
  void contextPick(String k) {
    if (ctxAuto && k.equals("multi")) { ctxAuto = false; return; }         // the player asked for multi-select himself: keep it
    if (k.startsWith("tool:")) { setTool(k.substring(5)); return; }
    switch (k) {
      case "multi": toggleMulti(); break;
      case "all": msSelectAll(); break;
      case "none": ms = new MS(); infoKey = ""; break;
      case "dup": duplicateSelected(); break;
      case "del": deleteSelected(); break;
      case "scaleup": scaleSelected(1.1); break;
      case "scaledn": scaleSelected(0.9); break;
      case "fliph": flipSelected("h"); break;
      case "flipv": flipSelected("v"); break;
      case "undo": undo(); break;
      case "fit": fitView(); break;
      default: break;
    }
  }
  Yui leftYui; public double leftScroll, rightScroll;
  /** the SHIP REPORT: counts and problems, and the starter-ship reset */
  void rightPanel(Yui y, double x, double yy, double w, double h) {
    y.scroll = rightScroll; y.begin(in, x, yy, w, h); y.head(fort != null ? "FORT REPORT" : "SHIP REPORT");
    boolean[] ok = { true }; String t = infoText(ok);
    y.hint(t, ok[0] ? new double[] { 174, 240, 184 } : new double[] { 255, 176, 160 }, 11.5);
    y.sep();
    if (fort != null) { y.end(); rightScroll = y.scroll; return; }
    if (y.btn("Reset to starter ship")) { Map<String, Object> st = host != null ? host.starter() : null; loadShip(st != null ? st : Dsg.blankDesign(), "Starter ship restored (Undo brings your ship back)"); }
    y.end(); rightScroll = y.scroll;
  }


  // ---- the main screen's chrome: header (workspace tabs, actions), tool shelf, properties, status bar
  public String ws = "HULL";
  static final String[][] WS = {
    { "HULL", "edit", "Edit / stretch", "addv", "+ Vertex (click edge)", "delv", "- Vertex (click point)", "struct", "Structures", "batt", "Batteries (ammo)", "multi", "Select several" },
    { "DECOR", "paint", "Paint blocks", "rail", "Balustrade", "beak", "Beakhead" },
    { "FITTINGS", "mount", "Cannons", "bands", "Side bands", "win", "Windows", "anchor", "Anchors", "bell", "Bells", "sea", "Boats & cranes", "ends", "Bow / stern dots" },
    { "RIGGING", "mast", "Masts", "sprit", "Bowsprit rigs", "air", "Free sails", "rope", "Ropes" },
    { "VIEW", "view", "View mode (hide guides)" } };
  static final String[][] WS_FORT = {
    { "STRUCTURE", "edit", "Edit / stretch", "addv", "+ Vertex (click edge)", "delv", "- Vertex (click point)", "multi", "Select several" },
    { "PARTS", "part", "Tower / wall / gatehouse" },
    { "DECOR", "paint", "Paint blocks", "rail", "Balustrade", "win", "Windows" },
    { "GUNS", "mount", "Cannons" },
    { "ISLAND", "fort", "Island, garrison, attack" },
    { "VIEW", "view", "View mode (hide guides)" } };
  String[][] wsList() { return fort != null ? WS_FORT : WS; }
  String[] wsGroup(String name) { for (String[] g : wsList()) if (g[0].equals(name)) return g; return wsList()[0]; }
  String wsOfTool(String t) { for (String[] g : wsList()) for (int i = 1; i < g.length; i += 2) if (g[i].equals(t)) return g[0]; return null; }
  /** a button of the chrome: a plate with a one-line label shrunk to fit; true when it was clicked */
  boolean cbtn(Ui ui, double x, double y, double w, double h, String label, double[] col, boolean on, double size) {
    if (Yui.TRACE != null) Yui.TRACE.add(new Object[] { label, x, y, w, h, true });
    boolean hot = Yui.menu == null && Ui.in(in.mx, in.my, x, y, w, h), down = hot && in.down; ui.plate(x, y, w, h, col, on, hot, down);
    double tw = Ui.textWidth(label, size); if (tw > w - 8) size = Math.max(7, size * (w - 8) / tw); ui.text(x + w / 2, y + h / 2 - size * 0.55, size, label, Ui.CREAM, true);
    if (hot && in.pressed) { in.pressed = false; return true; } return false;
  }
  void flatRect(Ui ui, double x, double y, double w, double h) { ui.rect(x, y, w, h, Ui.CHROME, 255); ui.rect(x, y, w, 1, Ui.RULE, 255); ui.rect(x, y + h - 1, w, 1, Ui.RULE, 255); ui.rect(x, y, 1, h, Ui.RULE, 255); ui.rect(x + w - 1, y, 1, h, Ui.RULE, 255); }
  void newShipClick() {
    boolean saved = false; String cur = snap(); for (Dsg.Ship s : gal.ships) if (Js.str(s.design).equals(cur)) saved = true;
    if (!saved && !newSure) { newSure = true; newSureAt = System.currentTimeMillis(); }
    else { newSure = false; loadShip(Dsg.blankDesign(), "New ship: clean hull. The old one is in Undo (U), or in the gallery if you saved it"); }
  }
  public void zoomTo(double k, double cx, double cy) { zoomAt(k, cx, cy); }
  @Override protected boolean busyDragging() { return super.busyDragging() || ig.isDragging(); }
  void drawHeader(Ui ui) {
    ui.rect(0, 0, 1280, HDR, Ui.CHROME, 255); ui.rect(0, HDR - 2, 1280, 2, Ui.RULE, 255); ui.rect(0, HDR - 4, 1280, 1, Ui.RULE_LO, 255);
    if (fort != null) { drawFortHeader(ui); return; }
    ui.heading(10, 8, 17, "SHIPYARD", Yui.TITLE, false);
    ui.text(132, 11, 11, "one editor: all tools are in the list on the left", Yui.HINT, false);
    String[] lab = { "UNDO", "FIT", "+", "-", "COPY", "GALLERY", "FORGE", newSure ? "SURE?" : "NEW", "LOBBY", canSail ? "SET SAIL" : "SET SAIL" };
    double[] wd = { 52, 40, 28, 28, 48, 68, 58, 48, 52, 78 }; double tot = 0; for (double w : wd) tot += w + 4; double bx = 1280 - 6 - tot + 4;
    if (Lay.has(d) && Lay.count(d) >= 2) {                          // one editor: the layer chooser is in both screens. This screen is the outside (the near wall layer); the arrow goes to the layers inside
      ui.rect(bx - 186, 4, 66, 26, new double[] { 22, 34, 54 }, 255); ui.text(bx - 153, 11, 11, "OUTSIDE", Yui.TITLE, true);
      if (cbtn(ui, bx - 116, 4, 112, 26, "INSIDE LAYERS >", new double[] { 138, 90, 26 }, false, 11)) { settleDrag(); ig.enter(); List<Integer> ord = Lay.order(d); if (ord.size() > 1) { Lay.setActive(d, ord.get(1)); refresh(false); } }
    } else if (cbtn(ui, bx - 90, 4, 86, 26, "CUTAWAY", new double[] { 138, 90, 26 }, false, 11)) { settleDrag(); ig.enter(); }       // the cutaway and the interior editor are one: see-through hull, decks, beams, stairs, rooms, side bands faint to line the decks up
    for (int i = 0; i < lab.length; i++) {
      double[] col = i == 9 ? (canSail ? new double[] { 168, 96, 26 } : new double[] { 70, 70, 78 }) : i == 6 ? new double[] { 150, 62, 30 } : i == 5 || i == 4 ? Yui.GREEN : Yui.BTN;
      if (cbtn(ui, bx, 4, wd[i], 26, lab[i], col, false, 11)) {
        switch (i) { case 0: undo(); break; case 1: fitView(); break; case 2: zoomAt(1.3, areaCx(), 365); break; case 3: zoomAt(1 / 1.3, areaCx(), 365); break; case 4: duplicateSelected(); break;
          case 5: settleDrag(); galOpen = true; galMsg = ""; sure.clear(); break; case 6: fg.enter(); break; case 7: newShipClick(); break; case 8: if (host != null) host.exit(); break;
          default: if (canSail && host != null) host.sail(O(Js.clone(d))); else flash("Fix the problems in the SHIP REPORT first"); break; }
      }
      bx += wd[i] + 4;
    }
    if (newSure && System.currentTimeMillis() - newSureAt > 4000) newSure = false;
  }
  void drawFortHeader(Ui ui) {
    ui.heading(10, 8, 17, "FORT YARD", Yui.TITLE, false);
    double x = 132; for (String[] g : WS_FORT) { if (cbtn(ui, x, 4, 88, 26, g[0], new double[] { 90, 74, 52 }, ws.equals(g[0]), 12)) { ws = g[0]; if (!g[0].equals(wsOfTool(tool))) setTool(g[1]); } x += 92; }
    String[] lab = { "UNDO", "FIT", "+", "-", "COPY", "INTERIOR", "MENU", "CHOOSE FOES" }; double[] wd = { 52, 40, 28, 28, 48, 74, 52, 108 }; double tot = 0; for (double w : wd) tot += w + 4; double bx = 1280 - 6 - tot + 4;
    for (int i = 0; i < lab.length; i++) {
      double[] col = i == 7 ? new double[] { 168, 96, 26 } : i == 5 ? new double[] { 138, 90, 26 } : i == 4 ? Yui.GREEN : Yui.BTN;
      if (cbtn(ui, bx, 4, wd[i], 26, lab[i], col, false, 11)) {
        switch (i) { case 0: undo(); break; case 1: fitView(); break; case 2: zoomAt(1.3, areaCx(), 365); break; case 3: zoomAt(1 / 1.3, areaCx(), 365); break; case 4: duplicateSelected(); break;
          case 5: ig.enter(); break; case 6: settleDrag(); if (host != null) { host.saveFort(ft.json()); host.exit(); } break; default: settleDrag(); if (host != null) { host.saveFort(ft.json()); host.fortDone(); } break; }
      }
      bx += wd[i] + 4;
    }
  }
  void drawShelf(Ui ui) {
    flatRect(ui, LX, PY, LW, PH); if (fort == null) { String w2 = wsOfTool(tool); if (w2 != null) ws = w2; }
    if (fort == null) { double yp = Palette.draw(this, ui, LX + 6, PY + 8, LW - 12);
      if (!ws.equals("HULL") && !ws.equals("DECOR")) return; double y = yp + 4; ui.rect(LX + 8, y - 3, LW - 16, 1, Ui.RULE_LO, 255); ui.text(LX + LW / 2, y + 2, 12, "TRANSFORM", Yui.HEAD, true); y += 20; double hw = (LW - 16) / 2;
      if (cbtn(ui, LX + 6, y, hw, 24, "FLIP L/R", Yui.BLUE2, false, 10)) flipSelected("h"); if (cbtn(ui, LX + 10 + hw, y, hw, 24, "FLIP U/D", Yui.BLUE2, false, 10)) flipSelected("v"); y += 27;
      if (cbtn(ui, LX + 6, y, hw, 24, "SIZE -10%", Yui.BLUE2, false, 10)) scaleSelected(0.9); if (cbtn(ui, LX + 10 + hw, y, hw, 24, "SIZE +10%", Yui.BLUE2, false, 10)) scaleSelected(1.1); y += 27;
      if (cbtn(ui, LX + 6, y, LW - 12, 24, multiOn ? "MULTI-SELECT ON" : "MULTI-SELECT off", multiOn ? Yui.GREEN : Yui.BLUE2, false, 10)) toggleMulti(); y += 27;
      if (cbtn(ui, LX + 6, y, LW - 12, 24, rigHide ? "RIGGING hidden" : "RIGGING shown", rigHide ? Yui.BLUE2 : Yui.GREEN, false, 10)) { rigHide = !rigHide; flash(rigHide ? "Masts, sails and ropes are hidden while you edit the hull (the Rigging tools show them again)" : "Rigging shown"); }
      return; }
    String[] g = wsGroup(ws); double y = PY + 8; ui.text(LX + LW / 2, y, 12, g[0] + " TOOLS", Yui.HEAD, true); y += 20; ui.rect(LX + 8, y - 3, LW - 16, 1, Ui.RULE_LO, 255);
    for (int i = 1; i < g.length; i += 2) { if (cbtn(ui, LX + 6, y, LW - 12, 28, g[i + 1], t(g[i]), tool.equals(g[i]), 11)) { setTool(g[i]); } y += 32; }
    if (ws.equals("HULL") && fort == null) {       // the inside tools are on the same shelf: one click goes in, on the layer you were on
      y += 4; ui.rect(LX + 8, y - 3, LW - 16, 1, Ui.RULE_LO, 255); ui.text(LX + LW / 2, y + 2, 12, "INSIDE (layers)", Yui.HEAD, true); y += 20;
      String[] ids = { "deck", "beam", "stair", "hdoor", "ldoor", "gun", "wthick" }; double hw2 = (LW - 16) / 2;
      for (int i = 0; i < ids.length; i++) { double bx2 = LX + 6 + (i % 2) * (hw2 + 4); if (cbtn(ui, bx2, y, hw2, 26, IntGui.name(ids[i]), Yui.BLUE2, false, 10)) { settleDrag(); ig.enter(); ig.gui.setTool(ids[i]); } if (i % 2 == 1) y += 30; }
      if (ids.length % 2 == 1) y += 30;
      if (cbtn(ui, LX + 6, y, LW - 12, 26, "ROOMS, FURNITURE...", Yui.BLUE2, false, 10)) { settleDrag(); ig.enter(); ig.setMode("rooms"); } y += 30;
    }
    if (ws.equals("HULL") || ws.equals("DECOR") || ws.equals("STRUCTURE")) {
      y += 6; ui.rect(LX + 8, y - 3, LW - 16, 1, Ui.RULE_LO, 255); ui.text(LX + LW / 2, y + 2, 12, "TRANSFORM", Yui.HEAD, true); y += 20; double hw = (LW - 16) / 2;
      if (cbtn(ui, LX + 6, y, hw, 26, "FLIP L/R", Yui.BLUE2, false, 10)) flipSelected("h"); if (cbtn(ui, LX + 10 + hw, y, hw, 26, "FLIP U/D", Yui.BLUE2, false, 10)) flipSelected("v"); y += 30;
      if (cbtn(ui, LX + 6, y, hw, 26, "SIZE -10%", Yui.BLUE2, false, 10)) scaleSelected(0.9); if (cbtn(ui, LX + 10 + hw, y, hw, 26, "SIZE +10%", Yui.BLUE2, false, 10)) scaleSelected(1.1); y += 30;
      if (cbtn(ui, LX + 6, y, hw, 26, "SIZE x0.5", Yui.BLUE2, false, 10)) scaleSelected(0.5); if (cbtn(ui, LX + 10 + hw, y, hw, 26, "SIZE x1.5", Yui.BLUE2, false, 10)) scaleSelected(2); y += 30;
      if (cbtn(ui, LX + 6, y, LW - 12, 26, multiOn ? "MULTI-SELECT ON" : "MULTI-SELECT off", multiOn ? Yui.GREEN : Yui.BLUE2, false, 10)) toggleMulti(); y += 30;
      if (cbtn(ui, LX + 6, y, LW - 12, 26, rigHide ? "RIGGING hidden" : "RIGGING shown", rigHide ? Yui.BLUE2 : Yui.GREEN, false, 10)) { rigHide = !rigHide; flash(rigHide ? "Masts, sails and ropes are hidden while you edit the hull (the Rigging tools show them again)" : "Masts, sails and ropes shown"); } }
  }
  double[] t(String tl) { return tl.equals("view") ? new double[] { 90, 74, 138 } : Yui.BTN; }
  void drawStatus(Ui ui) {
    double y = 720 - SBAR; ui.rect(0, y, 1280, SBAR, Ui.CHROME, 255); ui.rect(0, y, 1280, 2, Ui.RULE, 255);
    if (flash > 0) ui.text(12, y + 6, 12, flashMsg, new double[] { 255, 230, 140 }, false);
    else ui.text(12, y + 6, 12, "Tool: " + tool + "     Zoom " + (int) Math.round(zoom * 100) + "%     wheel zooms, middle mouse or space+drag pans, right click: tool menu     " + K_UNDO + " undo   " + K_FIT + " fit   " + K_DUP + " copy   " + K_MULTI + " multi-select", new double[] { 214, 200, 160 }, false);
  }

  // ---- the gallery screen
  final HashMap<Object, Design> thumbs = new HashMap<>();
  void drawGallery(Ui ui) {
    ui.rect(0, 0, 1280, 720, Ui.P_SHEET, 238);
    ui.heading(24, 14, 22, "SHIP GALLERY", Yui.TITLE, false);
    yg = new Yui(ui); yg.in = in; yg.hover = true;
    galName = galField(24 + 220, 14, 200, galName);
    double bx = 24 + 440; String[][] bs = { { "Save current ship" }, { "Export (file)" }, { "Close" } };
    if (gbtn(ui, bx, 12, 140, 30, "Save current ship", Yui.GREEN)) saveCurrentToGallery();
    if (gbtn(ui, bx + 148, 12, 150, 30, "Import (choose files)", Yui.BTN)) { if (host != null) host.chooseImport(); galMsg = "Choose one or more .json ship files (or drop them on the window)"; }
    if (gbtn(ui, bx + 306, 12, 150, 30, "Import (~/CannonPool)", Yui.BTN)) { int added = host != null ? host.importShips(gal) : 0; thumbs.clear(); galMsg = added > 0 ? "Imported " + added + " new ship(s) from ~/CannonPool_save.json and ~/CannonPool/*.json" : "Nothing new in ~/CannonPool_save.json or ~/CannonPool/*.json"; }
    if (gbtn(ui, bx + 464, 12, 110, 30, "Export (file)", Yui.BTN)) { String w = host != null ? host.exportGallery(gal) : null; galMsg = w == null ? "Could not export" : "Exported " + gal.ships.size() + " ship(s) to " + w; }
    if (gbtn(ui, bx + 582, 12, 80, 30, "Close", Yui.BTN)) { galOpen = false; sure.clear(); }
    ui.text(24, 52, 13, galMsg, Yui.TITLE, false);
    if (in.wheel != 0) { galScroll = Math.max(0, galScroll - Math.signum(in.wheel) * 80); in.wheel = 0; }
    double cw = 232, ch = 262, gap = 14, x0 = 24, y0 = 76; int per = Math.max(1, (int) ((1280 - 2 * x0 + gap) / (cw + gap)));
    int rows = (gal.ships.size() + per - 1) / per; galScroll = Math.min(galScroll, Math.max(0, rows * (ch + gap) - (720 - y0 - 10)));
    if (gal.ships.isEmpty()) ui.text(24, y0 + 10, 14, "No saved ships yet. Type a name and press 'Save current ship'.", Yui.HEAD, false);
    for (int i = 0; i < gal.ships.size(); i++) {
      Dsg.Ship s = gal.ships.get(i); int c = i % per, r = i / per; double x = x0 + c * (cw + gap), y = y0 + r * (ch + gap) - galScroll; if (y + ch < 70 || y > 720) continue;
      ui.panel(x, y, cw, ch, 255);
      ui.text(x + 22, y + 20, 14, s.name, Yui.TITLE, false);
      ui.box(x + 22, y + 42, 188, 104, new double[] { 18, 52, 84 }, 255, Ui.EDGE, 1); thumb(ui, s, x + 22, y + 42, 188, 104);
      List<Object> bl = L(s.design.get("blocks")), mo = L(s.design.get("mounts")), ma = L(s.design.get("masts")); int msN = ma == null ? 0 : ma.size();
      ui.text(x + 22, y + 152, 11, (bl == null ? 0 : bl.size()) + " blocks, " + (mo == null ? 0 : mo.size()) + " guns, " + msN + " masts, " + (L(s.design.get("ropes")) == null ? 0 : L(s.design.get("ropes")).size()) + " ropes", Yui.HINT, false);
      double bw2 = 91, bx1 = x + 22, bx2 = x + 22 + bw2 + 6, by = y + ch - 72, by2 = y + ch - 44; String ow = "ow" + i, dl = "dl" + i;
      if (gbtn(ui, bx1, by, bw2, 24, "Load", Yui.GREEN)) { galOpen = false; loadShip(O(Js.clone(s.design)), "Loaded '" + s.name + "'"); }
      if (gbtn(ui, bx2, by, bw2, 24, sure.contains(ow) ? "Sure?" : "Overwrite", Yui.BTN)) { if (!sure.contains(ow)) sure.add(ow); else { s.design = O(Js.clone(d)); s.saved = System.currentTimeMillis(); s.thumb = snapshot(); persist(); galMsg = "'" + s.name + "' replaced by the current ship"; sure.remove(ow); thumbs.clear(); } }
      if (gbtn(ui, bx1, by2, bw2, 24, "Rename", Yui.BTN)) { String nm = cleanName(); if (nm.isEmpty()) galMsg = "Type the new name in the box at the top first"; else if (nameTaken(nm, i)) galMsg = "That name is taken"; else { s.name = nm; galName = ""; persist(); galMsg = "Renamed to '" + nm + "'"; } }
      if (gbtn(ui, bx2, by2, bw2, 24, sure.contains(dl) ? "Sure?" : "Delete", Yui.RED)) { if (!sure.contains(dl)) sure.add(dl); else { gal.remove(s); persist(); galMsg = "Deleted '" + s.name + "'"; sure.clear(); thumbs.clear(); break; } }
    }
  }
  Yui yg;
  boolean gbtn(Ui ui, double x, double y, double w, double h, String label, double[] bg) {
    boolean hot = Ui.in(in.mx, in.my, x, y, w, h); double[] c = hot ? new double[] { Math.min(255, bg[0] + 22), Math.min(255, bg[1] + 22), Math.min(255, bg[2] + 22) } : bg;
    ui.plate(x, y, w, h, bg, false, hot, hot && in.down); ui.text(x + w / 2, y + (h - 12) / 2 + 1, 11, label, Ui.CREAM, true); return hot && in.pressed;
  }
  String galField(double x, double y, double w, String text) {
    boolean foc = "galname".equals(Yui.focusId); lastUi.inset(x, y, w, 30, foc);
    lastUi.text(x + 6, y + 8, 13, text.isEmpty() && !foc ? "ship name" : text + (foc && (System.currentTimeMillis() / 400) % 2 == 0 ? "|" : ""), text.isEmpty() && !foc ? new double[] { 170, 150, 120 } : Yui.WHITE, false);
    if (in.pressed) { if (Ui.in(in.mx, in.my, x, y, w, 30)) Yui.focusId = "galname"; else if (foc) Yui.focusId = null; }
    if ("galname".equals(Yui.focusId)) { in.textFocus = true; for (int i = 0; i < in.typed.length(); i++) { char c = in.typed.charAt(i); if (c >= 32 && c < 127 && text.length() < 24) text += c; } if (in.edge.contains(8) && !text.isEmpty()) text = text.substring(0, text.length() - 1); if (in.edge.contains(10)) Yui.focusId = null; }
    return text;
  }
  String cleanName() { String s = galName.replaceAll("\\s+", " ").trim(); return s.length() > 24 ? s.substring(0, 24) : s; }
  boolean nameTaken(String nm, int except) { for (int j = 0; j < gal.ships.size(); j++) if (j != except && gal.ships.get(j).name.equalsIgnoreCase(nm)) return true; return false; }
  /** the ship as the camera last saw it (no grid, no handles), as a gallery picture; null if it cannot be drawn */
  public String snapshot() {
    String keep = tool; int ks = sel; Ui u = new Ui(); try { tool = "view"; drawBlueprint(u); } catch (RuntimeException e) { return null; } finally { tool = keep; sel = ks; }
    return Thumbs.make(u);
  }
  void persist() { if (host != null) host.saveGallery(gal.toJson()); }
  void saveCurrentToGallery() {
    if (!Dsg.validDesign(d)) { galMsg = "This ship has a problem and cannot be saved"; return; }
    if (gal.ships.size() >= Gallery.MAX) { galMsg = "Gallery is full (" + Gallery.MAX + " ships): delete one first"; return; }
    String nm = cleanName(); if (nm.isEmpty()) { int k = gal.ships.size() + 1; while (nameTaken("Ship " + k, -1)) k++; nm = "Ship " + k; }
    if (nameTaken(nm, -1)) { galMsg = "A ship called '" + nm + "' exists: pick another name or use Overwrite on it"; return; }
    Dsg.Ship s = new Dsg.Ship(); s.name = nm; s.design = O(Js.clone(d)); s.saved = System.currentTimeMillis(); s.thumb = snapshot(); gal.ships.add(s); galName = ""; persist(); galMsg = "Saved '" + nm + "'  (in ~/CannonPool_gallery.json)";
  }
  /** a small picture of a saved ship */
  void thumb(Ui ui, Dsg.Ship s, double x, double y, double w, double h) {
    Design t = thumbs.get(s); if (t == null) { try { Map<String, Object> c = O(Js.clone(s.design)); c.put("railsBuilt", Sea.railsBuild(c)); t = Design.parse(Js.str(c)); } catch (RuntimeException e) { return; } thumbs.put(s, t); }
    double bx0 = 1e9, by0 = 1e9, bx1 = -1e9, by1 = -1e9; for (Block bl : t.blocks) for (double[] p : bl.pts) { bx0 = Math.min(bx0, p[0]); bx1 = Math.max(bx1, p[0]); by0 = Math.min(by0, p[1]); by1 = Math.max(by1, p[1]); }
    for (Mast k : t.masts) { double[] tip = Sails.mastTip(k, 1); by0 = Math.min(by0, tip[1]); bx0 = Math.min(bx0, tip[0]); bx1 = Math.max(bx1, tip[0]); }
    if (bx0 > bx1) return; double sc = Math.min((w - 10) / Math.max(20, bx1 - bx0), (h - 10) / Math.max(20, by1 - by0)), cx = (bx0 + bx1) / 2, cy = (by0 + by1) / 2;
    Gfx.Tf tf = (X, Y) -> new double[] { x + w / 2 + (X - cx) * sc, y + h / 2 + (Y - cy) * sc };
    shipPicture(ui, t, tf, sc);
  }
}
