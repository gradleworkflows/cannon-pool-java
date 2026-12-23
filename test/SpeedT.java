import cp.*; import cp.app.*; import cp.draw.*;
/** SpeedT: how far the player gets in 2 seconds of holding the walk key, outside and inside fight mode, walking and running */
public class SpeedT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300;
    for (int m = 0; m < 4; m++) { if (m > 0) { d = new DuelRing(); } boolean fight = m >= 2, run = m % 2 == 1; d.foe.hp = 999;
      for (int f = 0; f < 30; f++) { in.walkR = in.walkL = false; in.fight = f == 5 && fight && !d.P.capFight; if (f == 5 && !fight && d.P.capFight) in.fight = true; d.frame(1 / 60.0, in, false); in.fight = false; }
      double x0 = d.me.x; double maxStep = 0, px = x0; int stuck = 0;
      for (int f = 0; f < 120; f++) { in.walkR = true; in.walkL = false; in.run = run; d.frame(1 / 60.0, in, false); double s = Math.abs(d.me.x - px); maxStep = Math.max(maxStep, s); if (s < 0.01) stuck++; px = d.me.x; }
      System.out.println((fight ? "fight " : "free  ") + (run ? "run  " : "walk ") + " moved " + String.format("%.1f", d.me.x - x0) + " px in 2 s, max step/frame " + String.format("%.2f", maxStep) + ", frames not moving " + stuck + " act " + d.me.sAct() + " x " + (int) d.me.x);
    }
  }
}
