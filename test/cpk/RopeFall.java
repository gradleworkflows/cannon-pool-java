package cp;
import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a loose rope tied to a plank: when the plank breaks away the rope falls instead of hanging in the air */
public class RopeFall {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design d0 = Design.from(sa.get("design")); Battle bt = new Battle(d0, inv, sa.getInt("invCap"), d0, 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; Body.Blk host = null; for (Body.Blk b : p.blocks) if (b.alive && (host == null || p.worldOf(b.gx, b.gy)[1] < p.worldOf(host.gx, host.gy)[1])) host = b;   // the highest plank, well above the water
    World.Dangle dg = new World.Dangle(); dg.n = 6; dg.x = new double[6]; dg.y = new double[6]; dg.px = new double[6]; dg.py = new double[6]; dg.seg = 10; dg.len = 50; dg.th = 3;
    World.Anchor an = new World.Anchor(); an.body = p; an.host = host; an.lx = host.gx; an.ly = host.gy; dg.a0 = an;
    double[] w = p.worldOf(an.lx, an.ly); for (int i = 0; i < 6; i++) { dg.x[i] = w[0]; dg.y[i] = w[1] + i * 10; dg.px[i] = dg.x[i]; dg.py[i] = dg.y[i]; } S.dang.add(dg);
    for (int f = 0; f < 30; f++) Combat.updateDangles(1 / 60.0);
    System.out.println(dg.a0 != null ? "ok   while the plank stands the rope stays tied" : "FAIL let go too early");
    double top0 = dg.y[0]; host.alive = false;
    for (int f = 0; f < 90; f++) Combat.updateDangles(1 / 60.0);
    boolean fell = dg.a0 == null && dg.y[0] > top0 + 20;
    System.out.printf("anchor %s, top of the rope moved %.0f px down%n", dg.a0 == null ? "released" : "still tied", dg.y[0] - top0);
    System.out.println(fell ? "ok   the rope fell when its plank broke" : "FAIL the rope hangs in the air");
    // a loose rope that lands on the water sinks (tarred rope does not float)
    World.Dangle fr = new World.Dangle(); fr.n = 6; fr.x = new double[6]; fr.y = new double[6]; fr.px = new double[6]; fr.py = new double[6]; fr.seg = 10; fr.len = 50; fr.th = 3; fr.life = 40;
    double sx = p.x + 400, sy = S.surfaceY(sx); for (int i = 0; i < 6; i++) { fr.x[i] = sx + i * 10; fr.y[i] = sy - 5; fr.px[i] = fr.x[i]; fr.py[i] = fr.y[i]; } S.dang.add(fr);
    for (int f = 0; f < 240; f++) Combat.updateDangles(1 / 60.0);
    double depth = fr.y[0] - S.surfaceY(fr.x[0]); System.out.printf("after 4 s the loose rope lies %.0f px under the surface%n", depth);
    System.out.println(depth > 25 || !S.dang.contains(fr) ? "ok   a loose rope sinks" : "FAIL the rope floats");
  }
}
