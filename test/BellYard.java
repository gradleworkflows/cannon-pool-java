import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  BellYard out_prefix [ship index] */
public class BellYard {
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
    pre = a[0]; int idx = a.length > 1 ? Integer.parseInt(a[1]) : 0; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R = null;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(idx).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); Quarters.auto(y.d); y.refresh(false); frame(); y.fitView(); frame();
    y.setTool("bell"); frame(); y.sync(); Design d = y.td; int db = -1; double fl = 0, bx = 0;
    // find a place with a floor: the middle of the hull
    double mx = 0; int cnt = 0; for (Block b : d.blocks) for (double[] p : b.pts) { mx += p[0]; cnt++; } mx /= Math.max(1, cnt); bx = mx;
    double[] col = Interior.hullColumn(d, bx); fl = Interior.bellFloor(d, bx, (col[0] + col[1]) / 2, 1); double h1 = (Double) Smiths.BELLS[1][3];
    System.out.println("   hull column " + Arrays.toString(col) + " floor " + fl + " decks " + d.decks.size());
    double[] bad = sc(bx, fl - 200); click(bad[0], bad[1]); System.out.println("   flash: " + y.flashMsg); check("a bell far above the deck is refused", n("bells") == 0);
    double[] ok = sc(bx, fl - 30 - h1 / 2); click(ok[0], ok[1]); System.out.println("   flash: " + y.flashMsg); check("a bell within reach is hung", n("bells") == 1); shot("1_bell");
    y.sync(); check("the design knows the bell", y.td.bells.size() == 1 && Interior.bellWhy(y.td, y.td.bells.get(0).x, y.td.bells.get(0).y, 1) == null);
    key((char) 46); check("Delete removes it", n("bells") == 0); y.undo(); check("undo brings it back", n("bells") == 1);
    Roster R = new Roster(); R.newGame(); Roster.R = R; Shop.INFINITE = false; click(ok[0] + 60, ok[1]); System.out.println("   bells now " + n("bells")); check("with no bell in the stores another is refused", n("bells") == 1); System.out.println("   flash: " + y.flashMsg);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
