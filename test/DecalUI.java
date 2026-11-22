import cp.*; import cp.draw.*; import cp.app.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** DecalUI out_prefix : the forge screen driven by clicks, the numbers, casting, the calendar, saving, the shop's metals and the gun drawn on a ship */
public class DecalUI {
  static final double CXW = 306;
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(Ui u, String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(u.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    u.fitTexts(); for (Ui.Text t : u.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static final String SVG = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'><circle cx='50' cy='50' r='40' fill='none' stroke='#000' stroke-width='8'/><path d='M50 18 L58 42 L82 42 L62 56 L70 80 L50 65 L30 80 L38 56 L18 42 L42 42 Z' fill='#000'/></svg>";
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster R = Roster.R; R.newGame(); Shop.INFINITE = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Files.createDirectories(Paths.get("/tmp/decals")); Files.write(Paths.get("/tmp/decals/crest.svg"), SVG.getBytes());
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); }
      public String[] decalFiles() { return new String[] { "crest.svg" }; } public String decalText(String f) { try { return new String(Files.readAllBytes(Paths.get("/tmp/decals/" + f))); } catch (Exception e) { return null; } } public String decalFolder() { return "/tmp/decals"; } };
    in = new YIn(); y = new Yard(h); frame(); frame(); y.forgeOn(); frame(); click(84, 429); frame(); Forge.Gun g = Forge.GUNS.get(0);
    click(846, 548); frame(); shot(ui, "a_decor"); check("decor opens", y.forgeIsOn());
    // find the import button: files row at fy+20; try clicking where it should be
    for (int yy = 520; yy < 700; yy += 8) { click(330, yy); if (!g.decals.isEmpty()) break; }
    check("importing adds a picture: " + g.decals.size(), g.decals.size() == 1); frame(); shot(ui, "b_added");
    double x0 = g.decals.isEmpty() ? 0 : g.decals.get(0).x; drag(600, 200, 520, 220); frame(); if (!g.decals.isEmpty()) System.out.println("moved x " + x0 + " -> " + g.decals.get(0).x + " ang " + g.decals.get(0).ang); shot(ui, "c_moved");
    
    System.out.println("done " + g.decals.size());
  }
}
