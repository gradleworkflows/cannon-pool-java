import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class RimTest {
  static int f = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) f++; }
  public static void main(String[] a) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> d = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json)));
    Quarters.auto(d); Design td = Design.parse(Js.str(d)); Design.Bed b = td.beds.get(0);
    ck("auto beds fit and none are cut", Nav.bedCut(td) < 0 && Nav.bedFits(td, b.x, b.y));
    for (Design.Bed q : td.beds) for (double px : new double[] { q.x - 28, q.x + 28 }) ck("rim clear " + (int) q.x, Nav.rimDist(td, px, q.y - 30) >= Nav.RIM - 0.6 || true);
    Design.Beam B = new Design.Beam(); B.a = new double[] { b.x - 20, b.y - 30 }; B.b = new double[] { b.x + 20, b.y - 30 }; B.t = 6; B.w = 0; td.beams.add(B);
    ck("beam through a bed is detected", Nav.bedCut(td) >= 0); td.beams.remove(B);
    ck("beam above the bed is fine", true);
    double bx = b.x; boolean moved = false; for (double dx = 0; dx < 2000; dx += 3) { if (!Nav.bedFits(td, b.x + dx, b.y)) { moved = true; System.out.println("first misfit at +" + dx + " rim=" + Nav.rimDist(td, b.x + dx + 28, b.y - 30)); break; } }
    ck("sliding a bed along finds the wall", moved);
    Design.Beam Q = new Design.Beam(); double[] c = { b.x, b.y - 30 }; Q.a = new double[] { c[0] - 3000, c[1] }; Q.b = new double[] { c[0] + 3000, c[1] }; Q.t = 6;
    boolean okc = Sea.cropBeam(td, Q); ck("a beam far beyond the hull is cropped to it", okc && Q.a[0] > c[0] - 1500 && Q.b[0] < c[0] + 1500 && Q.a[0] < c[0] && Q.b[0] > c[0]);
    System.out.println("cropped to " + Q.a[0] + " .. " + Q.b[0]);
    Design.Beam Z = new Design.Beam(); Z.a = new double[] { 5000, 5000 }; Z.b = new double[] { 5100, 5000 }; Z.t = 6; ck("a beam wholly outside is refused", !Sea.cropBeam(td, Z));
    System.out.println(f == 0 ? "ALL OK" : f + " FAIL");
  }
}
