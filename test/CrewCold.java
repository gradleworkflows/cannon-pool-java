import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cold on a ship's crew in a fight: in the open in the far north, in the sea, below deck, and the tropics */
public class CrewCold {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5);
    Roster R = new Roster(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror"));
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); World S = World.S; Body p = S.player;
    Weather w = S.weather; w.force = 0; w.lat = 0.05; w.hour = 12; w.begin(Weather.FAIR);
    System.out.printf("   polar air %.1f C, sea %.1f C, coldK %.2f, waterK %.2f; temperate air %.1f; tropics air %.1f%n", w.temp(), w.waterC(), w.coldK(), w.waterK(), Weather.tempAt(0.45, 12, 0), Weather.tempAt(0.85, 12, 0));
    ck("polar air is freezing, tropics warm", w.temp() < 0 && Weather.tempAt(0.85, 12, 0) > 20);
    ck("snow falls in the polar air and not in the tropics", w.snowK() > 0.9 && Weather.fair().snowK() == 0);
    Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q; q.alarm(true); for (int i = 0; i < 600; i++) q.update(1 / 60.0);
    Crew c = null; for (Crew x : q.crew) if (!x.dead()) { c = x; break; }
    c.onTop = true; c.climbing = false; c.chill = 0; for (int i = 0; i < 300; i++) c.coldStep(1.0); System.out.printf("   after 300 s in the open: chill %.2f hp %.0f%n", c.chill, c.hp);
    ck("five minutes in the polar open chills a man badly", c.chill > 0.3);
    double ch = c.chill; c.onTop = false; for (int i = 0; i < 100; i++) c.coldStep(1.0); ck("below deck he warms", c.chill < ch);
    w.lat = 0.85; Crew d = q.crew.get(1); d.onTop = true; d.chill = 0; for (int i = 0; i < 600; i++) d.coldStep(1.0); ck("no chill in the tropics", d.chill == 0);
    // the sea
    for (int k = 0; k < 3; k++) {
      w.lat = k == 0 ? 0.05 : k == 1 ? 0.45 : 0.85; int doomed = 0, n = 0;
      for (int t = 0; t < 8; t++) { Squad sq = Squad.of(dA, p, 0, 2000 + t * 7 + k, null); for (Crew x : sq.crew) { x.sailor.xp = 5000; x.fall(S, p, 0); } sq.flush();
        for (Crew x : new ArrayList<>(sq.out)) { n++; int guard = 0; while (!x.rolled && guard++ < 10000) x.swim(S, 1 / 60.0); for (int i = 0; i < 60 * 240; i++) { if (!x.swim(S, 1 / 60.0)) break; if (x.doom) break; } if (x.doom) doomed++; S.swimmers.remove(x); } }
      System.out.println("   lat " + w.lat + ": " + doomed + " of " + n + " swimmers doomed within 4 minutes");
      if (k == 0) ck("in the polar sea even the best swimmers die within 4 minutes", doomed == n && n > 0);
      if (k == 1) ck("the temperate sea is slower than the polar one", doomed < n);
      if (k == 2) ck("the tropical sea does not chill (only the ordinary drowning roll)", doomed < n * 0.1);
    }
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail);
  }
}
