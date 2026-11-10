import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** SplashShot out.png : a row of cannonball splashes (size / speed / type / angle) at a few moments, software render */
public class SplashShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art");
    // {vx, vy, r, kind, blastR}
    double[][] C = { { 150, 500, 11, 0, 0 }, { 300, 1100, 11, 0, 0 }, { 400, 1600, 11, 0, 0 }, { 300, 1100, 20, 0, 0 }, { 500, 1500, 9, 1, 0 }, { 200, 900, 14, 2, 120 }, { 1000, 180, 11, 0, 0 }, { 600, 1300, 24, 0, 0 } };
    float[] T = { 0.18f, 0.45f, 0.9f };
    BufferedImage out = new BufferedImage(C.length * 220, T.length * 260, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics(); g.setColor(new java.awt.Color(60, 90, 130)); g.fillRect(0, 0, out.getWidth(), out.getHeight());
    for (int ti = 0; ti < T.length; ti++) for (int ci = 0; ci < C.length; ci++) {
      Fx.shots.clear(); double[] c = C[ci]; Fx.splash(110, 200, c[0], c[1], c[2], (int) c[3], c[4]);
      Batch2 top = new Batch2(), add = new Batch2(); float t = 0; while (t < T[ti]) { Fx.step(1 / 60.0); t += 1 / 60f; }
      Fx.draw(top, add);
      SoftRaster sr = new SoftRaster(220, 260); sr.clear(70, 105, 145); sr.view(110, 130, 1); sr.draw(top, null); sr.draw(add, null, 1, true);
      BufferedImage im = sr.image(); g.drawImage(im, ci * 220, ti * 260, null);
      g.setColor(new java.awt.Color(20, 50, 90)); g.fillRect(ci * 220, ti * 260 + 200, 220, 60); g.setColor(java.awt.Color.WHITE); g.drawString("v=" + (int) Math.hypot(c[0], c[1]) + " r=" + (int) c[2] + " k=" + (int) c[3], ci * 220 + 6, ti * 260 + 14);
    }
    ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
