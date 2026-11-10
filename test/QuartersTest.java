import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** QuartersTest: auto crew quarters on every bundled ship, then the walking graph checks */
public class QuartersTest {
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    int bad = 0;
    for (JsonValue s : r.get("ships")) {
      Map<String, Object> d = Js.O(Js.parse(s.get("design").toJson(JsonWriter.OutputType.json)));
      long t0 = System.nanoTime(); String rep = Quarters.auto(d); double ms = (System.nanoTime() - t0) / 1e6;
      Design td = Design.parse(Js.str(d)); Nav nav = new Nav(td); String pr = nav.problem();
      System.out.printf("%-28s %s | nodes %d | %s | %.0f ms%n", s.getString("name"), rep, nav.nodes.size(), pr.isEmpty() ? "OK" : "PROBLEM: " + pr, ms); if (!pr.isEmpty()) bad++;
    }
    System.out.println(bad == 0 ? "ALL OK" : bad + " ships with problems");
  }
}
