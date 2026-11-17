import cp.*; import cp.draw.*; import java.awt.image.BufferedImage;
/** FloorProbe type: how far below the gun's mount (bx,by) the lowest drawn pixel of the gun and its carriage is, per tl */
public class FloorProbe {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); for (String s : a) { int ty = Integer.parseInt(s); Data.Cannon t = Data.CANNONS[ty]; int W = 1400, H = 900;
      SoftRaster sr = new SoftRaster(W, H); sr.clear(10, 200, 10); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); double bx = 700, by = 400;
      GfxShip.cannon(b, bx, by, -20, ty, 0, (x, y) -> new double[] { x, y }, 1, 0, -1, null); sr.draw(b, null); BufferedImage im = sr.image(); int low = -1, left = W, right = 0;
      for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int c = im.getRGB(x, y); if (((c >> 8) & 255) < 190 || (c >> 16 & 255) > 40) { low = Math.max(low, y); left = Math.min(left, x); right = Math.max(right, x); } }
      System.out.println("type " + ty + " tl " + t.len + " wid " + t.wid + " ph " + t.ph() + " lowest " + (low - by) + " below the mount; x from " + (left - bx) + " to " + (right - bx)); } }
}
