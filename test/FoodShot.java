import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
public class FoodShot {
  static void shot(ShopScreen s, String out, double mx, double my, boolean down, boolean pressed, double wheel, Inventory inv) throws Exception {
    Ui ui = new Ui(); s.frame(ui, mx, my, down, pressed, wheel, inv); if (out == null) return;
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R = new Roster(); Inventory inv = new Inventory(); ShopScreen s = new ShopScreen(); s.tab = Shop.CONSUMABLES;
    shot(s, null, 0, 0, false, false, 0, inv);
    shot(s, a[0] + "_all.png", 0, 0, false, false, 0, inv);
    shot(s, null, 250 + 10 + 87 * 3 + 20, 110 + 6 + 28 + 10, true, true, 0, inv); shot(s, null, 0, 0, false, false, 0, inv);
    shot(s, null, 250 + 100, 110 + 64 + 30, true, true, 0, inv); shot(s, null, 0, 0, false, false, 0, inv);
    shot(s, a[0] + "_sel.png", 0, 0, false, false, 0, inv);
  }
}
