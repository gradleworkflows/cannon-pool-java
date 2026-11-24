import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class TimbersTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-9 * Math.max(1, Math.abs(b)); }
  public static void main(String[] args) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_timbers.json"))));
    ok(Timbers.OAK == r.getInt("oak"), "oak"); ok(Timbers.STRUCT_MATS.size() == r.getInt("n") + Timbers.METAL_COUNT - 1, "n (the old Iron is now Wrought iron, plus cast iron, steel and copper)");
    for (JsonValue j = r.get("t").child; j != null; j = j.next) { Timbers.Timber t = Timbers.STRUCT_MATS.get(j.getInt("i")); String id = j.getString("name") + " ";
      ok((t.name.equals(j.getString("name")) || (j.getString("name").equals("Iron") && t.name.equals("Wrought iron"))) && eq(t.h, j.getDouble("h")) && eq(t.dens, j.getDouble("dens")) && eq(t.hp, j.getDouble("hp")) && eq(t.cost, j.getDouble("cost")) && eq(t.kg, j.getDouble("kg")), id + "stats");
      for (int k = 0; k < 3; k++) ok(eq(t.col[k], j.get("col").get(k).asDouble()), id + "col");
      int nfx = 0; for (JsonValue f = j.get("fx").child; f != null; f = f.next) { nfx++; ok(eq(t.fx(f.name), f.asDouble()), id + "fx " + f.name); } ok(nfx == t.fx.size(), id + "fx count"); }
    for (JsonValue j = r.get("mat").child; j != null; j = j.next) { Timbers.MatInfo m = Timbers.matOf(j.getString("mat"), j.get("w").isNull() ? -1 : j.getInt("w")); JsonValue x = j.get("r"); String id = "mat " + j.getString("mat") + "/" + j.get("w") + " ";
      ok((m.name.equals(x.getString("name")) || (x.getString("name").equals("Iron") && m.name.equals("Wrought iron"))) && eq(m.dens, x.getDouble("dens")) && eq(m.hp, x.getDouble("hp")) && eq(m.cost, x.getDouble("cost")) && m.tex == (x.get("tex").isNull() ? Integer.MIN_VALUE : x.getInt("tex")) && (m.timber != null) == x.getBoolean("tim") && eq(m.col[0], x.get("col").get(0).asDouble()), id); }
    int i = 0; for (JsonValue j = r.get("fx").child; j != null; j = j.next) { HashMap<String, Double> f = Timbers.woodFx(j.getInt("o", 0) == 1 ? "x" : "oak", j.getInt("w")); int n = 0; for (JsonValue q = j.get("r").child; q != null; q = q.next) { n++; ok(eq(Timbers.fx(f, q.name), q.asDouble()), "wfx " + q.name); } ok(n == f.size(), "wfx n"); }
    for (JsonValue j = r.get("mh").child; j != null; j = j.next) ok(eq(Timbers.mastWoodHp(j.getInt("w")), j.getDouble("r")), "mhp " + j.getInt("w"));
    for (JsonValue j = r.get("mm").child; j != null; j = j.next) ok(eq(Timbers.mastWoodMass(j.getInt("w")), j.getDouble("r")), "mm " + j.getInt("w"));
    for (JsonValue j = r.get("so").child; j != null; j = j.next) ok(Timbers.structOf(j.getInt("w")).i == j.getInt("i"), "so " + j.getInt("w"));
    System.out.println(checks + " checks, " + fails + " failed");
  }
}
