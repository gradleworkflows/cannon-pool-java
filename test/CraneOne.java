import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** CraneOne out.png type phase elevation zoom: one gun with its crane, nothing else */
public class CraneOne {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int ty = Integer.parseInt(a[1]); double ph = Double.parseDouble(a[2]), el = Double.parseDouble(a[3]), z = Double.parseDouble(a[4]); int W = 1500, H = 760;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); double bx = 800, by = 690;
    b.fill(new double[][] { { 0, by }, { W, by }, { W, by + 12 }, { 0, by + 12 } }, 90, 66, 44, 255);
    GfxShip.CRANE = ph; GfxShip.cannon(b, bx, by, -el, ty, 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null);
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
