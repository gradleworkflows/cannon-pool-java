import cp.*; import cp.app.*; import cp.draw.*;
/** JumpT: take-off speed (px/s) and apparent height for different weapons, untrained and trained */
public class JumpT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.use = true; d.frame(1 / 60.0, in, false);
    java.lang.reflect.Method arm = null; for (java.lang.reflect.Method m : Crew.class.getDeclaredMethods()) if (m.getName().equals("arm") && m.getParameterCount() == 2) arm = m; arm.setAccessible(true);
    for (String id : new String[] { "dirk", "arming", "sabre", "longsword", "twohand_montante", "halberd" }) { Weapon w = Weapon.get(id); if (w == null) { System.out.println(id + " missing"); continue; }
      for (double br : new double[] { 0, 600 }) { Roster.R.captainBrawn = br; arm.invoke(d.me, w, null); { java.lang.reflect.Field fo = Crew.class.getDeclaredField("fOn"); fo.setAccessible(true); fo.setBoolean(d.me, true); } double v = d.me.jumpV(); System.out.printf("%-10s mass %.1f kg hands %d brawn %4.0f: jump %.0f px/s, height %.0f px (%.0f%% of free jump)%n", id, Tissue.massKg(w), w.hands, br, v, v * v / (2 * Data.PXG), 100 * v * v / (Crew.JUMP_V * Crew.JUMP_V)); } }
  }
}
