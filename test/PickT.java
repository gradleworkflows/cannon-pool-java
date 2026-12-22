import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
/** PickT : which painted frame each action picks (none = the idle fallback). Every action a sailor does should have one. */
public class PickT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad A = Squad.of(d, null, 0, 1); Crew c = A.crew.get(1); int bad = 0;
    String[] nm = new String[40]; for (java.lang.reflect.Field f : CrewAnim.class.getFields()) if (f.getName().startsWith("A_") && f.getType() == int.class) nm[f.getInt(null)] = f.getName();
    for (int i = 0; i < 38; i++) { c.act = i; c.u = 0.5; for (int mode : new int[] { Crew.M_STAND, Crew.M_PLUG, Crew.M_KEG, Crew.M_FIRE }) { if (i != CrewAnim.A_RELOAD && mode != Crew.M_STAND) continue; c.mode = mode; String p = CaptainSprite.debugPick(c);
      System.out.printf("%-10s mode %2d -> %s%n", nm[i], mode, p); if (p == null && i != CrewAnim.A_DEAD) bad++; } }
    System.out.println(bad == 0 ? "ok every action has a frame" : "NONE for " + bad + " (idle fallback)");
  }
}
