import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** MouthShot out.png type aim: the gun with its muzzle point (yellow) and trunnion (red) */
public class MouthShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int ty = Integer.parseInt(a[1]); double aim = Double.parseDouble(a[2]), z = 2.4; int W = 700, H = 700;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); Data.Cannon t = Data.CANNONS[ty]; double bx = 250, by = 560;
    b.fill(new double[][] { { 0, by }, { W, by }, { W, by + 30 }, { 0, by + 30 } }, 90, 66, 44, 255);
    GfxShip.CRANE = a.length > 3 ? Double.parseDouble(a[3]) : 0.5; GfxShip.cannon(b, bx, by, aim, ty, 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null);
    double tl = t.len * z, px = bx, py = by - t.ph() * z, r = Math.toRadians(aim), mx = GfxShip.MOUTH[0], my = GfxShip.MOUTH[1];
    b.fill(new double[][] { { mx - 4, my - 4 }, { mx + 4, my - 4 }, { mx + 4, my + 4 }, { mx - 4, my + 4 } }, 255, 230, 0, 255);
    b.fill(new double[][] { { px - 4, py - 4 }, { px + 4, py - 4 }, { px + 4, py + 4 }, { px - 4, py + 4 } }, 255, 0, 0, 255);
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
