import cp.yard.*; import cp.app.*; import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** LaneT : the crew's real firearms: each pistol sailor is issued a gun of the year (never a quest gun), its stats drive reload / range / hit chance, a mate in the line stops the shot, the pouch is spent in a brawl and nobody shoots with an empty pouch */
public class LaneT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Roster.R = new Roster(); Roster.R.newGame(); Rng.seedM32(3);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    System.out.println("depth " + Lanes.depthM(d) + " lanes " + Lanes.of(d));
    java.lang.reflect.Field f = Nav.class.getDeclaredField("lanes"); f.setAccessible(true);
    for (int L : new int[] { 0, 1, 2, 3, 6 }) {
      Squad s = Squad.of(d, null, 0, 1); f.setInt(s.nav, L); s.alarm(true); double dt = 1 / 60.0; int waits = 0, nan = 0; double tAwake = -1;
      for (int fr = 0; fr < 60 * 60; fr++) { s.update(dt); for (Crew c : s.crew) { if (Double.isNaN(c.x + c.y)) nan++; } if (tAwake < 0 && s.awake() >= s.living() * 0.9) tAwake = fr * dt; }
      int mv = 0; for (Crew c : s.crew) if (c.moving()) mv++;
      System.out.printf("lanes %d: 90%% awake at %.1f s, still walking after 60 s: %d of %d, NaN %d%n", L, tAwake, mv, s.crew.size(), nan);
    }
  }
}
