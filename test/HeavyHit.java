import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class HeavyHit { public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Forge.importText(new String(Files.readAllBytes(Paths.get(a[1]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  double dist = Double.parseDouble(a[2]); Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, dist, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player, e = S.vsEnemy; Arrays.fill(S.inv, 500); Body.Gun h = null; for (Body.Gun c : p.cannons) if (c.type == 12) h = c;
  Data.Cannon ct = Data.CANNONS[12]; System.out.printf("heavy gun: dmg %.2f cal %.2f spd %.2f rec %.2f  ammo0 dmg %.2f hull %.2f spd %.2f%n", ct.dmg, ct.cal, ct.spd, ct.rec, Data.AMMO_ITEMS[0].dmg, Data.AMMO_ITEMS[0].hull, Data.AMMO_ITEMS[0].spd);
  double area0 = 0; for (Body.Blk b : e.blocks) if (b.alive) area0 += b.area; int nb0 = 0; for (Body.Blk b : e.blocks) if (b.alive) nb0++;
  for (int shot = 0; shot < 3; shot++) {
    double[] pv = p.cannonPos(h); double[] tg = e.worldOf(e.cx + 150 * (shot - 1), e.cy); h.aim = Math.toDegrees(Math.atan2(tg[1] - pv[1] - Double.parseDouble(a[3]), tg[0] - pv[0])); h.cd = 0;
    double sp = Data.AMMO_ITEMS[0].spd * ct.spd * Data.VMUL * Ballistics.dragFor(ct, Data.AMMO_ITEMS[0])[1] * 1000; Combat.HITLOG = new ArrayList<>(); Combat.fireLevel = 1; Set<Object> before = new HashSet<>(S.balls); Combat.fire(p, h, 0, sp, h.aim);
    Combat.Ball bb = null; for (Combat.Ball q : S.balls) if (!before.contains(q) && q.team == p.team) bb = q; if (bb == null) { System.out.println("shot " + shot + ": no ball (misfire or burst)"); continue; } System.out.printf("shot %d: ball r %.1f mass %.1f speed %.0f%n", shot, bb.r, bb.mass, Math.hypot(bb.vx, bb.vy));
    int holes = 0; for (int f = 0; f < 60 * 12 && !bb.hit && !bb.dead && !(bb.splashed); f++) { bt.frame(1 / 60.0, in); }
    System.out.printf("  hit %s at (%.0f,%.0f) torn %d; punch: depth %.0f through %s chord %.0f rE %.1f%n", bb.hit, bb.x, bb.y, bb.torn == null ? 0 : bb.torn.size(), Break.lastDepth, Break.lastThrough, Break.lastChord, Break.lastRE); System.out.println("  hits: " + Combat.HITLOG);
    for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in); S.balls.removeIf(q -> q.team == p.team); }
  double area1 = 0; int nb1 = 0; for (Body.Blk b : e.blocks) if (b.alive) { area1 += b.area; nb1++; } for (int f = 0; f < 240; f++) bt.frame(1 / 60.0, in); { int deb = 0; double big = 0; for (Body q : S.bodies) if (q.debris) { deb++; double ar = 0; for (Body.Blk k : q.blocks) if (k.alive) ar += k.area; big = Math.max(big, ar); } System.out.println("  after 4 s: debris bodies " + deb + " largest piece area " + big + " enemy sunk " + e.sunk + " hang " + (e.hang == null ? 0 : e.hang.size())); }
  System.out.printf("enemy hull blocks alive %d -> %d, area %.0f -> %.0f (%.1f%% removed)%n", nb0, nb1, area0, area1, 100 * (1 - area1 / area0));
} }
