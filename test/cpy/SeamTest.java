package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SeamTest: a hull cut in two (strong top, floaty bottom): stairs cross where the pieces touch, small gaps are bridged, JOIN closes bigger ones, and the interior editor's hull tool edits the pieces */
public class SeamTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static Yard y; static YIn in = new YIn(); static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void drag(double[] a, double[] b) { mouse(a[0], a[1], false); mouse(a[0], a[1], true); for (int i = 1; i <= 6; i++) mouse(a[0] + (b[0] - a[0]) * i / 6, a[1] + (b[1] - a[1]) * i / 6, true); mouse(b[0], b[1], false); }
  static double[][] clip(double[][] P, double yc, boolean keepAbove) { ArrayList<double[]> o = new ArrayList<>(); for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; boolean ia = keepAbove ? a[1] <= yc : a[1] >= yc, ib = keepAbove ? b[1] <= yc : b[1] >= yc;
      if (ia) o.add(a); if (ia != ib) { double t = (yc - a[1]) / (b[1] - a[1]); o.add(new double[] { a[0] + t * (b[0] - a[0]), yc }); } } return o.toArray(new double[0][]); }
  static void split(double gap) {
    Map<String, Object> b = y.blk(0); double[][] P = Js.pts(b.get("pts")); double yc = 440; Map<String, Object> top = Js.O(Js.clone(b)), bot = Js.O(Js.clone(b));
    double[][] T = clip(P, yc, true); for (double[] p : T) if (Math.abs(p[1] - yc) < 1e-6) p[1] -= gap; top.put("pts", Js.ptsList(T)); bot.put("pts", Js.ptsList(clip(P, yc, false))); top.put("mat", "iron");
    y.list("blocks").set(0, bot); y.list("blocks").add(top); y.sync(); y.refresh(true); }
  static int tryStair() { int n0 = y.td.stairs.size(); y.ig.addStair(y.td, new double[] { 0, 491 }, new double[] { 100, 396 }); return y.td.stairs.size() - n0; }
  static void fresh(JsonValue r) throws Exception { final String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    y = new Yard(h); frame(); frame(); y.d.put("stairs", new ArrayList<Object>()); y.list("blocks").remove(1); y.sync(); }   // without the iron ballast block, which overlaps the hull
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    fresh(r); split(0); check("pieces that touch: a stair crosses the seam", tryStair() == 1);
    fresh(r); split(8); check("a gap of 8 px is bridged: " + y.flashMsg, tryStair() == 1);
    fresh(r); split(14); int s14 = tryStair(); check("a gap of 14 px blocks the stair: " + y.flashMsg, s14 == 0 && y.flashMsg.contains("inside the hull"));
    // the interior editor: hull tool joins the pieces
    y.interiorOn(); frame(); y.interiorTool("hull"); y.ig.tool = "hull"; y.tool = "edit"; frame();
    check("the interior editor has the hull tool on", y.ig.hullTool());
    int top = y.count("blocks") - 1; y.sel = top; y.ig.joinPieces(); y.sync();
    check("JOIN closes the gap: " + y.flashMsg, y.flashMsg.contains("joined")); int s2 = tryStair(); check("and then the stair crosses: " + s2, s2 == 1);
    // drag a corner with the mouse in the interior editor
    boolean movedAny = false; String why = "";
    double[][] P0 = Js.pts(y.blk(top).get("pts"));
    for (int k = 0; k < P0.length && !movedAny; k++) {
      double[][] Q0 = Js.pts(y.blk(top).get("pts")); double[] c0 = Q0[k]; double[] sc = y.dtf(c0[0], c0[1]); y.sel = top; frame();
      y.flashMsg = ""; drag(sc, new double[] { sc[0] + 4, sc[1] + 6 }); double[][] P1 = Js.pts(y.blk(top).get("pts"));
      for (int i = 0; i < Q0.length && i < P1.length; i++) if (Math.abs(Q0[i][0] - P1[i][0]) > 1 || Math.abs(Q0[i][1] - P1[i][1]) > 1) movedAny = true;
      why = y.flashMsg;
    }
    System.out.println("   flash: " + why); check("dragging a corner in the interior editor changes the piece", movedAny);
    // nothing from the normal editor in the way: draw once more to be sure it does not crash
    frame(); frame(); y.ig.exit(); frame();
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
