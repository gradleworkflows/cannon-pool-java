import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** CraneAim out.png [zoom]: the Mallet's mortar and the Rodman with their cranes at lift 0, .5, 1 */
public class CraneAim {
  static double AIM = 50; public static void main(String[] a) throws Exception { if (a.length > 3) AIM = Double.parseDouble(a[3]);
    Art.load("res/art"); Weapon.load(); double z = a.length > 1 ? Double.parseDouble(a[1]) : 2.2; int W = 2400, H = 640;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2();
    int[] types = { 9, 11 }; String[] cr = { "crane_mallet", "crane_rodman" };
    for (int r = 0; r < 2; r++) for (int k = 0; k < 5; k++) { Data.Cannon t = Data.CANNONS[types[r]]; double bx = 250 + k * 460, by = 270 + r * 290;
      b.fill(new double[][] { { bx - 220, by }, { bx + 220, by }, { bx + 220, by + 30 }, { bx - 220, by + 30 } }, 90, 66, 44, 255);
      double[] PH = a.length > 2 ? new double[] { .52, .6, .66, .72, .78 } : new double[] { 0, .12, .4, .65, .85 }; GfxShip.CRANE = PH[k]; GfxShip.cannon(b, bx, by, r == 1 ? -25 : -AIM, types[r], 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null);
    }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
