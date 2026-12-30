import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
public class LDoorT {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 6; i++) frame();
    y.refresh(true); System.out.println("mounts after load " + y.count("mounts") + " (design had " + ((List<?>) sh.get(0).design.get("mounts")).size() + ")");
    y.sync(); Map<String,Object> dm = y.d; Lay.make(dm, new double[] { 0, 39, 78 }); y.refresh(true); y.sync(); System.out.println("layers " + Lay.count(dm) + " depth " + Lanes.depthM(y.td) + " m, lanes " + Lanes.of(y.td));
    java.lang.reflect.Field fi = Yard.class.getDeclaredField("ig"); fi.setAccessible(true); Object ig = fi.get(y); Class<?> yi = ig.getClass(); java.lang.reflect.Method en = yi.getDeclaredMethod("enter"); en.setAccessible(true); en.invoke(ig); y.setTool("ldoor"); y.sync(); Design d = y.td; double[] bx = y.hullBox(); int ok = 0;
    java.lang.reflect.Method m2 = yi.getDeclaredMethod("addLDoor", Design.class, double[].class); m2.setAccessible(true);
    for (double x = bx[0] + 40; x < bx[1] - 40 && ok < 3; x += 60) { int b = y.count("ldoors"); for (double yy = bx[2]; yy < bx[3]; yy += 15) { y.sync(); m2.invoke(ig, y.td, new double[] { x, yy }); if (y.count("ldoors") > b) { ok++; break; } } }
    y.sync(); System.out.println("ldoors " + y.count("ldoors") + " parsed " + y.td.ldoors.size() + (y.td.ldoors.isEmpty() ? "" : " w " + y.td.ldoors.get(0).w + " to " + y.td.ldoors.get(0).to + " lanes " + y.td.ldoors.get(0).lanes()));
    for (Object o : y.list("ldoors")) ((Map<String,Object>) o).put("kind", 0.0); y.list("ldoors").clear();
    Map<String,Object> first = null; double fy = Double.NaN; for (double yy = bx[2]; yy < bx[3] && Double.isNaN(fy); yy += 5) { double sy = Nav.surfaceNear(y.td, (bx[0] + bx[1]) / 2, yy, 20); if (!Double.isNaN(sy)) fy = sy; }
    for (int k = 0; k < 6; k++) { Map<String,Object> o = new LinkedHashMap<>(); o.put("x", bx[0] + 60 + k * 62.0); o.put("y", fy); o.put("w", k == 3 ? 1.5 : 0.9); o.put("to", 1.0); o.put("kind", (double) k); y.list("ldoors").add(o); }
    { List<Object> it1 = (List<Object>) ((Map<String,Object>) ((Map<String,Object>) ((List<Object>) y.d.get("layers")).get(1)).get("items")).get("beams"); Map<String,Object> bm = new LinkedHashMap<>(); bm.put("a", java.util.Arrays.asList(bx[0] + 100, fy - 30)); bm.put("b", java.util.Arrays.asList(bx[1] - 100, fy - 20)); bm.put("t", 6.0); bm.put("w", 0.0); it1.add(bm); }
    for (Object o : y.list("ldoors")) { Map<String,Object> m3 = (Map<String,Object>) o; int kk = (int) ((Number) m3.get("kind")).intValue(); }
    { List<Object> L3 = y.list("ldoors"); String[] ks = { "24", "25", "26", "27" }; for (int i = 0; i < L3.size() && i < 4; i++) ((Map<String,Object>) L3.get(i)).put("kind", Double.parseDouble(ks[i]) - 1); }
    y.zoom = 3.2; y.ox = 640 - 3.2 * ((bx[0] + 60 + 62 * 1.5)); y.oy = 360 - 3.2 * fy + 40; y.refresh(true); y.in = in; for (int i = 0; i < 6; i++) frame(); java.awt.image.BufferedImage im; { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); }
    javax.imageio.ImageIO.write(im, "png", new java.io.File("/tmp/doors.png")); System.out.println("frames ok " + fy);
  }
}
