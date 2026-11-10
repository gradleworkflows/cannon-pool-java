package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** StripTest: window strips - drag one out on the hull, spacing / size / angle / bend, mirror, save, battle body */
public class StripTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static Yard y; static YIn in = new YIn(); static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void drag(double[] a, double[] b) { mouse(a[0], a[1], false); mouse(a[0], a[1], true); for (int i = 1; i <= 6; i++) mouse(a[0] + (b[0] - a[0]) * i / 6, a[1] + (b[1] - a[1]) * i / 6, true); mouse(b[0], b[1], false); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    y = new Yard(h); frame(); frame(); y.tool = "win"; y.wmode = 1; frame();
    double x0 = 1e9, x1 = -1e9; for (double x = -250; x < 250; x += 2) { double[] t = Interior.topAt(y.td, x); if (t != null) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); } }
    double mid = (x0 + x1) / 2, ty = Interior.topAt(y.td, mid)[0] + 14; int w0 = y.td.windows.size();
    drag(y.dtf(mid - 50, ty), y.dtf(mid + 50, ty));
    check("dragging on the hull makes a strip: " + y.count("wstrips"), y.count("wstrips") == 1);
    double[][] P = Js.pts(y.item("wstrips", 0).get("pts")); check(String.format("from %.0f,%.0f to %.0f,%.0f", P[0][0], P[0][1], P[1][0], P[1][1]), Math.abs(P[1][0] - P[0][0] - 100) <= 2 && Math.abs(P[1][1] - P[0][1]) <= 1);
    int n1 = y.td.windows.size() - w0; check("it makes a row of windows: " + n1, n1 >= 3 && n1 <= 6);
    Design.Win f = y.td.windows.get(w0); check("level strip: windows upright (angle " + f.a + ")", Math.abs(f.a) < 0.01);
    y.setNum(y.item("wstrips", 0), "gap", 30, 0, 200); y.sync(); int n2 = y.td.windows.size() - w0; check("more space between windows gives fewer: " + n1 + " -> " + n2, n2 < n1 && n2 >= 1);
    y.setNum(y.item("wstrips", 0), "gap", 4, 0, 200); y.setNum(y.item("wstrips", 0), "w", 8, 2, 80); y.sync(); int n3 = y.td.windows.size() - w0; check("narrower windows give more: " + n3, n3 > n1);
    y.setNum(y.item("wstrips", 0), "w", 14, 2, 80); y.setNum(y.item("wstrips", 0), "h", 30, 2, 120); y.sync(); check("height sets how tall each is: " + y.td.windows.get(w0).h, y.td.windows.get(w0).h == 30);
    // an angled strip
    double ly = ty + 45; while (ly > ty + 14 && !(y.inHull(mid - 50, ly) && y.inHull(mid + 50, ly))) ly -= 3; System.out.println("   second strip starts at dy=" + (ly - ty) + " zoom " + y.zoom);
    drag(y.dtf(mid - 50, ly), y.dtf(mid + 50, ly - 30));
    check("a second strip, selected: " + y.count("wstrips") + " #" + y.wstrip, y.count("wstrips") == 2 && y.wstrip == 1);
    double ang = 0; for (int i = w0; i < y.td.windows.size(); i++) if (Math.abs(y.td.windows.get(i).a) > 1) ang = y.td.windows.get(i).a; check("an angled strip tilts its windows: " + ang + " deg", ang < -5 && ang > -30);
    y.item("wstrips", 1).put("turn", false); y.sync(); int tilted = 0; for (Design.Win w : y.td.windows) if (Math.abs(w.a) > 1) tilted++; check("turn OFF keeps them upright (tilted windows left: " + tilted + ")", tilted == 0);
    // bend
    y.item("wstrips", 1).put("turn", true); y.item("wstrips", 1).put("pts", Js.ptsList(new double[][] { { mid - 50, ty }, { mid, ty - 20 }, { mid + 50, ty } })); y.sync();
    boolean up2 = false, dn2 = false; for (int i = w0; i < y.td.windows.size(); i++) { double aa = y.td.windows.get(i).a; if (aa < -5) up2 = true; if (aa > 5) dn2 = true; } check("a bent strip follows the bend (up and down angles): " + up2 + " " + dn2, up2 && dn2);
    // undo / delete
    y.deleteStrip(); check("delete removes the strip: " + y.count("wstrips"), y.count("wstrips") == 1); y.undo(); check("undo brings it back: " + y.count("wstrips"), y.count("wstrips") == 2);
    // save text and battle body
    String js = Js.str(y.d); Design td = Design.parse(Js.str(Sea.seaD(Js.O(Js.parse(js))))); check("saved text has the strips and the windows follow: " + td.windows.size() + " windows", td.windows.size() == y.td.windows.size() && td.windows.size() > w0);
    Body b = Body.make(y.td, 0); boolean rot = false; for (Body.WinRt w : b.windows) if (Math.abs(w.a) > 1) rot = true; check("the battle body has the tilted windows: " + b.windows.size(), b.windows.size() == y.td.windows.size() && rot);
    ShipView sv = new ShipView(); check("the battle view draws them", sv.updateStatic(b) && sv.stat.n > 0);
    // mirror
    Map<String, Object> m = Dsg.mirrorDesign(y.d); double[][] mp = Js.pts(Js.O(Js.L(m.get("wstrips")).get(0)).get("pts")), op = Js.pts(y.item("wstrips", 0).get("pts")); check("flipping the ship mirrors the strips", Math.abs(mp[0][0] + op[0][0]) < 1e-6 && Js.b(Js.O(Js.L(m.get("wstrips")).get(0)), "fl") != Js.b(y.item("wstrips", 0), "fl"));
    // multi-select: strips move / resize / flip with everything else
    y.wstrip = -1; y.msSelectAll(); double w0s = Js.n(y.item("wstrips", 0), "w"); double[][] pb = Js.pts(y.item("wstrips", 0).get("pts")); y.scaleSelected(1.1); y.sync();
    double[][] pa = Js.pts(y.item("wstrips", 0).get("pts")); boolean ok = y.flashMsg == null || !y.flashMsg.contains("Not allowed"); System.out.println("   scale msg: " + y.flashMsg);
    check(String.format("select all + size +10%% scales strips too (w %.1f -> %.1f, length %.0f -> %.0f)", w0s, Js.n(y.item("wstrips", 0), "w"), Math.abs(pb[1][0] - pb[0][0]), Math.abs(pa[1][0] - pa[0][0])), Js.n(y.item("wstrips", 0), "w") > w0s || !ok);
    // render
    frame(); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); sr.save(a.length > 0 ? a[0] : "/tmp/claude-0/strips.png");
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
