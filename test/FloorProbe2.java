import cp.*; import cp.draw.*; import java.awt.image.BufferedImage;
/** FloorProbe2 type up_x up_y left: lowest row of the crane (brown) against the lowest row of the carriage, measured along the deck */
public class FloorProbe2 {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int ty = Integer.parseInt(a[0]); double ux = Double.parseDouble(a[1]), uy = Double.parseDouble(a[2]); boolean left = a.length > 3; Data.Cannon t = Data.CANNONS[ty]; int W = 1400, H = 900;
    SoftRaster sr = new SoftRaster(W, H); sr.clear(10, 200, 10); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); double bx = 700, by = 400;
    GfxShip.CRANE = 0; GfxShip.cannon(b, bx, by, left ? 200 : -20, ty, 0, (x, y) -> new double[] { x, y }, 1, ux, uy, null); sr.draw(b, null); BufferedImage im = sr.image(); double lowW = -1e9, lowO = -1e9;
    for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int c = im.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, bl = c & 255; if (g > 190 && r < 40) continue; double h = (x - bx) * ux + (y - by) * uy;      // height above the mount along the deck's up
      boolean wood = r > 90 && r - bl > 45 && g > 50 && g < 120 && r > g + 20; if (wood) lowW = Math.max(lowW, -h); else lowO = Math.max(lowO, -h); }
    System.out.println("crane wood lowest " + (-lowW) + " other (gun, carriage) lowest " + (-lowO) + "   (height above the mount along up; negative = below)"); }
}
