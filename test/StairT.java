import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
public class StairT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(9); double sx = Double.parseDouble(a[1]), sy = Double.parseDouble(a[2]); int dir = Integer.parseInt(a[3]);
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
    Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 3000, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in); World S = World.S; Body p = S.player; Squad sq = p.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    in.helm = true; for (int f = 0; f < 2; f++) bt.frame(1 / 60.0, in); in.helm = false; for (int f = 0; f < 2; f++) bt.frame(1 / 60.0, in);
    int n = sq.nav.nearest(sx, sy, 40); System.out.println("start node " + n + " " + (n >= 0 ? (int) sq.nav.nodes.get(n)[0] + "," + (int) sq.nav.nodes.get(n)[1] : ""));
    c.settle(n); in.walkL = dir < 0; in.walkR = dir > 0; in.down = dir == 0; in.up = dir == 9;
    for (int f = 0; f < 420; f++) { bt.frame(1 / 60.0, in); if (f % 12 == 0 || (f >= 326 && f <= 348 && f % 2 == 0)) System.out.println("f" + f + " " + (int) c.x + "," + (int) c.y + " pn " + c.pn + " ea " + c.ea + " eb " + c.eb + " es " + String.format("%.2f", c.es) + " act " + c.sAct()); }
  }
}
