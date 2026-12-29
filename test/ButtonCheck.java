import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
/** ButtonCheck: click every button of several editor states; list the ones whose click changes nothing (no design change, no tool change, no message) */
public class ButtonCheck {
  static Yard y; static YIn in; static Ui ui = new Ui(); static Object ig;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static Object get(Object o, Class<?> c, String f) throws Exception { Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(o); }
  static void setup(String sc) throws Exception {
    List<Dsg.Ship> sh = Dsg.shipsFromText(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))), "b", new int[1]);
    Method m = Yard.class.getDeclaredMethod("loadShip", Map.class, String.class); m.setAccessible(true); m.invoke(y, sh.get(0).design, "Loaded"); for (int i = 0; i < 4; i++) frame();
    ig = get(y, Yard.class, "ig"); Class<?> yb = Class.forName("cp.yard.YardBase"); String[] p = sc.split(":");
    switch (p[0]) {
      case "bands": y.setTool("bands"); yb.getDeclaredField("band").set(y, 0); Field ft = Class.forName("cp.yard.YardPanel").getDeclaredField("bandTab"); ft.setAccessible(true); ft.setInt(y, Integer.parseInt(p[1])); break;
      case "mount": y.setTool("mount"); yb.getDeclaredField("selMount").set(y, 3); break;
      case "win": y.setTool("win"); yb.getDeclaredField("win").set(y, 0); break;
      case "edit": y.setTool("edit"); yb.getDeclaredField("sel").set(y, 0); break;
      case "in": y.interiorOn(); Method sm = ig.getClass().getDeclaredMethod("setMode", String.class); sm.setAccessible(true); sm.invoke(ig, p[2]); Field tf = ig.getClass().getDeclaredField("tool"); tf.setAccessible(true); tf.set(ig, p[1]); break;
    }
    Class<?> pc = Class.forName("cp.yard.Palette"); Field po = pc.getDeclaredField("open"); po.setAccessible(true); po.set(null, ""); Field pl = pc.getDeclaredField("lastCur"); pl.setAccessible(true); pl.set(null, ""); for (int i = 0; i < 5; i++) frame();
  }
  static String state() throws Exception { Class<?> yb = Class.forName("cp.yard.YardBase"); Field fm = yb.getDeclaredField("flashMsg"); fm.setAccessible(true); Field ft = ig.getClass().getDeclaredField("tool"); ft.setAccessible(true); Field on = ig.getClass().getDeclaredField("on"); on.setAccessible(true);
    Field po = Class.forName("cp.yard.Palette").getDeclaredField("open"); po.setAccessible(true); return po.get(null) + "|" + y.snap() + "|" + y.tool + "|" + y.ws + "|" + ft.get(ig) + "|" + on.get(ig) + "|" + fm.get(y) + "|" + texts(); }
  static int texts() { int h = 7; for (Ui.Text t : ui.texts) h = h * 31 + (t.s == null ? 0 : t.s.hashCode()); return h; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final String starter = new String(Files.readAllBytes(Paths.get("/tmp/hulltest.json")));
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); for (int i = 0; i < 6; i++) frame();
    String[] scs = a.length > 0 ? a : new String[] { "bands:0", "bands:1", "bands:2", "bands:3", "bands:4", "mount", "win", "edit", "in:deck:build", "in:beam:build", "in:gun:build", "in:room:rooms", "in:open:rooms" };
    int total = 0, dead = 0;
    for (String sc : scs) {
      setup(sc); Yui.TRACE = new ArrayList<>(); frame(); List<Object[]> bs = Yui.TRACE; Yui.TRACE = null; List<Object[]> uniq = new ArrayList<>(); for (Object[] b : bs) uniq.add(b);
      System.out.println("== " + sc + ": " + uniq.size() + " buttons");
      for (int i = 0; i < uniq.size(); i++) { Object[] b = uniq.get(i); String lab = (String) b[0]; if (lab.contains("Delete") || lab.contains("Close ALL") || lab.contains("BACK TO") || lab.contains("NEW") || lab.contains("SET SAIL") || lab.contains("LOBBY") || lab.contains("GALLERY") || lab.contains("FORGE") || lab.contains("Flatten")) continue;
        setup(sc); Yui.TRACE = new ArrayList<>(); frame(); List<Object[]> bs2 = Yui.TRACE; Yui.TRACE = null; if (i >= bs2.size()) continue; Object[] bb = bs2.get(i); if (!((String) bb[0]).equals(lab)) continue;
        String before = state(); in.mx = (double) bb[1] + (double) bb[3] / 2; in.my = (double) bb[2] + (double) bb[4] / 2; frame(); in.pressed = true; in.down = true; frame(); in.down = false; in.released = true; frame(); frame(); in.mx = in.my = -50; frame();
        total++; String after = state(); if (before.equals(after)) { dead++; System.out.println("   NO EFFECT: " + lab.replace('\n', ' ') + (Boolean.FALSE.equals(bb[5]) ? "   [partly outside its panel]" : "")); } }
    }
    System.out.println("clicked " + total + ", no effect " + dead); System.exit(0);
  }
}
