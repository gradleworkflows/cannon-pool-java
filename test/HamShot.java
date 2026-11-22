import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  HamShot out_prefix [ship index] */
public class HamShot {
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
  static int n(String k) { return y.count(k); }
  static double[] sc(double x, double yy) { return y.dtf(x, yy); }
  public static void main(String[] a) throws Exception {
    pre = a[0]; int idx = a.length > 1 ? Integer.parseInt(a[1]) : 0; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(idx).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    check("nothing is placed automatically: beds " + n("beds") + ", stairs " + n("stairs"), n("beds") == 0 && n("stairs") == 0);
    check("a ship without stairs cannot sail", !y.canSailNow()); Quarters.auto(y.d); y.refresh(false); frame();   // (test setup only)
    boolean[] ok = { true }; String t = y.infoText(ok); check("main editor says nothing about quarters when they are fine", !t.contains("CREW QUARTERS:")); check("with quarters it can sail", y.canSailNow());
    y.interiorOn(); frame(); frame(); check("interior mode on", y.interiorIsOn()); y.fitView(); frame(); shot("1_auto");
    // remember one bed and the stair that reaches the top deck, then clear the quarters
    Map<String, Object> bed0 = Js.O(Js.clone(y.item("beds", 0))), stairTop = null; for (Object o : Js.L(y.d.get("stairs"))) { Map<String, Object> m = Js.O(o); if (stairTop == null || Js.n(m, "y1", 0) < Js.n(stairTop, "y1", 0)) stairTop = Js.O(Js.clone(m)); }
    y.undo(); y.undo();
    y.d.put("beds", new ArrayList<Object>()); y.d.put("stairs", new ArrayList<Object>()); y.refresh(false); frame();
    check("with no stairs the ship cannot sail", !y.canSailNow()); t = y.infoText(ok); check("the info says why", t.contains("CREW QUARTERS:") && t.contains("staircase")); shot("2_empty");
    y.d.put("beds", new ArrayList<Object>()); y.refresh(false); frame();
    { Map<String, Object> rm = new LinkedHashMap<>(); double rx = Js.n(bed0, "x", 0), ry = Js.n(bed0, "y", 0); rm.put("type", "quarters"); rm.put("x0", rx - 120); rm.put("x1", rx + 120); rm.put("y0", ry - 200); rm.put("y1", ry + 10); List<Object> rl = Js.L(y.d.get("rooms")); if (rl == null) { rl = new ArrayList<>(); y.d.put("rooms", rl); } rl.add(rm); y.refresh(false); frame(); }
    y.interiorTool("hammock"); double bx = Js.n(bed0, "x", 0), by = Js.n(bed0, "y", 0);
    for (int k = 0; k < 4; k++) { double[] p = sc(bx - 40 + k * 22, by - 4); click(p[0], p[1]); System.out.println("   hammock " + k + " flash: " + y.flashMsg + "  beds " + n("beds")); }
    boolean any = false; for (Object o : Js.L(y.d.get("beds"))) if (Js.b(Js.O(o), "hammock")) any = true;
    check("hammock tool places hammocks (" + n("beds") + ")", n("beds") >= 2 && any); y.fitView(); frame(); shot("hammocks");
    Design dd = Design.parse(Js.str(y.d)); System.out.println("capacity " + Nav.capacity(dd));
    check("two hammocks 22 px apart hold " + Nav.capacity(dd), Nav.capacity(dd) == n("beds"));
    System.out.println(fails == 0 ? "ALL OK" : "FAILED " + fails);
  }
}
