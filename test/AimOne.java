import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class AimOne { static double FDT = System.getenv("FDT") != null ? Double.parseDouble(System.getenv("FDT")) : 1 / 60.0;
  public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Forge.importText(new String(Files.readAllBytes(Paths.get(a[1]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 60; f++) bt.frame(FDT, in);
  World S = World.S; Body p = S.player; Arrays.fill(S.inv, 500); int ty = -1; for (Body.Gun c : p.cannons) if (c.type < 12) { ty = c.type; break; } Arrays.fill(S.gunOff, true); S.gunOff[ty] = false;
  Body.Gun one = null; int cnt = 0; for (Body.Gun c : p.cannons) if (c.alive && c.type == ty) { cnt++; if (cnt == 40) one = c; }
  for (double aimY : new double[] { -300, -900, -1800, -3000 }) {
    for (Body.Gun c : p.cannons) if (c != one) c.cd = 99999; one.cd = 0;
    double[] pv = p.cannonPos(one); in.cx = 640 + (pv[0] + 3000 - bt.cam.cx) * bt.cam.z; in.cy = 360 + (pv[1] + aimY - bt.cam.cy) * bt.cam.z; in.mouse = false;
    for (int f = 0; f < 5; f++) bt.frame(FDT, in);
    in.mouse = true; Combat.Ball bb = null; double lastCharge = 1; double predX = Double.NaN, predY = Double.NaN; int nb0 = S.balls.size();
    for (int f = 0; f < 60 * 20 && bb == null; f++) { pv = p.cannonPos(one); in.cx = 640 + (pv[0] + 3000 - bt.cam.cx) * bt.cam.z; in.cy = 360 + (pv[1] + aimY - bt.cam.cy) * bt.cam.z;
      if (S.charge >= 0.999) { in.mouse = false; }
      lastCharge = S.charge; Set<Object> before = new HashSet<>(S.balls); bt.frame(FDT, in); for (Combat.Ball q0 : S.balls) if (q0.team == p.team && !before.contains(q0) && bb == null) bb = q0; }
    if (bb == null) { System.out.println("no ball"); continue; }
    System.out.printf("  born: hit %s dead %s splashed %s v (%.0f,%.0f) age %.3f k %.5f%n", bb.hit, bb.dead, bb.splashed, bb.vx, bb.vy, bb.age, bb.k);
    double ang = Math.atan2(bb.vy, bb.vx) / Data.RAD; double keep = one.aim; one.aim = ang; double ox = bb.x, oy = bb.y;
    Aim.Path q = Aim.trace(S, p, one, lastCharge); one.aim = keep;
    double lx = Double.NaN; for (int f = 0; f < 60 * 25 && !(bb.splashed || bb.hit || bb.dead); f++) { bt.frame(FDT, in); lx = bb.x; }
    System.out.printf("aimY %5.0f: ball start (%.0f,%.0f) predicted end x %.0f, real %.0f, diff %.0f px  (hitShip %s)%n", aimY, ox, oy, q.ex, bb.x, q.ex - bb.x, q.hitShip);
    for (int f = 0; f < 60 * 6; f++) { in.mouse = false; bt.frame(FDT, in); } S.balls.clear(); one.cd = 0; }
} }
