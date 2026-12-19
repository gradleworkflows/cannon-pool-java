import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** ShopFire outPrefix : the FIREARMS tab: the gunsmith of the port, prices by day, buying and selling guns and packs of rounds, saving, and the screen (screenshots) */
public class ShopFire {
  static int fails = 0; static void ok(boolean c, String s) { System.out.println((c ? "ok   " : "FAIL ") + s); if (!c) fails++; }
  static void shot(ShopScreen sc, Inventory inv, String out, double mx, double my, boolean down, boolean pressed) throws Exception {
    Ui ui = new Ui(); sc.frame(ui, mx, my, down, pressed, 0, inv); if (out == null) return;
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R = new Roster(); Roster.R.newGame(); Inventory inv = new Inventory(); String p = a[0];
    ok(Shop.TABS[Shop.FIRE].equals("FIREARMS") && Shop.TABS[Shop.PRIZES].equals("PRIZES"), "the FIREARMS tab is before PRIZES");
    Shop.portName = "Vindrake"; Shop.shot = false; Roster.R.day = 0; List<Shop.Item> L0 = Shop.items(Shop.FIRE);
    boolean early = true; for (Shop.Item it : L0) if (it.gun.from > 1700 || it.gun.quest()) early = false; ok(L0.size() > 0 && early, "in 1700 the gunsmith sells only guns of the year, never a quest gun (" + L0.size() + ")");
    Roster.R.day = 365 * 150; List<Shop.Item> L1 = Shop.items(Shop.FIRE); boolean later = false; for (Shop.Item it : L1) if (it.gun.from > 1750) later = true; ok(later, "in 1850 newer guns are on the shelves (" + L1.size() + ")");
    Shop.Item g = L1.get(0); Firearms.Shop fs = Shop.gunsmith(); ok(g.price() == Math.round(fs.price(g.gun, Roster.R.day)), "the price is the gunsmith's price for the day: " + g.price());
    double dayA = Roster.R.day; HashMap<String, Long> before = new HashMap<>(); for (Shop.Item it : Shop.items(Shop.FIRE)) before.put(it.id, it.price()); Roster.R.day += 40; boolean fresh = true, moved = false; for (Shop.Item it : Shop.items(Shop.FIRE)) { if (it.price() != Math.round(fs.price(it.gun, Roster.R.day))) fresh = false; if (before.containsKey(it.id) && before.get(it.id) != it.price()) moved = true; } ok(fresh && moved, "a fresh list has the new day's prices, and some prices moved in 40 days");
    Shop.INFINITE = false; Roster.R.gold = 100000; Shop.Item b = Shop.items(Shop.FIRE).get(0); String id = b.id; long cost = b.price(); String m1 = Shop.buy(b, 2, inv);
    ok(Roster.R.stock.getOrDefault(id, 0) == 2 && Roster.R.gold == 100000 - 2 * cost, "buying 2 guns: stock 2, gold paid (" + m1 + ")"); ok(Shop.owned(b, inv) == 2, "you have 2");
    String m2 = Shop.sell(b, 1, inv); ok(Roster.R.stock.get(id) == 1 && Roster.R.gold == 100000 - 2 * cost + b.sellPrice(), "selling 1 gun: stock 1, gold back"); Shop.sell(b, 5, inv); ok(Roster.R.stock.get(id) == 0, "cannot sell more than you have");
    Shop.shot = true; List<Shop.Item> S = Shop.items(Shop.FIRE); Shop.Item ball = null; for (Shop.Item it : S) if (it.id.equals("ld:ball")) ball = it; ok(ball != null && S.stream().allMatch(it -> it.load != null), "the SHOT list holds loads (" + S.size() + ")");
    int r0 = Roster.R.rounds.getOrDefault("ball", 0); Shop.buy(ball, 3, inv); ok(Roster.R.rounds.get("ball") == r0 + 30, "3 packs are 30 rounds"); Shop.sell(ball, 1, inv); ok(Roster.R.rounds.get("ball") == r0 + 20, "selling a pack takes 10 rounds");
    String js = Roster.R.toJson(); Roster R2 = new Roster(); R2.fromJson(js); ok(R2.rounds.getOrDefault("ball", 0) == r0 + 20 && R2.stock.getOrDefault(id, 0) == 0, "rounds and guns are saved and loaded"); Roster.R.stock.put(id, 3); R2 = new Roster(); R2.fromJson(Roster.R.toJson()); ok(R2.stock.get(id) == 3, "owned guns survive a save");
    Shop.portName = "Last Anchor"; Shop.shot = false; ok(Shop.gunsmith() == null && Shop.items(Shop.FIRE).isEmpty(), "a port without a gunsmith sells nothing"); Shop.INFINITE = true;
    Shop.portName = "Port Aurelia"; Shop.shot = false; Roster.R.day = 365 * 150; int imp = 0, home = 0; boolean consistent = true; for (Shop.Item it : Shop.items(Shop.FIRE)) { Firearms.Shop f2 = Shop.gunsmith(); if (it.imported != !f2.home(it.gun)) consistent = false; if (it.imported) { imp++; if (Math.abs(it.localPrice * Firearms.Shop.IMPORT_MULT - it.price()) > 1.5 || !it.line4.startsWith("IMPORT")) consistent = false; } else home++; }
    ok(imp > 0 && home > 0 && consistent, "imports are flagged, carry the 35% on top, and say what a local gun would cost (" + imp + " imports, " + home + " local)");
    // the screen
    ShopScreen sc = new ShopScreen(); sc.tab = Shop.FIRE; Shop.portName = "Port Aurelia"; Shop.shot = false; Roster.R.day = 365 * 150; shot(sc, inv, p + "_guns.png", 0, 0, false, false);
    { List<Shop.Item> Li = Shop.items(Shop.FIRE); for (int i = 0; i < Li.size(); i++) if (Li.get(i).imported) { sc.sel = i; break; } } shot(sc, inv, p + "_imp.png", 0, 0, false, false); sc.sel = 1; shot(sc, inv, p + "_guns_sel.png", 0, 0, false, false); Shop.shot = true; sc.sel = 0; shot(sc, inv, p + "_shot.png", 0, 0, false, false); Shop.portName = "Last Anchor"; shot(sc, inv, p + "_none.png", 0, 0, false, false);
    System.out.println("fails " + fails);
  }
}
