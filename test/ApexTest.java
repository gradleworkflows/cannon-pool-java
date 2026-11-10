import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class ApexTest { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Forge.importText(new String(Files.readAllBytes(Paths.get(a[1]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player; Arrays.fill(S.inv, 500);
  for (Body.Gun c : p.cannons) if (c.alive && c.type < 12) { 
    double[] pv = p.cannonPos(c); double[][] tg = { { 1500, -300 }, { 2500, -800 }, { 800, -1200 }, { 4000, -500 } };
    for (double[] t : tg) { in.cx = 640 + (pv[0] + t[0] - bt.cam.cx) * bt.cam.z; in.cy = 360 + (pv[1] + t[1] - bt.cam.cy) * bt.cam.z; bt.frame(1 / 60.0, in);
      Aim.Path q = Aim.trace(S, p, c, 1); int ia = 0; for (int i = 0; i < q.n; i++) if (q.pts[2 * i + 1] < q.pts[2 * ia + 1]) ia = i;
      double ax = q.pts[2 * ia] - pv[0], ay = q.pts[2 * ia + 1] - pv[1]; double dirApex = Math.toDegrees(Math.atan2(-ay, ax)), dirMouse = Math.toDegrees(Math.atan2(-t[1], t[0]));
      System.out.printf("%-12s mouse dir %.2f deg, apex dir %.2f deg  (apex at %.0f, %.0f; barrel %.1f deg)%n", Data.CANNONS[c.type].name, dirMouse, dirApex, ax, -ay, -c.aim); }
    break; }
  // mast hit chance
  Body e = S.vsEnemy; Mast k = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { k = m; break; }
  double[] w = e.worldOf(k.x, k.y - k.h * 0.5); int n = 4000, hits = 0; double psum = 0;
  for (double R : new double[] { 1000, 3000, 6000 }) { hits = 0; psum = 0; for (int i = 0; i < n; i++) { Combat.Ball b = new Combat.Ball(); b.gated = true; b.x = w[0]; b.y = w[1]; b.ox = w[0] - R; b.v0 = 2000; b.ev = 0.3; b.vx = 1900; b.vy = -300; b.r = 11; double[] lm = e.localOf(w[0], w[1]); double pp = Combat.mastP(b, k, k.y - lm[1], 11); psum += pp; }
    System.out.printf("R %.0f px: mast width %.1f px, height %.0f: P(hit) = %.4f%n", R, (k.pw != 0 ? k.pw : 7), k.h, psum / n); }
} }
