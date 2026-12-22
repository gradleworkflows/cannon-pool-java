import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
/** DuelT: the ring: the player's captain against one fencer, no ship, no sea */
public class DuelT {
  static Design ring() throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/duel_ring.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = ring();
    Squad P = Squad.of(d, null, 0, 1), E = Squad.of(d, null, 1, 2); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain;
    me.arm(Weapon.get("arming"), null); Crew en = new Crew(E, E.top.get(E.top.size() - 20)); E.crew.add(en); en.arm(Weapon.get("arming"), null);
    me.settleForTest(P.top.get(20)); en.stationTop(E.top.get(E.top.size() - 20)); Squad.DUEL = true; P.helm = false; E.alarm(true);
    System.out.println("me " + (int) me.x + " hp " + (int) me.hp + "  enemy " + (int) en.x + " hp " + (int) en.hp + " mode " + en.mode);
    double dt = 1 / 60.0; for (int f = 0; f < 60 * 20; f++) { en.duelAggro(me); P.update(dt); E.update(dt); if (f % 120 == 0) System.out.println("t " + f / 60 + " me x " + (int) me.x + " hp " + (int) me.hp + " | en x " + (int) en.x + " hp " + (int) en.hp + " mode " + en.mode + " act " + en.act); }
  }
}
