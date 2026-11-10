package cp;
import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** KegTest ships.json : a crewman fetches a powder keg from the grand magazine and throws it over the bow; the mine floats and blows up an enemy hull */
public class KegTest {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0)); int[] inv = A.inv.clone(); inv[3] = 5; Design d0 = A.design;
    boolean hasMag = false; for (Design.Batt b : d0.batts) if ("magazine".equals(b.kind)) hasMag = true;
    if (!hasMag) { double x0 = 1e9, x1 = -1e9, y1 = -1e9; for (Block bl : d0.blocks) for (double[] q : bl.pts) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y1 = Math.max(y1, q[1]); } double cx = (x0 + x1) / 2; Design.Batt b = new Design.Batt(); b.x0 = cx - 40; b.x1 = cx + 40; b.y1 = y1 - 8; b.y0 = y1 - 60; b.kind = "magazine"; d0.batts.add(b); }
    Battle bt = new Battle(d0, inv, A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
    World S = World.S; S.vsEnemy.cannons.clear(); Body p = S.player; Squad sq = p.squad; sq.alarm(true); for (int f = 0; f < 60 * 45; f++) bt.frame(1 / 60.0, in);
    int before = S.inv[3]; int dir = p.facing; String why = sq.orderKeg(dir); System.out.println("order keg toward the bow (dir " + dir + "): " + (why == null ? "taken" : why));
    { int[] md = new int[12]; for (Crew c : sq.crew) md[c.mode]++; System.out.println("  modes " + Arrays.toString(md) + " foe " + (sq.foe != null) + " mag " + sq.magazineNode() + " rail " + sq.railNode(dir, sq.magazineNode()) + " comps " + (sq.magazineNode() >= 0 ? sq.comp[sq.magazineNode()] : -9) + "/" + (sq.railNode(dir, sq.magazineNode()) >= 0 ? sq.comp[sq.railNode(dir, sq.magazineNode())] : -9)); }
    int seen = 0; for (int f = 0; f < 60 * 70 && Crew.kegsThrown == 0; f++) { bt.frame(1 / 60.0, in); if (f % 600 == 0) System.out.println("  t=" + f / 60 + "s keg crew " + sq.crew.stream().filter(c -> c.mode == Crew.M_KEG).count() + " queue " + sq.kegQ.size()); }
    System.out.println("kegs thrown " + Crew.kegsThrown + ", stock " + before + " -> " + S.inv[3] + ", mines afloat " + S.mines.size());
    System.out.println(Crew.kegsThrown == 1 && S.inv[3] == before - 1 && S.mines.size() == 1 ? "ok   a crewman fetched a keg from the magazine and threw it over the bow" : "FAIL keg job");
    // the mine goes off on an enemy hull
    Body e = null; for (Body b : S.bodies) if (b.team != p.team && !b.debris) e = b; if (e == null) { System.out.println("no enemy body"); return; }
    World.Mine m = S.mines.get(0); Body.Blk tb = null; for (Body.Blk bl : e.blocks) if (bl.alive && (tb == null || Math.abs(e.worldOf(bl.gx, bl.gy)[1] - S.surfaceY(e.worldOf(bl.gx, bl.gy)[0])) < Math.abs(e.worldOf(tb.gx, tb.gy)[1] - S.surfaceY(e.worldOf(tb.gx, tb.gy)[0])))) tb = bl;   double[] gp = e.worldOf(tb.gx, tb.gy);   // a plank at the waterline double[] gp = e.worldOf(tb.gx, tb.gy);
    double hp0 = 0; for (Body.Blk bl : e.blocks) hp0 += bl.hp; m.x = gp[0]; m.y = gp[1]; m.floating = true; Combat.updateMines(0.016);
    double hp1 = 0; for (Body.Blk bl : e.blocks) hp1 += bl.hp;
    System.out.printf("enemy hull hp %.0f -> %.0f, mines left %d%n", hp0, hp1, S.mines.size());
    System.out.println(S.mines.isEmpty() && hp1 < hp0 ? "ok   the mine blew up on the enemy hull" : "FAIL no explosion");
  }
}
