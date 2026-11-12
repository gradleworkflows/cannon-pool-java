import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.lang.reflect.*; import java.nio.file.*; import java.util.*;
/** the grid lookup in Aim.touches must answer exactly like the plain scan over every block */
public class TouchGrid { 
  static boolean brute(Body b, double x, double y, double r) { double[] l = b.localOf(x, y);
    for (Body.Blk bl : b.blocks) { if (!bl.alive) continue; double[] bc = bl.bound(); double dx = l[0] - bc[0], dy = l[1] - bc[1], rr = bc[2] + r + 2; if (dx * dx + dy * dy > rr * rr) continue;
      if (Geo.pointInPolyAny(bl.pts, l[0], l[1])) return true; for (int i = 0; i < bl.pts.length; i++) if (Geo.distSeg(l[0], l[1], bl.pts[i], bl.pts[(i + 1) % bl.pts.length])[0] < r) return true; } return false; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue rj = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = rj.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState(); for (int i = 0; i < 30; i++) bt.frame(1 / 60.0, in);
    World S = World.S; Body foe = null; for (Body b : S.bodies) if (!b.player) foe = b;
    Class<?> C = Class.forName("cp.Aim"); Method fo = C.getDeclaredMethod("foeOf", Body.class), tc = null; for (Method m : C.getDeclaredMethods()) if (m.getName().equals("touches")) tc = m; fo.setAccessible(true); tc.setAccessible(true);
    Random rnd = new Random(7); int bad = 0, hits = 0, N = 200000;
    for (int round = 0; round < 3; round++) {
      if (round > 0) for (Body.Blk bl : foe.blocks) if (bl.alive && rnd.nextInt(5) == 0) bl.alive = false;
      Object f = fo.invoke(null, foe); Field ng = f.getClass().getDeclaredField("ng"); ng.setAccessible(true); ng.setInt(f, 0); for (int i = 0; i < N; i++) { double x = foe.x + (rnd.nextDouble() - 0.5) * 1000, y = foe.y + (rnd.nextDouble() - 0.5) * 500, r = 4 + rnd.nextDouble() * 30;
        boolean g = (Boolean) tc.invoke(null, f, x, y, r), bf = brute(foe, x, y, r); boolean guns = false; if (g != bf) { bad++; } if (bf) hits++; } }
    System.out.println(bad == 0 ? "GRID SAME as brute force (" + hits + " hits of " + 3 * N + ")" : "MISMATCH " + bad); } }
