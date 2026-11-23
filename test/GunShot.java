import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** GunShot out.png gunIndex [zoom] [dir]: one gun on a deck at its own minimum, middle and maximum elevation, facing left or right */
public class GunShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int gi = Integer.parseInt(a[1]); double z = a.length > 2 ? Double.parseDouble(a[2]) : 2.4; double dir = a.length > 3 ? Double.parseDouble(a[3]) : 1; int W = 1500, H = 460;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); Data.Cannon gc = Data.CANNONS[gi]; double[] AIM = { gc.emin, (gc.emin + gc.emax) / 2, gc.emax };
    for (int k = 0; k < 3; k++) { double bx = 250 + k * 500, by = 380;
      b.fill(new double[][] { { bx - 220, by }, { bx + 220, by }, { bx + 220, by + 30 }, { bx - 220, by + 30 } }, 90, 66, 44, 255);
      GfxShip.CRANE = 0; GfxShip.SCREW = 0; GfxShip.cannon(b, bx, by, -AIM[k] * dir, gi, 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null); }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
