import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
public class WinShip {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.refresh(true); System.out.println("mounts after load " + y.count("mounts") + " (design had " + ((List<?>) sh.get(0).design.get("mounts")).size() + ")");
    y.sync(); double[] bx = y.hullBox(); java.util.List<Object> W = y.list("windows"); W.clear(); int[] ks = { 3, 8, 14, 17, 20, 24, 26, 28, 33 };
    for (int i = 0; i < ks.length; i++) { Map<String,Object> w = new LinkedHashMap<>(); w.put("x", bx[0] + 90 + i * 40.0); w.put("y", bx[2] + (bx[3] - bx[2]) * 0.42); w.put("w", 16.0); w.put("h", Math.round(16 * cp.draw.WinArt.aspect(ks[i]))); w.put("s", (double) (100 + ks[i])); w.put("fl", false); W.add(w); }
    y.refresh(true); for (int i = 0; i < 8; i++) frame(); y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image();
    javax.imageio.ImageIO.write(im, "png", new java.io.File("/tmp/winship.png")); System.out.println("windows " + y.td.windows.size() + " ok");
  }
}
