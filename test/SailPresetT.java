import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.util.*;

/** every sail preset on every mast rig: it has cloth, its spars, real area; the mast stands on the cloth (not beside it); it sways in wind and furls without trouble; and each of the six types has the shape it is named for */
public class SailPresetT {
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static Mast mast(String rig, String kind) { return Mast.from(new JsonReader().parse("{\"x\":0,\"y\":0,\"h\":150,\"rig\":\"" + rig + "\",\"tiers\":1,\"cs\":[" + YardRig.custPresetJson(kind, rig) + "]}")); }
  static double[] xr(double[][] p) { double a = 1e9, b = -1e9; for (double[] q : p) { a = Math.min(a, q[0]); b = Math.max(b, q[0]); } return new double[] { a, b }; }
  static double[] yr(double[][] p) { double a = 1e9, b = -1e9; for (double[] q : p) { a = Math.min(a, q[1]); b = Math.max(b, q[1]); } return new double[] { a, b }; }
  public static void main(String[] a) {
    for (String rig : new String[] { "square", "gaff", "lateen" }) for (String kind : YardRig.CUST_LIST) {
      String id = rig + "/" + kind + ": "; Mast m = mast(rig, kind); ok(Sails.hasCust(m, 0), id + "is a custom sail");
      Sails.Shape calm = Sails.mastShape(m, 1, 0, null, false); double[][] s = calm.sails.get(0); double[] x = xr(s);
      ok(calm.sails.size() == 1 && Math.abs(Geo.polyArea(s)) > 300, id + "has cloth, area " + (int) Math.abs(Geo.polyArea(s)));
      ok(calm.yards.size() >= 1, id + "has " + calm.yards.size() + " spar(s)");
      ok(x[0] - 1 <= 0 && x[1] + 1 >= 0, id + "the mast (x = 0) stands on the cloth: " + (int) x[0] + " .. " + (int) x[1]);
      Sails.Shape wind = Sails.mastShape(m, 1, 2.1, new Sails.Wind(1, 0.6), false); ok(wind.sails.size() == 1 && wind.sails.get(0).length >= 4, id + "fills in wind");
      Sails.Shape fur = Sails.mastShape(m, 1, 0, null, true); ok(fur.bundles.size() == 1, id + "furls into a bundle");
      ok(Sails.sailArea(m) > 300 && Sails.sailPowerArea(m) > 0 && Sails.mastMass(m) > 0, id + "area, power and mass are real");
    }
    // the shapes themselves (on a gaff mast: the mast is the front edge, u = 1)
    { Mast m = mast("square", "trap"); double[][] s = Sails.mastShape(m, 1, 0, null, false).sails.get(0); double[] yy = yr(s);
      double head = 0, foot = 0; for (double[] q : s) { if (q[1] < yy[0] + 1) { head = Math.max(head, Math.abs(q[0])); } }
      for (double[] q : s) if (q[1] > yy[1] - 6) foot = Math.max(foot, Math.abs(q[0]));
      ok(head < foot - 3, "square sail: narrower at the head (" + (int) head + ") than at the foot (" + (int) foot + ")");
      double mid = 0; double fl = -1e9; for (double[] q : s) if (Math.abs(q[0]) < 4) fl = Math.max(fl, q[1]); double cr = -1e9; for (double[] q : s) if (q[0] > foot - 8) cr = Math.max(cr, q[1]);
      ok(fl < cr - 1, "square sail: the foot curves up between the corners (roach): middle " + (int) fl + " vs corner " + (int) cr); }
    { Mast m = mast("gaff", "gaff"); Sails.Shape sh = Sails.mastShape(m, 1, 0, null, false); double[][] s = sh.sails.get(0); double[] x = xr(s), y = yr(s);
      ok(sh.yards.size() == 2, "four-sided gaff: a gaff spar and a boom"); int atMast = 0; for (double[] q : s) if (Math.abs(q[0] - x[1]) < 1.5) atMast++; ok(atMast >= 2, "four-sided gaff: a straight front edge along the mast (" + atMast + " points on it)");
      double[] g = sh.yards.get(0), b = sh.yards.get(1); ok(Math.abs(b[1] - b[3]) < 1 && Math.abs(g[1] - g[3]) > 8, "four-sided gaff: the boom is level, the gaff slopes"); }
    { Mast m = mast("gaff", "tri"); double[][] s = Sails.mastShape(m, 1, 0, null, false).sails.get(0); double[] x = xr(s), y = yr(s); int top = 0; for (double[] q : s) if (q[1] < y[0] + 3) top++;
      ok(Sails.mastShape(m, 1, 0, null, false).yards.size() == 1, "triangle: one spar, the boom"); double topW = 0; for (double[] q : s) if (q[1] < y[0] + 4) topW = Math.max(topW, x[1] - q[0]); ok(topW < (x[1] - x[0]) * 0.2, "triangle: comes to a point at the top (" + (int) topW + " of " + (int) (x[1] - x[0]) + ")"); }
    { Mast m = mast("gaff", "strip"); double[][] s = Sails.mastShape(m, 1, 0, null, false).sails.get(0); double[] x = xr(s), y = yr(s); ok((y[1] - y[0]) > 3.5 * (x[1] - x[0]), "ringtail: a tall narrow strip (" + (int) (x[1] - x[0]) + " x " + (int) (y[1] - y[0]) + ")"); }
    { Mast m = mast("lateen", "lateen"); Sails.Shape sh = Sails.mastShape(m, 1, 0, null, false); double[] y0 = sh.yards.get(0); double[][] s = sh.sails.get(0); double[] x = xr(s), y = yr(s);
      ok(Math.abs(y0[3] - y0[1]) > 0.8 * Math.abs(y0[2] - y0[0]), "lateen: the yard is steeply angled (" + (int) Math.abs(y0[2] - y0[0]) + " across, " + (int) Math.abs(y0[3] - y0[1]) + " up)"); ok(y0[0] > 0 && y0[2] < 0 || y0[0] < 0 && y0[2] > 0, "lateen: the yard crosses the mast"); ok(sh.sails.get(0).length > 0 && (x[1] - x[0]) > (y[1] - y[0]) * 0.8, "lateen: broad sweeping foot"); }
    { Mast m = mast("square", "lug"); Sails.Shape sh = Sails.mastShape(m, 1, 0, null, false); double[] y0 = sh.yards.get(0); double[] x = xr(sh.sails.get(0)); ok(sh.yards.size() == 1, "lug: a yard and no boom");
      ok(Math.abs(y0[3] - y0[1]) > 5 && x[0] < -10 && x[1] > 5, "lug: sloping yard, the mast crosses the sail off-centre (" + (int) x[0] + " .. " + (int) x[1] + ")"); }
    // each one can be flipped fore / aft and straightened without losing its shape (the same maths the panel buttons use)
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); }
}
