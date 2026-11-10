import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** FireShot out.png : the flame of a burning ship at a few moments and sizes, software render (dark backdrop) */
public class FireShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); double[] SZ = { 0.5, 0.8, 1.15, 1.6 }; float[] T = { 0.6f, 1.5f, 3.5f, 6f };
    BufferedImage out = new BufferedImage(SZ.length * 260, T.length * 300, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics();
    for (int si = 0; si < SZ.length; si++) for (int ti = 0; ti < T.length; ti++) {
      Fx.shots.clear(); Batch2 top = new Batch2(), add = new Batch2(); float t = 0; while (t < T[ti]) { Fx.burn(130, 230, SZ[si], 1 / 60.0); Fx.step(1 / 60.0); t += 1 / 60f; }
      Fx.draw(top, add); SoftRaster sr = new SoftRaster(260, 300); sr.clear(24, 34, 52); sr.view(130, 150, 1); sr.draw(top, null); sr.draw(add, null, 1, true);
      BufferedImage im = sr.image(); g.drawImage(im, si * 260, ti * 300, null);
      g.setColor(new java.awt.Color(70, 46, 30)); g.fillRect(si * 260 + 60, ti * 300 + 232, 140, 40); g.setColor(java.awt.Color.WHITE); g.drawString("size " + SZ[si] + "  t=" + T[ti] + "s  live=" + Fx.live, si * 260 + 6, ti * 300 + 14);
    }
    ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
