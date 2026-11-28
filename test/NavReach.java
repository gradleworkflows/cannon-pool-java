import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** NavReach [file.json ...] : how much of each ship the crew can walk to from the weather deck (nodes reached per kind, beds that can reach the top, stairs that rest on both ends) */
public class NavReach {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static void rep(String name, Design d) {
    Nav nav = new Nav(d); int[] tot = new int[4], ok = new int[4]; for (int i = 0; i < nav.nodes.size(); i++) { int k = (int) nav.nodes.get(i)[2]; if (k < 0 || k > 3) continue; tot[k]++; if (nav.reach[i]) ok[k]++; }
    int beds = 0, bok = 0; for (boolean b : nav.bedOk) { beds++; if (b) bok++; } int st = 0, sok = 0; for (boolean b : nav.stairOk) { st++; if (b) sok++; }
    System.out.println(name + ": nodes reached " + Arrays.toString(ok) + " of " + Arrays.toString(tot) + "  beds " + bok + "/" + beds + "  stairs ok " + sok + "/" + st);
    Map<String, Integer> why = new TreeMap<>(); for (int i = 0; i < nav.bedWhy.length; i++) if (!nav.bedWhy[i].isEmpty()) why.merge(nav.bedWhy[i], 1, Integer::sum); if (!why.isEmpty()) System.out.println("   bed problems " + why);
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(3); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); for (int h = 0; h < r.get("ships").size; h++) rep("hull " + h, withBeds(r.get("ships").get(h).get("design")));
    for (String f : a) { JsonValue j = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(f)))); rep(f, withBeds(j.has("design") ? j.get("design") : j)); }
  }
}
