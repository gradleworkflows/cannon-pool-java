import cp.yard.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import java.nio.file.*; import java.util.*;
/** LayerBaseT [ports...]: the rule that no back layer ends in mid-air. For every port and many layers/positions, every screen column the far layers cover must be covered
 *  down to the bottom edge (so it meets the floor in front of it: nothing floats with water or sky showing underneath). Exits 1 on a violation. */
public class LayerBaseT { public static void main(String[] a) throws Exception { Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); int bad = 0, checked = 0; PortScreen.FAR_CACHE = true;
  String[] ports = a.length > 0 ? a : new String[] { "aurelia", "valdemar", "marisol", "corvane", "castelrey" };
  for (String id : ports) { PortScreen ps = new PortScreen();
    { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m)); }
    ps.open(id); Island isl = ps.isl; double Z = 2.1, FT = ps.farTileWidth(), SEAS = 590, SEAW = 560;
    for (int z : new int[] { 2, 4, isl.hz, isl.hz + 3, isl.L / 2, isl.L - 8 }) { if (z < 0 || z >= isl.L - 1) continue; ps.capZ = z;
      double lo = ps.minX(), hi = ps.maxX(); for (int k = 0; k < 10; k++) { double x = k == 9 ? ps.def.dockX - 200 : lo + 60 + (hi - lo - 160) * k / 9.0; ps.capX = x; ps.capH = isl.walk(x, z); ps.camX = x - 640; ps.dtOverride = 1 / 60.0; Ui ui = new Ui(); for (int f = 0; f < 3; f++) { ui.clear(); ps.frame(ui, 0, 0, false, false, -1, kk -> false); }
        int tid = (int) Math.floor(ps.camX / FT); Batch2 g = ps.farGeo(tid); double cx = tid * FT - 24; int cols = 1330; double[] top = new double[cols], bot = new double[cols]; Arrays.fill(top, 1e9); Arrays.fill(bot, -1e9);
        for (int i = 0; i + 2 < g.n; i += 3) { double[] X = new double[3], Y = new double[3]; for (int q = 0; q < 3; q++) { X[q] = g.v[(i + q) * Batch2.STRIDE] * Z - cx; Y[q] = SEAS + (g.v[(i + q) * Batch2.STRIDE + 1] - SEAW) * Z; }
          double ymx = Math.max(Y[0], Math.max(Y[1], Y[2])), ymn = Math.min(Y[0], Math.min(Y[1], Y[2])); int c0 = (int) Math.max(0, Math.min(X[0], Math.min(X[1], X[2]))), c1 = (int) Math.min(cols - 1, Math.max(X[0], Math.max(X[1], X[2])));
          for (int c = c0; c <= c1; c++) { bot[c] = Math.max(bot[c], ymx); top[c] = Math.min(top[c], ymn); } }
        for (int c = 30; c < cols - 30; c += 7) { if (top[c] > 1e8) continue; checked++; if (bot[c] < 735) { bad++; if (bad <= 12) System.out.printf("FAIL %s z%d x%.0f col %d: far picture y %.0f..%.0f ends above the bottom%n", id, z, x, c, top[c], bot[c]); } } } } }
  System.out.println(bad == 0 ? "ALL OK (" + checked + " columns)" : bad + " columns of " + checked + " end in mid-air"); if (bad > 0) System.exit(1); } }
