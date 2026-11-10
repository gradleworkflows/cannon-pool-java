package cp.yard;
import cp.*; import cp.draw.*; import cp.app.Ui; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  DeckTrim out_prefix [ship index] */
public class DeckTrim {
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
    Quarters.auto(y.d); y.refresh(false); frame(); y.interiorOn(); frame(); frame(); y.fitView(); frame();
    int di = Integer.parseInt(a.length > 3 ? a[3] : "0"); double dyPx = Double.parseDouble(a.length > 2 ? a[2] : "70");
    Design.Deck D0 = y.td.decks.get(di); Map<String, Object> dk = y.item("decks", di); dk.put("full", false); y.refresh(false); frame(); y.sync(); Design d = y.td; D0 = d.decks.get(di);
    System.out.println("before: decks " + n("decks") + " deck " + di + " x " + D0.x0 + ".." + D0.x1 + " y " + D0.y);
    y.interiorTool("sel"); y.ig.selK = null; double[] sp = null;
    for (double x = D0.x0 + 30; x < D0.x1 && sp == null; x += 5) { double yc = Interior.dkC(D0, x); Object[] hh = y.ig.hit(d, x, yc); if (hh != null && hh[0].equals("deck") && (Integer) hh[1] == di) sp = sc(x, yc); }
    System.out.println("grab point " + (sp == null ? "none" : sp[0] + "," + sp[1]));
    y.ig.press(sp[0], sp[1]); y.ig.drag(sp[0], sp[1] + dyPx * y.zoom); y.ig.release();
    System.out.println("flash: [" + y.flashMsg + "]  decks now " + n("decks"));
    for (int k = 0; k < n("decks"); k++) { Map<String, Object> m = y.item("decks", k); System.out.println("  deck " + k + " x " + Js.n(m, "x0", 0) + ".." + Js.n(m, "x1", 0) + " y " + Js.n(m, "y", 0) + " full " + m.get("full")); }
    frame(); shot("deck");
  }
}
