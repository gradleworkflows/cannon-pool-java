import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the cutaway side view: YardPanelShot out.png [ship] [zoomSteps] */
public class YardPanelShot {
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
    java.lang.reflect.Method st = null; for (java.lang.reflect.Method mm : Yard.class.getMethods()) if (mm.getName().equals("setTool") && mm.getParameterCount() == 1) st = mm; if (st == null) for (Class<?> c = Yard.class; c != null && st == null; c = c.getSuperclass()) for (java.lang.reflect.Method mm : c.getDeclaredMethods()) if (mm.getName().equals("setTool") && mm.getParameterCount() == 1) st = mm; st.setAccessible(true);
    String[] tools = a[1].split(","); java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(300 * tools.length, 440, 1); java.awt.Graphics2D g = out.createGraphics();
    for (int i = 0; i < tools.length; i++) { String[] tv = tools[i].split(":"); st.invoke(y, tv[0]); if (tv.length > 1) { java.lang.reflect.Field f = null; for (Class<?> c = Yard.class; c != null && f == null; c = c.getSuperclass()) try { f = c.getDeclaredField(tv[1]); } catch (NoSuchFieldException e) {} f.setAccessible(true); f.setInt(y, Integer.parseInt(tv[2])); }
      for (int k = 0; k < 4; k++) frame(); java.awt.image.BufferedImage fr = frame(); g.drawImage(fr.getSubimage(975, 36, 300, 440), 300 * i, 0, null); }
    javax.imageio.ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
