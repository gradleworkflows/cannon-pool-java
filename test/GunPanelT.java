import java.awt.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the guns panel: it scrolls when there are many kinds, and a shot can be picked for each kind from the hotbar. GunPanelT */
public class GunPanelT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  static void shot(Battle bt, String f) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
    BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); bt.ui.fitTexts(); for (Ui.Text t : bt.ui.texts) PFont.draw(g, t); ImageIO.write(im.getSubimage(700, 20, 580, 440), "png", new java.io.File(f)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0), s1 = r.get("ships").get(1);
    int[] stock = new int[10]; stock[0] = 50; Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s1.get("mirror")), 1000, "A", "B");
    World S = World.S; InputState in = new InputState(); in.cx = 100; in.cy = 100; for (int f = 0; f < 3; f++) bt.frame(1.0 / 60, in);
    System.out.println("gun kinds " + bt.gunTypes.size() + ", rows shown " + bt.gpRows());
    // many kinds: the panel scrolls
    for (int t = 0; t < Data.CANNONS.length && bt.gunTypes.size() < 14; t++) if (Data.CANNONS[t] != null && !bt.gunTypes.contains(t)) bt.gunTypes.add(t);
    must(bt.gunTypes.size() >= 12, "enough gun kinds to need scrolling (" + bt.gunTypes.size() + ")");
    in.cx = 1280 - 8 - 150; in.cy = 200; in.wheel = 100; bt.frame(1.0 / 60, in); must(bt.gpOff == 1, "the wheel over the panel scrolls it one kind (off " + bt.gpOff + ")");
    in.wheel = 100 * 50; bt.frame(1.0 / 60, in); in.wheel = 100; bt.frame(1.0 / 60, in); must(bt.gpOff <= bt.gunTypes.size() - bt.gpRows() && bt.gpOff >= 1, "it stops at the last kind (off " + bt.gpOff + ")");
    in.wheel = -100 * 100; for (int i = 0; i < 30; i++) bt.frame(1.0 / 60, in); in.wheel = 0; must(bt.gpOff == 0, "and back to the first");
    // the shot per gun kind
    int t0 = bt.gunTypes.get(0); java.util.List<Integer> sh = bt.gunShots(t0); System.out.println("shots the hotbar offers gun kind " + t0 + ": " + sh);
    for (Integer x : sh) must(Data.accepts(Data.CANNONS[t0], Data.AMMO_ITEMS[x]), "only shots the gun can fire are offered (" + Data.AMMO_ITEMS[x].name + ")");
    must(S.gunAmmo[t0] == -1, "starts on auto");
    if (!sh.isEmpty()) { bt.cycleGunAmmo(t0, 1); must(S.gunAmmo[t0] == sh.get(0), "one click picks the first shot"); S.inv[sh.get(0)] = Math.max(S.inv[sh.get(0)], 5);
      Body.Gun g = null; for (Body.Gun c : S.player.cannons) if (c.type == t0) { g = c; break; } must(g != null && Combat.pickAmmo(g, S.ammo == sh.get(0) ? (sh.size() > 1 ? sh.get(1) : S.ammo) : S.ammo, S.inv) == sh.get(0), "the chosen shot is fired whatever the hotbar has selected");
      for (int i = 0; i < sh.size(); i++) bt.cycleGunAmmo(t0, 1); must(S.gunAmmo[t0] == -1, "stepping past the last returns to auto"); }
    // the right-click list
    { int t1 = bt.gunTypes.get(0); int n = 0; for (int k = 0; k < Data.AMMO_ITEMS.length && n < 10; k++) if (Data.accepts(Data.CANNONS[t1], Data.AMMO_ITEMS[k]) && k != Data.KEG) { S.inv[k] = 9; bt.invt.slots[n++] = k; }
      System.out.println("hotbar shots for kind " + t1 + ": " + bt.gunShots(t1).size()); bt.gpOff = 0; bt.frame(1.0 / 60, in);
      double cyc = 20 + 8 + Battle.GH + Battle.AR + 4 + 38; double cxc = Battle.GP_X + 100; in.cx = cxc; in.cy = Battle.GP_Y + 8 + Battle.GH + Battle.AR + 4 + 38; in.rmouse = true; bt.frame(1.0 / 60, in); in.rmouse = false; bt.frame(1.0 / 60, in);
      must(bt.popT == t1, "right click on the blue chip opens the list for that gun kind");
      int tot = bt.popItems().size(); must(tot == bt.gunShots(t1).size() + 1 && bt.popItems().get(0) == -1, "AUTO plus every hotbar shot (" + tot + ")");
      if (tot > Battle.POP_ROWS) { in.cx = bt.popX + 60; in.cy = bt.popY + 40; in.wheel = 100; bt.frame(1.0 / 60, in); in.wheel = 0; must(bt.popOff == 1, "the wheel scrolls the list"); in.wheel = 100; for (int i = 0; i < 20; i++) bt.frame(1.0 / 60, in); in.wheel = 0; must(bt.popOff == tot - Battle.POP_ROWS, "it stops at the end"); }
      shot(bt, a.length > 0 ? a[0] + "_pop.png" : "/tmp/pop.png");
      java.util.List<Integer> items = bt.popItems(); int pick = items.get(Math.min(bt.popOff + 1, items.size() - 1));
      in.cx = bt.popX + 60; in.cy = bt.popY + 8 + 1 * Battle.POP_RH + 8; in.mouse = true; bt.frame(1.0 / 60, in); in.mouse = false; bt.frame(1.0 / 60, in);
      must(bt.popT < 0 && S.gunAmmo[t1] == pick, "clicking a row picks that shot and closes the list (" + S.gunAmmo[t1] + ")");
      in.cx = Battle.GP_X + 100; in.cy = Battle.GP_Y + 8 + Battle.GH + Battle.AR + 4 + 38; in.rmouse = true; bt.frame(1.0 / 60, in); in.rmouse = false; bt.frame(1.0 / 60, in); must(bt.popT == t1, "opens again");
      in.cx = 300; in.cy = 300; in.mouse = true; bt.frame(1.0 / 60, in); in.mouse = false; bt.frame(1.0 / 60, in); must(bt.popT < 0, "a click outside closes it"); }
    { int[] sv = S.inv.clone(); int tz = Data.CANNONS.length - 1; for (int t = 0; t < Data.CANNONS.length; t++) if (false) tz = t; tz = bt.gunTypes.get(1);
      for (int i = 0; i < S.inv.length; i++) if (Data.accepts(Data.CANNONS[tz], Data.AMMO_ITEMS[i])) S.inv[i] = 0; must(!bt.hasAmmo(tz), "a gun kind with no shot it can fire in the hold has no ammo (" + Data.CANNONS[tz].name + ")"); bt.gpOff = 0; in.cx = 100; in.cy = 100; bt.frame(1.0 / 60, in); shot(bt, a.length > 0 ? a[0] + "_noammo.png" : "/tmp/noammo.png"); System.arraycopy(sv, 0, S.inv, 0, sv.length); }
    in.cx = 100; in.cy = 100; in.wheel = 0; bt.gpOff = 2; bt.frame(1.0 / 60, in); shot(bt, a.length > 0 ? a[0] + "_gp.png" : "/tmp/gp.png");
    System.out.println("ALL OK");
  }
}
