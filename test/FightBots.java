import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
/** FightBots [weaponId] [bouts]: the captain driven by three kinds of mouse hand against the crew fencing brain, in the duel ring.
 *  waver = waves the mouse about at speed, steady = waits, guards when the foe winds up and strikes in his recovery, idle = does nothing.
 *  Prints, for each, how many bouts he wins, the damage dealt and taken, and the time. The waver must not do well; the steady hand must. */
public class FightBots {
  static int[] FALLS = new int[2];
  public static Design ring() throws Exception { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/duel_ring.json")))); Map<String, Object> m = Js.O(Js.parse(r.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = ring(); String wid = a.length > 0 ? a[0] : "arming"; int bouts = a.length > 1 ? Integer.parseInt(a[1]) : 16;
    for (String pol : new String[] { "idle", "waver", "steady" }) {
      int wins = 0, losses = 0; double dealt = 0, taken = 0, time = 0, fsum = 0, fearSum = 0; int yields = 0;
      for (int b = 0; b < bouts; b++) {
        Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = false;
        Squad P = Squad.of(d, null, 0, 100 + b), E = Squad.of(d, null, 1, 200 + b); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false; P.showInside = E.showInside = true;
        me.arm(Weapon.get(wid), null); Crew en = new Crew(E, E.top.get(E.top.size() - 16)); E.crew.add(en); en.stationTop(E.top.get(E.top.size() - 16)); en.arm(Weapon.get(wid), null);
        me.settleForTest(P.top.get(16)); me.face = 1; en.face = -1; E.alarm(true);
        double dt = 1 / 60.0, t = 0, hp0 = me.hp, ehp0 = en.hp, stam = 0; int fr = 0; double hold = 0, pokeT = 0; boolean poking = false;
        while (t < 45 && !me.dead() && !en.dead()) {
          P.capFight = true; P.capAimOn = true; P.capHold = false; P.capGuard = false; double P0 = Nav.CREW_PX, sy = me.y - 0.70 * P0, L = me.armL(), gap = (en.x - me.x), ad = Math.abs(gap);
          double ax = me.x + P0 * 0.8, ay = sy + 0.2 * L;
          if ("waver".equals(pol)) { double ph = t * 2 * Math.PI * 5.0; ax = en.x + Math.sin(ph) * 0.7 * P0; ay = en.y - 0.5 * P0 + Math.cos(ph * 1.3) * 0.7 * P0; P.capDx = ad > 0.9 * L + 30 ? 1 : 0; }
          else if ("steady".equals(pol)) {
            double myR = me.fenceReach() + 0.3 * P0, hisR = en.fenceReach() + 0.3 * P0; int fs = en.fenceStage(); boolean windup = fs == 1 || fs == 2, recover = fs == 3;
            ax = me.x + 0.55 * L; ay = sy + 0.1 * L; P.capDx = 0; P.capGuard = false;
            if (poking) { pokeT += dt; ax = en.x; ay = en.y - 0.6 * P0; P.capDx = ad > myR * 0.7 ? 1 : 0; if (System.getProperty("pk") != null && ((int)(pokeT*60))%6==0) System.out.printf("poke %.2f ad %.0f myR %.0f pw %.2f sl %.2f stam %.2f rec %.2f en.hp %.0f%n", pokeT, ad, myR, me.blowPower, me.strokeLen, me.fStam, me.recoverT, en.hp);
            if (pokeT > 0.4) { poking = false; hold = 0.5; } }
            else if (windup && ad < hisR + 10) { P.capDx = -1; P.capGuard = true; }                              // he commits: step out of his reach and cover
            else if (hold > 0) { hold -= dt; P.capDx = ad < hisR + 30 ? -1 : 0; }
            else if ((recover || en.fenceRest() > 0.15) && ad < myR + 30) { poking = true; pokeT = 0; }            // he has spent his blow: step in and strike
            else P.capDx = ad > hisR + 25 ? 1 : ad < hisR + 5 ? -1 : 0;
          }
          P.capAimX = ax; P.capAimY = ay; double[] c = me.fightClamp(P.capAimX, P.capAimY); P.capAimX = c[0]; P.capAimY = c[1];
          en.duelAggro(me); P.update(dt); E.update(dt); t += dt; stam += me.fStam; fr++; }
        double got = ehp0 - Math.max(0, en.hp), lost = hp0 - Math.max(0, me.hp); dealt += got; taken += lost; time += t; fsum += stam / Math.max(1, fr); fearSum += en.fear; if (en.yielded) yields++; if ((en.dead() || en.yielded) && !me.dead()) wins++; else if (me.dead()) losses++; FALLS[0] += me.falls; FALLS[1] += en.falls;
      }
      System.out.printf("%-7s bouts %d  wins %d  losses %d  dealt %.0f  taken %.0f  avg time %.1fs  avg stamina %.2f  falls me %d foe %d%n", pol, bouts, wins, losses, dealt / bouts, taken / bouts, time / bouts, fsum / bouts, FALLS[0], FALLS[1]);
      System.out.println("  foe fear " + String.format("%.2f", fearSum / bouts) + " yielded " + yields + "  hits " + Crew.SW_HITS + " clangs " + Crew.SW_CLANGS + " blocked " + Crew.SW_BLOCKED + " guard " + Crew.SW_GUARD + " strikes " + Crew.SW_STRIKES + " | parries " + Crew.SW_PARRY + " binds " + Crew.SW_BIND + " (resolved " + Crew.SW_BINDEND + ") beaten " + Crew.SW_BEATEN + " slides " + Crew.SW_SLIDE);
    }
  }
}
