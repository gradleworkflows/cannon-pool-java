import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
public class WaverDbg {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/duel_ring.json")))); Map<String, Object> m = Js.O(Js.parse(r.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = false; Squad P = Squad.of(d, null, 0, 100), E = Squad.of(d, null, 1, 200); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false;
    me.arm(Weapon.get("arming"), null); Crew en = new Crew(E, E.top.get(E.top.size() - 16)); E.crew.add(en); en.stationTop(E.top.get(E.top.size() - 16)); en.arm(Weapon.get("arming"), null); me.settleForTest(P.top.get(16)); me.face = 1; en.face = -1; E.alarm(true);
    double dt = 1 / 60.0, t = 0; double lastHp = en.hp; int h0 = Crew.SW_HITS;
    while (t < 12 && !me.dead() && !en.dead()) {
      P.capFight = true; P.capAimOn = true; double P0 = Nav.CREW_PX, L = me.armL(), ad = Math.abs(en.x - me.x); double ph = t * 2 * Math.PI * 5.0;
      P.capAimX = en.x + Math.sin(ph) * 0.7 * P0; P.capAimY = en.y - 0.5 * P0 + Math.cos(ph * 1.3) * 0.7 * P0; P.capDx = ad > 0.9 * L + 30 ? 1 : 0; double[] c = me.fightClamp(P.capAimX, P.capAimY); P.capAimX = c[0]; P.capAimY = c[1];
      en.duelAggro(me); P.update(dt); E.update(dt); t += dt;
      if (en.hp < lastHp - 0.01) { System.out.printf("t %.2f foe hp %.1f (-%.1f) power %.2f stroke %.2f rec %.2f lean %.2f stam %.2f gap %.0f tipv %.1f%n", t, en.hp, lastHp - en.hp, me.blowPower, me.strokeLen, me.recoverT, me.swLean, me.fStam, ad, Math.hypot(me.swTipVxPub(), me.swTipVyPub()) / Nav.CREW_PX); lastHp = en.hp; } }
    System.out.println("hits " + (Crew.SW_HITS - h0) + " foe hp " + (int) en.hp + " me " + (int) me.hp);
  }
}
