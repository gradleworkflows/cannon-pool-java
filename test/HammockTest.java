import cp.*; import cp.yard.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** HammockTest : the first ship's bunk beds turned into hammocks hold one sailor each, they fit, and Squad crews them */
public class HammockTest {
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  @SuppressWarnings("unchecked") public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); List<Object> beds = (List<Object>) m.get("beds");
    if (beds == null || beds.isEmpty()) { Map<String, Object> q = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); cp.yard.Quarters.auto(q); m = q; beds = (List<Object>) m.get("beds"); }
    int n = beds.size(); Design bunk = Design.parse(Js.str(m)); ok(n > 0, n + " bunk beds, capacity " + Nav.capacity(bunk)); ok(Nav.capacity(bunk) == n * 4, "bunk capacity 4 each");
    int bunkOk = 0; Nav nb = new Nav(bunk); for (boolean b : nb.bedOk) if (b) bunkOk++;
    for (Object o : beds) ((Map<String, Object>) o).put("hammock", true);
    Design ham = Design.parse(Js.str(m)); ok(ham.beds.get(0).hammock, "hammock flag survives JSON"); ok(Nav.capacity(ham) == n, "hammock capacity " + Nav.capacity(ham) + " = " + n);
    Nav nh = new Nav(ham); int hamOk = 0; for (boolean b : nh.bedOk) if (b) hamOk++; ok(hamOk >= bunkOk, "hammocks fit where the bunks did (" + hamOk + " of " + n + ", bunks " + bunkOk + ")");
    ok(Nav.slot(ham, 0)[0] == 0 && Nav.slot(ham, 1)[0] == 1 && Nav.slot(bunk, 5)[0] == 1 && Nav.slot(bunk, 5)[1] == 1, "slot mapping");
    Art.load("res/art"); ok(Art.OBJ.containsKey("Hammock"), "hammock sprite registered");
    Squad s = Squad.of(ham, null, 0, 1L); ok(s != null && s.crew.size() == hamOk, "crew made: " + (s == null ? -1 : s.crew.size()));
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); } }
