import cp.*; import cp.draw.*; import java.util.*; import cp.yard.*;
/** TipT [weapon]: the captain's mouse is held at several spots; prints how far the blade's tip ends up from the (clamped) mouse. */
public class TipT {
  static Design ring() throws Exception { com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/duel_ring.json")))); Map<String, Object> m = Js.O(Js.parse(r.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Design d = ring(); String wid = a.length > 0 ? a[0] : "arming";
    Squad.DUEL = true; Squad.FALLS = false; Crew.GOD = true;
    Squad P = Squad.of(d, null, 0, 101), E = Squad.of(d, null, 1, 201); P.foe = E; E.foe = P; P.makeCaptain(); Crew me = P.captain; P.helm = false; P.showInside = E.showInside = true;
    me.arm(Weapon.get(wid), null); me.settleForTest(P.top.get(16)); me.face = 1; double P0 = Nav.CREW_PX, dt = 1 / 60.0;
    double[][] spots = { { 0.9, -0.3 }, { 0.6, 0.0 }, { 0.5, 0.5 }, { 0.2, -0.9 }, { 1.2, 0.0 }, { 0.3, 0.3 } };
    for (double[] s : spots) { for (int i = 0; i < 150; i++) { double sy = me.y - 0.7 * P0; P.capFight = true; P.capAimOn = true; P.capAimX = me.x + s[0] * P0; P.capAimY = sy + s[1] * P0; double[] c = me.fightClamp(P.capAimX, P.capAimY); P.capAimX = c[0]; P.capAimY = c[1]; P.capDx = 0; P.update(dt); E.update(dt); }
      double sy = me.y - 0.7 * P0; double[] c = me.fightClamp(me.x + s[0] * P0, sy + s[1] * P0); double[] b = me.bladeSeg(); System.out.printf("  clamp (%.1f,%.1f) shoulder-rel, mouse rel (%.1f,%.1f) tip rel (%.1f,%.1f)%n", c[0]-me.x, c[1]-sy, s[0]*P0, s[1]*P0, b[2]-me.x, b[3]-sy); System.out.printf("want (%.2f,%.2f)P  tip off by %.1f px  (blade %.1f px)%n", s[0], s[1], Math.hypot(b[2] - c[0], b[3] - c[1]), me.tipLen()); }
  }
}
