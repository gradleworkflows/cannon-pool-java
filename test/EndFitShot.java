import cp.draw.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** the rope end fittings side by side: EndFitShot out.png */
public class EndFitShot {
  public static void main(String[] a) throws Exception {
    int W = 1500, H = 520; BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); final Graphics2D G = out.createGraphics(); G.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    G.setColor(new Color(44, 36, 30)); G.fillRect(0, 0, W, H);
    Painter pt = new Painter() {
      public void fill(double[][] P, double r, double gg, double b, double al) { Path2D.Double pa = new Path2D.Double(); pa.moveTo(P[0][0], P[0][1]); for (int i = 1; i < P.length; i++) pa.lineTo(P[i][0], P[i][1]); pa.closePath(); G.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, al / 255)))); G.setColor(new Color((int) Math.max(0, Math.min(255, r)), (int) Math.max(0, Math.min(255, gg)), (int) Math.max(0, Math.min(255, b)))); G.fill(pa); }
      public void tex(double[][] P, String key, double r, double gg, double b, double al, double[] m) { fill(P, r, gg, b, al); } };
    double t1 = 7; String[] names = { "eye splice", "block", "tackle", "belaying pin", "bowline" };
    for (int i = 0; i < 5; i++) {
      double x = 150 + i * 300; G.setComposite(AlphaComposite.SrcOver); G.setColor(new Color(110, 80, 52)); G.fillRect((int) x - 140, 440, 280, 70);       // the hull side
      GfxMast.rp(pt, x, 440, x + 20, 40, t1, GfxMast.SH_T, 255, 0.2);
      GfxMast.endFit(pt, new double[] { x, 440 }, new double[] { x + 20, 40 }, 3 + i, 255, t1, 1, 0, true, false);
      G.setColor(Color.WHITE); G.setComposite(AlphaComposite.SrcOver); G.drawString(names[i], (int) x - 30, 30);
    }
    ImageIO.write(out, "png", new File(a[0]));
  }
}
