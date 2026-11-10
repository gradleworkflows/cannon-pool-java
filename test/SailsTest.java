import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class SailsTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; if (fails < 40) System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-7 * Math.max(1, Math.abs(b)); }
  static boolean cmp(JsonValue j, double[] a) { if (j == null || j.isNull()) return a == null; if (a == null || j.size != a.length) return false; int i = 0; for (JsonValue c = j.child; c != null; c = c.next, i++) if (!eq(a[i], c.asDouble())) return false; return true; }
  static boolean cmp(JsonValue j, double[][] a) { if (j == null || j.isNull()) return a == null; if (a == null || j.size != a.length) return false; int i = 0; for (JsonValue c = j.child; c != null; c = c.next, i++) if (!cmp(c, a[i])) return false; return true; }
  static boolean cmpL(JsonValue j, List<double[][]> a) { if (j.size != a.size()) return false; int i = 0; for (JsonValue c = j.child; c != null; c = c.next, i++) if (!cmp(c, a.get(i))) return false; return true; }
  static boolean cmpV(JsonValue j, List<double[]> a) { if (j.size != a.size()) return false; int i = 0; for (JsonValue c = j.child; c != null; c = c.next, i++) if (!cmp(c, a.get(i))) return false; return true; }
  public static void main(String[] args) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_sails.json"))));
    for (JsonValue c = r.get("cases").child; c != null; c = c.next) {
      Mast k = Mast.from(c.get("k")); String id = "mast#" + c.getInt("mi") + "(" + k.rig + ") ";
      Sails.SailArea[] ar = Sails.sailAreas(k); JsonValue ja = c.get("areas"); ok(ja.size == ar.length, id + "area count");
      for (int i = 0; i < Math.min(ja.size, ar.length); i++) ok(eq(ar[i].a, ja.get(i).getDouble("a")) && eq(ar[i].cov, ja.get(i).getDouble("cov")), id + "area " + i);
      ok(eq(Sails.sailArea(k), c.getDouble("area")), id + "sailArea"); ok(eq(Sails.sailPowerArea(k), c.getDouble("pa")), id + "power"); ok(eq(Sails.sailWeighted(k), c.getDouble("sw")), id + "weighted");
      ok(eq(Sails.mastMass(k), c.getDouble("mass")), id + "mass " + Sails.mastMass(k) + " vs " + c.getDouble("mass")); ok(eq(Sails.mastCost(k), c.getDouble("cost")), id + "cost"); ok(eq(Sails.mastHp(k), c.getDouble("hp")), id + "hp");
      ok(cmp(c.get("tip"), Sails.mastTip(k, 1)) && cmp(c.get("tipm"), Sails.mastTip(k, -1)) && cmp(c.get("com"), Sails.mastCom(k, -1)), id + "tip/com");
      for (int i = 0; i < 3; i++) { JsonValue fj = c.get("fr").get(i); Sails.Frame fr = Sails.sailFrame(k, i, -1); if (fj.isNull()) ok(fr == null, id + "frame null " + i); else ok(fr != null && eq(fr.cx, fj.getDouble("cx")) && eq(fr.ytop, fj.getDouble("ytop")) && eq(fr.W, fj.getDouble("W")) && eq(fr.H, fj.getDouble("H")), id + "frame " + i); }
      int si = 0;
      for (JsonValue s = c.get("shapes").child; s != null; s = s.next, si++) {
        Mast m = k.copy(); m.slackS = s.get("slackS").isNull() ? null : Jx.arr(s.get("slackS")); m.phi = s.getDouble("phi"); m.sailGone = s.getBoolean("gone");
        if (!s.get("pulls").isNull()) { m.pulls = new ArrayList<>(); for (JsonValue p = s.get("pulls").child; p != null; p = p.next) m.pulls.add(Jx.arr(p)); }
        JsonValue w = s.get("w"); Sails.Wind wd = w.isNull() ? null : new Sails.Wind(w.getDouble("dir"), w.getDouble("speed"));
        Sails.Shape sh = Sails.mastShape(m, s.getDouble("f"), s.getDouble("t"), wd, s.getBoolean("furled")); JsonValue j = s.get("sh"); String id2 = id + "shape" + si + " ";
        ok(cmp(j.get("pole"), sh.pole), id2 + "pole"); ok(cmpL(j.get("sails"), sh.sails), id2 + "sails"); ok(cmpL(j.get("folds"), sh.folds), id2 + "folds"); ok(cmpV(j.get("yards"), sh.yards), id2 + "yards"); ok(cmpV(j.get("bundles"), sh.bundles), id2 + "bundles");
        ok(cmp(j.get("flag"), sh.flag), id2 + "flag"); ok(cmpL(j.get("corners"), sh.corners), id2 + "corners"); ok(cmpL(j.get("verts"), sh.verts), id2 + "verts"); ok(cmpV(j.get("rings"), sh.rings), id2 + "rings");
        JsonValue va = j.get("vertsAt"); int n = 0; for (JsonValue q = va.child; q != null; q = q.next) { n++; ok(cmp(q, sh.vertsAt.get(Integer.parseInt(q.name))), id2 + "vertsAt " + q.name); } ok(n == sh.vertsAt.size(), id2 + "vertsAt n");
      }
    }
    System.out.println(checks + " checks, " + fails + " failed");
  }
}
