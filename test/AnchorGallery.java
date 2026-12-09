import cp.*; import cp.draw.*; import java.awt.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** AnchorGallery out.png : every kind of tackle drawn side by side (software render) */
public class AnchorGallery { public static void main(String[] a) throws Exception { Art.load("res/art"); int n = Anchors.ALL.length, W = 1500, H = 330; SoftRaster sr = new SoftRaster(W, H); sr.clear(190, 205, 220); Batch2 b = new Batch2(); double sc = 1.1;
    for (int i = 0; i < n; i++) { double x = 70 + i * (W - 100) / (double) n; double u = Anchors.of(i).px() * sc; AnchorDraw.draw(b, x, 60, 0, i, 255, 1, sc); }
    sr.view(W / 2.0, H / 2.0, 1); sr.draw(b, null); BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setColor(Color.BLACK); g.setFont(new Font("SansSerif", Font.PLAIN, 11));
    for (int i = 0; i < n; i++) { double x = 70 + i * (W - 100) / (double) n; String nm = Anchors.of(i).name; g.drawString(nm.length() > 18 ? nm.substring(0, 18) : nm, (int) x - 50, H - 12); }
    ImageIO.write(im, "png", new java.io.File(a[0])); } }
