import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
/** renders the inside editor with the light field: LightT <hour> */
public class LightT {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  public static void main(String[] a) throws Exception {
    double hour = a.length > 0 ? Double.parseDouble(a[0]) : 12; GfxInside.HOUR = hour; LightField.SYNC = true;
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return null; } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.refresh(true); y.interiorOn(); double[] bx = y.hullBox(); double Z = System.getenv("Z") == null ? 2.6 : Double.parseDouble(System.getenv("Z")); double CX = System.getenv("CX") == null ? (bx[0] + bx[1]) / 2 : Double.parseDouble(System.getenv("CX")), CY = System.getenv("CY") == null ? bx[2] * 0.3 + bx[3] * 0.7 : Double.parseDouble(System.getenv("CY")); y.zoom = Z; y.ox = 640 - Z * CX; y.oy = 380 - Z * CY; y.refresh(true); for (int i = 0; i < 8; i++) frame(); Thread.sleep(200); for (int i = 0; i < 3; i++) frame();
    y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File("/tmp/light" + (int) hour + ".png")); System.out.println("lamps " + (y.td.furn == null ? 0 : y.td.furn.size()) + " done");
  }
}
