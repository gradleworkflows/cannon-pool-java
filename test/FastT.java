import cp.*; import cp.app.*; import cp.draw.*;
/** FastT [seed] [bouts]: a player who moves the mouse fast and often (random flicks forward and back) against an awake foe. Reports leg/knee/ankle jumps per frame (figure space, relative to the pelvis and in the world) with what was happening, and how often the lunge fires */
public class FastT {
  static java.lang.reflect.Field fld(String n) throws Exception { java.lang.reflect.Field f = DuelRing.class.getDeclaredField(n); f.setAccessible(true); return f; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); java.lang.reflect.Field fcx = fld("cx"), fcy = fld("cy"), fz = fld("z"); long seed = a.length > 0 ? Long.parseLong(a[0]) : 1; int bouts = a.length > 1 ? Integer.parseInt(a[1]) : 4;
    java.util.TreeMap<Double, String> worst = new java.util.TreeMap<>(); int lunges = 0, frames = 0; double tot = 0; java.util.ArrayList<Double> js = new java.util.ArrayList<>();
    for (int b = 0; b < bouts; b++) {
      java.util.Random r = new java.util.Random(seed * 100 + b); in.use = true; d.frame(1 / 60.0, in, false); in.use = false; double ox = 40, oy = 0, tox = 40; boolean pu = false; double[][] pp = null; double pelx = 0, pcx = 0; int ppf = 1; double[] pw = null;
      for (int f = 0; f < 60 * 14; f++) {
        in.fight = f == 20; if (f % (15 + r.nextInt(30)) == 0) tox = r.nextInt(5) == 0 ? -60 + r.nextInt(60) : 30 + r.nextInt(190); ox += (tox - ox) * 0.5; oy = 8 * Math.sin(f * 0.2);      // fast, jumpy cursor: it gets most of the way to a new place in a few frames
        double z = fz.getDouble(d), cx = fcx.getDouble(d), cy = fcy.getDouble(d); double mx = d.me.x; in.cx = 640 + (mx + ox - cx) * z; in.cy = 360 + (d.me.y - 28 + oy - cy) * z; in.mouse = f % 53 < 6; d.frame(1 / 60.0, in, false); in.fight = false;
        if (d.me.lungeUsed && !pu) lunges++; pu = d.me.lungeUsed; double[][] p = d.me.pupPts; if (p == null || d.me.pupOx != d.me.pupOx) { pp = null; continue; }
        double[] w = new double[11 * 2]; for (int i = 0; i < 11; i++) { w[2 * i] = d.me.pupOx + d.me.pupFc * p[i][0]; w[2 * i + 1] = d.me.pupOy + p[i][1]; }
        if (pp != null && f > 40) { for (int i : new int[] { 7, 8, 9, 10 }) { double jw = Math.hypot(w[2 * i] - pw[2 * i] - (w[4] - pw[4]), w[2 * i + 1] - pw[2 * i + 1] - (w[5] - pw[5])), jf = Math.hypot(w[2 * i] - pw[2 * i], w[2 * i + 1] - pw[2 * i + 1]), j = jw; frames++; js.add(j);  if (j > 2.5) worst.put(j + b * 1e-6 + f * 1e-9, "b" + b + " f" + f + " pt " + i + " jump " + String.format("%.1f", j) + " world " + String.format("%.1f", jf) + " pelJ " + String.format("%.1f", Math.hypot(w[4] - pw[4], w[5] - pw[5])) + " dx " + String.format("%.1f", d.me.x - pcx) + " fc " + d.me.pupFc + " pfc " + ppf + " lungeT " + String.format("%.2f", d.me.lungeT) + " go " + d.me.lungeGo + " cWalk " + d.me.cWalk + " hitAge " + String.format("%.2f", d.me.sHitAge()) + " bal " + String.format("%.2f", d.me.bal) + " lean " + String.format("%.2f", d.me.swLean) + " rc " + String.format("%.2f", d.me.recoverT)); } }
        pp = new double[11][]; for (int i = 0; i < 11; i++) pp[i] = p[i].clone(); pw = w; pcx = d.me.x; ppf = d.me.pupFc;
      }
    }
    java.util.Collections.sort(js); System.out.println("leg points " + frames + " median " + String.format("%.2f", js.get(js.size() / 2)) + " p99 " + String.format("%.2f", js.get((int) (js.size() * 0.99))) + " max " + String.format("%.1f", js.get(js.size() - 1)) + " over2.5 " + worst.size() + " lunges " + lunges + " in " + bouts + " bouts x 14 s");
    int k = 0; for (java.util.Map.Entry<Double, String> e : worst.descendingMap().entrySet()) { if (k++ >= 14) break; System.out.println(e.getValue()); }
  }
}
