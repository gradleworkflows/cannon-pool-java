import cp.*; import cp.draw.*; import cp.app.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** two ships very close / overlapping: nothing may sink or lose its rig without damage.  CollideT [gap] [seconds] */
public class CollideT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); int pi = a.length > 2 ? Integer.parseInt(a[2]) : 0, ei = a.length > 3 ? Integer.parseInt(a[3]) : 1; JsonValue s0 = r.get("ships").get(pi), s1 = r.get("ships").get(ei);
    double gap = a.length > 0 ? Double.parseDouble(a[0]) : 100; int secs = a.length > 1 ? Integer.parseInt(a[1]) : 40;
    int[] stock = new int[10]; stock[0] = 50; Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s1.get("mirror")), gap, "A", "B");
    World S = World.S; if (System.getenv("ROUGH") != null) S.weather.rough = Double.parseDouble(System.getenv("ROUGH")); InputState in = new InputState(); in.cx = 100; in.cy = 100;
    for (int f = 0; f < secs * 60; f++) { bt.frame(1.0 / 60, in); if ((f < 400 && f % 20 == 0 && a.length > 4) || f % 300 == 0 || f == secs * 60 - 1) for (Body b : S.bodies) { if (b.debris) continue; int al = 0, mu = 0, mt = 0; for (Body.Blk k : b.blocks) if (k.alive) al++; for (Mast m : b.masts) { mt++; if (m.alive) mu++; } System.out.printf("t=%2ds team %d x=%6.0f y=%5.0f blocks %d/%d masts %d/%d hull %.2f sunk=%s water=%.0f/%.0f%n", f / 60, b.team, b.x, b.y, al, b.blocks.size(), mu, mt, Combat.hullFrac(b), b.sunk, b.water, b.wres); }
      if (System.getenv("ROUGH") != null && f % 30 == 0) for (Body b : S.bodies) if (!b.debris && b.team == 1) System.out.printf("   t=%.1f galleon y=%.0f ang=%.1f deg surface=%.0f%n", f / 60.0, b.y, Math.toDegrees(b.ang), S.surfaceY(b.x)); }
  }
}
