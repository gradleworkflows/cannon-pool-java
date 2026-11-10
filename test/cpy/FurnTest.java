package cp.yard;
import cp.*; import cp.draw.*; import cp.app.Ui; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** room registry, camera glide, furniture and its cost:  FurnTest out_prefix */
public class FurnTest {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) { SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    try { javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); Quarters.auto(y.d); y.refresh(false); frame(); y.interiorOn(); frame(); frame(); y.fitView(); frame();
    Roster.R.metal.clear(); Roster.R.addMetal("wood", 10); Roster.R.addMetal("ceramic", 2); Roster.R.addMetal("iron", 5); Roster.R.addMetal("bronze", 1);
    y.ig.setMode("rooms"); frame(); y.sync(); Design d = y.td;
    // a room round the first deck's floor
    Design.Deck D = d.decks.get(0); double mid = (D.x0 + D.x1) / 2, top = Interior.dkTop(D, mid);
    Map<String, Object> rm = new LinkedHashMap<>(); rm.put("pts", Js.ptsList(new double[][] { { mid - 120, top - 70 }, { mid + 120, top - 70 }, { mid + 120, top }, { mid - 120, top } })); rm.put("type", "galley"); y.list("rooms").add(rm); y.refresh(true); frame(); y.sync();
    double z0 = y.zoom; y.ig.focusRoom(0); for (int i = 0; i < 90; i++) frame();
    check("camera glided to the room (zoomed in, room centred)", y.zoom > z0 * 1.5 && Math.abs(y.dtf(mid, top - 35)[0] - 630) < 3);
    int worksOn = y.count("furn"); double wood0 = Roster.R.metalOf("wood");
    y.ig.furnType = "galley_dresser"; y.ig.addFurn(y.td, new double[] { mid - 60, top - 2 }); frame(); y.sync();
    check("dresser placed", y.count("furn") == worksOn + 1); System.out.println("  flash [" + y.flashMsg + "]");
    check("materials charged (5 wood, 1 ceramic)", Math.abs(Roster.R.metalOf("wood") - (wood0 - 5)) < 1e-6 && Math.abs(Roster.R.metalOf("ceramic") - 1) < 1e-6);
    y.ig.furnType = "cask"; y.ig.addFurn(y.td, new double[] { mid + 40, top - 2 }); frame(); y.sync();
    check("cask placed (3 wood, 0.5 bronze)", y.count("furn") == worksOn + 2 && Math.abs(Roster.R.metalOf("bronze") - 0.5) < 1e-6);
    y.ig.furnType = "galley_dresser"; y.ig.addFurn(y.td, new double[] { mid + 90, top - 2 }); frame(); y.sync();
    check("third piece refused: not enough wood left", y.count("furn") == worksOn + 2); System.out.println("  flash [" + y.flashMsg + "]");
    shot("furn");
    y.undo(); frame(); frame(); check("undo gives the materials back", Math.abs(Roster.R.metalOf("bronze") - 1) < 1e-6 && y.count("furn") == worksOn + 1);
    y.ig.selK = "furn"; y.ig.selI = 0; y.ig.delete(); frame(); frame(); check("delete refunds everything", Math.abs(Roster.R.metalOf("wood") - 10) < 1e-6 && Math.abs(Roster.R.metalOf("ceramic") - 2) < 1e-6);
    y.ig.addFurn(y.td, new double[] { mid + 600, top - 2 }); check("outside the room refused", y.count("furn") == worksOn);
    y.ig.unlockRoom(); for (int i = 0; i < 90; i++) frame(); check("leaving the room glides back out", y.zoom < z0 * 1.2);
    // mirror
    Map<String, Object> m1 = new LinkedHashMap<>(); m1.put("t", "sea_chest"); m1.put("x", 50.0); m1.put("y", 10.0); m1.put("flip", false); y.list("furn").add(m1); y.refresh(true);
    Map<String, Object> mm = Dsg.mirrorDesign(Js.O(Js.parse(Js.str(y.d)))); Map<String, Object> f1 = Js.O(Js.L(mm.get("furn")).get(0)); check("mirror flips furniture", Js.n(f1, "x", 0) == -50 && Js.b(f1, "flip"));
    check("saved design parses furniture", Design.parse(Js.str(y.d)).furn.size() == 1);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
