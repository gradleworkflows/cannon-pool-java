import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** LayerShot out_prefix [ship index]: interior editor with the layers panel, one layer selected (the one above ghosted, hull end lines) */
public class LayerShot {
  static Yard y; static YIn in; static Ui ui = new Ui(); static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    pre = a[0]; int idx = a.length > 1 ? Integer.parseInt(a[1]) : 0; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(idx).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); y.interiorOn(); frame(); frame(); y.fitView(); frame(); shot("0_none");
    java.lang.reflect.Field ig = Yard.class.getDeclaredField("ig"); ig.setAccessible(true); Object yi = ig.get(y); Class<?> c = yi.getClass();
    for (int pick = 1; pick <= 2; pick++) { java.lang.reflect.Field k = c.getDeclaredField("selK"), i = c.getDeclaredField("selI"); k.setAccessible(true); i.setAccessible(true); java.lang.reflect.Method lo = c.getDeclaredMethod("layerOrder", Design.class); lo.setAccessible(true);
      int[] ord = (int[]) lo.invoke(yi, y.td); k.set(yi, "deck"); i.setInt(yi, ord[pick]); frame(); frame(); shot("layer" + pick); }
  }
}
