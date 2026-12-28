import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cutaway side view: YardModeShot out.png [ship] [zoomSteps] */
public class YardModeShot {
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
    String mode = a.length > 1 ? a[1] : "";
    if (mode.contains("cut")) y.cutaway = true;
    if (mode.contains("int")) y.interiorOn();
    if (mode.contains("lay")) { y.tool = "edit"; y.zoom = 0.5; for (int i = 0; i < 3; i++) frame(); java.util.List<Plans.Sl> sl = Plans.slices(y); System.out.println("slices " + sl.size()); if (sl.size() > 2) Plans.focus(y, sl.get(2)); }
    if (mode.contains("auto")) { y.autoRigAll(); for (int i = 0; i < 3; i++) frame(); }
    if (mode.contains("rat")) { y.tool = "view"; y.zoom = mode.contains("low") ? 4.5 : mode.contains("high") ? 4.5 : mode.contains("auto") ? 1.5 : 2.4; for (int i = 0; i < 2; i++) frame(); cp.Mast mm = y.td.masts.get(1); y.ox = 640 - mm.x * y.zoom; y.oy = mode.contains("low") ? 440 - 320 * y.zoom : mode.contains("high") ? 330 + 330 * y.zoom * 0 + (-(-300)) * 0 - (-300) * y.zoom + 0 : mode.contains("auto") ? 560 - (mm.y + 20) * y.zoom : 420 - (mm.y - 110) * y.zoom; } 
    if (mode.contains("tool=")) y.cutaway = false;
    if (mode.contains("guns")) { for (int mi : new int[] { 1, 38, 0 }) { java.util.Map<String, Object> mm = (java.util.Map<String, Object>) y.list("mounts").get(mi); StringBuilder sb = new StringBuilder("mount " + mi + " band " + mm.get("band") + ":"); for (int k = 0; k < cp.Data.CANNONS.length; k++) if (cp.Data.CANNONS[k] != null && y.bandGunOk(mm, k)) sb.append(" ").append(k); System.out.println(sb); } }
    if (mode.contains("sideview")) { if (!cp.yard.Lay.has(y.d)) cp.yard.Lay.make(y.d, new double[] { 110, 83, 55, 28, 0 }); y.interiorOn(); if (mode.contains("banddecks")) { int n = cp.yard.Sea.bandDecksAuto(y.d); System.out.println("BANDDECKS made " + n); y.refresh(true); } if (mode.contains("bandmove")) { java.util.List<Object> ds = cp.yard.Js.L(y.d.get("decks")); double b4 = 0; for (Object o : ds) if (cp.yard.Js.O(o).get("bnd") != null) { b4 = cp.yard.Js.n(cp.yard.Js.O(o), "y", 0); break; } cp.yard.Js.O(cp.yard.Js.L(y.d.get("bands")).get(0)).put("y", cp.yard.Js.n(cp.yard.Js.O(cp.yard.Js.L(y.d.get("bands")).get(0)), "y", 0) + 20); y.refresh(false); double af = 0; for (Object o : ds) if (cp.yard.Js.O(o).get("bnd") != null) { af = cp.yard.Js.n(cp.yard.Js.O(o), "y", 0); break; } System.out.println("BANDMOVE deck y " + b4 + " -> " + af); } if (mode.contains("selk=")) { String[] sq = mode.split("selk=")[1].split(" ")[0].split(","); y.testSelect(sq[0], Integer.parseInt(sq[1]), "sel"); } if (mode.contains("lydiff")) { java.util.Map<String, Object> it = cp.yard.Lay.items(y.d, 2); it.put("walls", new java.util.ArrayList<Object>()); it.put("furn", new java.util.ArrayList<Object>()); it.put("beds", new java.util.ArrayList<Object>()); } if (mode.contains("lyact=")) { cp.yard.Lay.setActive(y.d, Integer.parseInt(mode.split("lyact=")[1].split(" ")[0])); y.refresh(false); } if (mode.contains("zoom")) {} }
    if (mode.contains("bodyplan")) { y.sec.enter(); if (mode.contains("selftest")) System.out.println("SELFTEST " + y.sec.selfTest()); String[] kv = mode.split("sel="); if (kv.length > 1) y.sec.sel = Integer.parseInt(kv[1].split(" ")[0]); }
    if (mode.contains("hide")) y.rigHide = true;
    if (mode.contains("tool=")) { y.setTool(mode.substring(mode.indexOf("tool=") + 5).split(" ")[0]); y.fitView(); for (int i = 0; i < 6; i++) frame(); }
    if (mode.contains("zoom=")) { String[] zz = mode.substring(mode.indexOf("zoom=") + 5).split(" ")[0].split(","); y.zoom = Double.parseDouble(zz[0]); y.ox = 580 - Double.parseDouble(zz[1]) * y.zoom; y.oy = 360 - Double.parseDouble(zz[2]) * y.zoom; try { java.lang.reflect.Field fg = y.getClass().getDeclaredField("ig"); fg.setAccessible(true); Object ig = fg.get(y); java.lang.reflect.Field gl = ig.getClass().getDeclaredField("glide"); gl.setAccessible(true); gl.setBoolean(ig, false); } catch (Exception e) { System.out.println("noglide " + e); } for (int i = 0; i < 4; i++) frame(); }
    for (int i = 0; i < 8; i++) frame();
    if (mode.contains("info")) System.out.println(y.infoText(new boolean[1]));
    javax.imageio.ImageIO.write(frame(), "png", new java.io.File(a[0]));
  }
}
