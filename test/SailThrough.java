import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class SailThrough { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; Body p = S.player; S.balls.clear();
  for (Mast k : e.masts) { if (!k.alive || !k.rig.equals("square")) continue;
    Sails.Shape sh = Sails.mastShape(k, e.facing, S.t, S.wind, false); if (sh.sails.isEmpty()) continue; double[][] sp = sh.sails.get(0); double cx = 0, cy = 0; for (double[] q : sp) { cx += q[0]; cy += q[1]; } cx /= sp.length; cy /= sp.length;
    double minx = 1e9, maxx = -1e9; for (double[] q : sp) { minx = Math.min(minx, q[0]); maxx = Math.max(maxx, q[0]); } double Wd = maxx - minx;
    double sx = k.x - 0.3 * Wd;       // a point of the sail well left of the pole, and the hull point further left and down: the path stays left of the pole
    double[] w = e.worldOf(sx, cy), tgt = e.worldOf(k.x - 0.8 * Wd, k.y + 40), st = e.worldOf(sx + 0.1 * Wd, cy - 0.35 * Wd);
    double dx = w[0] - st[0], dy = w[1] - st[1], L = Math.hypot(dx, dy); double ux = dx / L, uy = dy / L;
    double ddx = tgt[0] - w[0], ddy = tgt[1] - w[1]; double LL = Math.hypot(ddx, ddy); ux = ddx / LL; uy = ddy / LL; st = new double[] { w[0] - ux * 300, w[1] - uy * 300 };
    for (int rep = 0; rep < 3; rep++) { Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.team = p.team; b.ammo = Data.AMMO_ITEMS[0]; b.dmul = 2.5; b.r = 11; b.mass = 4; b.x = st[0]; b.y = st[1]; b.vx = ux * 1500; b.vy = uy * 1500; b.last = 1500; S.balls.add(b);
      int holes0 = k.holes.size(); double tear0 = k.tear; int f = 0; for (; f < 240 && !b.hit && !b.dead; f++) bt.frame(1 / 60.0, in);
      System.out.printf("mast %d: ball hit %s dead %s after %d frames, at (%.0f,%.0f); target hull point (%.0f,%.0f) sail centre (%.0f,%.0f) holes +%d tear +%.3f%n", e.masts.indexOf(k), b.hit, b.dead, f, b.x, b.y, tgt[0], tgt[1], w[0], w[1], k.holes.size() - holes0, k.tear - tear0);
      S.balls.clear(); }
    break; }
} }
