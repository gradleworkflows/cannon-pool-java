package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import java.awt.image.BufferedImage;
/** SailTintTest: tinting one sail colours it (and only it), reset works, null entries in the saved lists do not crash */
public class SailTintTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  static Yard y; static Ui ui = new Ui();
  static BufferedImage render() { y.sync(); ui.clear(); y.draw(ui); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); return sr.image(); }
  static double[] avgRed(BufferedImage im) { double r = 0, g = 0, b = 0; long n = 0; for (int x = 330; x < 960; x++) for (int yy = 150; yy < 500; yy++) { int p = im.getRGB(x, yy); r += (p >> 16) & 255; g += (p >> 8) & 255; b += p & 255; n++; } return new double[] { r / n, g / n, b / n }; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    y = new Yard(h); y.in = new YIn(); y.tool = "mast"; int best = 0, bn = 0; for (int i = 0; i < y.count("masts"); i++) { int q = Sails.nSails(y.tm(y.item("masts", i))); if (q > bn) { bn = q; best = i; } } y.selMast = best; y.selSail = 0; y.item("masts", best).remove("sct"); y.item("masts", best).remove("swh"); BufferedImage A = render(); double[] a0 = avgRed(A);
    Map<String, Object> k = y.item("masts", best); int ns = Sails.nSails(y.tm(k)); check("the mast has sails: " + ns, ns > 0);
    // what the sliders do: fill the list with nulls, set the chosen sail
    y.fill(k, "sct", 0, null); YardRig.setAt(k, "sct", 0, Js.tint(new double[] { 230, 30, 30 })); BufferedImage B = render(); double[] b0 = avgRed(B);
    System.out.printf("   average rgb before %.1f %.1f %.1f, after %.1f %.1f %.1f%n", a0[0], a0[1], a0[2], b0[0], b0[1], b0[2]);
    int chg = 0; for (int x = 0; x < 1280; x++) for (int yy = 0; yy < 720; yy++) if (A.getRGB(x, yy) != B.getRGB(x, yy)) chg++; System.out.println("   changed pixels " + chg + " (mast " + best + " has " + ns + " sails)");
    check("a red tint makes the picture redder (g,b fall): ", chg > 200 && b0[1] < a0[1]);
    System.out.println("   sct = " + Js.str(k.get("sct")) + " typed " + Arrays.deepToString(y.tm(k).sct));
    check("the typed mast carries the tint on sail 0 only", y.tm(k).sct != null && y.tm(k).sct[0] != null && (ns < 2 || y.tm(k).sct[1] == null));
    // reset
    List<Object> l = Js.L(k.get("sct")); l.set(0, null); k.remove("sct"); BufferedImage C = render(); double[] c0 = avgRed(C); int chg2 = 0; for (int x = 0; x < 1280; x++) for (int yy = 0; yy < 720; yy++) if (A.getRGB(x, yy) != C.getRGB(x, yy)) chg2++; check("reset brings the natural cloth back (" + chg2 + " px differ)", chg2 == 0);
    // nulls in the whiter list must not crash
    y.fill(k, "swh", 0, null); YardRig.setAt(k, "swh", 0, 0.5); render(); YardRig.setAt(k, "swh", 0, null); render(); check("null entries in the whiter list do not crash", true);
    // massive sails: many tiers, very wide, tint a sail in the middle and the last one
    Map<String, Object> mk = y.item("masts", best); mk.remove("sct"); mk.remove("swh"); mk.put("tiers", 8.0); mk.put("h", 520.0); y.sync(); int nsb = Sails.nSails(y.tm(mk)); BufferedImage M0 = render();
    for (int target : new int[] { 0, nsb / 2, nsb - 1 }) {
      mk.remove("sct"); y.fill(mk, "sct", target, null); YardRig.setAt(mk, "sct", target, Js.tint(new double[] { 230, 30, 30 })); BufferedImage M1 = render(); int cg = 0; for (int x = 0; x < 1280; x++) for (int yy = 0; yy < 720; yy++) if (M0.getRGB(x, yy) != M1.getRGB(x, yy)) cg++;
      check("massive mast (" + nsb + " sails): tinting sail " + target + " changes " + cg + " px", cg > 50);
    }
    // HUGE sails (half the build area): scale the mast up and tint
    Map<String, Object> hk = y.item("masts", best); hk.remove("sct"); hk.remove("swh"); System.out.println("   mast keys " + hk.keySet() + " h=" + hk.get("h") + " ys=" + hk.get("ys") + " ss=" + hk.get("ss"));
    hk.put("h", 1500.0); if (hk.get("ys") != null) { List<Object> ys = Js.L(hk.get("ys")); for (int i = 0; i < ys.size(); i++) ys.set(i, Js.n(ys.get(i), 0) * 4); } y.sync(); y.fitView(); BufferedImage H0 = render(); y.tm(hk);
    hk.remove("sct"); y.fill(hk, "sct", 0, null); YardRig.setAt(hk, "sct", 0, Js.tint(new double[] { 230, 30, 30 })); BufferedImage H1 = render(); int ch = 0; for (int x = 0; x < 1280; x++) for (int yy = 0; yy < 720; yy++) if (H0.getRGB(x, yy) != H1.getRGB(x, yy)) ch++;
    check("huge sail: tint changes " + ch + " px", ch > 200);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
