import com.badlogic.gdx.utils.*; import java.nio.file.*; import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** the walkable port: screenshots at several places, walking, door actions. PortShot outPrefix */
public class PortShot {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  static void shot(PortScreen ps, String out, int key) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, 0, 0, false, false, key, k -> false);
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    if (out != null) javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static void walk(PortScreen ps, double sec, int keyCode) { for (int i = 0; i < (int) (sec * 60); i++) ps.step(1 / 60.0, k -> k == keyCode); }
  public static void main(String[] a) throws Exception { cp.app.PortScreen.FAR_CACHE = false;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); String p = a[0]; PortScreen ps = new PortScreen(); List<String> ids = PortDef.list(); must(ids.contains("aurelia"), "port list"); ps.open("aurelia"); { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m)); }
    must(Art.tex("port:P_tree_palm") != null && Art.tex("port:S_planks_a") != null, "port art registered");
    PortGen g = ps.gen; must(g.leftShore > 700 && g.leftShore < 1000, "left shore " + g.leftShore); must(g.rightShore > 3300 && g.rightShore < 400000, "right shore " + g.rightShore);
    for (PortDef.Bld b : ps.def.buildings) { double l = g.height(b.x - b.w / 2 + 4), r = g.height(b.x + b.w / 2 - 4); must(Math.abs(l - r) < 3, b.type + " plot is level " + l + " " + r); must(l > 20, b.type + " is on land"); }
    if (System.getenv("NIGHT") != null) ps.hour = 22; shot(ps, p + "_start.png", -1); System.out.println("hour " + ps.hour + " dark " + ps.dark()); System.out.println("moor " + ps.moorX + " half " + ps.shipHalf + " draft " + ps.shipDraft + " up " + ps.shipUp + " camMin " + ps.camMin + " dockX " + ps.def.dockX + " leftShore " + g.leftShore);
    ps.capX = ps.def.seaRight ? ps.def.dockX + ps.def.dockLen - 40 : ps.def.dockX + 40; ps.camX = ps.def.seaRight ? ps.capX - 900 : 0; ps.step(0.02, k -> false); ps.camX = ps.def.seaRight ? ps.capX - 900 : 0; shot(ps, p + "_pier.png", -1); must("sail".equals(ps.nearAction), "pier end offers sail");
    for (PortDef.Bld b : ps.def.buildings) if (b.action != null) {
      ps.capX = b.x - b.w / 2 + b.w * b.door; ps.camX = ps.capX - 640; ps.step(0.02, k -> false); ps.camX = Math.max(0, ps.capX - 640);
      must(b.action.equals(ps.nearAction), b.type + " door gives " + b.action + " got " + ps.nearAction);
      Ui ui = new Ui(); ps.dtOverride = 0.0; String act = ps.frame(ui, 0, 0, false, false, Input.Keys.E, k -> false); must(b.action.equals(act), "E at " + b.type + " -> " + act);
      shot(ps, p + "_" + b.type + ".png", -1); }
    if (System.getenv("SCAN") != null) { for (int k = 0; k < 8; k++) { ps.capX = ps.def.origin + 1500 + k * 1400; ps.camX = ps.capX - 640; ps.step(0.02, kk -> false); ps.camX = ps.capX - 640; shot(ps, p + "_scan" + k + ".png", -1); } }
    ps.capX = ps.def.origin + 1100; double x0 = ps.capX; walk(ps, 1, Input.Keys.D); must(ps.capX > x0 + 150, "walks right"); walk(ps, 1, Input.Keys.A); must(ps.capX < x0 + 40, "walks left");
    walk(ps, 120, Input.Keys.D); must(ps.capX <= (ps.def.seaRight ? ps.def.dockX + ps.def.dockLen : g.rightShore - 140), "stops at the end " + ps.capX); shot(ps, p + "_cliff.png", -1);
    if (ps.def.seaRight) { ps.capX = 900; ps.camX = 0; walk(ps, 5, Input.Keys.A); must(ps.capX >= g.leftShore - 130, "stops at the west shore " + ps.capX); shot(ps, p + "_west.png", -1); ps.capX = ps.def.origin - 20000; ps.camX = ps.capX - 640; ps.step(0.02, k -> false); ps.camX = ps.capX - 640; shot(ps, p + "_wild.png", -1); ps.capX = ps.def.origin + 11500; ps.camX = ps.capX - 640; ps.step(0.02, k -> false); ps.camX = ps.capX - 640; shot(ps, p + "_lh.png", -1); }
    else { walk(ps, 180, Input.Keys.A); must(ps.capX >= ps.def.dockX + 20, "stops at the pier end " + ps.capX); }
    // timing: a frame must be cheap
    ps.capX = ps.def.origin + 2000; ps.camX = ps.capX - 640; long t0 = System.nanoTime(); for (int i = 0; i < 60; i++) { Ui ui = new Ui(); ps.frame(ui, 0, 0, false, false, -1, k -> false); } System.out.println("frame ms " + (System.nanoTime() - t0) / 60e6);
    System.out.println("ALL OK");
  }
}
