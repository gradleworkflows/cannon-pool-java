import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** drives the interior editor headless:  IntShot out_prefix [ship index] */
public class IntShot {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void key(char c) { in.edge.add((int) c); frame(); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static int n(String k) { return y.count(k); }
  static double[] sc(double x, double yy) { return y.dtf(x, yy); }
  public static void main(String[] a) throws Exception {
    pre = a[0]; int idx = a.length > 1 ? Integer.parseInt(a[1]) : 0; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").get(idx).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    check("nothing is placed automatically: beds " + n("beds") + ", stairs " + n("stairs"), n("beds") == 0 && n("stairs") == 0);
    check("a ship without stairs cannot sail", !y.canSailNow()); Quarters.auto(y.d); y.refresh(false); frame();   // (test setup only)
    boolean[] ok = { true }; String t = y.infoText(ok); check("main editor says nothing about quarters when they are fine", !t.contains("CREW QUARTERS:")); check("with quarters it can sail", y.canSailNow());
    y.interiorOn(); frame(); frame(); check("interior mode on", y.interiorIsOn()); y.fitView(); frame(); shot("1_auto");
    // remember one bed and the stair that reaches the top deck, then clear the quarters
    Map<String, Object> bed0 = Js.O(Js.clone(y.item("beds", 0))), stairTop = null; for (Object o : Js.L(y.d.get("stairs"))) { Map<String, Object> m = Js.O(o); if (stairTop == null || Js.n(m, "y1", 0) < Js.n(stairTop, "y1", 0)) stairTop = Js.O(Js.clone(m)); }
    y.undo(); y.undo();
    y.d.put("beds", new ArrayList<Object>()); y.d.put("stairs", new ArrayList<Object>()); y.refresh(false); frame();
    check("with no stairs the ship cannot sail", !y.canSailNow()); t = y.infoText(ok); check("the info says why", t.contains("CREW QUARTERS:") && t.contains("staircase")); shot("2_empty");
    // tool: bunk bed at the remembered place
    y.interiorTool("bed"); double[] bs = sc(Js.n(bed0, "x", 0) + 3, Js.n(bed0, "y", 0) - 4); click(bs[0], bs[1]); System.out.println("   bed flash: " + y.flashMsg);
    check("bed tool places a bunk bed", n("beds") == 1); check("a bed with no stairs blocks sailing", !y.canSailNow());
    click(bs[0], bs[1]); check("a second bed on the same spot is refused", n("beds") == 1);
    // tool: stairs from the remembered stair
    y.interiorTool("stair"); double[] fa = sc(Js.n(stairTop, "x0", 0), Js.n(stairTop, "y0", 0) - 3), fb = sc(Js.n(stairTop, "x1", 0), Js.n(stairTop, "y1", 0) - 2); click(fa[0], fa[1]); click(fb[0], fb[1]); System.out.println("   stair flash: " + y.flashMsg);
    check("stair tool places the stair", n("stairs") == 1);
    Nav nv = new Nav(y.td); System.out.println("   stairOk " + Arrays.toString(nv.stairOk) + " anyTop " + nv.anyTopStair + " bedOk " + Arrays.toString(nv.bedOk) + " problem: " + nv.problem());
    shot("3_built");
    // select + move the stair end, delete, undo
    y.interiorTool("sel"); Design.Stair sx = y.td.stairs.get(0); System.out.println("   stairs " + y.td.stairs.size() + " first " + sx.x0 + "," + sx.y0 + " -> " + sx.x1 + "," + sx.y1 + " bed " + y.td.beds.size() + " sel " + y.interiorSel()); double[] mid = null; for (double tt : new double[] { 0.5, 0.3, 0.7, 0.15, 0.85, 0.05, 0.95, 0.4, 0.6, 0.25, 0.75 }) { if (y.interiorSel().equals("stair0")) break; mid = sc(sx.x0 + (sx.x1 - sx.x0) * tt, sx.y0 + (sx.y1 - sx.y0) * tt); click(mid[0], mid[1]); System.out.println("   sel try " + tt + " -> " + y.interiorSel() + " at " + (int) mid[0] + "," + (int) mid[1]); if (y.interiorSel().equals("stair0")) break; } check("select picks the stair", y.interiorSel().equals("stair0"));
    key((char) 46); check("Delete removes it", n("stairs") == 0); y.undo(); check("undo brings it back", n("stairs") == 1);
    // too steep / flat stairs are refused
    y.undo(); y.interiorTool("stair"); double[] sa = sc(Js.n(stairTop, "x0", 0), Js.n(stairTop, "y0", 0) - 3), sb2 = sc(Js.n(stairTop, "x0", 0) + 2, Js.n(stairTop, "y1", 0)); click(sa[0], sa[1]); click(sb2[0], sb2[1]); check("a vertical ladder is refused: " + y.flashMsg, n("stairs") == 0);
    // deck tool: add a deck above the bed
    int nd = n("decks"); y.interiorTool("deck"); double[] ds = sc(Js.n(bed0, "x", 0), Js.n(bed0, "y", 0) - 102); click(ds[0], ds[1]); System.out.println("   deck flash: " + y.flashMsg); check("deck tool adds a deck (" + n("decks") + " vs " + nd + ")", n("decks") == nd + 1);
    int idk = n("decks") - 1; Map<String, Object> dk = y.item("decks", idk); double y0d = Js.n(dk, "y", 0);
    y.interiorTool("sel"); double[] dm = sc((Js.n(dk, "x0", 0) + Js.n(dk, "x1", 0)) / 2, y0d + 4); System.out.println("   decks before drag " + n("decks") + " sel " + y.interiorSel()); drag(dm[0], dm[1], dm[0], dm[1] - 20 * y.zoom); System.out.println("   decks after drag " + n("decks") + " flash " + y.flashMsg + " sel " + y.interiorSel()); check("dragging the deck moves it up: " + y0d + " -> " + Js.n(y.item("decks", idk), "y", 0), Js.n(y.item("decks", idk), "y", 0) < y0d);
    shot("4_deck");
    // auto button via undo chain: back to the start
    while (!y.undo.isEmpty() && y.snap().length() > 0 && n("decks") > nd) y.undo();
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
