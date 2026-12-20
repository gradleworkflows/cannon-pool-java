import cp.draw.*;
/** close-up of the flail chain and ball, still and in a fast swing (motion blur): ChainShot out.png */
public class ChainShot { public static void main(String[] a) throws Exception {
    Art.load("res/art"); double mpx = 800, len = 0.32, ballR = 0.075; Batch2 b = new Batch2();
    for (int v = 0; v < 2; v++) {
      Chain.State s = new Chain.State(); int n = Math.max(4, (int) Math.round(len / 0.055)); double seg = len * mpx / n; s.x = new double[n + 1]; s.y = new double[n + 1];
      for (int i = 0; i <= n; i++) { double t = i / (double) n; s.x[i] = 100 + v * 380 + (t - 1) * len * mpx * 0.35 - 50; s.y[i] = 150 + (t - 1) * len * mpx * 0.9; }
      s.bvx = v == 1 ? 24 : 0; s.bvy = v == 1 ? 9 : 0; Chain.paint(b, s, mpx, ballR, 255, 255, 255, 255);
    }
    SoftRaster sr = new SoftRaster(760, 300); sr.clear(150, 200, 235); sr.view(380, 150, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
