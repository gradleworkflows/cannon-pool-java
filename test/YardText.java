import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the shipyard headless: mouse clicks and drags in screen units, then checks the design and writes pictures:  YardText ship.json */
public class YardText {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static Set<String> seen=new HashSet<>(); static int bad;
  static void scan(String ctx) { ui.fitTexts(); for (Ui.Text t : ui.texts) { if (t.s == null || t.col == Ui.SHADOW) continue; for (String ln : t.s.split("\n")) { double w = t.head ? Ui.headWidth(ln, t.size) : Ui.textWidth(ln, t.size), x0 = t.center ? t.x - w / 2 : t.x, x1 = x0 + w; double[] pl = null; double ay = t.y + t.size * 0.6, ba = 1e18; for (double[] p : ui.platesDrawn) if (t.x >= p[0] && t.x <= p[0] + p[2] && ay >= p[1] && ay <= p[1] + p[3] && p[2] * p[3] < ba) { ba = p[2] * p[3]; pl = p; } double[] pn = null; ba = 1e18; for (double[] p : ui.panelsDrawn) if (t.x >= p[0] && t.x <= p[0] + p[2] && ay >= p[1] && ay <= p[1] + p[3] && p[2] * p[3] < ba) { ba = p[2] * p[3]; pn = p; } String why = x0 < -1 || x1 > 1281 ? "screen" : pl != null && (x0 < pl[0] - 1 || x1 > pl[0] + pl[2] + 1) ? "plate" : pn != null && pl == null && (x0 < pn[0] - 1 || x1 > pn[0] + pn[2] + 1) ? "panel" : null; if (why != null && seen.add(ln)) { bad++; System.out.println(ctx + " " + why + " x=" + (int) x0 + ".." + (int) x1 + " y=" + (int) t.y + " size=" + String.format("%.1f", t.size) + " \"" + ln + "\""); } } } }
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


  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); final String ship = new String(Files.readAllBytes(Paths.get(a[0])));
    Gallery gg = new Gallery(); gg.addText(ship, "x.json"); final String starter = new Gallery.Entry[0].length == 0 ? null : null;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String st = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); scan("start");
    String[] tools = { "edit","addv","delv","struct","batt","paint","rail","mount","bands","win","mast","sprit","air","rope","hull","deck","beam","stair","hdoor","sel","room","ammo","furn","bed","hammock","wall","door","open" };
    for (String t : tools) { try { tool(t); frame(); scan(t); for (int sc = 0; sc < 2400; sc += 300) { y.leftScroll = sc; frame(); scan(t + "@" + sc); } y.leftScroll = 0; } catch (Throwable e) { System.out.println("tool " + t + ": " + e); } }
    System.out.println("bad " + bad);
  }
}
