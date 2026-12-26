import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class LatDump {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(2); System.out.println("mast " + m.x + "," + m.y + " h " + m.h + " rig " + m.rig);
    for (double f : new double[] { 0, 0.3, 0.7, 1 }) { Sails.Shape s = Sails.mastShape(m, 1, 0, null, f);
      System.out.println("furl " + f + " yards " + s.yards.size() + " bundles " + s.bundles.size()); for (double[] y : s.yards) System.out.println(" yard " + Arrays.toString(y)); for (double[] b : s.bundles) System.out.println(" bundle " + Arrays.toString(b));
      for (double[][] p : s.sails) { double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (double[] q : p) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); } System.out.printf(" sail x %.1f..%.1f y %.1f..%.1f%n", x0, x1, y0, y1); } }
  }
}
