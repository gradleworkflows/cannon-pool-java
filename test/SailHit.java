import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class SailHit { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 900, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; System.out.println("enemy masts " + e.masts.size());
  int mi = -1; for (int i = 0; i < e.masts.size(); i++) { Mast k = e.masts.get(i); if (k.rig.equals("square") && k.alive) { mi = i; break; } } Mast k = e.masts.get(mi); System.out.printf("mast %d rig %s h %.0f hp %.0f tiers %d%n", mi, k.rig, k.h, k.hp, k.tiers);
  Sails.Shape sh = Sails.mastShape(k, e.facing, S.t, S.wind, false); System.out.println("sails " + sh.sails.size());
  // 1: balls through the middle of the first sail, one at a time
  double[][] sp = sh.sails.get(0); double cx = 0, cy = 0; for (double[] q : sp) { cx += q[0]; cy += q[1]; } cx /= sp.length; cy /= sp.length; double[] w = e.worldOf(cx, cy);
  int n = 0; double lastSpeed = 0; while (!k.sailGone && n < 200) { Combat.Ball b = mk(w[0] - 40, w[1], 900, 0); S.balls.clear(); double v0 = Math.hypot(b.vx, b.vy); b.sx = w[0]; b.sy = w[1]; boolean r = Combat.ballHitsBody(b, e); n++; lastSpeed = Math.hypot(b.vx, b.vy) / v0; if (n == 1) System.out.printf("first ball: returned %s hit %s speed kept %.3f holes %d tear %.3f%n", r, b.hit, lastSpeed, k.holes.size(), k.tear); }
  System.out.printf("sail gone after %d balls (tear %.2f, holes %d)%n", n, k.tear, k.holes.size());
  // 2: a ball through two sails of the same mast
  // 3: the mast: hit the pole at 60% height with a ball strong enough
  Mast k2 = null; for (int i = 0; i < e.masts.size(); i++) if (i != mi && e.masts.get(i).rig.equals("square") && e.masts.get(i).alive) { k2 = e.masts.get(i); break; }
  k2.hp = 1; double[] wp = e.worldOf(k2.x, k2.y - k2.h * 0.6); Combat.Ball b = mk(wp[0], wp[1], 900, 0); b.sx = wp[0]; b.sy = wp[1]; double v0 = Math.hypot(b.vx, b.vy); boolean r = Combat.ballHitsBody(b, e);
  System.out.printf("mast hit: returned %s ball.hit %s speed kept %.2f alive %s cutH %.1f of h %.1f sailGone %s hp %.1f debris bodies %d%n", r, b.hit, Math.hypot(b.vx, b.vy) / v0, k2.alive, k2.cutH, k2.h, k2.sailGone, k2.hp, S.bodies.size());
  Sails.Shape s2 = Sails.mastShape(k2, e.facing, S.t, S.wind, false); System.out.println("stump pole top y " + (s2.pole[2][1] - k2.y) + " yards " + s2.yards.size() + " sails " + s2.sails.size() + " flag " + (s2.flag != null));
  // 4: hit near the foot: whole mast goes
  Mast k3 = null; for (int i = 0; i < e.masts.size(); i++) { Mast q = e.masts.get(i); if (q != k && q != k2 && q.rig.equals("square") && q.alive) { k3 = q; break; } }
  if (k3 != null) { k3.hp = 1; double[] w3 = e.worldOf(k3.x, k3.y - 6); Combat.Ball b3 = mk(w3[0], w3[1], 900, 0); b3.sx = w3[0]; b3.sy = w3[1]; Combat.ballHitsBody(b3, e); System.out.println("foot hit: alive " + k3.alive + " cutH " + k3.cutH); }
  // run some frames for debris to behave
  for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in); System.out.println("frames ok, bodies " + S.bodies.size());
}
 static Combat.Ball mk(double x, double y, double v, double ang) { Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.x = x; b.y = y; b.vx = v; b.vy = 0; b.team = 0; b.ammo = Data.AMMO_ITEMS[0]; b.dmul = 1.6 * 1.6; b.r = 11; b.mass = 4; b.last = v; return b; } }
