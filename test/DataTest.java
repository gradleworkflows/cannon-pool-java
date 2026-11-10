import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class DataTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { if (Double.isNaN(a) && Double.isNaN(b)) return true; return Math.abs(a - b) <= 1e-9 * Math.max(1, Math.abs(b)); }
  static double d(JsonValue v) { return v == null || v.isNull() ? Double.NaN : v.asDouble(); }
  static boolean nul(JsonValue v) { return v == null || v.isNull(); }
  public static void main(String[] args) throws Exception {
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_data.json"))));
    JsonValue cs = r.get("cannons"); ok(cs.size == 12, "cannon count " + cs.size);
    for (int i = 0; i < cs.size; i++) {
      JsonValue j = cs.get(i); Data.Cannon c = Data.CANNONS[i]; String id = j.getString("name") + ": ";
      ok(c.name.equals(j.getString("name")), id + "name");
      String[] fl = { "dr", "mass", "hp", "len", "wid", "dmg", "spd", "reload", "cost", "cal", "space", "decks", "rec", "emin", "emax", "ph", "trail", "sk" };
      double[] mine = { c.dr, c.mass, c.hp, c.len, c.wid, c.dmg, c.spd, c.reload, c.cost, c.cal, c.space, c.decks, c.rec, c.emin, c.emax, c.ph, c.trail, c.sk };
      for (int k = 0; k < fl.length; k++) ok(eq(mine[k], d(j.get(fl[k]))), id + fl[k] + " " + mine[k] + " vs " + d(j.get(fl[k])));
      boolean sideJs = nul(j.get("side")) ? true : j.getBoolean("side"); ok(sideJs == c.side, id + "side");
      ok(c.fwd == (!nul(j.get("fwd")) && j.getBoolean("fwd")), id + "fwd");
      ok(Objects.equals(c.art, nul(j.get("art")) ? null : j.getString("art")) && Objects.equals(c.art0, nul(j.get("art0")) ? null : j.getString("art0")) && Objects.equals(c.art2, nul(j.get("art2")) ? null : j.getString("art2")) && Objects.equals(c.art3, nul(j.get("art3")) ? null : j.getString("art3")) && Objects.equals(c.look, nul(j.get("look")) ? null : j.getString("look")) && Objects.equals(c.sideArt, nul(j.get("sideArt")) ? null : j.getString("sideArt")), id + "art names");
      ok(Objects.equals(c.shell == null ? null : c.shell.name, nul(j.get("shell")) ? null : j.getString("shell")) && Objects.equals(c.blastName, nul(j.get("blast")) ? null : j.getString("blast")), id + "shell/blast");
    }
    JsonValue as = r.get("ammo"); ok(as.size == Data.AMMO_ITEMS.length, "ammo count");
    for (int i = 0; i < as.size; i++) { JsonValue j = as.get(i); Data.Ammo a = Data.AMMO_ITEMS[i]; String id = j.getString("name") + ": ";
      ok(a.name.equals(j.getString("name")) && a.obj.equals(j.getString("obj")) && eq(a.spd, d(j.get("spd"))) && eq(a.dmg, d(j.get("dmg"))) && eq(a.hull, d(j.get("hull"))) && eq(a.can, d(j.get("can"))) && eq(a.reload, d(j.get("reload"))) && eq(a.mast, d(j.get("mast"))) && eq(a.rope, d(j.get("rope"))), id + "fields");
      JsonValue b = j.get("blast"); ok((a.blast == null) == nul(b) && (a.blast == null || (eq(a.blast[0], b.get("r").asDouble()) && eq(a.blast[1], b.get("dmg").asDouble()) && eq(a.blast[2], b.get("push").asDouble()))), id + "blast");
      JsonValue f = j.get("fire"); ok((a.fire == null) == nul(f) && (a.fire == null || (eq(a.fire[0], f.get("life").asDouble()) && eq(a.fire[1], f.get("frac").asDouble()) && eq(a.fire[2], f.get("spread").asDouble()) && eq(a.fire[3], f.get("every").asDouble()))), id + "fire");
      ok(eq(Data.AMMO_META[i][0], 0) == false, "meta size"); }
    JsonValue ms = r.get("mats"); for (int i = 0; i < ms.size; i++) { JsonValue j = ms.get(i); Data.Mat m = Data.MATS.get(j.getString("k")); String id = "mat " + j.getString("k") + ": ";
      ok(m != null && m.name.equals(j.getString("name")) && eq(m.dens, d(j.get("dens"))) && eq(m.hp, d(j.get("hp"))) && eq(m.cost, d(j.get("cost"))) && eq(m.col[0], j.get("col").get(0).asDouble()) && eq(m.col[2], j.get("col").get(2).asDouble()) && (nul(j.get("tex")) ? m.tex == Integer.MIN_VALUE : m.tex == j.getInt("tex")), id + "fields"); }
    ok(Data.MATS.size() == ms.size, "mat count");
    double[][] fa = { { 0, 1000, 0.7, 0, 1 }, { 0.0003, 1500, 0.5, 0, 1 }, { 0.0005, 1200, 0.3, 900, 0 }, { 0.001, 2000, 0.9, 700, 0 } };
    for (int i = 0; i < 4; i++) { double[] f = Ballistics.ballFlight(fa[i][0], fa[i][1], fa[i][2], fa[i][3], fa[i][4] == 1); JsonValue j = r.get("flight").get(i);
      JsonValue x = j == null || j.isNull() ? null : j; boolean lev = fa[i][4] == 1;
      ok((f == null) == (x == null) && (f == null || (eq(f[0], lev ? d(x.get("x")) : d(x.get("y"))) && eq(f[1], d(x.get("t"))))), "ballFlight " + i); }
    double[] rr = { 0.2, 0.432, 0.7, 0.864 }; for (int i = 0; i < 4; i++) ok(eq(Ballistics.dragK0(rr[i]), d(r.get("dk0").get(i))), "dragK0 " + rr[i]);
    JsonValue df = r.get("dfor"); for (int i = 0; i < df.size; i++) { Data.Cannon c = Data.CANNONS[i % 12]; double[] o = Ballistics.dragFor(c, i < 12 ? null : Data.AMMO_ITEMS[7]);
      ok(eq(o[0], d(df.get(i).get("k"))) && eq(o[1], d(df.get(i).get("boost"))), "dragFor " + i); }
    JsonValue sv = r.get("solve"); for (int i = 0; i < sv.size; i++) { JsonValue j = sv.get(i); double[] o = Ballistics.dragSolve(d(j.get("k")), d(j.get("vmax")), d(j.get("e0")), d(j.get("e1")), d(j.get("dx")), d(j.get("up")));
      JsonValue x = j.get("r"); boolean jn = nul(x);
      ok((o == null) == jn && (o == null || (eq(o[0], d(x.get("ang"))) && eq(o[1], d(x.get("v"))) && eq(o[2], d(x.get("t"))))), "dragSolve " + i + " (" + (o == null ? "null" : o[1]) + " vs " + (jn ? "null" : x.get("v").asDouble()) + ")"); }
    JsonValue cl = r.get("clamp"); for (int i = 0; i < cl.size; i++) { JsonValue j = cl.get(i); Data.Cannon c = Data.CANNONS[j.getInt("ci")]; double a = d(j.get("a"));
      ok(eq(Data.clampAim(a, c), d(j.get("r"))) && eq(Data.portSize(c), d(j.get("port"))) && eq(Data.bandBarrel(c, a), d(j.get("bb"))) && Data.fwdOnly(c, true) == j.get("fwd").get(0).asBoolean() && Data.fwdOnly(c, false) == j.get("fwd").get(1).asBoolean(), "clampAim/portSize/bandBarrel/fwdOnly " + i); }
    System.out.println((fails == 0 ? "ALL PASSED" : fails + " FAILED") + " (" + checks + " checks)");
    System.exit(fails == 0 ? 0 : 1);
  }
}
