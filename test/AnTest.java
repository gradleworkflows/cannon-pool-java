import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** float analysis of every design in ships.json, to compare with node (AnRef.js). */
public class AnTest { public static void main(String[] a) throws Exception {
  Art_stub(); Fracture.ON = false; Break.REAL_PEN = true;
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
  int i = 0; ArrayList<JsonValue> ds = new ArrayList<>(); for (JsonValue c = r.get("ships").child; c != null; c = c.next) ds.add(c.get("design")); for (JsonValue c = r.get("enemies").child; c != null; c = c.next) ds.add(c);
  for (JsonValue j : ds) { Design d = Design.from(j); Analysis.Result x = Analysis.analyze(d, true);
    long t0 = System.nanoTime(); Analysis.analyze(d, true); System.err.println("ms " + (System.nanoTime() - t0) / 1e6); System.out.printf(Locale.ROOT, "%d cost=%d mass=%.2f disp=%.2f floats=%b fully=%b tilt=%.1f free=%.1f draft=%.1f unrigged=%s sail=%.0f heel=%.1f caps=%b%n", i++, x.cost, x.mass, x.disp, x.floats, x.fully, x.tilt, x.freeboard, x.draft, x.unrigged, x.sailArea, x.heel, x.capsizesUnderSail); } }
  static void Art_stub() {} }
