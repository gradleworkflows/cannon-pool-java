import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** SsdT ship frames seed : the captain on the user's ship, random walking / jumping / climbing; every crossing of the hull planking without an opening is reported */
public class SsdT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(9); int frames = Integer.parseInt(a[1]);
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
    Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 3000, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in); World S = World.S; Body p = S.player; Squad sq = p.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    System.out.println("crew " + sq.crew.size() + " nodes " + sq.nav.nodes.size() + " captain at " + (int) c.x + "," + (int) c.y + " pm " + c.pm + " onTop " + c.onTop + " guns " + p.cannons.size());
    in.helm = true; for (int f = 0; f < 2; f++) bt.frame(1 / 60.0, in); in.helm = false; for (int f = 0; f < 2; f++) bt.frame(1 / 60.0, in);
    Random rn = new Random(Long.parseLong(a[2])); boolean was = c.inHull(c.x, c.y - 22); double px = c.x, py = c.y; int bad = 0, flips = 0, inside = 0;
    for (int f = 0; f < frames; f++) {
      if (f % 25 == 0) { in.walkL = in.walkR = false; int k = rn.nextInt(4); if (k == 0) in.walkL = true; else if (k == 1) in.walkR = true; in.run = rn.nextBoolean(); in.jump = rn.nextInt(3) == 0; in.up = rn.nextInt(4) == 0; in.down = rn.nextInt(4) == 0; } else in.jump = false;
      bt.frame(1 / 60.0, in); boolean now = c.inHull(c.x, c.y - 22); if (sq.showInside) inside++;
      if (now != was && c.y > sq.topY(c.x) + 8) { flips++; if (!c.wallGap(c.x, c.y - 22) && !c.wallGap(px, py - 22)) { bad++; if (bad < 10) System.out.println("WALL f" + f + " " + (int) px + "," + (int) py + " -> " + (int) c.x + "," + (int) c.y + " pm " + c.pm + " ea " + c.ea + " in " + now + " topY " + (int) sq.topY(c.x)); } }
      was = now; px = c.x; py = c.y;
    }
    System.out.println("inside frames " + inside + " flips " + flips + " bad " + bad);
  }
}
