import cp.*; import cp.draw.*; import java.awt.image.BufferedImage;
/** FloorTilt type: how high the left and right ends of the carriage's wheels are above the deck line (0 = touching), facing right and left */
public class FloorTilt {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); int ty = Integer.parseInt(a[0]); Data.Cannon t = Data.CANNONS[ty];
    for (int f = 0; f < 2; f++) { int W = 1400, H = 900; SoftRaster sr = new SoftRaster(W, H); sr.clear(10, 200, 10); sr.view(W / 2, H / 2, 1); Batch2 b = new Batch2(); double bx = 700, by = 400; GfxShip.NOCRANE = true;
      GfxShip.cannon(b, bx, by, f == 0 ? -10 : 190, ty, 0, (x, y) -> new double[] { x, y }, 1, 0, -1, null); sr.draw(b, null); BufferedImage im = sr.image();
      int[] low = new int[W]; java.util.Arrays.fill(low, -1); for (int x = 0; x < W; x++) for (int y = H - 1; y >= 0; y--) { int c = im.getRGB(x, y); if (!((c >> 8 & 255) > 190 && (c >> 16 & 255) < 40)) { low[x] = y; break; } }
      StringBuilder sb = new StringBuilder(f == 0 ? "facing right, wheel bottoms left to right: " : "facing left,  wheel bottoms left to right: "); int lastx = -100; java.util.ArrayList<int[]> wh = new java.util.ArrayList<>();
      for (int x = 3; x < W - 3; x++) { if (low[x] < 0) continue; boolean peak = true; for (int d = -12; d <= 12; d++) if (x + d >= 0 && x + d < W && low[x + d] > low[x]) peak = false; if (peak && x - lastx > 12 && by - low[x] < 14) { wh.add(new int[] { x, (int) (by - low[x]) }); lastx = x; } }
      for (int[] w : wh) sb.append(" x" + (w[0] - 700) + ":" + w[1]);
      System.out.println(sb + "   (height of the lowest point of each eighth above the deck; 0 = on the deck)"); } }
}
