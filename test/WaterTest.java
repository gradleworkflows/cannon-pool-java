import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
public class WaterTest {
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_water.json"))));
    Water w = new Water(); int checks = 0, fails = 0; double t = 0; int f = 0; java.util.ArrayList<JsonValue> sn = new java.util.ArrayList<>(); for (JsonValue c = r.get("snaps").child; c != null; c = c.next) sn.add(c);
    int si = 0;
    for (f = 0; f < 720; f++) {
      double dt = f % 97 < 20 ? 1.0 / 30 : 1.0 / 60; t += dt; w.t = t;
      if (si < sn.size() && sn.get(si).has("sp") && sn.get(si).get("sp").get(0).asInt() == f) { JsonValue q = sn.get(si++).get("sp"); w.splash(q.get(1).asDouble(), q.get(2).asDouble(), q.get(3).asDouble()); }
      w.step(dt, (int) Math.floor(-900 / (double) Data.COL_W), (int) Math.floor(900 / (double) Data.COL_W));
      if (f % 60 == 59) { JsonValue q = sn.get(si++); JsonValue ys = q.get("ys"); int i = 0; for (double x = -1000; x <= 1000; x += 100, i++) { checks++; double e = Math.abs(w.surfaceY(x) - ys.get(i).asDouble()); if (e > 1e-9) { fails++; if (fails < 10) System.out.println("FAIL f" + f + " x" + x + " " + w.surfaceY(x) + " vs " + ys.get(i).asDouble()); } } }
    }
    System.out.println("WaterTest: " + checks + " checks, " + fails + " failed");
  }
}
