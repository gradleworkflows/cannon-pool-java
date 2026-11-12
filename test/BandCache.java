import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the band-piece cache must give the same hull mesh as a fresh build, also after damage */
public class BandCache { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  for (int i = 0; i < 30; i++) bt.frame(1 / 60.0, in); World S = World.S; Body b = S.player; ShipView cached = new ShipView(); cached.updateStatic(b);
  int bad = 0; Random rnd = new Random(3);
  for (int round = 0; round < 12; round++) {
    int killed = 0; for (Body.Blk bl : b.blocks) if (bl.alive && rnd.nextInt(14) == 0) { bl.hp *= 0.4; if (rnd.nextInt(3) == 0) { bl.alive = false; killed++; } } b.silVer++;
    cached.updateStatic(b); ShipView fresh = new ShipView(); fresh.updateStatic(b);
    boolean same = cached.stat.n == fresh.stat.n; if (same) for (int i = 0; i < fresh.stat.n * Batch2.STRIDE; i++) if (cached.stat.v[i] != fresh.stat.v[i]) { same = false; break; }
    if (!same) { bad++; System.out.println("DIFF round " + round + " verts " + cached.stat.n + " vs " + fresh.stat.n); }
  }
  long t0 = System.nanoTime(); for (int i = 0; i < 20; i++) { b.silVer++; cached.updateStatic(b); } double c = (System.nanoTime() - t0) / 20 / 1e6;
  t0 = System.nanoTime(); for (int i = 0; i < 20; i++) { b.silVer++; new ShipView().updateStatic(b); } double f = (System.nanoTime() - t0) / 20 / 1e6;
  System.out.printf("%s: cached rebuild %.2f ms, fresh %.2f ms%n", bad == 0 ? "SAME MESH" : "MESH DIFFERS", c, f); } }
