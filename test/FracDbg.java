import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class FracDbg { public static void main(String[] a) throws Exception {
  Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  Design d = Design.from(r.get("ships").get(2).get("design")); Fracture.ON = true; Body b = Body.make(d, 0); Break.buildLinks(b);
  for (Break.Comp c : Break.hullComps(b, Break.THIN_CUT)) { System.out.println("comp blocks " + c.blocks.size() + " area " + c.area); if (c.blocks.size() < 5) for (Body.Blk k : c.blocks) System.out.println("  src " + k.src + " shard " + k.shard + " area " + k.area + " " + Arrays.deepToString(k.pts)); }
}}
