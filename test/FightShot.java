import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** FightShot out.png [weaponId] : the captain in fight mode with the mouse at five spots (rest, level near, level far = lunge, high, low), and the blows on a dummy */
public class FightShot {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster R = Roster.R; R.newGame(); String wid = a.length > 1 ? a[1] : "rapier";
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 300; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; Squad sq = p.squad; Crew c = sq.captain; c.arm(Weapon.get(wid), null);
    in.helm = true; bt.frame(1 / 60.0, in); in.helm = false; for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in); c.face = 1; System.out.println("helm " + sq.helm + " pm " + c.pm + " ea " + c.ea); System.out.println("captain at " + c.x + "," + c.y + " weapon " + c.main.name + " len " + c.main.lenPx() + " armL " + c.armL());
    double P = Nav.CREW_PX; double[][] spots = { { 0.15, 0.0 }, { 0.30, -0.1 }, { 0.65, -0.1 }, { 0.25, -0.45 }, { 0.35, 0.25 } };   // in body heights: forward, up (negative = up) from the shoulder
    BufferedImage out = new BufferedImage(1500, 420, BufferedImage.TYPE_INT_RGB); Graphics2D g = out.createGraphics(); double z = 3.0;
    for (int s = 0; s < spots.length; s++) {
      in.fight = s == 0; double zz = 0;
      for (int f = 0; f < 60; f++) {
        double[] w0 = p.worldOf(c.x + spots[s][0] * P, c.y - 0.70 * P + spots[s][1] * P); Cam cm = bt.cam; cm.z = 4; in.cx = 640 + (w0[0] - cm.cx) * cm.z; in.cy = 360 + (w0[1] - cm.cy) * cm.z; in.mouse = false;
        bt.frame(1 / 60.0, in); in.fight = false; }
      Cam cm = bt.cam; double[] cc = p.worldOf(c.x, c.y - 0.5 * P); double scx = 640 + (cc[0] - cm.cx) * cm.z, scy = 360 + (cc[1] - cm.cy) * cm.z, half = 70;
      SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
      for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
      sr.draw(bt.scene.top, null); BufferedImage im = sr.image(); int x0 = (int) Math.max(0, Math.min(1280 - 2 * half, scx - half)), y0 = (int) Math.max(0, Math.min(720 - 2 * half, scy - half)); g.drawImage(im.getSubimage(x0, y0, (int) (2 * half), (int) (2 * half)), s * 300, 0, 300, 300, null);
      System.out.printf("spot %d fight %b live %b lean %.2f reach %.1f helm %b aim %.1f,%.1f  at %.1f,%.1f%n", s, c.fightOn, c.swordLiveNow(), c.swLean, c.swR, sq.helm, sq.capAimX, sq.capAimY, c.x, c.y);
    }
    ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
