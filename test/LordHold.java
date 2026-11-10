import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class LordHold { public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
  Forge.importText(new String(Files.readAllBytes(Paths.get(a[1])))); System.out.println("forge guns " + Forge.GUNS.size() + " slot " + Forge.GUNS.get(0).slot);
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 1000, "A", "B"); InputState in = new InputState(); in.cx = 900; in.cy = 300; for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player; Arrays.fill(S.inv, 500); int n12 = 0; Body.Gun h = null; for (Body.Gun c : p.cannons) if (c.type == 12) { n12++; h = c; }
  System.out.println("guns " + p.cannons.size() + " of type 12: " + n12);
  if (h == null) return; System.out.printf("heavy gun alive %s cd %.1f band %d%n", h.alive, h.cd, h.band);
  in.mouse = true; for (int f = 0; f < 60 * 120; f++) { bt.frame(1 / 60.0, in); if (f % 1200 == 0) { int rdy = 0; for (Body.Gun c : p.cannons) if (c.alive && c.cd <= 0) rdy++; int arm = 0, off = 0, rd2 = 0; for (Body.Gun c : p.cannons) { if (c.alive && !S.gunOff[c.type]) { arm++; if (c.cd <= 0) rd2++; } if (S.gunOff[c.type]) off++; } System.out.printf("armed %d armedReady %d gunsOffTypes %d ammo %d inv0 %d%n", arm, rd2, off, S.ammo, S.inv[S.ammo]); System.out.printf("t=%3ds charge %.2f chargeT %.1f wait %s ready %d heavy: alive %s cd %.1f%n", f / 60, S.charge, S.chargeT, S.waitReload, rdy, h.alive, h.cd); } if (!in.mouse) break; if (S.charge >= 1) { in.mouse = false; bt.frame(1 / 60.0, in); System.out.printf("fired at t=%.1fs: heavy cd %.1f alive %s%n", f / 60.0, h.cd, h.alive); in.mouse = true; } }
} }
