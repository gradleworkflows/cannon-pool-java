import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import java.awt.*; import javax.imageio.ImageIO;
/** CrewSink out_prefix : the real Battle with crewed ships: the crew sleep hidden, wake when the enemy is near, climb up and stand on the top deck (game view) */
public class CrewSink {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int fails = 0; for (int f = 0; f < 300; f++) bt.frame(1.0 / 60, in);
    World S = World.S; Body p = S.player; Squad q = p.squad; ArrayList<Crew> all = new ArrayList<>(q.everyone());
    double[] bedY = new double[all.size()]; boolean[] top = new boolean[all.size()]; for (int i = 0; i < all.size(); i++) { Crew c = all.get(i); bedY[i] = p.worldOf(c.x, c.y)[1]; top[i] = c.onTop || c.climbing || c.jumping; }
    double sea = S.surfaceY(p.x); System.out.printf("crew %d, sea at %.0f, on deck %d%n", all.size(), sea, java.util.stream.IntStream.range(0, top.length).filter(i -> top[i]).count());
    Combat.sinkBody(p); double[] out = new double[all.size()]; Arrays.fill(out, -1); double t = 0; boolean shotDone = false;
    for (int f = 0; f < 60 * 16; f++) { bt.frame(1.0 / 60, in); t += 1.0 / 60; for (int i = 0; i < all.size(); i++) if (out[i] < 0 && all.get(i).inWater) out[i] = t;
      if (!shotDone && t > 4.5) { shotDone = true; CrewHp.shot(bt, args[0] + "_sink.png"); } }
    Integer[] ord = new Integer[all.size()]; for (int i = 0; i < ord.length; i++) ord[i] = i; Arrays.sort(ord, (x, y2) -> Double.compare(out[x], out[y2]));
    for (int i : ord) System.out.printf("  crew %2d  %s  bed y %.0f  out at %.1fs%n", i, top[i] ? "deck" : "bed ", bedY[i], out[i]);
    // inside sailors: the lower the bed (bigger y), the earlier it is wet
    int invs = 0; for (int i = 0; i < out.length; i++) for (int j = 0; j < out.length; j++) if (!top[i] && !top[j] && bedY[i] > bedY[j] + 25 && out[i] > out[j] + 0.3) invs++;
    double first = Double.MAX_VALUE, last = 0; for (int i = 0; i < out.length; i++) if (!top[i]) { first = Math.min(first, out[i]); last = Math.max(last, out[i]); }
    System.out.printf("bed sailors came out between %.1fs and %.1fs, order inversions %d%n", first, last, invs);
    if (invs > 0) { System.out.println("FAIL a higher bed was flooded before a lower one"); fails++; } if (last > Squad.RISE_T + 3.5) { System.out.println("FAIL someone stayed in"); fails++; }
    for (double o : out) if (o < 0) { System.out.println("FAIL a sailor never left"); fails++; break; }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
