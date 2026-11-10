import cp.Geo; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class GeoTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; System.out.println("FAIL " + m); } }
  static double num(JsonValue v) { if (v.isString()) { String s = v.asString(); return s.equals("NaN") ? Double.NaN : s.equals("Inf") ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY; } return v.asDouble(); }
  static boolean eq(double a, double b) { if (Double.isNaN(a) && Double.isNaN(b)) return true; if (Double.isInfinite(a) || Double.isInfinite(b)) return a == b; return Math.abs(a - b) <= 1e-7 * Math.max(1, Math.abs(b)); }
  static double[][] poly(JsonValue j) { double[][] p = new double[j.size][2]; for (int i = 0; i < j.size; i++) { p[i][0] = num(j.get(i).get(0)); p[i][1] = num(j.get(i).get(1)); } return p; }
  static boolean same(double[][] a, JsonValue b) { if (a.length != b.size) return false; for (int i = 0; i < a.length; i++) if (!eq(a[i][0], num(b.get(i).get(0))) || !eq(a[i][1], num(b.get(i).get(1)))) return false; return true; }

  public static void main(String[] args) throws Exception {
    JsonValue root = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_geo.json"))));
    JsonValue polys = root.get("polys"), rows = root.get("rows");
    for (int i = 0; i < polys.size; i++) {
      double[][] p = poly(polys.get(i)); JsonValue r = rows.get(i); String id = "poly " + i + " (" + p.length + " pts): ";
      ok(eq(Geo.polyArea(p), num(r.get("area"))), id + "area " + Geo.polyArea(p) + " vs " + r.get("area"));
      double[] c = Geo.polyCentroid(p); ok(eq(c[0], num(r.get("cen").get(0))) && eq(c[1], num(r.get("cen").get(1))), id + "centroid");
      ok(eq(Geo.polyInertiaO(p), num(r.get("inertia"))), id + "inertia");
      ok(Geo.isConvex(p) == r.getBoolean("convex"), id + "isConvex");
      ok(Geo.foldProblem(p).equals(r.getString("fold")), id + "foldProblem '" + Geo.foldProblem(p) + "' vs '" + r.getString("fold") + "'");
      ok(same(Geo.convexHull(p), r.get("hull")), id + "convexHull");
      List<Geo.Part> parts = Geo.convexParts(p); JsonValue jp = r.get("parts");
      boolean pe = parts.size() == jp.size;
      if (pe) for (int k = 0; k < parts.size(); k++) { pe &= same(parts.get(k).pts, jp.get(k).get("pts")); JsonValue in = jp.get(k).get("inner"); for (int q = 0; q < in.size; q++) pe &= parts.get(k).inner[q] == in.get(q).asBoolean(); }
      ok(pe, id + "convexParts (" + parts.size() + " vs " + jp.size + ")");
      double x0 = 1e18, x1 = -1e18, y0 = 1e18, y1 = -1e18; for (double[] q : p) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); }
      double[] fs = { 0.1, 0.37, 0.5, 0.9 };
      for (int k = 0; k < 4; k++) { double[] s = Geo.vSpan(p, x0 + (x1 - x0) * fs[k]); JsonValue js = r.get("span").get(k);
        ok((s == null) == (js == null || js.isNull()) && (s == null || (eq(s[0], num(js.get(0))) && eq(s[1], num(js.get(1))))), id + "vSpan " + k); }
      double[][] ab = { { 0.3, 0.3 }, { 0.5, 0.5 }, { 0.9, 0.2 }, { 1.2, 0.5 } };
      for (int k = 0; k < 4; k++) { double X = x0 + (x1 - x0) * ab[k][0], Y = y0 + (y1 - y0) * ab[k][1]; JsonValue js = r.get("inside").get(k);
        ok(Geo.pointInPolyAny(p, X, Y) == js.get(0).asBoolean() && Geo.pointInPoly(Geo.normalizePoly(p), X, Y, 2) == js.get(1).asBoolean(), id + "inside " + k); }
      double[][] cc = { { 0.5, 0.5, 10 }, { 1.1, 0.5, 30 }, { 0.5, -0.1, 8 }, { 2, 2, 5 } };
      for (int k = 0; k < 4; k++) { double[] h = Geo.circlePoly(x0 + (x1 - x0) * cc[k][0], y0 + (y1 - y0) * cc[k][1], cc[k][2], Geo.normalizePoly(p)); JsonValue js = r.get("circle").get(k);
        boolean e = (h == null) == (js == null || js.isNull());
        if (e && h != null) { e &= eq(h[0], num(js.get("d"))) && eq(h[1], num(js.get("nx"))) && eq(h[2], num(js.get("ny"))) && eq(h[3], num(js.get("px"))) && eq(h[4], num(js.get("py"))); }
        ok(e, id + "circlePoly " + k); }
      for (int k = 0; k < r.get("sat").size; k++) ok(eq(Geo.satGap(Geo.convexHull(p), Geo.convexHull(poly(polys.get(k)))), num(r.get("sat").get(k))), id + "satGap " + k);
    }
    System.out.println((fails == 0 ? "ALL PASSED" : fails + " FAILED") + " (" + checks + " checks)");
    System.exit(fails == 0 ? 0 : 1);
  }
}
