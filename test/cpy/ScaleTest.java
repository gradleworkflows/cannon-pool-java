package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** ScaleTest: resize a multi-selection in the shipyard */
public class ScaleTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static double[] box(Map<String, Object> d) { double lx = 1e9, hx = -1e9, ly = 1e9, hy = -1e9; for (Object o : Js.L(d.get("blocks"))) for (double[] p : Js.pts(Js.O(o).get("pts"))) { lx = Math.min(lx, p[0]); hx = Math.max(hx, p[0]); ly = Math.min(ly, p[1]); hy = Math.max(hy, p[1]); } return new double[] { lx, hx, ly, hy }; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;   Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    YIn in = new YIn(); Ui ui = new Ui(); Yard y = new Yard(h); y.in = in; y.update(0.016); ui.clear(); y.draw(ui);
    double[] b0 = box(y.d); int nm = Js.L(y.d.get("mounts")).size(), nk = Js.L(y.d.get("masts")).size(); double mh0 = Js.n(Js.O(Js.L(y.d.get("masts")).get(0)), "h", 0);
    y.msSelectAll(); y.scaleSelected(0.5); check("halving is refused because the cannons (which keep their size) would overlap: " + y.flashMsg, y.flashMsg.contains("cannons") && Math.abs(box(y.d)[1] - b0[1]) < 1e-6);
    y.msSelectAll(); y.scaleSelected(0.8); double[] b1 = box(y.d); check(String.format("80%% shrinks the hull (%.0f -> %.0f wide) and the masts (%.0f -> %.0f)", b0[1] - b0[0], b1[1] - b1[0], mh0, Js.n(Js.O(Js.L(y.d.get("masts")).get(0)), "h", 0)), Math.abs((b1[1] - b1[0]) / (b0[1] - b0[0]) - 0.8) < 0.02 && Js.n(Js.O(Js.L(y.d.get("masts")).get(0)), "h", 0) < mh0 * 0.9);
    check("the cannons and masts are all still there", Js.L(y.d.get("mounts")).size() == nm && Js.L(y.d.get("masts")).size() == nk);
    Map<String, Object> d0 = Js.O(Js.parse(starter)); double dk0 = Js.n(Js.O(Js.L(d0.get("decks")).get(0)), "x1", 0), dk1 = Js.n(Js.O(Js.L(y.d.get("decks")).get(0)), "x1", 0), bm0 = Js.pt(Js.O(Js.L(d0.get("beams")).get(0)).get("a"))[0], bm1 = Js.pt(Js.O(Js.L(y.d.get("beams")).get(0)).get("a"))[0];
    check(String.format("the decks and beams go with the whole hull (deck end %.0f -> %.0f, beam %.0f -> %.0f)", dk0, dk1, bm0, bm1), Math.abs(dk1) < Math.abs(dk0) * 0.95 && Math.abs(bm1) < Math.abs(bm0) * 0.95);
    y.undo(); check("undo brings the size back", Math.abs(box(y.d)[1] - b0[1]) < 1e-6);
    y.msSelectAll(); y.scaleSelected(1.1); double[] b2 = box(y.d); check(String.format("+10%% grows it (%.0f -> %.0f wide)", b0[1] - b0[0], b2[1] - b2[0]), Math.abs((b2[1] - b2[0]) / (b0[1] - b0[0]) - 1.1) < 0.02);
    y.scaleSelected(1.5); System.out.println("flash2: " + y.flashMsg); double[] b3 = box(y.d); check(String.format("x1.5 grows it (%.0f wide)", b3[1] - b3[0]), Math.abs((b3[1] - b3[0]) / (b2[1] - b2[0]) - 1.5) < 0.03);
    double w3 = b3[1] - b3[0]; y.scaleSelected(3); check("too much is refused with a reason: " + y.flashMsg, y.flashMsg.contains("limit") && Math.abs(box(y.d)[1] - box(y.d)[0] - w3) < 1e-6);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
