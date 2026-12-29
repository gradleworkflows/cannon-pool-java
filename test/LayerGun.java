import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cutaway side view: YardModeShot out.png [ship] [zoomSteps] */
public class LayerGun {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static java.awt.image.BufferedImage frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame();
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); return im; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; int idx = 0;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame(); if (false) { Map<String, Object> dd = y.d; System.out.println(cp.yard.Furnisher.auto(dd)); System.out.println(cp.yard.Quarters.auto(dd)); y.refresh(true); } y.cutaway = true; y.setTool("view"); y.fitView(); frame(); if (a.length > 3) { y.zoomTo(Double.parseDouble(a[3]), 330, 560); frame(); } frame();
    java.util.List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "base_galleon.json", new int[1]); System.out.println("parsed ships " + sh.size() + (sh.isEmpty() ? "" : " name " + sh.get(0).name));
    java.lang.reflect.Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    String mode = a.length > 1 ? a[1] : "";
    if (mode.contains("cut")) y.cutaway = true;
    java.util.Map<String,Object> dd = y.d; cp.yard.Lay.make(dd, new double[] { 160, 100, 0 }); y.interiorOn(); for (int i = 0; i < 4; i++) frame();
    int before = y.count("mounts"); int act = 1; cp.yard.Lay.setActive(dd, act); y.refresh(true); for (int i = 0; i < 3; i++) frame();
    double[] t = y.topAt(-200); System.out.println("top at -200: " + (t == null ? "none" : t[0]));
    y.gun = 3; y.mountPlace(new double[] { -200, t[1 - 1] - 3 }); y.refresh(true);
    System.out.println("mounts " + before + " -> " + y.count("mounts"));
    java.util.Map<String,Object> g = y.item("mounts", y.count("mounts") - 1); System.out.println("last gun z=" + (g == null ? "-" : g.get("z")) + " x=" + (g == null ? "-" : g.get("x")));
    for (int lay : new int[] { 2, 1, 0 }) { cp.yard.Lay.setActive(dd, lay); y.refresh(true); int on = 0; for (Design.Mount mm2 : y.td.mounts) if (cp.yard.Lay.onActive(dd, mm2.z)) on++; System.out.println("layer " + lay + " (" + cp.yard.Lay.role(dd, lay) + ") guns shown " + on); }
    System.out.println("problem: '" + cp.yard.Dsg.mountProblem(dd) + "'");
    System.exit(0);
  }
}
