import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
/** PlayT [weaponId] [bouts] [seed]: Claude plays the captain by hand-written reflexes (not a fixed wave): watches the foe's blade and stage, parries by putting the strong part of his blade on the
 *  foe's blade, wards when idle, presses in a bind and lets go when losing, ripostes after a parry, strikes the foe's recovery. Prints a play-by-play of the first bout and a summary. */
public class PlayT {
  public static Design ring() throws Exception { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/duel_ring.json")))); Map<String, Object> m = Js.O(Js.parse(r.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = ring(); String wid = a.length > 0 ? a[0] : "arming"; int bouts = a.length > 1 ? Integer.parseInt(a[1]) : 6; int seed0 = a.length > 2 ? Integer.parseInt(a[2]) : 1;
    int wins = 0, losses = 0, draws = 0; double dealt = 0, taken = 0;
    for (int b = 0; b < bouts; b++) {
      Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = false; boolean log = b == 0;
      Squad P = Squad.of(d, null, 0, 100 + b + seed0), E = Squad.of(d, null, 1, 200 + b + seed0); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false; P.showInside = E.showInside = true;
      me.arm(Weapon.get(wid), null); Crew en = new Crew(E, E.top.get(E.top.size() - 16)); E.crew.add(en); en.stationTop(E.top.get(E.top.size() - 16)); en.arm(Weapon.get(wid), null);
      me.settleForTest(P.top.get(16)); me.face = 1; en.face = -1; E.alarm(true);
      double dt = 1 / 60.0, t = 0, hp0 = me.hp, ehp0 = en.hp, P0 = Nav.CREW_PX; double lastHpM = me.hp, lastHpE = en.hp; int lastBindState = 0, lastPar = 0, lastFs = -1; double react = 0, hold = 0, relT = 0; double swT = -1; boolean swing = Technique.headOnly(Weapon.get(wid)); int mode = 0; double modeT = 0; Random rnd = new Random(b + 7);
      double ax = me.x + P0, ay = me.y - 0.7 * P0; if (log) System.out.printf("P0 %.1f armL %.1f reach %.1f want-ish %.1f hbox? %n", P0, me.armL(), me.fenceReach(), en.fenceReach() * 0.8);
      while (t < 40 && !me.dead() && !en.dead()) {
        P.capFight = true; P.capAimOn = true; P.capHold = false; P.capGuard = false; double sy = me.y - 0.70 * P0, L = me.armL(), gap = en.x - me.x, ad = Math.abs(gap); double myR = me.fenceReach() + 0.3 * P0, hisR = en.fenceReach() + 0.3 * P0;
        int fs = en.fenceStage(); double[] eb = en.bladeSeg(); double evx = en.swTipVxPub() / P0, evy = en.swTipVyPub() / P0, es = Math.hypot(evx, evy); String act = "";
        P.capDx = 0;
        if (me.bindWith != null) {                                                                                 // in a bind: press, and let go if losing badly or tired
          double adv = me.bindAdv(); double th = me.bindTh0; double press = me.fStam > 0.35 && adv > -0.6 ? 0.45 : 0; ax = me.x + Math.sin(th + press) * 0.6 * L; ay = sy + Math.cos(th + press) * 0.6 * L; act = "bind press " + (press > 0 ? "yes" : "release"); if (press == 0) { ax = me.x + 0.4 * L; ay = sy + 0.9 * L; }
        } else if (swing && swT >= 0) { swT += dt; if (swT < 0.25) { ax = me.x - 0.2 * L; ay = sy - 0.95 * L; act = "windup"; } else if (swT < 0.55) { double f = (swT - 0.25) / 0.3; ax = en.x - 2; ay = (en.y - 1.0 * P0) + 0.8 * P0 * f; act = "swing"; } else swT = -1; P.capDx = ad > myR * 0.7 && swT > 0.25 ? 1 : 0; }
        else if (swing && (me.riposteT > 0.25 || ((fs == 3 || en.fenceRest() > 0.15) && me.recoverT <= 0 && me.fStam > 0.4)) && ad < myR + 30) { swT = 0; act = "swing start"; }
        else if (me.riposteT > 0.25 && ad < myR + 25) { ax = en.x; ay = en.y - 0.6 * P0; act = "riposte"; P.capDx = ad > myR * 0.7 ? 1 : 0; }
        else if ((fs == 1 || fs == 2) && eb != null && ad < hisR + 40) {                                           // he commits: meet his blade on its weak part (65% along), step back if very close
          ax = eb[0] + 0.65 * (eb[2] - eb[0]); ay = eb[1] + 0.65 * (eb[3] - eb[1]); act = "parry"; if (ad < hisR * 0.7) P.capDx = -1; }
        else if ((fs == 3 || en.fenceRest() > 0.15) && ad < myR + 30 && me.recoverT <= 0 && me.fStam > 0.4) { ax = en.x; ay = en.y - 0.6 * P0; P.capDx = ad > myR * 0.7 ? 1 : 0; act = "strike recovery"; }
        else { ax = me.x + 0.55 * L; ay = sy + 0.1 * L; act = "ward"; P.capDx = ad > hisR + 30 ? 1 : ad < hisR - 5 ? -1 : 0; }
        P.capAimX = ax; P.capAimY = ay; double[] c = me.fightClamp(P.capAimX, P.capAimY); P.capAimX = c[0]; P.capAimY = c[1];
        en.duelAggro(me); P.update(dt); E.update(dt); t += dt;
        if (log) { String ev = ""; if (me.hp < lastHpM - 0.01) ev += String.format(" ME HIT -%.0f (%s) ", lastHpM - me.hp, en.lastZone); if (en.hp < lastHpE - 0.01) ev += String.format(" FOE HIT -%.0f (%s) ", lastHpE - en.hp, me.lastZone);
          int bs = me.bindWith != null ? 1 : 0; if (bs != lastBindState) ev += bs == 1 ? " BIND START" : " BIND END (adv " + String.format("%.2f", me.bindS) + ")"; lastBindState = bs; if (me.parries != lastPar) ev += " I PARRIED"; lastPar = me.parries; if (fs != lastFs) ev += " foe stage " + fs; lastFs = fs;
          if (!ev.isEmpty()) System.out.printf("%5.2f d=%4.0f %-14s me %3.0f stam %.2f | foe %3.0f stam %.2f |%s%n", t, ad, act, me.hp, me.fStam, en.hp, en.fStam, ev); lastHpM = me.hp; lastHpE = en.hp; }
      }
      double got = ehp0 - Math.max(0, en.hp), lost = hp0 - Math.max(0, me.hp); dealt += got; taken += lost; boolean w = (en.dead() || en.yielded) && !me.dead(); if (w) wins++; else if (me.dead()) losses++; else draws++;
      System.out.printf("bout %d: %s in %.1fs dealt %.0f taken %.0f%n", b, w ? "WIN" : me.dead() ? "LOSS" : "timeout", t, got, lost);
    }
    System.out.println("zones head/body/leg/hand " + java.util.Arrays.toString(Crew.SW_ZONE));
    System.out.printf("%s: wins %d losses %d timeouts %d  | parries %d binds %d beaten %d slides %d%n", wid, wins, losses, draws, Crew.SW_PARRY, Crew.SW_BIND, Crew.SW_BEATEN, Crew.SW_SLIDE);
  }
}
