import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** GunCell out gunIndex aimDeg [zoom]: the gun as the game draws it (code-drawn parts such as the mortar's screw and quoin included, no crane), on two flat colours (out_a.png, out_b.png) so a tool can lift it off the background */
public class GunCell {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int gi = Integer.parseInt(a[1]); double aim = Double.parseDouble(a[2]), z = a.length > 3 ? Double.parseDouble(a[3]) : 1.0; int W = 900, H = 520; GfxShip.NOCRANE = true;
    String[] nm = { "_a", "_b" }; int[][] bg = { { 255, 0, 255 }, { 0, 255, 0 } };
    for (int k = 0; k < 2; k++) {
      SoftRaster sr = new SoftRaster(W, H); sr.clear(bg[k][0], bg[k][1], bg[k][2]); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); double bx = W / 2.0 - 60, by = H * 0.72;
      GfxShip.CRANE = 0; GfxShip.SCREW = 0; GfxShip.cannon(b, bx, by, -aim, gi, 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null);
      sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0] + nm[k] + ".png")); }
    System.out.println("ok"); } }
