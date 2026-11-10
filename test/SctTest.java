import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** SctTest: a mast whose sail tint list has null / empty entries must draw (it crashed the shipyard) */
public class SctTest { public static void main(String[] a) throws Exception {
  Art.load("res/art"); Weapon.load();
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
  cp.Design d = cp.Design.parse(st); Mast m = d.masts.get(0); m.sct = new double[][] { {}, null, { 200, 10, 10 } };
  Mast k = Mast.from(new JsonReader().parse("{\"x\":0,\"y\":0,\"sct\":[null,[],[1,2,3]]}")); System.out.println("parsed sct: " + java.util.Arrays.deepToString(k.sct));
  m.sct = new double[][] { null, null, null }; Mast k2 = m.copy(); com.badlogic.gdx.utils.JsonValue unused = null;
  Batch2 b = new Batch2(); try { GfxMast.mast(b, m, 1, (x, y) -> new double[] { x, y }, 0.0, new Sails.Wind(1, 0.75), false, 0, null); GfxMast.mast(b, k2, 1, (x, y) -> new double[] { x, y }, 0.0, new Sails.Wind(1, 0.75), false, 0, null);
    m.sct = new double[][] { new double[0], null }; GfxMast.mast(b, m, 1, (x, y) -> new double[] { x, y }, 0.0, new Sails.Wind(1, 0.75), false, 0, null); System.out.println("ALL OK"); } catch (RuntimeException e) { e.printStackTrace(); System.out.println("FAILED"); System.exit(1); } } }
