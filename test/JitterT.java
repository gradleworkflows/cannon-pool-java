import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
/** JitterT [weapon] [seconds]: how fidgety is the movement? Counts per second the direction reversals (sign changes of velocity above a small threshold) of the foe's blade angle, tip, and body x, and of the idle player's blade, while the foe fences. */
public class JitterT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = PlayT.ring(); String wid = a.length > 0 ? a[0] : "arming"; double secs = a.length > 1 ? Double.parseDouble(a[1]) : 20;
    Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = true;
    Squad P = Squad.of(d, null, 0, 101), E = Squad.of(d, null, 1, 201); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false; P.showInside = E.showInside = true;
    me.arm(Weapon.get(wid), null); Crew en = new Crew(E, E.top.get(E.top.size() - 16)); E.crew.add(en); en.stationTop(E.top.get(E.top.size() - 16)); en.arm(Weapon.get(wid), null);
    me.settleForTest(P.top.get(16)); me.face = 1; en.face = -1; E.alarm(true);
    double dt = 1 / 60.0, t = 0, P0 = Nav.CREW_PX; double[] prev = new double[8], pv = new double[8]; int[] rev = new int[8]; double[] path = new double[8]; String[] nm = { "foe tip x", "foe tip y", "foe body x", "my tip x", "my tip y", "my body x" };
    double[] last = null;
    while (t < secs) {
      P.capFight = true; P.capAimOn = true; double sy = me.y - 0.7 * P0, L = me.armL(); P.capDx = 0; P.capAimX = me.x + 0.55 * L; P.capAimY = sy + 0.1 * L; double[] c = me.fightClamp(P.capAimX, P.capAimY); P.capAimX = c[0]; P.capAimY = c[1];
      en.duelAggro(me); P.update(dt); E.update(dt); t += dt;
      double[] eb = en.bladeSeg(), mb = me.bladeSeg(); if (eb == null || mb == null) continue;
      double[] cur = { eb[2], eb[3], en.x, mb[2], mb[3], me.x };
      if (last != null && t > 3) for (int i = 0; i < 6; i++) { double v = (cur[i] - last[i]) / dt / P0; path[i] += Math.abs(cur[i] - last[i]) / P0; if (Math.abs(v) > 0.05 && Math.abs(pv[i]) > 0.05 && Math.signum(v) != Math.signum(pv[i])) rev[i]++; if (Math.abs(v) > 0.05) pv[i] = v; }
      last = cur;
    }
    for (int i = 0; i < 6; i++) System.out.printf("%-11s reversals/s %5.1f   path %5.2f body-heights/s%n", nm[i], rev[i] / (secs - 3), path[i] / (secs - 3));
  }
}
