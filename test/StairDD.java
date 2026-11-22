import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  StairDD out_prefix [ship index] */
public class StairDD {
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
    in = new YIn(); y = new Yard(h); frame(); frame(); y.interiorOn(); frame(); frame(); y.fitView(); frame();
    Design td = Design.parse(Js.str(y.d)); System.out.println("decks " + td.decks.size());
    for (int i = 0; i < td.decks.size(); i++) { Design.Deck D = td.decks.get(i); System.out.printf("deck %d x %.0f..%.0f top %.1f t %.0f%n", i, D.x0, D.x1, Interior.dkTop(D, (D.x0 + D.x1) / 2), D.t); }
    y.d.put("stairs", new ArrayList<Object>()); y.refresh(false); frame(); y.interiorTool("stair");
    for (int i = 0; i < td.decks.size(); i++) for (int j = 0; j < td.decks.size(); j++) { if (i == j) continue; Design.Deck A = td.decks.get(i), B = td.decks.get(j);
      double xa = Math.max(A.x0, B.x0) + 20, xb = Math.min(A.x1, B.x1) - 20; if (xb - xa < 40) continue; double ya = Interior.dkTop(A, xa), yb = Interior.dkTop(B, xb); if (yb > ya - 30) continue;
      y.flashMsg = ""; double[] p1 = sc(xa, ya), p2 = sc(xb, yb); click(p1[0], p1[1]); click(p2[0], p2[1]);
      System.out.printf("deck %d -> deck %d: climb %.0f run %.0f: %s %s%n", i, j, ya - yb, xb - xa, n("stairs") > 0 ? "placed" : "REFUSED", y.flashMsg); y.d.put("stairs", new ArrayList<Object>()); y.refresh(false); frame(); y.interiorTool("stair"); }
  }
}
