import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.io.File;
/** contact sheet of the flags: every power's ensign in calm, breeze and gale, torn and holed, and a pennant; each as drawn on the cloth */
public class FlagLab {
  public static void main(String[] a) throws Exception {
    String out = a.length > 0 ? a[0] : "/tmp/flags"; new File(out).mkdirs();
    int cols = 8, W = 1280, H = 960; double[] apps = { 0.03, 0.2, 1.0 };
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 190, 225); sr.view(W / 2.0, H / 2.0, 1); FlagArt.PX = 1;
    Batch2 batch = new Batch2(); Gfx.Tf id = (x, y) -> new double[] { x, y };
    for (int row = 0; row < 3; row++) for (int f = 0; f < 8; f++) {
      Flag fl = new Flag(); fl.col = f; fl.hoist = 1; double app = apps[row]; double Hh = 15, Wd = 22.5; FlagSim sm = new FlagSim(Wd, Hh, true, 1); fl.sim = sm; double t = 0;
      for (int k = 0; k < 400; k++) { t += 0.011; sm.step(0.011, app, 0, t); }
      if (row == 2 && f % 2 == 1) { sm.hit(0.4, 0.4, 0.12); sm.hit(0.7, 0.6, 0.07); fl.holes.add(new double[] { 0.4, 0.4, 0.12 }); for (int k = 0; k < 700; k++) { t += 0.011; sm.step(0.011, app, 0, t); } }
      double ox = 60 + f * 155, oy = 40 + row * 190;
      FlagCloth c = new FlagCloth(sm, ox, oy, t, 110 / 15.0); c.hx = ox; c.hy = oy;
      Gfx.poly(batch, new double[][] { { ox - 3, oy - 10 }, { ox + 3, oy - 10 }, { ox + 3, oy + 170 }, { ox - 3, oy + 170 } }, new double[] { 110, 80, 50 }, 255, id);
      FlagArt.draw(batch, c, fl, id);
    }
    for (int f = 0; f < 7; f++) { Flag fl = new Flag(); fl.col = f; fl.ensign = false; fl.hoist = 1; double ox = 60 + f * 170, oy = 640; FlagCloth c = new FlagCloth(ox, oy, 5 * 22, 22, 0.5, 0.2 + f, fl.seed); c.hx = ox; c.hy = oy; FlagArt.draw(batch, c, fl, id); }
    { Flag fl = new Flag(); fl.col = 4; fl.hoist = 0.5; double ox = 1100, oy = 700; FlagCloth c = new FlagCloth(ox, oy, 90, 60, 0.5, 0.2, fl.seed); c.hx = ox; c.hy = 640; FlagArt.draw(batch, c, fl, id); }
    sr.draw(batch, null); ImageIO.write(sr.image(), "png", new File(out + "/flags.png")); System.out.println("done");
  }
}
