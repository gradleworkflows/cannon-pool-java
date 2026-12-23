import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.util.*; import java.nio.file.*; import cp.yard.*;
/** TechT [weaponId...]: how each weapon's technique feels. A step of the cursor from 40 to 140 degrees: the time the blade tip needs to reach 90% of its peak speed, the peak (body heights per second);
 *  then a slow sweep back: the tip's steady speed. A katana must start at once and stay slow when swept slowly; a great sword must take time. */
public class TechT {
  static Design ring() throws Exception { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/duel_ring.json")))); Map<String, Object> m = Js.O(Js.parse(r.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = ring();
    System.out.printf("%-22s %-60s %8s %8s %8s%n", "weapon", "style", "t90 (s)", "peak", "slow");
    for (String wid : a) {
      Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = true;
      Squad P = Squad.of(d, null, 0, 100), E = Squad.of(d, null, 1, 200); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false; P.showInside = E.showInside = true;
      me.arm(Weapon.get(wid), null); Crew en = new Crew(E, E.top.get(E.top.size() - 16)); E.crew.add(en); en.stationTop(E.top.get(E.top.size() - 16)); en.arm(Weapon.get(wid), null);
      me.settleForTest(P.top.get(16)); me.face = 1; en.face = -1; en.x += 3000;
      double dt = 1 / 60.0, t = 0, Pp = Nav.CREW_PX, peak = 0, slowSum = 0; int slowN = 0; double[] sp = new double[40]; int k = 0; double tt90 = -1;
      while (t < 6) {
        P.capFight = true; P.capAimOn = true; P.capHold = false; P.capGuard = false; P.capDx = 0; double sy = me.y - 0.70 * Pp, R = 0.8 * me.armL(), th;
        if (t < 1.5) th = Math.toRadians(40); else if (t < 2.5) th = Math.toRadians(140); else th = Math.toRadians(140 - 100 * Math.min(1, (t - 2.5) / 3.0));
        P.capAimX = me.x + me.face * Math.sin(th) * R; P.capAimY = sy + Math.cos(th) * R;
        E.update(dt); P.update(dt); t += dt;
        double v = Math.hypot(me.swTipVxPub(), me.swTipVyPub()) / Pp;
        if (t >= 1.5 && t < 2.1) { sp[Math.min(39, k++)] = v; peak = Math.max(peak, v); }
        if (t >= 3.0 && t < 5.5) { slowSum += v; slowN++; }
      }
      for (int i = 0; i < k && i < 40; i++) if (sp[i] >= 0.9 * peak) { tt90 = (i + 1) * dt; break; }
      System.out.printf("%-22s %-60s %8.2f %8.1f %8.2f%n", wid, Technique.of(Weapon.get(wid)).style, tt90, peak, slowSum / Math.max(1, slowN));
    }
  }
}
