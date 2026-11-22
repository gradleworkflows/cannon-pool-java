import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  StairTry out_prefix [ship index] */
public class StairTry {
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
    in = new YIn(); y = new Yard(h); frame(); frame(); Quarters.auto(y.d); y.refresh(false); frame(); y.interiorOn(); frame(); frame(); y.fitView(); frame();
    Design td0 = Design.parse(Js.str(y.d)); ArrayList<double[]> ss = new ArrayList<>(); for (Design.Stair q : td0.stairs) ss.add(new double[] { q.x0, q.y0, q.x1, q.y1 });
    y.d.put("stairs", new ArrayList<Object>()); y.refresh(false); frame(); y.interiorTool("stair"); int ref = 0, tot = 0, bad = 0; java.util.TreeMap<String, Integer> why = new java.util.TreeMap<>();
    for (double[] q : ss.subList(0, Math.min(1, ss.size()))) for (double dy : new double[] { -14, -8, -3, 0, 3, 8, 14 }) for (double dx : new double[] { -12, -5, 0, 5, 12 }) {
      y.flashMsg = ""; double[] a1 = sc(q[0], q[1]), a2 = sc(q[2] + dx, q[3] + dy); click(a1[0], a1[1]); click(a2[0], a2[1]); tot++;
      if (n("stairs") > 0 && !new Nav(Design.parse(Js.str(y.d))).stairOk[0]) { bad++; System.out.printf("PLACED BUT NOT RESTING dx %+.0f dy %+.0f%n", dx, dy); }
      if (n("stairs") == 0) { ref++; System.out.printf("REFUSED dx %+.0f dy %+.0f: %s%n", dx, dy, y.flashMsg); System.out.flush(); why.merge(y.flashMsg + " @" + (dy < 0 ? "up" : "dn"), 1, Integer::sum); }
      y.d.put("stairs", new ArrayList<Object>()); y.refresh(false); frame(); y.interiorTool("stair"); }
    System.out.println("not resting " + bad + "; refused " + ref + " of " + tot + " " + why);
  }
}
