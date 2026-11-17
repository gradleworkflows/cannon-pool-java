import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** CraneShot out.png [zoom]: the Mallet's mortar and the Rodman with their cranes at lift 0, .5, 1 */
public class CraneShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); double z = a.length > 1 ? Double.parseDouble(a[1]) : 2.2; int W = 1500, H = 640;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2();
    int[] types = { 9, 11 }; String[] cr = { "crane_mallet", "crane_rodman" };
    for (int r = 0; r < 2; r++) for (int k = 0; k < 3; k++) { Data.Cannon t = Data.CANNONS[types[r]]; double bx = 250 + k * 460, by = 270 + r * 290;
      b.fill(new double[][] { { bx - 230, by }, { bx + 230, by }, { bx + 230, by + 30 }, { bx - 230, by + 30 } }, 90, 66, 44, 255);
      double ph = 0; GfxShip.cannon(b, bx, by, -60, types[r], 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null);
      Carriage.draw(b, cr[r], t.len * z, t.wid * z, k * 0.5, bx, by, 1, 0, -1, null, 255, null); }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
