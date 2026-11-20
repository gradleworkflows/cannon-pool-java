import cp.*; import cp.draw.*; import java.util.*;
/** StageDump out.json : the Mallet crane's static parts and the hook/trolley/shell paths over A, for tools/stage/make_mallet_scene.py */
public class StageDump {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Data.Cannon t9 = Data.CANNONS[9]; GfxShip.CRANE = 0; Batch2 b = new Batch2();
    GfxShip.cannon(b, 0, 0, -48, 9, 0, (x, y) -> new double[] { x, y }, 1, 0, -1, null);        // sets the crane's target variables (Carriage.TX ...) as the game does
    double L = t9.len, D = t9.wid; Set<String> skip = new HashSet<>(Arrays.asList("rope", "hook", "sling", "block", "fall", "trolley"));
    StringBuilder sb = new StringBuilder("{\"L\":" + L + ",\"D\":" + D + ",\"BR\":" + Carriage.BR + ",\"ph\":" + t9.ph() + ",\"TX\":" + Carriage.TX + ",\"TY\":" + Carriage.TY + ",\"BX\":" + Carriage.BX + ",\"BY\":" + Carriage.BY + ",");
    double[] bl = Combat.BALL_LOOK.get("BallMallet"); sb.append("\"ballk\":" + (Carriage.BR / bl[1] * bl[0]) + ",\"shapes\":" + Carriage.dumpJson("crane_mallet", L, D, 0, skip) + ",\"path\":[");
    for (int i = 0; i <= 50; i++) { double A = i / 50.0; double[] p = Carriage.anchorA("crane_mallet", "trolleyp", L, D, A), h = Carriage.anchorA("crane_mallet", "hookp", L, D, A), s = Carriage.anchorA("crane_mallet", "shell", L, D, A), v = Carriage.anchorA("crane_mallet", "shellvis", L, D, A);
      if (i > 0) sb.append(','); sb.append(String.format(java.util.Locale.ROOT, "{\"A\":%.2f,\"tx\":%.2f,\"ty\":%.2f,\"hx\":%.2f,\"hy\":%.2f,\"sx\":%.2f,\"sy\":%.2f,\"vis\":%.2f}", A, p[0], p[1], h[0], h[1], s[0], s[1], v[0])); }
    sb.append("],\"fixed\":{"); String[] nm = { "pivot", "apex", "post", "lanyardhand", "luffhand", "winch" }; for (int i = 0; i < nm.length; i++) { double[] q = Carriage.anchorA("crane_mallet", nm[i], L, D, 0); if (i > 0) sb.append(','); sb.append(String.format(java.util.Locale.ROOT, "\"%s\":[%.2f,%.2f]", nm[i], q[0], q[1])); } sb.append("}}"); java.nio.file.Files.write(java.nio.file.Paths.get(a[0]), sb.toString().getBytes()); System.out.println("ok " + sb.length());
  }
}
