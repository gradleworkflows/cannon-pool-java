package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import cp.draw.ShipView; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import java.awt.image.BufferedImage;
/** DepthTest: the z depth number of paint, balustrades, hull, bands and windows sets what is drawn over what */
public class DepthTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static Yard y; static Ui ui = new Ui();
  static BufferedImage render() { y.sync(); ui.clear(); y.draw(ui); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); return sr.image(); }
  static int diff(BufferedImage a, BufferedImage b) { int n = 0; for (int x = 0; x < a.getWidth(); x++) for (int yy = 0; yy < a.getHeight(); yy++) if (a.getRGB(x, yy) != b.getRGB(x, yy)) n++; return n; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    YIn in = new YIn(); y = new Yard(h); y.in = in; y.update(0.016); ui.clear(); y.draw(ui);
    // a black balustrade along the deck and a bright paint block across it
    double x0 = 0, x1 = 0, top = 0; for (double x = -200; x < 200; x += 5) { double[] t = Interior.topAt(y.td, x); if (t != null) { if (x0 == 0) x0 = x; x1 = x; top = t[0]; } }
    double mid = (x0 + x1) / 2; double[] tm = Interior.topAt(y.td, mid); top = tm[0];
    LinkedHashMap<String, Object> rail = new LinkedHashMap<>(); rail.put("x0", mid - 40); rail.put("x1", mid + 40); rail.put("sp", 10.0); rail.put("h", 20.0); rail.put("eh", 0.0); rail.put("mode", 0.0); rail.put("col", "#000000"); Js.L(y.d.get("rails")).add(rail);
    LinkedHashMap<String, Object> pt = new LinkedHashMap<>(); pt.put("pts", Js.ptsList(new double[][] { { mid - 20, top - 30 }, { mid + 20, top - 30 }, { mid + 20, top - 5 }, { mid - 20, top - 5 } })); pt.put("mat", "iron"); pt.put("tex", -1.0); pt.put("z", 1.0); Js.L(y.d.get("paint")).add(pt);
    int pi = Js.L(y.d.get("paint")).size() - 1, ri = Js.L(y.d.get("rails")).size() - 1;
    BufferedImage A = render(); check("the paint block and the balustrade are both there: " + y.td.paint.size() + " / " + y.td.rails.size(), y.td.paint.size() > 0 && y.td.rails.size() > 0);
    pt.put("d", 5.0); BufferedImage B = render(); check("paint with depth 5 is over the balustrade (3): the picture changes by " + diff(A, B) + " px", diff(A, B) > 20);
    rail.put("d", 9.0); BufferedImage C = render(); check("balustrade depth 9 puts it over the paint again: same as the default picture (" + diff(A, C) + " px differ)", diff(A, C) == 0);
    check("the numbers arrive in the typed design", y.td.paint.get(pi).d == 5 && y.td.rails.get(ri).d == 9);
    // paint behind the hull
    pt.put("d", -5.0); BufferedImage D = render(); pt.put("d", 5.0); check("negative depth puts paint behind the hull: " + diff(B, D) + " px differ from in front", diff(B, D) > 20);
    // hull block depth, band depth, window depth round-trip
    Map<String, Object> b0 = Js.O(Js.L(y.d.get("blocks")).get(0)); b0.put("d", 7.0); Js.O(Js.L(y.d.get("bands")).get(0)).put("d", -3.0); boolean hasWin = !Js.L(y.d.get("windows")).isEmpty(); if (hasWin) Js.O(Js.L(y.d.get("windows")).get(0)).put("d", 8.0);
    render(); check("hull, band and window depth are read: " + y.td.blocks.get(0).d + " " + y.td.bands.get(0).d, y.td.blocks.get(0).d == 7 && y.td.bands.get(0).d == -3 && (!hasWin || y.td.windows.get(0).d == 8));
    // survives save and load
    String js = Js.str(y.d); Map<String, Object> back = Js.O(Js.parse(js)); System.out.println("   paint d=" + Js.O(Js.L(back.get("paint")).get(pi)).get("d") + " block d=" + Js.O(Js.L(back.get("blocks")).get(0)).get("d") + " pi=" + pi + " n=" + Js.L(back.get("paint")).size() + " " + Js.L(y.d.get("paint")).size()); check("depth survives the saved text", Js.n(Js.O(Js.L(back.get("paint")).get(pi)), "d") == 5 && Js.n(Js.O(Js.L(back.get("blocks")).get(0)), "d") == 7);
    // the panel field
    y.tool = "paint"; y.psel = pi; y.depthRowTest(Js.O(Js.L(y.d.get("paint")).get(pi)), 12);
    check("typing a depth in the panel sets it: " + Js.O(Js.L(y.d.get("paint")).get(pi)).get("d"), Js.n(Js.O(Js.L(y.d.get("paint")).get(pi)), "d") == 12);
    long t0 = System.currentTimeMillis(); for (int i = 0; i < 2500; i++) { LinkedHashMap<String, Object> q = new LinkedHashMap<>(pt); q.put("d", 1.0); Js.L(y.d.get("paint")).add(q); } render();
    check("3000 paint blocks are allowed and drawn: " + y.td.paint.size() + " in " + (System.currentTimeMillis() - t0) + " ms", y.td.paint.size() >= 2500 && YardBase.MAX_PAINT == 3000);
    Body bd = Body.make(y.td, 0); ShipView sv = new ShipView(); boolean built = sv.updateStatic(bd); int rects0 = sv.stat.n;
    pt.put("d", -50.0); render(); Body bd2 = Body.make(y.td, 0); ShipView sv2 = new ShipView(); sv2.updateStatic(bd2);
    check("the battle view builds the hull with depth numbers: " + built + ", " + rects0 + " shapes", built && rects0 > 0 && bd2.paint.get(pi).d == -50);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
