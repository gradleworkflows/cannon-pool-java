import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class ShapeDump {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(1);
    for (double f : new double[] { 0, 0.004, 0.01, 0.02, 0.04, 0.08 }) {
      Sails.Shape s = Sails.mastShape(m, 1, 0, null, f); double[][] p = s.sails.get(0); double x0 = 1e9, x1 = -1e9, y1 = -1e9; for (double[] q : p) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y1 = Math.max(y1, q[1]); }
      System.out.printf("furl %.3f  sail0 x %.1f..%.1f (w %.1f) lowest y %.1f pts %d yard %s%n", f, x0, x1, x1 - x0, y1, p.length, Arrays.toString(s.yards.get(0)));
    }
  }
}
