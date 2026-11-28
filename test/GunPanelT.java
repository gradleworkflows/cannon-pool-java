import java.awt.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the guns panel: it scrolls when there are many kinds, and a shot can be picked for each kind from the hotbar. GunPanelT */
public class GunPanelT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  static void shot(Battle bt, String f) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
    BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); bt.ui.fitTexts(); for (Ui.Text t : bt.ui.texts) PFont.draw(g, t); ImageIO.write(im.getSubimage(940, 20, 340, 440), "png", new java.io.File(f)); }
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
    in.cx = 100; in.cy = 100; in.wheel = 0; bt.gpOff = 2; bt.frame(1.0 / 60, in); shot(bt, a.length > 0 ? a[0] + "_gp.png" : "/tmp/gp.png");
    System.out.println("ALL OK");
  }
}
