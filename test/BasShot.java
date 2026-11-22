import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** minimum power, vanishing ammo types, slot swapping, hold panel, inventory overflow.  InvTest outPrefix */
public class BasShot {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } else System.out.println("ok   " + w); }
  static void shot(Battle bt, String f) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
    BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); bt.ui.fitTexts(); for (Ui.Text t : bt.ui.texts) PFont.draw(g, t); ImageIO.write(im, "png", new java.io.File(f)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0), s1 = r.get("ships").get(1);
    int[] stock = new int[10]; stock[0] = 50;
    Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s1.get("mirror")), 1000, "A", "B");
    InputState in = new InputState(); in.cx = 900; in.cy = 300; in.zoomIn = false;
    for (int f = 0; f < 4; f++) bt.frame(1.0 / 60, in);
    for (Body.Gun g : World.S.player.cannons) if (g.type == 7) { double[] p = World.S.player.cannonPos(g); System.out.println("basilisk at " + p[0] + "," + p[1] + " cam " + bt.cam.cx + "," + bt.cam.cy + " z " + bt.cam.z + " alive " + g.alive); }
    shot(bt, a[0] + "_bas.png");
  }
}
