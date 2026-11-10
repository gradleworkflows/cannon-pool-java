import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class FracTest {
  public static void main(String[] a) throws Exception {
    Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    for (int i = 0; i < r.get("ships").size; i++) {
      Design d = Design.from(r.get("ships").get(i).get("design"));
      Fracture.ON = false; Body b0 = Body.make(d, 0); Fracture.ON = true; long t0 = System.nanoTime(); Body b1 = Body.make(d, 0); double ms = (System.nanoTime() - t0) / 1e6;
      double a0 = 0, a1 = 0; for (Body.Blk k : b0.blocks) a0 += k.area; for (Body.Blk k : b1.blocks) a1 += k.area;
      Break.buildLinks(b0); Break.buildLinks(b1); int c0 = Break.hullComps(b0, Break.THIN_CUT).size(), c1 = Break.hullComps(b1, Break.THIN_CUT).size();
      long t1 = System.nanoTime(); Break.buildLinks(b1); double lms = (System.nanoTime() - t1) / 1e6;
      int bad = 0; for (Body.Blk k : b1.blocks) { for (double[] p : k.pts) if (Double.isNaN(p[0])) bad++; if (k.area < 20) bad += 0; }
      double mn = 1e9; for (Body.Blk k : b1.blocks) mn = Math.min(mn, k.area);
      System.out.printf("ship %d: blocks %d -> %d, area %.1f vs %.1f, comps %d vs %d, min shard %.1f, make %.0f ms, links %.1f ms, nan %d%n", i, b0.blocks.size(), b1.blocks.size(), a0, a1, c0, c1, mn, ms, lms, bad);
    }
  }
}
