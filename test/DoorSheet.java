import cp.*; import cp.draw.*; import cp.app.Ui;
public class DoorSheet {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Ui ui = new Ui(); ui.clear(); double S = (System.getenv("ZS") == null ? 3.0 : Double.parseDouble(System.getenv("ZS")));
    ui.rect(0, 0, 1280, 720, new double[] { 34, 44, 58 }, 255); for (int r = 0; r < 3; r++) ui.rect(0, 190 + r * 235, 1280, 6, new double[] { 96, 70, 42 }, 255);
    int pg = a.length > 0 ? Integer.parseInt(a[0]) : 0; for (int q = 0; q < 15; q++) { int k = pg * 15 + q; if (k >= DoorArt.count()) break; final double cx = 130 + (q % 5) * 255, cy = 190 + (q / 5) * 235; Gfx.Tf tf = (x, y) -> new double[] { cx + x * S, cy + y * S }; DoorArt.draw(ui.rects, 0, 0, 0.9, k, tf, 255); ui.text(cx, cy + 26, 11, (k + 1) + " " + DoorArt.name(k), new double[] { 240, 230, 200 }, true); }
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File("/tmp/doorsheet" + pg + ".png"));
  }
}
