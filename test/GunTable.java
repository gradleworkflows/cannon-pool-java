import cp.*; import java.lang.reflect.*; import java.util.*;
/** GunTable: the stock guns side by side (speed, reach, ball, energy, reload, damage per second) */
public class GunTable {
  public static void main(String[] a) throws Exception {
    Method bm = Combat.class.getDeclaredMethod("ballMass", String.class, double.class); bm.setAccessible(true);
    java.lang.reflect.Field bl = Combat.class.getDeclaredField("BALL_LOOK"); bl.setAccessible(true); @SuppressWarnings("unchecked") Map<String, double[]> BL = (Map<String, double[]>) bl.get(null);
    System.out.println(String.format("%-4s %-30s %6s %7s %6s %6s %8s %6s %7s %8s", "idx", "name", "v", "reachM", "ballKg", "reload", "KE kJ", "dmul", "kJ/s", "emax"));
    for (Data.Cannon c : Data.CANNONS) { if (c == null || c.forged) continue;
      Data.Ammo am = Data.shotFor(c, 0); Body.Gun g = new Body.Gun(); g.type = c.index;
      String on = c.objs[0] != null ? c.objs[0] : am.obj; double[] look = BL.get(on); double cal = c.cal != 0 ? c.cal : 1; double kg = look == null ? 0 : (double) bm.invoke(null, on, look[1] * cal) * ("stone".equals(am.mat) ? 2500.0 / 7200 : 1);
      double v = Combat.aiVmax(g), reach = Combat.aiGunReach(g), rl = am.reload * c.reload, ke = 0.5 * kg * Math.pow(v / 28.2, 2) / 1000, dm = c.dmg * Data.DMG_MUL * Math.min(1, Math.pow(c.mass / 0.03, 0.25));
      System.out.println("   ammo " + am.name + " dmg=" + am.dmg + " hull=" + am.hull + " rel=" + am.reload + " spd=" + am.spd + " cannon.spd=" + c.spd + " pellets=" + am.pellets);
      System.out.println(String.format("%-4d %-30s %6.0f %7.0f %6.1f %6.1f %8.0f %6.2f %7.1f %8.0f", c.index, c.name, v, reach / 28.2, c.ballKg > 0 ? c.ballKg : kg, rl, ke, dm, ke / Math.max(0.1, rl), c.eMax())); }
  }
}
