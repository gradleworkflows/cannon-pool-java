import cp.*; import cp.app.*; import cp.draw.*;
/** NoiseT [seed]: a shaky human cursor: slow approach to a sleeping foe with jitter, then hold with jitter. Counts walk starts/stops, lunges, and ankle jumps (feet rattle). */
public class NoiseT {
  static java.lang.reflect.Field fld(String n) throws Exception { java.lang.reflect.Field f = DuelRing.class.getDeclaredField(n); f.setAccessible(true); return f; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); java.lang.reflect.Field fcx = fld("cx"), fcy = fld("cy"), fz = fld("z"); java.util.Random r = new java.util.Random(a.length > 0 ? Long.parseLong(a[0]) : 1);
    d.foe.hp = 9999; d.foe.mode = Crew.M_SLEEP; for (int f = 0; f < 40; f++) { in.cx = 640; in.cy = 360; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    d.foe.x = d.me.x + 260; double nx = 0, ny = 0, px = d.me.x; int starts = 0, lunges = 0, jumps = 0, sign = 0, rev = 0; boolean mv = false, pu = false; double[][] pa = null; double maxJ = 0;
    for (int f = 0; f < 600; f++) {
      nx += (r.nextGaussian() * 10 - nx) * 0.3; ny += (r.nextGaussian() * 6 - ny) * 0.3;
      double mx = d.me.x, tgt = f < 60 ? 30 : Math.min(d.foe.x - mx - 20, 30 + (f - 60) * 1.4);    // slow human drag toward the foe
      double z = fz.getDouble(d), cx = fcx.getDouble(d), cy = fcy.getDouble(d); in.cx = 640 + (mx + tgt + nx - cx) * z; in.cy = 360 + (d.me.y - 28 + ny - cy) * z; d.frame(1 / 60.0, in, false);
      double v = d.me.x - px; px = d.me.x; if (f >= 282 && f <= 290) System.out.println("F " + f + " v " + String.format("%.2f", v) + " cWalk " + d.me.cWalk + " lgo " + d.me.lungeGo + " run " + d.me.cursorRun + " flT " + String.format("%.2f", d.me.flickT) + " lT " + String.format("%.2f", d.me.lungeT) + " rc " + String.format("%.2f", d.me.recoverT) + " act " + d.me.act + " pm " + d.me.pm); boolean m = Math.abs(v) > 0.05; if (m && !mv) starts++; mv = m; int sg = v > 0.05 ? 1 : v < -0.05 ? -1 : 0; if (sg != 0 && sign != 0 && sg != sign) { rev++; System.out.println("rev f " + f + " v " + String.format("%.2f", v) + " gap " + (int) (d.foe.x - d.me.x) + " cWalk " + d.me.cWalk + " lT " + String.format("%.2f", d.me.lungeT) + " rc " + String.format("%.2f", d.me.recoverT)); } if (sg != 0) sign = sg;
      if (d.me.lungeUsed && !pu) lunges++; pu = d.me.lungeUsed;
      double[][] p = d.me.pupPts == null ? null : d.me.pupPts.clone(); if (p != null && pa != null && p.length >= 11 && pa.length >= 11) { for (int i : new int[] { 8, 10 }) { double j = Math.hypot(p[i][0] - pa[i][0] + 0, p[i][1] - pa[i][1]); if (j > maxJ) maxJ = j; if (j > 3.5) jumps++; } } pa = p;
    }
    System.out.println("walk starts " + starts + " reversals " + rev + " lunges " + lunges + " ankle jumps>3.5px " + jumps + " maxJump " + String.format("%.1f", maxJ) + " end gap " + (int) (d.foe.x - d.me.x));
  }
}
