import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** renders every page of the sail wiki and checks the buttons:  StudShot out_prefix */
public class StudShot {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.next.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() {
      public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    Map<String, Object> st = Js.O(Js.parse(starter)); int cnt = 0;
    for (Object o : (List<Object>) st.get("masts")) { Map<String, Object> m = Js.O(o); if ("square".equals(m.get("rig") == null ? "square" : m.get("rig"))) { m.put("stud", new ArrayList<Object>(Arrays.asList(3.0, 3.0, 1.0))); cnt++; } }
    { List<Object> ml = (List<Object>) st.get("masts"); Map<String, Object> g = Js.O(Js.parse(Js.str(ml.get(0)))); g.put("rig", "gaff"); g.put("tiers", 1.0); g.put("x", ((Number) g.get("x")).doubleValue() - 200); g.remove("cs"); g.remove("stud"); ml.add(g); }
    final String studJson = Js.str(st); System.out.println("square masts with studs " + cnt);
    h = new Yard.Host() {
      public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(studJson)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); frame();
    y.zoom = 0.45; frame(); shot("yard");
    y.setTool("mast"); frame(); frame(); shot("panel");
    System.out.println("fails " + fails);
  }
}
