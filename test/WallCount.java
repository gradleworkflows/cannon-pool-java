import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
public class WallCount { public static void main(String[] a) throws Exception {
  JsonValue j = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.orig.json")))).get("design");
  Design d = Design.from(j); int f=0,b=0,s=0;
  for (Design.Furn k : d.furn) { Furniture.Type t = Furniture.of(k.t); if (t==null||t.hang) continue; if (!d.inFree(k.x - t.w*0.4, k.y-3) || !d.inFree(k.x + t.w*0.4, k.y-3)) f++; }
  for (Design.Bed k : d.beds) if (!d.inFree(k.x, k.y-3)) b++;
  for (Design.Stair k : d.stairs) if (!d.inFree(k.x0, k.y0-2) || !d.inFree(k.x1, k.y1-2)) s++;
  int fixed=0; for (Design.Furn k : d.furn) { Furniture.Type t = Furniture.of(k.t); if (t==null||t.hang) continue; if (d.inFree(k.x - t.w*0.4, k.y-3) && d.inFree(k.x + t.w*0.4, k.y-3)) continue; double sy = Nav.surfaceNear(d, k.x, k.y-40, 70); if (!Double.isNaN(sy) && sy < k.y && d.inFree(k.x - t.w*0.4, sy-3) && d.inFree(k.x + t.w*0.4, sy-3)) fixed++; }
  System.out.println("fixable by lifting: " + fixed); System.out.println("furn " + d.furn.size() + " inside wall " + f + "; beds " + d.beds.size() + " -> " + b + "; stairs " + d.stairs.size() + " -> " + s); } }
