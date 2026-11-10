import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class StructTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; if (fails < 40) System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b)); }
  static double d(JsonValue v) { return v == null || v.isNull() ? Double.NaN : v.asDouble(); }
  static boolean eqj(double a, JsonValue v) { return v == null || v.isNull() ? Double.isNaN(a) || Double.isInfinite(a) : eq(a, v.asDouble()); }
  public static void main(String[] args) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_struct.json"))));
    JsonValue des = r.get("designs"), res = r.get("res");
    for (int vi = 0; vi < des.size; vi++) {
      Design dz = Design.from(des.get(vi)); JsonValue R = res.get(vi); String id = "v" + vi + " ";
      double[] st = Interior.interiorStats(dz); ok(eq(st[0], R.get("stats").getDouble("mass")) && eq(st[1], R.get("stats").getDouble("cost")), id + "stats");
      JsonValue sup = R.get("sup"); ok(sup.size == dz.mounts.size(), id + "mounts");
      for (int i = 0; i < sup.size; i++) {
        Struct.Support s = Struct.gunSupport(dz, i); JsonValue j = sup.get(i); String id2 = id + "gun" + i + " ";
        ok(s.kind.equals(j.getString("kind")) && s.deck == j.getInt("deck"), id2 + "kind " + s.kind + "/" + j.getString("kind") + " deck " + s.deck + "/" + j.getInt("deck"));
        ok(eq(s.ratio, j.getDouble("ratio")) && eq(s.staticRatio, j.getDouble("staticRatio")) && eq(s.cap, j.getDouble("cap")) && eq(s.weight, j.getDouble("weight")) && eq(s.recoil, j.getDouble("recoil")), id2 + "ratio " + s.ratio + " vs " + j.getDouble("ratio"));
        JsonValue w = j.get("weak"); ok((s.weak == null) == w.isNull(), id2 + "weak null");
        if (s.weak != null && !w.isNull()) ok(s.weak.k.equals(w.getString("k")) && s.weak.i == w.getInt("i") && s.weak.mem == w.getInt("mem") && s.weak.gun == w.getInt("gun"), id2 + "weak " + s.weak.k + "," + s.weak.i + "," + s.weak.mem + " vs " + w);
      }
      for (JsonValue j = R.get("shot").child; j != null; j = j.next) {
        Struct.Shot t = Struct.gunShot(dz, j.getInt("i"), j.getDouble("a")); ok(t.kind.equals(j.getString("kind")) && eq(t.ratio, j.getDouble("ratio")), id + "shot " + j.getInt("i") + " " + t.ratio + " vs " + j.getDouble("ratio"));
        JsonValue w = j.get("weak"); ok((t.weak == null) == w.isNull() && (t.weak == null || (t.weak.k.equals(w.getString("k")) && t.weak.i == w.getInt("i") && t.weak.mem == w.getInt("mem"))), id + "shot weak");
      }
      for (JsonValue j = R.get("probe").child; j != null; j = j.next) { double c = Struct.structProbeCap(dz, j.getDouble("x"), j.getDouble("y"), 1); ok(eq(c, j.getDouble("cap")), id + "probe " + c + " vs " + j.getDouble("cap")); }
      double[] xs = { -400, -200, 0, 150, 300, 500 }; for (int k = 0; k < xs.length; k++) {
        double[] c = Interior.hullColumn(dz, xs[k]); JsonValue cj = R.get("cols").get(k); ok(c == null ? cj.isNull() : (!cj.isNull() && eq(c[0], cj.get(0).asDouble()) && eq(c[1], cj.get(1).asDouble())), id + "col " + xs[k]);
        ok(eq(Interior.hullCapAt(dz, xs[k], 380), R.get("caps").get(k).get(0).asDouble()) && eq(Interior.floorCap(dz, xs[k]), R.get("caps").get(k).get(1).asDouble()), id + "caps " + xs[k]);
        double[] tp = Interior.topAt(dz, xs[k]); JsonValue tj = R.get("tops").get(k); ok(tp == null ? tj.isNull() : (!tj.isNull() && eq(tp[0], tj.getDouble("y")) && (int) tp[1] == tj.getInt("block")), id + "top " + xs[k]);
      }
      double[] ys = { 300, 400, 500 }; for (int k = 0; k < 3; k++) { double[] sp = Interior.hullSpanAtY(dz.blocks, ys[k]); JsonValue sj = R.get("spans").get(k); ok(sp == null ? sj.isNull() : (!sj.isNull() && eq(sp[0], sj.get(0).asDouble()) && eq(sp[1], sj.get(1).asDouble())), id + "span"); }
    }
    // idzRun path: geometry changes between calls must rebuild
    Design z = Design.from(r.get("idzBase")); z.idzRun = true; JsonValue idz = r.get("idz");
    for (int k = 0; k < 3; k++) { if (k == 1) z.beams.remove(2); if (k == 2) z.decks.get(0).x1 -= 30; JsonValue row = idz.get(k);
      for (int i = 0; i < z.mounts.size(); i++) { Struct.Support s = Struct.gunSupport(z, i); ok(eq(s.ratio, row.get(i).get(0).asDouble()) && s.kind.equals(row.get(i).get(1).asString()), "idz" + k + " gun" + i + " " + s.ratio + " vs " + row.get(i).get(0).asDouble()); } }
    System.out.println(checks + " checks, " + fails + " failed");
  }
}
