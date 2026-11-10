import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** WallTest: a wall splits the walking graph, a beam in the same place does not; walls survive save/mirror/prune */
public class WallTest {
  static int reach(Nav n) { int c = 0; for (boolean b : n.reach) if (b) c++; return c; }
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    int bad = 0, tested = 0;
    for (JsonValue s : r.get("ships")) {
      Map<String, Object> d = Js.O(Js.parse(s.get("design").toJson(JsonWriter.OutputType.json)));
      String rep = Quarters.auto(d); Design td = Design.parse(Js.str(d)); if (td.stairs.isEmpty() || td.decks.isEmpty()) continue;
      Nav n0 = new Nav(td); int base = reach(n0); if (base < 20) continue;
      double lo = 1e9, hi = -1e9, ylo = 1e9, yhi = -1e9; for (double[] p : n0.nodes) { lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); ylo = Math.min(ylo, p[1]); yhi = Math.max(yhi, p[1]); }
      double mx = (lo + hi) / 2;
      // beam in the middle: no change
      Map<String, Object> d2 = Js.O(Js.parse(Js.str(d))); List<Object> bl = Js.L(d2.get("beams")); Map<String, Object> m = new LinkedHashMap<>();
      m.put("a", Arrays.asList(mx, ylo - 80)); m.put("b", Arrays.asList(mx, yhi + 80)); m.put("t", 6.0); m.put("w", 0.0); bl.add(m);
      int withBeam = reach(new Nav(Design.parse(Js.str(d2))));
      Map<String, Object> d3 = Js.O(Js.parse(Js.str(d))); if (d3.get("walls") == null) d3.put("walls", new ArrayList<Object>()); Js.L(d3.get("walls")).add(m);
      Design t3 = Design.parse(Js.str(d3)); int withWall = reach(new Nav(t3));
      boolean ok = withBeam == base && withWall < base && t3.walls.size() == 1 && t3.runCopy().walls.size() == 1;
      System.out.printf("%-26s base %d  beam %d  wall %d  %s%n", s.getString("name"), base, withBeam, withWall, ok ? "OK" : "FAIL"); tested++; if (!ok) bad++;
    }
    { Map<String, Object> d = Js.O(Js.parse(new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))).get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(d);
      double m0 = Interior.interiorStats(Design.parse(Js.str(d)))[0]; int iron = Timbers.TIMBER_COUNT;
      for (Object o : Js.L(d.get("stairs"))) Js.O(o).put("w", (double) iron);
      Design di = Design.parse(Js.str(d)); double m1 = Interior.interiorStats(di)[0];
      boolean ok = di.stairs.get(0).w == iron && Timbers.structOf(iron).iron && m1 > m0; System.out.printf("iron stairs: w=%d mass %.1f -> %.1f %s%n", di.stairs.get(0).w, m0, m1, ok ? "OK" : "FAIL"); if (!ok) bad++; }
    System.out.println(tested == 0 ? "NOTHING TESTED" : bad == 0 ? "ALL OK" : bad + " failed");
  }
}
