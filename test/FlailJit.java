import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.util.*; import cp.yard.*;
/** FlailJit [weapon]: the captain swings a flail with a smooth circling mouse plus a few px of hand shake; counts how often the ball's velocity reverses and the peak jerk, so smoothing can be compared. */
public class FlailJit {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = PlayT.ring(); String wid = a.length > 0 ? a[0] : "flail";
    Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = true; Random rn = new Random(3);
    Squad P = Squad.of(d, null, 0, 101), E = Squad.of(d, null, 1, 201); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false; P.showInside = E.showInside = true;
    me.arm(Weapon.get(wid), null); Crew en = new Crew(E, E.top.get(E.top.size() - 16)); E.crew.add(en); en.stationTop(E.top.get(E.top.size() - 16)); en.arm(Weapon.get(wid), null); en.hp = 1e9;
    me.settleForTest(P.top.get(16)); me.face = 1; en.face = -1;
    double dt = 1 / 60.0, t = 0, P0 = Nav.CREW_PX; double[] pv = new double[2], last = null; int rev = 0; double jerk = 0, pa = 0, lastAcc = 0; double[] pvel = null; int n = 0;
    while (t < 12) {
      P.capFight = false; P.capAimOn = true; P.capHold = true; double sy = me.y - 0.7 * P0; double ph = t * 2 * Math.PI * 0.8;
      P.capAimX = me.x + Math.cos(ph) * 1.3 * P0 + (rn.nextDouble() - 0.5) * 8; P.capAimY = sy + Math.sin(ph) * 1.0 * P0 + (rn.nextDouble() - 0.5) * 8; P.capDx = 0;
      P.update(dt); E.update(dt); t += dt; if (t < 2) continue;
      java.util.List<Chain.State> bl = Chain.balls(me, me.wield().id, 1); if (bl.isEmpty()) continue; Chain.State b = bl.get(0); double[] cur = { b.cx, b.cy };
      if (last != null) { double[] v = { (cur[0] - last[0]) / dt / P0, (cur[1] - last[1]) / dt / P0 }; if (pvel != null) { double ax = (v[0] - pvel[0]) / dt, ay = (v[1] - pvel[1]) / dt; double ja = Math.hypot(ax - (lastAcc == 0 ? 0 : 0), ay); if (n > 0) { double dj = Math.abs(ja - pa); jerk += dj; } pa = ja; n++;
          if (Math.abs(v[0]) > 0.3 && Math.abs(pvel[0]) > 0.3 && Math.signum(v[0]) != Math.signum(pvel[0])) rev++; } pvel = v; } last = cur;
    }
    System.out.printf("%s: ball x reversals/s %.2f   mean accel change per frame %.1f%n", wid, rev / 10.0, jerk / Math.max(1, n));
  }
}
