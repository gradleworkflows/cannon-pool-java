import cp.*; import cp.app.*; import cp.draw.*;
/** TwitchT mode: the player in fight mode with a still mouse (mode 0 idle, 1 walking right, 2 walking left); per body point (relative to the pelvis) the mean and worst frame-to-frame change of velocity (jerk); also pelvis world jerk and foot-step counts */
public class TwitchT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; int mode = Integer.parseInt(a[0]);
    String[] nm = { "head", "neck", "pelvis", "elbN", "handN", "elbF", "handF", "kneeA", "footA", "kneeB", "footB" };
    double[][][] h = new double[3][][]; double[] sum = new double[11], worst = new double[11]; int[] wf = new int[11]; int cnt = 0;
    for (int f = 0; f < 60 * 14; f++) {
      if (mode == 3) { in.cx = 900 + 30 * Math.sin(f / 9.0); in.cy = 300 + 20 * Math.sin(f / 7.0); in.walkR = (f / 70) % 3 == 1; in.walkL = (f / 70) % 3 == 2; }
      in.fight = f == 5; if (mode != 3) in.walkR = mode == 1 && f > 60 && f < 300; if (mode != 3) in.walkL = mode == 2 && f > 60 && f < 300; d.foe.hp = 999;
      d.frame(1 / 60.0, in, false); in.fight = false; Crew c = a.length > 2 ? d.foe : d.me; double[][] P = c.pupPts; if (P == null || c.rd != null || f < 90) { h[0] = h[1] = h[2] = null; continue; }
      double[][] cur = new double[11][]; for (int i = 0; i < 11; i++) cur[i] = new double[] { P[i][0] + c.pupOx, P[i][1] + c.pupOy }; h[2] = h[1]; h[1] = h[0]; h[0] = cur;
      if (a.length > 1 && f >= Integer.parseInt(a[1]) && f < Integer.parseInt(a[1]) + 24) System.out.printf("f %d pel %.2f,%.2f kneeA %.2f,%.2f footA %.2f,%.2f kneeB %.2f,%.2f footB %.2f,%.2f hand %.2f,%.2f lean %.2f lungeT %.2f%n", f, cur[2][0], cur[2][1], cur[7][0], cur[7][1], cur[8][0], cur[8][1], cur[9][0], cur[9][1], cur[10][0], cur[10][1], cur[4][0], cur[4][1], c.swLean, c.lungeT);
      if (h[2] != null) { cnt++; for (int i = 0; i < 11; i++) { double jx = cur[i][0] - 2 * h[1][i][0] + h[2][i][0], jy = cur[i][1] - 2 * h[1][i][1] + h[2][i][1], j = Math.hypot(jx, jy); sum[i] += j; if (i == 2 && j > 12) System.out.println("BIG f " + f + " j " + (int) j + " x " + (int) c.x + " pel " + (int) cur[2][0] + " prev " + (int) h[1][2][0] + " " + (int) h[2][2][0] + " act " + c.sAct() + " bal " + c.bal + " getT " + c.getT + " hitAge " + c.sHitAge() + " falls " + c.falls + " me.x " + (int) d.me.x + " foe.x " + (int) d.foe.x); if (j > worst[i]) { worst[i] = j; wf[i] = f; } } }
    }
    for (int i = 0; i < 11; i++) System.out.printf("%-6s mean jerk %.3f worst %.2f at f %d%n", nm[i], sum[i] / Math.max(1, cnt), worst[i], wf[i]);
  }
}
