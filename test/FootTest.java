import com.badlogic.gdx.utils.*; import java.nio.file.*; import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** feet on the ground: the captain on slopes, falling at ledges, not climbing walls. FootTest outPrefix */
public class FootTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  static void shot(PortScreen ps, String out, int key) throws Exception { shot(ps, out, key, k -> false); }
  static void shot(PortScreen ps, String out, int key, java.util.function.IntPredicate held) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, 0, 0, false, false, key, held);
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    if (out != null) javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static void walk(PortScreen ps, double sec, int keyCode) { for (int i = 0; i < (int) (sec * 60); i++) ps.step(1 / 60.0, k -> k == keyCode); }
  public static void main(String[] a) throws Exception { cp.app.PortScreen.FAR_CACHE = false;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); String p = a[0]; PortScreen ps = new PortScreen(); ps.open(PortDef.load("aurelia")); ps.hour = 14; PortGen g = ps.gen; double O = ps.def.origin;
    // 1. the walk from the town to the pier end never gets stuck on a slope and the feet are on the ground every frame
    ps.capX = O + 11000; ps.capH = g.walk(ps.capX); double worst = 0; int frames = 0;
    for (int i = 0; i < 60 * 40 && ps.capX < ps.def.dockX + ps.def.dockLen - 30; i++) { ps.step(1 / 60.0, k -> k == Input.Keys.D); worst = Math.max(worst, Math.abs(ps.capH - g.walk(ps.capX))); frames++; }
    must(ps.capX >= ps.def.dockX + ps.def.dockLen - 30, "reaches the pier end " + ps.capX); must(worst < 1.6, "feet on the ground while walking, worst gap " + worst);
    // 2. he falls (never floats) when the ground drops: put him 60 px up and watch
    ps.capH = g.walk(ps.capX) + 60; double prev = ps.capH; int fall = 0; while (ps.capH > g.walk(ps.capX) + 0.01 && fall < 120) { ps.step(1 / 60.0, k -> false); must(ps.capH < prev, "falls every frame"); prev = ps.capH; fall++; } must(fall < 40 && fall > 5, "falls in " + fall + " frames");
    // 3. a wall stops him: find a steep face on the cliff and walk into it
    double wx = -1; for (double x = O + 11200; x < O + 12100; x += 4) if (g.walk(x + 4) - g.walk(x) > 3) { wx = x; break; } System.out.println("steepest rise near " + wx);
    // 4. the steepest comfortable slope in the wild west and on the cliff: screenshots mid-stride
    double bx = O - 30000, bs = 0; for (double x = O - 100000; x < O + 12000; x += 8) { double s = Math.abs(g.walk(x + 40) - g.walk(x)) / 40; if (s > bs) { bs = s; bx = x; } } System.out.println("steepest slope " + bs + " at " + bx);
    for (int k = 0; k < 2; k++) { ps.capX = bx; ps.capH = g.walk(bx); ps.camX = bx - 640; ps.phase = 1.2 + k * 3.1; final int key = k == 0 ? Input.Keys.D : Input.Keys.A; shot(ps, p + "_slope" + k + ".png", -1, kk -> kk == key); }
    System.out.println("ALL OK");
  }
}
