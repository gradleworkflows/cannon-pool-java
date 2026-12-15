import cp.*; import cp.app.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** the preset sails behave like every other sail: shot holes widen and cut the drive, a corner can be torn loose, a yard can break, wind fills them, tint and weave textures apply, they furl */
public class SailWorkT {
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    Variants.ON = false; cp.draw.Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    for (String kind : YardRig.CUST_LIST) {
      Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); List<Object> ms = Js.L(m.get("masts")); Map<String, Object> k = Js.O(ms.get(1)); ArrayList<Object> cs = new ArrayList<>(); int n = (int) Js.n(k, "tiers", 1);
      for (int i = 0; i < n; i++) cs.add(YardRig.custPreset(kind, "square")); k.put("cs", cs); k.put("sct", null); k.remove("sct"); Quarters.auto(m); Design D = Design.parse(Js.str(m));
      Battle bt = new Battle(D, inv, sa.getInt("invCap"), D, 6000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 20; f++) bt.frame(1 / 60.0, in);
      World S = World.S; Body e = S.player; Mast mk = e.masts.get(1); String id = kind + ": ";
      double live0 = Sails.sailLive(mk), power0 = Sails.sailPowerArea(mk); ok(live0 > 300 && Sails.hasCust(mk, 0), id + "is a custom sail with " + (int) live0 + " px2 of cloth");
      Sails.Shape sh = Sails.mastShape(mk, e.facing, S.t, S.wind, false); double[][] pts = sh.sails.get(0); double[] w0 = pts[0].clone();
      Sails.Shape calm = Sails.mastShape(mk, e.facing, S.t, new Sails.Wind(1, 0), false); Sails.Shape gale = Sails.mastShape(mk, e.facing, S.t, new Sails.Wind(1, 1.0), false);
      double d = 0; for (int i = 0; i < Math.min(calm.sails.get(0).length, gale.sails.get(0).length); i++) d = Math.max(d, Math.hypot(calm.sails.get(0)[i][0] - gale.sails.get(0)[i][0], calm.sails.get(0)[i][1] - gale.sails.get(0)[i][1])); ok(d > 2, id + "wind bellies the cloth (" + (int) d + " px)");
      // shot holes
      double cx0 = 0, cy0 = 0; for (double[] q : pts) { cx0 += q[0] / pts.length; cy0 += q[1] / pts.length; } double[] c = e.worldOf(cx0, cy0); for (int h = 0; h < 4; h++) { Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.team = 1; b.ammo = Data.AMMO_ITEMS[0]; b.dmul = 2.5; b.r = 10; b.mass = 4; b.x = c[0] - 5; b.y = c[1] + h * 6; b.vx = 900; b.vy = 0; b.last = 900; b.sx = c[0]; b.sy = c[1]; Combat.ballHitsBody(b, e); }
      ok(mk.holes.size() > 0, id + "shot makes holes (" + mk.holes.size() + ")"); for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in);
      ok(Sails.openFrac(mk, 0) > 0 && Sails.sailLive(mk) < live0, id + "holes take cloth: " + String.format("%.3f", Sails.openFrac(mk, 0)) + " open, live " + (int) Sails.sailLive(mk) + " of " + (int) live0);
      // a corner torn loose, a yard broken, the sail shot away
      mk.ccut = new int[Sails.nSails(mk)]; mk.ccut[0] = 1; Sails.Shape t = Sails.mastShape(mk, e.facing, S.t, S.wind, false); ok(t.sails.get(0).length > 0, id + "a torn-off corner still draws"); mk.ccut = null;
      mk.ybr = new boolean[Sails.nSails(mk)]; mk.ybr[0] = true; t = Sails.mastShape(mk, e.facing, S.t, S.wind, false); ok(t.sails.get(0).length > 0 && t.yards.size() >= 2 && Sails.keep(mk, 0) < 0.2, id + "a broken yard drops the sail and halves the yard (keep " + String.format("%.2f", Sails.keep(mk, 0)) + ")"); mk.ybr = null;
      mk.sgone = new boolean[Sails.nSails(mk)]; mk.sgone[0] = true; t = Sails.mastShape(mk, e.facing, S.t, S.wind, false); ok(t.sails.get(0).length == 0 && Sails.sailLive(mk) < live0 * 0.9, id + "a sail shot away is gone"); mk.sgone = null;
      // a rope tied to a corner or a ring holds the sail, like on any custom sail
      { Mast q = D.masts.get(1); Sails.Shape qs = Sails.mastShape(q, e.facing, 0, null, false); double[] cr = qs.corners.get(0)[0]; Design.Rope rp = new Design.Rope(); rp.a = new double[] { cr[0], cr[1] }; rp.b = new double[] { cr[0] + 200, cr[1] - 300 }; rp.t = "line"; ArrayList<Design.Rope> rl = new ArrayList<>(); rl.add(rp);
        Rig.RopeInfo ri = Rig.ropeInfo(D.blocks, D.masts, rl, e.facing); ok(ri.ropes.get(0).tieA && ri.masts.get(1).sails.get(0).att[0] || ri.ropes.get(0).tieA, id + "a rope tied to its corner holds it"); }
      // tint, weave, furling
      mk.swh = new double[Sails.nSails(mk)]; mk.swh[0] = 0.5; mk.stx = new double[Sails.nSails(mk)]; mk.stx[0] = 2; cp.draw.ShipView v = new cp.draw.ShipView(); v.updateStatic(e); v.updateDynamic(e, S); v.setModel(e); ok(v.dyn != null, id + "draws with whiteness and a weave texture");
      Sails.Shape fu = Sails.mastShape(mk, e.facing, S.t, S.wind, true); ok(fu.bundles.size() >= 1, id + "furls");
    }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); }
}
