import com.badlogic.gdx.utils.*; import java.nio.file.*; import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import java.awt.image.BufferedImage;
/** a baked layout must look like the procedural town; the JSON must round-trip. LayoutTest outPrefix */
public class LayoutTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  static void shot(PortScreen ps, String out, int key) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, 0, 0, false, false, key, k -> false);
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    if (out != null) javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception { cp.app.PortScreen.FAR_CACHE = false;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open("aurelia"); ps.layout = null;
    PortLayout LL = null; double[] xs = { 1500, 2900, 4300, 5700 }; for (int q = 0; q < xs.length; q++) xs[q] += ps.def.origin; double worst = 0;
    for (int k = 0; k < xs.length; k++) {
      ps.layout = null; ps.capX = xs[k]; ps.camX = xs[k] - 640; ps.step(0.02, kk -> false); ps.camX = xs[k] - 640; shot(ps, a[0] + "_proc" + k + ".png", -1);
      if (k == 0) { PortLayout L = PortLayout.bake(ps.def, ps.gen); String js = L.toJson(); PortLayout L2 = PortLayout.parse(js); must(L2.pieces.size() == L.pieces.size(), "round trip count"); must(L2.toJson().equals(js), "round trip text"); System.out.println("pieces " + L.pieces.size() + ", json " + js.length() + " bytes"); LL = L2; }
      ps.layout = LL; ps.capX = xs[k]; ps.camX = xs[k] - 640; shot(ps, a[0] + "_lay" + k + ".png", -1);
      BufferedImage p = javax.imageio.ImageIO.read(new java.io.File(a[0] + "_proc" + k + ".png")), q = javax.imageio.ImageIO.read(new java.io.File(a[0] + "_lay" + k + ".png")); long diff = 0; int n = 0;
      for (int y = 100; y < 640; y += 3) for (int x = 0; x < 1280; x += 3) { int c = p.getRGB(x, y), d = q.getRGB(x, y); int e = Math.abs(((c >> 16) & 255) - ((d >> 16) & 255)) + Math.abs(((c >> 8) & 255) - ((d >> 8) & 255)) + Math.abs((c & 255) - (d & 255)); if (e > 60) diff++; n++; }
      double fr = (double) diff / n; System.out.printf("spot %d: %.1f%% of pixels differ%n", k, fr * 100); worst = Math.max(worst, fr);
    }
    must(worst < 0.10, "layout looks like the procedural town (" + worst + ")"); System.out.println("ALL OK");
  }
}
