import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** RodmanAngles out.png: the 20-inch Rodman at +25, 0 and -6 degrees with a level line and the limit line from the trunnion */
public class RodmanAngles {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); double z = 1.3; int W = 1500, H = 460;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2();
    double[] el = { 25, 0, -6 };
    for (int k = 0; k < 3; k++) { double bx = 230 + k * 500, by = 330; Data.Cannon t = Data.CANNONS[11];
      b.fill(new double[][] { { bx - 230, by }, { bx + 230, by }, { bx + 230, by + 30 }, { bx - 230, by + 30 } }, 90, 66, 44, 255);
      final double fx = bx, fy = by; GfxShip.cannon(b, bx, by, -el[k], 11, 0, (x, y) -> new double[] { fx + (x - fx) * z, fy + (y - fy) * z }, z, 0, -1, null);
      double py = by - t.ph() * z, ex = bx + 420 * Math.cos(Math.toRadians(el[k])), ey = py - 420 * Math.sin(Math.toRadians(el[k]));
      b.fill(new double[][] { { bx, py - 1 }, { bx + 420, py - 1 }, { bx + 420, py + 1 }, { bx, py + 1 } }, 255, 255, 255, 200);
      double nx = -Math.sin(Math.toRadians(el[k])), ny = -Math.cos(Math.toRadians(el[k]));
      b.fill(new double[][] { { bx + nx * 1.5, py + ny * 1.5 }, { ex + nx * 1.5, ey + ny * 1.5 }, { ex - nx * 1.5, ey - ny * 1.5 }, { bx - nx * 1.5, py - ny * 1.5 } }, 255, 210, 60, 230); }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
