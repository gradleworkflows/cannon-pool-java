package cp.yard;
import cp.*; import cp.draw.*; import cp.app.Ui; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** structure wall openings + room zones in the interior editor:  DoorEditTest [ship] */
public class DoorEditTest {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    try { javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static List<Object> open(int bi) { return y.ig.openList(bi); }
  public static void main(String[] a) throws Exception {
    pre = "/tmp/de"; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); Quarters.auto(y.d); y.refresh(false); frame(); y.interiorOn(); frame(); frame(); y.fitView(); frame();
    y.ig.setMode("rooms"); frame();
    Design d = y.td; Design.Deck D = d.decks.get(0); double x = (D.x0 + D.x1) / 2; double top = Interior.dkTop(D, x);
    y.ig.addWall(d, new double[] { x, top }, new double[] { x, top - 120 }); frame(); d = y.td; check("wall made", !d.walls.isEmpty());
    Design.Wall W = d.walls.get(d.walls.size() - 1); double wTop = Math.min(W.a[1], W.b[1]), wBot = Math.max(W.a[1], W.b[1]); System.out.println("  wall " + wTop + ".." + wBot + " deck top " + top);
    System.out.println("  headroom " + Nav.headroom(d, x, top) + " floorY " + Nav.floorY(d, x) + " decks " + d.decks.size()); for (Design.Deck q : d.decks) System.out.println("   deck top " + Interior.dkTop(q, x) + " x " + q.x0 + ".." + q.x1);
    y.ig.pressDoor(d, new double[] { x, wTop + 3 }, false); frame(); d = y.td; W = d.walls.get(d.walls.size() - 1);
    check("up under the roof there is no room for a door: refused", W.doors.isEmpty()); System.out.println("  flash: " + y.flashMsg);
    y.ig.pressDoor(d, new double[] { x, top - 40 }, false); frame(); d = y.td; W = d.walls.get(d.walls.size() - 1);
    System.out.println("  flash: " + y.flashMsg); check("a door was made", W.doors.size() == 1);
    if (W.doors.size() == 1) { double[] e = W.doors.get(0); double ya = W.a[1] + (W.b[1] - W.a[1]) * e[0], yb = W.a[1] + (W.b[1] - W.a[1]) * e[1]; double foot = Math.max(ya, yb), hgt = Math.abs(ya - yb);
      System.out.println("  door foot " + foot + " height " + hgt); check("door stands on the floor (click was high on the wall)", Math.abs(foot - top) < 2.5 && hgt >= 40); }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
