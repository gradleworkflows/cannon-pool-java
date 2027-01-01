import cp.*; import cp.draw.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** CarriageBench: the carriage workbench. Renders res/art/carriages.json with the real wood and metal textures, for guns of several sizes, with the stand points marked.
 *  usage:  CarriageBench out.png [carriage] [zoom] [file]      (zoom 3..6; default carriage "truck"; file = another carriages json to try) */
public class CarriageBench {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); String out = a.length > 0 ? a[0] : "/tmp/carriage.png", name = a.length > 1 ? a[1] : "truck"; double z = a.length > 2 ? Double.parseDouble(a[2]) : 4;
    if (a.length > 3) Carriage.load(new String(Files.readAllBytes(Paths.get(a[3]))));
    if (!Carriage.has(name)) { System.out.println("no carriage " + name + "; have " + Carriage.names()); return; }
    int W = 1400, H = 560; SoftRaster sr = new SoftRaster(W, H); sr.clear(54, 42, 34); Batch2 b = new Batch2(); sr.view(W / 2, H / 2, 1);
    double[][] sizes = { { 26, 15 }, { 38, 8 }, { 50, 10 }, { 70, 14 } }; if (a.length > 4) { String[] q = a[4].split(","); sizes = new double[][] { { Double.parseDouble(q[0]), Double.parseDouble(q[1]) } }; } double x = 40; BufferedImage im0 = null;
    for (double[] s : sizes) {
      double L = s[0], D = s[1]; double px = x + L * 0.65 * z, py = 250;
      // the plank deck line
      b.fill(new double[][] { { x - 10, py + 1.55 * D * z }, { x + L * 1.4 * z, py + 1.55 * D * z }, { x + L * 1.4 * z, py + 1.55 * D * z + 14 }, { x - 10, py + 1.55 * D * z + 14 } }, 70, 52, 38, 255);
      // a barrel stand-in (a dark bronze cylinder with a ring) so the carriage is judged with a gun on it
      double bl = L * z, bw = D * z; boolean nb = System.getenv("NOBARREL") != null; if (!nb) b.fill(new double[][] { { px - 0.3 * bl, py - bw / 2 }, { px + 0.7 * bl, py - bw * 0.42 }, { px + 0.7 * bl, py + bw * 0.42 }, { px - 0.3 * bl, py + bw / 2 } }, 62, 66, 74, 255);
      Carriage.draw(b, name, L * z, D * z, px, py, 1, 0, -1, null, 255, null);
      if (!nb) b.fill(new double[][] { { px - 0.3 * bl, py - bw / 2 }, { px + 0.7 * bl, py - bw * 0.42 }, { px + 0.7 * bl, py + bw * 0.42 }, { px - 0.3 * bl, py + bw / 2 } }, 62, 66, 74, 150);   // the barrel over the carriage, half see-through, to see what hides behind it
      x += L * 1.45 * z + 30;
    }
    sr.draw(b, null); BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setColor(Color.WHITE); g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
    x = 40; for (double[] s : sizes) { double L = s[0], D = s[1], px = x + L * 0.65 * z, py = 250; g.drawString("L" + (int) L + " D" + (int) D, (int) x, 24);
      for (String an : new String[] { "handspike", "quoin", "rammer", "sight" }) { double[] p = Carriage.anchor(name, an, L * z, D * z); if (p == null) continue; int ax = (int) (px + p[0]), ay = (int) (py - p[1]); g.setColor(Color.YELLOW); g.fillOval(ax - 3, ay - 3, 6, 6); g.setColor(Color.WHITE); g.drawString(an, ax + 5, ay - 4); }
      x += L * 1.45 * z + 30; }
    ImageIO.write(im, "png", new java.io.File(out)); System.out.println("ok " + out);
  }
}
