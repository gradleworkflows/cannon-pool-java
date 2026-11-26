import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RebuildCost [hull.json] : time of a full hull-mesh rebuild after one block changes, and the mesh size */
public class RebuildCost { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
  Design d; if (a.length > 0) { JsonValue j = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(a[0])))); d = Design.parse((j.has("design") ? j.get("design") : j).toJson(JsonWriter.OutputType.json)); } else d = Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json));
  Battle bt = new Battle(d, inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
  for (int i = 0; i < 30; i++) bt.frame(1 / 60.0, in); Body b = World.S.player; ShipView v = new ShipView(); v.updateStatic(b);
  for (int i = 0; i < 30; i++) { b.blocks.get(i % b.blocks.size()).hp *= 0.9; v.updateStatic(b); }
  long t0 = System.nanoTime(); int n = 60; for (int i = 0; i < n; i++) { b.blocks.get(i % b.blocks.size()).hp *= 0.93; v.updateStatic(b); } double ms = (System.nanoTime() - t0) / (double) n / 1e6;
  System.out.printf("blocks %d, verts %d (%d KB), rebuild %.2f ms, runs %d%n", b.blocks.size(), v.stat.n, v.stat.n * Batch2.STRIDE * 4 / 1024, ms, v.stat.runs.size());
} }
