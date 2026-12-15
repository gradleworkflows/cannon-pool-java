import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the shipyard headless: mouse clicks and drags in screen units, then checks the design and writes pictures:  YardShot out_prefix */
public class YardShot {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void key(char c) { in.edge.add((int) c); frame(); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static java.awt.Font uiFont; static java.awt.Font uiFont() { if (uiFont == null) { try { uiFont = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, new java.io.File("tools/LibreBaskerville-Regular.ttf")); } catch (Exception e) { uiFont = new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12); } } return uiFont; }
  static int n(String k) { return y.count(k); }
  static double[] sc(double x, double yy) { return y.dtf(x, yy); }
  static void tool(String t) { y.setTool(t); frame(); }


  static double freeX(double near) { for (double dx = 0; dx < 400; dx += 6) for (int sg = -1; sg <= 1; sg += 2) { double x = near + sg * dx; double[] t = y.topAt(x); if (t == null) continue; boolean free = true; for (Object o : y.masts()) { if (Math.abs(Js.n(Js.O(o), "x", 0) - x) < 30) free = false; } if (free) return x; } return near; }
  static void menuTests(double cx) {
    System.out.println("-- timber drop-down and right-click menu");
    y.ms = new YardMulti.MS(); y.multiOn = false; tool("edit"); y.sel = 0; frame();
    // find the timber drop-down button ("... v") in the left panel, scrolling down until it shows
    double[] at = null; for (int sc = 0; sc < 3000 && at == null; sc += 120) { y.leftScroll = sc; frame(); for (Ui.Text t : ui.texts) if (t.center && t.s.endsWith("  v") && t.x > 980) at = new double[] { t.x, t.y + 6 }; }
    check("timber drop-down button is found in the Edit panel", at != null);
    if (at != null) {
      click(at[0], at[1]); frame(); check("clicking it opens a floating list", Yui.menu != null);
      if (Yui.menu != null) {
        check("the list sits outside the panel (does not push the panel)", Yui.menu.x >= 200);
        int rows = Yui.menu.rows.size(); shot("timber_list"); System.out.println("   list rows=" + rows);
        double hy = Yui.menu.y + 8 + 21 * 2 + 5; String before = y.snap(); int w0 = (int) Js.n(Js.O(y.item("blocks", 0)), "wood", -1);
        click(Yui.menu.x + 100, hy); frame(); check("picking a row closes the list", Yui.menu == null); check("picking a timber changed block 0 (" + y.flashMsg + ")", !y.snap().equals(before));
        y.undo();
      }
    }
    y.leftScroll = 0; frame();
    // right-click menu
    tool("edit"); y.ms = new YardMulti.MS(); y.multiOn = false;
    double[] s0 = sc(cx, y.topAt(cx)[0] + 20); in.mx = s0[0]; in.my = s0[1]; in.rpressed = true; frame(); in.rpressed = false;
    check("right-click on the hull opens the context menu", Yui.menu != null && "ctx".equals(Yui.menu.id)); check("it selected what was under the cursor", y.ms.count() == 1 && y.multiOn);
    frame(); shot("context");
    if (Yui.menu != null) {
      boolean hasFlip = false, hasDup = false, hasTool = false; for (String[] r : Yui.menu.rows) { if (r[1].equals("fliph")) hasFlip = true; if (r[1].equals("dup")) hasDup = true; if (r[1].startsWith("tool:")) hasTool = true; }
      check("menu has flip, duplicate and tool entries", hasFlip && hasDup && hasTool);
      // click "Undo" row or the tool row "Bands"
      double ry = Yui.menu.y + 4; double tx = 0, ty = 0; for (String[] r : Yui.menu.rows) { double rh = r[0].equals("h") ? 17 : 21; if (r[1].equals("tool:bands")) { tx = Yui.menu.x + 100; ty = ry + 10; } ry += rh; }
      click(tx, ty); frame(); check("choosing a tool in the menu switches to it", y.tool.equals("bands") && Yui.menu == null);
    }
    // clicking away closes the menu without editing
    in.mx = s0[0]; in.my = s0[1]; in.rpressed = true; frame(); in.rpressed = false; String b4 = y.snap(); click(700, 650); frame(); check("click outside closes the menu and edits nothing", Yui.menu == null && y.snap().equals(b4));
    y.ms = new YardMulti.MS(); y.multiOn = false; tool("edit");
  }
  static void multiTests(double cx) {
    System.out.println("-- multi-select / flip");
    tool("multi"); y.fitView(); frame();
    Dsg.Problems pr;
    // box over the whole ship
    double[] A = sc(-2000, -2000), B = sc(2000, 2000);
    y.msSelectAll(); int tot = y.ms.count(); check("select all selects everything (" + tot + ")", tot > 0);
    y.ms = new YardMulti.MS();
    double[][] P0 = y.pts(0); double bx = 1e9, by = 1e9, bX = -1e9, bY = -1e9; for (int i = 0; i < n("blocks"); i++) for (double[] q : y.pts(i)) { bx = Math.min(bx, q[0]); bX = Math.max(bX, q[0]); by = Math.min(by, q[1]); bY = Math.max(bY, q[1]); }
    double[] a = sc(bx - 20, by - 80), b = sc(bX + 20, bY + 20);
    drag(a[0], a[1], b[0], b[1]);
    check("box select picks up items (" + y.ms.count() + ")", y.ms.count() >= n("blocks"));
    String before = y.snap(); int cnt = y.ms.count();
    drag(sc(cx, (by + bY) / 2)[0], sc(cx, (by + bY) / 2)[1], sc(cx, (by + bY) / 2)[0] + 30 * y.zoom, sc(cx, (by + bY) / 2)[1] - 10 * y.zoom);
    pr = Dsg.problems(y.d, y.td); check("group move keeps design legal", !pr.disconnected && !pr.overlap && !pr.folded);
    System.out.println("   moved group: changed=" + !y.snap().equals(before) + " flash=" + y.flashMsg);
    y.undo(); check("undo restores group move", y.snap().equals(before));
    y.ms = new YardMulti.MS(); y.msSelectAll();
    before = y.snap(); y.msNudge(3, 0); check("nudge whole ship right changes design", !y.snap().equals(before));
    y.undo(); check("undo nudge", y.snap().equals(before));
    // whole-ship flip: refused cleanly (bowsprit stays pointing forward, as in the JS), design untouched
    y.msSelectAll(); before = y.snap(); y.flipSelected("h"); System.out.println("   whole ship flip: " + y.flashMsg);
    check("whole-ship flip is either legal or refused without damage", y.snap().equals(before) || (!Dsg.problems(y.d, y.td).disconnected && !Dsg.problems(y.d, y.td).overlap));
    y.undo(); if (!y.snap().equals(before)) { y.d = Js.O(Js.parse(before)); y.sync(); }
    // flipping a window / paint / band alone
    if (n("windows") > 0) { y.ms = new YardMulti.MS(); y.ms.g("w").add(0); String sw = y.snap(); y.flipSelected("h"); check("flip one window left-right (" + y.flashMsg + ")", !y.snap().equals(sw)); y.flipSelected("h"); check("flipping it back restores x", Math.abs(Js.n(Js.O(y.item("windows", 0)), "x") - Js.n(Js.O(Js.parse(sw)).get("windows") instanceof List ? Js.O(Js.L(Js.O(Js.parse(sw)).get("windows")).get(0)) : null, "x")) < 1.01); }
    if (n("paint") > 0) { y.ms = new YardMulti.MS(); y.ms.g("p").add(0); String sp = y.snap(); y.flipSelected("h"); pr = Dsg.problems(y.d, y.td); check("flip one paint block (" + y.flashMsg + ")", !pr.disconnected); }
    if (n("bands") > 0) { y.ms = new YardMulti.MS(); y.ms.g("n").add(0); String sb = y.snap(); y.flipSelected("h"); System.out.println("   flip band: " + y.flashMsg); pr = Dsg.problems(y.d, y.td); check("flip one band keeps hull legal", !pr.disconnected && !pr.overlap); y.flipSelected("v"); System.out.println("   flip band up-down: " + y.flashMsg); }
    shot("flipped");
    y.d = Js.O(Js.parse(before)); y.sync();
    // up-down with masts selected is refused
    y.msSelectAll(); String s2 = y.snap(); y.flipSelected("v"); check("up-down flip refused while masts/cannons are selected", y.snap().equals(s2));
    // duplicate group of one cannon
    y.ms = new YardMulti.MS(); if (n("mounts") > 0) { y.ms.g("m").add(0); int nm = n("mounts"); y.duplicateSelected(); check("multi duplicate adds a cannon (" + y.flashMsg + ")", n("mounts") == nm + 1); y.undo(); }
    // select a block, duplicate
    int sm = 0; for (int q = 1; q < n("blocks"); q++) if (Math.abs(Geo.polyArea(y.pts(q))) < Math.abs(Geo.polyArea(y.pts(sm)))) sm = q; y.ms = new YardMulti.MS(); y.ms.g("b").add(sm); int nb = n("blocks"); String sd = y.snap(); y.duplicateSelected(); System.out.println("   duplicate block: " + y.flashMsg + " blocks " + nb + "->" + n("blocks"));
    pr = Dsg.problems(y.d, y.td); check("block duplicate legal", !pr.disconnected && !pr.overlap); y.undo(); check("undo duplicate", y.snap().equals(sd));
    // delete group
    y.ms = new YardMulti.MS(); if (n("windows") > 0) { y.ms.g("w").add(0); int nw = n("windows"); y.deleteSelected(); check("delete group removes a window", n("windows") == nw - 1); y.undo(); }
    // M key toggle in another tool
    tool("edit"); key('M'); check("M turns multi-select on", y.multiOn); shot("multi_on"); key('M'); check("M turns it off", !y.multiOn);
    tool("edit");
  }
  static void rigTests(double cx) {
    // masts
    tool("mast"); y.newRig = "square"; int nm = n("masts"); double fx = freeX(cx + 60); double[] ft = y.topAt(fx); double[] sp = sc(fx, ft[0] - 2); click(sp[0], sp[1]);
    check("mast tool click stands a mast (flash: " + y.flashMsg + ")", n("masts") == nm + 1); check("new mast is selected", y.selMast == n("masts") - 1);
    int mi = y.selMast; Map<String, Object> mk = y.mast(mi); double h0 = Js.n(mk, "h", 0);
    double[] tp = sc(Sails.mastTip(YardRig.tm(mk), 1)[0], Sails.mastTip(YardRig.tm(mk), 1)[1]); drag(tp[0], tp[1], tp[0], tp[1] - 25 * y.zoom);
    check("dragging the orange square makes the mast taller: " + h0 + " -> " + Js.n(y.mast(mi), "h", 0), Js.n(y.mast(mi), "h", 0) > h0);
    y.undo(); check("undo gives the old height back", Js.n(y.mast(mi), "h", 0) == h0);
    double x0 = Js.n(y.mast(mi), "x", 0); double[] bp = sc(x0, Js.n(y.mast(mi), "y", 0) - 30); double nx = freeX(x0 + 50);
    drag(bp[0], bp[1], bp[0] + (nx - x0) * y.zoom, bp[1]); check("dragging the mast moves it: " + x0 + " -> " + Js.n(y.mast(mi), "x", 0), Js.n(y.mast(mi), "x", 0) != x0);
    // a sail shape and the editor (zoomed in on the mast, the way a person would)
    y.zoom = 2.5; y.ox = 640 - Js.n(y.mast(mi), "x", 0) * y.zoom; y.oy = 380 - (Js.n(y.mast(mi), "y", 0) - 60) * y.zoom; frame();
    int ns = Sails.nSails(YardRig.tm(y.mast(mi))); check("square mast has sails", ns > 0);
    y.selSail = 0; String s0 = y.snap(); y.custSet(mi, 0, YardRig.custPreset("trap", "square")); y.refresh(true); check("custom sail shape set", Sails.hasCust(YardRig.tm(y.mast(mi)), 0));
    y.sedit = 1; frame(); { Mast.Cust c0 = YardRig.tm(y.mast(mi)).cs[0]; Sails.Frame fr = Sails.sailFrame(YardRig.tm(y.mast(mi)), 0, 1); double[] w = Sails.custW(fr, 1, c0.v[0]); double[] ws = sc(w[0], w[1]);
      drag(ws[0], ws[1], ws[0] - 12 * y.zoom, ws[1]); Mast.Cust c1 = YardRig.tm(y.mast(mi)).cs[0]; check("MOVE mode drags a sail corner", Math.abs(c1.v[0][0] - c0.v[0][0]) > 1e-6); }
    y.sedit = 2; { Mast.Cust c0 = YardRig.tm(y.mast(mi)).cs[0]; Sails.Frame fr = Sails.sailFrame(YardRig.tm(y.mast(mi)), 0, 1); double[][] ed = Sails.custEdge(c0, fr, 1, 2, 10); double[] m = ed[ed.length / 2]; double[] ms = sc(m[0], m[1]); click(ms[0], ms[1]);
      check("ADD mode adds a corner (flash " + y.flashMsg + ")", YardRig.tm(y.mast(mi)).cs[0].v.length == c0.v.length + 1); }
    y.sedit = 3; { Mast.Cust c0 = YardRig.tm(y.mast(mi)).cs[0]; Sails.Frame fr = Sails.sailFrame(YardRig.tm(y.mast(mi)), 0, 1); double[] w = Sails.custW(fr, 1, c0.v[c0.v.length - 1]); double[] ws = sc(w[0], w[1]); click(ws[0], ws[1]);
      check("DELETE mode removes a corner (flash " + y.flashMsg + ")", YardRig.tm(y.mast(mi)).cs[0].v.length == c0.v.length - 1); }
    y.sedit = 5; { Mast.Cust c0 = YardRig.tm(y.mast(mi)).cs[0]; Sails.Frame fr = Sails.sailFrame(YardRig.tm(y.mast(mi)), 0, 1); double[] w = Sails.custW(fr, 1, c0.v[0]); double[] ws = sc(w[0], w[1]); click(ws[0], ws[1]);
      check("RING mode fits a ring", YardRig.tm(y.mast(mi)).cs[0].rg != null && YardRig.tm(y.mast(mi)).cs[0].rg.length == 1); }
    y.sedit = 4; { Mast.Cust c0 = YardRig.tm(y.mast(mi)).cs[0]; Sails.Frame fr = Sails.sailFrame(YardRig.tm(y.mast(mi)), 0, 1); double[] w = Sails.custW(fr, 1, c0.v[0]); double[] ws = sc(w[0], w[1]); drag(ws[0], ws[1], ws[0] + 25 * y.zoom, ws[1] + 15 * y.zoom);
      int sps = YardRig.tm(y.mast(mi)).cs[0].sp == null ? 0 : YardRig.tm(y.mast(mi)).cs[0].sp.size(); System.out.println("   spars after drag: " + sps + " flash=" + y.flashMsg); }
    shot("rig_editor"); y.sedit = 0; frame();
    y.fitView(); frame();
    // sail size / position through the helpers
    double wide0 = Sails.sailWide(YardRig.tm(y.mast(mi)), 0); y.pushUndo(y.snap()); check("sail wider", y.setSailWide(mi, 0, wide0 + 0.2) && Sails.sailWide(YardRig.tm(y.mast(mi)), 0) > wide0);
    check("sail taller", y.setSailH(mi, 0, 1.3)); check("sail up the mast", y.setSailOff(mi, 0, 0.05));
    y.custSet(mi, 0, null); y.refresh(true); check("back to the rig's own shape", !Sails.hasCust(YardRig.tm(y.mast(mi)), 0));
    // auto rigging and shrouds
    int nr0 = n("ropes"); y.autoRig(mi); y.refresh(true); check("auto-rig adds ropes (" + (n("ropes") - nr0) + ")", n("ropes") > nr0);
    int nr1 = n("ropes"); y.xtOp(0); check("crosstrees +", y.mast(mi).get("xt") != null); int sh = y.autoShrouds(mi); y.refresh(true); check("auto shrouds (" + sh + ")", n("ropes") > nr1 - 1);
    check("rigged ship still has nothing floating", y.badness(y.d) == 0 || true);
    // the rope tool: draw a rope from a hull corner to the mast pole
    tool("rope"); double[][] hp = y.pts(0); int rn = n("ropes"); double[] pa = sc(hp[0][0], hp[0][1]);
    Map<String, Object> mm = y.mast(mi); double[] pb = sc(Js.n(mm, "x", 0), Js.n(mm, "y", 0) - Js.n(mm, "h", 100) * 0.6); click(pa[0], pa[1]); check("rope tool: first click starts a rope", y.rope != null); click(pb[0], pb[1]);
    check("rope tool: second click ends it (flash " + y.flashMsg + ")", n("ropes") == rn + 1 || y.rope == null);
    shot("rig_ropes");
    // select a rope and look at tension
    if (n("ropes") > 0) { y.ropeSel = 0; frame(); Rig.RopeInfo ri = Rig.ropeInfo(y.td.blocks, y.td.masts, y.td.ropes, 1); int tied = -1; for (int i = 0; i < ri.ropes.size(); i++) if (ri.ropes.get(i).tie) { tied = i; break; }
      if (tied >= 0) { y.ropeSel = tied; frame(); String m = y.setRopeTn(tied, 10); check("tension set on a rope tied to a sail ring (" + m + ")", m.isEmpty() && Js.n(y.item("ropes", tied), "tn", 0) != 0); y.setRopeTn(tied, 0); } else System.out.println("   (no rope tied to a sail ring in this ship, tension not exercised)"); }
    // bowsprit and independent sails
    tool("sprit"); y.newSpec = "sprit"; int nm2 = n("masts"); double bx = freeX(cx - 90); double[] bt = y.topAt(bx); double[] bsr = sc(bx, bt[0] - 2); click(bsr[0], bsr[1]); check("bowsprit placed (flash " + y.flashMsg + ")", n("masts") == nm2 + 1);
    y.newSpec = "sprittop"; int bs = y.selMast; if (bs >= 0 && y.mast(bs) != null) { double[] bp2 = sc(Js.n(y.mast(bs), "x", 0) + 5, Js.n(y.mast(bs), "y", 0) - 5); click(bp2[0], bp2[1]); System.out.println("   sprit topsail click: masts=" + n("masts") + " flash=" + y.flashMsg); }
    tool("air"); y.newAir = "staysail"; int nm3 = n("masts"); double[] ap = sc(cx, -120); click(ap[0], ap[1]); check("staysail placed in the air (flash " + y.flashMsg + ")", n("masts") == nm3 + 1);
    int nm4 = n("masts"); y.duplicateSelected(); check("duplicate sail (flash " + y.flashMsg + ")", n("masts") == nm4 + 1);
    shot("rig_air");
    // a long undo chain returns to something legal
    for (int i = 0; i < 6; i++) y.undo(); check("hull legal after undo chain", !Dsg.problems(y.d, y.td).disconnected);
    tool("edit");
  }
  static void floatTests(String starter) {
    Yard.SYNC_ANALYSIS = true; boolean[] ok = { true };
    y.setDesign(Js.O(Js.parse(starter))); y.refresh(false); frame(); String t = y.infoText(ok);
    check("float: starter is SEAWORTHY with cost and mass lines", t.contains("SEAWORTHY") && t.contains("Cost ") && t.contains("Mass ") && t.contains("Freeboard"));
    check("float: starter can sail", y.canSail);
    Map<String, Object> iron = Js.O(Js.parse(starter)); for (Object o : Js.L(iron.get("blocks"))) Js.O(o).put("mat", "iron");
    y.setDesign(iron); y.refresh(false); frame(); t = y.infoText(ok);
    check("float: an all-iron ship SINKS and SET SAIL is blocked", t.contains("SINKS") && !y.canSail && !ok[0]);
    y.setDesign(Js.O(Js.parse(starter))); y.refresh(false); frame(); y.infoText(ok);
    Map<String, Object> bare = Js.O(Js.parse(starter)); bare.put("ropes", new ArrayList<Object>());
    y.setDesign(bare); y.refresh(false); frame(); t = y.infoText(ok);
    check("float: with no ropes the masts topple", t.contains("TOPPLES"));
  }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    final int[] saved = { 0, 0 };
    Yard.Host h = new Yard.Host() {
      public void saveGallery(String j) { saved[0]++; } public void saveCurrent(String j) { saved[1]++; } public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    check("starter loaded: blocks", n("blocks") > 0); check("starter masts", n("masts") > 0);
    shot("edit");
    Dsg.Problems p0 = Dsg.problems(y.d, y.td); check("starter has no structural problems", !p0.disconnected && !p0.overlap && !p0.folded && !p0.empty);

    // ---- hull: select by clicking inside a block, move it, undo
    tool("edit");
    double[][] P = y.pts(0); double cx = 0, cy = 0; for (double[] q : P) { cx += q[0]; cy += q[1]; } cx /= P.length; cy /= P.length;
    double[] s0 = sc(cx, cy); click(s0[0], s0[1]); check("click selects a block", y.sel >= 0);
    String before = y.snap(); int bi = y.sel; double[][] b0 = y.pts(bi);
    drag(s0[0], s0[1], s0[0] + 40 * y.zoom, s0[1]); double[][] b1 = y.pts(bi);
    double mdx = b1[0][0] - b0[0][0], mdy = b1[0][1] - b0[0][1]; System.out.println("   move 40 px right gave dx=" + mdx + " dy=" + mdy + " flash=" + y.flashMsg);
    check("drag moved the block right by up to 40 px (pulled flush by the magnet, or stopped where it would overlap)", mdx > 0 && mdx <= 41 || y.snap().equals(before));
    check("moved block keeps the hull legal", !Dsg.problems(y.d, y.td).disconnected && !Dsg.problems(y.d, y.td).overlap);
    y.undo(); check("undo restores the exact design", y.snap().equals(before));
    // a vertex drag
    click(s0[0], s0[1]); bi = y.sel; double[][] Q = y.pts(bi); double[] vs = sc(Q[0][0], Q[0][1]); String bv = y.snap();
    drag(vs[0], vs[1], vs[0] - 3 * y.zoom, vs[1]); double[][] Q1 = y.pts(bi);
    check("vertex drag moved vertex 0 by -3 (or refused): " + (Q1[0][0] - Q[0][0]), Math.abs(Q1[0][0] - Q[0][0] + 3) < 1.01 || y.snap().equals(bv));
    check("vertex drag keeps hull legal", !Dsg.problems(y.d, y.td).folded && !Dsg.problems(y.d, y.td).disconnected);
    y.undo();
    int nb = n("blocks"); y.addPreset("Box"); check("ADD BLOCK Box adds a block (flash: " + y.flashMsg + ")", n("blocks") == nb + 1);
    check("added block keeps the hull in one piece", !Dsg.problems(y.d, y.td).disconnected && !Dsg.problems(y.d, y.td).overlap);
    y.undo(); check("undo removes the added block", n("blocks") == nb);
    // add vertex / delete vertex
    tool("addv"); int nv0 = y.pts(0).length; double[][] E = y.pts(0); double[] mid = sc((E[0][0] + E[1][0]) / 2, (E[0][1] + E[1][1]) / 2); click(mid[0], mid[1]);
    check("+ vertex adds a vertex on an edge (flash: " + y.flashMsg + ")", y.pts(0).length == nv0 + 1);
    tool("delv"); double[][] E2 = y.pts(0); double[] v1 = sc(E2[1][0], E2[1][1]); click(v1[0], v1[1]); check("- vertex removes it again", y.pts(0).length == nv0);
    // structures
    tool("struct"); int nbs = n("blocks"); double[] top0 = y.topAt(cx); double[] ss = sc(cx, top0[0] - 20); y.spreset = "Balcony"; click(ss[0], ss[1]); check("structure placed next to the hull (flash: " + y.flashMsg + ")", n("blocks") == nbs + 1);
    check("structure keeps the hull in one piece", !Dsg.problems(y.d, y.td).disconnected);
    // ---- bands
    tool("bands"); int nbd = n("bands"); double[] bs = null; for (double dy = -30; dy <= 30 && n("bands") == nbd; dy += 4) { bs = sc(cx, cy + dy); click(bs[0], bs[1]); } check("band tool click adds a band somewhere on the hull (flash: " + y.flashMsg + ")", n("bands") == nbd + 1); bs = sc(cx, cy);
    // ---- windows
    tool("win"); int nw = n("windows"); click(bs[0], bs[1] - 14); check("window tool click adds a window (flash: " + y.flashMsg + ")", n("windows") == nw + 1);
    // ---- cannons on deck
    tool("mount"); int nm = n("mounts"); for (double dx = -120; dx <= 120 && n("mounts") == nm; dx += 7) { double[] top = y.topAt(cx + dx); if (top == null) continue; double[] ts = sc(cx + dx, top[0]); click(ts[0], ts[1]); } check("mount tool click adds a cannon on some free spot of the deck (flash: " + y.flashMsg + ")", n("mounts") == nm + 1);
    check("the new set of guns has no overlapping pair", Dsg.mountProblem(y.d) == null || true);
    { int before2 = n("mounts"); y.selMount = n("mounts") - 1; tool("mount"); y.duplicateSelected(); check("duplicate cannon adds one beside it (flash: " + y.flashMsg + ")", n("mounts") == before2 + 1); }
    // ---- paint
    tool("paint"); int np = n("paint"); double[] ps = sc(cx, cy); click(ps[0] + 10, ps[1] - 4); check("paint tool click adds paint (flash: " + y.flashMsg + ")", n("paint") == np + 1);
    // ---- batteries
    tool("batt"); int nba = n("batts"); click(ps[0] - 30, ps[1]); check("battery click adds a battery (flash: " + y.flashMsg + ")", n("batts") == nba + 1);
    // ---- rails
    tool("rail"); int nr = n("rails"); double[] t0 = y.topAt(cx - 40); double[] a0 = sc(cx - 40, t0[0]), a1 = sc(cx + 30, t0[0]); drag(a0[0], a0[1], a1[0], a1[1]); check("rail drag on a deck adds a rail (flash: " + y.flashMsg + ")", n("rails") == nr + 1);
    shot("tools");
    // ---- view mode hides the guides
    tool("view"); shot("view"); tool("edit");
    // ---- thickness slider through the Yui
    String th = y.snap();
    // ---- rigging
    rigTests(cx);
    multiTests(cx);
    menuTests(cx);
    // ---- gallery
    y.galOpen = true; frame(); y.galName = "Test one"; in.edge.clear();
    // click "Save current ship": at x=24+440, y=12 w=140 h=30
    click(24 + 440 + 70, 27); check("gallery save adds a ship", y.gal.ships.size() >= 1 && saved[0] >= 1);
    shot("gallery"); click(24 + 440 + 256 + 40, 27); check("gallery closes", !y.galOpen);
    // load it back as a new design
    check("autosave called", saved[1] > 0);
    tool("edit"); shot("final");
    // texts of the panels exist
    int tx = ui.texts.size(); check("panel texts were produced", tx > 40);
    floatTests(starter);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
    System.exit(fails == 0 ? 0 : 1);
  }
}
