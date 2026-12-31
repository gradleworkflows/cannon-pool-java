package cp.yard;

import static cp.yard.Js.*;
import cp.*;
import cp.app.Ui;
import java.util.*;

/** The screen furniture of the cutaway editor, laid out like a CAD or image editor:
 *  header (mode, layer, snap, view toggles, undo) / tool options strip (only what the active tool can set) / narrow toolbox on the left /
 *  properties of the selection on the right (typed numbers, only the fields of what is selected), then layers and the ship report as folding sections /
 *  one-line status bar (short hint, cursor position, snap, zoom). */
final class IntGui {
  final YardInt g; final Yard y;
  IntGui(YardInt g) { this.g = g; this.y = g.y; }
  static final double STRIP = 28;
  boolean openLayers = false, openShip = false, openFit = false, snapOn = true;
  final HashMap<String, String> ptx = new HashMap<>();
  double rscroll;

  /** where the panels sit while the cutaway is open */
  static void place() { Yard.LX = 6; Yard.PY = Yard.HDR + STRIP + 6; Yard.PH = 720 - Yard.PY - Yard.SBAR - 4; }

  // ------------------------------------------------------------------ the whole screen
  void draw(Ui ui) {
    header(ui); strip(ui);
    Yui sh = new Yui(ui), rp = new Yui(ui); Yui.flat = true;
    toolbox(sh); right(rp);
    Yui.flat = false;
    status(ui);
  }
  boolean cb(Ui ui, double x, double w, String label, double[] col, boolean on, double size) { return y.cbtn(ui, x, 4, w, 26, label, col, on, size); }

  void header(Ui ui) {
    ui.rect(0, 0, 1280, Yard.HDR, Ui.CHROME, 255); ui.rect(0, Yard.HDR - 2, 1280, 2, Ui.RULE, 255);
    ui.heading(10, 8, 17, "CUTAWAY", Yui.TITLE, false); double x = 112;
    if (cb(ui, x, 84, "STRUCTURE", new double[] { 90, 74, 52 }, !g.rooms(), 11)) g.setMode("build"); x += 88;
    if (cb(ui, x, 60, "ROOMS", new double[] { 90, 74, 52 }, g.rooms(), 11)) g.setMode("rooms"); x += 66;
    Map<String, Object> d = y.d;
    if (Lay.has(d)) {
      List<Integer> ord = Lay.order(d); int act = Lay.active(d), at = ord.indexOf(act);
      boolean toOut = at > 0 && ord.size() >= 2 && Lay.role(d, ord.get(at - 1)).equals(Lay.WALL);   // the wall layer is the outside: that is the shipyard screen
      boolean far = g.far(); if (cb(ui, x, 22, "<", Yui.BTN, false, 12) && (far || at > 0)) { if (far) { g.farWall = false; Lay.setActive(d, Lay.center(d)); g.cancel(); y.refresh(false); } else if (toOut) g.exit(); else { Lay.setActive(d, ord.get(at - 1)); g.cancel(); y.refresh(false); } } x += 24;
      ui.rect(x, 4, 98, 26, new double[] { 22, 34, 54 }, 255); ui.text(x + 49, g.far() ? 11 : 10, g.far() ? 10.5 : 12, (g.far() ? "FAR WALL" : "LAYER z " + YardInt.lfmt(Lay.z(d, act)) + (act == Lay.center(d) ? " *" : "")), Yui.TITLE, true); x += 100;
      if (cb(ui, x, 22, ">", Yui.BTN, false, 12)) { boolean wallNow = Lay.role(d, act).equals(Lay.WALL);
        if (g.far() && wallNow) { /* nothing is beyond the far wall */ }
        else if (at + 1 < ord.size()) { Lay.setActive(d, ord.get(at + 1)); g.cancel(); y.refresh(false); }
        else if (ord.size() >= 2) { g.farWall = true; Lay.setActive(d, ord.get(0)); g.cancel(); y.refresh(false); } } x += 28;
      if (cb(ui, x, 70, g.lyBehind ? "GHOSTS" : "ghosts", Yui.BTN, g.lyBehind, 11)) g.lyBehind = !g.lyBehind; x += 74;
    }
    if (cb(ui, x, 62, g.showRig ? "RIG on" : "RIG off", Yui.BTN, g.showRig, 11)) g.showRig = !g.showRig; x += 66;
    if (cb(ui, x, 66, g.showGuns ? "GUNS on" : "GUNS off", Yui.BTN, g.showGuns, 11)) g.showGuns = !g.showGuns; x += 70;
    if (cb(ui, x, 72, snapOn ? "SNAP on" : "SNAP off", Yui.BTN, snapOn, 11)) snapOn = !snapOn; x += 76;
    if (!g.rooms()) { if (cb(ui, x, 62, "STRESS", Yui.BTN, g.showStress, 11)) g.showStress = !g.showStress; x += 66; }
    else { if (cb(ui, x, 56, g.night ? "NIGHT" : "DAY", Yui.BTN, g.night, 11)) g.night = !g.night; x += 60; }
    if (cb(ui, x, 56, "PATHS", Yui.BTN, g.showNav, 11)) g.showNav = !g.showNav;
    double[] wd = { 52, 40, 28, 28, 120 }; String[] lab = { "UNDO", "FIT", "+", "-", "BACK TO SHIPYARD" }; double tot = 0; for (double w : wd) tot += w + 4; double bx = 1280 - 6 - tot + 4;
    for (int i = 0; i < lab.length; i++) { if (cb(ui, bx, wd[i], lab[i], i == 4 ? new double[] { 90, 74, 138 } : Yui.BTN, false, 11)) { switch (i) { case 0: y.undo(); break; case 1: y.fitView(); break; case 2: y.zoomTo(1.3, Yard.areaCx(), 365); break; case 3: y.zoomTo(1 / 1.3, Yard.areaCx(), 365); break; default: g.exit(); return; } } bx += wd[i] + 4; }
  }

  // ------------------------------------------------------------------ tool options: only what the active tool can set
  void strip(Ui ui) {
    double y0 = Yard.HDR, w = 1280; ui.rect(0, y0, w, STRIP + 2, new double[] { 30, 40, 58 }, 255); ui.rect(0, y0 + STRIP + 1, w, 1, Ui.RULE_LO, 255);
    double x = 10, by = y0 + 2; String t = g.tool; Map<String, Object> so = g.selItem(); String sk = g.selK;
    boolean thickKind = t.equals("deck") || t.equals("beam") || t.equals("wall") || (t.equals("sel") && so != null && (sk.equals("deck") || sk.equals("beam") || sk.equals("wall")));
    boolean matKind = thickKind || t.equals("stair") || (t.equals("sel") && so != null && sk.equals("stair"));
    ui.text(x, by + 6, 12, name(t).toUpperCase(), Yui.TITLE, false); x += Ui.textWidth(name(t).toUpperCase(), 12) + 18;
    if (matKind) {
      if (y.cbtn(ui, x, by, 150, 24, "Wood: " + g.woodName(g.wood), Yui.BTN, false, 10)) { Yui.Menu m = new Yui.Menu(); m.id = "intwood"; m.w = 262; for (int i = 0; i < Timbers.STRUCT_MATS.size(); i++) m.item("w" + i, g.woodName(i) + (YardProfile.cur.matWhy(i) != null ? "  (not here)" : ""), i == g.wood, YardProfile.cur.matWhy(i) == null); Yui.openMenu(m, x, by + 26); } x += 156;
    }
    if (thickKind) {
      String kind = sk != null && so != null && (sk.equals("deck") || sk.equals("beam") || sk.equals("wall")) && t.equals("sel") ? sk : t.equals("sel") ? "deck" : t;
      double cur = so != null && t.equals("sel") ? n(so, "t") : g.dt(kind);
      ui.text(x, by + 6, 11, "Thickness", new double[] { 170, 190, 215 }, false); x += 66;
      if (y.cbtn(ui, x, by, 22, 24, "-", Yui.BTN, false, 12)) g.thick(kind.equals("deck") ? -0.5 : -1); x += 24; ui.text(x + 52, by + 6, 12, (Math.rint(cur * 2) / 2.0) + " px = " + Math.round(cur / (Nav.CREW_PX / 1.65) * 100) + " cm", Yui.TITLE, true); x += 108;
      if (y.cbtn(ui, x, by, 22, 24, "+", Yui.BTN, false, 12)) g.thick(kind.equals("deck") ? 0.5 : 1); x += 30;
    }
    if (t.equals("stair") || (t.equals("sel") && so != null && "stair".equals(sk))) {
      int k = g.stairKind; if (t.equals("sel") && so != null) k = (int) n(so, "kind");
      if (y.cbtn(ui, x, by, 190, 24, "Style: " + cp.draw.GfxInside.STAIR_KINDS[Math.max(0, Math.min(7, k))], Yui.BTN, false, 10)) { Yui.Menu m = new Yui.Menu(); m.id = "intstair"; m.w = 262; for (int i = 0; i < cp.draw.GfxInside.STAIR_KINDS.length; i++) m.item("k" + i, cp.draw.GfxInside.STAIR_KINDS[i] + (YardProfile.cur.stairWhy(i) != null ? "  (not here)" : ""), i == k, YardProfile.cur.stairWhy(i) == null); Yui.openMenu(m, x, by + 26); } x += 196;
    }
    if (!g.rooms() && t.equals("sel") && so != null && "deck".equals(sk)) {
      if (y.cbtn(ui, x, by, 96, 24, "Curve points", Yui.BTN, g.ipt, 10)) { g.ipt = !g.ipt; if (g.ipt) g.itp = false; } x += 100;
      if (y.cbtn(ui, x, by, 116, 24, "Thickness points", Yui.BTN, g.itp, 10)) { g.itp = !g.itp; if (g.itp) g.ipt = false; } x += 120;
      if (y.cbtn(ui, x, by, 70, 24, "Flatten", Yui.BTN, false, 10)) { y.pushUndo(y.snap()); so.remove("pts"); so.remove("tp"); Sea.syncDecks(y.d); Sea.syncBandDecks(y.d); y.refresh(true); } x += 76;
    }
    if (t.equals("bed") || t.equals("hammock")) { if (y.cbtn(ui, x, by, 170, 24, g.flipNext ? "New beds: head left" : "New beds: head right", Yui.BTN, false, 10)) g.flipNext = !g.flipNext; x += 176; }
    if (t.equals("room")) {
      String rn = "?"; for (String[] r : Design.ROOM_TYPES) if (r[0].equals(g.roomType)) rn = r[1];
      if (y.cbtn(ui, x, by, 190, 24, "Room: " + rn, Yui.BTN, false, 10)) { Yui.Menu m = new Yui.Menu(); m.id = "introom"; m.w = 262; for (String[] r : Design.ROOM_TYPES) m.item("r" + r[0], r[1] + (r[2].equals("1") ? " *" : ""), r[0].equals(g.roomType)); Yui.openMenu(m, x, by + 26); } x += 196;
      if (y.cbtn(ui, x, by, 130, 24, g.roomRect ? "Draw: rectangle" : "Draw: any shape", Yui.BTN, false, 10)) { g.roomRect = !g.roomRect; g.rpts.clear(); } x += 136;
    }
    // the edit actions, always at the right end of the strip
    double ex = 1280 - 6 - 4 * 62; String[] al = { "Copy", "Paste", "Duplicate", "Delete" };
    for (int i = 0; i < 4; i++) if (y.cbtn(ui, ex + i * 62, by, 58, 24, al[i], i == 3 ? Yui.RED : Yui.BTN, false, 10)) { switch (i) { case 0: g.copy(); break; case 1: g.paste(y.dinv(640, 400)); break; case 2: g.dup(); break; default: g.delete(); } }
  }
  static String name(String id) { return id.equals("sel") ? "Select" : YardInt.shortName(id); }

  // ------------------------------------------------------------------ the toolbox
  void toolbox(Yui u) {
    double x = Yard.LX, w = Yard.LW, y0 = Yard.PY, h = Yard.PH; Ui ui = u.ui; y.flatRect(ui, x, y0, w, h);
    if (y.fort == null) { Palette.draw(y, ui, x + 6, y0 + 8, w - 12); return; }
    String[][] T = g.rooms() ? YardInt.ROOM_TOOLS : YardInt.TOOLS; String[][] ord = new String[T.length][]; int k = 0; for (String[] t : T) if (t[0].equals("sel")) ord[k++] = t; for (String[] t : T) if (!t[0].equals("sel")) ord[k++] = t;
    double by = y0 + 8; for (int i = 0; i < ord.length; i++) { String id = ord[i][0]; if (y.cbtn(ui, x + 6, by, w - 12, 30, (i + 1) + "  " + name(id), Yui.BTN, g.tool.equals(id), 10)) setTool(id); by += 34; }
  }
  void setTool(String id) { g.tool = id; g.pend = null; y.infoKey = ""; y.tool = id.equals("ammo") ? "batt" : "edit"; y.sel = -1; y.bsel = -1; g.rpts.clear(); }
  /** number keys pick the tools in the toolbox order */
  void keys() {
    YIn in = y.in; if (in.textFocus) return; String[][] T = g.rooms() ? YardInt.ROOM_TOOLS : YardInt.TOOLS; List<String> ord = new ArrayList<>(); for (String[] t : T) if (t[0].equals("sel")) ord.add(t[0]); for (String[] t : T) if (!t[0].equals("sel")) ord.add(t[0]);
    for (int i = 0; i < ord.size() && i < 9; i++) if (in.key((char) ('1' + i))) setTool(ord.get(i));
  }

  // ------------------------------------------------------------------ the right column
  void ldoorPanel(Yui u, Design d) {
    u.sect("LAYER DOORS", true); u.hint("Width of the next doorway you place (metres). A man needs " + Lanes.LANE_M + " m; narrower than that, nobody gets through.");
    YardInt.ldW = Math.round(u.slider("ldw", null, YardInt.ldW, 0.3, 3.0, 0.1, "%.1f m") * 10) / 10.0; int ln = (int) Math.floor(YardInt.ldW / Lanes.LANE_M + 1e-9); u.label(ln > 0 ? ln + (ln == 1 ? " man" : " men") + " side by side" : "too narrow to walk through", ln > 0 ? Yui.WHITE : new double[] { 255, 176, 160 });
    u.label("KIND of door (history)", Yui.HEAD); int[] cs = cp.draw.DoorArt.inCat(0); int cat = cp.draw.DoorArt.cat(YardInt.ldKind);
    int nc = u.dropdown("ldcat", cp.draw.DoorArt.CATS, cat); if (nc != cat) { cat = nc; YardInt.ldKind = cp.draw.DoorArt.inCat(cat)[0]; }
    int[] ids = cp.draw.DoorArt.inCat(cat); String[] nm = new String[ids.length]; int cur = 0; for (int i = 0; i < ids.length; i++) { nm[i] = cp.draw.DoorArt.name(ids[i]) + "  " + cp.draw.DoorArt.era(ids[i]); if (ids[i] == YardInt.ldKind) cur = i; }
    int ni = u.dropdown("ldstyle", nm, cur); YardInt.ldKind = ids[Math.max(0, Math.min(ids.length - 1, ni))];
    u.hint(cp.draw.DoorArt.name(YardInt.ldKind) + ", used " + cp.draw.DoorArt.era(YardInt.ldKind) + ".");
    if (!d.ldoors.isEmpty() && u.btn("Give every door on this layer this style")) { y.pushUndo(y.snap()); for (Object o : y.list("ldoors")) Js.O(o).put("kind", (double) YardInt.ldKind); y.refresh(true); }
    u.label(d.ldoors.size() + " door(s) on this layer", Yui.WHITE);
  }
  void right(Yui u) {
    u.scroll = rscroll; u.begin(y.in, Yard.RX, Yard.PY, Yard.RW, Yard.PH); Design d = y.td; boolean other = Lay.onOther(y.d);
    props(u, d);
    if (g.tool.equals("hull")) g.hullPanel(u);
    if (g.tool.equals("wthick")) g.wallPanel(u);
    if (g.tool.equals("ldoor")) ldoorPanel(u, d);
    if (g.tool.equals("gun")) g.gunPanel(u);
    if (g.tool.equals("ammo")) g.storePanel(u);
    if (g.rooms()) g.roomsPanel(u, d);
    u.sep();
    openLayers = u.sect("LAYERS (across the ship)", openLayers); if (openLayers) g.layersPanel(u);
    if (!g.rooms() && !other) { openFit = u.sect("FIT OUT", openFit); if (openFit) fitOut(u, d); }
    boolean[] ok = { true }; String rep = g.info(ok); String first = rep.contains("\n") ? rep.substring(0, rep.indexOf('\n')) : rep;
    openShip = u.sect("SHIP REPORT" + (ok[0] ? "  (ok)" : "  (problems)"), openShip);
    if (openShip) { u.hint(rep, ok[0] ? new double[] { 174, 240, 184 } : new double[] { 255, 176, 160 }, 11); crew(u, d); }
    else { int pr = 0; for (String ln : rep.split("\n")) if (ln.matches("^(QUARTERS|NOTE|RARE|Rooms still).*") || ln.contains("unsupported, ") && !ln.contains(" 0 unsupported")) pr++; u.hint(ok[0] ? "Report: all fine." : "Report: problems found. Open the report to read them.", ok[0] ? new double[] { 174, 240, 184 } : new double[] { 255, 176, 160 }, 11); }
    u.sep();
    if (y.fort == null) { boolean can = y.canSailNow(); if (u.btn(can ? "SET SAIL" : "SET SAIL (fix problems first)", can ? new double[] { 168, 96, 26 } : new double[] { 60, 60, 70 }, false) && can && y.host != null) y.host.sail(O(Js.clone(y.d))); }
    u.end(); rscroll = u.scroll;
  }
  void fitOut(Yui u, Design d) {
    if (!d.decks.isEmpty()) {
      if (u.btn("Furnish all floors (rooms, bulkheads, furniture)", Yui.BTN, false)) { y.pushUndo(y.snap()); String rep = Furnisher.auto(y.d); y.refresh(true); y.flash(rep); }
      if (u.btn("Quarters: stairs and bunks (automatic)", Yui.BTN, false)) { y.pushUndo(y.snap()); String rep = Quarters.auto(y.d); y.refresh(true); y.flash(rep); }
    }
    if (u.btn("Clear whole interior", Yui.BROWN, false)) g.clearAll();
  }
  void crew(Yui u, Design d) {
    Nav nv = g.nav(); int cap = nv.bunks();
    if (y.fort != null) u.hint("The garrison is set on the ISLAND tab of the fort yard.");
    else if (cap > 0) { double cur = d.crew >= 0 ? Math.min(d.crew, cap) : cap; double nvv = u.slider("crew", "Crew", cur, 0, cap, 1, "%.0f"); if (u.sliderStarted) y.pushUndo(y.snap()); if (u.sliderChanged) { if (nvv >= cap) y.d.remove("crew"); else y.d.put("crew", nvv); y.refresh(true); } }
  }

  // ------------------------------------------------------------------ properties of the selection (typed numbers)
  static String f(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v); }
  /** a row of numeric fields; returns the index of the field the user just finished (value in out[0]), else -1 */
  int row(Yui u, String id, String[] lab, double[] val, double[] out) {
    String[] ids = new String[lab.length], tx = new String[lab.length];
    for (int i = 0; i < lab.length; i++) { ids[i] = "ig_" + id + i; if (!Yui.focusIs(ids[i])) ptx.put(ids[i], f(val[i])); tx[i] = ptx.get(ids[i]); }
    String[] r = u.fields(ids, lab, tx, 8); for (int i = 0; i < r.length; i++) ptx.put(ids[i], r[i]);
    if (u.fieldEnded && u.fieldIdx >= 0) { try { out[0] = Double.parseDouble(r[u.fieldIdx].trim().replace(',', '.')); return u.fieldIdx; } catch (NumberFormatException e) { y.flash("Type a number"); ptx.put(ids[u.fieldIdx], f(val[u.fieldIdx])); } }
    return -1;
  }
  /** change the selected map in one undo step */
  void edit(Runnable r) { String before = y.snap(); r.run(); y.pushUndo(before); y.refresh(true); }
  void props(Yui u, Design d) {
    Map<String, Object> o = g.selItem(); String k = g.selK; double[] out = new double[1];
    if (g.grp.size() > 1) { u.title(g.grp.size() + " ITEMS SELECTED"); u.hint("Drag any one to move them all. Copy, Duplicate and Delete are in the bar on top.", Yui.HINT, 10.5); return; }
    if (o != null && k != null) {
      String key = k + g.selI; u.title(k.substring(0, 1).toUpperCase() + k.substring(1).toUpperCase() + " " + (g.selI + 1));
      switch (k) {
        case "deck": { Design.Deck D = g.selI < d.decks.size() ? d.decks.get(g.selI) : null; if (D == null) break;
          int i = row(u, key + "a", new String[] { "x from", "x to" }, new double[] { D.x0, D.x1 }, out); if (i >= 0) { final int ii = i; edit(() -> { o.put(ii == 0 ? "x0" : "x1", Math.round(out[0])); Sea.syncDecks(y.d); }); }
          boolean lk = o.get("bnd") != null; double top = lk ? n(o, "bdy", 0) : n(o, "y", 0);
          i = row(u, key + "b", new String[] { lk ? "below band" : "top y", "thick" }, new double[] { top, n(o, "t", Interior.DECK_T0) }, out);
          if (i == 0) edit(() -> o.put(lk ? "bdy" : "y", Math.round(out[0]))); if (i == 1) edit(() -> o.put("t", Math.max(Interior.INT_TMIN, Math.min(Interior.INT_TMAX, Math.round(out[0])))));
          g.bandDeckPanel(u, d); break; }
        case "beam": case "wall": { double[] a = Js.pt(o.get("a")), b = Js.pt(o.get("b"));
          int i = row(u, key + "a", new String[] { "x1", "y1" }, a.clone(), out); if (i >= 0) { final int ii = i; edit(() -> o.put("a", Js.pt(ii == 0 ? Math.round(out[0]) : a[0], ii == 1 ? Math.round(out[0]) : a[1]))); }
          i = row(u, key + "b", new String[] { "x2", "y2" }, b.clone(), out); if (i >= 0) { final int ii = i; edit(() -> o.put("b", Js.pt(ii == 0 ? Math.round(out[0]) : b[0], ii == 1 ? Math.round(out[0]) : b[1]))); }
          i = row(u, key + "c", new String[] { "thick" }, new double[] { n(o, "t", 6) }, out); if (i == 0) edit(() -> o.put("t", Math.max(Interior.INT_TMIN, Math.min(k.equals("beam") ? Interior.BEAM_TMAX : Interior.INT_TMAX, Math.round(out[0])))));
          if (k.equals("wall")) { List<Object> dl = L(o.get("doors")); u.hint((dl == null ? 0 : dl.size()) + " doorway(s). Door tool: click the wall; Shift+click a doorway to close it.", Yui.HINT, 10.5); } break; }
        case "stair": { int i = row(u, key + "a", new String[] { "foot x", "foot y" }, new double[] { n(o, "x0", 0), n(o, "y0", 0) }, out); if (i >= 0) { final int ii = i; edit(() -> o.put(ii == 0 ? "x0" : "y0", Math.round(out[0]))); }
          i = row(u, key + "b", new String[] { "top x", "top y" }, new double[] { n(o, "x1", 0), n(o, "y1", 0) }, out); if (i >= 0) { final int ii = i; edit(() -> o.put(ii == 0 ? "x1" : "y1", Math.round(out[0]))); } break; }
        case "bed": case "furn": { int i = row(u, key + "a", new String[] { "x", "y" }, new double[] { n(o, "x", 0), n(o, "y", 0) }, out); if (i >= 0) { final int ii = i; edit(() -> o.put(ii == 0 ? "x" : "y", Math.round(out[0]))); }
          if (u.btn(b(o, "flip") ? "Facing: left (click to turn)" : "Facing: right (click to turn)", Yui.BTN, false)) edit(() -> o.put("flip", !b(o, "flip")));
          if (k.equals("bed")) { final int lk = (int) n(o, "look", 0), nl = Design.Bed.LOOK_NAMES.length; if (u.btn("Textile: " + Design.Bed.LOOK_NAMES[Math.max(0, Math.min(nl - 1, lk))] + "   (click for the next)", Yui.BTN, false)) edit(() -> o.put("look", (lk + 1) % nl)); }
          if (k.equals("furn")) { final int lk = (int) n(o, "look", 0); if (u.btn("Look: " + Design.Furn.LOOK_NAMES[Math.max(0, Math.min(Design.Furn.LOOKS - 1, lk))] + "   (click for the next)", Yui.BTN, false)) edit(() -> o.put("look", (lk + 1) % Design.Furn.LOOKS)); } break; }
        case "room": { String rn = "?"; String cur = String.valueOf(o.get("type")); for (String[] r : Design.ROOM_TYPES) if (r[0].equals(cur)) rn = r[1];
          if (u.btn("Type: " + rn + "   (change)", Yui.BTN, false)) { Yui.Menu m = new Yui.Menu(); m.id = "introomsel"; m.w = 262; for (String[] r : Design.ROOM_TYPES) m.item("r" + r[0], r[1], r[0].equals(cur)); Yui.openMenu(m, Yard.RX - 266, 150); } break; }
        default: { if (o.get("x") != null) { int i = row(u, key + "a", new String[] { "x", "y" }, new double[] { n(o, "x", 0), n(o, "y", 0) }, out); if (i >= 0) { final int ii = i; edit(() -> o.put(ii == 0 ? "x" : "y", Math.round(out[0]))); } } }
      }
      return;
    }
    if (g.mount >= 0 && g.mount < d.mounts.size()) { Design.Mount gm = d.mounts.get(g.mount); Data.Cannon gt = Data.CANNONS[gm.type]; u.title("GUN " + (g.mount + 1) + (gt != null ? "  " + gt.name : "")); gunPanel(u, d); return; }
    u.title("NOTHING SELECTED"); u.hint("Click a deck, beam, wall, stair, bed or gun to edit it. Its numbers show here.", Yui.HINT, 10.5);
  }
  /** which layer a gun stands on: click to send it to the next base or sterncastle layer (the wall layer holds no guns) */
  void layerPick(Yui u, Design.Mount gm, Map<String, Object> mm) {
    Map<String, Object> dd = g.y.d; if (!Lay.has(dd) || Lay.count(dd) < 2) return;
    List<Integer> ord = new ArrayList<>(); for (int i : Lay.order(dd)) if (!Lay.role(dd, i).equals(Lay.WALL)) ord.add(0, i);   // centre first, then outwards
    int cur = Lay.layerOf(dd, gm.z), at = ord.indexOf(cur); if (at < 0 || ord.size() < 2) return;
    if (u.btn("On layer: " + Lay.role(dd, cur).toUpperCase() + " z " + YardInt.lfmt(Lay.z(dd, cur)) + " (click: next layer)", Yui.BTN, false)) { int nx = ord.get((at + 1) % ord.size()); g.y.pushUndo(g.y.snap()); double nz = Lay.z(dd, nx); if (nz == 0) mm.remove("z"); else mm.put("z", nz); g.y.refresh(true); }
  }
  void gunPanel(Yui u, Design d) {
    Design.Mount gm = d.mounts.get(g.mount); Data.Cannon gt = Data.CANNONS[gm.type]; Map<String, Object> mm = g.gunMap(g.mount); if (gt == null || mm == null) return; double[] out = new double[1];
    layerPick(u, gm, mm);
    if (gm.band != Design.NOBAND) { u.hint("A gun in a side band: it moves with the band. Its floor is the deck that follows that band.", Yui.HINT, 10.5); return; }
    int i = row(u, "gun" + g.mount, new String[] { "x", "y" }, new double[] { gm.x, gm.y }, out); if (i >= 0) { final int ii = i; edit(() -> mm.put(ii == 0 ? "x" : "y", Math.round(out[0]))); }
    boolean fr = gm.free; if (u.btn("Tied down: " + (fr ? "NO (free standing)" : "YES"), Yui.BTN, !fr)) edit(() -> { if (fr) mm.remove("free"); else mm.put("free", true); });
    if (!gm.free) {
      double cur = gm.rope; int ci = -1; for (int k = 0; k < Loose.ROPES.length; k++) if (Loose.ROPES[k] == cur) ci = k;
      if (u.btn("Rope: " + (cur > 0 ? (int) cur + " cm" : "auto (" + (int) Loose.ropeD(gm, gt) + " cm)") + "   (next)", Yui.BTN, false)) g.setGunRope(ci + 1 >= Loose.ROPES.length ? 0 : Loose.ROPES[ci + 1]);
      int g2 = u.grid(new String[] { "Fewer lashings", "More lashings" }, 2, -1); if (g2 >= 0) { int nt = Math.max(0, Math.min(3, gm.ties + (g2 == 1 ? 1 : -1))); edit(() -> { if (nt == 0) mm.remove("ties"); else mm.put("ties", (double) nt); }); }
      double hs = Loose.holdsSin(gm, gt); u.hint(String.format(Locale.ROOT, "Lashings: %d. Holds to about %.0f degrees of heel; each shot loads the rope to %.0f%%.", gm.ties, Math.toDegrees(Math.asin(Math.min(1, hs))), 100 * Interior.gunRecoil(gt) / Loose.breechCap(gm, gt)), Yui.HINT, 10.5);
    } else u.hint("Nothing holds it: it kicks back when fired and rolls with every wave.", new double[] { 255, 150, 90 }, 10.5);
  }

  // ------------------------------------------------------------------ the status bar
  static String hintOf(String t, boolean hasSel) {
    switch (t) {
      case "deck": return "Click inside the hull to lay a deck.  Then drag its ends or its middle.";
      case "beam": return "Click two points.  Shift = straight.  Ends snap to guns, decks and hull.";
      case "wall": return "Click two points.  Upright unless Shift is held.";
      case "door": return "Click a wall for a doorway.  Shift+click a doorway to close it.";
      case "stair": return "Click the foot on a floor, then the top on a floor above.";
      case "bed": return "Click a floor or deck.  F turns the next bed round.";
      case "hammock": return "Click a floor or a gun deck: one sailor sleeps in it.";
      case "hdoor": return "Click the hull edge where a floor reaches it.";
      case "room": return "Click corners; click the first corner (or Enter) to close the room.";
      case "furn": return "Click a floor in the open room.  Click a piece to move it.  F mirrors.";
      case "open": return "Click a structure edge; drag the end points; Shift+click an end closes it.";
      case "hull": return "Drag corners, sides or a whole piece.  JOIN makes pieces touch.";
      case "gun": return "Click a deck (or a gun band) to put the chosen gun. It stands on the layer you are editing and fires through the wall layer in front of it.";
      case "ldoor": return "Click a deck for a crew doorway into the next layer.";
      case "wthick": return "Click the hull wall to make it thicker there.  Shift+click removes a brushed area.";
      case "ammo": return "Click inside the hull for a hold store; drag its sides.";
      default: return hasSel ? "Drag the handles.  Type exact numbers on the right.  Del removes." : "Click a deck, beam, wall, stair, bed or gun.  Shift+click adds; Shift+drag boxes.";
    }
  }
  void status(Ui ui) {
    double yy = 720 - Yard.SBAR; ui.rect(0, yy, 1280, Yard.SBAR, Ui.CHROME, 255); ui.rect(0, yy, 1280, 2, Ui.RULE, 255); double[] dim = { 190, 205, 225 };
    if (y.flash > 0) ui.text(12, yy + 6, 12, y.flashMsg, new double[] { 255, 230, 140 }, false);
    else ui.text(12, yy + 6, 12, hintOf(g.tool, g.selItem() != null || g.mount >= 0), dim, false);
    double[] lp = y.dinv(y.in.mx, y.in.my); boolean over = !y.uiHover;
    String r = (over ? "x " + (int) Math.round(lp[0]) + "   y " + (int) Math.round(lp[1]) + "     " : "") + "zoom " + (int) Math.round(y.zoom * 100) + "%     " + (snapOn ? "snap on (Alt = free)" : "snap off") + "     1-9 tools   U undo   H fit";
    ui.text(1268 - Ui.textWidth(r, 12), yy + 6, 12, r, dim, false);
  }
}
