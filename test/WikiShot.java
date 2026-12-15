import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the shipyard headless: mouse clicks and drags in screen units, then checks the design and writes pictures:  WikiShot out_prefix */
public class WikiShot {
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
  static java.awt.Font uiFont; static java.awt.Font uiFont() { if (uiFont == null) { try { uiFont = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, new java.io.File("tools/TidalWraithPolished.ttf")); } catch (Exception e) { uiFont = new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 12); } } return uiFont; }
  public static void main(String[] a) throws Exception { Known.seeGun(10);
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() {
      public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    y.setTool("mount"); frame(); shot("panel");
    y.wikiOn = true; frame(); frame(); shot("collection"); y.wk.collection = false; frame(); shot("wiki_default");
    for (int i = 0; i < a.length - 1; i++) { y.wk.shown = Integer.parseInt(a[i + 1]); frame(); shot("wiki_" + a[i + 1]); }
    // scroll: wheel over the plaque, then drag the slider
    y.wk.shown = 34; frame(); frame(); double o0 = y.wk.off;
    in.mx = 300; in.my = 400; in.wheel = 3; frame(); frame(); check("wheel scrolls down", y.wk.off > o0); shot("scroll_wheel");
    double o1 = y.wk.off; in.wheel = -1; frame(); check("wheel scrolls back up", y.wk.off < o1);
    drag(64 + 530 - 14, 340, 64 + 530 - 14, 570); frame(); System.out.println("off " + o1 + " -> " + y.wk.off); check("slider drag reaches the end", y.wk.off > 40); shot("scroll_drag");
    y.wk.shown = 10; frame(); check("offset resets on another gun", y.wk.off == 0);
    // choose a gun from the wiki: the button at the bottom right
    y.wk.shown = 10; frame(); click(934, 600); frame();
    check("the wiki closed and gun 10 is chosen", !y.wikiOn && y.gun == 10); System.out.println("fails " + fails);
  }
}
