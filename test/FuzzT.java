import cp.*; import cp.app.*; import cp.draw.*;
/** FuzzT [n]: every weapon (as main hand, with and without a dagger in the off hand) played by a random player (mouse anywhere, keys, flicks, guard, jumps, odd frame times, pauses, teleports), rendered; reports any exception, any bad number in the body, and weapons whose body fell back to the baked pose */
public class FuzzT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(320, 180); java.util.Random r = new java.util.Random(5);
    java.util.List<Weapon> all = new java.util.ArrayList<>(); for (Weapon w : Weapon.all()) all.add(w); int n = a.length > 0 ? Integer.parseInt(a[0]) : all.size(); int errs = 0, bad = 0, fb = 0, tested = 0;
    for (int wi = 0; wi < n && wi < all.size(); wi++) { Weapon w = all.get(wi * all.size() / Math.min(n, all.size())); tested++;
      try {
        d = new DuelRing(); in = new InputState(); d.foe.hp = 9999; double zc = 3.2; int nanf = 0, baked = 0, fr = 0;
        for (int f = 0; f < 150; f++) {
          if (f == 3) d.me.arm(w, r.nextBoolean() ? Weapon.get("sw_ka053") : null);
          in.cx = f == 90 ? 5 : 100 + r.nextInt(1100); in.cy = 50 + r.nextInt(620); if (r.nextInt(30) == 0) { in.cx = r.nextInt(1280); in.cy = r.nextInt(720); }
          in.fight = f == 5; in.walkR = r.nextInt(12) == 0; in.walkL = r.nextInt(14) == 0; in.mouse = r.nextInt(8) == 0; in.rmouse = r.nextInt(9) == 0; in.jump = r.nextInt(70) == 0; in.run = r.nextInt(7) == 0;
          double dt = f % 37 == 0 ? 0 : r.nextInt(25) == 0 ? 0.09 : r.nextInt(25) == 0 ? 0.002 : 1 / 60.0; if (f == 100) d.me.x += 80;
          d.frame(dt, in, false); in.fight = false;
          if (f % 3 == 0) { sr.clear(20, 18, 16); sr.view(d.me.x + 8, d.me.y - 20, 4.0); sr.draw(d.scene.top, null); fr++;
            double[][] P = d.me.pupPts; if (P != null) { for (double[] p : P) if (Double.isNaN(p[0] + p[1]) || Math.abs(p[0]) > 400 || Math.abs(p[1]) > 400) nanf++; } else if (d.P.capFight && f > 20) baked++; }
        }
        if (nanf > 0) { bad++; System.out.println("BAD numbers: " + w.id + " " + w.name + " frames " + nanf); } if (baked > 3) { fb++; System.out.println("baked fallback: " + w.id + " " + w.name + " " + w.family + " frames " + baked + "/" + fr); }
      } catch (Throwable t) { errs++; System.out.println("EXCEPTION " + w.id + " " + w.name + ": " + t); StackTraceElement[] st = t.getStackTrace(); for (int i = 0; i < Math.min(4, st.length); i++) System.out.println("   " + st[i]); }
    }
    System.out.println("tested " + tested + " weapons: exceptions " + errs + ", bad numbers " + bad + ", baked fallback " + fb);
  }
}
