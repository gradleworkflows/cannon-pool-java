import cp.*; import cp.app.*; import cp.draw.*;
/** PuppetQA n: random bouts; per living fencer, per frame: how far each body point moves relative to the pelvis (pops), bone stretch, foot slide; prints the worst events with what the fighter was doing */
public class PuppetQA {
  static final int[][] B = { {1,2},{0,1},{1,3},{3,4},{1,5},{5,6},{2,7},{7,8},{2,9},{9,10} };
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; java.util.Random r = new java.util.Random(11);
    int dumpL = -1; boolean dumped = false; int n = Integer.parseInt(a[0]); java.util.TreeMap<Double, String> worst = new java.util.TreeMap<>(); double[] bl0 = null; java.util.ArrayList<Double> pops = new java.util.ArrayList<>(), stretches = new java.util.ArrayList<>();
    for (int b = 0; b < n; b++) {
      in.use = true; d.frame(1 / 60.0, in, false); in.use = false; double[][][] prev = new double[2][][]; Crew[] cs = { d.me, d.foe };
      for (int f = 0; f < 60 * 12; f++) {
        in.walkR = f > 10 && f < 100 || r.nextInt(40) == 0; in.walkL = r.nextInt(50) == 0; in.fight = f == 30; in.mouse = r.nextInt(25) == 0; in.rmouse = r.nextInt(60) == 0; in.run = r.nextInt(30) == 0;
        d.frame(1 / 60.0, in, false); in.fight = false;
        if (f % 41 == 0 && r.nextInt(3) == 0) { Crew v = r.nextBoolean() ? d.me : d.foe; Crew o = v == d.me ? d.foe : d.me; if (!v.dead()) v.hurt(8 + r.nextInt(25), o); }
        for (int k = 0; k < 2; k++) { Crew c = cs[k]; double[][] P = c.pupPts; if (c.rd != null || c.dead() || P == null || System.nanoTime() - c.pupT > 50_000_000L) { prev[k] = null; continue; }
          double[][] cur = new double[11][]; for (int i = 0; i < 11; i++) cur[i] = new double[] { P[i][0] - P[2][0], P[i][1] - P[2][1] };
          for (int[] bn : B) { double l = Math.hypot(P[bn[0]][0] - P[bn[1]][0], P[bn[0]][1] - P[bn[1]][1]); }
          double m0 = 0; if (prev[k] != null) { double m = 0; int mi = 0; for (int i = 0; i < 11; i++) { double j = Math.hypot(cur[i][0] - prev[k][i][0], cur[i][1] - prev[k][i][1]); if (j > m) { m = j; mi = i; } } pops.add(m);
            if (m > 4) worst.put(m + b * 1e-6 + f * 1e-9, "bout " + b + " f " + f + " " + (k == 0 ? "me" : "foe") + " point " + mi + " jump " + String.format("%.1f", m) + " act " + c.sAct() + " lean " + String.format("%.2f", c.swLean) + " bal " + String.format("%.2f", c.bal) + " getT " + String.format("%.2f", c.getT) + " hitAge " + String.format("%.2f", c.sHitAge())); }
          if (dumpL > 0 || (m0 > 12 && dumpL == 0 && !dumped)) { }
          if (b == 6 && k == 0 && f >= 144 && f <= 151) { double[] ad = c.aimDesired(); System.out.println("f " + f + " handN " + String.format("%.1f,%.1f", cur[4][0], cur[4][1]) + " P4 " + String.format("%.1f,%.1f", P[4][0], P[4][1]) + " P2 " + String.format("%.1f,%.1f", P[2][0], P[2][1]) + " ad " + String.format("%.1f,%.1f,%.0f", ad[0], ad[1], ad[2]) + " act " + c.sAct() + " fight " + c.fightOn + " lean " + String.format("%.2f", c.swLean)); }
          prev[k] = cur; if (k == 0 && b == 0 && f >= 130 && f <= 146) System.out.println("f " + f + " head " + String.format("%.1f,%.1f", cur[0][0], cur[0][1]) + " neck " + String.format("%.1f,%.1f", cur[1][0], cur[1][1]) + " bal " + String.format("%.2f", c.bal) + " age " + String.format("%.3f", c.sHitAge()) + " act " + c.sAct() + " hp " + (int) c.hp); }
      }
    }
    java.util.Collections.sort(pops); int N = pops.size(); System.out.println("frames " + N + " median " + String.format("%.2f", pops.get(N / 2)) + " p99 " + String.format("%.2f", pops.get(N * 99 / 100)) + " p999 " + String.format("%.2f", pops.get(N * 999 / 1000)) + " max " + String.format("%.1f", pops.get(N - 1)) + " over4 " + worst.size());
    int c = 0; for (java.util.Map.Entry<Double, String> e : worst.descendingMap().entrySet()) { System.out.println(e.getValue()); if (++c >= 25) break; }
  }
}
