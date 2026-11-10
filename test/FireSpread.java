import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** FireSpread ships.json [windDir windSpeed] : one carcass fire on the enemy; how the fire spreads over 50 s */
public class FireSpread { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; if (a.length > 2) { S.wind.dir = Double.parseDouble(a[1]); S.wind.speed = Double.parseDouble(a[2]); }
  Body.Blk start = null; double my = 0; for (Body.Blk k : e.blocks) if (k.alive) my += k.gy; my /= e.blocks.size();
  for (Body.Blk k : e.blocks) if (k.alive && (start == null || Math.abs(k.gy - my) + Math.abs(k.gx) < Math.abs(start.gy - my) + Math.abs(start.gx))) start = k;
  Combat.ignite(e, "block", start, Data.SHELL_CARCASS.fire); int total = e.blocks.size(); System.out.println("blocks " + total + " masts " + e.masts.size() + " guns " + e.cannons.size() + " wind " + S.wind.dir + " x " + S.wind.speed);
  for (int f = 0; f < 60 * 50; f++) { S.wind.dir = a.length > 2 ? Double.parseDouble(a[1]) : S.wind.dir; bt.frame(1 / 60.0, in);
    if (f % 600 == 599) { int bl = 0, ms = 0, gn = 0, ch = 0, dead = 0; for (Body.Fire x : e.fires) { if (x.kind.equals("block")) bl++; else if (x.kind.equals("mast")) ms++; else gn++; } for (Body.Blk k : e.blocks) { if (k.charred) ch++; if (!k.alive) dead++; }
      System.out.println("t=" + (f + 1) / 60 + "s fires: blocks " + bl + " masts " + ms + " guns " + gn + "   charred " + ch + " destroyed " + dead + " / " + total); } }
} }
