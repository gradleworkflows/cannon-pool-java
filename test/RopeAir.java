import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RopeAir [file.json] : hull-tied rope ends that are not on their host planking (they would hang in the air), per ship */
public class RopeAir {
  static void rep(String name, Design d) {
    Body b = Body.make(d, 0); int h = 0, far = 0, nul = 0; double worst = 0;
    for (Body.RopeRt r : b.ropes) for (Body.End e : new Body.End[] { r.ea, r.eb }) { if (e == null || !e.h) continue; h++; Body.Blk k = Body.hostBlock(b.blocks, e.x, e.y); if (k == null) { nul++; continue; } if (!Geo.ptNearPoly(k.pts, e.x, e.y, 16)) { far++; double[] c = Geo.polyCentroid(k.pts); worst = Math.max(worst, 1); } }
    System.out.println(name + ": " + b.ropes.size() + " ropes, " + h + " hull ends, " + far + " not on their planking, " + nul + " without a host");
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    for (int h = 0; h < r.get("ships").size; h++) rep("hull " + h, Design.from(r.get("ships").get(h).get("design")));
    for (String f : a) { JsonValue j = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(f)))); rep(f, Design.from(j.has("design") ? j.get("design") : j)); }
  }
}
