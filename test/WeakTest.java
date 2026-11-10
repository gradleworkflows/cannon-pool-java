import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** WeakTest: for every overloaded gun, what actually gives way, and is it on the green/red map? */
public class WeakTest {
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); TreeMap<String, Integer> kinds = new TreeMap<>(), unseen = new TreeMap<>();
    for (JsonValue s : r.get("ships")) { Design d = Design.parse(s.get("design").toJson(JsonWriter.OutputType.json));
      for (int i = 0; i < d.mounts.size(); i++) { Struct.Support sp = Struct.gunSupport(d, i); if (sp.ratio <= 1 || sp.weak == null) continue; kinds.merge(sp.weak.k, 1, Integer::sum);
        if (!sp.weak.k.equals("deck") && !sp.weak.k.equals("beam")) unseen.merge(sp.weak.k, 1, Integer::sum); } }
    System.out.println("overloaded guns by weakest part: " + kinds + "   (not on the deck/beam map: " + unseen + ")");
  }
}
