import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class SailStats { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Forge.importText(new String(Files.readAllBytes(Paths.get(a[1]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 4500, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player, e = S.vsEnemy; Arrays.fill(S.inv, 500); Arrays.fill(S.gunOff, true); for (Body.Gun c : p.cannons) if (c.type < 12) S.gunOff[c.type] = false;
  IdentityHashMap<Combat.Ball, int[]> st = new IdentityHashMap<>(); int[] cnt = new int[6];   // crossed&hit, crossed&nohit, notcrossed&hit, notcrossed&nohit
  in.cx = 640 + (e.x - bt.cam.cx) * bt.cam.z; in.cy = 360 + (e.y - 300 - bt.cam.cy) * bt.cam.z;
  int AM = a.length > 2 ? Integer.parseInt(a[2]) : 0; S.ammo = AM; System.out.println("ammo " + Data.AMMO_ITEMS[AM].name);
  for (int f = 0; f < 60 * 100; f++) { S.ammo = AM; in.cx = 640 + (e.x - bt.cam.cx) * bt.cam.z; in.cy = 360 + (e.y - 300 - bt.cam.cy) * bt.cam.z; in.mouse = (f % 400) < 150; bt.frame(1 / 60.0, in);
    for (Combat.Ball b : S.balls) if (b.team == p.team) { int[] s = st.computeIfAbsent(b, q -> new int[3]); if (b.torn != null) for (Object o : b.torn) if (o instanceof List) s[0] = 1; if (b.hit) s[1] = 1; if (b.splashed) s[2] = 1; } }
  int cr = 0, crHit = 0, crSea = 0, nc = 0, ncHit = 0; for (int[] s : st.values()) { if (s[0] == 1) { cr++; if (s[1] == 1) crHit++; else if (s[2] == 1) crSea++; } else { nc++; if (s[1] == 1) ncHit++; } }
  System.out.printf("balls %d: crossed a sail %d (then hit something %d, ended in the sea %d)   did not cross %d (hit %d)%n", st.size(), cr, crHit, crSea, nc, ncHit);
} }
