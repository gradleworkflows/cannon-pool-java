import com.badlogic.gdx.utils.*; import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** the island as stacked z-layers: layer count, the harbour layer unchanged, footsteps in and out, shot per layer. IslandT outPrefix */
public class IslandT {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok " + what); }
  static void shot(PortScreen ps, String out) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, 0, 0, false, false, -1, k -> false);
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static void press(PortScreen ps, int key) { for (int i = 0; i < 20; i++) ps.step(1 / 60.0, k -> k == key); ps.step(0.3, k -> false); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen();
    for (String id : PortDef.list()) {
      ps.open(id); Island I = ps.isl; must(I.L >= 20 && I.L <= 40, id + " has " + I.L + " layers"); must(I.layer(I.hz) == ps.gen.h, id + " harbour layer is the strip");
      boolean land = false; for (int z = 0; z < I.L; z++) { double[] h = I.layer(z); if (h.length != ps.gen.h.length) must(false, "length"); for (double v : h) if (Double.isNaN(v)) must(false, "nan"); if (z != I.hz) { for (double v : h) if (v > 30) land = true; } }
      must(land, id + " has land on other layers");
      double[] f = I.layer(0), b = I.layer(I.L - 1); double mf = -1e9, mb = -1e9; for (double v : f) mf = Math.max(mf, v); for (double v : b) mb = Math.max(mb, v); must(mf < 5 && mb < 5, id + " falls to the sea at both ends " + mf + " " + mb);
      double d = 0; for (int z = 1; z < I.L; z++) { double[] p = I.layer(z - 1), q = I.layer(z); for (int i = 0; i < p.length; i++) if (Math.abs(p[i] - q[i]) > d) { d = Math.abs(p[i] - q[i]); System.out.println("z " + z + " i " + i + " " + (int) p[i] + " -> " + (int) q[i] + " base " + (int) ps.gen.h[i]); } } must(d < 60, id + " neighbouring layers differ by at most " + (int) d);
    }
    ps.open("aurelia"); Island I = ps.isl; ps.capX = ps.def.origin + 1500; ps.step(0.1, k -> false); must(ps.capZ == I.hz, "starts on the harbour layer");
    int z0 = ps.capZ; ps.step(1 / 60.0, k -> k == Input.Keys.W); System.out.println("after W z " + ps.capZ + " h " + ps.capH + " g " + I.walk(ps.capX, ps.capZ)); must(ps.capZ == z0 + 1 || ps.capZ == z0, "one key press is one footstep " + z0 + " -> " + ps.capZ);
    for (int i = 0; i < 60; i++) press(ps, Input.Keys.W); System.out.println("deepest z " + ps.capZ); must(ps.capZ > z0 && ps.capZ < I.L, "walked inland");
    must(ps.near == null && ps.nearAction == null, "no doors off the harbour layer"); ps.camX = ps.capX - 640; shot(ps, a[0] + "_back.png");
    for (int i = 0; i < 80; i++) { press(ps, Input.Keys.S); if (i < 12) System.out.println("S z " + ps.capZ + " capH " + (int) ps.capH + " next " + (int) I.walk(ps.capX, ps.capZ - 1)); } must(ps.capZ <= z0, "walked back out " + ps.capZ); System.out.println("front z " + ps.capZ); shot(ps, a[0] + "_front.png");
    ps.capZ = I.hz; ps.capH = I.walk(ps.capX, ps.capZ); shot(ps, a[0] + "_harbour.png");
    System.out.println("ALL OK");
  }
}
