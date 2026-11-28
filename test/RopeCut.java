import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a rope whose hull end is carved away must let go (it used to hang in the air). RopeCut */
public class RopeCut {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0), s1 = r.get("ships").get(1);
    int[] stock = new int[10]; stock[0] = 50; Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s1.get("mirror")), 1000, "A", "B");
    Body p = World.S.player; Combat.checkRopes(p); int alive0 = 0; for (Body.RopeRt q : p.ropes) if (q.alive) alive0++;
    Body.RopeRt tgt = null; Body.End te = null; for (Body.RopeRt q : p.ropes) if (q.alive && !"rat".equals(q.t)) for (Body.End e : new Body.End[] { q.ea, q.eb }) if (tgt == null && e != null && e.h) { tgt = q; te = e; }
    must(tgt != null, "a hull-tied rope exists"); double[] w = p.worldOf(te.x, te.y);
    ArrayList<double[][]> shp = new ArrayList<>(); int k = 10; double[][] c = new double[k][]; for (int i = 0; i < k; i++) c[i] = new double[] { w[0] + 40 * Math.cos(i * 6.2832 / k), w[1] + 40 * Math.sin(i * 6.2832 / k) }; shp.add(c);
    Break.carveHull(p, shp, 0); Combat.checkRopes(p);
    must(!tgt.alive, "the rope let go when its end was carved away");
    int alive1 = 0; for (Body.RopeRt q : p.ropes) if (q.alive) alive1++; must(alive1 >= alive0 - 12, "ropes elsewhere stay tied (" + alive0 + " -> " + alive1 + ")");
    System.out.println("ALL OK");
  }
}
