import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** renders weapon wiki pages at chosen sequence times and checks the data and the buttons:  WeaponWikiShot out_prefix */
public class WeaponWikiShot {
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
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() {
      public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    List<YardWeaponWiki.Arm> all = YardWeaponWiki.all(); check("66 weapons loaded: " + all.size(), all.size() == 66);
    for (YardWeaponWiki.Arm w : all) { if (Art.tex("gui:arm_" + w.id) == null) check("picture " + w.id, false); }
    y.weaponWikiOn = true; frame(); frame();
    String[] want = a.length > 1 ? a[1].split(",") : new String[] { "long_gun_20" }; double[] times = a.length > 2 ? Arrays.stream(a[2].split(",")).mapToDouble(Double::parseDouble).toArray() : new double[] { 0.3, 9, 10.3 };
    for (String id : want) {
      y.ww.tab = 0; int idx = -1; for (int i = 0; i < all.size(); i++) if (all.get(i).id.equals(id)) idx = i; check("found " + id, idx >= 0); y.ww.shown = idx; 
      for (double t : times) { y.ww.clock = 0; for (double c = 0; c < t; c += 0.1) y.ww.update(0.1); frame(); shot(id + "_" + (int) (t * 10)); }
    }
    in.edge.add(27); frame(); check("Esc closes", !y.weaponWikiOn);
    System.out.println("fails " + fails);
  }
}
