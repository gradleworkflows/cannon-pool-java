package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RowTest: repeat a cannon along a side band */
public class RowTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static List<double[]> onBand(Yard y, int band) { ArrayList<double[]> l = new ArrayList<>(); for (Object o : Js.L(y.d.get("mounts"))) { Map<String, Object> m = Js.O(o); if (m.get("band") != null && (int) Js.n(m, "band") == band) l.add(new double[] { Js.n(m, "x"), Js.n(m, "y"), Js.n(m, "type") }); } l.sort((a, b) -> Double.compare(a[0], b[0])); return l; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    YIn in = new YIn(); Ui ui = new Ui(); Yard y = new Yard(h); y.in = in; y.update(0.016); ui.clear(); y.draw(ui);
    int nb = Js.L(y.d.get("bands")).size(), best = -1; for (int i = 0; i < nb; i++) { Map<String, Object> bd = Js.O(Js.L(y.d.get("bands")).get(i)); if (bd.get("dc") != null || bd.get("trim") != null) continue; if (!onBand(y, i).isEmpty()) { best = i; break; } }
    check("the starter ship has a side band with guns: " + best, best >= 0);
    y.band = best; y.gun = 1; y.clearBand(); check("clearing a band removes its cannons: " + onBand(y, best).size(), onBand(y, best).isEmpty());
    int total0 = Js.L(y.d.get("mounts")).size(); y.rowGap = 0; y.fillBand(false); List<double[]> row = onBand(y, best); Data.Cannon t = Data.CANNONS[1]; double step = Yard.portSize(t) + 2;
    check("the band is filled: " + row.size() + " culverins. " + y.flashMsg, row.size() >= 4);
    boolean spaced = true, inside = true; for (int i = 1; i < row.size(); i++) if (row.get(i)[0] - row.get(i - 1)[0] < step - 1e-6) spaced = false; for (double[] m : row) if (!y.inHull(m[0], m[1])) inside = false;
    check("never closer than the tightest distance (" + step + " px) and always inside the hull", spaced && inside);
    check("the design is still valid and the rules are happy: " + Dsg.mountProblem(y.d), Dsg.mountProblem(y.d).isEmpty());
    y.rowGap = 30; y.fillBand(true); List<double[]> row2 = onBand(y, best); check("a bigger distance (+30) gives fewer cannons: " + row.size() + " -> " + row2.size(), row2.size() < row.size() && row2.size() > 0);
    double min2 = 1e9; for (int i = 1; i < row2.size(); i++) min2 = Math.min(min2, row2.get(i)[0] - row2.get(i - 1)[0]); check(String.format("and they are %.1f px apart (wanted %.0f)", min2, step + 30), Math.abs(min2 - (step + 30)) < 1.0);
    y.undo(); check("undo brings back the first row: " + onBand(y, best).size(), onBand(y, best).size() == row.size());
    y.rowGap = 0; y.band = best; y.fillBand(false); check("filling again adds nothing where cannons already stand: " + onBand(y, best).size(), onBand(y, best).size() == row.size());
    y.gun = 6; y.fillBand(false); check("a gun too big for a port is refused: " + y.flashMsg, y.flashMsg.contains("too big"));
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
