import cp.*; import cp.app.*; import cp.draw.*;
/** CursorT: the cursor leads. 1) the cursor is put on the foe (far): the player should walk to it and stop when in reach, not through him; 2) a quick flick from near to the foe: a lunge */
public class CursorT {
  static java.lang.reflect.Field fld(String n) throws Exception { java.lang.reflect.Field f = DuelRing.class.getDeclaredField(n); f.setAccessible(true); return f; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); java.lang.reflect.Field fcx = fld("cx"), fcy = fld("cy"), fz = fld("z");
    d.foe.hp = 9999; for (int f = 0; f < 40; f++) { in.cx = 640; in.cy = 360; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    System.out.println("start me " + (int) d.me.x + " foe " + (int) d.foe.x);
    d.foe.x = d.me.x + 130; d.foe.mode = Crew.M_SLEEP;
    for (int f = 0; f < 400; f++) {
      double z = fz.getDouble(d), cx = fcx.getDouble(d), cy = fcy.getDouble(d); double tgx = f < 60 ? d.me.x + 30 : f < 66 ? d.me.x + 30 + (f - 60) * 20 : f < 180 ? d.foe.x - 5 : f < 240 ? d.me.x + 30 : f < 246 ? d.me.x + 30 + (f - 240) * 45 : d.foe.x - 5; if (f == 150) d.foe.x = d.me.x + 150;
      in.cx = 640 + (tgx - cx) * z; in.cy = 360 + (d.me.y - 28 - cy) * z; d.frame(1 / 60.0, in, false);
      if (f >= 55 && (f % 6 == 0 || (f > 236 && f < 252))) System.out.println("f " + f + " me " + String.format("%.1f", d.me.x) + " gap " + (int) (d.foe.x - d.me.x) + " lean " + String.format("%.2f", d.me.swLean) + " lungeT " + String.format("%.2f", d.me.lungeT) + " go " + d.me.lungeGo + " str " + d.me.strokeLen + " used " + d.me.lungeUsed + " fv " + (int) d.me.flickV + " cd " + String.format("%.2f", d.me.flickCd) + " rc " + String.format("%.2f", d.me.recoverT));
    }
  }
}
