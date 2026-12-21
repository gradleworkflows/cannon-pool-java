import cp.*; import cp.draw.*; import cp.yard.*;
/** BandT : for each two-handed weapon, the hand-distance band at five blade angles (both hands must stay on the grips) */
public class BandT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); String[] ids = a.length > 0 ? a : new String[] { "zweihander", "longsword", "halberd", "spear", "arming" };
    for (String id : ids) { Weapon w = Weapon.get(id); if (w == null) { System.out.println("no " + id); continue; }
      System.out.printf("%s hands %d gripA %.2f gripB %.2f len %.1f px%n", w.name, w.hands, w.gripA, w.gripB, w.lenPx());
      double L = 12.3; for (double th : new double[] { 0.3, 0.9, 1.57, 2.2, 3.0 }) { double D = 0; double t = Math.max(0, Math.min(1, (Math.sin(th) + 0.35) / 0.7)); t = t * t * (3 - 2 * t); if (w.hands == 2 && w.gripB > 0) { double gA = w.gripA + (w.gripB - w.gripA) * t, gB = w.gripB + (w.gripA - w.gripB) * t; D = (gB - gA) * w.lenPx(); }
        double lo = Math.max(0.3 * L, -D - L), hi = Math.min(L, -D + L); System.out.printf("   th %.2f  other-hand offset %.1f  band %.1f..%.1f%s%n", th, D, lo, hi, lo > hi ? "  IMPOSSIBLE" : ""); } }
  }
}
