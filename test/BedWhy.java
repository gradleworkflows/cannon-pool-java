import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** BedWhy : for every bed of the bundled ships (and after the automatic layout) says why a bed is red: no node, not reachable, does not fit, or cut by a deck / wall / beam */
public class BedWhy { public static void main(String[] a) throws Exception {
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  for (int s = 0; s < r.get("ships").size; s++) for (int auto = 0; auto < 2; auto++) {
    JsonValue j = r.get("ships").get(s).get("design"); Design d;
    if (auto == 1) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); d = Design.parse(Js.str(m)); } else d = Design.from(j);
    Nav nv = new Nav(d); int cut = Nav.bedCut(d); int nn = 0, nr = 0, nf = 0, nc = 0;
    for (int i = 0; i < d.beds.size(); i++) { Design.Bed b = d.beds.get(i); int bn = nv.bedNode[i]; if (bn < 0) nn++; else if (!nv.reach[bn]) nr++; if (!Nav.bedFits(d, b.x, b.y, b.hammock)) nf++; if (cut == i) nc++; }
    System.out.println(r.get("ships").get(s).getString("name") + (auto == 1 ? " (auto layout)" : " (saved)") + ": beds " + d.beds.size() + " stairs " + d.stairs.size() + " | no node " + nn + ", not reachable " + nr + ", does not fit " + nf + ", cut " + nc + " (first cut bed index " + cut + ") | problem: " + nv.problem() + " [why: " + java.util.Arrays.toString(nv.bedWhy) + "]"); } } }
