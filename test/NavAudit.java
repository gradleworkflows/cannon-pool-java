import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** NavAudit [file.json ...] : every edge of the walking graph that joins a place on the weather deck to a place inside the hull must be a stair or a ladder (or a door/opening); anything else is a way in that should not exist */
public class NavAudit {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static void audit(String name, Design d) {
    Roster.R.newGame(); Body p = Body.make(d, 0); Squad sq = Squad.of(d, p, 0, 5, Roster.R.aboard()); if (sq == null) { System.out.println(name + ": no squad"); return; } Nav nav = sq.nav; int bad = 0, cross = 0;
    for (int a = 0; a < nav.nodes.size(); a++) for (Nav.Edge e : nav.adj.get(a)) { int b = e.to; if (b < a) continue; double[] pa = nav.nodes.get(a), pb = nav.nodes.get(b);
      boolean ia = pa[1] > sq.topY(pa[0]) + 8, ib = pb[1] > sq.topY(pb[0]) + 8; if (ia == ib) continue; cross++;
      if (!(sq.stairEdge(a, b) || sq.stairEdge(b, a) || sq.ladderEdge(a, b) || sq.ladderEdge(b, a))) { bad++; if (bad <= 8) System.out.println(String.format("  %s: edge %d(%.0f,%.0f k%d) - %d(%.0f,%.0f k%d) joins deck and interior and is neither stair nor ladder", name, a, pa[0], pa[1], (int) pa[2], b, pb[0], pb[1], (int) pb[2])); } }
    System.out.println(name + ": " + nav.nodes.size() + " nodes, " + cross + " deck<->interior edges, " + bad + " not stair/ladder");
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(3);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); for (int h = 0; h < r.get("ships").size; h++) audit("hull " + h, withBeds(r.get("ships").get(h).get("design")));
    for (String f : a) { JsonValue j = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(f)))); audit(f, withBeds(j.has("design") ? j.get("design") : j)); }
  }
}
