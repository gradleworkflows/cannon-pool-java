import cp.draw.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

/** draws the ratline grid (GfxMast.ladder) over a reference sketch: RatOverlay sketch.png out.png [alpha] */
public class RatOverlay {
  public static void main(String[] a) throws Exception {
    BufferedImage bg = ImageIO.read(new File(a[0])); int W = bg.getWidth(), H = bg.getHeight();
    boolean over = a.length < 3 || !a[2].equals("plain");
    BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); Graphics2D g = out.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g.setColor(Color.WHITE); g.fillRect(0, 0, W, H); if (over) { g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f)); g.drawImage(bg, 0, 0, null); g.setComposite(AlphaComposite.SrcOver); }
    final Graphics2D G = g;
    Painter pt = new Painter() {
      public void fill(double[][] P, double r, double gg, double b, double al) { Path2D.Double pa = new Path2D.Double(); pa.moveTo(P[0][0], P[0][1]); for (int i = 1; i < P.length; i++) pa.lineTo(P[i][0], P[i][1]); pa.closePath(); G.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, al / 255)))); G.setColor(new Color((int) Math.max(0, Math.min(255, r)), (int) Math.max(0, Math.min(255, gg)), (int) Math.max(0, Math.min(255, b)))); G.fill(pa); }
      public void tex(double[][] P, String key, double r, double gg, double b, double al, double[] m) { fill(P, r, gg, b, al); } };
    double sc = W / 490.0, w = Double.parseDouble(System.getProperty("w", "290")) * sc, th = Double.parseDouble(System.getProperty("th", "1")) * sc;
    int gc = Integer.parseInt(System.getProperty("gc", "10")); double gr = Double.parseDouble(System.getProperty("gr", "0"));
    GfxMast.ALLCOLS = true;
    // foot centre and head, in sketch pixels (x3): the columns of the plan stand at about x 520..1380 with the deadeyes' tops near y 620
    double fx = Double.parseDouble(System.getProperty("fx", "950")), fy = Double.parseDouble(System.getProperty("fy", "770")), hx = Double.parseDouble(System.getProperty("hx", "900")), hy = Double.parseDouble(System.getProperty("hy", "-400"));
    GfxMast.ladder(pt, new double[] { fx, fy }, new double[] { hx, hy }, w, 255, th, 1, 0, true, gc, gr);
    ImageIO.write(out, "png", new File(a[1]));
  }
}
