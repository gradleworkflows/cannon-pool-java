import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** CraneSweep out.png type phase: the gun at its lowest, middle and highest elevation, facing right and left, level and heeled, with the crane at one phase: the shot must never look cut before it is pushed in */
public class CraneSweep {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int ty = Integer.parseInt(a[1]); double ph = Double.parseDouble(a[2]), z = 1.0; Data.Cannon t = Data.CANNONS[ty]; int W = 1800, H = 900;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2();
    double[] els = { t.eMin(), (t.eMin() + t.eMax()) / 2, t.eMax() }; double[] tilt = { 0, 9, -9 };
    for (int r = 0; r < 4; r++) for (int k = 0; k < 3; k++) {
      boolean left = r % 2 == 1; double tl = Math.toRadians(tilt[(r / 2) * 1 + (r / 2)]), ux = Math.sin(tl), uy = -Math.cos(tl), bx = 300 + k * 600, by = 190 + r * 215;
      double aim = left ? 180 + els[k] : -els[k];
      double ex = -uy, ey = ux; b.fill(new double[][] { { bx - ex * 280, by - ey * 280 }, { bx + ex * 280, by + ey * 280 }, { bx + ex * 280 - ux * 6, by + ey * 280 - uy * 6 }, { bx - ex * 280 - ux * 6, by - ey * 280 - uy * 6 } }, 90, 66, 44, 255);      // the deck line: through the mount, along the deck
      final double fx = bx, fy = by; GfxShip.CRANE = ph; GfxShip.cannon(b, bx, by, aim, ty, 0, (x, y) -> new double[] { x, y }, z, ux, uy, null); }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
