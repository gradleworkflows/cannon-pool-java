import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** CookTest: a cook goes to the stove, the table and the pantry of a galley and works there; without a galley he does not */
public class CookTest {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); Body p = World.S.player; Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q;
    Crew cook = q.crew.get(0); cook.sailor.job = "cook"; cook.mode = Crew.M_STAND; int nd = q.nav.nearest(cook.x, cook.y, 400); double[] np = q.nav.nodes.get(nd); cook.x = np[0]; cook.y = np[1];
    for (int i = 0; i < 600; i++) q.update(1 / 60.0); chk("no galley: the cook does not cook", q.cooking() == 0);
    String[] ids = { "galley_stove", "kitchen_table", "pantry" }; for (int k = 0; k < 3; k++) { Design.Furn fr = new Design.Furn(); fr.t = ids[k]; fr.x = np[0] + 30 + 24 * k; fr.y = np[1]; p.idz.furn.add(fr); } q.galley.demand = 25;
    int st = 0, tb = 0, pa = 0, an = 0; for (int i = 0; i < 60 * 150; i++) { q.update(1 / 60.0); if (cook.mode == Crew.M_COOK && !cook.moving()) { if (cook.cookAt.equals("stove")) st++; if (cook.cookAt.equals("table")) tb++; if (cook.cookAt.equals("pantry")) pa++; if (cook.act == CrewAnim.A_COOK || cook.act == CrewAnim.A_CHOP) an++; } }
    chk("the cook worked the stove", st > 0); chk("the cook worked the table", tb > 0); chk("the cook visited the pantry", pa > 0); chk("cooking animation played", an > 0);
    q.alarm(true); for (int i = 0; i < 120; i++) q.update(1 / 60.0); chk("at the alarm the cook leaves the galley", cook.mode != Crew.M_COOK);
    System.out.println(bad == 0 ? "ALL OK" : "FAIL");
  }
}
