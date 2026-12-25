import cp.*; import cp.app.*; import cp.draw.*;
/** ArmLimT: the cursor circles round the captain (a slash that goes right back) and jerks about; reports the arm's and wrist's angle range, how often he turned about, and how long a get-up takes */
public class ArmLimT {
  static double num(Object o, String n) throws Exception { Class<?> c = o.getClass(); while (c != null) { try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return ((Number) f.get(o)).doubleValue(); } catch (NoSuchFieldException e) { c = c.getSuperclass(); } } return Double.NaN; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.use = true; d.frame(1 / 60.0, in, false); in.use = false; d.foe.mode = Crew.M_SLEEP;
    double mnA = 9, mxA = -9, mnW = 9, mxW = -9; int flips = 0; double pf = d.me.face; java.lang.reflect.Field fcx = DuelRing.class.getDeclaredField("cx"), fcy = DuelRing.class.getDeclaredField("cy"), fz = DuelRing.class.getDeclaredField("z"); fcx.setAccessible(true); fcy.setAccessible(true); fz.setAccessible(true);
    for (int f = 0; f < 60 * 20; f++) { in.fight = f == 5; double z = fz.getDouble(d), cx = fcx.getDouble(d), cy = fcy.getDouble(d); double ang = f * 0.11, rad = 45 + 25 * Math.sin(f * 0.02);
      double tx = d.me.x + Math.cos(ang) * rad, ty = d.me.y - 30 + Math.sin(ang) * rad; in.cx = 640 + (tx - cx) * z; in.cy = 360 + (ty - cy) * z; d.frame(1 / 60.0, in, false); in.fight = false;
      if (f > 30) { double sa = num(d.me, "swA"), sw = num(d.me, "swWr"); mnA = Math.min(mnA, sa); mxA = Math.max(mxA, sa); mnW = Math.min(mnW, sw); mxW = Math.max(mxW, sw); } if (d.me.face != pf) { flips++; pf = d.me.face; } }
    System.out.printf("arm angle %.2f .. %.2f rad (limits -%.2f .. %.2f), wrist %.2f .. %.2f (limit %.2f), turned about %d times in 20 s of circling%n", mnA, mxA, Crew.SH_BACK, Crew.SH_FWD, mnW, mxW, Crew.WR_MAX, flips);
    // get-up: ragdoll the captain, time until he can fight and until he is upright
    d.me.mode = Crew.M_PLAYER; boolean ok = d.me.ragdollOn(60, -60, true); System.out.println("ragdollOn " + ok); double tUp = -1, tFight = -1; for (int f = 0; f < 60 * 12; f++) { d.frame(1 / 60.0, in, false); if (d.me.rd == null && tUp < 0 && f > 3) tUp = f / 60.0; if (tUp >= 0 && tFight < 0 && d.me.getT <= 0.9) tFight = f / 60.0; }
    System.out.printf("down until %.1f s, can fight again at %.1f s (getT left then %.2f)%n", tUp, tFight, d.me.getT);
  }
}
