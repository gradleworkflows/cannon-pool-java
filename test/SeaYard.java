import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the yard headless: the Boats & cranes tool.  SeaYard out_prefix */
public class SeaYard {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void key(char c) { in.edge.add((int) c); frame(); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static int n(String k) { return y.count(k); }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R = null;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); Quarters.auto(y.d); y.refresh(false); frame(); y.fitView(); frame();
    y.setTool("sea"); frame(); y.sync(); Design d = y.td; Design.Deck top = null; for (Design.Deck D : d.decks) if (top == null || D.y < top.y) top = D; double cx = (top.x0 + top.x1) / 2, f = Interior.seaFloor(d, cx);
    y.seaType = 3; double[] p0 = y.dtf(cx, f - 10); click(p0[0], p0[1]); System.out.println("   flash: " + y.flashMsg); check("a boat with no crane is refused", n("boats") == 0);
    y.seaType = 1; click(p0[0], p0[1]); check("a crane stands on the deck", n("cranes") == 1);
    y.seaType = 4; double[] p1 = y.dtf(cx + 14, f - 10); click(p1[0], p1[1]); System.out.println("   flash: " + y.flashMsg); check("a boat is stowed beside it", n("boats") == 1);
    double[] far = y.dtf(cx + 400, f - 10); click(far[0], far[1]); check("a second boat far from the crane is refused", n("boats") == 1);
    y.sync(); check("the design knows both", y.td.cranes.size() == 1 && y.td.boats.size() == 1 && y.td.boats.get(0).type == 4); shot("1_sea");
    y.seaSel = 100; key((char) 46); check("Delete removes the picked boat", n("boats") == 0); y.undo(); check("undo brings it back", n("boats") == 1);
    Roster R = new Roster(); R.newGame(); Roster.R = R; Shop.INFINITE = false; y.seaType = 2; double[] p2 = y.dtf(cx - 40, f - 10); click(p2[0], p2[1]); check("with none in the stores a crane is refused", n("cranes") == 1); System.out.println("   flash: " + y.flashMsg);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
