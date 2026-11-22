import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  WallShot out_prefix [ship index] */
public class WallShot {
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
    in = new YIn(); y = new Yard(h); frame(); frame(); Quarters.auto(y.d); y.refresh(false); frame();
    y.interiorOn(); frame(); frame(); y.fitView(); frame();
    Design td = Design.parse(Js.str(y.d)); Design.Deck dk = td.decks.get(0); double xm = (dk.x0 + dk.x1) / 2, ytop = dk.y - 90, ybot = dk.y + 2;
    int w0 = n("walls"); y.interiorTool("wall"); frame();
    double[] p0 = sc(xm, ybot), p1 = sc(xm, ytop); click(p0[0], p0[1]); click(p1[0], p1[1]); System.out.println("   flash: " + y.flashMsg);
    check("wall tool adds a wall", n("walls") == w0 + 1);
    Design t2 = Design.parse(Js.str(y.d)); if (t2.walls.size() > 0) { Design.Wall W = t2.walls.get(0); check("wall is upright", Math.abs(W.a[0] - W.b[0]) < 0.5); }
    shot("wall");
    y.undo(); frame(); check("undo removes the wall", n("walls") == w0);
    y.interiorTool("sel"); click(p0[0], (p0[1] + p1[1]) / 2); frame(); shot("wall_sel");
    key((char) 8); check("delete removes the wall", n("walls") == w0);
    String sv = Js.str(y.d); check("save keeps the walls key", sv.contains("\"walls\""));
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
