import cp.*; import static cp.Data.*;
/** how far the pellets of the big guns fly (px, flat ground at the muzzle height): PelRange */
public class PelRange {
  static double range(double k, double v0, double ang, double PXG, double VM) {
    double x = 0, y = 0, vx = Math.cos(ang) * v0, vy = -Math.sin(ang) * v0, DT = 1.0 / 60; for (int i = 0; i < 60 * 40; i++) { vy += 980 * DT; x += vx * DT; y += vy * DT; double sp = Math.hypot(vx, vy); if (k > 0) { double f = 1 / (1 + k * sp * DT); vx *= f; vy *= f; } if (y > 0 && i > 2) return x; } return x; }
  public static void main(String[] a) throws Exception {
    cp.draw.Art.load("res/art"); Weapon.load();
    for (Cannon ct : CANNONS) { if (ct == null) continue; for (Ammo am : AMMO_ITEMS) { if (am == null || am.pellets <= 0 || !Data.accepts(ct, am)) continue; double[] dg = Ballistics.dragFor(ct, am); double kk = dg[0] * Combat.pelDragPub(am); double v = am.spd * ct.spd * VMUL * dg[1] * 1000;
      System.out.printf("%-26s %-18s ball k %.5f  pellet k %.5f  v0 %5.0f  range@10deg: ball %6.0f  pellet %6.0f px%n", ct.name, am.name, dg[0], kk, v, range(dg[0], v, 0.17, 980, 1.8), range(kk, v * 0.9, 0.17, 980, 1.8)); } }
  }
}
