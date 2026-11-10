package cp;
import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** FireCrew ships.json [inRoom 0|1] : a carcass fire on the player's ship; the crew deal with it (chop / wet sand), stamina and sand stock every 4 s */
public class FireCrew { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player; Squad sq = p.squad; boolean room = a.length > 1 && a[1].equals("1"); S.vsEnemy.fires.clear(); S.vsEnemy.cannons.clear();
  Body.Blk start = null; for (Body.Blk k : p.blocks) if (k.alive && Math.abs(k.gx) < 120 && (start == null || k.gy < start.gy)) start = k;
  if (room) { Design.Room rr = new Design.Room(); rr.type = "galley"; rr.pts = new double[][] { { start.gx - 40, start.gy - 40 }, { start.gx + 40, start.gy - 40 }, { start.gx + 40, start.gy + 40 }, { start.gx - 40, start.gy + 40 } }; rr.box(); p.idz.rooms.add(rr); }
  System.out.println("crew " + sq.crew.size() + " awake " + sq.awake() + " watch " + sq.crew.stream().filter(c -> c.watch).count() + " sand " + Roster.R.metalOf("sand") + " block " + start.gx + "," + start.gy + " hp " + start.maxHp + " inRoom " + sq.inRoom(start) + " node " + sq.fireNode(start));
  if (room) sq.alarm(true);
  Combat.ignite(p, "block", start, Data.SHELL_CARCASS.fire); int total = p.blocks.size();
  for (int f = 0; f < 60 * 60; f++) { bt.frame(1 / 60.0, in);
    if (f % 240 == 239) { int fire = 0; double minS = 1; for (Crew c : sq.crew) { if (c.mode == Crew.M_FIRE) fire++; minS = Math.min(minS, c.stam); } int dead = 0, live = 0; for (Body.Blk k : p.blocks) { if (!k.alive) dead++; else live++; }
      System.out.println("t=" + (f + 1) / 60 + "s crew on fire duty " + fire + "  min stamina " + String.format("%.2f", minS) + "  fires " + p.fires.size() + "  blocks alive " + live + " dead " + dead + " (started " + total + ") chops " + Crew.chops + " sand " + Crew.sandThrows + "  sand " + Roster.R.metalOf("sand")); } }
} }
