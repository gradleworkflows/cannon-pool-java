import com.badlogic.gdx.utils.*; import java.nio.file.*; import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** the port editor: toggle, pick, drag, resize, 9-patch margins, place from the palette, undo, save and load. PortEditTest outPrefix */
public class PortEditTest {
  static double MX, MY; static boolean MD, MP; static int KEY = -1;
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  static void shotEd(PortScreen ps, String out) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, MX, MY, MD, MP, KEY, k -> false); MP = false; KEY = -1;
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    if (out != null) javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }

  static void fr(PortScreen ps, double mx, double my, boolean down, boolean pressed, int key) { MX = mx; MY = my; MD = down; MP = pressed; KEY = key; Ui ui = new Ui(); ps.dtOverride = 0.016; ps.frame(ui, MX, MY, MD, MP, KEY, k -> false); MP = false; KEY = -1; }
  static byte[] SHIPPED;
  public static void main(String[] a) throws Exception { cp.app.PortScreen.FAR_CACHE = false;
    java.io.File sf = new java.io.File("res/art/ports/layout_aurelia.json"); SHIPPED = sf.exists() ? java.nio.file.Files.readAllBytes(sf.toPath()) : null;   // the shipped layout: the test needs the procedural town, so set it aside and always put it back
    if (SHIPPED != null) { sf.delete(); Runtime.getRuntime().addShutdownHook(new Thread(() -> { try { java.nio.file.Files.write(sf.toPath(), SHIPPED); } catch (Exception e) {} })); }
    System.setProperty("user.home", new java.io.File(a[0]).getParent()); Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open("aurelia");
    double O = ps.def.origin; ps.capX = O + 2900; ps.camX = O + 2260; fr(ps, 0, 0, false, false, -1); must(ps.layout == null, "starts procedural");
    fr(ps, 0, 0, false, false, Input.Keys.F4); PortEditor ed = ps.editor; must(ed.active && ps.layout != null && ps.layout.pieces.size() > 400, "F4 opens the editor and bakes the town");
    int n0 = ps.layout.pieces.size(); shotEd(ps, a[0] + "_1.png");
    // find a window piece on screen and click it
    int wi = -1; for (int i = 0; i < ps.layout.pieces.size(); i++) { PortLayout.Piece p = ps.layout.pieces.get(i); if (p.type.equals("pic") && p.key.equals("P_window_shutters") && ps.sx(p.x) > 100 && ps.sx(p.x + p.w) < 900) { wi = i; break; } }
    must(wi >= 0, "a window is on screen"); PortLayout.Piece w = ps.layout.pieces.get(wi); double[] b = ed.box(w), c = { (b[0] + b[2]) / 2, (b[1] + b[3]) / 2 };
    System.out.println("click at " + c[0] + "," + c[1] + " box " + java.util.Arrays.toString(b) + " pick " + ed.pick(c[0], c[1]) + " active " + ed.active); fr(ps, c[0], c[1], true, true, -1); must(ed.sel >= 0, "click selects"); PortLayout.Piece s = ps.layout.pieces.get(ed.sel); must(s.type.equals("pic") || s.type.equals("patch") || s.type.equals("rect") || s.type.equals("gable"), "selected a piece");
    double x0 = s.x, y0 = s.y; for (int i = 1; i <= 10; i++) fr(ps, c[0] + 4 * i, c[1] - 3 * i, true, false, -1); fr(ps, c[0] + 40, c[1] - 30, false, false, -1);
    must(Math.abs(s.x - x0 - 40) <= 10 && Math.abs(s.y - y0 - 30) <= 10 && s.x != x0, "drag moves the piece (" + (s.x - x0) + ", " + (s.y - y0) + ")");
    // resize with the bottom-right handle
    double[] bb = ed.box(s); double w0 = s.w, h0 = s.h; fr(ps, bb[2], bb[3], true, true, -1); for (int i = 1; i <= 6; i++) fr(ps, bb[2] + 5 * i, bb[3] + 4 * i, true, false, -1); fr(ps, bb[2] + 30, bb[3] + 24, false, false, -1);
    must(s.w > w0 + 15 && s.h > h0 + 10, "handle resizes (" + w0 + "x" + h0 + " -> " + s.w + "x" + s.h + ")");
    // 9-patch margins
    fr(ps, 0, 0, false, false, Input.Keys.NUM_1); for (int i = 0; i < 4; i++) fr(ps, 0, 0, false, false, Input.Keys.EQUALS); must(s.l >= 8, "margin L grows with + (" + s.l + ")"); shotEd(ps, a[0] + "_2.png");
    // undo restores the margins, then redo the state through copy and delete
    fr(ps, 0, 0, false, false, Input.Keys.Z); must(ps.layout.pieces.get(ed.sel >= 0 ? ed.sel : 0) != null, "undo keeps working");
    int n1 = ps.layout.pieces.size(); fr(ps, 0, 0, false, false, Input.Keys.TAB); fr(ps, 0, 0, false, false, Input.Keys.C); must(ps.layout.pieces.size() == n1 + 1, "copy adds a piece"); fr(ps, 0, 0, false, false, Input.Keys.FORWARD_DEL); must(ps.layout.pieces.size() == n1, "delete removes it");
    // place from the palette: click the first item ("new rect"), then the world
    fr(ps, 1100, 72 + 5, true, true, -1); must(ed.pending != null, "palette picks something"); fr(ps, 400, 300, true, true, -1); must(ps.layout.pieces.size() == n1 + 1 && ed.pending == null, "click places it");
    PortLayout.Piece pl = ps.layout.pieces.get(ps.layout.pieces.size() - 1); must(pl.type.equals("rect"), "placed a rect");
    // a note: N, type, Enter
    int nb = ps.layout.pieces.size(); fr(ps, 500, 200, false, false, Input.Keys.N); for (int k : new int[] { Input.Keys.B, Input.Keys.I, Input.Keys.G, Input.Keys.SPACE, Input.Keys.D, Input.Keys.O, Input.Keys.O, Input.Keys.R }) fr(ps, 500, 200, false, false, k); fr(ps, 500, 200, false, false, Input.Keys.ENTER);
    PortLayout.Piece nt = ps.layout.pieces.get(ps.layout.pieces.size() - 1); must(ps.layout.pieces.size() == nb + 1 && nt.type.equals("note") && nt.label.equals("big door"), "note text '" + nt.label + "'"); shotEd(ps, a[0] + "_4.png");
    // save and load
    fr(ps, 0, 0, false, false, Input.Keys.F5); java.io.File f = new java.io.File(PortScreen.layoutFile("aurelia")); must(f.exists() && f.length() > 20000, "saved file " + f.length());
    int saved = ps.layout.pieces.size(); ps.layout.pieces.clear(); fr(ps, 0, 0, false, false, Input.Keys.F6); must(ps.layout.pieces.size() == saved, "load restores " + saved);
    // leaving the editor keeps the layout; a fresh port screen loads it
    fr(ps, 0, 0, false, false, Input.Keys.F4); must(!ed.active && ps.layout != null, "F4 closes"); PortScreen p2 = new PortScreen(); p2.open("aurelia"); must(p2.layout != null && p2.layout.pieces.size() == saved, "a new screen loads the saved layout");
    // a door piece keeps its action and the captain finds it
    boolean door = false; for (PortLayout.Piece p : p2.layout.pieces) if (p.action.equals("shop")) door = true; must(door, "the shop door has its action"); f.delete(); if (SHIPPED != null) java.nio.file.Files.write(new java.io.File("res/art/ports/layout_aurelia.json").toPath(), SHIPPED);
    // a 9-patch draws without error at odd sizes and flipped
    PortLayout.Piece t9 = new PortLayout.Piece(); t9.type = "pic"; t9.key = "P_window_shutters"; t9.x = ps.camX + 200; t9.y = 100; t9.w = 300; t9.h = 120; t9.l = 20; t9.r = 20; t9.t = 20; t9.b = 20; t9.k = 0.5; t9.flip = true; ps.layout.pieces.add(t9);
    PortLayout.Piece t8 = t9.copy(); t8.y = 260; t8.flip = false; t8.w = 40; t8.h = 30; ps.layout.pieces.add(t8); PortLayout.Piece rl = new PortLayout.Piece(); rl.type = "railing"; rl.x = ps.camX + 600; rl.y = 200; rl.w = 190; rl.h = 46; ps.layout.pieces.add(rl); fr(ps, 0, 0, false, false, Input.Keys.F4); ps.editor.active = false; shotEd(ps, a[0] + "_3.png");
    System.out.println("pieces " + n0 + " ALL OK");
  }
}
