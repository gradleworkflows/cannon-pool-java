import cp.*; import cp.draw.*; import javax.imageio.ImageIO;
/** MalletAim out.png [zoom]: the Mallet's mortar at 40, 45, 50 degrees with its elevating screw */
public class MalletAim {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); double z = a.length > 1 ? Double.parseDouble(a[1]) : 2.4; int W = 1500, H = 560;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); double[] AIM = a.length > 2 ? new double[] { 45, 45, 45 } : new double[] { 40, 45, 50 }; double[] SCR = a.length > 2 ? new double[] { 1, 0.5, 0 } : new double[] { 0, 1, 0 };
    for (int k = 0; k < 3; k++) { Data.Cannon t = Data.CANNONS[9]; double bx = 250 + k * 500, by = 440;
      b.fill(new double[][] { { bx - 220, by }, { bx + 220, by }, { bx + 220, by + 30 }, { bx - 220, by + 30 } }, 90, 66, 44, 255);
      GfxShip.CRANE = 0; GfxShip.SCREW = SCR[k]; GfxShip.cannon(b, bx, by, -AIM[k], 9, 0, (x, y) -> new double[] { bx + (x - bx) * z, by + (y - by) * z }, z, 0, -1, null); }
    sr.draw(b, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
