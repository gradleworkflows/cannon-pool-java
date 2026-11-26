import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** ShopTest outPrefix : the shop screen (screenshots) and the buying / selling / hiring rules through simulated clicks */
public class ShopTest {
  static Inventory invt = new Inventory(); static String act = "";
  static Menus.Host host = new Menus.Host() {
    public Inventory inventory() { return invt; } public int holdCap(int i) { return 400; } public List<String> shipNames() { return Arrays.asList("A"); } public String thumbKey(int i) { return null; }
    public void duel(int a, int b, double d) {} public void fleet(List<Integer> a, List<Integer> b, int y, double m, double g) {} public void endless(int m) {}
    public void campaign(boolean f) {} public boolean hasCampaign() { return false; } public void campaignSail() { act = "sail"; } public void shipyard() {} public void reload() {} public void quit() {} public void settingsChanged() { act += "chg "; } public String note() { return ""; } public int crewCap() { return 16; } };
  static void shot(Menus m, String out, double mx, double my, boolean down, boolean pressed, double wheel) throws Exception {
    Ui ui = new Ui(); m.frame(ui, mx, my, down, pressed, wheel, -1);
    if (out == null) return; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static void click(Menus m, double x, double y) throws Exception { shot(m, null, x, y, true, true, 0); shot(m, null, 0, 0, false, false, 0); }
  static int fails = 0; static void ok(boolean c, String s) { System.out.println((c ? "ok   " : "FAIL ") + s); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Settings st = new Settings(); Menus m = new Menus(st, host); Roster.R = new Roster(); String p = a[0];
    shot(m, p + "_main.png", 0, 0, false, false, 0);
    click(m, 640, 190 + 2 * 48 + 20); System.out.println("screen " + m.screen + " tab " + m.shopScr.tab + " ymode " + m.screen); ok(m.screen == Menus.Screen.SHOP, "the main menu has a Shop button");
    shot(m, p + "_ammo.png", 0, 0, false, false, 0);
    int w0 = invt.warehouse[0]; click(m, 250 + 350 + 50, 110 + 8 + 50); ok(invt.warehouse[0] == w0 + 1, "BUY x1 round shot: " + w0 + " -> " + invt.warehouse[0]);
    click(m, 40 + 68 + 30, 510 + 15); click(m, 250 + 350 + 50, 110 + 8 + 50); ok(invt.warehouse[0] == w0 + 11, "BUY x10: " + invt.warehouse[0]);
    click(m, 250 + 462 + 50, 110 + 8 + 50); ok(invt.warehouse[0] == w0 + 1, "SELL x10: " + invt.warehouse[0]);
    ok(Roster.R.gold == 0, "unlimited gold: purse untouched (" + Roster.R.gold + ")");
    click(m, 138, 110 + 40 + 18); click(m, 250 + 100, 110 + 30); shot(m, p + "_arms.png", 0, 0, false, false, 0); ok(m.shopScr.tab == 1, "handheld arms tab");
    Weapon first = null; for (Weapon w : Weapon.all()) if (!w.prop) { first = w; break; } int s0 = Roster.R.stock(first.id); click(m, 40 + 30, 510 + 15); click(m, 250 + 350 + 50, 110 + 8 + 50); ok(Roster.R.stock(first.id) == s0 + 1, "bought a " + first.name + ": " + s0 + " -> " + Roster.R.stock(first.id));
    click(m, 138, 110 + 80 + 18); click(m, 250 + 100, 110 + 30); shot(m, p + "_heavy.png", 0, 0, false, false, 0); int c0 = invt.cannons[0]; click(m, 250 + 350 + 50, 110 + 8 + 50); ok(invt.cannons[0] == c0 + 1, "bought a cannon: " + invt.cannons[0]);
    click(m, 138, 110 + 120 + 18); shot(m, p + "_crew.png", 0, 0, false, false, 0); int n0 = Roster.R.sailors.size(); click(m, 250 + 430 + 60, 110 + 48 + 26); ok(Roster.R.sailors.size() == n0 + 1 && !Roster.R.sailors.get(n0).aboard, "hired a sailor into the tavern: " + Roster.R.sailors.size());
    click(m, 138, 110 + 80 + 18); for (int i = 0; i < 4; i++) shot(m, null, 500, 400, false, false, 1); click(m, 600, 300); m.shopScr.sel = 8; shot(m, null, 0, 0, false, false, 0); shot(m, p + "_heavy2.png", 0, 0, false, false, 0);
    click(m, 138, 110 + 160 + 18); shot(m, p + "_goods.png", 0, 0, false, false, 0);
    String js = invt.toJson(); Inventory i2 = new Inventory(); i2.fromJson(js); ok(i2.cannons[0] == invt.cannons[0] && i2.warehouse[0] == invt.warehouse[0], "inventory saves cannons");
    for (int k = 0; k < 2; k++) { Roster.Prize z = new Roster.Prize(); z.name = "Captured ship " + k; z.json = "{}"; z.cost = 5000; z.hull = 0.6; z.gunTypes = new int[] { 2, 2, 5 }; Roster.R.prizes.add(z); }
    final String[] kept = { null }; m.shopScr.keep = (n, j) -> kept[0] = n;
    click(m, 138, 110 + 8 * 40 + 18); ok(m.shopScr.tab == Shop.PRIZES, "PRIZES tab"); shot(m, p + "_prizes.png", 0, 0, false, false, 0); click(m, 250 + 100, 110 + 70);
    int g2 = invt.cannons[2], g5 = invt.cannons[5]; click(m, 250 + 388 + 40, 110 + 52 + 8 + 20); ok(invt.cannons[2] == g2 + 2 && invt.cannons[5] == g5 + 1, "GUNS: the prize's guns go to the stores: " + invt.cannons[2]);
    click(m, 250 + 476 + 40, 110 + 52 + 8 + 20); ok(Roster.R.prizes.size() == 1, "SELL removes the prize: " + Roster.R.prizes.size());
    click(m, 250 + 300 + 40, 110 + 52 + 8 + 20); ok(Roster.R.prizes.isEmpty(), "KEEP removes the prize: " + Roster.R.prizes.size());
    click(m, 640, 656 + 20); ok(m.screen == Menus.Screen.MAIN, "BACK returns to the main menu");
    System.out.println(fails == 0 ? "ALL OK" : "FAIL");
  }
}
