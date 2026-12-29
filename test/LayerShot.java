import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cutaway side view: YardModeShot out.png [ship] [zoomSteps] */
public class LayerShot {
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
    if (System.getenv("STATIONS") != null) { cp.yard.Stations.generate(y, Integer.parseInt(System.getenv("STATIONS")), 2); if (System.getenv("BOXCASTLE") != null) { for (Object so : cp.yard.Stations.list(y)) { java.util.Map<String,Object> sm = (java.util.Map<String,Object>) so; if (!Boolean.TRUE.equals(sm.get("castle"))) continue; java.util.List<Object> pf = (java.util.List<Object>) sm.get("prof"); double mx = 0; for (Object po : pf) mx = Math.max(mx, ((double[]) ((java.util.List<Object>) null == null ? cp.yard.Js.pt(po) : null))[1]); for (int ii = 0; ii < pf.size(); ii++) { double[] q = cp.yard.Js.pt(pf.get(ii)); pf.set(ii, cp.yard.Js.pt(q[0], mx)); } } } y.refresh(true); }
    java.util.Map<String,Object> dd = y.d; cp.yard.Lay.make(dd, new double[] { 160, 100, 0 }); if (!a[0].equals("-1")) y.interiorOn(); for (int i = 0; i < 4; i++) frame();
    if (!a[0].equals("-1") && System.getenv("NOCASTLE") == null) { cp.yard.Lay.setCastle(dd, 1, true); cp.yard.Lay.setActive(dd, 1); } y.refresh(true); int nb = y.count("blocks"); y.refresh(true);
    System.out.println("castle layer blocks: " + nb + " -> " + y.count("blocks") + "   centre blocks: " + ((java.util.List<?>) dd.get("blocks")).size() + "   role " + cp.yard.Lay.role(dd, 1));
    if (a[1].startsWith("plans")) a[1] = "0.3,0," + cp.yard.Plans.boxCy(0); String[] zz = a[1].split(","); if (!a[0].equals("-1")) cp.yard.Lay.setActive(dd, Integer.parseInt(a[0])); y.refresh(true); y.cutaway = System.getenv("CUTAWAY") != null; cp.draw.GfxShip.STOW = System.getenv("STOW") != null; if (System.getenv("PLANS") != null) { y.tool = "edit"; try { java.lang.reflect.Field fv = cp.yard.YardBase.class.getDeclaredField("view"); } catch (Exception e) {} } y.zoom = Double.parseDouble(zz[0]); y.ox = 580 - Double.parseDouble(zz[1]) * y.zoom; y.oy = 360 - Double.parseDouble(zz[2]) * y.zoom;
    if (System.getenv("FARWALL") != null) { try { java.lang.reflect.Field fg = y.getClass().getDeclaredField("ig"); fg.setAccessible(true); Object ig = fg.get(y); java.lang.reflect.Field ff = ig.getClass().getDeclaredField("farWall"); ff.setAccessible(true); ff.setBoolean(ig, true); } catch (Exception e) { e.printStackTrace(); } }
    System.out.println("light " + y.td.lightStr + " " + y.td.lightEl + " lit=" + cp.draw.HullLight.of(y.td)); System.out.println("design mounts " + y.count("mounts") + " td mounts " + y.td.mounts.size() + " root list " + ((java.util.List<?>) dd.get("mounts")).size());
    for (int i = 0; i < 6; i++) frame(); javax.imageio.ImageIO.write(frame(), "png", new java.io.File(a[2])); System.exit(0);
  }
}
