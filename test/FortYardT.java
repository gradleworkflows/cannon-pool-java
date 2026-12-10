import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.util.*;

/** drives the fort yard headless:  FortYardT out_prefix */
public class FortYardT {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre; static String saved;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static int n(String k) { return y.count(k); }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) { check("a fort never saves over the ship", false); } public void sail(Map<String, Object> d) {} public void exit() {}
      public void saveFort(String j) { saved = j; } public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Dsg.blankDesign(); } };
    in = new YIn(); y = new Yard(h); Fort f = Fort.sample(); y.enterFort(f); frame(); frame(); shot("1_open");
    check("fort mode on", y.isFort()); check("sample structure loaded: blocks " + n("blocks"), n("blocks") > 20); check("no ship block limit: " + YardBase.MAX_BLOCKS, YardBase.MAX_BLOCKS >= 1000); check("build area is 1.5x the sandbox yard: " + YardBase.limX + " x " + YardBase.limY, YardBase.limX == 4200 && YardBase.limY == 2100);
    boolean[] ok = { true }; String t = y.infoText(ok); check("report says FORT, not a float test", !t.contains("Float test") && t.contains("Garrison")); System.out.println(t.split("\n")[0] + " | " + t.split("\n")[3]);
    check("crew from bunks: " + y.quarters().crewCount(), y.quarters().crewCount() > 0);
    // place a tall tower far from anything, with 8 floors (a ship yard would refuse it)
    y.ws = "PARTS"; y.setTool("part"); y.ft.floors = 8; y.ft.pW = 400; int b0 = n("blocks"), d0 = n("decks"); y.fitView(); frame(); double[] c = { 940, y.dtf(0, -f.islandH - 10)[1] }; click(c[0], c[1]);
    System.out.println("   tool " + y.tool + " click " + java.util.Arrays.toString(c) + " flash " + y.flashMsg + " zoom " + y.zoom); check("a tower of 8 floors is built: blocks " + n("blocks") + " decks " + n("decks"), n("blocks") > b0 + 10 && n("decks") >= d0 + 7);
    shot("2_tower"); y.undo(); check("undo takes the tower away", n("blocks") == b0);
    // a gun on a roof, anywhere, facing left
    y.setTool("mount"); y.fortDir = -1; int m0 = n("mounts"); double[] g1 = y.dtf(-300, -f.islandH - 300); click(g1[0], g1[1]); check("a gun stands where it was put: mounts " + n("mounts"), n("mounts") == m0 + 1);
    Map<String, Object> m = y.item("mounts", n("mounts") - 1); System.out.println("   gun at " + m.get("x") + "," + m.get("y") + " dir " + m.get("dir")); check("it faces left", Js.n(m, "dir", 1) < 0);
    // free blocks: a block overlapping another is allowed and a block far from everything too
    y.setTool("edit"); y.addPreset("Slab"); int b1 = n("blocks"); y.addPreset("Slab"); check("two blocks may overlap and float apart: " + n("blocks"), n("blocks") == b1 + 1);
    // the island
    y.setTool("fort"); frame(); double w0 = y.fort.islandW; y.ft.cfg().put("islandW", 3000.0); y.ft.readCfg(); y.refresh(true); check("island width follows the design", y.fort.islandW == 3000); y.fitView(); frame(); shot("3_island");
    check("saved to the fort file: " + (saved != null), saved != null && saved.contains("\"body\""));
    Fort back = Fort.fromJson(saved); check("saved fort loads back with the same guns", back != null && Js.L(back.body.get("mounts")).size() == n("mounts"));
    Design dz = back.toDesign(); check("it builds a battle design: fort " + dz.fort + ", blocks " + dz.blocks.size(), dz.fort && dz.blocks.size() > n("blocks"));
    // interior editor opens on it
    y.interiorOn(); frame(); frame(); check("interior editor opens in a fort", y.interiorIsOn()); y.fitView(); frame(); shot("4_interior");
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
