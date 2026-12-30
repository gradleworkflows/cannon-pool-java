import cp.*; import cp.draw.*; import cp.app.Ui;
public class WinSheet {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Ui ui = new Ui(); ui.clear(); double S = 3.6; int pg = a.length > 0 ? Integer.parseInt(a.length > 0 ? a[0] : "0") : 0; double lit = a.length > 1 ? Double.parseDouble(a[1]) : 0; WinArt.LIT = lit;
    Gfx.texPoly(ui.rects, new double[][] { { 0, 0 }, { 1280, 0 }, { 1280, 720 }, { 0, 720 } }, 9, null, 0.55, 255, new double[] { 1.2, 0, 0, 1.2, 0, 0 }, null);
    for (int q = 0; q < 18; q++) { int k = pg * 18 + q; if (k >= WinArt.count()) break; final double cx = 110 + (q % 6) * 212, cy = 120 + (q / 6) * 215; Gfx.Tf tf = (x, y) -> new double[] { cx + x * S, cy + y * S }; double w = 14, h = Math.min(40, w * WinArt.aspect(k)); WinArt.draw(ui.rects, 0, 0, w, h, k, false, tf, 255, 0); ui.text(cx, cy + 74, 11, (k + 1) + " " + WinArt.name(k), new double[] { 240, 230, 200 }, true); ui.text(cx, cy + 88, 10, WinArt.era(k), new double[] { 200, 190, 160 }, true); }
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File("/tmp/winsheet" + pg + ".png"));
  }
}
