import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cached hull / rigging / end-view pieces of the yard must give the same picture as drawing them again: YardCacheT out_prefix [ship] */
public class YardCacheT {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static java.awt.image.BufferedImage frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame();
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); return im; }
  static int diff(java.awt.image.BufferedImage a, java.awt.image.BufferedImage b) { int n = 0; for (int x = 0; x < 1280; x++) for (int yy = 0; yy < 720; yy++) if (a.getRGB(x, yy) != b.getRGB(x, yy)) n++; return n; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; int idx = a.length > 1 ? Integer.parseInt(a[1]) : 0;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(idx).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame(); y.fitView(); frame(); java.awt.image.BufferedImage f1 = frame(), f2 = frame();
    System.out.println("frame vs next frame (cache hit): " + diff(f1, f2) + " pixels differ");
    java.lang.reflect.Field sc = YardDraw.class.getDeclaredField("segCache"); sc.setAccessible(true); ((Map<?, ?>) sc.get(y)).clear(); java.lang.reflect.Field db = YardDraw.class.getDeclaredField("decorBatch"); db.setAccessible(true); db.set(y, null);
    java.awt.image.BufferedImage f3 = frame(); System.out.println("cached vs redrawn: " + diff(f2, f3) + " pixels differ");
    javax.imageio.ImageIO.write(f3, "png", new java.io.File(a[0] + "_yard.png"));
  }
}
