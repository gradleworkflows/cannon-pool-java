import cp.*; import cp.draw.*; import cp.app.Ui;
public class DoorSheet {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Ui ui = new Ui(); ui.clear(); double S = 4.2;
    ui.rect(0, 0, 1280, 720, new double[] { 34, 44, 58 }, 255); ui.rect(0, 440, 1280, 20, new double[] { 96, 70, 42 }, 255);
    for (int k = 0; k < 6; k++) { final double cx = 120 + k * 200, cy = 440; Gfx.Tf tf = (x, y) -> new double[] { cx + x * S, cy + y * S }; DoorArt.draw(ui.rects, 0, 0, k == 3 ? 1.5 : 0.9, k, tf, 255); ui.text(cx, cy + 40, 14, DoorArt.NAMES[k], new double[] { 240, 230, 200 }, true); }
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File("/tmp/doorsheet.png"));
  }
}
