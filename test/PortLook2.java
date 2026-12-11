import com.badlogic.gdx.utils.*; import cp.*; import cp.yard.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
public class PortLook2 {
  static boolean ships = true;
  static void shot(PortScreen ps, String out) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, 0, 0, false, false, -1, k -> false);
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); if (ships) for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception { cp.app.PortScreen.FAR_CACHE = false;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); { com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m)); }
    ps.open(a[1]); if (System.getenv("SNOW") != null) { ps.snowStart = Double.parseDouble(System.getenv("SNOW")); Roster.R.lat = 0.08; } Island I = ps.isl; System.out.println("L " + I.L + " hz " + I.hz + " townL " + ps.def.townL + " townR " + ps.def.townR + " width " + ps.def.width);
    String p = a[0]; double[] xs = new double[a.length - 2]; for (int q = 2; q < a.length; q++) xs[q - 2] = Double.parseDouble(a[q]);
    for (int k = 0; k < xs.length; k++) { ps.capZ = ps.isl.hz; ps.capX = xs[k]; ps.camX = xs[k] - 640; ps.step(0.02, kk -> false); ps.camX = xs[k] - 640; shot(ps, p + "_" + k + ".png"); }
  }
}
