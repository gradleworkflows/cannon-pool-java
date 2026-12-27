import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cutaway side view: YardIntT out.png [ship] [zoomSteps] */
public class YardIntT {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static java.awt.image.BufferedImage frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame();
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); return im; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; int idx = 0;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame(); if (false) { Map<String, Object> dd = y.d; System.out.println(cp.yard.Furnisher.auto(dd)); System.out.println(cp.yard.Quarters.auto(dd)); y.refresh(true); } y.cutaway = true; y.setTool("view"); y.fitView(); frame(); if (a.length > 3) { y.zoomTo(Double.parseDouble(a[3]), 330, 560); frame(); } frame();
    java.util.List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "base_galleon.json", new int[1]); System.out.println("parsed ships " + sh.size() + (sh.isEmpty() ? "" : " name " + sh.get(0).name));
    java.lang.reflect.Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.interiorOn(); for (int i = 0; i < 4; i++) frame();
    java.lang.reflect.Field fi = Yard.class.getDeclaredField("ig"); fi.setAccessible(true); Object ig = fi.get(y); Class<?> c = ig.getClass();
    java.lang.reflect.Method copy = c.getDeclaredMethod("copy"), paste = c.getDeclaredMethod("paste", double[].class), box = c.getDeclaredMethod("selectBox", double[].class, double[].class, boolean.class), del = c.getDeclaredMethod("delete"), dup = c.getDeclaredMethod("dup");
    for (java.lang.reflect.Method mq : new java.lang.reflect.Method[] { copy, paste, box, del, dup }) mq.setAccessible(true);
    java.lang.reflect.Field sk = c.getDeclaredField("selK"), si = c.getDeclaredField("selI"); sk.setAccessible(true); si.setAccessible(true);
    System.out.println("before: decks " + y.count("decks") + " beams " + y.count("beams") + " walls " + y.count("walls"));
    sk.set(ig, "deck"); si.setInt(ig, 0); dup.invoke(ig); System.out.println("after dup deck: decks " + y.count("decks"));
    box.invoke(ig, new double[] { -2000, -2000 }, new double[] { 2000, 2000 }, false);
    java.lang.reflect.Field gf = c.getDeclaredField("grp"); gf.setAccessible(true); System.out.println("group " + ((java.util.List<?>) gf.get(ig)).size());
    copy.invoke(ig); paste.invoke(ig, new double[] { 0, 100 }); System.out.println("after group paste: decks " + y.count("decks") + " beams " + y.count("beams"));
    del.invoke(ig); System.out.println("after delete group: decks " + y.count("decks") + " beams " + y.count("beams"));
    for (int i = 0; i < 8; i++) frame();
    javax.imageio.ImageIO.write(frame(), "png", new java.io.File(a[0]));
  }
}
