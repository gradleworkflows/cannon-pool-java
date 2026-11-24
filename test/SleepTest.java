import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SleepTest : nobody sleeps by day; at night the crew sleep in turns (never more than half at once, each after a max labour time); at 60% hull health or less everybody works */
public class SleepTest {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5);
    Roster R = new Roster(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); R.newGame(); Roster.R = R;
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 90000); World S = World.S; Body p = S.player; Game.Input gi = new Game.Input(); Game.update(1 / 60.0, gi); Squad q = p.squad;
    int n = q.living(); System.out.println("   crew " + n);
    Squad.DARK = 0; for (int i = 0; i < 60 * 12; i++) { Game.update(1 / 60.0, gi); S.balls.clear(); }
    System.out.println("   after day: living " + q.living() + " awake " + q.awake() + " sunk " + p.sunk + " hull " + Combat.hullFrac(p) + " out " + q.out.size());
    ck("by day nobody sleeps (" + (n - q.awake()) + " asleep)", q.awake() == q.living());
    Squad.DARK = 1; HashSet<Crew> slept = new HashSet<>(); int maxAs = 0; for (int i = 0; i < 60 * 600; i++) { Game.update(1 / 60.0, gi); S.balls.clear(); if (i % 1200 == 0) System.out.println("   t " + i / 60 + " s: living " + q.living() + " awake " + q.awake() + " hull " + Combat.hullFrac(p) + " sunk " + p.sunk); if (i % 30 == 0) { int as = q.living() - q.awake(); maxAs = Math.max(maxAs, as); for (Crew c : q.crew) if (c.mode == Crew.M_SLEEP) slept.add(c); } }
    System.out.println("   at night over 10 minutes: most asleep at once " + maxAs + " of " + q.living() + ", " + slept.size() + " different sailors slept");
    ck("at night some sleep, in turns (several different sailors)", slept.size() >= 3 && maxAs > 0);
    ck("never more than half asleep at once", maxAs <= Math.max(1, q.living() / 2));
    for (Body.Blk bl : p.blocks) bl.hp = Math.min(bl.hp, bl.maxHp * 0.5); for (int i = 0; i < 60 * 15; i++) { Game.update(1 / 60.0, gi); S.balls.clear(); }
    ck("at 60% hull or less everybody works (asleep " + (q.living() - q.awake()) + ")", q.living() - q.awake() == 0 && q.allHands);
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail);
  }
}
