import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.util.*;
public class RangeProbe {
  static double range(Data.Cannon ct, double level, double angDeg) {
    Data.Ammo am = Data.AMMO_ITEMS[0]; double[] dg = Ballistics.dragFor(ct, am); double sp = am.spd * ct.spd * Data.VMUL * dg[1] * (300 + 700 * level);
    double ar = Math.toRadians(angDeg), x = 0, y = 0, vx = Math.cos(ar) * sp, vy = -Math.sin(ar) * sp, dt = 1 / 120.0, g = Game_PXG;
    for (int i = 0; i < 100000; i++) { double v = Math.hypot(vx, vy); double f = 1 / (1 + dg[0] * v * dt); vx *= f; vy *= f; vy += g * dt; x += vx * dt; y += vy * dt; if (y > 0 && i > 5) break; }
    return x;
  }
  static double Game_PXG = 980;
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame();
    Forge.Gun g = Forge.template(0); for (double[] p : g.prof) { p[0] *= 2.75; p[1] *= 2.75; } g.bore *= 2.75; g.breech *= 2.75; g.trun *= 2.75; g.ball = -1; g.cx0 = -1; g.cx1 = -1; g.bp.clear(); g.fix(); g.name = "F"; Forge.add(g); Forge.rebuild(g);
    for (Data.Cannon c : new Data.Cannon[] { Data.CANNONS[1], Data.CANNONS[7], Data.CANNONS[g.slot] }) {
      System.out.printf("%-10s spd %.2f dr %.2f drag k %.5f boost %.2f :", c.name, c.spd, c.dr, Ballistics.dragFor(c, Data.AMMO_ITEMS[0])[0], Ballistics.dragFor(c, Data.AMMO_ITEMS[0])[1]);
      for (double lv : new double[] { 0.1, 0.3, 0.5, 0.7, 1.0 }) System.out.printf("  %.1f->%.0f", lv, range(c, lv, 20)); System.out.println(); }
  }
}
