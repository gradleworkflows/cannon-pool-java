import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** ShopArms outPrefix idx... : the ARMS tab with each given item selected */
public class ShopArms {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R = new Roster(); Roster.R.newGame(); Inventory inv = new Inventory(); Shop.portName = "Port Aurelia"; Shop.shot = false; Roster.R.day = 365 * 150;
    ShopScreen sc = new ShopScreen(); sc.tab = Shop.ARMS; List<Shop.Item> L = Shop.items(Shop.ARMS); System.out.println("items " + L.size());
    if (a.length == 1) { for (int i = 0; i < L.size(); i++) System.out.println(i + " " + L.get(i).id); return; }
    for (int k = 1; k < a.length; k++) { sc.sel = Integer.parseInt(a[k]);
      Ui ui = new Ui(); sc.frame(ui, 0, 0, false, false, 0, inv);
      SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0] + "_" + a[k] + ".png")); }
  }
}
