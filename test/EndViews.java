import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** EndViews out_prefix : the stacked build volumes (side, bow, stern) of the shipyard, as pictures */
public class EndViews {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void shot(String f) { SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    try { javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(f)); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    y.zoom = 0.1; y.ox = 640; y.oy = 120; frame(); shot(a[0] + "_all.png");
    y.zoom = 0.22; y.ox = 640 - YardDraw.endCx(false) * 0.22 - 300; y.oy = 380 - YardDraw.OFF_Y * 0.22; frame(); shot(a[0] + "_bow.png");
    double[] t = y.topPoint(false); System.out.println("top point z=" + t[0] + " y=" + t[1]);
  }
}
