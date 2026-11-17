import cp.*; import cp.draw.*; import java.awt.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** PropBench: the hand tools (res/art/carriages.json) at crew size, magnified:  PropBench out.png [zoom] */
public class PropBench {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); double z = a.length > 1 ? Double.parseDouble(a.length > 1 ? a[1] : "5") : 5; String out = a[0];
    String[] names = { "rammer", "sponge", "worm", "ladle", "pricker", "linstock", "handspike", "quadrant", "mallet", "ratchet_bar", "crank" }; double[] len = { 2.4, 2.4, 2.2, 2.2, 0.5, 1.4, 1.6, 0.4, 0.5, 2.0, 0.5 };
    int W = 1400, H = 80 + names.length * 70; SoftRaster sr = new SoftRaster(W, H); sr.clear(70, 60, 50); Batch2 b = new Batch2(); sr.view(W / 2, H / 2, 1); double ppm = Nav.CREW_PX / 1.75;
    for (int i = 0; i < names.length; i++) { double L = len[i] * ppm, D = 1.7; double y = 50 + i * 70;
      Carriage.drawAffine(b, names[i], L, D, 400, y, z, 0, 0, -z, 255, null); }
    sr.draw(b, null); BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setColor(Color.WHITE); for (int i = 0; i < names.length; i++) g.drawString(names[i] + "  " + len[i] + " m", 20, 54 + i * 70);
    ImageIO.write(im, "png", new java.io.File(out)); System.out.println("ok");
  }
}
