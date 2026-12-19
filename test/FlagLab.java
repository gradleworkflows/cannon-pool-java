import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.io.File;
/** contact sheet of the flags: every power's ensign in calm, breeze and gale, torn and holed, and a pennant; each as drawn on the cloth */
public class FlagLab {
  public static void main(String[] a) throws Exception {
    String out = a.length > 0 ? a[0] : "/tmp/flags"; new File(out).mkdirs();
    int cols = 8, W = 1280, H = 960; double[] apps = { 0.03, 0.12, 0.6 };
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 190, 225); sr.view(W / 2.0, H / 2.0, 1); FlagArt.PX = 1;
    Batch2 batch = new Batch2(); Gfx.Tf id = (x, y) -> new double[] { x, y };
    for (int row = 0; row < 3; row++) for (int f = 0; f < 8; f++) {
      Flag fl = new Flag(); fl.col = f; fl.hoist = 1; double app = apps[row];
      if (row == 2 && f % 2 == 1) { fl.tear = 0.6; fl.holes.add(new double[] { 0.4, 0.4, 0.2 }); fl.holes.add(new double[] { 0.7, 0.6, 0.12 }); }
      double ox = 60 + f * 155, oy = 40 + row * 190; double Hh = 110;
      FlagCloth c = new FlagCloth(ox, oy, Hh * 1.5, Hh, app, 0.3 + f * 0.1, fl.seed); c.hx = ox; c.hy = oy;
      Gfx.poly(batch, new double[][] { { ox - 3, oy - 10 }, { ox + 3, oy - 10 }, { ox + 3, oy + 170 }, { ox - 3, oy + 170 } }, new double[] { 110, 80, 50 }, 255, id);
      FlagArt.draw(batch, c, fl, id);
    }
    for (int f = 0; f < 7; f++) { Flag fl = new Flag(); fl.col = f; fl.ensign = false; fl.hoist = 1; double ox = 60 + f * 170, oy = 640; FlagCloth c = new FlagCloth(ox, oy, 5 * 22, 22, 0.5, 0.2 + f, fl.seed); c.hx = ox; c.hy = oy; FlagArt.draw(batch, c, fl, id); }
    { Flag fl = new Flag(); fl.col = 4; fl.hoist = 0.5; double ox = 1100, oy = 700; FlagCloth c = new FlagCloth(ox, oy, 90, 60, 0.5, 0.2, fl.seed); c.hx = ox; c.hy = 640; FlagArt.draw(batch, c, fl, id); }
    sr.draw(batch, null); ImageIO.write(sr.image(), "png", new File(out + "/flags.png")); System.out.println("done");
  }
}
