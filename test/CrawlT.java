import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*;
/** the captain crawls on the real deck (S + walk) and on a shallow ratline in a real battle: CrawlT outPrefix */
public class CrawlT {
  static void run(Battle bt, InputState in, int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static void shot(Battle bt, String out, double z) throws Exception {
    World S = World.S; Body p = S.player; Crew c = p.squad.captain; double[] w = p.worldOf(c.x, c.y - 20); bt.scene.update(S, 0, w[0], w[1], 1280 / z, 720 / z, z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
    for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 30000, "A", "B"); InputState in = new InputState(); run(bt, in, 120);
    World S = World.S; Body p = S.player; Squad sq = p.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); if (sq.helm) { in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); }
    // the floor: S held and walking crawls
    c.settleForTest(sq.top.get(sq.top.size() / 4)); in.down = true; in.walkR = true; run(bt, in, 20);
    for (int k = 0; k < 6; k++) { run(bt, in, 9); System.out.println("slope " + c.slope() + " y " + (int) c.y + " topY-60 " + (int) (sq.topY(c.x - 60) - c.y) + " topY+60 " + (int) (sq.topY(c.x + 60) - c.y) + " ang " + p.ang); System.out.println("floor act " + c.act + " crouch " + c.crouch + " x " + (int) c.x); shot(bt, a[0] + "_floor" + k + ".png", 5.0); }
    in.down = in.walkR = false; run(bt, in, 5);
    // the ratlines: slopes
    for (Body.RopeRt rp : p.ropes) if (rp.alive && "rat".equals(rp.t)) { double[][] e = Rig.ropeLocalPts(p, rp); System.out.println("rat dx " + (int) (e[1][0] - e[0][0]) + " dy " + (int) (e[1][1] - e[0][1])); }
  }
}
