import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** minimum power, vanishing ammo types, slot swapping, hold panel, inventory overflow.  InvTest outPrefix */
public class InvTest {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } else System.out.println("ok   " + w); }
  static void shot(Battle bt, String f) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
    BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); bt.ui.fitTexts(); for (Ui.Text t : bt.ui.texts) PFont.draw(g, t); ImageIO.write(im, "png", new java.io.File(f)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0), s1 = r.get("ships").get(1);
    // inventory: overflow goes to the warehouse, an empty hold is filled
    Inventory inv = new Inventory(); int[] lo = new int[10]; lo[0] = 100; lo[1] = 20; int[] h = inv.forBattle(150, lo); must(inv.used() <= 150 && h[0] == 100 && h[1] == 20, "empty hold is loaded from the warehouse: " + Arrays.toString(h));
    int w0 = inv.warehouse[0]; inv.hold[0] = 300; inv.forBattle(150, lo); must(inv.used() <= 150 && inv.warehouse[0] > w0 && inv.lastMoved > 0, "overflow goes to the warehouse (" + inv.lastMoved + " moved)");
    Inventory i2 = new Inventory(); i2.fromJson(inv.toJson()); must(Arrays.equals(i2.hold, inv.hold) && Arrays.equals(i2.warehouse, inv.warehouse) && Arrays.equals(i2.slots, inv.slots), "inventory json round trip");
    // battle
    JsonValue iv = s0.get("inv"); int[] stock = new int[10]; stock[0] = 50; stock[1] = 0; stock[2] = 12;   // only round and chain shot exist
    Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s1.get("mirror")), 1000, "A", "B"); bt.hbOpen = true; Battle.FIRE_MIN = 0.10;
    InputState in = new InputState(); in.cx = 900; in.cy = 300;
    for (int f = 0; f < 60; f++) { bt.frame(1.0 / 60, in); }
    int before = World.S.inv[0];
    for (int f = 0; f < 3; f++) { in.mouse = true; bt.frame(1.0 / 60, in); } in.mouse = false; bt.frame(1.0 / 60, in);
    must(World.S.inv[0] == before, "a short click fires nothing and costs no ammo (" + before + " -> " + World.S.inv[0] + ")");
    for (int f = 0; f < 200; f++) { in.mouse = true; bt.frame(1.0 / 60, in); } in.mouse = false; bt.frame(1.0 / 60, in);
    must(World.S.inv[0] < before, "a long hold fires (" + before + " -> " + World.S.inv[0] + ")");
    for (int f = 0; f < 900; f++) bt.frame(1.0 / 60, in); World.S.inv[0] = 40; Battle.FIRE_MIN = 0; before = World.S.inv[0]; for (int f = 0; f < 3; f++) { in.mouse = true; bt.frame(1.0 / 60, in); } in.mouse = false; bt.frame(1.0 / 60, in); must(World.S.inv[0] < before, "threshold 0%: any click fires"); Battle.FIRE_MIN = 0.10;
    // hotbar: only types we have are slots; keys follow the slots
    World.S.inv[0] = 30; World.S.inv[2] = 12; World.S.inv[3] = 5; World.S.inv[7] = 4; World.S.ammo = 0; bt.frame(1.0 / 60, in); shot(bt, a[0] + "_hotbar.png");
    System.out.println(Arrays.toString(World.S.inv) + Arrays.toString(bt.invt.slots) + " ammo " + World.S.ammo);
    must(bt.avail(0) && !bt.avail(1) && bt.avail(2) && !bt.avail(3), "types with no balls do not exist (slots 1 and 3 are shown, 2 and 4 are empty)");
    in.digit = 1; bt.frame(1.0 / 60, in); in.digit = -1; must(World.S.ammo != 1, "key 2 does nothing for a type you do not have");
    in.digit = 2; bt.frame(1.0 / 60, in); in.digit = -1; must(World.S.ammo == 2, "key 3 picks chain shot");
    // drag slot 0 (round) onto empty slot 5
    double sx0 = Battle.BAR_X + 5 + 0 * (Battle.SL_W + Battle.SL_G) + 20, sx5 = Battle.BAR_X + 5 + 5 * (Battle.SL_W + Battle.SL_G) + 20, sy = Battle.BAR_Y + 30;
    in.cx = sx0; in.cy = sy; in.mouse = true; bt.frame(1.0 / 60, in); in.cx = sx5; bt.frame(1.0 / 60, in); shot(bt, a[0] + "_drag.png"); in.mouse = false; bt.frame(1.0 / 60, in);
    must(bt.invt.slots[5] == 0 && bt.avail(5) && !bt.avail(0), "dragging a slot moves the ammo type to another slot");
    in.digit = 5; bt.frame(1.0 / 60, in); in.digit = -1; must(World.S.ammo == 0, "key 6 now picks round shot");
    // click (no move) selects
    in.cx = Battle.BAR_X + 5 + 2 * (Battle.SL_W + Battle.SL_G) + 20; in.mouse = true; bt.frame(1.0 / 60, in); in.mouse = false; bt.frame(1.0 / 60, in); must(World.S.ammo == 2, "clicking a slot selects it");
    // run out of the selected type: it disappears and the next one is chosen
    World.S.inv[2] = 0; bt.frame(1.0 / 60, in); must(World.S.ammo == 0 && !bt.avail(2), "when the selected type runs out it vanishes and another is chosen");
    bt.holdOpen = true; bt.frame(1.0 / 60, in); shot(bt, a[0] + "_hold.png"); bt.holdTab = 0; bt.frame(1.0 / 60, in); shot(bt, a[0] + "_hold2.png");
    System.out.println("ALL OK");
  }
}
