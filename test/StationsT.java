import cp.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** StationsT: generate 7 stations (2 castle) for /tmp/base_galleon.json and print them with a few interpolated widths */
public class StationsT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    Yard y = new Yard(h); java.util.List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "g.json", new int[1]);
    java.lang.reflect.Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "x"); y.sync();
    Stations.generate(y, 7, 2); for (double[] s : Stations.read(y)) { StringBuilder b = new StringBuilder("x=" + s[0] + " castle=" + (int) s[1] + " prof:"); for (int i = 2; i < s.length; i += 2) b.append(" (" + (int) s[i] + "," + (int) s[i + 1] + ")"); System.out.println(b); }
    java.util.List<double[]> st = Stations.read(y); for (double x : new double[] { -500, -300, 0, 300, 600 }) System.out.println("half at x=" + x + " y=450: " + Math.round(Stations.halfAt(st, x, 450)));
  }
}
