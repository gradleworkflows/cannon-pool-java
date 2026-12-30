import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
public class BellTest {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.refresh(true); System.out.println("mounts after load " + y.count("mounts") + " (design had " + ((List<?>) sh.get(0).design.get("mounts")).size() + ")");
    y.sync(); Design d = y.td; y.setTool("bell"); int ok = 0, tried = 0, bad = 0;
    int b0 = y.count("bells"); for (int i = b0; i > 0; i--) { y.belSel = 0; y.deleteBell(); } System.out.println("cleared, bells=" + y.count("bells"));
    double[] bx = y.hullBox(); y.belType = 2;
    for (double x = bx[0] + 30; x < bx[1] - 30; x += 40) for (double yy = bx[2]; yy < bx[3]; yy += 25) { tried++; int before = y.count("bells"); y.sync(); y.bellPress(new double[] { x, yy }); if (y.count("bells") > before) { ok++; Map<String,Object> b = y.item("bells", y.count("bells") - 1); y.sync(); if (Interior.bellWhy(y.td, b.get("x") instanceof Number ? ((Number) b.get("x")).doubleValue() : 0, ((Number) b.get("y")).doubleValue(), 2) != null) bad++; y.belSel = y.count("bells") - 1; y.deleteBell(); } }
    System.out.println("clicks=" + tried + " placed=" + ok + " placed-but-invalid=" + bad);
    // drag a bell across the ship
    y.sync(); y.bellPress(new double[] { (bx[0] + bx[1]) / 2, (bx[2] + bx[3]) / 2 }); System.out.println("bells now " + y.count("bells"));
  }
}
