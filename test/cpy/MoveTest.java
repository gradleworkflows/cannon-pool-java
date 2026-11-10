package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** MoveTest: a hull cut in two (strong top, floaty bottom): stairs cross where the pieces touch, small gaps are bridged, JOIN closes bigger ones, and the interior editor's hull tool edits the pieces */
public class MoveTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static Yard y; static YIn in = new YIn(); static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void drag(double[] a, double[] b) { mouse(a[0], a[1], false); mouse(a[0], a[1], true); for (int i = 1; i <= 6; i++) mouse(a[0] + (b[0] - a[0]) * i / 6, a[1] + (b[1] - a[1]) * i / 6, true); mouse(b[0], b[1], false); }
  static void fresh(JsonValue r) throws Exception { final String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    y = new Yard(h); frame(); frame();  }   // without the iron ballast block, which overlaps the hull
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    fresh(r);
    y.ig.addStair(y.td, new double[] { 0, 491 }, new double[] { 100, 396 });
    Map<String, Object> bm = new LinkedHashMap<>(); bm.put("a", Js.pt(10, 450)); bm.put("b", Js.pt(60, 450)); bm.put("t", 4.0); bm.put("w", 1.0); y.list("beams").add(bm);
    y.refresh(true);
    String before = Js.str(y.d.get("stairs")) + Js.str(y.d.get("beams")) + Js.str(y.d.get("decks")); int nd = y.count("decks");
    double bx0 = Js.pt(y.item("beams", 0).get("a"))[0]; double[][] h0 = Js.pts(y.blk(0).get("pts"));
    YardMulti.MS sel = y.msInBox(-5000, -5000, 5000, 5000);
    Map<String, Object> c = y.msMoveTo(y.snap(), sel, 20, 0);
    check("whole-ship move is accepted", c != null);
    if (c != null) {
      y.d = c; y.sync();
      double[][] h1 = Js.pts(y.blk(0).get("pts"));
      check("hull moved by 20", Math.abs(h1[0][0] - h0[0][0] - 20) < 1e-6);
      Map<String, Object> st = y.item("stairs", 0), be = y.item("beams", 0);
      check("stair moved with it: x0 " + st.get("x0"), Math.abs(((Number) st.get("x0")).doubleValue() - 20) < 1e-6);
      check("beam moved with it: " + be.get("a") + " count " + y.count("beams"), Math.abs(Js.pt(be.get("a"))[0] - bx0 - 20) < 1e-6);
      check("stair still inside the hull", Quarters.stairInside(y.td, y.td.stairs.get(0).x0, y.td.stairs.get(0).y0, y.td.stairs.get(0).x1, y.td.stairs.get(0).y1));
      check("same number of decks", y.count("decks") == nd);
    }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
