import cp.*; import cp.draw.*; import cp.app.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** PanelDrag out_prefix : the forge screen driven by clicks, the numbers, casting, the calendar, saving, the shop's metals and the gun drawn on a ship */
public class PanelDrag {
  static final double CXW = 306;
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(Ui u, String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(u.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    u.fitTexts(); for (Ui.Text t : u.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster R = Roster.R; R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); double w0 = Yard.LW, r0 = Yard.RW;
    drag(Yard.LX + Yard.LW + 2, 300, Yard.LX + Yard.LW + 120, 300); check("the left panel widens: " + w0 + " -> " + Yard.LW, Yard.LW > w0 + 100);
    drag(Yard.RX - 2, 300, Yard.RX - 90, 300); check("the right panel widens: " + r0 + " -> " + Yard.RW + " rx " + Yard.RX, Yard.RW > r0 + 80 && Math.abs(Yard.RX + Yard.RW - 1272) < 1);
    drag(Yard.LX + Yard.LW + 2, 300, 20, 300); check("the left panel stops at its least: " + Yard.LW, Yard.LW >= Yard.PMIN - 0.01 && Yard.LW <= Yard.PMIN + 0.01);
    drag(Yard.LX + Yard.LW + 2, 300, 1200, 300); check("the drawing area keeps a least width: " + (Yard.RX - Yard.LX - Yard.LW), Yard.RX - Yard.LX - Yard.LW >= Yard.MAIN_MIN - 1);
    frame(); shot(ui, "wide"); System.out.println("fails " + fails);
  }
}
